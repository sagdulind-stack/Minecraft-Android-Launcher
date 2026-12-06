package com.minecraft.launcher.core.download;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** HTTPS downloader with publisher hash verification and atomic destination replacement. */
public final class VerifiedDownloader {
    private static final long MAX_DOWNLOAD_BYTES = 1024L * 1024L * 1024L;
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
        if(!"https".equalsIgnoreCase(connection.getURL().getProtocol()) || !allowedHost(connection.getURL().getHost())) {
            connection.disconnect();
            throw new SecurityException("Untrusted download host or HTTPS downgrade redirect rejected");
        }
        long contentLength=connection.getContentLengthLong();
        if(contentLength>MAX_DOWNLOAD_BYTES) { connection.disconnect(); throw new IllegalArgumentException("Download exceeds 1 GiB limit"); }
        File parent=destination.getParentFile();
        if(parent!=null && !parent.exists() && !parent.mkdirs()) throw new IllegalStateException("Cannot create download folder");
        File temporary=new File(destination.getAbsolutePath()+".part");
        MessageDigest digest=MessageDigest.getInstance(algorithm);
        long total=0;
        try(InputStream in=connection.getInputStream(); FileOutputStream out=new FileOutputStream(temporary)) {
            byte[] buffer=new byte[32768]; int count;
            while((count=in.read(buffer))!=-1) {
                total+=count;
                if(total>MAX_DOWNLOAD_BYTES) throw new IllegalArgumentException("Download exceeds 1 GiB limit");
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
        try {
            try {
                java.nio.file.Files.move(temporary.toPath(), destination.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                java.nio.file.Files.move(temporary.toPath(), destination.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch(Exception e) {
            temporary.delete();
            throw new IllegalStateException("Cannot finalize downloaded file", e);
        }
        return destination;
    }

    private static boolean allowedHost(String host) {
        String h=host.toLowerCase(java.util.Locale.ROOT);
        return h.equals("piston-data.mojang.com") || h.equals("launcher.mojang.com")
                || h.equals("fill.papermc.io") || h.endsWith(".papermc.io")
                || h.equals("api.purpurmc.org") || h.endsWith(".purpurmc.org")
                || h.equals("cdn.modrinth.com");
    }

    private static String hex(byte[] bytes) {
        StringBuilder out=new StringBuilder();
        for(byte b:bytes) out.append(String.format(java.util.Locale.ROOT,"%02x",b&0xff));
        return out.toString();
    }
}
