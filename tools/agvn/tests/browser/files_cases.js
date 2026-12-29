/* What a page asks of its browser and WebView leaves to the app: a file for the player, a film over the whole screen
 * (html-files.js). Copyright (c) 2026 agvn.io - MIT License. Cases as in page_cases.js; the file picker and the place of
 * the film are Android's and only a phone shows them. */
const assert = require('assert');
const { NWJS, page, rpg } = require('./samples.js');

const EXPORT = 'function give(text, name) { var a = document.createElement("a"), url = URL.createObjectURL(new Blob([text]));'
  + 'a.href = url; a.download = name; return [a, url]; }';

module.exports = [{
  name: 'a save the page exports is handed to the app, however its link is clicked', without: 'html-files.js',
  files: { 'index.html': page('<script>' + EXPORT + '</script>',
    '<a id="shown" download="shown.txt" href="data:text/plain,%C4%91%C3%A3%20l%C6%B0u"><b>Xuất save</b></a>') },
  async run(p) {
    // on no page, by click() and as FileSaver.js does it, the address dropped at once; on the page; by a finger
    await p.eval(`var one = give('a', 'one.json'); one[0].click(); URL.revokeObjectURL(one[1]);
      var two = give('b', 'two.json'); two[0].dispatchEvent(new MouseEvent('click')); URL.revokeObjectURL(two[1]);
      var three = give('c', 'three.json'); document.body.appendChild(three[0]); three[0].click(); three[0].remove(); 0`);
    const [x, y] = await p.eval('(() => { var r = shown.getBoundingClientRect(); return [r.left + 5, r.top + 5]; })()');
    await p.tap(x, y);
    await p.until('(__bench.files || []).length >= 4');
    assert.deepStrictEqual((await p.eval('__bench.files')).sort(),
      [['one.json', 'a'], ['shown.txt', Buffer.from('đã lưu').toString('latin1')], ['three.json', 'c'], ['two.json', 'b']]);
  },
}, {
  name: 'any other link is the page\'s, and so is a click it handles itself',
  files: { 'index.html': page('<script>' + EXPORT + '</script>') },
  async run(p) {
    await p.eval(`var own = give('x', 'x.txt'); own[0].onclick = () => { handled = true; return false; }; own[0].click();
      var hash = document.createElement('a'); hash.href = '#there'; hash.click(); 0`);
    assert.deepStrictEqual(await p.eval('[handled, location.hash, __bench.files === undefined]'), [true, '#there', true]);
  },
}, {
  name: 'a film may take the whole screen, a game\'s page may not, as before',
  files: { 'package.json': NWJS, 'index.html': page('', '<div id="player"><video id="film"></video></div><div id="box"><canvas></canvas></div>') },
  async run(p) {
    const ask = what => p.eval(`new Promise(done => { var asked = ${what}.requestFullscreen(); asked.then(() => done(document.fullscreenElement.id),
      e => done(e.name)); })`);
    for (const what of ['document.documentElement', 'document.body', 'box', 'box.firstChild']) assert.strictEqual(await ask(what), 'TypeError', what);
    assert.strictEqual(await p.eval('document.fullscreenEnabled'), false, 'the page has a game in it');
    await p.eval('box.remove(); 0');
    assert.strictEqual(await p.eval('document.fullscreenEnabled'), true);
    await p.eval('document.addEventListener("click", () => film.requestFullscreen().catch(e => { why = e; }))'); // only by a touch
    await p.tap(100, 50);
    await p.until('document.fullscreenElement === film');
  },
}, {
  name: "RPG Maker's page exports a save too",
  files: rpg(EXPORT),
  async run(p) {
    await p.eval('give("d", "file1.rpgsave")[0].click(); 0');
    assert.deepStrictEqual(await p.until('__bench.files'), [['file1.rpgsave', 'd']]);
  },
}];
