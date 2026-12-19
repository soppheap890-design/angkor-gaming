package com.angkor.game;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main gaming dashboard featuring 3D Angkor Wat centerpiece, circular performance gauges
 * (System Score, CPU, RAM), live network ping/speed strip, and 10 gaming tools.
 */
public class HomeFragment extends Fragment {

    private NeonParticleView particleView;
    private CircularGaugeView gaugeView;
    private CircularGaugeView gaugeCpu;
    private CircularGaugeView gaugeRam;

    private TextView tvOnlineStatus;
    private TextView tvGamingModeStatus;
    private TextView tvFps;
    private TextView tvTemp;
    private TextView tvThermalStatus;
    private TextView tvBoostLabel;
    private ProgressBar pbBoostProgress;
    private View btnBoost;

    private TextView tvPing;
    private TextView tvDown;
    private TextView tvUp;
    private TextView tvNetType;
    private TextView tvBatteryMini;
    private TextView tvCpuSourceTag;
    private TextView tvRamDetailTag;

    private TextView tvCpu;
    private ProgressBar pbCpu;
    private TextView tvRam;
    private ProgressBar pbRam;
    private TextView tvBattery;
    private ProgressBar pbBattery;
    private TextView tvPerfTemp;
    private TextView tvStoragePct;
    private ProgressBar pbStorage;
    private TextView tvStorageDetail;
    private TextView tvSource;

    private SettingsManager settings;
    private FpsMonitor fpsMonitor;
    private CpuMonitor cpuMonitor;
    private RamMonitor ramMonitor;
    private NetworkMonitor networkMonitor;
    private TemperatureMonitor tempMonitor;
    private PerformanceManager perfManager;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean boosting = false;
    private String lastAlertSummary = "All sensors normal.";

