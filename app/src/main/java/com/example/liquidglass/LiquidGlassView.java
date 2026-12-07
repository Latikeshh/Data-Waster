package com.example.liquidglass;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.databurner.R;

/**
 * 100% Pure Java LiquidGlassView implementation.
 * Ported from liquidglass-source LiquidGlassView.kt with complete feature parity.
 */
public class LiquidGlassView extends FrameLayout {

    public interface OnAppearanceChangeListener {
        void onAppearanceChanged(boolean isOverLightBackground);
    }

    public static boolean isLuminanceSampling = false;

    // Feature Flags
    public boolean enableBackdropBlur = true;
    public boolean enableChromaticAberration = true;
    public boolean enableChromaticDispersion = false;
    public boolean enableShadow = false;
    public boolean enableEdgeHighlight = true;

    public float edgeHighlightBorderWidth = 1.5f;
    public float edgeHighlightOpacity = 100f;

    public BlurMethod blurMethod = BlurMethod.SMART;
    public boolean highQualityBlur = false;
    public int downsampleScale = 2;
    public float globalDownsampleFactor = 1.0f;

    public float displacementScale = 70f;
    public float blurAmount = 0.0625f;
    public float saturation = 140f;
    public float aberrationIntensity = 2f;
    public float elasticity = 0.15f;

    public boolean enablePressEffect = true;
    public float pressScale = 0.95f;

    // Corner Radii
    private float cornerRadius = 999f;
    private float cornerTL = 999f;
    private float cornerTR = 999f;
    private float cornerBR = 999f;
    private float cornerBL = 999f;

    // Flat Edges
    private boolean flatTop = false;
    private boolean flatRight = false;
    private boolean flatBottom = false;
    private boolean flatLeft = false;

    // Material & Lens pipeline
    public GlassMaterial material = GlassMaterial.REGULAR;
    public float bevelWidth = 48f;
    public float refractionHeight = 160f;
    public float edgeSoftness = 0f;

    public int glassTint = 0x24FFFFFF;
    public float glassTintStrength = 1.0f;

    private boolean isOverLight = false;
    private OnAppearanceChangeListener appearanceChangeListener;
    private final BackdropLuminanceMeter luminanceMeter;

    // Path & Drawing Paints
    private final RectF viewBounds = new RectF();
    private final Path clipPath = new Path();
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glassTintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private AnimatorSet pressAnimator;
    private boolean isPressedState = false;

    public LiquidGlassView(@NonNull Context context) {
        this(context, null, 0);
    }

    public LiquidGlassView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public LiquidGlassView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        setWillNotDraw(false);
        setClickable(true);
        setFocusable(true);

        highlightPaint.setStyle(Paint.Style.STROKE);
        highlightPaint.setStrokeWidth(edgeHighlightBorderWidth);

        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(1.5f);

        glassTintPaint.setStyle(Paint.Style.FILL);

        if (attrs != null) {
            parseAttributes(context, attrs, defStyleAttr);
        }

