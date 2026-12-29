/* The Chrome or Edge this computer has, hidden, driven over the DevTools pipe. Copyright (c) 2026 agvn.io - MIT License.
 * Nothing is downloaded and nothing goes out: a profile folder of its own, every host name but 127.0.0.1 unknown, no
 * updates, no sync, no port open. It runs below normal priority and is ended by its own process id; should the test be
 * killed first, the pipe breaks and the browser goes by itself. A page is shown as on a phone: 837x385 at 3x, touch,
 * Android's user agent, and the app's objects (AgvnPageKeyboard, AgvnPageFiles, AgvnSaves, AgvnMainPart, AgvnDisk, AgvnPageStore),
 * which keep what they are told in window.__bench. */
const { execFileSync, spawn } = require('child_process'), fs = require('fs'), os = require('os'), path = require('path');
const wait = ms => new Promise(done => setTimeout(done, ms));
/** {promise}, but no longer than {ms}: then the error {why}. Its clock does not keep the test running. */
const within = (promise, ms, why) => Promise.race([promise,
  new Promise((done, failed) => setTimeout(() => failed(new Error(why)), ms).unref())]);

function find() {
  const dirs = [process.env.ProgramFiles, process.env['ProgramFiles(x86)'], process.env.LOCALAPPDATA].filter(Boolean);
  return [process.env.CHROME, ...dirs.map(d => path.join(d, 'Google/Chrome/Application/chrome.exe')),
    ...dirs.map(d => path.join(d, 'Microsoft/Edge/Application/msedge.exe')), '/usr/bin/google-chrome', '/usr/bin/chromium',
    '/usr/bin/chromium-browser', '/usr/bin/microsoft-edge', '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
  ].find(f => f && fs.existsSync(f)) || null;
}

const FLAGS = ['--headless=new', '--remote-debugging-pipe', '--host-resolver-rules=MAP * ~NOTFOUND , EXCLUDE 127.0.0.1',
  '--no-first-run', '--no-default-browser-check', '--disable-background-networking', '--disable-component-update',
  '--disable-sync', '--disable-default-apps', '--disable-extensions', '--disable-domain-reliability', '--no-pings',
  '--disable-breakpad', '--disable-features=Translate,OptimizationHints,MediaRouter,DialMediaRouteProvider',
  '--mute-audio', '--autoplay-policy=no-user-gesture-required', // as AgvnHtmlActivity's WebView
  '--use-angle=swiftshader', '--enable-unsafe-swiftshader', // WebGL as ANGLE has it on Vulkan, whatever the graphics card
  '--password-store=basic', '--use-mock-keychain', '--window-size=900,500'];

const PHONE = 'Mozilla/5.0 (Linux; Android 15; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/150.0.0.0'
  + ' Mobile Safari/537.36';
