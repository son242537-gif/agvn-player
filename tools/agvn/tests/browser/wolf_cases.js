/* A WOLF RPG game on the app's page for it (wolf.html), with a stand-in for wolf-web that does what wolf-web 0.9.5 does of
 * all that the page leans on (docs/ and web/ of its repository, read 29/12/2026): it wants a page with memory shared
 * between threads, a worker and a canvas it may hand over, reads the game's files in parts through readFile, hears keys on
 * the window and a pointer on the canvas, and gives its saves as Base64 with a number to say back.
 * Copyright (c) 2026 agvn.io - MIT License. What a case is: page_cases.js. */
const assert = require('assert');

const ENGINE = `const here = name => new URL(name, import.meta.url).href;
export async function create(o) {
  if (!crossOriginIsolated || typeof SharedArrayBuffer !== 'function') throw new Error('WOLF_ISOLATION_REQUIRED');
  if (!o.files.some(f => f.path === 'Data/BasicData/Game.dat')) throw new Error('WOLF_GAME_DATA_NOT_FOUND');
  o.canvas.transferControlToOffscreen();
  const worker = new Worker(here('wolf-worker.mjs'), { type: 'module' }), memory = new SharedArrayBuffer(4);
  const shared = await new Promise(done => { worker.onmessage = e => done(e.data); worker.postMessage(memory); });
  const parts = await Promise.all(o.files.map(f => o.readFile(f.path, 1, f.sizeBytes - 1)));
  const read = parts.map(p => [p.constructor.name, new TextDecoder().decode(p)]);
  const loaded = await Promise.all([here('wolf_bg.wasm'), o.fontURL, o.soundfontURL].map(u => fetch(u).then(r => r.ok)));
  const heard = [], saves = {};
  addEventListener('keydown', e => heard.push(e.code));
  for (const type of ['pointerdown', 'pointerup'])
    o.canvas.addEventListener(type, e => heard.push(type + ' ' + e.pointerType + ' ' + e.button));
  let revision = 0, told = 0;
  window.wolf = { shared: [shared, new Int32Array(memory)[0]], files: o.files, read, loaded, heard, restore: o.restore, identity: o.identity,
    save(path, data) { if (data === null) delete saves[path]; else saves[path] = data; revision++; }, told: () => told, fail: () => o.onFailure(new Error('WOLF_RUNTIME')) };
  return { status: () => ({ progress: revision > 0, revision: String(revision), changed: revision > told }),
    async export() { return { revision: String(revision), snapshot: { format: 'wolf-save-files', version: 1, scope: o.identity,
      files: Object.keys(saves).map(path => ({ path, data: saves[path] })) } }; },
    acknowledge(r) { told = Number(r); } };
}`;
const WORKER = `onmessage = e => { Atomics.store(new Int32Array(e.data), 0, 7); postMessage(crossOriginIsolated); };`;
const FILES = { 'Game.exe': 'MZ', 'Data/BasicData/Game.dat': 'xwolf', 'Data/地図 100%.mps': 'xmap', 'Save/SaveData01.sav': 'PC',
  'wolf-web/wolf.mjs': ENGINE, 'wolf-web/wolf-worker.mjs': WORKER, 'wolf-web/wolf_bg.wasm': 'x', 'wolf-web/font.ttf': 'x' };

module.exports = [{
  name: 'a WOLF RPG game starts with shared memory, reads its files, hears the keys and keeps its saves', files: FILES,
  async run(p) {
    await p.until('window.__agvnPlayer.shown');
    assert.deepStrictEqual(await p.eval('wolf.shared'), [true, 7]);
    assert.deepStrictEqual(await p.eval('wolf.files.map(f => f.path).sort()'), ['Data/BasicData/Game.dat', 'Data/地図 100%.mps']);
    assert.deepStrictEqual(await p.eval('wolf.read.sort()'), [['Uint8Array', 'map'], ['Uint8Array', 'wolf']]);
    assert.deepStrictEqual(await p.eval('wolf.loaded'), [true, true, true]);
    assert.strictEqual(await p.eval('wolf.restore === undefined && window.__agvnFatal === undefined'), true);
    const keys = `var c = document.activeElement, at = { bubbles: true, clientX: 5, clientY: 5, button: 2 };
      c.dispatchEvent(new KeyboardEvent('keydown', { code: 'KeyZ', bubbles: true }));
      c.dispatchEvent(new MouseEvent('mousedown', at)); c.dispatchEvent(new MouseEvent('mouseup', at)); wolf.heard`;
    assert.deepStrictEqual(await p.eval(keys), ['KeyZ', 'pointerdown mouse 2', 'pointerup mouse 2']);
    const size = 'var r = document.getElementById("game").getBoundingClientRect(); [r.width === innerWidth, r.height === innerHeight]';
    assert.deepStrictEqual(await p.eval(size), [true, true]);
    // the app cannot write: nothing is said back, and it is written once there is room
    await p.eval('AgvnWolfSaves.full = true; wolf.save("save/savedata01.sav", "AAEC"); wolf.save("save/system.sav", "AAED"); 0');
    await p.until('wolf.told() === 0 && !AgvnWolfSaves.kept()["save/savedata01.sav"]');
    await new Promise(done => setTimeout(done, 1300));
    assert.strictEqual(await p.eval('wolf.told()'), 0);
    assert(p.log.some(l => l.includes('a save could not be written')), p.log.join('\n'));
    await p.eval('AgvnWolfSaves.full = false; 0');
    await p.until('wolf.told() === 2');
    await p.eval('wolf.save("save/system.sav", null); 0');
    await p.until('wolf.told() === 3');
    assert.deepStrictEqual(await p.eval('AgvnWolfSaves.kept()'), { 'save/savedata01.sav': 'AAEC' });
    // the next time the game starts
    await p.eval('window.old = true; location.reload(); 0');
    await p.until('!window.old && window.__agvnPlayer.shown');
    assert.deepStrictEqual(await p.eval('wolf.restore'), { format: 'wolf-save-files', version: 1, scope: 'agvn',
      files: [{ path: 'save/savedata01.sav', data: 'AAEC' }] });
    await p.eval('wolf.fail(); 0');
    assert.strictEqual(await p.eval('window.__agvnFatal'), 'WOLF_RUNTIME');
  },
}, {
  name: 'a WOLF RPG game that cannot start says so', files: { 'Game.exe': 'MZ', 'Data/a.txt': 'xx', 'wolf-web/wolf.mjs': ENGINE },
  async run(p) {
    await p.until('window.__agvnFatal === "WOLF_GAME_DATA_NOT_FOUND"');
    assert(p.log.some(l => l.includes('WOLF RPG: WOLF_GAME_DATA_NOT_FOUND')), p.log.join('\n'));
  },
}];
