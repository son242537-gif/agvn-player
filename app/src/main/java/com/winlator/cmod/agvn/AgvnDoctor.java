/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;

/**
 * "Tự sửa lỗi": when a Windows game ends badly, finds what went wrong ({@link AgvnProblemCatalog}) and leaves it for
 * the library to ask the player about after the app restarts ({@link AgvnDoctorDialog}). A game that ended well keeps
 * its settings as the ones that work ({@link AgvnGoodConfig}).
 */
public final class AgvnDoctor {
    private static final String TAG = "AGVN";
    /** Settings a lower Đồ họa step changes: when only they changed and the game then refused to start, the screen did it. */
    private static final List<String> SCREEN_KEYS = Arrays.asList("screenSize", AgvnQuality.EXTRA_QUALITY, "nativeFpsLimit",
            "nativeFpsLimiterEnabled");
    static final int ENGINE_LOG_BYTES = 16 * 1024, SMALL_SCREEN_LINES = 480;
    static final long KILL_RECENT_MS = 24 * 3600_000L;
    /** Free RAM under the RAM bar's level this shortly before a game ended by itself: memory most likely ended it. */
    static final long LOW_RAM_RECENT_MS = 30_000;
    private static AgvnProblemCatalog catalog;

    private AgvnDoctor() {}

    static synchronized AgvnProblemCatalog catalog(Context ctx) {
        if (catalog != null) return catalog;
        try (Reader in = new InputStreamReader(ctx.getAssets().open(AgvnProblemCatalog.ASSET), StandardCharsets.UTF_8)) {
            catalog = AgvnProblemCatalog.parse(in);
        } catch (Exception e) {
            Log.w(TAG, "game-problems.json not read", e);
            catalog = AgvnProblemCatalog.parse(new StringReader("{}"));
        }
        String lang = AgvnLanguage.textLanguage(ctx); // its texts in the app's language (AgvnLanguage)
        if (!lang.equals(AgvnLanguage.VIETNAMESE)) {
            try (Reader in = new InputStreamReader(ctx.getAssets().open("agvn/game-problems-" + lang + ".json"),
                    StandardCharsets.UTF_8)) {
                catalog.localize(in);
            } catch (Exception e) {
                Log.i(TAG, "no game-problems text for " + lang);
            }
        }
        return catalog;
    }

    /** The language changed: the texts are read again (AgvnLanguage). */
    static synchronized void forgetCatalog() {
        catalog = null;
    }

    /** True when a game left a problem to ask about (MainActivity then stays in front of Big Picture). */
    public static boolean hasPending(Context ctx) {
        return AgvnDoctorStore.hasPending(ctx);
    }

    /** "Mở lại game ngay": the library starts {@code s} again as soon as it shows (AgvnDoctorDialog). */
    static void requestRelaunch(Context ctx, Shortcut s) {
        AgvnDoctorStore.relaunch(ctx, s);
    }

    /** A "Chạy nhẹ" game's end ({@link AgvnLightDoctor}): its problem, if any, is asked about at the library. */
    static void diagnoseLight(Context ctx, Shortcut s, AgvnEvidence ev) {
        AgvnProblemCatalog.Finding f = catalog(ctx).find(ev);
        if (f == null) return;
        Log.i(TAG, "doctor: " + f.id() + " for " + s.name);
        if (AgvnMemorySaver.ranOutOfRam(f.id())) AgvnMemorySaver.markRamShort(s, f.id() + ": " + ev.ramBasis(null));
        AgvnDoctorStore.ask(ctx, s, f);
    }

