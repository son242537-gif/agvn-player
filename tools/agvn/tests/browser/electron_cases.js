/* An Electron game that keeps its saves in its main script and hands them to the page in its preload script, which run in
 * the page (html-electron-main.js). Copyright (c) 2026 agvn.io - MIT License. Cases as in page_cases.js; the main script
 * is in the ways games write it. */
const assert = require('assert');
const { page } = require('./samples.js');

const PRELOAD = `const { contextBridge, ipcRenderer } = require('electron');
contextBridge.exposeInMainWorld('api', { save: (slot, data) => ipcRenderer.invoke('save-game', slot, data),
  load: slot => ipcRenderer.invoke('load-game', slot), info: () => ipcRenderer.sendSync('info'), log: t => ipcRenderer.send('log', t),
  onTold: f => ipcRenderer.on('told', (event, what) => f(what)), missing: () => ipcRenderer.invoke('never') });`;
const STORE = `const fs = require('fs'), path = require('path');
module.exports = dir => ({ file: slot => path.join(dir, 'saves', slot + '.json'),
  write(slot, data) { fs.mkdirSync(path.join(dir, 'saves'), { recursive: true }); fs.writeFileSync(this.file(slot), JSON.stringify(data)); },
  read(slot) { return fs.existsSync(this.file(slot)) ? JSON.parse(fs.readFileSync(this.file(slot), 'utf8')) : null; } });`;
const MAIN = `const { app, BrowserWindow, ipcMain, Menu, Tray, session, globalShortcut } = require('electron');
const path = require('node:path'), fs = require('fs'), store = require('./lib/store')(app.getPath('userData'));
let win, logged = 0;
async function createWindow() {
  Menu.setApplicationMenu(Menu.buildFromTemplate([{ label: 'x' }]));
  const tray = new Tray(path.join(process.resourcesPath, 'icon.png')); tray.setToolTip('x');
  session.defaultSession.webRequest.onHeadersReceived((d, done) => done({}));
  win = new BrowserWindow({ width: 1280, height: 720, webPreferences: { preload: path.join(__dirname, 'preload.js') } });
  win.once('ready-to-show', () => { win.show(); win.webContents.send('told', 'shown'); });
  win.on('closed', () => { win = null; });
  await win.loadFile(path.join(__dirname, '..', 'dist', 'index.html'));
}
if (!app.requestSingleInstanceLock()) app.quit();
app.whenReady().then(async () => {
  await fs.promises.readFile(path.join(__dirname, 'lib', 'store.js'));
  ipcMain.handle('save-game', async (event, slot, data) => { store.write(slot, data); return true; });
  ipcMain.handle('load-game', (event, slot) => store.read(slot));
  ipcMain.on('info', event => { event.returnValue = { name: app.getName(), version: app.getVersion(), packaged: app.isPackaged,
    res: fs.readFileSync(path.join(process.resourcesPath, 'data.txt'), 'utf8'), platform: process.platform, logged }; });
  ipcMain.on('log', () => { logged++; });
  createWindow();
  globalShortcut.register('F11', () => {});
});`;
const ESM = `import { app, BrowserWindow, ipcMain as ipc } from "electron";import path, { join } from "path";
import { fileURLToPath } from 'node:url';
import makeStore from '../electron/lib/store.js';
const __dirname = path.dirname(fileURLToPath(import.meta.url));
export const store = makeStore(app.getPath("userData"));
await app.whenReady();
ipc.handle("save-game", (e, slot, data) => (store.write(slot, data), true));
ipc.handle("load-game", (e, slot) => store.read(slot));
ipc.on("info", e => { e.returnValue = { name: app.getName() }; });
new BrowserWindow({ webPreferences: { preload: join(__dirname, '../electron/preload.js') } }).loadURL('app://game/index.html');`;

