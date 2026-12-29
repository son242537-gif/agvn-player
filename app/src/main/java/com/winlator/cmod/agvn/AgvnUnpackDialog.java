/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.Lifecycle;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * "Thêm từ tệp nén": unpacks the archive the player picked into internal storage/AGVN ({@link AgvnUnpack}) behind a
 * dialog with the percent done, the file being written and "Hủy". The screen stays on while the dialog shows; when the
 * player goes to another app the work goes on ({@link AgvnUnpackService}) and its end is told by a notification. The
 * password is asked only when the archive turns out to be locked and none the app can think of opens it
 * ({@link AgvnUnpackKeys}, {@link AgvnUnpackPassword}), again after a wrong one.
 */
public final class AgvnUnpackDialog {
    /** One archive at a time. */
    static final ExecutorService WORK = Executors.newSingleThreadExecutor();
    /** The dialog is redrawn this often at most; the worker reports after every block it writes. */
    private static final long REDRAW_MS = 120;

    /** 7-Zip's console program in the app's nativeLibraryDir (scripts/agvn/7zip/build-7zz.sh). */
    private static final String SEVEN_ZIP = "libagvn7zz.so";

    public interface Done {
        /** {@code result.dir}: the new folder, complete. {@code password}: the one that opened the archive, or null. */
        void onUnpacked(AgvnUnpack.Result result, String password);
    }

    private final MainActivity a;
    private final File archive;
    /** The folder it is unpacked in; null: a games folder, as a game. */
    private final File place;
    /** That games folder; null until it is known: the phone's, or where an earlier run of a set left a part. */
    private volatile File root;
    private final Done done;
    /** How many passwords the player typed that did not open the archive. */
    private int wrong;
    /** The player agreed: each archive of the set goes once it is unpacked. */
    private boolean deletes;
    /** What is read: of a set the last archive, as the others may be deleted by a run that then asks for a password. */
    private volatile File source;

    private AgvnUnpackDialog(MainActivity a, File archive, File place, Done done) {
        this.a = a;
        this.archive = archive;
        this.place = place;
        this.done = done;
    }

    /**
     * {@code password}: tried first (the outer archive's, for one found inside it), or null. {@code root}: the games
     * folder (that of the outer archive's files), or null.
     */
    static void start(MainActivity activity, File archive, String password, File root, Done done) {
        AgvnUnpackDialog dialog = new AgvnUnpackDialog(activity, archive, null, done);
        dialog.root = root;
        dialog.run(password, true);
    }

    /** Into a folder of {@code place}, for what is no game of its own ({@link AgvnPatchGame}). */
    static void start(MainActivity activity, File archive, File place, Done done) {
        new AgvnUnpackDialog(activity, archive, place, done).run(null, true);
    }

