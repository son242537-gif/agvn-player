/* AGVN Player - the files a page game writes with Node's fs, as real files (AgvnHtmlDisk). Copyright (c) 2026 agvn.io -
 * MIT License. Before html-compat.js, whose fs asks window.__agvnDisk. A game's plugin that saves pictures, or much
 * data, had them in the page's storage (localStorage): 5 MB at most, and never at an address <img> could show.
 *  - A folder of the app's beside the game holds them, and the app looks there before it looks in the game, whose own
 *    files stay as they are. A file is in one place: written there, it leaves the page's storage, and the other way round.
 *    What a game wrote before goes to the folder as the page starts; when both have it (saves put back), the folder's is
 *    the one.
 *  - Off until the player turns it on (AgvnHtmlChoices.FILES): then the page's storage takes what is written, as before.
 *    What the folder has is read all the same.
 *  - A name or a size the folder does not take goes to the page's storage too.
 */
(function () {
    'use strict';
    var app = window.AgvnDisk;
    if (!app || window.__agvnDisk) return;
    var PREFIX = 'agvn_fs:', BYTES = '\u0000agvn-b64:'; // as html-compat.js keeps them
    var state = app.state(), on = state === 'on', used = on || state === 'used', told = false;
    var take = Storage.prototype.removeItem; // not a game's own

    function forget(p) { try { take.call(localStorage, PREFIX + p); } catch (e) { /* no storage */ } }

    window.__agvnDisk = {
        /** {value}, as the page's storage would have it, written to the file {p}; false: it goes to that storage. */
        write: function (p, value) {
            if (!told && !on) app.wrote();
            told = true;
            var bytes = value.indexOf(BYTES) === 0;
            if (!on || !app.write(p, bytes ? value.slice(BYTES.length) : value, bytes)) return false;
            forget(p);
            return true;
        },
        /** The file {p} is in the page's storage now, or nowhere. */
        drop: function (p) { if (used) app.remove(p); },
        /** {fs} with an end for each file: one deleted, or added to without all of it being written again. */
        over: function (fs, norm) {
            var remove = fs.unlinkSync, add = fs.appendFileSync;
            fs.unlinkSync = function (p) {
                remove(p);
                if (used) app.remove(norm(p));
            };
            fs.appendFileSync = function (p, data) {
                if (!on || typeof data !== 'string' || !app.append(norm(p), data)) add(p, data);
            };
        }
    };

    if (used) {
        try {
            Object.keys(localStorage).forEach(function (key) {
                var p = key.slice(PREFIX.length);
                if (key.indexOf(PREFIX) !== 0) return;
                if (app.has(p)) forget(p);
                else if (on) window.__agvnDisk.write(p, localStorage.getItem(key)); // turned on for a picture saved before
            });
        } catch (e) { /* no storage */ }
    }
})();
