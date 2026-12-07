package com.databurner.util;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;

import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * PermissionHelper manages mandatory permissions (Phone State, Notifications, Storage,
 * and Battery Optimization exemption) for Data Burner activities.
 */
public class PermissionHelper {

    private final Activity activity;
    private AlertDialog permissionDialog;

    public PermissionHelper(Activity activity) {
        this.activity = activity;
    }

    public boolean checkAllRequiredPermissions() {
        if (activity == null || activity.isFinishing()) return false;

        boolean needPhoneState = ActivityCompat.checkSelfPermission(activity, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED;
        boolean needNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;

        boolean needStorage = (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) &&
                ActivityCompat.checkSelfPermission(activity, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED;

        PowerManager pm = (PowerManager) activity.getSystemService(Context.POWER_SERVICE);
        boolean needBatteryOptimization = (pm != null && !pm.isIgnoringBatteryOptimizations(activity.getPackageName()));

        if (needPhoneState || needNotification || needStorage || needBatteryOptimization) {
            showMandatoryPermissionDialog(needPhoneState, needNotification, needBatteryOptimization, needStorage);
            return false;
        }

        dismissDialog();
        return true;
    }

    private void showMandatoryPermissionDialog(boolean needPhoneState, boolean needNotification, boolean needBatteryOptimization, boolean needStorage) {
        if (permissionDialog != null && permissionDialog.isShowing()) {
            return;
        }

        StringBuilder msg = new StringBuilder("Data Burner requires the following permissions to function properly:\n\n");
        if (needPhoneState) {
            msg.append("• Phone State: Detect 5G/4G cellular network status.\n");
        }
        if (needNotification) {
            msg.append("• Notifications: Show active speed & status bar notifications.\n");
        }
        if (needStorage) {
            msg.append("• Storage Permission: Save accelerated downloads (APKs, ISOs, ZIPs) to your Downloads folder.\n");
        }
        if (needBatteryOptimization) {
            msg.append("• Unrestricted Battery: Keep streaming data when screen is OFF or using other apps.\n");
        }
        msg.append("\nPlease tap 'Grant Permissions' to allow these required features.");

        permissionDialog = new MaterialAlertDialogBuilder(activity)
                .setTitle("Mandatory Permissions Required")
                .setMessage(msg.toString())
                .setCancelable(false)
                .setPositiveButton("Grant Permissions", (dialog, which) -> {
                    permissionDialog = null;
                    if (needPhoneState || needNotification || needStorage) {
                        List<String> list = new ArrayList<>();
                        if (needPhoneState) list.add(Manifest.permission.READ_PHONE_STATE);
                        if (needNotification) list.add(Manifest.permission.POST_NOTIFICATIONS);
                        if (needStorage) {
                            list.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
                            list.add(Manifest.permission.READ_EXTERNAL_STORAGE);
                        }
                        ActivityCompat.requestPermissions(activity, list.toArray(new String[0]), 100);
                    } else if (needBatteryOptimization) {
                        try {
                            Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                            intent.setData(android.net.Uri.parse("package:" + activity.getPackageName()));
                            activity.startActivity(intent);
                        } catch (Exception e) {
                            try {
                                Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                                intent.setData(android.net.Uri.parse("package:" + activity.getPackageName()));
                                activity.startActivity(intent);
                            } catch (Exception ignored) {}
                        }
                    }
                })
                .setNegativeButton("App Settings", (dialog, which) -> {
                    permissionDialog = null;
                    try {
                        Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(android.net.Uri.parse("package:" + activity.getPackageName()));
                        activity.startActivity(intent);
                    } catch (Exception ignored) {}
                })
                .show();
    }

    public void dismissDialog() {
        if (permissionDialog != null && permissionDialog.isShowing()) {
            permissionDialog.dismiss();
            permissionDialog = null;
        }
    }
}
