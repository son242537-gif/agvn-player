/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * Finds where a game of an unknown engine keeps its saves ({@link AgvnSaveSpots}). After it was played the app looks what it
 * wrote ({@link AgvnSaveKeeper}), and "Save của game" shows that and asks: it may be a log or a cache. Nothing counts as
 * saves before the player says so, or picks the folder.
 */
public final class AgvnSaveFind {
    private static final String FOUND = "found", NO = "no";

    private AgvnSaveFind() {}

    static File profile(Shortcut s) {
        return new File(s.container.getRootDir(), ".wine/drive_c/users/" + ImageFs.USER);
    }

    /** Notes what {@code s} wrote since {@code start}, when it is not surely known where it saves. Worker threads. */
    static void look(Context app, Shortcut s, AgvnSaveSet saves, long start) {
        if (saves.known || start <= 0) return;
        Properties p = AgvnPropsFile.load(note(app, s));
        Set<String> found = new LinkedHashSet<>(AgvnSaveSpots.written(AgvnEngineLogs.gameDir(s), profile(s),
                start - 2_000, AgvnSaveOwners.of(s))); // a memory card's times are coarse
        found.addAll(AgvnSaveSpots.split(p.getProperty(FOUND, ""))); // of a time before
        found.removeAll(AgvnSaveSpots.split(p.getProperty(NO, "")));
        String now = String.join("|", found);
        if (now.equals(p.getProperty(FOUND, ""))) return;
        p.setProperty(FOUND, now);
        AgvnPropsFile.store(p, note(app, s), "AGVN Player: where a game may keep its saves");
    }

    /** What {@link #look} found that is still there, for the player to say; empty when there is nothing to ask. */
    static List<AgvnSaveLocations.Location> seen(Context ctx, Shortcut s) {
        List<AgvnSaveLocations.Location> out = new ArrayList<>();
        for (String spot : spots(ctx, s)) out.addAll(place(s, spot));
        return out;
    }

    private static List<String> spots(Context ctx, Shortcut s) {
        List<String> spots = AgvnSaveSpots.split(AgvnPropsFile.load(note(ctx, s)).getProperty(FOUND, ""));
        spots.removeIf(spot -> {
            for (AgvnSaveLocations.Location place : place(s, spot)) if (!files(place).isEmpty()) return false;
            return true;
        });
        return spots;
    }

    private static List<AgvnSaveLocations.Location> place(Shortcut s, String spot) {
        return AgvnSaveSpots.places(spot, AgvnEngineLogs.gameDir(s), profile(s));
    }

    private static List<File> files(AgvnSaveLocations.Location place) {
        try {
            return AgvnSaveCopy.files(place);
        } catch (IOException e) { // it cannot be read, or copied
            return new ArrayList<>();
        }
    }

    /** Shows them, all ticked, and asks which are saves; {@code done} however it ends. */
    public static void ask(Activity a, Shortcut s, Runnable done) {
        List<String> rows = new ArrayList<>();
        AgvnSaveDialogs.read(a, () -> {
            List<String> spots = spots(a, s);
            for (String spot : spots) rows.add(row(place(s, spot).get(0)));
            return spots;
        }, spots -> {
            boolean[] ticked = new boolean[spots.size()];
            Arrays.fill(ticked, true);
            new AlertDialog.Builder(a)
                    .setTitle(R.string.agvn_nc_luu_find_ask)
                    .setMultiChoiceItems(rows.toArray(new String[0]), ticked, (d, i, on) -> ticked[i] = on)
                    .setPositiveButton(R.string.agvn_nc_luu_find_yes, (d, w) -> {
                        List<String> yes = new ArrayList<>(), no = new ArrayList<>();
                        for (int i = 0; i < ticked.length; i++) (ticked[i] ? yes : no).add(spots.get(i));
                        said(a, s, yes, no, done);
                    })
                    .setNegativeButton(R.string.agvn_nc_luu_find_no, (d, w) -> said(a, s, new ArrayList<>(), spots, done))
                    .setOnCancelListener(d -> done.run())
                    .show();
        }, done);
    }

    /** The folder as the player knows it, and the newest of its files, to tell a save by. */
    static String row(AgvnSaveLocations.Location place) {
        File newest = null;
        List<File> files = files(place);
        for (File f : files) if (newest == null || f.lastModified() > newest.lastModified()) newest = f;
        return AgvnSaveDialogs.readable(place.dir) + (newest == null ? "" : "\n" + newest.getName()
                + (files.size() > 1 ? " (+" + (files.size() - 1) + ")" : "") + " · " + AgvnSaveRestore.date(newest.lastModified()));
    }

    private static void said(Activity a, Shortcut s, Collection<String> yes, Collection<String> no, Runnable done) {
        AgvnSaveDialogs.read(a, () -> {
            Properties p = AgvnPropsFile.load(note(a, s));
            Set<String> not = new LinkedHashSet<>(AgvnSaveSpots.split(p.getProperty(NO, "")));
            not.addAll(no);
            p.setProperty(NO, String.join("|", not));
            p.setProperty(FOUND, "");
            AgvnPropsFile.store(p, note(a, s), "AGVN Player: where a game may keep its saves");
            tell(s, yes);
            return yes;
        }, told -> done.run(), done);
    }

    /** {@code spots} are places of the game's saves from now on, with those the card has. */
    static void tell(Shortcut s, Collection<String> spots) {
        Set<String> all = new LinkedHashSet<>(AgvnSaveSpots.split(s.getExtra(AgvnSaveSpots.EXTRA)));
        if (!all.addAll(spots)) return;
        s.putExtra(AgvnSaveSpots.EXTRA, String.join("|", all));
        s.saveData();
    }

    /** The places the player told that have files, each as {@link #row} shows it. */
    static List<String> toldRows(Shortcut s) {
        List<String> rows = new ArrayList<>();
        for (AgvnSaveLocations.Location place : place(s, s.getExtra(AgvnSaveSpots.EXTRA)))
            if (!files(place).isEmpty()) rows.add(row(place));
        return rows;
    }

    /** True when the player has said where the saves are. */
    static boolean told(Shortcut s) {
        return !s.getExtra(AgvnSaveSpots.EXTRA).isEmpty();
    }

    /** "Bỏ chỗ save đã chỉ": only what the app knows itself counts again. No file is touched. */
    public static void forget(Shortcut s) {
        s.putExtra(AgvnSaveSpots.EXTRA, null);
        s.saveData();
    }

    private static File note(Context ctx, Shortcut s) {
        return new File(ctx.getFilesDir(), "agvn/saves/" + s.getExtra("uuid").replaceAll("[^0-9A-Za-z-]", "_") + ".found");
    }
}
