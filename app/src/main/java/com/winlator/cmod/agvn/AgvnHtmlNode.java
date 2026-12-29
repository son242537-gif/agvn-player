/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.core.FileUtils;

/**
 * Node's Buffer and require('crypto') for a page game written for NW.js (assets/agvn/html-node-*.js), put before
 * html-compat.js, whose require hands crypto out. A plugin of an RPG Maker MZ game decrypted its settings with
 * Buffer and crypto.createDecipheriv as it loaded, and stopped the game with "Buffer is not defined" (POCO, 26/10/2026).
 * html-node-modules.js: events, stream, util and the other modules a bundled logger asked for as it loaded (RPG Maker
 * MV, 0.1.77, 06/11/2026). html-audio-compat.js: the Web Audio names browsers dropped, for old Construct 2 and
 * NW.js games (15/12/2026). html-rmmv-gfx.js (adapted from GameNative, GPL 3): RPG Maker MV/MZ map shaders built
 * highp against tile seams on Mali, a strength-0 blur in one pass, the error banner taking no taps. html-node-zlib.js: require('zlib'), for a game that unpacks its data as it starts
 * ("require(...).inflateSync is not a function", 12/2026). html-steam.js: greenworks and steamworks.js, as JoiPlay ships its own greenworks.js, for a
 * game that asks Steam for its achievements or player name. Also html-shader-precision.js: WebGL 2 shaders get the sampler precisions Android's WebView requires (mv3d's
 * babylon.js drew every map black, 27/10/2026). And html-recover.js: an interrupted play() no longer stops an MZ game,
 * and a WebGL context the browser took away for good loads the page again (01/12/2026). html-stop.js: an error that
 * stopped a page game with no error screen of its own is told as RPG Maker's is. html-pictures.js: a plugin of an RPG
 * Maker game that tries names of pictures hears which are missing. html-rpg-files.js: the engine hears of a map or a
 * data file the game lacks, as on a PC, and MZ goes on without a missing effect. html-node-files.js: require() of a
 * script or list the game ships itself. html-disk.js: the files it writes ({@link AgvnHtmlDisk}). html-pointer.js: a touch moves the mouse too, for a plugin that reads its place.
 * html-music.js: how long the music of an MZ game lets the player wait, and an earlier start ({@link AgvnHtmlMusic}).
 * html-fast.js: "Tua nhanh". html-reading.js: "Lưu", "Tải" and "Tự chạy". And html-resume.js: where the player was, for
 * the next start ({@link AgvnHtmlResume}).
 */
final class AgvnHtmlNode {
    /** In the order they need each other. */
    static final String[] SCRIPTS = {"agvn/html-audio-compat.js", "agvn/html-node-buffer.js",
            "agvn/html-node-hash.js", "agvn/html-node-aes.js", "agvn/html-node-scrypt.js",
            "agvn/html-node-crypto.js", "agvn/html-node-modules.js", "agvn/html-node-zlib.js", "agvn/html-steam.js",
            "agvn/html-node-files.js", "agvn/html-disk.js", "agvn/html-pointer.js",
            "agvn/html-shader-precision.js", "agvn/html-rmmv-gfx.js", "agvn/html-recover.js", "agvn/html-stop.js",
            "agvn/html-music.js", "agvn/html-pictures.js", "agvn/html-rpg-files.js", "agvn/html-fast.js", "agvn/html-reading.js",
            "agvn/html-resume.js"};

    private AgvnHtmlNode() {}

    /** {@code compatJs} with the scripts that could be read before it; null when {@code compatJs} is. */
    static String before(Context ctx, String compatJs) {
        if (compatJs == null) return null;
        StringBuilder all = new StringBuilder();
        for (String asset : SCRIPTS) {
            String js = FileUtils.readString(ctx, asset);
            if (js != null) all.append(js).append('\n');
        }
        return all.append(compatJs).toString();
    }
}
