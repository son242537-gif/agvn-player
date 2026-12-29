/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.util.function.IntConsumer;

/**
 * "Chạy bằng Wine mới nhất (Proton 11)" in "Tự sửa lỗi" ({@link AgvnWine11}; maintainer's decision, 02/12/2026). It
 * costs a download (117 MB) and 1.3 GB of the phone's storage, so it is offered when its problem shows and nothing
 * cheaper is left:
 * <ul><li>to a game on Proton 10 for the problems Proton 10 was offered for (a movie that ends the game, Wine that does
 * not start, a Chromium game that stays on its first page, a freeze): Proton 10 did not cure it;</li>
 * <li>to a game on Proton 9 or 10 whose sound the player reports ({@link #SOUND}): Proton 11's DirectMusic and
 * DirectShow are what the older two lack;</li>
 * <li>to a game whose text is broken ({@link #TEXT}) on a Proton 10 that runs it in English whatever it is set to:
 * Proton 11 takes the game's language ({@link AgvnWine10#ignoresLanguage}).</li></ul>
 * The game moves to Proton 11's container at its next start ({@link AgvnGameMove}); the start from the library
 * downloads and unpacks Proton 11 first when it is not there ({@link #prepare}). A game that fails on Proton 11 goes
 * back to the container it came from ("wine-old") and is not offered Proton 11 again.
 */
final class AgvnWine11Fix {
    static final String ID = "wine-11";
    /** "1": the game moves to Proton 11 at its next start from the library, once Proton 11 is unpacked. */
    static final String EXTRA_WANTED = "agvnWine11Wanted";
    /** game-problems.json's report of no sound, or bad sound. */
    static final String SOUND = "report-sound";
    /** Its report of broken text, boxes or strange letters. */
    static final String TEXT = "report-text";

    private AgvnWine11Fix() {}

    /** Pure: whether a game is offered Proton 11. {@code on10}, {@code on11}: the Wine it runs; else Proton 9. */
    static boolean offered(boolean on10, boolean on11, boolean cameBack, boolean sound) {
        return !on11 && !cameBack && (on10 || sound);
    }

    /** The button for {@code s}, or null. */
    static AgvnFixes.Fix make(Activity a, Shortcut s, AgvnProblemCatalog.Finding finding) {
        boolean sound = finding != null && SOUND.equals(finding.id());
        boolean on10 = finding != null && TEXT.equals(finding.id())
                ? AgvnWine10.ignoresLanguage(s.container.getWineVersion()) : AgvnWine10.runs(s.container);
        if (!offered(on10, AgvnWine11.runs(s.container), AgvnWine11.failed(s), sound) || AgvnWineMono.staysOnNine(s)) return null;
        return new AgvnFixes.Fix(ID, a.getString(R.string.agvn_fix_wine_11), null);
    }

    /** The move when Proton 11's container is there, else the mark {@link #prepare} acts on; the caller saves. */
    static void apply(Context ctx, Shortcut s) {
        Container eleven = AgvnWine11.find(new ContainerManager(ctx).getContainers());
        if (eleven != null) to(s, eleven);
        else s.putExtra(EXTRA_WANTED, "1");
    }

    /** Marks the move to {@code eleven}, and where the game comes from; the caller saves. */
    private static void to(Shortcut s, Container eleven) {
        s.putExtra(AgvnWine11.EXTRA_FROM, String.valueOf(s.container.id));
        s.putExtra(AgvnGameMove.EXTRA_TO, String.valueOf(eleven.id));
    }

    /** Before a library start (PreLaunchCheck): Proton 11 downloaded and unpacked for a game that wants it. */
    static void prepare(Activity a, Shortcut s, Runnable next) {
        if (!"1".equals(s.getExtra(EXTRA_WANTED))) {
            next.run();
            return;
        }
        Log.i("AGVN", "Proton 11 fetched and unpacked before " + s.name + " starts");
        AlertDialog dialog = new AlertDialog.Builder(a)
                .setMessage(a.getString(R.string.agvn_wine11_installing, 0))
                .setCancelable(false)
                .show();
        fetch(a, percent -> {
            if (dialog.isShowing()) dialog.setMessage(a.getString(R.string.agvn_wine11_installing, percent));
        }, (fetched, eleven) -> {
            try {
                if (dialog.isShowing()) dialog.dismiss();
            } catch (RuntimeException e) {
                // its screen is gone already
            }
            // "Để sau", or a download that did not come: the game stays on its Wine, and is not asked again at
            // every start; the fix never ran, so "Tự sửa lỗi" may offer it again (AgvnRepairCheck.notFetched)
            s.putExtra(EXTRA_WANTED, null);
            if (eleven != null) to(s, eleven);
            else if (fetched) Toast.makeText(a, R.string.agvn_wine11_failed, Toast.LENGTH_LONG).show();
            s.saveData();
            if (eleven == null) AgvnRepairCheck.notFetched(a, s, ID);
            if (!a.isFinishing() && !a.isDestroyed()) next.run(); // on the Wine it had when Proton 11 could not be
        });
    }

    /** What {@link #fetch} ends with, on the main thread: whether the package is on the phone, and the container. */
    interface Done {
        void done(boolean fetched, Container eleven);
    }

    /**
     * Off the main thread: Proton 11's package (asked for and downloaded when it is not on the phone), then its
     * container, with {@code percent} told on the main thread while it unpacks.
     */
    static void fetch(Activity a, IntConsumer percent, Done done) {
        Context app = a.getApplicationContext();
        new Thread(() -> {
            boolean fetched = AgvnWine11.fetched(a);
            Container eleven = !fetched ? null
                    : AgvnWine11.container(app, p -> a.runOnUiThread(() -> percent.accept(p)));
            a.runOnUiThread(() -> done.done(fetched, eleven));
        }, "AgvnWine11").start();
    }

    /** From a running game (the movie bar): the move asked for, saved; the caller starts the game again. */
    static void request(Shortcut s, Container eleven) {
        to(s, eleven);
        s.saveData();
    }
}
