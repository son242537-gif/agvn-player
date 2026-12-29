/* require() of the files a page game ships itself (assets/agvn/html-node-files.js, asked by html-compat.js's require):
 * its own scripts and lists, found and run as Node does; one that is missing or fails is an empty object, as before.
 * Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const read = n => fs.readFileSync(path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn', n), 'utf8');

/** A page at {at} of a game that has {files}, with the app's scripts; {ctx.asked}: what it asked the app for. */
function page(files, at = '/index.html') {
  const asked = [], errors = [];
  const folder = p => p === '/' || Object.keys(files).some(f => f.startsWith(p + '/'));
  class XMLHttpRequest { // the app's answers: a file, "is it there" (HEAD), and what it is (/__agvn/fs/stat)
    open(method, url) { this.method = method; this.url = decodeURIComponent(url); }
    overrideMimeType() {}
    send() {
      asked.push(this.method + ' ' + this.url);
      const p = this.url.replace(/^\/__agvn\/fs\/stat/, ''), stat = p !== this.url;
      this.status = p in files || stat && folder(p) ? 200 : 404;
      this.responseText = this.status !== 200 || this.method === 'HEAD' ? ''
        : stat ? JSON.stringify({ dir: !(p in files), size: 1, mtime: 1 }) : files[p];
    }
  }
  const store = {};
  const ctx = {
    console: { warn: () => {}, error: text => errors.push(String(text)), log: () => {} }, XMLHttpRequest, setTimeout,
    setInterval: (f, ms) => setInterval(f, ms).unref(), clearInterval, // the script looks for the engine for a minute
    document: { title: 't', getElementById: () => null }, addEventListener: () => {},
    location: { pathname: encodeURI(at), origin: 'https://g1.agvn.game', href: 'https://g1.agvn.game' + at },
    localStorage: { getItem: k => k in store ? store[k] : null, setItem: (k, v) => { store[k] = v; }, removeItem: k => { delete store[k]; } },
  };
  ctx.window = ctx;
  vm.createContext(ctx);
  ['html-steam.js', 'html-node-files.js', 'html-compat.js'].forEach(n => vm.runInContext(read(n), ctx));
  asked.length = 0;
  return { ctx, asked, errors, missing: ctx.__agvnMissingModules, run: code => vm.runInContext(code, ctx) };
}

// a plugin's own script and its own list: the ending is found, exports are Node's, and each is read once
let g = page({
  '/js/libs/math.js': '#!/usr/bin/env node\nthis.own = this === exports && module.exports === exports;\nexports.add = (a, b) => a + b;\n'
    + 'exports.where = [__filename, __dirname, module.id, module.loaded, typeof module.parent];',
  '/js/libs/class.js': 'module.exports = class Hero { name() { return "An"; } };',
  '/data/list.json': '\uFEFF{"a": [1, 2]}',
});
assert.strictEqual(g.run('require("./js/libs/math").add(1, 2)'), 3);
assert.deepStrictEqual([...g.run('require("./js/libs/math.js").where')], ['/js/libs/math.js', '/js/libs', '/js/libs/math.js', false, 'object']);
assert.strictEqual(g.run('require("./js/libs/math").own'), true);
assert.strictEqual(g.run('new (require(".\\\\js\\\\libs\\\\class"))().name()'), 'An');
assert.deepStrictEqual([...g.run('require("./data/list.json").a')], [1, 2]);
assert.ok(g.run('require("./data/list") === require("/data/list.json")'), 'one list, whatever its name');
assert.deepStrictEqual([g.asked.filter(a => /^GET \/(js|data)/.test(a)), [...g.missing], g.errors],
  [['GET /js/libs/math.js', 'GET /js/libs/class.js', 'GET /data/list.json'], [], []], 'each read once');

// what games ask for: a path made with path, a .cjs, `window`, and the page keeps no name of the script
g = page({
  '/js/plugins/vendor/pad.umd.cjs': '(function (root, make) { if (typeof exports === "object" && typeof module !== "undefined") make(exports);'
    + ' else make(root.Pad = {}); })(this, function (e) { e.pads = () => window.pads; });',
  '/data/Classes.json': '[null, {"id": 1}]', '/lib/jquery.min.js': 'module.exports = window.document ? function $() {} : null; const global = 1; var leak = 2;',
});
g.run(`var fs = require('fs'), path = require('path'), root = path.dirname(process.mainModule.filename);
  var file = path.join(root, 'js', 'plugins', 'vendor', 'pad.umd.cjs'), pads = 2;
  var pad = fs.existsSync(file) ? require(file) : null, classes = require(path.resolve('index.html', '../data/Classes.json'));
  window.jQuery = window.$ = require('./lib/jquery.min.js');`);
