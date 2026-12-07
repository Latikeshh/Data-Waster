package com.databurner.ui.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.databurner.R;
import com.databurner.controller.DashboardController;
import com.databurner.controller.HeroCardController;
import com.databurner.service.BurnService;
import com.databurner.service.ServerManager;
import com.databurner.ui.components.BurnButton;
import com.databurner.ui.components.RealtimeSpeedChartView;
import com.databurner.ui.components.SpeedometerGaugeView;
import com.databurner.ui.dialogs.HudDiagnosticsDialog;
import com.databurner.ui.holders.FeatureCardHolder;
import com.databurner.ui.holders.StatCardHolder;
import com.databurner.util.PermissionHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.Locale;

/**
 * MainActivity handles dashboard controls, speed gauge, burn buttons,
 * and lifecycle scheduling. UI layout setup, 3D hero card flip state,
 * and permissions are delegated to specialized controllers/helpers.
 */
public class MainActivity extends AppCompatActivity {

    private TextView statusText, usedText, speedText, timeText, guardStatusBadge, peakText, avgText;
    private View statusDot;
    private SpeedometerGaugeView speedGaugeView;
    private RealtimeSpeedChartView speedChartView;
    private LinearProgressIndicator speedBar;
    private BurnButton startBtn, stopBtn;
    private MaterialButton quotaBtn;
    private MaterialSwitch guardSwitch;

    private final ServerManager serverManager = ServerManager.getInstance();
    private SharedPreferences prefs;

    private PermissionHelper permissionHelper;
    private HeroCardController heroCardController;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable updateRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Controllers & Helpers Initialization
        permissionHelper = new PermissionHelper(this);
        prefs = getSharedPreferences("burn_stats", MODE_PRIVATE);
        heroCardController = new HeroCardController(this, prefs);

        // Window Inset Routing
        DashboardController.applyWindowInsets(findViewById(R.id.main), R.id.appBarLayout, R.id.startBtn, 0);

        // Core View Bindings
        statusText = findViewById(R.id.statusText);
        speedText = findViewById(R.id.speedText);
        statusDot = findViewById(R.id.statusDot);
        speedGaugeView = findViewById(R.id.speedGaugeView);
        speedBar = findViewById(R.id.speedBar);
        speedChartView = findViewById(R.id.speedChartView);
        startBtn = findViewById(R.id.startBtn);
        stopBtn = findViewById(R.id.stopBtn);

        // 3D Hero Card Bindings & Flip Listener Setup
        heroCardController.initViews(findViewById(android.R.id.content), savedInstanceState);

        // Top Navigation Toolbar
        MaterialToolbar topAppBar = findViewById(R.id.topAppBar);
        DashboardController.setupToolbarMenu(this, topAppBar);

        // App Logo Preview Click Listener
        View logoHeaderContainer = findViewById(R.id.logoHeaderContainer);
        if (logoHeaderContainer != null) {
            logoHeaderContainer.setOnClickListener(v -> {
                triggerHapticFeedback(v);
                DashboardController.showLogoPreviewDialog(this);
            });
        }

        // Dashboard Stat & Feature Card Bindings
        initCards();

        // HUD Tile Click Listeners
        initHudDiagnosticsListeners();

        // Feature Action Listeners (Guard Switch, Target Quota)
        initFeatureListeners();

        // Start / Stop Burn Button Click Listeners
        initBurnButtonListeners();