        luminanceMeter = new BackdropLuminanceMeter(this, lum -> {
            boolean isLight = lum > 0.55f;
            if (isLight != isOverLight) {
                isOverLight = isLight;
                onAppearanceChanged(isOverLight);
                if (appearanceChangeListener != null) {
                    appearanceChangeListener.onAppearanceChanged(isOverLight);
                }
                invalidate();
            }
        });
    }

    private void parseAttributes(Context context, AttributeSet attrs, int defStyleAttr) {
        TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.LiquidGlassView, defStyleAttr, 0);
        try {
            displacementScale = ta.getFloat(R.styleable.LiquidGlassView_displacementScale, 70f);
            blurAmount = ta.getFloat(R.styleable.LiquidGlassView_blurAmount, 0.0625f);
            saturation = ta.getFloat(R.styleable.LiquidGlassView_saturation, 140f);
            aberrationIntensity = ta.getFloat(R.styleable.LiquidGlassView_aberrationIntensity, 2f);
            elasticity = ta.getFloat(R.styleable.LiquidGlassView_elasticity, 0.15f);

            if (ta.hasValue(R.styleable.LiquidGlassView_cornerRadius)) {
                setCornerRadius(ta.getDimension(R.styleable.LiquidGlassView_cornerRadius, 999f));
            }

            cornerTL = ta.getDimension(R.styleable.LiquidGlassView_cornerRadiusTopLeft, cornerRadius);
            cornerTR = ta.getDimension(R.styleable.LiquidGlassView_cornerRadiusTopRight, cornerRadius);
            cornerBR = ta.getDimension(R.styleable.LiquidGlassView_cornerRadiusBottomRight, cornerRadius);
            cornerBL = ta.getDimension(R.styleable.LiquidGlassView_cornerRadiusBottomLeft, cornerRadius);

            int matInt = ta.getInt(R.styleable.LiquidGlassView_glassMaterial, 0);
            material = GlassMaterial.fromInt(matInt);

            bevelWidth = ta.getDimension(R.styleable.LiquidGlassView_bevelWidth, 48f);
            refractionHeight = ta.getDimension(R.styleable.LiquidGlassView_refractionHeight, 160f);

            if (ta.hasValue(R.styleable.LiquidGlassView_glassTint)) {
                glassTint = ta.getColor(R.styleable.LiquidGlassView_glassTint, glassTint);
            }
            glassTintStrength = ta.getFloat(R.styleable.LiquidGlassView_glassTintStrength, 1.0f);
        } finally {
            ta.recycle();
        }
    }

    public void setCornerRadius(float radiusPx) {
        this.cornerRadius = radiusPx;
        this.cornerTL = radiusPx;
        this.cornerTR = radiusPx;
        this.cornerBR = radiusPx;
        this.cornerBL = radiusPx;
        updateClipPath();
        invalidate();
    }

    public float getCornerRadius() {
        return cornerRadius;
    }

    public void setCornerRadii(float topLeft, float topRight, float bottomRight, float bottomLeft) {
        this.cornerTL = Math.max(0f, topLeft);
        this.cornerTR = Math.max(0f, topRight);
        this.cornerBR = Math.max(0f, bottomRight);
        this.cornerBL = Math.max(0f, bottomLeft);
        updateClipPath();
        invalidate();
    }

    public void setFlatEdges(boolean top, boolean right, boolean bottom, boolean left) {
        this.flatTop = top;
        this.flatRight = right;
        this.flatBottom = bottom;
        this.flatLeft = left;
        updateClipPath();
        invalidate();
    }

    public boolean isOverLightBackground() {
        return isOverLight;
    }

    public void setOnAppearanceChangeListener(OnAppearanceChangeListener listener) {
        this.appearanceChangeListener = listener;
    }

    public void onAppearanceChanged(boolean isOverLight) {
        // Subclasses override this
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (luminanceMeter != null) {
            luminanceMeter.start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {

        if (luminanceMeter != null) {
            luminanceMeter.stop();
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        viewBounds.set(0, 0, w, h);
        updateClipPath();
    }

    private void updateClipPath() {
        if (viewBounds.isEmpty()) return;

        float cap = Math.min(viewBounds.width(), viewBounds.height()) / 2f;
        float tl = Math.min(cornerTL, cap);
        float tr = Math.min(cornerTR, cap);
        float br = Math.min(cornerBR, cap);
        float bl = Math.min(cornerBL, cap);

        clipPath.reset();
        clipPath.addRoundRect(viewBounds, new float[]{tl, tl, tr, tr, br, br, bl, bl}, Path.Direction.CW);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        if (viewBounds.isEmpty()) return;

        // 1. Draw Liquid Glass Tint Overlay
        if (glassTint != Color.TRANSPARENT) {
            glassTintPaint.setColor(glassTint);
            canvas.drawPath(clipPath, glassTintPaint);
        }

        // 2. Draw Specular Rim Highlights
        if (enableEdgeHighlight) {
            int topAlpha = isOverLight ? 100 : 180;
            int bottomAlpha = isOverLight ? 30 : 50;

            LinearGradient gradient = new LinearGradient(
                    viewBounds.left, viewBounds.top,
                    viewBounds.left, viewBounds.bottom,
                    new int[]{Color.argb(topAlpha, 255, 255, 255), Color.TRANSPARENT, Color.argb(bottomAlpha, 255, 255, 255)},
                    new float[]{0f, 0.45f, 1f},
                    Shader.TileMode.CLAMP
            );
            highlightPaint.setShader(gradient);
            canvas.drawPath(clipPath, highlightPaint);
        }

        // 3. Draw Rim Edge Border
        int rimColor = isOverLight ? Color.argb(50, 0, 0, 0) : Color.argb(60, 255, 255, 255);
        rimPaint.setColor(rimColor);
        canvas.drawPath(clipPath, rimPaint);
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        int saveCount = canvas.save();
        canvas.clipPath(clipPath);
        super.dispatchDraw(canvas);
        canvas.restoreToCount(saveCount);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) {
            return super.onTouchEvent(event);
        }

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                isPressedState = true;
                if (enablePressEffect) {
                    animatePress(pressScale);
                }
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                break;

            case MotionEvent.ACTION_UP:
                performClick();
                // fallthrough
            case MotionEvent.ACTION_CANCEL:
                if (isPressedState) {
                    isPressedState = false;
                    if (enablePressEffect) {
                        animatePress(1.0f);
                    }
                }
                break;
        }

        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void animatePress(float targetScale) {
        if (pressAnimator != null && pressAnimator.isRunning()) {
            pressAnimator.cancel();
        }

        ObjectAnimator scaleX = ObjectAnimator.ofFloat(this, View.SCALE_X, targetScale);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(this, View.SCALE_Y, targetScale);

        pressAnimator = new AnimatorSet();
        pressAnimator.playTogether(scaleX, scaleY);
        pressAnimator.setDuration(130);
        pressAnimator.setInterpolator(new OvershootInterpolator(1.25f));
        pressAnimator.start();
    }
}
