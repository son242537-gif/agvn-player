/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.xserver.Window;
import com.winlator.cmod.xserver.XServer;

import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Which of the windows that draw is the running Windows game's own, and what su-kien.txt says of a game that closed
 * soon with no problem recognised.
 *
 * <p>Wine's desktop (explorer.exe) is an application window as large as the screen, and it draws 15 to 31 times while
 * Wine starts. It counted as the game's: every game had started and shown its first frame within a second, so a program
 * that ended at once without a window was not asked about (a sample that only returns 3, four runs on a POCO,
 * 29/12/2026), and "Đang khởi động" could go before the game drew anything. The desktop now tells only that Wine is up
 * and that the app sees what is drawn. With DisplayX, whose frames may not pass through the app, every application
 * window counts, as before.
 */
public final class AgvnOwnWindow {
    /** The window that drew last: its class is read once, not for each of its frames. */
    static final class Known {
        final WeakReference<Window> window;
        final boolean game;

        Known(Window window, boolean game) {
            this.window = new WeakReference<>(window);
            this.game = game;
        }
    }

    private static volatile Known known;
    /** The game's window that drew last. */
    private static volatile WeakReference<Window> mine;
    private static final AtomicInteger updates = new AtomicInteger(), presents = new AtomicInteger(),
            presses = new AtomicInteger();
    /** The game's largest window so far. */
    private static volatile int width, height;

    private AgvnOwnWindow() {}

    /** A new game starts (AgvnSessionTrack.start). */
    static void reset() {
        known = null;
        mine = null;
        updates.set(0);
        presents.set(0);
        presses.set(0);
        width = height = 0;
    }

    /** A window's content changed (XServerDisplayActivity; X server threads, every frame: kept cheap). */
    public static void drew(Window w, XServer x, AgvnStartupProgress start) {
        boolean application = w.isApplicationWindow();
        drew(x.isDisplayX() ? application : own(w), application, w.getWidth(), w.getHeight(), x.screenInfo.width,
                x.screenInfo.height, start);
    }

    /** {@code own}: the game's; else, with {@code application}, Wine's desktop or the program that opens the game. */
    static void drew(boolean own, boolean application, int w, int h, int screenW, int screenH, AgvnStartupProgress start) {
        if (own) {
            if (updates.incrementAndGet() == 1) AgvnLaunchSteps.window();
            if (w * h > width * height) {
                width = w;
                height = h;
            }
            if (start != null) start.onWindowUpdate();
            AgvnSessionTrack.onWindowUpdate(w, h, screenW, screenH, true);
        } else if (application) {
            if (start != null) start.onDesktopUpdate();
            if (AgvnSessionTrack.big(w, h, screenW, screenH)) AgvnSessionTrack.onDesktopUpdate();
        }
    }

    /**
     * True for a window of a program that does not start games ({@link AgvnGameWindow#starter}), also one that another
     * window of the game owns, which is no application window (the forms of a Delphi program). A window inside one has
     * no class: it is its parent's. Wine draws a DirectDraw game there, which counted as one that shows nothing (a
     * sample, 30/12/2026).
     */
    static boolean own(Window w) {
        if (!w.attributes.isMapped() || w.getWidth() <= 1 || w.getHeight() <= 1) return false;
        Known last = known;
        if (last == null || last.window.get() != w) { // not by its id: a program that ended leaves its ids to the next
            String name = "";
            for (Window p = w; p != null && name.isEmpty(); p = p.getParent()) name = p.getClassName();
            // Wine names a window before it shows it: one inside the desktop may still get its name
            if (name.isEmpty() || !game(name) && w.getClassName().isEmpty()) return false;
            last = know(w, game(name));
        }
        return last.game;
    }

    static Known know(Window w, boolean game) {
        Known now = new Known(w, game);
        known = now;
        if (game) mine = now.window;
        return now;
    }

    /**
     * A window of the game's that drew is still there, one {@link AgvnGameWindow#find} does not take for the game's too:
     * a small one of a Delphi program, or of a game called Start.exe.
     */
    static boolean open() {
        WeakReference<Window> last = mine;
        Window w = last != null ? last.get() : null;
        return w != null && w.attributes.isMapped();
    }

    /**
     * True for a window of class {@code name} that no program which opens games made. Wine's start.exe is one of those,
     * but it shows nothing besides a message box, and there are games whose own exe has that name.
     */
    static boolean game(String name) {
        return !AgvnGameWindow.starter(name.toLowerCase(Locale.ROOT).replace("start.exe", ""));
    }

    /** The game presented a frame (AgvnSessionTrack.onPresent). */
    static void presented() {
        presents.incrementAndGet();
    }

    /** The player pressed something (AgvnSessionTrack.onPress). */
    static void pressed() {
        presses.incrementAndGet();
    }

    /** The game drew with Vulkan or OpenGL, as no start window or message box does. */
    static boolean framed() {
        return presents.get() > 0;
    }

    /** The game showed something of its own, however small: a window drew, or it presented a frame. */
    static boolean seen() {
        return updates.get() > 0 || presents.get() > 0;
    }

    /**
     * What is known of a game that closed by itself after {@code seconds}, for su-kien.txt: "Tự sửa lỗi" recognised no
     * problem. {@code exitCode} as {@link AgvnGameEnd#told} says it, or null.
     */
    static String closedSoon(long seconds, String exitCode) {
        return "Game tự tắt sau " + seconds + " giây mà app không nhận ra lỗi nào: "
                + (updates.get() > 0 ? "cửa sổ game " + width + "×" + height + " vẽ " + updates.get() + " lần"
                : "không thấy cửa sổ nào của game")
                + ", " + presents.get() + " khung hình đưa ra (Vulkan, OpenGL), mã thoát "
                + (exitCode != null ? exitCode : "không rõ") + ", người chơi bấm " + presses.get() + " lần";
    }
}
