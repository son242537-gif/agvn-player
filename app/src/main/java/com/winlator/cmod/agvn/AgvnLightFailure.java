/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;

import com.winlator.cmod.R;

import java.io.File;
import java.util.regex.Pattern;

/**
 * The box of a "Chạy nhẹ" game that stopped before its first screen, on Ren'Py ({@link AgvnRenpyActivity}) or Godot
 * ({@link AgvnGodotFailure}): why in the app's language, what to do, and the engine's own words small below them; then
 * "Chạy bằng Windows", "Gửi nhật ký" and "Đóng". The engine's English line alone told a player nothing, and as the
 * session counts as told ({@link AgvnLightSession#shown}) nothing else offered to send the logs.
 */
final class AgvnLightFailure {
    /** Why the engine stopped, by its own words for it; the first that holds. */
    enum Reason {
        STORAGE(R.string.agvn_nc_light_fail_storage, false, "No space left on device|Disk quota exceeded"),
        MEMORY(R.string.agvn_nc_light_fail_memory, false, "MemoryError|Out of memory|Cannot allocate memory"),
        /** A file of the game is cut, empty or not there. */
        FILES(R.string.agvn_nc_light_fail_files, false, "while decompressing data|UnpicklingError|EOFError"
                + "|Could not load (?:file|from archive) .+\\.rpyc|Cannot open resource pack|\\.pck file missing"),
        NEWER(R.string.agvn_nc_light_fail_newer, true, "newer version of the engine|Pack version unsupported"),
        /** A module, a DLL or a key that only the engine the game came with has. */
        PART(R.string.agvn_nc_light_fail_part, true, "No module named|ImportError|DLL load failed|'(?:windll|WinDLL)'"
                + "|Live2D|GDExtension|encrypted pack|(?:Parse|Compile) Error"),
        GRAPHICS(R.string.agvn_nc_light_fail_graphics, true, "Could not set video mode|Failed to create \\w+ window"
                + "|display drivers failed"),
        SCRIPT(R.string.agvn_nc_light_fail_script, true, "."),
        UNKNOWN(R.string.agvn_nc_light_fail_unknown, true, "");

        final int text;
        /** The game's Windows version may well get further: a file it lacks, or a full phone, stops that one too. */
        final boolean windowsHelps;
        private final Pattern words;

        Reason(int text, boolean windowsHelps, String words) {
            this.text = text;
            this.windowsHelps = windowsHelps;
            this.words = Pattern.compile(words);
        }
    }

    private AgvnLightFailure() {}

    /** Pure: the reason behind {@code error}, a line of the engine's; {@link Reason#UNKNOWN} for null or "". */
    static Reason reason(String error) {
        for (Reason r : Reason.values()) if (error != null && r.words.matcher(error).find()) return r;
        return Reason.UNKNOWN;
    }

    /**
     * Shows the box for {@code error} ("" when the engine gave none). {@code windows}: runs the game in Wine, null for a
     * game without an exe. After the logs are sent the same box comes back.
     */
    static void ask(Activity a, Reason reason, String error, File gameDir, Runnable windows, Runnable close) {
        AlertDialog.Builder b = new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_renpy_failed_title)
                .setMessage(message(a, reason, error, windows != null))
                .setNegativeButton(R.string.agvn_close, (d, w) -> close.run())
                .setNeutralButton(R.string.agvn_fix_send_logs, (d, w) -> AgvnLogShare.share(a,
                        a.getIntent().getStringExtra("shortcut_name"), gameDir,
                        () -> ask(a, reason, error, gameDir, windows, close)))
                .setCancelable(false);
        if (windows != null) b.setPositiveButton(R.string.agvn_runner_confirm_yes, (d, w) -> windows.run());
        AgvnWholeButtons.show(b.create());
    }

    private static CharSequence message(Activity a, Reason reason, String error, boolean windows) {
        SpannableStringBuilder text = new SpannableStringBuilder(a.getString(reason.text));
        if (reason == Reason.FILES) text.append(' ').append(a.getString(R.string.agvn_redownload));
        if (reason.windowsHelps) text.append(' ').append(a.getString(windows ? R.string.agvn_nc_light_fail_windows
                : R.string.agvn_nc_light_fail_no_exe));
        text.append("\n\n").append(a.getString(R.string.agvn_nc_light_fail_logs));
        if (error.isEmpty()) return text;
        int from = text.length();
        text.append("\n\n").append(a.getString(R.string.agvn_nc_light_fail_raw, error));
        text.setSpan(new RelativeSizeSpan(0.8f), from, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }
}
