package com.rktech.ghostbox;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;

public class MediaVaultManager {

    private final Context ctx;
    private final File vaultDir;

    public MediaVaultManager(Context context) {
        this.ctx = context;
        this.vaultDir = new File(context.getFilesDir(), "ghost_media_vault");
        if (!vaultDir.exists()) vaultDir.mkdirs();
    }

    public void syncRecentWhatsAppMedia() {
        File ext = Environment.getExternalStorageDirectory();
        String[] paths = new String[] {
            "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images",
            "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video",
            "WhatsApp/Media/WhatsApp Images",
            "WhatsApp/Media/WhatsApp Video"
        };

        for (String rel : paths) {
            File dir = new File(ext, rel);
            if (!dir.exists() || !dir.isDirectory()) continue;
            File[] files = dir.listFiles();
            if (files == null) continue;
            Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            int count = 0;
            for (File f : files) {
                if (count >= 15) break;
                if (f.isFile() && isMedia(f.getName()) && f.length() > 0 && f.length() < 25 * 1024 * 1024) {
                    File dest = new File(vaultDir, f.getName());
                    if (!dest.exists()) {
                        copyFile(f, dest);
                    }
                    count++;
                }
            }
        }
    }

    public String getVaultedMediaJson() {
        syncRecentWhatsAppMedia();
        JSONArray arr = new JSONArray();
        File[] files = vaultDir.listFiles();
        if (files != null) {
            Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            for (File f : files) {
                if (f.isFile() && isMedia(f.getName())) {
                    try {
                        JSONObject o = new JSONObject();
                        o.put("name", f.getName());
                        o.put("path", "file://" + f.getAbsolutePath());
                        o.put("rawPath", f.getAbsolutePath());
                        o.put("type", isVideo(f.getName()) ? "VIDEO" : "IMAGE");
                        o.put("ts", f.lastModified());
                        arr.put(o);
                    } catch (Exception ignored) {}
                }
            }
        }
        return arr.toString();
    }

    public String getStatusesJson() {
        JSONArray arr = new JSONArray();
        File ext = Environment.getExternalStorageDirectory();
        String[] paths = new String[] {
            "Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
            "WhatsApp/Media/.Statuses"
        };
        for (String rel : paths) {
            File dir = new File(ext, rel);
            if (!dir.exists() || !dir.isDirectory()) continue;
            File[] files = dir.listFiles();
            if (files == null) continue;
            Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            for (File f : files) {
                if (f.isFile() && isMedia(f.getName())) {
                    try {
                        JSONObject o = new JSONObject();
                        o.put("name", f.getName());
                        o.put("path", "file://" + f.getAbsolutePath());
                        o.put("rawPath", f.getAbsolutePath());
                        o.put("type", isVideo(f.getName()) ? "VIDEO" : "IMAGE");
                        o.put("ts", f.lastModified());
                        arr.put(o);
                    } catch (Exception ignored) {}
                }
            }
        }
        return arr.toString();
    }

    public boolean saveToGallery(String rawPath) {
        File src = new File(rawPath);
        if (!src.exists()) return false;
        boolean video = isVideo(src.getName());
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, "GhostBox_" + src.getName());
                cv.put(MediaStore.MediaColumns.MIME_TYPE, video ? "video/mp4" : "image/jpeg");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, video ? Environment.DIRECTORY_MOVIES + "/GhostBox" : Environment.DIRECTORY_PICTURES + "/GhostBox");
                Uri uri = ctx.getContentResolver().insert(
                        video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        cv
                );
                if (uri == null) return false;
                try (InputStream in = new FileInputStream(src); OutputStream out = ctx.getContentResolver().openOutputStream(uri)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
                }
                return true;
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "GhostBox");
                if (!dir.exists()) dir.mkdirs();
                return copyFile(src, new File(dir, "GhostBox_" + src.getName()));
            }
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isMedia(String name) {
        String l = name.toLowerCase();
        return l.endsWith(".jpg") || l.endsWith(".jpeg") || l.endsWith(".png") || l.endsWith(".webp") || l.endsWith(".mp4");
    }

    private boolean isVideo(String name) {
        return name.toLowerCase().endsWith(".mp4");
    }

    private boolean copyFile(File src, File dst) {
        try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
