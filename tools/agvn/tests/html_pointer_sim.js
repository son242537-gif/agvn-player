/* The finger as a mouse for RPG Maker plugins that read the pointer: assets/agvn/html-pointer.js around a stand-in of the
 * engine's touch handling, MV's and MZ's. Real engines: docs/agvn/tu-sua-loi.md and browser/pointer_cases.js.
 * Copyright (c) 2026 agvn.io - MIT License. Run: node tools/agvn/tests/html_pointer_sim.js */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const src = fs.readFileSync(path.join(__dirname, '../../../app/src/main/assets/agvn/html-pointer.js'), 'utf8');

// what a touch and a mouse do to TouchInput: rpg_core.js 1.6 (MV) keeps the news in _events, rmmz_core.js (MZ) in _newState
const ENGINE = mz => `
var Graphics = { frameCount: 0, pageToCanvasX: x => x * 2, pageToCanvasY: y => y * 2, isInsideCanvas: (x, y) => x >= 0 && x < 816 && y >= 0 && y < 624 };
var TouchInput = { _x: 0, _y: 0, _mousePressed: false, _screenPressed: false, _moved: false, _triggered: false, _released: false, ${mz ? `
  _newState: {}, _currentState: {}, _triggerX: 0, _triggerY: 0, _clicked: false,
  update() { this._currentState = this._newState; this._newState = {}; this._clicked = !!this._currentState.released && !this._moved; },
  isTriggered() { return !!this._currentState.triggered; }, isReleased() { return !!this._currentState.released; },
  isMoved() { return !!this._currentState.moved; }, isHovered() { return !!this._currentState.hovered; }, isClicked() { return this._clicked; },
  news() { return this._newState; },
  _onTrigger(x, y) { this._newState.triggered = true; this.to(x, y); this._triggerX = x; this._triggerY = y; this._moved = false; },
  _onMove(x, y) {
    if (Math.abs(x - this._triggerX) > 10 || Math.abs(y - this._triggerY) > 10) this._moved = true;
    if (this._moved) { this._newState.moved = true; this.to(x, y); }
  },
  _onHover(x, y) { this._newState.hovered = true; this.to(x, y); },` : `
  _events: {},
  update() { for (const n of ['triggered', 'moved', 'released']) { this['_' + n] = !!this._events[n]; this._events[n] = false; } },
  isTriggered() { return this._triggered; }, isReleased() { return this._released; }, isMoved() { return this._moved; },
  news() { return this._events; },
  _onTrigger(x, y) { this._events.triggered = true; this.to(x, y); },
  _onMove(x, y) { this._events.moved = true; this.to(x, y); },`}
  to(x, y) { this._x = x; this._y = y; },
  get x() { return this._x; }, get y() { return this._y; },
  isPressed() { return this._mousePressed || this._screenPressed; },
  _onCancel(x, y) { this.news().cancelled = true; this.to(x, y); },
  _onRelease(x, y) { this.news().released = true; this.to(x, y); },
  _onMouseMove(event) {
    var x = Graphics.pageToCanvasX(event.pageX), y = Graphics.pageToCanvasY(event.pageY);
    if (this._mousePressed) this._onMove(x, y); ${mz ? 'else if (Graphics.isInsideCanvas(x, y)) this._onHover(x, y);' : ''}
  },
  _onTouch(event, what) {
    for (var t of event.changedTouches) what.call(this, Graphics.pageToCanvasX(t.pageX), Graphics.pageToCanvasY(t.pageY), event);
  },
  _onTouchStart(event) {
    this._onTouch(event, function (x, y) {
      if (!Graphics.isInsideCanvas(x, y)) return;
      this._screenPressed = true;
      if (event.touches.length >= 2) this._onCancel(x, y); else this._onTrigger(x, y);
      event.preventDefault();
    });
  },
  _onTouchMove(event) { this._onTouch(event, this._onMove); },
  _onTouchEnd(event) { this._screenPressed = false; this._onTouch(event, this._onRelease); },
  initialize() {
    document.addEventListener('mousemove', this._onMouseMove.bind(this));
    document.addEventListener('touchstart', this._onTouchStart.bind(this));
    document.addEventListener('touchmove', this._onTouchMove.bind(this));
    document.addEventListener('touchend', this._onTouchEnd.bind(this));
  },
};${mz ? `
function Sprite_Clickable() { this._pressed = this._hovered = false; }
Object.assign(Sprite_Clickable.prototype, { onPress() {}, onClick() {}, onMouseEnter() {}, onMouseExit() {},
  processTouch() {
    if (this.isBeingTouched()) {
      if (!this._hovered && TouchInput.isHovered()) { this._hovered = true; this.onMouseEnter(); }
      if (TouchInput.isTriggered()) { this._pressed = true; this.onPress(); }
    } else {
      if (this._hovered) this.onMouseExit();
      this._pressed = this._hovered = false;
    }
    if (this._pressed && TouchInput.isReleased()) { this._pressed = false; this.onClick(); }
  } });` : ''}`;

