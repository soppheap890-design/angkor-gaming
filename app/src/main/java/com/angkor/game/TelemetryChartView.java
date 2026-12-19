package com.angkor.game;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Real-time smooth glowing line + area chart rendered with Android Canvas.
 */
public class TelemetryChartView extends View {

    private final List<Float> values = new ArrayList<>();
    private final int maxPoints = 30;
    private float minVal = 0f;
    private float maxVal = 100f;
    private int accentColor = 0xFFFF2020;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path linePath = new Path();
    private final Path fillPath = new Path();
    private String unit = "%";

    public TelemetryChartView(Context context) {
        super(context);
        init();
    }

    public TelemetryChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public TelemetryChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        gridPaint.setColor(0x22FFFFFF);
        gridPaint.setStrokeWidth(1.5f);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(4.5f);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setColor(accentColor);

        fillPaint.setStyle(Paint.Style.FILL);

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(accentColor);

        textPaint.setColor(0x99FFFFFF);
        textPaint.setTextSize(26f);

        // Initialize with zero baseline so graph frame looks clean immediately
        for (int i = 0; i < 12; i++) {
            values.add(0f);
        }
    }

    public void configure(float minVal, float maxVal, int accentColor, String unit) {
        this.minVal = minVal;
        this.maxVal = Math.max(minVal + 1f, maxVal);
        this.accentColor = accentColor;
        this.unit = unit != null ? unit : "";
        linePaint.setColor(accentColor);
        dotPaint.setColor(accentColor);
        invalidate();
    }

    public void addValue(float value) {
        values.add(value);
        while (values.size() > maxPoints) {
            values.remove(0);
        }
        invalidate();
    }

    public void setValues(List<Float> newValues) {
        values.clear();
        if (newValues != null) {
            values.addAll(newValues);
        }
        if (values.size() < 2) {
            values.add(0, 0f);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float padLeft = 16f;
        float padRight = 16f;
        float padTop = 24f;
        float padBottom = 24f;
        float cw = w - padLeft - padRight;
        float ch = h - padTop - padBottom;

        // Draw horizontal grid lines
        for (int i = 0; i <= 4; i++) {
            float y = padTop + (ch * i / 4f);
            canvas.drawLine(padLeft, y, w - padRight, y, gridPaint);
        }

        // Top & bottom range labels
        canvas.drawText(Math.round(maxVal) + unit, padLeft + 4f, padTop + 20f, textPaint);
        canvas.drawText(Math.round(minVal) + unit, padLeft + 4f, h - padBottom - 6f, textPaint);

        if (values.size() < 2) return;

        float range = Math.max(1f, maxVal - minVal);
        float stepX = cw / (values.size() - 1);

        linePath.reset();
        fillPath.reset();

        float lastX = padLeft;
        float lastY = padTop + ch;

        for (int i = 0; i < values.size(); i++) {
            float v = Math.max(minVal, Math.min(maxVal, values.get(i)));
            float norm = (v - minVal) / range;
            float x = padLeft + i * stepX;
            float y = padTop + ch - (norm * ch);

            if (i == 0) {
                linePath.moveTo(x, y);
                fillPath.moveTo(x, padTop + ch);
                fillPath.lineTo(x, y);
            } else {
                linePath.lineTo(x, y);
                fillPath.lineTo(x, y);
            }
            lastX = x;
            lastY = y;
        }

        fillPath.lineTo(lastX, padTop + ch);
        fillPath.close();

        int fillStart = (accentColor & 0x00FFFFFF) | 0x66000000;
        int fillEnd = (accentColor & 0x00FFFFFF) | 0x05000000;
        fillPaint.setShader(new LinearGradient(0, padTop, 0, padTop + ch,
                fillStart, fillEnd, Shader.TileMode.CLAMP));

        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(linePath, linePaint);

        // Latest value beacon dot
        dotPaint.setAlpha(90);
        canvas.drawCircle(lastX, lastY, 14f, dotPaint);
        dotPaint.setAlpha(255);
        canvas.drawCircle(lastX, lastY, 6.5f, dotPaint);
    }
}
