/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.contents.AdrenotoolsManager;
import com.winlator.cmod.contents.ContentProfile;
import com.winlator.cmod.contents.ContentsManager;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * The parts a Windows game last ran well with, and the way back to them in one tap. In the middle of December 2026 some
 * OPPO and OnePlus phones opened no game any more after an update. The app kept each game's good settings
 * ({@link AgvnGoodConfig}), but not what the start made of them (the driver that opened the GPU, the DXVK it could
 * run), nor which app that was, so it did not see that an update had come between. Now each start leaves its parts in
 * the game's state, and a good run makes them the good ones.
 *
 * <p>Two starts without a picture since the app was updated, and a part that is another one than in the good run but
 * still on the phone: "Tự sửa lỗi" offers "Chạy như trước" first, which puts those parts' versions on the game. It does
 * not bring back what the update replaced inside the app, as on those phones: that takes a new version of the app
 * (docs/agvn/cap-nhat-ung-dung.md). The session's events name both sets, for the log a player sends. Pure Java but
 * what takes a Context or a Shortcut.
 */
public final class AgvnGoodParts {
    static final String FIX = "run-as-before", PROBLEM = "parts-changed";
    static final String DRIVER = "driver", DXVK = "DXVK", FEX = "FEX", BOX64 = "Box64";
    private static final String NOW = "parts.now.", GOOD = "parts.good.", APP = "app", STARTS = "parts.starts";
    static final int TWICE = 2;
    /** The running game has shown a picture, which is written down once. */
    private static volatile boolean shown;

    private AgvnGoodParts() {}

    /** A start has settled its {@code driver} and its {@code dxvk} ("" without DXVK). Never throws. */
    public static void launched(Context ctx, Shortcut s, String driver, String dxvk) {
        shown = false;
        if (s == null) return;
        try {
            Map<String, String> parts = new LinkedHashMap<>();
            parts.put(DRIVER, driver);
            parts.put(DXVK, dxvk);
            parts.put(FEX, s.getExtra("fexcoreVersion", s.container.getFEXCoreVersion()));
            parts.put(BOX64, s.getExtra("box64Version", s.container.getBox64Version()));
            Properties state = AgvnGoodConfig.load(ctx, s);
            begins(state, parts, AgvnUpdater.installedCode(ctx));
            AgvnGoodConfig.save(ctx, s, state);
            if (dark(state)) AgvnSystemFiles.look(ctx, s);
            if (updated(state)) AgvnSessionLog.event("Lần mở thứ " + state.getProperty(STARTS) + " từ khi cập nhật app, các lần"
                    + " trước chưa lên hình. Lần cuối chạy tốt: " + told(state, GOOD) + ". Lần này: " + told(state, NOW));
        } catch (RuntimeException e) {
            android.util.Log.w("AGVN", "parts of the start not kept", e);
        }
    }

    /** {@link AgvnSlowWatch} polled the game: with a picture of its own up, the starts counted are forgotten. */
    static void polled(Context ctx, Shortcut s) {
        if (shown || !AgvnSessionTrack.started() || AgvnBlackScreen.blank()) return;
        shown = true;
        Properties state = AgvnGoodConfig.load(ctx, s);
        if (state.remove(STARTS) != null) AgvnGoodConfig.save(ctx, s, state);
    }

    /** One more start, with {@code parts} on the app of version {@code app}; another app begins the count anew. */
    static void begins(Properties state, Map<String, String> parts, long app) {
        boolean same = String.valueOf(app).equals(state.getProperty(NOW + APP));
        state.setProperty(STARTS, String.valueOf(same ? Integer.parseInt(state.getProperty(STARTS, "0")) + 1 : 1));
        state.setProperty(NOW + APP, String.valueOf(app));
        for (Map.Entry<String, String> e : parts.entrySet()) state.setProperty(NOW + e.getKey(), e.getValue() == null ? "" : e.getValue());
    }

    /** The game ran well ({@link AgvnGoodConfig#setGood}): with the parts of its last start. */
    static void good(Properties state) {
        for (String part : new String[]{APP, DRIVER, DXVK, FEX, BOX64}) {
            String now = state.getProperty(NOW + part);
            if (now != null) state.setProperty(GOOD + part, now);
        }
        state.remove(STARTS);
    }

    /** This start and the one before it, at least, have shown no picture. */
    static boolean dark(Properties state) {
        return Integer.parseInt(state.getProperty(STARTS, "0")) >= TWICE;
    }

    /** The game ran well with an app before this one, and has shown nothing in {@link #TWICE} starts since. */
    static boolean updated(Properties state) {
        String good = state.getProperty(GOOD + APP);
        return good != null && !good.equals(state.getProperty(NOW + APP)) && dark(state);
    }

    /** The parts of the good run that are others now, once {@link #updated}; none else. */
    static Map<String, String> before(Properties state) {
        if (!updated(state)) return Collections.emptyMap();
        Map<String, String> before = new LinkedHashMap<>();
        for (String part : new String[]{DRIVER, DXVK, FEX, BOX64}) {
            String good = state.getProperty(GOOD + part, ""), now = state.getProperty(NOW + part, "");
            if (!good.isEmpty() && !now.isEmpty() && !good.equals(now)) before.put(part, good);
        }
        return before;
    }