// a page with the game's canvas, a finger and a mouse; {plugin} is in before the engine starts, {scene()} runs each frame
function game({ mz = false, plugin = '', without = false, engine = true }) {
  const heard = {}, on = who => (type, f, how) => {
    const key = who + type + !!(how && how.capture);
    (heard[key] = heard[key] || []).push(f);
  };
  const ctx = { console, Object, Math, String, Array, moves: [], said: [], document: { addEventListener: on('document ') }, addEventListener: on('window ') };
  const send = (type, ev) => ['window ' + type + true, 'document ' + type + true, 'document ' + type + false, 'window ' + type + false]
    .forEach(who => (heard[who] || []).forEach(f => f(ev)));
  ctx.window = ctx;
  ctx.MouseEvent = function (type, how) { Object.assign(this, how, { type, pageX: how.clientX, pageY: how.clientY, isTrusted: false }); };
  const canvas = { dispatchEvent(ev) { ctx.moves.push([ev.type, ev.clientX, ev.clientY, ev.buttons, ev.bubbles]); send(ev.type, ev); } };
  vm.createContext(ctx);
  if (!without) { vm.runInContext(src, ctx); vm.runInContext(src, ctx); } // a second time it does nothing
  if (engine) vm.runInContext(ENGINE(mz) + plugin + '\nTouchInput.initialize();', ctx);
  const at = (x, y) => ({ target: canvas, clientX: x, clientY: y, pageX: x, pageY: y, screenX: x, screenY: y });
  const finger = type => (x, y, others = 0) => {
    const t = at(x, y), rest = Array.from({ length: others }, () => at(5, 5));
    send(type, { type, changedTouches: [t], touches: type === 'touchend' ? rest : [t, ...rest], preventDefault() {} });
    return g;
  };
  const g = {
    ctx, down: finger('touchstart'), slide: finger('touchmove'), up: finger('touchend'),
    mouse(x, y) { send('mousemove', Object.assign({ type: 'mousemove', isTrusted: true }, at(x, y))); return g; },
    frame(n = 1) { while (n-- > 0) vm.runInContext('TouchInput.update(); if (window.scene) scene(); Graphics.frameCount++;', ctx); return g; },
    said() { return ctx.said.splice(0).join(' '); }, get: code => vm.runInContext(code, ctx),
  };
  return g;
}
const both = (o, job) => [true, false].map(without => job(game(Object.assign({ without }, o))));

// 1. the game that took no touch any more after 83 seconds: it learns the mouse's place from mousemove alone, counts for how
//    many frames that has been the same, and past 5000 of them no touch counts
const STILL = `
var move = TouchInput._onMouseMove, still = 0, last = '';
TouchInput._onMouseMove = function (event) { move.call(this, event); this.mouseX = Graphics.pageToCanvasX(event.pageX); };
function scene() { if (last === String(TouchInput.mouseX)) still++; else { still = 0; last = String(TouchInput.mouseX); }
  if (TouchInput.isTriggered()) said.push(still > 5000 ? 'nothing' : 'taken at ' + TouchInput.mouseX); }`;
assert.deepStrictEqual(both({ plugin: STILL }, g => g.frame(5400).down(100, 90).frame().up(100, 90).frame(60).down(140, 90).frame().said()),
  ['nothing nothing', 'taken at 200 taken at 280']);

// 2. a game without such a plugin sees nothing new: what the engine answers in every frame of a tap, a slide and two fingers
const ALL = `
function scene() { said.push(['isTriggered', 'isPressed', 'isReleased', 'isMoved', 'isHovered', 'isClicked'].filter(n => TouchInput[n] && TouchInput[n]()).join() + '@' + TouchInput.x + ',' + TouchInput.y); }`;
for (const mz of [false, true]) {
  const [before, now] = both({ mz, plugin: ALL }, g => g.frame().down(100, 90).frame(2).up(100, 90).frame(2)
    .down(200, 90).frame().slide(202, 91).frame().slide(240, 120).frame(2).up(240, 120).frame(2)
    .down(50, 50).down(60, 60, 1).frame().up(60, 60, 1).frame().up(50, 50).frame().said());
  assert.strictEqual(now, before);
  assert(/isTriggered/.test(now) && /isMoved/.test(now) && !/isHovered/.test(now), now);
}

