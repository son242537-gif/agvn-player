/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.R;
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
 * unpacked a part before keeps it: nothing here is asked of it. Two files few players need, 17 MB, are parts too:
 * {@link AgvnSmallParts}.
 */
final class AgvnParts {
    private static final String TAG_LOG = "AGVN";
    /** The pre-release of this repository that holds the files; a part that changes gets a new file name there. */
    static final String TAG = "thanh-phan-1";
    static final String FOLDER = "agvn-parts";

    static final class Part {
        /** The name the player reads: the same in every language, or null and {@link #label} is its string. */
        private final String name;
        /** 0 for a part a game asks for. */
        final int label;
        /** Where it is in the APK's assets when bundled, and its name on Releases and on the phone. */
        final String asset, file;
        final long size;
        final String sha256;
        /** The downloaded file stays after it is unpacked: the part is unpacked more than once. */
        final boolean kept;

        Part(String name, String asset, long size, String sha256, boolean kept) {
            this(name, 0, asset, size, sha256, kept);
        }

        Part(int label, String asset, long size, String sha256) {
            this(null, label, asset, size, sha256, true);
        }

        private Part(String name, int label, String asset, long size, String sha256, boolean kept) {
            this.name = name;
            this.label = label;
            this.asset = asset;
            this.file = asset.substring(asset.lastIndexOf('/') + 1);
            this.size = size;
            this.sha256 = sha256;
            this.kept = kept;
        }

        String name(Context ctx) {
            return label == 0 ? name : ctx.getString(label);
        }

        /** False for a part {@link #TAG} does not hold yet (no size here): nothing may offer it. */
        boolean published() {
            return size > 0;
        }

        String url() {
            return address(file);
        }
    }

    static String address(String file) {
        return AgvnUpdateInfo.RELEASES + "download/" + TAG + "/" + file;
    }

