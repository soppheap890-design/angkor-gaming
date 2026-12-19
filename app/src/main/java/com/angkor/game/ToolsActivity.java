package com.angkor.game;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Full 2-column Gaming Tools hub containing all 10 ANGKOR GAMING modules.
 */
public class ToolsActivity extends AppCompatActivity {

    private SettingsManager settings;
    private PerformanceManager perfManager;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tools);

        settings = new SettingsManager(this);
        perfManager = new PerformanceManager(this);

        View root = findViewById(R.id.tools_root);
        View header = findViewById(R.id.tools_header);
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        NavHelper.applyEdgeToEdgeInsets(root, header, bottomNav);
        NavHelper.setupBottomNav(this, bottomNav, R.id.nav_tools);

        GridLayout grid = findViewById(R.id.grid_all_tools);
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
        String[] subs = new String[]{
                "RAM & Cache Clean",
                "Floating Overlay",
                "Core Telemetry",
                "Memory Usage",
                "Ping & Speed",
                "Launch & Favorite",
                "DND & Shortcuts",
                "Hardware Specs",
                "Battery Thermal",
                "Preferences"
        };

        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < icons.length; i++) {
            final int idx = i;
            View card = inflater.inflate(R.layout.item_tool_card, grid, false);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(NavHelper.dpToPx(card, 5), NavHelper.dpToPx(card, 5),
                    NavHelper.dpToPx(card, 5), NavHelper.dpToPx(card, 5));
            card.setLayoutParams(lp);

            ((ImageView) card.findViewById(R.id.iv_tool_icon)).setImageResource(icons[i]);
            ((TextView) card.findViewById(R.id.tv_tool_title)).setText(titles[i]);
            ((TextView) card.findViewById(R.id.tv_tool_sub)).setText(subs[i]);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    NavHelper.triggerFeedback(v, settings);
                    handleToolClick(idx);
                }
            });
            grid.addView(card);
        }
    }

    private void handleToolClick(int idx) {
        switch (idx) {
            case 0:
                runBoostDialog();
                break;
            case 1:
                openMonitor(MonitorActivity.TAB_FPS);
                break;
            case 2:
                openMonitor(MonitorActivity.TAB_CPU);
                break;
            case 3:
                openMonitor(MonitorActivity.TAB_RAM);
                break;
            case 4:
                openMonitor(MonitorActivity.TAB_NET);
                break;
            case 5:
                startActivity(new Intent(this, GameLibraryActivity.class));
                break;
            case 6:
                startActivity(new Intent(this, GameModeActivity.class));
                break;
            case 7:
                new AlertDialog.Builder(this, R.style.AngkorDialogTheme)
                        .setTitle(R.string.tool_device_info)
                        .setMessage(perfManager.getDeviceInfoFormatted())
                        .setPositiveButton(R.string.btn_close, null)
                        .show();
                break;
            case 8:
                openMonitor(MonitorActivity.TAB_TEMP);
                break;
            case 9:
                startActivity(new Intent(this, SettingsActivity.class));
                break;
        }
    }

    private void openMonitor(int tab) {
        Intent intent = new Intent(this, MonitorActivity.class);
        intent.putExtra(MonitorActivity.EXTRA_TAB, tab);
        startActivity(intent);
    }

    private void runBoostDialog() {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final PerformanceManager.BoostReport report = perfManager.runBoost();
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) return;
                        new AlertDialog.Builder(ToolsActivity.this, R.style.AngkorDialogTheme)
                                .setTitle(R.string.boost_result_title)
                                .setMessage(report.summaryText)
                                .setPositiveButton(R.string.btn_close, null)
                                .show();
                    }
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
