package com.rktech.ghostbox;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.MediaPlayer;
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

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private MessageDatabase db;
    private MediaVaultManager mediaVault;
    private MediaPlayer startupPlayer;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = new MessageDatabase(this);
        mediaVault = new MediaVaultManager(this);

        playStartupSound();

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#05070E"));

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);

        webView.addJavascriptInterface(new RecallBridge(), "RecallBridge");
        webView.loadUrl("file:///android_asset/index.html");
        setContentView(webView);
    }

    private void playStartupSound() {
        try {
            startupPlayer = MediaPlayer.create(this, R.raw.startup);
            if (startupPlayer != null) {
                startupPlayer.setOnCompletionListener(mp -> {
                    mp.release();
                    startupPlayer = null;
                });
                startupPlayer.start();
            }
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (startupPlayer != null) {
            try { startupPlayer.release(); } catch (Exception ignored) {}
            startupPlayer = null;
        }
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

    private boolean isPkgInstalled(String pkg) {
        try {
            getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public class RecallBridge {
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
        public boolean isSetupComplete() {
            SharedPreferences prefs = getSharedPreferences("recallx_prefs", MODE_PRIVATE);
            return prefs.getBoolean("setup_done", false) && isEngineActive();
        }

        @JavascriptInterface
        public void markSetupComplete() {
            SharedPreferences prefs = getSharedPreferences("recallx_prefs", MODE_PRIVATE);
            prefs.edit().putBoolean("setup_done", true).apply();
        }

        @JavascriptInterface
        public String getAvailableAppsJson() {
            String[][] known = new String[][]{
                    {"com.whatsapp", "WhatsApp", "WA"},
                    {"com.whatsapp.w4b", "WhatsApp Business", "WB"},
                    {"com.instagram.android", "Instagram", "IG"},
                    {"org.telegram.messenger", "Telegram", "TG"},
                    {"com.discord", "Discord", "DC"},
                    {"com.facebook.orca", "Messenger", "MS"},
                    {"com.snapchat.android", "Snapchat", "SC"},
                    {"com.google.android.apps.messaging", "Messages (SMS)", "SM"}
            };
            SharedPreferences prefs = getSharedPreferences("recallx_prefs", MODE_PRIVATE);
            String saved = prefs.getString("monitored_pkgs", "com.whatsapp,com.whatsapp.w4b,com.instagram.android,org.telegram.messenger");
            Set<String> selected = new HashSet<>(Arrays.asList(saved.split(",")));

            JSONArray arr = new JSONArray();
            for (String[] item : known) {
                boolean installed = isPkgInstalled(item[0]);
                if (installed || item[0].equals("com.whatsapp") || item[0].equals("com.instagram.android")) {
                    try {
                        JSONObject o = new JSONObject();
                        o.put("pkg", item[0]);
                        o.put("name", item[1]);
                        o.put("tag", item[2]);
                        o.put("installed", installed);
                        o.put("selected", selected.contains(item[0]));
                        arr.put(o);
                    } catch (Exception ignored) {}
                }
            }
            return arr.toString();
        }

        @JavascriptInterface
        public void saveMonitoredApps(String csvPkgs) {
            SharedPreferences prefs = getSharedPreferences("recallx_prefs", MODE_PRIVATE);
            prefs.edit().putString("monitored_pkgs", csvPkgs).apply();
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
        public void copyText(String text) {
            runOnUiThread(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("RecallX", text));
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
    }
}
