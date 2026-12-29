/* Sample games that fail on purpose, and what the app hears of it in window.__agvnFatal (AgvnHtmlStop shows its bar for
 * it): RPG Maker's missing files with the engine's own Retry (html-compat.js), and page games with no error screen
 * (html-stop.js on html-frame.js). A game that goes on after an error is never told. Copyright (c) 2026 agvn.io -
 * MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const read = n => fs.readFileSync(path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn', n), 'utf8');

// ---- RPG Maker: the engine prints its error, and Retry takes it back
function engine(name, graphics) {
  const listeners = {};
  const ctx = {
    console: { warn: () => {}, error: () => {}, log: () => {} }, document: { title: 't' },
    setInterval: () => 0, clearInterval: () => {}, setTimeout: () => 0,
    localStorage: { getItem: () => null, setItem: () => {}, removeItem: () => {} },
    addEventListener: (n, f) => { listeners[n] = f; },
  };
  ctx.window = ctx;
  vm.createContext(ctx);
  vm.runInContext(read('html-compat.js'), ctx);
  ctx.Utils = { RPGMAKER_NAME: name };
  ctx.Graphics = graphics;
  ctx.SceneManager = { _scene: {}, catchException(e) { if (e[0] === 'LoadError') graphics.printError('Failed to load', e[1]); } };
  listeners.load();
  return ctx;
}
const mvGraphics = () => ({ shown: '',
  printLoadingError(url) { if (!this._errorShowed) this.shown = url; },
  eraseLoadingError() { if (!this._errorShowed) this.shown = ''; },
  printError(name, message) { this._errorShowed = true; this.shown = message; } });

let game = engine('MV', mvGraphics());
game.Graphics.printLoadingError('img/pictures/a.png');
assert.strictEqual(game.__agvnFatal, 'Failed to load: img/pictures/a.png');
game.Graphics.eraseLoadingError(); // its Retry button
assert.strictEqual(game.Graphics.shown, '', 'the engine still erases its message');
assert.strictEqual(game.__agvnFatal, '', 'and the game goes on: no stop any more');
game.Graphics.printLoadingError('data/Map002.json');
assert.strictEqual(game.__agvnFatal, 'Failed to load: data/Map002.json', 'a later stop is told again');
game = engine('MV', mvGraphics());
game.Graphics.printError('TypeError', 'x is not defined');
game.Graphics.eraseLoadingError(); // MV leaves a script's error where it is
assert.strictEqual(game.__agvnFatal, 'TypeError: x is not defined');

game = engine('MZ', { shown: '', printError(name, url) { this.shown = url; }, eraseError() { this.shown = ''; } });
game.SceneManager.catchException(vm.runInContext("['LoadError', 'data/Map001.json', function () { return 1; }]", game));
assert.strictEqual(game.__agvnFatal, 'Failed to load: data/Map001.json', 'the file, as MV says it');
game.Graphics.eraseError();
assert.strictEqual(game.__agvnFatal, '');

// ---- a game of plain pages: 2 s between two looks
function page(elements, text) {
  let look = null, loop = [], files = 1;
  const listeners = {}, body = { innerText: text || '' };
  const box = e => Object.assign(e, { // the element itself: which one it is counts for a canvas
    getBoundingClientRect: () => ({ left: 0, top: 0, right: e.w || 0, bottom: e.h || 0, width: e.w || 0, height: e.h || 0 }) });
  function HTMLCanvasElement() {}
  HTMLCanvasElement.prototype.getContext = kind => kind === '2d' ? { kind } : null; // null: a kind the phone has not
  HTMLCanvasElement.prototype.transferControlToOffscreen = () => ({});
  const ctx = {
    console: { error: () => {} }, Map, WeakSet, HTMLCanvasElement, innerWidth: 800, innerHeight: 400, location: { origin: 'https://g1.agvn.game' },
    document: { readyState: 'complete', visibilityState: 'visible', body,
      getElementsByTagName: () => [{ tagName: 'BODY', w: 800, h: 0 }].concat(elements).map(box) },
    getComputedStyle: e => ({ backgroundImage: e.background || 'none' }),
    performance: { getEntriesByType: () => ({ length: files }) },
    setInterval: f => { look = f; return 7; }, clearInterval: () => { look = null; }, setTimeout: () => 0,
    requestAnimationFrame: f => { loop.push(f); return loop.length; }, cancelAnimationFrame: () => {},
    addEventListener: (n, f) => { listeners[n] = f; },
    reportError: e => listeners.error({ error: e, message: 'Uncaught ' + e, filename: 'https://g1.agvn.game/js/loop.js', lineno: 9 }),
  };
  ctx.window = ctx;
  vm.createContext(ctx);
  vm.runInContext(read('html-frame.js'), ctx);
  vm.runInContext(read('html-stop.js'), ctx);
  return { ctx, elements, body,
    fail: error => listeners.error({ error, message: 'Uncaught ' + error, filename: 'https://g1.agvn.game/js/main.js', lineno: 3 }),
    reject: reason => listeners.unhandledrejection({ reason }),
    lost: src => listeners.error({ target: { tagName: 'SCRIPT', src } }),
    asks: (method, kind) => HTMLCanvasElement.prototype[method].call(elements[0], kind), // of its canvas, as a game does
    frame: () => loop.splice(0).forEach(f => f(0)),
    arrives: () => files++,
    watched: () => look !== null,
    wait: seconds => { for (let s = 2; s <= seconds; s += 2) if (look) look(); return ctx.__agvnFatal || ''; } };
}
const canvas = { tagName: 'CANVAS', w: 800, h: 400 }, root = { tagName: 'DIV', w: 800, h: 400 };
const bad = new TypeError('process.mainModule is undefined');
const told = 'TypeError: process.mainModule is undefined (main.js:3)';

let p = page([root]);
p.fail(bad);
p.fail(new Error('a later one'));
assert.strictEqual(p.wait(14), '', 'an empty window is given time');
assert.strictEqual(p.wait(2), told, 'then it is a stop, told by the error that came first');
p.elements.push({ tagName: 'IMG', w: 100, h: 100 });
assert.strictEqual(p.wait(2), '', 'a picture came after all: taken back');

p = page([root]);
p.reject(new Error('Cannot find module x'));
assert.strictEqual(p.wait(16), 'Error: Cannot find module x');
p = page([root]);
p.lost('https://g1.agvn.game/js/app.js');
assert.strictEqual(p.wait(16), 'Failed to load: js/app.js', 'a script of the game that is not there');
p = page([root]);
p.lost('https://stats.example.com/count.js');
assert.strictEqual(p.watched(), false, 'a counter of another site is no error of the game');

// games that go on, or may: never told
for (const [what, elements, text] of [
  ['text', [root], 'Bắt đầu'], ['a picture', [{ tagName: 'IMG', w: 300, h: 200 }]],
  ['a background', [{ tagName: 'DIV', w: 800, h: 400, background: 'url(a.png)' }]],
  ['a game in a frame', [{ tagName: 'IFRAME', w: 800, h: 400 }]], ['its own element', [{ tagName: 'game-root', w: 800, h: 400 }]],
  ['a loading picture behind a canvas', [{ tagName: 'CANVAS', w: 800, h: 400, background: 'url(load.png)' }]],
  ['a still canvas', [canvas]], ['a canvas a worker draws', [canvas]]]) {
  p = page(elements, text);
  if (/still/.test(what)) assert.strictEqual(p.asks('getContext', '2d').kind, '2d', 'the game gets its context');
  if (/worker/.test(what)) p.asks('transferControlToOffscreen');
  p.fail(bad);
  assert.strictEqual(p.wait(60), '', what + ' on the screen');
}
p = page([root]);
p.fail(bad);
for (let i = 0; i < 20; i++) { p.arrives(); assert.strictEqual(p.wait(2), '', 'files still come in'); }
p = page([root]);
p.ctx.document.visibilityState = 'hidden';
p.fail(bad);
assert.strictEqual(p.wait(60), '', 'not while the game is in the background');
p = page([canvas]);
assert.strictEqual(p.watched(), false, 'a game without an error is not looked at');

// a canvas of the page's markup whose script failed before it asked for a context: as blank as an empty window
p = page([canvas]);
p.fail(bad);
assert.strictEqual(p.wait(14), '');
assert.strictEqual(p.wait(2), told, 'a canvas nobody draws on is nothing to see');
p.asks('getContext', '2d');
assert.strictEqual(p.wait(2), '', 'it is drawn on after all: taken back');
p = page([canvas]);
assert.strictEqual(p.asks('getContext', 'webgl2'), null);
p.fail(bad);
assert.strictEqual(p.wait(16), told, 'nor is one the phone gave no context for');

// a canvas game: stopped when its own loop ends in the error, not when it goes on after one
p = page([canvas]);
p.asks('getContext', '2d');
vm.runInContext('requestAnimationFrame(function draw() { requestAnimationFrame(draw); if (bad) throw new Error("one enemy"); })',
  Object.assign(p.ctx, { bad: true }));
for (let i = 0; i < 40; i++) { p.frame(); assert.strictEqual(p.wait(2), '', 'the next frame is asked for before the error'); }
p = page([canvas]);
p.asks('getContext', '2d');
p.fail(new Error('an old one'));
vm.runInContext('var n = 0; requestAnimationFrame(function draw() { if (++n === 5) null.hp; requestAnimationFrame(draw); })', p.ctx);
for (let i = 0; i < 4; i++) { p.frame(); assert.strictEqual(p.wait(2), ''); }
p.frame();
assert.ok(/^TypeError: .*null.* \(loop\.js:9\)$/.test(p.wait(16)), 'the error its loop ended in: ' + p.ctx.__agvnFatal);
vm.runInContext('requestAnimationFrame(function () {})', p.ctx); // a tap started it again
p.frame();
assert.strictEqual(p.wait(2), '');

// RPG Maker says it itself, and another script's word stays
p = page([canvas]);
p.ctx.Utils = { RPGMAKER_NAME: 'MZ' };
p.fail(bad);
assert.strictEqual(p.wait(60), '');
assert.strictEqual(p.watched(), false);
p = page([root]);
p.ctx.__agvnFatal = 'the graphics memory is gone';
p.fail(bad);
assert.strictEqual(p.wait(60), 'the graphics memory is gone');
console.log('html_stop_sim: ok');
