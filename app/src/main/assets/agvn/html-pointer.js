/* AGVN Player - the finger as a mouse, for RPG Maker plugins that read the pointer. Copyright (c) 2026 agvn.io - MIT
 * License. Loaded before html-compat.js (AgvnHtmlNode).
 * RPG Maker MV/MZ cancel each touch of the game's picture, so the browser sends none of the mouse events that a touch
 * brings on other pages. A plugin that learns the pointer's place from mousemove never heard of the finger: buttons
 * judged by it took no tap, and a game that counts how long the mouse has been still took none after its first 83
 * seconds (RPG Maker MV, 07/10/2026). Each touch now moves the mouse there first, as a hand does before it clicks.
 *  - The engine gets the touch it always got. What it makes of the move alone, MZ's hover, is put back: a game without
 *    such a plugin plays as before, and in MZ's windows one tap does not both pick a line and confirm it.
 *  - Yanfly's battles pick, at every frame, whoever is under a mouse at rest. A touch leaves none there, or the arrow
 *    keys could pick no one else.
 *  - MZ: a picture button is entered (onMouseEnter) as it is pressed. A card game picks its card there, so a tap played
 *    the card picked before.
 *  - MV: a picture plugin that runs an event for a click and one for a move over the same picture runs only the last of
 *    a frame, the move's. A tap is the click.
 */
(function () {
    'use strict';
    if (window.__agvnFinger) return;
    window.__agvnFinger = true;
    var hooked = false, tapped = -1;
    // marked as the browser marks the mouse events it makes of a touch: a plugin may tell a finger from a mouse by it
    var finger = window.InputDeviceCapabilities ? new InputDeviceCapabilities({ firesTouchEvents: true }) : null;

    function follow(event) {
        var T = window.TouchInput, state = T && (T._newState || T._events), touch = event.touches[0]; // MZ's, MV's
        if (!state || event.touches.length !== 1) return;
        if (!hooked) hook(T);
        var hovered = state.hovered, x = T._x, y = T._y, overX = T._mouseOverX, overY = T._mouseOverY;
        touch.target.dispatchEvent(new MouseEvent('mousemove', { bubbles: true, cancelable: true, view: window,
            clientX: touch.clientX, clientY: touch.clientY, screenX: touch.screenX, screenY: touch.screenY,
            buttons: event.type === 'touchmove' ? 1 : 0, sourceCapabilities: finger })); // a slide has its button held
        if (state.hovered && !hovered) {
            state.hovered = false;
            T._x = x;
            T._y = y;
        }
        if ('_mouseOverX' in T) {
            T._mouseOverX = overX;
            T._mouseOverY = overY;
        }
    }
    window.addEventListener('touchstart', follow, { capture: true, passive: true });
    window.addEventListener('touchmove', follow, { capture: true, passive: true });

    /** At the first touch, when every plugin has had its turn. */
    function hook(T) {
        hooked = true;
        var button = window.Sprite_Clickable && Sprite_Clickable.prototype, process = button && button.processTouch;
        if (process && T._currentState) button.processTouch = function () { // MZ
            var now = TouchInput._currentState, hovered = now.hovered;
            now.hovered = hovered || now.triggered;
            process.apply(this, arguments);
            now.hovered = hovered;
        };
        var picture = window.Sprite_Picture && Sprite_Picture.prototype, call = picture && picture.callTouch;
        if (call) picture.callTouch = function () { // MV
            var moved = TouchInput._moved;
            if (TouchInput._triggered) tapped = Graphics.frameCount;
            TouchInput._moved = moved && tapped !== Graphics.frameCount;
            call.apply(this, arguments);
            TouchInput._moved = moved;
        };
    }
})();
