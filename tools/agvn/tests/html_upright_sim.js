/* "Xoay dọc" asks a page how wide its picture is for its height (AgvnHtmlKeys.PICTURE).
   Copyright (c) 2026 agvn.io - MIT License. Run: node tools/agvn/tests/html_upright_sim.js */
const fs = require('fs'), path = require('path'), vm = require('vm'), assert = require('assert');
const java = fs.readFileSync(path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'java', 'com', 'winlator', 'cmod',
  'agvn', 'AgvnHtmlKeys.java'), 'utf8');
const decl = /static final String PICTURE = ([\s\S]*?);\n/.exec(java)[1];
const script = JSON.parse('"' + decl.match(/"((?:[^"\\]|\\.)*)"/g).map(q => q.slice(1, -1)).join('') + '"');

// a page with these canvases {width, height}, in a window of that size
function shape(canvases, globals, innerWidth, innerHeight) {
  const ctx = Object.assign({ innerWidth: innerWidth || 2400, innerHeight: innerHeight || 1080, Math,
    document: { getElementsByTagName: () => canvases } }, globals);
  ctx.window = ctx;
  vm.createContext(ctx);
  return vm.runInContext(script, ctx);
}
const near = (got, want, what) => assert(Math.abs(got - want) < 0.001, what + ': ' + got);
const canvas = (width, height) => ({ width, height });

// RPG Maker MV before its Graphics.initialize, then after it, with a larger canvas of a plugin beside the game's
const G = Object.defineProperties(function Graphics() {}, {
  width: { get() { return this._width; } }, height: { get() { return this._height; } } });
assert.strictEqual(shape([], { Graphics: G }), 0, 'still loading');
G._width = 816; G._height = 624;
near(shape([canvas(816, 624), canvas(2400, 1080)], { Graphics: G }), 816 / 624, 'RPG Maker MV');
near(shape([], { Graphics: { width: 1280, height: 720 } }), 1280 / 720, 'RPG Maker MZ');

// Tyrano writes its size as words in Config.tjs; its page has no canvas
near(shape([], { TYRANO: { kag: { config: { scWidth: '1280', scHeight: '720' } } } }), 1280 / 720, 'Tyrano');
assert.strictEqual(shape([], { TYRANO: { kag: { config: {} } } }), 0, 'Tyrano before its settings are read');
assert.strictEqual(shape([], { TYRANO: {} }), 0);

// other pages: the largest canvas
near(shape([canvas(320, 320), canvas(1024, 768)]), 4 / 3, 'the largest canvas');
assert.strictEqual(shape([]), 0, 'no canvas');
assert.strictEqual(shape([canvas(300, 150)]), 0, 'a canvas nobody drew on yet');
assert.strictEqual(shape([canvas(2400, 1080)]), 0, 'a canvas as the window is fits any window');
assert.strictEqual(shape([canvas(1200, 540)]), 0, 'and one half as large');
assert.strictEqual(shape([canvas(1080, 607)], {}, 1080, 607), 0, 'and so in the window it gets upright');
assert.strictEqual(shape([canvas(1920, 100)]), 0, 'a strip is no game');
console.log('AgvnHtmlKeys.PICTURE: all cases passed');
