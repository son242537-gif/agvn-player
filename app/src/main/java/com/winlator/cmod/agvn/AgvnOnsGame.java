/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Intent;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * An NScripter visual novel on "Chạy nhẹ" with OnscripterYuri 0.7.7beta (GPL 2 or later,
 * https://github.com/YuriSizuku/OnscripterYuri), built by scripts/agvn/onscripter. Only the player's choice in "Cách
 * chạy", never the app's: a translation that lives in a changed exe is not in the script the engine reads, it plays no
 * movie, and the project has an open report of a white screen on Android 17. The engine is a part the app downloads;
 * while {@link #PART} is not published nothing here is offered. Pure Java (JVM-testable) but {@link #start}.
 */
final class AgvnOnsGame {
    /** Not published yet: docs/agvn/thanh-phan-tai-khi-can.md says how the two values missing here come to be. */
    static final AgvnParts.Part PART = new AgvnParts.Part("OnscripterYuri 0.7.7", "onsyuri-0.7.7beta-arm64.zip", 0, "", false);
    static final AgvnEnginePart ENGINE = new AgvnEnginePart(PART, "onscripter", 24L << 20);
    static final String LIBRARY = "libonsyuri.so";
    /** The engine's saves, in the game's folder: apart from the ones of Windows, which have the same names. */
    static final String SAVES = "agvn-chay-nhe";
    /** The names of a game's script, in the order the engine looks for them (ScriptHandler::readScript). */
    private static final String[] SCRIPTS = {"0.txt", "00.txt", "nscr_sec.dat", "nscript.___", "nscript.dat", "onscript.nt2", "onscript.nt3"};
    private static final int[] SEC_KEY = {0x79, 0x57, 0x0D, 0x80, 0x04};
    /** Bytes of the script that tell its letters. */
    private static final int SAMPLE = 256 << 10;

    private AgvnOnsGame() {}

    /** True for a game to offer the engine to. */
    static boolean offered(GameExeResolver.Engine engine, File gameDir) {
        return PART.published() && engine == GameExeResolver.Engine.NSCRIPTER && canRun(gameDir);
    }

    /** True when the engine finds a script in the game's folder. */
    static boolean canRun(File gameDir) {
        return script(gameDir) != null;
    }

    private static File script(File gameDir) {
        for (String name : SCRIPTS) {
            File f = AgvnRgssGame.child(gameDir, name);
            if (f != null && f.isFile() && (!name.equals("nscript.___") || exe(gameDir) != null)) return f;
        }
        return null;
    }

    /** The game's exe, which has the key of a script named nscript.___; null when it has none. */
    private static File exe(File gameDir) {
        for (File f : AgvnRgssGame.list(gameDir)) if (f.isFile() && GameExeResolver.isExe(f.getName())) return f;
        return null;
    }

    /** The engine's command line; {@code font}: for a game without a default.ttf of its own. */
    static List<String> args(File gameDir, File font) {
        List<String> args = new ArrayList<>(Arrays.asList("--root", gameDir.getPath(), "--save-dir", new File(gameDir, SAVES).getPath()));
        File own = AgvnRgssGame.child(gameDir, "default.ttf"), script = script(gameDir), more = AgvnRgssGame.child(gameDir, "ons_args");
        args.addAll(Arrays.asList("--font", (own != null ? own : font).getPath()));
        if (script != null && script.getName().equalsIgnoreCase("nscript.___")) args.addAll(Arrays.asList("--key-exe", exe(gameDir).getPath()));
        // the first one the engine hears counts, and it reads the game's own file of arguments last
        if (more == null || !new String(sample(more), StandardCharsets.ISO_8859_1).contains("--enc:")) args.add("--enc:" + encoding(script));
        return args;
    }

    /** How the letters of {@code script} are written: "sjis" (also when nothing tells), "gbk" or "utf8". */
    static String encoding(File script) {
        byte[] text = script != null ? sample(script) : new byte[0];
        String name = script != null ? script.getName().toLowerCase(java.util.Locale.ROOT) : "";
        for (int i = 0; i < text.length; i++) {
            if (name.equals("nscript.dat")) text[i] ^= (byte) 0x84;
            else if (name.equals("nscr_sec.dat")) text[i] ^= (byte) SEC_KEY[i % SEC_KEY.length];
            else if (name.equals("onscript.nt2")) text[i] = (byte) ((text[i] ^ 0x85) - 1);
        }
        if (name.equals("nscript.___") || name.equals("onscript.nt3")) return "sjis"; // the engine alone can read it
        int letters = 0;
        for (byte b : text) if (b < 0) letters++;
        if (letters == 0) return "sjis";
        if (wrong(read(text, "UTF-8")) == 0) return "utf8";
        String japanese = read(text, "windows-31j");
        int kana = 0, narrow = 0; // a Chinese text read as Japanese is full of half-width kana
        for (char c : japanese.toCharArray()) {
            if (c >= 0x3041 && c <= 0x30FE) kana++;
            else if (c >= 0xFF61 && c <= 0xFF9F) narrow++;
        }
        return kana > narrow + 10 * wrong(japanese) ? "sjis" : "gbk";
    }

    private static int wrong(String text) {
        int n = 0;
        for (char c : text.toCharArray()) if (c == '\uFFFD') n++;
        return n;
    }

    /** {@code text} in {@code charset}, one U+FFFD for each thing that is none of its letters; a letter cut off at the end is left out. */
    private static String read(byte[] text, String charset) {
        CharsetDecoder decoder = Charset.forName(charset).newDecoder().onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE).replaceWith("\uFFFD");
        CharBuffer out = CharBuffer.allocate(text.length + 1);
        decoder.decode(ByteBuffer.wrap(text), out, false);
        out.flip();
        return out.toString();
    }

    private static byte[] sample(File f) {
        byte[] out = new byte[(int) Math.min(SAMPLE, f.length())];
        int n = 0;
        try (InputStream in = Files.newInputStream(f.toPath())) {
            for (int got; n < out.length && (got = in.read(out, n, out.length - n)) > 0; ) n += got;
        } catch (IOException e) {
            n = 0; // the engine then says what is wrong
        }
        return Arrays.copyOf(out, n);
    }

    /** Called by AgvnHtmlGame.redirect; false, so that the game runs in Wine, when its script is gone. */
    static boolean start(Activity activity, Intent from, Map<String, String> extras) {
        String dir = extras.get(AgvnGameImporter.EXTRA_GAME_DIR);
        if (!PART.published() || dir == null || dir.isEmpty() || !canRun(new File(dir))) return false;
        Intent intent = new Intent(activity, AgvnOnsGate.class);
        if (from.getExtras() != null) intent.putExtras(from.getExtras());
        activity.startActivity(intent.putExtra(AgvnOnsActivity.EXTRA_GAME_DIR, dir));
        return true;
    }
}
