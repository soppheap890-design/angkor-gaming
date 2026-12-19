package com.angkor.game;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Live telemetry console with real-time Canvas graphs for CPU, RAM, Network,
 * Thermal monitoring, and Floating FPS HUD configuration.
 */
public class MonitorActivity extends AppCompatActivity {

    public static final String EXTRA_TAB = "extra_monitor_tab";
    public static final int TAB_CPU = 0;
    public static final int TAB_RAM = 1;
    public static final int TAB_NET = 2;
    public static final int TAB_TEMP = 3;
    public static final int TAB_FPS = 4;

    private static final int REQ_NOTIF = 1001;

    private int activeTab = TAB_CPU;
    private TextView[] tabViews;

    private TextView tvTitle;
    private TextView tvPrimaryValue;
    private TextView tvDetailRows;
    private TextView tvThermalWarning;
    private TelemetryChartView chartView;
    private View layoutHudControls;
    private TextView tvToggleHudLabel;
    private TextView tvOpacityLabel;

    private TextView tvOvCpuVal, tvOvCpuSub;
    private TextView tvOvRamVal, tvOvRamSub;
    private TextView tvOvNetVal, tvOvNetSub;
    private TextView tvOvTempVal, tvOvTempSub;

    private SettingsManager settings;
    private CpuMonitor cpuMonitor;
    private RamMonitor ramMonitor;
    private NetworkMonitor networkMonitor;
    private TemperatureMonitor tempMonitor;
    private FpsMonitor fpsMonitor;

    private final List<Float> cpuHistory = new ArrayList<>();
    private final List<Float> ramHistory = new ArrayList<>();
    private final List<Float> netHistory = new ArrayList<>();
    private final List<Float> fpsHistory = new ArrayList<>();