    /** The game ends (XServerDisplayActivity.exit), before its session log closes. Never throws. */
    public static void afterGame(Context ctx, Shortcut s) {
        if (s == null || AgvnSilentStart.again()) return; // Wine hung, and starts again: nothing to say of the game
        try {
            Map<String, String> ranWith = AgvnSessionTrack.settings();
            if (ranWith.isEmpty()) ranWith = AgvnGoodConfig.snapshot(s);
            String screen = ranWith.containsKey("screenSize") ? ranWith.get("screenSize") : s.container.getScreenSize();
            AgvnEvidence ev = evidence(s, screen, AgvnClosing.lines(), AgvnClosing.crash(), System.currentTimeMillis());
            if (!ev.crashed && !AgvnWineTail.get().crash().isEmpty()) AgvnSessionLog.event("Game văng ("
                    + AgvnCrashScan.describe(AgvnWineTail.get().crash()) + ") lúc app đang đóng game: không tính là lỗi");
            if (AgvnGodotGame.learn(s, ev.lines)) ev.engine = s.getExtra(AgvnGameImporter.EXTRA_ENGINE); // its error box said so
            ev.lines.addAll(engineLogTails(s, AgvnSessionTrack.startMs()));
            String unity = AgvnSessionTrack.engineCrash(); // seen while the game played, else in its log now
            if (unity == null) unity = AgvnUnityCrashFiles.inLogs(AgvnEngineLogs.of(s), AgvnSessionTrack.startMs(), AgvnClosing.logs());
            AgvnUnityCrash.into(ev, unity);
            AgvnGodotGame.version(ev, AgvnEngineLogs.exe(s), AgvnEngineLogs.gameDir(s));
            ev.godotSwitched = AgvnFixEdits.godotSwitched(ranWith.get("execArgs"));
            ev.frozenCpu = AgvnFrozenRest.cpu();
            ev.filesOpened = AgvnFileLoad.openedWithin(android.os.SystemClock.uptimeMillis(), AgvnEvidence.LOADING_FILES_MS);
            if (ev.stillLoading()) AgvnSessionLog.event("Game không vẽ khung nào " + ev.frozenS + " giây trước khi tắt"
                    + " nhưng vẫn đang nạp (" + AgvnStillLoading.basis(ev) + "): chưa phải đứng hình");
            else if (ev.frozeAtEnd()) AgvnSessionLog.event("Game đứng hình " + ev.frozenS + " giây trước khi tắt (người chơi "
                    + "bấm " + ev.frozenPresses + " lần mà hình không đổi): không tính là lần chạy tốt");
            if (ev.movieEnd()) AgvnSessionLog.event("Game tắt " + ev.movieEndMs / 1000.0
                    + " giây sau khi Wine bắt đầu mở phim: không tính là lần chạy tốt");
            if (AgvnDirectRun.done(s.file, ev)) return; // an installer or a tool opened in the file manager, its work done
            diagnose(ctx, s, ev, ranWith, true);
        } catch (RuntimeException e) {
            Log.w(TAG, "doctor: game end not read", e);
            // the session's log goes with a report; some phones show nothing the app writes to Android's (HyperOS)
            AgvnSessionLog.event("Tự sửa lỗi không đọc được lần chơi này: " + e + " ở " + Arrays.stream(e.getStackTrace())
                    .limit(4).map(StackTraceElement::toString).collect(Collectors.joining(" < ")));
        }
    }

    /**
     * A session found unfinished at the next start (AgvnSessionLog.finishPending; {@code dir} its folder). A Unity crash
     * is asked about however the app ended; else Android's end, or, swiped away, Wine's kept lines (Support Pregnancy
     * School's "Assertion failed! vkCreateShaderModule" box went unasked, Mali-G615, 09/10/2026).
     */
    static void afterKill(Context ctx, String notes, File dir) {
        try {
            long start = AgvnSessionNotes.value(notes, "start", 0);
            Shortcut s = AgvnRelaunch.find(ctx,
                    (int) AgvnSessionNotes.value(notes, "container", -1), AgvnSessionNotes.text(notes, "shortcut"));
            if (s == null) return;
            Properties state = AgvnGoodConfig.load(ctx, s);
            if (System.currentTimeMillis() - start > KILL_RECENT_MS) { // too long ago to ask about
                AgvnTune.ended(ctx, s, state, false);
                return;
            }
            String crash = AgvnUnityCrashFiles.inLogs(AgvnSessionNotes.engineLogs(notes, start), start);
            AgvnExitReason.Exit exit = AgvnSessionNotes.removedByPlayer(notes) ? null : AgvnExitReason.exit(ctx, start);
            List<String> wine = AgvnWineTail.saved(dir);
            if (exit == null && crash == null && wine.isEmpty() // nothing told, as on the phones an update stopped
                    && AgvnGoodParts.finding(ctx, s, state) == null) {
                AgvnTune.ended(ctx, s, state, false);
                return;
            }
            AgvnEvidence ev = new AgvnEvidence();
            ev.engine = s.getExtra(AgvnGameImporter.EXTRA_ENGINE);
            ev.ramSaved = AgvnMemorySaver.ranOut(s);
            ev.lines.addAll(engineLogTails(s, start));
            ev.lines.addAll(wine);
            AgvnUnityCrash.into(ev, crash);
            ev.killedReason = crash == null && exit != null ? exit.cause() : -1; // a dead game: its crash, not Android's end
            ev.killedImportance = crash == null && exit != null ? exit.importance : 0;
            diagnose(ctx, s, ev, AgvnGoodConfig.snapshot(s), false);
        } catch (RuntimeException e) {
            Log.w(TAG, "doctor: app end not read", e);
        }
    }

