package com.minecraft.launcher.core.runtime;

import android.os.Build;
import com.minecraft.launcher.core.architecture.DeviceArchitecture;

/** Conservative Java-runtime selection hints; this does not install a runtime. */
public final class RuntimeCompatibility {
    public static final class Result {
        public final boolean supportedByAbi;
        public final int recommendedJava;
        public final String explanation;
        Result(boolean supported, int java, String text) {
            supportedByAbi = supported; recommendedJava = java; explanation = text;
        }
    }

    private RuntimeCompatibility() {}

    public static Result assess(String minecraftVersion, int requiredJavaMajor) {
        String abi = DeviceArchitecture.primaryAbi();
        boolean is64 = "arm64-v8a".equals(abi) || "x86_64".equals(abi);
        if (!DeviceArchitecture.isKnownAbi(abi))
            return new Result(false, requiredJavaMajor, "Неизвестная архитектура: " + abi);
        if (!is64 && requiredJavaMajor >= 21)
            return new Result(false, requiredJavaMajor,
                    "Для этой версии требуется современная Java; доступность подходящего 32-битного Android runtime не подтверждена.");
        if (Build.VERSION.SDK_INT < 26)
            return new Result(false, requiredJavaMajor, "Требуется Android API 26 или новее.");
        return new Result(true, requiredJavaMajor,
                "ABI " + abi + ". Нужен Android/Bionic runtime Java " + requiredJavaMajor
                        + "; совместимость конкретной сборки runtime должна быть проверена.");
    }
}
