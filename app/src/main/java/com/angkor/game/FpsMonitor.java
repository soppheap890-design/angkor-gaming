package com.angkor.game;

import android.content.Context;
import android.view.Choreographer;
import android.view.Display;
import android.view.WindowManager;

/**
 * Measures real Choreographer UI/overlay render frame cadence.
 * Note: Android prevents non-root apps from reading another app's private frame buffer FPS.
 */
public class FpsMonitor implements Choreographer.FrameCallback {

    public interface FpsListener {
        void onFpsUpdated(int currentFps, float targetRefreshRate);
    }

    private final Choreographer choreographer;
    private final float targetRefreshRate;
    private FpsListener listener;
    private boolean running = false;

    private long windowStartNs = 0L;
    private int frameCount = 0;
    private int lastFps = 0;

    public FpsMonitor(Context context) {
        this.choreographer = Choreographer.getInstance();
        float rate = 60f;
        try {
            WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            if (wm != null) {
                Display display = wm.getDefaultDisplay();
                if (display != null) {
                    rate = display.getRefreshRate();
                }
            }
        } catch (Exception ignored) {
        }
        this.targetRefreshRate = Math.max(30f, rate);
        this.lastFps = Math.round(this.targetRefreshRate);
    }

    public void setListener(FpsListener listener) {
        this.listener = listener;
    }

    public void start() {
        if (running) return;
        running = true;
        windowStartNs = 0L;
        frameCount = 0;
        choreographer.postFrameCallback(this);
    }

    public void stop() {
        if (!running) return;
        running = false;
        choreographer.removeFrameCallback(this);
    }

    public int getLastFps() {
        return lastFps;
    }

    public float getTargetRefreshRate() {
        return targetRefreshRate;
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!running) return;

        if (windowStartNs == 0L) {
            windowStartNs = frameTimeNanos;
            frameCount = 0;
        }
        frameCount++;

        long elapsedNs = frameTimeNanos - windowStartNs;
        if (elapsedNs >= 500_000_000L) { // update every 500ms
            int measured = Math.round((frameCount * 1_000_000_000f) / elapsedNs);
            int maxCap = Math.round(targetRefreshRate);
            lastFps = Math.max(1, Math.min(maxCap > 0 ? maxCap : 120, measured));
            windowStartNs = frameTimeNanos;
            frameCount = 0;
            if (listener != null) {
                listener.onFpsUpdated(lastFps, targetRefreshRate);
            }
        }
        choreographer.postFrameCallback(this);
    }
}
