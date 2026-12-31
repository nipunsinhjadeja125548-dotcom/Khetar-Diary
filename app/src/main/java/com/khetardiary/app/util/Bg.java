package com.khetardiary.app.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Small helper to run database work off the main thread and post results back. */
public final class Bg {
    private static final ExecutorService IO = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Bg() {
    }

    public static void io(Runnable r) {
        IO.execute(r);
    }

    public static void ui(Runnable r) {
        MAIN.post(r);
    }
}
