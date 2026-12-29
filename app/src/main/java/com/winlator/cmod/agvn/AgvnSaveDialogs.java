/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.text.format.Formatter;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.GameSaveManager;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * "Nhập save" / "Xuất save" in the library's ⋮ menu. Zips go to the game's folder in AGVN-Player/Saves, where "Save
 * của game" lists them. Import first saves the current saves there, so a wrong file can be undone. "Chạy
 * nhẹ" games keep their saves in files too (AgvnSaveLocations), RPG Maker MV/MZ ones where the PC game does
 * ({@link AgvnHtmlSaves}); other page games keep theirs in the page's storage, copied to a file
 * ({@link AgvnHtmlStoreFile}) which is brought up to date first ({@link AgvnHtmlStoreVisit}).
 */
public final class AgvnSaveDialogs {
    private static final String TAG = "AGVN";

    private AgvnSaveDialogs() {}

    public static void exportSaves(Activity activity, Shortcut shortcut) {
        run(activity, () -> copy(activity, shortcut, true), () -> {});
    }

    /** "Sao lưu ngay": copies the saves as they are and says how that went, then {@code done}. */
    public static void backUp(Activity activity, Shortcut shortcut, Runnable done) {
        run(activity, () -> copy(activity, shortcut, false), done);
    }

    /** One zip for both; {@code export}: the player is told where it is, to take it to another phone. */
    private static String copy(Context ctx, Shortcut shortcut, boolean export) throws IOException {
        String more = AgvnHtmlStoreVisit.copy(ctx, shortcut); // a page game's saves, from its page to their file
        AgvnSaveSet saves = AgvnSaveSet.of(shortcut);
        String note = (prefsUnknown(shortcut) ? "\n\n" + ctx.getString(R.string.agvn_nc_luu_prefs_left) : "") + more;
        if (saves.isEmpty()) return none(ctx, shortcut, saves.known) + note;
        File zip = newZip(shortcut, "save");
        int count = saves.write(zip);
        if (!saves.known) note = ctx.getString(R.string.agvn_nc_luu_guess) + note;
        return (export ? ctx.getString(R.string.agvn_save_exported, count, readable(zip))
                : ctx.getString(R.string.agvn_nc_luu_copied, Formatter.formatShortFileSize(ctx, zip.length()))) + note;
    }

    /** Said when {@code shortcut} has no saves; {@code known}: the app knows where they would be. */
    static String none(Context ctx, Shortcut shortcut, boolean known) {
        return ctx.getString(rpgMakerHtml(shortcut) ? R.string.agvn_save_export_empty_html
                : known ? R.string.agvn_save_export_empty : R.string.agvn_save_import_unknown);
    }

    /** Says where the saves will go, then lets {@code pickFiles} open the file picker in the folder it gets. */
    public static void askImport(Activity activity, Shortcut shortcut, Consumer<File> pickFiles) {
        File[] zips = new File[1];
        read(activity, () -> {
            zips[0] = AgvnPickSaves.nearest(GameSaveManager.getGameDir(shortcut));
            return AgvnSaveLocations.find(shortcut);
        }, places -> new AlertDialog.Builder(activity)
                .setTitle(R.string.agvn_save_import)
                .setMessage(AgvnSaveLocations.known(places, AgvnRunMode.isLight(shortcut))
                        ? activity.getString(R.string.agvn_save_import_where, readable(places.get(0).dir))
                        // no save yet: a zip of the app says itself where its files go
                        : activity.getString(R.string.agvn_save_import_unknown) + activity.getString(R.string.agvn_nc_luu_import_zip))
                .setPositiveButton(R.string.agvn_save_pick, (d, w) -> pickFiles.accept(zips[0]))
                .setNegativeButton(R.string.agvn_cancel, null)
                .show(), () -> {});
    }

