/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns /sdcard/AGVN/<GAME>/agvn-profile.json into a library shortcut. The profile is copied to
 * /sdcard/AGVN-Player/profiles/<GAME>/ and the shortcut stores its path in the "agvnProfilePath" extra.
 */
public final class AgvnGameImporter {
    public static final String EXTRA_PROFILE_PATH = "agvnProfilePath";
    public static final String EXTRA_GAME_DIR = "agvnGameDir";
    public static final String EXTRA_TEXTURE_POOL = "agvnTexturePool";
    public static final String EXTRA_ENGINE = "agvnEngine";
    public static final String EXTRA_TIER = "agvnTier";
    /** The version of device-tiers.json's rules the game was added by; none: before they had versions. */
    static final String EXTRA_TIER_RULES = "agvnTierRules";

    /** A validated profile ready to import. */
    public static final class Candidate {
        public final File gameDir;
        public final AgvnProfile profile;
        public final String exe;
        public final GameExeResolver.Engine engine;
        /** The exe of one game of a folder that holds several, or of an exe picked by hand; null for the folder's game. */
        public final String variant;
        /** The size its screen must hold ("1280x720") when its files tell ({@link AgvnGameFrame#size}), else null. */
        public final String gameSize;
        /** What was wrong in the folder's own profile and is not used ("env.A B"), empty when all of it was right. */
        final Collection<String> wrong;
        /** It goes into the card of its profile's name, whatever that one starts now ({@link AgvnLibraryIndex.Existing#over}). */
        boolean over;
        /** The library's card of the old version, once the player said this is a new one of it ({@link AgvnNewVersion}). */
        Shortcut newOf;
        /** The player chose "Chạy bằng Windows" as the game was added ({@link AgvnImportFilms}). */
        boolean onWindows;
        /** A new Ren'Py 6 or 7 game that goes to "Chạy nhẹ" by itself ({@link AgvnRenpy7Default}). */
        boolean onRenpy7;
        /** As its preview found it: it goes to Windows, and the player is asked which way because of its movies ({@link AgvnImportFilms}). */
        boolean toWindows, askFilms;

        Candidate(File gameDir, AgvnProfile profile, String exe, GameExeResolver.Engine engine, String variant,
                  Collection<String> wrong) {
            this.gameDir = gameDir;
            this.profile = profile;
            this.exe = exe;
            this.engine = engine;
            this.variant = variant;
            this.wrong = wrong;
            this.gameSize = AgvnGameFrame.size(engine, gameDir);
        }
    }

    private AgvnGameImporter() {}

    public static File getGamesRoot() {
        return new File(Environment.getExternalStorageDirectory(), "AGVN");
    }

    /** {@link #getGamesRoot} and the folder of that name on each memory card, there or not. */
    static List<File> gamesRoots() {
        List<File> roots = new ArrayList<>();
        for (File volume : storageVolumes()) roots.add(new File(volume, "AGVN"));
        return roots;
    }

    public static File getProfilesRoot() {
        return new File(SettingsFragment.DEFAULT_WINLATOR_PATH, "profiles");
    }

    /**
     * Game folders found anywhere a player is likely to copy them: folders picked with "Chọn thư mục khác" (4 levels,
     * the folder itself included), internal storage/AGVN, Download and Games (4 levels), the storage root (3 levels:
     * /sdcard/RPG/Việt hoá/Game), and the same places on SD cards / USB drives. A folder holding just one folder (a
     * download unpacked into its own folder) costs no level. Each folder is listed once.
     */
    public static List<File> listGameDirs(List<File> extraRoots) {
        return findGameDirs(extraRoots).games;
    }

