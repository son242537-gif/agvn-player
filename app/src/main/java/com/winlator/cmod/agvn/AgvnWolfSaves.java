/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.webkit.JavascriptInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * window.{@value #NAME} of assets/agvn/wolf.html: what a WOLF RPG game on "Chạy nhẹ" has saved, as files. wolf-web
 * gives its saves in a form of its own, and its documents do not say that they and the ones of Windows can be exchanged:
 * they have a folder of their own inside the game's Save. So "Xuất save", "Nhập save" and the app's copies have them with
 * the others, and no save of Windows is ever written over. Their contents go over as Base64, as the engine gives them.
 * WebView calls it on its own thread.
 */
final class AgvnWolfSaves {
    static final String NAME = "AgvnWolfSaves", FOLDER = "Save/agvn-chay-nhe";
    /** "save/savedata01.sav": what the engine calls a file, in lower case; no way out of the folder. */
    private static final Pattern PATH = Pattern.compile(
            "(?!.*(?:^|/)\\.{1,2}(?:/|$))[^/\\\\:*?\"<>|\\p{Cntrl}]+(?:/[^/\\\\:*?\"<>|\\p{Cntrl}]+)*");

    private final File dir;

    AgvnWolfSaves(File root) {
        dir = folder(root);
    }

    static File folder(File root) {
        return new File(root, FOLDER);
    }

    static boolean valid(String path) {
        return path != null && path.length() <= 200 && !path.endsWith(AgvnSaveCopy.PART) && PATH.matcher(path).matches();
    }

    /** All of them: [{"path":"save/savedata01.sav","data":"AAEC"}, ...]. */
    @JavascriptInterface
    public String all() {
        StringBuilder out = new StringBuilder("[");
        add(dir, "", out);
        return out.append(']').toString();
    }

    private static void add(File folder, String before, StringBuilder out) {
        File[] files = folder.listFiles();
        if (files != null) for (File f : files) {
            String path = before + f.getName();
            if (f.isDirectory()) add(f, path + "/", out);
            else if (valid(path)) {
                try {
                    String data = Base64.getEncoder().encodeToString(Files.readAllBytes(f.toPath()));
                    out.append(out.length() > 1 ? "," : "").append("{\"path\":\"").append(path);
                    out.append("\",\"data\":\"").append(data).append("\"}");
                } catch (IOException e) {
                    Log.w("AGVN", "save " + f + " not read", e);
                }
            }
        }
    }

    /** Writes one; the one it replaces stays whole until the new one is on disk. False when it could not. */
    @JavascriptInterface
    public boolean write(String path, String data) {
        if (!valid(path) || data == null) return false;
        File f = new File(dir, path), part = new File(dir, path + AgvnSaveCopy.PART), folder = f.getParentFile();
        try {
            byte[] bytes = Base64.getDecoder().decode(data);
            if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("cannot create " + folder);
            try (FileOutputStream out = new FileOutputStream(part)) {
                out.write(bytes);
                out.getFD().sync();
            }
            AgvnSaveCopy.replace(part, f);
            return true;
        } catch (IOException | IllegalArgumentException e) {
            Log.w("AGVN", "save " + f + " not written", e);
            part.delete();
            return false;
        }
    }

    @JavascriptInterface
    public void remove(String path) {
        File f = valid(path) ? new File(dir, path) : null;
        if (f != null && f.isFile() && !f.delete()) Log.w("AGVN", "save " + f + " not deleted");
    }
}
