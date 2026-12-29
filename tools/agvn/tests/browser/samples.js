/* What the sample games of the browser bench are made of; nothing here comes from a game. Copyright (c) 2026 agvn.io -
 * MIT License. */
const zlib = require('zlib');

const crc32 = bytes => ~bytes.reduce((c, b) => {
  c ^= b;
  for (let i = 0; i < 8; i++) c = c & 1 ? c >>> 1 ^ 0xedb88320 : c >>> 1;
  return c;
}, -1) >>> 0;

/** A page with {head} and {body}, its doctype first. */
const page = (head, body = '') => '<!DOCTYPE html>\n<html><head><meta charset="utf-8">' + head + '</head><body>' + body
  + '</body></html>';

/** package.json of an NW.js page game: such a page gets the app's scripts. */
const NWJS = '{"name": "sample", "main": "index.html"}';

/** A PNG of {width} x {height} in one colour. */
function png(width, height, [r, g, b] = [200, 40, 40]) {
  const part = (type, data) => {
    const body = Buffer.concat([Buffer.from(type), data]), out = Buffer.alloc(body.length + 8);
    out.writeUInt32BE(data.length, 0);
    body.copy(out, 4);
    out.writeUInt32BE(crc32(body), body.length + 4);
    return out;
  };
  const size = Buffer.alloc(13);
  size.writeUInt32BE(width, 0);
  size.writeUInt32BE(height, 4);
  size.set([8, 2, 0, 0, 0], 8); // 8 bits a colour, RGB
  const row = Buffer.concat([Buffer.from([0]), Buffer.alloc(width * 3).map((x, i) => [r, g, b][i % 3])]);
  const data = zlib.deflateSync(Buffer.concat(Array(height).fill(row)));
  return Buffer.concat([Buffer.from('89504e470d0a1a0a', 'hex'), part('IHDR', size), part('IDAT', data), part('IEND', Buffer.alloc(0))]);
}

/** A sound of {seconds}, 8000 Hz, 16 bits, one channel; the browser knows it by its content, whatever its name. */
function wav(seconds) {
  const data = Buffer.alloc(Math.round(8000 * seconds) * 2), head = Buffer.alloc(44);
  for (let i = 0; i < data.length / 2; i++) data.writeInt16LE(Math.round(3000 * Math.sin(i / 4)), 2 * i);
  head.write('RIFF', 0);
  head.writeUInt32LE(36 + data.length, 4);
  head.write('WAVEfmt ', 8);
  head.set([16, 0, 0, 0, 1, 0, 1, 0, 0x40, 0x1f, 0, 0, 0x80, 0x3e, 0, 0, 2, 0, 16, 0], 16);
  head.write('data', 36);
  head.writeUInt32LE(data.length, 40);
  return Buffer.concat([head, data]);
}

/** 16x8 in one colour and a tone of 0.1 s, written by ffmpeg: what this file has no few lines for. */
const JPEG = Buffer.from('/9j/4AAQSkZJRgABAgAAAQABAAD//gAPTGF2YzYzLjEuMTAyAP/bAEMACCgoLygvNzc3Nzc3QTxBQ0NDQUFBQUNDQ0hISFVVVUhISENDSEhQUF'
  + 'VVXF9cV1dVV19fZGRkeHhzc4yMkaysz//EAEwAAQEAAAAAAAAAAAAAAAAAAAAGAQEBAAAAAAAAAAAAAAAAAAAGBxABAAAAAAAAAAAAAAAAAAAA'
  + 'ABEBAAAAAAAAAAAAAAAAAAAAAP/AABEIAAgAEAMBIgACEQADEQD/2gAMAwEAAhEDEQA/AIsATX9//9k=', 'base64');
const WEBP = Buffer.from('UklGRjQAAABXRUJQVlA4ICgAAACQAQCdASoQAAgAB0CWJaACdLoAA5gA/uUK+Cepco/+N48CvJdjoAAA', 'base64');
const OGG = Buffer.from('T2dnUwACAAAAAAAAAABULCATAAAAAKqcQNsBE09wdXNIZWFkAQE4AYC7AAAAAABPZ2dTAAAAAAAAAAAAAFQsIBMBAAAA9bQBWQE8T3B1c1RhZ3'
  + 'MMAAAATGF2ZjYzLjEuMTAyAQAAABwAAABlbmNvZGVyPUxhdmM2My4xLjEwMiBsaWJvcHVzT2dnUwAE+BMAAAAAAABULCATAgAAADtr1WQGDRkP'
  + 'DRAQCINtgtAc/epJ/gE/wAinGoLrvzLO+Jy8db42uC+ALztwBrJy/LwIoTN6e2ABYW9teMhjw4AIoTYagWSgNtniuLuZCKFDJNSC4tfCBiFzuIpBXggGRCrCN68FLv85NzjS34A=', 'base64');

