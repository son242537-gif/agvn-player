/* AGVN Player - a page game's saves in a file of its folder (AgvnHtmlStore). Copyright (c) 2026 agvn.io - MIT License.
 * The first script of a Tyrano, NW.js or Electron game's page; RPG Maker MV/MZ saves are files already (AgvnHtmlSaves).
 * Such a game saves in the page's own storage, localStorage, which is gone when the app's data is cleared. An empty one
 * is filled from the file before the game's first script; from then on the file follows it: what changed goes to the
 * app every 2 seconds, and at once when the page is left. Whether the page is to take the file is the app's to say
 * (read): never in place of saves that are there, unless the player had the app put the file there.
 * Nothing of the page is replaced: a game also writes localStorage.name = x, which goes through no function. Keys and
 * values go over as JSON: a packed save has halves of letters (lone surrogates), which are lost on the way as text.
 * Not here: IndexedDB, the browser's other storage. */
(function () {
    'use strict';
    var app = window.AgvnPageStore, store = null, sent = null, told = false;
    if (!app || window.top !== window || window.__agvnStore) return; // a frame shares the storage of its page
    try { store = window.localStorage; } catch (e) { /* a page that may keep nothing */ }
    if (!store) return;
    // the browser's own, whatever the scripts after this one make of them
    var own = Storage.prototype, length = Object.getOwnPropertyDescriptor(own, 'length').get;
    var keyAt = own.key, get = own.getItem, set = own.setItem, clear = own.clear;

    function all() {
        var has = new Map();
        for (var i = 0, n = length.call(store); i < n; i++) {
            var key = keyAt.call(store, i);
            has.set(key, get.call(store, key));
        }
        return has;
    }

    function fill(values) {
        clear.call(store);
        values.forEach(function (value, key) { set.call(store, key, value); });
    }

    // the page takes the file; one that cannot be read, or holds more than fits, leaves the page what it had
    function take(file) {
        var had = all(), values = new Map(), whole = false;
        try {
            var data = JSON.parse(file).data;
            Object.keys(data).forEach(function (key) {
                if (typeof data[key] !== 'string') throw new TypeError('no save: ' + key);
                values.set(key, data[key]);
            });
            try {
                fill(values);
                whole = true;
            } catch (full) {
                fill(had);
                throw full;
            }
        } catch (e) {
            console.warn('AGVN: the file of this game\'s saves cannot be used: ' + e);
        }
        app.taken(whole);
    }

    function json(text) { // JSON.stringify writes the halves so itself, from Chrome 72 on
        return JSON.stringify(text).replace(/[\ud800-\udfff]/g, function (half) { return '\\u' + half.charCodeAt(0).toString(16); });
    }

    function copy(now) {
        var has = all();
        if (!sent) app.begin();
        has.forEach(function (value, key) {
            if (!sent || sent.get(key) !== value) app.put(json(key), json(value));
        });
        if (sent) sent.forEach(function (value, key) { if (!has.has(key)) app.put(json(key), null); });
        sent = has;
        app.done(!!now);
    }

    function safely(what) {
        try { what(); } catch (e) {
            if (!told) console.warn('AGVN: this game\'s saves are not copied to its file: ' + e);
            told = true;
        }
    }

    safely(function () {
        var file = app.read(length.call(store) === 0);
        if (typeof file === 'string') take(file); // Java's null comes as undefined
    });
    window.__agvnStore = function (now) { safely(function () { copy(now); }); };
    setInterval(window.__agvnStore, 2000);
    // on window: after the game's own listeners, one of which may save
    window.addEventListener('visibilitychange', function () { if (document.hidden) window.__agvnStore(true); });
    window.addEventListener('pagehide', function () { window.__agvnStore(true); });
})();
