package com.angkor.game;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Monitors battery temperature, charging status, health, and Android thermal throttling status.
 */
public class TemperatureMonitor {

    public static class TempSnapshot {
        public final float temperatureC;
        public final int batteryLevel;
        public final boolean charging;
        public final String healthLabel;
        public final String thermalStatusLabel;
        public final boolean isHighThermal;

        public TempSnapshot(float temperatureC, int batteryLevel, boolean charging,
                            String healthLabel, String thermalStatusLabel, boolean isHighThermal) {
            this.temperatureC = temperatureC;
            this.batteryLevel = batteryLevel;
            this.charging = charging;
            this.healthLabel = healthLabel;
            this.thermalStatusLabel = thermalStatusLabel;
            this.isHighThermal = isHighThermal;
        }
    }

    private final Context appContext;
    private final PowerManager powerManager;
    private final List<Float> history = new ArrayList<>();
    private static final int MAX_HISTORY = 30;
    private float lastTempC = 32.0f;

    public TemperatureMonitor(Context context) {
        this.appContext = context.getApplicationContext();
        this.powerManager = (PowerManager) appContext.getSystemService(Context.POWER_SERVICE);
    }

    public TempSnapshot sample() {
        float tempC = lastTempC;
        int levelPct = 0;
        boolean charging = false;
        String health = "GOOD";

        try {
            Intent intent = appContext.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (intent != null) {
                int rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300);
                tempC = rawTemp / 10.0f;
                int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (level >= 0 && scale > 0) {
                    levelPct = Math.round((level * 100f) / scale);
                }
                int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                charging = (status == BatteryManager.BATTERY_STATUS_CHARGING
                        || status == BatteryManager.BATTERY_STATUS_FULL);

                int healthCode = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN);
                switch (healthCode) {
                    case BatteryManager.BATTERY_HEALTH_GOOD:
                        health = "GOOD";
                        break;
                    case BatteryManager.BATTERY_HEALTH_OVERHEAT:
                        health = "OVERHEAT";
                        break;
                    case BatteryManager.BATTERY_HEALTH_DEAD:
                        health = "DEAD";
                        break;
                    case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE:
                        health = "OVER VOLTAGE";
                        break;
                    case BatteryManager.BATTERY_HEALTH_COLD:
                        health = "COLD";
                        break;
                    default:
                        health = "UNKNOWN";
                        break;
                }
            }
        } catch (Exception ignored) {
        }

        lastTempC = tempC;
        history.add(tempC);
        if (history.size() > MAX_HISTORY) {
            history.remove(0);
        }

        String thermalLabel = "NORMAL";
        boolean highThermal = tempC >= 42.0f;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && powerManager != null) {
            try {
                int tStatus = powerManager.getCurrentThermalStatus();
                switch (tStatus) {
                    case PowerManager.THERMAL_STATUS_NONE:
                        thermalLabel = "NORMAL";
                        break;
                    case PowerManager.THERMAL_STATUS_LIGHT:
                        thermalLabel = "LIGHT";
                        break;
                    case PowerManager.THERMAL_STATUS_MODERATE:
                        thermalLabel = "MODERATE";
                        break;
                    case PowerManager.THERMAL_STATUS_SEVERE:
                        thermalLabel = "SEVERE";
                        highThermal = true;
                        break;
                    case PowerManager.THERMAL_STATUS_CRITICAL:
                    case PowerManager.THERMAL_STATUS_EMERGENCY:
                    case PowerManager.THERMAL_STATUS_SHUTDOWN:
                        thermalLabel = "CRITICAL";
                        highThermal = true;
                        break;
                    default:
                        thermalLabel = "NORMAL";
                        break;
                }
            } catch (Exception ignored) {
            }
        } else {
            if (tempC >= 45f) {
                thermalLabel = "SEVERE";
                highThermal = true;
            } else if (tempC >= 40f) {
                thermalLabel = "WARM";
            }
        }

        return new TempSnapshot(tempC, levelPct, charging, health, thermalLabel, highThermal);
    }

    public List<Float> getHistory() {
        return new ArrayList<>(history);
    }

    public float getLastTempC() {
        return lastTempC;
    }
}
