/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.WineRegistryEditor;
import com.winlator.cmod.midi.MidiManager;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Locale;

/**
 * The instruments Wine's DirectMusic plays a game's MIDI music with. Windows has gm.dls for this; Wine has nothing,
 * so a game that plays MIDI through DirectMusic (Wolf RPG's GuruGuruSMF, older RPG Maker and doujin games) had no
 * music at all, and nothing said why. The app's own sound font (the one "MIDI SoundFont" offers, 1.3 MB) is turned
 * into a DLS collection once ({@link AgvnDls}), kept where every container sees it, and named to Wine as the
 * default: HKLM Software\Microsoft\DirectMusic, "GMFilePath", which dmloader reads. Nothing is read from it until a
 * game asks for the default instruments. See docs/agvn/nhac-midi.md.
 */
public final class AgvnMidiBank {
    private static final String TAG = "AGVN";
    /** Under the root that Z: shows. The file's name carries the converter's version: a new one makes it again. */
    static final String DIR = "usr/share/agvn", PREFIX = "gm-", SUFFIX = ".dls";
    static final String FILE = PREFIX + AgvnDls.VERSION + SUFFIX;
    static final String VALUE = "GMFilePath";
    /** Container extra: the collection this container's registry was checked for. */
    static final String EXTRA = "agvnMidiBank";
    static final String[] KEYS = {"Software\\Microsoft\\DirectMusic", "Software\\Wow6432Node\\Microsoft\\DirectMusic"};
    /** The sound font's makers and licence (wt_210k_G_LICENSE.txt), kept in the collection made from it. */
    static final String CREDIT = "SONiVOX EAS GM Wavetable, Copyright 1993 Sonic Network, Inc. Creative Commons"
            + " Attribution 3.0 Unported. Converted from SF2 to DLS by AGVN Player.";
    /** Where Wine looks when the registry names nothing: a player's own gm.dls there stays the default. */
    static final String PLAYERS_OWN = "drive_c/windows/system32/drivers/gm.dls";
    private static volatile String note;

    private AgvnMidiBank() {}

    /** The line for the session's events, once; null when nothing changed at this launch. */
    public static String takeNote() {
        String n = note;
        note = null;
        return n;
    }

    /**
     * Before Wine starts; {@code imageFs}: the root that Z: shows. The registry is read once for a container and a
     * collection: the container's extra remembers. Returns true when that extra changed (the caller saves). Never
     * throws: music must not stop a game from starting.
     */
    public static boolean apply(Context context, Container container, File imageFs) {
        note = null;
        try {
            File wine = new File(container.getRootDir(), ".wine"), systemReg = new File(wine, "system.reg");
            if (!systemReg.isFile() || new File(wine, PLAYERS_OWN).isFile()) return false;
            File dls = new File(new File(imageFs, DIR), FILE);
            boolean made = false;
            if (!dls.isFile()) {
                byte[] sf2 = FileUtils.read(context, MidiManager.SF2_ASSETS_DIR + "/" + MidiManager.DEFAULT_SF2_FILE);
                if (sf2 == null || !make(ByteBuffer.wrap(sf2), MidiManager.DEFAULT_SF2_FILE, CREDIT, dls)) return false;
                made = true;
            }
            boolean known = FILE.equals(container.getExtra(EXTRA));
            boolean named = !known && register(systemReg, path());
            if (made || named) note = "Nhạc MIDI qua DirectMusic: bộ nhạc cụ mặc định là " + path();
            if (!known) container.putExtra(EXTRA, FILE);
            return !known;
        } catch (RuntimeException e) {
            Log.w(TAG, "DirectMusic's default instruments not set up", e);
            return false;
        }
    }

    /** The collection as Wine names it. */
    static String path() {
        return "Z:\\" + DIR.replace('/', '\\') + "\\" + FILE;
    }

    /**
     * Writes {@code sf2} as the DLS collection {@code dls}, whole or not at all, and removes the collections of
     * earlier versions beside it. False when it could not be made.
     */
    static boolean make(ByteBuffer sf2, String name, String credit, File dls) {
        File dir = dls.getParentFile(), part = new File(dir, dls.getName() + ".part");
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("no folder " + dir);
            int instruments = AgvnDls.write(AgvnSf2.read(sf2), "AGVN Player GM (" + name + ")", credit, part);
            if (!part.renameTo(dls)) throw new IOException("not renamed to " + dls.getName());
            File[] made = dir.listFiles((d, n) -> n.startsWith(PREFIX) && n.endsWith(SUFFIX));
            if (made != null) for (File f : made) if (!f.equals(dls)) f.delete();
            Log.i(TAG, "DirectMusic's default instruments: " + instruments + " in " + dls);
            return true;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "DirectMusic's default instruments not made from " + name, e);
            part.delete();
            return false;
        }
    }

    /**
     * Names {@code path} as the default collection in both registry views, where none is named or the one named is
     * the app's own (of an earlier version); a collection the player named stays. True when the registry changed.
     */
    static boolean register(File systemReg, String path) {
        String ours = path.substring(0, path.lastIndexOf('\\') + 1).toLowerCase(Locale.ROOT);
        boolean changed = false;
        try (WineRegistryEditor editor = new WineRegistryEditor(systemReg)) {
            for (String key : KEYS) {
                String now = editor.getStringValue(key, VALUE, "");
                if (now.equals(path) || !now.isEmpty() && !now.toLowerCase(Locale.ROOT).startsWith(ours)) continue;
                editor.setStringValue(key, VALUE, path);
                changed = true;
            }
        }
        return changed;
    }
}
