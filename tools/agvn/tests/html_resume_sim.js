/* Plays assets/agvn/html-resume.js on the parts of RPG Maker MV it touches: when the place in the game is kept, when it is
 * not, and the way back to it. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), path = require('path'), vm = require('vm'), assert = require('assert');
const src = fs.readFileSync(path.join(__dirname, '../../../app/src/main/assets/agvn/html-resume.js'), 'utf8');

const ENGINE = `
function Scene_Base() { this.initialize.apply(this, arguments); }
Scene_Base.prototype.initialize = function () { this.on = false; };
Scene_Base.prototype.start = function () { this.on = true; };
Scene_Base.prototype.isStarted = function () { return this.on; };
Scene_Base.prototype.isBusy = Scene_Base.prototype.terminate = Scene_Base.prototype.fadeOutAll = function () {};
function kind(name) { const f = globalThis[name] = function () { this.initialize.apply(this, arguments); };
  Object.defineProperty(f, 'name', { value: name }); f.prototype = Object.create(Scene_Base.prototype); f.prototype.constructor = f; }
['Scene_Boot', 'Scene_Title', 'Scene_Map', 'Scene_Menu', 'Scene_Load'].forEach(kind);
Scene_Load.prototype.reloadMapIfUpdated = function () { told.push('map version'); };
var told = [], $plugins = [], JsonEx = JSON, SceneManager = { _scene: null, _next: null, from: [],
  goto(c) { this._next = new c(); }, isSceneChanging() { return !!this._next; },
  turn() { const old = this._scene; if (!this._next) return; if (old) { old.terminate(); this.from.push(old.constructor.name); }
    this._scene = this._next; this._next = null; this._scene.start(); } };
var busy = {}, $gameSystem, $gameParty, $gamePlayer, $gameMessage, $gameMap;
var DataManager = { _lastAccessedId: 1, isBattleTest: () => false, isEventTest: () => false,
  createGameObjects() { const is = name => () => !!busy[name];
    $gameSystem = { _saveCount: 4, isSaveEnabled: () => !busy.noSave, onBeforeSave() { this._saveCount++; this.kept = 1; },
      onAfterLoad() { told.push('music'); }, isAutosaveEnabled: is('autosave') };
    $gameParty = { inBattle: is('battle') }; $gamePlayer = { isTransferring: is('transfer'), canMove: () => !busy.still };
    $gameMessage = { isBusy: is('message') }; $gameMap = { id: 1, isEventRunning: is('event') }; },
  makeSaveContents() { return { map: $gameMap.id, saves: $gameSystem._saveCount }; },
  extractSaveContents(c) { if (!c.map) throw new Error('no map in it'); $gameMap.id = c.map; $gameSystem._saveCount = c.saves; } };
DataManager.createGameObjects(); SceneManager.goto(Scene_Boot); SceneManager.turn();`;

/** The game opened with {kept} from the time before. */
function open(kept = '', without = false) {
  let hidden, timers = new Map(), n = 0;
  // {bar}: what the app shows over the game; the offer waits for another bar to go
  const app = { bar: '', said: [], has: () => !!kept, read: () => kept, write: text => { kept = text; app.said.push('write'); return true; } };
  app.offer = () => { if (!app.bar) app.said.push(app.bar = 'offer'); };
  app.over = () => { app.said.push('over'); if (app.bar === 'offer') app.bar = ''; };
  app.failed = () => { app.said.push('failed'); };
  const ctx = { console: { warn() {}, error() {} }, Date: { now: () => ctx.clock }, clock: 0,
    document: { visibilityState: 'visible', addEventListener: (type, f) => { if (type === 'visibilitychange') hidden = f; } },
    setInterval: (f, ms) => { timers.set(++n, { f, ms, at: ctx.clock + ms, again: true }); return n; },
    setTimeout: (f, ms) => { timers.set(++n, { f, ms, at: ctx.clock + ms }); return n; }, clearInterval: id => timers.delete(id) };
  if (!without) ctx.AgvnResume = app;
  const quick = ctx.AgvnQuick = { text: '', read: () => quick.text, write: text => { quick.text = text; return true; }, failed: () => app.said.push('quick failed') };
  ctx.window = ctx;
  vm.createContext(ctx);
  vm.runInContext(src, ctx); // before the engine, as in the app
  vm.runInContext(ENGINE, ctx);
  const js = code => vm.runInContext(code, ctx);
  return { app, js, quick, kept: () => kept,
    wait(ms) { for (const end = ctx.clock + ms; ctx.clock < end;) { ctx.clock += 100; js('SceneManager.turn()');
      for (const [id, t] of [...timers]) if (timers.has(id) && t.at <= ctx.clock) { if (t.again) t.at += t.ms; else timers.delete(id); t.f(); } } },
    go(scene) { js('SceneManager.goto(' + scene + ')'); this.wait(100); },
    leave() { app.said.length = 0; ctx.document.visibilityState = 'hidden'; hidden(); ctx.document.visibilityState = 'visible'; return app.said.join(); } };
}

