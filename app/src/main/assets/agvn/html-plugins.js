/* AGVN Player - the plugins of an RPG Maker MV/MZ game that its player turned off (AgvnHtmlPlugins). Copyright (c) 2026
 * agvn.io - MIT License. The app sets window.__agvnPluginsOff first, a list of names, and only then is this here.
 * js/plugins.js of the game names its plugins and whether each is on. That list is changed as the page holds it, after it
 * has loaded and before main.js hands it to the engine: a plugin off here is as one its maker turned off in RPG Maker, for
 * the engine and for other plugins that ask for it. No file of the game changes.
 */
(function () {
    'use strict';
    var off = window.__agvnPluginsOff || [];
    if (!off.length || typeof document.addEventListener !== 'function') return;
    document.addEventListener('load', function () { // a script has run; the next one has not
        /* global $plugins */
        var list = typeof $plugins === 'undefined' ? null : $plugins; // one written with "const" is not in window
        if (!Array.isArray(list)) return;
        list.forEach(function (plugin) {
            if (!plugin || !plugin.status || off.indexOf(plugin.name) < 0) return;
            plugin.status = false; // told as a warning: "Gửi nhật ký" has to have it
            console.warn('[AGVN] plugin tắt theo ý người chơi: ' + plugin.name);
        });
    }, true);
})();
