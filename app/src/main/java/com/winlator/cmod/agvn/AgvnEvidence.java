/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a game's end left for {@link AgvnProblemCatalog} to read: the lines Wine, DXVK, the game and its engine log
 * printed, how the session ended, and the conditions game-problems.json names in "when". Pure Java (JVM-testable).
 */
final class AgvnEvidence {
    /** ApplicationExitInfo's REASON_SIGNALED, REASON_LOW_MEMORY and REASON_EXCESSIVE_RESOURCE_USAGE; its importance. */
    static final int REASON_SIGNALED = 2, REASON_LOW_MEMORY = 3, REASON_TOO_MUCH = 9, IMPORTANCE_FOREGROUND = 100;
    /** Its REASON_MEMORY_LIMITER: the app went over the RAM Android 17 lets one app hold ({@link AgvnRamLimit}). */
    static final int REASON_RAM_LIMIT = 17;
    /** A player who quits a game that showed nothing for this long, besides maybe an error box, saw it fail. */
    static final long QUIT_AFTER_S = 15; // by then frozenCpu mostly tells one that is slow to show anything
    /** A session that ran this long without a crash ran well, however it ended, unless it froze. */
    static final long GOOD_AFTER_S = 60;
    /**
     * A game that showed no frame for this long before it ended, while the player pressed at least
     * {@link #FROZEN_PRESSES} times, froze. Party Me (Godot on ANGLE, Mali-G615) stopped showing frames 17-24 s
     * before it closed itself, three times, the player tapping on: 0.1.17 kept the one that lasted 88 s as a good run.
     */
    static final long FROZEN_S = 10;
    static final int FROZEN_PRESSES = 5;
    /**
     * A game that crashed this soon after the player's last input may have been asked to close. The app hears of an end
     * about 5 s late: agvn-winhandler.exe waits for the game's other processes, then Wine closes.
     */
    static final long CALM_MS = 15_000;
    /**
     * Mali's tiler heap ran out this often ({@link AgvnWineTail#TILER_OOM}): the GPU draws each frame in parts, so the
     * game stalls for seconds. Thanh Âm Mùa Hạ (Unreal, Mali-G925, 07/10/2026): 30 to 80 in a minute, 1-5 s stalls.
     */
    static final int TILER_OOM_MANY = 20;

