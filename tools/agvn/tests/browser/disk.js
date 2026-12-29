/* AgvnHtmlDisk's rules, for app_server.js: the files a page writes, in agvn-files/ of the game. Copyright (c) 2026
 * agvn.io - MIT License. {on}: with AgvnHtmlChoices.FILES turned on. */
const fs = require('fs'), path = require('path');

module.exports = (root, { on = false } = {}) => {
  const dir = path.join(root, 'agvn-files'), parts = p => p.split('/').filter(s => s && s !== '.');
  const at = p => parts(p).reduce((d, n) => path.join(d, d && fs.existsSync(d) && fs.statSync(d).isDirectory()
    && fs.readdirSync(d).find(x => x.toLowerCase() === n.toLowerCase()) || n), dir);
  const isFile = p => fs.existsSync(at(p)) && fs.statSync(at(p)).isFile(), used = () => fs.existsSync(dir);
  const write = (p, bytes) => { fs.mkdirSync(path.dirname(at(p)), { recursive: true }); fs.writeFileSync(at(p), bytes); return true; };
  return {
    /** What window.AgvnDisk is asked: "/__bench/text/save/a.json" with the text. */
    asked(op, p, body) {
      if (op === 'state') return on ? 'on' : used() ? 'used' : '';
      if (op === 'has') return isFile(p);
      if (op === 'remove') return isFile(p) && !fs.rmSync(at(p));
      if (op === 'append') return isFile(p) && !fs.appendFileSync(at(p), body);
      return write(p, op === 'bytes' ? Buffer.from(body.toString(), 'base64') : body);
    },
    /** The answer for {p}, or null: the game's. {info}: "stat" or "list", with the game's answer in {game}. */
    answer(p, info, game) {
      if (!used()) return null;
      const f = at(p), s = fs.existsSync(f) && fs.statSync(f);
      if (!info) return s && s.isFile() ? fs.readFileSync(f) : null;
      if (!s || !s.isFile() && info === 'stat' && game) return null;
      if (info === 'stat') return JSON.stringify({ dir: !s.isFile(), size: s.isFile() ? s.size : 0, mtime: Math.floor(s.mtimeMs) });
      const all = game ? JSON.parse(game) : [], here = s.isFile() ? [] : fs.readdirSync(f, { withFileTypes: true });
      return JSON.stringify(all.concat(here.filter(e => !all.some(a => a.name.toLowerCase() === e.name.toLowerCase()))
        .map(e => ({ name: e.name, dir: e.isDirectory() }))));
    },
  };
};
