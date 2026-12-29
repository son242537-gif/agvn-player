/* The finger as a mouse: what a plugin hears of a touch (html-pointer.js), and where the app's mouse keys act
 * (AgvnHtmlKeys). Copyright (c) 2026 agvn.io - MIT License. Cases as in page_cases.js. */
const assert = require('assert'), fs = require('fs'), path = require('path');
const { page, rpg } = require('./samples.js');

const LEFT = 1, MIDDLE = 2, RIGHT = 3, UP = 4, DOWN = 5;
/** {mouse(action), rightButton(down, menu)} of the app's AgvnHtmlKeys, whose lines are JavaScript too but for the types. */
const keys = (() => {
  const java = fs.readFileSync(path.join(__dirname, '../../../../app/src/main/java/com/winlator/cmod/agvn/AgvnHtmlKeys.java'), 'utf8');
  const functions = ['at', 'wheel', 'mouse', 'rightButton'].map(name => {
    const [, params, body] = new RegExp('static String ' + name + '\\((.*)\\) \\{\\n([^]*?)\\n {4}\\}\\n').exec(java);
    return `function ${name}(${params.replace(/\b(String|int|boolean) /g, '')}) {${body.replace('String body;', 'var body;')}}`;
  });
  return new Function('AgvnLightActions', functions.join('\n') + '\nreturn { mouse, rightButton };')(
    { LEFT_CLICK: LEFT, MIDDLE_CLICK: MIDDLE, RIGHT_CLICK: RIGHT, SCROLL_UP: UP, SCROLL_DOWN: DOWN });
})();

module.exports = [{
  name: 'a finger moves the mouse of a plugin that learns its place from mousemove', without: 'html-pointer.js',
  files: rpg(`
TouchInput._events = {}; // where the engine keeps the news of a frame
var said = [], move = TouchInput._onMouseMove, touch = TouchInput._onTouchStart;
TouchInput._onMouseMove = function (event) {
  move.call(this, event);
  said.push(['mouse at', event.pageX, event.pageY, event.buttons, event.sourceCapabilities.firesTouchEvents].join(' '));
};
TouchInput._onTouchStart = function (event) { touch.call(this, event); said.push('touch'); };`),
  async run(p) {
    const finger = (type, x, y) => p.cdp('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchEnd' ? [] : [{ x, y }] });
    await p.tap(300, 200);
    await finger('touchStart', 100, 90);
    await finger('touchMove', 160, 140);
    await finger('touchEnd');
    assert.deepStrictEqual(await p.eval('said'),
      ['mouse at 300 200 0 true', 'touch', 'mouse at 100 90 0 true', 'touch', 'mouse at 160 140 1 true']);
    await p.eval(keys.rightButton(true, true)); // aims there, whichever key set it is in
    assert.deepStrictEqual(await p.eval('[TouchInput.button, TouchInput.x, TouchInput.y]'), [2, 160, 140]);
  },
}, {
  name: "mouse keys act where the player last touched, the reading keys' Menu at the centre",
  files: { 'index.html': page('<meta name="viewport" content="width=device-width">'
      + '<style>body { margin: 0; } div { position: absolute; width: 150px; height: 120px; }</style>',
    `<div id="corner"></div><div id="middle" style="left: 350px; top: 130px"></div><script>
var said = [];
['mousemove', 'mousedown', 'mouseup', 'click', 'contextmenu', 'wheel'].forEach(function (type) {
  document.addEventListener(type, function (e) { said.push([type, e.target.id, e.clientX, e.clientY, e.button || e.deltaY || 0].join(' ')); });
});</script>`) },
  async run(p) {
    const press = async script => { await p.eval(script); return p.eval('said.splice(0)'); };
    const left = at => ['mousedown', 'mouseup', 'click'].map(type => type + ' ' + at + ' 0');
    assert.deepStrictEqual(await press(keys.mouse(LEFT)), left('middle 418 192')); // before any touch
    await p.tap(60, 50);
    await p.until('said.length > 3'); // no engine cancels the touch: the browser itself makes a move and a click of it
    assert.deepStrictEqual(await press('0'), ['mousemove corner 60 50 0', ...left('corner 60 50')]);
    assert.deepStrictEqual(await press(keys.mouse(LEFT)), left('corner 60 50'));
    assert.deepStrictEqual(await press(keys.mouse(MIDDLE)), ['mousedown corner 60 50 1', 'mouseup corner 60 50 1']);
    assert.deepStrictEqual(await press(keys.mouse(UP) + keys.mouse(DOWN)), ['wheel corner 60 50 -120', 'wheel corner 60 50 120']);
    assert.deepStrictEqual(await press(keys.rightButton(true, false) + keys.rightButton(false, false)),
      ['mousedown', 'mouseup', 'contextmenu'].map(type => type + ' corner 60 50 2'));
    assert.deepStrictEqual(await press(keys.rightButton(true, true)), ['mousedown middle 418 192 2']);
    assert.deepStrictEqual(await press(keys.mouse(LEFT)), left('corner 60 50')); // a key's own click is no touch of the player
    await p.tap(700, 300);
    await p.until('said.length > 3');
    await press('0');
    assert.deepStrictEqual(await press(keys.mouse(LEFT)), left('middle 418 192')); // nothing of the game lies there
  },
}];
