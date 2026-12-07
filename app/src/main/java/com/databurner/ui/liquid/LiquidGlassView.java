package com.databurner.ui.liquid;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.databurner.R;

public class LiquidGlassView extends FrameLayout {

    public interface OnAppearanceChangeListener {
        void onAppearanceChanged(boolean isOverLightBackground);
    }

    private float cornerRadius = -1f; // -1 = pill capsule shape default
    private float cornerRadiusTL = 0f;
    private float cornerRadiusTR = 0f;
    private float cornerRadiusBR = 0f;
    private float cornerRadiusBL = 0f;

    private GlassMaterial glassMaterial = GlassMaterial.REGULAR;
    private int glassTint = Color.parseColor("#1Fffffff"); // 12% white liquid tint default
    private float glassTintStrength = 1.0f;
    private float bevelWidth = 0f;
    private float refractionHeight = 0f;

    private boolean enablePressEffect = true;
    private boolean isOverLightBackground = false;

    private final RectF bounds = new RectF();
    private final Path clipPath = new Path();
    private final GlassLensRenderer lensRenderer = new GlassLensRenderer();
    private final BackdropLuminanceMeter luminanceMeter = new BackdropLuminanceMeter();
    private OnAppearanceChangeListener appearanceChangeListener;

    private AnimatorSet pressAnimator;
    private boolean isPressedState = false;

    public LiquidGlassView(@NonNull Context context) {
        super(context);
        init(context, null, 0);
    }

    public LiquidGlassView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs, 0);
    }

    public LiquidGlassView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs, defStyleAttr);
    }

    private void init(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        setWillNotDraw(false);
        setClickable(true);
        setFocusable(true);

        if (attrs != null) {
            TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.LiquidGlassView, defStyleAttr, 0);
            try {
                cornerRadius = ta.getDimension(R.styleable.LiquidGlassView_liquidCornerRadius, -1f);
                cornerRadiusTL = ta.getDimension(R.styleable.LiquidGlassView_liquidCornerRadiusTopLeft, 0f);
                cornerRadiusTR = ta.getDimension(R.styleable.LiquidGlassView_liquidCornerRadiusTopRight, 0f);
                cornerRadiusBR = ta.getDimension(R.styleable.LiquidGlassView_liquidCornerRadiusBottomRight, 0f);
                cornerRadiusBL = ta.getDimension(R.styleable.LiquidGlassView_liquidCornerRadiusBottomLeft, 0f);

                int matInt = ta.getInt(R.styleable.LiquidGlassView_liquidGlassMaterial, 0);
                glassMaterial = GlassMaterial.fromInt(matInt);

                if (ta.hasValue(R.styleable.LiquidGlassView_liquidGlassTint)) {
                    glassTint = ta.getColor(R.styleable.LiquidGlassView_liquidGlassTint, glassTint);
                }
                glassTintStrength = ta.getFloat(R.styleable.LiquidGlassView_liquidGlassTintStrength, 1.0f);
                bevelWidth = ta.getDimension(R.styleable.LiquidGlassView_liquidBevelWidth, 0f);
                refractionHeight = ta.getDimension(R.styleable.LiquidGlassView_liquidRefractionHeight, 0f);
            } finally {
                ta.recycle();
            }
        }

        lensRenderer.setBevelWidth(bevelWidth);
        lensRenderer.setRefractionHeight(refractionHeight);
        lensRenderer.setGlassTint(glassTint);

        luminanceMeter.setOnLuminanceChangeListener(isOverLight -> {
            isOverLightBackground = isOverLight;
            onAppearanceChanged(isOverLight);
            if (appearanceChangeListener != null) {
                appearanceChangeListener.onAppearanceChanged(isOverLight);
            }
            invalidate();
        });
    }

    public void setOnAppearanceChangeListener(OnAppearanceChangeListener listener) {
        this.appearanceChangeListener = listener;
    }

    public boolean isOverLightBackground() {
        return isOverLightBackground;
    }

    public void onAppearanceChanged(boolean isOverLight) {
        // To be overridden by subclasses like LiquidButton
    }

    public void setGlassCornerRadius(float radiusPx) {
        this.cornerRadius = radiusPx;
        updateClipPath();
        invalidate();
    }

    public void setGlassTint(int color) {
        this.glassTint = color;
        lensRenderer.setGlassTint(color);
        invalidate();
    }

    public void setEnablePressEffect(boolean enable) {
        this.enablePressEffect = enable;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        bounds.set(0, 0, w, h);
        updateClipPath();
    }

    private void updateClipPath() {
        if (bounds.isEmpty()) return;

        float effectiveRadius = cornerRadius >= 0 ? cornerRadius : (bounds.height() / 2f);
        clipPath.reset();

        if (cornerRadiusTL > 0 || cornerRadiusTR > 0 || cornerRadiusBR > 0 || cornerRadiusBL > 0) {
            float tl = cornerRadiusTL > 0 ? cornerRadiusTL : effectiveRadius;
            float tr = cornerRadiusTR > 0 ? cornerRadiusTR : effectiveRadius;
            float br = cornerRadiusBR > 0 ? cornerRadiusBR : effectiveRadius;
            float bl = cornerRadiusBL > 0 ? cornerRadiusBL : effectiveRadius;

            float[] radii = new float[]{tl, tl, tr, tr, br, br, bl, bl};
            clipPath.addRoundRect(bounds, radii, Path.Direction.CW);
        } else {
            clipPath.addRoundRect(bounds, effectiveRadius, effectiveRadius, Path.Direction.CW);
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        float effectiveRadius = cornerRadius >= 0 ? cornerRadius : (bounds.height() / 2f);
        lensRenderer.drawGlassHighlights(canvas, bounds, effectiveRadius, clipPath, isOverLightBackground);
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
                    animatePress(0.94f);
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
        pressAnimator.setDuration(140);
        pressAnimator.setInterpolator(new OvershootInterpolator(1.3f));
        pressAnimator.start();
    }
}
