package com.databurner.ui.liquid;

import android.graphics.Bitmap;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;

public class BitmapPool {

    private static final BitmapPool INSTANCE = new BitmapPool();
    private final Map<String, Queue<Bitmap>> pool = new HashMap<>();
    private static final int MAX_POOL_SIZE = 8;

    public static BitmapPool getInstance() {
        return INSTANCE;
    }

    public synchronized Bitmap acquire(int width, int height, Bitmap.Config config) {
        if (width <= 0 || height <= 0) return null;
        String key = width + "x" + height + "_" + config.name();
        Queue<Bitmap> queue = pool.get(key);
        if (queue != null && !queue.isEmpty()) {
            Bitmap b = queue.poll();
            if (b != null && !b.isRecycled() && b.getWidth() == width && b.getHeight() == height) {
                b.eraseColor(0);
                return b;
            }
        }
        return Bitmap.createBitmap(width, height, config);
    }

    public synchronized void release(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) return;
        String key = bitmap.getWidth() + "x" + bitmap.getHeight() + "_" + bitmap.getConfig().name();
        Queue<Bitmap> queue = pool.computeIfAbsent(key, k -> new ArrayDeque<>());
        if (queue.size() < MAX_POOL_SIZE) {
            queue.offer(bitmap);
        } else {
            bitmap.recycle();
        }
    }

    public synchronized void clear() {
        for (Queue<Bitmap> queue : pool.values()) {
            for (Bitmap b : queue) {
                if (b != null && !b.isRecycled()) {
                    b.recycle();
                }
            }
            queue.clear();
        }
        pool.clear();
    }
}
