/* AGVN Player - "Tua nhanh" for RPG Maker MV/MZ: while the player holds or locks the key, the game's scene moves
 * several steps for each picture drawn. Copyright (c) 2026 agvn.io - MIT License. Loaded before html-compat.js
 * (AgvnHtmlNode). The app calls window.__agvnFast(2, 3 or 4) as it goes on and window.__agvnFast(1) as it ends
 * (AgvnHtmlHost).
 * SceneManager.updateScene is wrapped at the first call, when every plugin has had its turn at it: after the
 * engine's own step it reads the input, changes scene and steps again, as the engine's loop does for each of its
 * steps (MV's updateMain, MZ's update). The clock is left alone, so sound, play time and movies keep their speed.
 * A phone too slow for all the steps leaves some out, never the first one more: MV makes up for lost time with yet
 * more steps, and a game whose step takes 6 ms showed 4 pictures a second at 3 steps. False when the page has no RPG
 * Maker engine.
 */
(function () {
    'use strict';
    if (window.__agvnFast) return;
    var MOST = 4, TIME = 12; // ms a frame's steps may have taken for one more, of the 16.7 it has
    window.__agvnFast = function (speed) {
        var SM = window.SceneManager;
        if (!SM || typeof SM.updateScene !== 'function') return false;
        var state = SM.__agvnFastState;
        if (!state) {
            var update = SM.updateScene;
            state = SM.__agvnFastState = { speed: 1 };
            SM.updateScene = function () {
                var from = performance.now();
                update.apply(this, arguments);
                for (var i = 1; i < state.speed && !this._stopped && (i === 1 || performance.now() - from < TIME); i++) {
                    if (typeof this.updateInputData === 'function') this.updateInputData();
                    if (typeof this.changeScene === 'function') this.changeScene();
                    update.apply(this, arguments);
                }
            };
        }
        state.speed = Math.max(1, Math.min(MOST, Math.floor(Number(speed)) || 1));
        return true;
    };
})();
