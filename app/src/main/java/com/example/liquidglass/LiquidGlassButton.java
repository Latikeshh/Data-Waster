package com.example.liquidglass;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.databurner.R;

/**
 * 100% Pure Java LiquidGlassButton implementation.
 * Ported from liquidglass-source LiquidGlassButton.kt with complete feature parity.
 *
 * Usage in XML:
 * <pre>
 * &lt;com.example.liquidglass.LiquidGlassButton
 *     android:layout_width="wrap_content"
 *     android:layout_height="wrap_content"
 *     android:text="Get Started" /&gt;
 * </pre>
 *
 * Usage in Java:
 * <pre>
 * LiquidGlassButton button = new LiquidGlassButton(context);
 * button.setText("Get Started");
 * button.setOnClickListener(v -> { ... });
 * </pre>
 */
public class LiquidGlassButton extends LiquidGlassView {

    /** Inner TextView label (font/letter spacing/details set directly here) */
    public final TextView textView;

    /** Disables auto dark/light switching after explicit text color selection */
    private boolean autoTextColor = true;

    public LiquidGlassButton(@NonNull Context context) {
        this(context, null, 0);
    }

    public LiquidGlassButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public LiquidGlassButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        setClickable(true);
        setFocusable(true);

        textView = new TextView(context);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(Gravity.CENTER);
        textView.setMaxLines(1);

        int h = dpToPx(26);
        int v = dpToPx(14);
        textView.setPadding(h, v, h, v);

        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        addView(textView, lp);

        applyAutoTextColor(isOverLightBackground());

        if (attrs != null) {
            parseButtonAttributes(context, attrs);
        }
    }

    private void parseButtonAttributes(Context context, AttributeSet attrs) {
        TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.LiquidGlassButton);
        try {
            if (ta.hasValue(R.styleable.LiquidGlassButton_android_text)) {
                CharSequence text = ta.getText(R.styleable.LiquidGlassButton_android_text);
                if (text != null) {
                    textView.setText(text);
                }
            }

            int sizePx = ta.getDimensionPixelSize(R.styleable.LiquidGlassButton_android_textSize, 0);
            if (sizePx > 0) {
                textView.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx);
            }

            if (ta.hasValue(R.styleable.LiquidGlassButton_android_textColor)) {
                setTextColor(ta.getColor(R.styleable.LiquidGlassButton_android_textColor, Color.WHITE));
            }
        } finally {
            ta.recycle();
        }
    }

    public CharSequence getText() {
        return textView.getText();
    }

    public void setText(CharSequence value) {
        textView.setText(value);
    }

    public void setTextSize(float sp) {
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }

    /** Explicitly specify text color (disables auto-contrast & text shadow) */
    public void setTextColor(int color) {
        autoTextColor = false;
        textView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
        textView.setTextColor(color);
    }

    @Override
    public void onAppearanceChanged(boolean isOverLight) {
        if (autoTextColor) {
            applyAutoTextColor(isOverLight);
        }
    }

    /** Dark background: white text + shadow; Light background: dark text without shadow */
    private void applyAutoTextColor(boolean isOverLight) {
        if (isOverLight) {
            textView.setTextColor(0xDE000000);
            textView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
        } else {
            textView.setTextColor(Color.WHITE);
            textView.setShadowLayer(8f, 0f, 2f, Color.BLACK);
        }
    }

    private int dpToPx(float dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }
}
