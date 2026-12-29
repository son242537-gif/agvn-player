/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.FileManagerFragment;
import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * "Thêm game": asks for storage access when needed, then opens the full-screen game list ({@link AgvnAddGameHost}).
 * Tapping a game previews the settings it will get and imports it (again, for a game already in the library).
 */
public final class AgvnImportDialog {
    /** One import at a time, in tap order. */
    static final ExecutorService IO = Executors.newSingleThreadExecutor();

    /** The preview asked for last: a second tap while the first is read opens one box, not two. On the main thread. */
    private static int asked;

    private AgvnImportDialog() {}

    /** Adds {@code more} to what {@code box} says, if it still shows: several looks at the game's files end after it opened. */
    static void add(AlertDialog box, String more) {
        TextView said = box.findViewById(android.R.id.message);
        if (box.isShowing() && said != null) said.append(more);
    }

    public static void show(MainActivity activity) {
        if (AgvnGameImporter.storageBlocked()) {
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.agvn_import_title)
                    .setMessage(R.string.agvn_import_no_permission)
                    .setPositiveButton(R.string.agvn_import_grant, (d, w) -> openStoragePermission(activity))
                    .setNegativeButton(R.string.agvn_close, null)
                    .show();
            return;
        }
        AgvnAddGameHost.show(activity);
    }

    /** The library's "Thêm từ tệp nén": the same screen, opened on its archive picker. */
    public static void showArchive(MainActivity activity) {
        if (AgvnGameImporter.storageBlocked()) show(activity); // the permission question first
        else AgvnAddGameHost.show(activity, true);
    }

    /**
     * The game a file picked by hand belongs to (the file manager, "Chọn thư mục khác"), previewed as one from the list
     * is: both ways give the same game.
     */
    public static void previewFile(MainActivity activity, File file, Runnable onImported) {
        IO.execute(() -> { // the folder and the library are read from storage
            AgvnImportEntry found = null;
            try {
                found = AgvnImportEntry.forFile(activity, file);
            } catch (RuntimeException e) {
                Log.w("AGVN", "game not looked at: " + file, e);
            }
            AgvnImportEntry entry = found;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (entry == null) showError(activity, file.getName(), activity.getString(R.string.agvn_import_failed));
                else preview(activity, entry, onImported);
            });
        });
    }

    /** The preview of {@code entry}, at its own strength when the library has it ({@link AgvnReimport#tier}). */
    static void preview(MainActivity activity, AgvnImportEntry entry, Runnable onImported) {
        DeviceTier tier = AgvnReimport.tier(entry.existing, DeviceTierManager.current(activity));
        preview(activity, entry.dir, entry.variant, entry.chosen, tier, entry.existing, onImported);
    }

    /**
     * One game before it is added: its picture, its name, where it is, and what the player should know; the settings it
     * will get are behind "Chi tiết" ({@link AgvnImportDetails}). {@code variant}: its exe when the folder holds several
     * games or it was picked by hand, else null; {@code exe}: the one the player has the folder's own game start with, null
     * for the app's choice; {@code onImported} runs after a successful import; one that is an {@link AgvnAdded.Screen} can
     * stay open for another.
     */
    static void preview(MainActivity activity, File gameDir, String variant, String exe, DeviceTier tier,
                        AgvnLibraryIndex.Existing existing, Runnable onImported) {
        int turn = ++asked;
        IO.execute(() -> { // the game's files are read: a slow memory card held the screen
            AgvnGameImporter.Candidate read = null;
            StringBuilder say = new StringBuilder(), details = new StringBuilder();
            String title = activity.getString(R.string.agvn_import_error_title), wrong = activity.getString(R.string.agvn_import_failed);
            try {
                AgvnGameImporter.Candidate c = AgvnGameImporter.load(gameDir, AgvnProfileCatalog.get(activity), variant, exe);
                describe(activity, c, tier, existing, say, details);
                read = c;
            } catch (AgvnProfileException e) {
                Log.w("AGVN", "game not added: " + gameDir, e);
                wrong = e.say(activity);
            } catch (RuntimeException e) {
                Log.w("AGVN", "game not looked at: " + gameDir, e);
            }
            AgvnGameImporter.Candidate candidate = read;
            String error = wrong;
            activity.runOnUiThread(() -> {
                if (turn != asked || activity.isFinishing() || activity.isDestroyed()) return;
                if (candidate == null) showError(activity, title, error);
                else box(activity, candidate, variant, exe, tier, existing, onImported, say, details.toString().trim());
            });
        });
    }

    /** What the preview says of {@code candidate}, and what is behind its "Chi tiết" ({@code msg}). Reads the game's files. */
    private static void describe(MainActivity activity, AgvnGameImporter.Candidate candidate, DeviceTier tier,
                                 AgvnLibraryIndex.Existing existing, StringBuilder say, StringBuilder msg) {
        File gameDir = candidate.gameDir;
        AgvnProfile p = candidate.profile;
        LaunchPresetResolver.Effective eff = LaunchPresetResolver.resolve(p, tier, DeviceTierManager.getRules(activity).preset(tier));
        say.append(activity.getString(R.string.agvn_nc_preview_place, AgvnImportTwin.where(activity, gameDir)));
        msg.append(activity.getString(R.string.agvn_import_preview_tier, DeviceTierManager.label(activity, tier))).append('\n');
        boolean hasExe = new File(gameDir, candidate.exe).isFile();
        msg.append(hasExe ? activity.getString(R.string.agvn_import_preview_exe, candidate.exe)
                : activity.getString(R.string.agvn_import_preview_no_exe)).append('\n');
        int fps = AgvnFrameLock.fps(candidate.engine.name(), eff.fps); // as the import writes it
        msg.append(activity.getString(R.string.agvn_import_preview_fps, fps > 0 ? String.valueOf(fps) : activity.getString(R.string.agvn_unlimited))).append('\n');
        String screen = AgvnGameFrame.screen(candidate.engine.name(), eff.resolution, candidate.gameSize); // as the import writes it
        int why = candidate.engine == GameExeResolver.Engine.KIRIKIRI ? R.string.agvn_import_preview_game_size : R.string.agvn_nc_frame_preview;
        msg.append(screen != null && !screen.equals(eff.resolution) ? activity.getString(why, screen)
                : activity.getString(R.string.agvn_import_preview_resolution, screen != null ? screen : activity.getString(R.string.agvn_default_value))).append('\n');
        msg.append(activity.getString(R.string.agvn_import_preview_controls, activity.getString(AgvnLayouts.labelRes(AgvnLayouts.kindFor(p,
                AgvnReimport.keysOf(existing != null ? existing.engine : null, candidate.engine)))))).append('\n');
        String runner = existing != null ? existing.runner(p) : null;
        AgvnRunMode.Light light = AgvnRunMode.atImport(p, candidate.engine, gameDir, new File(gameDir, candidate.exe), runner);
        candidate.toWindows = light == null;
        if (light != null)
            msg.append(activity.getString(R.string.agvn_import_preview_html)).append('\n');
        else if (hasExe && AgvnGuarded.layer(new File(gameDir, candidate.exe)) != null)
            say.append("\n\n").append(activity.getString(R.string.agvn_nc_guarded));
        else if (AgvnRenpyNewer.needsWindows(gameDir))
            msg.append(activity.getString(R.string.agvn_nc_renpy_newer)).append('\n');
        boolean films = AgvnImportFilms.skipped(light, gameDir);
        candidate.askFilms = films && AgvnImportFilms.asks(candidate, runner);
        if (films && !candidate.askFilms) say.append("\n\n").append(activity.getString(R.string.agvn_nc_films_skipped));
        if (AgvnLocale.JAPANESE.equals(AgvnReimport.locale(existing != null ? existing.locale : null, p, candidate.engine, gameDir.getName(), candidate.exe,
                AgvnExeLanguage.of(new File(gameDir, candidate.exe)))))
            msg.append(activity.getString(R.string.agvn_import_preview_japanese)).append('\n');
        if (eff.texturePool > 0 && candidate.engine == GameExeResolver.Engine.UNREAL) {
            msg.append(activity.getString(R.string.agvn_import_preview_pool, eff.texturePool)).append('\n');
            if (eff.texturePool > availableRamMb(activity))
                say.append("\n\n").append(activity.getString(R.string.agvn_import_pool_warning));
        }
        if (!candidate.wrong.isEmpty())
            say.append("\n\n").append(activity.getString(R.string.agvn_nc_profile_wrong, String.join(", ", candidate.wrong)));
    }

    private static void box(MainActivity activity, AgvnGameImporter.Candidate candidate, String variant, String exe, DeviceTier tier,
                            AgvnLibraryIndex.Existing existing, Runnable onImported, CharSequence say, String details) {
        File gameDir = candidate.gameDir;
        AgvnProfile p = candidate.profile;
        AlertDialog box = new AlertDialog.Builder(activity)
                .setTitle(p.name)
                .setMessage(say)
                .setPositiveButton(existing != null ? R.string.agvn_import_update : R.string.agvn_import_confirm,
                        // AGVN: a second copy of a game the library has is asked about first (AgvnImportTwin)
                        (d, w) -> AgvnImportTwin.ask(activity, candidate, existing, onImported, () -> AgvnImportFilms.ask(activity, candidate, candidate.askFilms,
                                () -> doImport(activity, candidate, tier, existing, onImported))))
                .setNeutralButton(R.string.agvn_nc_preview_details, null) // AgvnImportDetails
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
        AgvnImportDetails.picture(activity, candidate, box);
        AgvnImportDetails.offer(activity, candidate, box, details, tier,
                chosen -> preview(activity, gameDir, variant, exe, chosen, existing, onImported),
                other -> preview(activity, gameDir, null, other, tier, existing, onImported));
        AgvnGameMissing.tell(activity, candidate, existing != null ? existing.runner(p) : null, box);
        if (candidate.toWindows) AgvnGodotReason.explain(activity, candidate.engine, new File(gameDir, candidate.exe), box, true);
        AgvnRenpy7Default.look(activity, candidate, existing != null, box);
        // a guess whether the phone can run it; a player who has the game already knows better
        if (existing == null) AgvnGameFit.tell(activity, candidate, box);
    }

    private static void doImport(MainActivity activity, AgvnGameImporter.Candidate candidate, DeviceTier tier,
                                 AgvnLibraryIndex.Existing existing, Runnable onImported) {
        if (new ContainerManager(activity).getContainers().isEmpty()) {
            showError(activity, candidate.profile.name, activity.getString(R.string.agvn_import_no_container));
            return;
        }
        if (existing != null) {
            candidate.profile.name = existing.name;
            candidate.over = existing.over;
        }
        Container known = existing != null ? existing.container : null;
        IO.execute(() -> {
            AgvnAdded made = null;
            try {
                made = add(activity, candidate, tier, known, known != null ? Collections.emptyList() : new ContainerManager(activity).loadShortcuts());
            } catch (Exception e) {
                // most often no room left; what could not be written ("/data/user/0/…desktop") says nothing to the player
                Log.w("AGVN", "game not added: " + candidate.gameDir, e);
            }
            AgvnAdded added = made;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (added == null) {
                    showError(activity, candidate.profile.name, activity.getString(R.string.agvn_import_failed));
                    return;
                }
                if (existing == null) { // "Chơi ngay", "Thêm game khác"
                    added.tell(activity, onImported);
                    return;
                }
                Toast.makeText(activity, activity.getString(R.string.agvn_import_done, added.game.name), Toast.LENGTH_LONG).show();
                if (onImported != null) onImported.run();
                AgvnProfileUpdate.reload(activity);
            });
        });
    }

    /**
     * Imports into {@code known}, the container the game already lives in (same name, so the shortcut is updated), else
     * Proton 9's ({@link AgvnWine10#forImport}). {@code library}: where an older version of the game may be. Writing the
     * shortcut and reading the exe icon touch storage: off the main thread.
     */
    static AgvnAdded add(Context ctx, AgvnGameImporter.Candidate candidate, DeviceTier tier, Container known, List<Shortcut> library)
            throws IOException {
        File exe = new File(candidate.gameDir, candidate.exe);
        Container own = known != null ? known : holding(ctx, exe);
        // AGVN: another version of a game in the library joins its container, where its saves are
        Shortcut older = candidate.newOf != null ? candidate.newOf
                : own != null ? null : AgvnGameVersions.older(library, candidate.profile.name, exe);
        Container container = own != null ? own : older != null ? older.container : AgvnWine10.forImport(ctx);
        if (container == null) throw new IllegalStateException("no container");
        FileManagerFragment.ensureExternalStorageMapped(container, exe); // a memory card's game: its drive letter
        Shortcut game = new Shortcut(container, AgvnGameImporter.importGame(ctx, container, candidate, tier));
        boolean taken = candidate.newOf != null && AgvnNewVersion.take(ctx, older, game); // first: where it saves goes by how it runs
        String saves = older != null ? AgvnGameVersions.copyFolderSaves(ctx, older, game) : null;
        return new AgvnAdded(game, taken ? AgvnNewVersion.told(ctx, game, saves) : saves);
    }

    /** The container on whose drive C the game is (an installer put it there), or null: it runs in that one only. */
    private static Container holding(Context ctx, File exe) {
        for (Container c : new ContainerManager(ctx).getContainers())
            if (AgvnProfileValidator.isInside(exe, new File(c.getRootDir(), ".wine/drive_c"))) return c;
        return null;
    }

    private static void openStoragePermission(MainActivity activity) {
        try {
            Intent intent = android.os.Build.VERSION.SDK_INT >= 30
                    ? new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + activity.getPackageName()))
                    : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
        } catch (Exception e) {
            activity.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + activity.getPackageName())));
        }
    }

    private static void showError(Context ctx, String title, String message) {
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static long availableRamMb(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return mi.availMem >> 20;
    }
}
