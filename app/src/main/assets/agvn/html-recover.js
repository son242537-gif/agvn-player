/* AGVN Player - two things a phone's WebView does to a page game that NW.js on a PC does not. Copyright (c) 2026
 * agvn.io - MIT License. Loaded before html-compat.js (AgvnHtmlNode).
 *  1. play() of a sound or a movie that is paused, or given another file, before it has started ends with AbortError
 *     ("The play() request was interrupted by a call to pause()"). Nothing went wrong, but RPG Maker MZ stops the game
 *     for any promise nobody caught (SceneManager.onReject prints it as an error). play() now ends quietly for that
 *     one error; every other one is passed on as before.
 *  2. The browser can take the page's WebGL context away: the GPU's memory ran short, or the app was left a while.
 *     When the engine does not get it back the picture stays black for good. If the context is still gone 5 s later,
 *     with the page showing, the page is loaded again: the game is back at its title with its saves. From then on,
 *     until the game is closed, pictures go to the GPU at 2048 px at most (html-compat.js, 12), so that it holds
 *     less. A line on the screen says what happened. A second loss within 3 minutes is not answered with another
 *     reload: the line then says the phone cannot hold this game's pictures, and "Tự sửa lỗi" hears of it.
 *     A visual novel (window.__agvnStory, AgvnHtmlChoices) tells its story in the page itself, with a canvas for an
 *     effect or a figure: one that covers less than half of the window is left black, as a reload would lose the place.
 */
(function () {
    'use strict';
    if (window.__agvnRecover) return;
    window.__agvnRecover = true;
    var WAIT_MS = 5000, AGAIN_MS = 180000, CAP = 2048, KEY = 'agvnGlLost';

    // a text the player sees, in the app's language (AgvnHtmlActivity sets __agvnText first); Vietnamese without it
    function said(key, vi) {
        var t = window.__agvnText;
        return t && typeof t[key] === 'string' && t[key] ? t[key] : vi;
    }

    // --- 1
    var Media = window.HTMLMediaElement, told = false;
    if (Media && Media.prototype && typeof Media.prototype.play === 'function') {
        var play = Media.prototype.play;
        Media.prototype.play = function () {
            var p = play.apply(this, arguments);
            if (!p || typeof p.then !== 'function') return p;
            return p.then(undefined, function (e) {
                if (!e || e.name !== 'AbortError') throw e;
                if (!told) console.log('[AGVN] play() bị ngắt trước khi bắt đầu (AbortError), bỏ qua: ' + e.message);
                told = true;
            });
        };
    }

    // --- 2
    var store = null;
    try { store = window.sessionStorage; } catch (e) { /* a page without storage: no reload, only the log */ }
    function read() {
        try { return JSON.parse(store.getItem(KEY)) || {}; } catch (e) { return {}; }
    }
    function write(state) {
        try { store.setItem(KEY, JSON.stringify(state)); return true; } catch (e) { return false; }
    }
    function line(text, stay) {
        var d = document.createElement('div');
        d.textContent = text;
        d.style.cssText = 'position:fixed;left:0;right:0;top:0;z-index:2147483647;padding:8px 12px;'
            + 'background:rgba(0,0,0,.82);color:#fff;font:14px sans-serif;text-align:center;pointer-events:none';
        (document.body || document.documentElement).appendChild(d);
        if (!stay) setTimeout(function () { if (d.parentNode) d.parentNode.removeChild(d); }, 9000);
    }

    var state = store ? read() : {}, lostAt = 0, timer = null;
    if (state.cap) window.__agvnTextureCap = state.cap;
    if (state.say) {
        state.say = 0;
        write(state);
        window.addEventListener('load', function () {
            line(said('glReloaded', 'Máy vừa thu hồi bộ nhớ đồ họa của game nên game được nạp lại. Từ giờ ảnh lớn được'
                + ' thu nhỏ để đỡ tốn bộ nhớ.'));
        });
    }

    function shown() { return document.visibilityState !== 'hidden'; }

    function check() {
        timer = null;
        if (!lostAt || !shown()) return; // hidden: asked again when the page shows
        var now = Date.now();
        if (state.at && now - state.at < AGAIN_MS) {
            var text = said('glLostAgain', 'Máy không giữ được bộ nhớ đồ họa cho game này. Hãy thoát game, đóng các'
                + ' app khác rồi mở lại.');
            console.error('[AGVN] WebGL context lost again ' + Math.round((now - state.at) / 1000)
                + ' s after the game was loaded again for it: not loading again');
            if (!window.__agvnFatal) window.__agvnFatal = text;
            line(text, true);
            lostAt = 0;
            return;
        }
        state = { at: now, cap: CAP, say: 1 };
        if (!write(state)) return;
        console.error('[AGVN] WebGL context lost and not back after ' + WAIT_MS / 1000
            + ' s: loading the game again, pictures at ' + CAP + ' px at most');
        window.location.reload();
    }

    function arm() {
        if (timer) clearTimeout(timer);
        timer = setTimeout(check, WAIT_MS);
    }

    function small(canvas) {
        var r = canvas.getBoundingClientRect();
        return r.width * r.height < window.innerWidth * window.innerHeight / 2;
    }

    // on the document, as they pass down to the game's canvas: one not on the page is not the game's picture
    document.addEventListener('webglcontextlost', function (ev) {
        console.warn('[AGVN] WebGL context lost');
        if (window.__agvnStory && small(ev.target)) return;
        lostAt = Date.now();
        arm();
    }, true);
    document.addEventListener('webglcontextrestored', function () {
        if (lostAt) console.warn('[AGVN] WebGL context restored after ' + (Date.now() - lostAt) + ' ms');
        lostAt = 0;
    }, true);
    document.addEventListener('visibilitychange', function () {
        if (lostAt && shown()) arm();
    });
})();
