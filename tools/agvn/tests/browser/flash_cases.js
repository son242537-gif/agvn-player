/* A Flash game on the app's page for it (flash.html), with a stand-in for Ruffle that does what Ruffle 0.8.0 does of all
 * that the page leans on (web/packages/core and web/src/lib.rs of its repository, read 29/12/2026): it draws in a shadow
 * root, reads its own files from publicPath and the movie by its address, hears keys on the window but only with the
 * focus, and keeps saves in localStorage. Copyright (c) 2026 agvn.io - MIT License. What a case is: page_cases.js. */
const assert = require('assert');

const RUFFLE = `window.RufflePlayer.newest = () => ({ createPlayer() {
  const e = document.createElement('ruffle-player'), config = window.RufflePlayer.config;
  const box = e.attachShadow({ mode: 'open', delegatesFocus: true }).appendChild(document.createElement('div'));
  box.appendChild(document.createElement('canvas'));
  let focus = false;
  window.heard = [];
  e.ruffle = () => ({ async load(options) {
    box.tabIndex = -1;
    e.addEventListener('focusin', () => { focus = true; });
    e.addEventListener('focusout', () => { focus = false; });
    window.addEventListener('keydown', k => { if (focus) heard.push(k.code); });
    window.core = (await WebAssembly.compileStreaming(fetch(config.publicPath + 'core.wasm'))) instanceof WebAssembly.Module;
    const movie = await fetch(options.url);
    if (!movie.ok) throw new Error('no movie');
    window.bytes = (await movie.arrayBuffer()).byteLength;
    window.beside = await (await fetch(new URL('data/level 1.txt', options.base))).text();
    window.save = localStorage.getItem('host/game/slot');
    e.dispatchEvent(new CustomEvent('loadeddata'));
  } });
  return e;
} });`;
const FILES = { 'Trò chơi 1.swf': 'FWS12345', 'data/level 1.txt': 'level', 'ruffle/ruffle.js': RUFFLE,
  'ruffle/core.wasm': Buffer.from('0061736d01000000', 'hex') };

module.exports = [{
  name: 'a Flash game starts, reads its files, hears the keys and keeps its saves', without: 'html-store.js', files: FILES,
  async run(p, server) {
    await p.until('window.__agvnPlayer.shown && document.activeElement.localName === "ruffle-player"');
    assert.deepStrictEqual(await p.eval('[core, bytes, beside, save]'), [true, 8, 'level', null]);
    const key = `document.activeElement.dispatchEvent(new KeyboardEvent('keydown', { code: 'Space', bubbles: true })); heard`;
    assert.deepStrictEqual(await p.eval(key), ['Space']);
    assert.deepStrictEqual(await p.eval('document.activeElement.shadowRoot.activeElement.blur(); ' + key), ['Space', 'Space'], 'the focus was lost');
    const size = 'var r = document.querySelector("ruffle-player").getBoundingClientRect(); [r.width === innerWidth, r.height === innerHeight]';
    assert.deepStrictEqual(await p.eval(size), [true, true]);
    await p.eval('localStorage.setItem("host/game/slot", "saved"); 0');
    await p.until('(__bench.file || "").includes("saved")');
  },
}, {
  name: 'a Flash game without its movie says so', files: { 'a.swf': 'FWS12345', 'ruffle/ruffle.js': RUFFLE.replace('options.url)', '"/none.swf")'),
    'ruffle/core.wasm': FILES['ruffle/core.wasm'] },
  async run(p) {
    await p.until('window.__agvnPlayer.shown');
    assert(p.log.some(l => l.includes('Flash: no movie')), p.log.join('\n'));
  },
}];
