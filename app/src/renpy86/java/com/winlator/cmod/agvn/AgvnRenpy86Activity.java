/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.services.NotificationService;

import java.io.File;

/**
 * Plays a game made with Ren'Py 8.6 on "Chạy nhẹ" with Ren'Py 8.6.2 for Android ({@link AgvnRenpy86}), in its own
 * process (":renpy86"). Everything is {@link AgvnRenpyActivity}'s: AgvnRenpySdl3Activity is that class on SDL 3's Java
 * classes, which app/agvn-renpy86.gradle writes from it at each build, as Ren'Py 8.6 cannot use SDL 2's. Its library
 * is not in the APK but in the part, unpacked with the engine. Compiled only in a build with the part.
 */
public final class AgvnRenpy86Activity extends AgvnRenpySdl3Activity {
    /** The keep-alive service of this process, with a notification of its own ({@link AgvnKeepAlive}). */
    public static final class KeepAlive extends NotificationService {
        @Override
        protected int notificationId() {
            return MainActivity.NOTIFICATION_ID + 7;
        }
    }

    private String library() {
        return new File(getFilesDir(), AgvnRenpyFiles.dir(AgvnRenpy86.ENGINE) + "/" + AgvnRenpy86.LIBRARY).getPath();
    }

    /** SDL's own takes a library of the APK, by its name. */
    @Override
    public void loadLibraries() {
        System.load(library());
    }

    /** Where SDL finds the function it starts the game with. */
    @Override
    protected String getMainSharedObject() {
        return library();
    }

    @Override
    protected int engine() {
        return AgvnRenpy86.ENGINE;
    }

    @Override
    protected void keepAlive(String game) {
        AgvnKeepAlive.start(this, KeepAlive.class, game);
    }

    @Override
    protected void prepare() {
        nativeSetEnv("AGVN_RENPY_SDL3", "1"); // main.py: Ren'Py's Python code finds these classes (agvn_sdl3.py)
        super.prepare();
    }
}
