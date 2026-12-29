/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.webkit.WebResourceResponse;
import android.widget.Toast;

import com.winlator.cmod.R;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * An engine of "Chạy nhẹ" that is not in the APK: a zip the app downloads ({@link AgvnParts}) as the first game that
 * needs it starts, once the player says yes, and unpacks into a folder of the app's files. Ruffle for Flash
 * ({@link AgvnRuffle}) and wolf-web for WOLF RPG ({@link AgvnWolfWeb}) run in the web runner ({@link AgvnHtmlActivity}) on
 * a page of the app's own, which asks for their files at an address of the app's ({@link #serve}); OnscripterYuri for
 * NScripter ({@link AgvnOnsGame}) is a library.
 */
final class AgvnEnginePart {
    final AgvnParts.Part part;
    private final String folder;
    /** Bytes of its files, with some room. */
    private final long unpackedBytes;

    AgvnEnginePart(AgvnParts.Part part, String folder, long unpackedBytes) {
        this.part = part;
        this.folder = folder;
        this.unpackedBytes = unpackedBytes;
    }

    File dir(Context ctx) {
        return new File(ctx.getFilesDir(), folder);
    }

    boolean unpacked(Context ctx) {
        return part.published() && AgvnRenpyFiles.marked(dir(ctx), AgvnRenpyFiles.STAMP, part.sha256);
    }

    /**
     * For a game that starts without the engine on the phone: asks for it, unpacks it, and starts {@code a} anew. When
     * it does not come {@code a} ends: back to the library, where "Cách chạy" has Windows for a game with an exe.
     */
    void bring(Activity a) {
        new Thread(() -> {
            boolean there = part.published() && AgvnPartDialog.await(a, part, unpackedBytes) && unpack(a);
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (there) a.recreate();
                else a.finish();
            });
        }, "agvn-" + folder).start();
    }

    private synchronized boolean unpack(Activity a) {
        if (unpacked(a)) return true;
        try (InputStream zip = new FileInputStream(AgvnParts.file(a, part))) {
            AgvnRenpyFiles.unpack(zip, dir(a), part.sha256);
            AgvnParts.unpacked(a, part);
            return true;
        } catch (IOException e) {
            Log.e("AGVN", folder + " could not be unpacked", e);
            a.runOnUiThread(() -> Toast.makeText(a, a.getString(R.string.agvn_part_write, part.name(a)),
                    Toast.LENGTH_LONG).show());
            return false;
        }
    }

    /** The answer for file {@code name} (URL-encoded, "/ruffle.js") of the engine unpacked in {@code dir}. */
    static WebResourceResponse serve(File dir, String name) {
        File file = AgvnHtmlFiles.resolve(dir, name);
        if (file == null) return AgvnHtmlFiles.blocked();
        String mime = AgvnHtmlFiles.mimeType(file.getName());
        try {
            return AgvnHtmlResponse.file(mime, AgvnHtmlFiles.isText(mime) ? "UTF-8" : null, new FileInputStream(file));
        } catch (IOException e) {
            return AgvnHtmlFiles.blocked();
        }
    }
}
