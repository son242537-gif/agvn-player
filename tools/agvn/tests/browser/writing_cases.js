/* The message window of an RPG Maker game with what its player chose for it (html-writing.js). Copyright (c) 2026 agvn.io -
 * MIT License. The two windows are a few lines each that do in short what MV's and MZ's do with a text: MV draws letter by
 * letter, MZ gathers a run of letters and draws it at a code or the line's end. Cases as in page_cases.js. */
const assert = require('assert');
const { rpg } = require('./samples.js');

/** {pages}: what was drawn, each page a list of lines, each line {text, end}; a page has four lines. */
const COMMON = `
function Window_Base() {} function Window_Message() {} function Game_System() {}
var Pen = document.createElement('canvas').getContext('2d');
Window_Base.prototype.resetFontSettings = function () { this.contents.fontSize = 28; this.contents.face = this.face(); };
Window_Base.prototype.textWidth = function (t) { Pen.font = this.contents.fontSize + 'px ' + this.contents.face; return Pen.measureText(t).width; };
Window_Base.prototype.calcTextHeight = function (state, all) { return this.contents.fontSize + 8; };
Window_Base.prototype.processNewLine = function (s) { s.x = this.from(s); s.y += s.height; s.height = this.calcTextHeight(s, false); };
Window_Message.prototype = Object.create(Window_Base.prototype);
Window_Message.prototype.draw = function (text, x, y) {
  var page = this.pages[this.pages.length - 1], line = page[y] = page[y] || { text: '', end: 0 };
  line.text += text; line.end = x + this.textWidth(text); };
Window_Message.prototype.say = function (text) {
  this.pages = [{}]; this.contents = { width: 400, height: 144 };
  this.resetFontSettings();
  var s = { index: 0, x: 0, y: 0, text: text.replace(/\\\\/g, '\\x1b') }; this.begin(s); s.height = this.calcTextHeight(s, false);
  while (s.index < s.text.length) {
    if (s.y + s.height > 144) { this.pages.push({}); s.y = 0; s.x = this.from(s); }
    this.processCharacter(s);
  }
  if (this.flush) this.flush(s);
  return this.pages.map(function (p) { return Object.keys(p).map(function (y) { return p[y]; }); }); };`;
const MV = COMMON + `
Window_Base.prototype.standardFontFace = function () { return 'GameFont'; };
Window_Base.prototype.face = function () { return this.standardFontFace(); };
Window_Base.prototype.from = function (s) { return s.left; };
Window_Message.prototype.begin = function (s) { s.left = 0; };
Window_Base.prototype.processCharacter = function (s) {
  var c = s.text[s.index++];
  if (c === '\\n') this.processNewLine(s);
  else if (c === '\\x1b') s.index += /^(?:[^A-Za-z]|[A-Za-z]+(\\[\\d+\\])?)/.exec(s.text.slice(s.index))[0].length;
  else { this.draw(c, s.x, s.y); s.x += this.textWidth(c); } };`;
const MZ = COMMON + `
Game_System.prototype.mainFontFace = function () { return 'rmmz-mainfont'; };
Window_Base.prototype.face = function () { return new Game_System().mainFontFace(); };
Window_Base.prototype.from = function (s) { return s.startX; };
Window_Message.prototype.begin = function (s) { s.startX = 0; s.buffer = ''; s.drawing = true; };
Window_Base.prototype.flush = function (s) { if (s.buffer) { this.draw(s.buffer, s.x, s.y); s.x += this.textWidth(s.buffer); } s.buffer = ''; };
Window_Base.prototype.processCharacter = function (s) {
  var c = s.text[s.index++];
  if (c >= ' ') { s.buffer += c; return; }
  this.flush(s);
  if (c === '\\n') this.processNewLine(s);
  else s.index += /^(?:[^A-Za-z]|[A-Za-z]+(\\[\\d+\\])?)/.exec(s.text.slice(s.index))[0].length; };`;

const LONG = 'Hôm nay trời đẹp quá, \\\\C[2]chúng ta cùng ra\\\\C[0] bờ sông\\nchơi một lúc rồi về nhé.\\nEm đợi anh ở cổng.';
/** Another script puts a function of its own over SceneManager.run, as html-compat.js does in a real game. */
const OVER = "\nSceneManager.run = (run => function () { return run.apply(this, arguments); })(SceneManager.run);";
const lines = pages => pages.map(p => p.map(l => l.text.trim()));
const say = text => 'new Window_Message().say("' + text + '")';
const game = (engine, options) => ({ options, files: rpg(engine, { 'js/main.js': 'SceneManager.run();' }) });

/** A line too long goes on in the next, and the rest of its sentence with it. */
const wraps = async p => {
  const pages = await p.eval(say(LONG)), all = pages.flat();
  assert.ok(all.every(l => l.end <= 400), JSON.stringify(all));
  assert.strictEqual(all.map(l => l.text.trim()).join(' '), 'Hôm nay trời đẹp quá, chúng ta cùng ra bờ sông chơi một lúc rồi về nhé. Em đợi anh ở cổng.');
  assert.ok(all.some(l => /sông chơi/.test(l.text)), 'what was cut off goes on with the next line: ' + JSON.stringify(lines(pages)));
  assert.strictEqual(all[all.length - 1].text, 'Em đợi anh ở cổng.', 'a sentence of its own stays on its line');
  assert.deepStrictEqual(lines(await p.eval(say('Ngắn.\\nHai dòng.\\ncó chữ nhỏ'))), [['Ngắn.', 'Hai dòng.', 'có chữ nhỏ']], 'what fits stays as it was');
  assert.ok((await p.eval(say('今日はとても天気がいいので川へ行きましょうね'))).flat().every(l => l.end <= 400), 'a text without spaces');
  const more = await p.eval(say(Array(9).fill('Câu này dài hơn một dòng của khung.').join('\\n')));
  assert.ok(more.length > 1 && more.every(page => page.length <= 4), 'past the last line comes the next page');
};

module.exports = [
  { name: "MV: a line longer than the message window goes on in the next", without: 'html-writing.js', ...game(MV, { writing: { wrap: true } }), run: wraps },
  { name: "MZ: a line longer than the message window goes on in the next", without: 'html-writing.js', ...game(MZ, { writing: { wrap: true } }), run: wraps },
  ...[['MV', MV], ['MZ', MZ]].map(([name, engine]) => ({
    name: name + ": larger letters and the phone's font in the message window", without: 'html-writing.js',
    ...game(engine + OVER, { writing: { size: true, font: true } }),
    async run(p) {
      const pages = await p.eval('(function () { w = new Window_Message(); return w.say("' + LONG + '"); })()');
      assert.deepStrictEqual(await p.eval('[w.contents.fontSize, w.contents.face, w.calcTextHeight({}, false)]'), [32, 'sans-serif', 36]);
      assert.ok(pages.flat().every(l => l.end <= 400), 'larger letters bring the wrap along');
      assert.deepStrictEqual((await p.eval(say('a\\nB\\nC\\nD'))).length, 1, 'four lines are still one page');
    },
  })),
  { name: 'a game that breaks its lines by itself keeps its own way',
    ...game(MV + 'Window_Base.prototype.isWordWrap = function () {};', { writing: { wrap: true, size: true } }),
    async run(p) {
      assert.deepStrictEqual(lines(await p.eval(say(LONG)))[0].length, 3);
      assert.strictEqual(await p.eval('(function () { var w = new Window_Message(); w.say("a"); return w.contents.fontSize; })()'), 28);
    },
  },
];
