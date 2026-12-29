/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.xserver.Drawable;
import com.winlator.cmod.xserver.Window;
import com.winlator.cmod.xserver.XLock;
import com.winlator.cmod.xserver.XServer;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;

/**
 * A Windows game that stays black, as a KiriKiri game does on a screen smaller than itself: Wine lists display modes
 * only up to the screen's size, so its switch to full screen fails. Every {@link AgvnBlackScreenRules#POLL_MS} it
 * looks at {@link #ROWS} rows of the game's window ({@link AgvnGameWindow}): the last Vulkan or OpenGL frame presented
 * into a game window, else what the largest game window holds (GDI). A frame the CPU cannot read tells nothing, and
 * black while the game's memory still grows fast is its loading. When the rules say so ({@link AgvnBlackScreenRules}),
 * a bar offers a larger screen, or without a sign that one helps, "Chạy nhẹ" for a game that has it and then what
 * changes how Wine draws; then a new start. The game keeps "Để vậy, không hỏi lại" (extra agvnBlackScreen: 0):
 * then it is still watched, and su-kien.txt says what was seen, but not asked. A black window not asked about is
 * written there too when the watch ends. UI thread.
 */
public final class AgvnBlackScreen {
    private static final String TAG = "AGVN", EXTRA_ASK = "agvnBlackScreen";
    private static final int ROWS = 5, FINE_ROWS = 40;
    private static final List<Integer> FOUR_BYTES = Arrays.asList(1, 2, 5, 0x2b);
    private static volatile Window directWindow;
    private static volatile Drawable directFrame;
    private static AgvnBlackScreen current;

    private final XServerDisplayActivity activity;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable poll = this::poll, untilShown = this::untilShown;
    private final AgvnBlackScreenRules rules;
    private final long startMs = SystemClock.uptimeMillis();
    private final long stoppedAtStartNs = AgvnGamePause.pausedNs(System.nanoTime());
    private final boolean ask;
    /** The game's window as last looked at, {x, y, width, height}, or null. */
    private int[] window;
    /** Wine refused the game's resolution, or it showed a message box, since the start (the tail keeps 300 lines). */
    private boolean refused, box;
    /** DXVK said that the GPU is lost ({@link AgvnGpuLost}). */
    private boolean lost;

    /** A Vulkan or OpenGL frame presented into {@code window} (X server thread, every frame: kept cheap). */
    public static void onDirectFrame(Window window, Drawable frame) {
        directWindow = window;
        directFrame = frame;
    }

    AgvnBlackScreen(XServerDisplayActivity activity) {
        this.activity = activity;
        current = this;
        directWindow = null;
        directFrame = null;
        Shortcut s = activity.agvnShortcut();
        rules = new AgvnBlackScreenRules(s != null ? AgvnStartTimes.last(activity, s.file.getPath()) : 0);
        ask = s != null && !"0".equals(s.getExtra(EXTRA_ASK));
        if (s != null) handler.postDelayed(poll, AgvnBlackScreenRules.POLL_MS);
    }

    /**
     * Whether the running game has shown no picture yet: its window is one colour all over, black for one. Looked at on
     * {@link #FINE_ROWS} rows, so a line of text on black is a picture; so is a frame the CPU cannot read.
     */
    static boolean blank() {
        if (current == null || current.rules.shown()) return false;
        try {
            AgvnBlackScreenRules.Look look = current.look(FINE_ROWS);
            return look == AgvnBlackScreenRules.Look.BLACK || look == AgvnBlackScreenRules.Look.PLAIN;
        } catch (RuntimeException e) {
            Log.w(TAG, "black screen look failed", e);
            return false;
        }
    }

    /** The last game was black when last looked at and never showed a picture. */
    static boolean stayedBlack() {
        AgvnBlackScreen screen = current;
        return screen != null && screen.rules.blackNow() && !screen.rules.shown();
    }

