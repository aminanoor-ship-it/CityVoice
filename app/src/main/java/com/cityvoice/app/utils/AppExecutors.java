package com.cityvoice.app.utils;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Runs slow work in the background and returns results to the main thread. */
public final class AppExecutors {
    private static final ExecutorService BACKGROUND = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private AppExecutors() { }

    public static void background(Runnable task) {
        BACKGROUND.execute(task);
    }

    public static void main(Runnable task) {
        MAIN.post(task);
    }
}
