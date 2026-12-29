/* Files an RPG Maker game does not have (assets/agvn/html-rpg-files.js, with html-compat.js for what the app hears of
 * it): the app answers 404 where a PC gives the engine an error. The engines here are stand-ins that load as MV 1.4,
 * MV 1.6 and MZ (with effekseer, its animations) do. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const read = n => fs.readFileSync(path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn', n), 'utf8');

/** A page of the app that has {files}; its scripts run one by one, as the page tells document of each. */
function page(files) {
  const heard = { window: {}, document: {} }, asked = [];
  let now = 0, queue = [];
  const on = where => (name, f) => { (heard[where][name] = heard[where][name] || []).push(f); };
  const later = (f, ms) => { queue.push({ f, at: now + (ms || 0) }); return queue.length; };
  class XMLHttpRequest { // a missing file ends in load, with 404; 'cut' is a request that got no answer
    constructor() { this.status = 0; this.events = {}; }
    open(method, url) { this.url = url; }
    addEventListener(name, f) { (this.events[name] = this.events[name] || []).push(f); }
    tell(name) { [this['on' + name]].concat(this.events[name] || []).forEach(f => f && f.call(this, { type: name })); }
    send() {
      asked.push(this.url);
      later(() => {
        const file = files[this.url];
        this.status = file === 'cut' ? 0 : file === undefined ? 404 : 200;
        this.responseText = file || '';
        this.tell(file === 'cut' ? 'error' : 'load');
      });
    }
  }
  const ctx = {
    console: { warn: () => {}, error: () => {}, log: () => {} }, XMLHttpRequest, Promise, JSON, setTimeout: later,
    setInterval: () => 0, clearInterval: () => {}, encodeURI, encodeURIComponent, decodeURIComponent,
    document: { title: 't', readyState: 'loading', getElementById: () => null, addEventListener: on('document'), removeEventListener: () => {} },
    localStorage: { getItem: () => null, setItem: () => {}, removeItem: () => {} }, addEventListener: on('window'),
  };
  ctx.window = ctx;
  vm.createContext(ctx);
  ['html-rpg-files.js', 'html-compat.js'].forEach(n => vm.runInContext(read(n), ctx));
  return { ctx, files, asked,
    script: code => { vm.runInContext(code, ctx); (heard.document.load || []).forEach(f => f({})); },
    start: () => (heard.window.load || []).forEach(f => f({})),
    run: ms => {
      for (const end = now + ms; ; now = queue[0].at, queue.shift().f()) {
        queue.sort((a, b) => a.at - b.at);
        if (!queue.length || queue[0].at > end) return void (now = end);
      }
    } };
}

// MV's own loader (rpg_managers.js) and its asking again (rpg_core.js, from 1.5.1 on)
const LOADER = again => `DataManager.loadDataFile = function (name, src) {
    var xhr = new XMLHttpRequest(), url = 'data/' + src;
    xhr.open('GET', url);
    xhr.onload = function () { if (xhr.status < 400) { window[name] = JSON.parse(xhr.responseText); } };
    xhr.onerror = ${again ? 'this._mapLoader || ' : ''}function () { DataManager._errorUrl = DataManager._errorUrl || url; };
    window[name] = null;
    xhr.send(); };`;
const MV = again => `
  var Utils = { RPGMAKER_NAME: 'MV' }, $dataMap = null, $dataActors = null, $dataItems = null;
  var Graphics = { shown: '', printError(name, message) { this._errorShowed = true; this.shown = message; },
    printLoadingError(url) { this.shown = 'Failed to load: ' + url; }, eraseLoadingError() { this.shown = ''; } };
  var SceneManager = { _scene: {}, stopped: false, stop() { this.stopped = true; }, resume() { this.stopped = false; },
    catchException(e) { Graphics.printError(e.name, e.message); this.stop(); },
    update(ready) { try { return ready(); } catch (e) { this.catchException(e); } } };
  var Reloaders = [], ResourceHandler = {
    createLoader(url, again) { var tried = 0; return function () {
      if (tried < 3) return void setTimeout(again, [500, 1000, 3000][tried++]);
      if (!Reloaders.length) { Graphics.printLoadingError(url); SceneManager.stop(); }
      Reloaders.push(function () { tried = 0; again(); }); }; },
    retry() { Graphics.eraseLoadingError(); SceneManager.resume(); Reloaders.splice(0).forEach(f => f()); } };
  var DataManager = { _errorUrl: null,
    _databaseFiles: [{ name: '$dataActors', src: 'Actors.json' }, { name: '$dataItems', src: 'Items.json' }],
    loadDatabase() { this._databaseFiles.forEach(f => this.loadDataFile(f.name, f.src)); },
    checkError() { if (this._errorUrl) throw new Error('Failed to load: ' + this._errorUrl); },
    isDatabaseLoaded() { this.checkError(); return this._databaseFiles.every(f => window[f.name]); },
    loadMapData(id) {
      var file = 'Map' + String(id).padStart(3, '0') + '.json';
      if (${again}) this._mapLoader = ResourceHandler.createLoader('data/' + file, this.loadDataFile.bind(this, '$dataMap', file));
      this.loadDataFile('$dataMap', file); },
    isMapLoaded() { this.checkError(); return !!$dataMap; } };
  ${LOADER(again)}`;
