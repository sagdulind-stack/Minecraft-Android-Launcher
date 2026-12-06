package com.minecraft.launcher.core.download;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** HTTPS downloader with publisher hash verification and atomic destination replacement. */
public final class VerifiedDownloader {
    private VerifiedDownloader() {}

    public static File download(String address, File destination, String expectedSha256) throws Exception {
        return downloadVerified(address,destination,expectedSha256,"SHA-256");
    }

    public static File downloadSha1(String address, File destination, String expectedSha1) throws Exception {
        return downloadVerified(address,destination,expectedSha1,"SHA-1");
    }

    private static File downloadVerified(String address, File destination, String expectedHash,
                                          String algorithm) throws Exception {
        URL url=new URL(address);
        if(!"https".equalsIgnoreCase(url.getProtocol())) throw new SecurityException("Only HTTPS downloads are allowed");
        HttpURLConnection connection=(HttpURLConnection)url.openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(45000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent","Minecraft-Android-Launcher/0.1.0-beta");
        int status=connection.getResponseCode();
        if(status<200 || status>=300) {
            connection.disconnect();
            throw new IllegalStateException("Download HTTP status: "+status);
        }
        if(!"https".equalsIgnoreCase(connection.getURL().getProtocol())) {
            connection.disconnect();
            throw new SecurityException("HTTPS downgrade redirect rejected");
        }
        File parent=destination.getParentFile();
        if(parent!=null && !parent.exists() && !parent.mkdirs()) throw new IllegalStateException("Cannot create download folder");
        File temporary=new File(destination.getAbsolutePath()+".part");
        MessageDigest digest=MessageDigest.getInstance(algorithm);
        try(InputStream in=connection.getInputStream(); FileOutputStream out=new FileOutputStream(temporary)) {
            byte[] buffer=new byte[32768]; int count;
            while((count=in.read(buffer))!=-1) {
                digest.update(buffer,0,count);
                out.write(buffer,0,count);
            }
            out.getFD().sync();
        } catch(Exception e) {
            temporary.delete();
            throw e;
        } finally { connection.disconnect(); }

        String actual=hex(digest.digest());
        if(expectedHash!=null && !expectedHash.trim().isEmpty()
                && !actual.equalsIgnoreCase(expectedHash.trim())) {
            temporary.delete();
            throw new SecurityException(algorithm+" mismatch");
        }
        if(destination.exists() && !destination.delete()) {
            temporary.delete();
            throw new IllegalStateException("Cannot replace destination");
        }
        if(!temporary.renameTo(destination)) {
            temporary.delete();
            throw new IllegalStateException("Cannot finalize downloaded file");
        }
        return destination;
    }

    private static String hex(byte[] bytes) {
        StringBuilder out=new StringBuilder();
        for(byte b:bytes) out.append(String.format(java.util.Locale.ROOT,"%02x",b&0xff));
        return out.toString();
    }
}
