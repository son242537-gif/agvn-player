/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.FileManagerFragment;
import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.inputcontrols.InputControlsManager;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Gives a game on this phone what a copy of a library has of it ({@link AgvnWholeBack}): first a card when it has none,
 * then its settings and keys, its pictures and its saves. Worker threads.
 */
final class AgvnWholePut {
    /** The pictures of a game by their names in the copy, and where in AGVN-Player they are. */
    static final Map<String, String> PICTURES = new LinkedHashMap<>();
    /** The picture of its page, which its card names. */
    static final String PAGE = "page.png";

    static {
        PICTURES.put("icon.png", "icons/%s.user.png");
        PICTURES.put("cover.png", "covers/%s.png");
        PICTURES.put("banner.png", "banners/%s.png");
    }

    /**
     * What became of the saves: they are in the game; in place of some with a newer day; those on this phone are newer and
     * stayed; or they could not be put there.
     */
    enum Saves {IN, OVER, NEWER, OUT}

    private final Context ctx;
    private final AgvnWholeCopy.Reader copy;
    /** When the copy was made. */
    private final long made;
    private final boolean samePhone;
    /** The numbers the key sets of the copy have here. */
    private final Map<String, Integer> keys = new HashMap<>();
    /** The games set to a version of DXVK and the like that is not on this phone, and which ({@link AgvnWholeVersions}). */
    final List<String> versions = new ArrayList<>();
    private final Predicate<String> here;

    AgvnWholePut(Context ctx, AgvnWholeCopy.Reader copy) {
        this.ctx = ctx;
        this.copy = copy;
        made = copy.made();
        samePhone = copy.phone.equals(AgvnWholeMake.phone());
        here = AgvnWholeVersions.here(ctx);
    }

    /** All key sets of the player, those no game has too. */
    void keySets() {
        for (Map.Entry<String, String> set : copy.keys.entrySet())
            if (!set.getKey().startsWith(AgvnWholeKeys.OWN)) keySet(set.getKey(), AgvnWholeKeys.name(set.getValue()));
    }

    private int keySet(String key, String name) {
        String json = copy.keys.get(key);
        if (json == null) return -1;
        return keys.computeIfAbsent(key, k -> AgvnWholeKeys.put(InputControlsManager.getProfilesDir(ctx), json,
                name.isEmpty() ? ctx.getString(R.string.agvn_edit_own_profile) : name));
    }

    Saves put(AgvnWholeMatch m) throws Exception {
        boolean card = m.place.what instanceof Shortcut;
        Shortcut s = card ? AgvnShortcutReload.of((Shortcut) m.place.what) : add(m);
        Map<String, String> settings = m.game.settings(samePhone);
        boolean arm64ec = s.container.getWineVersion().toLowerCase(Locale.ROOT).contains("arm64ec");
        List<String> gone = AgvnWholeVersions.fit(settings, arm64ec ? "WOWBox64" : "Box64", here,
                s.getExtra("dxwrapperConfig"), s.container.getDXWrapperConfig());
        if (!gone.isEmpty()) versions.add(m.game.name + " (" + String.join(", ", gone) + ")");
        for (Map.Entry<String, String> e : settings.entrySet())
            s.putExtra(e.getKey(), e.getValue().isEmpty() ? null : e.getValue());
        int set = m.game.keys.isEmpty() ? -1 : keySet(m.game.keys, s.name);
        if (set > 0) for (Map.Entry<String, String> e : AgvnKeySets.pickExtras(set).entrySet()) s.putExtra(e.getKey(), e.getValue());
        if (set > 0 && "1".equals(m.game.settings.get(AgvnControlsFork.EXTRA_HIDDEN))) s.putExtra(AgvnControlsFork.EXTRA_HIDDEN, "1");
        pictures(m.game, s);
        s.saveData();
        runner(m.game, s); // before the saves: a Ren'Py game has them elsewhere on "Chạy nhẹ"
        return saves(m.game, s, card || samePhone);
    }

