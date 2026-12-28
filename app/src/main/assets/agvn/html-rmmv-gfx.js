/* AGVN Player - three fixes to how RPG Maker MV and MZ games draw on a phone's GPU.
 *
 * Adapted from GameNative (https://github.com/utkarshdalal/GameNative), file
 * app/src/main/assets/html5/shims/packs/rmmv.js as of commit 4129f19 (14/12/2026), Copyright (c) the GameNative
 * contributors, licensed under the GNU General Public License version 3. This file is under the same license
 * (AGVN Player as a whole is GPL-3.0-or-later; see COPYING and docs/agvn/LICENSES.md). Changes by agvn.io, 2026:
 * the names of the marks, the notes below, one console line when a fix takes hold, and nothing of GameNative's host.
 *
 * 1. Seam lines on the tile grid of every map on Mali GPUs. Both tilemap fragment shaders (MV's pixi-tilemap, MZ's
 *    Tilemap.Renderer) work in atlas pixels and declare no precision, so PIXI gives them "mediump". Adreno computes
 *    that as 32-bit all the same; Mali computes 16-bit floats, where 1024..2048 holds whole numbers only, so a
 *    tile's edge samples its neighbour in the atlas. Only the tilemap shaders are built "highp".
 * 2. Horizontal banding from a blur of strength 0 (OMORI's map): PIXI still runs its eight passes, and on some
 *    phone GPUs each pass rounds a little differently per row. A strength-0 blur draws the picture once instead.
 * 3. The engine's empty error banner (#ErrorPrinter) lies over the middle of the picture and takes the taps on
 *    that band; it no longer takes any. An error still shows, and MV's Retry button in it takes its own taps.
 * Loaded before the game's scripts; each fix waits for the engine's part it needs and leaves a game without that
 * part alone. None of this has run on a device of AGVN's yet (15/12/2026).
 */
