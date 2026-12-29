/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.WineInfo;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The files no Windows game starts without. The app knew its system only by the mark of its version: with a library gone or
 * empty (a phone that went off as it was written, a cleaning app) every game stayed black, and nothing said that "Cài lại
 * Imagefs" mends it. Looked at only when a game starts a second time without having shown a picture ({@link AgvnGoodParts}
 * counts); the library then offers the reinstall, once for each such start.
 */
final class AgvnSystemFiles {
    /** In the system: X11, fonts, Vulkan and what all of it is linked to. */
    static final List<String> SYSTEM = Arrays.asList("usr/lib/libX11.so.6", "usr/lib/libXext.so.6", "usr/lib/libxcb.so.1",
            "usr/lib/libfreetype.so.6", "usr/lib/libvulkan.so.1", "usr/lib/libc++_shared.so", "usr/lib/libandroid-sysvshm.so");
    /** In the app's own Proton: Wine itself, its server, its window and the first DLLs. */
    static final List<String> WINE = Arrays.asList("bin/wine", "bin/wineserver", "lib/wine/aarch64-unix/ntdll.so",
            "lib/wine/aarch64-unix/win32u.so", "lib/wine/aarch64-unix/winex11.so", "lib/wine/aarch64-windows/ntdll.dll",
            "lib/wine/aarch64-windows/kernel32.dll", "lib/wine/i386-windows/ntdll.dll", "lib/wine/i386-windows/kernel32.dll");
    private static final String MISSING = "agvn_system_missing", GAME = "agvn_system_missing_game";

    private AgvnSystemFiles() {}

    /** Which of the files are not under {@code root}, or empty; {@code wine}: the app's Proton in opt/, null for another one. */
    static List<String> missing(File root, String wine) {
        List<String> files = new ArrayList<>(SYSTEM), missing = new ArrayList<>();
        if (wine != null) for (String file : WINE) files.add("opt/" + wine + "/" + file);
        for (String file : files) if (new File(root, file).length() == 0) missing.add(file);
        return missing;
    }

    /** {@code s} starts, and has shown no picture the time before. */
    static void look(Context ctx, Shortcut s) {
        String own = WineInfo.MAIN_WINE_VERSION.identifier();
        List<String> missing = missing(ImageFs.find(ctx).getRootDir(), own.equals(s.container.getWineVersion()) ? own : null);
        if (missing.isEmpty()) return;
        AgvnSessionLog.event("Bộ chạy game thiếu tệp: " + String.join(", ", missing));
        PreferenceManager.getDefaultSharedPreferences(ctx).edit().putString(MISSING, String.join("\n", missing))
                .putString(GAME, s.name).commit(); // the game's process ends soon
    }

    /** At the library, off the UI thread: the game {@link #look} found files missing for, when they still are; null else. */
    static String game(Context ctx) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx);
        String files = prefs.getString(MISSING, "");
        if (files.isEmpty()) return null;
        for (String file : files.split("\n"))
            if (new File(ImageFs.find(ctx).getRootDir(), file).length() == 0) return prefs.getString(GAME, "");
        prefs.edit().remove(MISSING).remove(GAME).apply(); // installed again meanwhile
        return null;
    }

    /** Offers to install the system again; what the doctor says of {@code game} comes of the same and is dropped. */
    static void ask(Activity a, String game) {
        if (!AgvnDoctorDialog.inFront(a)) return; // Big Picture over the library asks instead
        PreferenceManager.getDefaultSharedPreferences(a).edit().remove(MISSING).remove(GAME).apply();
        AgvnDoctorStore.take(a, AgvnDoctorStore.PENDING);
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_nc_sys_title)
                .setMessage(a.getString(R.string.agvn_nc_sys_missing, game))
                .setPositiveButton(R.string.agvn_nc_sys_again, (d, w) -> AgvnReinstall.start((AppCompatActivity) a, true, null))
                .setNegativeButton(R.string.agvn_setup_access_later, null)
                .show();
    }
}
