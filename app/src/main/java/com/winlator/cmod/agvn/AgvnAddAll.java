/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.agvn.AgvnGameImporter.Candidate;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * "Thêm tất cả" on "Thêm game": the games the app surely knows ({@link AgvnImportEntry#sure}), each added as by a tap on it and
 * "Nhập", after one question that names them all. What the app asks about, or has something to say of, stays in the list
 * for a tap of its own: a second copy or another version of a game, among these or in the library; a game that was moved;
 * one whose profile is wrong, or whose files are ({@link AgvnGameMissing}); one with movies that "Chạy nhẹ" skips;
 * a web game with packed pages to unpack ({@link AgvnWebPackOffer}).
 */
final class AgvnAddAll {
    private static final String TAG = "AGVN";

    /** What tells one game from another copy or version of it. */
    static final class Game {
        private final String title;
        private final String[] unity;

        Game(String name, File exe) {
            title = AgvnGameVersions.key(name);
            unity = AgvnSaveLocations.unityNames(exe);
        }

        /** The same title but for its version, or the same company and product, which Unity keeps saves by. */
        boolean twin(Game o) {
            if (!title.isEmpty() && title.equals(o.title)) return true;
            return unity != null && o.unity != null && unity[0].equalsIgnoreCase(o.unity[0]) && unity[1].equalsIgnoreCase(o.unity[1]);
        }
    }

    private AgvnAddAll() {}

    /** Those of {@code rows} to add without a look at each; {@code library}: the games it has. */
    static List<Candidate> plain(List<AgvnImportEntry> rows, AgvnProfileCatalog catalog, List<Game> library) {
        List<Candidate> found = new ArrayList<>(), out = new ArrayList<>();
        List<Game> games = new ArrayList<>();
        for (AgvnImportEntry row : rows) {
            if (!row.sure || row.existing != null) continue;
            try {
                Candidate c = AgvnGameImporter.load(row.dir, catalog);
                games.add(new Game(c.profile.name, new File(c.gameDir, c.exe)));
                found.add(c);
            } catch (AgvnProfileException | RuntimeException e) {
                Log.w(TAG, "left for its own preview: " + row.dir, e);
            }
        }
        for (int i = 0; i < found.size(); i++) {
            Game game = games.get(i);
            Candidate c = found.get(i);
            boolean alone = c.wrong.isEmpty() && AgvnGameMissing.find(c, null).isEmpty() && !films(c)
                    && !AgvnWebPackOffer.due(c.gameDir, new File(c.gameDir, c.exe), c.engine, c.profile);
            for (Game other : games) alone &= other == game || !game.twin(other);
            for (Game other : library) alone &= !game.twin(other);
            if (alone) out.add(c);
        }
        return out;
    }

    /** Its preview asks which way it is to run: on "Chạy nhẹ" its movies are skipped ({@link AgvnImportFilms}). */
    private static boolean films(Candidate c) {
        return AgvnImportFilms.skipped(AgvnRunMode.atImport(c.profile, c.engine, c.gameDir, new File(c.gameDir, c.exe), null), c.gameDir)
                && AgvnImportFilms.asks(c, null);
    }

    /** Null while there is no environment to add a game to. */
    private static List<Candidate> look(Context ctx, List<AgvnImportEntry> rows) {
        ContainerManager manager = new ContainerManager(ctx);
        if (manager.getContainers().isEmpty()) return null;
        List<Shortcut> library = manager.loadShortcuts();
        List<Game> has = new ArrayList<>();
        for (Shortcut s : library) has.add(new Game(AgvnGameVersions.title(s.name, AgvnImportTwin.folderOf(s)), AgvnGameVersions.exeOf(s)));
        List<Candidate> games = plain(rows, AgvnProfileCatalog.get(ctx), has);
        games.removeIf(c -> AgvnMovedGame.cardOf(ctx, library, c.gameDir, c.exe) != null); // "Dùng lại mục cũ" is for it
        return games;
    }

    /** {@code rows}: the list "Chưa thêm" as the player sees it. */
    static void start(MainActivity a, List<AgvnImportEntry> rows, AgvnAdded.Screen screen) {
        AlertDialog wait = busy(a);
        AgvnImportDialog.IO.execute(() -> {
            List<Candidate> found = Collections.emptyList();
            try {
                found = look(a, rows);
            } catch (RuntimeException e) {
                Log.w(TAG, "games not looked at", e);
            }
            List<Candidate> games = found;
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                wait.dismiss();
                if (games == null) AgvnSaveDialogs.message(a, a.getString(R.string.agvn_import_no_container));
                else ask(a, games, rows.size() - games.size(), screen);
            });
        });
    }

    private static void ask(MainActivity a, List<Candidate> games, int left, AgvnAdded.Screen screen) {
        String rest = left > 0 ? a.getString(R.string.agvn_nc_add_all_left, left) : "";
        if (games.isEmpty()) {
            AgvnSaveDialogs.message(a, rest);
            return;
        }
        StringBuilder text = new StringBuilder(a.getString(R.string.agvn_nc_add_all_ask, games.size())).append('\n');
        for (Candidate c : games) text.append("\n• ").append(c.profile.name);
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_nc_add_all)
                .setMessage(text.append("\n\n").append(rest).toString().trim())
                .setPositiveButton(R.string.agvn_import_confirm, (d, w) -> add(a, games, screen))
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
    }

    private static void add(MainActivity a, List<Candidate> games, AgvnAdded.Screen screen) {
        DeviceTier tier = DeviceTierManager.current(a);
        AlertDialog wait = busy(a);
        AgvnImportDialog.IO.execute(() -> {
            List<String> failed = new ArrayList<>();
            for (int i = 0; i < games.size(); i++) {
                Candidate c = games.get(i);
                String name = c.profile.name, now = a.getString(R.string.agvn_nc_add_all_progress, i + 1, games.size(), name);
                a.runOnUiThread(() -> wait.setMessage(now));
                try {
                    AgvnImportDialog.add(a, c, tier, null, Collections.emptyList()); // no other version of it is there
                } catch (Exception e) { // the others are tried: this one may be the reason itself
                    Log.w(TAG, "game not added: " + c.gameDir, e);
                    failed.add(name);
                }
            }
            int done = games.size() - failed.size();
            String text = (done > 0 ? a.getString(R.string.agvn_nc_add_all_done, done) + "\n\n" : "")
                    + (failed.isEmpty() ? "" : a.getString(R.string.agvn_nc_add_all_failed, String.join(", ", failed)));
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                wait.dismiss();
                AgvnAdded.say(a, text.trim(), null, screen);
            });
        });
    }

    private static AlertDialog busy(MainActivity a) {
        return new AlertDialog.Builder(a).setMessage(R.string.agvn_nc_add_all_looking).setCancelable(false).show();
    }
}
