/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** The games of "Dung lượng" as the library has them now, each with its folder, and the picture cache. Worker threads. */
final class AgvnStorageGames {
    final List<Shortcut> games;
    private final List<Container> environments;
    private final List<File> storages = AgvnGameImporter.storageVolumes(), drives = new ArrayList<>();
    private final File kept = new File(SettingsFragment.DEFAULT_WINLATOR_PATH);

    AgvnStorageGames(Context ctx) {
        ContainerManager manager = new ContainerManager(ctx);
        environments = manager.getContainers();
        games = manager.loadShortcuts();
        for (Container c : environments) drives.add(new File(c.getRootDir(), ".wine/drive_c"));
    }

    private static AgvnGameFolder.Game game(Shortcut s) {
        File exe = AgvnGameVersions.exeOf(s);
        return new AgvnGameFolder.Game(s.name, AgvnGameFolder.of(s.getExtra(AgvnGameImporter.EXTRA_GAME_DIR), exe), exe);
    }

    /** The folder {@code s} has for itself, past every link; null when it has none, or it is gone. */
    File folder(Shortcut s) {
        File dir = game(s).dir;
        return dir != null && dir.isDirectory() && !AgvnGameFolder.shared(dir, storages, drives, kept)
                ? new File(AgvnGameScanner.canonical(dir)) : null;
    }

    /** Whether the folder of {@code s} may go with it. */
    AgvnGameFolder.Answer check(Shortcut s) {
        List<AgvnGameFolder.Game> others = new ArrayList<>();
        for (Shortcut o : games) if (!o.file.equals(s.file)) others.add(game(o));
        return AgvnGameFolder.check(game(s), storages, drives, kept, others);
    }

    /** What the graphics driver and DXVK keep to draw faster, of the games of every environment together. */
    long cache(BooleanSupplier stopped) {
        long sum = 0;
        for (Container c : environments) sum += AgvnGameFolder.size(cache(c), stopped);
        return sum;
    }

    /** As "Xóa bộ đệm" in an environment's properties, for all of them. */
    void clearCache() {
        for (Container c : environments) {
            FileUtils.clear(cache(c));
            c.putExtra("desktopTheme", null);
            c.saveData();
        }
    }

    private static File cache(Container c) {
        return new File(c.getRootDir(), ".cache");
    }
}
