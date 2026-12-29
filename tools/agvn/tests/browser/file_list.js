/* data/Stamp.json as the app makes it for a game with DKTools that ships none, for app_server.js: AgvnHtmlStamp, written
 * again here. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), path = require('path'), zlib = require('zlib');

/** What {dir} holds, a tree of {__stats__: {type}}; {top}: the game folder, whose saves and Node modules stay out. */
function tree(dir, top) {
  const names = fs.readdirSync(dir).filter(n => !top || n !== 'save' && n !== 'node_modules');
  const lower = n => n.toUpperCase().toLowerCase(), all = {};
  for (const name of names.sort((a, b) => lower(a) < lower(b) ? -1 : lower(a) > lower(b) ? 1 : 0)) {
    const at = path.join(dir, name);
    const folder = !/\.[A-Za-z][A-Za-z0-9_]*$/.test(name) && fs.existsSync(at) && fs.statSync(at).isDirectory();
    all[name] = { __stats__: { type: folder ? 'directory' : 'file' }, ...folder ? tree(at) : {} };
  }
  return all;
}

/** AgvnHtmlStamp.lzBase64: what lz-string's compressToBase64 gives. */
function lzBase64(text) {
  const bits = [], codes = {}, unwritten = new Set(), phrases = new Map();
  let next = 3, width = 2, room = 2, phrase = 0, first = 0;
  const add = (value, size) => { for (let i = 0; i < size; i++) bits.push(value >> i & 1); };
  const grow = () => { if (--room === 0) room = 1 << width++; };
  const write = () => {
    if (phrase === codes[first] && unwritten.delete(first)) {
      add(first < 256 ? 0 : 1, width);
      add(first, first < 256 ? 8 : 16);
      grow();
    } else add(phrase, width);
    grow();
  };
  for (let i = 0; i < text.length; i++) {
    const c = text.charCodeAt(i), key = phrase * 65536 + c;
    if (!codes[c]) { codes[c] = next++; unwritten.add(c); }
    const longer = phrases.get(key);
    if (phrase && !longer) { write(); phrases.set(key, next++); }
    if (!longer) first = c;
    phrase = longer || codes[c];
  }
  if (phrase) write();
  add(2, width);
  do bits.push(0); while (bits.length % 16);
  return Buffer.from(Array.from({ length: bits.length / 8 }, (x, i) => parseInt(bits.slice(8 * i, 8 * i + 8).join(''), 2))).toString('base64');
}

/** AgvnHtmlStamp.bytesFor: the list for address {p}, a file the game has not; {has}: whether the game has a file. */
function listFor(root, p, has) {
  if (p !== '/data/Stamp.json' || !has('/js/plugins/DKTools.js')) return null;
  const json = JSON.stringify(tree(root, true));
  return Buffer.from(has('/js/rmmz_core.js') ? zlib.deflateSync(json).toString('latin1') : lzBase64(json));
}

module.exports = { listFor };