const APP = `window.__bench = { fields: [], saves: {} };
window.AgvnPageKeyboard = { field: function (on) { __bench.fields.push(on); } };
window.AgvnPageFiles = { save: function (name, base64) { (__bench.files = __bench.files || []).push([name, atob(base64)]); },
  failed: function (name, why) { (__bench.files = __bench.files || []).push([name, 'failed: ' + why]); } };
window.AgvnSaves = { any: function () { return Object.keys(__bench.saves).length > 0; }, writable: function () { return true; },
  exists: function (n) { return n in __bench.saves; }, remove: function (n) { delete __bench.saves[n]; },
  read: function (n) { return n in __bench.saves ? __bench.saves[n] : null; },
  write: function (n, text) { __bench.saves[n] = String(text); return true; } };
function __disk(what, p, body) { var x = new XMLHttpRequest(); // its files are app_server.js's
  x.open('POST', '/__bench/' + what + p.split('/').map(encodeURIComponent).join('/'), false); x.send(body); return x.responseText; }
window.AgvnDisk = { state: function () { return __disk('state', '/'); }, wrote: function () { __bench.wrote = true; },
  has: function (p) { return __disk('has', p) === 'true'; }, remove: function (p) { __disk('remove', p); },
  append: function (p, text) { return __disk('append', p, text) === 'true'; },
  write: function (p, text, bytes) { return __disk(bytes ? 'bytes' : 'text', p, text) === 'true'; } };
window.AgvnMainPart = { asked: function (ch) { (__bench.part = __bench.part || []).push('asked: ' + ch); },
  failed: function (why) { (__bench.part = __bench.part || []).push('failed: ' + why); } };
window.AgvnWolfSaves = { kept: function () { return JSON.parse(localStorage.agvnWolf || '{}'); }, full: false,
  all: function () { var k = this.kept(); return JSON.stringify(Object.keys(k).map(function (p) { return { path: p, data: k[p] }; })); },
  put: function (k) { localStorage.agvnWolf = JSON.stringify(k); },
  write: function (p, data) { var k = this.kept(); if (this.full) return false; k[p] = data; this.put(k); return true; },
  remove: function (p) { var k = this.kept(); delete k[p]; this.put(k); } };
window.AgvnPageStore = { read: function (empty) { return empty ? this.file : undefined; }, taken: function () {},
  begin: function () { this.all = {}; }, put: function (k, v) { this.all[k] = v; },
  done: function () { var all = this.all; __bench.file = '{"data":{' + Object.keys(all)
    .filter(function (k) { return all[k] !== null; }).map(function (k) { return k + ':' + all[k]; }) + '}}'; } };`;