    /** {@link #listGameDirs}, with the folders that hold an exe no rule recognises ({@link AgvnGameScanner.Found}). */
    public static AgvnGameScanner.Found findGameDirs(List<File> extraRoots) {
        List<AgvnGameScanner.Root> roots = new ArrayList<>();
        for (File extra : extraRoots) roots.add(new AgvnGameScanner.Root(extra, AgvnGameRoots.DEPTH, true));
        for (File volume : storageVolumes()) {
            roots.add(new AgvnGameScanner.Root(new File(volume, "AGVN"), 4));
            roots.add(new AgvnGameScanner.Root(new File(volume, "Download"), 4));
            roots.add(new AgvnGameScanner.Root(new File(volume, "Games"), 4));
            roots.add(new AgvnGameScanner.Root(volume, 3));
        }
        return AgvnGameScanner.find(roots);
    }

    /** Internal storage first, then removable volumes mounted under /storage. */
    public static List<File> storageVolumes() {
        return AgvnStorageVolumes.all();
    }

    /** True when the app cannot list shared storage (missing "all files" / storage permission). */
    public static boolean storageBlocked() {
        File root = Environment.getExternalStorageDirectory();
        if (android.os.Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
            return root.listFiles() == null;
        }
        return !root.canRead() || root.listFiles() == null;
    }

    public static Candidate load(File gameDir) throws AgvnProfileException {
        return load(gameDir, AgvnProfileCatalog.EMPTY);
    }

    public static Candidate load(File gameDir, AgvnProfileCatalog catalog) throws AgvnProfileException {
        return load(gameDir, catalog, null);
    }

    public static Candidate load(File gameDir, AgvnProfileCatalog catalog, String variant) throws AgvnProfileException {
        return load(gameDir, catalog, variant, null);
    }

    /**
     * The folder's own agvn-profile.json, else a matching bundled profile, else auto settings. {@code variant}: the exe
     * to start instead (one game of several, or picked by hand); its name gets the exe's ("Collection - game2").
     * {@code chosen}: what the player has the folder's own game start with; null, or one that is gone: the app's choice.
     */
    static Candidate load(File gameDir, AgvnProfileCatalog catalog, String variant, String chosen) throws AgvnProfileException {
        Map<String, String> wrong = new LinkedHashMap<>();
        AgvnProfile profile = profileFor(gameDir, catalog, wrong);
        if (profile == null) profile = AgvnProfile.defaultFor(AgvnGameTitle.folderName(gameDir));
        if (!wrong.isEmpty()) Log.w("AGVN", gameDir + ": left out of its profile: " + wrong);
        if (variant != null) {
            profile.exe = variant;
            profile.picked = true;
            String name = AgvnGameTitle.ofExe(gameDir, profile.name, variant);
            profile.name = name.length() > 80 ? name.substring(0, 80).trim() : name; // the longest the rules take: it was refused
        } else if (chosen != null && new File(gameDir, chosen).isFile()) {
            profile.exe = profile.chosen = chosen;
        }
        String asked = variant != null ? variant : profile.chosen;
        try {
            String exe = AgvnProfileValidator.validate(profile, gameDir);
            GameExeResolver.Engine engine = AgvnFileGame.engine(exe, AgvnNovelEngine.of(gameDir));
            if (AgvnFileGame.is(exe) && AgvnFileGame.light(gameDir, new File(gameDir, exe)) == null)
                throw new AgvnProfileException("\"Chạy nhẹ\" không mở được: " + exe, R.string.agvn_nc_add_file_unread, exe);
            profile.beside = asked != null && AgvnExeChoice.beside(gameDir, engine, asked);
            return new Candidate(gameDir, profile, exe, engine, variant, wrong.keySet());
        } catch (AgvnProfileException e) {
            // no exe to start: the one the profile names, not copied yet, was left out of it as wrong
            if (wrong.isEmpty()) throw e;
            throw new AgvnProfileException(e.getMessage() + "\n\n" + String.join("\n", wrong.values()), e.words, e.name);
        }
    }

