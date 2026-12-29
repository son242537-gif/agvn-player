/* Simulates RPG Maker MV and MZ saves around assets/agvn/html-compat.js. Copyright (c) 2026 agvn.io - MIT License.
 * The app's save folder (window.AgvnSaves) is a Map here, which takes the names AgvnHtmlSaves.FILE takes; MV keeps
 * saves in localStorage, MZ in localforage. */
const fs = require('fs'), vm = require('vm'), assert = require('assert');
const root = require('path').join(__dirname, '..', '..', '..');
const src = fs.readFileSync(require('path').join(root, 'app', 'src', 'main', 'assets', 'agvn', 'html-compat.js'), 'utf8');
const java = fs.readFileSync(require('path').join(root, 'app', 'src', 'main', 'java', 'com', 'winlator', 'cmod', 'agvn', 'AgvnHtmlSaves.java'), 'utf8');
const FILE = new RegExp('^(?:' + JSON.parse('"' + /FILE = Pattern\.compile\("((?:[^"\\]|\\.)*)"\)/.exec(java)[1] + '"') + ')$', 'u');

function page(files, browser, readOnly) {
  const listeners = {}, ran = [];
  const keys = () => Object.keys(browser);
  const ctx = {
    console: { warn: () => {}, error: () => {}, log: console.log },
    document: { title: 't', addEventListener: (n, f) => { if (n === 'load') ran.push(f); }, removeEventListener: () => {} },
    setInterval, clearInterval, setTimeout, Date, Error, TypeError, ReferenceError, String, Array, Number, Object, Promise, encodeURI,
    XMLHttpRequest: function () {
      this.open = (m, u) => { this.url = u; };
      this.overrideMimeType = () => {};
      this.send = () => { this.status = this.url in ctx.data ? 200 : 404; this.responseText = ctx.data[this.url] || ''; };
    },
    data: { '/data/System.json': '{"advanced":{"gameId":4242}}' },
    localStorage: {
      get length() { return keys().length; }, key: i => keys()[i] || null,
      getItem: k => (k in browser ? browser[k] : null), setItem: (k, v) => { browser[k] = String(v); }, removeItem: k => { delete browser[k]; },
    },
    localforage: {
      keys: () => Promise.resolve(keys()), getItem: k => Promise.resolve(k in browser ? browser[k] : null),
      setItem: (k, v) => { browser[k] = v; return Promise.resolve(); }, removeItem: k => { delete browser[k]; return Promise.resolve(); },
    },
    AgvnSaves: {
      writes: 0, fail: false, readOnly: false, writable() { return !this.readOnly; },
      read: n => (FILE.test(n) && files.has(n) ? files.get(n) : null),
      write(n, t) { this.writes++; if (this.fail || !FILE.test(n)) return false; files.set(n, t); return true; },
      exists: n => FILE.test(n) && files.has(n), remove: n => { if (FILE.test(n)) files.delete(n); },
      any: () => [...files.keys()].some(n => FILE.test(n)),
    },
    LZString: { compressToBase64: s => 'Z' + s, decompressFromBase64: s => (s == null ? '' : s.slice(1)) },
  };
  ctx.AgvnSaves.readOnly = !!readOnly;
  ctx.window = ctx;
  ctx.addEventListener = (n, f) => { listeners[n] = f; };
  vm.createContext(ctx);
  vm.runInContext(src, ctx);
  ctx.SceneManager = { catchException() {}, requestUpdate() {} };
  return { ctx, start: () => listeners.load(), ran: () => ran.forEach(f => f({})) }; // ran: a script has run
}

/* MV's DataManager, as in rpg_managers.js 1.6 in a browser: a slot is the game's when the global file lists it with
 * the game's id and the game's title. */
function mvData(ctx) {
  ctx.$dataSystem = { gameTitle: 'Game' };
  ctx.StorageManager.isLocalMode = () => false;
  ctx.DataManager = {
    _globalId: 'RPGMV',
    loadGlobalInfo() {
      const json = ctx.StorageManager.load(0);
      if (!json) return [];
      const info = JSON.parse(json);
      for (let i = 1; i <= 20; i++) if (!ctx.StorageManager.exists(i)) delete info[i];
      return info;
    },
    isThisGameFile(id) {
      const info = this.loadGlobalInfo();
      if (!info || !info[id]) return false;
      if (ctx.StorageManager.isLocalMode()) return true;
      return info[id].globalId === this._globalId && info[id].title === ctx.$dataSystem.gameTitle;
    },
    isAnySavefileExists() {
      const info = this.loadGlobalInfo();
      for (let i = 1; i < info.length; i++) if (this.isThisGameFile(i)) return true;
      return false;
    },
  };
  return ctx.DataManager;
}

