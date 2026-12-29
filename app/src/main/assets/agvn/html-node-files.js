/* AGVN Player - require() of a file the game itself ships, for a page game written for NW.js or Electron. Copyright (c)
 * 2026 agvn.io - MIT License. Loaded before html-compat.js, whose require asks here for a name the app has no stand-in
 * for; null keeps that name's empty object.
 * A plugin that did require('./js/libs/x') for its own script, or require('./data/x.json') for its own list, got an empty
 * object: what it does was gone, or the game stopped at the first call. An Electron page that begins with
 * window.$ = require('./libs/jquery.min.js') had no jQuery at all.
 *  - A name with "./", "../" or "/" is a file of the game folder ('/'): from the folder of the file that asks, and for
 *    the page's scripts from the page's folder, then the game folder. Any other name is a package the game has in a
 *    node_modules folder. As Node looks: the name itself, with .js, with .json, then a folder's package.json or index.
 *  - Only .js, .cjs and .json. A native module (.node) cannot run on a phone: still an empty object.
 *  - The script runs once, in a function with exports, require, module, __filename and __dirname, as Node runs it. The
 *    page itself gets no `module` or `exports`: many scripts take a page that has them for Node.
 *  - A file that fails as it loads gives an empty object, as before, and the console names the file and its error.
 */
(function () {
    'use strict';
    if (window.__agvnNodeFiles) return;
    var fs, path;
    var modules = {}; // by path; also one that still runs (two files that require each other); null for one that failed
    var found = {};   // by the folder and the name asked: the path, '' for none. A look is a request to the app

    function is(p, kind) {
        var s = fs.statSync(p, { throwIfNoEntry: false }); // says nothing of a missing one, neither here nor to the app
        return !!s && s[kind]();
    }

    /** {p} as a file's name, with or without its ending; '' when there is none. */
    function asFile(p) {
        var tries = (/\.(c?js|json)$/i.test(p) ? [p] : []).concat(p + '.js', p + '.json');
        for (var i = 0; i < tries.length; i++) if (is(tries[i], 'isFile')) return tries[i];
        return '';
    }

    function asFileOrFolder(p) {
        var file = asFile(p), main;
        if (file || !is(p, 'isDirectory')) return file;
        if (is(p + '/package.json', 'isFile')) {
            try { main = JSON.parse(text(p + '/package.json')).main; } catch (e) { /* its index then */ }
        }
        if (main) file = asFile(main = path.join(p, String(main))) || asFile(path.join(main, 'index'));
        return file || asFile(path.join(p, 'index'));
    }

    /** The path of the file that {name}, asked for by a file in {dir} ('' for a page's script), stands for, or ''. */
    function find(name, dir) {
        var at = dir || path.dirname(decodeURIComponent(location.pathname)), file;
        if (/^(\/|\.\.?(\/|$))/.test(name))
            return asFileOrFolder(path.resolve(at, name)) || (dir ? '' : asFileOrFolder(path.resolve('/', name)));
        for (;; at = path.dirname(at)) {
            var packages = path.join(at, 'node_modules');
            if (!(packages in found)) found[packages] = is(packages, 'isDirectory');
            if (found[packages] && (file = asFileOrFolder(path.join(packages, name)))) return file;
            if (at === '/') return '';
        }
    }

    function text(p) { return fs.readFileSync(p, 'utf8').replace(/^\uFEFF/, ''); }

    function run(mod, require) {
        var p = mod.filename, dir = path.dirname(p), code = text(p);
        if (/\.json$/i.test(p)) return void (mod.exports = JSON.parse(code));
        // the wrapper is on the file's first line and names the file, so an error tells its own line; `global` comes
        // from outside, where a script may have a `const global` of its own
        var wrapped = (0, eval)('(function (global) { return function (exports, require, module, __filename, __dirname) {'
            + code.replace(/^#!.*/, '') + '\n}; })\n//# sourceURL=' + encodeURI(location.origin + p));
        wrapped(window).call(mod.exports, mod.exports, function (name) { return require(name, dir); }, mod, p, dir);
    }

    /**
     * The module of the game's file that require({name}) means, asked for by a file in {dir} ('' for the page's own
     * scripts): its exports are the answer. Null: the game has no such file, or it failed. {require}: html-compat.js's.
     */
    window.__agvnNodeFiles = function (name, dir, require) {
        var key = dir + '\n' + (name = name.replace(/\\/g, '/')), p;
        try {
            fs = require('fs');
            path = require('path');
            p = key in found ? found[key] : found[key] = find(name, dir);
            if (!p || p in modules) return p ? modules[p] : null;
            var mod = modules[p] = { id: p, filename: p, loaded: false, exports: {}, parent: window.process.mainModule };
            run(mod, require);
            mod.loaded = true;
            return mod;
        } catch (e) {
            if (!p) return null;
            console.error('[AGVN] lỗi khi nạp ' + p + ' (require("' + name + '")): ' + (e && e.stack || e));
            return modules[p] = null;
        }
    };
})();
