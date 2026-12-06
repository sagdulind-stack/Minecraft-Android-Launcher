package com.minecraft.launcher.core.server;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Low-level process supervisor contract for an installed Android/Bionic Java runtime.
 * Production use still requires a foreground service and lifecycle recovery.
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
        if (!EulaManager.isAccepted(workingDirectory))
            throw new SecurityException("The user must explicitly accept the Minecraft EULA before starting this server.");
        if (maxMemory == null || !maxMemory.matches("[0-9]+[MG]"))
            throw new IllegalArgumentException("Memory value must look like 512M or 2G");

        File logs = new File(workingDirectory, "logs");
        if (!logs.exists() && !logs.mkdirs()) throw new IOException("Cannot create logs folder");
        File logFile = new File(logs, "latest.log");
        ProcessBuilder builder = new ProcessBuilder(javaExecutable.getAbsolutePath(),
                "-Xms128M", "-Xmx" + maxMemory, "-jar", serverJar.getAbsolutePath(), "nogui");
        builder.directory(workingDirectory);
        builder.redirectErrorStream(true);
        builder.redirectOutput(ProcessBuilder.Redirect.appendTo(logFile));
        Process process = builder.start();
        processes.put(profile.id, process);
    }

    public synchronized boolean isRunning(String profileId) {
        Process process = processes.get(profileId);
        if (process == null) return false;
        if (!process.isAlive()) processes.remove(profileId);
        return process.isAlive();
    }

    public synchronized void stop(String profileId) {
        Process process = processes.get(profileId);
        if (process == null) return;
        process.destroy();
        processes.remove(profileId);
    }
}
