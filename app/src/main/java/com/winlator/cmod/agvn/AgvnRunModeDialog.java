/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.AppUtils;

/**
 * Library action "Cách chạy": "Chạy nhẹ" or Windows for one game, the way it runs now marked. Also the question asked
 * before "Chạy bằng Windows" in a game's "Chạy nhẹ" menu, where a slip of the finger used to change it for good.
 */
public final class AgvnRunModeDialog {
    private AgvnRunModeDialog() {}

    public static void show(Activity activity, Shortcut shortcut, Runnable onChanged) {
        AgvnRunMode.Light light = AgvnRunMode.lightFor(shortcut);
        boolean windows = AgvnRunMode.hasWindows(shortcut);
        AlertDialog.Builder b = new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.agvn_runner_title, shortcut.name));
        boolean nowLight = AgvnRunMode.isLight(shortcut);
        int shown = AgvnRunMode.ways(light != null, windows, nowLight);
        if (shown != 2) { // one way only: say which, and why there is nothing to choose
            boolean newer = shown == 0 && AgvnRenpyNewer.needsWindows(AgvnEngineLogs.gameDir(shortcut));
            String text = activity.getString(newer ? R.string.agvn_nc_renpy_newer
                    : shown == 0 ? R.string.agvn_runner_only_windows : R.string.agvn_no_windows_exe);
            AlertDialog box = b.setMessage(text).setPositiveButton(android.R.string.ok, null).show();
            if (shown == 0) AgvnGodotReason.explain(activity, AgvnRunMode.engine(shortcut.getExtra(AgvnGameImporter.EXTRA_ENGINE)),
                    AgvnEngineLogs.exe(shortcut), box, false);
            return;
        }
        CharSequence[] ways = {activity.getString(R.string.agvn_runner_light), activity.getString(R.string.agvn_runner_windows)};
        b.setSingleChoiceItems(ways, nowLight ? 0 : 1, (d, which) -> {
            d.dismiss();
            if ((which == 0) == nowLight) {
                // Windows, for a game whose file names no runner: kept, or its next start moves it (AgvnLightRecheck)
                if (shortcut.getExtra(AgvnHtmlGame.EXTRA_RUNNER).isEmpty()) AgvnRunMode.toWindows(shortcut);
                return;
            }
            if (which == 0 && light == null) return; // on "Chạy nhẹ" already; nothing offers it anew
            Runnable change = () -> {
                if (which == 0) AgvnRunMode.toLight(shortcut, light);
                else AgvnRunMode.toWindows(shortcut);
                AppUtils.showToast(activity, activity.getString(
                        which == 0 ? R.string.agvn_runner_now_light : R.string.agvn_runner_now_windows));
                Runnable changed = onChanged != null ? onChanged : () -> {};
                AgvnPageSaveMove.offer(activity, shortcut, which == 0, changed, changed);
            };
            // a Ren'Py 6 or 7 game back to Windows: its "Chạy nhẹ" saves do not go with it (AgvnRenpy7)
            int apart = which == 1 && AgvnRenpyPy2.canTry(AgvnEngineLogs.gameDir(shortcut)) ? R.string.agvn_runner_renpy7_saves
                    : AgvnRunMode.savesApart(which == 1 ? shortcut.getExtra(AgvnHtmlGame.EXTRA_RUNNER) : light.runner,
                            which == 1 ? shortcut.getExtra(AgvnHtmlGame.EXTRA_INDEX) : light.index)
                    ? R.string.agvn_nc_saves_apart : 0;
            if (apart != 0) savesStay(activity, apart, which == 1, change);
            else change.run();
        }).setNegativeButton(R.string.agvn_cancel, null).show();
    }

    private static void savesStay(Activity activity, int text, boolean windows, Runnable change) {
        new AlertDialog.Builder(activity)
                .setMessage(text)
                .setPositiveButton(windows ? R.string.agvn_runner_confirm_yes : R.string.agvn_runner_light, (d, w) -> change.run())
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
    }

    /** Asks before a game in "Chạy nhẹ" moves to Windows, and says where the way back is. */
    static void confirmWindows(Activity activity, Runnable windows) {
        // from a Ren'Py 6 or 7 game's own "Chạy nhẹ" menu: its saves there do not go to Windows with it
        boolean renpy7 = activity instanceof AgvnRenpyActivity && ((AgvnRenpyActivity) activity).keepsOwnSaves();
        String text = activity.getString(R.string.agvn_runner_confirm_windows);
        if (renpy7) text = activity.getString(R.string.agvn_runner_renpy7_saves) + "\n\n" + text;
        if (AgvnRunMode.savesApart(activity instanceof AgvnOnsActivity ? AgvnHtmlGame.RUNNER_ONS : null,
                activity.getIntent().getStringExtra(AgvnHtmlActivity.EXTRA_INDEX_PATH)))
            text = activity.getString(R.string.agvn_nc_saves_apart) + "\n\n" + text;
        new AlertDialog.Builder(activity)
                .setMessage(text)
                .setPositiveButton(R.string.agvn_runner_confirm_yes, (d, w) -> windows.run())
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
    }
}
