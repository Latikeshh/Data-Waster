package com.databurner.ui.components;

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
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.appcompat.widget.AppCompatButton;

import com.databurner.R;

/**
 * Customized Inbuilt-Themed Java Button component for DataBurner.
 * Contains built-in visual styling, pill corner radii, press spring scaling,
 * icon rendering, auto-contrast text colors, and theme variant configurations.
 */
public class BurnButton extends AppCompatButton {

    public enum Style {
        PRIMARY(0),
        SECONDARY(1),
        OUTLINED(2),
        DANGER(3);

        final int value;

        Style(int value) {
            this.value = value;
        }

        public static Style fromInt(int value) {
            for (Style s : values()) {
                if (s.value == value) return s;
            }
            return PRIMARY;
        }
    }

    // Default Theme Palette Definitions
    private static final int COLOR_PRIMARY_BG = Color.parseColor("#A8C7FF");      // Light Blue Cyan Accent
    private static final int COLOR_SECONDARY_BG = Color.parseColor("#34D399");    // Neon Emerald Green
    private static final int COLOR_DARK_TEXT = Color.parseColor("#0F111A");       // Dark Surface Text
    private static final int COLOR_DANGER = Color.parseColor("#FFB4AB");          // M3 Error Red
    private static final int COLOR_SURFACE_STROKE = Color.parseColor("#282E44");  // Dark Surface Border

    private Style buttonStyle = Style.PRIMARY;
    private float cornerRadius = 0f; // 0 = automatic pill capsule radius
    private int customButtonColor = 0;
    private int customTextColor = 0;
    private int customStrokeColor = 0;
    private float strokeWidth = 0f;

    private Drawable iconDrawable = null;
    private int iconTint = 0;
    private int iconSize = 0;
    private int iconPadding = 0;

    private boolean enableGlow = true;
    private boolean enablePressEffect = true;

    // Drawing paints & bounds
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF buttonBounds = new RectF();
    private final Path cornerPath = new Path();

    // Animation & Touch State
    private AnimatorSet pressAnimator;
    private boolean isTouchDown = false;

    public BurnButton(@NonNull Context context) {
        super(context);
        init(context, null, 0);
    }

