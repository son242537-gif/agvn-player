/* A picture an RPG Maker game does not have (assets/agvn/html-pictures.js with html-compat.js): a plugin that tries names
 * hears that it is missing, and the engine, which would stop, still gets the app's empty one. The engines here are
 * stand-ins that load and check pictures as RPG Maker MZ and MV 1.6 do. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const read = n => fs.readFileSync(path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn', n), 'utf8');
const EMPTY = { w: 1, h: 1, byteLength: 68, empty: true }, TINY = { w: 1, h: 1, byteLength: 70 }, BROKEN = { byteLength: 9 };
const POSE = { w: 300, h: 400, byteLength: 5000 }, HAS = { pose: POSE }, later = f => setTimeout(f, 0);

const ENGINE = {
  common: `
    function Bitmap() { this._loadingState = 'none'; }
    Bitmap.load = function (url) { var b = new Bitmap(); b._url = url; b._begin(); return b; };
    Bitmap.prototype = {
      isReady() { return this._loadingState === 'loaded'; }, isError() { return this._loadingState === 'error'; },
      _onLoad() { this._loadingState = 'loaded'; }, _onError() { this._loadingState = 'error'; },
      _newImage() {
        this._image = new Image(); this._loadingState = 'loading';
        this._image.onload = this._onLoad.bind(this); this._image.onerror = this._onError.bind(this);
      } };
    var ImageManager = { _cache: {}, loadPicture(name) {
      return this._cache[name] = this._cache[name] || Bitmap.load('img/pictures/' + encodeURIComponent(name) + '.png'); } };
    function every(test) { return Object.values(ImageManager._cache).every(test); }`,
  MZ: `
    Bitmap.prototype._begin = Bitmap.prototype.retry = function () { this._startLoading(); };
    Bitmap.prototype._startLoading = function () {
      var bitmap = this, xhr = new XMLHttpRequest();
      this._newImage();
      if (!encrypted) { this._image.src = this._url; return; }
      xhr.open('GET', this._url + '_');
      xhr.onload = function () { if (xhr.status < 400) bitmap._image.src = blob(xhr.response); else bitmap._onError(); };
      xhr.send(); };
    ImageManager.isReady = function () { return every(b => {
      if (b.isError()) throw ['LoadError', b._url, b.retry.bind(b)];
      return b.isReady(); }); };`,
  MV: `
    var Decrypter = { decryptImg(url, bitmap) {
      var xhr = new XMLHttpRequest();
      xhr.open('GET', url.replace(/\\.png$/, '.rpgmvp'));
      xhr.onload = function () { if (this.status < 400) bitmap._image.src = blob(xhr.response); }; // else it waits for ever
      xhr.send(); } };
    Bitmap.prototype._begin = Bitmap.prototype.decode = function () { this._requestImage(this._url); };
    Bitmap.prototype._requestImage = function (url) {
      this._newImage();
      if (encrypted) Decrypter.decryptImg(url, this); else this._image.src = url; };
    ImageManager.isReady = function () { return every(b => b.isReady()); };`,
};

/** A game with {files} on the app's server; {before}: as it was without html-pictures.js. */
function game(engine, files, { encrypted = true, before = false, store = {}, plugin = '' } = {}) {
  const asked = [], warned = [], blobs = [], listeners = {};
  const ending = !encrypted ? '.png' : engine === 'MZ' ? '.png_' : '.rpgmvp';
  const app = (method, url, headers) => { // AgvnHtmlFiles.serve and head
    const u = new URL(url, 'https://g1.agvn.game/index.html'), tried = 'x-agvn-tried' in headers;
    asked.push(method + ' ' + decodeURIComponent(u.host === 'g1.agvn.game' ? u.pathname : u.href) + (tried ? ' tried' : ''));
    const key = /^\/img\/pictures\/(.+)\.(png_?|rpgmvp)$/.exec(decodeURIComponent(u.pathname)); // X.png: X.png_ made plain
    const file = key && files[key[1]];
    if (file) return { status: 200, response: file };
    return { status: key && method === 'GET' && !tried ? 200 : 404, response: key && method === 'GET' ? EMPTY : null };
  };
  class XHR {
    constructor() { this.on = []; this.readyState = 0; }
    open(method, url, wait) { Object.assign(this, { method, url, wait: wait !== false, headers: {}, readyState: 1, status: 0 }); }
    setRequestHeader(name, value) { assert.strictEqual(this.readyState, 1); this.headers[name.toLowerCase()] = value; }
    addEventListener(name, f) { this.on.push([name, f]); }
    overrideMimeType() { this.responseText = 'PNG'; }
    send() {
      const done = () => {
        Object.assign(this, app(this.method, this.url, this.headers), { readyState: 4 });
        for (const f of [this.onload].concat(this.on.splice(0).filter(l => l[0] === 'loadend').map(l => l[1])))
          try { if (f) f.call(this, {}); } catch (e) { ctx.SceneManager.onError(e); } // as window's "error"
      };
      this.wait ? later(done) : done();
    }
  }
  class Image {
    set src(url) { later(() => {
      const file = /^blob:/.test(url) ? blobs[url.slice(5)] : app('GET', url, {}).response;
      Object.assign(this, { naturalWidth: file && file.w, naturalHeight: file && file.h, file });
      file && file.w ? this.onload() : this.onerror();
    }); }
  }
  const ctx = {
    encrypted, ending, URL, Headers, Image, XMLHttpRequest: XHR, setTimeout: later, setInterval: () => 0, clearInterval: () => {},
    blob: file => 'blob:' + (blobs.push(file) - 1), location: { origin: 'https://g1.agvn.game' },
    fetch: (url, init) => Promise.resolve(app('GET', url, Object.fromEntries(new Headers(init && init.headers))))
      .then(a => ({ ok: a.status === 200, status: a.status, body: a.response })),
    console: { warn: m => warned.push(m), error: () => {}, log: () => {} },
    document: { title: 't', baseURI: 'https://g1.agvn.game/index.html', getElementById: () => null },
    localStorage: { getItem: k => k in store ? store[k] : null, setItem: (k, v) => { store[k] = String(v); }, length: 0 },
    addEventListener: (n, f) => { (listeners[n] = listeners[n] || []).push(f); },
  };
  ctx.window = ctx;
  vm.createContext(ctx);
  if (!before) vm.runInContext(read('html-pictures.js'), ctx);
  vm.runInContext(read('html-compat.js'), ctx);
  vm.runInContext(ENGINE.common + ENGINE[engine], ctx);
  Object.assign(ctx, { Utils: { RPGMAKER_NAME: engine }, Graphics: { printError() {} } });
  ctx.SceneManager = { run() { this._scene = {}; }, onError(e) { ctx.Graphics.printError(e.name, e.message); }, catchException() {} };
  if (plugin) vm.runInContext(plugin, ctx);
  listeners.load.forEach(f => f({}));
  ctx.SceneManager.run();
  return { ctx, asked, warned, store, run: code => vm.runInContext(code, ctx), fatal: () => ctx.__agvnFatal || '',
    async frames(n = 6, each = () => {}) { // the engine's check each frame, then the scene; an error stops the game
      let ready = false;
      for (let i = 0; i < n; i++) {
        await new Promise(later);
        try { ready = ctx.ImageManager.isReady(); each(); } catch (e) { ctx.SceneManager.catchException(e); return 'stopped'; }
      }
      return ready ? 'goes on' : 'waits';
    } };
}

