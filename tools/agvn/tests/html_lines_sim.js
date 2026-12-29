/* Checks assets/agvn/html-lines.js: the sentences of RPG Maker MV/MZ and Tyrano pages, as the app hears them for "Khung
 * đọc". Run: node tools/agvn/tests/html_lines_sim.js. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const src = fs.readFileSync(path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn',
  'html-lines.js'), 'utf8');

function page(names, without) {
  const said = [], ticks = [], warned = [];
  const ctx = Object.assign({ String, console: { warn: w => warned.push(w) }, setInterval: f => ticks.push(f) }, names);
  if (!without) ctx.AgvnLines = { said: (who, what) => said.push([who, what]), over: () => said.push('over') };
  ctx.window = ctx;
  vm.createContext(ctx);
  vm.runInContext(src, ctx, { filename: 'html-lines.js' });
  vm.runInContext(src, ctx); // loaded twice: once
  return { ctx, said, warned, ticks, tick: () => ticks.forEach(f => f()), take: () => said.splice(0) };
}

assert.strictEqual(page({}, true).ticks.length, 0, 'a browser without the app');
{ const p = page({}); p.tick(); assert.deepStrictEqual([p.ticks.length, p.said], [1, []], 'a page of neither engine'); }

/** The engine's message window as MV has it: codes into escapes, actors and variables put in. */
function rpg(mz) {
  const game = { text: '', speaker: undefined, drawn: [] };
  function Window_Message() {}
  Window_Message.prototype.convertEscapeCharacters = text => text.replace(/\\/g, '\x1b').replace(/\x1b\x1b/g, '\\')
    .replace(/\x1bN\[1\]/gi, 'Lan').replace(/\x1bV\[2\]/gi, '15');
  Window_Message.prototype.startMessage = function () {
    this._textState = { index: 0, text: this.convertEscapeCharacters($message.allText()) };
    game.drawn.push(this._textState.text);
    return 'drawn';
  };
  Window_Message.prototype.terminateMessage = () => 'closed';
  function Window_ScrollText() {}
  Window_ScrollText.prototype = Object.create(Window_Message.prototype);
  Window_ScrollText.prototype.startMessage = function () { this._text = $message.allText(); };
  const $message = { allText: () => game.text };
  if (mz) $message.speakerName = () => game.speaker;
  game.names = { Window_Message, Window_ScrollText, $gameMessage: $message, SceneManager: { _scene: null } };
  return game;
}

for (const mz of [false, true]) {
  const game = rpg(mz), p = page(game.names), window = new game.names.Window_Message(), roll = new game.names.Window_ScrollText();
  const own = game.names.Window_Message.prototype.startMessage;
  p.tick();
  assert.strictEqual(game.names.Window_Message.prototype.startMessage, own, 'the plugins still load');
  p.ctx.SceneManager._scene = {};
  p.tick();
  p.tick();
  game.text = '\\C[2]\\N[1]\\C[0]: \\I[64]có \\V[2] vàng\\.\\.\\|\\!\nđi \\{mau\\}\\^ <3 a\\\\b';
  game.speaker = '';
  assert.strictEqual(window.startMessage(), 'drawn', 'the engine draws as before');
  assert.deepStrictEqual(p.take(), [['', 'Lan: có 15 vàng\nđi mau <3 a\\b']]);
  assert.strictEqual(window.terminateMessage(), 'closed');
  assert.deepStrictEqual(p.take(), ['over']);
  if (mz) {
    game.text = 'Chào.';
    game.speaker = '\\C[3]\\N[1]';
    window.startMessage();
    assert.deepStrictEqual(p.take(), [['Lan', 'Chào.']]);
    game.speaker = '';
  }
  game.text = '\\n<\\N[1]>Dài <WordWrap>một<br>hai';
  window.startMessage();
  assert.deepStrictEqual(p.take(), [['Lan', 'Dài một\nhai']], "a plugin's name box");
  game.text = 'Ngày xưa\n\\N[1]';
  roll.startMessage();
  assert.deepStrictEqual(p.take(), [['', 'Ngày xưa\nLan']], 'a text that rolls');
  assert.strictEqual(roll._text, game.text);

  const before = game.names.Window_Message.prototype.startMessage; // a plugin puts its own in place later
  game.names.Window_Message.prototype.startMessage = function () { this._textState = { text: 'khác' }; return 'its own'; };
  p.tick();
  assert.notStrictEqual(before, game.names.Window_Message.prototype.startMessage);
  assert.strictEqual(window.startMessage(), 'its own');
  assert.deepStrictEqual(p.take(), [['', 'khác']]);

  game.names.Window_Message.prototype.convertEscapeCharacters = () => { throw new Error('plugin'); };
  assert.strictEqual(roll.startMessage(), undefined, 'a fault here does not stop the game');
  assert.deepStrictEqual([p.take(), p.warned.length], [[], 1]);
}

// Tyrano: a page of three [text] tags, the second after [r], and a clean window after it; as kag.tag.js runs them
{
  let html = '', name = { textContent: 'Lan' };
  const drawn = [], stat = { is_script: false, is_html: false, chara_ptext: 'chara_name_area' };
  const document = { getElementsByClassName: c => c === 'chara_name_area' ? [name] : [], createElement: () => {
    const page = { content: { querySelectorAll: () => [], get textContent() { return page.innerHTML.replace(/<[^>]*>/g, ''); } } };
    return page;
  } };
  const kag = { stat, getMessageInnerLayer: () => ({ html: () => html }) };
  const proto = { start(pm) { if (!stat.is_script) html += '<span>' + pm.val + '</span>'; drawn.push(pm.val); } };
  const text = Object.create(proto); // as ftag.init makes the tags it runs
  text.kag = kag;
  kag.ftag = { master_tag: { text } };
  const p = page({ document, TYRANO: {} });
  p.tick();
  p.ctx.TYRANO.kag = kag;
  p.tick();
  text.start({ val: 'Trời ' });
  html += '<br>';
  text.start({ val: 'mưa.' });
  assert.deepStrictEqual(p.take(), [['Lan', 'Trời '], ['Lan', 'Trời \nmưa.']]);
  html = '';
  name = undefined;
  text.start({ val: 'Hết.' });
  assert.deepStrictEqual(p.take(), [['', 'Hết.']]);
  stat.is_script = true;
  text.start({ val: 'var a = 1;' });
  assert.deepStrictEqual([p.take(), drawn.length, p.warned.length], [[], 4, 0], 'a script is no sentence');
}
console.log('html_lines_sim: ok');
