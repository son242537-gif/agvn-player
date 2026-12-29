/* The way back of assets/agvn/html-pictures.js: a plugin that stops the game when it hears that a picture is missing gets
 * the empty one from then on, and a copy that lacks many does not cost a failed start for each. An error that had
 * another cause leaves a plugin that tries names with the truth. Copyright (c) 2026 agvn.io - MIT License. */
const assert = require('assert'), { game, OWN, EMPTY, POSE, HAS } = require('./html_pictures_sim.js');

// a strict preloader: asks for its pictures in every frame, and throws for the first one that is not there
const strict = (n, text) => `var pictures = ['tư-thế', 'gone-b', 'gone-c'].slice(0, ${n});
  function pump() { pictures.forEach(function (name) {
    if (ImageManager.loadPicture('UI/' + name).isError()) throw new Error(${text}); }); }`;
const NAMES_IT = "'cannot load UI/' + name", ITS_ADDRESS = "'Failed to load: ' + ImageManager._cache['UI/' + name]._url";
const NAMES_NONE = "'preload failed'";
const OTHER = "SceneManager.onError(new TypeError('x is undefined'))"; // another plugin's timer

(async () => {
  for (const [engine, encrypted] of [['MZ', true], ['MZ', false], ['MV', true], ['MV', false]]) {
    const what = engine + (encrypted ? ', encrypted' : ', plain');
    const start = async (store, n, text) => {
      const g = game(engine, {}, { encrypted, store });
      g.run(strict(n, text));
      return [await g.frames(6, () => g.run('pump()')), g];
    };

    // ---- the starts that fail before a copy that lacks one, two or three of them runs as it did
    for (const [text, most] of [[NAMES_IT, [1, 2, 2]], [ITS_ADDRESS, [1]], [NAMES_NONE, [2, 4, 4]]]) {
      const failed = most.map(() => 0);
      for (let i = 0; i < most.length; i++)
        for (const store = {}; failed[i] < 9 && (await start(store, i + 1, text))[0] === 'stopped';) failed[i]++;
      assert.deepStrictEqual(failed, most, what + ': ' + text);
    }

    if (!encrypted) continue; // below only the file's ending differs

    // ---- once it runs it keeps running, whatever else stops the game later
    const store = {};
    await start(store, 1, NAMES_IT);
    for (let i = 0; i < 2; i++) {
      const [end, g] = await start(store, 1, NAMES_IT);
      assert.strictEqual(end, 'goes on', what);
      assert.ok(g.warned.some(m => /UI%2Ft%C6%B0-th%E1%BA%BF$/.test(m)), 'the log names the picture: ' + g.warned);
      g.run(OTHER);
      assert.strictEqual(g.fatal(), 'TypeError: x is undefined');
    }

    // ---- a plugin that shows "pose" when its first name is not there, and the starts in which something else fails
    const shown = async (first, errors, minutes = 0) => {
      const kept = {}, out = [], message = `find(['${first}', 'pose'], function (p) { shown = p; });`;
      for (const error of errors) {
        const g = game(engine, HAS, { encrypted, store: kept });
        g.run(OWN + message);
        await g.frames();
        if (minutes) { // of play, and the figure comes again
          g.run(`Date.now = (was => () => was() + ${minutes} * 60000)(Date.now); ${message}`);
          await g.frames();
        }
        out.push(g.ctx.shown === POSE ? 'pose' : g.ctx.shown === EMPTY ? 'empty' : 'none');
        if (error) g.run(OTHER);
      }
      return out.join(' ');
    };
    assert.strictEqual(await shown('pose-1', [1, 0, 1, 0]), 'pose pose pose pose', what);
    assert.strictEqual(await shown('is', [1, 0]), 'pose pose', 'a short name is in many a text: ' + what);
    assert.strictEqual(await shown('pose-1', [1, 1, 0], 5), 'pose pose pose', 'the game had gone on without it: ' + what);
    assert.strictEqual(await shown('pose-1', [1, 1, 1, 0]), 'pose pose empty pose', 'no help, so out again: ' + what);
  }

  // ---- a plugin that keeps null for a picture and reads it in every frame: the app skips 60 such errors, so the game
  // stops two seconds after the answer. The errors before the last one have the same cause
  const row = {}, NULLS = OWN + "var asked; find(['gone'], function (p) { shown = p; asked = true; });";
  const draws = async (wait = 0) => {
    const g = game('MV', {}, { store: row });
    g.run(NULLS + 'var clock = Date.now(); Date.now = function () { return clock; };');
    for (let i = 0; i < 90 && !g.fatal(); i++) {
      await new Promise(done => setTimeout(done, 0));
      g.run(`clock += ${i === 9 ? wait : 0} + 33`);
      try { if (i > 9) g.run('if (asked) shown.w;'); } catch (e) { g.ctx.SceneManager.catchException(e); }
    }
    return g.fatal() ? 'stopped' : 'goes on';
  };
  const starts = async (n, wait) => { const out = []; while (out.length < n) out.push(await draws(wait)); return out.join(', '); };
  assert.strictEqual(await starts(4), 'stopped, stopped, goes on, goes on', 'as before from the third start on');
  delete row.__agvnPictures;
  assert.strictEqual(await starts(3, 60000), 'stopped, stopped, stopped', 'a minute later: another cause');

  // ---- a plugin that throws in the answer to its own request
  const store = {}, play = async () => {
    const g = game('MZ', {}, { store });
    g.run(OWN + "find(['gone'], function (p) { if (!p) throw new Error('no gone'); shown = p; });");
    await g.frames();
    return g;
  };
  assert.strictEqual((await play()).fatal(), 'Error: no gone');
  const g = await play();
  assert.strictEqual(g.fatal(), '', 'the next start gives the empty picture as before');
  assert.strictEqual(g.ctx.shown, EMPTY);
  const other = game('MZ', HAS);
  other.run(OTHER);
  assert.deepStrictEqual(other.store, {}, 'nothing is kept where no picture was missed');
  console.log('way back simulation OK');
  process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
