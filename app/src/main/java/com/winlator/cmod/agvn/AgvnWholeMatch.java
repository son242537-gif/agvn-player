/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Which game on this phone a game of a library's copy is. The new phone has it in another place, so its folder's name and
 * its program tell. They do not for a folder many games have ("Game", "Windows"), for another version, or when the phone has
 * two such folders: then the player is asked, and no game is taken for another. Pure Java.
 */
final class AgvnWholeMatch {
    /** A game on this phone: a card of the library, or a folder that is not in it yet. */
    static final class Place {
        final String name, folder, exe, engine;
        final File dir;
        /** The id of its card, or null without one. */
        final String id;
        /** What the caller knows it by. */
        final Object what;

        Place(String id, String name, File dir, File exe, String engine, Object what) {
            this.id = id;
            this.name = name;
            this.dir = dir;
            this.folder = AgvnGameTitle.folderName(dir);
            this.exe = program(dir, exe);
            this.engine = engine;
            this.what = what;
        }
    }

    final AgvnWholeGame game;
    /** The one it surely is, or null. */
    Place place;
    /** Those it may be, for the player to tell. */
    final List<Place> maybe = new ArrayList<>();

    private AgvnWholeMatch(AgvnWholeGame game) {
        this.game = game;
    }

    /** {@code exe} below {@code dir}, "" when it is not there: a copy made for phones often has none. */
    static String program(File dir, File exe) {
        String rel = exe != null && exe.isFile() ? AgvnProfileSettings.relative(dir, exe) : null;
        return rel != null ? rel : "";
    }

    /** Each of {@code games} with what it is of {@code places}; no place is of two of them. */
    static List<AgvnWholeMatch> of(List<AgvnWholeGame> games, List<Place> places) {
        List<Place> free = new ArrayList<>(places);
        List<AgvnWholeMatch> out = new ArrayList<>();
        for (AgvnWholeGame game : games) out.add(new AgvnWholeMatch(game));
        for (AgvnWholeMatch m : out) for (Place p : places) // the very card, on the phone the copy was made on
            if (m.place == null && !m.game.id.isEmpty() && m.game.id.equals(p.id) && free.remove(p)) m.place = p;
        for (int step = 0; step < 2; step++) for (AgvnWholeMatch m : out) { // of two cards of one game, the one of its name
            if (m.place != null) continue;
            List<Place> same = new ArrayList<>(), cards = new ArrayList<>();
            for (Place p : free) if (sure(m.game, p) && (step > 0 || p.name.equalsIgnoreCase(m.game.name))) same.add(p);
            for (Place p : same) if (p.id != null) cards.add(p);
            List<Place> best = cards.isEmpty() ? same : cards; // beside a folder the player did not add, the one he did
            if (best.size() == 1 && free.remove(best.get(0))) m.place = best.get(0);
        }
        for (AgvnWholeMatch m : out) if (m.place == null) for (Place p : free) if (like(m.game, p)) m.maybe.add(p);
        return out;
    }

    private static boolean sameFolder(AgvnWholeGame game, Place p) {
        boolean engine = !game.engine.isEmpty() && game.engine.equals(p.engine);
        return game.folder.equalsIgnoreCase(p.folder)
                && (game.exe.equalsIgnoreCase(p.exe) || (game.exe.isEmpty() || p.exe.isEmpty()) && engine);
    }

    private static boolean sure(AgvnWholeGame game, Place p) {
        return sameFolder(game, p) && !AgvnSaveNames.of(game.folder).isEmpty();
    }

    private static boolean like(AgvnWholeGame game, Place p) {
        return sameFolder(game, p) || common(game.folder, p.folder) || common(game.name, p.name)
                || common(program(game.exe), program(p.exe));
    }

    private static boolean common(String a, String b) {
        return !Collections.disjoint(AgvnSaveNames.of(a), AgvnSaveNames.of(b));
    }

    private static String program(String exe) {
        return exe.substring(exe.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT).replaceFirst("\\.[^.]*$", "");
    }

    /** The player says that it is {@code p}, which is no other game's from now on; null: none of them. */
    void tell(Place p, Collection<AgvnWholeMatch> all) {
        place = p;
        if (p != null) for (AgvnWholeMatch m : all) m.maybe.remove(p);
        maybe.clear();
    }
}
