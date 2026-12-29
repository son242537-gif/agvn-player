/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.Callback;
import com.winlator.cmod.core.ProcessHelper;
import com.winlator.cmod.xserver.Pointer;
import com.winlator.cmod.xserver.Window;
import com.winlator.cmod.xserver.XKeycode;
import com.winlator.cmod.xserver.XLock;
import com.winlator.cmod.xserver.XServer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * A movie the game waits on that Wine cannot decode ({@link AgvnMovieRules}). su-kien.txt says so, the startup line
 * says why the game does not go on ({@link AgvnStartupProgress#problem}), and a bar offers, on Proton 9, "Chạy lại bằng
 * Wine mới": Proton 10 plays the WMV3 movies Proton 9 cannot ({@link AgvnWine10}; installed once, then the game moves
 * there at its new start, {@link AgvnGameMove}); and "Bỏ qua phim": a click on the game's window, then Esc while the
 * movie is still stuck (many games skip a movie on either). A skip that did not help is not offered to the game again
 * (extra agvnMovieSkip: 0), nor is Proton 10 to a game that failed on it; the bar still says what happened.
 * <p>
 * A movie that does not open at all, as it needs Steam's media converter ({@link AgvnMediaFoundation#NO_TRANSCODER}):
 * the bar says so once a session, with the kind of stream Wine could not decode ("âm thanh MP3"), and offers to start
 * the game again reading movies the old way, which plays it (Tenants of the Dead, black at a scene change, 26/10/2026).
 * The same for a movie the new media source got no data of ({@link AgvnMedia32#NO_DATA}).
 * <p>
 * A movie that is over while the game still waits for it ({@link AgvnMovieOver}): the same bar, "Bỏ qua phim" first, as
 * another Wine may wait just as long.
 */
public final class AgvnMovieWatch implements Callback<String> {
    private static final String TAG = "AGVN", EXTRA_SKIP = "agvnMovieSkip";
    /** Proton's wg_source.c, before it turns to Steam's converter: the caps follow. */
    private static final String CANNOT_DECODE = "Cannot decode caps ";
    /** How long a click or Esc gets to stop the movie before the next try. */
    private static final long STEP_MS = 2500;

    private final XServerDisplayActivity activity;
    private final AgvnMovieRules rules = new AgvnMovieRules();
    private final AgvnMovieFacts facts = new AgvnMovieFacts();
    private final Handler handler = new Handler(Looper.getMainLooper());
    /** The last caps Wine could not decode (Wine's output thread); whether the bar told of a movie not opened (UI). */
    private volatile String undecoded;
    private boolean notOpenedTold;
    private final AgvnMovieOver over;
    /** The bar told of a movie Wine cannot decode: the game that waits on it is not told of again (UI). */
    private boolean undecodedTold;

    private AgvnMovieWatch(XServerDisplayActivity activity) {
        this.activity = activity;
        over = new AgvnMovieOver(activity, () -> handler.post(() -> found(true)));
    }

    /** Reads Wine's output from now on (ProcessHelper's callbacks: every game's output is read, logs on or off). */
    public static void attach(XServerDisplayActivity activity) {
        ProcessHelper.addDebugCallback(new AgvnMovieWatch(activity));
    }

    @Override
    public void call(String line) {
        if (line == null) return;
        // a game that ends as its movie begins, or waits when it is over
        if (AgvnMovieEnd.line(line, System.currentTimeMillis())) over.opened();
        if (rules.add(line, SystemClock.uptimeMillis())) handler.post(() -> found(false));
        int caps = line.indexOf(CANNOT_DECODE);
        if (caps >= 0) undecoded = line.substring(caps + CANNOT_DECODE.length());
        if (line.contains(AgvnMediaFoundation.NO_TRANSCODER)) handler.post(() -> notOpened(false));
        else if (line.contains(AgvnMedia32.NO_DATA)) handler.post(() -> notOpened(true));
        String fact = facts.line(line);
        if (fact != null) AgvnSessionLog.event(fact);
    }

    /**
     * A movie that needs Steam's converter, or ({@code noData}) one the new media source got no data of, as for a
     * 32-bit program ({@link AgvnMedia32}): told once a session, with "Chạy lại, đọc phim cách cũ" if not on yet.
     */
    private void notOpened(boolean noData) {
        if (notOpenedTold || activity.isFinishing() || activity.isDestroyed()) return;
        notOpenedTold = true;
        String kind = noData ? null : AgvnMediaFoundation.kind(undecoded);
        AgvnSessionLog.event(noData ? "Phim trong game không mở được: cách đọc phim mới của Proton 9 không nhận được dữ"
                + " liệu phim, như với mọi chương trình 32-bit"
                : "Phim trong game không mở được (" + (kind != null ? kind : "định dạng Wine không tự giải mã")
                + "): Wine cần bộ chuyển mã của Steam (protondemuxer), app không có");
        Log.i(TAG, "movie not opened: " + (noData ? "no data (32-bit)" : undecoded));
        Shortcut s = activity.agvnShortcut();
        boolean old = s == null || !AgvnMediaFoundation.canReadOldWay(s);
        String audio = noData ? null : AgvnMediaFoundation.audio(undecoded);
        String shown = noData ? activity.getString(R.string.agvn_movie_open_32bit)
                : audio != null ? activity.getString(R.string.agvn_ui_agvn2_movie_audio, audio) : kind;
        String detail = activity.getString(R.string.agvn_movie_open_detail,
                shown != null ? shown : activity.getString(R.string.agvn_movie_open_unknown))
                + (old ? "" : "\n" + activity.getString(R.string.agvn_movie_open_old));
        List<AgvnWarningBar.Choice> choices = new ArrayList<>();
        if (!old) choices.add(new AgvnWarningBar.Choice(R.string.agvn_movie_open_restart, () -> readOldWay(s)));
        choices.add(new AgvnWarningBar.Choice(old ? R.string.agvn_movie_ok : R.string.agvn_black_wait, null));
        AgvnWarningBar.show(activity, activity.getString(R.string.agvn_movie_open_title), detail,
                choices.toArray(new AgvnWarningBar.Choice[0]));
    }

    /** WINE_OLD_MEDIA_SOURCE=1 kept on the game, which starts again at once. */
    private void readOldWay(Shortcut s) {
        AgvnMediaFoundation.useOldSource(s);
        s.saveData();
        AgvnSessionLog.event("Người chơi chọn đọc phim bằng cách cũ của Wine (WINE_OLD_MEDIA_SOURCE=1); game mở lại");
        AgvnDoctor.requestRelaunch(activity, s);
        activity.agvnExit();
    }

    /** Wine cannot decode the movie or, {@code ended}, it is over and the game still waits for it. */
    private void found(boolean ended) {
        if (activity.isFinishing() || activity.isDestroyed() || ended && undecodedTold) return;
        String movie = rules.movie() != null ? rules.movie() : "?";
        if (ended) {
            AgvnSessionLog.event("Phim trong game đã hết mà game vẫn chờ: người chơi bấm mà hình không đổi, các luồng phát"
                    + " phim không làm gì nữa");
        } else {
            undecodedTold = true;
            AgvnSessionLog.event("Phim trong game không phát được: " + movie + ", bộ giải mã của Wine từ chối định dạng này");
            AgvnStartupProgress.problem(R.string.agvn_movie_progress);
        }
        Log.i(TAG, (ended ? "movie over, the game waits: " : "movie not decoded: ") + movie);
        Shortcut s = activity.agvnShortcut();
        boolean skip = s == null || !"0".equals(s.getExtra(EXTRA_SKIP));
        boolean moves = s != null && !AgvnWineMono.staysOnNine(); // a .NET game would not run on another Wine
        boolean wine = moves && !AgvnWine10.newer(s.container) && !AgvnWine10.failed(s);
        // on Proton 10 already: Proton 11's movie code is newer still (AgvnWine11), unless the game came back from it
        boolean eleven = moves && AgvnWine10.runs(s.container) && !AgvnWine11.failed(s);
        int ten = ended ? R.string.agvn_nc_movie_over_wine10 : R.string.agvn_movie_wine10;
        String detail = (ended ? activity.getString(R.string.agvn_nc_movie_over_detail)
                : activity.getString(R.string.agvn_movie_detail,
                        rules.movie() != null ? movie : activity.getString(R.string.agvn_ui_agvn2_movie_unnamed)))
                + (wine ? "\n" + activity.getString(ten) : "")
                + (eleven ? "\n" + activity.getString(R.string.agvn_movie_wine11) : "") + "\n"
                + activity.getString(skip || wine || eleven ? R.string.agvn_doctor_lead : R.string.agvn_movie_no_skip);
        List<AgvnWarningBar.Choice> choices = new ArrayList<>();
        if (ended && skip) choices.add(new AgvnWarningBar.Choice(R.string.agvn_movie_skip, () -> skip(s, over::stillWaits)));
        if (wine) choices.add(new AgvnWarningBar.Choice(R.string.agvn_wine10_move, () -> toWine10(s)));
        if (eleven) choices.add(new AgvnWarningBar.Choice(R.string.agvn_wine11_move, () -> toWine11(s)));
        if (!ended && skip) choices.add(new AgvnWarningBar.Choice(R.string.agvn_movie_skip, () -> skip(s, this::stuck)));
        boolean more = skip || wine || eleven;
        choices.add(new AgvnWarningBar.Choice(more ? R.string.agvn_black_wait : R.string.agvn_movie_ok, null));
        String title = activity.getString(ended ? R.string.agvn_nc_movie_over_title : R.string.agvn_movie_title);
        AgvnWarningBar.show(activity, title, detail, choices.toArray(new AgvnWarningBar.Choice[0]));
    }

    /** Proton 10 (installed once, about a minute, said on the status line), then the game starts again on it. */
    private void toWine10(Shortcut s) {
        AgvnSessionLog.event("Người chơi chọn chạy lại bằng Wine mới (Proton 10)");
        AgvnStatusLine line = activity.agvnStatus();
        new Thread(() -> {
            boolean fetched = AgvnWine10.fetched(activity); // a build without Proton 10 asks to download it
            Container ten = !fetched ? null : AgvnWine10.container(activity, percent -> activity.runOnUiThread(() -> {
                if (line != null) line.setWork(activity.getString(R.string.agvn_wine10_installing, percent));
            }));
            activity.runOnUiThread(() -> {
                if (line != null) line.setWork(null);
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (!fetched) {
                    AgvnSessionLog.event("Chưa tải gói Wine mới (Proton 10): game chạy tiếp trên Wine cũ");
                    return;
                }
                if (ten == null) {
                    AgvnSessionLog.event("Không cài được Wine mới (Proton 10)");
                    Toast.makeText(activity, R.string.agvn_wine10_failed, Toast.LENGTH_LONG).show();
                    return;
                }
                AgvnWine10Fix.request(s, ten);
                AgvnSessionLog.event("Game chuyển sang Wine mới (Proton 10) khi mở lại");
                AgvnDoctor.requestRelaunch(activity, s);
                activity.agvnExit();
            });
        }, "AgvnWine10").start();
    }

    /** Proton 11 (downloaded with the player's yes, unpacked once), then the game starts again on it. */
    private void toWine11(Shortcut s) {
        AgvnSessionLog.event("Người chơi chọn chạy lại bằng Wine mới nhất (Proton 11)");
        AgvnStatusLine line = activity.agvnStatus();
        AgvnWine11Fix.fetch(activity, percent -> {
            if (line != null) line.setWork(activity.getString(R.string.agvn_wine11_installing, percent));
        }, (fetched, eleven) -> {
            if (line != null) line.setWork(null);
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (eleven == null) {
                AgvnSessionLog.event(fetched ? "Không cài được Wine mới nhất (Proton 11)"
                        : "Chưa tải gói Wine mới nhất (Proton 11): game chạy tiếp trên Wine đang dùng");
                if (fetched) Toast.makeText(activity, R.string.agvn_wine11_failed, Toast.LENGTH_LONG).show();
                return;
            }
            AgvnWine11Fix.request(s, eleven);
            AgvnSessionLog.event("Game chuyển sang Wine mới nhất (Proton 11) khi mở lại");
            AgvnDoctor.requestRelaunch(activity, s);
            activity.agvnExit();
        });
    }

    /** A click in the middle of the game's window; Esc if the movie is still {@code stuck}; then what came of it. */
    private void skip(Shortcut s, BooleanSupplier stuck) {
        click();
        handler.postDelayed(() -> {
            if (!stuck.getAsBoolean()) {
                skipped("nhấp chuột");
                return;
            }
            press(XKeycode.KEY_ESC);
            handler.postDelayed(() -> {
                if (stuck.getAsBoolean()) notSkipped(s);
                else skipped("phím Esc");
            }, STEP_MS);
        }, STEP_MS);
    }

    private boolean stuck() {
        return rules.stillFailing(SystemClock.uptimeMillis());
    }

    private void skipped(String how) {
        AgvnSessionLog.event("Bỏ qua phim: được, bằng " + how);
        AgvnStartupProgress.problem(0);
    }

    private void notSkipped(Shortcut s) {
        AgvnSessionLog.event("Bỏ qua phim: không được, phim vẫn kẹt sau nhấp chuột và phím Esc");
        if (s != null) {
            s.putExtra(EXTRA_SKIP, "0");
            s.saveData();
        }
        if (!activity.isFinishing()) Toast.makeText(activity, R.string.agvn_movie_skip_failed, Toast.LENGTH_LONG).show();
    }

    private void click() {
        XServer xServer = activity.getXServer();
        if (xServer == null) return;
        int x = xServer.screenInfo.width / 2, y = xServer.screenInfo.height / 2;
        try (XLock lock = xServer.lock(XServer.Lockable.WINDOW_MANAGER)) {
            Window game = AgvnGameWindow.find(xServer.windowManager.rootWindow);
            if (game != null) {
                x = game.getRootX() + game.getWidth() / 2;
                y = game.getRootY() + game.getHeight() / 2;
            }
        }
        xServer.injectPointerMove(x, y);
        xServer.injectPointerButtonPress(Pointer.Button.BUTTON_LEFT);
        xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
    }

    private void press(XKeycode key) {
        XServer xServer = activity.getXServer();
        if (xServer == null) return;
        xServer.injectKeyPress(key);
        xServer.injectKeyRelease(key);
    }
}
