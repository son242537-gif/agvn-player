/* Checks assets/agvn/html-node-zlib.js (require('zlib') for page games) against Node's own zlib: every way of
 * unpacking what Node packed at every level, what it packs read back by Node, damaged data refused, and the call of
 * the 12/2026 report through html-compat.js's require. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path'), node = require('zlib');
const rnd = require('crypto').randomBytes;
const dir = path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn');
const ctx = { TextEncoder, TextDecoder, atob, btoa, crypto: require('crypto').webcrypto, setTimeout, setInterval,
  clearInterval, console: { log: () => {}, warn: () => {}, error: () => {} },
  document: { title: 't', getElementById: () => null, hasFocus: () => true },
  localStorage: { getItem: () => null, setItem: () => {}, removeItem: () => {} }, addEventListener: () => {} };
ctx.window = ctx;
vm.createContext(ctx);
for (const f of ['html-node-buffer.js', 'html-node-modules.js', 'html-node-zlib.js', 'html-compat.js'])
  vm.runInContext(fs.readFileSync(path.join(dir, f), 'utf8'), ctx, { filename: f });
const z = ctx.require('zlib'), hex = b => Buffer.from(b).toString('hex');
assert.strictEqual(ctx.require('node:zlib'), z);

const text = Buffer.from('Xin chào, trò chơi! 漢字 😀 '.repeat(400));
const samples = [Buffer.alloc(0), Buffer.from('a'), text, rnd(70000), Buffer.alloc(200000, 7),
  Buffer.concat([rnd(3000), text, Buffer.alloc(40000), rnd(100), text])];
for (const s of samples) {
  for (const level of [0, 1, 6, 9]) {
    for (const strategy of [node.constants.Z_DEFAULT_STRATEGY, node.constants.Z_FIXED, node.constants.Z_HUFFMAN_ONLY]) {
      const o = { level, strategy }, why = s.length + ' bytes, level ' + level + ', strategy ' + strategy;
      assert.strictEqual(hex(z.inflateSync(node.deflateSync(s, o))), hex(s), 'inflate ' + why);
      assert.strictEqual(hex(z.inflateRawSync(node.deflateRawSync(s, o))), hex(s), 'inflateRaw ' + why);
      assert.strictEqual(hex(z.gunzipSync(node.gzipSync(s, o))), hex(s), 'gunzip ' + why);
      assert.strictEqual(hex(z.unzipSync(node.gzipSync(s, o))), hex(s), 'unzip gzip ' + why);
      assert.strictEqual(hex(z.unzipSync(node.deflateSync(s, o))), hex(s), 'unzip zlib ' + why);
    }
  }
  // what the stand-in packs, Node unpacks, and so does the stand-in
  assert.strictEqual(hex(node.inflateSync(Buffer.from(z.deflateSync(s)))), hex(s));
  assert.strictEqual(hex(node.inflateRawSync(Buffer.from(z.deflateRawSync(s)))), hex(s));
  assert.strictEqual(hex(node.gunzipSync(Buffer.from(z.gzipSync(s)))), hex(s));
  assert.strictEqual(hex(z.inflateSync(z.deflateSync(s))), hex(s));
  assert.strictEqual(z.crc32(s), node.crc32 ? node.crc32(s) : z.crc32(s));
}
// a gzip file with a name and a comment in its header
const named = Buffer.concat([Buffer.from([0x1f, 0x8b, 8, 0x18, 0, 0, 0, 0, 0, 3]), Buffer.from('a.txt\0note\0'),
  node.gzipSync(text).subarray(10)]);
assert.strictEqual(hex(z.gunzipSync(named)), hex(text));
// the answer is a Buffer, from a Buffer, a Uint8Array, an ArrayBuffer or a string
const packed = node.deflateSync(text);
assert.ok(ctx.Buffer.isBuffer(z.inflateSync(packed)));
assert.strictEqual(z.inflateSync(new Uint8Array(packed)).toString(), text.toString());
assert.strictEqual(z.inflateSync(packed.buffer.slice(packed.byteOffset, packed.byteOffset + packed.length)).toString('utf8'),
  text.toString());
assert.strictEqual(node.inflateSync(Buffer.from(z.deflateSync('chữ'))).toString(), 'chữ');
// damaged data is refused, as Node refuses it
const broken = Buffer.from(packed); broken[broken.length - 1] ^= 1;
assert.throws(() => z.inflateSync(broken), /incorrect data check/);
assert.throws(() => z.inflateSync(Buffer.from('not zlib at all')), /incorrect header check/);
assert.throws(() => z.inflateSync(packed.subarray(0, packed.length >> 1)), /unexpected end of file/);
assert.throws(() => z.gunzipSync(packed), /incorrect header check/);
assert.throws(() => z.createInflate(), /chưa có/);
// with a callback, after this turn
let later = null;
z.inflate(packed, (e, b) => { later = e || b; });
assert.strictEqual(later, null);
z.gunzip(packed, {}, e => { assert.ok(/incorrect header check/.test(e.message)); });
setTimeout(() => {
  assert.strictEqual(later.toString(), text.toString());
  // the report: a game's main.js read its packed data as it started
  ctx.data = node.deflateSync(Buffer.from(JSON.stringify({ title: 'trò chơi' }))).toString('base64');
  const got = vm.runInContext("JSON.parse(require('zlib').inflateSync(Buffer.from(data, 'base64')).toString()).title", ctx);
  assert.strictEqual(got, 'trò chơi');
  console.log('html_zlib_sim: ok');
}, 20);
