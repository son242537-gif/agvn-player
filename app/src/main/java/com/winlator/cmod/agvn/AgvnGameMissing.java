/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Files a game cannot start without that are missing, empty or zero bytes, looked for as it is added: a download or an
 * unpacking cut short was told only when the game was opened, for a few engines, and else by a black screen. What a start
 * checks already ({@link AgvnGameFilesCheck}, {@link AgvnHtmlBroken}), and the main files of each engine: only those the
 * engine itself asks for by name, so that a whole game is not called broken. A hint, never a block. Pure Java except
 * {@link #tell}.
 */
final class AgvnGameMissing {
    private static final int LISTED = 5;
    /** Unity's own files. Not the pictures and sounds in .resS and .resource, which may well begin with zeros. */
    private static final Pattern UNITY = Pattern.compile("globalgamemanagers(\\.assets)?|data\\.unity3d|maindata|level\\d+"
            + "|(resources|sharedassets\\d+)\\.assets");

    private final File dir;
    private final Set<String> found = new LinkedHashSet<>();

    private AgvnGameMissing(File dir) {
        this.dir = dir;
    }

    /**
     * By path in the game's folder; empty when nothing is known to be wrong. {@code now}: the runner its card has, or
     * null for a new game. Slow: off the main thread.
     */
    static List<String> find(AgvnGameImporter.Candidate c, String now) {
        AgvnGameMissing m = new AgvnGameMissing(c.gameDir);
        File exe = new File(c.gameDir, c.exe);
        if (!c.profile.beside) m.engine(c.engine, exe); // a program picked beside the game may need none of it
        if (AgvnRunMode.atImport(c.profile, c.engine, c.gameDir, exe, now) == null) { // Windows, as AgvnGameFilesCheck
            if (c.engine == GameExeResolver.Engine.RENPY && !AgvnRenpyGame.hasWindowsPython(c.gameDir)) m.found.add("lib");
            for (AgvnPeCheck.Broken b : AgvnPeCheck.scan(exe, exe.getParentFile(), c.gameDir))
                m.found.add(AgvnGameFilesCheck.shown(b.file, c.gameDir));
        }
        return new ArrayList<>(m.found);
    }

    private void engine(GameExeResolver.Engine engine, File exe) {
        switch (engine) {
            case UNITY:
                unity(exe);
                break;
            case UNREAL:
                unreal();
                break;
            case RPGMAKER_MV:
                File page = AgvnHtmlGame.indexFor(dir, engine);
                String broken = page != null ? AgvnHtmlBroken.find(page.getParentFile(), page) : null;
                if (broken != null) add(new File(page.getParentFile(), broken));
                break;
            case TYRANO: // the scenario it starts with has a fixed name
                if (AgvnRgssGame.child(dir, "tyrano") == null) break;
                need("index.html");
                need("data/scenario/first.ks");
                break;
            case RPGMAKER:
                rpgMaker();
                break;
            case RENPY:
                need("game");
                whole(child("game"), ".*\\.rpa");
                break;
            case SIGLUS: // a translation may give them a name of its own: "SceneVN.pck"
                if (list(dir, "scene.*").isEmpty()) found.add("Scene.pck");
                if (list(dir, "gameexe.*").isEmpty()) found.add("Gameexe.dat");
                whole(dir, "scene.*\\.pck|gameexe.*\\.dat");
                break;
            case WOLFRPG:
                if (child("Data") == null && list(dir, ".*\\.wolf").isEmpty()) found.add("Data");
                whole(dir, ".*\\.wolf");
                whole(child("Data"), ".*\\.wolf");
                break;
            default: // the packs these know a game by
                whole(dir, ".*\\.(pck|xp3|nsa)|nscript\\.dat|data\\.(win|dts)|runtime\\.rts|environment\\.evs");
                break;
        }
    }

    private void unity(File exe) {
        File data = AgvnUnityInput.dataDir(exe);
        if (data == null) { // Unity's exe only starts with the folder of its own name
            if (list(dir, ".*_data").isEmpty()) found.add(exe.getName().replaceFirst("(?i)\\.exe$", "") + "_Data");
            return;
        }
        boolean packed = AgvnRgssGame.child(data, "data.unity3d") != null, old = AgvnRgssGame.child(data, "mainData") != null;
        if (!packed && !old) {
            need(data, "globalgamemanagers");
            need(data, "level0");
        }
        if (AgvnRgssGame.child(data, "il2cpp_data") != null) need("GameAssembly.dll");
        whole(data, UNITY.pattern());
    }

    private void unreal() {
        File shipping = GameExeResolver.findShipping(dir);
        if (shipping == null) return; // another build: not known how it is laid out
        File project = shipping.getParentFile().getParentFile().getParentFile();
        need(project, "Content");
        File paks = AgvnRgssGame.child(AgvnRgssGame.child(project, "Content"), "Paks");
        whole(paks, ".*\\.(pak|utoc)");
        for (File half : list(paks, ".*\\.(utoc|ucas)")) { // an index and its data, which may be empty
            String name = half.getName(), base = name.substring(0, name.length() - 5);
            String other = base + (name.toLowerCase(Locale.ROOT).endsWith(".utoc") ? ".ucas" : ".utoc");
            if (AgvnRgssGame.child(paks, other) == null) add(new File(paks, other));
        }
    }

    private void rpgMaker() {
        if (child(AgvnEasyRpgGame.DATABASE) != null) { // 2000/2003
            need(AgvnEasyRpgGame.DATABASE);
            need(AgvnEasyRpgGame.MAP_TREE);
            return;
        }
        List<File> packs = list(dir, ".*\\.(rgssad|rgss2a|rgss3a)");
        AgvnRgssGame.Ini ini = AgvnRgssGame.readIni(dir);
        if (!packs.isEmpty()) whole(dir, ".*\\.(rgssad|rgss2a|rgss3a)");
        else if (ini != null && ini.scripts != null && !ini.scripts.isEmpty()) need(ini.scripts.replace('\\', '/'));
    }

    private File child(String name) {
        return AgvnRgssGame.child(dir, name);
    }

    private void need(String path) {
        File at = dir;
        String[] parts = path.split("/");
        for (int i = 0; i < parts.length - 1 && at != null; i++) at = AgvnRgssGame.child(at, parts[i]);
        if (at == null) found.add(path);
        else need(at, parts[parts.length - 1]);
    }

    /** {@code name} must be in {@code in}, and a file not empty. */
    private void need(File in, String name) {
        File f = AgvnRgssGame.child(in, name);
        if (f == null) add(new File(in, name));
        else if (f.isFile() && bad(f)) add(f);
    }

    /** Those of {@code in}'s files that are there must not be empty. */
    private void whole(File in, String names) {
        for (File f : list(in, names)) if (f.isFile() && bad(f)) add(f);
    }

    private static boolean bad(File f) {
        return f.length() == 0 || AgvnHtmlBroken.zeros(f);
    }

    private void add(File f) {
        found.add(AgvnGameFilesCheck.shown(f, dir));
    }

    private static List<File> list(File in, String names) {
        Pattern p = Pattern.compile(names, Pattern.CASE_INSENSITIVE);
        List<File> out = new ArrayList<>();
        for (File f : AgvnRgssGame.list(in)) if (p.matcher(f.getName()).matches()) out.add(f);
        return out;
    }

    /** Adds the hint to the preview {@code shown}, a moment after it opened: the game's files are read for it. */
    static void tell(MainActivity a, AgvnGameImporter.Candidate c, String now, AlertDialog shown) {
        new Thread(() -> {
            try {
                File exe = new File(c.gameDir, c.exe);
                if (c.engine == GameExeResolver.Engine.UNKNOWN && AgvnInstaller.is(exe)) { // picked by hand
                    a.runOnUiThread(() -> AgvnImportDialog.add(shown, "\n\n" + AgvnInstaller.words(a, exe)));
                    return;
                }
                List<String> files = find(c, now);
                if (files.isEmpty()) return;
                Log.w("AGVN", "missing or broken in " + c.gameDir + ": " + files);
                a.runOnUiThread(() -> AgvnImportDialog.add(shown, "\n\n" + a.getString(R.string.agvn_nc_missing_files, lines(a, files))));
            } catch (RuntimeException e) {
                Log.w("AGVN", "files not checked: " + c.gameDir, e);
            }
        }, "AgvnGameMissing").start();
    }

    private static String lines(Context ctx, List<String> files) {
        String text = "• " + String.join("\n• ", files.subList(0, Math.min(LISTED, files.size())));
        return files.size() > LISTED ? text + "\n" + ctx.getString(R.string.agvn_broken_files_more, files.size() - LISTED) : text;
    }
}
