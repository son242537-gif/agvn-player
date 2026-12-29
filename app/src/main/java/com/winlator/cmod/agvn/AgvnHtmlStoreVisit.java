/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Brings the file of a page game's saves ({@link AgvnHtmlStoreFile}) up to date without opening the game. What was played
 * before the app wrote such files is in the page's own storage only, while "Xuất save", "Nhập save" and a new version of
 * the game look at the file. A page with nothing but html-store.js on it, at the game's address, is opened in a WebView
 * no one sees; no script of the game runs.
 */
final class AgvnHtmlStoreVisit {
    private static final String TAG = "AGVN", NAME = "AgvnPageVisit";
    /** IndexedDB is a storage the file does not hold: the player is told when the page has some. */
    private static final String THEN = "\nif (window.__agvnStore) __agvnStore(true);"
            + "(window.indexedDB && indexedDB.databases ? indexedDB.databases() : Promise.resolve([]))"
            + ".then(function (all) { AgvnPageVisit.over(all.length > 0); }, function () { AgvnPageVisit.over(false); });";

    private final CountDownLatch over = new CountDownLatch(1);
    private volatile boolean more, whole;
    private WebView web;

    private AgvnHtmlStoreVisit() {}

    /**
     * For {@code s}'s game, when it keeps its saves so; worker threads. Returns what the player is to know, after the rest
     * of a message: "", or that the page keeps something the app does not reach.
     */
    static String copy(Context ctx, Shortcut s) {
        File index = AgvnHtmlStorePlace.pageOf(s);
        if (index == null || AgvnHtmlStorePlace.rpgMaker(index)) return "";
        return visit(ctx, index).more ? "\n\n" + ctx.getString(R.string.agvn_save_html_note) : "";
    }

    /** {@link #copy}; false when some of what the page of {@code s} has may not be in the file. */
    static boolean whole(Context ctx, Shortcut s) {
        File index = AgvnHtmlStorePlace.pageOf(s);
        return index != null && visit(ctx, index).whole;
    }

    private static AgvnHtmlStoreVisit visit(Context ctx, File index) {
        String host = AgvnHtmlGame.hostFor(new File(SettingsFragment.DEFAULT_WINLATOR_PATH), index);
        String page = "<!DOCTYPE html><script>" + FileUtils.readString(ctx, AgvnHtmlStore.SCRIPT) + THEN + "</script>";
        AgvnHtmlStore store = AgvnHtmlStore.of(ctx, index, null);
        AgvnHtmlStoreVisit visit = new AgvnHtmlStoreVisit();
        Handler main = new Handler(Looper.getMainLooper());
        main.post(() -> visit.open(ctx.getApplicationContext(), "https://" + host + "/", page, store));
        try {
            if (!visit.over.await(10, TimeUnit.SECONDS)) Log.w(TAG, "the page of " + index + " did not hand over its saves");
            store.close();
            if (!store.written()) Log.w(TAG, "the saves of " + index + " are still being written");
            visit.whole = store.whole();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        main.post(() -> {
            if (visit.web == null) return;
            if (AgvnHtmlActivity.waits()) visit.web.pauseTimers(); // as they were
            visit.web.destroy();
        });
        return visit;
    }

    @JavascriptInterface
    public void over(boolean more) {
        this.more = more;
        over.countDown();
    }

    private void open(Context ctx, String address, String page, AgvnHtmlStore store) {
        try {
            web = new WebView(ctx);
        } catch (RuntimeException e) { // Android System WebView disabled or updating
            Log.w(TAG, "no WebView to read a page's saves", e);
            over.countDown();
            return;
        }
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                over.countDown();
                return true; // else Android ends the app
            }
        });
        web.addJavascriptInterface(store, AgvnHtmlStore.NAME);
        web.addJavascriptInterface(this, NAME);
        web.resumeTimers(); // stopped for the whole app while a page game waits: this page's script would never run
        // given, not asked for: a service worker of the game would answer a request at its address
        web.loadDataWithBaseURL(address, page, "text/html", "UTF-8", null);
    }
}
