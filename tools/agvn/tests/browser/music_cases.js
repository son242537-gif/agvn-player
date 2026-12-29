/* The music of an RPG Maker MZ game (html-music.js). Copyright (c) 2026 agvn.io - MIT License. The engine is a few lines
 * with the functions of MZ's WebAudio, each doing in short what that does, with clocks for its two decoders: the browser's
 * gives a song whole after 1.2 s, the engine's own five seconds of it at a time. Cases as in page_cases.js. */
const assert = require('assert');
const { rpg } = require('./samples.js');

const ENGINE = `
class VorbisDecoder {
  constructor(context, decoded) { this.decoded = decoded; }
  destroy() { this.gone = true; }
  send(buffer, whole) {
    var b = new DataView(buffer), left = b.getUint32(b.byteLength - 21, true) / 100;
    if (String.fromCharCode(b.getUint8(1)) === '!') return; // one it cannot read: not a word
    var next = () => { if (this.gone || left <= 0) return; this.decoded({ duration: Math.min(5, left) }); left -= 5; setTimeout(next, 60); };
    setTimeout(next, 60); } }
function WebAudio(url) { this._url = url; this._buffers = []; this._loadListeners = []; this._sourceNodes = []; this._totalTime = 0;
  this._loopLength = this._sampleRate = 0; this.starts = []; this._startLoading(); }
Object.assign(WebAudio.prototype, {
  isReady() { return this._buffers.length > 0; },
  play(loop, offset) { this._loop = loop;
    if (this.isReady()) this._startPlaying(offset || 0); else this._loadListeners.push(() => this.play(loop, offset));
    this._isPlaying = true; },
  seek() { return 7; },
  _shouldUseDecoder() { return false; },
  _startLoading() { this._isLoaded = false; this._destroyDecoder();
    if (this._shouldUseDecoder()) this._decoder = new VorbisDecoder(null, this._onDecode.bind(this));
    fetch(this._url).then(r => r.arrayBuffer()).then(b => { this._isLoaded = true;
      if (new DataView(b).getUint8(0) === 86) this._sampleRate = 100;
      this._decodeAudioData(b); }); },
  _destroyDecoder() { if (this._decoder) this._decoder.destroy(); this._decoder = null; },
  _decodeAudioData(b) {
    if (this._shouldUseDecoder()) this._decoder.send(b, this._isLoaded);
    else setTimeout(() => this._onDecode({ duration: new DataView(b).getUint32(b.byteLength - 21, true) / 100 }), 1200); },
  _onDecode(buffer) {
    if (!this._shouldUseDecoder()) { this._buffers = []; this._totalTime = 0; }
    this._buffers.push(buffer); this._totalTime += buffer.duration;
    this._loopLengthTime = this._loopLength > 0 && this._sampleRate > 0 ? this._loopLength / this._sampleRate : this._totalTime;
    this._onLoad(); },
  _onLoad() { while (this._loadListeners.length) this._loadListeners.shift()(); },
  _startPlaying(offset) { this._sourceNodes = [{}]; this.starts.push([offset, this._totalTime, this._loopLengthTime]); },
  _removeEndTimer() {}, _removeNodes() { this._sourceNodes = []; } });`;

/** A sound of {seconds} at 100 Hz in {bytes}: "V" and a mark first (else it is not Vorbis), an Ogg page last. */
function sound(seconds, bytes, first = 'V.') {
  const b = Buffer.alloc(bytes), end = bytes - 27;
  b.write(first);
  b.write('OggS', end);
  b.writeUInt32LE(seconds * 100, end + 6);
  return b;
}
const files = rpg(ENGINE, { 'audio/bgm/Long.ogg': sound(42, 600000), 'audio/bgm/Short.ogg': sound(12, 5000), 'audio/se/Long.ogg': sound(42, 600000),
  'audio/bgm/Opus.ogg': sound(42, 600000, 'O.'), 'audio/bgm/Bad.ogg': sound(42, 600000, 'V!') });
/** Where in the song it began, how much of it was decoded then, and how long the engine took the song for. */
const start = (name, offset) => `(async () => { var s = window.S = new WebAudio('audio/${name}.ogg'); s.play(true, ${offset || 0});
  while (!s.starts.length) await new Promise(done => setTimeout(done, 20)); return s.starts[0]; })()`;
const told = p => p.log.filter(line => line.includes('nhạc nền'));

module.exports = [{
  name: "a long song of an MZ game begins as soon as its first part is decoded", without: 'html-music.js', options: { music: true }, files,
  async run(p) {
    assert.deepStrictEqual(await p.eval(start('bgm/Long')), [0, 5, 42]);
    assert.deepStrictEqual(await p.eval(start('bgm/Long', 17)), [17, 20, 42], 'one that goes on from its middle waits for that');
    for (const other of ['bgm/Short', 'bgm/Opus', 'se/Long']) {
      const [, decoded, length] = await p.eval(start(other));
      assert.strictEqual(decoded, length, other + ' stays with the browser');
    }
  },
}, {
  name: "a song the game's own decoder cannot read is played by the browser's", without: 'html-music.js', options: { music: true }, files,
  async run(p) {
    await p.eval("void (window.S = new WebAudio('audio/bgm/Bad.ogg')).play(true, 0)");
    await p.until('S._isLoaded');
    await p.skip(10);
    assert.deepStrictEqual(await p.until('S.starts[0]'), [0, 42, 42]);
    assert.ok(told(p).length, 'the log has to say so');
  },
}, {
  name: 'without the choice the music is as the engine has it, and a long wait is told', without: 'html-music.js', files,
  async run(p) {
    assert.deepStrictEqual(await p.eval(start('bgm/Long')), [0, 42, 42]);
    assert.strictEqual(await p.eval('!!S._decoder'), false);
    await p.eval(start('se/Long'));
    assert.strictEqual(told(p).length, 1);
    assert.match(told(p)[0], /chờ 1\.\d giây.*cả bài 42 giây/);
  },
}];