    /** "Chạy như trước" for {@code s}, or null: nothing to go back to, or not on the phone any more. */
    static AgvnFixes.Fix fix(Context ctx, Shortcut s, Properties state) {
        Map<String, String> before = before(state);
        if (before.isEmpty()) return null;
        ContentsManager contents = new ContentsManager(ctx);
        contents.syncContents();
        AdrenotoolsManager drivers = new AdrenotoolsManager(ctx);
        String was = before.get(DRIVER);
        boolean there = was != null && (AgvnFixes.SYSTEM.equalsIgnoreCase(was) || drivers.isFromResources(was)
                || drivers.enumarateInstalledDrivers().contains(was)) && DriverSafety.isUsable(ctx, was);
        if (!there) before.remove(DRIVER);
        String driver = there ? was : state.getProperty(NOW + DRIVER, "");
        // not a DXVK the start trades back for the one it runs now
        if (before.containsKey(DXVK) && (!has(ctx, contents, "dxvk-" + before.get(DXVK), "dxwrapper/dxvk-" + before.get(DXVK))
                || AgvnDxvkPick.sameAtStart(state.getProperty(NOW + DXVK), before.get(DXVK), driver, AgvnDxvkPick.systemVulkan(ctx))))
            before.remove(DXVK);
        if (before.containsKey(FEX) && !has(ctx, contents, ContentProfile.ContentType.CONTENT_TYPE_FEXCORE + "-" + before.get(FEX),
                "fexcore/fexcore-" + before.get(FEX))) before.remove(FEX);
        boolean arm64ec = s.container.getWineVersion().contains("arm64ec");
        ContentProfile.ContentType box = arm64ec ? ContentProfile.ContentType.CONTENT_TYPE_WOWBOX64
                : ContentProfile.ContentType.CONTENT_TYPE_BOX64;
        if (before.containsKey(BOX64) && !has(ctx, contents, box + "-" + before.get(BOX64),
                (arm64ec ? "wowbox64/wowbox64-" : "box64/box64-") + before.get(BOX64))) before.remove(BOX64);
        return before.isEmpty() ? null : new AgvnFixes.Fix(FIX, ctx.getString(R.string.agvn_nc_fix_as_before), written(before));
    }

    /** The app holds {@code asset}, or the player installed the part ({@code entry}). */
    private static boolean has(Context ctx, ContentsManager contents, String entry, String asset) {
        if (contents.getProfileByEntryName(entry) != null) return true;
        try {
            ctx.getAssets().open(asset + ".tzst").close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * {@link #fix} on the game; the caller saves. Its next start tries this alone, not also the one without "Tra tệp
     * nhanh" that two starts that did not come up bring ({@link AgvnSafeStart}).
     */
    static void apply(Shortcut s, AgvnFixes.Fix fix) {
        for (Map.Entry<String, String> e : read(fix.to).entrySet()) {
            String to = e.getValue();
            switch (e.getKey()) {
                case DRIVER: s.putExtra("graphicsDriverConfig", AgvnFixEdits.withConfigValue(AgvnFixes.driverConfig(s), "version", to, ';')); break;
                case DXVK: s.putExtra("dxwrapperConfig", AgvnFixEdits.withConfigValue(AgvnFixes.dxvkConfig(s), "version", to, ',')); break;
                case FEX: s.putExtra("fexcoreVersion", to); break;
                default: s.putExtra("box64Version", to);
            }
        }
        if (AgvnSafeStart.trial(s.getExtra(AgvnSafeStart.EXTRA_STATE))) return; // that one is on: it ends first
        s.putExtra(AgvnSafeStart.EXTRA_MISSES, null);
        s.putExtra(AgvnSafeStart.EXTRA_PENDING, null);
    }

    /** The problem of a game that only shows nothing since the update, when there is a way back; null else. */
    static AgvnProblemCatalog.Finding finding(Context ctx, Shortcut s, Properties state) {
        if (AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER)) || !AgvnRepair.trying(state).isEmpty()
                || AgvnFailedFix.untried(state, fix(ctx, s, state), AgvnUpdater.installedCode(ctx)) == null) return null;
        return AgvnDoctor.catalog(ctx).finding(PROBLEM, Collections.emptyMap());
    }

    static String written(Map<String, String> parts) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : parts.entrySet()) sb.append(sb.length() > 0 ? "\n" : "").append(e.getKey()).append('=').append(e.getValue());
        return sb.toString();
    }

    static Map<String, String> read(String written) {
        Map<String, String> parts = new LinkedHashMap<>();
        for (String line : written.split("\n")) parts.put(line.substring(0, line.indexOf('=')), line.substring(line.indexOf('=') + 1));
        return parts;
    }

    private static String told(Properties state, String set) {
        return "app mã " + state.getProperty(set + APP) + ", " + DRIVER + " " + state.getProperty(set + DRIVER) + ", " + DXVK + " "
                + state.getProperty(set + DXVK) + ", " + FEX + " " + state.getProperty(set + FEX) + ", " + BOX64 + " "
                + state.getProperty(set + BOX64);
    }
}
