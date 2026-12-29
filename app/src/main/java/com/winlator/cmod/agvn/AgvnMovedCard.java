/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.FileManagerFragment;
import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.util.Collections;

/** A game's card written for another folder of the game ({@link AgvnMovedGame}). Off the main thread. */
final class AgvnMovedCard {
    private AgvnMovedCard() {}

    /**
     * The game of {@code s} is in {@code dir} from now on. Returns what the player is to know, or null. An error when it
     * cannot be written: the card is as it was then.
     */
    static String move(Context ctx, Shortcut s, File dir) throws IOException {
        File from = AgvnImportTwin.folderOf(s);
        String exe = AgvnMovedGame.program(s), index = s.getExtra(AgvnHtmlGame.EXTRA_INDEX), engine = s.getExtra(AgvnGameImporter.EXTRA_ENGINE);
        boolean light = AgvnMovedGame.light(s);
        if (!AgvnLibraryFile.write(s.file, moved(AgvnLibraryFile.read(s.file), from.getPath(), dir.getPath(), exe)))
            throw new IOException("cannot write " + s.file);
        FileManagerFragment.ensureExternalStorageMapped(s.container, new File(dir, exe)); // a memory card's drive letter
        AgvnNoMedia.mark(ctx, dir);
        new AgvnLightPrefs(ctx.getFilesDir()).carry(from.getPath(), dir.getPath()); // the "Chạy nhẹ" keys go by the folder
        Shortcut now = new Shortcut(s.container, s.file);
        AgvnRuntimeKept.moved(ctx, AgvnEngineLogs.gameDir(now), from, dir);
        AgvnWebPackCard.refresh(now, dir); // its pages may have been unpacked just before
        AgvnGameMark.note(ctx, now);
        // "Lưu hồ sơ game" keeps what the player set by the folder, for when the game is added again
        File root = AgvnSavedConfig.root();
        if (AgvnSavedConfig.fileFor(root, from).isFile()) AgvnSavedConfig.save(root, now, dir, exe);
        if (index.isEmpty() && !AgvnGameIds.ENGINES.contains(engine)) return null;
        boolean kept = named(new File(SettingsFragment.DEFAULT_WINLATOR_PATH), index.isEmpty() ? new File(from, "index.html") : new File(index), from, dir);
        // RPG Maker's saves are files in the folder, and so are WOLF RPG's
        return kept || !light || GameExeResolver.Engine.RPGMAKER_MV.name().equals(engine) || AgvnWolfGame.isExe(new File(index)) ? null
                : ctx.getString(R.string.agvn_nc_place_page_saves, from.getName());
    }

    /**
     * A page game's saves, and those of a Ren'Py 6 or 7 one on "Chạy nhẹ", are under a name, the folder's at first: the game,
     * whose first page was {@code page}, keeps it in {@code to} ({@link AgvnFollowGames#names}). False: it could not, as
     * nothing can be written there (a memory card on Android 9 and 10).
     */
    static boolean named(File agvnPlayer, File page, File from, File to) {
        String now = AgvnFollowGames.path(page.getPath(), from, to), name = AgvnGameIds.of(agvnPlayer, AgvnLightGame.folderOf(page));
        if (now == null) return true; // the page is of another folder, and stays there
        AgvnFollowGames.names(agvnPlayer, Collections.singleton(new File(now)), from, to);
        return name.equalsIgnoreCase(AgvnGameIds.of(agvnPlayer, AgvnLightGame.folderOf(new File(now))));
    }

    /** {@code card}, the text of a card, with the game in {@code to} instead of {@code from}, and all else as it was. */
    static String moved(String card, String from, String to, String exe) {
        String[] lines = card.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int at = line.indexOf('=') + 1;
            String value = line.substring(at);
            if (line.startsWith("Exec=")) {
                at = Math.max(at, line.lastIndexOf("wine ") + 5); // the program, as Shortcut reads it, then its arguments
                String args = AgvnExeRedirect.splitArgs(line.substring(at).replace("\"", "").trim())[1];
                lines[i] = line.substring(0, at) + "\"" + to + "/" + exe + "\"" + args;
            } else if (value.equals(from) || value.startsWith(from + "/")) {
                lines[i] = line.substring(0, at) + to + value.substring(from.length());
            }
        }
        return String.join("\n", lines);
    }
}
