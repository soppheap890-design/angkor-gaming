package com.angkor.game;

import android.app.ActivityManager;
import android.content.Context;

/**
 * Monitors real device RAM usage via ActivityManager.MemoryInfo.
 */
public class RamMonitor {

    public static class RamSnapshot {
        public final long totalBytes;
        public final long availBytes;
        public final long usedBytes;
        public final int usagePercent;
        public final boolean lowMemory;

        public RamSnapshot(long totalBytes, long availBytes, boolean lowMemory) {
            this.totalBytes = Math.max(1L, totalBytes);
            this.availBytes = Math.max(0L, Math.min(availBytes, this.totalBytes));
            this.usedBytes = this.totalBytes - this.availBytes;
            this.usagePercent = (int) Math.round((this.usedBytes * 100.0) / this.totalBytes);
            this.lowMemory = lowMemory;
        }

        public String getTotalGb() {
            return formatGb(totalBytes);
        }

        public String getUsedGb() {
            return formatGb(usedBytes);
        }

        public String getAvailGb() {
            return formatGb(availBytes);
        }

        private static String formatGb(long bytes) {
            double gb = bytes / (1024.0 * 1024.0 * 1024.0);
            return String.format(java.util.Locale.US, "%.2f GB", gb);
        }
    }

    private final ActivityManager activityManager;
    private int lastUsagePercent = 0;

    public RamMonitor(Context context) {
        this.activityManager = (ActivityManager) context.getApplicationContext()
                .getSystemService(Context.ACTIVITY_SERVICE);
    }

    public RamSnapshot sample() {
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        if (activityManager != null) {
            activityManager.getMemoryInfo(info);
        }
        RamSnapshot snap = new RamSnapshot(info.totalMem, info.availMem, info.lowMemory);
        lastUsagePercent = snap.usagePercent;
        return snap;
    }

    public int getLastUsagePercent() {
        return lastUsagePercent;
    }
}
