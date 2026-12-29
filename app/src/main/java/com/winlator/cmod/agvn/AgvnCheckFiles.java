/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.List;

/**
 * "Kiểm tra tệp của game" on a game's page: compares its files with the .sha256 that came with it and names those that
 * are missing or not as they were ({@link AgvnFileCheck}). It reads the whole game, so only when the player asks for it,
 * and changes nothing.
 */
public final class AgvnCheckFiles {
    /** The names shown of each kind: a game half unpacked misses thousands. */
    private static final int SHOWN = 8;

    private AgvnCheckFiles() {}

    /** {@code screen}: the library's activity, whose page shows {@code game}. */
    public static void start(Context screen, Shortcut game) {
        if (!(screen instanceof MainActivity)) return;
        MainActivity a = (MainActivity) screen;
        File dir = AgvnImportTwin.folderOf(AgvnShortcutReload.of(game));
        AgvnFileWork.start(a, a.getString(R.string.agvn_nc_nen_check_title, game.name), R.string.agvn_nc_nen_check_progress, game.name,
                listener -> AgvnFileCheck.run(dir, listener), check -> told(a, game.name, check),
                check -> show(a, (dir != null ? dir.getName() : game.name) + AgvnFileList.EXTENSION, check));
    }

    /** What the notification says when the player is not looking at the app. */
    private static String told(Context ctx, String name, AgvnFileCheck check) {
        if (check.files == 0) return ctx.getString(R.string.agvn_nc_nen_check_none_title);
        return check.good() ? ctx.getString(R.string.agvn_nc_nen_check_told_good, name)
                : ctx.getString(R.string.agvn_nc_nen_check_told_bad, name, check.missing.size() + check.changed.size());
    }

    /** {@code wanted}: the name of the list the game would come with. */
    private static void show(MainActivity a, String wanted, AgvnFileCheck check) {
        if (check == null) {
            Toast.makeText(a, R.string.agvn_nc_nen_check_stopped, Toast.LENGTH_SHORT).show();
            return;
        }
        int title;
        String message;
        if (check.files == 0) {
            title = R.string.agvn_nc_nen_check_none_title;
            message = a.getString(R.string.agvn_nc_nen_check_none, wanted);
        } else if (check.good()) {
            title = R.string.agvn_nc_nen_check_good_title;
            message = a.getString(R.string.agvn_nc_nen_check_good, check.files);
        } else {
            title = R.string.agvn_nc_nen_check_bad_title;
            message = names(a, R.string.agvn_nc_nen_check_missing, check.missing) + names(a, R.string.agvn_nc_nen_check_changed, check.changed)
                    + a.getString(R.string.agvn_nc_nen_check_advice);
        }
        new AlertDialog.Builder(a).setTitle(title).setMessage(message).setPositiveButton(R.string.agvn_close, null).show();
    }

    /** "Thiếu 2 tệp:" and their names, one on a line; empty for none. */
    static String names(Context ctx, int heading, List<String> paths) {
        if (paths.isEmpty()) return "";
        StringBuilder out = new StringBuilder(ctx.getString(heading, paths.size()));
        for (String path : paths.subList(0, Math.min(SHOWN, paths.size()))) out.append("\n• ").append(path);
        if (paths.size() > SHOWN) out.append('\n').append(ctx.getString(R.string.agvn_nc_nen_check_more, paths.size() - SHOWN));
        return out.append("\n\n").toString();
    }
}