/* MV's StorageManager, as in rpg_managers.js 1.6 in a browser (isLocalMode() false): its file paths are what a PC uses. */
function mvEngine(ctx) {
  ctx.Utils = { RPGMAKER_NAME: 'MV' };
  ctx.StorageManager = {
    save(id, json) { this.saveToWebStorage(id, json); },
    load(id) { return this.loadFromWebStorage(id); },
    exists(id) { return this.webStorageExists(id); },
    remove(id) { this.removeWebStorage(id); },
    localFileDirectoryPath() { const path = ctx.require('path'); return path.join(path.dirname(ctx.process.mainModule.filename), 'save/'); },
    localFilePath(id) { return this.localFileDirectoryPath() + (id < 0 ? 'config.rpgsave' : id === 0 ? 'global.rpgsave' : 'file' + id + '.rpgsave'); },
    webStorageKey: id => (id < 0 ? 'RPG Config' : id === 0 ? 'RPG Global' : 'RPG File' + id),
    saveToWebStorage(id, json) { ctx.localStorage.setItem(this.webStorageKey(id), ctx.LZString.compressToBase64(json)); },
    loadFromWebStorage(id) { return ctx.LZString.decompressFromBase64(ctx.localStorage.getItem(this.webStorageKey(id))); },
    webStorageExists(id) { return !!ctx.localStorage.getItem(this.webStorageKey(id)); },
    removeWebStorage(id) { ctx.localStorage.removeItem(this.webStorageKey(id)); },
  };
  return ctx.StorageManager;
}

/* MZ's forage functions, as in rmmz_managers.js; its keys hold the game's id. */
function mzEngine(ctx) {
  ctx.Utils = { RPGMAKER_NAME: 'MZ' };
  ctx.$dataSystem = { advanced: { gameId: 4242 } };
  ctx.StorageManager = {
    _keys: [],
    forageKey: name => 'rmmzsave.' + ctx.$dataSystem.advanced.gameId + '.' + name,
    fileDirectoryPath() { const path = ctx.require('path'); return path.join(path.dirname(ctx.process.mainModule.filename), 'save/'); },
    filePath(name) { return this.fileDirectoryPath() + name + '.rmmzsave'; },
    saveToForage(name, zip) { const key = this.forageKey(name); this._keys.push(key); return ctx.localforage.setItem(key, zip); },
    loadFromForage(name) { const key = this.forageKey(name); return ctx.localforage.getItem(key); },
    forageExists(name) { return this._keys.includes(this.forageKey(name)); },
    removeForage(name) { const key = this.forageKey(name); return ctx.localforage.removeItem(key); },
  };
  return ctx.StorageManager;
}

/* The plugin of the maintainer's report (09/10): its own data under 'My Plugin Data', in mydata.rpgsave on a PC. */
function counterPlugin(SM) {
  const ID = 'My Plugin Data', lfp = SM.localFilePath, wsk = SM.webStorageKey;
  SM.localFilePath = function (id) { return id === ID ? this.localFileDirectoryPath() + 'mydata.rpgsave' : lfp.apply(this, arguments); };
  SM.webStorageKey = function (id) { return id === ID ? 'Khoá riêng' : wsk.apply(this, arguments); };
  return () => { const n = Number(SM.load(ID) || 0) + 1; SM.save(ID, String(n)); return n; };
}

/* A plugin that keeps its flags for every playthrough under a number below -1, saved with each game save. With a file
 * and a key of its own on a PC (AnotherNewGame.js, id -1001), or with neither: the engine then names the settings'. */
function flagsPlugin(SM, id, file, key) {
  const lfp = SM.localFilePath, wsk = SM.webStorageKey;
  if (file) {
    SM.localFilePath = function (n) { return n === id ? this.localFileDirectoryPath() + file : lfp.apply(this, arguments); };
    SM.webStorageKey = function (n) { return n === id ? key : wsk.apply(this, arguments); };
  }
  return {
    read: () => (SM.exists(id) ? JSON.parse(SM.load(id)) : {}),
    save: flags => SM.save(id, JSON.stringify(flags)),
    remove: () => SM.remove(id),
  };
}

