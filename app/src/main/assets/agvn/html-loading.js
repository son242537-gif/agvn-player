/* AGVN Player - whether a web game shows anything yet. Copyright (c) 2026 agvn.io - MIT License.
 * The app asks this again and again while its "Đang nạp game…" is on the screen (AgvnHtmlLoading), and takes that away at
 * the first true: a game that unpacks a hundred plugins or decrypts its data is black for a long while, and was taken for
 * one that hangs. It changes nothing on the page.
 * RPG Maker MV/MZ draws from the first scene after Scene_Boot on. Another page: a word, a picture, a movie, a canvas its
 * script draws on, or the like in a frame of it; a page of the app's own (flash.html, wolf.html) says so itself. An
 * error that stopped the game has a bar of its own (AgvnHtmlStop).
 */
(function () {
    'use strict';
    if (window.__agvnLeaving) return false; // still the page that is about to be loaded again
    if (window.__agvnFatal) return true;
    if (window.__agvnPlayer) return window.__agvnPlayer.shown;

    function engine() {
        var SM = window.SceneManager, scene = SM && SM._scene;
        if (!scene || window.Scene_Boot && scene instanceof window.Scene_Boot) return false;
        return typeof scene.isStarted === 'function' ? scene.isStarted()
            : typeof SM.isCurrentSceneStarted !== 'function' || SM.isCurrentSceneStarted();
    }

    // frames of the page are asked for once its loop runs; a game drawn on a timer counts 5 s after it has loaded
    function draws(win) {
        if (win.__agvnFrame && win.__agvnFrame.frames > 1) return true;
        var entry = win.performance.getEntriesByType('navigation')[0], loaded = entry && entry.loadEventEnd;
        return loaded > 0 && win.performance.now() - loaded > 5000;
    }

    function shows(win) {
        var doc = win.document, body = doc.body;
        if (!body) return false;
        if (String(body.innerText || '').trim()) return true;
        var all = body.getElementsByTagName('*');
        for (var i = 0; i < all.length; i++) {
            var e = all[i], tag = e.tagName.toUpperCase(), r = e.getBoundingClientRect();
            if (r.width < 2 || r.height < 2 || r.right <= 0 || r.bottom <= 0
                || r.left >= win.innerWidth || r.top >= win.innerHeight) continue; // not on the screen
            var style = win.getComputedStyle(e);
            if (style.visibility === 'hidden' || style.opacity === '0') continue;
            if (tag === 'IMG' ? e.complete && e.naturalWidth > 1 : tag === 'VIDEO' ? e.readyState > 1
                : tag === 'CANVAS' ? draws(win) : tag === 'IFRAME' ? framed(e)
                : /^(SVG|INPUT|BUTTON)$/.test(tag) || style.backgroundImage !== 'none') return true;
        }
        return false;
    }

    function framed(e) {
        try { return shows(e.contentWindow); } catch (other) { return true; } // not the game's own: nothing to be seen of it
    }

    return window.Utils && window.Utils.RPGMAKER_NAME ? engine() : shows(window);
})();
