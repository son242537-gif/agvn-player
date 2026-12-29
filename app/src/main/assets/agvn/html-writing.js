/* AGVN Player - how the message window of an RPG Maker MV/MZ game writes, as its player chose (AgvnHtmlWriting). Copyright
 * (c) 2026 agvn.io - MIT License. The app sets window.__agvnWriting = {wrap, size, font} first, and only then is this here.
 *  wrap  a word that would run over the edge of the window goes to the next line, and a line past the last one to the next
 *        page, as one written there does. The rest of a line cut so goes on with the next one when that begins with a
 *        small letter: a sentence its translator had broken by hand for another width.
 *  size  letters 4 px larger in the window, its lines as high as before; brings wrap along, since lines grow.
 *        Neither in a game that breaks lines by itself (a plugin's word wrap), which only has the third.
 *  font  the phone's own font instead of the game's, which may lack letters of Vietnamese.
 * Only the message window: a description or a choice has one place and no next page. The engine's own functions are asked
 * for each letter, so what plugins changed stays; a fault here never stops the game.
 */
(function () {
    'use strict';
    var want = window.__agvnWriting, LARGER = 4, FONT = 'sans-serif';
    if (!want || typeof document.addEventListener !== 'function') return;
    // a code in a text (colour, icon, wait): MV and MZ take them so, after convertEscapeCharacters
    var CODE = /\x1b(?:[$.|^!><{}\\]|([A-Z]+)(?:\[([^\]]*)\]|<[^>]*>)?)/gi;

    document.addEventListener('load', function () { // a script has run: once the engine is there, before it starts
        var SM = window.SceneManager, run = SM && SM.run;
        if (typeof run !== 'function' || SM.__agvnWriting) return;
        SM.__agvnWriting = true; // on SceneManager: html-compat.js puts a function of its own over this one
        SM.run = function () {
            try { write(); } catch (e) { console.warn('[AGVN] the writing stays as the game has it: ' + e); }
            return run.apply(this, arguments);
        };
    }, true);

    function write() {
        var Message = window.Window_Message && window.Window_Message.prototype;
        if (!Message) return;
        if (want.font) phoneFont();
        if (wraps(Message)) return;
        if (want.size) larger(Message);
        if (want.wrap || want.size) wrap(Message);
    }

    /** True for a game that breaks its lines by itself: a function of its message window says so. */
    function wraps(Message) {
        for (var name in Message) if (/word_?wrap|wrap_?(text|word|line)|auto_?(line_?)?break/i.test(name)) return true;
        return false;
    }

    function phoneFont() {
        var System = window.Game_System && window.Game_System.prototype;
        Object.getOwnPropertyNames(window).forEach(function (name) { // MV: a plugin gives single windows a font of their own
            var proto = /^Window_/.test(name) && window[name] && window[name].prototype;
            if (proto && Object.prototype.hasOwnProperty.call(proto, 'standardFontFace')) proto.standardFontFace = function () { return FONT; };
        });
        if (System && typeof System.mainFontFace === 'function') System.mainFontFace = function () { return FONT; }; // MZ
    }

    function larger(Message) {
        var reset = Message.resetFontSettings, height = Message.calcTextHeight;
        Message.resetFontSettings = function () {
            reset.apply(this, arguments);
            this.contents.fontSize += LARGER;
        };
        Message.calcTextHeight = function (state, all) { // four lines still fit in the window
            var h = height.apply(this, arguments);
            return all ? h : h - LARGER;
        };
    }

    function wrap(Message) {
        var process = Message.processCharacter;
        Message.processCharacter = function (state) {
            try { cut(this, state); } catch (e) { /* the letter goes where the engine puts it */ }
            return process.apply(this, arguments);
        };
    }

    function visible(win, text) {
        var icons = 0, icon = window.ImageManager && window.ImageManager.iconWidth || window.Window_Base._iconWidth || 32;
        text = text.replace(CODE, function (all, name) { if (name && name.toUpperCase() === 'I') icons++; return ''; });
        return (text ? win.textWidth(text) : 0) + icons * (icon + 4);
    }

    function small(c) { return c === c.toLowerCase() && c !== c.toUpperCase(); }

    /** Before the engine takes the letter at {state.index}: a break in its place when it, or the word after it, is too long. */
    function cut(win, state) {
        var text = state.text, at = state.index, c = text[at], from = state.startX !== undefined ? state.startX : state.left;
        if (state.drawing === false || state.rtl || typeof text !== 'string') return; // MZ measures, or writes to the left
        if (c === '\n') { // after a cut line
            if (state.__agvnCut && small(text.slice(at + 1).replace(CODE, '').charAt(0))) {
                state.text = text.slice(0, at) + ' ' + text.slice(at + 1);
                c = ' ';
            } else {
                state.__agvnCut = false;
                return;
            }
        }
        if (c < ' ') return; // a code
        var x = state.x + (state.buffer ? win.textWidth(state.buffer) : 0), end = win.contents.width, rest = state.text.slice(at);
        if (x <= from) return; // nothing on this line yet
        if (c === ' ') {
            var word = /^( +)((?:\x1b(?:[^A-Za-z]|[A-Za-z]+(?:\[[^\]]*\]|<[^>]*>)?)|[^ \n\f\x1b])*)/.exec(rest), wide = visible(win, word[2]);
            if (!wide || x + visible(win, word[1]) + wide <= end || from + wide > end) return;
            state.text = state.text.slice(0, at) + '\n' + rest.slice(word[1].length);
        } else {
            if (x + win.textWidth(c) <= end) return;
            state.text = state.text.slice(0, at) + '\n' + rest;
        }
        state.__agvnCut = true;
    }
})();
