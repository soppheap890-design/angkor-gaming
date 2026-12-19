package com.angkor.game;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.example.R;

/**
 * Settings screen backed by SharedPreferences with live English / Khmer switching.
 */
public class SettingsActivity extends AppCompatActivity {

    private SettingsManager settings;
    private TextView tvLang;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);

        settings = new SettingsManager(this);

        View root = findViewById(R.id.settings_root);
        View header = findViewById(R.id.settings_header);
        NavHelper.applyEdgeToEdgeInsets(root, header, root);

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        SwitchCompat swDark = findViewById(R.id.sw_dark_theme);
        SwitchCompat swFpsHud = findViewById(R.id.sw_fps_hud);
        SwitchCompat swTempHud = findViewById(R.id.sw_temp_hud);
        SwitchCompat swAnim = findViewById(R.id.sw_animations);
        SwitchCompat swSfx = findViewById(R.id.sw_sfx);
        tvLang = findViewById(R.id.tv_current_language);

        swDark.setChecked(settings.isDarkTheme());
        swFpsHud.setChecked(FloatingHudService.isRunning || settings.isFpsHudEnabled());
        swTempHud.setChecked(settings.isTempHudEnabled());
        swAnim.setChecked(settings.isAnimationsEnabled());
        swSfx.setChecked(settings.isSoundFxEnabled());
        updateLanguageLabel();

        swDark.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                settings.setDarkTheme(isChecked);
                if (!isChecked) {
                    Toast.makeText(SettingsActivity.this,
                            "Obsidian dark cockpit is recommended for gaming clarity.",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });

        swFpsHud.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(SettingsActivity.this)) {
                        buttonView.setChecked(false);
                        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                        return;
                    }
                    settings.setFpsHudEnabled(true);
                    Intent s = new Intent(SettingsActivity.this, FloatingHudService.class);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(s);
                    } else {
                        startService(s);
                    }
                } else {
                    settings.setFpsHudEnabled(false);
                    stopService(new Intent(SettingsActivity.this, FloatingHudService.class));
                }
            }
        });

        swTempHud.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                settings.setTempHudEnabled(isChecked);
                if (FloatingHudService.isRunning) {
                    startService(new Intent(SettingsActivity.this, FloatingHudService.class));
                }
            }
        });

        swAnim.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                settings.setAnimationsEnabled(isChecked);
            }
        });

        swSfx.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                settings.setSoundFxEnabled(isChecked);
            }
        });

        findViewById(R.id.row_language).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLanguageDialog();
            }
        });

        findViewById(R.id.btn_app_info).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Exception ignored) {
                }
            }
        });

        findViewById(R.id.btn_reset_settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(SettingsActivity.this, R.style.AngkorDialogTheme)
                        .setTitle(R.string.settings_reset)
                        .setMessage(R.string.settings_reset_confirm)
                        .setPositiveButton(R.string.btn_apply, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                stopService(new Intent(SettingsActivity.this, FloatingHudService.class));
                                settings.resetAllSettings();
                                Toast.makeText(SettingsActivity.this, R.string.settings_reset_done, Toast.LENGTH_SHORT).show();
                                recreateApp();
                            }
                        })
                        .setNegativeButton(R.string.btn_cancel, null)
                        .show();
            }
        });
    }

    private void showLanguageDialog() {
        final String[] options = new String[]{
                getString(R.string.settings_lang_en),
                getString(R.string.settings_lang_km)
        };
        int checked = "km".equals(settings.getLanguage()) ? 1 : 0;

        new AlertDialog.Builder(this, R.style.AngkorDialogTheme)
                .setTitle(R.string.settings_language)
                .setSingleChoiceItems(options, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        settings.setLanguage(which == 1 ? "km" : "en");
                        dialog.dismiss();
                        recreateApp();
                    }
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void updateLanguageLabel() {
        tvLang.setText("km".equals(settings.getLanguage())
                ? R.string.settings_lang_km : R.string.settings_lang_en);
    }

    private void recreateApp() {
        Intent restart = new Intent(this, MainActivity.class);
        restart.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(restart);
        finish();
    }
}