    /** {@code now}: the settings the session ran with; {@code timed}: the app saw the session end, so its length is known. */
    private static void diagnose(Context ctx, Shortcut s, AgvnEvidence ev, Map<String, String> now, boolean timed) {
        if (AgvnOpenGlCheck.zinkFailed(ev.lines)) AgvnOpenGlCheck.failed(ctx, s); // no more WineD3D with this driver
        boolean noFreedreno = AgvnOpenGlCheck.freedrenoFailed(ev.lines) && AgvnOpenGlCheck.freedrenoFailed(ctx); // new
        if (noFreedreno && timed && ev.endedEarly()) { // the game failed for it alone: nothing else to say of it
            boolean again = AgvnAutoStart.again(ctx, s); // at once, now with another OpenGL driver
            AgvnSessionLog.event("Driver OpenGL freedreno không mở được GPU của máy này: từ giờ app dùng driver OpenGL khác"
                    + (again ? ", và game được mở lại ngay" : ""));
            AgvnProblemCatalog.Finding switched = catalog(ctx).finding(AgvnOpenGlCheck.SWITCHED, Collections.emptyMap());
            if (!again && switched != null) AgvnDoctorStore.ask(ctx, s, switched); // else the game closed without a word
            return;
        }
        if (timed && AgvnAutoFix.ended(ctx, s, ev, now)) return; // the fix the app tried by itself went back
        if (timed && AgvnRepairEnd.afterGame(ctx, s, ev, now)) return; // the fix on trial went back: its report goes on
        Properties state = AgvnGoodConfig.load(ctx, s);
        List<String> changed = AgvnGoodConfig.changed(AgvnGoodConfig.asRun(AgvnGoodConfig.good(state), s.container),
                AgvnGoodConfig.asRun(now, s.container));
        // "changed" is the player's doing: not what the doctor's own fixes tried since the last good run set
        ev.changed = AgvnGoodConfig.hasGood(state)
                && !Collections.disjoint(changed, AgvnGoodConfig.changedByPlayer(state, now));
        AgvnProblemCatalog.Finding f = catalog(ctx).find(ev);
        if (timed) AgvnFixMemory.afterGame(ctx, state, now, f == null && ev.good(), f != null ? f.id() : null);
        if (timed && AgvnFailedFix.ended(state, now, AgvnRepairEnd.endedTooSoon(ev, f != null), AgvnUpdater.installedCode(ctx)))
            AgvnGoodConfig.save(ctx, s, state);
        if (f == null) f = AgvnGoodParts.finding(ctx, s, state); // only that it shows nothing since the app's update
        if (f == null) {
            if (timed && ev.endedByGame && ev.seconds < AgvnEvidence.GOOD_AFTER_S)
                AgvnSessionLog.event(AgvnOwnWindow.closedSoon(ev.seconds, AgvnGameEnd.told())); // what a report can tell
            boolean again = timed && AgvnDoctorStore.relaunchAsked(ctx, s, AgvnSessionTrack.startMs());
            if (timed && !again) AgvnRepairAsk.leave(ctx, s, state); // did the fix on trial help? Left unanswered
            if (keepsGood(ev, state, again || AgvnTuneRules.isBack(state))) {
                AgvnGoodConfig.setGood(state, AgvnGoodConfig.asLeft(now, AgvnGoodConfig.snapshot(s)));
                AgvnGoodConfig.save(ctx, s, state);
            }
            AgvnTune.ended(ctx, s, state, false); // swiped away too: else its change stayed unmeasured for good
            return;
        }
        AgvnTune.ended(ctx, s, state, true); // a change measured for a slow game goes back
        String screen = now.containsKey("screenSize") ? now.get("screenSize") : s.container.getScreenSize();
        boolean differs = AgvnGoodConfig.hasGood(state) && !changed.isEmpty();
        if (refusedScreen(asChanged(f.id(), differs), differs, changed, screen,
                AgvnGoodConfig.good(state).get("screenSize"))) {
            state.setProperty(AgvnGoodConfig.TOO_SMALL, screen);
            AgvnGoodConfig.save(ctx, s, state);
        }
        if (AgvnOpenGlCheck.keepShort(ctx, s, state, f.id(), now)) AgvnGoodConfig.save(ctx, s, state); // no more WineD3D
        AgvnSessionLog.event("Tự sửa lỗi: " + f.id() + " – " + f.title()
                + AgvnStartStep.note(f.params, AgvnLaunchSteps.reached(AgvnSessionTrack.firstFrameMs())));
        Log.i(TAG, "doctor: " + f.id() + " for " + s.name);
        if (AgvnMemorySaver.ranOutOfRam(f.id())) { // its next starts save the most RAM
            String basis = ev.ramBasis(timed ? AgvnGameEnd.told() : null);
            AgvnSessionLog.event("Căn cứ kết luận hết RAM: " + basis);
            AgvnMemorySaver.markRamShort(s, f.id() + ": " + basis);
        }
        AgvnRuntimeFiles.into(f, s, ev.lines); // the DLL it lacks: is its installer in the game's folder?
        AgvnAutoFix.failed(s, state, f, ev, now, timed); // twice the same: the next start tries a fix by itself
        AgvnGoodConfig.save(ctx, s, state);
        AgvnDoctorStore.ask(ctx, s, f);
    }

