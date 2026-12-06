package com.minecraft.launcher.core.performance;

/**
 * Initial admission-control rule. Real device measurements and per-engine memory
 * estimates must replace static assumptions before this is used to launch processes.
 */
public final class LaunchAdmissionPolicy {
    public static final class Snapshot {
        public final long availableMemoryBytes;
        public final int runningServers;
        public final boolean thermalSevere;

        public Snapshot(long availableMemoryBytes, int runningServers, boolean thermalSevere) {
            this.availableMemoryBytes = availableMemoryBytes;
            this.runningServers = runningServers;
            this.thermalSevere = thermalSevere;
        }
    }

    private LaunchAdmissionPolicy() {}

    public static boolean mayStartAnotherServer(Snapshot snapshot, long estimatedRequiredBytes,
                                                 int configuredMaximumServers) {
        if (snapshot == null || snapshot.thermalSevere) return false;
        if (snapshot.runningServers >= configuredMaximumServers) return false;
        return snapshot.availableMemoryBytes >= estimatedRequiredBytes;
    }
}
