/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.os.Process;
import android.system.Os;
import android.util.Log;

import com.winlator.cmod.contents.AdrenotoolsManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Has a graphics driver draw the test pictures ({@link AgvnDriverTest}) in a process of its own (":driver"): a driver
 * that crashes or hangs takes only that along. Bound by {@link AgvnDriverTestDialog}; the process ends itself once the
 * answer is in the file, and that is how the dialog knows.
 */
public final class AgvnDriverTestService extends Service {
    static final String EXTRA_DRIVER = "agvn_driver";
    /** A test takes a few seconds; a driver that is not done by now has hung. */
    static final long LIMIT_MS = 45000;

    @Override
    public IBinder onBind(Intent intent) {
        String driver = intent.getStringExtra(EXTRA_DRIVER);
        new Thread(() -> test(driver == null ? AgvnFixes.SYSTEM : driver), "agvn-driver-test").start();
        return new Binder();
    }

    private void test(String driver) {
        File file = AgvnDriverTest.file(this);
        try {
            Thread.sleep(300); // the dialog hears of this process's end only once it is bound to it
            if (!file.createNewFile()) return; // Android started the process again after the driver took it down
            write(file, "driver=" + driver + "\n");
            new Thread(() -> {
                try {
                    Thread.sleep(LIMIT_MS);
                    write(file, "hung=" + LIMIT_MS + " ms\n");
                } catch (InterruptedException | IOException e) {
                    Log.w("AGVN", "driver test", e);
                }
                Process.killProcess(Process.myPid());
            }).start();
            // tile by tile, as Turnip draws unless told otherwise: the way it went wrong in
            Os.setenv("TU_DEBUG", "gmem", true);
            System.loadLibrary("agvndrivertest");
            write(file, draw(driver));
        } catch (Throwable e) {
            try {
                write(file, "error=" + e.getClass().getSimpleName() + "\n");
            } catch (IOException ignored) {
                // no room to write: the dialog finds a test without an end
            }
        }
        Process.killProcess(Process.myPid());
    }

    private String draw(String driver) {
        if (AgvnFixes.SYSTEM.equals(driver)) return run(null, null, null, null);
        AdrenotoolsManager drivers = new AdrenotoolsManager(this);
        String dir = drivers.getDriverPath(driver);
        File temp = new File(dir, "temp");
        temp.mkdirs();
        return run(temp.getPath(), getApplicationInfo().nativeLibraryDir, dir, drivers.getLibraryName(driver));
    }

    /** Synced: the process may be gone a moment later. */
    private static synchronized void write(File file, String lines) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file, true)) {
            out.write(lines.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
    }

    /** All null: the phone's own driver. */
    private static native String run(String temp, String appLibraries, String driverDir, String library);
}
