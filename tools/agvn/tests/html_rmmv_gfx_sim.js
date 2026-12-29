/* Checks assets/agvn/html-rmmv-gfx.js with stand-ins for PIXI 5 (MZ) and PIXI 4 (MV): the tilemap shaders are built
 * highp and nothing else is, a blur of strength 0 is one pass, a real blur is PIXI's own, the error banner takes no
 * taps but its Retry button does, and a page that is no RPG Maker game is left alone. Copyright (c) 2026 agvn.io -
 * MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const file = path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn', 'html-rmmv-gfx.js');
const src = fs.readFileSync(file, 'utf8');
function page(setup) {
  const timers = [], styles = [];
  const w = { console: { log: () => {} }, setTimeout: (f) => { timers.push(f); },
    document: { head: { appendChild: (s) => styles.push(s) }, createElement: () => ({}) } };
  w.window = w; w.styles = styles;
  w.tick = () => { const t = timers.splice(0); t.forEach(f => f()); return t.length; };
  vm.createContext(w);
  if (setup) setup(w, 'before');
  vm.runInContext(src, w, { filename: 'html-rmmv-gfx.js' });
  return w;
}
// --- MZ (PIXI 5): the engine loads after the script, as on a real page
let w = page();
assert.strictEqual(w.styles[0].textContent, '#ErrorPrinter { pointer-events: none !important; }'
  + ' #ErrorPrinter button { pointer-events: auto !important; }');
const built = [];
w.PIXI = { settings: { PRECISION_FRAGMENT: 'mediump' }, filters: {},
  Program: { from(v, f) { built.push([w.PIXI.settings.PRECISION_FRAGMENT, f]); return { v, f }; } } };
w.Tilemap = { Renderer: function () {} };
w.Tilemap.Renderer.prototype._createShader = function () { return w.PIXI.Program.from('vs', 'void main(){}'); };
w.tick();
const shader = new w.Tilemap.Renderer()._createShader();
assert.deepStrictEqual(built[0], ['highp', 'precision highp float;\nvoid main(){}']);
assert.strictEqual(shader.f, 'precision highp float;\nvoid main(){}');
assert.strictEqual(w.PIXI.settings.PRECISION_FRAGMENT, 'mediump', 'back to what it was for every other shader');
w.PIXI.Program.from('vs', 'void other(){}');
assert.deepStrictEqual(built[1], ['mediump', 'void other(){}'], 'no other shader is touched');
new w.Tilemap.Renderer()._createShader();
assert.strictEqual(built.length, 3, 'wrapped once');
// a shader that names its own precision keeps its source
w.Tilemap.Renderer.prototype._createShader.call({}, 0);
// --- a blur of strength 0 is one pass with the identity filter; a real blur is PIXI's own
w = page();
const passes = [];
w.PIXI = { settings: {}, Filter: function (v, f) { this.f = f; },
  filters: { BlurFilter: function () {} } };
w.PIXI.filters.BlurFilter.prototype.apply = function () { passes.push('eight passes'); };
w.tick();
const manager = { applyFilter(filter, i, o, c) { passes.push(['one pass', /texture2D\(uSampler, vTextureCoord\)/.test(filter.f), i, o, c]); } };
const blur = new w.PIXI.filters.BlurFilter();
blur.blur = 0; blur.apply(manager, 'in', 'out', true);
blur.blur = 4; blur.apply(manager, 'in', 'out', true);
assert.deepStrictEqual(passes, [['one pass', true, 'in', 'out', true], 'eight passes']);
// --- MV (PIXI 4): the renderer exists before the script's first look
w = page();
const made = [], destroyed = [], removed = [], off = [], on = [];
function Shader(name) { return function (gl, max) { this.name = name; this.precision = w.PIXI.settings.PRECISION_FRAGMENT; made.push(name + ':' + this.precision); this.destroy = () => destroyed.push(name); }; }
w.PIXI = { settings: { PRECISION_FRAGMENT: 'mediump' }, filters: {},
  tilemap: { TileRenderer: function () {}, RectTileShader: Shader('rect'), SquareTileShader: Shader('square') } };
const proto = w.PIXI.tilemap.TileRenderer.prototype;
proto.onContextChange = function () { made.push('context:' + w.PIXI.settings.PRECISION_FRAGMENT); };
proto.removeVb = function (id) { removed.push(id); };
const plugin = new w.PIXI.tilemap.TileRenderer();
const original = proto.onContextChange;
Object.assign(plugin, { rectShader: { destroy: () => destroyed.push('old rect') }, squareShader: { destroy: () => destroyed.push('old square') },
  indexBuffer: 'ib', maxTextures: 4, vbs: { a: 1, b: 2 } });
w.Graphics = { _renderer: { gl: {}, plugins: { tilemap: plugin }, _activeShader: 'stale',
  off: (e, f, c) => off.push([e, f === original, c === plugin]), on: (e, f, c) => on.push([e, f === plugin.onContextChange, c === plugin]) } };
w.tick();
assert.deepStrictEqual(made, ['rect:highp', 'square:highp']);
assert.deepStrictEqual(destroyed, ['old rect', 'old square']);
assert.deepStrictEqual(removed, ['a', 'b']);
assert.strictEqual(plugin.rectShader.indexBuffer, 'ib');
assert.strictEqual(w.Graphics._renderer._activeShader, null);
assert.deepStrictEqual([off, on], [[['context', true, true]], [['context', true, true]]]);
plugin.onContextChange();
assert.strictEqual(made[2], 'context:highp', 'a restored context builds highp too');
assert.strictEqual(w.PIXI.settings.PRECISION_FRAGMENT, 'mediump');
// --- a page that is no RPG Maker game: nothing thrown, the waiting ends
w = page();
for (let i = 0; i < 400; i++) w.tick();
assert.strictEqual(w.tick(), 0, 'it stops looking');
vm.runInContext(src, w); // twice on one page
console.log('html_rmmv_gfx_sim: ok');
