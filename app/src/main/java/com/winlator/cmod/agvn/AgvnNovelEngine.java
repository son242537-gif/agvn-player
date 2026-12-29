/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.GameExeResolver.Engine;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Eight engines of Japanese visual novels: BGI (Ethornell), CatSystem2, YU-RIS, Majiro, Artemis, RealLive, AliceSoft's
 * System and LiveMaker. Their games were of no known engine: garbled or no text until the player found the Japanese
 * locale, and a PC's keys. Known by the first bytes of their own archives, never by a file's name alone: ".arc", ".int"
 * and ".dat" are anybody's. Only for a game being added ({@link #of}): one the library has keeps what it was added with.
 * What the archives start with was read in GARbro (https://github.com/morkt/GARbro, MIT, b09ee457) and pylivemaker; no
 * code of theirs is here. Mirrored by tools/agvn/agvn_profile_lib.py. Pure Java.
 */
final class AgvnNovelEngine {
    private static final Set<Engine> ALL = EnumSet.of(Engine.BGI, Engine.CATSYSTEM2, Engine.YURIS, Engine.MAJIRO,
            Engine.ARTEMIS, Engine.REALLIVE, Engine.ALICESOFT, Engine.LIVEMAKER);
    /** Files opened at most in one folder; the first archive tells already. */
    private static final int MAX_FILES = 24;

    private AgvnNovelEngine() {}

    static boolean is(Engine engine) {
        return ALL.contains(engine);
    }

    /** As {@link #is(Engine)} for the name on a card; false for none. */
    static boolean is(String engine) {
        for (Engine e : ALL) if (e.name().equals(engine)) return true;
        return false;
    }

    /** The engine of a game being added: what {@link GameExeResolver#detectEngine} says, else one of these. Reads files. */
    static Engine of(File gameDir) {
        Engine engine = GameExeResolver.detectEngine(gameDir);
        return engine != Engine.UNKNOWN || GameExeResolver.chromiumShell(gameDir) ? engine : find(gameDir);
    }

    private static Engine find(File dir) {
        File[] files = AgvnRgssGame.list(dir);
        Arrays.sort(files);
        if (named(files, "system40.ini") != null || named(files, "alicestart.ini") != null) return Engine.ALICESOFT;
        if (realLive(files)) return Engine.REALLIVE;
        int[] opened = new int[1];
        for (File f : files) {
            if (f.isDirectory()) {
                String name = f.getName().toLowerCase(Locale.ROOT);
                if ((name.equals("reallivedata") || name.equals("kineticdata")) && realLive(AgvnRgssGame.list(f))) return Engine.REALLIVE;
                if (!name.equals("pac")) continue; // where YU-RIS has its archives
                File[] packs = AgvnRgssGame.list(f);
                Arrays.sort(packs);
                for (File pack : packs) if (engine(pack, opened) == Engine.YURIS) return Engine.YURIS;
            } else {
                Engine engine = engine(f, opened);
                if (engine != null) return engine;
            }
        }
        return Engine.UNKNOWN;
    }

    private static boolean realLive(File[] files) {
        return named(files, "gameexe.ini") != null && named(files, "seen.txt") != null;
    }

    private static File named(File[] files, String name) {
        for (File f : files) if (f.getName().equalsIgnoreCase(name) && f.isFile()) return f;
        return null;
    }

    /** The engine whose archive {@code f} is, or null. */
    private static Engine engine(File f, int[] opened) {
        String name = f.getName().toLowerCase(Locale.ROOT);
        String type = name.substring(name.lastIndexOf('.') + 1);
        if (!Arrays.asList("arc", "int", "ypf", "pfs", "afa", "ald", "ext", "exe").contains(type) && !name.equals("game.dat")) return null;
        if (!f.isFile() || opened[0]++ >= MAX_FILES) return null;
        try (RandomAccessFile in = new RandomAccessFile(f, "r")) {
            String head = text(in, 0, 12);
            switch (type) {
                case "arc": return head.equals("PackFile    ") || head.equals("BURIKO ARC20") ? Engine.BGI
                        : head.startsWith("MajiroArcV") ? Engine.MAJIRO : null;
                case "int": return head.startsWith("KIF\0") ? Engine.CATSYSTEM2 : null;
                case "ypf": return head.startsWith("YPF\0") ? Engine.YURIS : null;
                case "pfs": return head.startsWith("pf2") || head.startsWith("pf6") || head.startsWith("pf8") ? Engine.ARTEMIS : null;
                case "afa": return head.startsWith("AFAH") ? Engine.ALICESOFT : null;
                case "ald": return ald(in) ? Engine.ALICESOFT : null;
                case "exe": return liveMakerExe(in) ? Engine.LIVEMAKER : null;
                default: return liveMaker(head) ? Engine.LIVEMAKER : null; // game.dat, or its index game.ext
            }
        } catch (IOException e) {
            return null;
        }
    }

    /** An .ald ends with 16 bytes that say its version and, in the next four, their own length. */
    private static boolean ald(RandomAccessFile in) throws IOException {
        byte[] end = AgvnPeCheck.read(in, in.length() - 16, 16);
        if (end == null) return false;
        long version = AgvnPeCheck.u32(end, 0);
        return (version == 0x014c4e || version == 0x012020) && AgvnPeCheck.u32(end, 4) == 16;
    }

    /** LiveMaker's list of files: "vf", then its version, 100 to 102. */
    private static boolean liveMaker(String head) {
        return head.length() >= 6 && head.startsWith("vf") && head.charAt(2) >= 100 && head.charAt(2) <= 102
                && head.startsWith("\0\0\0", 3);
    }

    /** A game in one exe: behind the program its files, where they start, and "lv". */
    private static boolean liveMakerExe(RandomAccessFile in) throws IOException {
        byte[] end = AgvnPeCheck.read(in, in.length() - 6, 6);
        return end != null && end[4] == 'l' && end[5] == 'v' && liveMaker(text(in, AgvnPeCheck.u32(end, 0), 6));
    }

    /** Up to {@code length} bytes at {@code at}, one letter each. */
    private static String text(RandomAccessFile in, long at, int length) throws IOException {
        byte[] bytes = AgvnPeCheck.read(in, at, (int) Math.max(0, Math.min(length, in.length() - at)));
        return bytes != null ? new String(bytes, StandardCharsets.ISO_8859_1) : "";
    }

    /**
     * The folder in {@code gameDir} such a game keeps its saves in, when it is there: the maker names it, so none is
     * supposed. Null for none, as for a game that saves in "Documents".
     */
    static File saves(File gameDir) {
        File[] files = AgvnRgssGame.list(gameDir);
        Arrays.sort(files);
        for (File f : files) if (f.getName().matches("(?i)save ?data|saves?|userdata") && f.isDirectory()) return f;
        return null;
    }

    /**
     * For {@code now}, the places of a new version just added to {@code gameDir}: the folder its {@code old} one has saves
     * in ({@link #saves}). Such a game makes it with its first save, and until then nothing would be copied. Whatever the
     * engine: the old one's card may be of none, and one the app knows may save elsewhere than most of its games. With a
     * folder of another name in the new version the old saves are only told of.
     */
    static void addSaves(List<AgvnSaveLocations.Location> old, File oldDir, List<AgvnSaveLocations.Location> now, File gameDir) {
        File saves = oldDir != null && gameDir != null ? saves(oldDir) : null;
        if (saves == null) return;
        String name = "game/" + saves.getName();
        String zip = old.stream().map(place -> place.zipPath).filter(name::equalsIgnoreCase).findFirst().orElse(null);
        if (zip == null) old.add(new AgvnSaveLocations.Location(saves, zip = name, null));
        String in = zip;
        File own = saves(gameDir);
        if ((own == null || own.getName().equalsIgnoreCase(saves.getName())) && now.stream().noneMatch(place -> place.zipPath.equals(in)))
            now.add(new AgvnSaveLocations.Location(own != null ? own : new File(gameDir, saves.getName()), zip, null));
    }
}
