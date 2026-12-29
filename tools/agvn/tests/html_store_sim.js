/* A page game's localStorage and the file the app keeps of it: assets/agvn/html-store.js around a storage and the app's
 * window.AgvnPageStore. AgvnHtmlStoreTest has the app's side, browser/store_cases.js a real browser's storage.
 * Copyright (c) 2026 agvn.io - MIT License. Run: node tools/agvn/tests/html_store_sim.js */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const src = fs.readFileSync(path.join(__dirname, '../../../app/src/main/assets/agvn/html-store.js'), 'utf8');

/** What goes over to Java and back: UTF-8, in which half a letter is lost; Java's null comes back as undefined. */
const over = text => text === null ? null : Buffer.from(String(text)).toString();
/** JSON of a WebView before Chrome 72, which wrote half a letter as it is. */
const JSON71 = { parse: JSON.parse, stringify: text => JSON.stringify(text)
  .replace(/\\u(d[89a-f]..)/g, (all, hex) => String.fromCharCode(parseInt(hex, 16))) };

/** The app, whose file holds {data} (null: no file); {mark}: the player had it put there. */
function app(data = null, mark = false) {
  const a = { data, mark, calls: [], puts: 0, saved: null, entries: {}, begun: false };
  a.file = () => data === null ? null : typeof data === 'string' ? data : JSON.stringify({ agvnPageSave: 1, time: 1, data });
  a.AgvnPageStore = {
    read(empty) { a.calls.push('read ' + empty); return a.mark || empty && !a.begun && data !== null ? over(a.file()) : undefined; },
    taken(whole) { a.calls.push('taken ' + whole); a.mark = false; },
    begin() { a.begun = true; a.entries = {}; },
    put(key, value) { a.puts++; if (value === null) delete a.entries[over(key)]; else a.entries[over(key)] = over(value); },
    done(now) { if (now) a.calls.push('now'); a.saved = JSON.parse('{' + Object.entries(a.entries).map(e => e.join(':')).join() + '}'); },
  };
  return a;
}

/** A page of the game, whose storage is {kept} (at most {room} letters); {top}: false in a frame. */
function open(a, kept, { room = Infinity, top = true, storage = true } = {}) {
  class Storage {
    get length() { return kept.size; }
    key(i) { return [...kept.keys()][i] ?? null; }
    getItem(k) { return kept.has(String(k)) ? kept.get(String(k)) : null; }
    setItem(k, v) {
      const all = [...kept].reduce((n, [key, value]) => key === String(k) ? n : n + key.length + value.length, 0);
      if (all + String(k).length + String(v).length > room) throw new Error('QuotaExceededError');
      kept.set(String(k), String(v));
    }
    removeItem(k) { kept.delete(String(k)); }
    clear() { kept.clear(); }
  }
  const store = new Storage(), heard = { visibilitychange: [], pagehide: [] }, ticks = [], said = [];
  const localStorage = new Proxy(store, { // localStorage.name = x, delete localStorage.name
    get: (t, k) => k in store ? typeof store[k] === 'function' ? store[k].bind(store) : store[k] : kept.get(k),
    set: (t, k, v) => { store.setItem(k, v); return true; },
    deleteProperty: (t, k) => { store.removeItem(k); return true; },
  });
  const ctx = { console: { warn: m => said.push(m) }, JSON: JSON71, Storage, document: { hidden: false }, AgvnPageStore: a && a.AgvnPageStore,
    setInterval: (f, ms) => ticks.push([f, ms]), addEventListener: (type, f) => heard[type].push(f) };
  Object.defineProperty(ctx, 'localStorage', { get() { if (!storage) throw new Error('SecurityError'); return localStorage; } });
  ctx.window = ctx;
  ctx.top = top ? ctx : {};
  vm.createContext(ctx);
  vm.runInContext(src, ctx);
  return { ctx, localStorage, said, ticks, tick: () => ticks.forEach(([f]) => f()), heard,
    leave(type) { ctx.document.hidden = type === 'visibilitychange'; heard[type].forEach(f => f()); } };
}
const all = kept => Object.fromEntries(kept);

