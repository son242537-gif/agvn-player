/* Games of Unity and Godot exported for the web, which count on what their web server does: unpack its .gz files, let
 * threads share memory. Copyright (c) 2026 agvn.io - MIT License. A few lines in place of the engines'; cases as in
 * page_cases.js. */
const assert = require('assert'), { gzipSync } = require('zlib');
const { page } = require('./samples.js');

/** The smallest WebAssembly module there is: its mark and its version. */
const WASM = Buffer.from('0061736d01000000', 'hex'), DATA = Buffer.from('what the game is made of');

module.exports = [{
  name: 'a Unity game packed for a web server starts',
  files: {
    'index.html': page('', '<script src="Build/Game.loader.js"></script><script>createUnityInstance("Build/Game");</script>'),
    'Build/Game.loader.js': `function createUnityInstance(build) { // as Unity 2020 or later: it names the packed files
      var framework = document.createElement('script');
      framework.src = build + '.framework.js.gz';
      framework.onload = function () {
        Promise.all([fetch(build + '.data.gz').then(r => r.text()), WebAssembly.instantiateStreaming(fetch(build + '.wasm.gz'))])
          .then(all => { window.started = unityFramework(all[0]); }, e => { window.started = String(e); }); };
      document.body.appendChild(framework); }`,
    'Build/Game.framework.js.gz': gzipSync('function unityFramework(data) { return "đã chạy: " + data; }'),
    'Build/Game.data.gz': gzipSync(DATA), 'Build/Game.wasm.gz': gzipSync(WASM),
  },
  async run(p) { assert.strictEqual(await p.until('window.started'), 'đã chạy: ' + DATA); },
}, {
  name: 'a file that is there only as .gz is found by its name, a game that unpacks its own .gz gets it packed',
  files: { 'index.html': page(''), 'data/a.json.gz': gzipSync('{"level": 7}'), 'data/b.json.gz': gzipSync('{"level": 8}'),
    'data/c.json.gz': 'no such thing' },
  async run(p) {
    assert.strictEqual(await p.eval('fetch("data/a.json").then(r => r.json()).then(o => o.level)'), 7);
    assert.strictEqual(await p.eval(`fetch("data/b.json.gz").then(r => new Response(r.body.pipeThrough(new DecompressionStream('gzip'))).json())
      .then(o => o.level)`), 8);
    assert.strictEqual(await p.eval('fetch("data/c.json").then(r => r.status)'), 404);
  },
}, {
  name: 'a Godot game made with threads shares its memory with them',
  files: { 'worker.js': 'onmessage = e => { new Int32Array(e.data.buffer)[0] = 42; postMessage(crossOriginIsolated); };',
    'index.html': page('', '<script>const GODOT_CONFIG = {}, GODOT_THREADS_ENABLED = true;</script>') },
  async run(p) {
    assert.strictEqual(await p.eval('crossOriginIsolated'), true);
    assert.deepStrictEqual(await p.eval(`new Promise(done => { var memory = new WebAssembly.Memory({ initial: 1, maximum: 1, shared: true });
      var worker = new Worker('worker.js'); worker.onmessage = e => done([e.data, new Int32Array(memory.buffer)[0]]);
      worker.onerror = e => done(e.message); worker.postMessage(memory); })`), [true, 42]);
  },
}, {
  name: 'any other game is answered as before, without shared memory',
  files: { 'index.html': page('', '<script>const GODOT_CONFIG = {}, GODOT_THREADS_ENABLED = false;</script>') },
  async run(p) { assert.strictEqual(await p.eval('crossOriginIsolated'), false); },
}];
