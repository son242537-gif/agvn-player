/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckedTextView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;
import com.winlator.cmod.inputcontrols.InputControlsManager;

import java.io.File;

/**
 * [⋮] beside each of the player's sets in "Bộ phím ảo" ({@link AgvnKeySetDialog}): "Gửi cho bạn bè", "Đổi tên", "Xóa".
 * The last two were only in "Điều khiển", outside the game, and nothing sent a set: "Xuất" leaves a file in a folder few
 * players find ({@link AgvnKeySetFiles}). UI thread.
 */
public final class AgvnKeySetMenu {
    private AgvnKeySetMenu() {}

    /** A line of the list: the set, marked while the game shows it, and [⋮] unless it is AGVN's own. */
    static View row(ViewGroup list, AgvnKeySets.Entry set, boolean shown, Runnable more) {
        int finger = Math.round(48 * list.getResources().getDisplayMetrics().density);
        CheckedTextView name = (CheckedTextView) LayoutInflater.from(list.getContext())
                .inflate(android.R.layout.simple_list_item_single_choice, list, false);
        name.setText(set.name);
        name.setChecked(shown);
        name.setMinHeight(finger);
        LinearLayout row = new LinearLayout(list.getContext());
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (AgvnControlsFork.isReservedId(set.id)) return row;
        TextView dots = new TextView(list.getContext());
        dots.setText("⋮");
        dots.setTextSize(24);
        dots.setTextColor(name.getTextColors());
        dots.setGravity(Gravity.CENTER);
        dots.setContentDescription(list.getContext().getString(R.string.agvn_nc_set_more, set.name));
        dots.setOnClickListener(v -> more.run());
        row.addView(dots, new LinearLayout.LayoutParams(finger, ViewGroup.LayoutParams.MATCH_PARENT));
        return row;
    }

    /** {@code changed} runs once the sets are not the listed ones any more. */
    static void open(Activity a, AgvnKeySetDialog.Host host, File dir, AgvnKeySets.Entry set, Runnable changed) {
        String[] what = {a.getString(R.string.agvn_nc_set_send), a.getString(R.string.agvn_edit_rename), a.getString(R.string.agvn_edit_delete)};
        AgvnBindingPicker.show(a, new AlertDialog.Builder(a, AgvnKeySetDialog.THEME)
                .setTitle(set.name)
                .setItems(what, (d, which) -> {
                    if (which == 0) send(a, set.id);
                    else if (which == 1) rename(a, host, dir, set, changed);
                    else delete(a, host, dir, set, changed);
                })
                .setNegativeButton(R.string.agvn_cancel, null)
                .create());
    }

    /** Android's share sheet with set {@code id} as a file, from a game or from "Điều khiển". */
    public static void send(Activity a, int id) {
        File dir = InputControlsManager.getProfilesDir(a), folder = new File(a.getCacheDir(), "key-sets"); // res/xml/file_paths
        new Thread(() -> {
            File file = AgvnKeySetFiles.forFriend(dir, id, folder);
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (file != null) AgvnLogShare.send(a, file, "application/octet-stream");
                AppUtils.showToast(a, file == null ? a.getString(R.string.agvn_sets_failed)
                        : a.getString(R.string.agvn_nc_set_sent, a.getString(R.string.input_controls), a.getString(R.string.agvn_ui_app_import)));
            });
        }, "AgvnKeySetSend").start();
    }

    private static void rename(Activity a, AgvnKeySetDialog.Host host, File dir, AgvnKeySets.Entry set, Runnable changed) {
        AgvnKeySetDialog.askName(a, R.string.agvn_edit_rename, set.name, name -> {
            if (name.equals(set.name)) return;
            if (!AgvnKeySetFiles.rename(dir, set.id, name)) AppUtils.showToast(a, R.string.agvn_sets_failed);
            host.saved(set.id);
            changed.run();
        });
    }

    /** Not the set this game uses: its keys would go from under the player's fingers. */
    private static void delete(Activity a, AgvnKeySetDialog.Host host, File dir, AgvnKeySets.Entry set, Runnable changed) {
        if (set.id == host.shownId() || set.id == host.pickedId()) {
            AppUtils.showToast(a, R.string.agvn_nc_set_in_use);
            return;
        }
        AgvnBindingPicker.show(a, new AlertDialog.Builder(a, AgvnKeySetDialog.THEME)
                .setMessage(a.getString(R.string.agvn_nc_set_delete_ask, set.name))
                .setPositiveButton(R.string.agvn_edit_delete, (d, w) -> {
                    AgvnKeySetFiles.delete(dir, set.id);
                    host.saved(set.id);
                    changed.run();
                })
                .setNegativeButton(R.string.agvn_cancel, null)
                .create());
    }
}
