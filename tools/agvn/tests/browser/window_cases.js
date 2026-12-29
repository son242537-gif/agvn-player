/* A page made for a window of a PC on a phone's screen (AgvnHtmlChoices.WINDOW, html-window.js). Copyright (c) 2026
 * agvn.io - MIT License. {options}: what app_server.js is told; the rest as in page_cases.js. */
const assert = require('assert');
const { NWJS, page } = require('./samples.js');

/** A title over a menu at the bottom right, placed by hand in 1280 x 720. */
const PLACED = '<style>body { margin: 0; } #title { position: absolute; left: 100px; top: 40px; width: 1000px; }'
  + '#menu { position: absolute; left: 1000px; top: 640px; width: 260px; height: 60px; }</style>';
const BODY = '<div id="title">Tên game</div><button id="menu" onclick="window.pressed = true">Bắt đầu</button>';
const PC = { pcWindow: [1280, 720] };
/** Where {id} is on the screen of 837 x 385, in its units. */
const place = id => `(() => { var r = ${id}.getBoundingClientRect(), s = 837 / innerWidth;
  return [r.right * s, r.bottom * s].map(Math.round); })()`;

module.exports = [{
  name: 'a page placed by hand in 1280 x 720 is all on the screen, and a finger finds its buttons', without: 'html-window.js', options: PC,
  files: { 'package.json': NWJS, 'index.html': page(PLACED, BODY) },
  async run(p) {
    assert.deepStrictEqual(await p.eval('[innerWidth, innerHeight >= 720]'), [1566, true]);
    const [right, bottom] = await p.eval(place('menu'));
    assert.ok(right <= 837 && bottom <= 385, right + ' x ' + bottom);
    await p.tap(1130, 670); // this command takes the page's own units
    await p.until('window.pressed');
  },
}, {
  name: 'turned upright, the page keeps its window', options: PC,
  files: { 'package.json': NWJS, 'index.html': page(PLACED + '<meta name="viewport" content="user-scalable=no">', BODY) },
  async run(p) {
    assert.strictEqual(await p.eval('innerWidth'), 1566, 'a viewport that says no width gives way');
    await p.cdp('Emulation.setDeviceMetricsOverride', { width: 385, height: 837, deviceScaleFactor: 3, mobile: true });
    await p.eval('__agvnFit(385, 837)');
    await p.until('innerWidth === 1280');
    assert.ok(await p.eval('innerHeight') > 720);
  },
}, {
  name: "a page that says its width stays as wide as the screen", options: PC,
  files: { 'package.json': NWJS, 'index.html': page(PLACED + '<meta name="viewport" content="width=device-width, initial-scale=1">', BODY) },
  async run(p) {
    const wide = 'document.documentElement.clientWidth'; // innerWidth counts what runs off the page's edge
    await p.until(wide + ' === 837');
    assert.strictEqual(await p.eval('__agvnFit(385, 837), new Promise(done => setTimeout(() => done(' + wide + '), 100))'), 837);
  },
}];
