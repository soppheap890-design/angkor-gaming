package com.angkor.game;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * Provides real storage stats, device specs, and honest Android-compliant optimization actions.
 */
public class PerformanceManager {

    public static class StorageSnapshot {
        public final long totalBytes;
        public final long freeBytes;
        public final long usedBytes;
        public final int usagePercent;

        public StorageSnapshot(long totalBytes, long freeBytes) {
            this.totalBytes = Math.max(1L, totalBytes);
            this.freeBytes = Math.max(0L, Math.min(freeBytes, this.totalBytes));
            this.usedBytes = this.totalBytes - this.freeBytes;
            this.usagePercent = (int) Math.round((this.usedBytes * 100.0) / this.totalBytes);
        }

        public String getSummary() {
            double usedGb = usedBytes / (1024.0 * 1024.0 * 1024.0);
            double totalGb = totalBytes / (1024.0 * 1024.0 * 1024.0);
            return String.format(Locale.US, "%.1f / %.1f GB", usedGb, totalGb);
        }
    }

    public static class BoostReport {
        public final long freedRamBytes;
        public final int ramBeforePct;
        public final int ramAfterPct;
        public final int backgroundRequests;
        public final long clearedCacheBytes;
        public final boolean thermalWarning;
        public final String summaryText;

        public BoostReport(long freedRamBytes, int ramBeforePct, int ramAfterPct,
                           int backgroundRequests, long clearedCacheBytes,
                           boolean thermalWarning, String summaryText) {
            this.freedRamBytes = freedRamBytes;
            this.ramBeforePct = ramBeforePct;
            this.ramAfterPct = ramAfterPct;
            this.backgroundRequests = backgroundRequests;
            this.clearedCacheBytes = clearedCacheBytes;
            this.thermalWarning = thermalWarning;
            this.summaryText = summaryText;
        }
    }

    private final Context appContext;
    private final RamMonitor ramMonitor;
    private final TemperatureMonitor tempMonitor;
    private final SettingsManager settingsManager;