    /** {@code guessed}: not typed by the player: others are tried too, then it is asked for as if none was given. */
    private void run(String password, boolean guessed) {
        if (a.isFinishing() || a.isDestroyed()) return;
        int pad = (int) (20 * a.getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 2, pad, 0);
        TextView percent = new TextView(a);
        percent.setText(R.string.agvn_unpack_opening);
        ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setIndeterminate(true);
        TextView name = new TextView(a);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        TextView note = new TextView(a);
        note.setText(R.string.agvn_unpack_keep_open);
        note.setPadding(0, pad / 2, 0, 0);
        box.addView(percent);
        box.addView(bar);
        box.addView(name);
        box.addView(note);

        AtomicBoolean cancel = new AtomicBoolean(), finished = new AtomicBoolean();
        AlertDialog dialog = new AlertDialog.Builder(a)
                .setTitle(a.getString(R.string.agvn_unpack_progress_title, archive.getName()))
                .setView(box)
                .setCancelable(false)
                .setNegativeButton(R.string.agvn_cancel, (d, w) -> cancel.set(true))
                .create();
        // closed with its screen (the player left the app): the work goes on, the notification has "Hủy"
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        Handler main = new Handler(Looper.getMainLooper());
        Context app = a.getApplicationContext();
        File sevenZip = new File(a.getApplicationInfo().nativeLibraryDir, SEVEN_ZIP);
        AgvnUnpackService.begin(app, archive.getName(), cancel);
        if (place == null) AgvnUnpackStopped.began(app, archive);
        AgvnUnpack.Listener listener = new AgvnUnpack.Listener() {
            long drawn;

            @Override
            public void onProgress(long doneBytes, long totalBytes, String file) {
                long now = SystemClock.uptimeMillis();
                if (now - drawn < REDRAW_MS && doneBytes < totalBytes) return;
                drawn = now;
                int permille = totalBytes > 0 ? (int) (doneBytes * 1000 / totalBytes) : 1000;
                AgvnUnpackService.progress(app, cancel, permille);
                main.post(() -> {
                    if (finished.get()) return;
                    bar.setIndeterminate(false);
                    bar.setProgress(permille);
                    percent.setText(a.getString(R.string.agvn_unpack_progress, permille / 10,
                            Formatter.formatShortFileSize(a, doneBytes), Formatter.formatShortFileSize(a, totalBytes)));
                    name.setText(file);
                });
            }

            @Override
            public boolean cancelled() {
                return cancel.get();
            }

            @Override
            public boolean deletesArchives() {
                return deletes;
            }
        };
        // said in the note, which stays: the first line tells the percent, of a try with a wrong password too
        IntConsumer trying = text -> note.setText(a.getString(text) + "\n" + a.getString(R.string.agvn_unpack_keep_open));
        // what the player copied last: read only while the app is on the screen, and said, as Android 12 says it too
        Supplier<String> copied = () -> {
            FutureTask<String> read = new FutureTask<>(() -> {
                String text = a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED) ? AgvnUnpackPassword.copied(a) : null;
                if (text != null) trying.accept(R.string.agvn_nc_unpack_trying_copied);
                return text;
            });
            main.post(read);
            try {
                return read.get(3, TimeUnit.SECONDS);
            } catch (Exception e) {
                read.cancel(false);
                return null;
            }
        };
        WORK.execute(() -> {
            if (source == null) source = AgvnArchiveSeries.last(archive);
            if (root == null) root = AgvnUnpackSpent.root(source, AgvnGameImporter.gamesRoots());
            if (root == null) root = AgvnGameImporter.getGamesRoot();
            AgvnUnpackKeys keys = new AgvnUnpackKeys(key -> AgvnUnpack.extract(source, key, place != null ? place : root, sevenZip, listener),
                    AgvnPasswords.of(app));
            AgvnUnpack.Result result = null;
            AgvnUnpackException error = null;
            try {
                result = !guessed ? keys.typed(password)
                        : keys.guess(password, () -> main.post(() -> trying.accept(R.string.agvn_nc_unpack_trying_saved)), copied);
            } catch (AgvnUnpackException e) {
                error = e;
            } catch (Throwable t) { // never leaves the dialog up
                error = new AgvnUnpackException(Reason.DAMAGED, null, 0, t);
            }
            if (result != null) AgvnNewArchive.unpacked(app, archive);
            boolean room = error != null && error.total > 0 && !error.kept && place == null; // more of it could be had
            AgvnMemoryCard card = room ? AgvnMemoryCard.find() : null, other = card != null && !card.holds(root) ? card : null;
            AgvnUnpack.Result unpacked = result;
            AgvnUnpackException failure = error;
            main.post(() -> {
                finished.set(true);
                boolean gone = a.isFinishing() || a.isDestroyed();
                boolean watching = !gone && a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED);
                AgvnUnpackService.end(app, cancel, watching ? null : AgvnUnpackPassword.notice(a, archive.getName(), failure));
                if (gone) return; // the folder is in AGVN: "Thêm game" finds it
                dialog.dismiss();
                if (unpacked == null) failed(password, guessed, failure, room, other);
                else done.onUnpacked(unpacked, keys.opened);
            });
        });
    }

    /** {@code room}: only that was lacking, before anything was unpacked. {@code card}: where the game may go instead. */
    private void failed(String given, boolean guessed, AgvnUnpackException e, boolean room, AgvnMemoryCard card) {
        String password = guessed ? null : given;
        android.util.Log.w("AGVN", "unpack " + archive.getName() + ": " + e.getMessage(), e.getCause());
        switch (e.reason) {
            case NEED_PASSWORD:
            case WRONG_PASSWORD:
                boolean typed = password != null && e.reason == Reason.WRONG_PASSWORD;
                if (typed) wrong++;
                AgvnUnpackPassword.ask(a, archive.getName(), typed ? password : null, wrong, again -> run(again, false));
                break;
            case CANCELLED:
                if (e.kept) {
                    new AlertDialog.Builder(a)
                            .setTitle(R.string.agvn_nc_nen_stopped_title)
                            .setMessage(R.string.agvn_nc_nen_kept)
                            .setPositiveButton(R.string.agvn_close, null)
                            .show();
                    break;
                }
                Toast.makeText(a, R.string.agvn_unpack_cancelled, Toast.LENGTH_SHORT).show();
                break;
            default:
                if (room && AgvnUnpackRoom.offer(a, e, card, () -> {
                    root = card.games();
                    run(given, guessed);
                }, () -> {
                    deletes = true;
                    run(given, guessed);
                })) break;
                new AlertDialog.Builder(a)
                        .setTitle(R.string.agvn_unpack_failed_title)
                        .setMessage(AgvnUnpackPassword.message(a, e))
                        .setPositiveButton(R.string.agvn_close, null)
                        .show();
        }
    }
}
