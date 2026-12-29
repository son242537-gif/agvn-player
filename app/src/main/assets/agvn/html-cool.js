/* AGVN Player - "30 FPS, mát máy" for a web game (AgvnLightCool). Copyright (c) 2026 agvn.io - MIT License.
 * Loaded only when the player switches it on: window.__agvnCool(true) and (false). The page is then called for 30 frames
 * a second in place of 60 (html-frame.js), which halves what the GPU has to draw. Only for an engine that goes by the
 * clock and so keeps its speed: RPG Maker MZ and MV step their scene twice for such a frame. The first versions of MV
 * step once a frame and would run at half their speed, as would a game whose plugin brought a loop of its own: the steps
 * are counted, and after 2 s with too few of them the page has its 60 frames back. Not for Tyrano, whose page has no
 * loop: it draws when something changes.
 * The answer: "yes"; "no" for a game that cannot; "" while its engine is not there yet: the app asks again.
 */
(function () {
    'use strict';
    if (window.__agvnCool) return;
    var FPS = 30, ENOUGH = 60; // frames looked at
    var on = false, refused = false, wrapped = false, steps = 0, frames = 0, inFrame = 0;

    function pace() {
        if (window.__agvnFrame && window.__agvnFrame.pace) window.__agvnFrame.pace(on ? FPS : 0);
    }

    function wrap(SM, mz) {
        wrapped = true;
        var step = SM.updateScene, turn = mz ? 'determineRepeatNumber' : 'updateMain', frame = SM[turn];
        SM.updateScene = function () {
            steps++;
            inFrame++;
            return step.apply(this, arguments);
        };
        SM[turn] = function () { // once a frame
            var G = window.Graphics, before = G.frameCount;
            inFrame = 0;
            var r = frame.apply(this, arguments);
            if (!on) return r;
            if (!mz && G.frameCount === before + 1) { // MV has drawn
                G.frameCount += Math.max(0, inFrame - 1); // the play time, which it counts in frames drawn
                // a picture that took 15 ms has it leave the next one out, to be in time for 60: here there is time
                if (G._skipCount > 0) G._skipCount--;
            }
            if (++frames === ENOUGH && steps < 1.5 * ENOUGH) {
                console.warn('[AGVN] 30 FPS: this game steps once a frame and would be slow, back to 60');
                refused = true;
                on = false;
                pace();
            }
            return r;
        };
    }

    function can() {
        var SM = window.SceneManager, name = window.Utils && window.Utils.RPGMAKER_NAME;
        if (refused) return 'no';
        if (!name || !SM || typeof SM.updateScene !== 'function') return '';
        var mz = name === 'MZ';
        if (typeof SM[mz ? 'determineRepeatNumber' : '_accumulator'] !== (mz ? 'function' : 'number')) return 'no';
        if (!wrapped) wrap(SM, mz);
        return 'yes';
    }

    window.__agvnCool = function (wanted) {
        var answer = can();
        if (wanted && !on) steps = frames = 0;
        on = !!wanted && answer === 'yes';
        pace();
        return answer;
    };
})();
