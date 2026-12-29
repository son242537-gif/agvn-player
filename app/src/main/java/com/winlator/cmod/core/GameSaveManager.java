package com.winlator.cmod.core;

import android.os.Environment;
import android.util.Log;

import com.winlator.cmod.agvn.AgvnSaveFolder;
import com.winlator.cmod.agvn.AgvnSaveOwners;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.xenvironment.ImageFs;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Per-game save discovery.
 *
 * Backups live beside the public artwork directories:
 *   /storage/emulated/0/AGVN-Player/Saves/<Game Name>/
 *
 * Save locations are discovered under the Wine user's common save roots, then persisted in
 * save.json so discovery only has to succeed once.
 * AGVN: what is copied is in agvn/AgvnSaveSet, by itself after a game was played (AgvnSaveKeeper) or when the player asks;
 * a copy is put back by AgvnSaveRestore, which asks first and keeps the saves it replaces.
 */
public final class GameSaveManager {
    private static final String TAG = "GameSaveManager";
    public static final String EXTRA_AUTO_BACKUP = "autoSaveBackup";
    public static final String PREF_ALL_SHORTCUTS = "game_saves_all_shortcuts";
    private static final String MAP_FILE = "save.json";

    private static final String[] SAVE_ROOTS = {
            "Documents/My Games",
            "Saved Games",
            "AppData/Roaming",
            "Documents",
            "AppData/Local",
            "AppData/LocalLow"
    };

    public static final String[] IDENTITY_ROOTS = { // AGVN: public for AgvnSaveSet
            "AppData/Roaming/FLT",
            "AppData/Roaming/GSE Saves/settings"
    };

    private GameSaveManager() {}

    private static final class Candidate {
        final String relPath;
        final int score;

        Candidate(String relPath, int score) {
            this.relPath = relPath;
            this.score = score;
        }
    }

    /** AGVN: by the game's id: two games of one name had one folder. Reads files. */
    public static File getGameDir(Shortcut shortcut) {
        return AgvnSaveFolder.of(shortcut).dir();
    }

    public static List<String> getSaveRoots(Shortcut shortcut) {
        // AGVN: folders remembered from before that are another game's, or were taken for "Game.exe", are left out
        List<String> remembered = AgvnSaveOwners.of(shortcut).keep(loadMap(shortcut));
        if (!remembered.isEmpty()) return remembered;
        return rediscoverSaveRoots(shortcut);
    }

    public static List<String> rediscoverSaveRoots(Shortcut shortcut) {
        List<String> roots = discover(shortcut);
        if (!roots.isEmpty() && !roots.equals(loadMap(shortcut))) saveMap(shortcut, roots);
        return roots;
    }

    private static File profileDir(Shortcut shortcut) {
        return new File(shortcut.container.getRootDir(), ".wine/drive_c/users/" + ImageFs.USER);
    }

    private static List<String> loadMap(Shortcut shortcut) {
        File mapFile = new File(getGameDir(shortcut), MAP_FILE);
        if (!mapFile.isFile()) return Collections.emptyList();
        try {
            JSONObject json = new JSONObject(FileUtils.readString(mapFile));
            JSONArray arr = json.optJSONArray("roots");
            if (arr == null) return Collections.emptyList();
            File profile = profileDir(shortcut);
            List<String> valid = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                String rel = arr.optString(i, "");
                if (!rel.isEmpty() && new File(profile, rel).exists()) valid.add(rel);
            }
            return valid;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private static void saveMap(Shortcut shortcut, List<String> roots) {
        try {
            File dir = getGameDir(shortcut);
            dir.mkdirs();
            JSONObject json = new JSONObject();
            json.put("game", shortcut.name);
            json.put("roots", new JSONArray(roots));
            json.put("updatedAt", System.currentTimeMillis());
            FileUtils.writeString(new File(dir, MAP_FILE), json.toString(2));
        } catch (Exception e) {
            Log.w(TAG, "Could not persist save map", e);
        }
    }

    private static List<String> discover(Shortcut shortcut) {
        return discover(profileDir(shortcut), AgvnSaveOwners.of(shortcut));
    }

    /** AGVN: {@code game} says which are the game's, by its engine or by whole names, and by likeness when none surely is. */
    public static List<String> discover(File profile, AgvnSaveOwners game) {
        if (!profile.isDirectory()) return Collections.emptyList();

        Map<String, Candidate> hits = new LinkedHashMap<>();
        for (String root : SAVE_ROOTS) {
            File rootDir = new File(profile, root);
            File[] first = rootDir.listFiles();
            if (first == null) continue;
            for (File d1 : first) {
                if (!d1.isDirectory()) continue;
                scoreCandidate(profile, d1, game, hits);
                File[] second = d1.listFiles();
                if (second != null) {
                    for (File d2 : second) {
                        if (d2.isDirectory()) scoreCandidate(profile, d2, game, hits);
                    }
                }
            }
        }

        List<Candidate> ranked = new ArrayList<>(hits.values());
        ranked.sort((a, b) -> Integer.compare(b.score, a.score));
        List<String> kept = new ArrayList<>();
        for (Candidate candidate : ranked) {
            boolean nested = false;
            for (String parent : kept) {
                if (candidate.relPath.equals(parent) || candidate.relPath.startsWith(parent + "/")) {
                    nested = true;
                    break;
                }
            }
            if (!nested) kept.add(candidate.relPath);
        }
        List<String> sure = game.withEngine(profile, game.keep(kept));
        return sure.isEmpty() ? kept : sure;
    }

    private static void scoreCandidate(File profile, File dir, AgvnSaveOwners game,
                                       Map<String, Candidate> out) {
        String rel = relative(profile, dir);
        int best = game.claim(rel);
        if (best == 0) return;

        Candidate old = out.get(rel);
        if (old == null || best > old.score) out.put(rel, new Candidate(rel, best));
    }

    private static String relative(File profile, File f) {
        String base = profile.getAbsolutePath();
        String path = f.getAbsolutePath();
        if (path.equals(base)) return "";
        String rel = path.substring(Math.min(path.length(), base.length()));
        while (rel.startsWith(File.separator)) rel = rel.substring(1);
        return rel.replace(File.separatorChar, '/');
    }

    public static boolean isIdentityPath(String rel) {
        String p = rel.replace('\\', '/');
        for (String root : IDENTITY_ROOTS) {
            if (p.equalsIgnoreCase(root) || p.toLowerCase(Locale.ROOT)
                    .startsWith(root.toLowerCase(Locale.ROOT) + "/")) return true;
        }
        return false;
    }

    public static String remapArchiveEntry(String raw) {
        if (raw == null) return null;
        String p = raw.replace('\\', '/');
        while (p.startsWith("/")) p = p.substring(1);
        if (p.isEmpty()) return null;

        String lower = p.toLowerCase(Locale.ROOT);
        if (lower.startsWith("drive_c/users/")) {
            String[] parts = p.split("/", 4);
            if (parts.length < 4) return null;
            p = parts[3];
        }
        if (p.equals("..") || p.startsWith("../") || p.contains("/../")) return null;
        return p;
    }
}
