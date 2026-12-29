/* AGVN Player - the sentences of a web game for "Khung đọc" (AgvnReadFrame), which shows them large, keeps the last ones,
 * copies them and reads them aloud. Copyright (c) 2026 agvn.io - MIT License. Put on every page (AgvnHtmlActivity).
 * window.AgvnLines.said(who, what) as a sentence comes up, AgvnLines.over() as its window closes. Nothing is changed in the
 * game, and a fault here never stops it.
 *   RPG Maker MV/MZ: Window_Message and Window_ScrollText (the texts that roll over the screen). The text is the one the
 *     window draws, its codes for actors and variables done; those left (colours, icons, waits) are taken out.
 *   Tyrano: its [text] tag. A page is made of several, so what stands in the message window already is said with it; the
 *     app sees that the sentence grew.
 */
(function () {
    'use strict';
    var app = window.AgvnLines;
    if (!app || window.__agvnLines) return;
    window.__agvnLines = true;

    function plain(text) {
        return String(text).replace(/\x1b(?:[A-Za-z]+(?:\[[^\]]*\]|<[^>]*>)?|[^A-Za-z])/g, '').replace(/<br\s*\/?>/gi, '\n')
            .replace(/<\/?[A-Za-z][^<>]*>/g, '').replace(/[\f\r]/g, '\n').replace(/[\x00-\x09\x0b-\x1f]/g, '');
    }

    /** {owner}[{name}] tells {f} first ({after}: afterwards), then does what it did. Again once a plugin replaced it. */
    function hear(owner, name, f, after) {
        var own = owner && owner[name];
        if (typeof own !== 'function' || own.__agvn) return;
        owner[name] = function () {
            var done;
            if (after) done = own.apply(this, arguments);
            try {
                f.apply(this, arguments);
            } catch (e) {
                console.warn('[AGVN] a sentence could not be read: ' + e);
            }
            return after ? done : own.apply(this, arguments);
        };
        owner[name].__agvn = true;
    }

    function message() {
        var all = String($gameMessage.allText()), text = this._textState && this._textState.text;
        // MZ has the speaker beside the text, plugins of MV in it: \n<Name>, and the like of \nc<Name>
        var mark = /\\n[A-Za-z0-9]{0,2}<([^>]*)>/i.exec(all);
        var who = $gameMessage.speakerName && $gameMessage.speakerName() || mark && mark[1] || '';
        if (typeof text !== 'string') text = this.convertEscapeCharacters(all);
        app.said(who && plain(this.convertEscapeCharacters(who)), plain(text));
    }

    function rolling() {
        app.said('', plain(this.convertEscapeCharacters($gameMessage.allText())));
    }

    /** What stands in Tyrano's message window, its small letters over the words left out. */
    function standing(kag) {
        var inner = kag.getMessageInnerLayer && kag.getMessageInnerLayer(), page = document.createElement('template');
        page.innerHTML = String(inner && inner.html() || '').replace(/<br\s*\/?>/gi, '\n');
        page.content.querySelectorAll('rt, rp').forEach(function (e) { e.remove(); });
        return page.content.textContent;
    }

    function tag(pm) {
        var kag = this.kag, stat = kag.stat, area = stat.chara_ptext && document.getElementsByClassName(stat.chara_ptext)[0];
        if (stat.is_script === true || stat.is_html === true) return; // no text: a script, or a piece of a page
        app.said(area ? area.textContent : '', standing(kag) + pm.val);
    }

    // the engine's and the plugins' scripts come after this one, Tyrano's plugins as late as the game's first scene
    setInterval(function () {
        if (window.SceneManager && window.SceneManager._scene && window.$gameMessage && window.Window_Message) {
            hear(window.Window_Message.prototype, 'startMessage', message, true);
            hear(window.Window_Message.prototype, 'terminateMessage', function () { app.over(); });
            hear(window.Window_ScrollText && window.Window_ScrollText.prototype, 'startMessage', rolling, true);
            hear(window.Window_ScrollText && window.Window_ScrollText.prototype, 'terminateMessage', function () { app.over(); });
        }
        var tags = window.TYRANO && window.TYRANO.kag && window.TYRANO.kag.ftag && window.TYRANO.kag.ftag.master_tag;
        if (tags && tags.text) hear(tags.text, 'start', tag);
    }, 500);
})();