// the storage was cleared: the saves are there before the game's first script, and the file follows from then on
let a = app({ slot1: 'a', config: '{"bgm":1}' }), kept = new Map(), p = open(a, kept);
assert.deepStrictEqual(all(kept), { slot1: 'a', config: '{"bgm":1}' });
assert.deepStrictEqual(a.calls, ['read true', 'taken true']);
assert.strictEqual(p.ticks.length, 1);
assert.strictEqual(p.ticks[0][1], 2000);
p.localStorage.setItem('slot2', 'b');
p.localStorage.slot3 = 'c';
delete p.localStorage.slot1;
p.tick();
assert.deepStrictEqual(a.saved, { config: '{"bgm":1}', slot2: 'b', slot3: 'c' });
assert.strictEqual(a.puts, 3);
p.tick();
assert.strictEqual(a.puts, 3, 'nothing changed, nothing goes over');
p.localStorage.slot3 = 'd';
p.localStorage.removeItem('slot2');
p.tick();
assert.strictEqual(a.puts, 5, 'only what changed goes over');
assert.deepStrictEqual(a.saved, { config: '{"bgm":1}', slot3: 'd' });
p.localStorage.clear();
p.tick();
assert.deepStrictEqual(a.saved, {});
p = open(a, kept); // the game loads its page again
assert.deepStrictEqual(all(kept), {}, 'what the game deleted does not come back');

// a page that has saves keeps them, unless the player had others put back
a = app({ slot: 'old' });
kept = new Map([['slot', 'new']]);
p = open(a, kept);
p.tick();
assert.deepStrictEqual([all(kept), a.saved, a.calls], [{ slot: 'new' }, { slot: 'new' }, ['read false']]);
a = app({ slot: 'put back' }, true);
kept = new Map([['slot', 'new'], ['slot 2', 'x']]);
p = open(a, kept);
p.tick();
assert.deepStrictEqual([all(kept), a.saved], [{ slot: 'put back' }, { slot: 'put back' }]);

// any text goes over and back as it is: halves of letters (packed saves), quotes, lines, a name objects have
const odd = { 'half \ud800 of \udfff': 'x\udc00\ud83d\ude00\ud83d', '"\\\n\u2028\0': '"\\\n\u2028\0\u00a0', empty: '', '': 'no name' };
a = app();
kept = new Map(Object.entries(odd).concat([['__proto__', 'own']]));
p = open(a, kept);
p.tick();
const file = '{"data":{' + Object.entries(a.entries).map(e => e.join(':')).join() + '}}';
const again = new Map();
open(app(file), again);
assert.deepStrictEqual([...again].sort(), [...kept].sort());

// a file that cannot be used, or is too large, leaves the page as it was
for (const [data, room] of [['{"data":{"slot":"cut of'], ['{}'], ['{"data":{"slot":1}}'], [{ slot: 'x'.repeat(99) }, 50]]) {
  a = app(data, true);
  kept = new Map([['mine', 'here'], ['mine 2', 'too']]);
  p = open(a, kept, { room });
  assert.deepStrictEqual([all(kept), a.calls], [{ mine: 'here', 'mine 2': 'too' }, ['read false', 'taken false']]);
  assert.strictEqual(p.said.length, 1);
  p.tick();
  assert.deepStrictEqual(a.saved, { mine: 'here', 'mine 2': 'too' }, 'and is copied from then on');
}

// the page is being left: at once, with what the game saves in that moment
a = app();
kept = new Map();
p = open(a, kept);
p.leave('visibilitychange');
p.localStorage.slot = 'on leaving';
p.leave('pagehide');
assert.deepStrictEqual([a.calls, a.saved], [['read true', 'now', 'now'], { slot: 'on leaving' }]);
p.ctx.document.hidden = false;
p.heard.visibilitychange.forEach(f => f());
assert.strictEqual(a.calls.length, 3, 'coming back is no leaving');

// scripts after it may show a page another storage (html-compat.js); the file has the browser's
a = app();
kept = new Map([['agvn_fs:save.dat', 'x']]);
p = open(a, kept);
vm.runInContext('Storage.prototype.key = Storage.prototype.getItem = () => null;'
  + ' Object.defineProperty(Storage.prototype, "length", { get: () => 0 });', p.ctx);
p.tick();
assert.deepStrictEqual(a.saved, { 'agvn_fs:save.dat': 'x' });

// no part of it where it has none, and no error of its own in the game
for (const [with_, how] of [[null, {}], [app({ slot: 'x' }), { top: false }], [app({ slot: 'x' }), { storage: false }]]) {
  p = open(with_, new Map(), how);
  assert.strictEqual(p.ticks.length + p.said.length + (with_ ? with_.calls.length : 0), 0);
}
a = app();
p = open(a, new Map([['slot', 'x']]));
a.AgvnPageStore.done = () => { throw new Error('the app is gone'); };
p.tick();
p.tick();
assert.strictEqual(p.said.length, 1, 'told once');
console.log('ok');
