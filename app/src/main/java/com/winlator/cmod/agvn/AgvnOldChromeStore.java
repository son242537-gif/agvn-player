/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

/**
 * localStorage as Chromium kept it until 2017, for games on an old NW.js or Electron: a SQLite file for each origin,
 * "Local Storage/file__0.localstorage", with a table ItemTable of keys and UTF-16 values.
 */
final class AgvnOldChromeStore {
    private static final String END = ".localstorage";

    private AgvnOldChromeStore() {}

    /** The game's file in {@code dir}: the largest that is not a web site's; null for none. */
    static File file(File dir) {
        File[] files = dir.listFiles();
        File best = null;
        if (files != null) for (File f : files)
            if (f.getName().endsWith(END) && !f.getName().startsWith("http") && (best == null || f.length() > best.length())) best = f;
        return best;
    }

    static Map<String, String> values(File file) throws IOException {
        Map<String, String> out = new TreeMap<>();
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(file.getPath(), null, SQLiteDatabase.OPEN_READONLY);
             Cursor rows = db.rawQuery("SELECT key, value FROM ItemTable", null)) {
            while (rows.moveToNext()) out.put(rows.getString(0), new String(rows.getBlob(1), StandardCharsets.UTF_16LE));
            return out;
        } catch (SQLiteException | IllegalStateException e) { // also a value larger than Android reads at once
            throw new IOException("not read: " + file, e);
        }
    }

    /** The page has {@code values} and nothing else, from the game's next start on Windows. */
    static void replace(File file, Map<String, String> values) throws IOException {
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(file.getPath(), null, SQLiteDatabase.OPEN_READWRITE)) {
            db.beginTransaction();
            try {
                db.delete("ItemTable", null, null);
                for (Map.Entry<String, String> e : values.entrySet()) {
                    ContentValues row = new ContentValues();
                    row.put("key", e.getKey());
                    row.put("value", e.getValue().getBytes(StandardCharsets.UTF_16LE));
                    db.insertOrThrow("ItemTable", null, row);
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (SQLiteException e) {
            throw new IOException("not written: " + file, e);
        }
    }
}
