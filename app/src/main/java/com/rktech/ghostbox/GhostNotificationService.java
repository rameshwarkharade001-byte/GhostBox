package com.rktech.ghostbox;

import android.app.Notification;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class GhostNotificationService extends NotificationListenerService {

    private MessageDatabase db;
    private MediaVaultManager mediaVault;

    @Override
    public void onCreate() {
        super.onCreate();
        db = new MessageDatabase(this);
        mediaVault = new MediaVaultManager(this);
    }

    private Set<String> getMonitoredPackages() {
        SharedPreferences prefs = getSharedPreferences("recallx_prefs", MODE_PRIVATE);
        String saved = prefs.getString("monitored_pkgs", "com.whatsapp,com.whatsapp.w4b,com.instagram.android,org.telegram.messenger");
        Set<String> set = new HashSet<>();
        if (saved != null && !saved.trim().isEmpty()) {
            set.addAll(Arrays.asList(saved.split(",")));
        }
        return set;
    }

    private String mapSource(String pkg) {
        if ("com.whatsapp".equals(pkg) || "com.whatsapp.w4b".equals(pkg)) return "WHATSAPP";
        if ("com.instagram.android".equals(pkg)) return "INSTAGRAM";
        if ("org.telegram.messenger".equals(pkg)) return "TELEGRAM";
        if ("com.discord".equals(pkg)) return "DISCORD";
        if ("com.facebook.orca".equals(pkg)) return "MESSENGER";
        if ("com.snapchat.android".equals(pkg)) return "SNAPCHAT";
        if ("com.google.android.apps.messaging".equals(pkg)) return "MESSAGES";
        return "OTHER";
    }

    private String saveNotificationPreview(Bundle extras) {
        try {
            Bitmap bmp = null;
            Object pic = extras.get(Notification.EXTRA_PICTURE);
            if (pic instanceof Bitmap) {
                bmp = (Bitmap) pic;
            }
            if (bmp == null) return "";
            File dir = new File(getFilesDir(), "notif_previews");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, "prev_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                bmp.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            return "file://" + out.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        if (!getMonitoredPackages().contains(pkg)) return;

        String source = mapSource(pkg);
        if ("WHATSAPP".equals(source)) {
            try { mediaVault.syncRecentWhatsAppMedia(); } catch (Exception ignored) {}
        }

        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) return;
        if ((notification.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

        Bundle extras = notification.extras;
        CharSequence titleCs = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence textCs = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (textCs == null || textCs.toString().trim().isEmpty()) {
            textCs = extras.getCharSequence(Notification.EXTRA_TEXT);
        }
        if (titleCs == null || textCs == null) return;

        String sender = titleCs.toString().trim();
        String message = textCs.toString().trim();
        String lower = message.toLowerCase();

        if (lower.contains("checking for new messages") ||
            lower.contains("this message was deleted") ||
            lower.contains("new messages") ||
            sender.equalsIgnoreCase("WhatsApp") ||
            sender.equalsIgnoreCase("Instagram") ||
            sender.equalsIgnoreCase("Telegram")) {
            return;
        }

        String previewPath = saveNotificationPreview(extras);
        db.insertMessage(source, sender, message, previewPath);
    }
}
