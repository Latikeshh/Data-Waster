package com.databurner.ui.liquid;

import android.graphics.Bitmap;
import android.graphics.Color;

public class BackdropLuminanceMeter {

    public interface OnLuminanceChangeListener {
        void onLuminanceChanged(boolean isOverLightBackground);
    }

    private OnLuminanceChangeListener listener;
    private boolean lastIsLight = false;

    public void setOnLuminanceChangeListener(OnLuminanceChangeListener listener) {
        this.listener = listener;
    }

    public void sampleLuminance(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) return;

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width <= 0 || height <= 0) return;

        long totalLuminance = 0;
        int count = 0;

        int stepX = Math.max(1, width / 6);
        int stepY = Math.max(1, height / 6);

        for (int y = stepY / 2; y < height; y += stepY) {
            for (int x = stepX / 2; x < width; x += stepX) {
                int pixel = bitmap.getPixel(x, y);
                int r = Color.red(pixel);
                int g = Color.green(pixel);
                int b = Color.blue(pixel);
                int lum = (int) (0.299 * r + 0.587 * g + 0.114 * b);
                totalLuminance += lum;
                count++;
            }
        }

        if (count > 0) {
            int avgLum = (int) (totalLuminance / count);
            boolean isLight = avgLum > 140;
            if (isLight != lastIsLight) {
                lastIsLight = isLight;
                if (listener != null) {
                    listener.onLuminanceChanged(isLight);
                }
            }
        }
    }

    public boolean isOverLightBackground() {
        return lastIsLight;
    }
}
