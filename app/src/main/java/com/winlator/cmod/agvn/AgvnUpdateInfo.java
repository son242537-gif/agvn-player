/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The "agvn-update.txt" that tools/agvn/dang-ban-cap-nhat.ps1 attaches to a GitHub release: one "key=value" per
 * line, "#" for comments, one "notes=" line per line of release notes. "share" and "bad" may be missing: then every
 * phone is told of the version at once, and no version is known to be bad. The notes are Vietnamese; "notes.en=" and the
 * like, one per line too, are the same in the app's other languages (AgvnLanguage: en, th, in, tl, zh), where somebody
 * wrote them. "patch=", one for each of the last versions, says what a phone at that version needs beside its installed
 * APK ({@link Patch}). An app passes over a line it does not know.
 * Example:
 * <pre>
 * versionCode=5
 * versionName=0.1.3
 * apk=https://github.com/son242537-gif/agvn-player/releases/download/v0.1.3/AGVN-Player-0.1.3.apk
 * size=452345678
 * sha256=64 hex digits
 * share=20
 * bad=0.1.1,0.1.2-thu4
 * patch=4 451234567 3123456 64 hex digits
 * notes=Sửa 9 cài đặt
 * notes.en=9 settings fixed
 * </pre>
 */
public final class AgvnUpdateInfo {
    public static final String REPO = "son242537-gif/agvn-player";
    static final String RELEASES = "https://github.com/" + REPO + "/releases/";
    /** The newest release every phone gets. */
    public static final String LATEST_URL = RELEASES + "latest/download/agvn-update.txt";
    /**
     * The test build ("bản thử", maintainer's decision 01/12/2026): one GitHub pre-release with the fixed tag
     * {@link #BETA_TAG}, made anew for each test build, which "latest" never names. Only a phone whose player turned
     * "Nhận bản thử" on reads it; a larger change runs there for some days before every phone gets it.
     */
    static final String BETA_TAG = "ban-thu";
    public static final String BETA_URL = RELEASES + "download/" + BETA_TAG + "/agvn-update.txt";
    /** Only APKs attached to this repository's releases are downloaded. */
    static final String APK_PREFIX = RELEASES + "download/";
    static final long DAY_MS = 24L * 60 * 60 * 1000;

    /**
     * "patch=&lt;code of the older version> &lt;size of its APK> &lt;size of the patch> &lt;SHA-256 of the patch>": the
     * file {@link AgvnUpdatePatch} makes this version's APK with. It lies beside that APK on the release.
     */
    static final class Patch {
        static final Pattern LINE = Pattern.compile("(\\d{1,9}) (\\d{1,15}) (\\d{1,15}) ([0-9a-f]{64})");

        final int fromCode;
        final long fromSize, size;
        final String sha256, url;

        Patch(Matcher line, String apkUrl) {
            fromCode = Integer.parseInt(line.group(1));
            fromSize = Long.parseLong(line.group(2));
            size = Long.parseLong(line.group(3));
            sha256 = line.group(4);
            url = apkUrl.substring(0, apkUrl.lastIndexOf('/') + 1) + "ban-va-tu-ma-" + fromCode + ".bin";
        }
    }

    public final int versionCode;
    public final String versionName;
    public final String apkUrl;
    public final long size;
    public final String sha256;
    public final String notes;
    /** By language: what {@link #notes} says, in the ones the file has. */
    private final Map<String, String> translated;
    /** Of 100 phones, how many the app tells of this version by itself ({@link AgvnUpdateTurn}). */
    private final int share;
    /** The names of versions known to be bad. */
    private final List<String> bad;
    private final List<Patch> patches = new ArrayList<>();

    private AgvnUpdateInfo(int versionCode, String versionName, String apkUrl, long size, String sha256, String notes,
                           Map<String, String> translated, int share, List<String> bad) {
        this.versionCode = versionCode;
        this.versionName = versionName;
        this.apkUrl = apkUrl;
        this.size = size;
        this.sha256 = sha256;
        this.notes = notes;
        this.translated = translated;
        this.share = share;
        this.bad = bad;
    }

