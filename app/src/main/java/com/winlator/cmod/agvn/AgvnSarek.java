/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.text.format.Formatter;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.contents.ContentProfile;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.KeyValueSet;
import com.winlator.cmod.core.TarCompressorUtils;

import java.io.File;

/**
 * "Đổi sang DXVK Sarek" in "Tự sửa lỗi": DXVK-Sarek (github.com/pythonlover02/DXVK-Sarek, zlib) goes on with DXVK
 * 1.10.3 for GPUs without Vulkan 1.3. A game that starts with 1.10.3, on every Mali and on old Adreno and PowerVR
 * phones, had nothing newer to try. By its notes, 1.14 has DXVK 2's memory pools instead of 1.10.3's blocks of 128 MB,
 * which grew over a long session, and 1.12 declares only the shader features a Mali has. No phone here has a Mali to
 * measure it on and its author takes no reports from one, so it is offered when a game ran out of RAM, was refused
 * graphics memory, crashed in the driver or stayed black, and no game gets it by itself.
 * <p>Its DLLs are a part the app downloads ({@link AgvnParts#SAREK}): the copy the APK once held (1.11.1) went out as
 * Windows Defender flagged it. The fix is not offered before that part is published.
 */
public final class AgvnSarek {
    static final String ID = "dxvk-sarek";
    /** Its package's version name (scripts/agvn/dxvk/make-dxvk-part.py), one {@link AgvnDxvkPick#isSarek} knows. */
    static final String VERSION = "1.15.0-sarek";
    /** More than its ten DLLs take unpacked. */
    private static final long UNPACKED_BYTES = 64L << 20;

    private AgvnSarek() {}

    /** Pure: whether a game that starts with DXVK {@code starts} is offered it from {@code part}. */
    static boolean offered(String starts, AgvnParts.Part part) {
        return part.published() && AgvnDxvkPick.OLD.equals(starts);
    }

    /** The button for {@code s}, or null. {@link AgvnFixApply} sets the version, {@link #prepare} brings the DLLs. */
    static AgvnFixes.Fix make(Activity a, Shortcut s) {
        String starts = AgvnDxvkPick.forLaunch(AgvnFixes.dxvkVersion(s), AgvnOpenGlCheck.driver(a, s),
                AgvnDxvkPick.systemVulkan(a));
        if (!AgvnFixes.dxvk(s) || !offered(starts, AgvnParts.SAREK)) return null;
        String size = Formatter.formatShortFileSize(a, AgvnParts.SAREK.size);
        return new AgvnFixes.Fix(ID, a.getString(R.string.agvn_nc_dxvk_sarek, AgvnParts.SAREK.name(a), size), VERSION);
    }

    /**
     * At a start: a game set to a Sarek the phone does not have would get no DXVK at all, so it gets 1.10.3. That is
     * 1.11.1-sarek, which the APK no longer holds, or this one started from outside the library before its download.
     * The game's own setting follows, so a fix on trial is not taken for on ({@link AgvnRepairCheck}).
     */
    public static void atLaunch(Shortcut s, ContentsManager contents, KeyValueSet config) {
        String version = config.get("version");
        if (!AgvnDxvkPick.isSarek(version) || contents.getProfileByEntryName("dxvk-" + version) != null) return;
        Log.w("AGVN", "DXVK " + version + " is not on this phone, using " + AgvnDxvkPick.OLD);
        config.put("version", AgvnDxvkPick.OLD);
        if (s != null && !s.getExtra("dxwrapperConfig").isEmpty()) setOld(s);
    }

    private static void setOld(Shortcut s) {
        s.putExtra("dxwrapperConfig",
                AgvnFixEdits.withConfigValue(AgvnFixes.dxvkConfig(s), "version", AgvnDxvkPick.OLD, ','));
    }

    /**
     * Before a library start (PreLaunchCheck): the DLLs for a game set to Sarek, downloaded with the player's yes and
     * installed once. When they do not come ("Để sau", no network, no room) the game goes back to 1.10.3 and is not
     * asked again at each start; the fix never ran, so "Tự sửa lỗi" may offer it again.
     */
    static void prepare(Activity a, Shortcut s, Runnable next) {
        boolean light = AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER));
        if (light || !VERSION.equals(AgvnFixes.dxvkVersion(s))) {
            next.run();
            return;
        }
        new Thread(() -> {
            boolean had = !AgvnFixes.dxvk(s) || installed(a, "dxvk-" + VERSION); // a game that draws another way needs none
            AlertDialog[] box = {null};
            if (!had) a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                box[0] = new AlertDialog.Builder(a).setMessage(R.string.installing_content).setCancelable(false).show();
            });
            boolean fetched = had || AgvnParts.SAREK.published()
                    && AgvnPartDialog.await(a, AgvnParts.SAREK, UNPACKED_BYTES);
            boolean there = had || fetched && install(a, AgvnParts.SAREK, "dxvk-", VERSION);
            a.runOnUiThread(() -> {
                try {
                    if (box[0] != null && box[0].isShowing()) box[0].dismiss();
                } catch (RuntimeException e) {
                    // its screen is gone already
                }
                if (!there) {
                    if (fetched) Toast.makeText(a, R.string.agvn_nc_dxvk_sarek_failed, Toast.LENGTH_LONG).show();
                    setOld(s);
                    s.saveData();
                    AgvnRepairCheck.notFetched(a, s, ID);
                }
                if (!a.isFinishing() && !a.isDestroyed()) next.run();
            });
        }, "AgvnSarek").start();
    }

    /** Whether the DXVK or VKD3D {@code entry} ("dxvk-1.15.0-sarek") is on this phone. */
    static boolean installed(Context ctx, String entry) {
        ContentsManager contents = new ContentsManager(ctx);
        contents.syncContents();
        return contents.getProfileByEntryName(entry) != null; // as a start looks for it
    }

    /** Unpacks the downloaded {@code part} to where ContentsManager keeps a DXVK or VKD3D the player installs. */
    static synchronized boolean install(Context ctx, AgvnParts.Part part, String type, String version) {
        ContentsManager.cleanTmpDir(ctx);
        File tmp = ContentsManager.getTmpDir(ctx);
        ContentsManager contents = new ContentsManager(ctx);
        ContentProfile profile = AgvnParts.extract(ctx, part, TarCompressorUtils.Type.XZ, tmp, null)
                ? contents.readProfile(new File(tmp, "profile.json")) : null;
        if (profile == null || !version.equals(profile.verName)) {
            Log.w("AGVN", type + version + " not installed: " + (profile == null ? "not unpacked" : profile.verName));
            ContentsManager.cleanTmpDir(ctx);
            return false;
        }
        contents.finishInstallContent(profile, new ContentsManager.OnInstallFinishedCallback() {
            @Override
            public void onFailed(ContentsManager.InstallFailedReason reason, Exception e) {
                Log.w("AGVN", type + version + " not installed: " + reason, e);
            }

            @Override
            public void onSucceed(ContentProfile p) {
                Log.i("AGVN", type + version + " installed");
            }
        });
        boolean there = installed(ctx, type + version);
        if (there) AgvnParts.unpacked(ctx, part);
        return there;
    }
}
