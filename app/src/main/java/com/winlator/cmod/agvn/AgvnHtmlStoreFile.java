/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.winlator.cmod.SettingsFragment;

import java.io.BufferedInputStream;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The file of a page game's saves ({@link AgvnHtmlStore}): what the page's own storage held last, a line for a key. It is
 * in the game's folder ({@link AgvnHtmlStorePlace}), so it goes with the game and outlives the app's data.
 *
 * <p>The page takes the file when it has nothing itself, and when the app put the file there for the player
 * ({@link #changed}). At any other time what the page has counts, and the file is written over. One that the app did not
 * write last, from another phone or an old copy of the folder, may be saves of the player too: it gets a name of its own
 * first ({@link #aside}).
 */
final class AgvnHtmlStoreFile {
    static final String NAME = "agvn-page-save.json";
    /** Beside it: the page is to take the file whatever it has itself; when there is no file, it is to have nothing. */
    static final String TAKE = "agvn-page-save.take";
    /** No file is the app's own: the time ({@link #time}) of none. */
    static final long NONE = -1;
    private static final String TAG = "AGVN", HEAD = "{\"agvnPageSave\":1,\"time\":";
    private static final Pattern TIME = Pattern.compile(Pattern.quote(HEAD) + "(\\d{1,18}),");
    /** One at a time, over all games: one that is closing may still write as its next start reads. */
    private static final Object LOCK = new Object();

    private final File gameDir, agvnPlayer;
    /** The time in the file the app wrote, or the page took, last; kept between starts. */
    private final LongSupplier last;
    private final LongConsumer note;
    private File dir;
    /** Gives the saves of the game's Windows version ({@link AgvnPageSaveMove#first}); null: not asked for. */
    Supplier<Map<String, String>> first;

    AgvnHtmlStoreFile(File gameDir, File agvnPlayer, LongSupplier last, LongConsumer note) {
        this.gameDir = gameDir;
        this.agvnPlayer = agvnPlayer;
        this.last = last;
        this.note = note;
    }

    /** For the game whose first page is {@code index}. */
    static AgvnHtmlStoreFile of(Context ctx, File index) {
        File agvnPlayer = new File(SettingsFragment.DEFAULT_WINLATOR_PATH);
        SharedPreferences prefs = ctx.getSharedPreferences("agvn_page_saves", Context.MODE_PRIVATE);
        File gameDir = AgvnLightGame.folderOf(index);
        // of this folder, else of the game: its folder may have moved, and two that share a storage have a file each
        String game = AgvnHtmlGame.hostFor(agvnPlayer, index), here = game + gameDir.getPath();
        return new AgvnHtmlStoreFile(gameDir, agvnPlayer, () -> prefs.getLong(here, prefs.getLong(game, NONE)),
                time -> prefs.edit().putLong(here, time).putLong(game, time).commit());
    }

    /** The app put the file into {@code dir} for the player, or deleted it: the page has the same from its next start. */
    static void changed(File dir) throws IOException {
        dir.mkdirs();
        new File(dir, TAKE).createNewFile();
    }

    /** The page has {@code values} from its next start; the file that is in {@code dir} is kept under a name of its own. */
    static void put(File dir, Map<String, String> values) throws IOException {
        synchronized (LOCK) {
            File file = new File(dir, NAME);
            if (file.isFile()) aside(file);
            keep(file, values);
            changed(dir);
        }
    }

    /** {@code values} in {@code file}, a new one as the app writes them. */
    static void keep(File file, Map<String, String> values) throws IOException {
        File part = new File(file.getPath() + AgvnSaveCopy.PART);
        file.getParentFile().mkdirs();
        try {
            write(part, System.currentTimeMillis(), AgvnPageData.json(values));
            AgvnSaveCopy.replace(part, file);
        } finally {
            part.delete();
        }
    }

    /** What the page is to take now, or null; {@code empty}: it has nothing, and the game has not run yet. */
    String forPage(boolean empty) {
        synchronized (LOCK) {
            File file = in(NAME), mark = in(TAKE);
            try {
                if (!mark.isFile()) {
                    if (!empty) return null;
                    if (!file.isFile()) fetch(file);
                    if (!file.isFile() && first != null && last.getAsLong() == NONE) {
                        Map<String, String> windows = first.get();
                        if (!windows.isEmpty()) put(dir, windows);
                    }
                    if (!file.isFile()) return null;
                    changed(dir); // until the page has all of it: a part would pass for the whole at its next start
                }
                note.accept(NONE); // not to be written over before the page has it
                return file.isFile() ? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8) : "{\"data\":{}}";
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                Log.w(TAG, "a page's saves not read from " + file, e);
                mark.delete();
                return null;
            }
        }
    }

    /** The page has all of it, or cannot use it. */
    void taken(boolean whole) {
        synchronized (LOCK) {
            File file = in(NAME);
            Log.i(TAG, (whole ? "a page took its saves from " : "a page cannot use ") + file);
            try {
                if (whole) note.accept(time(file));
                else if (file.isFile()) aside(file);
            } catch (IOException e) {
                Log.w(TAG, file + " stays where it is", e);
            }
            in(TAKE).delete();
        }
    }

    /** All the page has, keys and values as JSON texts, to the file; returns the file's length. */
    long write(Map<String, String> all) throws IOException {
        synchronized (LOCK) {
            File file = in(NAME), part = in(NAME + AgvnSaveCopy.PART);
            if (in(TAKE).isFile()) return 0; // put there while the game is open: its next start has it
            if (all.isEmpty() && !file.exists()) return 0; // a game that keeps nothing gets no file
            dir.mkdirs();
            try {
                long time = System.currentTimeMillis(), there = time(file);
                write(part, time, all);
                if (!same(part, file)) { // else the file keeps its time, the last save's
                    if (file.exists() && there != last.getAsLong()) aside(file);
                    AgvnSaveCopy.replace(part, file);
                    there = time;
                }
                note.accept(there);
            } finally {
                part.delete();
            }
            return file.length();
        }
    }

    private static void write(File part, long time, Map<String, String> all) throws IOException {
        try (FileOutputStream out = new FileOutputStream(part)) {
            Writer text = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
            text.write(HEAD + time + ",\"data\":{");
            String before = "\n";
            for (Map.Entry<String, String> e : all.entrySet()) {
                text.write(before);
                text.write(e.getKey());
                text.write(':');
                text.write(e.getValue());
                before = ",\n";
            }
            text.write("\n}}\n");
            text.flush();
            out.getFD().sync(); // on the disk before the old one goes
        }
    }

    /** True when both hold the same saves: all but their first lines, which have the time, is the same. */
    private static boolean same(File a, File b) throws IOException {
        if (a.length() != b.length()) return false;
        try (InputStream x = new BufferedInputStream(new FileInputStream(a));
             InputStream y = new BufferedInputStream(new FileInputStream(b))) {
            boolean first = true;
            for (int c; (c = x.read()) != -1; first &= c != '\n') if (y.read() != c && !first) return false;
            return true;
        }
    }

    /** When the app wrote {@code file}, as its first line says; 0 for any other file, and for none. */
    private static long time(File file) throws IOException {
        if (!file.isFile()) return 0;
        byte[] start = new byte[64];
        try (InputStream in = new FileInputStream(file)) {
            Matcher m = TIME.matcher(new String(start, 0, Math.max(0, in.read(start)), StandardCharsets.ISO_8859_1));
            return m.lookingAt() ? Long.parseLong(m.group(1)) : 0;
        }
    }

    /** {@code file} goes to a name of its own, by its date, where the player finds it. */
    private static void aside(File file) throws IOException {
        String date = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date(file.lastModified()));
        File kept = new File(file.getParentFile(), NAME.replace(".json", "-" + date + ".json"));
        AgvnSaveCopy.replace(file, kept);
        Log.i(TAG, "other saves of a page kept as " + kept);
    }

    /** The file from the other of the two places: the game's folder could not be written to then, or cannot be now. */
    private void fetch(File file) throws IOException {
        File own = AgvnHtmlStorePlace.own(gameDir, agvnPlayer), other = new File(dir.equals(own) ? gameDir : own, NAME);
        if (!other.isFile()) return;
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            copy.add(other, file);
            copy.finish(false);
        }
    }

    private File in(String name) {
        if (dir == null) dir = AgvnHtmlStorePlace.folder(gameDir, agvnPlayer);
        return new File(dir, name);
    }
}