    /**
     * True when a session that ended well is kept as the game's good settings. Not while a fix the player's report is
     * trying is on the game: only their answer tells whether it works ({@link AgvnRepair#fixed}). Not when the app
     * closed the game to start it again ({@code relaunch}: "Mở lại game ngay" after a fix, or "Chạy lại, tắt bộ nhớ chia
     * sẻ"): that session was cut short for what was wrong with it. Both were kept before (audit of 20/11/2026).
     */
    static boolean keepsGood(AgvnEvidence ev, Properties state, boolean relaunch) {
        return ev.good() && AgvnRepair.trying(state).isEmpty() && !relaunch;
    }

    /**
     * {@code problem} as {@link #refusedScreen} reads it: "no-start" of a game whose settings differ from the good ones
     * only by the doctor's own fix (Đồ họa one step down) is still the game refusing that screen.
     */
    static String asChanged(String problem, boolean differs) {
        return differs && problem.equals("no-start") ? "no-start-after-change" : problem;
    }

    /** True when the game refused this screen size: "low-resolution", or only the screen got smaller before it failed. */
    static boolean refusedScreen(String problem, boolean changed, List<String> changedKeys, String screen, String goodScreen) {
        if (problem.equals("low-resolution")) return true;
        if (!problem.equals("no-start-after-change") || !changed || !SCREEN_KEYS.containsAll(changedKeys)) return false;
        return AgvnGoodConfig.pixels(screen) > 0 && AgvnGoodConfig.pixels(screen) < AgvnGoodConfig.pixels(goodScreen);
    }

