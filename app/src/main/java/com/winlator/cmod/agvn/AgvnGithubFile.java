/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What GitHub says of a file it serves: its size and its hash. The drivers and the packages of DXVK, VKD3D, FEX and
 * Box64 a player downloads lie in other people's repositories and were installed unchecked; now each is compared with
 * this first, and one that was cut short or changed on its way is thrown away.
 * <p>
 * A file attached to a release has a SHA-256 since June 2025 (its "digest"; an older one has only a size). A file of
 * the repository itself, as 60 of the 63 packages in contents.json are (29/12/2026), has the name git gives its
 * content: SHA-1 over "blob size\0" and the bytes. A file GitHub says nothing of is taken as before.
 * <p>
 * This tells that the phone has the file its owner put on GitHub, not that the file is good: what he puts there next
 * has a matching hash too.
 */
public final class AgvnGithubFile {
    /** Nothing is known of the file: any file matches. */
    static final AgvnGithubFile UNKNOWN = new AgvnGithubFile(-1, null);
    private static final String API = "https://api.github.com/repos/", SHA256 = "sha256:", GIT = "git:";
    private static final Pattern RELEASE =
            Pattern.compile("https://github\\.com/([^/]+/[^/]+)/releases/download/(.+)/([^/]+)");
    /** A file of the repository, on either host: repository, branch, folder, name. */
    private static final Pattern RAW = Pattern.compile("https://(?:github\\.com/([^/]+/[^/]+)/raw"
            + "|raw\\.githubusercontent\\.com/([^/]+/[^/]+))/(?:refs/heads/)?([^/]+)(?:/(.+))?/([^/]+)");
    /** A package kept in Git LFS is a text of some 130 bytes to git, and the hash is that text's. */
    private static final int LFS_TEXT = 1024;

    final long size;
    final String hash;

    private AgvnGithubFile(long size, String hash) {
        this.size = size;
        this.hash = hash;
    }

    /** A file attached to a release, as the list of releases has it; {@code digest}: "sha256:…", or none. */
    public static AgvnGithubFile ofRelease(long size, String digest) {
        return new AgvnGithubFile(size, digest != null && digest.startsWith(SHA256) ? digest : null);
    }

    /**
     * Asks GitHub about the file at {@code url}: one small request, not on the main thread. Never null; nothing is known
     * of a file on another host, or when GitHub does not answer (it takes 60 questions an hour from one network).
     * A file of the app's own parts is compared with its pin, and nobody is asked.
     */
    public static AgvnGithubFile ask(String url) {
        for (AgvnParts.Part part : AgvnParts.ALL) {
            if (part.url().equals(url)) return ofRelease(part.size, SHA256 + part.sha256);
        }
        String api = api(url);
        if (api == null) return UNKNOWN;
        try {
            byte[] answer = AgvnUpdater.getBytes(null, api, 4 << 20, true);
            return answer == null ? UNKNOWN : read(url, new String(answer, StandardCharsets.UTF_8));
        } catch (IOException e) {
            Log.w("AGVN", "GitHub says nothing of " + url, e);
            return UNKNOWN;
        }
    }

    /** Where GitHub describes the file at {@code url}; null: not a file on GitHub. */
    static String api(String url) {
        Matcher m = RELEASE.matcher(url);
        if (m.matches()) return API + m.group(1) + "/releases/tags/" + m.group(2);
        m = RAW.matcher(url);
        if (!m.matches()) return null;
        // the whole folder: asked for the file alone, GitHub sends its bytes along
        return API + (m.group(1) != null ? m.group(1) : m.group(2)) + "/contents"
                + (m.group(4) != null ? "/" + m.group(4) : "") + "?ref=" + m.group(3);
    }

    /** What {@code json}, the answer of {@link #api}, says of the file at {@code url}. */
    static AgvnGithubFile read(String url, String json) {
        try {
            String name = URLDecoder.decode(url.substring(url.lastIndexOf('/') + 1).replace("+", "%2B"), "UTF-8");
            JsonElement answer = JsonParser.parseString(json);
            boolean folder = answer.isJsonArray();
            for (JsonElement e : folder ? answer.getAsJsonArray() : answer.getAsJsonObject().getAsJsonArray("assets")) {
                JsonObject file = e.getAsJsonObject();
                if (!name.equals(file.get("name").getAsString())) continue;
                long size = file.get("size").getAsLong();
                if (folder) return size < LFS_TEXT ? UNKNOWN : new AgvnGithubFile(size, GIT + file.get("sha").getAsString());
                JsonElement digest = file.get("digest");
                return ofRelease(size, digest == null || digest.isJsonNull() ? null : digest.getAsString());
            }
        } catch (RuntimeException | IOException e) {
            Log.w("AGVN", "GitHub's answer about " + url + " was not understood", e);
        }
        return UNKNOWN;
    }

    /** {@code file} is what GitHub has, as far as GitHub says. Reads all of it: not on the main thread. */
    public boolean matches(File file) {
        boolean same;
        try {
            same = (size < 0 || file.length() == size) && (hash == null || hash.equals(hash(file, hash.startsWith(GIT))));
        } catch (IOException e) {
            same = false;
        }
        if (!same) Log.w("AGVN", "the download is not what GitHub has: " + file.length() + " bytes, not " + size + ", " + hash);
        return same;
    }

    private static String hash(File file, boolean git) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance(git ? "SHA-1" : "SHA-256");
            if (git) digest.update(("blob " + file.length() + '\0').getBytes(StandardCharsets.US_ASCII));
            byte[] buf = new byte[256 * 1024];
            for (int n; (n = in.read(buf)) != -1; ) digest.update(buf, 0, n);
            StringBuilder hex = new StringBuilder(git ? GIT : SHA256);
            for (byte b : digest.digest()) hex.append(String.format(Locale.ROOT, "%02x", b));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }
}
