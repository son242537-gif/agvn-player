/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Starts an RPG Maker XP/VX/VX Ace game on "Chạy nhẹ" and lays out what mkxp-z reads before it: mkxp.json, mkxp-z's
 * preload scripts (assets/agvn/mkxp-z, CC0), AGVN's, the Ruby files they need and the app's MIDI sound font, in
 * files/rgss (SRCDIR).
 */
final class AgvnRgssFiles {
    private static final String TAG = "AGVN";
    /** files/rgss: what mkxp-z reads (SRCDIR) and what it writes for the app. */
    static final String RUN_DIR = "rgss";
    /**
     * The preload scripts: mkxp-z's own (Ruby 1.8/1.9 names RGSS scripts use, mkxp names, Win32API stand-ins), then
     * AGVN's: agvn_win32.rb, agvn_win32_screen.rb and agvn_win32_ini.rb, which find win32_wrap.rb's stand-ins by any
     * spelling of a DLL's name, return 0 for the rest and answer what scripts measure of the screen and read of an
     * .ini; agvn_win32_rescue.rb, which lets a script do without its own DLL as on Windows; agvn_win32_input.rb and
     * agvn_dl.rb, for keys a script reads itself with GetKeyboardState into DL memory; agvn_text_files.rb, which reads
     * text files as Windows does ("\r\n" as "\n"); agvn_names.rb and agvn_files.rb, which open a game's file whose
     * name the phone writes otherwise; agvn_bools.rb, whose yes/no settings (Sprite#visible=...) take any value as on
     * Windows; agvn_ruby19_cvars.rb, which lets a top-level "class << X" use @@ as Ruby 1.9 did; and agvn_fps.rb,
     * which reports the frames the game runs per second (the HUD, "Tự sửa lỗi"). agvn_fast.rb ("Tua nhanh",
     * {@link AgvnFastForward}) comes before every script that wraps Graphics.update, so theirs still run each step.
     * agvn_screen.rb gives the picture and the mouse of a game that sets its own size the whole screen, and
     * agvn_scaling.rb enlarges the picture the way the player picks while the game runs ({@link AgvnRgssScaling}).
     * agvn_images.rb and its two others do the work of the DLLs scripts carry for pictures (tktk_bitmap, TRGSSX).
     */
    static final String[] PRELOAD = {"ruby_classic_wrap.rb", "agvn_ruby19.rb", "agvn_ruby19_cvars.rb", "agvn_fast.rb",
            "agvn_screen.rb", "agvn_scaling.rb", "agvn_env.rb", "mkxp_wrap.rb",
            "win32_wrap.rb", "agvn_win32.rb", "agvn_win32_screen.rb", "agvn_win32_ini.rb", "agvn_win32_text.rb",
            "agvn_win32_rescue.rb", "agvn_win32_input.rb", "agvn_win32_mouse.rb", "agvn_dl.rb", "agvn_dl_cfunc.rb",
            "agvn_images.rb", "agvn_images_tktk.rb", "agvn_images_trgssx.rb",
            "agvn_text_files.rb", "agvn_names.rb", "agvn_files.rb", "agvn_bools.rb", "agvn_fps.rb"};
    /**
     * The preload scripts for the mkxp-z with Ruby 1.8.7 or 1.9.3 ({@link AgvnRgssRuby}): Ruby 3 syntax does not load
     * there, so AGVN's are the ones in old/, written in the Ruby both read. mkxp-z's two, agvn_fast.rb,
     * agvn_screen.rb, agvn_scaling.rb, agvn_env.rb and agvn_images*.rb are shared; what makes Ruby 3 like an old Ruby is left out.
     * scripts/agvn/mkxp-z/old-ruby/test-old-preload.rb has the same list.
     */
    static final String[] PRELOAD_OLD = {"old/agvn_old.rb", "old/agvn_regexp.rb", "agvn_fast.rb", "agvn_screen.rb",
            "agvn_scaling.rb", "agvn_env.rb", "mkxp_wrap.rb", "win32_wrap.rb",
            "old/agvn_win32.rb", "old/agvn_win32_screen.rb", "old/agvn_win32_ini.rb", "old/agvn_win32_text.rb",
            "old/agvn_win32_input.rb", "old/agvn_win32_mouse.rb", "old/agvn_dl.rb", "old/agvn_dl_cfunc.rb",
            "agvn_images.rb", "agvn_images_tktk.rb", "agvn_images_trgssx.rb",
            "old/agvn_text_files.rb", "old/agvn_fps.rb"};
    /** Ruby 3.1.3's own String#unicode_normalize (Ruby License), for agvn_files.rb: mkxp-z carries no Ruby library. */
    static final String[] RUBY_LIB = {"unicode_normalize/normalize.rb", "unicode_normalize/tables.rb"};
    /**
     * agvn_files.rb's log (AGVN_RGSS_FILES_LOG): the game's files it found under the phone's spelling, and those the
     * game's folder lacks; agvn_win32.rb adds the Win32API functions that returned 0 ("Win32API giả: dll!function").
     * Its first line names the game, so "Gửi nhật ký" sends it with that game only.
     */
    static final String FILES_LOG = "tim-tep.txt";
    /** The game's own "skip frames when behind" ("Tự sửa lỗi" turns it on where the phone's tier did not). */
    static final String EXTRA_FRAME_SKIP = "agvnRgssFrameSkip";
    static final String SOUND_FONT = "soundfonts/wt_210k_G.sf2";

