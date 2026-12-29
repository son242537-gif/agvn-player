/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.ui.FpsLimiterControl;
import com.winlator.cmod.widget.XServerRendererView;

import java.io.File;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Checks heat every 10 s while a game is on screen ({@link AgvnHeatRules} decides). When the phone slows the CPU down
 * for heat, a bar says so and offers "Hạ FPS 20", and tells the player to unplug the charger if charging. The session
 * log gets each warning and the session's worst readings. {@link GameSessionGuard} still warns about real danger
 * (battery at 45 °C, severe thermal status). With "Tự hạ FPS khi nóng" on, {@link AgvnHeatFps} lowers the limit itself.
 */
public final class AgvnHeatWatch {
    private static final String TAG = "AGVN";
    static final long POLL_S = ThermalMonitor.HEADROOM_EVERY_MS / 1000; // no reading counts twice
    private static final long PEAKS_EVERY_MS = 60_000;
    private static final int LOWER_FPS = 20;
    private static final File CPUFREQ = new File("/sys/devices/system/cpu/cpufreq");
    private static final Set<Object> warnedSessions = Collections.newSetFromMap(new WeakHashMap<>());

    private static volatile boolean hot;

    private final XServerDisplayActivity activity;
    private final AgvnHeatRules rules = new AgvnHeatRules();
    private final AgvnHeatFps autoFps;
    private ScheduledExecutorService poller;
    private float minCap = Float.NaN, maxHeadroom = Float.NaN, maxBatteryC = Float.NaN;
    private boolean charged;
    private long peaksWrittenMs;

    public AgvnHeatWatch(XServerDisplayActivity activity) {
        this.activity = activity;
        autoFps = new AgvnHeatFps(activity);
    }

    public synchronized void start() {
        if (poller != null) return;
        poller = Executors.newSingleThreadScheduledExecutor();
        poller.scheduleWithFixedDelay(this::poll, POLL_S, POLL_S, TimeUnit.SECONDS);
    }

    public synchronized void stop() {
        if (poller != null) poller.shutdownNow();
        poller = null;
    }

    /** The game ended: stop and write the worst readings. */
    public void finish() {
        stop();
        writePeaks();
    }

    private void poll() {
        try {
            float cap = AgvnHeatRules.fastestCap(CPUFREQ);
            float headroom = ThermalMonitor.headroom(activity), battery = ThermalMonitor.batteryTempC(activity);
            boolean charging = ThermalMonitor.charging(activity);
            synchronized (this) {
                minCap = lower(minCap, cap);
                maxHeadroom = -lower(-maxHeadroom, -headroom);
                maxBatteryC = -lower(-maxBatteryC, -battery);
                charged |= charging;
            }
            long now = SystemClock.uptimeMillis();
            if (now - peaksWrittenMs >= PEAKS_EVERY_MS) writePeaks();
            AgvnHeatRules.Reason reason = rules.feed(now, cap, headroom, battery);
            String reading = "CPU mạnh nhất tối đa " + percent(cap) + " tốc độ, headroom " + headroom + ", pin " + battery
                    + " °C, " + (charging ? "đang sạc" : "không sạc");
            hot = rules.hot();
            autoFps.sample(now, hot, rules.cool(), reading);
            if (reason == AgvnHeatRules.Reason.NONE) return;
            AgvnSessionLog.event("Cảnh báo nóng (" + reason + "): " + reading);
            if (!AgvnHeatAck.quiet(activity) && firstHeatWarning(activity))
                activity.runOnUiThread(() -> showBar(reason, cap, charging));
        } catch (RuntimeException e) {
            Log.w(TAG, "heat watch sample failed", e);
        }
    }

    /** The running game's phone is hot as of the last sample ({@link AgvnHeatRules#hot}). */
    static boolean hot() {
        return hot;
    }

