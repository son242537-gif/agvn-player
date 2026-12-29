/* AGVN Player - a page made for a window of a PC, laid out in that window and shown smaller. Copyright (c) 2026 agvn.io -
 * MIT License. For a page that says nothing of its width, of a game that names its window's size (AgvnHtmlPcWindow sets
 * __agvnPcWindow = [width, height]). WebView lays such a page out as wide as the screen in its own units, about
 * 1000 x 460, and what was placed by hand in 1280 x 720 lies over itself or runs off the edge. The page gets a viewport
 * at least that wide and that high, in the shape of the screen, and the scale that makes it fit: 1565 wide at 0.6415 on
 * a POCO F8 Pro, as such games were given one by one (27/11/2026).
 */
(function () {
    'use strict';
    var size = window.__agvnPcWindow;
    if (!size || window.__agvnFit || window.top !== window) return;
    var meta = document.createElement('meta');
    meta.name = 'viewport';

    /** For a screen of w x h, in CSS px; the app calls it again when the page's place changes ("Xoay dọc"). */
    window.__agvnFit = function (w, h) {
        if (!(w > 0 && h > 0)) return;
        var width = Math.ceil(Math.max(size[0], size[1] * w / h)), scale = (w / width).toFixed(4);
        var content = 'width=' + width + ', initial-scale=' + scale + ', minimum-scale=' + scale + ', maximum-scale=' + scale;
        if (meta.content !== content) meta.content = content;
    };
    window.__agvnFit(window.screen.width, window.screen.height);
    (document.head || document.documentElement).appendChild(meta);

    // the last viewport counts: the page's own that says a width is left alone, one that does not gives way
    document.addEventListener('DOMContentLoaded', function () {
        var own = Array.prototype.filter.call(document.querySelectorAll('meta[name="viewport" i]'), function (m) { return m !== meta; });
        var sized = own.filter(function (m) { return /\b(width|initial-scale)\s*=/i.test(m.content); });
        if (sized.length) {
            window.__agvnFit = function () {};
            meta.content = sized[sized.length - 1].content;
        } else if (own.length) {
            document.head.appendChild(meta);
        }
    });
})();
