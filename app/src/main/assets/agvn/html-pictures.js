/* AGVN Player - a picture an RPG Maker MV/MZ game does not have. Copyright (c) 2026 agvn.io - MIT License.
 * Loaded before html-compat.js, which starts it with the game, once the plugins are in. For a missing picture the app
 * gives an empty one (AgvnHtmlStandIn), so that the game does not stop at "Failed to load". A plugin that tries names
 * (a pose's own picture, and when there is none the plain one) took the empty one for the picture, and a whole figure was
 * gone (RPG Maker MZ, 26/12/2026). So it depends on who asks:
 *  - The engine's own loaders get the empty picture, as before.
 *  - A plugin's own request (XMLHttpRequest, fetch) says so in a header, and the empty picture comes with 404. A plugin
 *    that looks at the status goes on to its next name, as on a PC; one that does not has the empty one, as before.
 *  - bitmap.isError() is true for the empty picture when a plugin asks, not when the engine does, which would stop.
 *  - A picture the game lacks that still fails in the engine (a plugin loads it in the engine's place) is asked for
 *    once more, and is then the empty one.
 * The way back: when an error that stops the game names a picture a plugin was told is not there, that picture is given
 * as before from the next start on (localStorage), and with a second one every picture is, however many the copy lacks.
 * An error that names none may have another cause: it counts when two starts in a row stop just after a plugin first
 * heard of the same picture (or a row of small errors begins, too many to skip). Such a picture is taken out again if
 * the next start stops there all the same. */
