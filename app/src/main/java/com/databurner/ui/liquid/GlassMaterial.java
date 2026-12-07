package com.databurner.ui.liquid;

public enum GlassMaterial {
    REGULAR(0),
    CLEAR(1),
    THICK(2),
    THIN(3),
    DYNAMIC(4);

    final int value;

    GlassMaterial(int value) {
        this.value = value;
    }

    public static GlassMaterial fromInt(int value) {
        for (GlassMaterial m : values()) {
            if (m.value == value) return m;
        }
        return REGULAR;
    }
}