    private final Runnable telemetryTick = new Runnable() {
        @Override
        public void run() {
            if (!isAdded()) return;
            refreshTelemetry();
            handler.postDelayed(this, 1200);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        settings = new SettingsManager(requireContext());
        fpsMonitor = new FpsMonitor(requireContext());
        cpuMonitor = new CpuMonitor();
        ramMonitor = new RamMonitor(requireContext());
        networkMonitor = new NetworkMonitor(requireContext());
        tempMonitor = new TemperatureMonitor(requireContext());
        perfManager = new PerformanceManager(requireContext());

        View header = view.findViewById(R.id.home_header);
        ViewCompat.setOnApplyWindowInsetsListener(view, new OnApplyWindowInsetsListener() {
            @NonNull
            @Override
            public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                header.setPadding(
                        header.getPaddingLeft(),
                        bars.top + NavHelper.dpToPx(v, 8),
                        header.getPaddingRight(),
                        header.getPaddingBottom()
                );
                return insets;
            }
        });

        particleView = view.findViewById(R.id.particle_view);
        gaugeView = view.findViewById(R.id.gauge_performance);
        gaugeCpu = view.findViewById(R.id.gauge_cpu);
        gaugeRam = view.findViewById(R.id.gauge_ram);
        gaugeCpu.setAccentColor(0xFFFF2020, 0xFF8B0000);
        gaugeCpu.setValueSuffix("%");
        gaugeRam.setAccentColor(0xFF38BDF8, 0xFF0369A1);
        gaugeRam.setValueSuffix("%");

        tvOnlineStatus = view.findViewById(R.id.tv_online_status);
        tvGamingModeStatus = view.findViewById(R.id.tv_gaming_mode_status);
        tvFps = view.findViewById(R.id.tv_home_fps);
        tvTemp = view.findViewById(R.id.tv_home_temp);
        tvThermalStatus = view.findViewById(R.id.tv_home_thermal_status);
        tvBoostLabel = view.findViewById(R.id.tv_boost_label);
        pbBoostProgress = view.findViewById(R.id.pb_boost_progress);
        btnBoost = view.findViewById(R.id.btn_boost_gaming);

        tvPing = view.findViewById(R.id.tv_home_ping);
        tvDown = view.findViewById(R.id.tv_home_down);
        tvUp = view.findViewById(R.id.tv_home_up);
        tvNetType = view.findViewById(R.id.tv_home_net_type);
        tvBatteryMini = view.findViewById(R.id.tv_home_battery_mini);
        tvCpuSourceTag = view.findViewById(R.id.tv_cpu_source_tag);
        tvRamDetailTag = view.findViewById(R.id.tv_ram_detail_tag);

        tvCpu = view.findViewById(R.id.tv_perf_cpu);
        pbCpu = view.findViewById(R.id.pb_perf_cpu);
        tvRam = view.findViewById(R.id.tv_perf_ram);
        pbRam = view.findViewById(R.id.pb_perf_ram);
        tvBattery = view.findViewById(R.id.tv_perf_battery);
        pbBattery = view.findViewById(R.id.pb_perf_battery);
        tvPerfTemp = view.findViewById(R.id.tv_perf_temp);
        tvStoragePct = view.findViewById(R.id.tv_perf_storage_pct);
        pbStorage = view.findViewById(R.id.pb_perf_storage);
        tvStorageDetail = view.findViewById(R.id.tv_perf_storage_detail);
        tvSource = view.findViewById(R.id.tv_perf_source);

        ImageButton btnNotif = view.findViewById(R.id.btn_header_notifications);
        ImageButton btnSettings = view.findViewById(R.id.btn_header_settings);

        btnNotif.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.triggerFeedback(v, settings);
                showTelemetryAlertsDialog();
            }
        });
        btnSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.triggerFeedback(v, settings);
                startActivity(new Intent(requireContext(), SettingsActivity.class));
            }
        });
        btnBoost.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.triggerFeedback(v, settings);
                runBoostOptimization();
            }
        });
        view.findViewById(R.id.card_home_cpu_gauge).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openMonitorTab(MonitorActivity.TAB_CPU);
            }
        });
        view.findViewById(R.id.card_home_ram_gauge).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openMonitorTab(MonitorActivity.TAB_RAM);
            }
        });

        fpsMonitor.setListener(new FpsMonitor.FpsListener() {
            @Override
            public void onFpsUpdated(int currentFps, float targetRefreshRate) {
                if (isAdded() && tvFps != null) {
                    tvFps.setText(String.valueOf(currentFps));
                }
            }
        });

        populateToolsGrid((GridLayout) view.findViewById(R.id.grid_home_tools));
        refreshTelemetry();
    }

    private void showTelemetryAlertsDialog() {
        new AlertDialog.Builder(requireContext(), R.style.AngkorDialogTheme)
                .setTitle("DEVICE ALERTS & STATUS")
                .setMessage(lastAlertSummary)
                .setPositiveButton(R.string.btn_close, null)
                .setNeutralButton("APP CACHE", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        openAppCacheSettings();
                    }
                })
                .show();
    }

    private void openAppCacheSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + requireContext().getPackageName()));
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    private void populateToolsGrid(GridLayout grid) {
        grid.removeAllViews();
        int[] icons = new int[]{
                R.drawable.ic_bolt,
                R.drawable.ic_fps,
                R.drawable.ic_cpu,
                R.drawable.ic_ram,
                R.drawable.ic_network,
                R.drawable.ic_nav_games,
                R.drawable.ic_power,
                R.drawable.ic_device,
                R.drawable.ic_temp,
                R.drawable.ic_settings
        };
        int[] titles = new int[]{
                R.string.tool_fps_boost,
                R.string.tool_fps_monitor,
                R.string.tool_cpu_monitor,
                R.string.tool_ram_monitor,
                R.string.tool_network_monitor,
                R.string.tool_game_library,
                R.string.tool_game_mode,
                R.string.tool_device_info,
                R.string.tool_temp_monitor,
                R.string.tool_settings
        };

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < icons.length; i++) {
            final int index = i;
            View tile = inflater.inflate(R.layout.item_home_tool_tile, grid, false);
            ImageView iv = tile.findViewById(R.id.iv_tile_icon);
            TextView tv = tile.findViewById(R.id.tv_tile_title);
            iv.setImageResource(icons[i]);
            tv.setText(titles[i]);

            tile.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    NavHelper.triggerFeedback(v, settings);
                    openTool(index);
                }
            });
            grid.addView(tile);
        }
    }

    private void openTool(int index) {
        switch (index) {
            case 0:
                runBoostOptimization();
                break;
            case 1:
                openMonitorTab(MonitorActivity.TAB_FPS);
                break;
            case 2:
                openMonitorTab(MonitorActivity.TAB_CPU);
                break;
            case 3:
                openMonitorTab(MonitorActivity.TAB_RAM);
                break;
            case 4:
                openMonitorTab(MonitorActivity.TAB_NET);
                break;
            case 5:
                startActivity(new Intent(requireContext(), GameLibraryActivity.class));
                break;
            case 6:
                startActivity(new Intent(requireContext(), GameModeActivity.class));
                break;
            case 7:
                new AlertDialog.Builder(requireContext(), R.style.AngkorDialogTheme)
                        .setTitle(R.string.tool_device_info)
                        .setMessage(perfManager.getDeviceInfoFormatted())
                        .setPositiveButton(R.string.btn_close, null)
                        .show();
                break;
            case 8:
                openMonitorTab(MonitorActivity.TAB_TEMP);
                break;
            case 9:
                startActivity(new Intent(requireContext(), SettingsActivity.class));
                break;
        }
    }

    private void openMonitorTab(int tab) {
        Intent intent = new Intent(requireContext(), MonitorActivity.class);
        intent.putExtra(MonitorActivity.EXTRA_TAB, tab);
        startActivity(intent);
    }

    private void runBoostOptimization() {
        if (boosting || !isAdded()) return;
        boosting = true;
        tvBoostLabel.setText(R.string.boosting);
        tvGamingModeStatus.setText("OPTIMIZING");
        pbBoostProgress.setVisibility(View.VISIBLE);
        btnBoost.setEnabled(false);
        gaugeView.triggerBoostPulse();

        executor.execute(new Runnable() {
            @Override
            public void run() {
                final PerformanceManager.BoostReport report = perfManager.runBoost();
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!isAdded()) return;
                        boosting = false;
                        btnBoost.setEnabled(true);
                        pbBoostProgress.setVisibility(View.GONE);
                        tvBoostLabel.setText(R.string.boosted_ready);
                        tvGamingModeStatus.setText("BOOSTED");
                        refreshTelemetry();

                        new AlertDialog.Builder(requireContext(), R.style.AngkorDialogTheme)
                                .setTitle(R.string.boost_result_title)
                                .setMessage(report.summaryText)
                                .setPositiveButton(R.string.btn_close, null)
                                .setNeutralButton("CACHE SETTINGS", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        openAppCacheSettings();
                                    }
                                })
                                .show();

                        handler.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                if (isAdded() && !boosting) {
                                    tvBoostLabel.setText(R.string.boost_gaming);
                                }
                            }
                        }, 2400);
                    }
                });
            }
        });
    }

    private void refreshTelemetry() {
        CpuMonitor.CpuSnapshot cpu = cpuMonitor.sample();
        RamMonitor.RamSnapshot ram = ramMonitor.sample();
        NetworkMonitor.NetworkSnapshot net = networkMonitor.sample();
        TemperatureMonitor.TempSnapshot temp = tempMonitor.sample();
        PerformanceManager.StorageSnapshot storage = perfManager.getStorageSnapshot();

        // Online + Gaming mode status
        tvOnlineStatus.setText(net.connected ? "● ONLINE" : "● OFFLINE");
        tvOnlineStatus.setTextColor(net.connected ? 0xFF22E584 : 0xFFFFB020);
        if (!boosting) {
            tvGamingModeStatus.setText(FloatingHudService.isRunning ? "HUD ACTIVE" : "READY");
        }

        // Circular CPU & RAM Gauges
        gaugeCpu.setScore(cpu.usagePercent, cpu.usagePercent > 80 ? "HIGH" : "LOAD", "CPU");
        tvCpuSourceTag.setText("CPU • " + cpu.sourceLabel);

        gaugeRam.setScore(ram.usagePercent, ram.lowMemory ? "LOW" : "USED", "RAM");
        tvRamDetailTag.setText(ram.getUsedGb() + " / " + ram.getTotalGb());

        // Network strip
        tvPing.setText(net.pingMs >= 0 ? (net.pingMs + " ms") : "-- ms");
        tvPing.setTextColor(net.pingMs >= 0 && net.pingMs <= 80 ? 0xFF22E584 : 0xFFFFB020);
        tvDown.setText(NetworkMonitor.NetworkSnapshot.formatSpeed(net.downloadKbps));
        tvUp.setText(NetworkMonitor.NetworkSnapshot.formatSpeed(net.uploadKbps));
        tvNetType.setText(net.transportType.toUpperCase(Locale.US));
        tvBatteryMini.setText(temp.batteryLevel + "%" + (temp.charging ? "⚡" : ""));

        // Left Performance Panel
        tvCpu.setText(cpu.usagePercent + "%");
        pbCpu.setProgress(cpu.usagePercent);

        tvRam.setText(ram.usagePercent + "%");
        pbRam.setProgress(ram.usagePercent);

        tvBattery.setText(temp.batteryLevel + "%");
        pbBattery.setProgress(temp.batteryLevel);

        String tempFormatted = String.format(Locale.US, "%.1f°C", temp.temperatureC);
        tvPerfTemp.setText(tempFormatted);
        tvTemp.setText(String.format(Locale.US, "%.0f°", temp.temperatureC));
        tvThermalStatus.setText(temp.thermalStatusLabel);
        tvTemp.setTextColor(temp.isHighThermal ? 0xFFFF2020 : 0xFFFFB020);
        tvPerfTemp.setTextColor(temp.isHighThermal ? 0xFFFF2020 : 0xFFFFB020);

        tvStoragePct.setText(storage.usagePercent + "%");
        pbStorage.setProgress(storage.usagePercent);
        tvStorageDetail.setText(storage.getSummary());
        tvSource.setText("CPU: " + cpu.sourceLabel);

        int score = perfManager.calculateHealthScore(cpu.usagePercent, ram.usagePercent, temp.temperatureC);
        String status;
        if (temp.isHighThermal) {
            status = getString(R.string.status_thermal_warn);
        } else if (score >= 80) {
            status = getString(R.string.status_optimal);
        } else if (score >= 58) {
            status = getString(R.string.status_balanced);
        } else {
            status = getString(R.string.status_heavy);
        }
        gaugeView.setScore(score, status, "SYSTEM SCORE");

        long lastBoost = settings.getLastBoostMs();
        String boostTime = lastBoost > 0
                ? new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(lastBoost))
                : "Not run yet";
        lastAlertSummary = "• Thermal: " + tempFormatted + " (" + temp.thermalStatusLabel + ")\n"
                + "• Memory: " + ram.usagePercent + "% used" + (ram.lowMemory ? " (LOW!)" : " (OK)") + "\n"
                + "• Network: " + net.transportType + " • " + net.qualityLabel + "\n"
                + "• Floating HUD: " + (FloatingHudService.isRunning ? "ACTIVE" : "OFF") + "\n"
                + "• Last Optimize: " + boostTime;
    }

    @Override
    public void onResume() {
        super.onResume();
        boolean anim = settings.isAnimationsEnabled();
        particleView.setAnimationsEnabled(anim);
        gaugeView.setAnimationsEnabled(anim);
        gaugeCpu.setAnimationsEnabled(anim);
        gaugeRam.setAnimationsEnabled(anim);
        fpsMonitor.start();
        handler.post(telemetryTick);
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(telemetryTick);
        fpsMonitor.stop();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        networkMonitor.shutdown();
        executor.shutdownNow();
    }
}
