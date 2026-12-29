/* Faults of RPG Maker games that need a real page: its width on a phone, a finger, pictures that are really decoded.
 * Copyright (c) 2026 agvn.io - MIT License. The engine is the few lines of samples.js; cases as in page_cases.js. */
const assert = require('assert');
const { JPEG, KEY, OGG, WEBP, encrypted, png, rpg } = require('./samples.js');

module.exports = [{
  name: "RPG Maker's page is as wide as the screen",
  files: rpg('var corner = innerWidth;'),
  async run(p) { assert.deepStrictEqual(await p.eval('[corner, innerWidth, innerHeight]'), [837, 837, 385]); },
}, {
  name: 'a finger on a name box over the game is the box\'s, on the game the engine\'s', without: 'html-compat.js',
  files: rpg('', {}, '<form style="position: absolute; left: 300px; top: 100px"><input id="who"></form>'),
  async run(p) {
    await p.tap(340, 110);
    await p.until('document.activeElement.id === "who"');
    assert.deepStrictEqual(await p.eval('[TouchInput.taps, __bench.fields]'), [0, [true]]); // and the app hears of the field
    await p.tap(100, 200);
    assert.deepStrictEqual(await p.eval('[TouchInput.taps, TouchInput.x, TouchInput.y]'), [1, 100, 200]);
  },
}, {
  name: 'an encrypted picture is shown, a missing or empty one is empty, and the game goes on',
  files: rpg(`Decrypter.key = '${KEY}'; var all = ['Hero', 'None', 'Cut'].map(n => new Bitmap('img/pictures/' + n + '.rpgmvp'));`,
    { 'img/pictures/Hero.rpgmvp': encrypted(png(40, 30)), 'img/pictures/Cut.rpgmvp': '' }),
  async run(p, server) {
    await p.until('all.every(b => b.state)');
    assert.deepStrictEqual(await p.eval('all.map(b => b.state + " " + b._image.naturalWidth)'), ['loaded 40', 'loaded 1', 'loaded 1']);
    assert.deepStrictEqual(server.told.standIns.sort(), ['/img/pictures/Cut.rpgmvp', '/img/pictures/None.rpgmvp']);
  },
}, {
  name: 'a picture encrypted with another key than the game\'s is shown too',
  files: rpg(`Decrypter.key = '${KEY}'; var all = ['pictures/Scene.rpgmvp', 'pictures/Scene.png', 'system/IconSet.rpgmvp']
    .map(n => new Bitmap('img/' + n));`,
    { 'img/pictures/Scene.rpgmvp': encrypted(png(40, 30), 'c0ffee'.padEnd(32, '7')), 'img/system/IconSet.rpgmvp': encrypted(png(8, 8)) }),
  async run(p, server) {
    await p.until('all.every(b => b.state)');
    assert.deepStrictEqual(await p.eval('all.map(b => b.state + " " + b._image.naturalWidth)'), ['loaded 40', 'loaded 40', 'loaded 8']);
    assert.deepStrictEqual(server.told.standIns, ['/img/pictures (wrong key, repaired)']);
  },
}, {
  name: 'a WebP, a JPEG and a sound encrypted with another key than the game\'s open too',
  files: rpg(`Decrypter.key = '${KEY}'; var all = ['a', 'b'].map(n => new Bitmap('img/pictures/' + n + '.rpgmvp'));
    var sound = fetch('audio/bgm/Theme.rpgmvo').then(r => r.arrayBuffer())
      .then(b => new AudioContext().decodeAudioData(Decrypter.decrypt(b).buffer)).then(s => s.duration);`,
    { 'img/pictures/a.rpgmvp': encrypted(WEBP, 'c0ffee'.padEnd(32, '7')), 'img/pictures/b.rpgmvp': encrypted(JPEG, 'c0ffee'.padEnd(32, '7')),
      'img/system/IconSet.rpgmvp': encrypted(png(8, 8)), 'audio/se/Ok.rpgmvo': encrypted(OGG),
      'audio/bgm/Theme.rpgmvo': encrypted(OGG, 'c0ffee'.padEnd(32, '7')) }),
  async run(p, server) {
    await p.until('all.every(b => b.state)');
    assert.deepStrictEqual(await p.eval('all.map(b => b.state + " " + b._image.naturalWidth + "x" + b._image.naturalHeight)'),
      ['loaded 16x8', 'loaded 16x8']);
    assert.ok(Math.abs(await p.eval('sound') - 0.1) < 0.02);
    assert.strictEqual(server.told.standIns.length, 3);
  },
}, {
  name: 'a plugin that tries the names of pictures hears which are missing', without: 'html-pictures.js',
  files: rpg('var none = new Bitmap("img/pictures/none.png");', { 'img/pictures/there.png': png(5, 5) }),
  async run(p) {
    assert.strictEqual(await p.until('none.state'), 'loaded', "the engine's own is the empty picture");
    assert.deepStrictEqual(await p.eval(`Promise.all(['there', 'none'].map(n => new Promise(done => {
      var xhr = new XMLHttpRequest(); xhr.open('GET', 'img/pictures/' + n + '.png'); xhr.onload = () => done(xhr.status); xhr.send(); })))`),
      [200, 404]);
  },
}, {
  name: 'a map the game lacks stops it with its name', without: 'html-rpg-files.js',
  files: rpg('function scene() { if (!window.asked) { asked = true; DataManager.loadDataFile("$dataMap", "Map004.json"); } }'),
  async run(p) {
    assert.strictEqual(await p.until('Graphics.printed'), 'Failed to load: data/Map004.json');
    assert.strictEqual(await p.eval('__agvnFatal'), 'Failed to load: data/Map004.json');
  },
}, {
  name: 'a small error of a plugin does not stop the game', without: 'html-compat.js',
  files: rpg('var steps = 0; function scene() { if (++steps === 3) undefined.opacity = 1; }'),
  async run(p) { await p.until('steps > 9'); },
}];
