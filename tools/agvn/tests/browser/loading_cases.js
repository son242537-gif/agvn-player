/* When "Đang nạp game…" goes (html-loading.js, AgvnHtmlLoading): at the first thing a player can see, not before.
 * Copyright (c) 2026 agvn.io - MIT License. What a case is: page_cases.js. */
const assert = require('assert'), fs = require('fs'), path = require('path');
const { NWJS, page, png, rpg } = require('./samples.js');
const ASK = fs.readFileSync(path.join(__dirname, '..', '..', '..', '..', 'app/src/main/assets/agvn/html-loading.js'), 'utf8');

module.exports = [{
  name: 'a page game loads until its canvas is drawn on',
  files: { 'package.json': NWJS, 'index.html': page('<style>body { background: #000; }</style>',
    '<div style="height: 300px"></div><canvas id="c" width="300" height="200"></canvas>') },
  async run(p) {
    assert.strictEqual(await p.eval(ASK), false, 'a blank canvas');
    await p.eval('(function draw() { c.getContext("2d").fillRect(0, 0, 9, 9); requestAnimationFrame(draw); })(); 0');
    await p.until('__agvnFrame.frames > 1');
    assert.strictEqual(await p.eval(ASK), true);
    await p.eval('window.__agvnLeaving = true');
    assert.strictEqual(await p.eval(ASK), false, 'the page that is being loaded again');
  },
}, {
  name: 'a page game loads until a word or a picture of it shows',
  files: { 'package.json': NWJS, 'hero.png': png(40, 30), 'frame.html': page('', 'Bắt đầu'), 'index.html': page('', '<p hidden>x</p>') },
  async run(p) {
    assert.strictEqual(await p.eval(ASK), false);
    for (const add of ['document.createTextNode("Bắt đầu")', 'Object.assign(new Image(), { src: "hero.png" })',
      'Object.assign(document.createElement("iframe"), { src: "frame.html" })']) {
      await p.eval('document.body.append(last = ' + add + '); 0');
      await p.until(ASK);
      await p.eval('last.remove(); 0');
      assert.strictEqual(await p.eval(ASK), false);
    }
  },
}, {
  name: 'RPG Maker loads until the scene after its boot has started',
  files: rpg('function Scene_Boot() {} function Scene_Title() {} var going = false;'
    + 'SceneManager.isCurrentSceneStarted = function () { return going; };'),
  async run(p) {
    await p.until('SceneManager._scene');
    await p.eval('SceneManager._scene = new Scene_Boot(); going = true; 0');
    assert.strictEqual(await p.eval(ASK), false);
    await p.eval('SceneManager._scene = new Scene_Title(); going = false; 0');
    assert.strictEqual(await p.eval(ASK), false, 'made, its pictures still on their way');
    await p.eval('going = true');
    assert.strictEqual(await p.eval(ASK), true);
    await p.eval('SceneManager._scene = null; __agvnFatal = "Failed to load: data/System.json"; 0');
    assert.strictEqual(await p.eval(ASK), true, 'an error has a bar of its own');
  },
}];