const KEY = '00112233445566778899aabbccddeeff', SYSTEM = JSON.stringify({ hasEncryptedImages: true, encryptionKey: KEY });
/** {plain} as RPG Maker encrypts it with {key}: a head of its own, then the file, its first 16 bytes XOR-ed. */
function encrypted(plain, key = KEY) {
  const k = Buffer.from(key, 'hex');
  return Buffer.concat([Buffer.from('5250474d560000000003010000000000', 'hex'), Buffer.from(plain).map((b, i) => i < 16 ? b ^ k[i] : b)]);
}

/**
 * A few lines in place of js/rpg_core.js: the names of RPG Maker MV that the app's scripts look for, each doing in short
 * what the engine's does (a touch on the picture is the engine's and cancelled, files come by XMLHttpRequest, a picture
 * is decrypted before it is shown, an error stops the game with its text on the screen).
 */
const ENGINE = `
var Utils = { RPGMAKER_NAME: 'MV', isMobileDevice: function () { return /Android/.test(navigator.userAgent); } };
var Graphics = { _realScale: 1, _width: 816, _height: 380, printed: '',
  isInsideCanvas: function (x, y) { return x >= 0 && x < this._width && y >= 0 && y < this._height; },
  printLoadingError: function (url) { this.printed = 'Failed to load: ' + url; },
  printError: function (name, message) { this.printed = name + ': ' + message; } };
var TouchInput = { taps: 0, moves: 0, x: 0, y: 0,
  clear: function () { this._screenPressed = false; },
  initialize: function () { this.clear(); this._setupEventHandlers(); },
  _setupEventHandlers: function () {
    document.addEventListener('mousedown', this._onMouseDown.bind(this));
    document.addEventListener('mousemove', this._onMouseMove.bind(this));
    document.addEventListener('touchstart', this._onTouchStart.bind(this), { passive: false }); },
  _onMouseDown: function (event) { this.x = event.pageX; this.y = event.pageY; this.button = event.button; },
  _onMouseMove: function (event) { this.moves++; },
  _onTouchStart: function (event) {
    for (var i = 0; i < event.changedTouches.length; i++) {
      var touch = event.changedTouches[i];
      if (!Graphics.isInsideCanvas(touch.pageX, touch.pageY)) continue;
      this.x = touch.pageX; this.y = touch.pageY; this.taps++; this._screenPressed = true;
      event.preventDefault();
    } } };
var Decrypter = { key: '', decrypt: function (buffer) {
  var head = new Uint8Array(buffer, 0, 16), body = new Uint8Array(buffer.slice(16));
  if (String.fromCharCode.apply(null, head.subarray(0, 5)) !== 'RPGMV') throw new Error('Header is wrong');
  for (var i = 0; i < 16; i++) body[i] ^= parseInt(this.key.substr(2 * i, 2), 16);
  return body; } };
function Bitmap(url) { this._url = url; this._load(); }
Bitmap.prototype._load = function () {
  var self = this, xhr = new XMLHttpRequest(), image = this._image = new Image();
  image.onload = function () { self.state = 'loaded'; };
  image.onerror = function () { self.state = 'error'; };
  if (!/\\.rpgmvp$/.test(this._url)) { image.src = this._url; return; }
  xhr.open('GET', this._url);
  xhr.responseType = 'arraybuffer';
  xhr.onload = function () { image.src = URL.createObjectURL(new Blob([Decrypter.decrypt(xhr.response)])); };
  xhr.send(); };
var DataManager = { _databaseFiles: [{ name: '$dataSystem', src: 'System.json' }], loadDataFile: function (name, src) {
  var xhr = new XMLHttpRequest();
  xhr.open('GET', 'data/' + src);
  xhr.overrideMimeType('application/json');
  xhr.onload = function () { if (xhr.status < 400) { window[name] = JSON.parse(xhr.responseText); } };
  xhr.onerror = function () { Graphics.printLoadingError('data/' + src); };
  window[name] = null;
  xhr.send(); } };
var SceneManager = { catchException: function (e) { Graphics.printError(e.name, e.message); this._stopped = true; },
  run: function () {
    TouchInput.initialize();
    this._scene = {};
    if (typeof scene === 'function') this.requestUpdate(); },
  requestUpdate: function () { if (!this._stopped) requestAnimationFrame(this.update.bind(this)); },
  update: function () { try { scene(); } catch (e) { this.catchException(e); } this.requestUpdate(); } };`;

/** The files of an RPG Maker MV game with this engine; {plugin}: its one plugin, {body}: more on its page. */
const rpg = (plugin, files, body = '') => ({
  'index.html': '<!DOCTYPE html>\n<html><head><meta charset="UTF-8"><meta name="viewport" content="user-scalable=no">'
    + '<style>body { margin: 0; } canvas { position: absolute; left: 0; top: 0; }</style></head><body>'
    + '<canvas id="game" width="816" height="380"></canvas>' + body + '<script src="js/rpg_core.js"></script>'
    + '<script src="js/plugins/sample.js"></script><script src="js/main.js"></script></body></html>',
  'js/rpg_core.js': ENGINE, 'js/plugins/sample.js': plugin,
  'js/main.js': 'window.onload = function () { SceneManager.run(); };', 'data/System.json': SYSTEM, ...files });

module.exports = { JPEG, KEY, NWJS, OGG, WEBP, crc32, encrypted, page, png, rpg, wav };
