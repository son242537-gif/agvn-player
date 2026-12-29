/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.text.format.Formatter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.ContainerManager;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** What follows an unpacked archive on "Thêm game": its game goes to the usual preview, as if the folder had been found. */
public final class AgvnUnpackFlow {
    /** A new folder is in AGVN. {@code games}: how many games were found in it. */
    public interface After {
        void unpacked(int games);
    }

    private AgvnUnpackFlow() {}

    /**
     * Unpacks {@code archive} (any part of it) behind its dialog, looks at what came out ({@link AgvnUnpackCheck}) and
     * goes on to the settings preview of the game; an Android game in parts is installed instead. {@code onImported}: after the game was added (may be null).
     */
    public static void run(MainActivity a, File archive, Runnable onImported, After after) {
        if (AgvnApkSet.isPackage(archive.getName())) {
            AgvnApkInstall.offer(a, archive);
            return;
        }
        AgvnNewArchive.seen(a, archive); // unpacked by the player's own choice: not offered as "new in Download"
        AgvnUnpackCheck.start(a, archive, onImported, after);
    }

    /**
     * The games of a folder just unpacked (slow: off the main thread). A folder with an exe no rule recognises counts
     * when nothing else is found: the player unpacked it as a game.
     */
    public static List<AgvnImportEntry> games(Context ctx, File dir) {
        AgvnGameScanner.Found found = AgvnGameScanner.find(
                Collections.singletonList(new AgvnGameScanner.Root(dir, AgvnGameRoots.DEPTH, true)));
        AgvnLibraryIndex library = new AgvnLibraryIndex(new ContainerManager(ctx).loadShortcuts());
        AgvnProfileCatalog catalog = AgvnProfileCatalog.get(ctx);
        List<AgvnImportEntry> rows = new ArrayList<>();
        for (File game : found.games.isEmpty() ? found.unsure : found.games) rows.addAll(AgvnImportEntry.build(ctx, game, library, catalog, null));
        return rows;
    }

    /** One game: its settings preview. Several: they are in the list, the player taps one. None: said, with the folder. */
    public static void unpacked(MainActivity a, File dir, List<AgvnImportEntry> found, Runnable onImported) {
        if (a.isFinishing() || a.isDestroyed()) return;
        String place = place(a, dir);
        if (found.size() == 1) {
            AgvnImportEntry entry = found.get(0);
            Toast.makeText(a, a.getString(R.string.agvn_unpack_done, place), Toast.LENGTH_SHORT).show();
            AgvnImportDialog.preview(a, entry, onImported);
        } else if (found.isEmpty()) {
            new AlertDialog.Builder(a)
                    .setTitle(R.string.agvn_unpack_no_game_title)
                    .setMessage(a.getString(R.string.agvn_unpack_no_game, place))
                    .setPositiveButton(R.string.agvn_close, null)
                    .show();
        } else {
            Toast.makeText(a, a.getString(R.string.agvn_unpack_done_many, place), Toast.LENGTH_LONG).show();
        }
    }

    /** "AGVN/Hoa": a folder in the games folder, as the player finds it; "Thẻ nhớ/AGVN/Hoa" on a memory card. */
    static String place(Context ctx, File dir) {
        String root = AgvnGameImporter.getGamesRoot().getParent() + "/", path = dir.getPath();
        return path.startsWith(root) ? path.substring(root.length())
                : ctx.getString(R.string.agvn_add_sd_card) + path.replaceFirst("^/storage/[^/]+", "");
    }

    /**
     * A game came out of the archive, into {@code dir}: may its file ({@code files}: every part of a set) be deleted?
     * Asked once, "Giữ lại" unless the player chooses otherwise, with the room it frees. {@code then}: runs after the
     * answer.
     */
    static void askDelete(MainActivity a, File dir, List<File> files, Runnable then) {
        long bytes = 0;
        for (File f : files) bytes += f.length();
        if (bytes <= 0 || a.isFinishing() || a.isDestroyed()) {
            then.run();
            return;
        }
        String place = place(a, dir), size = Formatter.formatShortFileSize(a, bytes), name = files.get(0).getName();
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_unpack_delete_title)
                .setMessage(files.size() == 1 ? a.getString(R.string.agvn_unpack_delete_message, place, name, size)
                        : a.getString(R.string.agvn_unpack_delete_message_set, place, name, files.size(), size))
                .setPositiveButton(R.string.agvn_unpack_delete_keep, null)
                .setNegativeButton(R.string.agvn_unpack_delete_yes, (d, w) -> {
                    for (File f : files)
                        if (!f.delete() && f.exists()) Toast.makeText(a, a.getString(R.string.agvn_unpack_delete_failed, f.getName()), Toast.LENGTH_LONG).show();
                })
                .setOnDismissListener(d -> then.run())
                .show();
    }

    /** A scanned folder holds archives and no game: offers to unpack ({@code archives}: their names, one per archive). */
    public static void offer(MainActivity a, List<String> archives, Runnable onAccept) {
        if (a.isFinishing() || a.isDestroyed()) return;
        String names = archives.size() <= 3 ? String.join(", ", archives)
                : String.join(", ", archives.subList(0, 3)) + "…";
        new AlertDialog.Builder(a)
                .setTitle(R.string.agvn_add_folder_nothing)
                .setMessage(a.getString(R.string.agvn_unpack_offer, names))
                .setPositiveButton(R.string.agvn_unpack_start, (d, w) -> onAccept.run())
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
    }
}