    final List<String> lines = new ArrayList<>();
    /** Values the problem texts use: "crash", "screen", "free", "fps", "speed", "gpu", "cpu", "godot", "runner", "error". */
    final Map<String, String> params = new LinkedHashMap<>();
    String engine = "";
    /** "" for a Windows game; renpy, rgss or html for a "Chạy nhẹ" game (AgvnLightDoctor). */
    String runner = "";
    boolean crashed, endedByGame, playerQuit, started, bigWindowSeen, changed, smallScreen;
    /** The game showed something of its own, however small ({@link AgvnOwnWindow#seen}). */
    boolean windowSeen;
    /** The app does not see the game's frames: whether it showed anything is not known ({@link AgvnSessionTrack#unseen}). */
    boolean unseen;
    /** Every look at the screen found black, never a picture ({@link AgvnBlackScreen#stayedBlack}). */
    boolean stayedBlack;
    /** A Godot game started with the renderer a fix picked (AgvnFixEdits.godotSwitched). */
    boolean godotSwitched;
    /** The app stopped the game's processes during the session: the player left the app, or ⏸ (AgvnGamePause). */
    boolean stopped;
    /** "Chạy nhẹ": the game reported an error, its page process died, Android found it frozen. */
    boolean scriptError, pageCrash, frozen;
    /** The game folder holds Electron's or NW.js's Chromium ({@link GameExeResolver#chromiumShell}). */
    boolean chromium;
    /** The game starts an exe that is never a game, with no game beside it ({@link AgvnExeMain#helperName}), {exe}. */
    boolean helperExe;
    /** The game's exe starts with a protection layer the app cannot run ({@link AgvnGuarded}), {layer}. */
    boolean guarded;
    /** The game reads movies Proton 9's new way and can switch ({@link AgvnMediaFoundation#canReadOldWay}). */
    boolean newMediaSource;
    /** The game is a .NET program and ended with a crash code agvn-winhandler.exe reported ({@link AgvnMlangFix}). */
    boolean dotNet, exitCrash;
    /** agvn-winhandler.exe told the game's exit code ({@link AgvnGameEnd#known}). */
    boolean exitKnown;
    /** Milliseconds from the player's last touch, key or controller input to the game's end ({@link AgvnMemoryWatch}). */
    long calmMs = Long.MAX_VALUE;
    /** Milliseconds from Wine's last line on a movie to the game's end ({@link AgvnMovieEnd}); -1: none. */
    long movieEndMs = -1;
    long seconds;
    /** How Android ended the app, for a session found unfinished at the next start; -1 when it was not. */
    int killedReason = -1, killedImportance;
    /** The app went on, but Android ended a process of the game for that limit ({@link AgvnRamLimit#endedAProcess}). */
    boolean processEnded;
    /** Free RAM (MB) when it last fell under the RAM bar's level, shortly before the game ended; -1 when it did not. */
    long lowRamFreeMb = -1;
    /** Under this much free RAM (MB) the phone had none left ({@link AgvnMemoryRules#floorMb}); 0: not known. */
    long lowRamFloorMb;
    /** The game ended with exit code 0 and no crash ({@link AgvnGameEnd#clean}). */
    boolean exitClean;
    /** The game started with the most RAM savings, having run out of RAM before ({@link AgvnMemorySaver#ranOut}). */
    boolean ramSaved;
    /** Seconds from the game's last frame to its end (-1: none), and the player's presses in them. */
    long frozenS = -1;
    /** Files the game opened in its last {@link #LOADING_FILES_MS} ({@link AgvnFileLoad}); -1 when not known. */
    long filesOpened = -1;
    static final long LOADING_FILES_MS = 15_000;
    /** MB the game grew by in RAM, and read, in its last seconds without a frame ({@link AgvnStillLoading#into}). */
    long ramMb, readMb;
    /** It loaded DirectX 12 and left with an error code before a frame of its own ({@link AgvnDx12#into}). */
    boolean dx12Ended;
    /** Seconds from the game's first frame to its last (-1: none). */
    long shownS = -1;
    /** Seconds from the start of its last stretch of frames after a long gap to its end (-1: none), presses in it. */
    long stretchS = -1;
    int stretchPresses;
    int frozenPresses;
    /** Mali's tiler heap ran out this many times in the session ({@link AgvnWineTail#tilerOoms}). */
    int tilerOoms;
    /** The busiest thread's share of a core while the game showed nothing at its end ({@link AgvnFrozenRest}); -1. */
    double frozenCpu = -1;
    /** The game stood still as it started, its main thread doing nothing at all ({@link AgvnStartHang}). */
    boolean hung;

    /**
     * The game never showed itself and then closed, or the player gave up on it. Not an old game that draws only when it
     * has something new: its large window was there and it left with exit code 0, as from its own menu, or just after the
     * player pressed something, or a window of its own (no message box) was there for a minute. Nor one closed from its
     * small start window ({@link #leftSmallWindow}), or one the player left while it showed such a window, or while a
     * thread of it was at work: it was loading.
     */
    boolean noStart() {
        if (crashed || started || unseen || killedReason >= 0) return false;
        boolean window = bigWindowSeen || windowSeen && !AgvnBlackScreenRules.boxShown(lines);
        if (endedByGame)
            return !(bigWindowSeen && (exitClean || calmMs < CALM_MS) || leftSmallWindow()
                    || window && seconds >= GOOD_AFTER_S);
        return playerQuit && !window && seconds >= QUIT_AFTER_S && frozenCpu < AgvnFrozenRest.REST;
    }

    /**
     * The game ended with exit code 0 just after the player pressed something, and had shown a window of its own but no
     * message box: "Quit" in an old Unity game's resolution window or a visual novel's launcher.
     */
    boolean leftSmallWindow() {
        return windowSeen && exitClean && calmMs < CALM_MS && !AgvnBlackScreenRules.boxShown(lines);
    }

    /** The game failed within a minute: it crashed or closed by itself, or never showed its window. */
    boolean endedEarly() {
        return seconds < GOOD_AFTER_S && (crashed || endedByGame || noStart());
    }

