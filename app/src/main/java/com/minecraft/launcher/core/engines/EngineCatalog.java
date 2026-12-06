package com.minecraft.launcher.core.engines;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class EngineCatalog {
    public enum Edition { JAVA, BEDROCK_COMPATIBLE }

    public static final class Engine {
        public final String id;
        public final String displayName;
        public final Edition edition;
        public final String sourcePolicy;

        public Engine(String id, String displayName, Edition edition, String sourcePolicy) {
            this.id = id;
            this.displayName = displayName;
            this.edition = edition;
            this.sourcePolicy = sourcePolicy;
        }
    }

    private EngineCatalog() {}

    public static List<Engine> all() {
        return Collections.unmodifiableList(Arrays.asList(
            new Engine("vanilla", "Vanilla", Edition.JAVA, "Official Minecraft distribution"),
            new Engine("spigot", "Spigot / Bukkit", Edition.JAVA, "Official project distribution"),
            new Engine("paper", "Paper", Edition.JAVA, "Official PaperMC project downloads"),
            new Engine("purpur", "Purpur", Edition.JAVA, "Official Purpur API"),
            new Engine("folia", "Folia", Edition.JAVA, "Official PaperMC project downloads"),
            new Engine("fabric", "Fabric", Edition.JAVA, "Official Fabric metadata"),
            new Engine("forge", "Forge", Edition.JAVA, "Official Forge Maven"),
            new Engine("neoforge", "NeoForge", Edition.JAVA, "Official NeoForge Maven"),
            new Engine("quilt", "Quilt", Edition.JAVA, "Official Quilt metadata"),
            new Engine("powernukkitx", "PowerNukkitX", Edition.BEDROCK_COMPATIBLE, "Official project releases")
        ));
    }
}
