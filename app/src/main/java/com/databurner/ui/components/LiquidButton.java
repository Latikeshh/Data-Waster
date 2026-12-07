package com.databurner.ui.components;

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
import com.databurner.ui.liquid.LiquidGlassView;

/**
 * Liquid Glass Button: A capsule-shaped LiquidGlassView with an embedded text label.
 * Out-of-the-box support for liquid press feedback, text auto-contrast brightness switching,
 * and custom text/tint properties.
 *
 * Usage in XML:
 * <pre>
 * &lt;com.databurner.ui.components.LiquidButton
 *     android:layout_width="wrap_content"
 *     android:layout_height="wrap_content"
 *     android:text="Get Started" /&gt;
 * </pre>
 *
 * Usage in Java:
 * <pre>
 * LiquidButton button = new LiquidButton(context);
 * button.setText("Get Started");
 * button.setOnClickListener(v -> { ... });
 * </pre>
 */
public class LiquidButton extends LiquidGlassView {

    private final TextView textView;
    private boolean autoTextColor = true;

    public LiquidButton(@NonNull Context context) {
        this(context, null, 0);
    }

    public LiquidButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public LiquidButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        textView = new TextView(context);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(Gravity.CENTER);
        textView.setMaxLines(1);

        int hPadding = dpToPx(26);
        int vPadding = dpToPx(14);
        textView.setPadding(hPadding, vPadding, hPadding, vPadding);

        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        addView(textView, lp);

        applyAutoTextColor(isOverLightBackground());

        if (attrs != null) {
            parseButtonAttributes(context, attrs);
        }
    }

    private void parseButtonAttributes(Context context, AttributeSet attrs) {
        TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.LiquidButton);
        try {
            if (ta.hasValue(R.styleable.LiquidButton_android_text)) {
                CharSequence txt = ta.getText(R.styleable.LiquidButton_android_text);
                if (txt != null) {
                    textView.setText(txt);
                }
            }

            int sizePx = ta.getDimensionPixelSize(R.styleable.LiquidButton_android_textSize, 0);
            if (sizePx > 0) {
                textView.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx);
            }

            if (ta.hasValue(R.styleable.LiquidButton_android_textColor)) {
                int textColor = ta.getColor(R.styleable.LiquidButton_android_textColor, Color.WHITE);
                setTextColor(textColor);
            }
        } finally {
            ta.recycle();
        }
    }

    public CharSequence getText() {
        return textView.getText();
    }

    public void setText(CharSequence text) {
        textView.setText(text);
    }

    public TextView getTextView() {
        return textView;
    }

    public void setTextSize(float sp) {
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }

    public void setTextColor(int color) {
        this.autoTextColor = false;
        textView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
        textView.setTextColor(color);
    }

    @Override
    public void onAppearanceChanged(boolean isOverLight) {
        if (autoTextColor) {
            applyAutoTextColor(isOverLight);
        }
    }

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