    boolean holds(String condition) {
        switch (condition) {
            case "failed": return crashed || crashCode() || noStart();
            case "no-start": return noStart();
            case "crash": return crashed || crashCode();
            case "module-code": return crashed && AgvnEmulatorNoExec.moduleCode(lines);
            case "closed-on-start": return closedOnStart();
            case "dx12-ended": return dx12Ended;
            case "ended": return crashed || endedByGame;
            case "gpu-stopped": return AgvnGpuLost.stopped(this);
            case "ended-early": return endedEarly();
            case "godot-switched": return godotSwitched;
            case "changed": return changed;
            case "small-screen": return smallScreen;
            case "killed-low-memory": return killedReason == REASON_LOW_MEMORY;
            case "killed-ram-limit": return killedReason == REASON_RAM_LIMIT || processEnded && (crashed || endedByGame);
            case "killed-background": return killedInBackground();
            case "low-ram": return lowRam();
            case "ram-saved": return ramSaved;
            case "light": return !runner.isEmpty();
            case "windows": return runner.isEmpty(); // the game ran in Wine, whose files are found in any case
            case "script-error": return scriptError;
            case "page-crash": return pageCrash;
            case "frozen": return frozen;
            case "froze": // not one that ended by itself, or waits at a message box, before it showed anything
                return (frozeAtEnd() || loadingOnly()) && !stillLoading()
                        && !(noStart() && (endedByGame || AgvnBlackScreenRules.boxShown(lines)));
            case "loading": return stillLoading() && playerQuit; // it only needed more time
            case "at-rest": return frozenCpu >= 0 && frozenCpu < AgvnFrozenRest.REST && !leftAlone(); // its threads wait
            case "chromium": return chromium;
            case "helper-exe": return helperExe;
            case "guarded": return guarded && !started; // one that drew got past its layer
            case "media-new": return newMediaSource;
            case "dotnet-crash": return dotNet && (crashed || exitCrash);
            case "movie-end": return movieEnd();
            case "gpu-room": return AgvnGpuAlloc.roomLeft(lines);
            case "swapchain-last": return AgvnSwapchainStuck.lastWords(lines);
            default: return false; // "live" problems are found while playing; names a newer file may add stay unmet
        }
    }

    /**
     * The game ended while the phone was short of RAM. Not one that ended with code 0 while RAM, though under the
     * bar's level, was not all but gone: it left by itself. Wizard School Exchange Student quit after its own test,
     * code 0, with 796 and 738 MB free of 11 GB; "Tự sửa lỗi" said it had run out of RAM, twice, and from then on it
     * started with the most RAM savings (01/12/2026). A heavy game sits under a tenth of the phone's RAM all the
     * time, so every "Thoát" in its own menu read so. A game the kernel killed for RAM also shows code 0, but with
     * free RAM under the floor; one that failed to get memory ends with a crash or a code of its own.
     */
    /**
     * Android ended the app while another one was in front: by a plain kill, or (reason 9) for the CPU the game went
     * on using there, which the summary used to call "Lý do khác (9)" and no problem named.
     */
    boolean killedInBackground() {
        boolean kill = killedReason == REASON_SIGNALED || killedReason == REASON_TOO_MUCH;
        return kill && killedImportance > IMPORTANCE_FOREGROUND;
    }

    boolean lowRam() {
        if (lowRamFreeMb < 0) return false;
        return !exitClean || crashed || lowRamFreeMb < lowRamFloorMb;
    }

    /** What a RAM verdict rests on, for su-kien.txt and the game's note; {@code exitCode}: as told, or null. */
    String ramBasis(String exitCode) {
        StringBuilder s = new StringBuilder();
        if (killedReason == REASON_LOW_MEMORY) s.append("Android báo đã tắt app vì hết RAM");
        if (killedReason == REASON_RAM_LIMIT) s.append("Android báo đã tắt app vì app dùng quá mức RAM máy cho phép");
        if (processEnded) s.append("Android đã tắt một tiến trình của game vì app dùng quá mức RAM máy cho phép");
        if (lowRamFreeMb >= 0) {
            s.append(s.length() > 0 ? "; " : "").append("RAM trống thấp nhất 30 giây cuối ").append(lowRamFreeMb)
                    .append(" MB");
            if (lowRamFloorMb > 0) s.append(" (mức sàn ").append(lowRamFloorMb).append(" MB)");
        }
        if (crashed) s.append(s.length() > 0 ? "; " : "").append("game văng");
        s.append(s.length() > 0 ? "; " : "").append("mã thoát ").append(exitCode != null ? exitCode : "không rõ");
        return s.toString();
    }

    boolean holdsAll(List<String> conditions) {
        for (String c : conditions) if (!holds(c)) return false;
        return true;
    }

    /**
     * The game ended by itself as a movie began ({@link AgvnMovieEnd#WITHIN_MS}): with a crash, a crash code, or no
     * code told. A game that quits after its last movie, with code 0 or its own, is not one.
     */
    boolean movieEnd() {
        return movieEndMs >= 0 && movieEndMs <= AgvnMovieEnd.WITHIN_MS && !playerQuit && killedReason < 0
                && (crashed || exitCrash || endedByGame && !exitKnown);
    }

