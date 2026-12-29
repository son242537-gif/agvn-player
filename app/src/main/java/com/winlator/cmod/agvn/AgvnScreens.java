/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

/** Tells "Riêng tư" ({@link AgvnPrivacy}, {@link AgvnAppLock}) of every screen of the app, in each process a game runs in. */
final class AgvnScreens implements Application.ActivityLifecycleCallbacks {
    static void install(Application app) {
        app.registerActivityLifecycleCallbacks(new AgvnScreens());
    }

    @Override
    public void onActivityStarted(Activity a) {
        AgvnAppLock.started(a);
    }

    @Override
    public void onActivityResumed(Activity a) {
        AgvnPrivacy.apply(a);
        AgvnAppLock.resumed(a);
    }

    @Override
    public void onActivityPaused(Activity a) {
        AgvnAppLock.paused(a);
    }

    @Override
    public void onActivityCreated(Activity a, Bundle state) {}

    @Override
    public void onActivityStopped(Activity a) {}

    @Override
    public void onActivitySaveInstanceState(Activity a, Bundle out) {}

    @Override
    public void onActivityDestroyed(Activity a) {}
}
