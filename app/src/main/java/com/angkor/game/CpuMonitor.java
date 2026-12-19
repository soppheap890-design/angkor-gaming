package com.angkor.game;

import android.os.Build;
import android.os.Process;
import android.os.SystemClock;
import android.text.TextUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Monitors CPU utilization using public kernel interfaces where accessible
 * (/proc/stat -> cpufreq scaling ratio -> process CPU fallback) with explicit source labeling.
 */
public class CpuMonitor {

    private long prevTotal = -1L;
    private long prevIdle = -1L;
    private long prevProcCpuMs = -1L;
    private long prevWallMs = -1L;
    private String lastSource = "CPU Freq";
    private int lastUsage = 0;

    public static class CpuSnapshot {
        public final int usagePercent;
        public final int coreCount;
        public final String primaryAbi;
        public final String hardwareName;
        public final String sourceLabel;
        public final List<Integer> coreFreqMhz;

        public CpuSnapshot(int usagePercent, int coreCount, String primaryAbi,
                           String hardwareName, String sourceLabel, List<Integer> coreFreqMhz) {
            this.usagePercent = usagePercent;
            this.coreCount = coreCount;
            this.primaryAbi = primaryAbi;
            this.hardwareName = hardwareName;
            this.sourceLabel = sourceLabel;
            this.coreFreqMhz = coreFreqMhz;
        }
    }

    public CpuSnapshot sample() {
        int cores = Math.max(1, Runtime.getRuntime().availableProcessors());
        Integer usage = readProcStatUsage();
        if (usage != null) {
            lastSource = "/proc/stat";
        } else {
            usage = readCpuFreqUtilization(cores);
            if (usage != null) {
                lastSource = "cpufreq scaling";
            } else {
                usage = readProcessCpuFallback(cores);
                lastSource = "App CPU delta";
            }
        }
        lastUsage = Math.max(0, Math.min(100, usage));

        String abi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0)
                ? Build.SUPPORTED_ABIS[0] : "unknown";
        String hw = !TextUtils.isEmpty(Build.HARDWARE) ? Build.HARDWARE : Build.BOARD;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !TextUtils.isEmpty(Build.SOC_MODEL)
                && !"unknown".equalsIgnoreCase(Build.SOC_MODEL)) {
            hw = Build.SOC_MODEL;
        }

        List<Integer> freqs = readCoreFrequenciesMhz(cores);
        return new CpuSnapshot(lastUsage, cores, abi, hw, lastSource, freqs);
    }

    public int getLastUsage() {
        return lastUsage;
    }

    private Integer readProcStatUsage() {
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader("/proc/stat"));
            String line = reader.readLine();
            if (line == null || !line.startsWith("cpu ")) return null;
            String[] toks = line.trim().split("\\s+");
            if (toks.length < 5) return null;

            long user = Long.parseLong(toks[1]);
            long nice = Long.parseLong(toks[2]);
            long system = Long.parseLong(toks[3]);
            long idle = Long.parseLong(toks[4]);
            long iowait = toks.length > 5 ? Long.parseLong(toks[5]) : 0;
            long irq = toks.length > 6 ? Long.parseLong(toks[6]) : 0;
            long softirq = toks.length > 7 ? Long.parseLong(toks[7]) : 0;

            long total = user + nice + system + idle + iowait + irq + softirq;
            long idleAll = idle + iowait;

            if (prevTotal < 0) {
                prevTotal = total;
                prevIdle = idleAll;
                return null;
            }
            long totalDiff = total - prevTotal;
            long idleDiff = idleAll - prevIdle;
            prevTotal = total;
            prevIdle = idleAll;

            if (totalDiff <= 0) return lastUsage;
            return (int) Math.round(((totalDiff - idleDiff) * 100.0) / totalDiff);
        } catch (Exception e) {
            return null;
        } finally {
            try {
                if (reader != null) reader.close();
            } catch (Exception ignored) {
            }
        }
    }

    private Integer readCpuFreqUtilization(int cores) {
        int measured = 0;
        double sumRatio = 0.0;
        for (int i = 0; i < cores; i++) {
            Long cur = readLongFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_cur_freq");
            Long max = readLongFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/cpuinfo_max_freq");
            Long min = readLongFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/cpuinfo_min_freq");
            if (cur != null && max != null && max > 0) {
                long lo = (min != null && min < max) ? min : 0;
                double ratio = (double) (cur - lo) / (double) (max - lo);
                sumRatio += Math.max(0.05, Math.min(1.0, ratio));
                measured++;
            }
        }
        if (measured == 0) return null;
        return (int) Math.round((sumRatio / measured) * 100.0);
    }

    private int readProcessCpuFallback(int cores) {
        long nowCpu = Process.getElapsedCpuTime();
        long nowWall = SystemClock.elapsedRealtime();
        if (prevProcCpuMs < 0 || prevWallMs < 0) {
            prevProcCpuMs = nowCpu;
            prevWallMs = nowWall;
            return 12;
        }
        long cpuDelta = Math.max(0, nowCpu - prevProcCpuMs);
        long wallDelta = Math.max(1, nowWall - prevWallMs);
        prevProcCpuMs = nowCpu;
        prevWallMs = nowWall;

        double pct = (cpuDelta * 100.0) / (wallDelta * cores);
        return (int) Math.round(Math.max(1.0, Math.min(100.0, pct)));
    }

    private List<Integer> readCoreFrequenciesMhz(int cores) {
        List<Integer> list = new ArrayList<>();
        int maxShown = Math.min(cores, 8);
        for (int i = 0; i < maxShown; i++) {
            Long cur = readLongFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_cur_freq");
            if (cur != null && cur > 0) {
                list.add((int) (cur / 1000L));
            } else {
                list.add(0);
            }
        }
        return list;
    }

    private Long readLongFile(String path) {
        BufferedReader br = null;
        try {
            File f = new File(path);
            if (!f.exists() || !f.canRead()) return null;
            br = new BufferedReader(new FileReader(f));
            String s = br.readLine();
            if (s == null) return null;
            return Long.parseLong(s.trim());
        } catch (Exception e) {
            return null;
        } finally {
            try {
                if (br != null) br.close();
            } catch (Exception ignored) {
            }
        }
    }
}
