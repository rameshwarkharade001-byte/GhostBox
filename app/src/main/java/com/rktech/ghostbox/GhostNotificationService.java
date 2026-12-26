package com.rktech.ghostbox;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class GhostNotificationService extends NotificationListenerService {

    private MessageDatabase db;

    @Override
    public void onCreate() {
        super.onCreate();
        db = new MessageDatabase(this);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        String source = null;

        if ("com.whatsapp".equals(pkg) || "com.whatsapp.w4b".equals(pkg)) {
            source = "WHATSAPP";
        } else if ("com.instagram.android".equals(pkg)) {
            source = "INSTAGRAM";
        } else {
            return;
        }

        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) return;

        // Ignore group summary notifications
        if ((notification.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

        Bundle extras = notification.extras;
        CharSequence titleCs = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence textCs = extras.getCharSequence(Notification.EXTRA_TEXT);

        if (titleCs == null || textCs == null) return;

        String sender = titleCs.toString().trim();
        String message = textCs.toString().trim();

        // Filter out system status noise
        String lower = message.toLowerCase();
        if (lower.contains("checking for new messages") ||
            lower.contains("this message was deleted") ||
            lower.contains("new messages") ||
            sender.equalsIgnoreCase("WhatsApp") ||
            sender.equalsIgnoreCase("Instagram")) {
            return;
        }

        db.insertMessage(source, sender, message);
    }
}
