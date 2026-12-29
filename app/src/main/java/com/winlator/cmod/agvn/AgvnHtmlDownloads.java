/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import com.winlator.cmod.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Base64;

/**
 * window.{@value #NAME} of a web game's page: a file the game hands to the player (a save it exports), which a browser on
 * a PC would download, goes into the game's save folder, in {@value #FOLDER} so that the game never takes it for a save
 * of its own. assets/agvn/html-files.js calls it, on WebView's thread. Never over a file that is there, and never
 * anywhere else, whatever name the page gives it.
 */
final class AgvnHtmlDownloads {
    static final String NAME = "AgvnPageFiles", SCRIPT = "agvn/html-files.js", FOLDER = "save/export";
    private static final int LONGEST = 80;

    private final AgvnHtmlActivity activity;
    private final File dir;

    /** {@code dir}: {@link AgvnHtmlStorePlace#exports}. */
    AgvnHtmlDownloads(AgvnHtmlActivity activity, File dir) {
        this.activity = activity;
        this.dir = dir;
    }

    @JavascriptInterface
    public void save(String name, String base64) {
        try {
            File file = write(dir, name, Base64.getMimeDecoder().decode(base64));
            String place = file.getParent().replace("/storage/emulated/0/", "");
            tell(activity.getString(R.string.agvn_nc_file_saved, file.getName(), place));
        } catch (IOException | RuntimeException e) {
            failed(name, e.toString());
        }
    }

    @JavascriptInterface
    public void failed(String name, String why) {
        Log.w("AGVN", "file of a web game not saved: " + name + ": " + why);
        tell(activity.getString(R.string.agvn_nc_file_not_saved, name(name)));
    }

    private void tell(String text) {
        activity.runOnUiThread(() -> Toast.makeText(activity, text, Toast.LENGTH_LONG).show());
    }

    /** {@code bytes} as a new file of {@code dir}, "save.txt" or, when that is there, "save (2).txt". */
    static File write(File dir, String asked, byte[] bytes) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
        String name = name(asked);
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name, end = dot > 0 ? name.substring(dot) : "";
        File file = new File(dir, name);
        for (int i = 2; !file.createNewFile(); i++) file = new File(dir, base + " (" + i + ")" + end);
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
        } catch (IOException e) {
            file.delete(); // no half a save
            throw e;
        }
        return file;
    }

    /** {@code asked} as a file name: no folder, nothing a phone's card or Windows refuses, not too long, its ending kept. */
    static String name(String asked) {
        String name = (asked != null ? asked : "").replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]+", "_").replaceAll("^[ .]+|[ .]+$", "");
        int dot = name.lastIndexOf('.'), over = name.length() - LONGEST;
        if (over > 0) name = dot > over && name.length() - dot <= 12 ? name.substring(0, dot - over) + name.substring(dot) : name.substring(0, LONGEST);
        return name.isEmpty() ? "save" : name;
    }
}
