package com.dicecontrol;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

public class DicePreferencesProvider extends ContentProvider {

    private static final String PREFS_NAME = "dice_control_prefs";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE);
        MatrixCursor cursor = new MatrixCursor(new String[]{"key", "value"});

        cursor.addRow(new Object[]{"enabled", prefs.getBoolean("dice_control_enabled", true) ? 1 : 0});
        cursor.addRow(new Object[]{"value", prefs.getString("dice_value", "6")});

        return cursor;
    }

    @Override
    public String getType(Uri uri) {
        return "vnd.android.cursor.dir/vnd.dicecontrol.preferences";
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) { return null; }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