// 3. the move is told on the canvas, bubbling, before the touch, and only for one finger on a page of the engine's
const g3 = game({}).down(100, 90).slide(120, 90).down(130, 90, 1).slide(140, 90, 1);
assert.deepStrictEqual(g3.ctx.moves, [['mousemove', 100, 90, 0, true], ['mousemove', 120, 90, 1, true]]);
assert.deepStrictEqual(game({ engine: false }).down(100, 90).ctx.moves, []);
const ORDER = `
for (const type of ['touchstart', 'mousemove']) document.addEventListener(type, function () { said.push(type); });`;
assert.strictEqual(game({ plugin: ORDER }).down(100, 90).said(), 'mousemove touchstart');
const COPY = `
var x = 0; document.addEventListener('mousemove', function (event) { x = event.clientX; });
function scene() { if (TouchInput.isTriggered()) said.push(x > 90 && x < 110 ? 'button' : 'beside it'); }`; // a copy of its own
assert.deepStrictEqual(both({ plugin: COPY }, g => g.down(100, 90).frame().said()), ['beside it', 'button']);

// 4. MV: a plugin that takes every move of the mouse as one of TouchInput's sees it in the frame of the tap
const MOVE = `
TouchInput._onMouseMove = function (event) { this._onMove(Graphics.pageToCanvasX(event.pageX), Graphics.pageToCanvasY(event.pageY)); };`;
assert.deepStrictEqual(both({ plugin: MOVE + 'function scene() { if (TouchInput.isTriggered()) said.push(TouchInput.isMoved()); }' },
  g => g.down(100, 90).frame().said()), ['false', 'true']);

// ...and its picture plugin, which runs the last event of a frame, still runs the click's: also when the click is hidden from
// the pictures below (the plugin's own setting). A real mouse, and the finger as it slides, run the one for a move
const PICTURES = hide => MOVE + `
function Sprite_Picture(name) { this.name = name; }
Sprite_Picture.prototype.callTouch = function () {
  if (TouchInput.isTriggered()) { event = this.name + ' clicked'; ${hide ? 'TouchInput._triggered = false;' : ''} }
  if (TouchInput.isMoved()) event = this.name + ' moved over';
};
var event = '', pictures = [new Sprite_Picture('top'), new Sprite_Picture('below')];
function scene() { event = ''; pictures.forEach(function (p) { p.callTouch(); }); if (event) said.push(event); }`;
for (const [hide, name] of [[false, 'below'], [true, 'top']]) {
  assert.deepStrictEqual(both({ plugin: PICTURES(hide) }, g => g.down(100, 90).frame(3).said()), [name + ' clicked', name + ' clicked']);
}
assert.strictEqual(game({ plugin: PICTURES(false) }).mouse(100, 90).frame().down(100, 90).frame().slide(110, 90).frame().said(),
  'below moved over,below clicked,below moved over'.split(',').join(' '));

// 5. MV, Yanfly's battles: who is under a mouse at rest is picked in every frame, so a touch leaves that place as it was
const OVER = `
var move = TouchInput._onMouseMove;
TouchInput._onMouseMove = function (event) { move.call(this, event); this._mouseOverX = Graphics.pageToCanvasX(event.pageX); this._mouseOverY = Graphics.pageToCanvasY(event.pageY); };`;
assert.strictEqual(game({ plugin: OVER }).down(100, 90).frame().get('String([TouchInput._mouseOverX, TouchInput._mouseOverY])'), ',');
assert.strictEqual(game({ plugin: OVER }).down(1, 1).mouse(30, 40).down(100, 90).get('String([TouchInput._mouseOverX, TouchInput._mouseOverY])'), '60,80');

// 6. MZ: a picture button is entered as it is pressed, which a card game needs; windows see no hover, so that one tap does not
//    both pick a line and confirm it; and a real mouse enters and leaves as it did
const BUTTON = `
var button = new Sprite_Clickable(), shown = true;
button.isBeingTouched = function () { return shown && TouchInput.x > 150 && TouchInput.x < 250; };
['onMouseEnter', 'onPress', 'onClick', 'onMouseExit'].forEach(function (n) { button[n] = function () { said.push(n); }; });
function scene() { button.processTouch(); if (TouchInput.isHovered()) said.push('hovered'); }`;
assert.deepStrictEqual(both({ mz: true, plugin: BUTTON }, g => g.down(100, 90).frame(2).up(100, 90).frame(2).down(300, 90).frame().said()),
  ['onPress onClick', 'onMouseEnter onPress onClick onMouseExit']);
assert.strictEqual(game({ mz: true, plugin: BUTTON }).down(1, 1).up(1, 1).frame().mouse(100, 90).frame(2).mouse(300, 90).frame().said(),
  'onMouseEnter hovered onMouseExit hovered');
const later = game({ mz: true, plugin: BUTTON + 'shown = false;' }).down(100, 90).frame(2).up(100, 90).frame(2);
later.get('shown = true');
assert.strictEqual(later.frame(3).said(), ''); // it came up where the last touch was: nobody entered it

console.log('html_pointer_sim: ok');
