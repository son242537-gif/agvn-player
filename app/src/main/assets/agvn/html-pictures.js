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
 * The way back: when an error stops the game just after a plugin was told that a picture is not there, its name is kept
 * (localStorage) and the picture is given as before from then on. If the game stops there all the same, that was not
 * the cause, and the name is taken out again. */
(function () {
    'use strict';
    var HEADER = 'X-Agvn-Tried', KEPT = '__agvnPictures', SOON = 1000, WAITING = 1e15;
    var started = false, engine = 0; // engine > 0: inside the engine's own loaders, or its check of them
    var lacking = {}, again = {}, asBefore = {};
    var told = {}; // when a plugin was last told that a picture is not there; WAITING while its answer is on the way

    // the picture of the game an address names, without its ending: X.png is also X.png_ (MZ) and X.rpgmvp (MV)
    function named(url) {
        try {
            var u = new URL(url, document.baseURI), m = /^(.+)\.(?:png_?|rpgmvp)$/i.exec(u.pathname);
            return m && u.origin === location.origin ? m[1] : '';
        } catch (e) { return ''; }
    }

    function triedBy(method, url) { return !engine && /^get$/i.test(method) ? named(url) : ''; }

    function marked(name) { return !again[name] && !asBefore[name]; }

    function answered(name, status) { told[name] = status === 404 || asBefore[name] ? Date.now() : 0; }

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
            JSON.parse(localStorage.getItem(KEPT) || '[]').forEach(function (name) { asBefore[name] = true; });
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
                told[name] = WAITING;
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
            told[name] = WAITING;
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
            told[name] = Date.now();
            return !asBefore[name];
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

    // html-compat.js, as an error stops the game
    function stopped() {
        var now = Date.now(), recent = Object.keys(told).filter(function (name) { return now - told[name] < SOON; });
        if (!recent.length) return;
        recent.forEach(function (name) {
            if (asBefore[name]) delete asBefore[name];
            else asBefore[name] = true;
        });
        try { localStorage.setItem(KEPT, JSON.stringify(Object.keys(asBefore))); } catch (e) { /* no storage */ }
    }

    window.__agvnPictures = { start: start, stopped: stopped };
})();
