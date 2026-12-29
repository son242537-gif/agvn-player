/* AGVN Player - a file the page hands to the player, and a film shown over the whole screen. Copyright (c) 2026 agvn.io -
 * MIT License. On the pages of every web game, before the game's scripts.
 *  1. A game exports a save by a click on <a download="save.txt" href="blob:…">, often one that is on no page. A browser
 *     then writes a file; WebView does nothing. The app writes it into the game's save folder (AgvnHtmlDownloads) and
 *     says where. Only what the page made itself (blob:, data:): any other address is a file the game has already.
 *  2. The app shows a film over the whole screen when its button is tapped (AgvnHtmlVideo). A page then hears that the
 *     browser can do so, which it was always told it cannot, and a game would ask it for its whole page, as on a PC,
 *     where it fills the screen here already. So only a film, or a box with a film and no canvas, gets it; for anything
 *     else the answer stays no. Not for RPG Maker, whose client cannot (__agvnFilms is not set).
 */
(function () {
    'use strict';
    if (window.__agvnFiles) return;
    window.__agvnFiles = true;

    // --- 1
    var app = window.AgvnPageFiles, Link = window.HTMLAnchorElement && window.HTMLAnchorElement.prototype;
    function made(a) { return a && a.tagName === 'A' && a.hasAttribute('download') && /^(blob|data):/.test(a.href); }

    function clicked(ev) {
        var a = ev.composedPath ? ev.composedPath().filter(made)[0] : ev.target;
        if (ev.defaultPrevented || !made(a)) return;
        ev.preventDefault();
        var name = a.getAttribute('download'), failed = function (e) { app.failed(name, String(e)); };
        fetch(a.href).then(function (r) { return r.blob(); }).then(function (blob) { // asked at once: the game drops the address next
            var reader = new FileReader();
            reader.onerror = function () { failed(reader.error); };
            reader.onload = function () { app.save(name, String(reader.result).replace(/^[^,]*,/, '')); };
            reader.readAsDataURL(blob);
        }).catch(failed);
    }

    if (app && Link) {
        window.addEventListener('click', clicked); // last of all: a page that handles the click itself has stopped it
        ['click', 'dispatchEvent'].forEach(function (name) { // a link on no page: its click comes by nobody
            var own = Link[name];
            Link[name] = function () {
                var alone = !this.isConnected && made(this);
                if (alone) this.addEventListener('click', clicked);
                try { return own.apply(this, arguments); } finally { if (alone) this.removeEventListener('click', clicked); }
            };
        });
    }

    // --- 2
    if (!window.__agvnFilms) return;
    function film(e) {
        return e.tagName === 'VIDEO' || e !== document.body && e !== document.documentElement
            && !!e.querySelector('video') && !e.querySelector('canvas');
    }
    ['requestFullscreen', 'webkitRequestFullscreen', 'webkitRequestFullScreen'].forEach(function (name) {
        var own = Element.prototype[name];
        if (typeof own !== 'function') return;
        Element.prototype[name] = function () {
            if (film(this)) return own.apply(this, arguments);
            var from = this;
            setTimeout(function () {
                from.dispatchEvent(new Event(name === 'requestFullscreen' ? 'fullscreenerror' : 'webkitfullscreenerror', { bubbles: true }));
            });
            if (name === 'requestFullscreen') return Promise.reject(new TypeError('fullscreen error'));
        };
    });
    ['fullscreenEnabled', 'webkitFullscreenEnabled'].forEach(function (name) {
        var own = Object.getOwnPropertyDescriptor(Document.prototype, name);
        if (own && own.get) Object.defineProperty(Document.prototype, name, { configurable: true, enumerable: true,
            get: function () { return own.get.call(this) && !!this.querySelector('video') && !this.querySelector('canvas'); } });
    });
})();
