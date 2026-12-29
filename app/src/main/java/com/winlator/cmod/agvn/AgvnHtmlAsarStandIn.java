/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;
import android.webkit.WebResourceResponse;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * {@link AgvnHtmlStandIn} and {@link AgvnHtmlWrongKey} for an RPG Maker MV/MZ game packed in an Electron app.asar: a
 * picture that is missing or cut is shown empty, a file there only plain or only encrypted goes out as the other, and one
 * encrypted with another key goes out as the game's key opens it. Such a game stopped at "Failed to load" where the same
 * one in a folder went on. Only RPG Maker's: another engine's page hears that a picture is missing, as before.
 */
final class AgvnHtmlAsarStandIn implements AgvnHtmlWrongKey.Files {
    private final AgvnHtmlAsar game;
    private final String id;
    /** The game's key; null without one. {@code rpgMaker}: the page is that engine's. Both once {@link #looked}. */
    private byte[] key;
    private boolean rpgMaker, looked;

    /** {@code id}: the archive and the page's folder in it. */
    AgvnHtmlAsarStandIn(AgvnHtmlAsar game, String id) {
        this.game = game;
        this.id = id;
    }

    /** True for a game of RPG Maker's. Read at the first request, on the page's thread, not as the game opens. */
    private synchronized boolean ours() {
        if (looked) return rpgMaker;
        looked = true;
        rpgMaker = game.size("/js/rpg_core.js") >= 0 || game.size("/js/rmmz_core.js") >= 0;
        byte[] system = rpgMaker ? bytes("/data/System.json") : null;
        key = system != null ? AgvnHtmlStandIn.keyIn(new String(system, java.nio.charset.StandardCharsets.UTF_8)) : null;
        return rpgMaker;
    }

    /** What the page gets instead of the file itself; null to serve that, or 404 without one. */
    WebResourceResponse serve(String urlPath, Consumer<String> standIn, Consumer<String> missing, boolean tried) {
        if (urlPath == null || !ours()) return null;
        boolean picture = AgvnHtmlStandIn.encryptedPicture(urlPath), sound = AgvnHtmlStandIn.encryptedSound(urlPath);
        long size = game.size(urlPath);
        if ((picture || sound) && key != null && size >= AgvnHtmlStandIn.SHORTEST) {
            try {
                return whole(urlPath, AgvnHtmlWrongKey.open(game.open(urlPath), size, key, urlPath, id, this, standIn));
            } catch (IOException e) {
                return AgvnHtmlFiles.blocked();
            }
        }
        byte[] other = other(urlPath, size);
        if (other != null) return whole(urlPath, new ByteArrayInputStream(other));
        String why = size >= 0 ? "short: " + size + " bytes" : "không có trong app.asar", item = AgvnHtmlFiles.decode(urlPath) + " (" + why + ")";
        boolean cut = size >= 0 && size < AgvnHtmlStandIn.SHORTEST, plain = size < 0 && urlPath.toLowerCase(Locale.ROOT).endsWith(".png");
        if (picture && key != null && (size < 0 || cut) || plain) {
            Log.w("AGVN", "Electron game picture " + (tried ? "tried by a plugin: " : "shown empty: ") + item);
            byte[] empty = AgvnHtmlFiles.TRANSPARENT_PNG;
            return AgvnHtmlFiles.shownEmpty(plain ? "image/png" : "application/octet-stream",
                    plain ? empty : AgvnHtmlStandIn.encrypt(empty, key), item, standIn, tried);
        }
        if (!sound || !cut) return null;
        if (missing != null) missing.accept(item); // too short to decrypt: a missing sound, which the game skips
        return AgvnHtmlFs.missing();
    }

    /** True when {@link #serve} has something for a name the game has no whole file of, but an empty picture. */
    boolean has(String urlPath) {
        return urlPath != null && ours() && other(urlPath, game.size(urlPath)) != null;
    }

    /** The plain file of an encrypted name, encrypted, or the encrypted file of a plain one, made plain; or null. */
    private byte[] other(String urlPath, long size) {
        if (key == null || size >= AgvnHtmlStandIn.SHORTEST) return null;
        for (String plain : AgvnHtmlStandIn.swapped(urlPath, 0)) {
            byte[] bytes = bytes(plain);
            if (bytes != null && bytes.length > 0) return AgvnHtmlStandIn.encrypt(bytes, key);
        }
        for (String packed : size < 0 ? AgvnHtmlStandIn.swapped(urlPath, 1) : new ArrayList<String>()) {
            byte[] bytes = bytes(packed);
            if (bytes != null && bytes.length >= AgvnHtmlStandIn.SHORTEST) return AgvnHtmlStandIn.decrypt(bytes, key);
        }
        return null;
    }

    private static WebResourceResponse whole(String urlPath, InputStream in) {
        return AgvnHtmlResponse.file(AgvnHtmlFiles.mimeType(urlPath), null, in);
    }

    private byte[] bytes(String urlPath) {
        long size = game.size(urlPath);
        if (size < 0 || size > AgvnHtmlAsar.MAX_PAGE) return null;
        try (InputStream in = game.open(urlPath)) {
            byte[] all = new byte[(int) size];
            new java.io.DataInputStream(in).readFully(all);
            return all;
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public List<String> names(String dir) {
        return game.names(dir);
    }

    @Override
    public InputStream open(String path) throws IOException {
        return game.open("/" + path);
    }
}
