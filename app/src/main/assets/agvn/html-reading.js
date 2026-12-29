/* AGVN Player - "Lưu", "Tải" and "Tự chạy" for RPG Maker MV/MZ: the keys the app adds to a column of keys to read with
 * (AgvnReadingKeys). Copyright (c) 2026 agvn.io - MIT License. Loaded before html-compat.js (AgvnHtmlNode).
 * window.__agvnRead(key) does what a tapped key is for and answers "on" or "off" for AGVN_AUTO, "ok", or "no" when
 * the game cannot do it now.
 * MV and MZ have no messages that go on by themselves. While AGVN_AUTO is on, one that waits for OK gets it after
 * the time Ren'Py gives a text (15 seconds for 250 letters), a Chinese or Japanese letter counting as two; choices,
 * numbers and items wait for the player. Window_Message is wrapped at the first tap, when every plugin has had its
 * turn at it.
 * Saving and loading are the engine's own screens. The save screen opens only where the game's menu would, with no
 * event running: a game saved while a message or a choice is up goes on without it when loaded.
 */
(function () {
    'use strict';
    if (window.__agvnRead) return;
    var LETTER = 60, MORE = 25; // ms, and letters added to each text, as Ren'Py's afm_time 15 and afm_bonus
    var auto = false, from = 0, wrapped = false;

    function time() {
        // what the codes in a message stand for (\C[2], \V[1], \., \|) is not read
        var text = String($gameMessage.allText()).replace(/\\(?:[A-Za-z]+(?:\[[^\]]*\]|<[^>]*>)?|[^A-Za-z])/g, '');
        var twice = text.match(/[\u2E80-\u9FFF\uAC00-\uD7AF\uF900-\uFAFF]/g);
        return LETTER * (MORE + text.length + (twice ? twice.length : 0));
    }

    function wrap(W) {
        var starts = W.startPause, triggered = W.isTriggered;
        W.startPause = function () {
            this.__agvnFrom = performance.now();
            return starts.apply(this, arguments);
        };
        W.isTriggered = function () {
            return triggered.apply(this, arguments)
                || auto && !!this.pause && performance.now() - Math.max(from, this.__agvnFrom || 0) > time();
        };
    }

    function turn() {
        var W = window.Window_Message && window.Window_Message.prototype;
        if (!W || typeof W.startPause !== 'function' || typeof W.isTriggered !== 'function') return 'no';
        if (!wrapped) wrap(W);
        wrapped = true;
        auto = !auto;
        from = performance.now(); // the message on screen is read from here on
        return auto ? 'on' : 'off';
    }

    function is(scene, name) {
        return typeof window[name] === 'function' && scene instanceof window[name];
    }

    function open(name, scene) {
        var SM = window.SceneManager;
        if (typeof window[name] !== 'function' || SM.isSceneChanging() || scene.isBusy()) return 'no';
        SM.push(window[name]);
        return 'ok';
    }

    // shown again after the app's menu, or another app: the message on screen is read from here on
    document.addEventListener('visibilitychange', function () { from = performance.now(); });

    window.__agvnRead = function (key) {
        if (key === 'AGVN_AUTO') return turn();
        var scene = window.SceneManager && window.SceneManager._scene;
        if (key === 'AGVN_SAVE') {
            return is(scene, 'Scene_Map') && scene.isMenuEnabled() && !$gameMessage.isBusy() && $gameSystem.isSaveEnabled()
                ? open('Scene_Save', scene) : 'no';
        }
        return is(scene, 'Scene_Map') || is(scene, 'Scene_Title') ? open('Scene_Load', scene) : 'no';
    };
})();
