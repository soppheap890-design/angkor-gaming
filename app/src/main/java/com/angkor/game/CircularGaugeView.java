package com.angkor.game;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import com.example.R;

/**
 * Animated circular esports performance gauge with neon red arc, tick marks, and pulsing ring.
 */
public class CircularGaugeView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scoreTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint statusTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF arcRect = new RectF();
    private float animatedScore = 88f;
    private float targetScore = 88f;
    private float pulseAngle = 0f;
    private boolean animationsEnabled = true;
    private String statusText = "OPTIMAL";
    private String subText = "SYSTEM SCORE";
    private String valueSuffix = "";
    private int accentPrimary = 0xFFFF2020;
    private int accentSecondary = 0xFF8B0000;
    private ValueAnimator scoreAnimator;

    public CircularGaugeView(Context context) {
        super(context);
        init(context);
    }

    public CircularGaugeView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public CircularGaugeView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setColor(0x44FFFFFF);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setColor(accentPrimary);

        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        glowPaint.setColor(0x66FF2020);

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setColor(0x66FF4444);

        innerRingPaint.setStyle(Paint.Style.STROKE);
        innerRingPaint.setColor(0x55FF2020);

        centerFillPaint.setStyle(Paint.Style.FILL);
        centerFillPaint.setColor(0xCC0D0E12);

        Typeface orbitron = ResourcesCompat.getFont(context, R.font.orbitron);
        Typeface rajdhani = ResourcesCompat.getFont(context, R.font.rajdhani);

        scoreTextPaint.setColor(0xFFFFFFFF);
        scoreTextPaint.setTextAlign(Paint.Align.CENTER);
        scoreTextPaint.setTypeface(orbitron != null ? orbitron : Typeface.DEFAULT_BOLD);

        statusTextPaint.setColor(accentPrimary);
        statusTextPaint.setTextAlign(Paint.Align.CENTER);
        statusTextPaint.setTypeface(orbitron != null ? orbitron : Typeface.DEFAULT_BOLD);

        subTextPaint.setColor(0xFF9297A3);
        subTextPaint.setTextAlign(Paint.Align.CENTER);
        subTextPaint.setTypeface(rajdhani != null ? rajdhani : Typeface.DEFAULT);
    }

    public void setAccentColor(int primary, int secondary) {
        this.accentPrimary = primary;
        this.accentSecondary = secondary;
        arcPaint.setColor(primary);
        glowPaint.setColor((primary & 0x00FFFFFF) | 0x55000000);
        innerRingPaint.setColor((primary & 0x00FFFFFF) | 0x44000000);
        statusTextPaint.setColor(primary);
        tickPaint.setColor((primary & 0x00FFFFFF) | 0x55000000);
        invalidate();
    }

    public void setValueSuffix(String suffix) {
        this.valueSuffix = suffix != null ? suffix : "";
        invalidate();
    }

    public void setAnimationsEnabled(boolean enabled) {
        this.animationsEnabled = enabled;
        if (enabled) invalidate();
    }

    public void setScore(int score, String status, String subLabel) {
        this.targetScore = Math.max(0, Math.min(100, score));
        if (status != null) this.statusText = status;
        if (subLabel != null) this.subText = subLabel;

        if (!animationsEnabled) {
            animatedScore = targetScore;
            invalidate();
            return;
        }
        if (scoreAnimator != null) {
            scoreAnimator.cancel();
        }
        scoreAnimator = ValueAnimator.ofFloat(animatedScore, targetScore);
        scoreAnimator.setDuration(600);
        scoreAnimator.setInterpolator(new DecelerateInterpolator());
        scoreAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                animatedScore = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        scoreAnimator.start();
    }

    public void triggerBoostPulse() {
        if (!animationsEnabled) return;
        ValueAnimator boost = ValueAnimator.ofFloat(0f, 360f);
        boost.setDuration(900);
        boost.setInterpolator(new DecelerateInterpolator());
        boost.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                pulseAngle = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        boost.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (scoreAnimator != null) {
            scoreAnimator.cancel();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float size = Math.min(w, h);
        if (size <= 0) return;

        float cx = w / 2f;
        float cy = h / 2f;
        float stroke = size * 0.055f;
        float pad = stroke * 1.9f;
        float radius = (size / 2f) - pad;

        // Translucent dark cockpit disk
        canvas.drawCircle(cx, cy, radius * 0.88f, centerFillPaint);

        // Inner dashed tech ring
        innerRingPaint.setStrokeWidth(Math.max(1.5f, size * 0.008f));
        canvas.drawCircle(cx, cy, radius * 0.82f, innerRingPaint);

        // Subtle outer tick marks around dial
        tickPaint.setStrokeWidth(Math.max(1.5f, size * 0.009f));
        for (int i = 0; i < 36; i++) {
            double ang = Math.toRadians(i * 10 - 90);
            float innerR = radius + stroke * 0.72f;
            float outerR = radius + stroke * (i % 3 == 0 ? 1.32f : 1.0f);
            tickPaint.setAlpha(i % 3 == 0 ? 180 : 80);
            canvas.drawLine(
                    cx + (float) (Math.cos(ang) * innerR),
                    cy + (float) (Math.sin(ang) * innerR),
                    cx + (float) (Math.cos(ang) * outerR),
                    cy + (float) (Math.sin(ang) * outerR),
                    tickPaint
            );
        }

        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius);

        // Background track (270 degrees arc)
        float startAngle = 135f;
        float maxSweep = 270f;
        trackPaint.setStrokeWidth(stroke);
        canvas.drawArc(arcRect, startAngle, maxSweep, false, trackPaint);

        // Active sweep arc with gradient
        float activeSweep = (animatedScore / 100f) * maxSweep;
        glowPaint.setStrokeWidth(stroke * 2.0f);
        canvas.drawArc(arcRect, startAngle, activeSweep, false, glowPaint);

        int highlight = (accentPrimary == 0xFFFF2020) ? 0xFFFF6B3D : 0xFF7DD3FC;
        SweepGradient gradient = new SweepGradient(cx, cy,
                new int[]{accentSecondary, accentPrimary, highlight, accentSecondary}, null);
        arcPaint.setShader(gradient);
        arcPaint.setStrokeWidth(stroke);
        canvas.drawArc(arcRect, startAngle, activeSweep, false, arcPaint);

        // Animated rotating scanner dot on outer edge
        if (animationsEnabled) {
            pulseAngle = (pulseAngle + 1.2f) % 360f;
            double scanRad = Math.toRadians(pulseAngle);
            float sx = cx + (float) (Math.cos(scanRad) * (radius + stroke * 0.5f));
            float sy = cy + (float) (Math.sin(scanRad) * (radius + stroke * 0.5f));
            glowPaint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(sx, sy, stroke * 0.65f, glowPaint);
            glowPaint.setStyle(Paint.Style.STROKE);
        }

        // Center Score & Labels
        scoreTextPaint.setTextSize(size * (valueSuffix.isEmpty() ? 0.23f : 0.20f));
        canvas.drawText(Math.round(animatedScore) + valueSuffix, cx, cy + size * 0.055f, scoreTextPaint);

        subTextPaint.setTextSize(size * 0.072f);
        canvas.drawText(subText, cx, cy - size * 0.145f, subTextPaint);

        statusTextPaint.setTextSize(size * 0.076f);
        canvas.drawText(statusText, cx, cy + size * 0.175f, statusTextPaint);

        if (animationsEnabled) {
            postInvalidateDelayed(32);
        }
    }
}
