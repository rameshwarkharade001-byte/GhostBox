package com.rktech.ghostbox;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;

import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private MessageDatabase db;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = new MessageDatabase(this);
        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#05070E"));

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.addJavascriptInterface(new GhostBridge(), "GhostBridge");
        webView.loadUrl("file:///android_asset/index.html");
        setContentView(webView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.post(() -> webView.evaluateJavascript("if(window.refreshVault) window.refreshVault();", null));
        }
    }

    public class GhostBridge {
        @JavascriptInterface
        public boolean isEngineActive() {
            Set<String> enabled = NotificationManagerCompat.getEnabledListenerPackages(MainActivity.this);
            return enabled.contains(getPackageName());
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
        public void clearVault() {
            db.clearAll();
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Vault Cleared", Toast.LENGTH_SHORT).show());
        }

        @JavascriptInterface
        public void copyText(String text) {
            runOnUiThread(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("GhostBox", text));
                Toast.makeText(MainActivity.this, "Message Copied", Toast.LENGTH_SHORT).show();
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

        @JavascriptInterface
        public void showToast(String msg) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show());
        }
    }
}
