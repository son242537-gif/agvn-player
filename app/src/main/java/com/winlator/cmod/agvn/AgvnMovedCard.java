/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.FileManagerFragment;
import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;

/** A game's card written for another folder of the game ({@link AgvnMovedGame}). Off the main thread. */
final class AgvnMovedCard {
    private AgvnMovedCard() {}

    /**
     * The game of {@code s} is in {@code dir} from now on. Returns what the player is to know, or null. An error when it
     * cannot be written: the card is as it was then.
     */
    static String move(Context ctx, Shortcut s, File dir) throws IOException {
        File from = AgvnImportTwin.folderOf(s);
        String exe = AgvnMovedGame.program(s), engine = s.getExtra(AgvnGameImporter.EXTRA_ENGINE);
        if (GameExeResolver.Engine.RENPY.name().equals(engine)) carry(from, dir, new File(SettingsFragment.DEFAULT_WINLATOR_PATH));
        if (!AgvnLibraryFile.write(s.file, moved(AgvnLibraryFile.read(s.file), from.getPath(), dir.getPath(), exe)))
            throw new IOException("cannot write " + s.file);
        FileManagerFragment.ensureExternalStorageMapped(s.container, new File(dir, exe)); // a memory card's drive letter
        AgvnNoMedia.mark(ctx, dir);
        new AgvnLightPrefs(ctx.getFilesDir()).carry(from.getPath(), dir.getPath()); // the "Chạy nhẹ" keys go by the folder
        Shortcut now = new Shortcut(s.container, s.file);
        AgvnGameMark.note(ctx, now);
        // "Lưu hồ sơ game" keeps what the player set by the folder, for when the game is added again
        File root = AgvnSavedConfig.root();
        if (AgvnSavedConfig.fileFor(root, from).isFile()) AgvnSavedConfig.save(root, now, dir, exe);
        // a page keeps its saves by the name of its folder (AgvnHtmlGame.hostFor), but RPG Maker's are files in it
        String index = s.getExtra(AgvnHtmlGame.EXTRA_INDEX);
        boolean page = AgvnHtmlGame.RUNNER_HTML.equals(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER)) && !index.isEmpty()
                && !GameExeResolver.Engine.RPGMAKER_MV.name().equals(engine) && from.equals(AgvnLightGame.folderOf(new File(index)));
        return page && !from.getName().equalsIgnoreCase(dir.getName()) ? ctx.getString(R.string.agvn_nc_place_page_saves, from.getName()) : null;
    }

    /**
     * A Ren'Py 6 or 7 game's saves on "Chạy nhẹ" are in AGVN-Player, by the name of its folder ({@link AgvnRenpyGame#publicDir}):
     * they are copied to where the new name has them. The old ones stay: two games may have had folders of that name.
     */
    static void carry(File from, File to, File agvnPlayer) throws IOException {
        File old = AgvnRenpyGame.publicDir(agvnPlayer, from), now = AgvnRenpyGame.publicDir(agvnPlayer, to);
        if (old.equals(now)) return;
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            copy.addAll(new AgvnSaveLocations.Location(old, "", null), now);
            copy.finish(false);
        }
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
