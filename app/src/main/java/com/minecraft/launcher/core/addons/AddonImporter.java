package com.minecraft.launcher.core.addons;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Safely extracts a user-selected Bedrock pack archive into an isolated server pack folder. */
public final class AddonImporter {
    private static final long MAX_UNPACKED = 512L * 1024L * 1024L;
    private static final int MAX_ENTRIES = 10000;
    private AddonImporter() {}

    public static File importFile(ContentResolver resolver, Uri source, File serverDirectory,
                                  boolean resourcePack) throws Exception {
        String folder=resourcePack?"resource_packs":"behavior_packs";
        File targetFolder=new File(serverDirectory,folder);
        if(!targetFolder.exists() && !targetFolder.mkdirs()) throw new IllegalStateException("Cannot create add-on folder");
        String name=displayName(resolver,source).replaceAll("[^A-Za-z0-9._-]","_");
        String lower=name.toLowerCase(java.util.Locale.ROOT);
        if(!(lower.endsWith(".mcpack") || lower.endsWith(".mcaddon") || lower.endsWith(".zip")))
            throw new IllegalArgumentException("Supported formats: .mcpack, .mcaddon, .zip");
        String base=name.replaceAll("(?i)\\.(mcpack|mcaddon|zip)$","");
        File output=new File(targetFolder,System.currentTimeMillis()+"-"+base);
        if(!output.mkdirs()) throw new IllegalStateException("Cannot create pack destination");
        long total=0; int entries=0; boolean manifest=false;
        try(InputStream raw=resolver.openInputStream(source); ZipInputStream zip=new ZipInputStream(raw)) {
            if(raw==null) throw new IllegalStateException("Cannot open selected file");
            ZipEntry entry;
            byte[] buffer=new byte[16384];
            while((entry=zip.getNextEntry())!=null) {
                if(++entries>MAX_ENTRIES) throw new IllegalArgumentException("Archive contains too many entries");
                String path=entry.getName().replace('\\','/');
                if(path.startsWith("/") || path.contains("../") || path.equals("..") || path.contains(":"))
                    throw new SecurityException("Unsafe archive path rejected");
                File target=new File(output,path);
                String canonicalRoot=output.getCanonicalPath()+File.separator;
                if(!target.getCanonicalPath().startsWith(canonicalRoot))
                    throw new SecurityException("Archive path escapes destination");
                if(entry.isDirectory()) {
                    if(!target.exists() && !target.mkdirs()) throw new IllegalStateException("Cannot create pack directory");
                } else {
                    File parent=target.getParentFile();
                    if(parent!=null && !parent.exists() && !parent.mkdirs()) throw new IllegalStateException("Cannot create pack folder");
                    try(FileOutputStream out=new FileOutputStream(target)) {
                        int n;
                        while((n=zip.read(buffer))!=-1) {
                            total+=n;
                            if(total>MAX_UNPACKED) throw new IllegalArgumentException("Unpacked add-on exceeds 512 MiB");
                            out.write(buffer,0,n);
                        }
                        out.getFD().sync();
                    }
                    if("manifest.json".equalsIgnoreCase(target.getName())) manifest=true;
                }
                zip.closeEntry();
            }
            if(entries==0 || !manifest) throw new IllegalArgumentException("Archive does not contain a Bedrock manifest.json");
            return output;
        } catch(Exception e) {
            deleteTree(output);
            throw e;
        }
    }

    private static String displayName(ContentResolver resolver,Uri uri) {
        try(Cursor cursor=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)) {
            if(cursor!=null && cursor.moveToFirst()) {
                int index=cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if(index>=0) {
                    String value=cursor.getString(index);
                    if(value!=null && !value.trim().isEmpty()) return value;
                }
            }
        } catch(Exception ignored) { }
        String fallback=uri.getLastPathSegment();
        return fallback==null?"imported-addon.mcpack":fallback;
    }

    private static void deleteTree(File file) {
        if(file==null || !file.exists()) return;
        if(file.isDirectory()) {
            File[] children=file.listFiles();
            if(children!=null) for(File child:children) deleteTree(child);
        }
        file.delete();
    }
}
