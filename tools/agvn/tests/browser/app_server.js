/* A page game answered as "Chạy nhẹ" answers its WebView, over http on this computer. Copyright (c) 2026 agvn.io -
 * MIT License. The rules of AgvnHtmlActivity.intercept, AgvnHtmlFiles, AgvnHtmlStandIn, AgvnHtmlWrongKey, AgvnHtmlPages
 * AgvnHtmlFs and AgvnFlashGame (its Ruffle is the game's own folder ruffle/) for a game in a folder, written again here, in
 * page_text.js what the app does to a page's text, in wolf_server.js AgvnWolfGame, in file_list.js AgvnHtmlStamp, in
 * true_head.js AgvnHtmlTrueHead, in disk.js AgvnHtmlDisk, here too AgvnHtmlGzip, AgvnHtmlThreads and AgvnElectronFiles: a
 * rule changed there is changed here too. Types, pairs of formats, headers and the list of scripts are read from the Java,
 * so they cannot differ. Not here: a game packed in app.asar, and requests to other hosts (AgvnHtmlOutside).
 * A game by hand, in any browser: node tools/agvn/tests/browser/app_server.js <folder of its page> [port] */
const fs = require('fs'), http = require('http'), path = require('path'), zlib = require('zlib');
const { charsetOf, screenWide, withCompat } = require('./page_text.js'), wolf = require('./wolf_server.js');
const diskOf = require('./disk.js'), { listFor } = require('./file_list.js'), { known, trueHead } = require('./true_head.js');
const MAIN = path.join(__dirname, '..', '..', '..', '..', 'app', 'src', 'main');
const asset = name => fs.readFileSync(path.join(MAIN, 'assets', name), 'utf8');

/** The texts in constant {name} of the app's class {file}. */
function constant(file, name) {
  const java = fs.readFileSync(path.join(MAIN, 'java/com/winlator/cmod/agvn', file + '.java'), 'utf8');
  const found = new RegExp('\\b' + name + '\\s*=\\s*((?:"(?:[^"\\\\]|\\\\.)*"|[^";])*);').exec(java);
  if (!found) throw new Error(file + '.' + name + ' is gone: app_server.js has to follow the app');
  return [...found[1].matchAll(/"((?:[^"\\]|\\.)*)"/g)].map(m => JSON.parse('"' + m[1].replace(/\\'/g, "'") + '"'));
}
const pairs = list => list.filter((x, i) => i % 2 === 0).map((x, i) => [x, list[2 * i + 1]]);
const MIME = Object.fromEntries(pairs(constant('AgvnHtmlFiles', 'types')));
const SIBLINGS = pairs(constant('AgvnHtmlFiles', 'SIBLINGS')), PLAIN = pairs(constant('AgvnHtmlStandIn', 'PLAIN'));
const EMPTY = Buffer.from(constant('AgvnHtmlFiles', 'TRANSPARENT_PNG')[0], 'base64');
const PC = constant('AgvnElectronFiles', 'PREFIX')[0], COMPAT = constant('AgvnHtmlFiles', 'COMPAT_PATH')[0], FS = constant('AgvnHtmlFs', 'PREFIX')[0];
const TRIED = constant('AgvnHtmlStandIn', 'TRIED')[0].toLowerCase();
const HEADERS = { 'Access-Control-Allow-Origin': '*', 'Content-Security-Policy': constant('AgvnHtmlResponse', 'CSP')[0] };
const FLASH = constant('AgvnFlashGame', 'PAGE')[0], RUFFLE = constant('AgvnFlashGame', 'RUFFLE')[0];
const TO_FOLDER = constant('AgvnHtmlPages', 'TO_FOLDER').join('');
const HEADER = Buffer.from('5250474d560000000003010000000000', 'hex'), SHORTEST = 32, MAX_CHECKED = 4 << 20;

const mimeType = name => MIME[(/\.([^.]*)$/.exec(name) || ['', ''])[1].toLowerCase()] || 'application/octet-stream';
const ends = (p, ...list) => list.some(e => p.toLowerCase().endsWith(e));

/** AgvnHtmlFiles.decode: a "%" that is no escape stays one. */
const decode = p => Buffer.from(Buffer.from(p).toString('latin1')
  .replace(/%([0-9a-f]{2})/gi, (all, hex) => String.fromCharCode(parseInt(hex, 16))), 'latin1').toString();

