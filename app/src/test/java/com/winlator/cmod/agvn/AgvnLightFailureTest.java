/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.agvn.AgvnLightFailure.Reason;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** The lines are the engines' own: Ren'Py 8.5.3 on broken sample games, Godot 4.7.2 from its library. */
public class AgvnLightFailureTest {
    @Test
    public void renpySaysWhyItStopped() {
        is(Reason.PART, "ModuleNotFoundError: No module named 'saga'"); // report of 26/11/2026
        is(Reason.PART, "ImportError: DLL load failed while importing _imaging: The specified module could not be found.");
        is(Reason.PART, "AttributeError: module 'ctypes' has no attribute 'windll'");
        is(Reason.PART, "Exception: Game cần Live2D, mà bản Chạy nhẹ của AGVN Player không có thư viện Live2D Cubism Core.");
        is(Reason.FILES, "zlib.error: Error -5 while decompressing data: incomplete or truncated stream");
        is(Reason.FILES, "Exception: Could not load file /storage/emulated/0/Games/X/game/script.rpyc.");
        is(Reason.FILES, "Exception: Could not load from archive options.rpyc.");
        is(Reason.STORAGE, "OSError: [Errno 28] No space left on device: '/storage/emulated/0/Games/X/game/cache/bytecode'");
        is(Reason.MEMORY, "MemoryError");
        is(Reason.GRAPHICS, "Exception: Could not set video mode.");
        is(Reason.SCRIPT, "NameError: name 'khong_co_ten' is not defined");
        is(Reason.SCRIPT, "OSError: Couldn't find file 'gui/window_icon.png'."); // the phone minds upper and lower case
    }

    @Test
    public void godotSaysWhyItStopped() {
        is(Reason.FILES, "Cannot open resource pack '/storage/emulated/0/Games/X/X.pck'.");
        is(Reason.NEWER, "Pack created with a newer version of the engine: 4.8.0.");
        is(Reason.PART, "Can't open encrypted pack directory.");
        is(Reason.PART, "No GDExtension library found for current OS and architecture (android.arm64) in configuration file: res://x");
        is(Reason.PART, "Parse Error: Identifier \"Steam\" not declared in the current scope.");
        is(Reason.GRAPHICS, "Failed to create vulkan window.");
        is(Reason.GRAPHICS, "Unable to create DisplayServer, all display drivers failed.");
        is(Reason.SCRIPT, "Failed loading resource: res://main.tscn.");
        is(Reason.SCRIPT, "Could not initialize OpenSL.");
    }

    @Test
    public void theErrorThatSaysWhyIsShownNotTheFirst() {
        assertEquals("Parse Error: Identifier \"Steam\" not declared in the current scope.", AgvnGodotFailure.reason(Arrays.asList(
                "ERROR: Failed loading resource: res://icon.svg.",
                "SCRIPT ERROR: Parse Error: Identifier \"Steam\" not declared in the current scope.")));
        assertEquals("Failed loading resource: res://icon.svg.", AgvnGodotFailure.reason(Arrays.asList(
                "WARNING: something else", "ERROR: Failed loading resource: res://icon.svg.", "ERROR: a later error")));
    }

    @Test
    public void anEngineThatSaysNothing() {
        assertEquals(Reason.UNKNOWN, AgvnLightFailure.reason(null));
        assertEquals(Reason.UNKNOWN, AgvnLightFailure.reason(""));
    }

    /** A damaged file, a full phone or too little RAM stops the Windows version as well: the box does not promise it. */
    @Test
    public void windowsIsNamedWhereItHelps() {
        assertTrue(Reason.PART.windowsHelps && Reason.NEWER.windowsHelps && Reason.SCRIPT.windowsHelps
                && Reason.GRAPHICS.windowsHelps && Reason.UNKNOWN.windowsHelps);
        assertFalse(Reason.FILES.windowsHelps || Reason.STORAGE.windowsHelps || Reason.MEMORY.windowsHelps);
        Set<Integer> texts = new HashSet<>();
        for (Reason r : Reason.values()) assertTrue("each has its own sentence", texts.add(r.text));
    }

    private static void is(Reason reason, String error) {
        assertEquals(error, reason, AgvnLightFailure.reason(error));
    }
}
