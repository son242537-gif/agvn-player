/* AGVN Player - whether a page writes in black on nothing (AgvnHtmlPaper). Copyright (c) 2026 agvn.io - MIT License.
 * A page that names no background is white paper on a PC, and black behind a game here: its words could not be seen. True
 * only with such words on the screen: no colour, picture or canvas behind them, their own colour close to black. */
(function () {
    'use strict';
    var words = document.body && document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT), range = document.createRange();
    for (var node, seen = 0; words && (node = words.nextNode()) && seen < 300;) {
        if (!node.data.trim()) continue;
        seen++;
        var style = getComputedStyle(node.parentNode), ink = style.color.match(/[\d.]+/g).map(Number);
        if (ink[3] === 0 || Math.max(ink[0], ink[1], ink[2]) > 90) continue;
        range.selectNodeContents(node);
        var box = range.getClientRects()[0];
        var under = box ? document.elementsFromPoint(box.left + box.width / 2, box.top + box.height / 2) : [];
        // under is empty for words off the screen, and starts with something else for covered or hidden ones
        if (under.length && node.parentNode.contains(under[0]) && !under.some(filled)) return true;
    }
    return false;

    function filled(e) {
        var style = getComputedStyle(e);
        return /^(IMG|CANVAS|VIDEO|IFRAME|svg|BUTTON|INPUT|SELECT|TEXTAREA)$/i.test(e.nodeName) || style.backgroundImage !== 'none'
            || !/^(transparent|rgba\(.*, 0\))$/.test(style.backgroundColor);
    }
})()