/** The file (with {folders} also a folder) of game path {p} under {root}, never above it, letter case ignored; or null. */
function walk(root, p, folders) {
  let at = root;
  for (const part of p.split('/').filter(s => s && s !== '.')) {
    const names = part !== '..' && fs.statSync(at).isDirectory() ? fs.readdirSync(at) : [];
    const name = names.includes(part) ? part : names.find(n => n.toLowerCase() === part.toLowerCase());
    if (name === undefined) return null;
    at = path.join(at, name);
  }
  return folders || fs.statSync(at).isFile() ? at : null;
}

const frame = () => 'window.__agvnMaxFps = 60;\n' + asset('agvn/html-frame.js');
/** What the app runs on each page once it has loaded (AgvnHtmlActivity.onPageFinished). */
const onLoaded = () => [asset('agvn/html-keyboard.js'), frame(), constant('AgvnHtmlKeys', 'TRACK').join('')].join('\n;');

/**
 * The game whose first page is {entry} in {root}; {without}: scripts of the app left out, to see the fault they cure;
 * {pcWindow}: the size of the window of a PC the page is laid out in, with AgvnHtmlChoices.WINDOW turned on; {main}: the
 * main script of an Electron game ("main.js" in resources/app), with AgvnHtmlChoices.MAIN turned on; {disk}: with
 * AgvnHtmlChoices.FILES turned on; {off}: the plugins turned off (AgvnHtmlPlugins); {writing}: what of AgvnHtmlWriting is on;
 * {music}: with AgvnHtmlMusic turned on.
 */
