package com.angkor.game;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.TrafficStats;
import android.os.SystemClock;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Monitors live network transport type, TrafficStats throughput, and TCP ping latency.
 */
public class NetworkMonitor {

    public static class NetworkSnapshot {
        public final boolean connected;
        public final String transportType;
        public final double downloadKbps;
        public final double uploadKbps;
        public final int pingMs;
        public final String qualityLabel;

        public NetworkSnapshot(boolean connected, String transportType,
                               double downloadKbps, double uploadKbps,
                               int pingMs, String qualityLabel) {
            this.connected = connected;
            this.transportType = transportType;
            this.downloadKbps = downloadKbps;
            this.uploadKbps = uploadKbps;
            this.pingMs = pingMs;
            this.qualityLabel = qualityLabel;
        }

        public static String formatSpeed(double kbps) {
            if (kbps >= 1024.0) {
                return String.format(Locale.US, "%.2f MB/s", kbps / 1024.0);
            }
            return String.format(Locale.US, "%.1f KB/s", Math.max(0.0, kbps));
        }
    }

    private final ConnectivityManager cm;
    private long prevRxBytes = TrafficStats.UNSUPPORTED;
    private long prevTxBytes = TrafficStats.UNSUPPORTED;
    private long prevTimeMs = 0L;

    private final ExecutorService pingExecutor = Executors.newSingleThreadExecutor();
    private final AtomicInteger lastPingMs = new AtomicInteger(-1);
    private volatile boolean pingInFlight = false;
    private long lastPingStartMs = 0L;

    public NetworkMonitor(Context context) {
        this.cm = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        this.prevRxBytes = TrafficStats.getTotalRxBytes();
        this.prevTxBytes = TrafficStats.getTotalTxBytes();
        this.prevTimeMs = SystemClock.elapsedRealtime();
    }

    public NetworkSnapshot sample() {
        boolean connected = false;
        String transport = "OFFLINE";

        if (cm != null) {
            Network active = cm.getActiveNetwork();
            if (active != null) {
                NetworkCapabilities caps = cm.getNetworkCapabilities(active);
                if (caps != null) {
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        transport = "Wi-Fi";
                        connected = true;
                    } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                        transport = "Mobile Data";
                        connected = true;
                    } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                        transport = "Ethernet";
                        connected = true;
                    } else if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                        transport = "Active";
                        connected = true;
                    }
                }
            }
        }

        long nowMs = SystemClock.elapsedRealtime();
        long rx = TrafficStats.getTotalRxBytes();
        long tx = TrafficStats.getTotalTxBytes();
        double downKbps = 0.0;
        double upKbps = 0.0;

        if (prevTimeMs > 0 && rx != TrafficStats.UNSUPPORTED && prevRxBytes != TrafficStats.UNSUPPORTED) {
            long dtMs = Math.max(200L, nowMs - prevTimeMs);
            long dRx = Math.max(0L, rx - prevRxBytes);
            long dTx = Math.max(0L, tx - prevTxBytes);
            downKbps = (dRx / 1024.0) / (dtMs / 1000.0);
            upKbps = (dTx / 1024.0) / (dtMs / 1000.0);
        }
        prevRxBytes = rx;
        prevTxBytes = tx;
        prevTimeMs = nowMs;

        if (connected && !pingInFlight && (nowMs - lastPingStartMs) > 3000L) {
            measurePingAsync();
        } else if (!connected) {
            lastPingMs.set(-1);
        }

        int ping = lastPingMs.get();
        String quality;
        if (!connected) {
            quality = "OFFLINE";
        } else if (ping < 0) {
            quality = "MEASURING";
        } else if (ping <= 45) {
            quality = "EXCELLENT";
        } else if (ping <= 90) {
            quality = "GOOD";
        } else if (ping <= 160) {
            quality = "FAIR";
        } else {
            quality = "HIGH PING";
        }

        return new NetworkSnapshot(connected, transport, downKbps, upKbps, ping, quality);
    }

    private void measurePingAsync() {
        pingInFlight = true;
        lastPingStartMs = SystemClock.elapsedRealtime();
        pingExecutor.execute(new Runnable() {
            @Override
            public void run() {
                int rtt = measureTcpConnect("1.1.1.1", 443, 1500);
                if (rtt < 0) {
                    rtt = measureTcpConnect("8.8.8.8", 53, 1500);
                }
                lastPingMs.set(rtt);
                pingInFlight = false;
            }
        });
    }

    private int measureTcpConnect(String host, int port, int timeoutMs) {
        Socket socket = null;
        try {
            socket = new Socket();
            long start = SystemClock.elapsedRealtime();
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return (int) (SystemClock.elapsedRealtime() - start);
        } catch (Exception e) {
            return -1;
        } finally {
            try {
                if (socket != null) socket.close();
            } catch (Exception ignored) {
            }
        }
    }

    public void shutdown() {
        pingExecutor.shutdownNow();
    }
}
