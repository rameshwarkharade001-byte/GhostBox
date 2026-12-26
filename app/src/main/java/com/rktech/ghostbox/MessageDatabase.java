package com.rktech.ghostbox;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class MessageDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "ghostbox_vault.db";
    private static final int DB_VERSION = 1;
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
                "timestamp INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_MESSAGES);
        onCreate(db);
    }

    public void insertMessage(String appSource, String sender, String message) {
        if (sender == null || message == null || message.trim().isEmpty()) return;

        SQLiteDatabase db = this.getWritableDatabase();
        Cursor c = db.rawQuery(
                "SELECT message FROM " + TABLE_MESSAGES + " WHERE sender=? AND app_source=? ORDER BY id DESC LIMIT 1",
                new String[]{sender, appSource}
        );
        if (c.moveToFirst()) {
            String lastMsg = c.getString(0);
            if (message.equals(lastMsg)) {
                c.close();
                return;
            }
        }
        c.close();

        ContentValues cv = new ContentValues();
        cv.put("app_source", appSource);
        cv.put("sender", sender);
        cv.put("message", message);
        cv.put("timestamp", System.currentTimeMillis());
        db.insert(TABLE_MESSAGES, null, cv);
    }

    public List<MessageItem> getMessages(String filterApp) {
        List<MessageItem> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c;
        if (filterApp == null || filterApp.equals("ALL")) {
            c = db.rawQuery("SELECT id, app_source, sender, message, timestamp FROM " + TABLE_MESSAGES + " ORDER BY id DESC LIMIT 200", null);
        } else {
            c = db.rawQuery("SELECT id, app_source, sender, message, timestamp FROM " + TABLE_MESSAGES + " WHERE app_source=? ORDER BY id DESC LIMIT 200", new String[]{filterApp});
        }
        while (c.moveToNext()) {
            list.add(new MessageItem(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4)));
        }
        c.close();
        return list;
    }

    public int getCount(String appSource) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c;
        if (appSource == null || appSource.equals("ALL")) {
            c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_MESSAGES, null);
        } else {
            c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_MESSAGES + " WHERE app_source=?", new String[]{appSource});
        }
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    public void clearAll() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_MESSAGES, null, null);
    }
}
