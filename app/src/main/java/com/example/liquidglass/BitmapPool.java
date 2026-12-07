package com.example.liquidglass;

import android.graphics.Bitmap;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class BitmapPool {

    private static final int MAX_POOL_SIZE = 20;

    private static volatile BitmapPool instance;

    public static BitmapPool getInstance() {
        if (instance == null) {
            synchronized (BitmapPool.class) {
                if (instance == null) {
                    instance = new BitmapPool();
                }
            }
        }
        return instance;
    }

    private final ConcurrentHashMap<String, List<Bitmap>> pool = new ConcurrentHashMap<>();
    private int totalSize = 0;

    public Bitmap get(int width, int height, Bitmap.Config config) {
        if (config == null) config = Bitmap.Config.ARGB_8888;
        String key = makeKey(width, height, config);

        synchronized (pool) {
            List<Bitmap> list = pool.get(key);
            if (list != null && !list.isEmpty()) {
                Bitmap bitmap = list.remove(list.size() - 1);
                totalSize--;
                bitmap.eraseColor(0);
                return bitmap;
            }
        }

        return Bitmap.createBitmap(width, height, config);
    }

    public boolean put(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) {
            return false;
        }

        synchronized (pool) {
            if (totalSize >= MAX_POOL_SIZE) {
                bitmap.recycle();
                return false;
            }

            Bitmap.Config config = bitmap.getConfig() != null ? bitmap.getConfig() : Bitmap.Config.ARGB_8888;
            String key = makeKey(bitmap.getWidth(), bitmap.getHeight(), config);
            List<Bitmap> list = pool.computeIfAbsent(key, k -> new ArrayList<>());

            list.add(bitmap);
            totalSize++;
            return true;
        }
    }

    public void clear() {
        synchronized (pool) {
            for (List<Bitmap> list : pool.values()) {
                for (Bitmap b : list) {
                    if (b != null && !b.isRecycled()) {
                        b.recycle();
                    }
                }
                list.clear();
            }
            pool.clear();
            totalSize = 0;
        }
    }

    private String makeKey(int width, int height, Bitmap.Config config) {
        return width + "_" + height + "_" + config.name();
    }
}
