/* Checks what fs of assets/agvn/html-compat.js gives a page game for a file that is no text: its bytes, as Node does,
 * where a read with no encoding gave the UTF-8 text and lost them ("incorrect header check", 12/2026); a text file is
 * still a text. The page's XMLHttpRequest decodes as Chrome does (measured 29/12/2026) and leaves out a Range's first
 * bytes as WebView does. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path'), node = require('zlib');
const dir = path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn');

const packed = node.deflateSync(Buffer.from(JSON.stringify({ title: 'trò chơi', list: Array.from({ length: 300 }, (_, i) => i * 7919) })));
const every = Buffer.from(Array.from({ length: 256 }, (_, i) => i));
const bom = { le: Buffer.from([0xff, 0xfe]), be: Buffer.from([0xfe, 0xff]), utf8: Buffer.from([0xef, 0xbb, 0xbf]) };
const files = {
  '/data/pack.bin': packed,
  '/data/every.bin': every,
  '/data/le.bin': Buffer.concat([bom.le, every]), // starts as UTF-16 text does, and is none
  '/data/be.bin': Buffer.concat([bom.be, every]),
  '/data/utf16.txt': Buffer.concat([bom.le, Buffer.from('chữ', 'utf16le')]),
  '/data/ascii-le.txt': Buffer.concat([bom.le, Buffer.from('a=1', 'utf16le')]), // no letter shows that it had a mark
  '/data/ascii-be.txt': Buffer.concat([bom.be, Buffer.from('a=1', 'utf16le').swap16()]),
  '/data/ascii-mark.json': Buffer.concat([bom.utf8, Buffer.from('{"a":1}')]),
  '/data/only-mark.txt': bom.le,
  '/data/ascii.txt': Buffer.from('a=1\r\n'),
  '/data/patched.txt': Buffer.from('a=2'), // from an Electron game's patch folder: the size told is the archive's file's
  '/data/sjis.txt': Buffer.from([0x83, 0x51, 0x81, 0x5b, 0x83, 0x80]), // "ゲーム" in Shift_JIS
  '/data/text.json': Buffer.from('{"a":"chữ"}'),
  '/data/mark.json': Buffer.concat([bom.utf8, Buffer.from('{"a":"chữ"}')]),
  '/data/fffd.json': Buffer.from('{"a":"l\ufffdi"}'), // a letter lost before the game shipped it: still UTF-8
  '/data/fffd-mark.json': Buffer.concat([bom.utf8, Buffer.from('{"a":"l\ufffdi"}')]),
  '/data/cut.json': Buffer.from([...Buffer.from('{"a":"x'), 0xe1, 0xbb, ...Buffer.from('"}')]), // half a letter
  '/data/empty.bin': Buffer.alloc(0),
  '/img/a.png': Buffer.concat([Buffer.from([0x89, 0x50, 0x4e, 0x47]), every]),
};

function decode(bytes, charset) { // a byte-order mark wins over the charset asked for, x-user-defined too
  for (const [mark, name] of [[bom.utf8, 'utf-8'], [bom.le, 'utf-16le'], [bom.be, 'utf-16be']])
    if (bytes.subarray(0, mark.length).equals(mark)) return new TextDecoder(name).decode(bytes);
  if (charset !== 'x-user-defined') return new TextDecoder('utf-8').decode(bytes);
  return Array.from(bytes, b => String.fromCharCode(b < 0x80 ? b : 0xf700 + b)).join('');
}

let reads = 0;
class XMLHttpRequest {
  open(method, url) { this.method = method; this.url = decodeURIComponent(url); this.from = 0; }
  overrideMimeType(mime) { this.charset = /charset=(.*)$/.exec(mime)[1]; }
  setRequestHeader(name, value) { this.from = Number(/^bytes=(\d+)-$/.exec(name === 'Range' ? value : '')[1]); }
  send() {
    const size = /^\/__agvn\/fs\/stat(.*)$/.exec(this.url), there = (size ? size[1] : this.url) in files;
    this.status = there || this.method === 'GET' && /\.png$/.test(this.url) ? 200 : 404; // the app's empty picture
    if (this.method === 'GET' && !size) reads++;
    this.responseText = this.method === 'HEAD' || !there ? ''
      : size ? JSON.stringify({ dir: false, size: /patched/.test(size[1]) ? 99 : files[size[1]].length })
      : decode(files[this.url].subarray(this.from), this.charset);
  }
}

const store = {};
const ctx = { TextEncoder, TextDecoder, XMLHttpRequest, atob, btoa, crypto: require('crypto').webcrypto, setTimeout,
  setInterval, clearInterval, console: { log: () => {}, warn: () => {}, error: () => {} },
  document: { title: 't', getElementById: () => null }, addEventListener: () => {},
  localStorage: { getItem: k => (k in store ? store[k] : null), setItem: (k, v) => { store[k] = String(v); },
    removeItem: k => { delete store[k]; } } };
ctx.window = ctx;
vm.createContext(ctx);
for (const f of ['html-node-buffer.js', 'html-node-modules.js', 'html-node-zlib.js', 'html-compat.js'])
  vm.runInContext(fs.readFileSync(path.join(dir, f), 'utf8'), ctx, { filename: f });
const page = code => vm.runInContext(code, ctx), f = ctx.require('fs'), hex = b => Buffer.from(b).toString('hex');
const same = (got, want, why) => {
  assert.ok(ctx.Buffer.isBuffer(got), why + ': a Buffer');
  assert.strictEqual(hex(got), hex(want), why);
};

// the report: a game's main.js unpacks its data as it starts, with no encoding asked, as it does on a PC
assert.strictEqual(page("JSON.parse(require('zlib').inflateSync(require('fs').readFileSync('data/pack.bin')).toString()).title"),
  'trò chơi');
for (const name of ['pack.bin', 'every.bin', 'sjis.txt', 'cut.json']) same(f.readFileSync('/data/' + name), files['/data/' + name], name);
assert.strictEqual(new TextDecoder('shift_jis').decode(f.readFileSync('/data/sjis.txt')), 'ゲーム');
assert.strictEqual(page("JSON.parse(require('fs').readFileSync('/data/cut.json')).a"), 'x\ufffd', 'read as on a PC');
assert.strictEqual(page("'data:image/png;base64,' + require('fs').readFileSync('img/a.png').toString('base64')"),
  'data:image/png;base64,' + files['/img/a.png'].toString('base64'));

// a text file is the text it was, for the plugins that go on with .split or .length, and is read once
for (const [name, text] of [['text.json', '{"a":"chữ"}'], ['mark.json', '{"a":"chữ"}'], ['utf16.txt', 'chữ'], ['empty.bin', '']]) {
  reads = 0;
  assert.strictEqual(f.readFileSync('/data/' + name), text, name);
  assert.strictEqual(reads, 1, name);
}
for (const name of ['fffd.json', 'fffd-mark.json']) assert.strictEqual(f.readFileSync('/data/' + name), '{"a":"l\ufffdi"}', name);
assert.strictEqual(typeof f.readFileSync('/data/every.bin', 'utf8'), 'string', 'the text that was asked for');
assert.strictEqual(typeof f.readFileSync('/data/every.bin', { encoding: 'utf8' }), 'string');

// the bytes asked for, also of a file the browser takes for Unicode by its first bytes
for (const name of Object.keys(files)) same(f.readFileSync(name, 'buffer'), files[name], name);
assert.strictEqual(f.readFileSync('/data/le.bin', 'hex'), files['/data/le.bin'].toString('hex'));
assert.strictEqual(f.readFileSync('/data/utf16.txt', 'utf16le'), '\ufeffchữ');
assert.strictEqual(f.readFileSync('/data/ascii-le.txt', 'utf16le'), '\ufeffa=1');
for (const name of ['mark.json', 'ascii-mark.json']) {
  f.copyFileSync('/data/' + name, '/save/' + name);
  same(f.readFileSync('/save/' + name, 'buffer'), files['/data/' + name], 'a copy of ' + name);
}
reads = 0;
f.readFileSync('/data/ascii.txt', 'latin1');
assert.strictEqual(reads, 1, 'a text with no mark is read once');

// what the game wrote itself: packed bytes come back as they are, a text written as bytes as a text
page("require('fs').writeFileSync('/save/a.sav', require('zlib').deflateSync('ván 1'))");
assert.strictEqual(page("require('zlib').inflateSync(require('fs').readFileSync('/save/a.sav')).toString()"), 'ván 1');
f.writeFileSync('/save/b.json', ctx.Buffer.from('{"b":"chữ"}'));
assert.strictEqual(f.readFileSync('/save/b.json'), '{"b":"chữ"}');
f.appendFileSync('/data/every.bin', 'hết'); // a file of the game: its bytes, then the text
same(f.readFileSync('/data/every.bin'), Buffer.concat([every, Buffer.from('hết')]), 'appended');
f.appendFileSync('/data/text.json', '\n');
assert.strictEqual(f.readFileSync('/data/text.json'), '{"a":"chữ"}\n');

// a missing file is still an error, a picture too, and the other ways to read give the same
assert.throws(() => f.readFileSync('/data/none.bin'), e => e.code === 'ENOENT');
assert.throws(() => f.readFileSync('/data/none.bin', 'buffer'), e => e.code === 'ENOENT');
assert.throws(() => f.readFileSync('/img/none.png'), e => e.code === 'ENOENT');
let called = null;
f.readFile('/data/pack.bin', (e, b) => { called = [e, b]; });
assert.strictEqual(called[0], null);
same(called[1], packed, 'readFile');
f.promises.readFile('/data/pack.bin').then(b => {
  same(b, packed, 'promises');
  console.log('html_fs_bytes_sim: ok');
  process.exit(0);
}).catch(e => { console.error(e); process.exit(1); });
