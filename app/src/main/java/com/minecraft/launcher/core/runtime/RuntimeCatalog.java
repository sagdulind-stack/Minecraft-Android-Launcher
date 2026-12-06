package com.minecraft.launcher.core.runtime;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Runtime metadata only. Actual runtime packages must be separately audited and downloaded. */
public final class RuntimeCatalog {
    public static final class RuntimeTarget {
        public final int javaMajor;
        public final String abi;
        public final String platform;
        public RuntimeTarget(int major,String abi,String platform){this.javaMajor=major;this.abi=abi;this.platform=platform;}
    }
    private RuntimeCatalog() {}
    public static List<RuntimeTarget> supportedTargets() {
        return Collections.unmodifiableList(Arrays.asList(
            new RuntimeTarget(17,"arm64-v8a","Android/Bionic"),
            new RuntimeTarget(21,"arm64-v8a","Android/Bionic"),
            new RuntimeTarget(25,"arm64-v8a","Android/Bionic"),
            new RuntimeTarget(17,"x86_64","Android/Bionic"),
            new RuntimeTarget(21,"x86_64","Android/Bionic")
        ));
    }
}
