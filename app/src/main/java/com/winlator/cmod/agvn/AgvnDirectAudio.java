/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * DirectAudio: the Proton 10 and 11 packages carry a Wine sound driver (winedirectaudio.drv) that hands the game's sound
 * to Android by itself, in the game's process, where PulseAudio and ALSA pass it through a server of the app first. One
 * step less may mean less delay and fewer cracks on a slow phone; what a Bluetooth headset adds stays. Nobody has
 * measured either here, so it is no choice in the settings, only a fix for sound that is wrong, tried after PulseAudio
 * and ALSA ("Tự sửa lỗi"), with the way back every fix has. Its buffer grows by itself when it runs dry.
 */
public final class AgvnDirectAudio {
    static final String FIX = "audio-direct";
    /** The value of "audioDriver", and what Wine's registry calls the driver ("Audio": wine + this + .drv). */
    public static final String DRIVER = "directaudio";
    private static final String DLL = "wine" + DRIVER;

    private AgvnDirectAudio() {}

    /** For "Tự sửa lỗi": null when the game has it, or its Wine does not. */
    static AgvnFixes.Fix fix(Context a, Shortcut s) {
        if (DRIVER.equals(s.getExtra("audioDriver")) || !AgvnWine10.newer(s.container)) return null;
        return there(AgvnWineMono.wineDir(a, s), s.container.getRootDir())
                ? new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_audio_direct), DRIVER) : null;
    }

    /** The driver a game starts with: PulseAudio for a game that went back to a Wine without this one. */
    public static String atLaunch(String driver, String wineDir, File containerRoot) {
        if (!DRIVER.equals(driver) || there(wineDir == null ? null : new File(wineDir), containerRoot)) return driver;
        Log.w("AGVN", "this Wine has no " + DLL + ": PulseAudio instead");
        return Container.DEFAULT_AUDIO_DRIVER;
    }

    /** The driver's part on Android, and its DLL for 64-bit and 32-bit games in the container, as Wine looks for them. */
    static boolean there(File wineDir, File containerRoot) {
        File windows = new File(containerRoot, ".wine/drive_c/windows");
        return wineDir != null && new File(wineDir, "lib/wine/aarch64-unix/" + DLL + ".so").isFile()
                && new File(windows, "system32/" + DLL + ".drv").isFile()
                && new File(windows, "syswow64/" + DLL + ".drv").isFile();
    }
}
