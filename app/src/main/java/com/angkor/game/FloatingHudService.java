package com.angkor.game;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.example.R;

import java.util.Locale;

/**
 * Foreground overlay service displaying a draggable floating FPS, CPU, RAM, and Temperature HUD.
 */
public class FloatingHudService extends Service {

    private static final String CHANNEL_ID = "angkor_hud_channel";
    private static final int NOTIFICATION_ID = 2026;
    public static volatile boolean isRunning = false;

    private WindowManager windowManager;
    private View hudView;
    private WindowManager.LayoutParams layoutParams;

    private TextView tvFps;
    private TextView tvTemp;
    private TextView tvCpuRam;
    private View divider1;
    private View divider2;

    private FpsMonitor fpsMonitor;
    private CpuMonitor cpuMonitor;
    private RamMonitor ramMonitor;
    private TemperatureMonitor tempMonitor;
    private SettingsManager settings;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int currentFps = 60;

    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            refreshHud();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        settings = new SettingsManager(this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            settings.setFpsHudEnabled(false);
            stopSelf();
            return;
        }

        createNotificationChannel();
        startForeground(NOTIFICATION_ID, buildNotification());

        fpsMonitor = new FpsMonitor(this);
        cpuMonitor = new CpuMonitor();
        ramMonitor = new RamMonitor(this);
        tempMonitor = new TemperatureMonitor(this);

        fpsMonitor.setListener(new FpsMonitor.FpsListener() {
            @Override
            public void onFpsUpdated(int fps, float targetRefreshRate) {
                currentFps = fps;
                if (tvFps != null) {
                    tvFps.setText(fps + " FPS");
                }
            }
        });

        setupOverlayView();
        fpsMonitor.start();
        handler.post(updateRunnable);
        isRunning = true;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (hudView != null) {
            applyHudStyle();
        }
        return START_STICKY;
    }

    private void setupOverlayView() {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (windowManager == null) {
            stopSelf();
            return;
        }

        hudView = LayoutInflater.from(this).inflate(R.layout.view_floating_hud, null);
        tvFps = hudView.findViewById(R.id.hud_fps);
        tvTemp = hudView.findViewById(R.id.hud_temp);
        tvCpuRam = hudView.findViewById(R.id.hud_cpu_ram);
        divider1 = hudView.findViewById(R.id.hud_div_1);
        divider2 = hudView.findViewById(R.id.hud_div_2);

        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        layoutParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );

        applyHudPosition();
        applyHudStyle();

        hudView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX;
            private int initialY;
            private float initialTouchX;
            private float initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = layoutParams.x;
                        initialY = layoutParams.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = Math.round(event.getRawX() - initialTouchX);
                        int dy = Math.round(event.getRawY() - initialTouchY);
                        int horizSign = (layoutParams.gravity & Gravity.END) == Gravity.END ? -1 : 1;
                        int vertSign = (layoutParams.gravity & Gravity.BOTTOM) == Gravity.BOTTOM ? -1 : 1;
                        layoutParams.x = initialX + dx * horizSign;
                        layoutParams.y = initialY + dy * vertSign;
                        try {
                            windowManager.updateViewLayout(hudView, layoutParams);
                        } catch (Exception ignored) {
                        }
                        return true;
                }
                return false;
            }
        });

        try {
            windowManager.addView(hudView, layoutParams);
        } catch (Exception e) {
            stopSelf();
        }
    }

    private void applyHudPosition() {
        int pos = settings.getHudPosition();
        switch (pos) {
            case SettingsManager.HUD_TOP_RIGHT:
                layoutParams.gravity = Gravity.TOP | Gravity.END;
                break;
            case SettingsManager.HUD_BOTTOM_LEFT:
                layoutParams.gravity = Gravity.BOTTOM | Gravity.START;
                break;
            case SettingsManager.HUD_BOTTOM_RIGHT:
                layoutParams.gravity = Gravity.BOTTOM | Gravity.END;
                break;
            default:
                layoutParams.gravity = Gravity.TOP | Gravity.START;
                break;
        }
        layoutParams.x = 24;
        layoutParams.y = 140;
    }

    private void applyHudStyle() {
        if (hudView == null) return;
        float alpha = settings.getHudOpacity() / 100f;
        hudView.setAlpha(alpha);

        int sizeMode = settings.getHudSize();
        boolean compact = settings.isHudCompact() || sizeMode == SettingsManager.HUD_SIZE_SMALL;
        boolean large = !compact && sizeMode == SettingsManager.HUD_SIZE_LARGE;
        boolean showTemp = settings.isTempHudEnabled();
        boolean showCpuRam = settings.isHudShowCpuRam();
        boolean whiteMode = "white".equals(settings.getHudColor());

        float fpsSp = large ? 15f : (compact ? 10.5f : 12.5f);
        float subSp = large ? 13.5f : (compact ? 9.5f : 11.5f);
        tvFps.setTextSize(fpsSp);
        tvTemp.setTextSize(subSp);
        tvCpuRam.setTextSize(subSp);

        int primaryColor = whiteMode ? 0xFFFFFFFF : 0xFFFF2020;
        tvFps.setTextColor(primaryColor);
        tvCpuRam.setTextColor(whiteMode ? 0xFFE5E7EB : 0xFFFFFFFF);

        tvTemp.setVisibility(showTemp ? View.VISIBLE : View.GONE);
        divider1.setVisibility(showTemp ? View.VISIBLE : View.GONE);

        tvCpuRam.setVisibility(showCpuRam ? View.VISIBLE : View.GONE);
        divider2.setVisibility(showCpuRam ? View.VISIBLE : View.GONE);

        if (windowManager != null && hudView.isAttachedToWindow()) {
            try {
                windowManager.updateViewLayout(hudView, layoutParams);
            } catch (Exception ignored) {
            }
        }
    }

    private void refreshHud() {
        if (hudView == null) return;
        CpuMonitor.CpuSnapshot cpu = cpuMonitor.sample();
        RamMonitor.RamSnapshot ram = ramMonitor.sample();
        TemperatureMonitor.TempSnapshot temp = tempMonitor.sample();
        boolean whiteMode = "white".equals(settings.getHudColor());

        tvFps.setText(currentFps + " FPS");
        tvFps.setTextColor(whiteMode ? 0xFFFFFFFF : 0xFFFF2020);
        tvTemp.setText(String.format(Locale.US, "%.1f°C", temp.temperatureC));
        tvTemp.setTextColor(temp.isHighThermal ? 0xFFFF2020 : (whiteMode ? 0xFFFFFFFF : 0xFFFFB020));
        tvCpuRam.setText(String.format(Locale.US, "C:%d%% R:%d%%", cpu.usagePercent, ram.usagePercent));
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "ANGKOR GAMING HUD",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Keeps the floating performance HUD active");
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
                this, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bolt)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("Floating FPS & Telemetry HUD active")
                .setContentIntent(pi)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        handler.removeCallbacksAndMessages(null);
        if (fpsMonitor != null) {
            fpsMonitor.stop();
        }
        if (windowManager != null && hudView != null) {
            try {
                windowManager.removeView(hudView);
            } catch (Exception ignored) {
            }
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
