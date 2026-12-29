/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.Environment;

import com.winlator.cmod.R;
import com.winlator.cmod.container.ContainerManager;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * One game on the "Thêm game" screen: readable title, "Engine · chỗ để" line and whether it is already in the library.
 * A folder that holds several games (a collection) gives one row per game.
 */
public final class AgvnImportEntry {
    public final File dir;
    public final String title;
    public final String sortKey;
    public final String detail;
    public final boolean hasProfile;
    /** Exe used for the thumbnail; null when none was found. */
    public final File exe;
    /** The folder's engine: Ren'Py and RPG Maker rows show the game's own picture instead of the engine's exe icon. */
    public final GameExeResolver.Engine engine;
    /** Shortcut the game already has, or null. */
    public final AgvnLibraryIndex.Existing existing;
    /** The exe this row starts when the folder holds several games or the player picked it; null for the folder's game. */
    public final String variant;
    /** Unique per row (list key): the folder, plus the exe for a variant. */
    public final String key;
    /** A folder with an exe no rule recognises, listed apart ({@link AgvnGameScanner.Found#unsure}). */
    public boolean unsure;
    /** The installer this folder holds instead of a game, or null; {@link #unsure} too. */
    public File installer;
    /** {@link #installer} may be the game itself, in one file ({@link AgvnInstaller#mayRun}). */
    boolean installerMayRun;
    /** The one game of its folder, and the app knows it: its engine, its profile, or a page "Chạy nhẹ" runs ({@link AgvnAddAll}). */
    boolean sure;
    /** What its card starts by the player's choice ({@link AgvnExeChoice#EXTRA_CHOSEN}), for "Cập nhật" to keep; else null. */
    String chosen;

    AgvnImportEntry(File dir, String title, String detail, boolean hasProfile, File exe, GameExeResolver.Engine engine,
                    AgvnLibraryIndex.Existing existing, String variant) {
        this.dir = dir;
        this.title = title;
        this.sortKey = AgvnGameTitle.searchKey(title);
        this.detail = detail;
        this.hasProfile = hasProfile;
        this.exe = exe;
        this.engine = engine;
        this.existing = existing;
        this.variant = variant;
        this.key = variant == null ? dir.getAbsolutePath() : dir.getAbsolutePath() + "|" + variant;
    }

    /** Scans storage (slow: call off the main thread); "Chưa thêm" games first, each group A→Z ignoring accents. */
    public static List<AgvnImportEntry> scan(Context ctx) {
        AgvnGameScanner.Found found = AgvnGameImporter.findGameDirs(AgvnGameRoots.load(ctx));
        AgvnLibraryIndex library = new AgvnLibraryIndex(new ContainerManager(ctx).loadShortcuts());
        AgvnProfileCatalog catalog = AgvnProfileCatalog.get(ctx);
        List<AgvnImportEntry> out = new ArrayList<>();
        for (File dir : found.games) out.addAll(build(ctx, dir, library, catalog, null));
        String unsure = ctx.getString(R.string.agvn_add_engine_unsure);
        String setup = ctx.getString(R.string.agvn_nc_installer_row);
        List<File> others = new ArrayList<>(found.unsure);
        others.addAll(found.installers.keySet());
        for (File dir : others) {
            File installer = found.installers.get(dir);
            AgvnImportEntry row = build(ctx, dir, library, catalog, null).get(0);
            AgvnImportEntry shown = new AgvnImportEntry(row.dir, row.title, (installer != null ? setup : unsure) + " · " + place(ctx, dir),
                    row.hasProfile, row.exe, row.engine, row.existing, row.variant);
            shown.unsure = true;
            shown.installer = installer;
            shown.installerMayRun = installer != null && AgvnInstaller.mayRun(installer);
            shown.chosen = row.chosen;
            out.add(shown);
        }
        sort(out);
        return out;
    }

    /** "Chưa thêm" first, each group A→Z. */
    static void sort(List<AgvnImportEntry> rows) {
        Collections.sort(rows, (a, b) -> {
            if ((a.existing == null) != (b.existing == null)) return a.existing == null ? -1 : 1;
            return a.sortKey.compareTo(b.sortKey);
        });
    }

