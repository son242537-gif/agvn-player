/* The files a game writes with fs, kept as files (html-disk.js, AgvnHtmlDisk; its rules here: disk.js). Copyright (c)
 * 2026 agvn.io - MIT License. Cases as in page_cases.js. */
const assert = require('assert');
const { page, NWJS, png } = require('./samples.js');

const SHOT = png(3, 2).toString('base64');
const GAME = `var fs = require('fs'), path = require('path'), before = fs.existsSync('album/shot.png');
  if (!before) { fs.mkdirSync('album'); fs.writeFileSync('album/shot.png', '${SHOT}', 'base64'); fs.appendFileSync('log.txt', 'a'); }
  fs.appendFileSync('log.txt', 'b');
  var img = new Image(); img.onload = function () { size = [img.width, img.height]; }; img.onerror = function () { size = 'no picture'; };
  img.src = 'album/Shot.png?' + Date.now(); started = true;`;
const files = { 'package.json': NWJS, 'index.html': page('', '<script>' + GAME + '</script>'), 'album/first.png': png(1, 1), 'data/a.json': '{"a":1}' };

module.exports = [{
  name: 'a picture a plugin saves is shown, also after the game is opened again', without: 'html-disk.js', options: { disk: true }, files,
  async run(p) {
    await p.until('window.size');
    assert.deepStrictEqual(await p.eval('size'), [3, 2]);
    assert.strictEqual(await p.eval('Object.keys(localStorage).join()'), '', 'the page keeps no copy');
    await p.eval('size = null; location.reload(); 0');
    await p.until('window.started && before && window.size');
    assert.deepStrictEqual(await p.eval('size'), [3, 2]);
    assert.strictEqual(await p.eval('fs.readFileSync("log.txt")'), 'abb');
    assert.deepStrictEqual(await p.eval('fs.readdirSync("album")'), ['first.png', 'shot.png'], 'with those of the game');
    assert.deepStrictEqual(await p.eval('[fs.statSync("album/shot.png").size, fs.readFileSync("album/shot.png", "base64")]'),
      [Buffer.from(SHOT, 'base64').length, SHOT]);
    // over a file of the game's, which comes back when it is deleted
    assert.deepStrictEqual(await p.eval('fs.writeFileSync("data/a.json", "mine"), [fs.readFileSync("data/A.json"), (fs.unlinkSync("data/a.json"), fs.readFileSync("data/a.json"))]'),
      ['mine', '{"a":1}']);
    // larger than the page's storage takes
    assert.strictEqual(await p.eval('fs.writeFileSync("big.bin", new Uint8Array(9e6)), fs.statSync("big.bin").size'), 9e6);
  },
}, {
  name: 'what the page kept before goes to the folder, and the folder counts when both have a file',
  options: { disk: true }, files: { ...files, 'agvn-files/two.txt': 'folder' },
  async run(p) {
    await p.until('window.size');
    await p.eval('fs.unlinkSync("album/shot.png"); localStorage.setItem("agvn_fs:/old.txt", "old"); localStorage.setItem("agvn_fs:/two.txt", "page"); localStorage.setItem("agvn_fs:/album/shot.png", "\\0agvn-b64:' + SHOT + '"); size = null; started = false; location.reload(); 0');
    await p.until('window.started && window.size');
    assert.deepStrictEqual(await p.eval('[fs.readFileSync("old.txt"), fs.readFileSync("two.txt"), Object.keys(localStorage).join()]'), ['old', 'folder', '']);
    assert.deepStrictEqual(await p.eval('size'), [3, 2], 'a picture saved before is shown');
    assert.deepStrictEqual(await p.eval('fs.writeFileSync("old.txt", "new"), [fs.readFileSync("old.txt"), Object.keys(localStorage).join()]'), ['new', '']);
  },
}, {
  name: 'turned off, the page keeps what it writes as before, and what the folder has is read', options: {},
  files: { ...files, 'agvn-files/two.txt': 'folder' },
  async run(p) {
    await p.until('window.size');
    assert.deepStrictEqual(await p.eval('[size, __bench.wrote]'), [[1, 1], true], 'an empty picture');
    assert.strictEqual(await p.eval('fs.readFileSync("two.txt")'), 'folder');
    assert.strictEqual(await p.eval('fs.writeFileSync("two.txt", "page"), fs.readFileSync("two.txt")'), 'page');
    await p.eval('started = false; location.reload(); 0');
    await p.until('window.started');
    assert.strictEqual(await p.eval('fs.readFileSync("two.txt")'), 'page', 'the last one written');
  },
}];