    private AgvnRgssFiles() {}

    /**
     * Called by AgvnHtmlGame.redirect for a shortcut set to "Chạy nhẹ" RGSS. Returns false, so the game runs in Wine,
     * when its folder moved or no longer holds an XP, VX or VX Ace game.
     */
    static boolean start(Activity activity, Intent from, Map<String, String> extras) {
        String dir = extras.get(AgvnGameImporter.EXTRA_GAME_DIR);
        File gameDir = dir != null && !dir.isEmpty() ? new File(dir) : null;
        if (!AgvnRgssGame.canRun(gameDir)) return false;
        Intent intent = new Intent(activity, AgvnRgssActivity.class);
        if (from.getExtras() != null) intent.putExtras(from.getExtras());
        intent.putExtra(AgvnRgssActivity.EXTRA_GAME_DIR, gameDir.getPath());
        intent.putExtra(AgvnRgssActivity.EXTRA_FRAME_SKIP, "1".equals(extras.get(EXTRA_FRAME_SKIP)));
        intent.putExtra(AgvnRgssActivity.EXTRA_OLD_RUBY, AgvnRgssRuby.start(activity, from, extras, gameDir));
        File driveC = driveC(activity, from);
        if (driveC != null) intent.putExtra(AgvnRgssActivity.EXTRA_DRIVE_C, driveC.getPath());
        activity.startActivity(intent);
        return true;
    }

    /** drive_c of the game's Wine container, where an RTP installed for "Chạy bằng Windows" lives; null if none. */
    private static File driveC(Activity activity, Intent from) {
        int id = from.getIntExtra("container_id", 0);
        String path = from.getStringExtra("shortcut_path");
        if (id == 0 && path != null) id = AgvnHtmlGame.containerIdIn(new File(path));
        Container container = id != 0 ? new ContainerManager(activity).getContainerById(id) : null;
        return container != null ? new File(container.getRootDir(), ".wine/drive_c") : null;
    }

    /** True when mkxp-z skips drawing a frame it is behind on: weak and mid phones, or a game "Tự sửa lỗi" set. */
    static boolean frameSkip(Context context, Shortcut shortcut) {
        return DeviceTierManager.current(context) != DeviceTier.FLAGSHIP || "1".equals(shortcut.getExtra(EXTRA_FRAME_SKIP));
    }

    /**
     * Writes everything mkxp-z needs; returns the config, or null when the files cannot be written. {@code oldRuby}:
     * for the mkxp-z with the Ruby the game's engine had ({@link AgvnRgssRuby}), which loads {@link #PRELOAD_OLD}.
     */
    static AgvnRgssConfig prepare(Context context, File gameDir, File driveC, File runDir, boolean forceFrameSkip,
                                  boolean stretch, boolean oldRuby) {
        try {
            File oldDir = new File(runDir, "old");
            if (!oldDir.isDirectory() && !oldDir.mkdirs()) throw new IOException("cannot create " + oldDir);
            List<File> preload = new ArrayList<>();
            for (String name : oldRuby ? PRELOAD_OLD : PRELOAD) {
                preload.add(copyAsset(context, "agvn/mkxp-z/" + name, new File(runDir, name), false));
            }
            for (String name : RUBY_LIB) {
                File target = new File(runDir, "ruby/" + name), dir = target.getParentFile();
                if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
                copyAsset(context, "agvn/mkxp-z/ruby/" + name, target, false);
            }
            File soundFont = copyAsset(context, SOUND_FONT, new File(runDir, new File(SOUND_FONT).getName()), true);
            soundFont = AgvnMidiSound.font(context, soundFont);
            AgvnRgssConfig config = new AgvnRgssConfig(gameDir, new File(SettingsFragment.DEFAULT_WINLATOR_PATH), driveC);
            config.stretch = stretch;
            config.scaling = new AgvnLightPrefs(context.getFilesDir()).scaling(gameDir.getAbsolutePath());
            if (oldRuby) config.ruby = AgvnRgssRuby.version(config.rgss);
            config.filesLog = new File(runDir, FILES_LOG);
            Files.write(config.filesLog.toPath(), AgvnRgssConfig.filesHeader(gameDir).getBytes(StandardCharsets.UTF_8));
            try (OutputStream out = new FileOutputStream(new File(runDir, "mkxp.json"))) {
                // weak and mid phones skip drawing a frame when they fall behind, rather than slowing the game down
                boolean frameSkip = forceFrameSkip || DeviceTierManager.current(context) != DeviceTier.FLAGSHIP;
                out.write(config.json(soundFont, preload, frameSkip).getBytes(StandardCharsets.UTF_8));
            }
            Log.i(TAG, "RGSS" + config.rgss + " game " + gameDir + ", RTP " + config.rtpDirs + ", missing " + config.missingRtp);
            return config;
        } catch (IOException e) {
            Log.e(TAG, "mkxp-z files could not be written", e);
            return null;
        }
    }

    /**
     * Copies an asset (the APK's assets cannot be read by path). The scripts are small and copied every time; the sound
     * font only when the copy there is missing or has another size.
     */
    static File copyAsset(Context context, String asset, File target, boolean keepSameSize) throws IOException {
        try (InputStream in = context.getAssets().open(asset)) {
            int size = in.available();
            if (keepSameSize && target.isFile() && size > 0 && target.length() == size) return target;
            try (OutputStream out = new FileOutputStream(target)) {
                byte[] buf = new byte[65536];
                for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            }
        }
        return target;
    }
}
