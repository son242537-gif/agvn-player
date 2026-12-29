/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The list of game profiles kept up to date without a new app (C2, maintainer's decision 01/12/2026). The list is
 * assets/agvn/game-profiles.json; the maintainer attaches a newer copy to the pre-release {@link #TAG} of this
 * repository's GitHub Releases. The app reads it there only when the player taps "Kiểm tra cập nhật": never by
 * itself (the daily check reads agvn-update.txt alone), and nothing about the phone is sent. The copy is kept only
 * when it is a list by the app's own rules ({@link AgvnProfileCatalog#parse}) with a higher "catalogVersion" than the
 * list the phone has; a profile from it can do no more than a game's own agvn-profile.json. A game already in the
 * library keeps its settings unless the player takes the new profile ({@link AgvnProfileUpdate}).
 */
final class AgvnProfileList {
    private static final String LOG = "AGVN";
    /** The pre-release of this repository that holds the list. */
    static final String TAG = "ho-so-game";
    static final String FILE = "game-profiles.json";
    static final String URL = AgvnUpdateInfo.RELEASES + "download/" + TAG + "/" + FILE;
    static final String FOLDER = "agvn-profiles";
    /** No list of profiles is near this size. */
    static final int LIMIT = 2 << 20;

    private AgvnProfileList() {}

    static File file(Context ctx) {
        return new File(new File(ctx.getFilesDir(), FOLDER), FILE);
    }

    /**
     * Pure: the list in {@code json} when the phone should keep it, null when it is no newer than version
     * {@code have}. Throws for what is no list to use: no "catalogVersion", no game, or not the app's format.
     */
    static AgvnProfileCatalog accept(String json, int have) throws AgvnProfileException {
        AgvnProfileCatalog list = AgvnProfileCatalog.parse(json);
        if (list.version <= 0) throw new AgvnProfileException("Danh sách cấu hình game thiếu catalogVersion.");
        if (list.size() == 0) throw new AgvnProfileException("Danh sách cấu hình game không có game nào.");
        return list.version > have ? list : null;
    }

    /**
     * The downloaded list when it is newer than the app's own (version {@code own}); else null, and a file that is
     * no longer of use (the app was updated past it, or it cannot be read) is deleted.
     */
    static AgvnProfileCatalog stored(Context ctx, int own) {
        return stored(file(ctx), own);
    }

    static AgvnProfileCatalog stored(File file, int own) {
        if (!file.isFile()) return null;
        AgvnProfileCatalog list = null;
        try {
            if (file.length() > LIMIT) throw new IOException("too large");
            list = accept(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8), own);
        } catch (IOException | AgvnProfileException e) {
            Log.w(LOG, "the downloaded list of game profiles is not used: " + e.getMessage());
        }
        if (list == null && !file.delete()) Log.w(LOG, file + " not deleted");
        return list;
    }

    /**
     * On the player's "Kiểm tra cập nhật", off the main thread: reads the list on Releases and keeps it when it is
     * newer. Returns how many games the new list has; 0 when none is published or the phone's is as new. A list
     * that cannot be read is refused, and the phone goes on with its own.
     */
    static int refresh(Context ctx) throws IOException {
        byte[] bytes = AgvnUpdater.getBytes(ctx, URL, LIMIT, true);
        if (bytes == null) return 0;
        AgvnProfileCatalog list;
        try {
            list = accept(new String(bytes, StandardCharsets.UTF_8), AgvnProfileCatalog.get(ctx).version);
        } catch (AgvnProfileException e) {
            Log.w(LOG, "the list of game profiles on Releases is refused: " + e.getMessage());
            return 0;
        }
        if (list == null) return 0;
        store(file(ctx), bytes);
        AgvnProfileCatalog.reload();
        Log.i(LOG, "game profiles: list " + list.version + " with " + list.size() + " games");
        return list.size();
    }

    /** Written beside the file, then moved over it: a write that is cut off leaves the list that was there. */
    static void store(File file, byte[] bytes) throws IOException {
        File folder = file.getParentFile(), half = new File(folder, file.getName() + ".part");
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("no folder for the list");
        try (OutputStream out = new FileOutputStream(half)) {
            out.write(bytes);
        }
        if (!half.renameTo(file)) {
            half.delete();
            throw new IOException("the list could not be stored");
        }
    }
}