assert.deepStrictEqual([g.run('pad.pads()'), g.run('classes[1].id'), g.run('typeof $')], [2, 1, 'function']);
assert.strictEqual(g.run('[typeof module, typeof exports, typeof global, typeof leak, typeof Pad].join()'),
  'undefined,undefined,undefined,undefined,undefined', 'a script the page loads next must not take it for Node');

// files that ask for others: from their own folder, Node's own names, Steam's, and two that need each other
g = page({
  '/js/a.js': 'exports.early = 1; exports.b = require("./sub/b"); exports.late = 2;',
  '/js/sub/b.js': 'const a = require("../a"); module.exports = { early: a.early, late: a.late, fs: typeof require("fs").readFileSync,'
    + ' steam: typeof require("./greenworks-win64").initAPI, up: require("../../data/x.json").x };',
  '/data/x.json': '{"x": 5}',
});
assert.deepStrictEqual({ ...g.run('require("./js/a").b') }, { early: 1, late: undefined, fs: 'function', steam: 'function', up: 5 });
assert.strictEqual(g.run('require("./js/a").late'), 2);

// one that fails: empty as before, named in the console with its own line, run once, and what needs it goes on
g = page({
  '/js/bad.js': 'window.runs = (window.runs || 0) + 1;\nexports.half = 1;\nundefined.x;',
  '/js/syntax.js': 'export default 1;', '/data/bad.json': '{"a": 1,}', '/js/user.js': 'exports.bad = require("./bad"); exports.ok = 1;',
});
assert.strictEqual(g.run('JSON.stringify([require("./js/bad"), require("./js/bad.js"), require("./js/syntax"), require("./data/bad.json"),'
  + ' require("./js/user")])'), '[{},{},{},{},{"bad":{},"ok":1}]');
assert.strictEqual(g.ctx.runs, 1);
assert.match(g.errors[0], /\/js\/bad\.js \(require\("\.\/js\/bad"\)\): TypeError: [^]*bad\.js:3/, 'the file, its error and its line');
assert.deepStrictEqual([...g.missing], ['./js/bad', './js/bad.js', './js/syntax', './data/bad.json', './bad']);

// one the game has not: empty and told, as before, and asked for once however often the plugin does
g = page({ '/js/libs/native.node': 'MZ', '/js/libs/readme.txt': 'x' });
const names = ['./js/none', './js/libs/native.node', './js/libs/native', './js/libs/readme.txt', 'vm', '..', '../../up', './js/libs'];
assert.strictEqual(g.run(`JSON.stringify(${JSON.stringify(names)}.map(require))`), JSON.stringify(names.map(() => ({}))));
assert.deepStrictEqual([...g.missing], names);
assert.ok(!g.asked.some(a => a.startsWith('GET /') && !a.startsWith('GET /__agvn/')), 'a look tells the app of no missing file');
g.asked.length = 0;
g.run(`for (let i = 0; i < 60; i++) ${JSON.stringify(names)}.forEach(n => require(n));`);
assert.strictEqual(g.asked.length, 0, 'a plugin that asks in every frame costs nothing');

// packages in node_modules: package.json's main (a file, a folder, itself, none), a package inside another, one further up
g = page({
  '/node_modules/one/package.json': '{"main": "lib/main"}', '/node_modules/one/lib/main.js': 'module.exports = "one " + require("inner") + require("two");',
  '/node_modules/one/node_modules/inner/index.js': 'module.exports = "inner ";',
  '/node_modules/two/package.json': '{"main": "./dist/"}', '/node_modules/two/dist/index.js': 'module.exports = "two";',
  '/node_modules/self/package.json': '{"main": "."}', '/node_modules/self/index.js': 'module.exports = "self";',
  '/node_modules/@me/part/package.json': '{', '/node_modules/@me/part/index.json': '"part"', '/node_modules/file.js': 'module.exports = "file";',
  '/node_modules/empty/readme.md': '',
});
assert.deepStrictEqual([...g.run('["one", "self", "@me/part", "file", "two/dist"].map(require)')], ['one inner two', 'self', 'part', 'file', 'two']);
assert.strictEqual(g.run('JSON.stringify(require("empty"))'), '{}');

// a page in a folder of its own (Electron): its files are beside it, else in the game's folder
g = page({ '/my app/lib/a.js': 'module.exports = "beside";', '/lib/a.js': 'module.exports = "root";', '/lib/b.js': 'module.exports = "game";' }, '/my app/index.html');
assert.deepStrictEqual([...g.run('["./lib/a", "./lib/b", "../lib/a"].map(n => require(n))')], ['beside', 'game', 'root']);

// a file the game wrote itself is read too, and a page with its own require (require.js) keeps it
g = page({});
g.run('require("fs").writeFileSync("save/options.json", JSON.stringify({ se: 80 }))');
assert.strictEqual(g.run('require("./save/options").se'), 80);

console.log('html_node_files_sim ok');
