package com.example.liquidglass;

public enum GlassMaterial {
    REGULAR(1.0f, 0.0f, true, 0x24FFFFFF, 1.0f),
    CLEAR(0.35f, 0.16f, false, 0x14FFFFFF, 1.2f);

    public final float blurScale;
    public final float dimAmount;
    public final boolean adaptiveTint;
    public final int baseTint;
    public final float specBoost;

    GlassMaterial(float blurScale, float dimAmount, boolean adaptiveTint, int baseTint, float specBoost) {
        this.blurScale = blurScale;
        this.dimAmount = dimAmount;
        this.adaptiveTint = adaptiveTint;
        this.baseTint = baseTint;
        this.specBoost = specBoost;
    }

    public static GlassMaterial fromInt(int value) {
        if (value == 1) return CLEAR;
        return REGULAR;
    }
}
