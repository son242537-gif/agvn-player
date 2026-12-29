/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.Callback;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * When a game was last played (its card's "lastRunAt"), how often and how long ({@link AgvnPlayRecord}). Every way to
 * start a game comes through XServerDisplayActivity: the library, the game's page, Big Picture, an icon on the home
 * screen, "Tự sửa lỗi". So a start is noted there, for a light game too, before it goes on to its runner. Only two of
 * those ways noted the last play of a light game, and none how long it was played; the numbers of the others were kept
 * under the game's name.
 */
public final class AgvnPlayTime {
    /** The preferences that keep what was counted up to version 0.1.148, by the game's name. */
    private static final String OLD = "playtime_stats";
    /** One write after the other, off the screen's thread. */
    static final ExecutorService DISK = Executors.newSingleThreadExecutor();

    private AgvnPlayTime() {}

    /** {@code a} has handed its game on to "Chạy nhẹ", whose own process counts the time ({@link AgvnLightSession}). */
    public static void startedLight(Activity a) {
        File card = new File(a.getIntent().getStringExtra("shortcut_path"));
        String id = AgvnHtmlGame.readExtras(card).get("uuid");
        Map<String, String> now = new HashMap<>();
        now.put("lastRunAt", String.valueOf(System.currentTimeMillis()));
        if (id == null || id.isEmpty()) now.put("uuid", id = UUID.randomUUID().toString()); // a card made from a .lnk
        AgvnDesktopExtras.put(card, now);
        count(a, id, card);
    }

    /** The Windows game {@code s} starts in {@code a}, which has put the last play on its card. */
    public static void started(Activity a, Shortcut s) {
        s.genUUID();
        count(a, s.getExtra("uuid"), s.file);
        AgvnPlayClock.follow(a);
    }

    private static void count(Context ctx, String id, File card) {
        Context app = ctx.getApplicationContext();
        String name = FileUtils.getBasename(card.getPath());
        DISK.execute(() -> {
            try {
                if (AgvnPlayRecord.read(dir(app), id) == null) takeOver(app, id, name, shared(app, name));
            } catch (RuntimeException e) {
                Log.w("AGVN", "old play time not taken over: " + name, e);
            }
            AgvnPlayRecord.add(dir(app), id, 0, 1);
            AgvnSaveKeeper.starts(app, id, card);
        });
    }

    /** What is known of the game {@code id}, called {@code name}. Reads a file: not on the screen's thread. */
    public static AgvnPlayRecord of(Context ctx, String id, String name) {
        return AgvnPlayRecord.of(dir(ctx), id, old(ctx).getAll(), name);
    }

    /** {@link #of} the game {@code s}, read off the screen's thread, for {@code shown} on it. */
    public static void read(Context ctx, Shortcut s, Callback<AgvnPlayRecord> shown) {
        DISK.execute(() -> {
            AgvnPlayRecord played = of(ctx, AgvnHtmlGame.readExtras(s.file).get("uuid"), s.name);
            new Handler(Looper.getMainLooper()).post(() -> shown.call(played));
        });
    }

    /**
     * What was counted under {@code name} is the game's own from now on, and no later game of that name gets it; {@code
     * keep}: another card has the name too, and what it shows stays.
     */
    static void takeOver(Context ctx, String id, String name, boolean keep) {
        if (AgvnPlayRecord.takeOver(dir(ctx), id, old(ctx).getAll(), name) && !keep)
            old(ctx).edit().remove(name + AgvnPlayRecord.OLD_TIME).remove(name + AgvnPlayRecord.OLD_STARTS).apply();
    }

    private static SharedPreferences old(Context ctx) {
        return ctx.getSharedPreferences(OLD, Context.MODE_PRIVATE);
    }

    /** True when cards in two environments have the name: copied before a copy got a name of its own. */
    private static boolean shared(Context ctx, String name) {
        int cards = 0;
        for (File desktop : AgvnDuplicate.desktops(ctx)) if (new File(desktop, name + ".desktop").isFile()) cards++;
        return cards > 1;
    }

    static File dir(Context ctx) {
        return new File(ctx.getFilesDir(), "agvn/played");
    }
}
