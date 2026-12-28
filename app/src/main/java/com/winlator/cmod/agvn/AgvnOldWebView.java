/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.util.Log;
import android.webkit.WebView;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The phone's WebView when it is too old for a web game: a script in newer JavaScript stops an old one before its first
 * line runs ("SyntaxError: Unexpected token '?'"), which reads as a fault of the game's. {@link AgvnHtmlStop} then says
 * what is old, and opens its page in Google Play, which updates it: Android 8 and 9 are given Chrome up to 138 (mid
 * 2025), well above the limit. Nothing is looked at while a game runs, or for any other error.
 */
final class AgvnOldWebView {
    /** Chrome 94 (9/2021) was the last to learn a new syntax that games are written in (ES2022's class static blocks). */
    static final int READS_ALL = 94;
    private static final Pattern CHROME = Pattern.compile("\\bChrome/(\\d{1,4})\\.");
    /**
     * A script that was not read, in an error or in one of a list of them ("a | b"). Not a text that was no JSON, a
     * wrong selector ("Failed to execute 'querySelector'"), a script cut short, or a name two scripts both declare.
     */
    private static final Pattern UNREAD = Pattern.compile(
            "SyntaxError: (?!Failed to )(?![^|]*(?:JSON|end of input|already been declared))");
    private static final String PLAY = "com.android.vending";

    /** "Android System WebView", or "Chrome" where that is the phone's WebView (Android 8 and 9). */
    final String name;
    /** Its Chrome's version: 83. */
    final int version;
    /** Its page in Google Play; null on a phone without Google Play, or whose WebView is its maker's own. */
    private final Intent update;

    private AgvnOldWebView(String name, int version, Intent update) {
        this.name = name;
        this.version = version;
        this.update = update;
    }

    /** The phone's WebView, which names itself {@code userAgent}, when it may be why {@code errors} came; else null. */
    static AgvnOldWebView behind(Context ctx, String userAgent, String... errors) {
        if (!mayBeWhy(userAgent, errors)) return null;
        PackageInfo web = WebView.getCurrentWebViewPackage();
        String id = web != null ? web.packageName : "";
        Intent page = inPlay(id) ? new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + id)).setPackage(PLAY) : null;
        if (page != null && page.resolveActivity(ctx.getPackageManager()) == null) page = null;
        String name = web != null && web.applicationInfo != null
                ? web.applicationInfo.loadLabel(ctx.getPackageManager()).toString() : "Android System WebView";
        return new AgvnOldWebView(name, version(userAgent), page);
    }

    static boolean mayBeWhy(String userAgent, String... errors) {
        int version = version(userAgent);
        if (version <= 0 || version >= READS_ALL) return false;
        for (String error : errors) if (error != null && UNREAD.matcher(error).find()) return true;
        return false;
    }

    /** 83 of "... Chrome/83.0.4103.106 Mobile Safari/537.36", as every WebView names itself; -1 when it does not say. */
    static int version(String userAgent) {
        Matcher m = CHROME.matcher(userAgent == null ? "" : userAgent);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    /** True for the WebViews Google Play updates; "com.android.webview" and the makers' own come with the system. */
    static boolean inPlay(String id) {
        return id.matches("com\\.google\\.android\\.webview(\\..+)?|com\\.android\\.chrome|com\\.chrome\\..+");
    }

    boolean canUpdate() {
        return update != null;
    }

    /** Opens its page in Google Play, as the player asked. */
    void openUpdate(Activity activity) {
        try {
            activity.startActivity(update);
        } catch (RuntimeException e) {
            Log.w("AGVN", "WebView's page in Google Play not opened", e);
        }
    }
}