        updateRunnable = new Runnable() {
            @Override
            public void run() {
                updateUI();
                handler.postDelayed(this, 1000);
            }
        };
    }

    private void initCards() {
        View root = findViewById(android.R.id.content);
        StatCardHolder statHolder = DashboardController.setupStatCards(this, root, prefs, this::updateUI);
        usedText = statHolder.usedText;
        timeText = statHolder.timeText;
        peakText = statHolder.peakText;
        avgText = statHolder.avgText;

        FeatureCardHolder featureHolder = DashboardController.bindFeatureCards(this, root);
        quotaBtn = featureHolder.quotaBtn;
        guardStatusBadge = featureHolder.guardStatusBadge;
        guardSwitch = featureHolder.guardSwitch;

        View cardPeak = root.findViewById(R.id.cardPeakWrapper);
        View cardAvg = root.findViewById(R.id.cardAvgWrapper);
        View.OnLongClickListener threadConfigListener = v -> {
            triggerHapticFeedback(v);
            DashboardController.showThreadSliderDialog(this, prefs, this::updateUI);
            return true;
        };
        if (cardPeak != null) cardPeak.setOnLongClickListener(threadConfigListener);
        if (cardAvg != null) cardAvg.setOnLongClickListener(threadConfigListener);
    }

    private void initHudDiagnosticsListeners() {
        View tileNetwork = findViewById(R.id.tileNetwork);
        View tileThreads = findViewById(R.id.tileThreads);
        View tileEngine = findViewById(R.id.tileEngine);
        View tileMemory = findViewById(R.id.tileMemory);

        if (tileNetwork != null) {
            tileNetwork.setOnClickListener(v -> {
                triggerHapticFeedback(v);
                HudDiagnosticsDialog.showNetworkDiagnostics(this);
            });
        }
        if (tileThreads != null) {
            tileThreads.setOnClickListener(v -> {
                triggerHapticFeedback(v);
                HudDiagnosticsDialog.showThreadDiagnostics(this, prefs);
            });
        }
        if (tileEngine != null) {
            tileEngine.setOnClickListener(v -> {
                triggerHapticFeedback(v);
                HudDiagnosticsDialog.showEngineDiagnostics(this, serverManager, prefs);
            });
        }
        if (tileMemory != null) {
            tileMemory.setOnClickListener(v -> {
                triggerHapticFeedback(v);
                HudDiagnosticsDialog.showMemoryDiagnostics(this, prefs);
            });
        }
    }

    private void initFeatureListeners() {
        if (guardSwitch != null) {
            guardSwitch.setChecked(prefs.getBoolean("guard_enabled", false));
            guardSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
                triggerHapticFeedback(buttonView);
                prefs.edit().putBoolean("guard_enabled", isChecked).apply();
                if (isChecked) {
                    Intent intent = new Intent(this, BurnService.class);
                    startForegroundService(intent);
                } else {
                    if (!prefs.getBoolean("service_running", false)) {
                        stopService(new Intent(this, BurnService.class));
                    }
                }
                updateUI();
            });
        }

        if (quotaBtn != null) {
            quotaBtn.setOnClickListener(v -> {
                triggerHapticFeedback(v);
                DashboardController.showQuotaSelectionDialog(
                        this,
                        prefs,
                        this::updateUI,
                        () -> DashboardController.showCustomQuotaInputDialog(this, prefs, this::updateUI)
                );
            });
        }
    }

    private void initBurnButtonListeners() {
        startBtn.setOnClickListener(v -> {
            triggerHapticFeedback(v);
            if (!permissionHelper.checkAllRequiredPermissions()) {
                return;
            }
            Intent startIntent = new Intent(this, BurnService.class);
            startIntent.setAction(BurnService.ACTION_START);
            startForegroundService(startIntent);
            prefs.edit()
                    .putBoolean("service_running", true)
                    .putFloat("speed_mb", 0f)
                    .putFloat("peak_speed", 0f)
                    .putFloat("avg_speed", 0f)
                    .apply();
            updateUI();
        });

        stopBtn.setOnClickListener(v -> {
            triggerHapticFeedback(v);
            stopService(new Intent(this, BurnService.class));
            prefs.edit().putBoolean("service_running", false).apply();
            updateUI();
        });
    }

    private void triggerHapticFeedback(View view) {
        if (view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (heroCardController != null) {
            heroCardController.onSaveInstanceState(outState);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(updateRunnable);
        if (permissionHelper != null) {
            permissionHelper.checkAllRequiredPermissions();
        }
        serverManager.startWebViewExtraction(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(updateRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (permissionHelper != null) {
            permissionHelper.dismissDialog();
        }
        if (heroCardController != null) {
            heroCardController.destroy();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (permissionHelper != null) {
            permissionHelper.checkAllRequiredPermissions();
        }
    }

    private void updateUI() {
        boolean running = prefs.getBoolean("service_running", false);
        boolean guardEnabled = prefs.getBoolean("guard_enabled", false);
        String status = prefs.getString("service_status", running ? "Burning Active" : "System Ready");
        long usedBytes = prefs.getLong("used_bytes", 0);
        float speedMB = prefs.getFloat("speed_mb", 0);
        float peakMB = prefs.getFloat("peak_speed", 0f);
        float avgMB = prefs.getFloat("avg_speed", 0f);
        long quotaMB = prefs.getLong("quota_mb", 0L);
        String time = prefs.getString("session_time", "00:00:00");

        statusText.setText(status);
        usedText.setText(DashboardController.formatData(usedBytes / (1024.0 * 1024.0)));
        speedText.setText(String.format(Locale.US, "%.2f", speedMB));
        timeText.setText(time);

        if (heroCardController != null && heroCardController.isCardFlipped()) {
            heroCardController.updateBackSideData();
        }

        if (peakText != null) {
            peakText.setText(String.format(Locale.US, "%.2f MB/s", peakMB));
        }

        if (avgText != null) {
            avgText.setText(String.format(Locale.US, "%.2f MB/s", avgMB));
        }

        if (quotaBtn != null) {
            quotaBtn.setText(DashboardController.getQuotaLabel(quotaMB));
        }

        if (speedGaugeView != null) {
            speedGaugeView.setSpeed(speedMB, peakMB);
        }

        if (speedChartView != null && running) {
            speedChartView.addSpeedSample(speedMB);
        }

        startBtn.setVisibility(running ? View.GONE : View.VISIBLE);
        stopBtn.setVisibility(running ? View.VISIBLE : View.GONE);
        startBtn.setEnabled(!running);
        stopBtn.setEnabled(running);

        if (statusDot != null) {
            statusDot.setBackgroundResource(running ? R.drawable.bg_status_dot_active : R.drawable.bg_status_dot_idle);
        }

        if (speedBar != null) {
            int progress = Math.min(100, Math.round(speedMB * 2.0f));
            speedBar.setProgress(progress, true);
        }

        if (guardStatusBadge != null) {
            guardStatusBadge.setText(guardEnabled ? "PROTECTED ON 5G" : "GUARD DISABLED");
            guardStatusBadge.setTextColor(getColor(guardEnabled ? R.color.tertiary_m3 : R.color.on_surface_variant));
        }
    }
}
