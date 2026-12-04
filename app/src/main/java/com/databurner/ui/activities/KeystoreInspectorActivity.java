package com.databurner.ui.activities;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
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
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPublicKey;
import java.text.SimpleDateFormat;
import java.util.Enumeration;
import java.util.Locale;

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
                    String fileName = getFileNameFromUri(pickedFileUri);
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
        String pathStr = pathInput.getText().toString().trim();

        if (TextUtils.isEmpty(pathStr) && pickedFileUri == null) {
            resultsText.setText("💡 Tap Browse to pick any .jks, .p12, .keystore, .class, or custom file.");
            return;
        }

        StringBuilder sb = new StringBuilder();
        try {
            // Automatic Direct Password Attempt List
            String[] candidatePasswords = new String[]{"123456", "popopop", "", "password", "android", "changeit"};
            String[] formatsToTry = new String[]{"PKCS12", "JKS", "JCEKS", KeyStore.getDefaultType()};

            KeyStore keyStore = null;
            String detectedFormat = null;
            String matchedPassword = null;
            Exception lastException = null;

            outerLoop:
            for (String format : formatsToTry) {
                for (String pass : candidatePasswords) {
                    InputStream is = null;
                    try {
                        is = openInputStream(pathStr);
                        if (is == null) continue;

                        KeyStore ks = KeyStore.getInstance(format);
                        ks.load(is, pass != null ? pass.toCharArray() : new char[0]);
                        keyStore = ks;
                        detectedFormat = format;
                        matchedPassword = pass;
                        break outerLoop;
                    } catch (Exception e) {
                        lastException = e;
                    } finally {
                        if (is != null) {
                            try { is.close(); } catch (Exception ignored) {}
                        }
                    }
                }
            }

            if (keyStore == null) {
                if (lastException != null) throw lastException;
                throw new Exception("Unable to open stream or authenticate keystore file: " + pathStr);
            }

            String displayFileName = pickedFileUri != null ? getFileNameFromUri(pickedFileUri) : pathStr;
            String lowerName = displayFileName.toLowerCase();

            String formatLabel = detectedFormat;
            int lastDotIndex = lowerName.lastIndexOf('.');
            if (lastDotIndex != -1) {
                String extension = lowerName.substring(lastDotIndex);
                if (!".p12".equals(extension) && !".pfx".equals(extension) && !".jks".equals(extension) && !".keystore".equals(extension)) {
                    formatLabel += " (disguised with " + extension + " extension)";
                }
            }

            sb.append("=========================================\n");
            sb.append("  KEYSTORE INSPECTOR REPORT (DIRECT)\n");
            sb.append("=========================================\n\n");

            sb.append("File Path / Uri: ").append(displayFileName).append("\n");
            sb.append("Keystore Format: ").append(formatLabel).append("\n");
            sb.append("Store Password: ").append(TextUtils.isEmpty(matchedPassword) ? "(None / Empty)" : matchedPassword).append("\n\n");

            Enumeration<String> aliases = keyStore.aliases();
            int aliasCount = 0;
            SimpleDateFormat dateFormat = new SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.US);

            while (aliases.hasMoreElements()) {
                aliasCount++;
                String alias = aliases.nextElement();

                sb.append("-----------------------------------------\n");
                sb.append("Key Alias: ").append(alias).append("\n");
                sb.append("Key Password: ").append(TextUtils.isEmpty(matchedPassword) ? "(None / Empty)" : matchedPassword).append("\n");

                boolean isKey = keyStore.isKeyEntry(alias);
                boolean isCert = keyStore.isCertificateEntry(alias);
                String entryType = isKey ? "PrivateKeyEntry" : (isCert ? "TrustedCertificateEntry" : "SecretKeyEntry");
                sb.append("Entry Type: ").append(entryType).append("\n");

                Certificate cert = keyStore.getCertificate(alias);
                if (cert instanceof X509Certificate) {
                    X509Certificate x509 = (X509Certificate) cert;

                    sb.append("Owner (Subject DN): ").append(x509.getSubjectDN().getName()).append("\n");
                    sb.append("Issuer DN: ").append(x509.getIssuerDN().getName()).append("\n");
                    sb.append("Serial Number (Hex): ").append(x509.getSerialNumber().toString(16)).append("\n");

                    if (x509.getNotBefore() != null) {
                        sb.append("Valid From: ").append(dateFormat.format(x509.getNotBefore())).append("\n");
                    }
                    if (x509.getNotAfter() != null) {
                        sb.append("Valid To: ").append(dateFormat.format(x509.getNotAfter())).append("\n");
                    }

                    sb.append("Signature Algorithm: ").append(x509.getSigAlgName()).append("\n");

                    if (x509.getPublicKey() instanceof RSAPublicKey) {
                        RSAPublicKey rsa = (RSAPublicKey) x509.getPublicKey();
                        sb.append("Subject Public Key: ").append(rsa.getModulus().bitLength()).append("-bit RSA key\n");
                    } else if (x509.getPublicKey() != null) {
                        sb.append("Subject Public Key: ").append(x509.getPublicKey().getAlgorithm()).append("\n");
                    }

                    sb.append("Version: ").append(x509.getVersion()).append("\n\n");

                    sb.append("Certificate Fingerprints:\n");
                    sb.append("  SHA-1:   ").append(getFingerprint(x509, "SHA-1")).append("\n");
                    sb.append("  SHA-256: ").append(getFingerprint(x509, "SHA-256")).append("\n");
                }
                sb.append("-----------------------------------------\n");
            }

            if (aliasCount == 0) {
                sb.append("⚠️ Keystore opened successfully, but contains 0 entries.\n");
            }

            currentExtractedReport = sb.toString();
            resultsText.setText(currentExtractedReport);

        } catch (Exception e) {
            sb.setLength(0);
            sb.append("❌ Keystore Inspection Failed!\n\n");
            sb.append("Reason: ").append(e.getMessage() != null ? e.getMessage() : e.toString()).append("\n\n");
            sb.append("Target Input: ").append(pickedFileUri != null ? pickedFileUri.toString() : pathStr).append("\n\n");
            sb.append("Troubleshooting:\n");
            sb.append("1. Verify the file is a valid keystore.\n");
            sb.append("2. Ensure the file is not corrupted or locked.");

            currentExtractedReport = sb.toString();
            resultsText.setText(currentExtractedReport);
        }
    }

    private InputStream openInputStream(String pathStr) throws Exception {
        if (pickedFileUri != null) {
            return getContentResolver().openInputStream(pickedFileUri);
        }

        if (TextUtils.isEmpty(pathStr)) return null;

        if (pathStr.startsWith("app/src/main/assets/")) {
            String assetName = pathStr.replace("app/src/main/assets/", "");
            return getAssets().open(assetName);
        } else if (pathStr.startsWith("assets/")) {
            String assetName = pathStr.replace("assets/", "");
            return getAssets().open(assetName);
        } else if (!pathStr.contains("/") && !pathStr.contains("\\") && pathStr.endsWith(".class")) {
            return getAssets().open(pathStr);
        }

        File file = new File(pathStr);
        if (file.exists() && file.canRead()) {
            return new FileInputStream(file);
        }

        try {
            String filename = new File(pathStr).getName();
            return getAssets().open(filename);
        } catch (Exception ignored) {
        }

        return null;
    }

    private String getFileNameFromUri(Uri uri) {
        if (uri == null) return "";
        String result = null;
        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception ignored) {}
        }
        if (result == null) {
            result = uri.getPath();
            int cut = result != null ? result.lastIndexOf('/') : -1;
            if (cut != -1) {
                result = result.substring(cut + 1);
            }
        }
        return result != null ? result : uri.toString();
    }

    private static String getFingerprint(X509Certificate cert, String algorithm) {
        try {
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            byte[] encoded = cert.getEncoded();
            byte[] hash = digest.digest(encoded);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < hash.length; i++) {
                if (i > 0) sb.append(":");
                sb.append(String.format("%02X", hash[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            return "N/A";
        }
    }
}
