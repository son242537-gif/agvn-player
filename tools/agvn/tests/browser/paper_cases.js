/* Pages that name no background (AgvnHtmlPaper, html-paper.js): white paper on a PC. Copyright (c) 2026 agvn.io - MIT
 * License. Cases as in page_cases.js; {paper}: what the app hears of the page. */
const assert = require('assert'), fs = require('fs'), path = require('path');
const { page, png } = require('./samples.js');

const SCRIPT = fs.readFileSync(path.join(__dirname, '../../../../app/src/main/assets/agvn/html-paper.js'), 'utf8');
const paper = (name, white, head, body, files = {}) => ({
  name, files: { 'index.html': page(head, body), ...files },
  async run(p) { assert.strictEqual(await p.eval(SCRIPT), white); },
});

module.exports = [
  paper('black words on no background are on white paper', true, '', '<h1>Day 1</h1>'),
  paper('so they are where a story writes them late, over a menu of its own', true, '',
    '<p style="display: none">not seen</p><div style="background: #222; color: #fff">Menu</div><div id="story"><a>Go on</a></div>'),
  paper('light words stay on black', false, '<style>body { color: #ddd; }</style>', '<h1>Day 1</h1>'),
  paper('a background of its own is kept', false, '<style>body { background: #eee; }</style>', '<h1>Day 1</h1>'),
  paper('black words over a picture, a canvas or a box are left alone', false, '',
    '<style>.over { position: absolute; left: 20px; }</style><img src="a.png" class="over" style="top: 0"><p class="over" style="top: 30px">One</p>'
    + '<canvas class="over" style="top: 200px"></canvas><p class="over" style="top: 210px">Two</p>'
    + '<div class="over" style="top: 100px; background: tan">Three</div><button class="over" style="top: 150px">Four</button>',
    { 'a.png': png(300, 90) }),
  paper('words nobody sees say nothing', false, '', '<p style="visibility: hidden">a</p><p style="position: absolute; top: -90px">b</p>'
    + '<p style="opacity: 0; height: 0; overflow: hidden">c</p>'),
];