// a plugin's own loader, as the report's: the first of {names} that it finds
const OWN = `var shown = null; function find(names, done) {
  var xhr = new XMLHttpRequest();
  xhr.open('GET', 'img/pictures/' + names[0] + ending);
  xhr.onload = function () {
    if (xhr.status < 400 && xhr.response) done(xhr.response); else if (names[1]) find(names.slice(1), done); else done(null); };
  xhr.send();
} `;
const BY_FETCH = `var shown = null; fetch('img/pictures/pose-1' + ending).then(r => r.ok ? r : fetch('img/pictures/pose' + ending))
  .then(r => { shown = r.body; });`;

(async () => {
  for (const [engine, encrypted, before] of ['MZ', 'MV'].flatMap(e => [0, 1, 2, 3].map(i => [e, i % 2 === 0, i < 2]))) {
    const what = [engine, encrypted ? 'encrypted' : 'plain', before ? 'before' : 'now'].join(', ');
    // ---- a plugin that tries "pose-1", then "pose" (before: it took the empty picture for "pose-1")
    let g, wanted = before ? EMPTY : POSE;
    for (const plugin of [OWN + "find(['pose-1', 'pose'], p => { shown = p; });", BY_FETCH]) {
      g = game(engine, HAS, { encrypted, before });
      g.run(plugin);
      await g.frames();
      assert.strictEqual(g.ctx.shown, wanted, what + ': ' + plugin);
    }
    g = game(engine, HAS, { encrypted, before });
    g.run("var sprite = ImageManager.loadPicture('pose-1');");
    const next = "if (sprite.isError()) { delete ImageManager._cache['pose-1']; sprite = ImageManager.loadPicture('pose'); }";
    assert.strictEqual(await g.frames(8, () => g.run(next)), 'goes on');
    assert.strictEqual(g.ctx.sprite._image.file, wanted, 'by bitmap.isError(): ' + what);

    // ---- a picture that is missing for good: the game does not stop, nor wait for ever
    g = game(engine, {}, { encrypted, before });
    g.run("var sprite = ImageManager.loadPicture('gone');");
    assert.strictEqual(await g.frames(), 'goes on', what);
    assert.strictEqual(g.ctx.sprite._image.file, EMPTY);
    assert.deepStrictEqual(g.asked.filter(a => / tried$/.test(a)), [], "the engine's request is no plugin's");
    assert.strictEqual(g.run('sprite.isError()'), !before);
    assert.strictEqual(await g.frames(), 'goes on', 'also after a plugin asked: ' + what);
    assert.strictEqual(g.fatal(), '');
    if (before) continue;

    // a plugin loads in the engine's place, by its own request some time later, and looks at the status
    g = game(engine, {}, { encrypted, plugin: `Bitmap.prototype.${engine === 'MZ' ? '_startLoading' : '_requestImage'} = function () {
      var bitmap = this, xhr = new XMLHttpRequest();
      this._newImage();
      xhr.onload = function () { if (xhr.status === 200) bitmap._image.src = blob(xhr.response); else bitmap._onError(); };
      setTimeout(function () { xhr.open('GET', bitmap._url); xhr.send(); });
    };` });
    g.run("var sprite = ImageManager.loadPicture('gone');");
    assert.strictEqual(await g.frames(20), 'goes on', "a plugin's loader: " + what);
    assert.deepStrictEqual(g.asked.map(a => a.replace(/^GET \/img\/pictures\/gone/, '')), ['.png tried', '.png tried', '.png'], what);
  }

  // ---- what stays as it was
  let g = game('MZ', { dot: TINY, bad: BROKEN });
  g.run(`var got = [], xhr = new XMLHttpRequest(); // a preloader that looks at no status goes on with the empty picture
    xhr.open('GET', 'img/pictures/gone.png_'); xhr.onload = function () { got.push(xhr.response); }; xhr.send();
    ['HEAD img/pictures/gone.png_', 'GET data/Map001.json', 'GET https://cdn.example.com/img/pictures/a.png'].forEach(function (r) {
      var x = new XMLHttpRequest(); x.open(r.split(' ')[0], r.split(' ')[1]); x.send(); });
    var dot = ImageManager.loadPicture('dot');`);
  await g.frames(3);
  assert.deepStrictEqual(g.ctx.got[0], EMPTY);
  assert.deepStrictEqual(g.asked.filter(a => /tried/.test(a)), ['GET /img/pictures/gone.png_ tried']);
  assert.strictEqual(g.run('dot.isReady() && !dot.isError()'), true, "a game's own 1x1 picture is there");
  g.run("ImageManager.loadPicture('bad');");
  assert.strictEqual(await g.frames(), 'stopped', "a broken file: the engine's own error, as before");
  assert.strictEqual(g.fatal(), 'Failed to load: img/pictures/bad.png');
  g = game('MZ', {}, { plugin: `var PIXI = { LoaderResource: function () {} }; // a plugin's loader made of PIXI's stops at a 404
    PIXI.LoaderResource.prototype.load = function () { var x = new XMLHttpRequest(); x.open('GET', 'img/pictures/gone.png_'); x.send(); };` });
  g.run('new PIXI.LoaderResource().load();');
  await g.frames(2);
  assert.deepStrictEqual(g.asked, ['GET /img/pictures/gone.png_']);
  g = game('MZ', HAS, { plugin: "var code; try { require('fs').readFileSync('img/pictures/pose-1.png_'); } catch (e) { code = e.code; }" });
  assert.strictEqual(g.ctx.code, 'ENOENT', 'also as the plugins load');

  // ---- the way back: a plugin that stops the game when it hears that a picture is missing
  const store = {}, strict = OWN + "find(['gone'], function (p) { if (!p) throw new Error('no gone'); shown = p; });";
  const play = async code => { const p = game('MZ', {}, { store }); p.run(code); await p.frames(); return p; };
  g = await play(strict);
  assert.strictEqual(g.fatal(), 'Error: no gone');
  g = await play(strict);
  assert.strictEqual(g.fatal(), '', 'the next start gives the empty picture as before');
  assert.strictEqual(g.ctx.shown, EMPTY);
  assert.ok(g.warned.some(m => /\/img\/pictures\/gone$/.test(m)), 'and the log names it');
  await play(OWN + "find(['gone'], function () { throw new Error('something else'); });");
  g = await play(OWN + "find(['gone'], p => { shown = p; });");
  assert.strictEqual(g.ctx.shown, null, 'stopped all the same: it was not that, and the plugin hears the truth again');
  console.log('pictures simulation OK');
  process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
