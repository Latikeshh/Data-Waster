package com.databurner.ui.liquid;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

public class GlassLensRenderer {

    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bevelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float bevelWidth = 0f;
    private float refractionHeight = 0f;
    private int glassTint = Color.TRANSPARENT;

    public GlassLensRenderer() {
        highlightPaint.setStyle(Paint.Style.STROKE);
        highlightPaint.setStrokeWidth(2.5f);

        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(1.5f);

        bevelPaint.setStyle(Paint.Style.FILL);
    }

    public void setBevelWidth(float bevelWidth) {
        this.bevelWidth = bevelWidth;
    }

    public void setRefractionHeight(float refractionHeight) {
        this.refractionHeight = refractionHeight;
    }

    public void setGlassTint(int glassTint) {
        this.glassTint = glassTint;
    }

    public void drawGlassHighlights(Canvas canvas, RectF bounds, float cornerRadius, Path cornerPath, boolean isOverLight) {
        if (bounds.isEmpty()) return;

        int topHighlight = isOverLight ? Color.argb(120, 255, 255, 255) : Color.argb(180, 255, 255, 255);
        int bottomHighlight = isOverLight ? Color.argb(40, 0, 0, 0) : Color.argb(40, 255, 255, 255);

        LinearGradient gradient = new LinearGradient(
                bounds.left, bounds.top,
                bounds.left, bounds.bottom,
                new int[]{topHighlight, Color.TRANSPARENT, bottomHighlight},
                new float[]{0f, 0.4f, 1f},
                Shader.TileMode.CLAMP
        );
        highlightPaint.setShader(gradient);

        canvas.drawPath(cornerPath, highlightPaint);

        if (glassTint != Color.TRANSPARENT) {
            bevelPaint.setColor(glassTint);
            canvas.drawPath(cornerPath, bevelPaint);
        }

        int rimColor = isOverLight ? Color.argb(60, 0, 0, 0) : Color.argb(70, 255, 255, 255);
        rimPaint.setColor(rimColor);
        canvas.drawPath(cornerPath, rimPaint);
    }
}
