package com.cityvoice.app.activities;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.SystemClock;

import com.cityvoice.app.databinding.ActivitySplashBinding;
import com.cityvoice.app.models.User;
import com.cityvoice.app.utils.AppExecutors;

/** Shows the logo while the database is prepared, then opens Login or the start screen. */
@SuppressLint("CustomSplashScreen")
public class SplashActivity extends BaseActivity {
    private static final long MINIMUM_MILLIS = 1200;

    @Override
    protected String requiredRole() {
        return null;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivitySplashBinding views = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());

        long started = SystemClock.uptimeMillis();
        AppExecutors.background(() -> {
            // The first call creates CityVoiceDB and its sample data.
            User user = repository.getUser(session.getUserId());
            AppExecutors.main(() -> {
                long shown = SystemClock.uptimeMillis() - started;
                views.getRoot().postDelayed(() -> continueTo(user),
                        Math.max(0, MINIMUM_MILLIS - shown));
            });
        });
    }

    private void continueTo(User user) {
        if (isGone()) {
            return;
        }
        if (user == null) {
            openLogin();
        } else {
            openStartScreen(user);
        }
    }
}
