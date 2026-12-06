package com.minecraft.launcher.core.server;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** Explicit user consent gate for Mojang's Java server EULA. */
public final class EulaManager {
    private EulaManager() {}

    public static boolean isAccepted(File serverDirectory) {
        File file=new File(serverDirectory,"eula.txt");
        if(!file.isFile()) return false;
        try {
            String text=new String(java.nio.file.Files.readAllBytes(file.toPath()),StandardCharsets.UTF_8);
            for(String line:text.split("\\r?\\n"))
                if(line.trim().equalsIgnoreCase("eula=true")) return true;
        } catch(Exception ignored) { }
        return false;
    }

    public static void recordConsent(File serverDirectory, boolean userExplicitlyAgreed) throws Exception {
        if(!userExplicitlyAgreed) throw new SecurityException("Explicit EULA consent is required");
        if(!serverDirectory.exists() && !serverDirectory.mkdirs())
            throw new IllegalStateException("Cannot create server directory");
        File file=new File(serverDirectory,"eula.txt");
        try(FileOutputStream out=new FileOutputStream(file,false)) {
            out.write("# Accepted by the user in Minecraft Android Launcher.\neula=true\n".getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
    }
}
