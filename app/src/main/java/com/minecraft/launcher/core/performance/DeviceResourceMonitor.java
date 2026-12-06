package com.minecraft.launcher.core.performance;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.PowerManager;
import java.io.RandomAccessFile;

/** Best-effort device telemetry. Some manufacturers restrict or omit thermal/CPU readings. */
public final class DeviceResourceMonitor {
    public static final class Snapshot {
        public final long availableRamBytes;
        public final long totalRamBytes;
        public final double cpuBusyPercent;
        public final int thermalStatus;
        public Snapshot(long a,long t,double c,int h){availableRamBytes=a;totalRamBytes=t;cpuBusyPercent=c;thermalStatus=h;}
    }

    private DeviceResourceMonitor() {}

    public static Snapshot read(Context context) {
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        ((ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(memory);
        long total = Build.VERSION.SDK_INT >= 16 ? memory.totalMem : -1;
        int thermal = 0;
        if (Build.VERSION.SDK_INT >= 29) {
            PowerManager power=(PowerManager)context.getSystemService(Context.POWER_SERVICE);
            thermal=power.getCurrentThermalStatus();
        }
        return new Snapshot(memory.availMem,total,readCpuBusyPercent(),thermal);
    }

    private static double readCpuBusyPercent() {
        try {
            long[] first=cpuTimes();
            Thread.sleep(250);
            long[] second=cpuTimes();
            long total=(second[0]-first[0]);
            long idle=(second[1]-first[1]);
            if(total<=0) return -1;
            return Math.max(0,Math.min(100.0,100.0*(total-idle)/total));
        } catch(Exception e){return -1;}
    }

    private static long[] cpuTimes() throws Exception {
        try(RandomAccessFile file=new RandomAccessFile("/proc/stat","r")) {
            String[] parts=file.readLine().trim().split("\\s+");
            long total=0; for(int i=1;i<parts.length;i++) total+=Long.parseLong(parts[i]);
            long idle=Long.parseLong(parts[4]);
            return new long[]{total,idle};
        }
    }
}
