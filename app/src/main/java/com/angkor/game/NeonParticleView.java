package com.angkor.game;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.Random;

/**
 * Ambient rising crimson ember particles drawn over the Angkor Wat background.
 */
public class NeonParticleView extends View {

    private static final int PARTICLE_COUNT = 28;
    private final float[] px = new float[PARTICLE_COUNT];
    private final float[] py = new float[PARTICLE_COUNT];
    private final float[] vy = new float[PARTICLE_COUNT];
    private final float[] vx = new float[PARTICLE_COUNT];
    private final float[] radius = new float[PARTICLE_COUNT];
    private final int[] alpha = new int[PARTICLE_COUNT];

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private boolean animationsEnabled = true;
    private boolean initialized = false;
    private long lastTickMs = 0L;

    public NeonParticleView(Context context) {
        super(context);
        init();
    }

    public NeonParticleView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public NeonParticleView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paint.setColor(0xFFFF3A3A);
        glowPaint.setColor(0x55FF2020);
    }

    public void setAnimationsEnabled(boolean enabled) {
        this.animationsEnabled = enabled;
        if (enabled) {
            invalidate();
        }
    }

    private void seedParticles(int w, int h) {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            px[i] = random.nextFloat() * w;
            py[i] = random.nextFloat() * h;
            vy[i] = 18f + random.nextFloat() * 44f;
            vx[i] = (random.nextFloat() - 0.5f) * 16f;
            radius[i] = 1.6f + random.nextFloat() * 2.8f;
            alpha[i] = 80 + random.nextInt(150);
        }
        initialized = true;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            seedParticles(w, h);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!animationsEnabled) return;

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (!initialized) {
            seedParticles(w, h);
        }

        long now = android.os.SystemClock.uptimeMillis();
        float dt = (lastTickMs == 0L) ? 0.016f : Math.min(0.05f, (now - lastTickMs) / 1000f);
        lastTickMs = now;

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            py[i] -= vy[i] * dt;
            px[i] += vx[i] * dt;

            if (py[i] < -10f || px[i] < -10f || px[i] > w + 10f) {
                px[i] = random.nextFloat() * w;
                py[i] = h + random.nextFloat() * 40f;
            }

            float fade = Math.max(0f, Math.min(1f, py[i] / (h * 0.85f)));
            int a = (int) (alpha[i] * fade);

            glowPaint.setAlpha(a / 2);
            canvas.drawCircle(px[i], py[i], radius[i] * 2.8f, glowPaint);

            paint.setAlpha(a);
            canvas.drawCircle(px[i], py[i], radius[i], paint);
        }

        postInvalidateOnAnimation();
    }
}
