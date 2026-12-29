/* The known faults of "Chạy nhẹ" run again in a real browser: sample games of a few lines (browser/*_cases.js), answered
 * as the app answers them (browser/app_server.js), in the hidden Chrome or Edge this computer has (browser/chrome.js).
 * Copyright (c) 2026 agvn.io - MIT License. A case that names the script which cures its fault is run without it too, and
 * has to fail then: one that passes either way checks nothing.
 * Run: node tools/agvn/tests/html_browser.js [part of a case's name]     (some 20 s; everything it writes is in build/) */
const fs = require('fs'), path = require('path');
const app = require('./browser/app_server.js'), chrome = require('./browser/chrome.js');
const HERE = path.join(__dirname, 'browser'), BUILD = path.join(__dirname, '..', '..', '..', 'build');

/** Runs {c} as the game in {root}; null when it went well, else the error. */
async function run(browser, c, root, options) {
  const server = await app.start(path.join(root, options.folder || ''), options);
  let page = null;
  try {
    page = await browser.open(server.url, app.onLoaded());
    if (options.without) page.patience = 1200; // it is to fail
    await c.run(page, server);
    return null;
  } catch (e) {
    return e;
  } finally {
    if (page) await page.close();
    await server.close();
  }
}

async function main() {
  if (!chrome.find()) return console.log('SKIPPED: no Chrome or Edge on this computer (CHROME=<its program> names one)');
  const cases = fs.readdirSync(HERE).filter(f => f.endsWith('_cases.js')).flatMap(f => require(path.join(HERE, f)))
    .filter(c => c.name.includes(process.argv[2] || ''));
  fs.mkdirSync(BUILD, { recursive: true });
  const dir = fs.mkdtempSync(path.join(BUILD, 'agvn-browser-')), browser = await chrome.start(path.join(dir, 'profile'));
  try {
    for (const [i, c] of cases.entries()) {
      const root = path.join(dir, 'game' + i), from = Date.now();
      for (const [name, data] of Object.entries(c.files)) {
        fs.mkdirSync(path.dirname(path.join(root, name)), { recursive: true });
        fs.writeFileSync(path.join(root, name), data);
      }
      let wrong = await run(browser, c, root, { ...c.options });
      if (!wrong && c.without && !await run(browser, c, root, { ...c.options, without: [c.without] })) wrong = new Error('passes without ' + c.without + ' too');
      console.log((wrong ? 'FAILED ' : 'ok ') + c.name + ' (' + (Date.now() - from) + ' ms)' + (wrong ? '\n' + wrong.stack : ''));
      if (wrong) process.exitCode = 1;
    }
  } finally {
    await browser.close();
    fs.rmSync(dir, { recursive: true, force: true, maxRetries: 10, retryDelay: 200 });
  }
}
main().catch(e => { console.error(e); process.exit(1); });
