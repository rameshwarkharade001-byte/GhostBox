package com.rktech.ghostbox;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private MessageDatabase db;
    private MediaVaultManager mediaVault;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = new MessageDatabase(this);
        mediaVault = new MediaVaultManager(this);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#05070E"));

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);

        webView.addJavascriptInterface(new GhostBridge(), "GhostBridge");
        webView.loadUrl("file:///android_asset/index.html");
        setContentView(webView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.post(() -> webView.evaluateJavascript("if(window.refreshAll) window.refreshAll();", null));
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null) {
            webView.evaluateJavascript("if(window.handleBack && window.handleBack()) 'HANDLED'; else 'EXIT';", value -> {
                if (value == null || !value.contains("HANDLED")) {
                    super.onBackPressed();
                }
            });
        } else {
            super.onBackPressed();
        }
    }

    private void requestMediaPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO
            }, 101);
        } else {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
            }, 101);
        }
    }

    private boolean hasMediaPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED;
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    public class GhostBridge {
        @JavascriptInterface
        public boolean isEngineActive() {
            Set<String> enabled = NotificationManagerCompat.getEnabledListenerPackages(MainActivity.this);
            return enabled.contains(getPackageName());
        }

        @JavascriptInterface
        public boolean hasStorageAccess() {
            return hasMediaPermission();
        }

        @JavascriptInterface
        public void requestStorageAccess() {
            runOnUiThread(() -> requestMediaPermissions());
        }

        @JavascriptInterface
        public void openEngineSettings() {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        }

        @JavascriptInterface
        public String getMessages() {
            return db.getMessagesJson();
        }

        @JavascriptInterface
        public String getVaultedMedia() {
            return mediaVault.getVaultedMediaJson();
        }

        @JavascriptInterface
        public String getStatuses() {
            return mediaVault.getStatusesJson();
        }

        @JavascriptInterface
        public void saveMedia(String rawPath) {
            boolean ok = mediaVault.saveToGallery(rawPath);
            runOnUiThread(() -> Toast.makeText(MainActivity.this, ok ? "Saved to Gallery!" : "Could not save file", Toast.LENGTH_SHORT).show());
        }

        @JavascriptInterface
        public void deleteSession(String app, String sender) {
            db.deleteChatSession(app, sender);
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Chat deleted", Toast.LENGTH_SHORT).show());
        }

        @JavascriptInterface
        public void clearVault() {
            db.clearAll();
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Vault Cleared", Toast.LENGTH_SHORT).show());
        }

        @JavascriptInterface
        public void copyText(String text) {
            runOnUiThread(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("GhostBox", text));
                Toast.makeText(MainActivity.this, "Message Copied", Toast.LENGTH_SHORT).show());
            });
        }

        @JavascriptInterface
        public void openDirectChat(String phone, String msg) {
            String clean = phone.replaceAll("[^0-9]", "");
            if (clean.length() < 10) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Enter valid phone number", Toast.LENGTH_SHORT).show());
                return;
            }
            String url = "https://wa.me/" + clean + (msg == null || msg.trim().isEmpty() ? "" : "?text=" + Uri.encode(msg.trim()));
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        }
    }
}
