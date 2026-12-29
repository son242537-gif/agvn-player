/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.widget.TextView;

import com.winlator.cmod.R;

import java.util.ArrayList;
import java.util.List;

/** "Trang game", or "Chữ và plugin của game", in a web game's menu: what of {@link AgvnHtmlChoices} is on for this game. */
final class AgvnHtmlChoicesDialog {
    private AgvnHtmlChoicesDialog() {}

    /** The menu's row, or 0 when there is nothing to choose. */
    static int label(AgvnHtmlChoices choices) {
        if (choices.plugins != null) return R.string.agvn_nc_words;
        return choices.tyrano || choices.size() != null || choices.part != null && choices.part.there() || choices.writes ? R.string.agvn_nc_page : 0;
    }

    static void open(AgvnHtmlChoices choices) {
        AgvnHtmlActivity activity = choices.activity;
        List<String> names = new ArrayList<>(), keys = new ArrayList<>();
        if (choices.tyrano) {
            names.add(activity.getString(R.string.agvn_nc_page_layer));
            keys.add(AgvnHtmlChoices.LAYER);
        }
        int[] pc = choices.size();
        if (pc != null) {
            names.add(activity.getString(R.string.agvn_nc_page_window, pc[0], pc[1]));
            keys.add(AgvnHtmlChoices.WINDOW);
        }
        if (choices.part != null && choices.part.there()) {
            names.add(activity.getString(R.string.agvn_nc_page_main));
            keys.add(AgvnHtmlChoices.MAIN);
        }
        if (choices.writes) {
            names.add(activity.getString(R.string.agvn_nc_page_files));
            keys.add(AgvnHtmlChoices.FILES);
        }
        List<String> its = AgvnHtmlChoices.got(choices.plugins);
        if (its != null) {
            List<Integer> words = new ArrayList<>();
            AgvnHtmlWriting.rows(its, keys, words);
            for (int word : words) names.add(activity.getString(word));
            if (AgvnHtmlMusic.fits(activity.index())) {
                names.add(activity.getString(R.string.agvn_nc_words_music));
                keys.add(AgvnHtmlMusic.EARLY);
            }
        }
        boolean[] now = new boolean[keys.size()];
        for (int i = 0; i < now.length; i++) now[i] = choices.on(keys.get(i));
        TextView lost = new TextView(activity);
        lost.setText(R.string.agvn_nc_reload_detail);
        int space = Math.round(24 * activity.getResources().getDisplayMetrics().density);
        lost.setPadding(space, space / 2, space, 0);
        AlertDialog.Builder box = new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert);
        if (its != null && !its.isEmpty()) box.setNeutralButton(R.string.agvn_nc_plugins, (d, w) -> AgvnHtmlPlugins.open(activity,
                activity.index(), activity.getIntent().getStringExtra("shortcut_name"), activity::recreate, null));
        box.setTitle(label(choices))
                .setMultiChoiceItems(names.toArray(new String[0]), now, (d, i, on) -> now[i] = on)
                .setView(lost)
                .setNegativeButton(R.string.agvn_cancel, null)
                .setPositiveButton(R.string.agvn_nc_reload_yes, (d, w) -> {
                    SharedPreferences.Editor edit = choices.kept.edit();
                    for (int i = 0; i < now.length; i++) edit.putBoolean(keys.get(i) + "." + choices.host, now[i]);
                    edit.apply();
                    activity.recreate();
                }).show();
    }
}