    /** The update described by {@code text}, or null when a field is missing or wrong. */
    public static AgvnUpdateInfo parse(String text) {
        if (text == null) return null;
        int code = 0, share = 100;
        long size = 0;
        String name = null, apk = null, sha = null, bad = "";
        StringBuilder notes = new StringBuilder();
        Map<String, String> translated = new HashMap<>();
        List<Matcher> patches = new ArrayList<>();
        for (String raw : text.split("\r?\n")) {
            String line = raw.trim();
            int eq = line.indexOf('=');
            if (line.isEmpty() || line.startsWith("#") || eq <= 0) continue;
            String key = line.substring(0, eq).trim(), value = line.substring(eq + 1).trim();
            try {
                switch (key) {
                    case "versionCode": code = Integer.parseInt(value); break;
                    case "versionName": name = value; break;
                    case "apk": apk = value; break;
                    case "size": size = Long.parseLong(value); break;
                    case "sha256": sha = value.toLowerCase(Locale.ROOT); break;
                    case "share": if (value.matches("\\d{1,3}")) share = Integer.parseInt(value); break;
                    case "bad": bad = value; break;
                    case "patch":
                        Matcher patch = Patch.LINE.matcher(value);
                        if (patch.matches()) patches.add(patch);
                        break;
                    case "notes": if (notes.length() > 0) notes.append('\n'); notes.append(value); break;
                    default:
                        if (key.startsWith("notes.")) translated.merge(key.substring(6), value, (a, b) -> a + '\n' + b);
                        break;
                }
            } catch (NumberFormatException e) {
                return null;
            }
        }
        boolean ok = code > 0 && name != null && !name.isEmpty() && size > 0
                && apk != null && apk.startsWith(APK_PREFIX) && apk.endsWith(".apk") && !apk.contains("..")
                && sha != null && sha.matches("[0-9a-f]{64}");
        if (!ok) return null;
        AgvnUpdateInfo info = new AgvnUpdateInfo(code, name, apk, size, sha, notes.toString(), translated, share,
                Arrays.asList(bad.split("\\s*,\\s*")));
        for (Matcher patch : patches) info.patches.add(new Patch(patch, apk));
        return info;
    }

    /** The patch made for the version on the phone, whose APK has this size; null: the whole APK is needed. */
    Patch patchFrom(long installedCode, long installedSize) {
        for (Patch p : patches) if (p.fromCode == installedCode && p.fromSize == installedSize && p.size > 0) return p;
        return null;
    }

    /**
     * The update a phone is offered: {@code beta} when it is newer than {@code stable}, else {@code stable}. Either may
     * be null (none published, or the test build could not be read). A release for every phone gets a higher code
     * than the test builds before it, so a phone on a test build moves on to it.
     */
    static AgvnUpdateInfo newest(AgvnUpdateInfo stable, AgvnUpdateInfo beta) {
        if (beta == null) return stable;
        return stable == null || beta.versionCode > stable.versionCode ? beta : stable;
    }

    /** The notes for a player whose app is in {@code language} (AgvnLanguage.textLanguage): else English, else Vietnamese. */
    String notesFor(String language) {
        if (AgvnLanguage.VIETNAMESE.equals(language)) return notes;
        String own = translated.get(language);
        return own != null ? own : translated.getOrDefault("en", notes);
    }

    /** True for a test build: its APK is the one attached to the {@link #BETA_TAG} pre-release. */
    public boolean isBeta() {
        return apkUrl.startsWith(APK_PREFIX + BETA_TAG + "/");
    }

    /** True when the version of this name, the one on the phone, is known to be bad. */
    boolean isBad(String installedName) {
        return bad.contains(installedName);
    }

    /**
     * Whether it is the turn of a phone that drew {@code draw} (0-99). A larger share keeps the phones that are in, and
     * each version starts with other phones, so that the same ones do not find every fault.
     */
    boolean isTurnOf(int draw) {
        return Math.floorMod(draw + versionCode * 37L, 100L) < share;
    }

    public boolean isNewerThan(long installedVersionCode) {
        return versionCode > installedVersionCode;
    }

    /** True when the daily check is due: a day has passed, or the clock went back. */
    static boolean dueForCheck(long lastCheckMs, long nowMs) {
        return lastCheckMs <= 0 || nowMs < lastCheckMs || nowMs - lastCheckMs >= DAY_MS;
    }

    /** "452 MB" for the dialogs. */
    public String sizeText() {
        return Math.max(1, Math.round(size / 1_000_000d)) + " MB";
    }
}
