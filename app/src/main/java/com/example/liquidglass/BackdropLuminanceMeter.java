package com.example.liquidglass;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;

class BackdropLuminanceMeter {

    public interface LuminanceCallback {
        void onLuminance(float luminance);
    }

    private static final int SAMPLE_SIZE = 24;
    private static final float EMA_ALPHA = 0.35f;
    private static final float OVER_LIGHT_ON = 0.60f;
    private static final float OVER_LIGHT_OFF = 0.45f;

    public static float measureBitmap(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) return 0.5f;
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        if (w <= 0 || h <= 0) return 0.5f;

        int grid = 8;
        int stepX = Math.max(1, w / grid);
        int stepY = Math.max(1, h / grid);

        float sum = 0f;
        int count = 0;
        for (int y = stepY / 2; y < h; y += stepY) {
            for (int x = stepX / 2; x < w; x += stepX) {
                int c = bitmap.getPixel(x, y);
                sum += 0.2126f * Color.red(c) + 0.7152f * Color.green(c) + 0.0722f * Color.blue(c);
                count++;
            }
        }

        if (count > 0) {
            float val = sum / count / 255f;
            return Math.max(0f, Math.min(1f, val));
        }
        return 0.5f;
    }

    private final LiquidGlassView view;
    private final LuminanceCallback callback;
    private long intervalMs = 350L;

    private float smoothedLuminance = 0.5f;
    private boolean isOverLight = false;
    private boolean running = false;
    private Bitmap sampleBitmap = null;

    private final int[] location = new int[2];
    private final int[] parentLocation = new int[2];

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            sampleFromParent();
            view.postDelayed(this, intervalMs);
        }
    };

    public BackdropLuminanceMeter(LiquidGlassView view, LuminanceCallback callback) {
        this.view = view;
        this.callback = callback;
    }

    public void start() {
        if (running) return;
        running = true;
        view.postDelayed(tick, intervalMs);
    }

    public void stop() {
        running = false;
        view.removeCallbacks(tick);
        if (sampleBitmap != null && !sampleBitmap.isRecycled()) {
            sampleBitmap.recycle();
            sampleBitmap = null;
        }
    }

    private void sampleFromParent() {
        View parent = (View) view.getParent();
        if (parent == null) return;
        int w = view.getWidth();
        int h = view.getHeight();
        if (w <= 0 || h <= 0) return;

        if (sampleBitmap == null || sampleBitmap.isRecycled()) {
            sampleBitmap = Bitmap.createBitmap(SAMPLE_SIZE, SAMPLE_SIZE, Bitmap.Config.ARGB_8888);
        }
        sampleBitmap.eraseColor(Color.GRAY);

        try {
            Canvas canvas = new Canvas(sampleBitmap);
            view.getLocationOnScreen(location);
            parent.getLocationOnScreen(parentLocation);
            float offsetX = (float) (location[0] - parentLocation[0]);
            float offsetY = (float) (location[1] - parentLocation[1]);

            canvas.scale((float) SAMPLE_SIZE / w, (float) SAMPLE_SIZE / h);
            canvas.translate(-offsetX, -offsetY);

            LiquidGlassView.isLuminanceSampling = true;
            try {
                parent.draw(canvas);
            } finally {
                LiquidGlassView.isLuminanceSampling = false;
            }
        } catch (Exception ignored) {
            return;
        }

        submit(measureBitmap(sampleBitmap));
    }

    public void submit(float luminance) {
        smoothedLuminance += (luminance - smoothedLuminance) * EMA_ALPHA;

        if (!isOverLight && smoothedLuminance > OVER_LIGHT_ON) {
            isOverLight = true;
        } else if (isOverLight && smoothedLuminance < OVER_LIGHT_OFF) {
            isOverLight = false;
        }

        if (callback != null) {
            callback.onLuminance(smoothedLuminance);
        }
    }

    public boolean isOverLight() {
        return isOverLight;
    }

    public float getSmoothedLuminance() {
        return smoothedLuminance;
    }
}
