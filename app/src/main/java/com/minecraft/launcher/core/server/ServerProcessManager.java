package com.minecraft.launcher.core.server;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Process supervisor contract for a compatible, installed Android runtime.
 * It deliberately does not guess a Java executable or start an unverified JAR.
 */
public final class ServerProcessManager {
    private final ConcurrentHashMap<String, Process> processes = new ConcurrentHashMap<>();

    public synchronized void start(ServerProfile profile, File javaExecutable, File serverJar,
                                   File workingDirectory, String maxMemory) throws IOException {
        if (processes.containsKey(profile.id) && processes.get(profile.id).isAlive())
            throw new IllegalStateException("Server is already running");
        if (javaExecutable == null || !javaExecutable.isFile() || !javaExecutable.canExecute())
            throw new IllegalStateException("Compatible Java runtime is not installed");
        if (serverJar == null || !serverJar.isFile())
            throw new IllegalStateException("Server JAR is not installed");
        if (workingDirectory == null || !workingDirectory.isDirectory())
            throw new IllegalStateException("Server directory is missing");
        if (maxMemory == null || !maxMemory.matches("[0-9]+[MG]"))
            throw new IllegalArgumentException("Memory value must look like 512M or 2G");
        ProcessBuilder builder = new ProcessBuilder(javaExecutable.getAbsolutePath(),
                "-Xms256M", "-Xmx" + maxMemory, "-jar", serverJar.getAbsolutePath(), "nogui");
        builder.directory(workingDirectory);
        builder.redirectErrorStream(true);
        processes.put(profile.id, builder.start());
    }

    public synchronized boolean isRunning(String profileId) {
        Process process=processes.get(profileId);
        return process!=null && process.isAlive();
    }

    public synchronized void stop(String profileId) {
        Process process=processes.get(profileId);
        if(process==null) return;
        process.destroy();
        processes.remove(profileId);
    }
}
