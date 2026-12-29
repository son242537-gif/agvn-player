/* A WOLF RPG game's requests answered as AgvnWolfGame answers them, for app_server.js; the engine is the game's own folder
 * wolf-web/. A rule changed there is changed here too. Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), path = require('path');
const JAVA = fs.readFileSync(path.join(__dirname, '../../../../app/src/main/java/com/winlator/cmod/agvn/AgvnWolfGame.java'), 'utf8');
const [, PAGE] = /PAGE = "([^"]+)"/.exec(JAVA), [, PREFIX] = /PREFIX = "([^"]+)"/.exec(JAVA);
const [, NAME, HOW] = /ISOLATED = "([^"]+)", HOW = "([^"]+)"/.exec(JAVA);

function files(root) {
  const out = [];
  (function walk(dir, before) {
    for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
      if (!before && /^(save|wolf-web)$/i.test(e.name)) continue;
      if (e.isDirectory()) walk(path.join(dir, e.name), before + e.name + '/');
      else if (!/\.(exe|dll)$|^agvn-|^\./i.test(e.name)) out.push({ path: before + e.name, sizeBytes: fs.statSync(path.join(dir, e.name)).size });
    }
  })(root, '');
  return JSON.stringify(out);
}

function answer(root, p, app) {
  const as = (status, type, body, charset) => ({ status, type, body, charset, headers: { [NAME]: HOW } });
  if (p === '/' + PAGE) return as(200, 'text/html', app.page(), 'UTF-8');
  if (p === PREFIX + 'files.json') return as(200, 'application/json', Buffer.from(files(root)), 'UTF-8');
  if (p.startsWith(PREFIX + 'engine/')) {
    const file = app.walk(root, 'wolf-web/' + decodeURIComponent(p.slice((PREFIX + 'engine/').length)));
    return file ? as(200, app.mimeType(file), fs.readFileSync(file)) : as(403, 'text/plain', '');
  }
  if (p === PREFIX + 'soundfont.sf2') return as(200, 'application/octet-stream', 'the font of the app');
  if (!p.startsWith(PREFIX + 'read/')) return null;
  const [, offset, length, name] = /^(\d+)\/(\d+)\/(.*)$/s.exec(p.slice((PREFIX + 'read/').length));
  const file = app.walk(root, decodeURIComponent(name)), part = file && fs.readFileSync(file).subarray(+offset, +offset + +length);
  return part && part.length === +length ? as(200, 'application/octet-stream', part) : as(404, 'text/plain', '');
}
module.exports = { PAGE, answer };
