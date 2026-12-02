/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * Plays a Ren'Py 6 or 7 game on "Chạy nhẹ" with Ren'Py 7.8.7 for Android, the last Ren'Py written in Python 2.7
 * ({@link AgvnRenpy7}; app/agvn-renpy7.gradle). Everything is {@link AgvnRenpyActivity}'s but the library
 * (librenpython7.so), the engine files (renpy7.zip) and the process (":renpy7"): two Ren'Py libraries cannot be in
 * one process, and Ren'Py 7.8.7's library has the Java side Ren'Py 8.5.3's has.
 */
public class AgvnRenpy7Activity extends AgvnRenpyActivity {
    @Override
    protected String[] getLibraries() {
        return new String[] {"renpython7"};
    }

    @Override
    protected int engine() {
        return 7;
    }

    @Override
    protected void keepAlive(String game) {
        AgvnKeepAlive.startRenpy7(this, game);
    }
}
