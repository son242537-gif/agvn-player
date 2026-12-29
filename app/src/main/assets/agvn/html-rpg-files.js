/* AGVN Player - files RPG Maker's own loaders ask for and the game does not have. Copyright (c) 2026 agvn.io - MIT
 * License. Loaded before html-compat.js (AgvnHtmlNode).
 * On a PC such a request ends in an error (onerror) with no status. The app answers 404, as a web server does, and a
 * loader that listens for the error only takes that for the file:
 *  1. MV: a map or a database file that is missing left the game standing still for good and nothing was said (the title
 *     stayed on the screen, POCO, 12/2026). The engine now hears of it as on a PC: it asks for the map again, then stops
 *     with the file's name and its Retry button, and the app's bar comes (html-compat.js, 5; AgvnHtmlStop). Only for
 *     the files the engine waits for, where its loader drops the 404: a plugin's request still has the status it looks
 *     at, and a missing sound is still skipped.
 */
(function () {
    'use strict';
    var X = window.XMLHttpRequest && window.XMLHttpRequest.prototype;
    if (window.__agvnRpgFiles || !X || typeof document.addEventListener !== 'function') return;
    window.__agvnRpgFiles = true;

    // while one of the engine's loaders below runs: what to do when the file it asks for is not there
    var lacking = null, send = X.send;
    X.send = function () {
        var xhr = this, then = lacking;
        if (then) xhr.addEventListener('load', function (ev) { if (xhr.status >= 400) then(xhr, ev); });
        return send.apply(this, arguments);
    };

    /** {@code load} as the engine calls it; {@code then} hears of a file it asked for and did not get, after its own handler. */
    function asking(load, self, args, then) {
        var outer = lacking;
        lacking = then;
        try { return load.apply(self, args); } finally { lacking = outer; }
    }

    // --- 1. MV's handler: "if (xhr.status < 400) {...}" and nothing for the rest. One with an else has its own way on
    function dropsMissing(onload) {
        var code = String(onload);
        return /\bstatus\s*<\s*400\b/.test(code) && !/\belse\b|\?/.test(code);
    }

    function dataFiles() {
        var DM = window.DataManager, load = DM && DM.loadDataFile;
        if (typeof load !== 'function' || load.__agvn) return;
        DM.loadDataFile = function (name) {
            var waits = name === '$dataMap' || (DM._databaseFiles || []).some(function (f) { return f.name === name; });
            if (!waits) return load.apply(this, arguments);
            return asking(load, this, arguments, function (xhr, ev) {
                if (typeof xhr.onerror === 'function' && dropsMissing(xhr.onload)) xhr.onerror(ev);
            });
        };
        DM.loadDataFile.__agvn = true;
    }

    // as soon as the engine's scripts have run (a script's load passes document before the next one runs), and once more
    // before the game starts, for a plugin that put its own in: Yanfly's Core Updates brings a copy of MV's loader
    function wrap() {
        dataFiles();
    }
    document.addEventListener('load', wrap, true);
    window.addEventListener('load', wrap);
})();
