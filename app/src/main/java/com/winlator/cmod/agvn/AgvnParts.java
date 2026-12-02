/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.core.OnExtractFileListener;
import com.winlator.cmod.core.TarCompressorUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The parts of the app only some games need, which a build may leave out of the APK (maintainer's decision,
 * 01/12/2026, C1): Proton 10 (a game whose movie Proton 9 cannot play) and Wine Mono (a .NET game), 150 MB of the
 * APK's 718 that every player downloaded with every update. A build made with AGVN_OPTIONAL_PARTS=download leaves
 * them out; the app then downloads one when a game needs it and the player says yes ({@link AgvnPartDialog}), only
 * from this repository's GitHub Releases (the pre-release {@link #TAG}), and checks its size and SHA-256 before
 * anything is unpacked. A build that bundles them (the default) never asks and never downloads. A phone that
 * unpacked a part before keeps it: nothing here is asked of it.
 */
final class AgvnParts {
    private static final String TAG_LOG = "AGVN";
    /** The pre-release of this repository that holds the files; a part that changes gets a new tag. */
    static final String TAG = "thanh-phan-1";
    static final String FOLDER = "agvn-parts";

    static final class Part {
        /** The name the player reads. */
        final String name;
        /** Where it is in the APK's assets when bundled, and its name on Releases and on the phone. */
        final String asset, file;
        final long size;
        final String sha256;

        Part(String name, String asset, long size, String sha256) {
            this.name = name;
            this.asset = asset;
            this.file = asset.substring(asset.lastIndexOf('/') + 1);
            this.size = size;
            this.sha256 = sha256;
        }

        String url() {
            return AgvnUpdateInfo.RELEASES + "download/" + TAG + "/" + file;
        }
    }

    /** Sizes and SHA-256 as scripts/agvn/pins.txt pins them for the build (proton10_wcp_sha256, wine_mono_sha256). */
    static final Part PROTON10 = new Part("Proton 10", AgvnWine10.ASSET, 113_887_106L,
            "3f1bf93062c582912f83f3921c39ab5a9939a9cd79ae8109bbb08c9eaaafa947");
    /** Never bundled (scripts/agvn/pins.txt: proton11_wcp_sha256; app/agvn-wine.gradle fetches it for the upload). */
    static final Part PROTON11 = new Part("Proton 11", AgvnWine11.ASSET, 117_421_572L,
            "7b55c16da9aeb3f128023d000bb74861d28716a69e29adc3f48038b6a9968f4d");
    static final Part MONO = new Part("Wine Mono " + AgvnWineMono.VERSION, AgvnWineMono.ASSET, 43_896_120L,
            "32eff652b96390f04fb52ee695fc3a6d197b1bb616ed2df7e25119fe5700c950");

    private AgvnParts() {}

    /** True when this APK holds the part. */
    static boolean bundled(Context ctx, Part part) {
        try (InputStream in = ctx.getAssets().open(part.asset)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** The downloaded part: there only once it is whole and checked. */
    static File file(Context ctx, Part part) {
        return new File(new File(ctx.getFilesDir(), FOLDER), part.file);
    }

    static File partFile(Context ctx, Part part) {
        return new File(new File(ctx.getFilesDir(), FOLDER), part.file + ".part");
    }

    /** True when the part can be unpacked now: bundled, or downloaded and checked. */
    static boolean ready(Context ctx, Part part) {
        return file(ctx, part).length() == part.size || bundled(ctx, part);
    }

    /** Unpacks the part into {@code destination}, from the APK or from its downloaded file. */
    static boolean extract(Context ctx, Part part, TarCompressorUtils.Type type, File destination,
            OnExtractFileListener listener) {
        File downloaded = file(ctx, part);
        if (downloaded.length() == part.size && !bundled(ctx, part)) {
            return TarCompressorUtils.extract(type, downloaded, destination, listener);
        }
        return TarCompressorUtils.extract(type, ctx, part.asset, destination, listener);
    }

    /** The part is unpacked where it runs from: its downloaded file gives its room back. */
    static void unpacked(Context ctx, Part part) {
        File downloaded = file(ctx, part);
        if (downloaded.exists() && !downloaded.delete()) Log.w(TAG_LOG, part.file + " not deleted after unpacking");
    }

    /**
     * Downloads and checks the part (off the main thread). Throws {@link AgvnPartFetch.Stopped} when cancelled,
     * {@link AgvnPartFetch.Refused} for the host's no (status 0: the bytes were not the part's, and are deleted),
     * another IOException when the network or the storage failed; what was downloaded then stays to go on with.
     */
    static void download(Context ctx, Part part, AgvnPartFetch.Progress progress, AtomicBoolean cancel)
            throws IOException {
        File whole = file(ctx, part), half = partFile(ctx, part);
        File folder = whole.getParentFile();
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("no folder for the part");
        if (whole.exists() && whole.length() != part.size) whole.delete();
        if (whole.length() == part.size) return;
        AgvnPartFetch.download(part.url(), part.size, half, progress, cancel);
        if (!AgvnPartFetch.verify(half, part.size, part.sha256, cancel)) {
            half.delete();
            throw new AgvnPartFetch.Refused(0);
        }
        if (!half.renameTo(whole)) throw new IOException("the part could not be renamed");
        Log.i(TAG_LOG, part.file + " downloaded and checked");
    }
}
