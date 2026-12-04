/* Checks assets/agvn/html-recover.js: play() interrupted before it starts (AbortError) no longer leaves a promise
 * nobody caught, which stops an RPG Maker MZ game; a WebGL context that stays lost loads the page again once, with
 * pictures capped at 2048 px, and a second loss soon after is said, not answered with another reload.
 * Run: node tools/agvn/tests/html_recover_sim.js. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const src = fs.readFileSync(path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn',
  'html-recover.js'), 'utf8');

/** A page: its clock, timers, storage (kept across reloads when passed in), listeners and what it did. */
function page(storage, texts) {
  const p = { now: 1000000, timers: [], listeners: {}, reloads: 0, lines: [], logs: [], visibility: 'visible' };
  function Media() {}
  Media.prototype.play = function () { return this.result; };
  const make = () => ({ style: {}, textContent: '', parentNode: null });
  const body = { appendChild: d => { d.parentNode = body; p.lines.push(d); }, removeChild: d => { d.gone = true; } };
  const document = {
    body, createElement: make,
    get visibilityState() { return p.visibility; },
    addEventListener: (type, fn) => { (p.listeners[type] = p.listeners[type] || []).push(fn); },
  };
  const log = kind => m => p.logs.push(kind + ': ' + m);
  const ctx = {
    HTMLMediaElement: Media, document, sessionStorage: storage, __agvnText: texts,
    console: { log: log('log'), warn: log('warn'), error: log('error') },
    location: { reload: () => { p.reloads++; } },
    setTimeout: (fn, ms) => { p.timers.push({ fn, at: p.now + ms }); return p.timers.length; },
    clearTimeout: id => { if (p.timers[id - 1]) p.timers[id - 1].fn = null; },
    addEventListener: (type, fn) => { (p.listeners['window.' + type] = p.listeners['window.' + type] || []).push(fn); },
    Date: { now: () => p.now }, JSON, Math, Promise,
  };
  ctx.window = ctx;
  vm.createContext(ctx);
  vm.runInContext(src, ctx, { filename: 'html-recover.js' });
  vm.runInContext(src, ctx); // loaded twice: wrapped once
  p.ctx = ctx;
  p.Media = Media;
  p.fire = type => (p.listeners[type] || []).forEach(fn => fn({ type }));
  p.pass = ms => {
    p.now += ms;
    p.timers.filter(t => t.fn && t.at <= p.now).forEach(t => { const fn = t.fn; t.fn = null; fn(); });
  };
  return p;
}

function memory() {
  const kept = {};
  return { kept, getItem: k => (k in kept ? kept[k] : null), setItem: (k, v) => { kept[k] = String(v); } };
}

(async () => {
  // 1. play(): AbortError ends quietly, once said; any other error and a success are as before
  {
    const p = page(memory());
    const media = new p.Media();
    const abort = Object.assign(new Error('The play() request was interrupted by a call to pause().'),
      { name: 'AbortError' });
    media.result = Promise.reject(abort);
    assert.strictEqual(await media.play(), undefined, 'no promise left for MZ to stop on');
    media.result = Promise.reject(abort);
    await media.play();
    assert.strictEqual(p.logs.filter(l => l.includes('AbortError')).length, 1);
    const refused = Object.assign(new Error('not allowed'), { name: 'NotAllowedError' });
    media.result = Promise.reject(refused);
    await assert.rejects(media.play(), e => e === refused);
    media.result = Promise.resolve('playing');
    assert.strictEqual(await media.play(), 'playing');
    media.result = undefined; // an old browser's play() gives no promise
    assert.strictEqual(media.play(), undefined);
  }

  // 2. the context comes back by itself: nothing is loaded again
  {
    const p = page(memory());
    assert.strictEqual(p.listeners.webglcontextlost.length, 1, 'loaded twice, listening once');
    p.fire('webglcontextlost');
    p.pass(3000);
    p.fire('webglcontextrestored');
    p.pass(60000);
    assert.strictEqual(p.reloads, 0);
    assert.strictEqual(p.ctx.__agvnTextureCap, undefined);
  }

  // 2. it stays lost: one reload, then a capped page that says so; a loss soon after is said and "Tự sửa lỗi" told
  {
    const storage = memory();
    let p = page(storage);
    p.fire('webglcontextlost');
    p.pass(4999);
    assert.strictEqual(p.reloads, 0, 'not before 5 s');
    p.pass(1);
    assert.strictEqual(p.reloads, 1);
    const reloadedAt = p.now;

    p = page(storage, { glReloaded: 'reloaded (in the app\'s language)' });
    p.now = reloadedAt + 2000;
    assert.strictEqual(p.ctx.__agvnTextureCap, 2048, 'html-compat.js shrinks pictures to this');
    p.fire('window.load');
    assert.deepStrictEqual(p.lines.map(d => d.textContent), ['reloaded (in the app\'s language)']);
    p.pass(9000);
    assert.ok(p.lines[0].gone, 'the line goes after some seconds');
    assert.strictEqual(page(storage).lines.length, 0, 'said once');

    p.now = reloadedAt + 60000;
    p.fire('webglcontextlost');
    p.pass(5000);
    assert.strictEqual(p.reloads, 0, 'not loaded again within 3 minutes');
    assert.ok(/Máy không giữ được bộ nhớ đồ họa/.test(p.ctx.__agvnFatal));
    assert.ok(p.lines[p.lines.length - 1].textContent === p.ctx.__agvnFatal && !p.lines[p.lines.length - 1].gone);

    p = page(storage);
    p.now = reloadedAt + 200000;
    p.fire('webglcontextlost');
    p.pass(5000);
    assert.strictEqual(p.reloads, 1, 'much later: loaded again');
  }

  // 2. lost while the app is in the background: the 5 s count from when the page shows again
  {
    const p = page(memory());
    p.visibility = 'hidden';
    p.fire('webglcontextlost');
    p.pass(600000);
    assert.strictEqual(p.reloads, 0);
    p.visibility = 'visible';
    p.fire('visibilitychange');
    p.pass(2000);
    p.fire('webglcontextrestored'); // the browser gives it back as the page shows
    p.pass(10000);
    assert.strictEqual(p.reloads, 0);
    p.visibility = 'hidden';
    p.fire('webglcontextlost');
    p.pass(1000);
    p.visibility = 'visible';
    p.fire('visibilitychange');
    p.pass(5000);
    assert.strictEqual(p.reloads, 1);
  }

  // a page without storage: logged, never reloaded (it could not tell a second loss from the first)
  {
    const p = page({ getItem: () => { throw new Error('denied'); }, setItem: () => { throw new Error('denied'); } });
    p.fire('webglcontextlost');
    p.pass(5000);
    assert.strictEqual(p.reloads, 0);
  }
  console.log('html_recover_sim: ok');
})().catch(e => { console.error(e); process.exit(1); });
