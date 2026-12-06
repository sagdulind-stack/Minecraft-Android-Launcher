package com.minecraft.launcher.core.architecture;

import android.os.Build;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Runtime device ABI detection. The primary ABI must be checked again on every app launch. */
public final class DeviceArchitecture {
    private DeviceArchitecture() {}

    public static List<String> supportedAbis() {
        if (Build.VERSION.SDK_INT >= 21) return Arrays.asList(Build.SUPPORTED_ABIS);
        return Collections.singletonList(Build.CPU_ABI);
    }

    public static String primaryAbi() {
        List<String> abis = supportedAbis();
        return abis.isEmpty() ? "unknown" : abis.get(0);
    }

    public static boolean isKnownAbi(String abi) {
        return "arm64-v8a".equals(abi) || "armeabi-v7a".equals(abi)
                || "x86_64".equals(abi) || "x86".equals(abi);
    }
}