    private void poll() {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        try {
            if (AgvnSessionTrack.engineCrash() != null) return; // the game crashed (AgvnUnityCrashWatch): not a screen
            if (AgvnGamePause.isPaused()) { // the app stopped the game: its frozen picture and this time do not count
                handler.postDelayed(poll, AgvnBlackScreenRules.POLL_MS);
                return;
            }
            long elapsed = SystemClock.uptimeMillis() - startMs
                    - (AgvnGamePause.pausedNs(System.nanoTime()) - stoppedAtStartNs) / 1_000_000L;
            List<String> lines = AgvnWineTail.get().lines();
            refused |= AgvnBlackScreenRules.refused(lines);
            box |= AgvnBlackScreenRules.boxShown(lines);
            lost |= AgvnGpuLost.said(lines);
            // memory that grows, data read, or files opened one after another (a Wolf RPG game's 2,000 icons): loading
            boolean loading = AgvnStillLoading.now(System.currentTimeMillis())
                    || AgvnFileLoad.loadingNow(SystemClock.uptimeMillis(), AgvnBlackScreenRules.LOADING_SAMPLE_MS);
            AgvnBlackScreenRules.Step step = rules.next(AgvnBox64Spin.look(look(ROWS)), elapsed, refused, box, loading);
            if (step == AgvnBlackScreenRules.Step.OFFER && AgvnStartHang.goesFirst()) step = AgvnBlackScreenRules.Step.WAIT;
            if (step == AgvnBlackScreenRules.Step.OFFER) findLight(elapsed, refused);
            else if (step == AgvnBlackScreenRules.Step.WAIT) handler.postDelayed(poll, AgvnBlackScreenRules.POLL_MS);
            else if (rules.blackNow()) notAsked(elapsed);
            if (step != AgvnBlackScreenRules.Step.WAIT && stayedBlack())
                handler.postDelayed(untilShown, AgvnBlackScreenRules.POLL_MS);
        } catch (RuntimeException e) {
            Log.w(TAG, "black screen check failed", e); // never in the game's way: no more checks
        }
    }

    /** The question was asked, or the watch ended, on a black game: it is looked at on, so that {@link #stayedBlack} holds. */
    private void untilShown() {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        try {
            if (AgvnGamePause.isPaused() || rules.stillBlack(look(ROWS)))
                handler.postDelayed(untilShown, AgvnBlackScreenRules.POLL_MS);
        } catch (RuntimeException e) {
            Log.w(TAG, "black screen check failed", e);
        }
    }

    /**
     * A mark of the picture the running game shows, the same for as long as {@link #FINE_ROWS} rows of it are: of its last
     * Vulkan or OpenGL frame, and of what its window holds, as a game that draws with GDI leaves a movie's last frame
     * behind. 0 when there is none, or the CPU cannot read one. Any thread.
     */
    static long picture() {
        AgvnBlackScreen screen = current;
        XServer xServer = screen == null ? null : screen.activity.getXServer();
        if (xServer == null) return 0;
        CRC32 mark = new CRC32();
        try (XLock lock = xServer.lock(XServer.Lockable.WINDOW_MANAGER, XServer.Lockable.DRAWABLE_MANAGER)) {
            Drawable frame = directFrame;
            Window game = AgvnGameWindow.find(xServer.windowManager.rootWindow);
            if (game == null || frame != null && xServer.drawableManager.getDrawable(frame.id) != frame) return 0;
            ByteBuffer[] presented = frame == null ? new ByteBuffer[0] : rows(frame, FINE_ROWS);
            ByteBuffer[] held = rows(game.getContent(), FINE_ROWS);
            if (presented == null || held == null) return 0;
            for (ByteBuffer row : presented) mark.update(row);
            for (ByteBuffer row : held) mark.update(row);
        }
        return mark.getValue() + 1;
    }