    /** The card "Thêm game" makes, under the name the game had. */
    private Shortcut add(AgvnWholeMatch m) throws Exception {
        AgvnImportEntry row = (AgvnImportEntry) m.place.what;
        AgvnGameImporter.Candidate c = AgvnGameImporter.load(row.dir, AgvnProfileCatalog.get(ctx), row.variant);
        if (!m.game.name.isEmpty()) c.profile.name = m.game.name;
        Container container = AgvnWine10.forImport(ctx);
        if (container == null) throw new IOException(ctx.getString(R.string.agvn_import_no_container));
        FileManagerFragment.ensureExternalStorageMapped(container, new File(c.gameDir, c.exe)); // a memory card's drive letter
        return new Shortcut(container, AgvnGameImporter.importGame(ctx, container, c, DeviceTierManager.current(ctx)));
    }

    /** "Cách chạy", where the player had chosen another way than the game gets by itself, and it has that way here. */
    private static void runner(AgvnWholeGame game, Shortcut s) {
        if (AgvnHtmlGame.RUNNER_WINE.equals(game.runner)) {
            if (AgvnRunMode.hasWindows(s)) AgvnRunMode.toWindows(s);
        } else if (AgvnHtmlGame.isLight(game.runner) && !game.runner.equals(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))) {
            AgvnRunMode.Light light = AgvnRunMode.lightFor(s);
            if (light != null && light.runner.equals(game.runner)) AgvnRunMode.toLight(s, light);
        }
    }

    private void pictures(AgvnWholeGame game, Shortcut s) throws IOException {
        File root = new File(SettingsFragment.DEFAULT_WINLATOR_PATH);
        for (Map.Entry<String, String> kind : PICTURES.entrySet()) {
            File picture = new File(root, String.format(kind.getValue(), s.name));
            if (copy.take(game, kind.getKey(), picture)) AgvnCovers.noteFor(picture).delete(); // the player's, not made by the app
        }
        File page = new File(s.container.getRootDir(), "app_data/cover_arts/" + s.name + ".png"); // as Shortcut.saveCustomCoverArt
        if (copy.take(game, PAGE, page)) s.putExtra("customCoverArtPath", page.getPath());
    }

    /**
     * The saves of the copy into the game; those replaced are kept as ever. {@code played}: it was played on this phone, and
     * newer saves of its own stay. Else what is in its folder came with the game, and may have the day it was copied here.
     */
    private Saves saves(AgvnWholeGame game, Shortcut s, boolean played) throws IOException {
        File zip = new File(ctx.getCacheDir(), "agvn-whole/" + AgvnWholeCopy.SAVES);
        try {
            if (!copy.take(game, AgvnWholeCopy.SAVES, zip)) return Saves.IN; // it had none
            AgvnHtmlStoreVisit.copy(ctx, s); // what a page has now is to be kept too
            AgvnSaveSet now = AgvnSaveSet.ofPlaces(s);
            if (!now.isEmpty() && now.in(zip, false)) return Saves.IN; // put back once already
            Saves done;
            try {
                done = into(AgvnSaveDialogs.game(s), zip, AgvnSaveDialogs.newZip(s, "truoc-khi-khoi-phuc"), played);
            } catch (IOException | RuntimeException e) { // a full phone
                Log.w("AGVN", "saves not put back: " + s.name, e);
                done = Saves.OUT;
            }
            if (done == Saves.NEWER || done == Saves.OUT) keep(s, zip);
            return done;
        } finally {
            zip.delete();
        }
    }

    static Saves into(AgvnSavePutBack game, File zip, File keep, boolean played) throws IOException {
        long last = game.lastPlayed(zip);
        boolean newer = last > game.saved + 2_000; // a zip's times are coarse
        if (newer && played) return Saves.NEWER;
        if (game.restore(zip, keep) > 0) return newer ? Saves.OVER : Saves.IN;
        return game.same ? Saves.IN : Saves.OUT;
    }

    /** {@code zip} is one of the game's copies from now on, of the day it was made. */
    private void keep(Shortcut s, File zip) throws IOException {
        for (File there : AgvnSaveFolder.of(s).zips()) if (there.length() == zip.length() && FileUtils.contentEquals(there, zip)) return;
        File to = AgvnSaveDialogs.newZip(s, "save"), part = new File(to.getPath() + AgvnSaveCopy.PART);
        boolean whole = FileUtils.copy(zip, part) && part.length() == zip.length();
        if (whole) AgvnSaveCopy.replace(part, to);
        else part.delete();
        if (!whole) throw new IOException(ctx.getString(R.string.agvn_nc_luu_whole_full));
        to.setLastModified(made);
    }
}
