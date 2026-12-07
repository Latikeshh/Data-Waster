package com.databurner.ui.components;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.liquidglass.LiquidGlassButton;

/**
 * Convenience subclass delegating directly to authentic 100% Pure Java LiquidGlassButton.
 */
public class LiquidButton extends LiquidGlassButton {

    public LiquidButton(@NonNull Context context) {
        super(context);
    }

    public LiquidButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public LiquidButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }
}
