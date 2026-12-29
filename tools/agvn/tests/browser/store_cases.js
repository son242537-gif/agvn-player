/* The saves of a page game when the browser's storage is cleared, as "Xoá dữ liệu" of the app clears it: a real storage,
 * and the file the app keeps of it (html-store.js, AgvnHtmlStore) as window.AgvnPageStore of chrome.js has it. Copyright
 * (c) 2026 agvn.io - MIT License. What a case is: page_cases.js. */
const assert = require('assert');
const { NWJS, page } = require('./samples.js');

/** Once {saved} is in the file: the storage is cleared, and the game started again with that file. */
async function cleared(p, server, saved) {
  await p.until('(__bench.file || "").includes(' + JSON.stringify(saved) + ')');
  const file = await p.eval('__bench.file');
  await p.cdp('Storage.clearDataForOrigin', { origin: new URL(server.url).origin, storageTypes: 'local_storage' });
  await p.until('localStorage.length === 0');
  await p.cdp('Page.addScriptToEvaluateOnNewDocument', { source: 'AgvnPageStore.file = ' + JSON.stringify(file) + ';' });
  await p.cdp('Page.navigate', { url: server.url + '?again' });
  await p.until('location.search && document.readyState === "complete"');
}

module.exports = [{
  name: 'a Tyrano game has its saves back before its first script', without: 'html-store.js',
  files: { 'tyrano/tyrano.js': 'var slot = localStorage.getItem("vn_tyrano_data"), config = localStorage.config;',
    'index.html': page('<script src="tyrano/tyrano.js"></script>') },
  async run(p, server) {
    assert.deepStrictEqual(await p.eval('[slot, typeof config, typeof require]'), [null, 'undefined', 'undefined']);
    // a packed save, half letters in it; a setting written as a property; one that is deleted again
    await p.eval('packed = Array.from({ length: 300 }, (x, i) => String.fromCharCode(0xd700 + 7 * i)).join("");'
      + 'localStorage.setItem("vn_tyrano_data", packed); localStorage.config = "loud"; localStorage.gone = "x"; delete localStorage.gone; 0');
    await cleared(p, server, 'loud');
    assert.deepStrictEqual(await p.eval('[slot === Array.from({ length: 300 }, (x, i) => String.fromCharCode(0xd700 + 7 * i)).join(""),'
      + ' config, localStorage.length]'), [true, 'loud', 2]);
  },
}, {
  name: "what an NW.js game wrote with fs is in the file of its page's saves", without: 'html-store.js',
  files: { 'package.json': NWJS, 'index.html': page('') },
  async run(p, server) {
    await p.eval('require("fs").writeFileSync("save.dat", "lưu"); 0');
    await cleared(p, server, 'lưu');
    assert.strictEqual(await p.eval('require("fs").readFileSync("save.dat", "utf8")'), 'lưu');
  },
}];
