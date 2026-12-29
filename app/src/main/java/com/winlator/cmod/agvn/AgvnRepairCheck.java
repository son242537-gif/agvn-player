/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Whether the game started with the fix "Tự sửa lỗi" is trying ({@link AgvnRepair}). The game's settings can change
 * after the fix is put on: the player picks another DirectX or driver in "Cấu hình", or a screen that read the game
 * before saves over it (AgvnShortcutReload). A start without the fix tells nothing about it, so the fix is neither
 * asked about nor counted as tried: Support Pregnancy School ran DXVK while "Dùng WineD3D" was asked about (Galaxy
 * M34, 09/10/2026). The fixes that set one switch are checked, and every fix by what runs the game ({@link #onEngine});
 * the others count as on.
 */
final class AgvnRepairCheck {
    private AgvnRepairCheck() {}

    /** True when the game's settings {@code ran} have the fix on trial in {@code state}. */
    static boolean on(Shortcut s, Properties state, Map<String, String> ran) {
        String id = AgvnRepair.trying(state);
        if (!onWine(id, AgvnWine10.current(s.container), AgvnWine11.current(s.container))) return false;
        return on(id, state.getProperty(AgvnRepair.TO, ""), ran, s.container.getDXWrapper(),
                s.container.getDXWrapperConfig(), s.container.getGraphicsDriverConfig());
    }

    /**
     * Pure: a fix that moves the game to another Wine is on only when the game runs on that Wine ({@code ten},
     * {@code eleven}). It is not when the Wine was never unpacked: no room, or a download the player put off.
     */
    static boolean onWine(String id, boolean ten, boolean eleven) {
        if (AgvnWine10Fix.ID.equals(id)) return ten || eleven;
        if (AgvnWine11Fix.ID.equals(id)) return eleven;
        return true;
    }

    /**
     * At the library, before a start: fix {@code id} needed a part that did not come (the player said "Để sau" to
     * its download, there was no network or no room). It never ran, so when it is the fix on trial it is let go
     * ({@link #letGo}): nothing is asked about it, and "Tự sửa lỗi" may offer it again.
     */
    static void notFetched(Activity a, Shortcut s, String id) {
        Properties state = AgvnGoodConfig.load(a, s);
        if (!id.equals(AgvnRepair.trying(state))) return;
        String label = letGo(state);
        AgvnGoodConfig.save(a, s, state);
        AgvnSessionLog.event("Tự sửa lỗi: " + label + " chưa chạy (chưa có thành phần nó cần), chưa tính là đã thử");
    }

    /**
     * True when settings {@code ran} have fix {@code id} set to {@code to} ("" when not known: a trial begun before
     * 0.1.34). A setting the game does not have of its own is its environment's ({@code env...}); a Windows session's
     * settings name no runner.
     */
    static boolean on(String id, String to, Map<String, String> ran, String envDx, String envDxConfig,
            String envDriver) {
        if (!onEngine(id, to, value(ran, AgvnHtmlGame.EXTRA_RUNNER, AgvnHtmlGame.RUNNER_WINE))) return false;
        String dx = value(ran, "dxwrapper", envDx);
        switch (id) {
            case "wined3d":
                return dx.equals("wined3d");
            case "dxvk-back":
                return dx.contains("dxvk");
            case "dxvk-other":
            case "dxvk-old":
            case "dxvk-arm64ec":
            case AgvnSarek.ID:
            case AgvnDxvk3.ID:
                return dx.contains("dxvk") && (to.isEmpty() || to.equals(
                        AgvnFixEdits.configValue(value(ran, "dxwrapperConfig", envDxConfig), "version", ',')));
            case "driver-other":
            case AgvnDriverFix.ID: {
                String driver = AgvnFixEdits.configValue(value(ran, "graphicsDriverConfig", envDriver), "version", ';');
                return to.isEmpty() || to.equals(driver.isEmpty() ? AgvnFixes.SYSTEM : driver);
            }
            case AgvnFexNew.FIX:
                return to.equals(ran.get(AgvnFexNew.EXTRA));
            default:
                return true;
        }
    }

    /**
     * Pure: {@code runner} runs the game, and fix {@code id} is one for it. "Chạy nhẹ" has an engine of its own for each
     * kind of game: a fix that puts the game on one ({@code to}) is on with that one alone, a fix of one engine only
     * there, and Wine's settings and "Chạy bằng Windows" only on Windows. "Cách chạy" moves the game while a fix is on
     * trial, and a "Chạy nhẹ" that could not start leaves it to Windows: each of these fixes was then asked about, and
     * counted, as if the game had run with it.
     */
    static boolean onEngine(String id, String to, String runner) {
        switch (id) {
            case "page-light": // its target is the page, not the engine
                return AgvnHtmlGame.RUNNER_HTML.equals(runner);
            case "rgss-frameskip":
                return AgvnHtmlGame.RUNNER_RGSS.equals(runner);
            case "godot-light-renderer":
                return AgvnHtmlGame.RUNNER_GODOT.equals(runner);
            case AgvnRenpyVolume.FIX:
                return AgvnHtmlGame.RUNNER_RENPY.equals(runner);
            case "run-windows":
                return !AgvnHtmlGame.isLight(runner);
            default:
                return AgvnFixes.TO_LIGHT.contains(id) ? to.isEmpty() ? AgvnHtmlGame.isLight(runner) : to.equals(runner)
                        : AgvnFixes.fits(id, runner);
        }
    }

    /** No fix on trial any more, and the one that was is not counted as tried; the report goes on. Its words. */
    static String letGo(Properties state) {
        String label = AgvnRepair.label(state);
        Set<String> tried = AgvnRepair.tried(state);
        tried.remove(AgvnRepair.trying(state));
        state.setProperty(AgvnRepair.TRIED, String.join(",", tried));
        AgvnRepair.stopTrying(state);
        return label;
    }

    /** The game ran without the fix on trial: it is let go ({@link #letGo}), in su-kien.txt too. */
    static void untry(Activity a, Shortcut s, Properties state) {
        String label = letGo(state);
        AgvnGoodConfig.save(a, s, state);
        AgvnSessionLog.event("Tự sửa lỗi: game chạy không có " + label
                + " (cài đặt của game đã đổi sau khi bật cách này), chưa tính là đã thử");
    }

    /** At the library: the fix on trial is not on the game now, so it is let go, with a word why. */
    static boolean offAtLibrary(Activity a, Shortcut s, Properties state) {
        if (on(s, state, AgvnRepair.snapshot(s))) return false;
        String label = AgvnRepair.label(state);
        untry(a, s, state);
        Toast.makeText(a, a.getString(R.string.agvn_repair_off_detail, label), Toast.LENGTH_LONG).show();
        return true;
    }

    private static String value(Map<String, String> ran, String key, String env) {
        String v = ran.get(key);
        return v != null ? v : env != null ? env : "";
    }
}
