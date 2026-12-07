package com.databurner.controller;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Bundle;

import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.databurner.R;
import com.databurner.service.BurnService;
import com.google.android.material.card.MaterialCardView;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * HeroCardController manages the 3D Hero Card flip animation,
 * view bindings, and back-side system diagnostic telemetry (RAM, IP, Transport, Threads).
 */
public class HeroCardController {

    private static final String KEY_CARD_FLIPPED = "is_card_flipped";

    private final Activity activity;
    private final SharedPreferences prefs;

    private MaterialCardView heroCard;
    private View heroCardFront;
    private View heroCardBack;

    private TextView backTransportText;
    private TextView backIpText;
    private TextView backThreadsText;
    private TextView backThreadsMaxText;
    private TextView backEngineModeText;
    private TextView backProtocolText;
    private TextView backRamText;
    private TextView backMemorySubText;
    private ImageView backNetworkIcon;
    private ProgressBar backThreadsProgressBar;

    private boolean isCardFlipped = false;
    private boolean isFlipping = false;

    private final ExecutorService asyncExecutor = Executors.newSingleThreadExecutor();
    private String cachedIpAddress = "10.45.12.89";
    private String cachedRamUsage = "24.5 MB RAM";
    private long lastAsyncCheckTime = 0L;

    public HeroCardController(Activity activity, SharedPreferences prefs) {
        this.activity = activity;
        this.prefs = prefs;
    }

    public void initViews(View root, Bundle savedInstanceState) {
        heroCard = root.findViewById(R.id.heroCard);
        heroCardFront = root.findViewById(R.id.heroCardFront);
        heroCardBack = root.findViewById(R.id.heroCardBack);

        backTransportText = root.findViewById(R.id.backTransportText);
        backIpText = root.findViewById(R.id.backIpText);
        backThreadsText = root.findViewById(R.id.backThreadsText);
        backThreadsMaxText = root.findViewById(R.id.backThreadsMaxText);
        backEngineModeText = root.findViewById(R.id.backEngineModeText);
        backProtocolText = root.findViewById(R.id.backProtocolText);
        backRamText = root.findViewById(R.id.backRamText);
        backMemorySubText = root.findViewById(R.id.backMemorySubText);
        backNetworkIcon = root.findViewById(R.id.backNetworkIcon);
        backThreadsProgressBar = root.findViewById(R.id.backThreadsProgressBar);

        float scale = activity.getResources().getDisplayMetrics().density;
        float distance = 8000 * scale;
        if (heroCardFront != null) heroCardFront.setCameraDistance(distance);
        if (heroCardBack != null) heroCardBack.setCameraDistance(distance);

        if (savedInstanceState != null) {
            isCardFlipped = savedInstanceState.getBoolean(KEY_CARD_FLIPPED, false);
            if (isCardFlipped && heroCardFront != null && heroCardBack != null) {
                heroCardFront.setVisibility(View.GONE);
                heroCardBack.setVisibility(View.VISIBLE);
            }
        }

        if (heroCard != null) {
            heroCard.setOnClickListener(v -> {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                toggleCardFlip();
            });
        }
    }

    public boolean isCardFlipped() {
        return isCardFlipped;
    }

    public void onSaveInstanceState(Bundle outState) {
        if (outState != null) {
            outState.putBoolean(KEY_CARD_FLIPPED, isCardFlipped);
        }
    }

    public void toggleCardFlip() {
        if (isFlipping || heroCardFront == null || heroCardBack == null) return;
        isFlipping = true;

        if (!isCardFlipped) {
            updateBackSideData();
            heroCardFront.animate()
                    .rotationY(90f)
                    .setDuration(220)
                    .withEndAction(() -> {
                        heroCardFront.setVisibility(View.GONE);
                        heroCardBack.setRotationY(-90f);
                        heroCardBack.setVisibility(View.VISIBLE);
                        heroCardBack.animate()
                                .rotationY(0f)
                                .setDuration(220)
                                .withEndAction(() -> {
                                    isCardFlipped = true;
                                    isFlipping = false;
                                })
                                .start();
                    })
                    .start();
        } else {
            heroCardBack.animate()
                    .rotationY(90f)
                    .setDuration(220)
                    .withEndAction(() -> {
                        heroCardBack.setVisibility(View.GONE);
                        heroCardFront.setRotationY(-90f);
                        heroCardFront.setVisibility(View.VISIBLE);
                        heroCardFront.animate()
                                .rotationY(0f)
                                .setDuration(220)
                                .withEndAction(() -> {
                                    isCardFlipped = false;
                                    isFlipping = false;
                                })
                                .start();
                    })
                    .start();
        }
    }

