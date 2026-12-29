/* Faults of page games (NW.js) that a simulation cannot show: what the browser itself makes of letters, sounds, shaders,
 * addresses and connections. Copyright (c) 2026 agvn.io - MIT License. A case: {files} the sample game, {run} what a
 * player's phone has to do; {without}: the script of the app that cures it, without which {run} has to fail. */
const assert = require('assert'), dgram = require('dgram'), net = require('net');
const { NWJS, page, png, wav } = require('./samples.js');

const letters = Buffer.from('8351815b8380', 'hex'); // "ゲーム" in Shift_JIS
const sjis = text => Buffer.concat(text.split('ゲーム').flatMap((part, i) => i ? [letters, Buffer.from(part)] : [Buffer.from(part)]));

module.exports = [{
  name: 'a page and a script in Shift_JIS keep their letters, and the page its doctype',
  files: { 'package.json': NWJS, 'js/a.js': sjis('var word = "ゲーム";'), 'index.html':
    sjis('<!DOCTYPE html><html><head><meta charset="Shift_JIS"><title>ゲーム</title><script src="js/a.js"></script></head></html>') },
  async run(p) {
    assert.deepStrictEqual(await p.eval('[document.characterSet, document.title, word, document.compatMode, typeof require]'),
      ['Shift_JIS', 'ゲーム', 'ゲーム', 'CSS1Compat', 'function']);
  },
}, {
  name: "a page saved as Notepad's Unicode is read, and has the app's script",
  files: { 'package.json': NWJS, 'index.html': Buffer.from('\uFEFF<!DOCTYPE html><title>Trò chơi</title><p>ゲーム', 'utf16le') },
  async run(p) {
    assert.deepStrictEqual(await p.eval('[document.title, document.body.innerText, document.compatMode, typeof require]'),
      ['Trò chơi', 'ゲーム', 'CSS1Compat', 'function']);
  },
}, {
  name: 'names in another letter case, and a sound in the format the game ships',
  files: { 'package.json': NWJS, 'index.html': page('<script src="JS/Main.js"></script>', '<img src="IMG/Hero.PNG">'),
    'js/main.js': 'var ran = true;', 'img/hero.png': png(30, 20), 'audio/se/Bell.ogg': wav(0.5) },
  async run(p) {
    assert.deepStrictEqual(await p.eval('[ran, document.images[0].naturalWidth]'), [true, 30]);
    assert.strictEqual(await p.eval(`fetch('Audio/SE/bell.m4a').then(r => r.arrayBuffer())
      .then(b => new AudioContext().decodeAudioData(b)).then(sound => sound.duration)`), 0.5);
    assert.strictEqual(await p.eval(`new Promise(done => { var a = new Audio('audio/se/bell.m4a');
      a.oncanplaythrough = () => done(a.duration); a.onerror = () => done(a.error.message); })`), 0.5);
  },
}, {
  name: 'nothing leaves the page but what the app is asked for', without: 'html-offline.js',
  files: { 'package.json': NWJS, 'index.html': page(''), 'worker.js': `try { new WebSocket('ws://' + location.host).onerror =
    () => postMessage('refused'); } catch (e) { postMessage('refused'); }` },
  async run(p, server) {
    let knocks = 0; // of a WebSocket at another place, and packets of WebRTC and WebTransport
    const other = net.createServer(s => { knocks++; s.destroy(); }), udp = dgram.createSocket('udp4').on('message', () => knocks++);
    await new Promise(done => other.listen(0, '127.0.0.1', done));
    await new Promise(done => udp.bind(0, '127.0.0.1', done));
    try {
      for (const host of [`'127.0.0.1:${other.address().port}'`, 'location.host'])
        assert.strictEqual(await p.eval(`new Promise(done => { addEventListener('securitypolicyviolation', e => done(e.violatedDirective));
          new WebSocket('ws://' + ${host}).onerror = () => setTimeout(done, 300, 'refused by the other side'); })`), 'connect-src');
      assert.strictEqual(await p.eval('new Promise(done => { new Worker("worker.js").onmessage = e => done(e.data); })'), 'refused');
      await p.eval(`['RTCPeerConnection', 'webkitRTCPeerConnection'].filter(name => window[name]).forEach(name => {
          var c = new window[name]({ iceServers: [{ urls: 'stun:127.0.0.1:${udp.address().port}' }] });
          c.createDataChannel('x'); c.createOffer().then(o => c.setLocalDescription(o)); });
        if (window.WebTransport) new WebTransport('https://127.0.0.1:${udp.address().port}/').ready.catch(() => {});
        new Promise(done => setTimeout(done, 700))`);
      assert.strictEqual(knocks, 0);
      assert.deepStrictEqual(server.asked.filter(q => /^GET \/ /.test(q)), []); // nor one at the page's own host
      assert.strictEqual(await p.eval('fetch("package.json").then(r => r.status)'), 200); // the game's files as before
      assert.strictEqual(await p.eval('fetch(location.origin + "/package.json").then(r => r.status)'), 200);
    } finally {
      other.close();
      udp.close();
    }
  },
}, {
  name: "a plain web game's second page keeps its saves too, and has no way out", without: 'html-offline.js',
  files: { 'index.html': page('<script>location.href = "game.html";</script>'), 'game.html': page('<title>game</title>') },
  async run(p) {
    await p.until('document.title === "game" && document.readyState === "complete"');
    await p.eval('localStorage.slot = "lưu"; 0');
    await p.until('(__bench.file || "").includes("lưu")');
    assert.deepStrictEqual(await p.eval('[typeof RTCPeerConnection, typeof webkitRTCPeerConnection, typeof WebTransport, typeof require]'),
      ['undefined', 'undefined', 'undefined', 'undefined']);
  },
}, {
  name: "a folder's address opens its page, which has Node's stand-ins too",
  files: { 'package.json': NWJS, 'index.html': page('<script>location.href = "Select?from=1#top";</script>'),
    'select/index.html': page('<script src="own.js"></script>'), 'select/own.js': 'var own = typeof require + typeof nw;' },
  async run(p) {
    assert.strictEqual(await p.until('window.own'), 'functionobject');
    assert.strictEqual(await p.eval('location.pathname + location.search + location.hash'), '/Select/?from=1#top');
  },
}, {
  name: "a launcher's nw.Window.open goes to the game when the launcher closes",
  files: { 'package.json': NWJS, 'game.html': page('<title>game</title>'),
    'index.html': page('<script>nw.Window.open("game.html", {}, function () { nw.Window.get().close(); });</script>') },
  async run(p) { assert.strictEqual(await p.until('document.title === "game" && typeof nw'), 'object'); },
}, {
  name: "a game that starts itself at its window's 'loaded' starts",
  files: { 'package.json': NWJS, 'index.html': page('<script>var ran = []; addEventListener("load", () => ran.push("load"));'
    + 'nw.Window.get().on("loaded", function () { ran.push("loaded", this === nw.Window.get()); nw.none.x(); });</script>') },
  async run(p) {
    assert.deepStrictEqual(await p.until('ran.length > 2 && ran'), ['load', 'loaded', true]);
    assert.strictEqual(await p.eval('window.__agvnFatal'), undefined);
  },
}, {
  name: "fs tells what is there, and reads a file's bytes as they are",
  files: { 'package.json': NWJS, 'index.html': page(''), 'img/a.png': png(2, 2), 'data/a#1.txt': 'một',
    'data/marks.bin': Buffer.from('fffe4100ff00', 'hex'), 'data/utf8.bin': Buffer.from('efbbbf61', 'hex') },
  async run(p) {
    await p.eval('fs = require("fs"); hex = f => fs.readFileSync(f, { encoding: null }).toString("hex"); 0');
    assert.deepStrictEqual(await p.eval('[fs.existsSync("IMG/A.png"), fs.existsSync("img/none.png"), fs.existsSync("data")]'),
      [true, false, true]);
    assert.deepStrictEqual(await p.eval('fs.readdirSync("data")'), ['a#1.txt', 'marks.bin', 'utf8.bin']);
    assert.deepStrictEqual(await p.eval('[fs.statSync("data").isDirectory(), fs.statSync("data/utf8.bin").size]'), [true, 4]);
    assert.deepStrictEqual(await p.eval('[hex("data/marks.bin"), hex("data/utf8.bin"), fs.readFileSync("data/a#1.txt", "utf8")]'),
      ['fffe4100ff00', 'efbbbf61', 'một']);
  },
}, {
  name: 'names Web Audio has dropped still work', without: 'html-audio-compat.js',
  files: { 'package.json': NWJS, 'index.html': page('') },
  async run(p) {
    assert.strictEqual(await p.eval(`(function () { var c = new AudioContext(), s = c.createBufferSource();
      s.buffer = c.createBuffer(1, 800, 8000); s.connect(c.createGainNode()); s.noteOn(0); s.noteOff(0);
      c.listener.setVelocity(0, 0, 0); c.createPanner().setVelocity(0, 0, 0); return c.createJavaScriptNode(256, 1, 1).bufferSize; })()`), 256);
  },
}, {
  name: 'a WebGL 2 shader that leaves out the precision of its shadow sampler compiles', without: 'html-shader-precision.js',
  files: { 'package.json': NWJS, 'index.html': page('') },
  async run(p) {
    assert.strictEqual(await p.eval(`(function () { var gl = document.createElement('canvas').getContext('webgl2');
      var s = gl.createShader(gl.FRAGMENT_SHADER);
      gl.shaderSource(s, '#version 300 es\\nprecision highp float;\\nuniform sampler2DShadow map;\\nout vec4 c;\\n'
        + 'void main() { c = vec4(texture(map, vec3(0.5))); }');
      gl.compileShader(s);
      return gl.getShaderParameter(s, gl.COMPILE_STATUS) || gl.getShaderInfoLog(s); })()`), true);
  },
}, {
  name: 'a picture larger than the GPU takes is drawn from a smaller copy', without: 'html-compat.js',
  files: { 'package.json': NWJS, 'index.html': page('') },
  async run(p) {
    assert.strictEqual(await p.eval(`(function () { var gl = document.createElement('canvas').getContext('webgl');
      var large = document.createElement('canvas');
      large.width = gl.getParameter(gl.MAX_TEXTURE_SIZE) + 1000; large.height = 4;
      gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, large); return gl.getError(); })()`), 0);
  },
}, {
  name: 'a page whose WebGL context is gone for good is loaded again, once', without: 'html-recover.js',
  files: { 'package.json': NWJS, 'index.html': page('', '<canvas id="c"></canvas><script>var gl = c.getContext("webgl");</script>') },
  async run(p) {
    for (const said of ['nạp lại', 'không giữ được']) {
      await p.eval('gl.getExtension("WEBGL_lose_context").loseContext()');
      await p.skip(6);
      await p.until('document.body && document.body.innerText.includes("' + said + '")');
    }
  },
}, {
  name: 'an error that stops a page game is told, one it goes on after is not', without: 'html-stop.js',
  files: { 'package.json': NWJS, 'index.html': page('', '<canvas id="c" width="800" height="300"></canvas><script>'
    + 'var n = 0, stops = false; c.getContext("2d"); setTimeout(function () { throw new Error("small"); });'
    + 'function step() { if (++n && stops) throw new Error("broken"); requestAnimationFrame(step); } step();</script>') },
  async run(p) {
    await p.until('n > 5');
    await p.eval('stops = true');
    await p.until('__agvnFrame.threw');
    await p.skip(20);
    assert.match(String(await p.eval('__agvnFatal')), /^Error: broken/);
  },
}, {
  name: 'a sound paused before it starts is no error, one that cannot play still is', without: 'html-recover.js',
  files: { 'package.json': NWJS, 'a.ogg': wav(0.2), 'index.html':
    page('<script>var errors = []; addEventListener("unhandledrejection", e => errors.push(e.reason.name));</script>') },
  async run(p) {
    await p.eval('var a = new Audio("a.ogg"); a.play(); a.pause(); new Audio("none.ogg").play(); 0');
    await p.until('errors.length');
    assert.deepStrictEqual(await p.eval('new Promise(done => setTimeout(() => done(errors), 200))'), ['NotSupportedError']);
  },
}];