    /** {@code screen}: the game's screen size as it ran ("854x480"). */
    static AgvnEvidence evidence(Shortcut s, String screen, List<String> tail, List<String> crash, long nowMs) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.lines.addAll(tail);
        ev.lines.addAll(crash);
        ev.engine = s.getExtra(AgvnGameImporter.EXTRA_ENGINE);
        String crashed = AgvnCrashScan.describe(crash);
        ev.crashed = crashed != null;
        if (crashed != null) ev.params.put("crash", crashed);
        ev.endedByGame = AgvnSessionTrack.endedByGame();
        ev.playerQuit = AgvnSessionTrack.playerQuit();
        ev.started = AgvnSessionTrack.started();
        ev.bigWindowSeen = AgvnSessionTrack.bigWindowSeen();
        ev.windowSeen = AgvnOwnWindow.seen();
        ev.unseen = AgvnSessionTrack.unseen();
        ev.seconds = AgvnSessionTrack.seconds(nowMs);
        ev.stopped = AgvnSessionTrack.stopped(System.nanoTime());
        ev.smallScreen = screenLines(screen) < SMALL_SCREEN_LINES;
        ev.params.put("screen", screen.replace('x', '×'));
        ev.lowRamFreeMb = AgvnSessionTrack.lowRamFreeMb(nowMs, LOW_RAM_RECENT_MS);
        ev.ramSaved = AgvnMemorySaver.ranOut(s);
        ev.frozenS = AgvnSessionTrack.frozenSecondsAtEnd();
        ev.shownS = AgvnSessionTrack.shownSecondsAtEnd();
        ev.stretchS = AgvnSessionTrack.lastStretchSecondsAtEnd();
        ev.stretchPresses = AgvnSessionTrack.pressesInLastStretch();
        ev.frozenPresses = AgvnSessionTrack.pressesWithoutFrame();
        ev.hung = AgvnStartHang.hung();
        AgvnStillLoading.into(ev, AgvnSessionTrack.endMs()); // what it still took in then
        ev.calmMs = AgvnMemoryWatch.sincePlayerInput(AgvnSessionTrack.endMs());
        ev.tilerOoms = AgvnWineTail.get().tilerOoms();
        ev.chromium = GameExeResolver.chromiumShell(AgvnEngineLogs.gameDir(s)); // Electron, NW.js: "Chạy nhẹ" may take its page
        String helper = AgvnExeMain.helperName(s); // UnityCrashHandler64.exe started, no game beside it
        ev.helperExe = helper != null;
        if (helper != null) ev.params.put("exe", helper);
        AgvnGuarded.into(ev, s);
        ev.newMediaSource = AgvnMediaFoundation.canReadOldWay(s); // as the game is now: the bar may have switched it already
        AgvnMlangFix.evidence(ev, s, AgvnGameEnd.crashCode()); // a .NET game that ended with a crash code
        ev.exitKnown = AgvnGameEnd.known();
        ev.exitClean = AgvnGameEnd.clean() && !ev.crashed;
        ev.lowRamFloorMb = AgvnSessionTrack.lowRamFloorMb();
        ev.processEnded = AgvnRamLimit.endedAProcess();
        ev.movieEndMs = AgvnMovieEnd.msBefore(AgvnSessionTrack.endMs()); // a game that ended as its movie began
        if (ev.lowRamFreeMb >= 0) ev.params.put("free", String.valueOf(ev.lowRamFreeMb));
        AgvnStartStep.into(ev, AgvnSessionTrack.desktopSeen());
        AgvnGpuLost.into(ev, AgvnBlackScreen.stayedBlack());
        AgvnDx12.into(ev);
        return ev;
    }

    /** The height of "854x480", or a large number when unreadable (never a small screen by mistake). */
    static int screenLines(String size) {
        String[] wh = size == null ? new String[0] : size.toLowerCase().split("x");
        try {
            return wh.length == 2 ? Integer.parseInt(wh[1].trim()) : Integer.MAX_VALUE;
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    /** The last lines of the engine's logs (Unity's Player.log, Godot's godot.log...) written during this session. */
    private static List<String> engineLogTails(Shortcut s, long sinceMs) {
        List<String> lines = new java.util.ArrayList<>();
        List<File> logs = AgvnEngineLogs.of(s);
        for (File roaming : AgvnEngineLogs.scanned(s)) logs.addAll(AgvnGodotFiles.logs(roaming, sinceMs));
        for (File f : logs) {
            if (!f.isFile() || (sinceMs > 0 && f.lastModified() < sinceMs - AgvnEngineLogs.OLD_SLACK_MS)) continue;
            try (RandomAccessFile in = new RandomAccessFile(f, "r")) {
                byte[] buf = new byte[(int) Math.min(in.length(), ENGINE_LOG_BYTES)];
                in.seek(in.length() - buf.length);
                in.readFully(buf);
                lines.addAll(Arrays.asList(new String(buf, StandardCharsets.UTF_8).split("\r?\n")));
            } catch (IOException ignored) {
                // a log less to read
            }
        }
        return lines;
    }
}
