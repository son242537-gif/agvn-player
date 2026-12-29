/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ServiceWorkerClient;
import android.webkit.ServiceWorkerController;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;

import java.io.File;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Plays an HTML game ({@link AgvnHtmlGame}) full screen in a WebView. Offline: only the game's own files load. The
 * "Chạy nhẹ" toolkit ({@link AgvnLightTools}) gives the keys of the Windows layout (RPG for RPG Maker MV/MZ, visual
 * novel for Tyrano and other NW.js page games), the ⌨ ✎ 👁 ☰ bar, the menu on Back and the HUD.
 */
public class AgvnHtmlActivity extends AppCompatActivity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.winlator.cmod.agvn.AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    public static final String EXTRA_INDEX_PATH = "agvn_html_index";

    private WebView webView;
    private File root;
    private String host;
    /** An Electron game's page packed in app.asar is served from it ({@link AgvnElectronGame}); null for others. */
    private AgvnHtmlAsar asar;
    /** The page the game starts on, which gets html-compat.js; its other pages: {@link #pages}. */
    private String entry;
    private AgvnHtmlPages pages;
    /** The page's file picker, and its films over the whole screen. */
    private AgvnHtmlPicks picks;
    /** What of the app's a player can turn off for this game's page. */
    AgvnHtmlChoices choices;
    /** The header of a game made for several threads. */
    private AgvnHtmlThreads threads;
    /** The app's own answers for a game played on a page of the app's: Flash, WOLF RPG; null for a web game. */
    private Function<String, WebResourceResponse> ownPage;
    /** assets/agvn/html-compat.js; null when unreadable (the game then runs without it). */
    private String compatJs;
    /** The saves of a page that is no RPG Maker game's, also in a file; null for one that is. */
    private AgvnHtmlStore store;
    private AgvnHtmlDisk disk;
    /** "Chạy bằng Windows" was picked: the Wine game now owns the keep-alive notification. */
    private boolean toWindows;
    AgvnLightTools tools;
    /** "Đang nạp game…" until the game shows something, and "Nạp lại game". */
    AgvnHtmlLoading loading;
    /** Where the player was as they left an RPG Maker MV/MZ game; null for another. */
    private AgvnHtmlResume resume;
    AgvnHtmlQuick quick; // null but for an RPG Maker game
    /** Requests to other hosts: a file of the game folder, else blocked ({@link AgvnHtmlOutside}). */
    private final AgvnHtmlOutside outside = new AgvnHtmlOutside();
    /** assets/agvn/html-keyboard.js, run on each page once loaded ({@link AgvnPageKeyboard}). */
    private String keyboardJs = "";
    /** assets/agvn/html-frame.js with the page's frame cap ({@link AgvnRefreshCap#pageFps}); "" when unreadable. */
    private String frameJs = "";
    /** For "Gửi nhật ký" ({@link AgvnLightSession#keeper}): the pictures shown empty, the files the page did not find. */
    private Consumer<String> standIns, missing;
    /** Loads the game once more when Android takes its page. */
    private final AgvnHtmlReload reload = new AgvnHtmlReload(this);
    /** The game on screen, whose files a service worker's requests are answered from ({@link Workers}). */
    private static volatile AgvnHtmlActivity serving;
    private volatile boolean waits;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        File index = index();
        asar = index.isFile() ? null : AgvnHtmlAsar.forPage(index);
        if (!index.isFile() && asar == null) {
            finish();
            return;
        }
        root = index.getParentFile();
        boolean flash = AgvnFlashGame.isMovie(index), wolf = AgvnWolfGame.isExe(index);
        AgvnEnginePart engine = flash ? AgvnRuffle.WEB : wolf ? AgvnWolfWeb.WEB : null;
        if (engine != null && !engine.unpacked(this)) { // comes back here once it is there
            engine.bring(this);
            return;
        }
        host = AgvnHtmlGame.hostFor(new File(com.winlator.cmod.SettingsFragment.DEFAULT_WINLATOR_PATH), index);
        AgvnKeepAlive.start(this, getIntent().getStringExtra("shortcut_name")); // the game keeps running in the background
        AgvnLightSession.begin(this, AgvnHtmlGame.RUNNER_HTML, AgvnLightGame.folderOf(index)); // "Tự sửa lỗi" reads its end
        standIns = AgvnHtmlPictureNotice.around(this, // a system picture shown empty is also told on the game screen
                AgvnLightSession.keeper(getApplicationContext(), AgvnLightSession.STAND_IN, AgvnLightSession.STAND_INS));
        missing = AgvnLightSession.keeper(getApplicationContext(), AgvnLightSession.MISSING, AgvnLightSession.LISTED);
        boolean rpgMaker = AgvnHtmlStorePlace.rpgMaker(index);
        // an NW.js page game (AgvnNwjsGame) gets the stand-ins for require, process and nw too; Tyrano never does
        boolean electron = AgvnElectronGame.gameDirOf(index) != null; // and an Electron one, for require('electron') too
        boolean nwjs = !rpgMaker && !electron && !new File(root, "tyrano").isDirectory() && AgvnNwjsGame.index(root) != null;
        entry = flash ? AgvnFlashGame.PAGE : wolf ? AgvnWolfGame.PAGE : index.getName();
        if (engine != null) {
            String page = com.winlator.cmod.core.FileUtils.readString(this, flash ? "agvn/flash.html" : "agvn/wolf.html");
            String own = flash ? AgvnFlashGame.page(page, index.getName()) : page;
            File dir = engine.dir(this);
            ownPage = path -> flash ? AgvnFlashGame.serve(path, own, dir)
                    : AgvnWolfGame.serve(path, root, own, dir, () -> AgvnWolfWeb.soundFont(this));
        }
        pages = new AgvnHtmlPages(root, asar, !rpgMaker);
        threads = new AgvnHtmlThreads(index, asar);
        if (rpgMaker || nwjs || electron) compatJs = com.winlator.cmod.core.FileUtils.readString(this, "agvn/html-compat.js");
        compatJs = AgvnHtmlNode.before(this, compatJs); // Node's Buffer and crypto for require
        if (compatJs != null && nwjs) compatJs = "window.__agvnNwjs = true;\n" + compatJs;
        if (compatJs != null && electron) compatJs = "window.__agvnElectron = true;\n"
                + com.winlator.cmod.core.FileUtils.readString(this, "agvn/html-electron.js") + "\n" + compatJs;
        if (compatJs != null) // process.execPath: the exe the game runs as on Windows (AgvnHtmlExe)
            compatJs = AgvnHtmlExe.line(getIntent().getStringExtra("shortcut_path"), AgvnLightGame.folderOf(index)) + compatJs;
        if (compatJs != null && getIntent().getBooleanExtra(AgvnFullscreen.INTENT, false))
            compatJs = "window.__agvnStretch = true;\n" + compatJs; // "Toàn màn hình cho mọi game"
        if (compatJs != null) compatJs = pageTexts() + compatJs; // its error box in the app's language
        boolean again = AgvnHtmlReload.begins(this,
                AgvnLightSession.keeper(getApplicationContext(), AgvnLightSession.PAGE, AgvnLightSession.LISTED));
        if (compatJs != null && again) compatJs = "window.__agvnTextureCap = " + AgvnHtmlReload.CAP + ";\n" + compatJs;
        choices = new AgvnHtmlChoices(this, host, !rpgMaker && !electron && new File(root, "tyrano").isDirectory(),
                !rpgMaker && (nwjs || electron) ? () -> AgvnHtmlPcWindow.of(index, asar) : null, AgvnElectronGame.gameDirOf(index),
                rpgMaker);
        disk = choices.disk(root, index); // the files the page writes
        if (compatJs != null) compatJs = choices.withPart(compatJs); // an Electron game's main script
        if (compatJs == null) compatJs = choices.scripts(pageTexts()); // a Tyrano game's: two of its scripts, no Node
        if (compatJs != null) compatJs = AgvnHtmlPlugins.script(this, host) + choices.writing() + compatJs; // RPG Maker's
        String frame = com.winlator.cmod.core.FileUtils.readString(this, "agvn/html-frame.js");
        if (frame != null) frameJs = "window.__agvnMaxFps = " + AgvnRefreshCap.pageFps(this) + ";\n" + frame;
        if (compatJs != null && !frameJs.isEmpty()) compatJs = frameJs + "\n" + compatJs; // before the engine's scripts
        compatJs = com.winlator.cmod.core.FileUtils.readString(this, "agvn/html-offline.js")
                + com.winlator.cmod.core.FileUtils.readString(this, AgvnHtmlLines.SCRIPT) + (compatJs != null ? compatJs : "");
        if (!rpgMaker) { // first of all; a Tyrano page gets it too, as it changes nothing there
            store = AgvnHtmlStore.of(this, index, () -> AgvnPageSaveMove.first(this, index));
            compatJs = com.winlator.cmod.core.FileUtils.readString(this, AgvnHtmlStore.SCRIPT) + compatJs;
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        AgvnRefreshCap.apply(this); // 60 Hz: the page draws every refresh, the games move 60 times a second
        // with a log setting on (Cài đặt > Nhật ký), the page can be inspected over USB and logs all its console
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        boolean logs = prefs.getBoolean("enable_wine_debug", false) || prefs.getBoolean("enable_winlator_logs", false);
        WebView.setWebContentsDebuggingEnabled(logs);

        try {
            webView = new WebView(this);
        } catch (RuntimeException e) {
            // Android System WebView disabled or updating: play the Windows version instead, when there is one
            boolean windows = AgvnHtmlGame.hasWindowsExe(this);
            Toast.makeText(this, windows ? R.string.agvn_html_no_webview : R.string.agvn_html_no_webview_no_exe, Toast.LENGTH_LONG).show();
            if (windows) switchToWindows();
            else finish();
            return;
        }
        webView.setBackgroundColor(Color.BLACK);
        AgvnRefreshCap.view(webView); // 60 frames a second, also on Android 15's per-view frame rates
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        if (asar == null && AgvnHtmlViewport.zoomsOut(index)) s.setUseWideViewPort(true); // its scale below 1, as in Chrome
        compatJs = choices.window(webView) + compatJs;
        webView.setWebViewClient(new GameClient());
        serving = this;
        try { // a service worker's requests are answered as the page's are, not by the network
            ServiceWorkerController.getInstance().setServiceWorkerClient(new Workers());
        } catch (RuntimeException e) {
            android.util.Log.w("AGVN", "no service worker client: " + e);
        }
        Consumer<String> problems = choices.hears(
                AgvnLightSession.keeper(getApplicationContext(), AgvnLightSession.PAGE, AgvnLightSession.LISTED));
        File saves = AgvnHtmlStorePlace.exports(index);
        picks = rpgMaker ? new AgvnHtmlPicks(this, saves, logs, problems) : new AgvnHtmlVideo(this, webView, saves, logs, problems);
        webView.setWebChromeClient(picks);
        webView.addJavascriptInterface(new AgvnHtmlDownloads(this, saves), AgvnHtmlDownloads.NAME);
        compatJs = (rpgMaker ? "" : "window.__agvnFilms = true;\n") // the page's files and films
                + com.winlator.cmod.core.FileUtils.readString(this, AgvnHtmlDownloads.SCRIPT) + compatJs;
        if (rpgMaker) quick = new AgvnHtmlQuick(this, webView, host);
        if (rpgMaker) resume = new AgvnHtmlResume(this, webView, host, AgvnHtmlSaves.folder(root));
        if (rpgMaker) webView.addJavascriptInterface(new AgvnHtmlSaves(root), AgvnHtmlSaves.NAME); // saves as on a PC
        else webView.addJavascriptInterface(store, AgvnHtmlStore.NAME);
        webView.addJavascriptInterface(disk, AgvnHtmlDisk.NAME);
        if (choices.part != null) webView.addJavascriptInterface(choices.part, AgvnHtmlMainPart.NAME);
        if (wolf) webView.addJavascriptInterface(new AgvnWolfSaves(root), AgvnWolfSaves.NAME);
        webView.addJavascriptInterface(new AgvnHtmlLines(this), AgvnHtmlLines.NAME); // "Khung đọc"
        webView.addJavascriptInterface(new AgvnPageKeyboard(this, webView), AgvnPageKeyboard.NAME); // a field's keyboard
        keyboardJs = AgvnPageKeyboard.script(this);
        setContentView(webView);
        hideSystemUi();
        String first = "https://" + host + "/" + Uri.encode(entry);
        loading = new AgvnHtmlLoading(this, webView, first); // under the keys and the menu, which come after it
        loading.start();
        webView.loadUrl(first);
        String keys = rpgMaker || wolf ? AgvnLayouts.RPG : flash ? AgvnLayouts.TWO_D : AgvnLayouts.VN;
        tools = AgvnLightTools.attach(this, keys, getIntent().getStringExtra("shortcut_name"),
                AgvnLightGame.folderOf(index), new AgvnHtmlHost(this, webView, root));
        AgvnHtmlStop.watch(this, webView, AgvnLightGame.folderOf(index), rpgMaker, electron); // an error that stops it
        if (rpgMaker && asar == null) tellBroken(AgvnHtmlBroken.find(root, index));
    }

    /** A file the game cannot start without is missing, empty or zeroed ({@link AgvnHtmlBroken}): said at once. */
    private void tellBroken(String file) {
        if (file == null) return;
        missing.accept(file + " (thiếu, rỗng hoặc hỏng)");
        android.util.Log.w("AGVN", "game file missing, empty or zeroed: " + file);
        new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_html_broken_title)
                .setMessage(getString(R.string.agvn_html_broken_message, file))
                .setNegativeButton(R.string.agvn_html_keep_playing, null)
                .setPositiveButton(R.string.agvn_html_exit, (d, w) -> finish()).show();
    }

    /** The texts html-compat.js and html-recover.js show on the game screen, before them: window.__agvnText = {...}; */
    private String pageTexts() {
        return "window.__agvnText = {loadTitle: " + AgvnHtmlKeys.js(getString(R.string.agvn_ui_agvn1_html_load_title))
                + ", noFirstScene: " + AgvnHtmlKeys.js(getString(R.string.agvn_ui_agvn1_html_no_first_scene))
                + ", missingModules: " + AgvnHtmlKeys.js(getString(R.string.agvn_ui_agvn1_html_missing_modules))
                + ", nwBin: " + AgvnHtmlKeys.js(getString(R.string.agvn_ui_agvn1_html_nw_bin))
                + ", glReloaded: " + AgvnHtmlKeys.js(getString(R.string.agvn_ui_agvn1_html_gl_reloaded))
                + ", glLostAgain: " + AgvnHtmlKeys.js(getString(R.string.agvn_ui_agvn1_html_gl_lost_again)) + "};\n";
    }

    /** The game's first page. */
    File index() {
        return new File(String.valueOf(getIntent().getStringExtra(EXTRA_INDEX_PATH)));
    }

    /** The player quits the game, having been asked. */
    void quit() {
        if (resume != null) resume.quit();
        finish();
    }

    /** A bar of the app's ends the game (low RAM, a fix that needs a new start): the next start goes on from here. */
    void leave() {
        if (resume != null) resume.keep(this::finish);
        else finish();
    }

    /** The answer to a request of the page, or of a service worker of it: a file of the game, or nothing. */
    private WebResourceResponse intercept(WebResourceRequest request) {
        return threads.with(answer(request));
    }

    private WebResourceResponse answer(WebResourceRequest request) {
        String path = request.getUrl().getEncodedPath(); // a file the page wrote first, but never as the page itself
        return host.equals(request.getUrl().getHost()) && !AgvnHtmlPages.opens(request.isForMainFrame(), request.getRequestHeaders())
                ? disk.answer(request.getMethod(), path, () -> game(request)) : game(request);
    }

    /** The answer from the game's own files. */
    private WebResourceResponse game(WebResourceRequest request) {
        Uri url = request.getUrl();
        if (!host.equals(url.getHost())) { // no network: nothing leaves the phone, but the game's own file it names
            String local = asar == null ? AgvnHtmlOutside.localPath(root, url.getEncodedPath()) : null;
            outside.note(url.getHost(), url.toString(), local, missing);
            if (local == null) return AgvnHtmlFiles.blocked();
            return AgvnHtmlFiles.serve(root, entry, local, compatJs, standIns, missing);
        }
        String path = url.getEncodedPath();
        WebResourceResponse own = ownPage != null ? ownPage.apply(path) : null;
        if (own != null) return own;
        if (choices.part != null && AgvnElectronFiles.handles(path)) return choices.part.files.serve(request.getMethod(), path);
        if (AgvnHtmlFs.handles(path)) return asar != null ? asar.fs(path) : AgvnHtmlFs.serve(root, path); // readdirSync, statSync
        // a HEAD only asks whether a file is there (fs.existsSync of html-compat.js): a missing one is 404, no
        // stand-in, and its absence is no problem to report
        if ("HEAD".equalsIgnoreCase(request.getMethod()))
            return asar != null ? asar.head(path) : AgvnHtmlFiles.head(root, path);
        WebResourceResponse part = asar == null ? AgvnHtmlFilm.serve(root, path, url.getEncodedQuery(), request.getRequestHeaders()) : null;
        if (part != null) return part; // the film test page only
        boolean opens = AgvnHtmlPages.opens(request.isForMainFrame(), request.getRequestHeaders());
        if (opens && pages.folder(path)) return AgvnHtmlPages.toFolder(); // "/x" goes to "/x/"
        String page = opens ? pages.compatPage(path, entry) : entry;
        boolean tried = AgvnHtmlStandIn.tried(request.getRequestHeaders());
        if (asar != null) return asar.serve(path, page, compatJs, standIns, missing, tried);
        return AgvnHtmlFiles.serve(root, page, path, compatJs, standIns, missing, tried);
    }

    /**
     * A service worker's requests, which WebView does not show the page's client: without this they went to the network
     * (audit of 20/11/2026). Answered as the page's are, by the game on screen; with none, refused.
     */
    private static final class Workers extends ServiceWorkerClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebResourceRequest request) {
            AgvnHtmlActivity game = serving;
            return game != null ? game.intercept(request) : AgvnHtmlFiles.blocked();
        }
    }

    private final class GameClient extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            return intercept(request);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return !host.equals(request.getUrl().getHost()); // links out of the game do nothing
        }

        @Override
        public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
            if (tools != null && tools.fast != null) tools.fast.stop(); // a page loaded anew runs at its own speed
            loading.start();
            if (tools != null && tools.reading != null) tools.reading.said(AgvnReadingKeys.AUTO, "off"); // and waits for OK
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            AgvnLightSession.started(AgvnHtmlActivity.this);
            if (!keyboardJs.isEmpty()) view.evaluateJavascript(keyboardJs, null); // the keyboard for a field a script focuses
            if (!frameJs.isEmpty()) view.evaluateJavascript(frameJs, null); // a page without html-compat.js: its frame cap
            view.evaluateJavascript(AgvnHtmlKeys.TRACK, null); // where the mouse buttons go
            choices.loaded();
            AgvnHtmlPaper.look(view); // black words on no background
            if (tools != null && tools.cool != null && tools.cool.on()) tools.cool.loaded();
        }

        @Override
        public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            // the game page crashed or ran out of memory: never the whole app
            picks.close();
            if (webView != null) {
                ((android.view.ViewGroup) webView.getParent()).removeView(webView);
                webView.destroy();
                webView = null;
            }
            reload.gone(detail.didCrash(), () -> { // not loaded again: close the game
                AgvnLightSession.pageCrashed(AgvnHtmlActivity.this); // the library then says why
                Toast.makeText(AgvnHtmlActivity.this, R.string.agvn_html_crashed, Toast.LENGTH_LONG).show();
                finish();
            });
            return true;
        }
    }

    /** Each finger to the on-screen keys or to the game, as it landed ({@link AgvnTouchSplit}). */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        return tools != null ? tools.dispatchTouch(event, super::dispatchTouchEvent) : super.dispatchTouchEvent(event);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        return tools != null ? tools.padInput.motion(event, super::dispatchGenericMotionEvent) : super.dispatchGenericMotionEvent(event);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (tools != null && tools.dispatchKey(event)) return true; // a gamepad's
        return super.dispatchKeyEvent(event);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (!AgvnTouchLock.on(this) && picks != null && picks.close()) return; // a film over the whole screen
        if (tools != null) tools.onBack();
        else finish();
    }

    /** "Chạy bằng Windows": for a game whose scripts need the PC version; the shortcut remembers the choice. */
    void switchToWindows() {
        Intent intent = AgvnHtmlGame.toWindows(this, EXTRA_INDEX_PATH);
        toWindows = intent != null;
        if (intent == null || store == null || AgvnRunMode.savesApart(null, index().getPath())) leaveFor(intent);
        else AgvnPageSaveMove.leaving(this, new File(getIntent().getStringExtra(EXTRA_INDEX_PATH)), store, () -> leaveFor(intent), () -> {
            toWindows = false;
            finish(); // its page's saves are closed: the next start, on Windows, asks again
        });
    }

    private void leaveFor(Intent windows) {
        if (windows != null) {
            AgvnLightSession.ended(this); // before it starts there: AgvnSmallWindow.busy
            startActivity(windows);
        }
        finish();
    }

    @SuppressWarnings("deprecation")
    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (tools != null) tools.onPause();
        if (resume != null) resume.watch(false);
        if (!isInPictureInPictureMode()) pause(true); // "Cửa sổ nổi" plays on
    }

    /** The small window was closed, or the screen went off with it: onPause was long before. */
    @Override
    protected void onStop() {
        super.onStop();
        if (tools != null) tools.tv.shown(false);
        if (!waits) pause(true); // the timers are those of every page here, of a game just started too
    }

    /** The screen is on again and the game still in the small window: no onResume comes. */
    @Override
    protected void onStart() {
        super.onStart();
        if (tools != null) tools.tv.shown(true);
        if (isInPictureInPictureMode()) pause(false);
    }

    @Override
    public void onPictureInPictureModeChanged(boolean in, android.content.res.Configuration now) {
        super.onPictureInPictureModeChanged(in, now);
        if (in && picks != null) picks.close(); // the film goes on in the page, all the small window shows
        AgvnSmallWindow.changed(this, in);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload.resumed();
        if (tools == null || !tools.waiting()) pause(false); // else the page waits on behind the menu
        if (tools != null) tools.onResume();
        if (resume != null) resume.watch(true);
    }

    /** True while a game's page waits ({@link #pause}): no script runs in any WebView of the app. */
    static boolean waits() {
        AgvnHtmlActivity game = serving;
        return game != null && game.waits;
    }

    /**
     * While the app is left, but for the small window, and behind the menu the page waits: no frames, no timers, its
     * last picture stays.
     */
    void pause(boolean on) {
        if (webView == null) return;
        waits = on;
        if (on) {
            webView.onPause();
            webView.pauseTimers();
        } else {
            webView.onResume();
            webView.resumeTimers();
        }
    }

    @Override
    protected void onDestroy() {
        if (resume != null) resume.close();
        if (tools != null) tools.tv.close();
        if (webView != null) {
            webView.resumeTimers(); // left from the menu they stayed stopped, for every WebView of the app (AgvnHtmlStoreVisit)
            webView.destroy();
            webView = null;
        }
        if (store != null) store.close();
        if (serving == this) serving = null; // a service worker still running is answered with nothing
        if (isFinishing() && !toWindows) AgvnKeepAlive.stop(this); // back to the library, which needs no keep-alive
        if (isFinishing()) AgvnLightSession.ended(this);
        super.onDestroy();
    }
}