const GAME = { 'data/Actors.json': '[1]', 'data/Items.json': '[2]', 'data/Map001.json': '{"id":1}' };
const LOST = 'Failed to load: data/Map002.json';

function mv(again, files, plugin) {
  const p = page(files);
  [MV(again), plugin || ''].forEach(p.script);
  p.start();
  vm.runInContext('DataManager.loadDatabase()', p.ctx);
  p.run(100);
  p.ready = what => vm.runInContext(`SceneManager.update(() => DataManager.is${what}Loaded())`, p.ctx);
  p.map = id => { vm.runInContext(`DataManager.loadMapData(${id})`, p.ctx); p.run(100); };
  return p;
}

// 1. MV 1.6: a map that is missing is asked for again, then the engine's Retry screen names it, and the app hears it
const YANFLY = LOADER(true); // Yanfly's Core Updates has a copy of the engine's loader, put in as a plugin
for (const plugin of ['', YANFLY, 'var ofEngine = DataManager.loadDataFile; DataManager.loadDataFile = function (n, s) { ofEngine.call(this, n, s); };']) {
  const p = mv(true, { ...GAME }, plugin);
  assert.ok(p.ready('Database'));
  p.map(1);
  assert.ok(p.ready('Map'));
  p.map(2);
  assert.ok(!p.ready('Map') && !p.ctx.Graphics.shown, 'the engine asks again first');
  p.run(5000);
  assert.strictEqual(p.asked.filter(u => u === 'data/Map002.json').length, 4, 'three times more, as on a PC');
  assert.ok(p.ctx.SceneManager.stopped && p.ctx.Graphics.shown === LOST);
  assert.strictEqual(p.ctx.__agvnFatal, LOST, "the app's bar");
  p.files['data/Map002.json'] = '{"id":2}';
  vm.runInContext('ResourceHandler.retry()', p.ctx);
  p.run(100);
  assert.ok(p.ready('Map') && !p.ctx.SceneManager.stopped && !p.ctx.__agvnFatal, 'Retry goes on once it is there');
}

// MV 1.4 and before: no asking again, the engine stops at the file's name; and a database file, at the start
let p = mv(false, { ...GAME });
p.map(2);
assert.ok(!p.ready('Map') && p.ctx.Graphics.shown === LOST);
assert.strictEqual(p.ctx.__agvnFatal, 'Error: ' + LOST);
p = mv(true, { 'data/Actors.json': '[1]' });
assert.ok(!p.ready('Database'));
assert.strictEqual(p.ctx.Graphics.shown, 'Failed to load: data/Items.json');

// a request with no answer is told once, by the browser
let told = 0;
p = mv(false, { ...GAME, 'data/Map003.json': 'cut' });
Object.defineProperty(p.ctx.DataManager, '_errorUrl', { get: () => null, set: () => { told++; } });
p.map(3);
assert.strictEqual(told, 1);

// what goes on without a file still does: a plugin's own data file (the engine never waits for it), its own requests,
// which look at the status, and a loader that tries another file itself
p = mv(true, { ...GAME, 'data/en/Map002.json': '{"id":"en"}' }, `
  var $dataQuests, seen = [];
  DataManager.loadDataFile('$dataQuests', 'Quests.json');
  var own = new XMLHttpRequest();
  own.open('GET', 'data/Map002.json');
  own.onload = function () { seen.push(own.status); };
  own.onerror = function () { seen.push('error'); };
  own.send();
  var engines = DataManager.loadDataFile;
  DataManager.loadDataFile = function (name, src) {
    if (name !== '$dataMap') return engines.apply(this, arguments);
    var xhr = new XMLHttpRequest();
    xhr.open('GET', 'data/' + src);
    xhr.onload = function () {
      if (xhr.status < 400) window[name] = JSON.parse(xhr.responseText);
      else engines.call(DataManager, name, 'en/' + src);
    };
    xhr.onerror = function () { DataManager._errorUrl = src; };
    xhr.send();
  };`);
