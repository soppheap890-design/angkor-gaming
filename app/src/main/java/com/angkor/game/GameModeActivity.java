package com.angkor.game;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.R;

import java.util.List;

/**
 * Dedicated Game Mode hub providing Android-permitted system shortcuts and quick game launch.
 */
public class GameModeActivity extends AppCompatActivity {

    private SettingsManager settings;
    private GameManager gameManager;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_game_mode);

        settings = new SettingsManager(this);
        gameManager = new GameManager(this);

        View root = findViewById(R.id.gamemode_root);
        View header = findViewById(R.id.gamemode_header);
        NavHelper.applyEdgeToEdgeInsets(root, header, root);

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        LinearLayout container = findViewById(R.id.container_shortcuts);

        addShortcutRow(container, R.drawable.ic_dnd, R.string.gm_dnd, R.string.gm_dnd_desc, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String action = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS
                        : Settings.ACTION_SOUND_SETTINGS;
                openSystemSettings(action, Settings.ACTION_SETTINGS);
            }
        });

        addShortcutRow(container, R.drawable.ic_brightness, R.string.gm_brightness, R.string.gm_brightness_desc, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSystemSettings(Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS);
            }
        });

        addShortcutRow(container, R.drawable.ic_network, R.string.gm_wifi, R.string.gm_wifi_desc, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSystemSettings(Settings.ACTION_WIFI_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS);
            }
        });

        addShortcutRow(container, R.drawable.ic_touch, R.string.gm_touch, R.string.gm_touch_desc, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSystemSettings(Settings.ACTION_INPUT_METHOD_SETTINGS, Settings.ACTION_SETTINGS);
            }
        });

        addShortcutRow(container, R.drawable.ic_battery, R.string.gm_battery, R.string.gm_battery_desc, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String action = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1
                        ? Settings.ACTION_BATTERY_SAVER_SETTINGS
                        : Settings.ACTION_SETTINGS;
                openSystemSettings(action, Settings.ACTION_SETTINGS);
            }
        });

        addShortcutRow(container, R.drawable.ic_fps, R.string.gm_hud, R.string.gm_hud_desc, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(GameModeActivity.this, MonitorActivity.class);
                i.putExtra(MonitorActivity.EXTRA_TAB, MonitorActivity.TAB_FPS);
                startActivity(i);
            }
        });

        populateQuickLaunch();
    }

    private void addShortcutRow(LinearLayout parent, int iconRes, int titleRes, int descRes,
                                final View.OnClickListener onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.bg_tool_card);
        row.setClickable(true);
        row.setFocusable(true);
        int p = NavHelper.dpToPx(row, 14);
        row.setPadding(p, p, p, p);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = NavHelper.dpToPx(row, 10);
        row.setLayoutParams(lp);

        ImageView iv = new ImageView(this);
        int badgeSize = NavHelper.dpToPx(row, 40);
        iv.setLayoutParams(new LinearLayout.LayoutParams(badgeSize, badgeSize));
        iv.setBackgroundResource(R.drawable.bg_icon_badge);
        int ip = NavHelper.dpToPx(row, 9);
        iv.setPadding(ip, ip, ip, ip);
        iv.setImageResource(iconRes);
        iv.setColorFilter(0xFFFF2020);
        row.addView(iv);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(NavHelper.dpToPx(row, 12));
        textCol.setLayoutParams(tlp);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(titleRes);
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        textCol.addView(tvTitle);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(descRes);
        tvDesc.setTextColor(0xFFB0B0B0);
        tvDesc.setTextSize(12f);
        textCol.addView(tvDesc);

        row.addView(textCol);

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(0xFFFF2020);
        arrow.setTextSize(22f);
        row.addView(arrow);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.triggerFeedback(v, settings);
                onClick.onClick(v);
            }
        });

        parent.addView(row);
    }

    private void populateQuickLaunch() {
        LinearLayout strip = findViewById(R.id.container_quick_launch);
        strip.removeAllViews();
        List<GameManager.GameItem> games = gameManager.loadGameLibrary();
        if (games.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText(R.string.games_empty_desc);
            tv.setTextColor(0xFF707070);
            tv.setTextSize(12f);
            strip.addView(tv);
            return;
        }
        int limit = Math.min(games.size(), 8);
        for (int i = 0; i < limit; i++) {
            final GameManager.GameItem item = games.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setBackgroundResource(R.drawable.bg_glass_card);
            int p = NavHelper.dpToPx(card, 10);
            card.setPadding(p, p, p, p);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    NavHelper.dpToPx(card, 88), LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(NavHelper.dpToPx(card, 8));
            card.setLayoutParams(lp);

            ImageView iv = new ImageView(this);
            int size = NavHelper.dpToPx(card, 44);
            iv.setLayoutParams(new LinearLayout.LayoutParams(size, size));
            iv.setImageDrawable(item.icon);
            card.addView(iv);

            TextView tv = new TextView(this);
            tv.setText(item.name);
            tv.setTextColor(0xFFFFFFFF);
            tv.setTextSize(11f);
            tv.setMaxLines(1);
            tv.setPadding(0, NavHelper.dpToPx(card, 6), 0, 0);
            card.addView(tv);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!gameManager.launchGame(item.packageName)) {
                        Toast.makeText(GameModeActivity.this, R.string.games_launch_error, Toast.LENGTH_SHORT).show();
                    }
                }
            });
            strip.addView(card);
        }
    }

    private void openSystemSettings(String primaryAction, String fallbackAction) {
        try {
            startActivity(new Intent(primaryAction));
        } catch (Exception e) {
            try {
                startActivity(new Intent(fallbackAction));
            } catch (Exception ex) {
                Toast.makeText(this, "Settings screen unavailable", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