    /**
     * The folder's own agvn-profile.json without its wrong entries, told in {@code wrong} ({@link AgvnProfileMend}),
     * else a matching bundled profile; null for neither.
     */
    static AgvnProfile profileFor(File gameDir, AgvnProfileCatalog catalog, Map<String, String> wrong) {
        File file = new File(gameDir, AgvnProfile.FILE_NAME);
        // an empty file says nothing (a download or an unpacking cut short left one, a player's report of 13/12/2026:
        // "Không đọc được file agvn-profile.json", and the game could not be added): the game is added as one without
        String json = file.isFile() ? FileUtils.readString(file) : null;
        AgvnProfile own = json != null && !json.trim().isEmpty() ? AgvnProfileMend.read(json, gameDir, wrong) : null;
        return own != null ? own : catalog.find(gameDir);
    }

    /** Creates (or replaces) the shortcut in {@code container}; returns the .desktop file. */
    public static File importGame(Context ctx, Container container, Candidate c, DeviceTier tier) throws IOException {
        File desktopDir = container.getDesktopDir();
        desktopDir.mkdirs();
        File exeFile = new File(c.gameDir, c.exe);
        String name = c.over ? c.profile.name : freeName(container, desktopDir, c.profile.name.trim(), c.gameDir, exeFile);
        c.profile.name = name;
        // by the entry's name, one per entry: by the folder's name, two games unpacked into folders both called
        // "Windows" shared one copy, and one ran with the other's env and args (AgvnProfileEnv)
        File desktopFile = new File(desktopDir, name + ".desktop");
        // what the player set, before the entry and its profile copy are written anew: kept below (AgvnReimport)
        Map<String, String> old = AgvnReimport.extras(desktopFile);
        AgvnProfile was = AgvnReimport.profile(old.get(EXTRA_PROFILE_PATH));
        Map<String, String> gave = was != null ? AgvnReimport.given(old, was, DeviceTierManager.getRules(ctx)) : Collections.emptyMap();
        Map<String, String> former = old;
        if (old.isEmpty()) old = AgvnSavedConfig.load(AgvnSavedConfig.root(), c.gameDir, c.exe); // "Lưu hồ sơ game"
        AgvnGameIds.added(ctx, c.gameDir, c.engine); // a second folder of one name: its saves apart from the first's
        File profileDir = new File(getProfilesRoot(), name);
        profileDir.mkdirs();
        File profileCopy = new File(profileDir, AgvnProfile.FILE_NAME);
        if (!put(profileCopy, c.profile.toJson())) throw new IOException("cannot write profile to " + profileCopy);

        Map<String, String> kept = keptExtras(container, desktopFile, c.profile.chosen);
        if (c.onWindows) kept.put(AgvnHtmlGame.EXTRA_RUNNER, AgvnHtmlGame.RUNNER_WINE);
        if (c.onRenpy7 && !desktopFile.isFile()) kept.put(AgvnHtmlGame.EXTRA_RUNNER, AgvnHtmlGame.RUNNER_RENPY);
        if (AgvnEasyRpgGame.addedNow(desktopFile, c.gameDir)) kept.put(AgvnEasyRpgGame.EXTRA_OWN_BATTLES, "1");
        String before = desktopFile.isFile() ? AgvnLibraryFile.read(desktopFile) : null;
        String entry = "[Desktop Entry]\nName=" + name + "\nExec=env WINEPREFIX=\"" + wineHome(ctx, container) + "/.wine\" wine \""
                + exeFile.getAbsolutePath() + "\"\nType=Application\nIcon=" + name + "\n";
        if (!AgvnLibraryFile.write(desktopFile, entry)) throw new IOException("cannot write " + desktopFile);

        AgvnControls.ensureProfiles(ctx);
        Shortcut shortcut = new Shortcut(container, desktopFile);
        LaunchPresetResolver.Effective eff = LaunchPresetResolver.resolve(c.profile, tier, DeviceTierManager.getRules(ctx).preset(tier));
        for (Map.Entry<String, String> e : kept.entrySet()) shortcut.putExtra(e.getKey(), e.getValue());
        applyProfile(shortcut, c, profileCopy, eff, former);
        AgvnProfileControls.apply(ctx, shortcut, c.gameDir, c.profile); // the game's own .icp, when it names one
        shortcut.putExtra(EXTRA_TIER, tier.name());
        AgvnReimport.keep(shortcut, old, gave); // the player's settings, over the profile's and the tier's
        if (old.isEmpty()) shortcut.putExtra(AgvnKeyCard.EXTRA, AgvnKeyCard.NEW); // its first play says what to press
        if (old.isEmpty()) shortcut.putExtra(AgvnHtmlChoices.EXTRA, AgvnHtmlChoices.NEW); // what its page gets, if it is a web game
        if (old.isEmpty()) shortcut.putExtra(EXTRA_TIER_RULES, String.valueOf(DeviceTierManager.getRules(ctx).newest()));
        shortcut.saveData();
        if (AgvnReimport.extras(desktopFile).isEmpty()) { // room for the program's name, none for the settings after it
            if (before != null) AgvnLibraryFile.write(desktopFile, before);
            else desktopFile.delete();
            throw new IOException("cannot write the settings of " + desktopFile);
        }
        AgvnLibrarySort.added(shortcut, old); // its id, and the day it came to the library
        PreLaunchCheck.applyUeConfig(ctx, shortcut);
        AgvnGameIcons.write(container, c.gameDir, c.engine, exeFile, name);
        AgvnNoMedia.mark(ctx, c.gameDir); // its pictures stay out of the phone's Gallery
        AgvnGameMark.note(ctx, shortcut); // to know it by, once its folder is moved
        return desktopFile;
    }