/* The settings as MV's ConfigManager keeps them, under -1. */
function settings(SM) {
  return {
    save: bgmVolume => SM.save(-1, JSON.stringify({ alwaysDash: true, commandRemember: false, bgmVolume })),
    volume: () => { const json = SM.load(-1), c = json ? JSON.parse(json) : {}; return c.bgmVolume === undefined ? 100 : c.bgmVolume; },
  };
}

(async () => {
  // MV, played on the phone before: the browser's saves become files, then every save goes to the folder
  let files = new Map(), browser = { 'RPG Global': 'Z[g]', 'RPG File1': 'Z{1}', 'RPG Config': 'Z{c}', other: 'x' };
  let p = page(files, browser), SM = mvEngine(p.ctx);
  p.start();
  assert.deepStrictEqual([...files.keys()].sort(), ['config.rpgsave', 'file1.rpgsave', 'global.rpgsave']);
  assert.strictEqual(files.get('file1.rpgsave'), 'Z{1}', 'the same text as a PC file');
  assert.strictEqual(SM.loadFromWebStorage(1), '{1}');
  SM.saveToWebStorage(2, '{2}');
  assert.strictEqual(files.get('file2.rpgsave'), 'Z{2}');
  assert.ok(!('RPG File2' in browser), 'a new save is a file only');
  assert.ok(SM.webStorageExists(2) && !SM.webStorageExists(3));
  // a save that cannot be written: MV then removes it and restores its backup; the last good file stays
  p.ctx.AgvnSaves.fail = true;
  assert.throws(() => SM.saveToWebStorage(2, '{2b}'));
  SM.removeWebStorage(2);
  assert.strictEqual(files.get('file2.rpgsave'), 'Z{2}');
  p.ctx.AgvnSaves.fail = false;
  SM.removeWebStorage(2);
  assert.ok(!files.has('file2.rpgsave'), 'a save the player deletes goes');

  // MV with saves already in the folder (copied from a PC, or "Nhập save"): the browser's are left alone
  files = new Map([['file1.rpgsave', 'Z{pc}']]);
  browser = { 'RPG File1': 'Z{phone}', 'RPG File5': 'Z{5}' };
  p = page(files, browser);
  SM = mvEngine(p.ctx);
  p.start();
  assert.strictEqual(SM.loadFromWebStorage(1), '{pc}');
  assert.ok(!SM.webStorageExists(5) && !files.has('file5.rpgsave'));
  assert.strictEqual(SM.loadFromWebStorage(5), '', 'no file: empty, as the engine reads a missing save');

  // MV in a folder the app cannot write to: saves stay in the browser, as before
  files = new Map();
  browser = { 'RPG File1': 'Z{1}' };
  p = page(files, browser, true);
  SM = mvEngine(p.ctx);
  p.start();
  assert.strictEqual(SM.loadFromWebStorage(1), '{1}');
  SM.saveToWebStorage(2, '{2}');
  assert.strictEqual(browser['RPG File2'], 'Z{2}');
  assert.strictEqual(files.size, 0);

  // MV, a plugin that names each slot after its map (AutoSaveTitle...): its saves, files as on a PC, are the game's
  // when the global file lists them with the game's id, as NW.js takes them (POCO, 0.1.88, 11/11/2026)
  const global = [null, null, null, { globalId: 'RPGMV', title: 'Rừng Đen 5/31' }, null, { globalId: 'OTHER', title: 'Game' }];
  files = new Map([['global.rpgsave', 'Z' + JSON.stringify(global)], ['file3.rpgsave', 'Z{3}'], ['file5.rpgsave', 'Z{5}']]);
  p = page(files, {});
  SM = mvEngine(p.ctx);
  let DM = mvData(p.ctx);
  let runs = 0;
  p.ctx.SceneManager.run = () => { runs++; };
  p.start();
  assert.ok(DM.isAnySavefileExists(), 'Continue is lit');
  assert.ok(DM.isThisGameFile(3), 'a slot named after its map loads');
  assert.ok(!DM.isThisGameFile(5), "another game's id stays out");
  assert.ok(!DM.isThisGameFile(4), 'no slot');
  // a plugin with its own rule, put in after the engine: kept, and slots are taken as on a PC again as the game starts
  DM.isThisGameFile = function (id) { return id === 9; };
  p.ctx.SceneManager.run();
  assert.strictEqual(runs, 1);
  assert.ok(DM.isThisGameFile(9) && DM.isThisGameFile(3) && !DM.isThisGameFile(5));
  // saves in the browser (a folder the app cannot write to): the browser's rule, as before
  p = page(new Map(), { 'RPG Global': 'Z' + JSON.stringify(global), 'RPG File3': 'Z{3}' }, true);
  SM = mvEngine(p.ctx);
  DM = mvData(p.ctx);
  p.start();
  assert.ok(!DM.isThisGameFile(3) && !DM.isAnySavefileExists());

  // MZ, played on the phone before: carried over at the first load, then files only
  files = new Map();
  browser = { 'rmmzsave.4242.global': 'zg', 'rmmzsave.4242.file0': 'z0', 'rmmzsave.4242.file3': 'z3', 'rmmzsave.99.file1': 'not ours' };
  p = page(files, browser);
  SM = mzEngine(p.ctx);
  SM._keys = Object.keys(browser);
  p.start();
  assert.strictEqual(await SM.loadFromForage('global'), 'zg');
  assert.deepStrictEqual([...files.keys()].sort(), ['file0.rmmzsave', 'file3.rmmzsave', 'global.rmmzsave']);
  assert.ok(SM.forageExists('file3'));
  await SM.saveToForage('file4', 'z4é');
  assert.strictEqual(files.get('file4.rmmzsave'), 'z4é');
  assert.ok(!('rmmzsave.4242.file4' in browser));
  p.ctx.AgvnSaves.fail = true;
  await assert.rejects(SM.saveToForage('file4', 'z4b'));
  assert.strictEqual(files.get('file4.rmmzsave'), 'z4é', 'the last good save stays');
  p.ctx.AgvnSaves.fail = false;
  await SM.removeForage('file3');
  assert.ok(!files.has('file3.rmmzsave'));

  // MZ with saves in the folder: read from there, nothing carried over
  files = new Map([['global.rmmzsave', 'pc']]);
  browser = { 'rmmzsave.4242.file1': 'z1' };
  p = page(files, browser);
  SM = mzEngine(p.ctx);
  SM._keys = Object.keys(browser);
  p.start();
  assert.strictEqual(await SM.loadFromForage('global'), 'pc');
  assert.strictEqual(await SM.loadFromForage('file1'), null);
  assert.ok(!SM.forageExists('file1') && !files.has('file1.rmmzsave'));

  // MV: a plugin's own data under an id that is not a number goes to the file its PC version writes
  files = new Map([['file1.rpgsave', 'Z{1}']]);
  browser = {};
  p = page(files, browser);
  SM = mvEngine(p.ctx);
  p.start();
  let enterMap = counterPlugin(SM);
  assert.strictEqual(enterMap(), 1, 'no "Cannot write save/fileMy Plugin Data.rpgsave"');
  assert.strictEqual(files.get('mydata.rpgsave'), 'Z1', "the plugin's own PC file, beside the saves");
  assert.strictEqual(enterMap(), 2);
  assert.ok(SM.exists('My Plugin Data') && !('Khoá riêng' in browser));
  SM.save('Gallery Data', '{"cg":[1]}'); // a plugin that keeps the engine's name: "file" + its id, as on a PC
  assert.strictEqual(files.get('fileGallery Data.rpgsave'), 'Z{"cg":[1]}');
  const named = SM.localFilePath;
  SM.localFilePath = function (id) { return id === 'odd' ? this.localFileDirectoryPath() + 'a:b?.rpgsave' : named.apply(this, arguments); };
  SM.save('odd', 'o'); // a PC name Windows would refuse: one made from the id
  assert.strictEqual(files.get('fileodd.rpgsave'), 'Zo');

  // the app starts again: the count goes on. The folder will not take it: the browser keeps it, and the game goes on
  p = page(files, browser);
  SM = mvEngine(p.ctx);
  p.start();
  enterMap = counterPlugin(SM);
  assert.strictEqual(enterMap(), 3);
  p.ctx.AgvnSaves.fail = true;
  assert.strictEqual(enterMap(), 4, 'no stop');
  assert.strictEqual(browser['Khoá riêng'], 'Z4', "under the plugin's own key");
  assert.ok(!files.has('mydata.rpgsave'), 'not an older count read first');
  assert.strictEqual(enterMap(), 5);
  assert.throws(() => SM.save(1, '{1c}'), /Cannot write save\/file1\.rpgsave/, 'a slot that cannot be written still says so');
  p.ctx.AgvnSaves.fail = false;
  assert.strictEqual(enterMap(), 6, "the browser's count goes on");
  assert.strictEqual(files.get('mydata.rpgsave'), 'Z6');
  SM.remove('My Plugin Data');
  assert.ok(!files.has('mydata.rpgsave') && !('Khoá riêng' in browser) && !SM.exists('My Plugin Data'));

  // its data from before, in the browser only, while the folder already has saves: read, then kept as its file
  browser = { 'Khoá riêng': 'Z41' };
  p = page(files, browser);
  SM = mvEngine(p.ctx);
  p.start();
  enterMap = counterPlugin(SM);
  assert.strictEqual(enterMap(), 42);
  assert.strictEqual(files.get('mydata.rpgsave'), 'Z42');

  // MV: a plugin's data under a number below -1 is not the settings: each has its own file (11/12/2026)
  const start = (on, kept) => {
    p = page(on, kept);
    SM = mvEngine(p.ctx);
    p.start(); // before the plugins load, as the app's layer may be
    return { config: settings(SM), a: flagsPlugin(SM, -15, 'flags.rpgsave', 'Flags'), b: flagsPlugin(SM, -1001) };
  };
  files = new Map();
  browser = {};
  let g = start(files, browser);
  g.config.save(30);
  g.a.save({ ending: 1 });
  g.b.save({ cg: [7] });
  assert.strictEqual(g.config.volume(), 30, "a plugin's save leaves the settings alone");
  assert.deepStrictEqual([...files.keys()].sort(), ['config.rpgsave', 'file-1001.rpgsave', 'flags.rpgsave'],
    "the plugin's PC file, or one of its own when it names none");
  g.config.save(40);
  g = start(files, browser);
  assert.strictEqual(g.config.volume(), 40);
  assert.deepStrictEqual([g.a.read(), g.b.read()], [{ ending: 1 }, { cg: [7] }], 'the settings leave the plugins alone');
  assert.strictEqual(Object.keys(browser).length, 0);
  g.a.remove();
  assert.ok(!files.has('flags.rpgsave') && !SM.exists(-15) && files.has('config.rpgsave'));

  // a plugin's data the app kept in config.rpgsave until 0.1.148: found, and safe once the settings are saved
  files = new Map([['file1.rpgsave', 'Z{1}'], ['config.rpgsave', 'Z{"ending":2}']]);
  g = start(files, browser);
  assert.strictEqual(g.config.volume(), 100, 'no settings are left in there');
  assert.deepStrictEqual(g.a.read(), { ending: 2 });
  g.config.save(50);
  g = start(files, browser);
  assert.deepStrictEqual([g.config.volume(), g.a.read(), g.b.read()], [50, { ending: 2 }, {}]);
  // deleted by the plugin: not found there again
  files = new Map([['config.rpgsave', 'Z{"ending":2}']]);
  g = start(files, browser);
  g.a.remove();
  assert.deepStrictEqual(g.a.read(), {});
  // the settings are never taken for a plugin's data, nor removed with it
  files = new Map([['config.rpgsave', 'Z{"alwaysDash":true,"bgmVolume":60}']]);
  g = start(files, browser);
  assert.ok(!SM.exists(-15) && SM.load(-15) === '' && !SM.exists(-1001) && SM.load(-1001) === '');
  g.a.remove();
  g.b.remove();
  assert.strictEqual(g.config.volume(), 60);
  assert.deepStrictEqual([...files.keys()], ['config.rpgsave']);

  // the folder will not take them: the browser keeps each under a key of its own, the newest, and the game goes on
  files = new Map([['file1.rpgsave', 'Z{1}'], ['config.rpgsave', 'Z{"ending":2}']]);
  g = start(files, browser);
  p.ctx.AgvnSaves.fail = true;
  g.a.save({ ending: 3 });
  g.b.save({ cg: [8] });
  assert.deepStrictEqual(browser, { Flags: 'Z{"ending":3}', 'RPG Fileplugin-1001': 'Z{"cg":[8]}' }, "not the settings' key");
  assert.deepStrictEqual([g.a.read(), g.b.read()], [{ ending: 3 }, { cg: [8] }]);
  p.ctx.AgvnSaves.fail = false;
  g = start(files, browser);
  assert.deepStrictEqual([g.a.read(), g.b.read()], [{ ending: 3 }, { cg: [8] }]);
  assert.strictEqual(files.get('flags.rpgsave'), 'Z{"ending":3}', 'then its file');
  assert.strictEqual(files.get('file-1001.rpgsave'), 'Z{"cg":[8]}');

  // from before the saves were files: the settings go to their file, a plugin's data to its own when it had a key
  files = new Map();
  browser = { 'RPG Config': 'Z{"alwaysDash":false,"bgmVolume":20}', Flags: 'Z{"ending":4}' };
  g = start(files, browser);
  assert.deepStrictEqual([g.config.volume(), g.a.read(), g.b.read()], [20, { ending: 4 }, {}]);
  assert.deepStrictEqual([...files.keys()].sort(), ['config.rpgsave', 'flags.rpgsave']);

  // MZ: a plugin's own data has a name of its own, which may have a space
  files = new Map([['global.rmmzsave', 'pc']]);
  browser = {};
  p = page(files, browser);
  SM = mzEngine(p.ctx);
  p.start();
  await SM.saveToForage('My Data', 'zd');
  assert.strictEqual(files.get('My Data.rmmzsave'), 'zd');
  assert.strictEqual(await SM.loadFromForage('My Data'), 'zd');
  SM.filePath = function (name) { return this.fileDirectoryPath() + (name === 'Thành tựu' ? 'thanh-tuu' : name) + '.rmmzsave'; };
  await SM.saveToForage('Thành tựu', 'zt');
  assert.strictEqual(files.get('thanh-tuu.rmmzsave'), 'zt', "the plugin's PC file name");
  p.ctx.AgvnSaves.fail = true;
  await SM.saveToForage('My Data', 'zd2'); // the browser keeps it
  assert.strictEqual(browser['rmmzsave.4242.My Data'], 'zd2');
  assert.ok(!files.has('My Data.rmmzsave'));
  assert.strictEqual(await SM.loadFromForage('My Data'), 'zd2');
  await assert.rejects(SM.saveToForage('file2', 'z2'), 'a slot that cannot be written still says so');
  p.ctx.AgvnSaves.fail = false;
  await SM.removeForage('My Data');
  assert.ok(!('rmmzsave.4242.My Data' in browser) && !files.has('My Data.rmmzsave'));

  // a plugin that reads its own data as it loads, right after the engine and before data/System.json with the game's id:
  // as on a PC, where it is a file, or an error when there is none (an MZ game stopped at start here, 12/2026)
  const early = (on, kept, readOnly) => {
    p = page(on, kept, readOnly);
    SM = mzEngine(p.ctx);
    p.ctx.$dataSystem = null;
    p.ran();
    return SM.loadFromForage('Achievements');
  };
  assert.strictEqual(await early(new Map([['Achievements.rmmzsave', 'file']]), { 'rmmzsave.4242.Achievements': 'old' }), 'file');
  files = new Map();
  assert.strictEqual(await early(files, { 'rmmzsave.4242.Achievements': 'old', 'rmmzsave.4242.file1': 'z1' }), 'old');
  assert.deepStrictEqual([...files.keys()].sort(), ['Achievements.rmmzsave', 'file1.rmmzsave'], 'the browser\'s, as files');
  assert.strictEqual(await early(new Map(), { 'rmmzsave.4242.Achievements': 'old' }, true), 'old', 'saves in the browser');
  for (const readOnly of [false, true]) {
    await assert.rejects(early(new Map(), {}, readOnly), /Savefile not found/, 'the first run, as on a PC');
    assert.ok(!SM.forageExists('Achievements') && p.ctx.$dataSystem === null);
    await SM.saveToForage('Achievements', 'new');
    assert.strictEqual(await SM.loadFromForage('Achievements'), 'new');
    SM.forageKey = name => 'mine.' + p.ctx.$dataSystem.advanced.gameId + '.' + name; // the next plugin's own
    p.ran();
    assert.strictEqual(SM.forageKey('a'), 'mine.4242.a');
    p.ctx.$dataSystem = { advanced: { gameId: 5 } };
    assert.strictEqual(await SM.loadFromForage('file9'), null, 'once the data is there: as before');
    assert.strictEqual(SM.forageKey('a'), 'mine.5.a');
  }
  p = page(new Map(), {}, true);
  p.ctx.data = { '/data/System.json': '{"packed":"..."}' }; // no id to read: an error the plugin can catch, no stop
  SM = mzEngine(p.ctx);
  p.ctx.$dataSystem = null;
  p.ran();
  await assert.rejects(SM.loadFromForage('Achievements'));
  // MV: from its file, not from the browser, before the first plugin
  p = page(new Map([['mydata.rpgsave', 'Z7']]), {});
  SM = mvEngine(p.ctx);
  p.ran();
  assert.strictEqual(counterPlugin(SM)(), 8);
  console.log('saves simulation OK');
})().catch(e => { console.error(e); process.exit(1); });
