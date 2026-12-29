/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.StatFs;
import android.util.Log;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.contents.ContentProfile;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.TarCompressorUtils;

import org.json.JSONObject;

import java.io.File;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntConsumer;

/**
 * Proton 11, AGVN's third Wine (maintainer's decision, 02/12/2026; docs/agvn/proton-11.md). Valve's Proton 11.0-3 for
 * Android (bionic, arm64ec), built from public source by The412Banner/proton-wine (branch proton_11.0-3, release
 * build-bionic-layers-20261124-v18), who build the app's Proton 10 too. Its movie and music code (quartz,
 * winegstreamer, DirectMusic) is newer than Proton 10's.
 * <p>It is never in the APK (117 MB): a part the app downloads when a game needs it ({@link AgvnParts#PROTON11}),
 * then unpacks once (746 MB) into its own container ({@link #CONTAINER_NAME}), as Proton 10 is. It is offered to a
 * game on Proton 10 that still fails, and to one whose sound the player reports ({@link AgvnWine11Fix}); a game that
 * fails on it goes back to the Wine it came from and is not offered Proton 11 again. Worker threads.
 */
public final class AgvnWine11 {
    private static final String TAG = "AGVN";
    static final String ASSET = "agvn/proton-11.0-3-arm64ec.wcp";
    static final AgvnWineBuild BUILDS = new AgvnWineBuild("Proton-11.0-3-arm64ec-", 18, AgvnNewParts.PROTON11 ? 21 : 18);
    static final AgvnParts.Part PART = AgvnNewParts.PROTON11 ? AgvnNewParts.PROTON11_21 : AgvnParts.PROTON11;
    /** ContentsManager's name for it, a container's wineVersion: type, versionName and versionCode of its profile. */
    public static final String IDENTIFIER = BUILDS.identifier();
    static final String CONTAINER_NAME = "AGVN Proton 11" + (AgvnNewParts.PROTON11 ? " (" + BUILDS.now + ")" : "");
    /**
     * Bytes of the files kept (for the progress; build 21's are worked out from its maker's numbers, not measured), and
     * the free space it needs with a container made from it.
     */
    static final long UNPACKED_BYTES = (AgvnNewParts.PROTON11 ? 456L : 746L) << 20, NEEDED_BYTES = 1300L << 20;
    /** Shortcut extras: the id of the container the game came from, and the build it failed on and went back from. */
    static final String EXTRA_FROM = "agvnWine11From", EXTRA_NOT = "agvnNotWine11";

    private AgvnWine11() {}

    /** True when {@code c} runs Proton 11, whichever build. */
    public static boolean runs(Container c) {
        return c != null && BUILDS.of(c.getWineVersion()) > 0;
    }

    /** True when {@code c} runs the build of Proton 11 a game moves to now ({@link AgvnWineBuild}). */
    static boolean current(Container c) {
        return runs(c) && BUILDS.of(c.getWineVersion()) >= BUILDS.now;
    }

    /** True when {@code s} went back from Proton 11: it is not offered that build again. */
    static boolean failed(Shortcut s) {
        return BUILDS.failed(s.getExtra(EXTRA_NOT));
    }

    static boolean installed(Context ctx) {
        ContentsManager contents = new ContentsManager(ctx);
        contents.syncContents();
        ContentProfile p = contents.getProfileByEntryName(IDENTIFIER);
        return p != null && new File(ContentsManager.getInstallDir(ctx, p), "bin/wine").exists();
    }

    /** Unpacks Proton 11 once ({@code percent} 0-100 when not null); false when there is no room or it failed. */
    static synchronized boolean install(Context ctx, IntConsumer percent) {
        if (installed(ctx)) return true;
        long free = new StatFs(ctx.getFilesDir().getPath()).getAvailableBytes();
        if (free < NEEDED_BYTES) {
            Log.w(TAG, "Proton 11 not installed: " + (free >> 20) + " MB free, " + (NEEDED_BYTES >> 20) + " MB needed");
            return false;
        }
        ContentsManager.cleanTmpDir(ctx);
        File tmp = ContentsManager.getTmpDir(ctx);
        tmp.mkdirs();
        String root = tmp.getPath() + File.separator;
        AtomicLong done = new AtomicLong();
        AtomicInteger said = new AtomicInteger(-1);
        // the same layout as Proton 10's package, so the same files are left out (AgvnWine10.skip)
        TarCompressorUtils.Type zstd = TarCompressorUtils.Type.ZSTD;
        boolean unpacked = AgvnParts.extract(ctx, PART, zstd, tmp, (file, size) -> {
            String path = file.getPath();
            if (AgvnWine10.skip(path.startsWith(root) ? path.substring(root.length()) : path)) return null;
            int now = (int) Math.min(99, done.addAndGet(Math.max(0, size)) * 100 / UNPACKED_BYTES);
            if (percent != null && said.getAndSet(now) != now) percent.accept(now);
            return file;
        });
        ContentsManager contents = new ContentsManager(ctx);
        ContentProfile profile = unpacked ? contents.readProfile(new File(tmp, "profile.json")) : null;
        String name = profile != null ? ContentsManager.getEntryName(profile) : null;
        if (!IDENTIFIER.equals(name)) {
            Log.w(TAG, "Proton 11 not installed: " + (unpacked ? "profile " + name : "not unpacked"));
            ContentsManager.cleanTmpDir(ctx);
            return false;
        }
        contents.finishInstallContent(profile, new ContentsManager.OnInstallFinishedCallback() {
            @Override
            public void onFailed(ContentsManager.InstallFailedReason reason, Exception e) {
                Log.w(TAG, "Proton 11 not installed: " + reason, e);
            }

            @Override
            public void onSucceed(ContentProfile p) {
                Log.i(TAG, "Proton 11 installed");
            }
        });
        if (percent != null) percent.accept(100);
        boolean there = installed(ctx);
        if (there) AgvnParts.unpacked(ctx, PART);
        return there;
    }

    /**
     * Off the main thread, before {@link #container}: Proton 11 is unpacked already, or its package is on the phone,
     * or is downloaded now with the player's yes ({@link AgvnPartDialog}). False when the player said later or the
     * download failed, which the box has told them.
     */
    static boolean fetched(android.app.Activity asker) {
        return find(new ContainerManager(asker).getContainers()) != null || installed(asker)
                || AgvnPartDialog.await(asker, PART, NEEDED_BYTES);
    }

    /** Proton 11's container: the one made before, else a new one like the first container; null when it cannot be. */
    static synchronized Container container(Context ctx, IntConsumer percent) {
        Container made = find(new ContainerManager(ctx).getContainers());
        if (made != null) return made;
        if (!install(ctx, percent)) return null;
        try {
            ContentsManager contents = new ContentsManager(ctx);
            contents.syncContents();
            JSONObject data = AgvnFirstContainer.data(ctx, contents, 0);
            data.put("name", CONTAINER_NAME);
            data.put("wineVersion", IDENTIFIER);
            Container c = new ContainerManager(ctx).createContainerNow(data, contents);
            Log.i(TAG, "Proton 11 container " + (c != null ? String.valueOf(c.id) : "not made"));
            return c;
        } catch (Exception e) {
            Log.w(TAG, "Proton 11 container not made", e);
            return null;
        }
    }

    /** The first container with the Proton 11 a game moves to, or null. */
    static Container find(List<Container> containers) {
        for (Container c : containers) if (current(c)) return c;
        return null;
    }
}
