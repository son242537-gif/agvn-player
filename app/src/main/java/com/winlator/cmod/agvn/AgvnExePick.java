/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.function.Consumer;

/**
 * "Đổi file chạy", in "Chi tiết" of a game being added ({@link AgvnImportDetails}) and in its settings, for a folder with
 * several .exe files. The app picks one by the names and what is beside them; a wrong pick was a game that did not open,
 * and the only way on was to add the right file by hand as a second game. The list marks the app's own choice, so the
 * player can always go back to it.
 */
final class AgvnExePick {
    private AgvnExePick() {}

    /** What the game in {@code dir} can start with ({@link AgvnExeChoice#all}); empty when it has no exe, or each has a card. */
    static List<String> of(AgvnProfileCatalog catalog, File dir) {
        try {
            if (!AgvnExeChoice.oneGame(dir, AgvnGameImporter.profileFor(dir, catalog, new HashMap<>()) != null)) return Collections.emptyList();
            AgvnGameImporter.Candidate own = AgvnGameImporter.load(dir, catalog);
            return AgvnExeChoice.all(dir, own.engine, own.exe);
        } catch (AgvnProfileException | RuntimeException e) {
            Log.w("AGVN", "exes not listed: " + dir, e);
            return Collections.emptyList();
        }
    }

    /** The same for a game in the library: empty for one that is an exe picked by hand, or was not added by "Thêm game". */
    static List<String> of(Context ctx, Shortcut s) {
        String dir = s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR);
        boolean whole = !dir.isEmpty() && s.getExtra(AgvnExeChoice.EXTRA_BESIDE).isEmpty() && GameExeResolver.isExe(AgvnMovedGame.program(s));
        return whole ? of(AgvnProfileCatalog.get(ctx), new File(dir)) : Collections.emptyList();
    }

    /**
     * Puts the button below the text of {@code shown}, once the folder was read; {@code again} previews the game
     * with another exe. In the text's own scrolling view: beside a view of its own, a long text on a phone held sideways
     * leaves no room for the dialog's buttons.
     */
    static void offer(MainActivity a, AgvnGameImporter.Candidate c, AlertDialog shown, Consumer<String> again) {
        if (c.variant != null) return;
        new Thread(() -> {
            List<String> exes = of(AgvnProfileCatalog.get(a), c.gameDir);
            if (exes.size() < 2) return;
            a.runOnUiThread(() -> {
                View text = shown.isShowing() ? shown.findViewById(android.R.id.message) : null;
                if (text == null || !(text.getParent() instanceof LinearLayout)) return;
                LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                place.setMarginStart(text.getPaddingStart());
                Button change = new Button(a);
                change.setAllCaps(false);
                change.setText(R.string.agvn_nc_exe_change);
                change.setOnClickListener(v -> choose(a, exes, c.exe, exe -> {
                    shown.dismiss();
                    again.accept(exe);
                }));
                LinearLayout box = (LinearLayout) text.getParent();
                box.addView(change, box.indexOfChild(text) + 1, place);
            });
        }, "AgvnExePick").start();
    }

    /** The list {@code exes}; {@code picked} gets another one than {@code now}, null for the app's own choice. */
    static void choose(Context ctx, List<String> exes, String now, Consumer<String> picked) {
        String[] names = exes.toArray(new String[0]);
        int at = -1;
        for (int i = 0; i < names.length; i++) if (names[i].equalsIgnoreCase(now)) at = i;
        int checked = at;
        names[0] = ctx.getString(R.string.agvn_nc_exe_own, names[0]);
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.agvn_nc_exe_change)
                .setSingleChoiceItems(names, checked, (d, which) -> {
                    d.dismiss();
                    if (which != checked) picked.accept(which == 0 ? null : exes.get(which));
                })
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
    }

    /** The game of {@code s} starts {@code exe} (null: the app's choice) once the player agrees to its preview, as with "Cập nhật". */
    static void change(MainActivity a, Shortcut s, String exe, Runnable onImported) {
        AgvnLibraryIndex.Existing own = AgvnLibraryIndex.Existing.of(AgvnShortcutReload.of(s));
        own.over = true; // this very card
        AgvnImportDialog.preview(a, AgvnImportTwin.folderOf(s), null, exe, AgvnReimport.tier(own, DeviceTierManager.current(a)), own, onImported);
    }
}
