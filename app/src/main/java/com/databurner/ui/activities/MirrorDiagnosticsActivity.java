package com.databurner.ui.activities;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.databurner.R;
import com.databurner.controller.DashboardController;
import com.databurner.controller.MirrorDiagnosticsController;
import com.databurner.service.ServerManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

public class MirrorDiagnosticsActivity extends AppCompatActivity {

    private final ServerManager serverManager = ServerManager.getInstance();
    private TextView mirrorsContainerText, summaryText;
    private MaterialButton tabExtractedBtn, tabPredefinedBtn;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable autoRefreshRunnable;
    private boolean showDynamicExtractedTab = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mirror_diagnostics);

        DashboardController.applyWindowInsets(findViewById(R.id.mirrorMain), R.id.appBarLayout, 0, R.id.mirrorScrollView);

        MaterialToolbar topAppBar = findViewById(R.id.topAppBar);
        if (topAppBar != null) {
            topAppBar.setNavigationOnClickListener(v -> finish());
        }

        mirrorsContainerText = findViewById(R.id.mirrorsContainerText);
        summaryText = findViewById(R.id.summaryText);
        tabExtractedBtn = findViewById(R.id.tabExtractedBtn);
        tabPredefinedBtn = findViewById(R.id.tabPredefinedBtn);
        MaterialButton reExtractBtn = findViewById(R.id.reExtractBtn);

        if (tabExtractedBtn != null) {
            tabExtractedBtn.setOnClickListener(v -> {
                showDynamicExtractedTab = true;
                updateTabStyles();
                loadMirrors();
            });
        }

        if (tabPredefinedBtn != null) {
            tabPredefinedBtn.setOnClickListener(v -> {
                showDynamicExtractedTab = false;
                updateTabStyles();
                loadMirrors();
            });
        }

        if (reExtractBtn != null) {
            reExtractBtn.setOnClickListener(v -> {
                serverManager.fetchAndValidateDynamicMirrorsAsync();
                serverManager.startWebViewExtraction(this);
                Toast.makeText(this, "Started Fresh Web Scrape & WebView Interceptor Pass", Toast.LENGTH_SHORT).show();
                handler.postDelayed(this::loadMirrors, 2000);
            });
        }

        autoRefreshRunnable = new Runnable() {
            @Override
            public void run() {
                loadMirrors();
                handler.postDelayed(this, 1000); // Live 1-second auto-refresh
            }
        };

        updateTabStyles();
        loadMirrors();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(autoRefreshRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(autoRefreshRunnable);
    }

    private void updateTabStyles() {
        if (tabExtractedBtn != null && tabPredefinedBtn != null) {
            if (showDynamicExtractedTab) {
                tabExtractedBtn.setTextColor(getColor(R.color.primary_m3));
                tabPredefinedBtn.setTextColor(getColor(R.color.on_surface_variant));
            } else {
                tabExtractedBtn.setTextColor(getColor(R.color.on_surface_variant));
                tabPredefinedBtn.setTextColor(getColor(R.color.primary_m3));
            }
        }
    }

    private void loadMirrors() {
        MirrorDiagnosticsController.DiagnosticsReport report = MirrorDiagnosticsController.buildReport(serverManager, showDynamicExtractedTab);
        if (summaryText != null) {
            summaryText.setText(report.summaryText);
        }
        if (mirrorsContainerText != null) {
            mirrorsContainerText.setText(report.contentText);
        }
    }
}