    /**
     * The row for a file picked in "Chọn thư mục khác" (slow: off the main thread). An exe: the folder's game or one of
     * its games when it is one of them, else a game of its own named after the exe; so is a .bat or .msi, which the file
     * manager offers too. index.html, Game.ini or an RPG Maker archive: the game of that folder (MV's www/ counts as the
     * folder above it), also a phone copy without an exe; in a folder that holds none, the file itself ({@link AgvnFileGame}).
     */
    public static AgvnImportEntry forFile(Context ctx, File file) {
        AgvnLibraryIndex library = new AgvnLibraryIndex(new ContainerManager(ctx).loadShortcuts());
        boolean program = !AgvnLightGame.isGameFile(file.getName());
        File dir = program ? folderOf(file) : AgvnLightGame.folderOf(file);
        String picked = program ? AgvnProfileSettings.relative(dir, file) : AgvnFileGame.of(dir, file);
        return build(ctx, dir, library, AgvnProfileCatalog.get(ctx), picked).get(0);
    }

    /**
     * The folder of the game {@code exe} belongs to, the one "Thêm game" lists it by: the exe's own, but for an Unreal
     * game's exe in Game/Binaries/Win64 the folder above Game. By the exe's folder that was a game called "Win64", of no
     * known engine.
     */
    static File folderOf(File exe) {
        File dir = exe.getAbsoluteFile().getParentFile(), binaries = dir != null ? dir.getParentFile() : null;
        File project = binaries != null ? binaries.getParentFile() : null;
        if (project == null || !dir.getName().equalsIgnoreCase("Win64") || !binaries.getName().equalsIgnoreCase("Binaries")
                || GameExeResolver.findShipping(project) == null) return dir;
        File root = project.getParentFile();
        boolean packaged = root != null && !AgvnNoMedia.shared(root) && (new File(root, "Engine").isDirectory()
                || new File(root, project.getName() + ".exe").isFile());
        return packaged ? root : project;
    }

    /**
     * {@code picked}, an exe picked by hand in {@code dir}, as {@link #variant} has it: null when it starts the folder's
     * own game ({@code exe}; an Unreal folder always starts Shipping: its root exe is a bootstrap), else the exe. A folder
     * like Download has no game of its own: its only exe was added as a game called "Download". A .bat or .msi is what the
     * player wants started.
     */
    static String variantOf(File dir, String picked, String exe, GameExeResolver.Engine engine, boolean hasProfile, int games) {
        boolean bootstrap = engine == GameExeResolver.Engine.UNREAL && GameExeResolver.isExe(picked);
        boolean folderGame = games <= 1 && (picked.equalsIgnoreCase(exe) || bootstrap);
        return folderGame && (hasProfile || !AgvnNoMedia.shared(dir)) ? null : picked;
    }

    /** The folder's game, one row per game when it holds several, or only the row of {@code picked} (an exe name). */
    static List<AgvnImportEntry> build(Context ctx, File dir, AgvnLibraryIndex library, AgvnProfileCatalog catalog,
                                               String picked) {
        AgvnProfile p = AgvnGameImporter.profileFor(dir, catalog, new HashMap<>()); // what is wrong in it: the preview says
        boolean hasProfile = p != null;
        GameExeResolver.Engine engine = AgvnNovelEngine.of(dir);
        if (picked != null) engine = AgvnFileGame.engine(picked, engine);
        String title = hasProfile ? p.name.trim() : AgvnGameTitle.pretty(AgvnGameTitle.folderName(dir));
        String exe = hasProfile && p.exe != null && !p.exe.trim().isEmpty() ? p.exe.trim() : null;
        if (exe == null) exe = GameExeResolver.resolveExe(dir, engine);
        String detail = engineLabel(ctx, engine, dir) + " · " + place(ctx, dir);
        List<String> games = hasProfile ? Collections.<String>emptyList() : GameExeResolver.gameExes(dir, engine);
        List<AgvnImportEntry> rows = new ArrayList<>();
        // a crash handler, an installer or an uninstaller picked stands for the folder's game (Succubus Kiss, 26/10/2026:
        // UnityCrashHandler64.exe, picked by hand, closed at once at each start)
        if (picked != null && GameExeResolver.neverAGame(picked) && exe != null && games.size() <= 1) picked = exe;
        if (picked != null) {
            String variant = variantOf(dir, picked, exe, engine, hasProfile, games.size());
            AgvnImportEntry row = row(dir, title, detail, hasProfile, picked, engine, variant, library);
            if (!picked.equalsIgnoreCase(row.chosen)) row.chosen = null; // the exe picked now counts, not the one chosen before
            rows.add(row);
        } else if (games.size() > 1) {
            for (String game : games) rows.add(row(dir, title, detail, false, game, engine, game, library));
        } else {
            AgvnImportEntry row = row(dir, title, detail, hasProfile, exe, engine, null, library);
            row.sure = sure(dir, engine, hasProfile);
            rows.add(row);
        }
        return rows;
    }

