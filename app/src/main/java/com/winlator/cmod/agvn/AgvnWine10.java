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
import java.util.regex.Pattern;

/**
 * Proton 10, AGVN's second Wine (app/agvn-wine.gradle). Proton 9's mfplat drops the codec data of a movie's video type,
 * so a WMV3 movie never plays and the game waits for ever (KiriKiri ticket, 06/10); Proton 10 plays it. New games go
 * to Proton 9 ({@link #forImport}); a game on Proton 9 whose movie does not play moves over ({@link AgvnMovieWatch}),
 * and one that fails on Proton 10 can go back ("Tự sửa lỗi": wine-old). Wine belongs to a
 * container, so Proton 10 has its own ({@link #CONTAINER_NAME}), made once like the first one. The bundled package is
 * unpacked once, as the player's .wcp would be (ContentsManager), without its build files (.a) and the libraries in
 * lib/, which nothing here loads: AGVN draws through X11 and lib/ is not on the library path. Worker threads.
 */
public final class AgvnWine10 {
    private static final String TAG = "AGVN";
    static final String ASSET = "agvn/proton-10.0-4-arm64ec.wcp";
    static final AgvnWineBuild BUILDS = new AgvnWineBuild("Proton-10.0-4-arm64ec-", 9, AgvnNewParts.PROTON10 ? 21 : 9);
    static final AgvnParts.Part PART = AgvnNewParts.PROTON10 ? AgvnNewParts.PROTON10_21 : AgvnParts.PROTON10;
    /** ContentsManager's name for it and a container's wineVersion: type, versionName and versionCode of its profile. */
    public static final String IDENTIFIER = BUILDS.identifier();
    static final String CONTAINER_NAME = "AGVN Proton 10" + (AgvnNewParts.PROTON10 ? " (" + BUILDS.now + ")" : "");
    /** Shortcut extra: the id of the container the game came from. */
    static final String EXTRA_FROM = "agvnWine10From";
    /** Bytes of the files kept (for the progress), and the free space it needs with a container made from it. */
    static final long UNPACKED_BYTES = 394L << 20, NEEDED_BYTES = 900L << 20;
    /** Files of the package left out: Windows import libraries, lib/'s Wayland and Mesa libraries, their Vulkan ICDs. */
    private static final Pattern SKIP = Pattern.compile("(?:\\./)?(?:lib/wine/[^/]+/[^/]+\\.a|lib/[^/]+\\.so(?:\\.\\d+)*|share/vulkan/.*)");
    /**
     * FFmpeg's decoders of WMA sound (a WMV movie's, an XAudio2 game's) before any other, in GStreamer's
     * GST_PLUGIN_FEATURE_RANK. Proton 10 and 11 ask Steam's "Proton audio converter" first, whose rank is one above
     * theirs: it only plays what Steam has converted, so it cannot start here, and Wine's own WMA decoder (wmadmod)
     * tries no other. Proton 9 leaves the converter out at the launcher's PROTON_AUDIO_CONVERT=0, which the newer ones
     * do not read. GameNative found it (392edaa, 18/12/2026).
     */
    public static final String WMA_RANKS = "avdec_wmav1:PRIMARY,avdec_wmav2:PRIMARY,avdec_wmapro:PRIMARY,"
            + "avdec_wmalossless:PRIMARY,avdec_wmavoice:PRIMARY";

    private AgvnWine10() {}

    /** True when {@code entry}, a path in the package, is left out. */
    static boolean skip(String entry) {
        return SKIP.matcher(entry).matches();
    }

    /** True when {@code c} runs Proton 10, whichever build. */
    public static boolean runs(Container c) {
        return c != null && BUILDS.of(c.getWineVersion()) > 0;
    }

    /** True when {@code c} runs the build of Proton 10 a game moves to now ({@link AgvnWineBuild}). */
    static boolean current(Container c) {
        return runs(c) && BUILDS.of(c.getWineVersion()) >= BUILDS.now;
    }

    /** True when {@code s} went back from Proton 10: it is not offered that build again. */
    static boolean failed(Shortcut s) {
        return BUILDS.failed(s.getExtra(AgvnGameMove.EXTRA_NOT_TEN));
    }

    /**
     * True when Wine runs every game in English there, whatever its LC_ALL: Proton 10 before build 16 reads LC_ALL only
     * where libc has no locale, and Android's always answers "C.UTF-8" (proton-wine 987718161). A Japanese or Chinese game
     * from before Unicode then shows strange letters.
     */
    static boolean ignoresLanguage(String wineVersion) {
        int build = BUILDS.of(wineVersion);
        return build > 0 && build < 16;
    }

    /** True when {@code c} runs a Wine newer than the first one: Proton 10, or Proton 11 ({@link AgvnWine11}). */
    public static boolean newer(Container c) {
        return runs(c) || AgvnWine11.runs(c);
    }