    private void showBar(AgvnHeatRules.Reason reason, float cap, boolean charging) {
        XServerRendererView view = activity.getXServerView();
        int fps = view != null ? view.getFpsLimit() : 0;
        Shortcut game = activity.agvnShortcut(); // a game that runs a step per frame would slow down, not cool down
        boolean frameLocked = game != null && AgvnFrameLock.frameLocked(game.getExtra(AgvnGameImporter.EXTRA_ENGINE));
        int held = AgvnHeatFps.held(); // lowered by itself: the limit is not the player's to lower now
        boolean canLower = held == 0 && !frameLocked && (fps == 0 || fps > LOWER_FPS);
        boolean capped = reason == AgvnHeatRules.Reason.CPU_CAPPED;
        String title = activity.getString(capped ? R.string.agvn_heat_title_capped : R.string.agvn_heat_title_hot);
        StringBuilder detail = new StringBuilder(capped
                ? activity.getString(R.string.agvn_heat_capped, Math.round(cap * 100)) : activity.getString(R.string.agvn_heat_hot));
        if (charging) detail.append('\n').append(activity.getString(R.string.agvn_heat_charging));
        if (canLower) detail.append('\n').append(activity.getString(R.string.agvn_heat_fps));
        if (held > 0) detail.append('\n').append(activity.getString(R.string.agvn_nc_heat_fps_held, held));
        AgvnWarningBar.Choice later = new AgvnWarningBar.Choice(held > 0 ? R.string.agvn_help_ok : R.string.agvn_heat_later, null);
        if (canLower) AgvnWarningBar.show(activity, title, detail.toString(), later,
                new AgvnWarningBar.Choice(R.string.agvn_heat_fps20, this::lowerFps));
        else AgvnWarningBar.show(activity, title, detail.toString(), later);
    }

    /**
     * True the first time a heat warning is due in this game session ({@code session}: the game's activity), whichever
     * guard gives it: this bar or {@link GameSessionGuard}'s dialog. The player asked to be told once per game.
     */
    static synchronized boolean firstHeatWarning(Object session) {
        return warnedSessions.add(session);
    }

    /** Through the in-game "Giới hạn FPS" when it exists, so it shows and keeps the new limit. */
    private void lowerFps() {
        FpsLimiterControl control = find(activity.getWindow().getDecorView());
        if (control != null) control.setLimit(LOWER_FPS);
        else AgvnHeatFps.chosen(activity.getXServerView(), LOWER_FPS);
        AgvnSessionLog.event("Hạ giới hạn FPS xuống " + LOWER_FPS + " từ cảnh báo nóng");
    }

    private static FpsLimiterControl find(View view) {
        if (view instanceof FpsLimiterControl) return (FpsLimiterControl) view;
        if (!(view instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            FpsLimiterControl found = find(group.getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }

    private synchronized void writePeaks() {
        peaksWrittenMs = SystemClock.uptimeMillis();
        if (Float.isNaN(minCap) && Float.isNaN(maxHeadroom) && Float.isNaN(maxBatteryC)) return;
        AgvnSessionLog.note(AgvnSessionLog.HEAT, "CPU mạnh nhất thấp nhất " + percent(minCap) + " tốc độ; thermal headroom cao nhất "
                + (Float.isNaN(maxHeadroom) ? "không đọc được" : String.format(Locale.ROOT, "%.2f", maxHeadroom))
                + "; pin nóng nhất " + (Float.isNaN(maxBatteryC) ? "?" : String.format(Locale.ROOT, "%.1f", maxBatteryC)) + " °C; "
                + (charged ? "có lúc đang sạc" : "không sạc") + "\n");
    }

    /** The smaller of two readings, NaN meaning "none yet". */
    private static float lower(float a, float b) {
        return Float.isNaN(a) ? b : Float.isNaN(b) ? a : Math.min(a, b);
    }

    private static String percent(float cap) {
        return Float.isNaN(cap) ? "không đọc được" : Math.round(cap * 100) + "%";
    }
}
