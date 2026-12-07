package com.databurner.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.databurner.R;
import com.databurner.ui.components.BurnButton;
import com.example.liquidglass.LiquidGlassButton;

/**
 * Showcase Trial Activity demonstrating custom Java buttons (BurnButton & 100% Pure Java LiquidGlassButton).
 */
public class TrialActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trial);

        BurnButton btnBurnPrimary = findViewById(R.id.btnBurnPrimary);
        BurnButton btnBurnSecondary = findViewById(R.id.btnBurnSecondary);
        BurnButton btnBurnOutlined = findViewById(R.id.btnBurnOutlined);
        BurnButton btnBurnDanger = findViewById(R.id.btnBurnDanger);

        LiquidGlassButton btnLiquidOne = findViewById(R.id.btnLiquidOne);
        LiquidGlassButton btnLiquidTwo = findViewById(R.id.btnLiquidTwo);

        BurnButton btnLaunchMain = findViewById(R.id.btnLaunchMain);

        if (btnBurnPrimary != null) {
            btnBurnPrimary.setOnClickListener(v -> showToast(v, "Primary Cyan BurnButton Clicked!"));
        }

        if (btnBurnSecondary != null) {
            btnBurnSecondary.setOnClickListener(v -> showToast(v, "Secondary Emerald BurnButton Clicked!"));
        }

        if (btnBurnOutlined != null) {
            btnBurnOutlined.setOnClickListener(v -> showToast(v, "Outlined BurnButton Clicked!"));
        }

        if (btnBurnDanger != null) {
            btnBurnDanger.setOnClickListener(v -> showToast(v, "Danger Red BurnButton Clicked!"));
        }

        if (btnLiquidOne != null) {
            btnLiquidOne.setOnClickListener(v -> showToast(v, "Liquid Glass Action 1 Clicked!"));
        }

        if (btnLiquidTwo != null) {
            btnLiquidTwo.setOnClickListener(v -> showToast(v, "Cyan Tint Liquid Button Clicked!"));
        }

        if (btnLaunchMain != null) {
            btnLaunchMain.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                Intent intent = new Intent(TrialActivity.this, MainActivity.class);
                startActivity(intent);
            });
        }
    }

    private void showToast(View view, String message) {
        if (view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
