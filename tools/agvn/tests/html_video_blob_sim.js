/* A video WebGL refuses as cross-origin, uploaded as PIXI's VideoBaseTexture does, around assets/agvn/html-compat.js
   (23): it is read again by XHR and played from a blob: URL. Copyright (c) 2026 agvn.io - MIT License.
   Run: node tools/agvn/tests/html_video_blob_sim.js */
const fs = require('fs'), vm = require('vm'), assert = require('assert');
const src = fs.readFileSync(require('path').join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn',
  'html-compat.js'), 'utf8');

const warned = [], errors = [], revoked = [], requests = [];
function Gl() {}
Gl.prototype.getParameter = () => 8192;
Gl.prototype.texImage2D = function () {
  const a = Array.prototype.slice.call(arguments), source = a[5];
  if (source && source.tainted) { const e = new Error('The video element contains cross-origin data'); e.name = 'SecurityError'; throw e; }
  this.calls.push(['image'].concat(a));
};
Gl.prototype.texSubImage2D = function () {
  const a = Array.prototype.slice.call(arguments), source = a[6];
  if (source && source.tainted) { const e = new Error('cross-origin'); e.name = 'SecurityError'; throw e; }
  this.calls.push(['sub'].concat(a));
};
function Xhr() { requests.push(this); }
Xhr.prototype.open = function (m, url) { this.url = url; };
Xhr.prototype.send = function () {};
function video(srcUrl) {
  const listeners = {};
  return { src: srcUrl, currentSrc: srcUrl, videoWidth: 480, videoHeight: 270, currentTime: 3.5, paused: false, ended: false,
    tainted: true, played: 0, loaded: 0,
    play() { this.played++; return { catch() {} }; }, load() { this.loaded++; },
    addEventListener(n, f) { (listeners[n] = listeners[n] || []).push(f); },
    removeEventListener(n, f) { listeners[n] = (listeners[n] || []).filter(x => x !== f); },
    fire(n) { (listeners[n] || []).slice().forEach(f => f()); } };
}
const ctx = {
  console: { warn: s => warned.push(s), error: s => errors.push(s), log: () => {} },
  document: { title: 't', createElement: () => ({ width: 0, height: 0, getContext: () => ({ drawImage() {} }) }) },
  location: { origin: 'https://g1.agvn.game', href: 'https://g1.agvn.game/index.html' },
  setInterval: () => 0, clearInterval, setTimeout, Date, Error, TypeError, ReferenceError, String, Array, encodeURI, Math,
  localStorage: { getItem: () => null, setItem: () => {}, removeItem: () => {} },
  addEventListener: () => {}, WebGLRenderingContext: Gl, XMLHttpRequest: Xhr,
  URL: { createObjectURL: () => 'blob:https://g1.agvn.game/1', revokeObjectURL: u => revoked.push(u) },
};
ctx.window = ctx;
vm.createContext(ctx);
vm.runInContext(src, ctx);

const gl = new Gl();
gl.calls = [];
const v = video('https://g1.agvn.game/movies/boso_2.webm');
gl.texImage2D(0x0DE1, 0, 0x1908, 0x1908, 0x1401, v); // refused: no error reaches the game
assert.strictEqual(requests.length, 1, 'the file is read again by XHR');
assert.strictEqual(requests[0].url, 'https://g1.agvn.game/movies/boso_2.webm');
assert.strictEqual(requests[0].responseType, 'blob');
assert.strictEqual(gl.calls.length, 1, 'a clear pixel goes up meanwhile');
assert.strictEqual(gl.calls[0][6].width, 1);
assert.ok(/boso_2\.webm refused by WebGL/.test(warned[0]), warned[0]);
gl.texSubImage2D(0x0DE1, 0, 0, 0, 0x1908, 0x1401, v); // every frame until it is there: nothing, and no second read
gl.texImage2D(0x0DE1, 0, 0x1908, 0x1908, 0x1401, v);
assert.strictEqual(requests.length, 1);

requests[0].status = 200; requests[0].response = { size: 1 };
requests[0].onload();
assert.strictEqual(v.src, 'blob:https://g1.agvn.game/1');
assert.strictEqual(v.loaded, 1);
v.tainted = false; v.currentTime = 0; // the page's own now
v.fire('loadeddata');
assert.strictEqual(v.currentTime, 3.5, 'at the place it was');
assert.strictEqual(v.played, 1, 'and playing, as it was');
gl.calls.length = 0;
gl.texImage2D(0x0DE1, 0, 0x1908, 0x1908, 0x1401, v);
assert.strictEqual(gl.calls[0][6], v, 'the video itself goes up');
v.fire('emptied'); // the game lets it go
assert.deepStrictEqual(revoked, ['blob:https://g1.agvn.game/1']);

const other = video('https://example.com/a.webm'); // another site's video stays refused
assert.throws(() => gl.texImage2D(0x0DE1, 0, 0x1908, 0x1908, 0x1401, other), /cross-origin/);
assert.strictEqual(requests.length, 1);

const lost = video('https://g1.agvn.game/movies/gone.webm'); // read again and failed: the game's error, as before
gl.texImage2D(0x0DE1, 0, 0x1908, 0x1908, 0x1401, lost);
requests[1].status = 404; requests[1].onload();
assert.ok(/gone\.webm could not be read again/.test(errors[0]), errors[0]);
assert.throws(() => gl.texImage2D(0x0DE1, 0, 0x1908, 0x1908, 0x1401, lost), /cross-origin/);

const picture = { width: 64, height: 64, tainted: true }; // not a video: left to WebGL
assert.throws(() => gl.texImage2D(0x0DE1, 0, 0x1908, 0x1908, 0x1401, picture), /cross-origin/);
console.log('html-video-blob ok');
