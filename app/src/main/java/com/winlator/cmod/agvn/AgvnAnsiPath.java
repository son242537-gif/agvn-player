/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

/**
 * An old game in a folder whose name its language has no letters for. A program from before Unicode asks Windows for its
 * own folder in the code page of its language (GetModuleFileNameA): Shift-JIS for a Japanese game, which has no "ơ" and
 * no "戏". In "Trò chơi" or "游戏" it is told a name with other letters in their place and finds none of its files
 * (KiriKiri 2 looks for its data.xp3 so). Such a game starts by a plain name instead, through {@link AgvnPathLink}.
 *
 * <p>Only where its own path would break: the program is an old one by what it imports ({@link #old}; a packed one
 * hides that, and starts as before), and a folder on its way has a letter outside the code page of the game's LC_ALL.
 * A game that has run well from such a path keeps it ({@link #linked}).
 */
final class AgvnAnsiPath {
    /**
     * Kept with the settings that ran well (AgvnGoodConfig): its good runs are no sign that the game can do with a path
     * its code page cannot write. They went through the link, or ran in a code page that can write it.
     */
    static final String LINKED = "pathLink";
    /** The languages of the app's list (some_lc_all) with a code page of their own; the others, and none, have 1252. */
    private static final String[][] PAGES = {{"ja", "932"}, {"ko", "949"}, {"zh_tw", "950"}, {"zh_hk", "950"},
            {"zh", "936"}, {"vi", "1258"}, {"ru", "1251"}, {"ar", "1256"}};
    private static final List<String> OWN_FOLDER = Arrays.asList("GetModuleFileNameA", "GetCurrentDirectoryA"),
            WINDOW = Arrays.asList("RegisterClassA", "RegisterClassExA"),
            UNICODE_WINDOW = Arrays.asList("RegisterClassW", "RegisterClassExW", "CreateWindowExW"),
            START = Arrays.asList("GetCommandLineA", "__getmainargs", "_acmdln", "__p__acmdln",
                    "_get_narrow_winmain_command_line"),
            UNICODE_START = Arrays.asList("GetCommandLineW", "__wgetmainargs", "_wcmdln", "__p__wcmdln",
                    "_get_wide_winmain_command_line");
    /** The entries of its import lists read at most, and the bytes of a name: the longest one above has 32. */
    private static final int MAX_ENTRIES = 20_000, NAME = 40;

    private AgvnAnsiPath() {}

    /**
     * The code page to name the folders above {@code exe} (a phone path) in for this start of {@code s}, whose LC_ALL is
     * {@code locale}; null when the game starts from the path it has. Reads the exe and what the app keeps of the game.
     */
    static Charset codePage(Context ctx, Shortcut s, String exe, String locale) {
        Charset page = exe != null ? codePage(locale) : null;
        if (page == null || StandardCharsets.US_ASCII.newEncoder().canEncode(new File(exe).getParent())) return null;
        if (!old(functions(new File(exe)))) return null;
        Properties state = AgvnGoodConfig.load(ctx, s);
        boolean noted = state.containsKey(LINKED);
        boolean link = linked(state, page.newEncoder().canEncode(new File(exe).getParent()));
        if (!noted && state.containsKey(LINKED)) AgvnGoodConfig.save(ctx, s, state);
        return link ? page : null;
    }

    /** The code page of a program in {@code locale} ("ja_JP.UTF-8": Shift-JIS); null for one this phone does not have. */
    static Charset codePage(String locale) {
        String language = locale != null ? locale.toLowerCase(Locale.ROOT) : "", number = "1252";
        for (String[] page : PAGES) {
            if (!language.startsWith(page[0])) continue;
            number = page[1];
            break;
        }
        try {
            return Charset.forName("windows-" + number);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * True for a program from before Unicode, by the {@code functions} it imports: it asks for its own folder in the code
     * page, and its windows, or else its start, are of that kind. Not by its start alone: a newer compiler puts both
     * kinds of it into every program, and a Unicode one may begin the old way.
     */
    static boolean old(Set<String> functions) {
        return any(functions, OWN_FOLDER) && !any(functions, UNICODE_WINDOW)
                && (any(functions, WINDOW) || any(functions, START) && !any(functions, UNICODE_START));
    }

    private static boolean any(Set<String> functions, List<String> of) {
        return !Collections.disjoint(functions, of);
    }

    /**
     * True when the game goes through the link at this start; {@code readable}: its code page can write its own path, so
     * it starts from that. Either is noted in {@code state} ({@link #LINKED}): Proton 10 runs a Japanese game in 1252
     * ({@link AgvnWine10#ignoresLanguage}), and its good runs on Proton 9, in Shift-JIS, do not keep it off the link
     * there. False, and nothing noted, for one that ran well before from a path it cannot read: it can do with that.
     */
    static boolean linked(Properties state, boolean readable) {
        if (!readable && !state.containsKey(LINKED) && AgvnGoodConfig.hasGood(state)) return false;
        state.setProperty(LINKED, "1");
        return !readable;
    }

    /** The functions {@code exe} imports by name; none for a file that is no program or cannot be read. */
    static Set<String> functions(File exe) {
        Set<String> names = new HashSet<>();
        try (RandomAccessFile f = new RandomAccessFile(exe, "r")) {
            AgvnPeFacts.Header h = AgvnPeFacts.Header.read(f);
            long dll = h != null && h.entries > 1 ? AgvnPeFacts.offset(h.table, AgvnPeCheck.u32(h.opt, h.dirs + 8)) : -1;
            for (int left = MAX_ENTRIES; dll > 0 && left > 0; dll += 20, left--) {
                byte[] d = AgvnPeCheck.read(f, dll, 20);
                if (d == null || AgvnPeCheck.u32(d, 12) == 0) break;
                long list = AgvnPeCheck.u32(d, 0) != 0 ? AgvnPeCheck.u32(d, 0) : AgvnPeCheck.u32(d, 16);
                left = functions(f, h, AgvnPeFacts.offset(h.table, list), names, left);
            }
            return names;
        } catch (IOException | RuntimeException e) {
            return Collections.emptySet();
        }
    }

    /** Adds the names of the list at {@code at}, one DLL's; what is {@code left} to read after it. */
    private static int functions(RandomAccessFile f, AgvnPeFacts.Header h, long at, Set<String> names, int left)
            throws IOException {
        int size = h.dirs == 112 ? 8 : 4; // an entry of a 64-bit or a 32-bit program
        for (; at > 0 && left > 0; at += size, left--) {
            byte[] entry = AgvnPeCheck.read(f, at, size);
            if (entry == null || AgvnPeCheck.u32(entry, 0) == 0) break;
            long name = AgvnPeFacts.offset(h.table, AgvnPeCheck.u32(entry, 0)) + 2;
            if (entry[size - 1] < 0 || name < 2) continue; // imported by its number
            byte[] text = AgvnPeCheck.read(f, name, (int) Math.min(NAME, f.length() - name));
            names.add(new String(text, StandardCharsets.US_ASCII).split("\0", 2)[0]);
        }
        return left;
    }
}