    /** Writes {@code file} beside its place first: with no room left, the one a game in the library has was emptied. */
    static boolean put(File file, String text) {
        File part = new File(file.getPath() + AgvnSaveCopy.PART);
        try {
            if (FileUtils.writeString(part, text)) {
                AgvnSaveCopy.replace(part, file);
                return true;
            }
        } catch (IOException e) {
            Log.w("AGVN", "not written: " + file, e);
        }
        part.delete();
        return false;
    }

    /**
     * {@code name}, or "name (2)", "name (3)"... while the library entry of that name is another folder's game. Entries
     * are files named after the game, so a second game of the same name (two downloads that unpack to "Windows" or
     * "Game", two profiles with one name) replaced the first: it left the library, and the new one took its home-screen
     * shortcut, favourite mark and cover. The same folder added again still replaces its own entry.
     */
    static String freeName(Container container, File desktopDir, String name, File gameDir, File exe) {
        String candidate = name;
        for (int n = 2; n < 100; n++) {
            File file = new File(desktopDir, candidate + ".desktop");
            if (!file.isFile() || sameGame(new Shortcut(container, file), gameDir, exe)) return candidate;
            candidate = name + " (" + n + ")";
        }
        return candidate;
    }

    private static boolean sameGame(Shortcut entry, File gameDir, File exe) {
        boolean program = AgvnStartCard.of(true, null, entry.path) == AgvnStartCard.State.READY;
        return sameGame(entry.getExtra(EXTRA_GAME_DIR), program ? AgvnGameVersions.exeOf(entry) : null, gameDir, exe);
    }

    /**
     * True for the entry of {@code gameDir} itself, and for one that starts the very {@code exe} added now: an Unreal game
     * once added by its exe's folder ("Win64") is found by the folder above, and stood there twice. One without its
     * folder (made by the file manager before it added games as "Thêm game" does, or by an installer) is this game's when
     * its exe is in the folder: any such entry was taken for it, and another game of the same name was written over it.
     * A .bat or .msi picked by hand has an entry of its own beside that of the folder's game. {@code entryExe} null: a card
     * that lost its program has only its folder. One folder has several paths (/sdcard, /storage/emulated/0): told apart by
     * them, "Cập nhật", which {@link AgvnLibraryIndex} offers for either, made a "name (2)".
     */
    static boolean sameGame(String entryDir, File entryExe, File gameDir, File exe) {
        boolean noDir = entryDir == null || entryDir.isEmpty();
        if (entryExe == null) return !noDir && samePlace(new File(entryDir), gameDir);
        if (samePlace(entryExe, exe)) return true;
        if (!GameExeResolver.isExe(entryExe.getName()) || !GameExeResolver.isExe(exe.getName())) return false;
        return noDir ? AgvnProfileValidator.isInside(entryExe, gameDir) : samePlace(new File(entryDir), gameDir);
    }

