/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.text.format.Formatter;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.GameSaveManager;
import com.winlator.cmod.inputcontrols.InputControlsManager;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * "Sao lưu cả thư viện": the saves, pictures, settings and key sets of all games in one file ({@link AgvnWholeCopy}), where
 * the player says. An app put on again, or a new phone, had none of them but the save copies in AGVN-Player, a game at a
 * time. {@link AgvnWholeBack} brings them back.
 */
public final class AgvnWholeMake {
    private static final String TAG = "AGVN";
    /** Of a game whose place is not known, what it may have written goes along up to this. */
    private static final long LARGEST_GUESS = 50L << 20;

    private AgvnWholeMake() {}

    /** Says what the file will hold, then {@code pick} asks where to, for a file of the name it gets. */
    public static void ask(Activity a, Consumer<String> pick) {
        AgvnSaveDialogs.read(a, () -> AgvnSaveKeeper.playing(a) ? -1 : AgvnCardFiles.names(AgvnDuplicate.desktops(a)).size(), games -> {
            if (games <= 0) {
                AgvnSaveDialogs.message(a, a.getString(games < 0 ? R.string.agvn_nc_luu_reset_running : R.string.agvn_nc_luu_whole_none));
                return;
            }
            String name = "AGVN-thu-vien-" + new SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date()) + ".zip";
            new AlertDialog.Builder(a)
                    .setTitle(R.string.agvn_nc_luu_whole_title)
                    .setMessage(a.getString(R.string.agvn_nc_luu_whole_ask, games))
                    .setPositiveButton(R.string.agvn_nc_luu_whole_pick, (d, w) -> pick.accept(name))
                    .setNegativeButton(R.string.agvn_cancel, null)
                    .show();
        }, () -> {});
    }

    /** Writes the file {@code to}, which the player has just made. */
    public static void start(Activity a, Uri to) {
        AgvnSaveDialogs.run(a, at -> {
            String done = null;
            try {
                return done = make(a, to, at);
            } finally {
                if (done == null) drop(a, to); // an empty one, or a part, is no copy
            }
        }, () -> {});
    }

    private static void drop(Context ctx, Uri file) {
        try {
            DocumentsContract.deleteDocument(ctx.getContentResolver(), file);
        } catch (Exception e) { // a place that lets no app delete
            Log.w(TAG, "left: " + file, e);
        }
    }

    /** The phone, to tell whether the settings of its screen and its chip suit the one that opens the file. */
    static String phone() {
        return Build.MANUFACTURER + " " + Build.MODEL;
    }

    private static String make(Context ctx, Uri to, Consumer<String> at) throws IOException {
        List<String> web = new ArrayList<>(), left = new ArrayList<>();
        File side = new File(ctx.getCacheDir(), "agvn-whole/" + AgvnWholeCopy.SAVES);
        side.getParentFile().mkdirs();
        AgvnWholeCopy.Writer copy = new AgvnWholeCopy.Writer(open(ctx, to), phone());
        try (AgvnWholeCopy.Writer closed = copy) {
            File sets = InputControlsManager.getProfilesDir(ctx);
            for (Map.Entry<String, String> set : AgvnWholeKeys.of(sets).entrySet()) copy.keys(set.getKey(), set.getValue());
            AgvnLightPrefs light = new AgvnLightPrefs(ctx.getFilesDir());
            List<Shortcut> all = new ContainerManager(ctx).loadShortcuts();
            for (Shortcut s : all) {
                at.accept(AgvnSaveDialogs.counted(copy.games + 1, all.size(), s.name));
                AgvnWholeGame game = game(s);
                String own = AgvnRunMode.isLight(s) ? ownKeys(light, s) : null;
                if (own != null) copy.keys(game.keys = AgvnWholeKeys.OWN + copy.games, own);
                Map<String, File> files = pictures(s);
                side.delete();
                if (!AgvnHtmlStoreVisit.copy(ctx, s).isEmpty()) web.add(s.name); // some of it stays in the page
                if (saves(s, side)) files.put(AgvnWholeCopy.SAVES, side);
                else left.add(s.name);
                copy.game(game, files);
            }
        } finally {
            side.delete();
        }
        boolean whole = true;
        try (InputStream in = ctx.getContentResolver().openInputStream(to)) {
            whole = in == null || copy.is(in);
        } catch (IOException | RuntimeException e) { // a cloud that is still sending it, and took all of it without an error
            Log.w(TAG, "not read again: " + to, e);
        }
        if (!whole) throw new IOException(ctx.getString(R.string.agvn_nc_luu_whole_cut));
        return ctx.getString(R.string.agvn_nc_luu_whole_done, copy.games, Formatter.formatShortFileSize(ctx, copy.size))
                + list(ctx, R.string.agvn_nc_luu_whole_web, web) + list(ctx, R.string.agvn_nc_luu_whole_left, left);
    }

    private static OutputStream open(Context ctx, Uri to) throws IOException {
        try {
            OutputStream out = ctx.getContentResolver().openOutputStream(to, "wt");
            if (out != null) return out;
        } catch (IOException | RuntimeException e) { // what it says is in English, and for no player
            Log.w(TAG, "not opened: " + to, e);
        }
        throw new IOException(ctx.getString(R.string.agvn_nc_luu_whole_no_write));
    }

    /** {@code text} about {@code games} after an empty line, or "" without any. */
    static String list(Context ctx, int text, List<String> games) {
        return games.isEmpty() ? "" : "\n\n" + ctx.getString(text, String.join(", ", games));
    }

    private static AgvnWholeGame game(Shortcut s) {
        AgvnWholeGame game = new AgvnWholeGame();
        game.take(AgvnReimport.extras(s.file));
        game.name = s.name;
        File dir = AgvnEngineLogs.gameDir(s);
        if (dir != null) {
            game.folder = AgvnGameTitle.folderName(dir);
            game.exe = AgvnWholeMatch.program(dir, AgvnGameVersions.exeOf(s));
        }
        return game;
    }

    /** The keys the player arranged on the screen of the light game {@code s}, as far as it shows them; or null. */
    static String ownKeys(AgvnLightPrefs light, Shortcut s) {
        File dir = AgvnEngineLogs.gameDir(s);
        String game = dir != null ? dir.getAbsolutePath() : s.name;
        int pick = AgvnLightPick.picked(s.getExtra(AgvnLayouts.EXTRA_PROFILE), s.getExtra(AgvnLayouts.EXTRA_AUTO));
        return light.layoutBase(game) == pick ? light.layout(game) : null;
    }

    /** The pictures the player gave the game, by their names in the file: the app makes the others itself. */
    private static Map<String, File> pictures(Shortcut s) {
        Map<String, File> files = new LinkedHashMap<>();
        File root = new File(SettingsFragment.DEFAULT_WINLATOR_PATH);
        for (Map.Entry<String, String> kind : AgvnWholePut.PICTURES.entrySet()) {
            File picture = new File(root, String.format(kind.getValue(), s.name));
            if (!AgvnCovers.noteFor(picture).isFile()) files.put(kind.getKey(), picture);
        }
        if (!s.getExtra("customCoverArtPath").isEmpty()) files.put(AgvnWholePut.PAGE, new File(s.getExtra("customCoverArtPath")));
        return files;
    }

    /** Writes the saves of {@code s} to {@code zip}; false when they could not be, or it is not known where they are. */
    private static boolean saves(Shortcut s, File zip) {
        try {
            GameSaveManager.rediscoverSaveRoots(s); // the game may have made another folder since
            AgvnSaveSet saves = AgvnSaveSet.of(s);
            if (!saves.known && saves.size() > LARGEST_GUESS) saves = AgvnSaveSet.ofPlaces(s);
            saves.write(zip);
            return saves.known || zip.isFile();
        } catch (IOException | RuntimeException e) { // a folder that cannot be read; the other games are copied all the same
            Log.w(TAG, "saves not copied: " + s.name, e);
            zip.delete();
            return false;
        }
    }
}
