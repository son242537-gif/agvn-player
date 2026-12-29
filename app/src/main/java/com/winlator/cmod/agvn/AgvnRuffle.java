/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Ruffle 0.8.0 (MIT or Apache 2.0, https://ruffle.rs), a Flash player in WebAssembly, for {@link AgvnFlashGame}: the web
 * package its project publishes, as it is. A part the app downloads ({@link AgvnParts}) as the first Flash game starts,
 * once the player says yes, and unpacks into files/ruffle.
 */
final class AgvnRuffle {
    /**
     * Not published yet: docs/agvn/thanh-phan-tai-khi-can.md says where the file is and how the two values missing here
     * are written once {@link AgvnParts#TAG} holds it. Size 0 keeps every Flash game as it was.
     */
    static final AgvnParts.Part PART = new AgvnParts.Part("Ruffle 0.8.0", "ruffle-0.8.0-web-selfhosted.zip", 0, "", false);
    /** Bytes of its files, with some room. */
    private static final long UNPACKED_BYTES = 48L << 20;

    private AgvnRuffle() {}

    static File dir(Context ctx) {
        return new File(ctx.getFilesDir(), "ruffle");
    }

    static boolean unpacked(Context ctx) {
        return PART.published() && AgvnRenpyFiles.marked(dir(ctx), AgvnRenpyFiles.STAMP, PART.sha256);
    }

    /**
     * For a Flash game that starts without Ruffle on the phone: asks for it, unpacks it, and starts {@code a} anew.
     * When it does not come {@code a} ends: back to the library, where "Cách chạy" has Windows for a game with an exe.
     */
    static void bring(Activity a) {
        new Thread(() -> {
            boolean there = PART.published() && AgvnPartDialog.await(a, PART, UNPACKED_BYTES) && unpack(a);
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (there) a.recreate();
                else a.finish();
            });
        }, "agvn-ruffle").start();
    }

    private static synchronized boolean unpack(Activity a) {
        if (unpacked(a)) return true;
        try (InputStream zip = new FileInputStream(AgvnParts.file(a, PART))) {
            AgvnRenpyFiles.unpack(zip, dir(a), PART.sha256);
            AgvnParts.unpacked(a, PART);
            return true;
        } catch (IOException e) {
            Log.e("AGVN", "Ruffle could not be unpacked", e);
            a.runOnUiThread(() -> Toast.makeText(a, a.getString(R.string.agvn_part_write, PART.name(a)),
                    Toast.LENGTH_LONG).show());
            return false;
        }
    }
}