{ // kept on the quiet map alone, and it is no save of the player's
  const g = open();
  assert.strictEqual(g.leave(), '', 'at the start');
  g.go('Scene_Title');
  assert.strictEqual(g.leave(), '', 'on the title screen');
  g.go('Scene_Map');
  assert.strictEqual(g.leave(), 'write');
  assert.strictEqual(g.js('$gameSystem._saveCount'), 4);
  assert.strictEqual(g.kept(), '{"slot":1}\n{"map":1,"saves":4}');
  for (const why of ['message', 'event', 'battle', 'transfer', 'still', 'noSave', 'autosave']) {
    g.js('busy = { ' + why + ': true }');
    assert.strictEqual(g.leave(), '', why);
  }
  g.js('busy = {}; $plugins = [{ name: "YEP_Autosave", status: true }]');
  assert.strictEqual(g.leave(), '', 'a plugin saves');
  g.js('$plugins = [{ name: "YEP_AutoSave", status: false }, { name: "AutoSaveDisable", status: true }]');
  assert.strictEqual(g.leave(), 'write');
  g.go('Scene_Menu');
  assert.strictEqual(g.leave(), '', 'in the menu');
  g.go('Scene_Map'); // a nearly empty battery: at the first quiet moment, once
  g.js('busy = { message: true }; __agvnResume.soon(); __agvnResume.soon()');
  g.wait(3000);
  assert.strictEqual(g.app.said.join(), '');
  g.js('busy = {}');
  g.wait(5000);
  assert.strictEqual(g.app.said.join(), 'write');
}

