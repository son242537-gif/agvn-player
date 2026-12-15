/* Checks assets/agvn/html-audio-compat.js: the Web Audio names browsers dropped work again for an old game, and a
 * name the browser still has is left alone. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const file = path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn', 'html-audio-compat.js');
function page() {
  const calls = [];
  class AudioListener {}
  class PannerNode { setVelocity() { calls.push('own setVelocity'); } }
  class AudioBufferSourceNode { start(...a) { calls.push(['start', ...a]); } stop(...a) { calls.push(['stop', ...a]); } }
  class OscillatorNode { start() { calls.push('osc start'); } stop() {} noteOn() { calls.push('own noteOn'); } }
  class AudioParam { setTargetAtTime(...a) { calls.push(['target', ...a]); } }
  class BaseAudioContext {
    createGain() { return 'gain'; } createDelay(t) { return 'delay ' + t; } createScriptProcessor(n) { return 'sp ' + n; }
  }
  class AudioContext extends BaseAudioContext {}
  const w = { AudioListener, PannerNode, AudioBufferSourceNode, OscillatorNode, AudioParam, BaseAudioContext, AudioContext,
    calls };
  w.window = w;
  vm.createContext(w);
  vm.runInContext(fs.readFileSync(file, 'utf8'), w, { filename: 'html-audio-compat.js' });
  return w;
}
const w = page();
// c2runtime.js: listener.setVelocity on every audio update
assert.strictEqual(new w.AudioListener().setVelocity(0, 0, 0), undefined);
new w.PannerNode().setVelocity(1, 2, 3);
assert.deepStrictEqual(w.calls, ['own setVelocity'], 'a name the browser has is its own');
const src = new w.AudioBufferSourceNode();
src.noteOn(0); src.noteGrainOn(1, 2, 3); src.noteOff(4);
assert.deepStrictEqual(w.calls.slice(1), [['start', 0], ['start', 1, 2, 3], ['stop', 4]]);
new w.OscillatorNode().noteOn();
assert.strictEqual(w.calls[w.calls.length - 1], 'own noteOn');
const ctx = new w.AudioContext();
assert.strictEqual(ctx.createGainNode(), 'gain');
assert.strictEqual(ctx.createDelayNode(2), 'delay 2');
assert.strictEqual(ctx.createJavaScriptNode(4096), 'sp 4096');
new w.AudioParam().setTargetValueAtTime(1, 2, 3);
assert.deepStrictEqual(w.calls[w.calls.length - 1], ['target', 1, 2, 3]);
// a page with no Web Audio at all, and the script run twice
const bare = { }; bare.window = bare; vm.createContext(bare);
vm.runInContext(fs.readFileSync(file, 'utf8'), bare);
vm.runInContext(fs.readFileSync(file, 'utf8'), w);
console.log('html_audio_compat_sim: ok');
