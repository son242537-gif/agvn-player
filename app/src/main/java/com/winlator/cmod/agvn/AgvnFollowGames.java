/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.FileManagerFragment;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.core.StringUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * A folder or file was moved or renamed in the file manager ({@link AgvnFileMove}): the library's cards of the games in
 * it, the settings saved for them ({@link AgvnSavedConfig}) and the folders picked for "Thêm game" follow it. They kept
 * the old place, and such a game no longer started. A Ren'Py game's folder in AGVN-Player has the name of the game's
 * folder, and gets the new one with it: the saves of a Ren'Py 7 game are there. Those of a web game keep the old name
 * ({@link AgvnPageName}).
 */
final class AgvnFollowGames {
    private AgvnFollowGames() {}

    /** {@code from} is {@code to} now. How many cards were changed. Slow: off the main thread. */
    static int follow(Context ctx, File from, File to) {
        int games = 0;
        Map<String, String> renamed = new HashMap<>();
        Set<String> kept = new HashSet<>();
        Set<File> pages = new HashSet<>();
        for (Container c : new ContainerManager(ctx).getContainers()) {
            File[] cards = c.getDesktopDir().listFiles((dir, name) -> name.endsWith(".desktop"));
            if (cards != null) for (File card : cards) {
                List<String> lines = AgvnLibraryFile.lines(card), now = card(lines, from, to, exe -> AgvnExeRedirect.toUnixPath(exe, c));
                String was = new File(extra(lines, AgvnGameImporter.EXTRA_GAME_DIR)).getName();
                String is = new File(extra(now != null ? now : lines, AgvnGameImporter.EXTRA_GAME_DIR)).getName();
                if (now == null || !AgvnLibraryFile.write(card, String.join("\n", now) + "\n")) {
                    kept.add(was.toLowerCase(Locale.ROOT));
                    continue;
                }
                games++;
                String page = extra(now, AgvnHtmlGame.EXTRA_INDEX);
                if (!page.isEmpty()) pages.add(new File(page));
                kept.add(is.toLowerCase(Locale.ROOT));
                if (!is.equals(was)) renamed.put(was, is);
                FileManagerFragment.ensureExternalStorageMapped(c, to); // on a memory card: its drive letter
            }
        }
        File root = new File(SettingsFragment.DEFAULT_WINLATOR_PATH);
        AgvnSavedConfig.moved(AgvnSavedConfig.root(), from, to);
        AgvnGameRoots.moved(ctx, from, to);
        for (File page : pages) AgvnPageName.follow(page, from, to);
        for (Map.Entry<String, String> name : renamed.entrySet()) {
            File there = AgvnRenpyGame.publicDir(root, new File(name.getKey()));
            boolean both = kept.contains(name.getKey().toLowerCase(Locale.ROOT)); // another game's folder is still called so
            if (there.isDirectory()) AgvnNamedFiles.folder(there, AgvnRenpyGame.publicDir(root, new File(name.getValue())), both);
        }
        return games;
    }

    /** The lines of a card whose game was in {@code from}, now for {@code to}; null when nothing in it was there. */
    static List<String> card(List<String> lines, File from, File to, Function<String, String> unix) {
        List<String> out = new ArrayList<>();
        boolean settings = false, changed = false;
        for (String line : lines) {
            String now = null;
            int eq = line.indexOf('=');
            if (line.startsWith("[")) settings = line.contains("[Extra Data]");
            else if (settings && eq > 0) { // the game's folder, its page, a cover in the game's folder
                String path = path(line.substring(eq + 1), from, to);
                if (path != null) now = line.substring(0, eq + 1) + path;
            } else if (line.startsWith("Exec=")) now = exec(line, from, to, unix);
            changed |= now != null;
            out.add(now != null ? now : line);
        }
        return changed ? out : null;
    }

    /** The program is written as {@link AgvnGameImporter} does, also where an old card had it by its Windows path. */
    private static String exec(String line, File from, File to, Function<String, String> unix) {
        int at = line.lastIndexOf("wine ") + 5; // as Shortcut reads it
        if (at < 5) return null;
        String program = StringUtils.unescape(line.substring(at)), exe = unix.apply(program);
        String path = exe != null ? path(exe, from, to) : null;
        return path != null ? line.substring(0, at) + "\"" + path + "\"" + AgvnExeRedirect.splitArgs(program.replace("\"", ""))[1] : null;
    }

    /** Where {@code path} is once {@code from} is {@code to}; null when it is no path, or none in there. */
    static String path(String path, File from, File to) {
        File file = new File(path);
        if (!file.isAbsolute()) return null;
        String at = AgvnGameScanner.canonical(file), old = AgvnGameScanner.canonical(from);
        if (!at.equals(old) && !at.startsWith(old + File.separator)) return null;
        return to.getAbsolutePath() + at.substring(old.length());
    }

    /** What a card has under {@code name}; "" for a card that does not say. */
    private static String extra(List<String> lines, String name) {
        String key = name + "=";
        for (String line : lines) if (line.startsWith(key)) return line.substring(key.length());
        return "";
    }
}
