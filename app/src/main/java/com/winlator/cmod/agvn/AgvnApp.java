/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Application;

/** Application entry point: the app's language (AgvnLanguage), light or dark (AgvnNight), and the crash recorder before any activity runs. */
public class AgvnApp extends Application {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // the app's language for its own texts too
    }

    @Override
    public void onCreate() {
        super.onCreate();
        AgvnStorageVolumes.init(this);
        CrashRecorder.install(this);
        AgvnNight.apply(this);
        AgvnLanguage.sync(this); // Android 13+: Android's language for the app is the one picked
        AgvnLanguageGuard.install(this); // and every screen's texts, on a phone that keeps to neither
        AgvnScreens.install(this); // "Riêng tư": the picture among the recent apps, the lock
    }
}