    private static boolean samePlace(File a, File b) {
        return AgvnGameScanner.canonical(a).equals(AgvnGameScanner.canonical(b));
    }

    /**
     * Extras a re-import must not lose: the launcher-shortcut id, favourite flag, last run, a picked cover, the
     * player's no to the RTP offer (an offer turned down twice is not made again), that the game was not played yet, the
     * battles an RPG Maker 2003 game was added with, that its saves are still to go where it runs now, and the run-time DLLs and fonts "Tự sửa lỗi" gave it (without its
     * name there {@link AgvnRuntimeFiles} takes the DLL away at the next start).
     */
    static final String[] KEPT_EXTRAS = {"uuid", "favorite", "lastRunAt", "customCoverArtPath",
            AgvnHtmlGame.EXTRA_RUNNER, AgvnEasyRpgRtp.EXTRA_DECLINED, AgvnKeyCard.EXTRA,
            AgvnEasyRpgGame.EXTRA_OWN_BATTLES, AgvnHtmlChoices.EXTRA, AgvnRuntimeFiles.EXTRA, AgvnFontConfig.EXTRA, AgvnPageSaveMove.EXTRA};

    /** {@code chosen}: the exe the entry starts now by the player's choice, or null ({@link AgvnExeChoice#EXTRA_CHOSEN}). */
    private static Map<String, String> keptExtras(Container container, File desktopFile, String chosen) {
        Map<String, String> kept = new java.util.HashMap<>();
        if (!desktopFile.isFile()) return kept;
        Shortcut old = new Shortcut(container, desktopFile);
        for (String key : KEPT_EXTRAS) {
            String value = old.getExtra(key);
            if (!value.isEmpty()) kept.put(key, value);
        }
        // how it ran was for the exe it had: back on the app's own choice, a game goes back to "Chạy nhẹ" too
        if (!AgvnExeChoice.same(old.getExtra(AgvnExeChoice.EXTRA_CHOSEN), chosen)) kept.remove(AgvnHtmlGame.EXTRA_RUNNER);
        return kept;
    }

