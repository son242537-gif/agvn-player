/* Plays assets/agvn/html-cool.js ("30 FPS, mát máy") over html-frame.js on a 60 Hz and a 120 Hz screen, with the main
 * loops of RPG Maker MV and MZ in short: the game keeps its speed and its play time with half the pictures, and one that
 * would not has its 60 frames back. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), path = require('path'), vm = require('vm'), assert = require('assert');
const asset = name => fs.readFileSync(path.join(__dirname, '../../../app/src/main/assets/agvn', name), 'utf8');

const MV = `Utils = { RPGMAKER_NAME: 'MV' };
Graphics = { frameCount: 0, _skipCount: 0, drawn: 0, render() {
  if (this._skipCount === 0) { this.drawn++; this._skipCount = Math.floor(slow / 15); } else this._skipCount--;
  this.frameCount++; } };
SceneManager = { _accumulator: 0, _deltaTime: 1 / 60, _time: 0, steps: 0, updateScene() { this.steps++; },
  updateMain() {
    this._accumulator += Math.min(0.25, (now - this._time) / 1000);
    this._time = now;
    while (this._accumulator >= this._deltaTime) { this.updateScene(); this._accumulator -= this._deltaTime; }
    Graphics.render();
    requestAnimationFrame(() => this.updateMain());
  } };
SceneManager.updateMain();`;
const OLD = `Utils = { RPGMAKER_NAME: 'MV' }; Graphics = { frameCount: 0, drawn: 0 };
SceneManager = { steps: 0, updateScene() { this.steps++; }, updateMain() { this.updateScene(); Graphics.drawn++;
  requestAnimationFrame(() => this.updateMain()); } };
SceneManager.updateMain();`;
const MZ = `Utils = { RPGMAKER_NAME: 'MZ' }; Graphics = { frameCount: 0, drawn: 0 };
SceneManager = { steps: 0, _smooth: 1, _time: 0, updateScene() { this.steps++; Graphics.frameCount++; },
  determineRepeatNumber(delta) { this._smooth = this._smooth * 0.8 + Math.min(delta, 2) * 0.2; return this._smooth >= 0.9 ? Math.round(this._smooth) : 1; },
  update(delta) { for (let n = this.determineRepeatNumber(delta); n > 0; n--) this.updateScene(); } };
(function loop() { SceneManager.update((now - SceneManager._time) / 1000 * 60); SceneManager._time = now; Graphics.drawn++;
  requestAnimationFrame(loop); })();`;
const OWN = MV.replace('while (', 'if (').replace(/^SceneManager.updateMain/m, 'SceneManager._accumulator = 0; SceneManager.updateMain');

function play(engine, hz, slow = 0) {
  let queue = [], tick = 0;
  const ctx = { Map, setTimeout, now: 0, slow, __agvnMaxFps: 60, said: [], cancelAnimationFrame() {},
    requestAnimationFrame: cb => queue.push(cb), console: { warn: text => ctx.said.push(text) } };
  ctx.window = ctx;
  vm.createContext(ctx);
  vm.runInContext(asset('html-frame.js'), ctx);
  const ask = on => vm.runInContext(asset('html-cool.js') + '\n;window.__agvnCool(' + on + ')', ctx);
  assert.strictEqual(ask(true), '', 'no engine yet: the app asks again');
  vm.runInContext(engine, ctx);
  /** What goes by in {seconds}, for each of them. */
  const run = seconds => {
    const G = ctx.Graphics, S = ctx.SceneManager, was = [G.drawn, S.steps, G.frameCount];
    for (const end = tick + seconds * hz; tick < end;) {
      ctx.now = ++tick * 1000 / hz;
      const due = queue;
      queue = [];
      due.forEach(cb => cb(ctx.now));
    }
    return [G.drawn, S.steps, G.frameCount].map((n, i) => (n - was[i]) / seconds);
  };
  return { ctx, ask, run };
}
const near = (got, want, what) => assert(Math.abs(got - want) <= want * 0.04, what + ': ' + got + ', not ' + want);

for (const [name, engine] of [['MV', MV], ['MZ', MZ]]) for (const hz of [60, 120]) {
  const game = play(engine, hz), is = (want, when) => ['pictures', 'steps', 'play time'].forEach((what, i) =>
    near(game.got[i], want[i], name + ' at ' + hz + ' Hz, ' + when + ', ' + what));
  game.got = game.run(10);
  is([60, 60, 60], 'as it is');
  assert.strictEqual(game.ask(true), 'yes');
  game.got = game.run(20);
  is([30, 60, 60], '30 FPS');
  assert.strictEqual(game.ask(true), 'yes', 'still so once its steps were counted');
  game.ask(false);
  game.got = game.run(10);
  is([60, 60, 60], 'and back');
}

{ // a picture of 20 ms: MV leaves the next one out at 60, and would at 30, where there is time for it
  const game = play(MV, 60, 20);
  near(game.run(10)[0], 30, 'MV, heavy');
  game.ask(true);
  near(game.run(10)[0], 30, 'MV, heavy, 30 FPS');
}

assert.strictEqual((() => { const g = play(OLD, 60); return g.ask(true); })(), 'no', 'an MV that counts its frames');
{
  const game = play(OWN, 60); // looks as MV does, and steps once a frame all the same
  game.run(2);
  assert.strictEqual(game.ask(true), 'yes');
  game.run(4);
  assert.strictEqual(game.ask(true), 'no');
  near(game.run(10)[1], 60, 'its own speed again');
  assert.strictEqual(game.ctx.said.length, 1);
}
console.log('html-cool.js: all cases passed');
