/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * The screen that shows a game's whole frame. A WOLF RPG game of 1280x960 on the 1280x720 screen its phone got lost the
 * bottom of its picture, where its words are (maintainer's report, 11/12/2026). Its size is read as it is added
 * ({@link #size}), as a KiriKiri game's is, and its screen holds it ({@link #screen}). A WOLF RPG 3 game makes its
 * picture smaller to fit, and a larger screen would only cost it frames: it, a game that cannot be read, and one that
 * was in the library before are judged by their window while they run ({@link AgvnScreenFit}). Wine cuts a window with a
 * title bar to {@link #CUT} pixels more than the screen: that game's was 1288x732, a screen of that size cut it again,
 * and the game was then left as it was. So such a window gets a screen for the game's own size, or for a 4:3 picture as
 * wide as the window ({@link #holding}). A frame clearly larger than its screen ({@link #clearly}) gets the screen that
 * holds it from the next start without a question, once per game, with a way back ({@link #set}); a title bar that does
 * not fit stays a question.
 */
public final class AgvnGameFrame {
    /** How much larger than the screen, each way, Wine lets a window with a title bar be (SM_CXMAXTRACK, SM_CYMAXTRACK). */
    static final int CUT = 12;
    /** A window at most this much wider than the game's picture shows it at its own size. */
    static final int BORDERS = 16;
    /** A window larger than this is no game's frame (a backdrop over the whole desktop). */
    static final int MAX_WIDTH = 2560, MAX_HEIGHT = 1600;
    /** The size of the game now running, read at its start; "" when it was not. */
    private static volatile String read = "";

    private AgvnGameFrame() {}

    /** The size its screen must hold, "1280x960", from its files; null when they tell none or it fits any. */
    static String size(GameExeResolver.Engine engine, File gameDir) {
        if (engine == GameExeResolver.Engine.KIRIKIRI) return AgvnKirikiri.gameSize(gameDir);
        return engine == GameExeResolver.Engine.WOLFRPG ? AgvnWolfSize.readFixed(gameDir) : null;
    }

    /**
     * {@code screen} when it holds the game ({@code gameSize}, null or "" when not known), else one that does
     * ({@link AgvnKirikiriScreen#larger}). A screen of the very size of a WOLF RPG game holds it: only KAG3 hangs there.
     */
    static String screen(String engine, String screen, String gameSize) {
        int[] game = AgvnKirikiri.parse(gameSize), now = AgvnKirikiri.parse(screen);
        boolean holds = game != null && now != null && now[0] >= game[0] && now[1] >= game[1];
        return holds && GameExeResolver.Engine.WOLFRPG.name().equals(engine) ? screen
                : AgvnKirikiriScreen.larger(screen, gameSize);
    }

    /** At a game's start, off the UI thread: its size, for {@link #known}. Never throws. */
    public static void recognize(Shortcut s) {
        AgvnKirikiri.recognize(s);
        boolean wolf = s != null && GameExeResolver.Engine.WOLFRPG.name().equals(s.getExtra(AgvnGameImporter.EXTRA_ENGINE));
        // not kept with a game added before: its screen would then read as the player's own (AgvnReimport#given)
        String size = wolf ? AgvnWolfSize.read(new File(s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR))) : null;
        read = size != null ? size : "";
    }

    /** The running game's own size, or "" ("-" for a KiriKiri game that cannot be read). */
    static String known(Shortcut s) {
        return !read.isEmpty() || s == null ? read : s.getExtra(AgvnKirikiri.EXTRA_GAME_SIZE);
    }

    /** True for a window Wine cut to its largest size on an sw x sh screen: the game's frame may be any larger one. */
    static boolean cut(int w, int h, int sw, int sh) {
        return w == sw + CUT || h == sh + CUT;
    }

    /** The screen, "1824x1024", that holds the frame of a game whose w x h window an sw x sh one cuts off. */
    static String holding(int w, int h, int sw, int sh, String gameSize) {
        if (!cut(w, h, sw, sh)) return AgvnFitMath.screenFor(w, h);
        int[] game = AgvnKirikiri.parse(gameSize);
        if (game == null || w > game[0] + BORDERS) game = new int[]{w, Math.max(h, w * 3 / 4)}; // not known, or enlarged
        String grown = AgvnKirikiriScreen.grown(new int[]{sw, sh}, game);
        return grown != null ? grown : AgvnFitMath.screenFor(game[0], game[1] + AgvnKirikiriScreen.FRAME_ROOM);
    }

    /**
     * The game's own size when its window shows only a part of its picture, else null. A WOLF RPG 3 game makes its
     * picture smaller to fit the screen: a 1728x972 one has a 1287x732 window on 1280x720, and loses nothing.
     */
    static int[] cutPicture(int w, int h, int sw, int sh, String gameSize) {
        int[] game = AgvnKirikiri.parse(gameSize);
        if (game == null || !cut(w, h, sw, sh) || game[0] <= sw && game[1] <= sh) return null;
        boolean ownSize = Math.abs(w - game[0]) <= BORDERS || w == sw + CUT && game[0] > sw;
        return ownSize ? game : null;
    }

    /**
     * True when the game's picture is known to be larger than the screen, or its window is by more than a title bar and
     * a menu ({@link AgvnKirikiriScreen#FRAME_ROOM}) and has the shape of a game's.
     */
    static boolean clearly(int w, int h, int sw, int sh, String gameSize) {
        if (cutPicture(w, h, sw, sh, gameSize) != null) return true;
        if (w <= sw + AgvnKirikiriScreen.FRAME_ROOM && h <= sh + AgvnKirikiriScreen.FRAME_ROOM) return false;
        return w <= MAX_WIDTH && h <= MAX_HEIGHT && w * 5 >= h * 6 && w * 5 <= h * 12; // from 5:4 to 21:9
    }

    /**
     * Gives the game the screen that holds its frame from its next start when that frame is clearly larger than the
     * screen, and tells the player, who can put it back ({@code leave}: then it is not asked about again). False, and
     * nothing done, for a frame that is not, and for a game whose screen AGVN has changed before, or whose player has
     * chosen how it fits.
     */
    static boolean set(XServerDisplayActivity activity, int[] window, Runnable leave) {
        Shortcut s = activity.agvnShortcut();
        if (s == null || !s.getExtra(AgvnScreenFit.EXTRA_FIT).isEmpty()
                || !s.getExtra(AgvnScreenGrowth.EXTRA_TO).isEmpty()) return false;
        int w = window[2], h = window[3];
        int sw = activity.getXServer().screenInfo.width, sh = activity.getXServer().screenInfo.height;
        String size = known(s), before = s.getExtra("screenSize");
        if (!clearly(w, h, sw, sh, size)) return false;
        int[] picture = cutPicture(w, h, sw, sh, size);
        String frame = picture != null ? picture[0] + "×" + picture[1] : w + "×" + h;
        String screen = holding(w, h, sw, sh, size);
        AgvnScreenGrowth.remember(activity, s, window, screen);
        s.putExtra("screenSize", screen);
        s.saveData();
        AgvnSessionLog.event("Khung game " + frame + " lớn hơn hẳn màn hình: từ lần mở sau màn hình " + screen);
        AgvnWarningBar.show(activity, activity.getString(R.string.agvn_fit_overflow_title),
                activity.getString(R.string.agvn_nc_frame_detail, frame, sw + "×" + sh, screen.replace('x', '×')),
                new AgvnWarningBar.Choice(R.string.agvn_doctor_restart_now, () -> {
                    AgvnDoctor.requestRelaunch(activity, s);
                    activity.agvnExit();
                }),
                new AgvnWarningBar.Choice(R.string.agvn_fit_undo, () -> {
                    s.putExtra("screenSize", before.isEmpty() ? null : before);
                    AgvnScreenGrowth.forget(s);
                    AgvnSessionLog.event("Người chơi trả màn hình về như cũ");
                    leave.run();
                }));
        return true;
    }
}