    public static void importPicked(Activity activity, Shortcut shortcut, List<Uri> uris, Runnable done) {
        List<AgvnSaveTransfer.Source> sources = new ArrayList<>();
        for (Uri uri : uris) sources.add(source(activity, uri));
        run(activity, () -> {
            for (AgvnSaveTransfer.Source source : sources)
                if (AgvnWholeCopy.is(source)) return activity.getString(R.string.agvn_nc_luu_whole_is_one);
            String more = AgvnHtmlStoreVisit.copy(activity, shortcut); // what the page has now is to be kept too
            AgvnSavePutBack game = game(shortcut);
            File backup = newZip(shortcut, "truoc-khi-nhap");
            int count;
            try {
                count = game.run(sources, backup);
            } catch (IOException e) { // a broken zip, a full phone
                throw new IOException(e.getMessage() + before(activity, backup), e);
            }
            if (count == 0 && !game.same) return activity.getString(AgvnSaveLocations.known(game.places, game.light)
                    ? R.string.agvn_save_import_none : R.string.agvn_save_import_unknown) + notes(activity, shortcut, game);
            String text = game.plain && !game.same
                    ? activity.getString(R.string.agvn_save_imported, count, readable(game.places.get(0).dir))
                    : restored(activity, game, count);
            return text + (backup.isFile() ? before(activity, backup) : "") + notes(activity, shortcut, game) + more;
        }, done);
    }

    /** {@code shortcut}'s game, to put saves in. Worker threads. */
    static AgvnSavePutBack game(Shortcut shortcut) {
        File profile = new File(shortcut.container.getRootDir(), ".wine/drive_c/users/" + ImageFs.USER);
        AgvnSavePutBack game = new AgvnSavePutBack(shortcut.name, AgvnSaveLocations.find(shortcut),
                AgvnSaveOwners.of(shortcut), profile, userReg(shortcut), prefsKey(shortcut));
        game.light = AgvnRunMode.isLight(shortcut);
        return game;
    }

    /** How many files were restored, or that all were there already, and that they may be none of the saves the game reads. */
    static String restored(Activity activity, AgvnSavePutBack game, int count) {
        String text = game.same ? activity.getString(R.string.agvn_nc_luu_same)
                : activity.getString(R.string.agvn_ui_library_restored, count);
        return game.found ? text : text + "\n\n" + unsure(activity, game);
    }

    /** For a zip with nothing where {@code game} reads its saves: until 12/2026 "Sao lưu ngay" left out the game's folder. */
    static String unsure(Activity activity, AgvnSavePutBack game) {
        boolean ownFolder = AgvnSaveLocations.known(game.places, game.light)
                && !game.places.get(0).zipPath.startsWith(AgvnSavePutBack.PROFILE);
        return activity.getString(R.string.agvn_nc_luu_unsure)
                + (ownFolder ? activity.getString(R.string.agvn_nc_luu_unsure_folder) : "");
    }

    /** What is to be said of the saves put in {@code game}: some it does not show as it runs now, some left out. */
    static String notes(Activity activity, Shortcut shortcut, AgvnSavePutBack game) {
        return (game.lightOnly ? "\n\n" + activity.getString(R.string.agvn_nc_luu_light_only, shortcut.name) : "")
                + (game.prefsLeft ? "\n\n" + activity.getString(R.string.agvn_nc_luu_prefs_left) : "");
    }

    /** Where the saves from before are: zipped in {@code backup}, or still in their place when it was not made. */
    static String before(Activity activity, File backup) {
        return backup.isFile() ? activity.getString(R.string.agvn_save_imported_backup, readable(backup))
                : activity.getString(R.string.agvn_nc_luu_unchanged);
    }

    /** Shows what {@code job} says, then {@code done}; the work is off the main thread. */
    static void run(Activity activity, Callable<String> job, Runnable done) {
        run(activity, R.string.agvn_save_working, R.string.agvn_save_error, job, done);
    }

    /** The same for what is no save: {@code wait} is shown meanwhile, {@code error} when it fails. */
    static void run(Activity activity, int wait, int error, Callable<String> job, Runnable done) {
        run(activity, wait, error, at -> job.call(), done);
    }

    /** Work on many games: {@code job} is given what shows how far it is, for {@link #counted}. */
    static void run(Activity activity, Counting job, Runnable done) {
        run(activity, R.string.agvn_save_working, R.string.agvn_save_error, job, done);
    }

    interface Counting {
        String call(Consumer<String> at) throws Exception;
    }

    /** "12/91 · name", the {@code n}th of {@code all}. */
    static String counted(int n, int all, String name) {
        return n + "/" + all + " · " + name;
    }

