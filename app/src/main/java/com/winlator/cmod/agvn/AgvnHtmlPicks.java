/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.webkit.ValueCallback;
import android.webkit.WebView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.io.File;
import java.util.function.Consumer;

/**
 * The phone's file picker for a page's {@code <input type="file">}, by which a game takes a save back in: WebView asks the
 * app for it, and without an answer a tap did nothing. The page gets the files the player picks, to read, and no others.
 */
class AgvnHtmlPicks extends AgvnHtmlConsole {
    private static final String STORAGE = "/storage/emulated/0/";

    private final File folder;
    private final ActivityResultLauncher<Intent> picker;
    /** Waits for the files: until it has an answer, every later tap does nothing. */
    private ValueCallback<Uri[]> page;

    /** As the activity is made. {@code folder}: where the game's own exports are ({@link AgvnHtmlDownloads}). */
    AgvnHtmlPicks(AgvnHtmlActivity activity, File folder, boolean logs, Consumer<String> problems) {
        super(logs, problems);
        this.folder = folder;
        picker = activity.registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                r -> answer(r.getResultCode() == Activity.RESULT_OK ? picked(r.getData()) : null));
    }

    @Override
    public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> files, FileChooserParams asked) {
        answer(null);
        page = files;
        String[] types = types(asked.getAcceptTypes());
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(types.length == 1 ? types[0] : "*/*")
                .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, asked.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
        if (types.length > 1) intent.putExtra(Intent.EXTRA_MIME_TYPES, types);
        if (folder.getPath().startsWith(STORAGE)) intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, // only a wish
                DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:" + folder.getPath().substring(STORAGE.length())));
        try {
            picker.launch(intent);
        } catch (ActivityNotFoundException e) { // a phone without the system's picker
            answer(null);
        }
        return true;
    }

    /** Back was pressed: true when it closed something of the page's ({@link AgvnHtmlVideo}). */
    boolean close() {
        return false;
    }

    private void answer(Uri[] files) {
        ValueCallback<Uri[]> waiting = page;
        page = null;
        if (waiting != null) waiting.onReceiveValue(files);
    }

    private static Uri[] picked(Intent data) {
        ClipData many = data != null ? data.getClipData() : null;
        if (many == null) return data != null && data.getData() != null ? new Uri[]{data.getData()} : null;
        Uri[] files = new Uri[many.getItemCount()];
        for (int i = 0; i < files.length; i++) files[i] = many.getItemAt(i).getUri();
        return files;
    }

    /**
     * The types the picker shows for a page's accept="{@code accept}"; none for any file. An ending (".rpgsave") says
     * nothing to Android, which would grey out the very file, so one of those shows every file.
     */
    static String[] types(String[] accept) {
        if (accept == null) return new String[0];
        java.util.List<String> types = new java.util.ArrayList<>();
        for (String part : String.join(",", accept).split(",")) {
            String type = part.trim();
            if (type.isEmpty()) continue;
            if (!type.contains("/")) return new String[0];
            types.add(type);
        }
        // a save a game wrote as text or JSON has another type on every phone; pictures, sounds and films are told right
        for (String type : types) if (!type.matches("(?:image|audio|video)/.+")) return new String[0];
        return types.toArray(new String[0]);
    }
}