    public void updateBackSideData() {
        boolean running = prefs.getBoolean("service_running", false);
        int activeThreads = BurnService.getActiveThreads();
        String httpStatus = BurnService.getLastResponseStatus();
        String transport = fetchNetworkTransportType();

        if (backTransportText != null) {
            backTransportText.setText(running ? transport : "IDLE");
        }
        if (backNetworkIcon != null) {
            boolean isWifi = transport.contains("Wi-Fi");
            backNetworkIcon.setImageResource(isWifi ? R.drawable.ic_wifi : R.drawable.ic_shield_5g);
        }
        if (backIpText != null) {
            backIpText.setText(cachedIpAddress);
        }
        int maxThreads = prefs.getInt("thread_count", 20);
        int currentActiveThreads = running ? activeThreads : 0;
        if (backThreadsText != null) {
            backThreadsText.setText(running ? activeThreads + " Active" : "0 Active");
        }
        if (backThreadsProgressBar != null) {
            int pct = maxThreads > 0 ? Math.min(100, Math.round((currentActiveThreads / (float) maxThreads) * 100)) : 0;
            backThreadsProgressBar.setProgress(pct, true);
        }
        if (backThreadsMaxText != null) {
            backThreadsMaxText.setText(currentActiveThreads + " / " + maxThreads + " Max");
        }
        if (backEngineModeText != null) {
            backEngineModeText.setText("CDN MIRRORS");
        }
        if (backProtocolText != null) {
            backProtocolText.setText(running ? httpStatus + " • Running" : "Standby");
        }
        if (backRamText != null) {
            backRamText.setText(cachedRamUsage);
        }
        if (backMemorySubText != null) {
            Runtime runtime = Runtime.getRuntime();
            long usedMemMB = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
            long maxMemMB = runtime.maxMemory() / (1024 * 1024);
            int pct = maxMemMB > 0 ? (int) ((usedMemMB * 100) / maxMemMB) : 0;
            int batt = fetchBatteryLevel();
            backMemorySubText.setText(pct + "% Heap • 🔋 " + batt + "%");
        }

        // Offload Network & RAM I/O to background thread
        long now = System.currentTimeMillis();
        if (now - lastAsyncCheckTime > 3000L) {
            lastAsyncCheckTime = now;
            asyncExecutor.execute(() -> {
                String ip = fetchLocalIpAddressAsync();
                String ram = fetchAppRamUsageAsync();
                activity.runOnUiThread(() -> {
                    cachedIpAddress = ip;
                    cachedRamUsage = ram;
                    if (backIpText != null) backIpText.setText(cachedIpAddress);
                    if (backRamText != null) backRamText.setText(cachedRamUsage);
                });
            });
        }
    }

    private String fetchNetworkTransportType() {
        try {
            ConnectivityManager cm = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                Network network = cm.getActiveNetwork();
                if (network != null) {
                    NetworkCapabilities caps = cm.getNetworkCapabilities(network);
                    if (caps != null) {
                        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "Wi-Fi High Speed";
                        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return "5G NR";
                        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return "Ethernet";
                    }
                }
            }
        } catch (Exception ignored) {}
        return "5G NR";
    }

    private int fetchBatteryLevel() {
        try {
            IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            Intent batteryStatus = activity.registerReceiver(null, ifilter);
            if (batteryStatus != null) {
                int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                if (level >= 0 && scale > 0) {
                    return Math.round((level / (float) scale) * 100);
                }
            }
        } catch (Exception ignored) {}
        return 95;
    }

    private String fetchLocalIpAddressAsync() {
        try {
            for (Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces(); en.hasMoreElements();) {
                NetworkInterface intf = en.nextElement();
                for (Enumeration<InetAddress> enumIpAddr = intf.getInetAddresses(); enumIpAddr.hasMoreElements();) {
                    InetAddress inetAddress = enumIpAddr.nextElement();
                    if (!inetAddress.isLoopbackAddress() && inetAddress instanceof Inet4Address) {
                        return inetAddress.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}
        return "10.45.12.89";
    }

    private String fetchAppRamUsageAsync() {
        try {
            Runtime runtime = Runtime.getRuntime();
            long usedMem = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
            return usedMem + " MB RAM";
        } catch (Exception ignored) {}
        return "24.5 MB RAM";
    }

    public void destroy() {
        asyncExecutor.shutdown();
    }
}
