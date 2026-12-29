/* AGVN Player - tells when an error has stopped a page game that has no error screen. Copyright (c) 2026 agvn.io -
 * MIT License. Loaded before html-compat.js (AgvnHtmlNode).
 * RPG Maker prints the error it stops for, and html-compat.js keeps it (5). A game of plain pages (NW.js, Electron) has
 * nothing that says it: an error as its scripts load leaves the window empty, one inside its frame loop leaves the last
 * picture standing, and the app never knew. The error goes to window.__agvnFatal, which the app reads (AgvnHtmlStop),
 * only once all of this has held for some 15 s with the page on the screen, as most games go on after an error:
 *  - a script threw an error or a promise failed with nobody to catch it, or one of the game's scripts did not load;
 *  - nothing moves: the page asks for no frame, and gets no new element and no new file;
 *  - there is nothing to see but canvases; and with a canvas, the last frame asked for is one that ended in an error
 *    (html-frame.js), so that no other follows. A picture that merely stands still is no stop. A canvas nobody got a
 *    context from is blank, and counts as nothing: one in the page's markup, whose script failed as it loaded.
 * When the page moves or shows something after all, the error is taken back.
 */
(function () {
    'use strict';
    if (window.__agvnStop) return;
    window.__agvnStop = true;
    var LOOK_MS = 2000, LOOKS = 7, MANY = 3000; // MANY: a page of this many elements has something on it
    var first = '', latest = '', before = '', still = 0, mine = '', timer = null;

    // the canvases the game got a context from, or handed to a worker. Only noted as it does so: the app never asks for
    // one itself, as the first one asked for settles what the canvas can be
    var drawn = new WeakSet(), Canvas = window.HTMLCanvasElement && window.HTMLCanvasElement.prototype;
    ['getContext', 'transferControlToOffscreen'].forEach(function (name) {
        var ask = Canvas && Canvas[name];
        if (typeof ask !== 'function') return;
        Canvas[name] = function () {
            var got = ask.apply(this, arguments);
            if (got) drawn.add(this);
            return got;
        };
    });

    function caught(text) {
        latest = text.slice(0, 300);
        if (!first) first = latest;
        if (!timer) timer = setInterval(look, LOOK_MS); // a game without an error is never looked at
    }

    function said(e, message) {
        return (e && e.name ? e.name + ': ' : '') + (e && e.message || message || String(e));
    }

    window.addEventListener('error', function (ev) { // on the way down: a script's failed load does not come up here
        var from = ev && ev.target && ev.target.tagName === 'SCRIPT' ? String(ev.target.src) : '';
        var own = location.origin + '/';
        if (from.indexOf(own) === 0) caught('Failed to load: ' + from.slice(own.length));
        else if (ev && (ev.error || ev.message)) caught(said(ev.error, ev.message)
            + ' (' + String(ev.filename || '').split('/').pop() + ':' + (ev.lineno || '') + ')');
    }, true);
    window.addEventListener('unhandledrejection', function (ev) {
        if (ev && ev.reason) caught(said(ev.reason, ''));
    });

    function look() {
        if (window.Utils && window.Utils.RPGMAKER_NAME) return clearInterval(timer); // it says so itself
        var frame = window.__agvnFrame || {}, seen = null;
        if (document.readyState === 'complete' && document.visibilityState !== 'hidden' && !moved(frame)) seen = shown();
        if (seen === '' || seen === 'canvas' && frame.threw && frame.threw === frame.frames) still++;
        else still = 0;
        if (still >= LOOKS && !window.__agvnFatal) {
            window.__agvnFatal = mine = seen ? latest : first; // an empty window: the first error is what emptied it
            console.error('[AGVN] game dừng vì lỗi: ' + mine);
        } else if (!still && mine && window.__agvnFatal === mine) {
            window.__agvnFatal = mine = '';
        }
    }

    function moved(frame) {
        var p = window.performance, was = before;
        before = [frame.frames, document.getElementsByTagName('*').length,
            p && p.getEntriesByType ? p.getEntriesByType('resource').length : 0].join();
        return before !== was;
    }

    // what the window shows: '' for nothing (blank canvases too), 'canvas' for canvases alone, else 'page'
    function shown() {
        var body = document.body, all = document.getElementsByTagName('*'), found = '';
        if (body && String(body.innerText || '').trim() || all.length > MANY) return 'page';
        for (var i = 0; i < all.length; i++) {
            var tag = String(all[i].tagName).toUpperCase(), r = all[i].getBoundingClientRect();
            if (r.width < 2 || r.height < 2 || r.right <= 0 || r.bottom <= 0
                || r.left >= window.innerWidth || r.top >= window.innerHeight) continue; // not on the screen
            if (tag === 'CANVAS' && drawn.has(all[i])) found = 'canvas';
            else if (/^(IMG|SVG|VIDEO|OBJECT|EMBED|I?FRAME|INPUT|BUTTON|SELECT|TEXTAREA)$|-/.test(tag) // "-": its own
                || window.getComputedStyle(all[i]).backgroundImage !== 'none') return 'page';
        }
        return found;
    }
})();
