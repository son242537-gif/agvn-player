/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.text.format.DateFormat;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;

/**
 * What a game's card says under its name, in words a player knows: how it runs, when it was last played, how long in
 * all. It said "Proton 9 arm64ec · Vulkan", also of a game that runs light, without either.
 */
public final class AgvnCardText {
    private static final long MINUTE_MS = 60_000;

    private AgvnCardText() {}

    /**
     * "Chạy nhẹ" or "Chạy bằng Windows", and below it "Chơi hôm qua · tổng 3 giờ 20 phút", for a game last started at
     * {@code last} and played for {@code time} ms; {@code narrow}: the total on a line of its own.
     */
    public static String lines(Context ctx, boolean light, long last, long time, boolean narrow) {
        String total = last > 0 ? total(ctx, time) : "";
        return ctx.getString(light ? R.string.agvn_nc_lib_mode_light : R.string.agvn_nc_lib_mode_windows)
                + "\n" + last(ctx, last) + (total.isEmpty() ? "" : (narrow ? "\n" : " · ") + total);
    }

    /** The {@link #lines} of {@code s}, as its card and its play time are now. Reads files: not on the UI thread. */
    public static String of(Context ctx, Shortcut s) {
        Map<String, String> card = AgvnHtmlGame.readExtras(s.file);
        String last = card.get("lastRunAt");
        return lines(ctx, AgvnHtmlGame.isLight(card.get(AgvnHtmlGame.EXTRA_RUNNER)), last != null && last.matches("\\d{1,18}")
                ? Long.parseLong(last) : 0, AgvnPlayTime.of(ctx, card.get("uuid"), s.name).time, false);
    }

    /**
     * The engine of a game that runs light ("RPG Maker MV"), for who helps the player; null for one in Windows. Reads
     * files: not on the UI thread.
     */
    public static String lightEngine(Context ctx, Shortcut s) {
        if (!AgvnHtmlGame.isLight(s.getExtra(AgvnHtmlGame.EXTRA_RUNNER))) return null;
        String engine = AgvnEngineLogs.engine(s);
        return engine.isEmpty() || engine.equals(GameExeResolver.Engine.UNKNOWN.name()) ? "HTML" // a page of its own
                : AgvnImportEntry.engineLabel(ctx, GameExeResolver.Engine.valueOf(engine));
    }

    private static String last(Context ctx, long last) {
        if (last <= 0) return ctx.getString(R.string.agvn_nc_lib_played_never);
        long days = days(last, System.currentTimeMillis(), ZoneId.systemDefault());
        if (days == 0) return ctx.getString(R.string.agvn_nc_lib_played_today);
        if (days == 1) return ctx.getString(R.string.agvn_nc_lib_played_yesterday);
        if (days < 7) return ctx.getString(R.string.agvn_nc_lib_played_days, (int) days);
        return ctx.getString(R.string.agvn_nc_lib_played_on, DateFormat.getDateFormat(ctx).format(new Date(last)));
    }

    /** "" for less than a minute. */
    private static String total(Context ctx, long time) {
        int[] parts = hoursAndMinutes(time);
        if (parts[0] == 0) return parts[1] == 0 ? "" : ctx.getString(R.string.agvn_nc_lib_total_minutes, parts[1]);
        return parts[1] == 0 ? ctx.getString(R.string.agvn_nc_lib_total_hours, parts[0])
                : ctx.getString(R.string.agvn_nc_lib_total_hours_minutes, parts[0], parts[1]);
    }

    /** Midnights between two times where the phone is; 0 when the phone's clock was set back since. */
    static long days(long last, long now, ZoneId zone) {
        return Math.max(0, ChronoUnit.DAYS.between(Instant.ofEpochMilli(last).atZone(zone).toLocalDate(),
                Instant.ofEpochMilli(now).atZone(zone).toLocalDate()));
    }

    /** From ten hours on the minutes say nothing more. */
    static int[] hoursAndMinutes(long time) {
        long minutes = Math.max(0, time) / MINUTE_MS, hours = minutes / 60;
        return new int[]{(int) hours, hours < 10 ? (int) (minutes % 60) : 0};
    }
}
