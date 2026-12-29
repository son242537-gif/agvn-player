/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Starts an RPG Maker 2000/2003 game on "Chạy nhẹ" and lays out what EasyRPG Player needs before it: its settings
 * folder (files/easyrpg), the app's MIDI sound font there, and the folder its log goes to.
 */
final class AgvnEasyRpgFiles {
    private static final String TAG = "AGVN";
    /** files/easyrpg: EasyRPG Player's config.ini, the sound font, and the error it hands to the app. */
    static final String RUN_DIR = "easyrpg";

    private AgvnEasyRpgFiles() {}

    /**
     * Called by AgvnHtmlGame.redirect for a shortcut set to "Chạy nhẹ" EasyRPG. Returns false, so the game runs in
     * Wine, when its folder moved or no longer holds an RPG Maker 2000/2003 game.
     */
    static boolean start(Activity activity, Intent from, Map<String, String> extras) {
        String dir = extras.get(AgvnGameImporter.EXTRA_GAME_DIR);
        File gameDir = dir != null && !dir.isEmpty() ? new File(dir) : null;
        if (!AgvnEasyRpgGame.canRun(gameDir)) return false;
        Intent intent = new Intent(activity, AgvnEasyRpgActivity.class);
        if (from.getExtras() != null) intent.putExtras(from.getExtras());
        intent.putExtra(AgvnEasyRpgActivity.EXTRA_GAME_DIR, gameDir.getPath());
        intent.putExtra(AgvnEasyRpgActivity.EXTRA_OLD_BATTLES, AgvnEasyRpgGame.battlesAsBefore(extras));
        activity.startActivity(intent);
        return true;
    }

    /** Where EasyRPG Player writes its log of {@code gameDir}'s run. */
    static File playerLog(File gameDir) {
        return new File(AgvnEasyRpgGame.publicDir(AgvnSessionLog.root().getParentFile(), gameDir),
                AgvnEasyRpgGame.PLAYER_LOG);
    }

    /** Writes everything EasyRPG Player needs; returns its command line, or null when the files cannot be written. */
    static String[] prepare(Context context, File gameDir, File runDir, boolean stretch) {
        try {
            if (!runDir.isDirectory() && !runDir.mkdirs()) throw new IOException("cannot create " + runDir);
            String font = AgvnRgssFiles.SOUND_FONT;
            File soundFont = AgvnRgssFiles.copyAsset(context, font, new File(runDir, new File(font).getName()), true);
            soundFont = AgvnMidiSound.font(context, soundFont);
            File log = playerLog(gameDir), logDir = log.getParentFile();
            if (!logDir.isDirectory() && !logDir.mkdirs()) log = null; // the game runs without its log
            else if (log.isFile() && !log.delete()) Log.w(TAG, "the last EasyRPG log stays");
            List<String> args = AgvnEasyRpgGame.args(gameDir, runDir, soundFont, log, stretch);
            args.addAll(AgvnEasyRpgThai.args(gameDir, runDir, AgvnEasyRpgThai.PHONE_FONTS));
            Log.i(TAG, "EasyRPG Player: " + args);
            return args.toArray(new String[0]);
        } catch (IOException e) {
            Log.e(TAG, "EasyRPG Player's files could not be written", e);
            return null;
        }
    }

    /**
     * Keeps the error where "Gửi nhật ký" in the game's ⋮ menu finds it: a session folder of AGVN-Player/logs/<game>,
     * as AgvnRgssFailure.saveLog does for mkxp-z.
     */
    static void saveLog(String gameName, String error, File gameDir) {
        File dir = new File(new File(AgvnSessionLog.root(), AgvnLogFolders.safeName(gameName)),
                new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date()));
        if (gameDir == null || !dir.mkdirs()) return;
        FileUtils.writeString(new File(dir, AgvnSessionLog.SUMMARY),
                "runner=easyrpg (EasyRPG Player)\ngame=" + gameDir + "\nend=error\n");
        FileUtils.writeString(new File(dir, "loi-game.txt"), error);
    }
}