/** The browser with {profile}, a new folder for it alone. */
async function start(profile) {
  const root = process.getuid && process.getuid() === 0 ? ['--no-sandbox'] : []; // Chrome refuses to run as root otherwise
  const child = spawn(find(), [...FLAGS, ...root, '--user-data-dir=' + profile, 'about:blank'],
    { stdio: ['ignore', 'ignore', 'ignore', 'pipe', 'pipe'], windowsHide: true });
  let last = 0, text = '', ended = false;
  const waiting = new Map(), hear = new Map(); // answers by number, events by session
  const gone = new Promise(done => child.once('exit', done).once('error', done)).then(() => {
    ended = true;
    for (const w of waiting.values()) w.failed(new Error('the browser is gone, asked for ' + w.method));
  });
  child.stdio[3].on('error', () => {});
  child.stdio[4].setEncoding('utf8').on('error', () => {}).on('data', part => {
    const lines = (text + part).split('\0');
    text = lines.pop();
    for (const line of lines) {
      const m = JSON.parse(line), w = waiting.get(m.id);
      if (!w) { if (hear.has(m.sessionId)) hear.get(m.sessionId)(m.method, m.params); continue; }
      waiting.delete(m.id);
      if (m.error) w.failed(new Error(w.method + ': ' + m.error.message)); else w.done(m.result);
    }
  });
  const send = (method, params = {}, sessionId) => new Promise((done, failed) => {
    if (ended) return failed(new Error('the browser is gone, asked for ' + method));
    waiting.set(++last, { method, done, failed });
    child.stdio[3].write(JSON.stringify({ id: last, method, params, sessionId }) + '\0');
  });

  // Chrome puts its drawing process above normal and the page's at normal: each goes below again
  const LOW = os.constants.priority.PRIORITY_BELOW_NORMAL;
  const calm = () => send('SystemInfo.getProcessInfo').then(({ processInfo }) => processInfo.forEach(p => {
    try { if (os.getPriority(p.id) < LOW) os.setPriority(p.id, LOW); } catch (e) { /* gone by now */ }
  })).catch(() => {});
  await calm();
  const calming = setInterval(calm, 250);

  /** A page of its own at {url}, with storage of its own, once it has loaded; {after} is run on it each time it has. */
  async function open(url, after = '') {
    const { browserContextId } = await send('Target.createBrowserContext');
    const { targetId } = await send('Target.createTarget', { url: 'about:blank', browserContextId });
    const { sessionId } = await send('Target.attachToTarget', { targetId, flatten: true });
    const cdp = (method, params) => send(method, params, sessionId), log = [];
    const said = d => (d.exception || {}).description || d.text;
    let loads = 0, expired = null;
    const evaluate = async expression => {
      const asked = cdp('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
      const r = await within(asked, 20000, 'no answer in 20 s: ' + expression);
      if (r.exceptionDetails) throw new Error(said(r.exceptionDetails) + '\n  in ' + expression);
      return r.result.value;
    };
    hear.set(sessionId, (method, p) => {
      if (method === 'Runtime.consoleAPICalled') log.push(p.args.map(a => 'value' in a ? a.value : a.description).join(' '));
      else if (method === 'Runtime.exceptionThrown') log.push('uncaught: ' + said(p.exceptionDetails));
      else if (method === 'Log.entryAdded') log.push(p.entry.level + ': ' + p.entry.text + ' ' + (p.entry.url || ''));
      else if (method === 'Page.loadEventFired') evaluate(after).catch(() => {}).then(() => loads++);
      else if (method === 'Emulation.virtualTimeBudgetExpired') expired();
    });
    const page = {
      log, cdp, eval: evaluate, patience: 8000,
      /** Waits until {expression} is true on the page, and gives it. */
      async until(expression, ms = page.patience) {
        for (const from = Date.now(); Date.now() - from < ms; await wait(30)) {
          const got = await evaluate(expression).catch(() => null); // between two pages there is none to ask
          if (got) return got;
        }
        throw new Error('not within ' + ms + ' ms: ' + expression + '\n  console:\n    ' + log.join('\n    '));
      },
      /** A finger down at {x}, {y} and up {hold} ms later. */
      async tap(x, y, hold = 60) {
        await cdp('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x, y }] });
        await wait(hold);
        await cdp('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
      },
      /** Lets {seconds} go by on the page at once: one at a time, so that each of its timers has its turn. */
      async skip(seconds) {
        for (; seconds > 0; seconds--) {
          const over = new Promise(done => { expired = done; });
          await cdp('Emulation.setVirtualTimePolicy', { policy: 'pauseIfNetworkFetchesPending', budget: 1000 });
          await within(over, 5000, "the page's clock stands still");
        }
      },
      async close() {
        hear.delete(sessionId);
        await send('Target.disposeBrowserContext', { browserContextId });
      },
    };
    await Promise.all(['Page', 'Runtime', 'Log'].map(domain => cdp(domain + '.enable')));
    await cdp('Emulation.setDeviceMetricsOverride', { width: 837, height: 385, deviceScaleFactor: 3, mobile: true });
    await cdp('Emulation.setTouchEmulationEnabled', { enabled: true, maxTouchPoints: 5 });
    await cdp('Emulation.setUserAgentOverride', { userAgent: PHONE });
    await cdp('Page.addScriptToEvaluateOnNewDocument', { source: APP });
    await cdp('Page.navigate', { url });
    for (let i = 0; !loads; await wait(25)) if (++i > 400) throw new Error('not loaded: ' + url + '\n    ' + log.join('\n    '));
    return page;
  }

  async function close() {
    clearInterval(calming);
    send('Browser.close').catch(() => {});
    await within(gone, 5000, '').catch(() => {});
    for (let tries = 0; !ended; tries++) { // on a busy computer one is not always enough
      if (tries === 4) throw new Error('the browser does not end: process ' + child.pid);
      try {
        if (process.platform === 'win32') execFileSync('taskkill', ['/PID', String(child.pid), '/T', '/F'], { stdio: 'ignore' });
        else child.kill('SIGKILL');
      } catch (e) { /* it went by itself just now */ }
      await within(gone, 5000, '').catch(() => {});
    }
  }
  return { open, close, send, pid: child.pid };
}

module.exports = { find, start, wait };
