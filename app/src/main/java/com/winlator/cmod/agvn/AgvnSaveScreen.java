/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.text.format.Formatter;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.GameSaveManager;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * What the screen "Save của game" shows: the saves the game has, whether a copy has them too, and the copies by date. There
 * were two such screens, and neither showed more than the newest copy.
 */
public final class AgvnSaveScreen {
    /** One of the copies: when it was made, and by whom or before what. */
    public static final class Copy {
        public final File zip;
        public final String date, about;

        Copy(File zip, String about) {
            this.zip = zip;
            this.date = AgvnSaveRestore.date(zip.lastModified());
            this.about = about;
        }
    }

    /** The saves as they are now; where the game keeps them, a line for each folder; and the folder of the copies. */
    public final String now, places, folder;
    /** The switch; and why nothing is copied by itself though it is on, or "". */
    public final boolean auto;
    public final String note;
    /** False for a game whose saves the app cannot reach: there is nothing to copy or to put back. */
    public final boolean reachable;
    /** What the game wrote while it was played and may be its saves, for the player to say ({@link AgvnSaveFind}); or "". */
    public final String seen;
    /** True when the player may have to say where the saves are; and when he has. */
    public final boolean unknown, told;
    public final List<Copy> copies = new ArrayList<>();

    /** Reads files: worker threads. */
    public static AgvnSaveScreen read(Context ctx, Shortcut s) {
        return new AgvnSaveScreen(ctx, s);
    }

    private AgvnSaveScreen(Context ctx, Shortcut s) {
        AgvnSaveFolder dir = AgvnSaveFolder.of(s);
        List<File> zips = dir.zips();
        for (File zip : zips) {
            String about = ctx.getString(label(AgvnSaveBackups.kind(zip.getName()))) + " · "
                    + Formatter.formatShortFileSize(ctx, zip.length());
            copies.add(new Copy(zip, dir.shared(zip) ? about + "\n" + ctx.getString(R.string.agvn_nc_luu_shared) : about));
        }
        folder = AgvnSaveDialogs.readable(dir.dir()) + "/";
        auto = AgvnSaveKeeper.on(ctx, s);
        reachable = !AgvnSaveDialogs.inBrowser(s);
        String now = ctx.getString(R.string.agvn_save_html_note), note = "";
        List<String> where = new ArrayList<>(), seen = new ArrayList<>();
        boolean unknown = false;
        if (reachable) try {
            GameSaveManager.rediscoverSaveRoots(s); // the game may have made another folder since
            AgvnSaveSet saves = AgvnSaveSet.ofPlaces(s);
            now = saves.isEmpty() ? AgvnSaveDialogs.none(ctx, s, saves.placed) : now(ctx, saves, zips);
            for (AgvnSaveLocations.Location place : saves.places)
                if (place.dir.isDirectory()) where.add(AgvnSaveDialogs.readable(place.dir));
            unknown = !saves.known || saves.isEmpty();
            if (!saves.known) for (AgvnSaveLocations.Location place : AgvnSaveFind.seen(ctx, s)) seen.add(AgvnSaveFind.row(place));
            int why = auto ? AgvnSaveKeeper.hindrance(saves, AgvnSaveKeeper.free()) : 0;
            if (why != 0) note = ctx.getString(why, Formatter.formatShortFileSize(ctx, saves.size()));
        } catch (IOException | RuntimeException e) {
            Log.w("AGVN", "saves not read: " + s.name, e);
            now = ctx.getString(R.string.agvn_save_error, String.valueOf(e.getMessage()));
        }
        this.now = now;
        this.note = note;
        this.seen = String.join("\n", seen);
        this.unknown = unknown;
        told = AgvnSaveFind.told(s);
        places = String.join("\n", where);
    }

    private static String now(Context ctx, AgvnSaveSet saves, List<File> zips) {
        boolean held = false;
        for (File zip : zips) held = held || saves.in(zip, false);
        return ctx.getString(R.string.agvn_nc_luu_last, AgvnSaveRestore.date(saves.last()),
                Formatter.formatShortFileSize(ctx, saves.size())) + "\n"
                + ctx.getString(held ? R.string.agvn_nc_luu_held : R.string.agvn_nc_luu_not_held);
    }

    /** What the list says of a copy of this {@code kind} ({@link AgvnSaveBackups#kind}). */
    static int label(String kind) {
        switch (kind) {
            case AgvnSaveKeeper.KIND: return R.string.agvn_nc_luu_kind_auto;
            case "truoc-khi-nhap": return R.string.agvn_nc_luu_kind_import;
            case "truoc-khi-khoi-phuc": return R.string.agvn_nc_luu_kind_restore;
            case "truoc-khi-xoa": return R.string.agvn_nc_luu_kind_reset;
            case "truoc-khi-chuyen": return R.string.agvn_nc_luu_kind_wine;
            default: return R.string.agvn_nc_luu_kind_own;
        }
    }
}