    private int currentFps = 60;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            sampleAndRender();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_monitor);

        settings = new SettingsManager(this);
        cpuMonitor = new CpuMonitor();
        ramMonitor = new RamMonitor(this);
        networkMonitor = new NetworkMonitor(this);
        tempMonitor = new TemperatureMonitor(this);
        fpsMonitor = new FpsMonitor(this);

        View root = findViewById(R.id.monitor_root);
        View header = findViewById(R.id.monitor_header);
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        NavHelper.applyEdgeToEdgeInsets(root, header, bottomNav);
        NavHelper.setupBottomNav(this, bottomNav, R.id.nav_monitor);

        tvTitle = findViewById(R.id.tv_monitor_title);
        tvPrimaryValue = findViewById(R.id.tv_monitor_primary_value);
        tvDetailRows = findViewById(R.id.tv_detail_rows);
        tvThermalWarning = findViewById(R.id.tv_thermal_warning);
        chartView = findViewById(R.id.chart_telemetry);
        layoutHudControls = findViewById(R.id.layout_hud_controls);
        tvToggleHudLabel = findViewById(R.id.tv_toggle_hud_label);
        tvOpacityLabel = findViewById(R.id.tv_hud_opacity_label);

        tvOvCpuVal = findViewById(R.id.tv_ov_cpu_val);
        tvOvCpuSub = findViewById(R.id.tv_ov_cpu_sub);
        tvOvRamVal = findViewById(R.id.tv_ov_ram_val);
        tvOvRamSub = findViewById(R.id.tv_ov_ram_sub);
        tvOvNetVal = findViewById(R.id.tv_ov_net_val);
        tvOvNetSub = findViewById(R.id.tv_ov_net_sub);
        tvOvTempVal = findViewById(R.id.tv_ov_temp_val);
        tvOvTempSub = findViewById(R.id.tv_ov_temp_sub);

        findViewById(R.id.card_ov_cpu).setOnClickListener(v -> selectTab(TAB_CPU));
        findViewById(R.id.card_ov_ram).setOnClickListener(v -> selectTab(TAB_RAM));
        findViewById(R.id.card_ov_net).setOnClickListener(v -> selectTab(TAB_NET));
        findViewById(R.id.card_ov_temp).setOnClickListener(v -> selectTab(TAB_TEMP));

        tabViews = new TextView[]{
                findViewById(R.id.tab_cpu),
                findViewById(R.id.tab_ram),
                findViewById(R.id.tab_net),
                findViewById(R.id.tab_temp),
                findViewById(R.id.tab_fps)
        };

        for (int i = 0; i < tabViews.length; i++) {
            final int tabIdx = i;
            tabViews[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    NavHelper.triggerFeedback(v, settings);
                    selectTab(tabIdx);
                }
            });
        }

        fpsMonitor.setListener(new FpsMonitor.FpsListener() {
            @Override
            public void onFpsUpdated(int fps, float targetRefreshRate) {
                currentFps = fps;
            }
        });

        setupHudControls();

        int initialTab = getIntent().getIntExtra(EXTRA_TAB, TAB_CPU);
        selectTab(initialTab);
    }

    private void setupHudControls() {
        View btnToggleHud = findViewById(R.id.btn_toggle_hud);
        btnToggleHud.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.triggerFeedback(v, settings);
                if (FloatingHudService.isRunning) {
                    stopService(new Intent(MonitorActivity.this, FloatingHudService.class));
                    settings.setFpsHudEnabled(false);
                } else {
                    tryStartFloatingHud();
                }
                updateHudButtonLabel();
            }
        });

        RadioGroup rgPos = findViewById(R.id.rg_hud_position);
        int pos = settings.getHudPosition();
        if (pos == SettingsManager.HUD_TOP_RIGHT) rgPos.check(R.id.rb_pos_tr);
        else if (pos == SettingsManager.HUD_BOTTOM_LEFT) rgPos.check(R.id.rb_pos_bl);
        else if (pos == SettingsManager.HUD_BOTTOM_RIGHT) rgPos.check(R.id.rb_pos_br);
        else rgPos.check(R.id.rb_pos_tl);

        rgPos.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                int newPos = SettingsManager.HUD_TOP_LEFT;
                if (checkedId == R.id.rb_pos_tr) newPos = SettingsManager.HUD_TOP_RIGHT;
                else if (checkedId == R.id.rb_pos_bl) newPos = SettingsManager.HUD_BOTTOM_LEFT;
                else if (checkedId == R.id.rb_pos_br) newPos = SettingsManager.HUD_BOTTOM_RIGHT;
                settings.setHudPosition(newPos);
                restartHudIfRunning();
            }
        });

        SeekBar sbOpacity = findViewById(R.id.sb_hud_opacity);
        int opacity = settings.getHudOpacity();
        sbOpacity.setProgress(Math.max(0, opacity - 40));
        tvOpacityLabel.setText(getString(R.string.hud_opacity) + ": " + opacity + "%");
        sbOpacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = 40 + progress;
                settings.setHudOpacity(val);
                tvOpacityLabel.setText(getString(R.string.hud_opacity) + ": " + val + "%");
                if (fromUser && FloatingHudService.isRunning) {
                    startService(new Intent(MonitorActivity.this, FloatingHudService.class));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        RadioGroup rgSize = findViewById(R.id.rg_hud_size);
        int sizeMode = settings.getHudSize();
        if (sizeMode == SettingsManager.HUD_SIZE_SMALL) rgSize.check(R.id.rb_size_small);
        else if (sizeMode == SettingsManager.HUD_SIZE_LARGE) rgSize.check(R.id.rb_size_large);
        else rgSize.check(R.id.rb_size_normal);
        rgSize.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                int s = SettingsManager.HUD_SIZE_NORMAL;
                if (checkedId == R.id.rb_size_small) s = SettingsManager.HUD_SIZE_SMALL;
                else if (checkedId == R.id.rb_size_large) s = SettingsManager.HUD_SIZE_LARGE;
                settings.setHudSize(s);
                if (FloatingHudService.isRunning) {
                    startService(new Intent(MonitorActivity.this, FloatingHudService.class));
                }
            }
        });

        RadioGroup rgColor = findViewById(R.id.rg_hud_color);
        rgColor.check("white".equals(settings.getHudColor()) ? R.id.rb_color_white : R.id.rb_color_red);
        rgColor.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                settings.setHudColor(checkedId == R.id.rb_color_white ? "white" : "red");
                if (FloatingHudService.isRunning) {
                    startService(new Intent(MonitorActivity.this, FloatingHudService.class));
                }
            }
        });

        CheckBox cbTemp = findViewById(R.id.cb_hud_temp);
        cbTemp.setChecked(settings.isTempHudEnabled());
        cbTemp.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                settings.setTempHudEnabled(isChecked);
                if (FloatingHudService.isRunning) {
                    startService(new Intent(MonitorActivity.this, FloatingHudService.class));
                }
            }
        });

        CheckBox cbCpuRam = findViewById(R.id.cb_hud_cpu_ram);
        cbCpuRam.setChecked(settings.isHudShowCpuRam());
        cbCpuRam.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                settings.setHudShowCpuRam(isChecked);
                if (FloatingHudService.isRunning) {
                    startService(new Intent(MonitorActivity.this, FloatingHudService.class));
                }
            }
        });

        CheckBox cbCompact = findViewById(R.id.cb_hud_compact);
        cbCompact.setChecked(settings.isHudCompact());
        cbCompact.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                settings.setHudCompact(isChecked);
                if (FloatingHudService.isRunning) {
                    startService(new Intent(MonitorActivity.this, FloatingHudService.class));
                }
            }
        });
    }

    private void tryStartFloatingHud() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            new AlertDialog.Builder(this, R.style.AngkorDialogTheme)
                    .setTitle(R.string.hud_permission_title)
                    .setMessage(R.string.hud_permission_msg)
                    .setPositiveButton(R.string.btn_grant, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:" + getPackageName()));
                            startActivity(intent);
                        }
                    })
                    .setNegativeButton(R.string.btn_cancel, null)
                    .show();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
                return;
            }
        }
        startHudServiceNow();
    }

    private void startHudServiceNow() {
        Intent serviceIntent = new Intent(this, FloatingHudService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
        settings.setFpsHudEnabled(true);
        updateHudButtonLabel();
    }

    private void restartHudIfRunning() {
        if (FloatingHudService.isRunning) {
            stopService(new Intent(this, FloatingHudService.class));
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    startHudServiceNow();
                }
            }, 120);
        }
    }

    private void updateHudButtonLabel() {
        tvToggleHudLabel.setText(FloatingHudService.isRunning
                ? R.string.hud_stop : R.string.hud_start);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && Settings.canDrawOverlays(this)) {
            startHudServiceNow();
        }
    }

    private void selectTab(int tab) {
        activeTab = tab;
        for (int i = 0; i < tabViews.length; i++) {
            boolean active = (i == tab);
            tabViews[i].setBackgroundResource(active ? R.drawable.bg_status_pill : R.drawable.bg_glass_subtle);
            tabViews[i].setTextColor(active ? 0xFFFFFFFF : 0xFFB0B0B0);
        }

        layoutHudControls.setVisibility(tab == TAB_FPS ? View.VISIBLE : View.GONE);
        switch (tab) {
            case TAB_CPU:
                chartView.configure(0f, 100f, 0xFFFF2020, "%");
                chartView.setValues(cpuHistory);
                break;
            case TAB_RAM:
                chartView.configure(0f, 100f, 0xFF38BDF8, "%");
                chartView.setValues(ramHistory);
                break;
            case TAB_NET:
                chartView.configure(0f, 500f, 0xFF22E584, " KB/s");
                chartView.setValues(netHistory);
                break;
            case TAB_TEMP:
                chartView.configure(20f, 55f, 0xFFFFB020, "°C");
                chartView.setValues(tempMonitor.getHistory());
                break;
            case TAB_FPS:
                float cap = Math.max(60f, fpsMonitor.getTargetRefreshRate());
                chartView.configure(0f, cap, 0xFF22E584, " FPS");
                chartView.setValues(fpsHistory);
                updateHudButtonLabel();
                break;
        }
        sampleAndRender();
    }

    private void sampleAndRender() {
        CpuMonitor.CpuSnapshot cpu = cpuMonitor.sample();
        RamMonitor.RamSnapshot ram = ramMonitor.sample();
        NetworkMonitor.NetworkSnapshot net = networkMonitor.sample();
        TemperatureMonitor.TempSnapshot temp = tempMonitor.sample();

        addHistory(cpuHistory, cpu.usagePercent);
        addHistory(ramHistory, ram.usagePercent);
        addHistory(netHistory, (float) (net.downloadKbps + net.uploadKbps));
        addHistory(fpsHistory, currentFps);

        tvThermalWarning.setVisibility(temp.isHighThermal ? View.VISIBLE : View.GONE);

        // Update 4-card live overview
        tvOvCpuVal.setText(cpu.usagePercent + "%");
        tvOvCpuSub.setText(cpu.coreCount + " cores • " + cpu.sourceLabel);
        tvOvRamVal.setText(ram.usagePercent + "%");
        tvOvRamSub.setText(ram.getUsedGb() + " / " + ram.getTotalGb());
        tvOvNetVal.setText(net.pingMs >= 0 ? (net.pingMs + " ms") : "-- ms");
        tvOvNetSub.setText(net.transportType + " • " + net.qualityLabel);
        tvOvTempVal.setText(String.format(Locale.US, "%.1f°C", temp.temperatureC));
        tvOvTempSub.setText(temp.thermalStatusLabel + " • " + temp.batteryLevel + "%");

        switch (activeTab) {
            case TAB_CPU:
                tvTitle.setText("CPU UTILIZATION");
                tvPrimaryValue.setText(cpu.usagePercent + "%");
                chartView.addValue(cpu.usagePercent);
                StringBuilder cpuSb = new StringBuilder();
                cpuSb.append("Processor / SoC:  ").append(cpu.hardwareName).append("\n");
                cpuSb.append("Architecture:  ").append(cpu.primaryAbi).append("\n");
                cpuSb.append("CPU Cores:  ").append(cpu.coreCount).append("\n");
                cpuSb.append("Data Source:  ").append(cpu.sourceLabel).append("\n");
                if (!cpu.coreFreqMhz.isEmpty()) {
                    cpuSb.append("Core Clocks (MHz):  ");
                    for (int i = 0; i < cpu.coreFreqMhz.size(); i++) {
                        int mhz = cpu.coreFreqMhz.get(i);
                        cpuSb.append("C").append(i).append(":")
                                .append(mhz > 0 ? mhz : "--").append(i < cpu.coreFreqMhz.size() - 1 ? "  " : "");
                    }
                }
                tvDetailRows.setText(cpuSb.toString());
                break;

            case TAB_RAM:
                tvTitle.setText("MEMORY (RAM)");
                tvPrimaryValue.setText(ram.usagePercent + "%");
                chartView.addValue(ram.usagePercent);
                tvDetailRows.setText(
                        "Total RAM:  " + ram.getTotalGb() + "\n"
                                + "Used RAM:  " + ram.getUsedGb() + "\n"
                                + "Available RAM:  " + ram.getAvailGb() + "\n"
                                + "Low Memory Alert:  " + (ram.lowMemory ? "YES" : "NO")
                );
                break;

            case TAB_NET:
                double totalKbps = net.downloadKbps + net.uploadKbps;
                float dynamicMax = Math.max(250f, (float) totalKbps * 1.4f);
                chartView.configure(0f, dynamicMax, 0xFF22E584, " KB/s");
                chartView.setValues(netHistory);
                tvTitle.setText("NETWORK TELEMETRY");
                tvPrimaryValue.setText(net.pingMs >= 0 ? (net.pingMs + " ms") : net.qualityLabel);
                tvDetailRows.setText(
                        "Connection:  " + (net.connected ? "CONNECTED" : "OFFLINE") + "\n"
                                + "Transport:  " + net.transportType + "\n"
                                + "Download Speed:  " + NetworkMonitor.NetworkSnapshot.formatSpeed(net.downloadKbps) + "\n"
                                + "Upload Speed:  " + NetworkMonitor.NetworkSnapshot.formatSpeed(net.uploadKbps) + "\n"
                                + "Ping Latency:  " + (net.pingMs >= 0 ? (net.pingMs + " ms") : "--") + "\n"
                                + "Quality:  " + net.qualityLabel
                );
                break;

            case TAB_TEMP:
                tvTitle.setText("THERMAL MONITOR");
                tvPrimaryValue.setText(String.format(Locale.US, "%.1f°C", temp.temperatureC));
                chartView.setValues(tempMonitor.getHistory());
                tvDetailRows.setText(
                        "Battery Temperature:  " + String.format(Locale.US, "%.1f°C", temp.temperatureC) + "\n"
                                + "Thermal Status:  " + temp.thermalStatusLabel + "\n"
                                + "Battery Level:  " + temp.batteryLevel + "%" + (temp.charging ? " (Charging)" : "") + "\n"
                                + "Battery Health:  " + temp.healthLabel
                );
                break;

            case TAB_FPS:
                tvTitle.setText("UI / OVERLAY FPS");
                tvPrimaryValue.setText(currentFps + " FPS");
                chartView.addValue(currentFps);
                tvDetailRows.setText(
                        "Measured UI Cadence:  " + currentFps + " FPS\n"
                                + "Display Refresh Rate:  " + Math.round(fpsMonitor.getTargetRefreshRate()) + " Hz\n"
                                + "Floating HUD Status:  " + (FloatingHudService.isRunning ? "ACTIVE" : "STOPPED") + "\n"
                                + "CPU / RAM:  " + cpu.usagePercent + "% / " + ram.usagePercent + "%\n"
                                + "Temperature:  " + String.format(Locale.US, "%.1f°C", temp.temperatureC)
                );
                updateHudButtonLabel();
                break;
        }
    }

    private void addHistory(List<Float> list, float val) {
        list.add(val);
        while (list.size() > 30) {
            list.remove(0);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        fpsMonitor.start();
        handler.post(tickRunnable);
        updateHudButtonLabel();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tickRunnable);
        fpsMonitor.stop();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        networkMonitor.shutdown();
    }
}