(function () {
    'use strict';
    var HEADER = 'X-Agvn-Tried', KEPT = '__agvnPictures', SOON = 1000, WAITING = 1e15;
    var started = false, engine = 0; // engine > 0: inside the engine's own loaders, or its check of them
    var lacking = {}, again = {}, asBefore = {}; // asBefore['*']: every picture
    var told = {}; // when a plugin was first told that a picture is not there; WAITING while that answer is on the way
    var suspects = []; // the pictures the start before stopped just after, with an error that named none

    // the picture of the game an address names, without its ending: X.png is also X.png_ (MZ) and X.rpgmvp (MV)
    function named(url) {
        try {
            var u = new URL(url, document.baseURI), m = /^(.+)\.(?:png_?|rpgmvp)$/i.exec(u.pathname);
            return m && u.origin === location.origin ? m[1] : '';
        } catch (e) { return ''; }
    }

    function triedBy(method, url) { return !engine && /^get$/i.test(method) ? named(url) : ''; }

    function given(name) { return asBefore[name] || asBefore['*']; }

    function marked(name) { return !again[name] && !given(name); }

    function answered(name, status) {
        if (told[name] === WAITING) told[name] = status === 404 || given(name) ? Date.now() : 0;
    }

    function ofEngine(holder, name) {
        var run = holder && holder[name];
        if (typeof run === 'function') holder[name] = function () {
            engine++;
            try { return run.apply(this, arguments); } finally { engine--; }
        };
    }

    function start() {
        var B = window.Bitmap && window.Bitmap.prototype, PIXI = window.PIXI || {};
        if (started || !B) return;
        started = true;
        try {
            var last = JSON.parse(localStorage.getItem(KEPT)) || {};
            asBefore = last.asBefore || {};
            suspects = last.suspects || [];
            if (suspects.length) keep([]); // for this start only
        } catch (e) { /* no storage */ }
        var kept = Object.keys(asBefore).join(', ');
        if (kept) console.warn('[AGVN] vẫn đưa ảnh trống như trước cho: ' + kept);

        ofEngine(B, '_startLoading'); // MZ
        ofEngine(window.Decrypter, 'decryptImg'); // MV
        // PIXI's own loader: for a 404 it gives a plugin no picture at all, where the plugin counts on one
        ofEngine((PIXI.LoaderResource || PIXI.loaders && PIXI.loaders.Resource || {}).prototype, 'load');
        ofEngine(window.ImageManager, 'isReady');

        var X = XMLHttpRequest.prototype, open = X.open, send = X.send;
        X.open = function (method, url) {
            this.__agvnTried = triedBy(method, url);
            return open.apply(this, arguments);
        };
        X.send = function () {
            var xhr = this, name = xhr.__agvnTried;
            if (name) {
                told[name] = told[name] || WAITING;
                xhr.addEventListener('loadend', function () { answered(name, xhr.status); }, { once: true });
                if (marked(name)) xhr.setRequestHeader(HEADER, '1');
            }
            return send.apply(this, arguments);
        };

        var fetch = window.fetch;
        if (typeof fetch === 'function') window.fetch = function (input, init) {
            var name = triedBy(init && init.method || input && input.method || 'GET', input && input.url || input);
            if (!name) return fetch.apply(this, arguments);
            var how = Object.assign({}, init);
            how.headers = new Headers(how.headers || input.headers);
            if (marked(name)) how.headers.set(HEADER, '1');
            told[name] = told[name] || WAITING;
            var answer = fetch.call(this, input, how);
            answer.then(function (r) { answered(name, r.status); }, function () { answered(name, 0); });
            return answer;
        };

        function lacks(name, url) { // asked once a picture, as fs.existsSync asks (a real picture may be 1x1 too)
            if (lacking[name] === undefined) {
                var xhr = new XMLHttpRequest();
                open.call(xhr, 'GET', url, false);
                xhr.setRequestHeader(HEADER, '1');
                try { send.call(xhr); } catch (e) { /* no answer */ }
                lacking[name] = xhr.status === 404;
            }
            return lacking[name];
        }

        var isError = B.isError;
        if (typeof isError === 'function') B.isError = function () {
            if (isError.apply(this, arguments)) return true;
            var pic = !engine && this._image; // not its width: that asks isReady, where a plugin may ask isError
            var name = pic && pic.naturalWidth === 1 && pic.naturalHeight === 1 ? named(this._url) : '';
            if (!name || !lacks(name, this._url)) return false;
            told[name] = told[name] || Date.now();
            return !given(name);
        };

        var onError = B._onError;
        if (typeof onError === 'function') B._onError = function () {
            var name = named(this._url);
            onError.apply(this, arguments);
            if (!name || this.__agvnAgain || !lacks(name, this._url)) return; // a broken file: the engine's own error
            this.__agvnAgain = again[name] = true;
            if (this.retry) this.retry(); // MZ
            else if (this.decode) this.decode(); // MV from 1.5 on
        };
    }

    function keep(names) {
        var all = JSON.stringify({ asBefore: asBefore, suspects: names });
        try { localStorage.setItem(KEPT, all); } catch (e) { /* no storage */ }
    }

    function says(text, name) { // the last part of its name, as the address has it or plain; a short one is in any text
        var last = name.replace(/^.*(\/|%2f)/i, ''), plain = last;
        try { plain = decodeURIComponent(last); } catch (e) { /* as it is */ }
        return last.length > 3 && (text.indexOf(last) >= 0 || text.indexOf(plain) >= 0);
    }

    // html-compat.js, as an error stops the game; {since}: when the errors that led to it began
    function stopped(text, since) {
        var just = function (name) { return since - told[name] < SOON; };
        var fresh = Object.keys(told).filter(function (name) { return told[name] && !given(name); });
        var sure = fresh.filter(function (name) { return says(text, name); });
        var next = sure.length ? [] : fresh.filter(just), twice = suspects.filter(just);
        if (!sure.length) sure = next.filter(function (name) { return twice.indexOf(name) >= 0; });
        if (!sure.length && !next.length) twice.forEach(function (name) { delete asBefore[name]; }); // it was no help
        if (sure.length && Object.keys(asBefore).length) sure = ['*'];
        sure.forEach(function (name) { asBefore[name] = true; });
        if (sure.length || next.length || twice.length) keep(next);
    }

    window.__agvnPictures = { start: start, stopped: stopped };
})();