    public PerformanceManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.ramMonitor = new RamMonitor(appContext);
        this.tempMonitor = new TemperatureMonitor(appContext);
        this.settingsManager = new SettingsManager(appContext);
    }

    public StorageSnapshot getStorageSnapshot() {
        try {
            File path = Environment.getDataDirectory();
            StatFs stat = new StatFs(path.getPath());
            long total = stat.getTotalBytes();
            long avail = stat.getAvailableBytes();
            return new StorageSnapshot(total, avail);
        } catch (Exception e) {
            return new StorageSnapshot(1L, 0L);
        }
    }

    public String getDeviceInfoFormatted() {
        StorageSnapshot storage = getStorageSnapshot();
        RamMonitor.RamSnapshot ram = ramMonitor.sample();
        TemperatureMonitor.TempSnapshot temp = tempMonitor.sample();
        String abi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0)
                ? Build.SUPPORTED_ABIS[0] : "unknown";
        String soc = Build.HARDWARE;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && Build.SOC_MODEL != null
                && !Build.SOC_MODEL.equalsIgnoreCase("unknown")) {
            soc = Build.SOC_MODEL;
        }

        return "Manufacturer: " + Build.MANUFACTURER + "\n"
                + "Model: " + Build.MODEL + "\n"
                + "Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "SoC / Hardware: " + soc + "\n"
                + "Architecture: " + abi + "\n"
                + "CPU Cores: " + Runtime.getRuntime().availableProcessors() + "\n"
                + "Total RAM: " + ram.getTotalGb() + "\n"
                + "Available RAM: " + ram.getAvailGb() + "\n"
                + "Storage: " + storage.getSummary() + " (" + storage.usagePercent + "%)\n"
                + "Battery: " + temp.batteryLevel + "% • " + String.format(Locale.US, "%.1f°C", temp.temperatureC)
                + (temp.charging ? " (Charging)" : "") + "\n"
                + "Thermal Status: " + temp.thermalStatusLabel;
    }

    /**
     * Executes only real, Android-permitted optimizations.
     * Does NOT simulate CPU/GPU clock overrides or fake FPS gains.
     */
    public BoostReport runBoost() {
        RamMonitor.RamSnapshot before = ramMonitor.sample();
        TemperatureMonitor.TempSnapshot temp = tempMonitor.sample();

        // 1. Clear this app's own temporary cache files
        long clearedCache = clearDirBytes(appContext.getCacheDir());

        // 2. Ask ActivityManager to release non-critical background processes where permitted
        int killedRequests = 0;
        try {
            ActivityManager am = (ActivityManager) appContext.getSystemService(Context.ACTIVITY_SERVICE);
            PackageManager pm = appContext.getPackageManager();
            if (am != null) {
                List<ActivityManager.RunningAppProcessInfo> procs = am.getRunningAppProcesses();
                if (procs != null) {
                    String myPkg = appContext.getPackageName();
                    for (ActivityManager.RunningAppProcessInfo proc : procs) {
                        if (proc.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
                                && proc.pkgList != null) {
                            for (String pkg : proc.pkgList) {
                                if (!pkg.equals(myPkg) && !isSystemPackage(pm, pkg)) {
                                    am.killBackgroundProcesses(pkg);
                                    killedRequests++;
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }

        // 3. Request JVM garbage collection hint
        System.gc();
        try {
            Thread.sleep(220);
        } catch (InterruptedException ignored) {
        }

        RamMonitor.RamSnapshot after = ramMonitor.sample();
        long freed = Math.max(0L, after.availBytes - before.availBytes);
        settingsManager.setLastBoostMs(System.currentTimeMillis());

        StringBuilder sb = new StringBuilder();
        sb.append("• RAM Usage: ").append(before.usagePercent).append("% → ").append(after.usagePercent).append("%\n");
        sb.append("• Memory Reclaimed: ").append(formatBytes(freed)).append("\n");
        sb.append("• App Cache Cleared: ").append(formatBytes(clearedCache)).append("\n");
        sb.append("• Background Release Requests: ").append(killedRequests).append("\n");
        sb.append("• Battery Temp: ").append(String.format(Locale.US, "%.1f°C", temp.temperatureC))
                .append(" (").append(temp.thermalStatusLabel).append(")\n\n");

        if (temp.isHighThermal) {
            sb.append("⚠ High temperature detected. Remove phone case or pause charging for steadier frame pacing.\n\n");
        }
        sb.append("System Privileges Notice:\n");
        sb.append("• CPU/GPU frequency control & kernel governors require root/OEM privileges.\n");
        sb.append("• Android restricts force-stopping other apps; use Game Mode shortcuts to silence notifications and free resources.");

        return new BoostReport(freed, before.usagePercent, after.usagePercent,
                killedRequests, clearedCache, temp.isHighThermal, sb.toString());
    }

    public int calculateHealthScore(int cpuPct, int ramPct, float tempC) {
        int score = 100;
        if (cpuPct > 40) score -= Math.round((cpuPct - 40) * 0.45f);
        if (ramPct > 50) score -= Math.round((ramPct - 50) * 0.55f);
        if (tempC > 38f) score -= Math.round((tempC - 38f) * 3.0f);
        return Math.max(25, Math.min(100, score));
    }

    private boolean isSystemPackage(PackageManager pm, String pkg) {
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            return (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        } catch (Exception e) {
            return true;
        }
    }

    private long clearDirBytes(File dir) {
        if (dir == null || !dir.exists()) return 0L;
        long bytes = 0L;
        File[] children = dir.listFiles();
        if (children == null) return 0L;
        for (File child : children) {
            if (child.isDirectory()) {
                bytes += clearDirBytes(child);
                child.delete();
            } else {
                long len = child.length();
                if (child.delete()) {
                    bytes += len;
                }
            }
        }
        return bytes;
    }

    private String formatBytes(long bytes) {
        if (bytes >= 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        } else if (bytes >= 1024L) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        }
        return bytes + " B";
    }
}