(function () {
    'use strict';
    if (window.__agvnRmmvGfx) return;
    window.__agvnRmmvGfx = true;

    function said(what) {
        try { console.log('[AGVN] RPG Maker: ' + what); } catch (e) { /* no console */ }
    }

    function whenReady(fn, retries) {
        try {
            if (fn()) return;
        } catch (e) { /* tried again below */ }
        if (retries > 0) setTimeout(function () { whenReady(fn, retries - 1); }, 50);
    }

    // --- 3: the error banner takes no taps ---
    try {
        var style = document.createElement('style');
        style.textContent = '#ErrorPrinter { pointer-events: none !important; }'
            + ' #ErrorPrinter button { pointer-events: auto !important; }';
        (document.head || document.documentElement).appendChild(style);
    } catch (e) { /* a page with no head yet: the banner stays as it was */ }

    // --- 2: a blur of strength 0 is one clean pass ---
    whenReady(function () {
        if (!(window.PIXI && PIXI.filters && PIXI.filters.BlurFilter && PIXI.Filter)) return false;
        var identity = null;
        var apply = PIXI.filters.BlurFilter.prototype.apply;
        if (typeof apply !== 'function') return true;
        PIXI.filters.BlurFilter.prototype.apply = function (manager, input, output, clear) {
            if (this.blur === 0 && manager && typeof manager.applyFilter === 'function') {
                if (!identity) {
                    identity = new PIXI.Filter(undefined, 'varying vec2 vTextureCoord; uniform sampler2D uSampler;'
                        + ' void main(){ gl_FragColor = texture2D(uSampler, vTextureCoord); }');
                }
                return manager.applyFilter(identity, input, output, clear);
            }
            return apply.call(this, manager, input, output, clear);
        };
        return true;
    }, 200);

    // --- 1: the tilemap shaders are built with highp ---
    // PIXI reads settings.PRECISION_FRAGMENT as a shader is built, so it is "highp" for that call only. PIXI 5 keeps
    // programs by their source: one already built mediump would come back, so the source gets its own highp line.
    function buildHighp(fn, self, args) {
        var Program = PIXI.Program, from = Program && Program.from, before = PIXI.settings.PRECISION_FRAGMENT;
        PIXI.settings.PRECISION_FRAGMENT = 'highp';
        if (from) {
            Program.from = function (vertexSrc, fragmentSrc) {
                var a = Array.prototype.slice.call(arguments);
                if (typeof fragmentSrc === 'string' && fragmentSrc.lastIndexOf('precision', 0) !== 0) {
                    a[1] = 'precision highp float;\n' + fragmentSrc;
                }
                return from.apply(this, a);
            };
        }
        try {
            return fn.apply(self, args || []);
        } finally {
            if (from) Program.from = from;
            PIXI.settings.PRECISION_FRAGMENT = before;
        }
    }

    /** Wraps proto[method] once; the method as it was, or null when it is absent or already wrapped. */
    function withHighp(proto, method) {
        if (typeof proto[method] !== 'function' || proto.__agvnHighpTilemap) return null;
        var was = proto[method];
        proto[method] = function () { return buildHighp(was, this, arguments); };
        proto.__agvnHighpTilemap = true;
        return was;
    }

    // MZ: rmmz_core's own Tilemap.Renderer
    whenReady(function () {
        if (!window.Tilemap || !Tilemap.Renderer || !window.PIXI || !PIXI.settings) return false;
        if (Tilemap.Renderer.prototype.__agvnHighpTilemap) return true;
        withHighp(Tilemap.Renderer.prototype, '_createShader');
        try { // the renderer may have been made already: its shader alone is built again
            var r = window.Graphics && Graphics._app && Graphics._app.renderer;
            var plugin = r && r.plugins && r.plugins.rpgtilemap;
            if (plugin && plugin._shader) plugin._shader = plugin._createShader();
        } catch (e) { /* must never stop the game drawing */ }
        said('shader bản đồ (MZ) dựng với highp, tránh đường nối ô trên GPU Mali');
        return true;
    }, 300);

    // MV: pixi-tilemap builds its two shaders in onContextChange (as the renderer is made, and after a lost context)
    whenReady(function () {
        if (!window.PIXI || !PIXI.settings || !PIXI.tilemap || !PIXI.tilemap.TileRenderer) return false;
        var proto = PIXI.tilemap.TileRenderer.prototype;
        if (proto.__agvnHighpTilemap) return true;
        var was = withHighp(proto, 'onContextChange');
        said('shader bản đồ (MV) dựng với highp, tránh đường nối ô trên GPU Mali');
        try {
            var r = window.Graphics && Graphics._renderer;
            var plugin = r && r.plugins && r.plugins.tilemap;
            if (!plugin || !r.gl) return true;
            // PIXI 4 took the method as it was for its 'context' listener: a restored context must use the new one
            if (was && typeof r.off === 'function' && typeof r.on === 'function') {
                r.off('context', was, plugin);
                r.on('context', plugin.onContextChange, plugin);
            }
            // only the shaders are built again: onContextChange would also make the tile atlases anew (64 MB)
            var T = PIXI.tilemap;
            if (plugin.rectShader && T.RectTileShader) {
                var oldRect = plugin.rectShader, oldSquare = plugin.squareShader;
                buildHighp(function () {
                    plugin.rectShader = new T.RectTileShader(r.gl, plugin.maxTextures);
                    if (oldSquare && T.SquareTileShader) {
                        plugin.squareShader = new T.SquareTileShader(r.gl, plugin.maxTextures);
                    }
                });
                plugin.rectShader.indexBuffer = plugin.indexBuffer;
                if (plugin.squareShader) plugin.squareShader.indexBuffer = plugin.indexBuffer;
                try { oldRect.destroy(); } catch (e) { /* gone already */ }
                if (oldSquare && oldSquare !== plugin.squareShader) {
                    try { oldSquare.destroy(); } catch (e) { /* gone already */ }
                }
                r._activeShader = null; // a shader was bound behind PIXI's back: the next draw binds its own
                // the tiles' vertex arrays were made for the old programs: they are made again at the next draw
                if (plugin.vbs && typeof plugin.removeVb === 'function') {
                    Object.keys(plugin.vbs).forEach(function (id) {
                        try { plugin.removeVb(id); } catch (e) { /* made again anyway */ }
                    });
                }
            }
        } catch (e) { /* must never stop the game drawing */ }
        return true;
    }, 300);
})();
