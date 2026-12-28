/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.webkit.WebView;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * An error has stopped a web game (window.__agvnFatal: html-compat.js, html-recover.js, html-stop.js): a bar over it
 * says so and offers at once what "Tự sửa lỗi" offered only back in the library, "Chạy bằng Windows" and "Gửi nhật ký",
 * as the other "Chạy nhẹ" runners do. One row of buttons at the top: the engine's own message and its Retry button, in
 * the middle of the screen, stay in reach, and once Retry gets the game going again the bar goes. The library does not
 * ask again about an error the player answered here. On the UI thread, but the files.
 */
final class AgvnHtmlStop {
    /** Fixes of the problem catalogue, and its problem for a file the game lacks. */
    static final String WINDOWS = "run-windows", LOGS = "send-logs", FILES = "corrupt-files";
    /** How much of a page game's error the bar shows. */
    private static final int BRIEF = 120;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private final AgvnHtmlActivity activity;
    private final WebView web;
    private final File folder;
    private final boolean rpgMaker, electron;
    /** The error the game stands still for; "" while it runs. */
    private String error = "";
    private boolean up;
    /** "Đóng": no more bars in this session; the library still hears of a later error, and of a game that went on. */
    private boolean closed;

    private AgvnHtmlStop(AgvnHtmlActivity activity, WebView web, File folder, boolean rpgMaker, boolean electron) {
        this.activity = activity;
        this.web = web;
        this.folder = folder;
        this.rpgMaker = rpgMaker;
        this.electron = electron;
    }

    /** Looks for an error every {@link AgvnHtmlConsole#FATAL_POLL_MS} until the game is left. */
    static void watch(AgvnHtmlActivity activity, WebView web, File folder, boolean rpgMaker, boolean electron) {
        new AgvnHtmlStop(activity, web, folder, rpgMaker, electron).next();
    }

    private void next() {
        web.postDelayed(() -> {
            if (over()) return;
            web.evaluateJavascript(AgvnHtmlConsole.FATAL, v -> {
                if (over()) return;
                seen(AgvnHtmlConsole.unquote(v));
                next();
            });
        }, AgvnHtmlConsole.FATAL_POLL_MS);
    }

    private boolean over() {
        return activity.isFinishing() || activity.isDestroyed();
    }

    private void seen(String now) {
        if (now.equals(error)) return;
        error = now;
        if (up) AgvnWarningBar.hide(activity);
        up = false;
        IO.execute(() -> {
            if (now.isEmpty()) AgvnLightSession.wentOn(activity);
            else look(now);
        });
    }

    /** The error is kept for "Tự sửa lỗi", and the bar offers what the library would for it. Off the UI thread. */
    private void look(String stop) {
        try {
            AgvnLightSession.error(activity, stop);
            Properties session = AgvnLightSession.read(activity);
            Shortcut s = AgvnLightDoctor.game(activity, session);
            AgvnProblemCatalog.Finding f = AgvnDoctor.catalog(activity).find(AgvnLightDoctor.evidence(session, null, null));
            List<String> fixes = new ArrayList<>();
            if (s != null && f != null) for (AgvnFixes.Fix fix : AgvnFixes.applicable(activity, s, f, AgvnGoodConfig.load(activity, s)))
                fixes.add(fix.id);
            activity.runOnUiThread(() -> show(stop, f != null && FILES.equals(f.id()), offers(fixes, electron), s));
        } catch (RuntimeException e) {
            Log.w("AGVN", "stopped web game: no bar", e);
        }
    }

    /**
     * The bar's buttons, in order: Windows when it is among the library's {@code fixes} (the game has an exe, and
     * Windows was not tried in vain), and always the logs, first for an Electron game, which often freezes on Windows.
     */
    static List<String> offers(List<String> fixes, boolean electron) {
        if (!fixes.contains(WINDOWS)) return Collections.singletonList(LOGS);
        return electron ? Arrays.asList(LOGS, WINDOWS) : Arrays.asList(WINDOWS, LOGS);
    }

    /** {@code files}: the game lacks a file, which the library explains at length once the game is left. */
    private void show(String stop, boolean files, List<String> offers, Shortcut s) {
        if (closed || over() || !stop.equals(error)) return; // the last: the game went on meanwhile
        List<AgvnWarningBar.Choice> choices = new ArrayList<>();
        for (String offer : offers) choices.add(offer.equals(WINDOWS)
                ? new AgvnWarningBar.Choice(R.string.agvn_runner_confirm_yes, () -> windows(stop, s))
                : new AgvnWarningBar.Choice(R.string.agvn_logs_send, () -> {
                    answered(stop, files);
                    String name = activity.getIntent().getStringExtra("shortcut_name");
                    AgvnLogShare.share(activity, name != null ? name : "", folder, () -> show(stop, files, offers, s));
                }));
        choices.add(new AgvnWarningBar.Choice(R.string.agvn_close, () -> {
            answered(stop, files);
            closed = true;
        }));
        AgvnWarningBar.show(activity, activity.getString(R.string.agvn_rgss_failed_title), detail(stop, files, offers),
                false, choices.toArray(new AgvnWarningBar.Choice[0]));
        up = true;
    }

    private String detail(String stop, boolean files, List<String> offers) {
        if (stop.equals(activity.getString(R.string.agvn_ui_agvn1_html_gl_lost_again))) return stop; // says what to do
        int text = files ? R.string.agvn_nc_stop_files : !offers.contains(WINDOWS) ? R.string.agvn_nc_stop_logs
                : offers.get(0).equals(WINDOWS) ? R.string.agvn_nc_stop_windows : R.string.agvn_nc_stop_logs_windows;
        String brief = stop.length() > BRIEF ? stop.substring(0, BRIEF) + "…" : stop;
        return activity.getString(text) + (rpgMaker ? "" : "\n" + brief); // RPG Maker has the error on its own screen
    }

    private void answered(String stop, boolean files) {
        up = false;
        if (!files) IO.execute(() -> AgvnLightSession.shown(activity, stop));
    }

    /** The game goes on in Windows; back here with the same error, Windows is not offered again. */
    private void windows(String stop, Shortcut s) {
        answered(stop, false);
        IO.execute(() -> {
            Properties state = AgvnGoodConfig.load(activity, s);
            AgvnGoodConfig.addTried(state, WINDOWS);
            AgvnGoodConfig.save(activity, s, state);
        });
        activity.switchToWindows();
    }
}
