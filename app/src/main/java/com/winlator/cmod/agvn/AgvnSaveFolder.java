/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The folder of the copies of a game's saves, AGVN-Player/Saves/&lt;name&gt;. Two games of one name, in two environments, had
 * it together, and each was offered the saves of the other. It is one game's now, whose id (its card's "uuid") is in it;
 * another game of the name has a folder with its id in the name. A game that is gone leaves its folder to the next one of the
 * name: that is how a game added again, on a new phone too, finds its copies.
 */
public final class AgvnSaveFolder {
    /** The file with the id. Its date: since when the folder is one game's. */
    private static final String OWNER = ".agvn-game";

    private final File saves, plain, dir, note;
    private final String id;
    /** {@link #taken}: another game of the library has the folder of the name; {@link #twins}: there is another of the name. */
    private final boolean taken, twins;

    /** Reads files: worker threads. */
    public static AgvnSaveFolder of(Shortcut s) {
        List<File> desktops = new ArrayList<>();
        File[] all = s.container.getRootDir().getParentFile().listFiles((dir, name) -> name.startsWith(ImageFs.USER + "-"));
        if (all != null) for (File env : all) desktops.add(new File(env, ".wine/drive_c/users/" + ImageFs.USER + "/Desktop"));
        return new AgvnSaveFolder(new File(SettingsFragment.DEFAULT_WINLATOR_PATH, "Saves"), s.name, s.getExtra("uuid"), desktops);
    }

    /** {@code id}: the game's, "" when it has none yet; {@code desktops}: of all environments, with the library's cards. */
    AgvnSaveFolder(File saves, String game, String id, List<File> desktops) {
        this.saves = saves;
        this.id = id;
        plain = new File(saves, name(game));
        note = new File(plain, OWNER);
        Set<String> others = new HashSet<>();
        for (File desktop : desktops) for (String card : AgvnCardFiles.names(desktop)) {
            if (!name(card).equalsIgnoreCase(plain.getName())) continue;
            others.add(AgvnHtmlGame.readExtras(new File(desktop, card + ".desktop")).getOrDefault("uuid", ""));
        }
        others.remove(id);
        twins = !others.isEmpty();
        taken = !owner().isEmpty() && others.contains(owner());
        File own = id.isEmpty() ? plain : new File(saves, plain.getName() + "-" + id.substring(0, Math.min(8, id.length())));
        dir = taken || own.isDirectory() ? own : plain;
    }

    private String owner() {
        return note.isFile() ? FileUtils.readString(note).trim() : "";
    }

    public File dir() {
        return dir;
    }

    /** {@link #dir}, made when it is not there, and this game's from now on. */
    File claim() {
        dir.mkdirs();
        if (dir.equals(plain) && !id.isEmpty() && !id.equals(owner())) {
            long since = note.lastModified();
            if (FileUtils.writeString(note, id) && since > 0) note.setLastModified(since);
        }
        return dir;
    }

    /** The copies, the newest first. Of the folder another game has now those from before that too: they may be this one's. */
    List<File> zips() {
        if (!taken && dir.equals(plain)) return AgvnSaveBackups.list(dir);
        List<File> zips = dir.equals(plain) ? new ArrayList<>() : AgvnSaveBackups.list(dir);
        for (File zip : AgvnSaveBackups.list(plain)) if (zip.lastModified() < note.lastModified()) zips.add(zip);
        zips.sort(AgvnSaveBackups.NEWEST);
        return zips;
    }

    /** True for one of {@link #zips} that may be of the other game of the name: from when both had the folder. */
    boolean shared(File zip) {
        return (twins || !dir.equals(plain)) && zip.getParentFile().equals(plain)
                && (!note.isFile() || zip.lastModified() < note.lastModified());
    }

    /** The game is called {@code to} now, and its copies go along; {@code both}: another card has the old name, and they stay too. */
    void rename(String to, boolean both) {
        AgvnNamedFiles.folder(dir, new File(saves, name(to)), both && dir.equals(plain));
    }

    /** {@code game} as a folder of the shared storage can be called. */
    private static String name(String game) {
        String safe = game == null ? "" : game.replaceAll("[/\\\\:*?\"<>|]", "_").trim();
        return safe.isEmpty() ? "Game" : safe;
    }
}
