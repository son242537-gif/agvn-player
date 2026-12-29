/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;

import java.io.File;

/**
 * The card of a web game whose pages were unpacked ({@link AgvnWebPack}) while the library had it: "Thêm game" writes the
 * engine and the page of a card, but a card that follows its game to another folder ({@link AgvnMovedCard}) or whose pages
 * are unpacked again after a patch kept those of before. The game then went on in Wine, and its saves were looked for by
 * the wrong engine.
 */
final class AgvnWebPackCard {
    private AgvnWebPackCard() {}

    /** The cards of the game in {@code dir} start the pages it has now; true when one started another. Slow: off the main thread. */
    static boolean follow(Context ctx, File dir) {
        boolean changed = false;
        for (Shortcut s : new ContainerManager(ctx).loadShortcuts()) {
            if (!dir.equals(AgvnImportTwin.folderOf(s))) continue;
            String page = s.getExtra(AgvnHtmlGame.EXTRA_INDEX);
            refresh(s, dir);
            changed |= !page.equals(s.getExtra(AgvnHtmlGame.EXTRA_INDEX));
        }
        return changed;
    }

    /** {@code s}, whose game is in {@code dir}, gets what "Thêm game" would write; the way the player chose to run it stays. */
    static void refresh(Shortcut s, File dir) {
        // a card for another exe than the folder's game says nothing of the pages
        if (AgvnWebPack.folder(dir) == null || !s.getExtra(AgvnExeChoice.EXTRA_BESIDE).isEmpty() || !s.getExtra(AgvnExeChoice.EXTRA_CHOSEN).isEmpty()) return;
        GameExeResolver.Engine engine = GameExeResolver.detectEngine(dir);
        AgvnRunMode.Light light = AgvnRunMode.atImport(AgvnQuality.profileOf(s), engine, dir, AgvnGameVersions.exeOf(s), s.getExtra(AgvnHtmlGame.EXTRA_RUNNER));
        s.putExtra(AgvnGameImporter.EXTRA_ENGINE, engine.name());
        if (light != null) AgvnRunMode.toLight(s, light);
        else s.saveData();
    }
}
