package com.example.playinkodi.database;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;
import com.example.playinkodi.history.HistoryItem;

import java.util.ArrayList;
import java.util.List;

public class MyDatabaseHelper extends SQLiteOpenHelper {

    private Context mContext;
    private static final String DATABASE_NAME = "MyAppDatabase.db";
    private static final int DATABASE_VERSION = 2;
    private static final int HISTORY_LIMIT = 1000;

    // SQL command to create a table
    private static final String TABLES_CREATE =
        "CREATE TABLE Bookmarks (id INTEGER PRIMARY KEY AUTOINCREMENT, url TEXT);";

    private static final String HISTORY_CREATE =
        "CREATE TABLE History (id INTEGER PRIMARY KEY AUTOINCREMENT, url TEXT UNIQUE, title TEXT, visited_at INTEGER);";

    public MyDatabaseHelper(Context mContext) {
        super(mContext, DATABASE_NAME, null, DATABASE_VERSION);
//        Log.d("kodilog", String.valueOf(mContext));
        this.mContext = mContext;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(TABLES_CREATE); // Create the Users table
        db.execSQL(HISTORY_CREATE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Add only what is missing, so that bookmarks survive app updates
        if (oldVersion < 2) {
            db.execSQL(HISTORY_CREATE);
        }
    }

    public void addBookmark(String url) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put("url", url);
        db.insert("Bookmarks", null, values);
        db.close();
    }

    public void updateBookmark(int id, String url) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put("url", url);
        String whereClause = "id = ?";
        String[] whereArgs = new String[]{String.valueOf(id)};
        db.update("Bookmarks", values, whereClause, whereArgs);
        db.close();
    }

    public boolean isBookmarkExist(String url) {
        SQLiteDatabase db = this.getReadableDatabase();
        String selection = "url = ?";
        String[] selectionArgs = { url };

        Cursor cursor = db.query(
            "Bookmarks",      // Table name
            new String[]{"url"},   // Columns to return
            selection,             // WHERE clause
            selectionArgs,         // WHERE clause arguments
            null,                  // GROUP BY
            null,                  // HAVING
            null                   // ORDER BY
        );

        boolean exists = (cursor.getCount() > 0);
        cursor.close();
        return exists;
    }

    @SuppressLint("Range")
    public int getUpdatableBookmark(String url) {
        SQLiteDatabase db = this.getReadableDatabase();
        String selection = "url LIKE ?";
        String[] selectionArgs = { "%" + url + "%" };

        Cursor cursor = db.query(
            "Bookmarks",      // Table name
            new String[]{"id", "url"},   // Columns to return
            selection,             // WHERE clause
            selectionArgs,         // WHERE clause arguments
            null,                  // GROUP BY
            null,                  // HAVING
            null                   // ORDER BY
        );

        if (cursor.getCount() == 1) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(cursor.getColumnIndex("id")); // Replace "name" with your column name
            }
        }

        return 0;
    }

    public void deleteBookmark(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("DELETE FROM Bookmarks WHERE id = " + id);
    }

    // A repeated visit moves the page to the top instead of adding it twice
    public void addHistory(String url) {
        if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) {
            return;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("visited_at", System.currentTimeMillis());

        if (db.update("History", values, "url = ?", new String[]{url}) == 0) {
            values.put("url", url);
            db.insert("History", null, values);
            db.execSQL("DELETE FROM History WHERE id NOT IN "
                + "(SELECT id FROM History ORDER BY visited_at DESC, id DESC LIMIT " + HISTORY_LIMIT + ")");
        }
    }

    public void updateHistoryTitle(String url, String title) {
        if (url == null || title == null || title.isEmpty()) {
            return;
        }
        ContentValues values = new ContentValues();
        values.put("title", title);
        this.getWritableDatabase().update("History", values, "url = ?", new String[]{url});
    }

    public List<HistoryItem> getHistory() {
        List<HistoryItem> items = new ArrayList<>();
        try (Cursor cursor = this.getReadableDatabase().query(
            "History",
            new String[]{"id", "url", "title", "visited_at"},
            null, null, null, null,
            "visited_at DESC, id DESC"
        )) {
            while (cursor.moveToNext()) {
                items.add(new HistoryItem(cursor.getInt(0), cursor.getString(1), cursor.getString(2), cursor.getLong(3)));
            }
        }
        return items;
    }

    public void deleteHistoryItem(int id) {
        this.getWritableDatabase().delete("History", "id = ?", new String[]{String.valueOf(id)});
    }

    public void clearHistory() {
        this.getWritableDatabase().delete("History", null, null);
    }
}
