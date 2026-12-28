/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.format.Formatter;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.contents.AdrenotoolsManager;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.OnExtractFileListener;
import com.winlator.cmod.core.TarCompressorUtils;
import com.winlator.cmod.xenvironment.ImageFs;
import com.winlator.cmod.xenvironment.ImageFsInstaller;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

/**
 * {@link AgvnSystemInstall} on the phone: the packages in the APK and the room they take, what the player reads when it
 * stops, and cai-dat.txt, which "Gửi nhật ký" sends.
 */
final class AgvnSystemSetup extends AgvnSystemInstall {
    /** Under files/: each install, its free room, its parts and how it ended. */
    static final String LOG = "agvn/cai-dat.txt";
    private static final long MB = 1_000_000L, LOG_BYTES = 64 << 10;
    /**
     * The two big packages, packed and as they lie on the phone (4 KB blocks), measured with 7-Zip on those of
     * scripts/agvn/pins.txt. AgvnSystemPackageTest fails when a package is changed and its numbers here are not.
     */
    static final long SYSTEM_PACKED = 193_425_249L, PROTON_PACKED = 73_570_637L;
    private static final long SYSTEM = 893 * MB, PROTON = 516 * MB;
    /** The first environment: its Windows folder with a copy of Proton's DLLs. */
    private static final long ENVIRONMENT = 545 * MB;
    /** Left free: a game's first start unpacks DXVK, fonts and the like, and Android itself stumbles on a full phone. */
    private static final long SPARE = 200 * MB;

    private final Context ctx;
    private final IntConsumer progress;
    private int shown = -1;

    /** {@code progress} gets 0 to 100, on the installing thread: under 75 the system, under 88 Proton, then drivers. */
    AgvnSystemSetup(Context ctx, IntConsumer progress) {
        super(ImageFsInstaller.LATEST_VERSION, boot(ctx), packages(ctx));
        this.ctx = ctx;
        this.progress = progress;
    }

    /** Which start of the phone this is; where Android does not count them, never the one before. */
    private static String boot(Context ctx) {
        return String.valueOf(Settings.Global.getInt(ctx.getContentResolver(), Settings.Global.BOOT_COUNT, (int) SystemClock.elapsedRealtime()));
    }

    private static List<AgvnSystemPart> packages(Context ctx) {
        File root = ImageFs.find(ctx).getRootDir();
        List<AgvnSystemPart> parts = new ArrayList<>();
        long size = FileUtils.getSize(ctx, "imagefs.tar.zst");
        parts.add(AgvnSystemPart.system("imagefs.tar.zst", root, size, size * SYSTEM / SYSTEM_PACKED));
        for (String version : ctx.getResources().getStringArray(R.array.wine_entries)) {
            size = FileUtils.getSize(ctx, version + ".tar.zst");
            parts.add(AgvnSystemPart.in(new File(root, "opt/" + version), version + ".tar.zst", size, size * PROTON / PROTON_PACKED));
        }
        AdrenotoolsManager drivers = new AdrenotoolsManager(ctx);
        for (String id : ctx.getResources().getStringArray(R.array.wrapper_graphics_driver_version_entries)) {
            if (id.equalsIgnoreCase("System") || !drivers.isFromResources(id)) continue;
            size = FileUtils.getSize(ctx, drivers.getAssetPath(id));
            parts.add(AgvnSystemPart.in(new File(ctx.getFilesDir(), "contents/adrenotools/" + id), drivers.getAssetPath(id), size, size * 4));
        }
        return parts;
    }

    /** {@link #run} with the room the first environment takes, when there is none yet; every install goes to the log. */
    Failure install(boolean again) {
        log(ctx, "cài bộ chạy game" + (again ? " lại từ đầu" : "") + ", app " + AgvnUpdater.installedName(ctx) + ", trống " + mb(free()));
        Failure f = run(again, SPARE + (AgvnFirstRun.hasContainer(ctx) ? 0 : ENVIRONMENT));
        log(ctx, f == null ? "xong" : "dừng ở " + f.asset + ": " + f.problem + ", cần " + mb(f.need) + ", trống " + mb(f.free) + " " + f.detail);
        return f;
    }

    /** Null when there is room for the first environment, else what it needs. */
    static Failure environmentRoom(Context ctx) {
        long free = ctx.getFilesDir().getUsableSpace(), need = ENVIRONMENT + SPARE / 2;
        if (free >= need) return null;
        log(ctx, "tạo môi trường: cần " + mb(need) + ", trống " + mb(free));
        return new Failure(Problem.NO_SPACE, null, need, free, "");
    }

    /** What the player reads. */
    static String sentence(Context ctx, Failure f) {
        if (f.problem == Problem.NO_SPACE)
            return ctx.getString(R.string.agvn_nc_setup_no_space, Formatter.formatShortFileSize(ctx, f.need), Formatter.formatShortFileSize(ctx, f.free));
        return ctx.getString(f.problem == Problem.DAMAGED ? R.string.agvn_nc_setup_damaged : R.string.agvn_nc_setup_other);
    }

    @Override
    long free() {
        return ctx.getFilesDir().getUsableSpace(); // the root itself is not there on a first start
    }

    @Override
    void unpack(AgvnSystemPart part, OnExtractFileListener each) throws IOException {
        long start = System.currentTimeMillis();
        TarCompressorUtils.unpack(TarCompressorUtils.Type.ZSTD, ctx.getAssets().open(part.asset), part.folder, each);
        sync();
        log(ctx, "đã bung " + part.asset + (cutOff ? " (cài tiếp)" : "") + ", " + (System.currentTimeMillis() - start) / 1000 + " giây");
    }

    /** Waits until the storage has all that was written: a phone that went off just now would keep empty files of it. */
    private static void sync() {
        try {
            new ProcessBuilder("sync").start().waitFor(30, TimeUnit.SECONDS);
        } catch (IOException e) {
            Log.w("AGVN", "no sync", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    void progress(AgvnSystemPart part, int percent) {
        boolean system = part == parts.get(0), driver = part.asset.startsWith("graphics_driver/");
        int now = system ? percent * 75 / 100 : driver ? 88 + percent * 8 / 100 : 75 + percent * 13 / 100;
        if (now <= shown) return;
        shown = now;
        progress.accept(now);
    }

    @Override
    void replacing() {
        SettingsFragment.resetEmulatorsVersion(ctx);
    }

    @Override
    void replaced() {
        ImageFs image = ImageFs.find(ctx);
        FileUtils.symlink("libSDL2-2.0.so", new File(image.getLibDir(), "libSDL2-2.0.so.0").getAbsolutePath());
        for (Container container : new ContainerManager(ctx).getContainers()) { // each takes the new system's files at its next start
            container.putExtra("imgVersion", null);
            container.saveData();
        }
        // "Gửi nhật ký" asks whether Turnip opens the GPU: asked before its files were there, the no was kept for good
        DriverSafety.forgetProbes(ctx);
    }

    /** Adds a line to {@link #LOG}, and to logcat. */
    static void log(Context ctx, String line) {
        Log.i("AGVN", "setup: " + line);
        File file = new File(ctx.getFilesDir(), LOG);
        file.getParentFile().mkdirs();
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(new Date());
        try (OutputStream out = new FileOutputStream(file, file.length() < LOG_BYTES)) {
            out.write((time + " " + line + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Log.w("AGVN", "cai-dat.txt not written", e);
        }
    }

    private static String mb(long bytes) {
        return bytes / MB + " MB";
    }
}
