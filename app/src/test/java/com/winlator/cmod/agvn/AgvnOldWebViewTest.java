/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** A web game whose script an old WebView could not read: which phone and which error are told as that. */
public class AgvnOldWebViewTest {
    private static final String UNREAD = "SyntaxError: Unexpected token '?' (main.js:12)";

    /** As a phone's WebView names itself, of version {@code chrome}. */
    private static String webView(String chrome) {
        return "Mozilla/5.0 (Linux; Android 10; Redmi 8A Build/QKQ1.191014.001; wv) AppleWebKit/537.36 (KHTML, like Gecko) "
                + "Version/4.0 Chrome/" + chrome + " Mobile Safari/537.36";
    }

    @Test
    public void onlyAWebViewBelowTheLimitIsOld() {
        assertEquals(83, AgvnOldWebView.version(webView("83.0.4103.106")));
        assertTrue(AgvnOldWebView.mayBeWhy(webView("83.0.4103.106"), UNREAD));
        assertTrue(AgvnOldWebView.mayBeWhy(webView("93.0.4577.82"), UNREAD));
        assertFalse(AgvnOldWebView.mayBeWhy(webView("94.0.4606.50"), UNREAD));
        assertFalse("the last one for Android 9", AgvnOldWebView.mayBeWhy(webView("138.0.7204.179"), UNREAD));
        assertFalse(AgvnOldWebView.mayBeWhy(webView("143.0.7499.34"), UNREAD));
        assertEquals("it does not say", -1, AgvnOldWebView.version("Mozilla/5.0 (Linux; Android 10) Version/4.0 Mobile"));
        assertFalse(AgvnOldWebView.mayBeWhy("", UNREAD));
        assertFalse(AgvnOldWebView.mayBeWhy(null, UNREAD));
    }

    @Test
    public void onlyAScriptThatWasNotReadIsItsFault() {
        String old = webView("74.0.3729.157");
        for (String error : new String[]{"Uncaught SyntaxError: Invalid or unexpected token (/js/plugins/A B.js:3)",
                "SyntaxError: Unexpected token '||='", "SyntaxError: Invalid regular expression: /(?<=a)b/: Invalid group"})
            assertTrue(error, AgvnOldWebView.mayBeWhy(old, error));
        for (String error : new String[]{"TypeError: Cannot read property 'hp' of undefined (main.js:12)",
                "Failed to load: data/Map001.json", "SyntaxError: Unexpected token < in JSON at position 0",
                "SyntaxError: Unexpected end of JSON input", "SyntaxError: Unexpected end of input (main.js:900)",
                "SyntaxError: Failed to execute 'querySelector' on 'Document': '#1' is not a valid selector.",
                "SyntaxError: Identifier 'Imported' has already been declared (B.js:1)", ""})
            assertFalse(error, AgvnOldWebView.mayBeWhy(old, error));
        // MV goes on without a plugin it could not read, and stops later for what the plugin would have given
        String later = "TypeError: Cannot read property 'start' of undefined";
        assertTrue(AgvnOldWebView.mayBeWhy(old, later, "a warning (/js/a.js:1) | Uncaught " + UNREAD + " | another in JSON"));
        assertFalse(AgvnOldWebView.mayBeWhy(old, later, "a warning (/js/a.js:1)"));
        assertFalse("a session with nothing in its page's list", AgvnOldWebView.mayBeWhy(old, later, null));
    }

    @Test
    public void googlePlayUpdatesGooglesOwn() {
        for (String id : new String[]{"com.google.android.webview", "com.google.android.webview.beta", "com.android.chrome",
                "com.chrome.beta"}) assertTrue(id, AgvnOldWebView.inPlay(id));
        for (String id : new String[]{"com.android.webview", "com.huawei.webview", "com.google.android.webviewer", ""})
            assertFalse(id, AgvnOldWebView.inPlay(id));
    }
}
