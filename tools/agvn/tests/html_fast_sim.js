/* Checks assets/agvn/html-fast.js: "Tua nhanh" steps an RPG Maker scene three times a frame while it is on, reading
 * the input and changing scene between steps as the engine's own loop does, and once a frame when it is off.
 * Run: node tools/agvn/tests/html_fast_sim.js. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const src = fs.readFileSync(path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn',
  'html-fast.js'), 'utf8');

function page(engine) {
  const ctx = { Math, Number };
  ctx.window = ctx;
  if (engine) ctx.SceneManager = engine;
  vm.createContext(ctx);
  vm.runInContext(src, ctx, { filename: 'html-fast.js' });
  vm.runInContext(src, ctx); // loaded twice: one function
  return ctx;
}

// a page that is not an RPG Maker game: nothing to speed up, and said so
assert.strictEqual(page(null).__agvnFast(3), false);

// MV and MZ: updateScene, updateInputData, changeScene
{
  const did = [];
  const SM = {
    _stopped: false,
    updateScene() { did.push('scene'); },
    updateInputData() { did.push('input'); },
    changeScene() { did.push('change'); },
  };
  const p = page(SM);
  const plugin = SM.updateScene; // a plugin's own updateScene, in place before the first hold
  SM.updateScene = function () { did.push('plugin'); plugin.call(this); };
  const frame = () => { did.length = 0; SM.updateScene(); return did.join(' '); };

  assert.strictEqual(frame(), 'plugin scene', 'untouched before the key is ever held');
  assert.strictEqual(p.__agvnFast(3), true);
  assert.strictEqual(frame(), 'plugin scene input change plugin scene input change plugin scene');
  assert.strictEqual(p.__agvnFast(1), true);
  assert.strictEqual(frame(), 'plugin scene', 'released: one step a frame');
  p.__agvnFast(3);
  p.__agvnFast(3); // held again: wrapped once
  assert.strictEqual(frame().split('scene').length - 1, 3);
  p.__agvnFast(99);
  assert.strictEqual(frame().split('scene').length - 1, 4, 'four steps a frame at most');
  p.__agvnFast('x');
  assert.strictEqual(frame(), 'plugin scene', 'a speed that is no number is no speed-up');
}

// an engine stopped after its first step of a frame takes no more steps in it
{
  let steps = 0;
  const SM = { _stopped: false, updateScene() { steps++; this._stopped = true; } };
  const p = page(SM);
  p.__agvnFast(3);
  SM.updateScene();
  assert.strictEqual(steps, 1);
}
console.log('html_fast_sim: ok');
