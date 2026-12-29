/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.util.ArrayList;
import java.util.List;

/**
 * A game just added to the library, and what the player does next: play it, or add another one from the list as it stands.
 * There was a toast and the library, where the game had to be looked for; and for a second game the storage was searched
 * again. A game that was only updated gets no such box.
 */
final class AgvnAdded {
    /** The "Thêm game" screen a game was added from: {@link #run} closes it, the library is behind it. */
    interface Screen extends Runnable {
        /** It stays, and its list shows what the library has now ({@link #marked}). */
        void stay();
    }

    final Shortcut game;
    /** What is to be said of the saves of an older version ({@link AgvnGameVersions#copyFolderSaves}), or null. */
    private final String saves;

    AgvnAdded(Shortcut game, String saves) {
        this.game = game;
        this.saves = saves;
    }

    void tell(MainActivity a, Runnable from) {
        say(a, saves != null ? saves : a.getString(R.string.agvn_import_done, game.name), game, from);
    }

    /**
     * {@code message}, with "Chơi ngay" for {@code game} (null: several were added) and "Thêm game khác" when {@code from} is a
     * {@link Screen}; else {@code from} (or null) closes what the game was added from. Closed, it leaves the library. The
     * library is only opened by a tap: that fails while the app is behind another one, where adding may well end.
     */
    static void say(MainActivity a, String message, Shortcut game, Runnable from) {
        Runnable library = () -> {
            if (from != null) from.run();
            a.navigateToMainDestination(R.id.main_menu_shortcuts);
        };
        AlertDialog.Builder box = new AlertDialog.Builder(a)
                .setMessage(message)
                .setNegativeButton(R.string.agvn_close, (d, w) -> library.run())
                .setOnCancelListener(d -> library.run());
        if (game != null) box.setPositiveButton(R.string.agvn_nc_added_play, (d, w) -> {
            library.run();
            AgvnRelaunch.start(a, game);
        });
        if (from instanceof Screen) box.setNeutralButton(R.string.agvn_nc_added_more, (d, w) -> {
            ((Screen) from).stay();
            a.navigateToMainDestination(R.id.main_menu_shortcuts); // behind the screen, with the game in it
        });
        box.show();
    }

    /** {@code rows}, the list of "Thêm game", by what {@code library} has now: the storage is not searched again for it. */
    static List<AgvnImportEntry> marked(List<AgvnImportEntry> rows, AgvnLibraryIndex library) {
        List<AgvnImportEntry> out = new ArrayList<>();
        for (AgvnImportEntry r : rows) {
            AgvnImportEntry row = new AgvnImportEntry(r.dir, r.title, r.detail, r.hasProfile, r.exe, r.engine,
                    library.find(r.dir, r.variant), r.variant);
            row.unsure = r.unsure;
            row.installer = r.installer;
            row.sure = r.sure;
            if (row.existing != null) row.chosen = row.existing.chosen;
            out.add(row);
        }
        AgvnImportEntry.sort(out);
        return out;
    }
}
