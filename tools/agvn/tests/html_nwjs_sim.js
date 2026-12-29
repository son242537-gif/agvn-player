/* An NW.js page game around assets/agvn/html-compat.js (AgvnNwjsGame). Copyright (c) 2026 agvn.io - MIT License.
 * Run: node tools/agvn/tests/html_nwjs_sim.js */
const fs = require('fs'), vm = require('vm'), assert = require('assert');
const src = fs.readFileSync(require('path').join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn', 'html-compat.js'), 'utf8');

function page(nwjs, ownNw, more) {
  const store = {};
  const ctx = {
    console: { warn: () => {}, error: () => {}, log: () => {} },
    document: { title: 't' }, setInterval, clearInterval, setTimeout, Date, Error, TypeError, ReferenceError, String, Array, JSON,
    Object, encodeURI, Promise, URL, window: '{"width":1280}',
    localStorage: { getItem: k => (k in store ? store[k] : null), setItem: (k, v) => { store[k] = v; }, removeItem: k => { delete store[k]; } },
    XMLHttpRequest: function () { this.open = (m, u) => { this.u = u; }; this.overrideMimeType = () => {}; this.send = () => { this.status = this.u === '/package.json' ? 200 : 404; this.responseText = json; }; },
    location: { reloads: 0, reload() { this.reloads++; }, href: 'https://g/index.html', host: 'g' },
    addEventListener: () => {},
  };
  Object.assign(ctx, more);
  const json = `{"name":"lmb","main":"index.html","window":${ctx.window}}`;
  ctx.window = ctx;
  if (nwjs) ctx.__agvnNwjs = true;
  if (ownNw) ctx.nw = ownNw;
  vm.createContext(ctx);
  vm.runInContext(src, ctx);
  return ctx;
}

// RPG Maker (no __agvnNwjs): no `nw`, as before; require('nw.gui') still answers
const mv = page(false);
assert.strictEqual(typeof mv.nw, 'undefined');
assert.strictEqual(typeof mv.require('nw.gui').Window.get().enterFullscreen, 'function');

// an NW.js page game: scripts that use nw without asking go on
const g = page(true);
assert.strictEqual(typeof g.nw, 'object');
vm.runInContext(`
  var win = nw.Window.get();
  win.on('close', function () { this.close(true); }).on('minimize', function () {});
  win.enterFullscreen(); win.setAlwaysOnTop(false); win.resizeTo(1280, 720); win.show();
  nw.Screen.Init();
  var title = nw.App.manifest.name, width = nw.App.manifest.window.width;
  win.reload();
`, g);
assert.strictEqual(vm.runInContext('title', g), 'lmb');
assert.strictEqual(vm.runInContext('width', g), 1280);
assert.strictEqual(g.location.reloads, 1);
// saves through fs go to the browser, as for RPG Maker plugins
vm.runInContext(`require('fs').writeFileSync(nw.App.dataPath + 'save/slot1.json', '{"a":1}');`, g);
assert.strictEqual(vm.runInContext(`require('fs').readFileSync('/save/slot1.json')`, g), '{"a":1}');
// a page that already has nw keeps its own
const mine = { mine: true };
assert.strictEqual(page(true, mine).nw, mine);

// nw.Window.open: a launcher's page takes the only window; one beside a game that goes on does not, and nothing stops
function opens(script, more, nwjs) {
  const timers = [];
  let now = 1e6;
  const p = page(nwjs !== false, undefined, Object.assign({ Date: class extends Date { static now() { return now; } },
    setTimeout: (f, ms) => { timers.push({ f, at: now + (ms || 0) }); } }, more));
  vm.runInContext('var gui = require("nw.gui"), win = gui.Window.get();' + script, p);
  for (let t; (t = timers.sort((a, b) => a.at - b.at).shift()); t.f()) now = t.at;
  return p.location.href.replace('https://g/', '');
}
const HIDDEN = '{"show":false}';
assert.strictEqual(opens('nw.Window.open("a/b.html?c", {}, function (w) { w.focus(); win.close(true); });'), 'a/b.html?c', 'NW.js 0.13 on');
assert.strictEqual(opens('gui.Window.open("a.html").on("loaded", function () { this.show(); win.hide(); });'), 'a.html', '0.12');
assert.strictEqual(opens('win.hide(); nw.Window.open("a.html", function () {});'), 'a.html', 'hidden first');
assert.strictEqual(opens('nw.Window.open("a.html"); window.close();'), 'a.html');
assert.strictEqual(opens('nw.Window.open("a.html");', { window: HIDDEN }), 'a.html', 'package.json hides the launcher');
assert.strictEqual(opens('win.show(); nw.Window.open("a.html");', { window: HIDDEN }), 'index.html', 'shown since');
assert.strictEqual(opens('nw.Window.open("a.html");', { window: HIDDEN, document: { referrer: 'https://g/' } }), 'index.html', 'the page it went on to');
assert.strictEqual(opens('nw.Window.open("a.html"); setTimeout(function () { win.close(); }, 60000);'), 'index.html', 'the game goes on');
assert.strictEqual(opens('nw.Window.open("a.html", {}, function (w) { w.close(); win.close(); });'), 'index.html', 'closed again');
assert.strictEqual(opens('nw.Window.open("https://example.com/"); win.close();'), 'index.html', "not the game's page");
assert.strictEqual(opens('nw.Window.open("index.html"); win.close();'), 'index.html', 'itself: it would open for ever');
assert.strictEqual(opens('gui.Window.open("a.html").maximize();', {}, false), 'index.html', "RPG Maker's plugins");
console.log('html_nwjs_sim: ok');