    /**
     * The game ended by itself in its first minute with a crash code ({@link #exitCrash}) and no crash in Wine's log,
     * which is mostly off: samples that crashed 4 to 6 s into a start on a POCO brought the player back to the library
     * without a word (29/12/2026). Many games crash only while they close, after good play, so it is one only that soon,
     * with nothing asked of the game for {@link #CALM_MS} (one that showed nothing had no "Exit" to press), and when the
     * app did not stop it. Nor is it one where the list knows better: a .NET program, a phone short of RAM, a program
     * that is no game, Chromium, a game that failed as it came up.
     */
    boolean crashCode() {
        return exitCrash && endedByGame && !stopped && seconds < GOOD_AFTER_S && (calmMs >= CALM_MS || !windowSeen)
                && !dotNet && lowRamFreeMb < 0 && !helperExe && !chromium && !closedOnStart();
    }

    /**
     * The game stopped showing frames before it ended, though the player kept pressing ({@link #FROZEN_S}), or it was
     * {@link #hung}: then nobody need have pressed anything.
     */
    boolean frozeAtEnd() {
        return hung || frozenS >= FROZEN_S && frozenPresses >= FROZEN_PRESSES;
    }

    /**
     * The game showed frames only for a moment, then nothing for {@link #FROZEN_S} until it ended: a loading screen.
     * The Agnietta (Pixel Game Maker MV) on a Redmi Note 9 Pro drew its loading window for 5 s, then loaded for 80 s
     * on one core; a player who quit after 30 s, or the game that closed itself, left a run 0.1.62 kept as good, so
     * its next crash read "Game bị lỗi với cấu hình mới" (21/10/2026).
     */
    boolean loadingOnly() {
        return frozenS >= FROZEN_S && shownS >= 0 && shownS < FROZEN_S;
    }

    /**
     * Nobody asked anything of the game since its last frame: the player pressed nothing and quit, or it left by itself
     * with exit code 0. One that draws only when it has something new (an old Win32 program, a card game) is then as
     * still, its threads as much at rest, as one that hangs. A sample on a POCO, open for 14 s and closed with "Thoát
     * game", was told that its threads wait for each other for ever, with fixes that make it slower (29/12/2026). Not
     * one that never showed anything: it has no picture to wait with.
     */
    boolean leftAlone() {
        return (started || bigWindowSeen) && !frozeAtEnd() && (exitClean || playerQuit && frozenPresses == 0);
    }

    /**
     * The game showed nothing at its end, but still took in its data: it opened file after file, its memory grew or it
     * read from storage. Believed up to {@link AgvnStillLoading#MOST_MS} without a frame.
     */
    boolean stillLoading() {
        return (frozeAtEnd() || loadingOnly()) && frozenS * 1000 < AgvnStillLoading.MOST_MS
                && (AgvnFileLoad.loading(filesOpened, LOADING_FILES_MS) || AgvnStillLoading.takes(ramMb, readMb));
    }

    /**
     * The game came up after a long load and closed itself within {@link #FROZEN_S}, the player pressing nothing: it
     * failed as it started, though Wine printed no crash. The Agnietta on a Galaxy Z Fold4 (22/10/2026, Wine's log
     * off): its loading window, 50 s of loading, its first frames, and 1 s later Wine ended. With the log on, the same
     * moment was FEX refusing the code of msvcr100.dll ({@link AgvnEmulatorNoExec}); the game's own crash handler
     * (it loads dbghelp) may keep Wine from saying so.
     */
    boolean closedOnStart() {
        return endedByGame && !crashed && !playerQuit && stretchS >= 0 && stretchS < FROZEN_S && stretchPresses == 0;
    }

    /**
     * The game drew its window and ran without a crash, a freeze, its GPU running out of tiler memory again and
     * again, showing only its loading screen or closing as it came up: its settings work and are kept
     * (AgvnGoodConfig). A game that seldom draws has drawn it in a minute, if not {@link #started}.
     */
    boolean good() {
        return (started || bigWindowSeen && seconds >= GOOD_AFTER_S) && !crashed && killedReason < 0 && !frozeAtEnd()
                && !loadingOnly() && !closedOnStart() && !movieEnd() && tilerOoms < TILER_OOM_MANY
                && (playerQuit || seconds >= GOOD_AFTER_S);
    }
}
