/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.contents.ContentProfile;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.TarCompressorUtils;

import java.io.File;
import java.util.Locale;

/**
 * FEX 2611 (GameNative's build gn-14), newer than the FEX 2601 every game runs on (DefaultVersion.FEXCORE). FEX runs a
 * game's x86 code under an arm64ec Wine. By its notes this build tries code again that FEX held for not executable
 * ({@link AgvnEmulatorNoExec}), and loads packed 32-bit DLLs that no FEX since 2508 could. It is compiled for any ARMv8
 * phone: another app's build, for newer chips, crashed on Snapdragon 680 and 888. FEX 2611 still has faults of its own
 * in some 32-bit games, so no game gets it by itself: it is a choice in the settings ({@link #versions}) and a fix of
 * "Tự sửa lỗi" for a game that crashed or froze. What to measure before new games may start with it is in
 * docs/agvn/thanh-phan-tai-khi-can.md ("FEX 2611").
 * <p>Its files are a part to download ({@link AgvnNewParts#FEXCORE_2611}), installed once, as a version the player adds
 * in the settings is. Each start then puts the files of the game's own version in place, as before
 * (GuestProgramLauncherComponent.extractEmulatorsDlls).
 */
public final class AgvnFexNew {
    static final String FIX = "fex-new";
    /** Its package's version name and code; the launcher finds an installed version by the name. */
    static final String VERSION = "2611-gn";
    static final int CODE = 14;
    /** The game's own FEX version, and what that was before the fix. */
    static final String EXTRA = "fexcoreVersion", EXTRA_BEFORE = "agvnFexBefore";
    /** More than its files take unpacked (2601's two DLLs: 18 MB; this one has two programs besides). */
    static final long UNPACKED_BYTES = 64L << 20;
    private static final AgvnParts.Part PART = AgvnNewParts.FEXCORE_2611;

    private AgvnFexNew() {}

    /**
     * Pure: FEX runs the game's code (not a 32-bit game's on WOWBox64), and the game is on an older one: a version's
     * name starts with its year and month.
     */
    static boolean applies(String now, String wineVersion, String emulator, boolean thirtyTwo) {
        boolean arm64ec = wineVersion != null && wineVersion.toLowerCase(Locale.ROOT).contains("arm64ec");
        return arm64ec && (!thirtyTwo || AgvnEmulatorNoExec.FEX.equalsIgnoreCase(emulator))
                && (now == null || now.compareTo(VERSION) < 0);
    }

    /** The button for {@code s}, or null. */
    static AgvnFixes.Fix fix(Context a, Shortcut s) {
        return AgvnNewParts.FEX && applies(s.getExtra(EXTRA, s.container.getFEXCoreVersion()),
                s.container.getWineVersion(), s.getExtra("emulator", s.container.getEmulator()),
                AgvnMedia32.thirtyTwo(AgvnEngineLogs.exe(s)))
                ? new AgvnFixes.Fix(FIX, a.getString(R.string.agvn_nc_fix_emulator_newer), VERSION) : null;
    }

    /** Sets the version; {@link #prepare} brings its files. The caller saves. */
    static void apply(Shortcut s, AgvnFixes.Fix fix) {
        String own = s.getExtra(EXTRA);
        s.putExtra(EXTRA_BEFORE, own.isEmpty() ? null : own);
        s.putExtra(EXTRA, fix.to);
    }

    /** The version the game had before {@link #apply} again, or its container's. */
    private static void putBack(Shortcut s) {
        String before = s.getExtra(EXTRA_BEFORE);
        s.putExtra(EXTRA, before.isEmpty() ? null : before);
        s.putExtra(EXTRA_BEFORE, null);
        s.saveData();
    }

    /**
     * The versions the settings offer to download, as ContentsManager reads them: {@code list}, which is null until the
     * player asks for it, with this one first once it is published.
     */
    public static String versions(String list) {
        return AgvnNewParts.FEX ? with(list) : list;
    }

    static String with(String list) {
        JsonObject own = new JsonObject();
        own.addProperty("type", AgvnEmulatorNoExec.FEX);
        own.addProperty("verName", VERSION);
        own.addProperty("verCode", CODE);
        own.addProperty("remoteUrl", PART.url());
        JsonArray all = new JsonArray();
        all.add(own);
        if (list != null) all.addAll(JsonParser.parseString(list).getAsJsonArray());
        return all.toString();
    }

    /**
     * Before a library start (PreLaunchCheck): the files for a game set to this version, downloaded with the player's
     * yes and installed once. When they do not come ("Để sau", no network, no room) the game goes back to the version
     * it had and is not asked at each start; the fix never ran, so "Tự sửa lỗi" may offer it again.
     */
    static void prepare(Activity a, Shortcut s, Runnable next) {
        if (!AgvnNewParts.FEX || AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))
                || !VERSION.equals(s.getExtra(EXTRA))) {
            next.run();
            return;
        }
        new Thread(() -> {
            boolean had = installed(a), fetched = had || AgvnPartDialog.await(a, PART, UNPACKED_BYTES);
            boolean there = had || fetched && install(a);
            a.runOnUiThread(() -> {
                if (!there) {
                    String failed = a.getString(R.string.agvn_ui_library_install_failed, "FEX " + VERSION);
                    if (fetched) Toast.makeText(a, failed, Toast.LENGTH_LONG).show();
                    putBack(s);
                    AgvnRepairCheck.notFetched(a, s, FIX);
                }
                if (!a.isFinishing() && !a.isDestroyed()) next.run();
            });
        }, "AgvnFexNew").start();
    }

    /**
     * At every start: a game set to this version without its files (started from the home screen, before the download)
     * would run on whatever FEX the last game left, and pass for one that has it ({@link AgvnRepairCheck}).
     */
    public static void atLaunch(Context ctx, Shortcut s) {
        if (!VERSION.equals(s.getExtra(EXTRA)) || installed(ctx)) return;
        Log.w("AGVN", "FEX " + VERSION + " is not on this phone, back to the version before");
        putBack(s);
    }

    /** As the launcher looks for it. */
    private static boolean installed(Context ctx) {
        ContentsManager contents = new ContentsManager(ctx);
        contents.syncContents();
        return contents.getProfileByEntryName(AgvnEmulatorNoExec.FEX + "-" + VERSION) != null;
    }

    private static synchronized boolean install(Context ctx) {
        ContentsManager.cleanTmpDir(ctx);
        File tmp = ContentsManager.getTmpDir(ctx);
        ContentsManager contents = new ContentsManager(ctx);
        ContentProfile profile = AgvnParts.extract(ctx, PART, TarCompressorUtils.Type.XZ, tmp, null)
                ? contents.readProfile(new File(tmp, ContentsManager.PROFILE_NAME)) : null;
        String name = profile != null ? ContentsManager.getEntryName(profile) : "not unpacked";
        if (!name.equals(AgvnEmulatorNoExec.FEX + "-" + VERSION + "-" + CODE)) {
            Log.w("AGVN", "FEX " + VERSION + " not installed: " + name);
            ContentsManager.cleanTmpDir(ctx);
            return false;
        }
        contents.finishInstallContent(profile, new ContentsManager.OnInstallFinishedCallback() {
            @Override
            public void onFailed(ContentsManager.InstallFailedReason reason, Exception e) {
                Log.w("AGVN", "FEX " + VERSION + " not installed: " + reason, e);
            }

            @Override
            public void onSucceed(ContentProfile p) {
                Log.i("AGVN", "FEX " + VERSION + " installed");
            }
        });
        boolean there = installed(ctx);
        if (there) AgvnParts.unpacked(ctx, PART);
        return there;
    }
}
