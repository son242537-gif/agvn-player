/* What a TyranoBuilder game gets of the app's scripts (AgvnHtmlChoices): its picture back, its errors told, and nothing of
 * NW.js. Copyright (c) 2026 agvn.io - MIT License. A few lines in place of the engine; cases as in page_cases.js. */
const assert = require('assert');
const { page } = require('./samples.js');

/** Such a game: its story in the page, and a canvas of {width} x {height} over it. */
const tyrano = (width, height, script = '') => ({
  'tyrano/tyrano.js': '(function (root, factory) { if (typeof module === "object" && module.exports) module.exports = factory();'
    + ' else root.jQuery = factory(); })(window, function () { return { fn: "jQuery" }; });',
  'index.html': page('<style>body { margin: 0; }</style><script src="tyrano/tyrano.js"></script>', '<p id="said">Trang 1</p>'
    + '<canvas id="c" style="position: absolute; left: 0; top: 0" width="' + width + '" height="' + height + '"></canvas>'
    + '<script>var gl = c.getContext("webgl"), scene = 1;' + script + '</script>') });
const lose = 'gl.getExtension("WEBGL_lose_context").loseContext()';

module.exports = [{
  name: 'a Tyrano game finds no Node, so its jQuery is its own',
  files: tyrano(100, 100),
  async run(p) {
    assert.deepStrictEqual(await p.eval('[jQuery.fn, typeof require, typeof process, typeof module, typeof nw]'),
      ['jQuery', 'undefined', 'undefined', 'undefined', 'undefined']);
  },
}, {
  name: 'a Tyrano game whose whole picture is lost is loaded again', without: 'html-recover.js',
  files: tyrano(830, 380),
  async run(p) {
    await p.eval('scene = 2; ' + lose);
    await p.skip(6);
    await p.until('document.body && document.body.innerText.includes("nạp lại") && scene === 1');
  },
}, {
  name: 'a Tyrano game that loses a small effect goes on with its story',
  files: tyrano(200, 150),
  async run(p) {
    await p.eval('scene = 2; ' + lose);
    await p.skip(12);
    assert.deepStrictEqual(await p.eval('[scene, said.innerText, typeof __agvnFatal]'), [2, 'Trang 1', 'undefined']);
  },
}, {
  name: 'a Tyrano game that an error left empty tells it', without: 'html-stop.js',
  files: { 'tyrano/tyrano.js': '', 'index.html': page('', '<div></div><script>undefined.start();</script>') },
  async run(p) {
    await p.skip(20);
    assert.match(String(await p.eval('window.__agvnFatal')), /^TypeError/);
  },
}];
