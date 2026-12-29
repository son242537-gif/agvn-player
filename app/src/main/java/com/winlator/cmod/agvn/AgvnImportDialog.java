/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.FileManagerFragment;
import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * "Thêm game": asks for storage access when needed, then opens the full-screen game list ({@link AgvnAddGameHost}).
 * Tapping a game previews the settings it will get and imports it (again, for a game already in the library).
 */
public final class AgvnImportDialog {
    /** One import at a time, in tap order. */
    static final ExecutorService IO = Executors.newSingleThreadExecutor();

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
            RuntimeException error = null;
            try {
                found = AgvnImportEntry.forFile(activity, file);
            } catch (RuntimeException e) {
                error = e;
            }
            AgvnImportEntry entry = found;
            String failure = error != null ? String.valueOf(error.getMessage()) : null;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (entry == null) showError(activity, activity.getString(R.string.agvn_import_failed, failure));
                else preview(activity, entry, onImported);
            });
        });
    }

    /** The preview of {@code entry}, at its own strength when the library has it ({@link AgvnReimport#tier}). */
    static void preview(MainActivity activity, AgvnImportEntry entry, Runnable onImported) {
        if (AgvnWebPackOffer.asks(activity, entry, () -> preview(activity, entry, onImported))) return;
        DeviceTier tier = AgvnReimport.tier(entry.existing, DeviceTierManager.current(activity));
        preview(activity, entry.dir, entry.variant, tier, entry.existing, onImported);
    }

    /**
     * Settings preview for one game ({@code variant}: its exe when the folder holds several games or it was picked by
     * hand, else null); {@code onImported} runs after a successful import.
     */
    static void preview(MainActivity activity, File gameDir, String variant, DeviceTier tier,
                        AgvnLibraryIndex.Existing existing, Runnable onImported) {
        AgvnGameImporter.Candidate candidate;
        try {
            candidate = AgvnGameImporter.load(gameDir, AgvnProfileCatalog.get(activity), variant);
        } catch (AgvnProfileException e) {
            showError(activity, e.getMessage());
            return;
        }
        AgvnProfile p = candidate.profile;
        LaunchPresetResolver.Effective eff = LaunchPresetResolver.resolve(p, tier, DeviceTierManager.getRules(activity).preset(tier));
        StringBuilder msg = new StringBuilder();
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
        msg.append(activity.getString(R.string.agvn_import_preview_controls, activity.getString(AgvnLayouts.labelRes(AgvnLayouts.kindFor(p, candidate.engine))))).append('\n');
        String runner = existing != null ? existing.runner : null;
        AgvnRunMode.Light light = AgvnRunMode.atImport(p, candidate.engine, gameDir, new File(gameDir, candidate.exe), runner);
        if (light != null)
            msg.append(activity.getString(R.string.agvn_import_preview_html)).append('\n');
        else if (AgvnRenpyNewer.needsWindows(gameDir))
            msg.append(activity.getString(R.string.agvn_nc_renpy_newer)).append('\n');
        boolean films = AgvnImportFilms.skipped(light, gameDir), choose = films && AgvnImportFilms.asks(candidate, runner);
        if (films && !choose) msg.append(activity.getString(R.string.agvn_nc_films_skipped)).append('\n');
        if (AgvnLocale.JAPANESE.equals(AgvnLocale.forGame(p, candidate.engine, gameDir.getName(), candidate.exe)))
            msg.append(activity.getString(R.string.agvn_import_preview_japanese)).append('\n');
        if (eff.texturePool > 0 && candidate.engine == GameExeResolver.Engine.UNREAL) {
            msg.append(activity.getString(R.string.agvn_import_preview_pool, eff.texturePool)).append('\n');
            if (eff.texturePool > availableRamMb(activity))
                msg.append('\n').append(activity.getString(R.string.agvn_import_pool_warning)).append('\n');
        }
        if (!candidate.wrong.isEmpty())
            msg.append('\n').append(activity.getString(R.string.agvn_nc_profile_wrong, String.join(", ", candidate.wrong))).append('\n');
        AlertDialog box = new AlertDialog.Builder(activity)
                .setTitle(p.name)
                .setMessage(msg.toString().trim())
                .setPositiveButton(existing != null ? R.string.agvn_import_update : R.string.agvn_import_confirm,
                        // AGVN: a second copy of a game the library has is asked about first (AgvnImportTwin)
                        (d, w) -> AgvnImportTwin.ask(activity, candidate, existing, () -> AgvnImportFilms.ask(activity, candidate, choose,
                                () -> doImport(activity, candidate, tier, existing, onImported))))
                .setNeutralButton(activity.getString(R.string.agvn_import_change_tier, DeviceTierManager.label(activity, tier)), (d, w) ->
                        AgvnTierDialog.choose(activity, activity.getString(R.string.agvn_tier_for_game), tier.ordinal() + 1,
                                chosen -> preview(activity, gameDir, variant, chosen != null ? chosen : DeviceTierManager.detect(activity), existing, onImported)))
                .setNegativeButton(R.string.agvn_cancel, null)
                .show();
        if (light == null) AgvnGodotReason.explain(activity, candidate.engine, new File(gameDir, candidate.exe), box, true);
        AgvnRenpy7Default.look(activity, candidate, existing != null, box);
        // a guess whether the phone can run it; a player who has the game already knows better
        if (existing == null) AgvnGameFit.tell(activity, candidate, box);
    }

    /**
     * Imports into the container the game already lives in (same name, so the shortcut is updated), else Proton 9's
     * ({@link AgvnWine10#forImport}).
     */
    private static void doImport(MainActivity activity, AgvnGameImporter.Candidate candidate, DeviceTier tier,
                                 AgvnLibraryIndex.Existing existing, Runnable onImported) {
        if (new ContainerManager(activity).getContainers().isEmpty()) {
            showError(activity, activity.getString(R.string.agvn_import_no_container));
            return;
        }
        if (existing != null) candidate.profile.name = existing.name;
        Container known = existing != null ? existing.container : null;
        File exe = new File(candidate.gameDir, candidate.exe);
        // writing the shortcut and reading the exe icon touch storage: off the main thread
        IO.execute(() -> {
            Exception error = null;
            String olderName = null;
            try {
                Container own = known != null ? known : holding(activity, exe);
                // AGVN: another version of a game in the library joins its container, where its saves are
                com.winlator.cmod.container.Shortcut older = own != null ? null : AgvnGameVersions.older(
                        new ContainerManager(activity).loadShortcuts(), candidate.profile.name, exe);
                Container container = own != null ? own : older != null ? older.container : AgvnWine10.forImport(activity);
                if (container == null) throw new IllegalStateException(activity.getString(R.string.agvn_import_no_container));
                FileManagerFragment.ensureExternalStorageMapped(container, exe); // a memory card's game: its drive letter
                File made = AgvnGameImporter.importGame(activity, container, candidate, tier);
                // "both use the same saves" is said only when it is so
                if (older != null && AgvnGameVersions.copyFolderSaves(activity, older,
                        new com.winlator.cmod.container.Shortcut(container, made))) olderName = older.name;
            } catch (Exception e) {
                error = e;
            }
            Exception failure = error;
            String sharedWith = olderName;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (failure != null) {
                    showError(activity, activity.getString(R.string.agvn_import_failed, String.valueOf(failure.getMessage())));
                    return;
                }
                String done = sharedWith != null
                        ? activity.getString(R.string.agvn_import_new_version, candidate.profile.name, sharedWith)
                        : activity.getString(R.string.agvn_import_done, candidate.profile.name);
                Toast.makeText(activity, done, Toast.LENGTH_LONG).show();
                if (onImported != null) onImported.run();
                activity.navigateToMainDestination(R.id.main_menu_shortcuts);
            });
        });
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

    private static void showError(Context ctx, String message) {
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.agvn_import_error_title)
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