assert.deepStrictEqual(Array.from(p.ctx.seen), [404], 'only its status');
p.map(2);
assert.ok(p.ready('Database') && p.ready('Map') && p.ctx.$dataMap.id === 'en');
assert.ok(!p.ctx.Graphics.shown && !p.ctx.__agvnFatal);

// 2. MZ: effekseer takes a 404 for the effect, which then never loads
const MZ = `
  var Utils = { RPGMAKER_NAME: 'MZ' }, SceneManager = { _scene: {}, catchException() {} };
  var Graphics = { effekseer: { played: [], released: [],
    loadEffect(url, scale, onLoad, onError) {
      var effect = { isLoaded: false, nativeptr: 0 }, xhr = new XMLHttpRequest();
      xhr.open('GET', url, true);
      xhr.onload = function () { effect.nativeptr = xhr.responseText ? 7 : 0; effect.isLoaded = effect.nativeptr !== 0; };
      xhr.onerror = function () { onError('not found', url); };
      return xhr.send(), effect; },
    play(effect) { if (!effect || !effect.isLoaded) return null; this.played.push(effect.nativeptr); return { exists: false }; },
    releaseEffect(effect) { if (effect.isLoaded && effect.nativeptr != null) this.released.push(effect.nativeptr); } } };
  var EffectManager = { _cache: {}, _errorUrls: [],
    load(name) { var url = 'effects/' + name + '.efkefc'; if (!this._cache[url]) this.startLoading(url); return this._cache[url]; },
    startLoading(url) { return this._cache[url] = Graphics.effekseer.loadEffect(url, 1, function () {}, (m, u) => this._errorUrls.push(u)); },
    clear() { Object.values(this._cache).forEach(e => Graphics.effekseer.releaseEffect(e)); this._cache = {}; },
    checkErrors() { var url = this._errorUrls.shift(); if (url) throw ['LoadError', url, () => this.startLoading(url)]; },
    isReady() { this.checkErrors(); return Object.values(this._cache).every(e => e.isLoaded); } };
  function Animation(name, frames) { this.effect = EffectManager.load(name); this.playing = true; this.frame = 0; this.frames = frames; }
  Animation.prototype.update = function () {
    if (!this.started && this.effect && !this.effect.isLoaded) return EffectManager.checkErrors();
    if (!this.started) this.handle = Graphics.effekseer.play(this.effect);
    this.started = true;
    if (++this.frame > this.frames && !(this.handle && this.handle.exists)) this.playing = false; };`;
const OWN = `EffectManager.startLoading = function (url) { // a plugin's, which gives nothing back
  this._cache[url] = Graphics.effekseer.loadEffect(url, 1, function () {}, (m, u) => this._errorUrls.push(u)); };`;
for (const plugin of ['', OWN]) {
  p = page({ 'effects/Fire1.efkefc': 'SKFE', 'effects/Cut.efkefc': 'cut' });
  const run = code => vm.runInContext(code, p.ctx);
  [MZ, plugin].forEach(p.script);
  p.start();
  assert.ok(!run("EffectManager.load('Fire1'); EffectManager.load('Lost'); EffectManager.isReady()"), 'while they load');
  p.run(100);
  assert.ok(run('EffectManager.isReady()'), 'the scene starts without the missing one');
  run("var lost = new Animation('Lost', 3), fire = new Animation('Fire1', 3);");
  for (let i = 0; i < 6; i++) run('lost.update(); fire.update()');
  assert.ok(!run('lost.playing') && !run('fire.playing'), 'the animation ends, its sounds and flashes played');
  assert.deepStrictEqual(Array.from(run('Graphics.effekseer.played')), [7], 'only an effect that is there is played');
  assert.deepStrictEqual(Array.from(run('EffectManager.clear(), Graphics.effekseer.released')), [7], 'and released');
  assert.strictEqual(p.asked.filter(u => /Lost/.test(u)).length, 1, 'asked for once');
  run("EffectManager.load('Cut')"); // a request with no answer: the engine's own error, with its Retry
  p.run(100);
  assert.throws(() => run('EffectManager.isReady()'), e => e[0] === 'LoadError' && e[1] === 'effects/Cut.efkefc');
}
console.log('html_rpg_files_sim: ok');
