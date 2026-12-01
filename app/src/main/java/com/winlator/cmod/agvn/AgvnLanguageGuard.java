/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.Application;
import android.content.ComponentCallbacks;
import android.content.res.Configuration;
import android.os.Bundle;

/**
 * Keeps every screen in the language picked ({@link AgvnLanguage#enforce}) on a phone that shows the app in its own
 * language whatever the app asks for: phones sold in China opened the app in Chinese, and neither the first
 * start's choice nor Cài đặt changed that (02/12/2026). A screen gets the language as it is made, before it reads
 * its first text, and again when it comes back in front: a turn of the screen or a change of theme makes Android
 * hand the phone's language out anew. So do the app's own texts, each time the phone's settings change. Where the
 * language is the picked one already, nothing is touched.
 */
final class AgvnLanguageGuard implements Application.ActivityLifecycleCallbacks, ComponentCallbacks {
    private final Application app;

    private AgvnLanguageGuard(Application app) {
        this.app = app;
    }

    static void install(Application app) {
        AgvnLanguageGuard guard = new AgvnLanguageGuard(app);
        app.registerActivityLifecycleCallbacks(guard);
        app.registerComponentCallbacks(guard);
        AgvnLanguage.enforce(app, app.getResources());
    }

    @Override
    public void onActivityPreCreated(Activity activity, Bundle state) { // Android 10 and later: before onCreate
        AgvnLanguage.enforce(activity, activity.getResources());
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle state) { // inside super.onCreate, before any layout
        AgvnLanguage.enforce(activity, activity.getResources());
    }

    @Override
    public void onActivityResumed(Activity activity) {
        AgvnLanguage.enforce(activity, activity.getResources());
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        AgvnLanguage.enforce(app, app.getResources());
    }

    @Override
    public void onActivityStarted(Activity activity) {}

    @Override
    public void onActivityPaused(Activity activity) {}

    @Override
    public void onActivityStopped(Activity activity) {}

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}

    @Override
    public void onActivityDestroyed(Activity activity) {}

    @Override
    public void onLowMemory() {}
}
