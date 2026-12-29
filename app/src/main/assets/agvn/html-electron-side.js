/* AGVN Player - what the scripts of an Electron game that a page has not run before find of Node and of Electron.
 * Copyright (c) 2026 agvn.io - MIT License. For html-electron-main.js, which comes next: window.__agvnSide.
 *  - live(o): {o} with events that are heard, where html-electron.js has silent ones.
 *  - stub(name): all of Electron there is nothing of here (menu, tray, protocol...). It can be called, made with new, or
 *    asked for the next name, and does nothing; {own}: what there is of it.
 *  - process(at, exe): `process` as on Windows, whose user folder is '/': APPDATA is /AppData/Roaming.
 *  - side(electron, process): a require() that runs the game's own files for one of the two sides, the main script's or
 *    the preload's, each with modules of its own as on a PC. Node's own and Steam's are the page's.
 */
(function () {
    'use strict';
    if (!window.__agvnMain) return;
    var noop = function () {};
    var HERE = /^(@electron\/remote|(fs|path)\/\w+|assert|buffer|child_process|crypto|events|fs|os|path|stream|string_decoder|tty|url|util|worker_threads|zlib)$/;
    var NOT_HERE = /^(async_hooks|cluster|dgram|diagnostics_channel|dns|http2?|https|inspector|net|readline|repl|tls|v8|vm)(\/\w+)?$/;

    function live(o) {
        var e = new (window.require('events'))();
        ['on', 'once', 'addListener', 'prependListener', 'off', 'removeListener', 'removeAllListeners'].forEach(function (m) {
            o[m] = function () { e[m].apply(e, arguments); return o; };
        });
        ['emit', 'listeners', 'listenerCount'].forEach(function (m) { o[m] = function () { return e[m].apply(e, arguments); }; });
        return o;
    }

    function stub(name, own) {
        return new Proxy(own || function () {}, {
            get: function (t, k) {
                if (k in t) return t[k];
                if (typeof k !== 'string' || k === 'then' || k === 'toJSON' || k.slice(0, 2) === '__') return undefined;
                return t[k] = stub(name + '.' + k);
            },
            apply: function (t, self, args) {
                if (own) return own.apply(self, args);
                return /\.(create|from|build|get|default)\w*$/.test(name) ? stub(name + '()') : undefined;
            },
            construct: function (t, args) { return own ? Reflect.construct(own, args) : stub('new ' + name); }
        });
    }

    function process(at, exe) {
        var page = window.process, home = path().dirname(exe);
        return live({ platform: 'win32', arch: 'x64', type: 'browser', pid: 1, ppid: 0, title: '', argv: [exe], execArgv: [],
            execPath: exe, resourcesPath: home + '/resources', version: 'v20.18.0', release: { name: 'node' },
            versions: { node: '20.18.0', electron: '32.2.0', chrome: '128.0.0.0', v8: '12.8.0' }, mainModule: { filename: at },
            env: { APPDATA: '/AppData/Roaming', LOCALAPPDATA: '/AppData/Local', USERPROFILE: '/', HOME: '/',
                TEMP: '/AppData/Local/Temp', TMP: '/AppData/Local/Temp' },
            cwd: function () { return home; }, chdir: noop, exit: noop, kill: noop, umask: function () { return 18; },
            uptime: function () { return performance.now() / 1000; }, hrtime: hrtime, memoryUsage: page.memoryUsage,
            nextTick: page.nextTick, stdout: page.stdout, stderr: page.stderr });
    }

    function hrtime(from) {
        var t = performance.now(), s = Math.floor(t / 1000), n = Math.round(t % 1000 * 1e6);
        return !from ? [s, n] : n < from[1] ? [s - from[0] - 1, n + 1e9 - from[1]] : [s - from[0], n - from[1]];
    }

    function path() { return window.require('path'); }

    function side(electron, proc) {
        var own = { process: proc, modules: {}, code: window.__agvnEsm };
        /** {main}: the file that is to run, not one asked for: null when it is not there, or failed. */
        return function ask(name, dir, main) {
            name = String(name).replace(/^node:/, '');
            if (/^electron(\/\w+)?$/.test(name)) return electron;
            if (name === '@electron/remote/main' || NOT_HERE.test(name)) return stub(name);
            if (name === 'process') return proc;
            if (name === 'original-fs') return window.require('fs');
            if (name === 'module') return { builtinModules: [], createRequire: function (file) {
                var from = path().dirname(window.require('url').fileURLToPath(file));
                return function (n) { return ask(n, from); };
            } };
            if (name === 'perf_hooks') return { performance: window.performance };
            if (name === 'timers') return window;
            var steam = (window.__agvnSteamModules || {})[name.split('/').pop().replace(/\.(js|node)$/, '')];
            var file = steam || HERE.test(name) ? null : window.__agvnNodeFiles(name, dir, ask, own);
            return file ? file.exports : main ? null : window.require(name, dir);
        };
    }

    window.__agvnSide = { live: live, stub: stub, process: process, side: side };
})();
