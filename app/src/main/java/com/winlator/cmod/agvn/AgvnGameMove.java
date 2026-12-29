/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Moving a game to another container, so it runs on that container's Wine ({@link AgvnWine10}). The move is asked for
 * while the game runs, or from "Tự sửa lỗi" ({@link #request}: extra agvnMoveTo), and done at the game's next start,
 * before anything reads it ({@link #prepare}, {@link #pending}): a running game writes its settings back to its file when
 * it ends. Its file, its icon, its saves in the Windows user folder (AgvnSaveLocations) and Unity's PlayerPrefs
 * (AgvnSavePrefs) go over; the game's own folder stays where it is, saves in it included. A game whose saves cannot all
 * be copied (a full phone) does not move, and the player is told.
 */
public final class AgvnGameMove {
    private static final String TAG = "AGVN", PROFILE = "profile/";
    static final String EXTRA_TO = "agvnMoveTo";
    /** The game failed on Proton 10 and went back, so that build ({@link AgvnWineBuild#failedOn}) is not offered again. */
    static final String EXTRA_NOT_TEN = "agvnNotWine10";

    private AgvnGameMove() {}

    /** The game moves to {@code target} at its next start. */
    static void request(Shortcut s, Container target) {
        s.putExtra(EXTRA_TO, String.valueOf(target.id));
        s.saveData();
    }

    /** True when the game of {@code card} moves before it runs again; "Chạy nhẹ" needs no Wine and does not wait for that. */
    static boolean asked(File card) {
        Map<String, String> extras = AgvnHtmlGame.readExtras(card);
        return !extras.getOrDefault(EXTRA_TO, "").isEmpty() && !AgvnHtmlGame.isLight(extras.get(AgvnHtmlGame.EXTRA_RUNNER));
    }

    static boolean asked(Shortcut s) {
        return !s.getExtra(EXTRA_TO).isEmpty() && !AgvnRunMode.isLight(s);
    }

    private static volatile String note;

    /** The last step before a library start (PreLaunchCheck): {@link #prepare(Activity, Shortcut, Consumer)}. */
    static void prepare(Activity a, Shortcut s, Runnable next) {
        prepare(a, s, moved -> next.run());
    }

    /**
     * The move asked for, off the main thread, then {@code next} with the moved game, null when it did not move. The saves
     * may be hundreds of MB, and those they replace are zipped too: done as the game's screen opened, that left it black
     * for so long that Android offered to close the app.
     */
    static void prepare(Activity a, Shortcut s, Consumer<Shortcut> next) {
        if (!asked(s)) {
            next.accept(null);
            return;
        }
        AlertDialog working = new AlertDialog.Builder(a).setMessage(R.string.agvn_save_working).setCancelable(false).show();
        List<String> told = new ArrayList<>();
        AgvnSaveDialogs.read(a, () -> pending(a, s, told), moved -> {
            working.dismiss();
            if (told.isEmpty()) next.accept(moved);
            else new AlertDialog.Builder(a).setMessage(String.join("\n\n", told)).setPositiveButton(android.R.string.ok, null)
                    .setOnDismissListener(d -> next.accept(moved)).show();
        }, () -> next.accept(null));
    }

    /**
     * For a start that neither the library nor {@link AgvnMoveActivity} prepared (a headset's), from
     * XServerDisplayActivity: the moved game when a move was asked for and is done, else null. Never throws.
     */
    public static Shortcut pending(Context ctx, Shortcut s) {
        List<String> told = new ArrayList<>();
        Shortcut moved = pending(ctx, s, told);
        if (!told.isEmpty()) Toast.makeText(ctx, String.join("\n\n", told), Toast.LENGTH_LONG).show();
        return moved;
    }

    /** As above; {@code told} gets what the player is to know. One at a time: the second finds the card gone. */
    private static synchronized Shortcut pending(Context ctx, Shortcut s, List<String> told) {
        String to = s != null && s.file.isFile() ? s.getExtra(EXTRA_TO) : "";
        if (to.isEmpty()) return null;
        Shortcut moved = null;
        try {
            Container target = new ContainerManager(ctx).getContainerById(Integer.parseInt(to.trim()));
            if (target == null || target.id == s.container.id) return null;
            try {
                moved = move(ctx, s, target, told);
            } catch (IOException e) {
                stays(ctx, s, target, e);
                told.add(ctx.getString(R.string.agvn_nc_luu_not_moved));
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "game not moved", e);
        } finally {
            // not before: a move cut short, for the app was closed meanwhile, is made at the next start then
            Shortcut now = moved != null ? moved : s;
            now.putExtra(EXTRA_TO, null);
            now.saveData();
            PreLaunchCheck.applyUeConfig(ctx, now); // where it runs now: the checks before the start left it for this
        }
        return moved;
    }

    /** For su-kien.txt, once the session has one: why a game did not move, or what did not go with it; or null. */
    static String takeNote() {
        String n = note;
        note = null;
        return n;
    }

    private static void note(String text) {
        note = note == null ? text : note + "; " + text;
    }

    /**
     * {@code s} runs where it was, with all its saves, for they could not be copied to {@code target}. The player is
     * told, and the fix that asked for the move never ran: "Tự sửa lỗi" may offer it again.
     */
    private static void stays(Context ctx, Shortcut s, Container target, IOException why) {
        Log.w(TAG, "game not moved: its saves cannot be copied", why);
        note("Chưa chuyển game sang Wine khác: không chép được save (" + why.getMessage() + ")");
        String fix = AgvnWine11.current(target) ? AgvnWine11Fix.ID
                : AgvnWine10.current(target) && !AgvnWine11.runs(s.container) ? AgvnWine10Fix.ID : "wine-old";
        Properties state = AgvnGoodConfig.load(ctx, s);
        if (fix.equals(AgvnRepair.trying(state))) AgvnRepairCheck.letGo(state);
        Set<String> tried = AgvnGoodConfig.tried(state);
        tried.remove(fix);
        state.setProperty(AgvnGoodConfig.TRIED, String.join(",", tried));
        AgvnGoodConfig.save(ctx, s, state);
    }

    /**
     * Moves {@code s} to {@code target}: the moved game, or null when a different game has its file name there. An error
     * when its saves or its file cannot be copied; it then stays where it is.
     */
    static Shortcut move(Shortcut s, Container target) throws IOException {
        return move(s, target, () -> AgvnSaveDialogs.newZip(s, "truoc-khi-chuyen"));
    }

    /** As above, with "Tự sửa lỗi"'s state of the game; {@code told} gets what the player is to know of its saves. */
    static Shortcut move(Context ctx, Shortcut s, Container target, List<String> told) throws IOException {
        File[] kept = {null};
        Shortcut moved = move(s, target, () -> kept[0] = AgvnSaveDialogs.newZip(s, "truoc-khi-chuyen"));
        if (moved == null) return null;
        AgvnGoodConfig.moved(ctx, s, moved); // a fix on trial too
        if (kept[0] != null) { // newer is not always further: they may be the player's real progress
            note("Đã chuyển " + s.name + " sang Wine khác và thay save cũ hơn ở đó, bản cũ cất trong " + kept[0].getName());
            told.add(ctx.getString(R.string.agvn_nc_luu_moved_kept));
        }
        if (AgvnSaveDialogs.prefsUnknown(s)) { // the other Wine has its registry still
            note("Đã chuyển " + s.name + " sang Wine khác, trừ PlayerPrefs: không đọc được tên hãng và tên game (app.info)");
            told.add(ctx.getString(R.string.agvn_nc_luu_prefs_left));
        }
        return moved;
    }

    /** As above; {@code keep} is asked for a file only when saves there are replaced. */
    private static Shortcut move(Shortcut s, Container target, Supplier<File> keep) throws IOException {
        File to = new File(target.getDesktopDir(), s.file.getName());
        if (to.exists() && !new Shortcut(target, to).path.equals(s.path)) {
            Log.w(TAG, "game not moved: " + to + " is another game");
            return null;
        }
        List<AgvnSaveLocations.Location> places = AgvnSaveLocations.find(s);
        String key = AgvnSaveDialogs.prefsKey(s);
        copySaves(places, new File(s.container.getRootDir(), ".wine"), new File(target.getRootDir(), ".wine"), key, s.name, keep);
        if (!s.cloneToContainer(target)) throw new IOException("game file not written");
        String base = s.file.getPath().replaceFirst("\\.desktop$", "");
        if (!s.file.delete()) Log.w(TAG, "old game file left: " + s.file);
        new File(base + ".lnk").delete();
        new File(base + ".bat").delete();
        Log.i(TAG, "game " + s.name + " moved to container " + target.id + " (" + target.getWineVersion() + ")");
        if (!AgvnSaveLocations.known(places, false) && key == null)
            note("Đã chuyển " + s.name + " sang Wine khác mà không biết game lưu save ở đâu");
        return new Shortcut(target, to);
    }

    /**
     * The saves of {@code places} in the Windows user folder, and the PlayerPrefs of {@code key}, from the Wine folder
     * {@code from} to {@code to}. The game may have some there, of another entry of it or from before it moved away: the
     * newer ones stay, and before any is replaced they are all zipped to {@code keep}.
     */
    static void copySaves(List<AgvnSaveLocations.Location> places, File from, File to, String key, String name,
                          Supplier<File> keep) throws IOException {
        File profile = new File(to, "drive_c/users/" + ImageFs.USER);
        File fromReg = new File(from, "user.reg"), toReg = new File(to, "user.reg");
        List<String> prefs = AgvnSavePrefs.read(fromReg, key), old = AgvnSavePrefs.read(toReg, key);
        if (old.containsAll(prefs) || AgvnSavePrefs.time(toReg, key) > AgvnSavePrefs.time(fromReg, key))
            prefs = Collections.emptyList();
        List<AgvnSaveLocations.Location> there = new ArrayList<>();
        try (AgvnSaveCopy copy = new AgvnSaveCopy()) {
            for (AgvnSaveLocations.Location place : places) {
                if (!place.zipPath.startsWith(PROFILE)) continue;
                File dir = new File(profile, place.zipPath.substring(PROFILE.length()));
                copy.addAll(place, dir);
                there.add(new AgvnSaveLocations.Location(dir, place.zipPath, place.files));
            }
            if (copy.replaces() || !prefs.isEmpty() && !old.isEmpty())
                AgvnSaveTransfer.export(there, Collections.emptyMap(), old, AgvnSavePrefs.written(toReg, key), name, keep.get());
            if (!prefs.isEmpty() && AgvnSavePrefs.write(toReg, key, prefs) == 0)
                throw new IOException("PlayerPrefs not written");
            copy.finish(false);
        }
    }
}
