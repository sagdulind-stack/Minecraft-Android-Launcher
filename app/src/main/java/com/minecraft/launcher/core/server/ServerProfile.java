package com.minecraft.launcher.core.server;

/** Immutable metadata for an isolated server installation. */
public final class ServerProfile {
    public final String id;
    public final String name;
    public final String engineId;
    public final String minecraftVersion;
    public final String dataDirectory;

    public ServerProfile(String id, String name, String engineId,
                         String minecraftVersion, String dataDirectory) {
        this.id = id;
        this.name = name;
        this.engineId = engineId;
        this.minecraftVersion = minecraftVersion;
        this.dataDirectory = dataDirectory;
    }
}