    /** Sizes and SHA-256 as scripts/agvn/pins.txt pins them for the build (proton10_wcp_sha256, wine_mono_sha256). */
    static final Part PROTON10 = new Part("Proton 10", AgvnWine10.ASSET, 113_887_106L,
            "3f1bf93062c582912f83f3921c39ab5a9939a9cd79ae8109bbb08c9eaaafa947", false);
    /** Never bundled (scripts/agvn/pins.txt: proton11_wcp_sha256; app/agvn-wine.gradle fetches it for the upload). */
    static final Part PROTON11 = new Part("Proton 11", AgvnWine11.ASSET, 117_421_572L,
            "7b55c16da9aeb3f128023d000bb74861d28716a69e29adc3f48038b6a9968f4d", false);
    /**
     * Kept after unpacking (44 MB): Wine Mono is unpacked into each Wine a .NET game runs on, and again when the
     * app's system files are put in anew, which wipes it with them. A bundled build unpacked it again without a
     * word; without the file kept, each of those times would ask for the download again.
     */
    static final Part MONO = new Part("Wine Mono " + AgvnWineMono.VERSION, AgvnWineMono.ASSET, 43_896_120L,
            "32eff652b96390f04fb52ee695fc3a6d197b1bb616ed2df7e25119fe5700c950", true);
    /**
     * Never bundled either: Ren'Py 8.6.2, for games made with a later Ren'Py than the APK's ({@link AgvnRenpy86}).
     * Size 0 and no SHA-256 while it is not published, as in pins.txt (renpy86_part_sha256); app/agvn-renpy86.gradle
     * makes the file and says both.
     */
    static final Part RENPY86 = new Part("Ren'Py 8.6.2", "agvn/renpy-8.6.2-arm64.zip", 0L, "", false);
    /** Both kept: the music is played from its file, the other is unpacked for every new environment. */
    static final Part MUSIC = new Part(R.string.agvn_nc_part_music, "default_music.mp3", 7_920_325L,
            "b7c80dbf809f814c24f89c9b9fff3754b0f547f9fe569df39931672121b0ee92");
    static final Part PREFIX_X86_64 = new Part(R.string.agvn_nc_part_prefix,
            "proton-9.0-x86_64_container_pattern.tzst", 8_698_674L,
            "fa25987a3ba4f1b951bd1161f9a65a9450f0b72b87583fd3d9971d92c63a9608");
    /**
     * Never bundled, and not published yet: scripts/agvn/dxvk/make-dxvk-part.py makes it and prints the two values
     * missing here, to be written once {@link #TAG} holds the file (docs/agvn/hieu-nang-moi-may.md).
     */
    static final Part SAREK = new Part("DXVK Sarek 1.15", "agvn/dxvk-sarek-1.15.0.wcp", 0, "", false);
    /** A graphics driver ({@link AgvnDriverParts}), not published yet: scripts/agvn/turnip makes it and prints both values. */
    static final Part TURNIP_26_3 = new Part("Turnip 26.3.4", "agvn/turnip-26.3.4.zip", 0, "", false);
    /** The open driver for Mali ({@link AgvnDriverParts#PANVK}), not published yet: its project's file, repacked there. */
    static final Part PANVK = new Part("PanVK 1.7", "agvn/panvk-mali-1.7.0.zip", 0, "", false);
    /** The open driver for Xclipse ({@link AgvnDriverParts#RADV}), as {@link #PANVK}. */
    static final Part RADV = new Part("RADV 1.9.5", "agvn/radv-xclipse-1.9.5.zip", 0, "", false);
    /** The pair for Proton 11 ({@link AgvnDxvk3}), not published yet: made by the same script as {@link #SAREK}. */
    static final Part DXVK3 = new Part("DXVK 3.2.1", "agvn/dxvk-3.2.1.wcp", 0, "", false);
    static final Part VKD3D3 = new Part("VKD3D 3.2", "agvn/vkd3d-proton-3.2.wcp", 0, "", false);
    static final Part[] ALL = {PROTON10, PROTON11, MONO, MUSIC, PREFIX_X86_64, SAREK, RENPY86, AgvnMidiSound.PART, AgvnRuffle.PART,
            AgvnWolfWeb.PART, AgvnOnsGame.PART, AgvnGodotEngine.PART,
            AgvnNewParts.PROTON10_21, AgvnNewParts.PROTON11_21, AgvnNewParts.MONO_10_4_1, AgvnNewParts.FEXCORE_2611,
            TURNIP_26_3, PANVK, RADV, DXVK3, VKD3D3};
    /** A download not gone on with for this long gives its room back. */
    static final long STALE_MS = 7L * 24 * 60 * 60 * 1000;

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

    /** The part is unpacked where it runs from: its downloaded file gives its room back, unless it is kept. */
    static void unpacked(Context ctx, Part part) {
        File downloaded = file(ctx, part);
        if (part.kept || !downloaded.exists()) return;
        if (!downloaded.delete()) Log.w(TAG_LOG, part.file + " not deleted after unpacking");
    }

    /** As the app starts, off the main thread: what no download will go on with gives its room back. */
    static void cleanup(Context ctx) {
        for (Part p : ALL) { // a build that holds the part has no use for a downloaded one
            if (!bundled(ctx, p)) continue;
            if (file(ctx, p).delete() | partFile(ctx, p).delete()) Log.i(TAG_LOG, p.file + " freed");
        }
        cleanup(new File(ctx.getFilesDir(), FOLDER), System.currentTimeMillis());
    }

    /**
     * Pure: deletes from {@code folder} every file that is no part's, and a download left for {@link #STALE_MS}: a
     * half one nobody went on with, or a whole one that was never unpacked (no room then). A kept part stays.
     */
    static void cleanup(File folder, long now) {
        File[] files = folder.listFiles();
        if (files == null) return;
        for (File f : files) {
            Part whole = null, half = null;
            for (Part p : ALL) {
                if (f.getName().equals(p.file)) whole = p;
                if (f.getName().equals(p.file + ".part")) half = p;
            }
            boolean stale = now - f.lastModified() > STALE_MS;
            boolean stays = whole != null && (whole.kept || !stale) || half != null && !stale;
            if (!stays && f.isFile() && !f.delete()) Log.w(TAG_LOG, f + " not deleted");
        }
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