    /** False for a game of an engine the app does not know, listed for the DLLs beside its exe: a tool has them too. */
    static boolean sure(File dir, GameExeResolver.Engine engine, boolean hasProfile) {
        return hasProfile || engine != GameExeResolver.Engine.UNKNOWN || AgvnLightGame.canRun(dir, engine);
    }

    private static AgvnImportEntry row(File dir, String title, String detail, boolean hasProfile, String exe,
                                       GameExeResolver.Engine engine, String variant, AgvnLibraryIndex library) {
        AgvnLibraryIndex.Existing existing = library.find(dir, variant);
        // the folder's own card starts this exe by the player's choice: it is no game of its own
        if (existing != null && existing.chosen != null) variant = null;
        String shown = variant != null ? AgvnGameTitle.ofExe(dir, title, variant) : title;
        AgvnImportEntry row = new AgvnImportEntry(dir, shown, detail, hasProfile, exe != null ? new File(dir, exe) : null, engine,
                existing, variant);
        if (existing != null) row.chosen = existing.chosen;
        return row;
    }

    /**
     * The engine's name; "HTML" for a web game "Chạy nhẹ" runs, NW.js or not, which is no Windows game; for a Ren'Py
     * 6/7 game, that it runs on Windows.
     */
    static String engineLabel(Context ctx, GameExeResolver.Engine engine, File dir) {
        if (engine == GameExeResolver.Engine.UNKNOWN && AgvnNwjsGame.index(dir) != null) return "HTML";
        // a Ren'Py 6/7 game (Python 2) runs in Wine: said before it is added (AgvnRenpyPy2)
        if (!AgvnRenpy7Default.ON && engine == GameExeResolver.Engine.RENPY && AgvnRenpyPy2.canTry(dir))
            return ctx.getString(R.string.agvn_add_engine_renpy7);
        return engineLabel(ctx, engine);
    }

    static String engineLabel(Context ctx, GameExeResolver.Engine engine) {
        switch (engine) {
            case UNREAL: return "Unreal";
            case UNITY: return "Unity";
            case GODOT: return "Godot";
            case GAMEMAKER: return "GameMaker";
            case RENPY: return "Ren'Py";
            case KIRIKIRI: return "KiriKiri";
            case TYRANO: return "Tyrano";
            case SIGLUS: return "Siglus";
            case NSCRIPTER: return "NScripter";
            case RPGMAKER: return "RPG Maker";
            case RPGMAKER_MV: return "RPG Maker MV";
            case WOLFRPG: return "Wolf RPG";
            case SRPG_STUDIO: return "SRPG Studio";
            case MAGINE: return "Magine";
            case BGI: return "BGI";
            case CATSYSTEM2: return "CatSystem2";
            case YURIS: return "YU-RIS";
            case MAJIRO: return "Majiro";
            case ARTEMIS: return "Artemis";
            case REALLIVE: return "RealLive";
            case ALICESOFT: return "AliceSoft";
            case LIVEMAKER: return "LiveMaker";
            default: return ctx.getString(R.string.agvn_add_engine_unknown);
        }
    }

    /** "AGVN", "Download", "Bộ nhớ trong" or "Thẻ nhớ/Download": the top folder the game sits in. */
    static String place(Context ctx, File dir) {
        String path = dir.getAbsolutePath();
        File internal = Environment.getExternalStorageDirectory();
        for (File volume : AgvnGameImporter.storageVolumes()) {
            String root = volume.getAbsolutePath() + File.separator;
            if (!path.startsWith(root)) continue;
            String rest = path.substring(root.length());
            int slash = rest.indexOf(File.separatorChar);
            String top = slash > 0 ? rest.substring(0, slash) : null;
            if (volume.equals(internal)) return top != null ? top : ctx.getString(R.string.agvn_internal_storage);
            String card = ctx.getString(R.string.agvn_add_sd_card);
            return top != null ? card + "/" + top : card;
        }
        File parent = dir.getParentFile();
        return parent != null ? parent.getName() : path;
    }
}
