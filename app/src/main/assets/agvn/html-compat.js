/* AGVN Player - compatibility layer for RPG Maker MV/MZ games run without NW.js. Copyright (c) 2026 agvn.io - MIT License.
 * Loaded before the game's own scripts. It fixes what breaks when a PC game runs in a phone browser:
 *  1. Plugins that call require('fs'/'path'/'nw.gui'/'os') get small stand-ins (files are read from the game folder,
 *     written files go to localStorage), and `process` is there for plugins that read it as they load (mainModule,
 *     execPath, platform, cwd(), env, on()). It is a function, not an object: RPG Maker takes typeof process ===
 *     'object' for NW.js (Utils.isNwjs), so the engine keeps its browser save functions, which 6 sends to real files.
 *  2. Small script errors ("Cannot read property 'opacity' of undefined", "...'length'...", "x is not a function")
 *     are logged and skipped instead of stopping the game with an error screen. If they keep coming (a truly broken
 *     scene), the normal error screen is shown so the player is not stuck on a frozen picture.
 *  3. A missing sound file is skipped instead of stopping the game ("Failed to load: audio/...").
 *  4. RPG Maker MV is told it runs on a PC, as JoiPlay does: on a phone it asks for .m4a sound and .mp4 video, which
 *     PC games do not ship (every sound was missing, silently because of 3), and draws with the slow canvas renderer.
 *  5. An error that stops the game (its error screen, or a missing picture or data file) is kept in
 *     window.__agvnFatal, so the app can offer a way on at once (AgvnHtmlStop) and say what happened when the player
 *     leaves ("Tự sửa lỗi"). So is an error in a script as it loads (a plugin's first lines) that keeps RPG Maker MZ
 *     from starting, with its file and line. The engine's own Retry button takes the error back: the game goes on.
 *  6. Saves are files in the game's save folder, as on a PC (MV save/file1.rpgsave, MZ save/file1.rmmzsave), through
 *     the app (window.AgvnSaves): "Nhập save" / "Xuất save" and the Windows version reach them. Saves the browser kept
 *     before are carried over while the folder holds none. A plugin's own data (achievements, a gallery) is the file
 *     its PC version writes, never the game's settings; when the folder will not take it, it stays in the browser and
 *     the game goes on. All of it works from the first plugin on, which may read its data as it loads, as on a PC.
 *  7. The page counts as the picked window while it shows (document.hasFocus): RPG Maker MZ moves its scenes only
 *     then, and WebView can leave the page without the focus, so every MZ game stood still on its first scene.
 *  8. Other NW.js games made of pages (the app sets __agvnNwjs first, AgvnNwjsGame) also get `nw` as NW.js has it,
 *     for scripts that call nw.Window.get() or nw.App without asking whether they run on NW.js. A phone shows one
 *     window: the page given to nw.Window.open comes in this one's place when the game leaves its own (a launcher,
 *     which closes or hides it), and is not shown beside a game that goes on.
 *  9. RPG Maker MZ's touch buttons take a narrow img/system/ButtonSet (the app's empty picture for a missing or
 *     unreadable one, an MV game's) stretched to the size they are cut from, instead of stopping the game with
 *     "ButtonSet image is too small".
 * 10. A touch on a field or button of the page (a name or number box a plugin puts over the game: <input>,
 *     <textarea>, <select>, <button>, <label>) goes to it. RPG Maker cancelled every touch inside its picture, so once
 *     the keyboard went the box got no focus and its OK button no click, and the game waited for ever. Touches on the
 *     game stay the engine's. A text box that covers its own OK button on a game shrunk to fit the phone is narrowed.
 * 11. path.parse and path.format as Node has them, and process.execPath names the game's own exe (the app sets
 *     __agvnExe first): a game that picks its language from path.parse(process.execPath).name gets a PC's answer.
 * 12. A picture larger than the phone's GPU takes (WebGL's MAX_TEXTURE_SIZE: 16384 on a PC, often 8192 or 4096 on a
 *     phone) is drawn from a copy shrunk to that size instead of black, and the console names it once. So is one
 *     over 2048 px once the page was loaded again for a WebGL context the browser took away (html-recover.js).
 * 13. Node's Buffer and require('crypto') (html-node-*.js, loaded first) for a plugin that decrypts its settings, and
 *     require('child_process') as an error it can catch. A module the app has not is an empty object, as before, but
 *     the console names it and so does the error that stops the game (5); so is an error in a script as it loads.
 *     A script or a list the game ships itself, require('./js/libs/x'), is loaded as Node does (html-node-files.js).
 * 14. An Electron game's page (the app sets __agvnElectron first, AgvnElectronGame) gets require('electron') from
 *     html-electron.js, and every page game greenworks and steamworks.js (Steam) from html-steam.js, loaded before this.
 * 15. fs as a game scanning its folder needs it (an RPG Maker MV game's mod loader, 0.1.77, 06/11/2026): existsSync is
 *     false for a missing file (the app answers a HEAD with 404, never with its empty picture) and true for a folder,
 *     readdirSync lists a folder (one the app cannot find is empty, as a PC had it) and statSync tells it from a file
 *     (the app's /__agvn/fs/, AgvnHtmlFs, which also finds "/www/…" in a game whose root is its www folder), each with
 *     the files the game wrote (localStorage); require('process') is `process`, and events, stream, util, assert, url, tty,
 *     string_decoder, worker_threads and module come from html-node-modules.js, loaded before this. MV, which goes on
 *     after an error in a script as it loads, shows that error once its first scene has not come 15 s after the page
 *     loaded, as MZ does (a module the app has not, with no such error, is only told in the console). fs.constants (F_OK, R_OK...) is there too: an MZ plugin checked its files with
 *     fs.accessSync(p, fs.constants.R_OK), whose TypeError its catch took for "missing" (0.1.88, 09/11/2026).
 * 16. A data file the game asked for and did not get (no answer, 404, or JSON it cannot read) goes once to the session
 *     log, as the app does not see why a script of the game gave up on it (the same game, a JSON in a data/ folder).
 * 17. A plugin's preload of a whole picture folder that only works on NW.js (SRD_PreloaderCore) is skipped when it
 *     fails, instead of stopping the game at its boot: the pictures then load as the game shows them.
 * 18. nw.Window.get().evalNWBin (NW.js-compiled code, which only NW.js's own V8 runs) fails with the file named and
 *     "Chạy bằng Windows" as the way on, and that, or any promise the boot waited on that failed, is the error 15 shows:
 *     not a module the game never used.
 * 19. RPG Maker MV 1.6 keeps the slot's last save through a save that fails (a plugin's error as it saves), as on a PC:
 *     its backup is the save's file, held while the game saves and written back, not a copy in the browser's storage,
 *     which the engine put back where the file saves no longer read (the old save was gone), and which a large save
 *     did not fit in (every save then failed).
 * 20. fs tells what it could not do, and keeps bytes: a write the browser's storage refuses (full, about 5 MB) throws
 *     ENOSPC instead of saying nothing; a Buffer or typed array is written and read back byte for byte, and
 *     readFileSync takes 'base64', 'hex', 'latin1'/'binary', and 'buffer' or {encoding: null} for a Buffer (with no
 *     encoding it still gives the UTF-8 text, where Node gives a Buffer: plugins here do JSON.parse and .split on it;
 *     a file that is no UTF-8 text is a Buffer here too: as a text it had lost bytes, and nothing could unpack it);
 *     a missing picture is ENOENT, not the app's empty one; a file with "#" or "?" in its name is found; fs.readFile
 *     and the like call back once (also when the callback throws) and keep a last argument that is no function;
 *     fs.promises and require('fs/promises') are there.
 * 21. path.join, normalize, resolve, relative, dirname, basename and extname answer as Node's (posix) do: a relative
 *     path stays relative and a last "/" stays ("\" still counts as "/"), so path.join(base, 'save/') + name is a
 *     file in save/. fs takes any of them as a path of the game folder, as before.
 * 22. An error the engine prints after the game has started (SceneManager.onError: an error outside a scene's
 *     update, a failed promise in MZ) is kept for "Tự sửa lỗi" (5), as the ones it catches in a scene are.
 * 23. A video that WebGL refuses as another site's (WebView's reading of a video the app serves) is read again by
 *     XHR and played from a blob: URL, so a game that draws a video as a texture shows it instead of stopping.
 * 25. nw.Window.get().on('loaded', f) of the game's own window: f runs once the page has loaded, as on NW.js; a game that
 *     starts itself there never did. An error in it is told in the console only: until 0.1.148 it was never called.
 * 26. The files a game writes (1) are real ones when its player has turned that on (html-disk.js, loaded before this).
 */