    private static void run(Activity activity, int wait, int error, Counting job, Runnable done) {
        AlertDialog working = new AlertDialog.Builder(activity).setMessage(wait).setCancelable(false).show();
        // minutes, with many games: a phone that falls asleep may stop the app at its work
        working.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        read(activity, () -> {
            try {
                return job.call(at -> activity.runOnUiThread(() -> working.setMessage(activity.getString(wait) + "\n" + at)));
            } catch (Exception e) {
                Log.w(TAG, "save transfer failed", e);
                return activity.getString(error, String.valueOf(e.getMessage()));
            }
        }, text -> {
            working.dismiss();
            message(activity, text);
            done.run();
        }, done);
    }

    /** {@code show}s what {@code job} finds off the main thread, or why it {@code failed}, unless the screen is gone by then. */
    static <T> void read(Activity activity, Callable<T> job, Consumer<T> show, Runnable failed) {
        read(activity, R.string.agvn_save_error, job, show, failed);
    }

    /** The same for what is no save: {@code error} is said when it fails. */
    static <T> void read(Activity activity, int error, Callable<T> job, Consumer<T> show, Runnable failed) {
        new Thread(() -> {
            Runnable then;
            try {
                T found = job.call();
                then = () -> show.accept(found);
            } catch (Exception e) {
                Log.w(TAG, "saves not read", e);
                then = () -> {
                    message(activity, activity.getString(error, String.valueOf(e.getMessage())));
                    failed.run();
                };
            }
            Runnable shown = then;
            activity.runOnUiThread(() -> {
                if (!activity.isFinishing() && !activity.isDestroyed()) shown.run();
            });
        }, "AgvnSaves").start();
    }

    static void message(Activity activity, String text) {
        new AlertDialog.Builder(activity).setMessage(text).setPositiveButton(android.R.string.ok, null).show();
    }

    /** An RPG Maker MV/MZ game on "Chạy nhẹ": its saves are files in its save folder, as on a PC. */
    private static boolean rpgMakerHtml(Shortcut shortcut) {
        return AgvnHtmlGame.RUNNER_HTML.equals(shortcut.getExtra(AgvnHtmlGame.EXTRA_RUNNER))
                && GameExeResolver.Engine.RPGMAKER_MV.name().equals(shortcut.getExtra(AgvnGameImporter.EXTRA_ENGINE));
    }

    /** A new copy of {@code shortcut}'s saves, of a {@link AgvnSaveBackups#kind}. */
    static File newZip(Shortcut shortcut, String kind) {
        shortcut.genUUID();
        File dir = AgvnSaveFolder.of(shortcut).claim();
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
        return new File(dir, dir.getName() + "_" + kind + "_" + stamp + ".zip");
    }

    static String prefsKey(Shortcut shortcut) {
        if (!GameExeResolver.Engine.UNITY.name().equals(shortcut.getExtra(AgvnGameImporter.EXTRA_ENGINE))) return null;
        String[] names = AgvnSaveLocations.unityNames(AgvnGameVersions.exeOf(shortcut));
        return names != null ? "Software\\" + names[0] + "\\" + names[1] : null;
    }

    /** True for a Unity game whose key in the registry is not known: its app.info is missing or lacks a name. */
    static boolean prefsUnknown(Shortcut shortcut) {
        return GameExeResolver.Engine.UNITY.name().equals(shortcut.getExtra(AgvnGameImporter.EXTRA_ENGINE))
                && prefsKey(shortcut) == null;
    }

    static File userReg(Shortcut shortcut) {
        return new File(shortcut.container.getRootDir(), ".wine/user.reg");
    }

    private static AgvnSaveTransfer.Source source(Activity activity, Uri uri) {
        String name = uri.getLastPathSegment();
        try (Cursor c = activity.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && c.getString(0) != null) name = c.getString(0);
        } catch (Exception ignored) {}
        String display = name != null ? name.substring(name.lastIndexOf('/') + 1) : "save";
        return new AgvnSaveTransfer.Source() {
            @Override public String name() { return display; }
            @Override public InputStream open() throws IOException {
                InputStream in = activity.getContentResolver().openInputStream(uri);
                if (in == null) throw new IOException("cannot open " + display);
                return in;
            }
        };
    }

    /** A path as the player knows it: relative to the phone storage, or on the container's Windows C: drive. */
    static String readable(File file) {
        String path = file.getPath(), storage = Environment.getExternalStorageDirectory().getPath() + "/";
        if (path.startsWith(storage)) return path.substring(storage.length());
        int users = path.indexOf("/.wine/drive_c/");
        return users >= 0 ? "C:\\" + path.substring(users + "/.wine/drive_c/".length()).replace('/', '\\') : path;
    }
}
