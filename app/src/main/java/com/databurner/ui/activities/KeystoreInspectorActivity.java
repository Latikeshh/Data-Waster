package com.databurner.ui.activities;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.HapticFeedbackConstants;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.databurner.R;
import com.databurner.controller.DashboardController;
import com.databurner.util.KeystoreInspectorHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

/**
 * In-App Keystore Inspector Utility (Internal / Personal Use).
 * Direct zero-password inspection of ANY keystore file (.jks, .p12, .keystore, .class, .txt, etc.).
 */
public class KeystoreInspectorActivity extends AppCompatActivity {

    public static final String EXTRA_INITIAL_PATH = "initial_path";

    private EditText pathInput;
    private TextView resultsText;
    private Uri pickedFileUri = null;
    private String currentExtractedReport = "";

    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    pickedFileUri = result.getData().getData();
                    String fileName = KeystoreInspectorHelper.getFileNameFromUri(this, pickedFileUri);
                    pathInput.setText(pickedFileUri.toString());
                    Toast.makeText(this, "Inspecting: " + fileName, Toast.LENGTH_SHORT).show();
                    inspectKeystoreDirectly();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_keystore_inspector);

        DashboardController.applyWindowInsets(findViewById(R.id.keystoreInspectorMain), R.id.keystoreAppBarLayout, 0, R.id.keystoreScrollView);

        MaterialToolbar toolbar = findViewById(R.id.keystoreToolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                finish();
            });
        }

        pathInput = findViewById(R.id.pathInput);
        resultsText = findViewById(R.id.resultsText);
        MaterialButton inspectBtn = findViewById(R.id.inspectBtn);
        MaterialButton copyBtn = findViewById(R.id.copyBtn);
        MaterialButton pickFileBtn = findViewById(R.id.pickFileBtn);

        // File Picker for ANY file (.jks, .p12, .keystore, .class, .txt, etc.)
        if (pickFileBtn != null) {
            pickFileBtn.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("*/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                filePickerLauncher.launch(Intent.createChooser(intent, "Select Keystore File"));
            });
        }

        // Action Buttons
        if (inspectBtn != null) {
            inspectBtn.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                inspectKeystoreDirectly();
            });
        }

        if (copyBtn != null) {
            copyBtn.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                if (!TextUtils.isEmpty(currentExtractedReport)) {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData clip = ClipData.newPlainText("Keystore Details", currentExtractedReport);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(clip);
                        Toast.makeText(this, "Keystore details copied to clipboard!", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, "No report available. Select a file first.", Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Process Extras if passed
        String extraPath = getIntent().getStringExtra(EXTRA_INITIAL_PATH);
        if (!TextUtils.isEmpty(extraPath)) {
            pathInput.setText(extraPath);
            inspectKeystoreDirectly();
        } else {
            // Default load asset if present
            pathInput.setText("app/src/main/assets/laki.class");
            inspectKeystoreDirectly();
        }
    }

    private void inspectKeystoreDirectly() {
        String pathStr = pathInput.getText() != null ? pathInput.getText().toString().trim() : "";
        currentExtractedReport = KeystoreInspectorHelper.inspectKeystore(this, pickedFileUri, pathStr);
        if (resultsText != null) {
            resultsText.setText(currentExtractedReport);
        }
    }
}