    private AgvnBlackScreenRules.Look look(int count) {
        XServer xServer = activity.getXServer();
        if (xServer == null) return AgvnBlackScreenRules.Look.UNKNOWN;
        try (XLock lock = xServer.lock(XServer.Lockable.WINDOW_MANAGER, XServer.Lockable.DRAWABLE_MANAGER)) {
            Window into = directWindow;
            Drawable frame = directFrame;
            Window game = into != null && frame != null ? AgvnGameWindow.topLevel(into) : null;
            if (game != null) { // it draws with Vulkan or OpenGL: its window holds nothing, its last frame shows
                window = rect(game);
                return xServer.drawableManager.getDrawable(frame.id) == frame ? look(frame, count) : AgvnBlackScreenRules.Look.UNKNOWN;
            }
            game = AgvnGameWindow.find(xServer.windowManager.rootWindow);
            if (game == null) return AgvnBlackScreenRules.Look.NO_WINDOW;
            window = rect(game);
            return AgvnBlackScreenRules.held(look(game.getContent(), count), AgvnSessionTrack.unseen()); // GDI
        }
    }

    private static int[] rect(Window w) {
        return new int[]{w.getRootX(), w.getRootY(), w.getWidth(), w.getHeight()};
    }

    /** {@code count} rows across the image ({@link AgvnBlackScreenRules#look}): unknown when {@link #rows} has none. */
    private static AgvnBlackScreenRules.Look look(Drawable image, int count) {
        ByteBuffer[] rows = rows(image, count);
        return rows == null ? AgvnBlackScreenRules.Look.UNKNOWN : AgvnBlackScreenRules.look(rows, image.width);
    }

    /** Null when a row cannot be read or the image's pixels are not 4 bytes (RGBA, RGBX, BGRA, RGBA 10:10:10:2). */
    private static ByteBuffer[] rows(Drawable image, int count) {
        if (image == null || !FOUR_BYTES.contains(image.format)) return null;
        ByteBuffer[] rows = new ByteBuffer[count];
        for (int i = 1; i <= count; i++) {
            rows[i - 1] = image.agvnReadRow(image.height * i / (count + 1));
            if (rows[i - 1] == null) return null;
        }
        return rows;
    }

