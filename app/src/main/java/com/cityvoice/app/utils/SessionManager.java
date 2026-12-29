package com.cityvoice.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

/** Remembers which user is logged in. */
public class SessionManager {
    private static final String KEY_USER_ID = "user_id";
    private final SharedPreferences preferences;

    public SessionManager(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences("cityvoice_session", Context.MODE_PRIVATE);
    }

    public void logIn(long userId) {
        preferences.edit().putLong(KEY_USER_ID, userId).apply();
    }

    /** Returns -1 when nobody is logged in. */
    public long getUserId() {
        return preferences.getLong(KEY_USER_ID, -1);
    }

    public void logOut() {
        preferences.edit().clear().apply();
    }
}
