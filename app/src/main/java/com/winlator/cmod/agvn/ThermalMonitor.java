/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;

/**
 * Temperature signals an ordinary app may read without extra permissions: battery temperature (sticky
 * broadcast), PowerManager thermal status (API 29+) and thermal headroom (API 30+). dumpsys thermalservice
 * needs the DUMP permission and is therefore not used.
 */
public final class ThermalMonitor {
    private ThermalMonitor() {}

    public static SessionGuard.Sample sample(Context ctx) {
        return new SessionGuard.Sample(batteryTempC(ctx), thermalStatus(ctx), headroom(ctx), RamGuard.getAvailableRamMb(ctx));
    }

    public static float batteryTempC(Context ctx) {
        try {
            Intent battery = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int tenths = battery != null ? battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE) : Integer.MIN_VALUE;
            return tenths == Integer.MIN_VALUE ? Float.NaN : tenths / 10f;
        } catch (RuntimeException e) {
            return Float.NaN;
        }
    }

    public static int thermalStatus(Context ctx) {
        if (Build.VERSION.SDK_INT < 29) return -1;
        PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
        return pm != null ? pm.getCurrentThermalStatus() : -1;
    }

    /** Android's thermal guide: "You shouldn't call it more than once every 10 seconds", else it may answer NaN. */
    static final long HEADROOM_EVERY_MS = 10_000;
    private static float lastHeadroom = Float.NaN;
    private static long lastHeadroomMs = Long.MIN_VALUE / 2;

    /**
     * Asked once in {@link #HEADROOM_EVERY_MS}, whichever guard wants it; in between the last answer holds, NaN too: a NaN
     * was asked again 2 s later, so a phone that wants to be asked seldom never came to give a number.
     */
    public static synchronized float headroom(Context ctx) {
        if (Build.VERSION.SDK_INT < 30) return Float.NaN;
        long now = android.os.SystemClock.uptimeMillis();
        if (!mayAsk(lastHeadroomMs, now)) return lastHeadroom;
        PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
        lastHeadroom = pm != null ? pm.getThermalHeadroom(10) : Float.NaN;
        lastHeadroomMs = now;
        return lastHeadroom;
    }

    static boolean mayAsk(long askedMs, long nowMs) {
        return nowMs - askedMs >= HEADROOM_EVERY_MS;
    }

    /** Plugged into a charger or a USB port. */
    public static boolean charging(Context ctx) {
        try {
            Intent battery = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            return battery != null && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