    /** {@link #offer}, once the game's "Chạy nhẹ" was looked up in its folder: that is off the UI thread. */
    private void findLight(long elapsedMs, boolean refused) {
        Shortcut s = activity.agvnShortcut();
        if (s == null) return;
        new Thread(() -> {
            AgvnFixes.Fix light = null;
            try {
                light = AgvnFixes.light(activity, s, AgvnGoodConfig.load(activity, s));
            } catch (RuntimeException e) {
                Log.w(TAG, "Chạy nhẹ not looked up", e); // the other offers still come
            }
            AgvnFixes.Fix found = light;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                try {
                    offer(elapsedMs, refused, found);
                } catch (RuntimeException e) {
                    Log.w(TAG, "black screen offer failed", e);
                }
            });
        }, "AgvnBlackScreen").start();
    }

    private void offer(long elapsedMs, boolean refused, AgvnFixes.Fix itsLight) {
        Shortcut s = activity.agvnShortcut();
        XServer xServer = activity.getXServer();
        if (s == null || xServer == null) return;
        String screen = String.valueOf(xServer.screenInfo);
        int sw = xServer.screenInfo.width, sh = xServer.screenInfo.height;
        // a window that followed the screen made larger for it gets no larger one (AgvnScreenGrowth)
        boolean follows = window != null && AgvnScreenGrowth.followed(s, window[2], window[3], sw, sh);
        String bigger = AgvnBlackScreenRules.bigger(screen, AgvnKirikiri.kept(s),
                follows ? null : window, refused);
        java.util.Properties state = AgvnGoodConfig.load(activity, s);
        if (bigger != null && AgvnFailedFix.failed(state, AgvnFailedFix.screen(bigger),
                AgvnUpdater.installedCode(activity))) bigger = null; // the app saw the game end on that screen
        AgvnFixes.Fix older = refused ? null : AgvnGpuLost.blackFix(activity, s, state, lost);
        if (older != null) { // nothing below brings back a GPU that is lost
            AgvnSessionLog.event("Màn hình đen sau " + elapsedMs / 1000 + " giây, driver báo mất GPU: hỏi đổi sang DXVK "
                    + older.to + (ask ? "" : " (không hiện thanh: game đã chọn \"Để vậy, không hỏi lại\")"));
            if (ask) offerTrial(s, older, R.string.agvn_nc_black_gpu_lost_detail, elapsedMs / 1000);
            return;
        }
        AgvnFixes.Fix fex = bigger == null ? AgvnBox64Spin.blackFix(activity, s, state) : null;
        if (fex != null) { // a thread of its 32-bit code spins: the offers below go by no such sign
            AgvnSessionLog.event("Màn hình đen sau " + elapsedMs / 1000 + " giây, một luồng của game bận hết một nhân trong "
                    + AgvnBox64Spin.POLLS * AgvnSlowWatch.POLL_S + " giây cuối: hỏi chạy phần 32-bit bằng FEXCore"
                    + (ask ? "" : " (không hiện thanh: game đã chọn \"Để vậy, không hỏi lại\")"));
            if (ask) offerTrial(s, fex, R.string.agvn_nc_black_fexcore_detail, elapsedMs / 1000);
            return;
        }
        // a Ren'Py game black with OpenGL: ANGLE first (AgvnRenpyWine)
        AgvnFixes.Fix renpy = bigger == null ? AgvnRenpyWine.blackFix(activity, s, state) : null;
        AgvnFixes.Fix light = bigger == null && renpy == null ? itsLight : null;
        AgvnFixes.Fix sync = bigger == null && renpy == null && light == null
                ? AgvnPresentSync.blackFix(activity, s, state) : null;
        // still black with frame sync on, or tried (or nothing to offer): a game on Proton 10 may want Proton 9 back
        boolean old = bigger == null && renpy == null && light == null && sync == null;
        AgvnFixes.Fix wineOld = old ? AgvnFixes.wineOld(activity, s, state) : null;
        long seconds = elapsedMs / 1000;
        String frame = window != null ? window[2] + "x" + window[3] : "?";
        AgvnSessionLog.event("Màn hình đen sau " + seconds + " giây, màn hình " + screen + ", khung game " + frame
                + (refused ? ", Wine từ chối độ phân giải game xin" : "") + (lost ? ", driver báo mất GPU" : "")
                + (bigger != null ? ": hỏi đổi sang " + bigger
                : renpy != null ? ": hỏi cho Ren'Py vẽ bằng " + renpy.to
                : light != null ? ": hỏi chạy bằng \"Chạy nhẹ\" (" + light.id + ")"
                : sync != null ? ": hỏi bật đồng bộ khung hình"
                : wineOld != null ? ": hỏi \"" + wineOld.label + "\"" : ": không hỏi")
                + (ask || old && wineOld == null ? ""
                : " (không hiện thanh: game đã chọn \"Để vậy, không hỏi lại\")"));
        Log.i(TAG, "black screen after " + seconds + " s on " + screen + ", window " + frame
                + (refused ? ", mode refused" : "") + ", offer " + (sync != null ? "frame sync" : bigger != null ? bigger
                : renpy != null ? renpy.to : light != null ? light.id : wineOld != null ? wineOld.label : null)
                + (ask ? "" : ", not asked"));
        if (!ask) return; // "Để vậy, không hỏi lại"
        if (bigger != null) offerScreen(s, bigger, screen, seconds, refused);
        else if (renpy != null) offerTrial(s, renpy, R.string.agvn_black_renpy_detail, seconds);
        else if (light != null) offerTrial(s, light, R.string.agvn_nc_black_light_detail, seconds);
        else if (sync != null) offerTrial(s, sync, R.string.agvn_black_sync_detail, seconds);
        else if (wineOld != null) offerWineOld(s, wineOld, seconds);
    }

    /**
     * Black on Proton 10 with frame sync on: the game back on Proton 9, or the Wine it came from (AgvnWineBuild), its saves
     * with it (AgvnGameMove). A fix "Tự sửa lỗi" was trying, black too, goes back first (AgvnRepairEnd).
     */
    private void offerWineOld(Shortcut s, AgvnFixes.Fix fix, long seconds) {
        boolean nine = fix.label.equals(activity.getString(R.string.agvn_fix_wine_old));
        String detail = activity.getString(nine ? R.string.agvn_black_wine_old_detail : R.string.agvn_nc_black_wine_before, seconds)
                + "\n" + activity.getString(R.string.agvn_doctor_lead);
        show(s, detail, new AgvnWarningBar.Choice(fix.label, () -> {
            java.util.Properties state = AgvnGoodConfig.load(activity, s);
            java.util.Map<String, String> ran = AgvnSessionTrack.settings();
            AgvnRepairEnd.beforeMove(activity, s, state, ran.isEmpty() ? AgvnGoodConfig.snapshot(s) : ran);
            if (AgvnFixApply.apply(activity, s, fix, state))
                AgvnSlowBar.offerRestart(activity, s, fix.label, activity::agvnExit);
        }));
    }

    /** The watch ended on a black window it did not ask about: why, in su-kien.txt, for "Gửi nhật ký". */
    private void notAsked(long elapsedMs) {
        String frame = window != null ? window[2] + "x" + window[3] : "?";
        String why = box ? "game đã hiện hộp thoại" : rules.shown() ? "game đã hiện hình trước đó" : "game còn đang tải";
        AgvnSessionLog.event("Màn hình đen tới giây " + elapsedMs / 1000 + ", khung game " + frame + ": không hỏi, " + why);
        Log.i(TAG, "black screen at " + elapsedMs / 1000 + " s, window " + frame + ", not asked: " + why);
    }

    private void offerScreen(Shortcut s, String bigger, String screen, long seconds, boolean refused) {
        String label = activity.getString(R.string.agvn_fit_resize, bigger.replace('x', '×'));
        String detail = activity.getString(R.string.agvn_black_detail, seconds, screen.replace('x', '×'))
                + (refused ? "\n" + activity.getString(R.string.agvn_black_refused) : "")
                + "\n" + activity.getString(R.string.agvn_doctor_lead);
        int[] seen = window;
        show(s, detail, new AgvnWarningBar.Choice(label, () -> AgvnScreenFit.resize(activity, bigger, label, seen)));
    }

    /**
     * FEXCore, ANGLE, "Chạy nhẹ" or frame sync (what got Support Pregnancy School to show), as "Tự sửa lỗi" tries it: the
     * player is asked whether it helped, and it is not offered again when it did not.
     */
    private void offerTrial(Shortcut s, AgvnFixes.Fix fix, int why, long seconds) {
        String detail = activity.getString(why, seconds) + "\n" + activity.getString(R.string.agvn_doctor_lead);
        show(s, detail, new AgvnWarningBar.Choice(fix.label, () -> {
            AgvnProblemCatalog.Finding black =
                    AgvnDoctor.catalog(activity).finding("report-black", java.util.Collections.emptyMap());
            if (black != null && AgvnRepair.start(activity, s, black, fix))
                AgvnSlowBar.offerRestart(activity, s, fix.label, activity::agvnExit);
        }));
    }

    private void show(Shortcut s, String detail, AgvnWarningBar.Choice fix) {
        AgvnWarningBar.show(activity, activity.getString(R.string.agvn_black_title), detail, fix,
                new AgvnWarningBar.Choice(R.string.agvn_black_wait, null),
                new AgvnWarningBar.Choice(R.string.agvn_doctor_keep, () -> {
                    s.putExtra(EXTRA_ASK, "0");
                    s.saveData();
                }));
    }
}
