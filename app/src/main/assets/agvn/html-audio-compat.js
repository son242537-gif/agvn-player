/* AGVN Player - Web Audio names browsers have dropped, for page games written when they were there. Copyright (c)
 * 2026 agvn.io - MIT License. Loaded before html-compat.js and before the game's own scripts.
 * Old Construct 2 and NW.js games still call AudioListener.setVelocity and PannerNode.setVelocity (Doppler, removed
 * from Chromium with nothing in their place), noteOn / noteOff / noteGrainOn, and createGainNode / createDelayNode /
 * createJavaScriptNode. In today's WebView each is a TypeError; a game that calls one on every sound update (as
 * c2runtime.js does with listener.setVelocity) stops its loop there. The idea is GameNative's, which found it in
 * those games (web-audio-compat.js, GPL-3.0; read 15/12/2026); this file is written anew from the Web Audio API.
 * Only names that are missing are added: a browser that still has one keeps its own.
 */
(function () {
    'use strict';
    if (window.__agvnAudioCompat) return;
    window.__agvnAudioCompat = true;

    function add(ctor, name, fn) {
        try {
            if (typeof ctor === 'function' && ctor.prototype && typeof ctor.prototype[name] !== 'function') {
                ctor.prototype[name] = fn;
            }
        } catch (e) { /* a frozen prototype: the game gets the browser's own error, as before */ }
    }

    function alias(ctor, old, now) {
        add(ctor, old, function () {
            return typeof this[now] === 'function' ? this[now].apply(this, arguments) : undefined;
        });
    }

    var nothing = function () {};
    add(window.AudioListener, 'setVelocity', nothing);
    add(window.PannerNode, 'setVelocity', nothing);
    add(window.AudioListener, 'dopplerFactorChanged', nothing);

    [window.AudioBufferSourceNode, window.OscillatorNode, window.ConstantSourceNode].forEach(function (node) {
        alias(node, 'noteOn', 'start');
        alias(node, 'noteOff', 'stop');
    });
    // noteGrainOn(when, offset, duration) is start(when, offset, duration)
    alias(window.AudioBufferSourceNode, 'noteGrainOn', 'start');

    [window.BaseAudioContext, window.AudioContext, window.webkitAudioContext, window.OfflineAudioContext]
        .forEach(function (ctx) {
            alias(ctx, 'createGainNode', 'createGain');
            alias(ctx, 'createDelayNode', 'createDelay');
            alias(ctx, 'createJavaScriptNode', 'createScriptProcessor');
        });

    // setTargetValueAtTime became setTargetAtTime
    alias(window.AudioParam, 'setTargetValueAtTime', 'setTargetAtTime');
})();
