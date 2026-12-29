/* Checks assets/agvn/html-reading.js: "Lưu", "Tải" and "Tự chạy" of an RPG Maker MV/MZ page. Its messages go on by
 * themselves after the time to read them, choices wait, and the save and load screens open only where the game can.
 * Run: node tools/agvn/tests/html_reading_sim.js. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const src = fs.readFileSync(path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'assets', 'agvn',
  'html-reading.js'), 'utf8');

let clock = 5000; // ms, as the page's performance.now()
function page(names) {
  const heard = [], document = { addEventListener: (event, f) => heard.push([event, f]) };
  const ctx = Object.assign({ Math, String, performance: { now: () => clock }, document,
    shown: () => heard.forEach(([event, f]) => event === 'visibilitychange' && f()) }, names);
  ctx.window = ctx;
  vm.createContext(ctx);
  vm.runInContext(src, ctx, { filename: 'html-reading.js' });
  vm.runInContext(src, ctx); // loaded twice: one function
  return ctx;
}

// a page that is not an RPG Maker game, or one that has not loaded its engine yet
for (const key of ['AGVN_AUTO', 'AGVN_SAVE', 'AGVN_LOAD']) assert.strictEqual(page({}).__agvnRead(key), 'no');

/* The engine's window for messages, as far as it goes here: it pauses at the end of a text, asks isTriggered once a
 * frame while it does, and also while the text still appears, to show the rest at once. */
function engine() {
  const game = { ok: false, shown: [], choice: false, fast: 0, queue: [] };
  function Window_Message() { this.pause = false; this._textState = null; }
  Window_Message.prototype.isTriggered = function () { return game.ok; };
  Window_Message.prototype.startPause = function () { this.pause = true; };
  Window_Message.prototype.update = function () {
    if (game.choice) return;
    if (this.pause) {
      if (this.isTriggered()) { this.pause = false; game.shown.push(game.text); game.text = null; }
    } else if (game.text) {
      if (this.isTriggered()) game.fast++;
      this.startPause();
    } else if (game.queue.length) {
      game.text = game.queue.shift();
    }
  };
  game.names = { Window_Message, $gameMessage: { allText: () => game.text, isBusy: () => !!game.text } };
  game.window = new Window_Message();
  game.run = ms => { for (const end = clock + ms; clock < end;) { clock += 16; game.window.update(); } return game.shown.length; };
  return game;
}

{
  const game = engine(), p = page(game.names);
  game.queue.push('Xin chào.', 'a'.repeat(250), '\\C[2]\\N[1]\\C[0]: \\V[12] vàng\\.\\.\\|', '日本語'.repeat(20), 'cuối');
  assert.strictEqual(game.run(60000), 0, 'without the key a message waits for the reader');
  assert.strictEqual(p.__agvnRead('AGVN_AUTO'), 'on');
  assert.strictEqual(game.run(1500), 0, 'read from the tap on, however long it was up');
  assert.strictEqual(game.run(1000), 1);
  assert.strictEqual(game.run(15000), 1, '250 letters: more than 15 seconds');
  assert.strictEqual(game.run(2200), 2);
  assert.strictEqual(game.run(700), 2);
  assert.strictEqual(game.run(300), 3, 'only the 7 letters that show are counted, not the codes');
  assert.strictEqual(game.run(8000), 3, '60 Japanese letters: as 120');
  assert.strictEqual(game.run(1200), 4);
  game.ok = true;
  game.run(48);
  assert.strictEqual(game.shown.length, 5, 'a tap goes on at once');
  game.ok = false;
  assert.strictEqual(game.fast, 0, 'the text still appears at the speed of the game');

  game.queue.push('chọn đi', 'sau đó');
  game.run(100);
  game.choice = true;
  assert.strictEqual(game.run(60000), 5, 'a choice waits for the player');
  game.choice = false;
  assert.strictEqual(p.__agvnRead('AGVN_AUTO'), 'off');
  assert.strictEqual(game.run(60000), 5, 'off: messages wait again');
  assert.strictEqual(p.__agvnRead('AGVN_AUTO'), 'on');
  assert.strictEqual(game.run(6000), 7);

  game.queue.push('mở menu rồi đọc tiếp'); // 20 letters: 2.7 seconds
  assert.strictEqual(game.run(1500), 7);
  clock += 60000; // the menu is open, or another app: no frames
  p.shown();
  assert.strictEqual(game.run(2000), 7, 'read from the moment the page shows again');
  assert.strictEqual(game.run(1000), 8);
}

// "Lưu" where the game's own menu opens, "Tải" on the map and the title screen
{
  function Scene_Map() {} function Scene_Title() {} function Scene_Battle() {} function Scene_Save() {} function Scene_Load() {}
  const is = { menu: true, save: true, message: false, busy: false, changing: false }, opened = [];
  for (const S of [Scene_Map, Scene_Title, Scene_Battle, Scene_Save]) S.prototype.isBusy = () => is.busy;
  Scene_Map.prototype.isMenuEnabled = () => is.menu;
  const SceneManager = { _scene: null, isSceneChanging: () => is.changing, push(S) { opened.push(S.name); } };
  const p = page({ Scene_Map, Scene_Title, Scene_Battle, Scene_Save, Scene_Load, SceneManager,
    $gameSystem: { isSaveEnabled: () => is.save }, $gameMessage: { isBusy: () => is.message } });
  const tap = key => { opened.length = 0; const said = p.__agvnRead(key); return said + ' ' + opened.join(); };
  assert.deepStrictEqual([tap('AGVN_SAVE'), tap('AGVN_LOAD')], ['no ', 'no '], 'no scene yet');
  SceneManager._scene = new Scene_Map();
  assert.deepStrictEqual([tap('AGVN_SAVE'), tap('AGVN_LOAD')], ['ok Scene_Save', 'ok Scene_Load']);
  for (const [name, value, load] of [['menu', false, 'ok Scene_Load'], ['save', false, 'ok Scene_Load'],
    ['message', true, 'ok Scene_Load'], ['busy', true, 'no '], ['changing', true, 'no ']]) {
    is[name] = value;
    assert.deepStrictEqual([tap('AGVN_SAVE'), tap('AGVN_LOAD')], ['no ', load], name);
    is[name] = !value;
  }
  SceneManager._scene = new Scene_Title();
  assert.deepStrictEqual([tap('AGVN_SAVE'), tap('AGVN_LOAD')], ['no ', 'ok Scene_Load']);
  for (const S of [Scene_Battle, Scene_Save]) {
    SceneManager._scene = new S();
    assert.deepStrictEqual([tap('AGVN_SAVE'), tap('AGVN_LOAD')], ['no ', 'no '], S.name);
  }
}
console.log('html_reading_sim: ok');
