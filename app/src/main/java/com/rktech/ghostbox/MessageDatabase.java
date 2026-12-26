package com.rktech.ghostbox;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONObject;

public class MessageDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "recallx_vault.db";
    private static final int DB_VERSION = 2;
    private static final String TABLE_MESSAGES = "messages";

    public MessageDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_MESSAGES + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "app_source TEXT, " +
                "sender TEXT, " +
                "message TEXT, " +
                "preview_path TEXT, " +
                "timestamp INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_MESSAGES);
        onCreate(db);
    }

    public void insertMessage(String appSource, String sender, String message, String previewPath) {
        if (sender == null || message == null || message.trim().isEmpty()) return;

        SQLiteDatabase db = this.getWritableDatabase();
        Cursor c = db.rawQuery(
                "SELECT message FROM " + TABLE_MESSAGES + " WHERE sender=? AND app_source=? ORDER BY id DESC LIMIT 1",
                new String[]{sender, appSource}
        );
        if (c.moveToFirst()) {
            if (message.equals(c.getString(0))) {
                c.close();
                return;
            }
        }
        c.close();

        ContentValues cv = new ContentValues();
        cv.put("app_source", appSource);
        cv.put("sender", sender);
        cv.put("message", message);
        cv.put("preview_path", previewPath == null ? "" : previewPath);
        cv.put("timestamp", System.currentTimeMillis());
        db.insert(TABLE_MESSAGES, null, cv);
    }

    public String getMessagesJson() {
        JSONArray arr = new JSONArray();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, app_source, sender, message, preview_path, timestamp FROM " + TABLE_MESSAGES + " ORDER BY id DESC LIMIT 500", null);
        while (c.moveToNext()) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", c.getLong(0));
                obj.put("app", c.getString(1));
                obj.put("sender", c.getString(2));
                obj.put("message", c.getString(3));
                obj.put("preview", c.getString(4));
                obj.put("ts", c.getLong(5));
                arr.put(obj);
            } catch (Exception ignored) {}
        }
        c.close();
        return arr.toString();
    }

    public void deleteChatSession(String appSource, String sender) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_MESSAGES, "app_source=? AND sender=?", new String[]{appSource, sender});
    }

    public void clearAll() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_MESSAGES, null, null);
    }
}
