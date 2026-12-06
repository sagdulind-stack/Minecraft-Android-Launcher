package com.minecraft.launcher.core.addons;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Safely imports .mcpack/.mcaddon archives into per-server Bedrock pack folders. */
public final class AddonImporter {
    private static final long MAX_UNPACKED = 512L * 1024L * 1024L;
    private static final int MAX_ENTRIES = 10000;
    private static final long MAX_MANIFEST_BYTES = 2L * 1024L * 1024L;
    private static final class Budget { long bytes; int entries; }
    private AddonImporter() {}

    public static File importFile(ContentResolver resolver, Uri source, File serverDirectory,
                                  boolean resourcePackHint) throws Exception {
        String name=displayName(resolver,source).replaceAll("[^A-Za-z0-9._-]","_");
        String lower=name.toLowerCase(java.util.Locale.ROOT);
        if(!(lower.endsWith(".mcpack") || lower.endsWith(".mcaddon") || lower.endsWith(".zip")))
            throw new IllegalArgumentException("Supported formats: .mcpack, .mcaddon, .zip");

        File staging=new File(serverDirectory,".addon_import_"+System.currentTimeMillis());
        if(!staging.mkdirs()) throw new IllegalStateException("Cannot create temporary import folder");
        Budget budget=new Budget();
        ArrayList<File> installed=new ArrayList<>();
        try {
            InputStream raw=resolver.openInputStream(source);
            if(raw==null) throw new IllegalStateException("Cannot open selected file");
            try(InputStream in=raw) { unzip(in,staging,budget); }

            ArrayList<File> nested=new ArrayList<>();
            collectFiles(staging,nested,".mcpack");
            int nestedIndex=0;
            for(File archive:nested) {
                File unpacked=new File(staging,"nested_pack_"+(nestedIndex++));
                if(!unpacked.mkdirs()) throw new IllegalStateException("Cannot create nested pack folder");
                try(FileInputStream in=new FileInputStream(archive)) { unzip(in,unpacked,budget); }
                archive.delete();
            }

            ArrayList<File> manifests=new ArrayList<>();
            collectFiles(staging,manifests,"manifest.json");
            if(manifests.isEmpty()) throw new IllegalArgumentException("Archive contains no Bedrock manifest.json");

            for(File manifest:manifests) {
                File packRoot=manifest.getParentFile();
                boolean resources=manifestIsResourcePack(manifest,resourcePackHint);
                String folder=resources?"resource_packs":"behavior_packs";
                File targetFolder=new File(serverDirectory,folder);
                if(!targetFolder.exists()&&!targetFolder.mkdirs()) throw new IllegalStateException("Cannot create "+folder);
                String packName=packRoot.getName();
                if(packName.equals(staging.getName()) || packName.startsWith("nested_pack_"))
                    packName=name.replaceAll("(?i)\\.(mcpack|mcaddon|zip)$","");
                packName=packName.replaceAll("[^A-Za-z0-9._-]","_");
                File target=new File(targetFolder,System.currentTimeMillis()+"-"+packName);
                if(!packRoot.renameTo(target)) copyTree(packRoot,target);
                installed.add(target);
            }
            if(installed.isEmpty()) throw new IllegalArgumentException("No valid pack was found");
            return installed.get(0);
        } catch(Exception e) {
            for(File file:installed) deleteTree(file);
            throw e;
        } finally {
            deleteTree(staging);
        }
    }

    private static void unzip(InputStream input,File destination,Budget budget) throws Exception {
        try(ZipInputStream zip=new ZipInputStream(input)) {
            ZipEntry entry;
            byte[] buffer=new byte[16384];
            while((entry=zip.getNextEntry())!=null) {
                if(++budget.entries>MAX_ENTRIES) throw new IllegalArgumentException("Archive contains too many entries");
                String path=entry.getName().replace('\\','/');
                if(path.startsWith("/") || path.equals("..") || path.contains("../") || path.contains(":"))
                    throw new SecurityException("Unsafe archive path rejected");
                File target=new File(destination,path);
                String root=destination.getCanonicalPath()+File.separator;
                if(!target.getCanonicalPath().startsWith(root))
                    throw new SecurityException("Archive path escapes destination");
                if(entry.isDirectory()) {
                    if(!target.exists()&&!target.mkdirs()) throw new IllegalStateException("Cannot create pack directory");
                } else {
                    File parent=target.getParentFile();
                    if(parent!=null&&!parent.exists()&&!parent.mkdirs()) throw new IllegalStateException("Cannot create pack folder");
                    try(FileOutputStream out=new FileOutputStream(target)) {
                        int n;
                        while((n=zip.read(buffer))!=-1) {
                            budget.bytes+=n;
                            if(budget.bytes>MAX_UNPACKED) throw new IllegalArgumentException("Unpacked add-on exceeds 512 MiB");
                            out.write(buffer,0,n);
                        }
                        out.getFD().sync();
                    }
                }
                zip.closeEntry();
            }
        }
    }

    private static boolean manifestIsResourcePack(File manifest,boolean hint) throws Exception {
        if (!manifest.isFile() || manifest.length() > MAX_MANIFEST_BYTES)
            throw new IllegalArgumentException("Bedrock manifest exceeds 2 MiB or is not a regular file");
        byte[] bytes;
        try(FileInputStream in=new FileInputStream(manifest)) {
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
            byte[] b=new byte[8192]; int n; while((n=in.read(b))!=-1) out.write(b,0,n);
            bytes=out.toByteArray();
        }
        JSONObject json=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
        JSONArray modules=json.optJSONArray("modules");
        if(modules!=null) {
            for(int i=0;i<modules.length();i++) {
                String type=modules.getJSONObject(i).optString("type");
                if("resources".equalsIgnoreCase(type)) return true;
                if("data".equalsIgnoreCase(type) || "script".equalsIgnoreCase(type)) return false;
            }
        }
        return hint;
    }

    private static void collectFiles(File root,List<File> result,String suffix) {
        File[] children=root.listFiles();
        if(children==null) return;
        for(File child:children) {
            if(child.isDirectory()) collectFiles(child,result,suffix);
            else if(child.getName().toLowerCase(java.util.Locale.ROOT).endsWith(suffix)) result.add(child);
        }
    }

    private static String displayName(ContentResolver resolver,Uri uri) {
        try(Cursor cursor=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)) {
            if(cursor!=null&&cursor.moveToFirst()) {
                int index=cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if(index>=0) {
                    String value=cursor.getString(index);
                    if(value!=null&&!value.trim().isEmpty()) return value;
                }
            }
        } catch(Exception ignored) { }
        String fallback=uri.getLastPathSegment();
        return fallback==null?"imported-addon.mcpack":fallback;
    }

    private static void copyTree(File source,File target) throws Exception {
        if(source.isDirectory()) {
            if(!target.mkdirs()&&!target.isDirectory()) throw new IllegalStateException("Cannot create pack destination");
            File[] children=source.listFiles();
            if(children!=null) for(File child:children) copyTree(child,new File(target,child.getName()));
        } else {
            try(FileInputStream in=new FileInputStream(source);FileOutputStream out=new FileOutputStream(target)) {
                byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
            }
        }
    }

    private static void deleteTree(File file) {
        if(file==null||!file.exists()) return;
        if(file.isDirectory()) {
            File[] children=file.listFiles();
            if(children!=null) for(File child:children) deleteTree(child);
        }
        file.delete();
    }
}
