package com.cityvoice.app.database;

import android.content.Context;

/** The single place that decides which data source the app uses. */
public final class RepositoryProvider {
    private static CityVoiceRepository instance;

    private RepositoryProvider() { }

    public static synchronized CityVoiceRepository get(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }
}
