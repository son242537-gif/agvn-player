/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;

import java.io.File;
import java.util.function.Consumer;

/**
 * A film of a page game over the whole screen: WebView hands the app a view with it, which lies on the page and under the
 * on-screen keys, until the page or Back takes it away. That these two methods are here is what tells WebView that a page
 * may ask for it, so an RPG Maker game, which asks for its whole page and fills the screen without, has
 * {@link AgvnHtmlPicks} alone, and assets/agvn/html-files.js keeps the others to their films.
 */
final class AgvnHtmlVideo extends AgvnHtmlPicks {
    private final WebView web;
    private View film;
    private CustomViewCallback shown;

    AgvnHtmlVideo(AgvnHtmlActivity activity, WebView web, File folder, boolean logs, Consumer<String> problems) {
        super(activity, folder, logs, problems);
        this.web = web;
    }

    @Override
    public void onShowCustomView(View view, CustomViewCallback callback) {
        ViewGroup parent = (ViewGroup) web.getParent();
        if (film != null || parent == null) {
            callback.onCustomViewHidden();
            return;
        }
        film = view;
        shown = callback;
        view.setBackgroundColor(Color.BLACK);
        parent.addView(view, parent.indexOfChild(web) + 1, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    @Override
    public void onHideCustomView() {
        close();
    }

    /** Takes the film away; false when there is none. */
    @Override
    boolean close() {
        if (film == null) return false;
        ViewGroup parent = (ViewGroup) film.getParent();
        if (parent != null) parent.removeView(film);
        film = null;
        CustomViewCallback told = shown;
        shown = null;
        told.onCustomViewHidden();
        return true;
    }
}