    static boolean installed(Context ctx) {
        ContentsManager contents = new ContentsManager(ctx);
        contents.syncContents();
        ContentProfile p = contents.getProfileByEntryName(IDENTIFIER);
        return p != null && new File(ContentsManager.getInstallDir(ctx, p), "bin/wine").exists();
    }

    /** Unpacks Proton 10 once (about a minute; {@code percent} 0-100 when not null); false when there is no room or it failed. */
    static synchronized boolean install(Context ctx, IntConsumer percent) {
        if (installed(ctx)) return true;
        long free = new StatFs(ctx.getFilesDir().getPath()).getAvailableBytes();
        if (free < NEEDED_BYTES) {
            Log.w(TAG, "Proton 10 not installed: " + (free >> 20) + " MB free, " + (NEEDED_BYTES >> 20) + " MB needed");
            return false;
        }
        ContentsManager.cleanTmpDir(ctx);
        File tmp = ContentsManager.getTmpDir(ctx);
        tmp.mkdirs();
        String root = tmp.getPath() + File.separator;
        AtomicLong done = new AtomicLong();
        AtomicInteger said = new AtomicInteger(-1);
        TarCompressorUtils.Type zstd = TarCompressorUtils.Type.ZSTD;
        boolean unpacked = AgvnParts.extract(ctx, PART, zstd, tmp, (file, size) -> {
            String path = file.getPath();
            if (skip(path.startsWith(root) ? path.substring(root.length()) : path)) return null;
            int now = (int) Math.min(99, done.addAndGet(Math.max(0, size)) * 100 / UNPACKED_BYTES);
            if (percent != null && said.getAndSet(now) != now) percent.accept(now);
            return file;
        });
        ContentsManager contents = new ContentsManager(ctx);
        ContentProfile profile = unpacked ? contents.readProfile(new File(tmp, "profile.json")) : null;
        if (profile == null || !IDENTIFIER.equals(ContentsManager.getEntryName(profile))) {
            Log.w(TAG, "Proton 10 not installed: " + (unpacked ? "profile " + (profile != null ? ContentsManager.getEntryName(profile) : null) : "not unpacked"));
            ContentsManager.cleanTmpDir(ctx);
            return false;
        }
        contents.finishInstallContent(profile, new ContentsManager.OnInstallFinishedCallback() {
            @Override
            public void onFailed(ContentsManager.InstallFailedReason reason, Exception e) {
                Log.w(TAG, "Proton 10 not installed: " + reason, e);
            }

            @Override
            public void onSucceed(ContentProfile p) {
                Log.i(TAG, "Proton 10 installed");
            }
        });
        if (percent != null) percent.accept(100);
        boolean there = installed(ctx);
        if (there) AgvnParts.unpacked(ctx, PART);
        return there;
    }

    /**
     * Off the main thread, before {@link #container}: Proton 10 is unpacked already, or its package is there to
     * unpack: in the APK, downloaded before, or downloaded now with the player's yes ({@link AgvnPartDialog}). False
     * when the player said later or the download failed, which the box has told them.
     */
    static boolean fetched(android.app.Activity asker) {
        return find(new ContainerManager(asker).getContainers(), true) != null || installed(asker)
                || AgvnPartDialog.await(asker, PART, NEEDED_BYTES);
    }

    /** Proton 10's container: the one made before, else a new one like the first container; null when it cannot be. */
    static synchronized Container container(Context ctx, IntConsumer percent) {
        Container made = find(new ContainerManager(ctx).getContainers(), true);
        if (made != null) return made;
        if (!install(ctx, percent)) return null;
        try {
            ContentsManager contents = new ContentsManager(ctx);
            contents.syncContents();
            JSONObject data = AgvnFirstContainer.data(ctx, contents, 0);
            data.put("name", CONTAINER_NAME);
            data.put("wineVersion", IDENTIFIER);
            Container c = new ContainerManager(ctx).createContainerNow(data, contents);
            Log.i(TAG, "Proton 10 container " + (c != null ? String.valueOf(c.id) : "not made"));
            return c;
        } catch (Exception e) {
            Log.w(TAG, "Proton 10 container not made", e);
            return null;
        }
    }

    /** The first container with the Proton 10 a game moves to ({@code ten}), or with neither newer Wine; or null. */
    static Container find(List<Container> containers, boolean ten) {
        for (Container c : containers) if (ten ? current(c) : !newer(c)) return c;
        return null;
    }

    /**
     * The container a game being added goes to: Proton 9's, the maintainer's default since 15/10/2026 (0.1.45). Proton
     * 10 is offered to a game when its problem shows: a movie Proton 9 cannot play ({@link AgvnMovieWatch}). Proton 10's
     * only when no container has another Wine; null when there is no container.
     */
    static Container forImport(Context ctx) {
        List<Container> all = new ContainerManager(ctx).getContainers();
        Container nine = find(all, false);
        return nine != null ? nine : all.isEmpty() ? null : all.get(0);
    }
}
