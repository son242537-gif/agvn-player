/* Files a game's own code asks for: its scripts and lists by Node's require, and the list of its files that DKTools
 * looks names up in. Copyright (c) 2026 agvn.io - MIT License. Cases as in page_cases.js. */
const assert = require('assert');
const { NWJS, page, png, rpg } = require('./samples.js');

/** What DKTools does where there is no NW.js, in short: its list read as the page loads, each name looked up in it. */
function stamp() {
  const xhr = new XMLHttpRequest();
  xhr.open('GET', 'data/Stamp.json', false);
  xhr.overrideMimeType('application/json');
  xhr.send();
  const all = xhr.status === 200 ? JSON.parse(unpacked(xhr.responseText)) : {};
  return name => (name.split('/').concat('__stats__').reduce((at, part) => at && at[part], all) || {}).type;

  function unpacked(text) { // lz-string's decompressFromBase64
    const bytes = atob(text), words = [, , ,];
    let at = 0, width = 2, room = 2, last = '', out = '';
    const read = n => { let v = 0; for (let i = 0; i < n; i++, at++) v |= (bytes.charCodeAt(at >> 3) >> 7 - at % 8 & 1) << i; return v; };
    const add = word => { words.push(word); if (--room === 0) room = 1 << width++; };
    for (;;) {
      let code = read(width);
      if (code === 2) return out;
      if (code < 2) { add(String.fromCharCode(read(code ? 16 : 8))); code = words.length - 1; }
      const word = code < words.length ? words[code] : last + last[0];
      if (last) add(last + word[0]); else if (--room === 0) room = 1 << width++;
      out += last = word;
    }
  }
}

module.exports = [{
  name: "a game's own scripts and lists load by require, and an error in one names its line", without: 'html-node-files.js',
  files: { 'package.json': NWJS,
    'js/libs/hero.js': "const names = require('../../data/names.json');\nmodule.exports = class Hero {\n  name(i) { return names[i].text; }\n};",
    'data/names.json': '[{"text": "Ánh"}]', 'js/bad.js': 'exports.half = 1;\nmissing.call();',
    'index.html': page(`<script>var Hero = require('./js/libs/hero'), bad = require('./js/bad'), after = true;</script>`) },
  async run(p, server) {
    assert.deepStrictEqual(await p.eval('[new Hero().name(0), JSON.stringify(bad), after, typeof module]'), ['Ánh', '{}', true, 'undefined']);
    assert.match(await p.eval('new Promise(done => { try { new Hero().name(1); } catch (e) { done(e.stack); } })'),
      /http:\/\/[^/]+\/js\/libs\/hero\.js:3:/);
    assert.deepStrictEqual(server.told.missing, []);
  },
}, {
  name: 'DKTools finds the files of a game that ships no list of them',
  files: rpg(`var type = (${stamp})();`, { 'js/plugins/DKTools.js': '', 'locales/vi/main.json': '{}', 'img/pictures/vi/Ảnh 絵.png': png(4, 4) }),
  async run(p, server) {
    assert.deepStrictEqual(await p.eval('["locales/vi", "locales/vi/main.json", "img/pictures/vi/Ảnh 絵.png", "locales/ja"].map(type)'),
      ['directory', 'file', 'file', undefined].map(x => x || null));
    assert.deepStrictEqual(server.told.missing, []);
  },
}];