    /** {@code former}: the extras of the card written over, empty for a new game. */
    static void applyProfile(Shortcut shortcut, Candidate c, File profileCopy, LaunchPresetResolver.Effective eff, Map<String, String> former) {
        boolean known = !former.isEmpty();
        AgvnProfile p = c.profile;
        String args = AgvnProfileArgs.given(p);
        shortcut.putExtra("execArgs", args);
        shortcut.putExtra(AgvnProfileArgs.EXTRA, AgvnProfileArgs.record(args)); // a later edit replaces these
        File exeDir = new File(c.gameDir, c.exe).getParentFile();
        String dlls = GameDllOverrides.build(GameDllOverrides.detect(exeDir), p.dllOverrides);
        // the app's own for a game of .NET 5 or newer, so not in the profile's record below
        shortcut.putExtra("envVars", AgvnDotNetCore.env(buildEnvVars(p.env, dlls), new File(c.gameDir, c.exe)));
        String given = AgvnProfileEnv.given(p); // what a later edit of the profile replaces (AgvnProfileEnv)
        shortcut.putExtra(AgvnProfileEnv.EXTRA, given.isEmpty() ? null : given);
        AgvnQuality.setStartFps(shortcut, AgvnFrameLock.fps(c.engine.name(), eff.fps));
        AgvnLayouts.applyImport(shortcut, AgvnLayouts.kindFor(p, AgvnReimport.keysOf(known ? former.getOrDefault(EXTRA_ENGINE, "") : null, c.engine)));
        AgvnProfileSettings.apply(shortcut, p); // the profile's "settings", over the app's own choices
        String screen = AgvnGameFrame.screen(c.engine.name(), eff.resolution, c.gameSize); // its whole window shows
        if (screen != null) shortcut.putExtra("screenSize", screen);
        shortcut.putExtra(AgvnKirikiri.EXTRA_GAME_SIZE, c.gameSize);
        shortcut.putExtra("simTouchScreen", p.isSimulatedTouchscreen() ? "1" : "0");
        shortcut.putExtra(EXTRA_PROFILE_PATH, profileCopy.getAbsolutePath());
        shortcut.putExtra(EXTRA_GAME_DIR, c.gameDir.getAbsolutePath());
        shortcut.putExtra(AgvnExeChoice.EXTRA_BESIDE, p.beside && c.variant != null ? "1" : null);
        shortcut.putExtra(AgvnExeChoice.EXTRA_CHOSEN, p.chosen);
        boolean unreal = c.engine == GameExeResolver.Engine.UNREAL;
        shortcut.putExtra(EXTRA_TEXTURE_POOL, String.valueOf(unreal ? eff.texturePool : 0));
        shortcut.putExtra(EXTRA_ENGINE, c.engine.name());
        String language = AgvnExeLanguage.of(new File(c.gameDir, c.exe));
        shortcut.putExtra(AgvnExeLanguage.EXTRA, language.isEmpty() ? null : language);
        shortcut.putExtra("lc_all", AgvnReimport.locale(known ? former.getOrDefault("lc_all", "") : null, p, c.engine, c.gameDir.getName(), c.exe, language));
        shortcut.putExtra(AgvnProfileLocale.EXTRA, AgvnProfileLocale.record(p.locale)); // followed when edited later
        String now = shortcut.getExtra(AgvnHtmlGame.EXTRA_RUNNER);
        File exe = new File(c.gameDir, c.exe);
        AgvnRunMode.Light light = AgvnRunMode.atImport(p, c.engine, c.gameDir, exe, now);
        shortcut.putExtra(AgvnHtmlGame.EXTRA_RUNNER, light != null ? light.runner
                : AgvnRunMode.keepsWindows(p, exe, now) ? AgvnHtmlGame.RUNNER_WINE : null);
        shortcut.putExtra(AgvnHtmlGame.EXTRA_INDEX, light != null ? light.index
                : shortcut.getExtra(AgvnPageSaveMove.EXTRA).isEmpty() ? null : former.get(AgvnHtmlGame.EXTRA_INDEX)); // where they still are
    }

    /**
     * "KEY=VALUE KEY2=VALUE2"; mod DLLs go to WINEDLLOVERRIDES. A profile's DXVK_FRAME_RATE is dropped: the FPS cap is
     * where the in-game "Giới hạn FPS" starts (AgvnQuality.setStartFps), which the player can change in game.
     */
    static String buildEnvVars(Map<String, String> env, String dllOverrides) {
        StringBuilder sb = new StringBuilder();
        String overrides = dllOverrides != null ? dllOverrides : "";
        String fromEnv = env.get("WINEDLLOVERRIDES");
        if (fromEnv != null && !fromEnv.isEmpty()) overrides = overrides.isEmpty() ? fromEnv : fromEnv + ";" + overrides;
        if (!overrides.isEmpty()) sb.append("WINEDLLOVERRIDES=").append(overrides);
        for (Map.Entry<String, String> e : env.entrySet()) {
            if (e.getKey().equals("DXVK_FRAME_RATE") || e.getKey().equals("WINEDLLOVERRIDES")) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    private static String wineHome(Context ctx, Container container) {
        String imagefs = canonical(new File(ctx.getFilesDir(), "imagefs"));
        String root = canonical(container.getRootDir());
        return root.startsWith(imagefs) ? root.substring(imagefs.length()) : "/home/" + ImageFs.USER;
    }

    private static String canonical(File f) {
        try {
            return f.getCanonicalPath();
        } catch (IOException e) {
            return f.getAbsolutePath();
        }
    }
}