    public BurnButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs, 0);
    }

    public BurnButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs, defStyleAttr);
    }

    private void init(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        // Basic Button configuration defaults
        setGravity(android.view.Gravity.CENTER);
        setTransformationMethod(null); // Disable automatic uppercase transformation to respect letterSpacing
        setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        setLetterSpacing(0.08f);

        // Remove default Android button background drawable
        setBackground(null);

        iconPadding = dpToPx(8);

        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.BurnButton, defStyleAttr, 0);
            try {
                int styleInt = a.getInt(R.styleable.BurnButton_burnButtonStyle, 0);
                buttonStyle = Style.fromInt(styleInt);

                cornerRadius = a.getDimension(R.styleable.BurnButton_burnCornerRadius, 0f);
                customButtonColor = a.getColor(R.styleable.BurnButton_burnButtonColor, 0);
                customTextColor = a.getColor(R.styleable.BurnButton_burnTextColor, 0);
                customStrokeColor = a.getColor(R.styleable.BurnButton_burnStrokeColor, 0);
                strokeWidth = a.getDimension(R.styleable.BurnButton_burnStrokeWidth, 0f);

                if (a.hasValue(R.styleable.BurnButton_burnIcon)) {
                    int iconResId = a.getResourceId(R.styleable.BurnButton_burnIcon, 0);
                    if (iconResId != 0) {
                        iconDrawable = AppCompatResources.getDrawable(context, iconResId);
                    }
                }
                iconTint = a.getColor(R.styleable.BurnButton_burnIconTint, 0);
                iconSize = a.getDimensionPixelSize(R.styleable.BurnButton_burnIconSize, dpToPx(20));

                enableGlow = a.getBoolean(R.styleable.BurnButton_burnEnableGlow, true);
                enablePressEffect = a.getBoolean(R.styleable.BurnButton_burnEnablePressEffect, true);
            } finally {
                a.recycle();
            }
        }

        applyInbuiltTheme();
    }

    /**
     * Applies the selected inbuilt theme style (PRIMARY, SECONDARY, OUTLINED, DANGER).
     */
    public void applyInbuiltTheme() {
        int strokePx = strokeWidth > 0 ? (int) strokeWidth : dpToPx(1.5f);

        switch (buttonStyle) {
            case PRIMARY:
                int primaryColor = customButtonColor != 0 ? customButtonColor : COLOR_PRIMARY_BG;
                bgPaint.setColor(primaryColor);
                bgPaint.setStyle(Paint.Style.FILL);

                int primaryText = customTextColor != 0 ? customTextColor : COLOR_DARK_TEXT;
                setTextColor(primaryText);

                strokePaint.setStyle(Paint.Style.FILL);
                strokePaint.setColor(Color.TRANSPARENT);
                if (iconTint == 0) iconTint = primaryText;
                break;

            case SECONDARY:
                int secColor = customButtonColor != 0 ? customButtonColor : COLOR_SECONDARY_BG;
                bgPaint.setColor(secColor);
                bgPaint.setStyle(Paint.Style.FILL);

                int secText = customTextColor != 0 ? customTextColor : COLOR_DARK_TEXT;
                setTextColor(secText);

                strokePaint.setStyle(Paint.Style.FILL);
                strokePaint.setColor(Color.TRANSPARENT);
                if (iconTint == 0) iconTint = secText;
                break;

            case OUTLINED:
                bgPaint.setColor(Color.TRANSPARENT);
                bgPaint.setStyle(Paint.Style.FILL);

                int outlinedColor = customButtonColor != 0 ? customButtonColor : COLOR_PRIMARY_BG;
                int strokeCol = customStrokeColor != 0 ? customStrokeColor : outlinedColor;

                strokePaint.setStyle(Paint.Style.STROKE);
                strokePaint.setStrokeWidth(strokePx);
                strokePaint.setColor(strokeCol);

                int outlinedText = customTextColor != 0 ? customTextColor : outlinedColor;
                setTextColor(outlinedText);

                if (iconTint == 0) iconTint = outlinedText;
                break;

            case DANGER:
                bgPaint.setColor(Color.TRANSPARENT);
                bgPaint.setStyle(Paint.Style.FILL);

                int dangerColor = customButtonColor != 0 ? customButtonColor : COLOR_DANGER;

                strokePaint.setStyle(Paint.Style.STROKE);
                strokePaint.setStrokeWidth(strokePx);
                strokePaint.setColor(dangerColor);

                int dangerText = customTextColor != 0 ? customTextColor : dangerColor;
                setTextColor(dangerText);

                if (iconTint == 0) iconTint = dangerText;
                break;
        }

        // Apply Icon compounding / tinting
        updateIconDrawable();
        invalidate();
    }

    private void updateIconDrawable() {
        if (iconDrawable != null) {
            Drawable iconCopy = iconDrawable.mutate();
            if (iconTint != 0) {
                iconCopy.setTint(iconTint);
            }
            int targetSize = iconSize > 0 ? iconSize : dpToPx(20);
            iconCopy.setBounds(0, 0, targetSize, targetSize);
            setCompoundDrawablesRelative(iconCopy, null, null, null);
            setCompoundDrawablePadding(iconPadding);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float inset = strokePaint.getStyle() == Paint.Style.STROKE ? strokePaint.getStrokeWidth() / 2f : 0f;
        buttonBounds.set(inset, inset, w - inset, h - inset);

        float effectiveRadius = cornerRadius > 0 ? cornerRadius : (h / 2f); // Capsule pill shape by default
        cornerPath.reset();
        cornerPath.addRoundRect(buttonBounds, effectiveRadius, effectiveRadius, Path.Direction.CW);

        // Update gradient shader for solid/filled variants
        if (bgPaint.getStyle() == Paint.Style.FILL && bgPaint.getColor() != Color.TRANSPARENT) {
            int baseColor = bgPaint.getColor();
            int highlightColor = lightenColor(baseColor, 0.15f);
            LinearGradient gradient = new LinearGradient(
                    0, 0, 0, h,
                    new int[]{highlightColor, baseColor},
                    new float[]{0f, 1f},
                    Shader.TileMode.CLAMP
            );
            bgPaint.setShader(gradient);
        } else {
            bgPaint.setShader(null);
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        canvas.save();
        float effectiveRadius = cornerRadius > 0 ? cornerRadius : (getHeight() / 2f);

        // 1. Draw Glow Shadow if enabled
        if (enableGlow && isEnabled() && bgPaint.getColor() != Color.TRANSPARENT) {
            glowPaint.setColor(bgPaint.getColor());
            glowPaint.setAlpha(60);
            canvas.drawRoundRect(buttonBounds, effectiveRadius, effectiveRadius, glowPaint);
        }

        // 2. Draw Main Background Fill
        canvas.drawRoundRect(buttonBounds, effectiveRadius, effectiveRadius, bgPaint);

        // 3. Draw Stroke Outline if present
        if (strokePaint.getStyle() == Paint.Style.STROKE) {
            canvas.drawRoundRect(buttonBounds, effectiveRadius, effectiveRadius, strokePaint);
        }

        canvas.restore();

        // 4. Draw Text & Icons via super call
        super.onDraw(canvas);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) {
            return super.onTouchEvent(event);
        }

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                isTouchDown = true;
                if (enablePressEffect) {
                    animateScale(0.95f);
                }
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                break;

            case MotionEvent.ACTION_UP:
                performClick();
                // fallthrough
            case MotionEvent.ACTION_CANCEL:
                if (isTouchDown) {
                    isTouchDown = false;
                    if (enablePressEffect) {
                        animateScale(1.0f);
                    }
                }
                break;
        }

        return super.onTouchEvent(event);
    }

    private void animateScale(float targetScale) {
        if (pressAnimator != null && pressAnimator.isRunning()) {
            pressAnimator.cancel();
        }

        ObjectAnimator scaleX = ObjectAnimator.ofFloat(this, View.SCALE_X, targetScale);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(this, View.SCALE_Y, targetScale);

        pressAnimator = new AnimatorSet();
        pressAnimator.playTogether(scaleX, scaleY);
        pressAnimator.setDuration(120);
        pressAnimator.setInterpolator(new OvershootInterpolator(1.2f));
        pressAnimator.start();
    }

    // --- Programmatic Configuration APIs ---

    public void setButtonStyle(@NonNull Style style) {
        this.buttonStyle = style;
        applyInbuiltTheme();
    }

    public Style getButtonStyle() {
        return buttonStyle;
    }

    public void setCornerRadiusDp(float dp) {
        this.cornerRadius = dpToPx(dp);
        requestLayout();
        invalidate();
    }

    public void setCustomButtonColor(@ColorInt int color) {
        this.customButtonColor = color;
        applyInbuiltTheme();
    }

    public void setCustomTextColor(@ColorInt int color) {
        this.customTextColor = color;
        applyInbuiltTheme();
    }

    public void setIconResource(@DrawableRes int resId) {
        this.iconDrawable = AppCompatResources.getDrawable(getContext(), resId);
        updateIconDrawable();
        invalidate();
    }

    public void setIconTint(@ColorInt int color) {
        this.iconTint = color;
        updateIconDrawable();
        invalidate();
    }

    public void setEnableGlow(boolean enable) {
        this.enableGlow = enable;
        invalidate();
    }

    public void setEnablePressEffect(boolean enable) {
        this.enablePressEffect = enable;
    }

    // Helper utilities
    private int dpToPx(float dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int lightenColor(int color, float factor) {
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        int a = Color.alpha(color);

        r = (int) Math.min(255, r + (255 - r) * factor);
        g = (int) Math.min(255, g + (255 - g) * factor);
        b = (int) Math.min(255, b + (255 - b) * factor);

        return Color.argb(a, r, g, b);
    }
}