(function () {
    'use strict';
    var FS_PREFIX = 'agvn_fs:';

    function norm(p) {
        p = String(p || '').replace(/\\/g, '/');
        var out = [];
        p.split('/').forEach(function (s) {
            if (s === '..') out.pop(); else if (s && s !== '.') out.push(s);
        });
        return '/' + out.join('/');
    }

    // binary: the file's bytes, one per character (its low byte), instead of its UTF-8 text; from: without its first ones
    function httpGet(p, method, binary, from) {
        try {
            var xhr = new XMLHttpRequest();
            xhr.__agvnQuiet = true; // fs's own look, which may well find nothing (16)
            // 20: each part encoded on its own: encodeURI left "#" and "?", and "img/a#1.png" asked for "img/a"
            xhr.open(method || 'GET', norm(p).split('/').map(encodeURIComponent).join('/'), false);
            xhr.overrideMimeType('text/plain; charset=' + (binary ? 'x-user-defined' : 'utf-8'));
            if (from) xhr.setRequestHeader('Range', 'bytes=' + from + '-'); // WebView skips them itself, still with 200
            xhr.send();
            return xhr.status === 200 ? xhr : null;
        } catch (e) {
            return null;
        }
    }

    function stored(p) {
        try { return localStorage.getItem(FS_PREFIX + norm(p)); } catch (e) { return null; }
    }

    // 21: path as Node's posix one. Every answer used to be absolute and lost its last "/", so MV's own
    // path.join(base, 'save/') + 'file1.rpgsave' was "/savefile1.rpgsave", and a plugin that wrote its own file so
    // wrote beside the folder it meant. "\" counts as "/" and a missing part as '', as before; the game folder is '/'
    function str(p) { return String(p || '').replace(/\\/g, '/'); }

    function parts(p, abs) { // p without "", "." and what ".." takes back; above a relative path's start ".." stays
        var out = [];
        p.split('/').forEach(function (s) {
            if (s === '..') { if (out.length && out[out.length - 1] !== '..') out.pop(); else if (!abs) out.push(s); }
            else if (s && s !== '.') out.push(s);
        });
        return out;
    }

    function normalize(p) {
        p = str(p);
        var abs = p.charAt(0) === '/', last = p.slice(-1) === '/', r = parts(p, abs).join('/');
        if (!r) return abs ? '/' : last ? './' : '.';
        return (abs ? '/' : '') + r + (last ? '/' : '');
    }

    function resolve() {
        var all = '';
        for (var i = arguments.length - 1; i >= 0 && all.charAt(0) !== '/'; i--) {
            if (str(arguments[i])) all = str(arguments[i]) + '/' + all;
        }
        return '/' + parts(all, true).join('/');
    }

    var path = {
        sep: '/',
        delimiter: ':',
        normalize: normalize,
        join: function () { return normalize(Array.prototype.map.call(arguments, str).filter(Boolean).join('/')); },
        resolve: resolve,
        dirname: function (p) {
            p = str(p);
            var root = p.charAt(0) === '/', end = -1, name = false; // Node's own steps: the "/" before the last name
            for (var i = p.length - 1; i >= 1 && end < 0; i--) {
                if (p.charAt(i) !== '/') name = true; else if (name) end = i;
            }
            if (end < 0) return root ? '/' : '.';
            return root && end === 1 ? '//' : p.slice(0, end);
        },
        basename: function (p, ext) {
            var b = str(p).replace(/\/+$/, '').split('/').pop();
            if (ext === str(p)) return ''; // as Node: the whole path, but not a last name that is all ext
            return ext && b !== ext && b.slice(-ext.length) === ext ? b.slice(0, -ext.length) : b;
        },
        extname: function (p) {
            var b = path.basename(p), i = b.lastIndexOf('.');
            return i > 0 && b !== '..' ? b.slice(i) : '';
        },
        relative: function (from, to) {
            var a = parts(resolve(from), true), b = parts(resolve(to), true), same = 0;
            while (same < a.length && same < b.length && a[same] === b[same]) same++;
            return a.slice(same).map(function () { return '..'; }).concat(b.slice(same)).join('/');
        },
        isAbsolute: function (p) { return str(p).charAt(0) === '/'; },
        // 11: a game picked its language by its exe's name, path.parse(process.execPath).name, and got the default with
        // "path.parse is not a function" (20/10/2026). As Node's for '/' paths, nothing normalised; "\" counts as "/"
        parse: function (p) {
            p = String(p).replace(/\\/g, '/');
            var root = p.charAt(0) === '/' ? '/' : '', end = p.length;
            while (end > root.length && p.charAt(end - 1) === '/') end--;
            var body = p.slice(0, end), cut = body.lastIndexOf('/'), base = body.slice(cut + 1);
            var dot = base.lastIndexOf('.'), ext = dot > 0 && base !== '..' ? base.slice(dot) : '';
            return { root: root, dir: cut < 0 ? '' : body.slice(0, cut) || '/', base: base, ext: ext,
                name: base.slice(0, base.length - ext.length) };
        },
        format: function (o) {
            var dir = o.dir || o.root || '', base = o.base || (o.name || '') + (o.ext || '');
            return !dir ? base : dir === o.root ? dir + base : dir + '/' + base;
        }
    };
    path.posix = path.win32 = path;

    // 15: a folder's entries or a file's facts from the app, null when the game folder has no such path
    function fsInfo(op, p) {
        var xhr = httpGet('/__agvn/fs/' + op + norm(p));
        try { return xhr ? JSON.parse(xhr.responseText) : null; } catch (e) { return null; }
    }

    function noEntry(p) { var e = new Error("ENOENT: no such file or directory, '" + p + "'"); e.code = 'ENOENT'; return e; }

    // 20: bytes the game wrote (a Buffer, a typed array) are kept in the browser's storage, which holds text, as base64
    // after this mark; String(data) made "1,2,3" of a Uint8Array, and of a Buffer its UTF-8 text, other bytes lost
    var B64 = '\u0000agvn-b64:';

    function isBytes(d) { return typeof ArrayBuffer === 'function' && (d instanceof ArrayBuffer || ArrayBuffer.isView(d)); }

    function buffer(d) { // d's own bytes, of any typed array
        return d instanceof ArrayBuffer ? window.Buffer.from(d) : window.Buffer.from(d.buffer, d.byteOffset, d.byteLength);
    }

    // The file's bytes as httpGet gives them, or null when there is no file. The browser reads a file that starts with a
    // byte-order mark (FF FE, FE FF, EF BB BF) as Unicode whatever charset it is told (seen in Chrome, 29/12/2026), so
    // some characters stand for no byte, or, where all are ASCII, the file is larger than its text: it is asked for
    // again without its first byte, which the second one tells
    var NO_BYTE = /[^\u0000-\u007f\uf780-\uf7ff]/;

    function httpBytes(p) {
        var xhr = httpGet(p, 'GET', true), text = xhr ? xhr.responseText : null, info, first;
        var marked = text !== null && (NO_BYTE.test(text)
            || !/[^\u0000-\u007f]/.test(text) && (info = fsInfo('stat', p)) && info.size > text.length);
        if (!marked || !(xhr = httpGet(p, 'GET', true, 1)) || NO_BYTE.test(xhr.responseText)) return text;
        first = { 0xfe: '\uf7ff', 0xff: '\uf7fe', 0xbb: '\uf7ef' }[xhr.responseText.charCodeAt(0) & 0xff];
        return first ? first + xhr.responseText : text;
    }

    // the encoding fs was asked for ('utf8', or {encoding: 'hex'}): undefined for none, 'buffer' for {encoding: null}
    function encodingOf(opts) {
        var e = typeof opts === 'string' ? opts : opts && typeof opts === 'object' ? opts.encoding : undefined;
        return e === undefined ? e : e === null ? 'buffer' : String(e).toLowerCase();
    }

    // true for an encoding that is not UTF-8 text and that Buffer has; one it has not is read as text, as before
    function otherThanText(enc) {
        return !!window.Buffer && !!enc && !/^utf-?8$/.test(enc) && (enc === 'buffer' || window.Buffer.isEncoding(enc));
    }

    function storedSize(s) {
        if (s.indexOf(B64) !== 0) return s.length;
        return (s.length - B64.length) / 4 * 3 - (s.slice(-2) === '==' ? 2 : s.slice(-1) === '=' ? 1 : 0);
    }

    // the names the game wrote (localStorage) in folder p, by name: true for a folder
    function storedIn(p) {
        var dir = FS_PREFIX + (norm(p) === '/' ? '' : norm(p)) + '/', out = {};
        try {
            for (var i = 0; i < localStorage.length; i++) {
                var key = localStorage.key(i);
                if (key && key.indexOf(dir) === 0) {
                    var rest = key.slice(dir.length), cut = rest.indexOf('/');
                    out[cut < 0 ? rest : rest.slice(0, cut)] = cut >= 0;
                }
            }
        } catch (e) { /* no storage */ }
        return out;
    }

    function stats(dir, size, mtime) {
        var when = new Date(mtime || Date.now());
        return { isFile: function () { return !dir; }, isDirectory: function () { return dir; },
            isSymbolicLink: function () { return false; }, size: size || 0, mtime: when, mtimeMs: when.getTime(),
            ctime: when, birthtime: when };
    }

    var fds = {}, nextFd = 3, disk = window.__agvnDisk; // 26

    var fs = {
        constants: { F_OK: 0, R_OK: 4, W_OK: 2, X_OK: 1, COPYFILE_EXCL: 1, COPYFILE_FICLONE: 2, COPYFILE_FICLONE_FORCE: 4 },
        F_OK: 0, R_OK: 4, W_OK: 2, X_OK: 1,
        existsSync: function (p) {
            return stored(p) !== null || httpGet(p, 'HEAD') !== null || fsInfo('stat', p) !== null
                || Object.keys(storedIn(p)).length > 0;
        },
        // 20: with no encoding, the UTF-8 text as before, not Node's Buffer: plugins written for NW.js that do
        // JSON.parse(fs.readFileSync(p)) run on both, and here so do those that go on with .split or .length. A file that
        // is no UTF-8 is its Buffer, as on a PC: a game's packed data had U+FFFD for the bytes that make no letter, and
        // require('zlib').inflateSync said "incorrect header check", as if the player had a damaged copy (12/2026)
        readFileSync: function (p, opts) {
            var enc = encodingOf(opts), bytes = otherThanText(enc), s = stored(p), data;
            if (s !== null && s.indexOf(B64) !== 0) {
                if (!bytes) return s;
                data = window.Buffer.from(s);
            } else if (s !== null) {
                data = window.Buffer.from(s.slice(B64.length), 'base64');
            } else {
                // a missing picture: the app answers a GET with its empty one, and a HEAD with 404 (15)
                if (/\.(png_?|rpgmvp)$/i.test(String(p)) && !httpGet(p, 'HEAD')) throw noEntry(p);
                var xhr = bytes ? null : httpGet(p), text = bytes ? httpBytes(p) : xhr && xhr.responseText;
                if (text === null) throw noEntry(p);
                if (!bytes) { // U+FFFD: a byte that makes no letter, or one the file itself holds
                    var raw = enc === undefined && window.Buffer && text.indexOf('\ufffd') >= 0 ? httpBytes(p) : null;
                    if (raw === null || NO_BYTE.test(raw)) return text;
                    text = raw;
                }
                data = new window.Buffer(text.length);
                for (var i = 0; i < text.length; i++) data[i] = text.charCodeAt(i) & 0xff;
            }
            if (enc === undefined) {
                try { return new TextDecoder('utf-8', { fatal: true }).decode(data); } catch (e) { return data; }
            }
            return enc === 'buffer' ? data : data.toString(bytes ? enc : 'utf8');
        },
        // 20: a write the browser's storage refuses is an error, as a full disk is on a PC (ENOSPC): the game said
        // "saved" and nothing was written
        writeFileSync: function (p, data, opts) {
            var enc = encodingOf(opts), value;
            if (window.Buffer && isBytes(data)) value = B64 + buffer(data).toString('base64');
            else if (typeof data === 'string' && enc !== 'buffer' && otherThanText(enc)) // text that stands for bytes
                value = B64 + window.Buffer.from(data, enc).toString('base64');
            else value = String(data);
            if (disk && disk.write(norm(p), value)) return; // 26
            try {
                localStorage.setItem(FS_PREFIX + norm(p), value);
            } catch (e) {
                var full = new Error("ENOSPC: no space left on device, write '" + p + "'");
                full.code = 'ENOSPC';
                throw full;
            }
            if (disk) disk.drop(norm(p));
        },
        unlinkSync: function (p) { try { localStorage.removeItem(FS_PREFIX + norm(p)); } catch (e) { /* ignore */ } },
        mkdirSync: function () {},
        readdirSync: function (p, opts) {
            var listed = fsInfo('list', p), written = storedIn(p), types = {};
            // a folder the app cannot find is empty, as before 0.1.82, not an error: the game ran on a PC, where it was
            // there, and a plugin that read it with fs.readdir(p, cb) and no check of the error stopped the game at
            // "Cannot read properties of undefined (reading 'length')" (SRD_PreloaderCore, 0.1.93, 14/11/2026)
            if (!listed && !Object.keys(written).length) console.warn('[AGVN] fs.readdirSync: không thấy thư mục ' + norm(p));
            (listed || []).forEach(function (e) { types[e.name] = e.dir; });
            Object.keys(written).forEach(function (n) { if (!(n in types)) types[n] = written[n]; });
            return Object.keys(types).sort().map(function (n) {
                if (!opts || !opts.withFileTypes) return n;
                return { name: n, isFile: function () { return !types[n]; }, isDirectory: function () { return types[n]; },
                    isSymbolicLink: function () { return false; } };
            });
        },
        statSync: function (p, opts) {
            var s = stored(p);
            if (s !== null) return stats(false, storedSize(s));
            var info = fsInfo('stat', p);
            if (info) return stats(info.dir, info.size, info.mtime);
            if (httpGet(p, 'HEAD') !== null) return stats(false, 0); // its other format, or its encrypted form
            if (Object.keys(storedIn(p)).length) return stats(true, 0);
            if (opts && opts.throwIfNoEntry === false) return undefined;
            throw noEntry(p);
        },
        // a file opened to write, as a logger does; 1 and 2 are the console
        openSync: function (p) { fds[nextFd] = norm(p); return nextFd++; },
        closeSync: function (fd) { delete fds[fd]; },
        fsyncSync: function () {},
        writeSync: function (fd, data) {
            var text = String(data);
            if (fd === 2) console.error(text.replace(/\n$/, ''));
            else if (fd === 1) console.log(text.replace(/\n$/, ''));
            else if (fds[fd]) fs.appendFileSync(fds[fd], text);
            return text.length;
        },
        lstatSync: function (p) { return fs.statSync(p); },
        accessSync: function (p) { fs.statSync(p); },
        // a copy, a move or an addition is written as any file is (localStorage); readdirSync stays empty, so a plugin
        // that backs up a whole folder copies nothing
        copyFileSync: function (from, to) { fs.writeFileSync(to, fs.readFileSync(from, 'buffer')); }, // every byte (20)
        renameSync: function (from, to) { fs.copyFileSync(from, to); fs.unlinkSync(from); },
        appendFileSync: function (p, data) {
            var B = window.Buffer, was = stored(p), now = '';
            if (B && (isBytes(data) || was !== null && was.indexOf(B64) === 0)) { // bytes stay bytes (20)
                try { now = fs.readFileSync(p, 'buffer'); } catch (e) { now = B.alloc(0); }
                return fs.writeFileSync(p, B.concat([now, isBytes(data) ? buffer(data) : B.from(String(data))]));
            }
            try { now = fs.readFileSync(p); } catch (e) { /* a new file */ }
            if (isBytes(now)) return fs.writeFileSync(p, B.concat([now, B.from(String(data))]));
            fs.writeFileSync(p, now + String(data));
        },
        rmSync: function (p) { fs.unlinkSync(p); },
        rmdirSync: function () {}
    };
    if (disk) disk.over(fs, norm);
    ['readFile', 'writeFile', 'unlink', 'mkdir', 'readdir', 'stat', 'lstat', 'access', 'copyFile', 'rename', 'appendFile',
        'rm', 'rmdir', 'open', 'close', 'fsync', 'write'].forEach(function (name) {
        // 20: the callback once, after the work: called inside the try, one that threw was called again with its own
        // error as the file's; and the last argument is the callback only when it is a function (fs.writeFile(p, data)
        // lost its data). Still called before the function returns, not later as Node does
        fs[name] = function () {
            var args = Array.prototype.slice.call(arguments), error = null, result;
            var cb = typeof args[args.length - 1] === 'function' ? args.pop() : null;
            try { result = fs[name + 'Sync'].apply(fs, args); } catch (e) { error = e; }
            if (cb && error) cb(error); else if (cb) cb(null, result);
        };
    });
    fs.exists = function (p, cb) { var there = fs.existsSync(p); if (typeof cb === 'function') cb(there); };
    // 20: fs.promises, and require('fs/promises') below: the same work, its answer or its error in a promise
    fs.promises = {};
    ['readFile', 'writeFile', 'unlink', 'mkdir', 'readdir', 'stat', 'lstat', 'access', 'copyFile', 'rename', 'appendFile',
        'rm', 'rmdir'].forEach(function (name) {
        fs.promises[name] = function () {
            var args = arguments;
            return new Promise(function (done) { done(fs[name + 'Sync'].apply(fs, args)); });
        };
    });

    var noop = function () {};
    var nwWindow = { on: noop, once: noop, removeAllListeners: noop, close: noop, focus: noop, maximize: noop,
        unmaximize: noop, minimize: noop, restore: noop, show: noop, hide: noop, enterFullscreen: noop,
        leaveFullscreen: noop, toggleFullscreen: noop, showDevTools: noop, closeDevTools: noop, resizeTo: noop,
        resizeBy: noop, moveTo: noop, moveBy: noop, setPosition: noop, setAlwaysOnTop: noop, setResizable: noop,
        setMinimumSize: noop, setMaximumSize: noop, reload: function () { location.reload(); },
        isFullscreen: true, title: document.title };
    nwWindow.on = nwWindow.once = function (name, f) {
        if (name === 'loaded' && typeof f === 'function') window.addEventListener('load', function () { // 25
            setTimeout(function () { // after the page's own: NW.js tells it then
                try { f.call(nwWindow); } catch (e) { console.error('[AGVN] nw.Window "loaded": ' + (e && e.stack || e)); }
            }, 0);
        });
        return nwWindow;
    };
    // 18: code compiled by NW.js's nwjc for its own V8 (a .bin a game runs with nw.Window.get().evalNWBin), which no
    // other engine can run: Lovey-Dovey Lockdown's main.js waited on it (its Spine system, js/plugins/ChimakiSpine.bin)
    // before SceneManager.run, so the game stayed black and the screen named only a module it never used (14/11/2026).
    // The call fails with the file named, and that is the error the screen shows (15). The game's Windows version brings
    // NW.js itself: the text says to try it, the app does not switch by itself
    function nwBin(file) {
        var name = 'evalNWBin: ' + String(file || '').replace(/\\/g, '/').replace(/^\/+/, '');
        var text = said('nwBin', 'Game có phần chỉ chạy được trên Windows, Chạy nhẹ không mở được. Hãy thử "Chạy bằng'
            + ' Windows". (%1$s)').replace('%1$s', function () { return name; });
        if (!loadError) loadError = text;
        console.error('[AGVN] ' + text);
        throw new Error(text);
    }
    nwWindow.evalNWBin = function (frame, file) { nwBin(file); };
    nwWindow.evalNWBinModule = function (frame, file) { nwBin(file); };
    var gui = { Window: { get: function () { return nwWindow; } }, App: { quit: noop, argv: [], dataPath: '/' },
        Shell: { openExternal: noop, openItem: noop }, Menu: function () { return { append: noop, createMacBuiltin: noop }; },
        MenuItem: function () { return {}; }, Screen: { Init: noop, on: noop, screens: [] } };
    // 8: the page asked for with nw.Window.open, and when the game left its own window: it goes there when the two are
    // within 10 s of each other. Null: the game has said nothing, and package.json may have the first page's window hidden
    var asked = null, leftAt = null;
    function go() { if (asked && leftAt && Math.abs(leftAt - asked.at) < 10000) location.href = asked.url; }
    function leave() { leftAt = Date.now(); go(); }
    nwWindow.close = nwWindow.hide = leave;
    nwWindow.show = function () { leftAt = 0; };
    if (window.__agvnNwjs) window.close = leave;
    gui.Window.open = function (url, options, done) { // the window comes back (NW.js to 0.12) and goes to {done} (0.13 on)
        var win = Object.create(nwWindow), to = new URL(url, location.href), own = (gui.App.manifest || {}).window;
        win.on = win.once = function (name, f) {
            if (name === 'loaded') setTimeout(function () { f.call(win); }, 0); // where a launcher closes itself
            return win;
        };
        win.show = win.hide = noop;
        win.close = function () { asked = null; };
        if (typeof options === 'function') done = options;
        if (typeof done === 'function') setTimeout(function () { done(win); }, 0);
        console.warn('[AGVN] nw.Window.open: điện thoại chỉ có một cửa sổ: ' + to.href);
        if (to.host !== location.host || to.href === location.href) return win; // not the game's, or itself: no end to that
        asked = { url: to.href, at: Date.now() };
        if (leftAt === null && own && own.show === false && !document.referrer && os.uptime() < 10) leftAt = Date.now();
        go();
        return win;
    };
    // os: a plugin that measures the machine read os.cpus() and os.totalmem() as it ticked, and stopped on each
    // "os.cpus is not a function" (07/11/2026): what the phone tells, else plain numbers
    var nav = typeof navigator !== 'undefined' ? navigator : {};
    var cores = Math.max(1, nav.hardwareConcurrency || 4), ram = (nav.deviceMemory || 4) * 1073741824;
    var startedS = Date.now() / 1000;
    var cpu = function () { return { model: 'Android', speed: 0, times: { user: 0, nice: 0, sys: 0, idle: 0, irq: 0 } }; };
    var os = { platform: function () { return 'android'; }, EOL: '\n', type: function () { return 'Linux'; },
        release: function () { return ''; }, arch: function () { return 'arm64'; }, hostname: function () { return 'agvn'; },
        cpus: function () { var list = []; for (var i = 0; i < cores; i++) list.push(cpu()); return list; },
        totalmem: function () { return ram; }, freemem: function () { return Math.round(ram / 2); },
        uptime: function () { return Math.round(Date.now() / 1000 - startedS); }, loadavg: function () { return [0, 0, 0]; },
        homedir: function () { return '/'; }, tmpdir: function () { return '/tmp'; }, endianness: function () { return 'LE'; },
        userInfo: function () { return { username: 'player', homedir: '/' }; }, networkInterfaces: function () { return {}; } };
    // path/posix and path/win32 are path under other names (a plugin's require('path/posix'), 14/11/2026)
    var modules = { fs: fs, 'fs/promises': fs.promises, path: path, 'path/posix': path, 'path/win32': path, 'nw.gui': gui,
        os: os };
    // 13: Node's Buffer and crypto (html-node-*.js, loaded first), and child_process for a plugin that opens a page with
    // it: an error it can catch, since a phone runs no program
    if (window.__agvnNodeCrypto) modules.crypto = window.__agvnNodeCrypto;
    var nodeModules = window.__agvnNodeModules || {}; // 15: html-node-modules.js
    Object.keys(nodeModules).forEach(function (name) { if (!modules[name]) modules[name] = nodeModules[name]; });
    if (window.Buffer) modules.buffer = { Buffer: window.Buffer };
    var noProgram = function () { throw new Error('child_process không có trên điện thoại (AGVN Player)'); };
    modules.child_process = { execSync: noProgram, spawnSync: noProgram, execFileSync: noProgram,
        exec: function () { var cb = arguments[arguments.length - 1]; if (typeof cb === 'function') setTimeout(function () { cb(new Error('child_process không có trên điện thoại (AGVN Player)')); }, 0); },
        spawn: noProgram, execFile: noProgram, fork: noProgram };

    // `process` for plugins written for NW.js that read it as they load (path.dirname(process.mainModule.filename),
    // process.platform, process.cwd(), process.env.LOCALAPPDATA, process.on('exit', ...)): without it they stopped the
    // game with "process is not defined". A function, not an object, so RPG Maker (Utils.isNwjs, main.js) and plugins
    // that check typeof process === 'object' still see a browser; versions names neither node nor nw, for the same.
    if (typeof window.process === 'undefined') {
        var proc = function process() {};
        var chain = function () { return proc; };
        proc.platform = 'android';
        proc.env = {};
        proc.argv = [];
        proc.execArgv = [];
        proc.versions = {};
        proc.version = '';
        // 11: the game's exe by its own name (the app sets __agvnExe first), which a game may pick its language by; in the
        // game folder, '/', as NW.js has it beside package.json
        proc.execPath = '/' + (String(window.__agvnExe || '').split(/[\\/]/).pop() || 'Game.exe');
        proc.mainModule = { filename: '/index.html' }; // its folder, '/', is the game folder for fs and path above
        proc.cwd = function () { return '/'; };
        proc.on = proc.once = proc.off = proc.addListener = proc.removeListener = proc.removeAllListeners = chain;
        proc.emit = proc.exit = noop;
        proc.nextTick = function (f) {
            var args = Array.prototype.slice.call(arguments, 1);
            Promise.resolve().then(function () { f.apply(null, args); });
        };
        proc.memoryUsage = function () { return { rss: 0, heapTotal: 0, heapUsed: 0, external: 0 }; };
        proc.stdout = proc.stderr = { write: function (s) { console.log(String(s)); return true; } };
        window.process = proc;
    }
    modules.process = window.process; // 15: require('process').mainModule.filename, as `process` itself

    // --- 8: `nw` for an NW.js page game, whose scripts may use it without require('nw.gui'); package.json read on demand
    if (window.__agvnNwjs && typeof window.nw === 'undefined') {
        Object.defineProperty(gui.App, 'manifest', { get: function () {
            var xhr = httpGet('/package.json');
            try { return xhr ? JSON.parse(xhr.responseText) : {}; } catch (e) { return {}; }
        } });
        window.nw = gui;
    }

    if (typeof window.require !== 'function') {
        window.__agvnMissingModules = [];
        var find = window.require = function (name, dir) {
            name = String(name).replace(/^node:/, '');
            if (modules[name]) return modules[name];
            // 14: an Electron game's own (html-electron.js), and Steam's for every game (html-steam.js), by name or by a
            // path's last part: require('./greenworks'), require('./lib/greenworks-win64.node')
            var base = name.split('/').pop().replace(/\.(js|node)$/, '');
            var tables = [window.__agvnModules, window.__agvnSteamModules];
            for (var t = 0; t < tables.length; t++) {
                var own = tables[t];
                if (own && (own[name] || own[base])) return own[name] || own[base];
            }
            // 13: a file of the game's own; one it runs asks here too, with its folder
            var file = window.__agvnNodeFiles && window.__agvnNodeFiles(name, typeof dir === 'string' ? dir : '', find);
            if (file) return file.exports;
            // 13: an empty stand-in, so a plugin that only looks goes on; the one that stops the game names it (5)
            if (window.__agvnMissingModules.indexOf(name) < 0) window.__agvnMissingModules.push(name);
            console.error('[AGVN] app chưa hỗ trợ mô-đun Node: ' + name + ' (require("' + name + '"))');
            return {};
        };
    }

    // --- 7: picked while shown. RPG Maker MZ updates its scene only while window.top.document.hasFocus()
    // (SceneManager.isGameActive), as a PC game waits while another window is picked. A phone shows one app, but
    // WebView can leave the page without the focus (a tap does not give it; the ⌨ field holds it while it types): the
    // game drew on and stood still on its first scene, with no error. Plugins that ask the same follow. The game still
    // stops when the player leaves the app, since the page hides.
    document.hasFocus = function () { return document.visibilityState !== 'hidden'; };

    // --- 2 and 3: keep the game running through small errors ---
    var MINOR = /opacity|length|undefined|null|not a function|not an object|Cannot read|Cannot set/i;
    var recent = [];

    function isMinor(e) {
        if (!(e instanceof TypeError) && !(e instanceof ReferenceError)) return false;
        var now = Date.now();
        recent = recent.filter(function (t) { return now - t < 5000; });
        recent.push(now);
        return MINOR.test(String(e.message)) && recent.length <= 60;
    }

    // when what stops the game with {e} began: with the first of a row of small errors too many, else now
    function began(e) { return recent.length > 60 && MINOR.test(String(e && e.message)) ? recent[0] : Date.now(); }

    // --- 4: RPG Maker MV as on a PC (.ogg sound, .webm video, WebGL), still filling the screen and going quiet when
    // the player leaves the app as it did on the phone: MV does both only on NW.js or a phone, and this is neither.
    // Engine functions only: one a plugin has already replaced does not name isMobileDevice and is kept.
    function desktopMv() {
        if (!window.Utils || typeof Utils.isMobileDevice !== 'function') return;
        var asOnPhone = function () { return true; };
        [[window.Graphics, '_defaultStretchMode'], [window.WebAudio, '_shouldMuteOnHide'],
            [window.Html5Audio, '_shouldMuteOnHide']].forEach(function (f) {
            if (f[0] && /isMobileDevice/.test(String(f[0][f[1]]))) f[0][f[1]] = asOnPhone;
        });
        Utils.isMobileDevice = function () { return false; };
        Utils.isAndroidChrome = function () { return false; };
    }

    // --- 6: saves as files, as on a PC. The engine's browser storage functions are replaced (a plugin that replaces
    // them later keeps its own). While the folder holds no save, the browser's are read as before and written out.
    // A save's file name, as AgvnHtmlSaves.FILE takes it: no folder, nothing Windows refuses, at most 60 characters.
    var SAVE_NAME = (function () {
        try {
            return new RegExp('^(?:' + '[\\p{L}\\p{N}_-][\\p{L}\\p{M}\\p{N} _.()\\[\\]-]{0,59}\\.(?:rpgsave|rmmzsave)' + ')$', 'u');
        } catch (e) { // a WebView without Unicode classes in its patterns
            return /^[A-Za-z0-9_-][A-Za-z0-9 _.()\[\]-]{0,59}\.(?:rpgsave|rmmzsave)$/;
        }
    })();

    // The file a plugin's own data has on a PC: the engine's path for it, which the plugin may rename, without its
    // folder (cut as the engine gives it, with the folder's last "/" or, before 21, without). Null when no plain save name.
    function pcFile(SM, dirOf, fileOf, id) {
        try {
            var dir = String(SM[dirOf]()), file = String(SM[fileOf](id));
            file = (file.indexOf(dir) === 0 ? file.slice(dir.length) : file.split(/[\\/]/).pop()).replace(/^[\\/]+/, '');
            return SAVE_NAME.test(file) ? file : null;
        } catch (e) {
            return null; // the engine has no file path for it
        }
    }

    var mvFileSaves = false; // MV's saves are files (mvSaves): its slots are taken as on a PC (pcSlots)

    function filesForSaves(SM) {
        var saves = window.AgvnSaves;
        if (!saves || !SM || SM.__agvnSaves) return;
        SM.__agvnSaves = true;
        if (!saves.writable()) return; // a folder the app cannot write to: saves stay in the browser, as before
        var fromBrowser = !saves.any();
        if (typeof SM.saveToWebStorage === 'function') {
            mvSaves(SM, saves, fromBrowser);
            mvFileSaves = true;
        } else if (typeof SM.saveToForage === 'function') mzSaves(SM, saves, fromBrowser);
    }

    // MZ, while its plugins load. On a PC a save is a file, and one that is not there an error. A browser's save has the
    // game's id in its key, from data/System.json, which comes after the plugins: one that read its own data as it loaded
    // (StorageManager.loadObject) stopped the game at start, "Cannot read properties of null (reading 'advanced')"
    // (12/2026). The id is read for that question alone: $dataSystem stays null, as on a PC. Looked at after each script,
    // for a plugin that brings its own of the two functions
    var systemFile;
    function savesBeforeData(SM) {
        var key = SM && SM.forageKey, load = SM && SM.loadFromForage;
        if (typeof key !== 'function' || typeof load !== 'function') return;
        if (!key.__agvnEarly) SM.forageKey = function () {
            if (window.$dataSystem) return key.apply(this, arguments);
            if (systemFile === undefined) {
                try { systemFile = JSON.parse(httpGet('/data/System.json').responseText); } catch (e) { systemFile = null; }
            }
            window.$dataSystem = systemFile;
            try { return key.apply(this, arguments); } finally { window.$dataSystem = null; }
        };
        if (!load.__agvnEarly) SM.loadFromForage = function () {
            var self = this, args = arguments;
            if (window.$dataSystem) return load.apply(self, args);
            return new Promise(function (done) { done(load.apply(self, args)); }).then(function (zip) {
                if (!zip) throw new Error('Savefile not found'); // the engine's own words on a PC
                return zip;
            });
        };
        SM.forageKey.__agvnEarly = SM.loadFromForage.__agvnEarly = true;
    }

    // MV with its saves as files: a slot is this game's when the global file lists it with this game's id, as NW.js
    // takes it on a PC. A browser's rule also wants the slot's title to be the game's title, which a plugin naming each
    // slot after its map or chapter changes (DataManager.makeSavefileInfo: AutoSaveTitle...): every save was "another
    // game's", Continue greyed out and no slot to load, even one saved on the phone (POCO, 0.1.88, 11/11/2026). The
    // engine's own answer comes first, so a plugin's rule stays; MZ never compares titles. Again as the game starts,
    // for a plugin that replaced the function.
    function pcSlots(DM) {
        if (!mvFileSaves || !DM || typeof DM.isThisGameFile !== 'function' || DM.isThisGameFile.__agvnPc) return;
        var isThisGameFile = DM.isThisGameFile;
        DM.isThisGameFile = function (savefileId) {
            if (isThisGameFile.apply(this, arguments)) return true;
            var info = typeof this.loadGlobalInfo === 'function' ? this.loadGlobalInfo() : null;
            info = info && info[savefileId];
            return !!info && info.globalId === this._globalId;
        };
        DM.isThisGameFile.__agvnPc = true;
    }

    // A plugin may keep its own data (achievements, a gallery, unlocks for every playthrough) under an id that is not
    // a number: StorageManager.save('My Plugin Data', json). It gets the file its PC version writes (localFilePath,
    // "mydata.rpgsave" or "fileMy Plugin Data.rpgsave"), and the browser keeps it when the folder will not: 0.1.24 to
    // 0.1.32 made "fileMy Plugin Data.rpgsave", which the app refused, and the game stopped on "Cannot write".
    // A number below -1 is a plugin's as well: the settings are -1 alone. Until 0.1.148 each was config.rpgsave, so a
    // plugin that saves its flags with every game save (-15, "kns_global.rpgsave" on a PC) wiped the player's settings,
    // and the settings its flags (11/12/2026). The engine's own path says config.rpgsave for every number below 0: a
    // plugin that names no file gets one of its own, "file-15.rpgsave".
    function mvSaves(SM, saves, fromBrowser) {
        var CONFIG = 'config.rpgsave';
        var own = function (id) { return typeof id !== 'number' || id < -1; };
        var name = function (id) {
            if (!own(id)) return id < 0 ? CONFIG : id === 0 ? 'global.rpgsave' : 'file' + id + '.rpgsave';
            var file = pcFile(SM, 'localFileDirectoryPath', 'localFilePath', id);
            return file && !(id < -1 && file === CONFIG) ? file
                : 'file' + String(id).replace(/[^A-Za-z0-9_-]+/g, '_').slice(0, 40) + '.rpgsave';
        };
        // the id to ask the browser's functions with: a number below -1 with no key of its own has the settings' key
        var inBrowser = function (id) {
            return id < -1 && SM.webStorageKey(id) === SM.webStorageKey(-1) ? 'plugin' + id : id;
        };
        // what such a plugin saved until 0.1.148, while config.rpgsave still holds it and not the settings (which always
        // have these two); null once it has a file of its own
        var earlier = function (id) {
            var text = id < -1 && !saves.exists(name(id)) ? saves.read(CONFIG) : null;
            if (text === null) return null;
            try {
                var data = JSON.parse(LZString.decompressFromBase64(text));
                return data && typeof data === 'object' && ('alwaysDash' in data || 'bgmVolume' in data) ? null : text;
            } catch (e) {
                return null;
            }
        };
        var forget = function (id) {
            saves.remove(name(id));
            if (earlier(id) !== null) saves.remove(CONFIG);
        };
        var save = SM.saveToWebStorage, load = SM.loadFromWebStorage, exists = SM.webStorageExists, remove = SM.removeWebStorage;
        var failed = null;
        SM.saveToWebStorage = function (id, json) {
            failed = saves.write(name(id), LZString.compressToBase64(json)) ? null : id;
            if (failed === null) return;
            if (!own(id)) throw new Error('Cannot write save/' + name(id));
            failed = null;
            console.warn('[AGVN] save/' + name(id) + ' not written: kept in the browser');
            try {
                save.call(this, inBrowser(id), json);
                forget(id); // an older file would be read first
            } catch (e) {
                console.warn('[AGVN] ' + e.message);
            }
        };
        SM.loadFromWebStorage = function (id) {
            var data = saves.read(name(id));
            if (data === null && (data = earlier(id)) !== null) saves.write(name(id), data); // before the settings go there
            if (data !== null || !fromBrowser && !own(id)) return LZString.decompressFromBase64(data);
            var json = load.call(this, inBrowser(id));
            if (json) saves.write(name(id), LZString.compressToBase64(json));
            return json;
        };
        SM.webStorageExists = function (id) {
            return saves.exists(name(id)) || earlier(id) !== null
                || (fromBrowser || own(id)) && exists.call(this, inBrowser(id));
        };
        SM.removeWebStorage = function (id) {
            if (id === failed) { failed = null; return; } // MV removes a save it failed to write: the last one stays
            forget(id);
            if (fromBrowser || own(id)) remove.call(this, inBrowser(id));
        };
        // 19: MV 1.6 saves with a rescue: StorageManager.backup(id), the save, and when that throws (a plugin's error in
        // makeSaveContents, the global file) StorageManager.remove(id) and restoreBackup(id). Off NW.js its backup is a
        // copy in localStorage, and restoreBackup puts it back there, not in the file: remove had deleted the file, and
        // a game whose saves are files does not read the browser's, so the slot's last save was gone, where a PC keeps
        // it. And a save too large for localStorage failed at backup, every time. While the save is a file, its backup
        // is that file's text, held here, and restoreBackup writes it back; one the browser holds is the engine's.
        var backup = SM.backup, restore = SM.restoreBackup, clean = SM.cleanBackup, kept = null;
        if (typeof backup === 'function' && typeof restore === 'function') {
            SM.backup = function (id) {
                var text = saves.read(name(id));
                kept = text === null ? null : { id: id, text: text };
                if (!kept) return backup.apply(this, arguments);
            };
            SM.restoreBackup = function (id) {
                if (!kept || kept.id !== id) return restore.apply(this, arguments);
                if (!saves.write(name(id), kept.text)) console.warn('[AGVN] save/' + name(id) + ' not put back');
                kept = null;
            };
            if (typeof clean === 'function') SM.cleanBackup = function (id) {
                if (kept && kept.id === id) kept = null;
                return clean.apply(this, arguments);
            };
        }
        if (!fromBrowser) return;
        try {
            for (var i = 0; i < localStorage.length; i++) {
                var key = localStorage.key(i) || '', m = /^RPG (Config|Global|File(\d+))$/.exec(key);
                var id = !m ? null : m[1] === 'Config' ? -1 : m[1] === 'Global' ? 0 : Number(m[2]);
                if (id !== null && !saves.exists(name(id))) saves.write(name(id), localStorage.getItem(key));
            }
        } catch (e) { /* no browser storage: nothing to carry over */ }
    }

    // A plugin's own data has a name of its own (StorageManager.saveObject('My Data', ...)): as for MV, the file its PC
    // version writes (filePath), else the browser.
    function mzSaves(SM, saves, fromBrowser) {
        var own = function (saveName) { return !/^(config|global|file\d+)$/.test(saveName); };
        var name = function (saveName) {
            return own(saveName) && pcFile(SM, 'fileDirectoryPath', 'filePath', saveName) || saveName + '.rmmzsave';
        };
        var save = SM.saveToForage, load = SM.loadFromForage, exists = SM.forageExists, remove = SM.removeForage;
        var carried = null;
        SM.saveToForage = function (saveName, zip) {
            if (typeof zip !== 'string') return save.apply(this, arguments); // not the text a PC writes: kept as before
            if (saves.write(name(saveName), zip)) return Promise.resolve();
            if (!own(saveName)) return Promise.reject(new Error('Cannot write save/' + name(saveName)));
            console.warn('[AGVN] save/' + name(saveName) + ' not written: kept in the browser');
            return save.apply(this, arguments).then(function (r) {
                saves.remove(name(saveName)); // an older file would be read first
                return r;
            });
        };
        SM.loadFromForage = function (saveName) {
            var self = this;
            return carryOver(self).then(function () {
                var zip = saves.read(name(saveName));
                if (zip !== null || !fromBrowser && !own(saveName)) return zip;
                return load.call(self, saveName).then(function (z) {
                    if (typeof z === 'string' && z) saves.write(name(saveName), z);
                    return z;
                });
            });
        };
        SM.forageExists = function (saveName) {
            return saves.exists(name(saveName)) || (fromBrowser || own(saveName)) && exists.call(this, saveName);
        };
        SM.removeForage = function (saveName) {
            saves.remove(name(saveName));
            return fromBrowser || own(saveName) ? remove.call(this, saveName) : Promise.resolve();
        };

        // every save the browser kept, as files, at the first load: the keys hold the game's id, known by then
        function carryOver(self) {
            if (carried) return carried;
            carried = Promise.resolve();
            if (!fromBrowser || !window.localforage || typeof self.forageKey !== 'function') return carried;
            try {
                var prefix = String(self.forageKey('global')).slice(0, -'global'.length);
                carried = localforage.keys().then(function (keys) {
                    return Promise.all(keys.map(function (key) {
                        var saveName = key.indexOf(prefix) === 0 ? key.slice(prefix.length) : '';
                        if (!/^(config|global|file\d+)$/.test(saveName) || saves.exists(name(saveName))) return null;
                        return localforage.getItem(key).then(function (zip) {
                            if (typeof zip === 'string' && zip) saves.write(name(saveName), zip);
                        });
                    }));
                }).catch(function () {});
            } catch (e) { /* the game's id is not known yet: each save is carried over when it is loaded */ }
            return carried;
        }
    }

    function patch() {
        formTaps(); // 10: as soon as rpg_core / rmmz_core has run, if no script load told it first
        var SM = window.SceneManager, AM = window.AudioManager;
        if (!SM || SM.__agvnPatched) return !!SM;
        SM.__agvnPatched = true;
        filesForSaves(window.StorageManager);
        pcSlots(window.DataManager);
        var isMz = window.Utils && Utils.RPGMAKER_NAME === 'MZ';
        if (!isMz) desktopMv(); // before main.js starts the game: the renderer and screen size are chosen then
        if (window.__agvnStretch) stretch(window.Graphics); // "Toàn màn hình cho mọi game"
        wideButtons(); // MZ: when its sprites are loaded; else as the game starts, once the plugins are too
        var run = SM.run;
        if (typeof run === 'function') SM.run = function () {
            wideButtons();
            formTaps();
            pcSlots(window.DataManager); // a plugin may have replaced it since
            if (window.__agvnPictures) __agvnPictures.start(); // a plugin that tries names of pictures (html-pictures.js)
            return run.apply(this, arguments);
        };
        var original = SM.catchException;
        SM.catchException = function (e) {
            if (e && /^ButtonSet image is too small/.test(e.message) && !(window.Sprite_Button && Sprite_Button.prototype.__agvnWide)) {
                wideButtons(); // a game that started another way: the next frame has the stretched picture
                if (Sprite_Button.prototype.__agvnWide) return;
            }
            if (isMinor(e)) {
                console.warn('[AGVN] skipped game error: ' + e.message);
                if (!isMz && typeof this.requestUpdate === 'function') this.requestUpdate();
                return;
            }
            // MZ throws ["LoadError", url, retry] for a file it lacks, which read "LoadError,img/...,() => ...": as MV
            if (Array.isArray(e) && e[0] === 'LoadError') keepFatal('Failed to load: ' + e[1]);
            else keepFatal((e && e.name ? e.name + ': ' : '') + (e && e.message ? e.message : String(e)), began(e));
            return original.apply(this, arguments);
        };
        var G = window.Graphics;
        if (G && typeof G.printLoadingError === 'function') { // RPG Maker MV: a picture or data file that is missing
            var printLoadingError = G.printLoadingError;
            G.printLoadingError = function (url) {
                keepFatal('Failed to load: ' + url);
                return printLoadingError.apply(this, arguments);
            };
        }
        // 22: every error the engine prints is one it stopped for (MV: name, message; MZ: and the error). catchException
        // above keeps the ones a scene's update threw; SceneManager.onError (window's "error": a timer's or a
        // listener's error, and in MZ a promise nobody caught, onReject) only prints, so the game stopped after its
        // first scene and "Tự sửa lỗi" had nothing. The first error kept stays (keepFatal): none is told twice
        if (G && typeof G.printError === 'function') {
            var printError = G.printError;
            G.printError = function (name, message) {
                keepFatal((name ? name + ': ' : '') + message);
                return printError.apply(this, arguments);
            };
        }
        // 5: Retry erases the engine's message (MV: eraseLoadingError, which leaves a script's error; MZ: eraseError)
        ['eraseLoadingError', 'eraseError'].forEach(function (name) {
            var erase = G && G[name];
            if (typeof erase === 'function') G[name] = function () {
                if (!this._errorShowed) window.__agvnFatal = '';
                return erase.apply(this, arguments);
            };
        });
        if (AM) {
            if (typeof AM.checkErrors === 'function') AM.checkErrors = function () {};
            if (typeof AM.checkWebAudioError === 'function') AM.checkWebAudioError = function () {};
        }
        return true;
    }

    // --- 7: "Toàn màn hình cho mọi game" (the app sets __agvnStretch first): the game's canvas, video and error box
    // stretched over the whole page instead of centred with bars, and a touch mapped back on each axis on its own.
    // MV and MZ both size them in Graphics._centerElement and read touches through pageToCanvasX/Y.
    function stretch(G) {
        if (!G || G.__agvnStretched || typeof G._centerElement !== 'function') return;
        G.__agvnStretched = true;
        var center = G._centerElement;
        G._centerElement = function (element) {
            center.apply(this, arguments);
            if (!element || !element.style) return;
            element.style.margin = '0';
            element.style.width = window.innerWidth + 'px';
            element.style.height = window.innerHeight + 'px';
        };
        var axis = function (page, start, size, game) {
            return size > 0 ? Math.round((page - start) * game / size) : 0;
        };
        G.pageToCanvasX = function (x) {
            var c = this._canvas;
            return c ? axis(x, c.getBoundingClientRect().left + window.pageXOffset, c.clientWidth, this._width) : 0;
        };
        G.pageToCanvasY = function (y) {
            var c = this._canvas;
            return c ? axis(y, c.getBoundingClientRect().top + window.pageYOffset, c.clientHeight, this._height) : 0;
        };
        if (G._canvas && typeof G._updateAllElements === 'function') G._updateAllElements();
    }

    // --- 9: MZ cuts its touch buttons (Menu, Cancel, page up/down, shown with Touch UI, on by default) from
    // img/system/ButtonSet, 11 cells of 48 px wide, and stops the game when the picture is narrower ("Probably MV image
    // is used"). A missing or unreadable one is served as a 1 px empty picture (AgvnHtmlStandIn), so that game stopped
    // where a PC says "Failed to load" (19/10/2026). A narrower one is stretched to the size instead: buttons from the
    // empty picture are clear, and the app tells the player which file it could not read. Only the engine's own check
    // is replaced; MV has none.
    function wideButtons() {
        var p = window.Sprite_Button && Sprite_Button.prototype;
        if (!p || p.__agvnWide || typeof p.checkBitmap !== 'function' || !/too small/.test(String(p.checkBitmap))) return;
        p.__agvnWide = true;
        var wide = null;
        p.checkBitmap = function () {
            var b = this.bitmap, w = this.blockWidth() * 11, h = this.blockHeight() * 2;
            if (!b || !b.isReady() || b.width >= w || !(b.width > 0 && b.height > 0)) return;
            if (!wide || wide.__agvnFrom !== b) { // every button shares the one ButtonSet, so one stretched copy
                wide = new Bitmap(w, h);
                wide.blt(b, 0, 0, b.width, b.height, 0, 0, w, h);
                wide.__agvnFrom = b;
            }
            this.bitmap = wide;
        };
    }

    // --- 10: MV and MZ take every touch on the page (TouchInput._onTouchStart, on document) and cancel one inside the
    // game's picture (preventDefault), so the browser gave a box a plugin put over the game no focus and its OK button
    // no click (20/10/2026). A touch on such an element is the page's now, as a mouse click is on a PC. The engine binds
    // its handler as it starts (SceneManager.run): it is wrapped once rpg_core / rmmz_core has run, and again just
    // before, should a plugin have replaced it. One bound before this file got to it finds such a touch outside the
    // game's picture instead (formsLate). Touchend and mousedown cancel nothing, so they are left as they are.
    var FIELD = /^(INPUT|TEXTAREA|SELECT|OPTION|BUTTON|LABEL)$/, formsLate = null;

    function onField(event) {
        for (var n = event && event.target; n && n.nodeType === 1; n = n.parentNode) { // a <span> in a <button> too
            if (FIELD.test(String(n.tagName).toUpperCase()) || n.isContentEditable) return true;
        }
        return false;
    }

    function formTaps() {
        var T = window.TouchInput;
        if (!T || typeof T._onTouchStart !== 'function') return false;
        if (formsLate === null && (formsLate = typeof T._screenPressed === 'boolean')) lateForms(); // clear() has run
        var start = T._onTouchStart;
        if (start.__agvnField) return true;
        T._onTouchStart = function (event) { // a field's touch: the browser gives it the focus, the keyboard or the click
            if (!onField(event)) return start.apply(this, arguments);
        };
        T._onTouchStart.__agvnField = true;
        return true;
    }

    function lateForms() {
        var G = window.Graphics, during = null;
        if (!G || typeof G.isInsideCanvas !== 'function') return;
        var inside = G.isInsideCanvas;
        G.isInsideCanvas = function () { return during ? false : inside.apply(this, arguments); };
        window.addEventListener('touchstart', function (ev) {
            during = onField(ev) ? ev : null;
            if (during) setTimeout(function () { during = null; }, 0); // also when a listener stopped it on the way
        }, true);
        window.addEventListener('touchstart', function () { during = null; }, false);
        console.warn('[AGVN] the game took touches before html-compat.js: fields kept through isInsideCanvas');
    }

    // A text box a plugin places by the game's scale but sizes in fixed px covers its OK button once the game is
    // shrunk to fit the phone (scale ~0.5). It is narrowed to end before a button on its right, from where the two
    // are on the screen, so it is never shrunk twice; a button elsewhere, or one the plugin keeps covering, is put in
    // front of it. Only on a shrunk game, only a box over a button of its own form, never a button's size.
    function isText(n) {
        var tag = n && n.tagName ? String(n.tagName).toUpperCase() : '';
        return tag === 'TEXTAREA' || tag === 'SELECT'
            || tag === 'INPUT' && /^(text|search|tel|url|email|password|number)$/i.test(n.type || 'text');
    }

    function fitField(f) {
        var G = window.Graphics, box = f.form || f.parentNode;
        if (!G || !(G._realScale < 0.95) || !box || !box.querySelectorAll || !f.getBoundingClientRect) return;
        var all = box.querySelectorAll('button, input');
        for (var i = 0; i < all.length; i++) {
            var b = all[i], tag = String(b.tagName).toUpperCase();
            if (b !== f && (tag === 'BUTTON' || /^(submit|button|reset|image)$/i.test(b.type))) unblock(f, b, G._realScale);
        }
    }

    function unblock(f, b, scale) {
        var r = f.getBoundingClientRect(), rb = b.getBoundingClientRect();
        if (!r.width || !rb.width || r.right <= rb.left || rb.right <= r.left || r.bottom <= rb.top || rb.bottom <= r.top) return;
        var css = function (e) { return window.getComputedStyle ? window.getComputedStyle(e) : {}; };
        var room = rb.left - r.left - 2, cf = css(f), note = '';
        if (room >= Math.max(24, 2 * r.height) && (f.__agvnFits = (f.__agvnFits || 0) + 1) <= 3) {
            var k = f.offsetWidth > 0 ? r.width / f.offsetWidth : 1, px = function (v) { return parseFloat(v) || 0; };
            var extra = cf.boxSizing === 'border-box' ? 0
                : px(cf.paddingLeft) + px(cf.paddingRight) + px(cf.borderLeftWidth) + px(cf.borderRightWidth);
            f.style.width = Math.floor(room / k - extra) + 'px';
            note = 'narrowed to end before its button';
        } else if (!b.__agvnFront) {
            b.__agvnFront = true;
            if ((css(b).position || 'static') === 'static') b.style.position = 'relative';
            b.style.zIndex = String((parseInt(cf.zIndex, 10) || 0) + 1);
            note = 'button put in front of it';
        }
        if (note && !f.__agvnNoted) console.log('[AGVN] text box over its button, ' + note + ' (game at '
            + (f.__agvnNoted = scale.toFixed(2)) + 'x)');
    }

    function fitSoon(f) { // once the plugin has placed it
        if (isText(f)) [60, 400].forEach(function (ms) { setTimeout(function () { fitField(f); }, ms); });
    }

    // a text the player sees, in the app's language (AgvnHtmlActivity sets __agvnText first); Vietnamese without it
    function said(key, vi) {
        var t = window.__agvnText;
        return t && typeof t[key] === 'string' && t[key] ? t[key] : vi;
    }

    function missingSaid(missing) {
        if (!missing.length) return '';
        var list = missing.join(', ');
        return ' · ' + said('missingModules', 'app chưa hỗ trợ mô-đun Node: %1$s').replace('%1$s', function () { return list; });
    }

    function keepFatal(text, since) {
        var missing = window.__agvnMissingModules || [];
        if (!window.__agvnFatal && window.__agvnPictures) __agvnPictures.stopped(String(text), since || Date.now()); // its way back
        if (!window.__agvnFatal) window.__agvnFatal = String(text).slice(0, 300) + missingSaid(missing);
    }

    // --- 5, as the scripts load: an error in a plugin's first lines keeps RPG Maker MZ from starting (main.js shows it
    // on its error screen, and the first scene never comes). The first one is kept with its file and line once that
    // screen shows. MV goes on after such an error, so there it is no stop.
    var loadError = '';
    // a promise the boot waited on that failed with no catch, as main.js's own loader (18): an error too, for 15 below
    window.addEventListener('unhandledrejection', function (ev) {
        var e = ev && ev.reason;
        if (loadError || !e) return;
        loadError = (e.name ? e.name + ': ' : '') + (e.message || String(e));
        console.error('[AGVN] lỗi khi nạp game (promise): ' + loadError);
    });
    window.addEventListener('error', function (ev) {
        if (loadError || !ev || !(ev.error || ev.message)) return;
        var e = ev.error;
        loadError = (e && e.name ? e.name + ': ' : '') + (e && e.message ? e.message : ev.message)
            + ' (' + String(ev.filename || '').split('/').pop() + ':' + (ev.lineno || '') + ')';
        // in logcat and the session's logs too: MZ's main.js shows it on the game screen only (26/10/2026)
        console.error('[AGVN] lỗi khi nạp script: ' + loadError + (e && e.stack ? '\n' + e.stack : ''));
    });
    /** What MZ's error screen (main.js's, or the engine's own) says now; '' when it says nothing. */
    function errorShown() {
        var printer = document.getElementById('errorPrinter');
        return printer ? String(printer.innerText || printer.textContent || '').replace(/\s+/g, ' ').trim() : '';
    }

    window.addEventListener('load', function () {
        setTimeout(function () { // main.js has had the load event by then
            var shown = errorShown();
            if (shown && !(window.SceneManager && SceneManager._scene)) keepFatal(loadError || shown);
        }, 0);
        // 15: MV goes on after an error in a script as it loads; when that error kept its first scene from coming, the
        // page stayed black with nothing said. Shown on its own error screen, and kept for "Tự sửa lỗi" (5). Only for
        // an error a script threw: a module the app has not is an empty object a plugin may never use, and its error
        // screen covered a game still loading (path/posix, 14/11/2026); that one is only told in the console
        setTimeout(function () {
            var missing = window.__agvnMissingModules || [];
            if (!window.SceneManager || SceneManager._scene || (!loadError && !missing.length)) return;
            var text = (loadError || said('noFirstScene', 'Game chưa vào được cảnh đầu')) + missingSaid(missing);
            console.error('[AGVN] game chưa vào cảnh đầu sau 15 giây: ' + text);
            if (!loadError) return;
            keepFatal(text);
            // MZ's main.js has shown it by now: the engine would make a second screen over it, and neither could be read
            if (!errorShown() && window.Graphics && typeof Graphics.printError === 'function')
                Graphics.printError(said('loadTitle', 'Lỗi khi nạp game'), text);
        }, 15000);
    });

    // --- 10: the engine's touch handler as soon as rpg_core / rmmz_core has run (a script's load passes document
    // first, before main.js hears of it), and a text box once it has the focus, or when the screen turns
    if (typeof document.addEventListener === 'function') {
        document.addEventListener('load', function scripts() {
            if (formTaps()) document.removeEventListener('load', scripts, true);
        }, true);
        document.addEventListener('load', function () { // 6: before the next script, which may be the first plugin
            filesForSaves(window.StorageManager);
            savesBeforeData(window.StorageManager);
        }, true);
        document.addEventListener('focusin', function (ev) { fitSoon(ev.target); }, true);
        window.addEventListener('resize', function () { fitSoon(document.activeElement); });
    }

    // --- 17: a plugin's "preload every picture of a folder", which lists the folder only on NW.js (Utils.isNwjs(), false
    // here, see 1) and then reads .length of the list it never made: SRD_PreloaderCore stopped the game at Scene_Boot
    // with "Cannot read properties of undefined (reading 'length')" at _.preloadImageFolder (0.1.93, 14/11/2026).
    // Preloading only spares a wait, so a folder whose preload fails is skipped, once said in the console, and its
    // pictures load when the game shows them, as on a phone build.
    function skipFailedPreloads() {
        var ns = window.SRD && window.SRD.PreloaderCore;
        if (!ns || ns.__agvnPreloads) return !!ns;
        ns.__agvnPreloads = true;
        Object.keys(ns).forEach(function (name) {
            var f = ns[name];
            if (typeof f !== 'function' || !/^preload\w*Folder$/i.test(name)) return;
            ns[name] = function (folder) {
                try {
                    return f.apply(this, arguments);
                } catch (e) {
                    console.warn('[AGVN] SRD_PreloaderCore: bỏ nạp trước thư mục ' + folder + ' (chỉ chạy trên NW.js): ' + e.message);
                    return undefined;
                }
            };
        });
        return true;
    }
    if (typeof document.addEventListener === 'function') {
        document.addEventListener('load', function preloads() {
            if (skipFailedPreloads()) document.removeEventListener('load', preloads, true);
        }, true);
    }

    // --- 12: WebGL refuses a picture wider or taller than MAX_TEXTURE_SIZE ("texImage2D: width or height out of
    // range"), and every sprite drawn from it then shows black. Cultivator (RPG Maker MV, Mali-G610) showed its map's
    // events as black squares so (22/10/2026); on a PC the same picture fits. The picture goes up as a copy shrunk to
    // fit: the engine's texture coordinates are fractions of the picture, so each sprite still finds its part, only
    // less sharp. A later upload of the same picture into it (texSubImage2D at 0,0) is shrunk the same way.
    function fitTextures(proto) {
        if (!proto || proto.__agvnFit || typeof proto.texImage2D !== 'function') return;
        proto.__agvnFit = true;
        var image = proto.texImage2D, sub = proto.texSubImage2D;
        function fitted(gl, source) {
            if (!source || typeof source !== 'object' || source.data !== undefined) return source; // not ImageData
            var w = source.videoWidth || source.naturalWidth || source.width;
            var h = source.videoHeight || source.naturalHeight || source.height;
            if (!gl.__agvnMax) gl.__agvnMax = gl.getParameter(gl.MAX_TEXTURE_SIZE) || 4096;
            // after the browser took the WebGL context away for good (html-recover.js): less for the GPU to hold
            var max = window.__agvnTextureCap ? Math.min(gl.__agvnMax, window.__agvnTextureCap) : gl.__agvnMax;
            if (!(w > max || h > max)) return source;
            var scale = Math.min(max / w, max / h), copy = document.createElement('canvas');
            copy.width = Math.max(1, Math.floor(w * scale));
            copy.height = Math.max(1, Math.floor(h * scale));
            copy.getContext('2d').drawImage(source, 0, 0, copy.width, copy.height);
            if (!source.__agvnFitSaid) {
                source.__agvnFitSaid = true;
                console.warn('AGVN: ' + String(source.src || source.currentSrc || 'canvas').split('/').pop() + ' '
                    + w + 'x' + h + ' larger than the GPU takes (' + max + '), drawn at ' + copy.width + 'x'
                    + copy.height);
            }
            return copy;
        }
        proto.texImage2D = function () {
            var a = Array.prototype.slice.call(arguments);
            if (a.length === 6) a[5] = fitted(this, a[5]);
            return upload(this, image, a, 5);
        };
        if (typeof sub === 'function') proto.texSubImage2D = function () {
            var a = Array.prototype.slice.call(arguments);
            if (a.length === 7 && a[2] === 0 && a[3] === 0) a[6] = fitted(this, a[6]);
            return upload(this, sub, a, 6);
        };
    }

    // --- 23: a video drawn into WebGL (PIXI.Texture.fromVideo, MZ's VideoTexture, three.js) stopped the game with
    // "SecurityError: ... texImage2D ... The video element contains cross-origin data": WebView takes a video the app
    // serves (shouldInterceptRequest) for another origin's, though it is the page's own, also with crossorigin set
    // (RPG Maker MV 1.6.1 with PKD_VPlayer, WebView 158, 05/12/2026: sound and a black screen, then the error). A
    // file read by XHR is the page's own, so when an upload is refused the video is read again that way and played
    // from a blob: URL, at the same place; nothing of it is drawn meanwhile. A video of another site stays refused.
    var clearPixel = null;
    function upload(gl, fn, a, at) {
        var v = a.length === at + 1 ? a[at] : null;
        if (!v || typeof v !== 'object' || v.videoWidth === undefined || typeof v.play !== 'function') return fn.apply(gl, a);
        if (v.__agvnBlob === 1) return blank(gl, fn, a, at); // being read again
        try {
            return fn.apply(gl, a);
        } catch (e) {
            if (!e || e.name !== 'SecurityError' || v.__agvnBlob || !ownVideo(v)) throw e;
            viaBlob(v);
            return blank(gl, fn, a, at);
        }
    }
    function blank(gl, fn, a, at) { // a new texture gets one clear pixel, so nothing black is drawn; a part is left
        if (at !== 5 || typeof document.createElement !== 'function') return;
        if (!clearPixel) { clearPixel = document.createElement('canvas'); clearPixel.width = clearPixel.height = 1; }
        a[5] = clearPixel;
        try { fn.apply(gl, a); } catch (e) { /* the video's own upload follows */ }
    }
    function ownVideo(v) {
        var url = String(v.currentSrc || v.src || '');
        return url.indexOf(location.origin + '/') === 0;
    }
    function viaBlob(v) {
        var url = String(v.currentSrc || v.src), name = url.split('/').pop();
        var at = v.currentTime || 0, playing = !v.paused && !v.ended, xhr = new XMLHttpRequest();
        v.__agvnBlob = 1;
        console.warn('AGVN: video ' + name + ' refused by WebGL as another site\'s, read again as the page\'s own');
        function failed() { v.__agvnBlob = 2; console.error('AGVN: video ' + name + ' could not be read again'); }
        xhr.open('GET', url);
        xhr.responseType = 'blob';
        xhr.onerror = failed;
        xhr.onload = function () {
            if (xhr.status >= 400 || !xhr.response) return failed();
            var blobUrl = URL.createObjectURL(xhr.response);
            function ready() {
                v.removeEventListener('loadeddata', ready);
                v.__agvnBlob = 3;
                try { if (at > 0) v.currentTime = at; } catch (e) { /* from its start */ }
                if (playing) { var p = v.play(); if (p && p.catch) p.catch(function () {}); }
                v.addEventListener('emptied', function gone() { // another file, or let go: the copy is freed
                    v.removeEventListener('emptied', gone);
                    v.__agvnBlob = 0;
                    URL.revokeObjectURL(blobUrl);
                });
            }
            v.addEventListener('loadeddata', ready);
            v.src = blobUrl;
            if (typeof v.load === 'function') v.load();
        };
        xhr.send();
    }
    fitTextures(window.WebGLRenderingContext && window.WebGLRenderingContext.prototype);
    fitTextures(window.WebGL2RenderingContext && window.WebGL2RenderingContext.prototype);

    // 16. a data file not loaded, or JSON that does not parse: once each in the session log (at most 20 lines)
    (function () {
        var seen = {}, told = 0;
        function tell(what) {
            if (seen[what] || told >= 20) return;
            seen[what] = true;
            told++;
            console.warn('AGVN: ' + what);
        }
        var proto = typeof XMLHttpRequest === 'function' ? XMLHttpRequest.prototype : null;
        if (proto && proto.open && proto.send && proto.addEventListener) {
            var open = proto.open, send = proto.send;
            proto.open = function (method, url) { this.__agvnUrl = String(url); return open.apply(this, arguments); };
            proto.send = function () {
                var xhr = this;
                if (!xhr.__agvnQuiet && /\.json([?#]|$)/i.test(xhr.__agvnUrl || '')) xhr.addEventListener('loadend', function () {
                    if (xhr.status === 0 || xhr.status >= 400)
                        tell('data file not loaded (' + (xhr.status || 'no answer') + '): ' + xhr.__agvnUrl);
                });
                return send.apply(this, arguments);
            };
        }
        var parse = JSON.parse;
        JSON.parse = function () {
            try {
                return parse.apply(JSON, arguments);
            } catch (e) {
                tell('JSON.parse: ' + e.message + ' in "' + String(arguments[0]).slice(0, 60).replace(/\s+/g, ' ') + '"');
                throw e;
            }
        };
    })();

    var tries = 0;
    var timer = setInterval(function () { if (patch() || ++tries > 2000) clearInterval(timer); }, 30);
    window.addEventListener('load', patch, true);
})();