const game = (main, body) => ({
  'resources/app/package.json': JSON.stringify({ name: 'sample', productName: 'Sample Game', version: '1.2.3', main }),
  'resources/data.txt': 'data', 'resources/app/electron/main.js': MAIN, 'resources/app/electron/preload.js': PRELOAD,
  'resources/app/electron/lib/store.js': STORE, 'resources/app/out/main.mjs': ESM,
  'resources/app/dist/index.html': page('', '<script>' + body + '</script>'),
});
// the page asks for its save in its first lines, as such games do
const PLAY = `var told = [], before = null, error = '';
  api.onTold(w => told.push(w));
  api.load('one').then(s => { before = s; return api.save('one', { day: (s ? s.day : 0) + 1 }); }).then(() => { saved = true; });`;

module.exports = [{
  name: 'an Electron game whose main script keeps its saves starts, saves, and finds the save again', without: 'html-electron-main.js',
  options: { folder: 'resources/app/dist', main: 'electron/main.js' }, files: game('electron/main.js', PLAY),
  async run(p) {
    await p.until('window.saved');
    assert.strictEqual(await p.eval('before'), null);
    await p.until('told.length');
    assert.deepStrictEqual(await p.eval('told'), ['shown'], 'webContents.send reaches the preload');
    await p.eval('api.log("a"); 0');
    assert.deepStrictEqual(await p.eval('api.info()'), { name: 'Sample Game', version: '1.2.3', packaged: true, res: 'data', platform: 'win32', logged: 1 });
    assert.strictEqual(await p.eval('require("fs").readFileSync("/AppData/Roaming/Sample Game/saves/one.json", "utf8")'), '{"day":1}');
    await p.eval('saved = false; location.reload(); 0');
    await p.until('window.saved');
    assert.deepStrictEqual(await p.eval('before'), { day: 1 }, 'the save of the last start');
  },
}, {
  name: 'the same game with its main script written as a module',
  options: { folder: 'resources/app/dist', main: 'out/main.mjs' }, files: game('out/main.mjs', PLAY),
  async run(p) {
    await p.until('window.saved');
    assert.deepStrictEqual(await p.eval('api.info()'), { name: 'Sample Game' });
    assert.match(await p.eval('api.missing().catch(e => e.message)'), /No handler registered for 'never'/);
  },
}, {
  name: 'a main script that fails leaves the page as it was without it, and the app hears why',
  options: { folder: 'resources/app/dist', main: 'electron/main.js' },
  files: { ...game('electron/main.js', 'window.ran = typeof api; api.load("one").then(v => { got = String(v); });'),
    'resources/app/electron/main.js': 'const { BrowserWindow } = require("electron");\n// preload: path.join(__dirname, "preload.js")\nrequire("better-sqlite3")("a.db").prepare("x").run();' },
  async run(p) {
    await p.until('window.got');
    assert.deepStrictEqual(await p.eval('[ran, got]'), ['object', 'undefined']);
    assert.match((await p.eval('__bench.part')).join(), /^failed: /);
  },
}, {
  name: 'a page finds its own files by __dirname, as with Node on a PC', without: 'html-electron.js',
  options: { folder: 'resources/app/dist' },
  files: { ...game('electron/main.js', `const fs = require('fs'), path = require('path');
    var read = fs.readFileSync(path.join(__dirname, 'data', 'a.txt'), 'utf8');`), 'resources/app/dist/data/a.txt': 'words' },
  async run(p) {
    assert.deepStrictEqual(await p.eval('[window.read, __filename]'), ['words', '/index.html']);
  },
}, {
  name: 'without its main script the app hears that a game asks it for a save, and of nothing else',
  options: { folder: 'resources/app/dist' },
  files: game('electron/main.js', `const { ipcRenderer } = require('electron'); ipcRenderer.send('set-title', 'x');
    ipcRenderer.invoke('save-game', 1).then(v => { got = String(v); });`),
  async run(p) {
    await p.until('window.got');
    assert.deepStrictEqual(await p.eval('[got, __bench.part]'), ['undefined', ['asked: save-game']]);
  },
}];
