/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.IOException;

/**
 * wolf-web 0.9.5 (MPL 2.0, https://github.com/retrom-project/wolf-web), WOLF RPG Editor's games in WebAssembly, for
 * {@link AgvnWolfGame} ({@link AgvnEnginePart}). The zip is the project's own archive packed anew, with its source and
 * licences in it, by scripts/agvn/wolf/make-wolf-part.py; but without its MIDI sound font: the app has one.
 */
final class AgvnWolfWeb {
    /**
     * Not published yet, and it needs one more thing of the app: docs/agvn/thanh-phan-tai-khi-can.md says both, and how
     * the two values missing here are written. Size 0 keeps every WOLF RPG game on Windows, as it was.
     */
    static final AgvnParts.Part PART = new AgvnParts.Part("wolf-web 0.9.5", "wolf-web-0.9.5.zip", 0, "", false);
    static final AgvnEnginePart WEB = new AgvnEnginePart(PART, "wolf-web", 96L << 20);

    private AgvnWolfWeb() {}

    /** What MIDI music is played with, the app's or the player's own ({@link AgvnMidiSound}); off the main thread. */
    static File soundFont(Context ctx) {
        File own = new File(WEB.dir(ctx), "soundfont.sf2");
        try {
            AgvnRgssFiles.copyAsset(ctx, AgvnRgssFiles.SOUND_FONT, own, true);
        } catch (IOException e) {
            Log.w("AGVN", "MIDI sound font not written", e); // its request is answered as a missing file
        }
        return AgvnMidiSound.font(ctx, own);
    }
}
