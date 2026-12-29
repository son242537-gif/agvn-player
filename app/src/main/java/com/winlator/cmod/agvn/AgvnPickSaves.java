/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;

import androidx.activity.result.contract.ActivityResultContract;
import androidx.activity.result.contract.ActivityResultContracts;

import java.io.File;
import java.util.List;

/**
 * The file picker of "Nhập save", open in the folder where the app keeps the zips of the game. It opened at "Gần đây",
 * which shows none of them, and the player had to find AGVN-Player/Saves/&lt;game&gt; alone. A phone whose picker does not
 * know the address opens it where it always did.
 */
public final class AgvnPickSaves extends ActivityResultContract<File, List<Uri>> {
    private final ActivityResultContracts.OpenMultipleDocuments picker = new ActivityResultContracts.OpenMultipleDocuments();

    @Override
    public Intent createIntent(Context context, File folder) {
        Intent intent = picker.createIntent(context, new String[]{"*/*"});
        String id = documentId(folder, Environment.getExternalStorageDirectory());
        if (id != null) intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI,
                DocumentsContract.buildDocumentUri(AgvnUriPath.EXTERNAL_STORAGE, id));
        return intent;
    }

    @Override
    public List<Uri> parseResult(int resultCode, Intent intent) {
        return picker.parseResult(resultCode, intent);
    }

    /** How the phone's file picker names {@code folder} of {@code storage}, or null for one it cannot open. */
    static String documentId(File folder, File storage) {
        String root = storage.getPath() + File.separator;
        if (folder == null || !folder.getPath().startsWith(root)) return null;
        return "primary:" + folder.getPath().substring(root.length()).replace(File.separatorChar, '/');
    }

    /** {@code folder}, or the nearest one above it that is there: a game without any backup has none of its own yet. */
    static File nearest(File folder) {
        while (folder != null && !folder.isDirectory()) folder = folder.getParentFile();
        return folder;
    }
}
