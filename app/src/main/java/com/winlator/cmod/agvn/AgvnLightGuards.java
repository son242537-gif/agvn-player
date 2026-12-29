/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.os.SystemClock;
import android.util.Log;

import com.winlator.cmod.R;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * What watches the phone while a "Chạy nhẹ" game is on the screen, as for a Windows game: free RAM ({@link
 * AgvnMemoryWatch}) and heat, by the same rules ({@link AgvnHeatRules}; {@link SessionGuard} for real danger). Heat is
 * told in one bar, once a game, and with "Máy bố, bố biết" not for a day ({@link AgvnHeatAck}): the Windows games' dialog
 * would take the focus, which stops some of these engines. The bar offers "30 FPS, mát máy" where the game can.
 */
final class AgvnLightGuards {
    private static final long POLL_S = 10;
    private static final File CPUFREQ = new File("/sys/devices/system/cpu/cpufreq");

    /** What the heat bar says and offers. */
    enum Offer { LATER, ACK, COOL }

    private final AgvnLightTools tools;
    private final Activity activity;
    private final AgvnMemoryWatch memory;
    private final AgvnHeatRules rules = new AgvnHeatRules();
    private final SessionGuard danger = new SessionGuard();
    private final Consumer<String> log;
    private ScheduledExecutorService poller;
    /** A warning that waits for another bar to go; null for none. */
    private volatile Runnable due;

    AgvnLightGuards(AgvnLightTools tools) {
        this.tools = tools;
        activity = tools.activity;
        // a web game's memory is WebView's own process's, which the app cannot see
        memory = new AgvnMemoryWatch(activity, tools.host::leave, !AgvnHtmlGame.RUNNER_HTML.equals(tools.host.runner()));
        log = AgvnLightSession.keeper(activity.getApplicationContext(), "heat", 3);
    }

    synchronized void start() {
        memory.start();
        if (poller != null) return;
        poller = Executors.newSingleThreadScheduledExecutor();
        poller.scheduleWithFixedDelay(this::poll, POLL_S, POLL_S, TimeUnit.SECONDS);
    }

    synchronized void stop() {
        memory.stop();
        if (poller != null) poller.shutdownNow();
        poller = null;
    }

    private void poll() {
        try {
            float cap = AgvnHeatRules.fastestCap(CPUFREQ), battery = ThermalMonitor.batteryTempC(activity);
            float headroom = ThermalMonitor.headroom(activity);
            AgvnHeatRules.Reason reason = rules.feed(SystemClock.uptimeMillis(), cap, headroom, battery);
            boolean severe = danger.feed(new SessionGuard.Sample(battery, ThermalMonitor.thermalStatus(activity), headroom, -1),
                    System.currentTimeMillis()) == SessionGuard.Decision.WARN_THERMAL;
            if (severe || reason != AgvnHeatRules.Reason.NONE) {
                boolean charging = ThermalMonitor.charging(activity);
                log.accept((severe ? "nóng nhiều" : reason.name()) + ": CPU tối đa " + cap + ", headroom " + headroom + ", pin "
                        + battery + " °C" + (charging ? ", đang sạc" : ""));
                if (!AgvnHeatAck.quiet(activity) && AgvnHeatWatch.firstHeatWarning(activity))
                    due = () -> show(severe, reason, cap, charging);
            }
            Runnable bar = due;
            if (bar != null) activity.runOnUiThread(() -> { // not in place of a bar the player has not answered
                if (due != bar || AgvnWarningBar.isUp(activity)) return;
                due = null;
                bar.run();
            });
        } catch (RuntimeException e) {
            Log.w("AGVN", "light game: heat not read", e);
        }
    }

    private void show(boolean severe, AgvnHeatRules.Reason reason, float cap, boolean charging) {
        boolean capped = reason == AgvnHeatRules.Reason.CPU_CAPPED;
        StringBuilder detail = new StringBuilder(severe ? activity.getString(R.string.agvn_guard_thermal)
                : capped ? activity.getString(R.string.agvn_heat_capped, Math.round(cap * 100)) : activity.getString(R.string.agvn_heat_hot));
        if (charging) detail.append('\n').append(activity.getString(R.string.agvn_heat_charging));
        List<AgvnWarningBar.Choice> choices = new ArrayList<>();
        for (Offer offer : offers(severe, tools.cool != null && !tools.cool.on())) {
            if (offer == Offer.COOL) detail.append('\n').append(activity.getString(R.string.agvn_nc_cool_heat));
            if (offer == Offer.ACK) detail.append('\n').append(activity.getString(R.string.agvn_guard_heat_ack_note));
            choices.add(offer == Offer.COOL ? new AgvnWarningBar.Choice(R.string.agvn_nc_cool, () -> tools.cool.set(true))
                    : offer == Offer.ACK ? new AgvnWarningBar.Choice(R.string.agvn_guard_heat_ack, () -> AgvnHeatAck.acknowledge(activity))
                    : new AgvnWarningBar.Choice(R.string.agvn_heat_later, null));
        }
        AgvnWarningBar.show(activity, activity.getString(severe ? R.string.agvn_guard_thermal_title
                : capped ? R.string.agvn_heat_title_capped : R.string.agvn_heat_title_hot), detail.toString(),
                choices.toArray(new AgvnWarningBar.Choice[0]));
    }

    /** The bar's buttons, in order. Pure Java. */
    static List<Offer> offers(boolean severe, boolean canCool) {
        List<Offer> offers = new ArrayList<>();
        offers.add(severe ? Offer.ACK : Offer.LATER);
        if (canCool) offers.add(Offer.COOL);
        return offers;
    }
}