function game(root, { entry = 'index.html', without = [], pcWindow = null, main = null, disk = false, off = [], writing = null, music = false } = {}) {
  const [, pc] = /^(.*)[\\/]resources[\\/]app(?:[\\/]|$)/.exec(root) || [], electron = !!pc;
  const movie = walk(root, entry) ? null : fs.readdirSync(root).find(n => ends(n, '.swf'));
  if (movie) entry = FLASH;
  const wolfGame = !movie && !walk(root, entry) && walk(root, 'Game.exe');
  if (wolfGame) entry = wolf.PAGE;
  const resolve = p => (p = decode(p), (!p || p.endsWith('/')) && walk(root, p + '/index.html') || walk(root, p));
  const text = p => resolve(p) ? fs.readFileSync(resolve(p), 'utf8') : '';
  const rpg = !!(resolve('/js/rpg_core.js') || resolve('/js/rmmz_core.js'));
  const every = !rpg && !walk(root, 'tyrano', true); // AgvnHtmlPages: each of its pages gets the app's scripts
  const node = every && !electron && /"main"\s*:\s*"[^"/]+\.html?"/.test(text('/package.json'));
  const compat = rpg || node || electron; // a plain web page gets html-store.js, html-offline.js and html-lines.js alone
  const story = !rpg && !!walk(root, 'tyrano', true); // a Tyrano game two more, with AgvnHtmlChoices.LAYER on
  const app = !fs.existsSync(path.join(root, 'package.json')) && fs.existsSync(path.join(root, '../package.json'));
  const told = { standIns: [], missing: [] }; // what "Gửi nhật ký" would have
  const inRoot = p => { // AgvnHtmlFiles.withoutRootName
    const [, first, rest] = /^\/?([^/]*)(.*)$/s.exec(p);
    const own = decode(first).toLowerCase() === path.basename(root).toLowerCase() && !walk(root, decode(first), true);
    return own ? rest || '/' : null;
  };
  const swap = (p, list) => { // {p} with the second ending of its pair for the first
    const pair = list.find(x => ends(p, x[0]));
    return pair ? p.slice(0, -pair[0].length) + pair[1] : null;
  };
  const fileFor = p => {
    const inner = inRoot(p), other = swap(p, SIBLINGS.concat(SIBLINGS.map(x => [x[1], x[0]])));
    return resolve(p) || inner && resolve(inner) || other && resolve(other) || app && walk(path.dirname(root), decode(p)) || null;
  };

  // AgvnHtmlStandIn
  const digits = /"encryptionKey"\s*:\s*"([0-9a-fA-F]{32})"/.exec(text('/data/System.json'));
  const key = digits && Buffer.from(digits[1], 'hex');
  const xor = bytes => Buffer.from(bytes).map((b, i) => i < key.length ? b ^ key[i] : b);
  const whole = file => !!file && fs.statSync(file).size >= SHORTEST;
  const shortSound = (p, file) => file && !whole(file) && isSound(p);
  const plainFor = (p, file) => { // the plain file of an encrypted name, encrypted
    const name = !key || whole(file) ? null : swap(p, PLAIN), plain = name && fileFor(name);
    return plain && fs.statSync(plain).size ? Buffer.concat([HEADER, xor(fs.readFileSync(plain))]) : null;
  };
  const decryptedFor = p => { // the encrypted file of a plain name, decrypted
    const packed = !key ? [] : PLAIN.filter(x => ends(p, x[1])).map(x => fileFor(p.slice(0, -x[1].length) + x[0]));
    if (!packed.some(whole)) return null;
    const plain = xor(fs.readFileSync(packed.find(whole)).subarray(HEADER.length));
    const head = known(plain) ? null : trueHead(plain);
    return head ? Buffer.concat([head, plain.subarray(16)]) : plain;
  };

  // AgvnHtmlWrongKey: a file the key opens, and whether it opens any of the game's pictures, or of its sounds
  const opened = file => known(xor(file.subarray(16, 32)));
  const isPicture = p => ends(p, '.rpgmvp', '.png_'), isSound = p => ends(p, '.rpgmvo', '.rpgmvm', '.ogg_', '.m4a_');
  const files = dir => fs.readdirSync(dir).filter(n => isPicture(n) || isSound(n)).slice(0, 20).map(n => fs.readFileSync(path.join(dir, n)));
  const opensAny = kind => fs.readdirSync(path.join(root, kind), { withFileTypes: true }).filter(e => e.isDirectory())
    .some(e => files(path.join(root, kind, e.name)).some(opened));
  const repaired = (p, bytes) => {
    if (!key || !isPicture(p) && !isSound(p) || !bytes.subarray(0, 16).equals(HEADER) || opened(bytes)) return bytes;
    const head = trueHead(bytes.subarray(16));
    if (!head || !opensAny(isSound(p) ? 'audio' : 'img')) return bytes;
    told.standIns.push(decode(p).replace(/\/[^/]*$/, ' (wrong key, repaired)'));
    return Buffer.concat([HEADER, xor(head), bytes.subarray(32)]);
  };

  const answer = (status, type, body, charset) => ({ status, type, body, charset });
  const none = () => answer(404, 'text/plain', '', 'UTF-8');
  const shownEmpty = (type, png, p, tried) => {
    if (!tried || /^\/img\/system\//i.test(decode(p))) told.standIns.push(decode(p));
    return answer(tried ? 404 : 200, type, png);
  };

  function unpacked(p, file) { // AgvnHtmlGzip
    const packed = !file ? resolve(p + '.gz')
      : ends(file, '.gz') && fs.readdirSync(path.dirname(file)).some(n => ends(n, '.loader.js')) ? file : null;
    const bytes = packed && fs.readFileSync(packed), gzip = bytes && bytes[0] === 0x1f && bytes[1] === 0x8b;
    if (!packed || !gzip && !file) return null;
    const type = mimeType(packed.slice(0, -3));
    return answer(200, type, gzip ? zlib.gunzipSync(bytes) : bytes, /^text\/|\/(javascript|json|svg\+xml)$/.test(type) ? 'UTF-8' : null);
  }

  function serve(p, page, tried) { // AgvnHtmlFiles.serve
    if (p === COMPAT) return answer(200, 'application/javascript', Buffer.from(script()), 'UTF-8');
    const file = fileFor(p), plain = plainFor(p, file);
    if (plain) return answer(200, 'application/octet-stream', plain);
    if (isPicture(p) && !whole(file) && key)
      return shownEmpty('application/octet-stream', Buffer.concat([HEADER, xor(EMPTY)]), p, tried);
    const clear = file ? null : decryptedFor(p) || listFor(root, p, resolve);
    if (clear) return answer(200, mimeType(p), clear);
    const open = unpacked(p, file);
    if (open) return open;
    if (!file && ends(p, '.png')) return shownEmpty('image/png', EMPTY, p, tried);
    if (!file || shortSound(p, file)) { told.missing.push(decode(p)); return none(); }
    const type = mimeType(file), name = path.basename(file).toLowerCase(), bytes = fs.readFileSync(file);
    const first = name === 'index.html' || name === page.toLowerCase();
    if (first || bytes.length <= MAX_CHECKED && /^text\/(html|css)$|\/javascript$/.test(type)) {
      const charset = charsetOf(type, bytes);
      return answer(200, type, first ? withCompat(rpg ? screenWide(bytes) : bytes, charset, COMPAT) : bytes, charset);
    }
    return answer(200, type, repaired(p, bytes), /^text\/|\/(javascript|json|svg\+xml)$/.test(type) ? 'UTF-8' : null);
  }

  function fsAnswer(p) { // AgvnHtmlFs
    const [, op, rest] = /^([^/]*)(.*)$/s.exec(p.slice(FS.length)), at = decode(rest || '/').replace(/\\/g, '/');
    const found = electron && (at + '/').startsWith(PC + '/') ? walk(pc, at.slice(PC.length), true) : walk(root, at, true) || inRoot(at) && walk(root, inRoot(at), true) || app && walk(path.dirname(root), at, true);
    const s = found && fs.statSync(found);
    if (!s || op !== 'stat' && (op !== 'list' || !s.isDirectory())) return none();
    const json = op === 'stat' ? { dir: s.isDirectory(), size: s.isDirectory() ? 0 : s.size, mtime: Math.floor(s.mtimeMs) }
      : fs.readdirSync(found, { withFileTypes: true }).map(e => ({ name: e.name, dir: e.isDirectory() }));
    return answer(200, 'application/json', Buffer.from(JSON.stringify(json)), 'UTF-8');
  }

  const written = diskOf(root, { on: disk });

  function intercept(method, p, headers) { // AgvnHtmlActivity.intercept
    const opened = /application\/xhtml\+xml/.test(headers.accept || ''); // not the page itself
    const info = p.startsWith(FS) && (/^(stat|list)(?=\/)/.exec(p.slice(FS.length)) || [''])[0];
    const game = info && fsAnswer(p), mine = !opened && written.answer(decode(info ? p.slice(FS.length + 4) : p), info, game && game.status === 200 && String(game.body));
    if (mine) return answer(200, info ? 'application/json' : mimeType(p), mine, info ? 'UTF-8' : null);
    if (movie && p === '/' + FLASH) return answer(200, 'text/html', withCompat(
      Buffer.from(asset('agvn/flash.html').replace('AGVN_MOVIE', JSON.stringify(movie))), 'UTF-8', COMPAT), 'UTF-8');
    if (movie && p.startsWith(RUFFLE)) {
      const part = walk(root, 'ruffle/' + decode(p.slice(RUFFLE.length)));
      return part ? answer(200, mimeType(part), fs.readFileSync(part)) : answer(403, 'text/plain', '');
    }
    const own = wolfGame && wolf.answer(root, p, { walk, mimeType,
      page: () => withCompat(Buffer.from(asset('agvn/wolf.html')), 'UTF-8', COMPAT) });
    if (own) return own;
    if (p.startsWith(FS)) return fsAnswer(p);
    if (electron && p.startsWith(PC + '/')) { // AgvnElectronFiles
      const f = walk(pc, decode(p).slice(PC.length));
      return f ? answer(200, mimeType(f), fs.readFileSync(f)) : none();
    }
    const file = fileFor(p), name = decode(p).split('/').pop();
    if (method === 'HEAD') return file && !shortSound(p, file) || plainFor(p, file) ? answer(200, mimeType(p)) : answer(404, 'text/plain');
    const opens = /application\/xhtml\+xml/.test(headers.accept || ''); // a page being opened, not a script's request
    if (opens && !p.endsWith('/') && !file && fileFor(p + '/')) return answer(200, 'text/html', Buffer.from(TO_FOLDER), 'UTF-8');
    return serve(p, opens && every && mimeType(name) === 'text/html' ? name : entry, TRIED in headers);
  }

  /** /__agvn/compat.js, as AgvnHtmlActivity.onCreate and AgvnHtmlNode put it together. */
  const scripts = names => names.filter(f => !without.includes(path.basename(f))).map(asset);
  const script = () => [rpg ? '' : 'window.__agvnFilms = true;', ...scripts(['agvn/html-files.js']), ...(!pcWindow ? [] : ['window.__agvnPcWindow = ' + JSON.stringify(pcWindow) + ';', ...scripts(['agvn/html-window.js'])]),
    ...scripts((rpg ? [] : ['agvn/html-store.js']).concat('agvn/html-offline.js', 'agvn/html-lines.js')),
    ...(!story ? [] : [frame(), 'window.__agvnStory = true;', ...scripts(['agvn/html-recover.js', 'agvn/html-stop.js'])]), ...(!compat ? [] : [frame(),
    ...(off.length ? ['window.__agvnPluginsOff = ' + JSON.stringify(off) + ';', ...scripts(['agvn/html-plugins.js'])] : []),
    ...(writing ? ['window.__agvnWriting = ' + JSON.stringify(writing) + ';', ...scripts(['agvn/html-writing.js'])] : []),
    music ? 'window.__agvnMusicEarly = true;' : '',
    main ? 'window.__agvnMain = ' + JSON.stringify(PC + '/resources/app/' + main) + ';' : '',
    "window.__agvnExe = 'Game.exe';", node ? 'window.__agvnNwjs = true;' : '',
    ...(!electron ? [] : ['window.__agvnElectron = true;', ...scripts(['agvn/html-electron.js'])]),
    ...scripts(constant('AgvnHtmlNode', 'SCRIPTS').concat('agvn/html-compat.js')),
    ...(main ? scripts(constant('AgvnHtmlMainPart', 'SCRIPTS')) : [])])].join('\n');
  // AgvnHtmlThreads
  const threads = new RegExp(constant('AgvnHtmlThreads', 'NEEDS').join('')).test(text('/' + entry));
  const headers = !threads ? HEADERS : { ...HEADERS, [constant('AgvnHtmlThreads', 'HEADER')[0]]: constant('AgvnHtmlThreads', 'VALUE')[0] };
  return { intercept, told, entry, headers, asked: written.asked };
}