const KEPT = '{"slot":3}\n{"map":7,"saves":9}';
{ // offered once at the title screen; "Chơi tiếp"
  const g = open(KEPT);
  g.wait(9000);
  assert.strictEqual(g.app.said.join(), '', 'not while the game boots');
  g.go('Scene_Title');
  g.wait(2000);
  assert.strictEqual(g.app.said.join(), 'offer');
  g.js('__agvnResume.load()');
  g.wait(3000);
  assert.strictEqual(g.js('SceneManager._scene.constructor.name + " " + $gameMap.id + " " + DataManager._lastAccessedId + " " + $gameSystem._saveCount'), 'Scene_Map 7 3 9');
  assert.strictEqual(g.js('told.join()'), 'map version,music');
  assert.strictEqual(g.js('SceneManager.from.pop()'), 'Scene_Load', 'what the engine and plugins take it for');
  assert.strictEqual(g.app.said.join(), 'offer', 'not again');
  assert.strictEqual(g.leave(), 'write');
}
{ // the player starts another game, or skips it
  const g = open(KEPT);
  g.go('Scene_Title');
  g.wait(1000);
  g.go('Scene_Map');
  g.wait(1000);
  assert.strictEqual(g.app.said.join(), 'offer,over');
  assert.strictEqual(g.leave(), 'write');
}
{ // a game that opens on its map: what was kept is not written over before the player has answered
  const g = open(KEPT);
  g.go('Scene_Map');
  g.wait(1000);
  assert.strictEqual(g.app.said.join(), 'offer');
  assert.strictEqual(g.leave(), '');
  g.js('__agvnResume.no()');
  assert.strictEqual(g.leave(), 'write');
}
for (const at of ['Scene_Title', 'Scene_Map']) { // a warning takes the question's place: asked again once that is gone
  const g = open(KEPT);
  g.go(at);
  g.wait(1000);
  g.app.bar = 'low RAM';
  g.wait(3000);
  assert.strictEqual(g.app.said.join(), 'offer', at);
  g.app.bar = '';
  g.wait(1000);
  assert.strictEqual(g.app.said.join(), 'offer,offer', at);
  g.js('__agvnResume.no()');
  g.app.bar = '';
  g.wait(3000);
  assert.strictEqual(g.app.said.join(), 'offer,offer', 'answered');
}
{ // the app ends the game, short of RAM: kept first, where it can be
  const g = open();
  g.go('Scene_Map');
  assert.strictEqual(g.js('__agvnResume.keep()'), true);
  g.js('busy = { message: true }');
  assert.strictEqual(g.js('__agvnResume.keep()'), false);
  assert.strictEqual(g.app.said.join(), 'write');
}
{ // a title of the game's own: once it stays
  const g = open(KEPT);
  g.go('Scene_Menu');
  g.wait(2000);
  assert.strictEqual(g.app.said.join(), '');
  g.wait(2000);
  assert.strictEqual(g.app.said.join(), 'offer');
}
for (const bad of ['{"slot":1}\nhalf a te', '', '{"slot":1}\n{"saves":1}']) { // it does not load: the title screen
  const g = open(KEPT);
  g.go('Scene_Title');
  g.wait(1000);
  g.app.read = () => bad;
  g.js('__agvnResume.load()');
  g.wait(2000);
  assert.strictEqual(g.app.said.join(), 'offer,failed', bad);
  assert.strictEqual(g.js('SceneManager._scene.constructor.name'), 'Scene_Title');
}
{ // "Lưu nhanh" where the game could be saved, its place its own; "Tải nhanh" brings it back on the map and at the title
  const g = open(), at = () => g.js('SceneManager._scene.constructor.name + " " + $gameMap.id + " " + $gameSystem._saveCount');
  assert.strictEqual(g.js('__agvnQuick.save() + __agvnQuick.load()'), 'nono', 'while the game boots');
  g.go('Scene_Map');
  for (const why of ['message', 'event', 'battle', 'transfer', 'still', 'noSave']) {
    g.js('busy = { ' + why + ': true }');
    assert.strictEqual(g.js('__agvnQuick.save()'), 'no', why);
  }
  g.js('busy = { autosave: true }; $gameMap.id = 5');
  assert.strictEqual(g.js('__agvnQuick.save()'), 'ok', 'the player asks: a game that saves by itself too');
  assert.strictEqual(g.quick.text, '{"slot":1}\n{"map":5,"saves":4}');
  assert.strictEqual(g.kept(), '', 'not the place kept at leaving');
  g.js('busy = {}; $gameMap.id = 8; $gameSystem._saveCount = 6');
  assert.strictEqual(g.js('__agvnQuick.load() + __agvnQuick.load()'), 'okno', 'once');
  g.wait(1000);
  assert.strictEqual(at(), 'Scene_Map 5 4');
  g.go('Scene_Menu');
  assert.strictEqual(g.js('__agvnQuick.save() + __agvnQuick.load()'), 'nono', 'in the menu');
  g.go('Scene_Title');
  assert.strictEqual(g.js('__agvnQuick.save() + __agvnQuick.load()'), 'nook');
  g.wait(1000);
  assert.strictEqual(at(), 'Scene_Map 5 4');
  g.quick.text = 'half';
  g.js('$gameMap.id = 9; __agvnQuick.load()');
  g.wait(1000);
  assert.strictEqual(at() + ' ' + g.app.said.join(), 'Scene_Map 9 4 quick failed', 'the game goes on');
}
{ // a quick load in place of an answer to the offer
  const g = open(KEPT);
  g.quick.text = '{"slot":1}\n{"map":5,"saves":4}';
  g.go('Scene_Title');
  g.wait(1000);
  assert.strictEqual(g.js('__agvnQuick.load()'), 'ok');
  g.wait(3000);
  assert.strictEqual(g.app.said.join(), 'offer,over');
  assert.strictEqual(g.js('$gameMap.id'), 5);
}
assert.strictEqual(open('', true).js('typeof __agvnResume'), 'undefined', 'a page that is no RPG Maker game');
console.log('html-resume.js: all cases passed');
