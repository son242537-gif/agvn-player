/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An Unreal Engine 5 game that plays its movies with Electra Player (UE 5.4 and later; a movie source may name it and
 * no other player). PUKEY GODDESS SHOT TRICK (UE 5.8, DX11, Adreno 830, 09/12/2026) showed black where every movie
 * plays, and broken letters at the end of some lines:
 * <ul>
 *   <li>Electra decodes through Media Foundation with a DXGI device manager and has no way without one. Every game runs
 *   with WINE_DO_NOT_CREATE_DXGI_DEVICE_MANAGER ({@link AgvnMediaFoundation}), so its movies gave no frame at all. It
 *   gets the manager, as an AVPro Video game does ({@link AgvnAvPro}).</li>
 *   <li>With the manager the game stopped: Electra's textures are shared (D3D11_RESOURCE_MISC_SHARED), and the
 *   system driver (Wrapper) refused all memory it could export ({@link AgvnGpuAlloc}). On that driver the export is
 *   hidden for the game from its first start ("Tắt bộ nhớ đồ họa chia sẻ"), which also mended the letters.</li>
 *   <li>Then the movies were solid green, or black: Wine decodes every frame ("Copied 5529600 bytes", 2560x1440 NV12),
 *   but Electra hands it to the device that draws through a shared texture with a keyed mutex
 *   (D3D11_RESOURCE_MISC_SHARED_KEYEDMUTEX), which DXVK can make only with that export ("Failed to create shared
 *   resource: VK_KHR_EXTERNAL_MEMORY_WIN32 not supported", Xiaomi 25053RT47C, 0.1.122, 09/12/2026). So on Turnip,
 *   which may give such memory, the export is left on; if Turnip refuses it too, the game is told so as any game is
 *   ({@link AgvnGpuAllocWatch}). The older way out of the decoder ({@link #CVARS}) is still written: harmless.</li>
 * </ul>
 * Electra is recognised by its name in the game's exe, read once while the exe stays the same. Pure Java but the log.
 */
public final class AgvnElectra {
    /** "&lt;size&gt;@&lt;time&gt;=1" or "=0": what the exe of that size and time said. */
    static final String EXTRA_SEEN = "agvnElectraSeen";
    static final String NAME = "ElectraPlayer";
    /**
     * The driver's exportable semaphores, which Wine builds a shared texture's keyed mutex on. 0.1.126 hid them for
     * the session so that DXVK would share the texture without a lock; Wine then offered no keyed mutex, as meant,
     * but the driver's layer needs them to hand out the screen's pictures: the game stopped as it started
     * ("!status && vkAcquireNextImageKHR", POCO F8 Pro, 10/12/2026). Never hidden again; kept as the name to refuse.
     */
    static final String SEMAPHORE = "VK_KHR_external_semaphore_fd";
    /** Electra's decoder: frames out the way before UE 5.4's (Electra.Win.*UseOldOutputPath). */
    static final Map<String, String> CVARS = cvars(true);
    private static final int BLOCK = 1 << 20;
    /**
     * "1": at the game's last start the driver refused memory with room left ({@link AgvnGpuAllocWatch}). Its next
     * start, once, has the driver's layer (Wrapper) write all it does, so that the log tells why: Turnip refused the
     * exportable memory of Electra's shared texture too (Xiaomi 25053RT47C, Adreno 825, 0.1.123, 10/12/2026), and
     * its errors alone said nothing.
     */
    static final String EXTRA_DRIVER_LOG = "agvnElectraDriverLog";
    /** "1": memory was refused with Wine's shared-memory driver in place: a setting that hides the export holds. */
    static final String EXTRA_REFUSED = "agvnElectraRefused";
    private static volatile String note;
    private static volatile boolean driverLog;
    private static volatile boolean noLock, waits;
    /** A variable of the game's: "0" has DXVK hand a movie frame over before the GPU has written it, to compare. */
    static final String WAIT = "AGVN_MOVIE_WAIT";

    /**
     * Pure: the Engine.ini lines. {@code old} false: UE's own way since 5.4, written as "0" over what an earlier
     * start wrote. The old way put the picture on the screen with thin lines across it, each row's a fixed 15% of
     * the width further along than the row before (POCO F8 Pro, 0.1.128 and 0.1.129, 10/12/2026): frames copied
     * with a wrong row length. Turnip without its compression (noubwc, 0.1.129) changed nothing and is gone.
     */
    static Map<String, String> cvars(boolean old) {
        Map<String, String> c = new LinkedHashMap<>();
        c.put("Electra.Win.H264UseOldOutputPath", old ? "1" : "0");
        c.put("Electra.Win.H265UseOldOutputPath", old ? "1" : "0");
        return Collections.unmodifiableMap(c);
    }

    private AgvnElectra() {}

    /**
     * Before Wine starts (off the UI thread): for a game with Electra, the export of graphics memory is hidden in
     * {@code driverConfig} (the session's, the game's settings are not changed) and Electra's older output is written
     * to its Engine.ini. True for such a game.
     */
    public static boolean prepare(android.content.Context ctx, Shortcut s, Map<String, String> driverConfig) {
        note = null;
        driverLog = false;
        noLock = false;
        waits = false;
        try {
            if (s == null || !seen(s)) return false;
            StringBuilder said = new StringBuilder("Game Unreal phát phim bằng Electra Player: có DXGI device manager");
            boolean turnip = driverConfig != null && com.winlator.cmod.core.OpenGLDriverDefaults.isTurnipDriver(
                    DriverSafety.resolveUsable(ctx, value(driverConfig.get("version")).isEmpty() ? AgvnFixes.SYSTEM
                            : value(driverConfig.get("version"))));
            String hid = driverConfig == null ? "" : value(driverConfig.get(AgvnGpuAlloc.KEY));
            // shared textures need Wine's own driver for them, which the Proton 9 container lacked (AgvnSharedGpu)
            boolean shared = AgvnSharedGpu.ensure(AgvnWineMono.wineDir(ctx, s), s.container.getRootDir());
            said.append(shared ? ", có " : ", thiếu ").append(AgvnSharedGpu.NAME);
            if (turnip && AgvnGpuAlloc.hidden(hid) && shared && !"1".equals(s.getExtra(EXTRA_REFUSED))) {
                // the game's own setting hides the export: the player took "Tắt bộ nhớ đồ họa chia sẻ" after a
                // refusal that came of the missing driver (POCO F8 Pro, Adreno 830, 10/12/2026). With the driver
                // there the hiding is lifted for the session, until memory is refused again; the setting stays.
                driverConfig.put(AgvnGpuAlloc.KEY, without(hid, AgvnGpuAlloc.EXTENSION));
                said.append(", Turnip: dùng lại bộ nhớ chia sẻ cho phim (cài đặt của game vẫn giữ)");
            } else if (turnip && AgvnGpuAlloc.hidden(hid)) {
                said.append(", Turnip: bộ nhớ chia sẻ đang tắt theo cài đặt của game");
            } else if (turnip) said.append(", Turnip: để bộ nhớ chia sẻ cho phim");
            else if (driverConfig != null && !AgvnGpuAlloc.hidden(value(driverConfig.get(AgvnGpuAlloc.KEY)))) {
                String now = value(driverConfig.get(AgvnGpuAlloc.KEY));
                driverConfig.put(AgvnGpuAlloc.KEY, now.isEmpty() ? AgvnGpuAlloc.EXTENSION : now + "," + AgvnGpuAlloc.EXTENSION);
                said.append(", ẩn ").append(AgvnGpuAlloc.EXTENSION);
            }
            String left = driverConfig == null ? "" : value(driverConfig.get(AgvnGpuAlloc.KEY));
            if (turnip && shared && !AgvnGpuAlloc.hidden(left)) { // the memory is shared; the lock cannot be made
                noLock = true;
                EnvVars env = new EnvVars(s.container.getEnvVars());
                env.putAll(s.getExtra("envVars"));
                waits = !"0".equals(env.get(WAIT));
            }
            File gameDir = new File(s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR));
            File exe = AgvnEngineLogs.exe(s);
            String relative = AgvnProfileSettings.relative(gameDir, exe);
            if (relative != null) {
                File user = new File(s.container.getRootDir(), ".wine/drive_c/users/" + ImageFs.USER);
                UeIniWriter.apply(user, UeIniWriter.projectName(gameDir, relative),
                        Collections.singletonMap(UeIniWriter.POOL_SECTION, cvars(!noLock)));
                said.append(", Engine.ini: Electra.Win.H264/H265UseOldOutputPath=").append(noLock ? "0" : "1");
            }
            if ("1".equals(s.getExtra(EXTRA_DRIVER_LOG))) { // one start: the log is slow to write
                s.putExtra(EXTRA_DRIVER_LOG, null);
                s.saveData();
                driverLog = true;
                said.append("; lần mở này driver ghi nhật ký đầy đủ (lần trước nó từ chối cấp bộ nhớ)");
            }
            note = said.toString();
            return true;
        } catch (IOException | RuntimeException e) {
            Log.w("AGVN", "Electra settings not applied", e);
            return false;
        }
    }

    /** After {@link #prepare}: true when this start's DXVK goes without the keyed mutex (AgvnDxvkKeyedMutex). */
    public static boolean noLock() {
        return noLock;
    }

    /** After {@link #prepare}: true when DXVK is to wait until the GPU has written each frame, lock or no lock. */
    static boolean waits() {
        return waits;
    }

    /**
     * GST_DEBUG for a start that shares the movie's texture without a lock, with "ghi log Wine chi tiết" on: which
     * decoder runs, what it gives and what the game gets ({@link AgvnMovieFacts}). It wrote every step of every frame
     * to find the stripes (0.1.131), 90 lines a frame: the decoding was clean, and the log was cut in the middle, with
     * the lines that name the decoder and the format in the part left out.
     */
    public static final String DECODER_LOG = "2,WINE:4,libav:4,videodecoder:5";

    /** After {@link #prepare}: true when this start has the driver's layer write all it does (WRAPPER_LOG_LEVEL). */
    public static boolean driverLog() {
        return driverLog;
    }

    /** The driver refused memory with room left: an Electra game's next start tells why. Saves the shortcut. */
    static void refused(Shortcut s) {
        if (!found(s) || driverLog || "1".equals(s.getExtra(EXTRA_DRIVER_LOG))) return;
        s.putExtra(EXTRA_DRIVER_LOG, "1");
        File driver = new File(s.container.getRootDir(), AgvnSharedGpu.IN_CONTAINER);
        if (driver.isFile()) s.putExtra(EXTRA_REFUSED, "1");
        s.saveData();
    }

    /** True when the game was seen to have Electra ({@link #prepare} reads it first); reads nothing. */
    static boolean found(Shortcut s) {
        return s != null && s.getExtra(EXTRA_SEEN).endsWith("=1");
    }

    /** Whether the game's exe names Electra, read again only when the exe changed. */
    static boolean seen(Shortcut s) {
        if (!GameExeResolver.Engine.UNREAL.name().equals(s.getExtra(AgvnGameImporter.EXTRA_ENGINE))) return false;
        File exe = AgvnEngineLogs.exe(s);
        if (!exe.isFile()) return false;
        String stamp = exe.length() + "@" + exe.lastModified() + "=", was = s.getExtra(EXTRA_SEEN);
        if (was.startsWith(stamp)) return was.equals(stamp + "1");
        boolean found = names(exe);
        s.putExtra(EXTRA_SEEN, stamp + (found ? "1" : "0"));
        s.saveData();
        return found;
    }

    /** True when {@code file} holds {@link #NAME}, as ASCII or as UTF-16 (TEXT("...") of a Windows build). */
    static boolean names(File file) {
        byte[] ascii = NAME.getBytes(StandardCharsets.US_ASCII), wide = NAME.getBytes(StandardCharsets.UTF_16LE);
        byte[] buf = new byte[BLOCK + wide.length];
        try (InputStream in = new BufferedInputStream(new FileInputStream(file), BLOCK)) {
            int kept = 0;
            for (int n; (n = in.read(buf, kept, buf.length - kept)) > 0; ) {
                int end = kept + n;
                if (indexOf(buf, end, ascii) || indexOf(buf, end, wide)) return true;
                kept = Math.min(wide.length - 1, end);
                System.arraycopy(buf, end - kept, buf, 0, kept);
            }
        } catch (IOException e) {
            return false;
        }
        return false;
    }

    private static boolean indexOf(byte[] buf, int end, byte[] needle) {
        byte first = needle[0];
        outer:
        for (int i = 0; i + needle.length <= end; i++) {
            if (buf[i] != first) continue;
            for (int j = 1; j < needle.length; j++) if (buf[i + j] != needle[j]) continue outer;
            return true;
        }
        return false;
    }

    /** Pure: the comma list {@code list} without {@code entry}. */
    static String without(String list, String entry) {
        StringBuilder out = new StringBuilder();
        for (String e : list.split(",")) {
            if (e.trim().isEmpty() || e.trim().equals(entry)) continue;
            out.append(out.length() > 0 ? "," : "").append(e.trim());
        }
        return out.toString();
    }

    private static String value(String v) {
        return v == null ? "" : v.trim();
    }

    /** The line for the session's events, once; null when the game has no Electra. */
    static String takeNote() {
        String n = note, dll = AgvnDxvkKeyedMutex.takeNote() + AgvnMovieRows.takeNote();
        note = null;
        return n == null ? null : n + dll;
    }
}