/** {url}: the game's first page; {asked}: every request as "GET /js/main.js 200"; {told}; {close}. */
function start(root, options, port = 0) {
  const g = game(root, options), asked = [];
  const server = http.createServer((req, res) => {
    const p = req.url.replace(/[?#].*$/s, '');
    if (p === '/favicon.ico') return res.writeHead(404).end(); // the browser's own question, which WebView does not ask
    const bench = /^\/__bench\/(\w+)(\/.*)/.exec(p), sent = [];
    if (bench) return req.on('data', d => sent.push(d)).on('end', () => res.end(String(g.asked(bench[1], decode(bench[2]), Buffer.concat(sent)))));
    const a = g.intercept(req.method, p, req.headers), from = /^bytes=(\d+)-$/.exec(req.headers.range);
    asked.push(req.method + ' ' + decode(p) + ' ' + a.status);
    const film = /\?agvn-part=(whole|cut)$/.exec(req.url), at = /^bytes=(\d+)-(\d*)$/.exec(req.headers.range); // AgvnHtmlFilm
    if (film && at && a.status === 200 && +at[1] < a.body.length) {
      const last = Math.min(a.body.length - 1, at[2] ? +at[2] : Infinity), cut = film[1] === 'cut' ? 2 : 1; // WebView 154 cuts too
      res.writeHead(206, { ...g.headers, 'Content-Type': a.type, 'Accept-Ranges': 'bytes',
        'Content-Range': 'bytes ' + at[1] + '-' + last + '/' + a.body.length });
      return res.end(a.body.subarray(at[1] * cut, last + 1));
    }
    res.writeHead(a.status, { ...g.headers, ...a.headers, 'Content-Type': a.type + (a.charset ? '; charset=' + a.charset : '') });
    if (req.method === 'HEAD') res.end();
    else res.end(from && req.headers['sec-fetch-dest'] === 'empty' ? a.body.subarray(+from[1]) : a.body); // WebView skips, still 200
  });
  const close = () => { server.closeAllConnections(); return new Promise(done => server.close(done)); };
  return new Promise((done, failed) => server.on('error', failed).listen(port, '127.0.0.1', () => done({ asked, close,
    told: g.told, url: 'http://127.0.0.1:' + server.address().port + '/' + encodeURIComponent(g.entry) })));
}

module.exports = { start, onLoaded };
if (require.main === module) start(path.resolve(process.argv[2] || '.'), {}, Number(process.argv[3]) || 0).then(s => console.log(s.url));
