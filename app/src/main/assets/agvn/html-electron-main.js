/* AGVN Player - runs the main script of an Electron game in its page, with the preload script it names. Copyright (c)
 * 2026 agvn.io - MIT License. Only for a game whose player turned it on (AgvnHtmlMainPart: window.__agvnMain is where the
 * script is); after html-compat.js, before the game's own scripts. A game that keeps its data and its saves in that
 * script (ipcMain.handle) and hands them to the page in the preload script (contextBridge) died at its first call.
 *  - The game's folder is /__agvn/pc, its app.asar a folder in it (AgvnElectronFiles); the Windows user folder is '/', so
 *    app.getPath('userData') is /AppData/Roaming/<name>. fs reads and writes both as any other file (html-compat.js).
 *  - ipcRenderer and ipcMain, webContents.send and ipcRenderer.on reach each other, with copies of what is sent, as
 *    between two programs. There is one window, the page itself: new BrowserWindow gives it, its load is the page's.
 *  - The rest of Electron can be called and does nothing (html-electron-side.js).
 *  - The preload script has to run before the page's first script. The main script is run at once, and what it waits for
 *    here is there in the same turn; when it waits longer (the network, a timer), the preload named in its text is run.
 *  - A page the game goes to next runs the main script anew: what it keeps has to be in a file.
 */
(function () {
    'use strict';
    var at = window.__agvnMain, page = window.__agvnModules && window.__agvnModules.electron, tools = window.__agvnSide;
    if (!at || !page || !tools || window.top !== window) return;
    var fs = window.require('fs'), path = window.require('path'), live = tools.live, stub = tools.stub, noop = function () {};
    var remote = page.remote, app = remote.app, win = remote.getCurrentWindow(), contents = win.webContents;
    var ipcRenderer = page.ipcRenderer, exe = '/__agvn/pc' + window.process.execPath, dir = path.dirname(at);
    var appDir = /^.*?\/resources\/app(\.asar)?/i.exec(at)[0];
    var info = {}, handlers = {}, waiting = {}, over = '', opened = false, preloaded = {}, text = '';
    try { info = JSON.parse(fs.readFileSync(appDir + '/package.json', 'utf8')); } catch (e) { /* its defaults then */ }

    function rest(args, from) { return Array.prototype.slice.call(args, from); }

    function copy(v) { try { return window.structuredClone(v); } catch (e) { return v; } }

    function soon(f) { Promise.resolve().then(f); }

    function wake(ch) {
        var all = waiting[ch] || [];
        delete waiting[ch];
        all.forEach(function (go) { go(); });
    }

    /** No channel is waited for any more; {why}: the main script failed, and the page gets no answer, as without it. */
    function end(why) {
        if (why) console.error('[AGVN] phần chính của game không chạy được: ' + why);
        if (why && window.AgvnMainPart) window.AgvnMainPart.failed(String(why).slice(0, 300));
        over = over || (why ? 'failed' : 'up');
        Object.keys(waiting).forEach(wake);
    }

    // --- messages between the page and the main script
    var ipcMain = live({
        handle: function (ch, f) {
            if (handlers[ch]) throw new Error("Attempted to register a second handler for '" + ch + "'");
            handlers[ch] = f;
            wake(ch);
        },
        handleOnce: function (ch, f) {
            ipcMain.handle(ch, function () { delete handlers[ch]; return f.apply(null, arguments); });
        },
        removeHandler: function (ch) { delete handlers[ch]; }
    });

    function event() {
        return { sender: contents, senderFrame: contents, processId: 1, frameId: 1, returnValue: undefined,
            reply: function () { contents.send.apply(contents, arguments); }, preventDefault: noop };
    }

    live(ipcRenderer).invoke = function (ch) {
        var args = rest(arguments, 1).map(copy);
        return new Promise(function (done, wrong) {
            function no(e) { wrong(new Error("Error invoking remote method '" + ch + "': " + e)); }
            function go() {
                var f = handlers[ch];
                if (!f) return over === 'failed' ? done(undefined) : no(new Error("No handler registered for '" + ch + "'"));
                Promise.resolve().then(function () { return f.apply(null, [event()].concat(args)); })
                    .then(function (v) { done(copy(v)); }, no);
            }
            if (handlers[ch] || over) go(); else (waiting[ch] = waiting[ch] || []).push(go); // it may come yet
        });
    };
    ipcRenderer.send = ipcRenderer.postMessage = function (ch) {
        var args = [ch, event()].concat(rest(arguments, 1).map(copy));
        soon(function () { ipcMain.emit.apply(ipcMain, args); });
    };
    ipcRenderer.sendSync = function (ch) {
        var e = event();
        ipcMain.emit.apply(ipcMain, [ch, e].concat(rest(arguments, 1).map(copy)));
        return copy(e.returnValue);
    };
    live(contents).send = contents.postMessage = function (ch) {
        var args = [ch, { sender: ipcRenderer, senderId: 0, ports: [] }].concat(rest(arguments, 1).map(copy));
        soon(function () { ipcRenderer.emit.apply(ipcRenderer, args); });
    };
    contents.mainFrame = contents;
    contents.ipc = ipcMain;
    contents.session = stub('session');
    contents.isLoading = function () { return document.readyState !== 'complete'; };
    contents.insertCSS = function (css) {
        var style = document.createElement('style');
        style.textContent = css;
        (document.head || document.documentElement).appendChild(style);
        return Promise.resolve('');
    };

    // --- the window, and the app
    var loaded = new Promise(function (done) { window.addEventListener('load', function () { setTimeout(done, 0); }); });
    loaded.then(function () {
        [[contents, 'dom-ready'], [contents, 'did-finish-load'], [contents, 'did-stop-loading'], [win, 'ready-to-show'],
            [win, 'show'], [win, 'focus']].forEach(function (what) { what[0].emit(what[1], event()); });
    });
    live(win).loadFile = win.loadURL = contents.loadFile = contents.loadURL = function () { return loaded; };

    function BrowserWindow(options) { // two of them, a splash and the game, are the one there is
        var preload = options && options.webPreferences && options.webPreferences.preload, first = !opened;
        opened = true;
        if (first) app.emit('browser-window-created', event(), win);
        if (first) app.emit('web-contents-created', event(), contents);
        if (preload) runPreload(preload);
        return win;
    }
    BrowserWindow.getAllWindows = function () { return opened ? [win] : []; };
    BrowserWindow.getFocusedWindow = BrowserWindow.fromWebContents = BrowserWindow.fromId = function () { return win; };

    var paths = { home: '/', appData: '/AppData/Roaming', temp: '/AppData/Local/Temp', desktop: '/Desktop', documents: '/Documents',
        downloads: '/Downloads', music: '/Music', pictures: '/Pictures', videos: '/Videos', exe: exe, module: exe };
    live(app).getName = function () { return String(info.productName || info.name || 'Electron'); };
    app.name = app.getName();
    app.setName = function (name) { app.name = info.productName = name; };
    app.getVersion = function () { return String(info.version || '1.0.0'); };
    app.getAppPath = function () { return appDir; };
    app.setPath = function (name, p) { paths[name] = p; };
    app.getPath = function (name) {
        if (name === 'logs') return paths.logs || path.join(app.getPath('userData'), 'logs');
        if (name !== 'userData' && name !== 'sessionData') return paths[name] || '/';
        return paths[name] || path.join(paths.appData, app.getName());
    };
    app.requestSingleInstanceLock = app.hasSingleInstanceLock = function () { return true; };
    app.commandLine = { appendSwitch: noop, appendArgument: noop, removeSwitch: noop, hasSwitch: function () { return false; },
        getSwitchValue: function () { return ''; } };
    var isReady = false, tellReady, ready = new Promise(function (done) { tellReady = done; });
    app.isReady = function () { return isReady; };
    app.whenReady = function () { return ready; };
    app.quit = function () { ['before-quit', 'will-quit', 'quit'].forEach(function (name) { app.emit(name, event(), 0); }); };

    // --- the scripts
    var proc = tools.process(at, exe), all = function () { return [contents]; }, one = function () { return contents; };
    var mainSide = tools.side(stub('electron', { app: stub('app', app), BrowserWindow: stub('BrowserWindow', BrowserWindow),
        ipcMain: ipcMain, dialog: stub('dialog', remote.dialog), screen: stub('screen', remote.screen), shell: page.shell,
        clipboard: page.clipboard, webContents: { getAllWebContents: all, fromId: one, getFocusedWebContents: one } }), proc);
    var pageSide = tools.side(page, Object.assign(Object.create(proc), { type: 'renderer', contextIsolated: true }));
    remote.require = function (name) { return mainSide(name, dir); };
    remote.getGlobal = function (name) { return window[name]; };

    function runPreload(p) {
        p = path.resolve(p);
        if (!preloaded[p]) preloaded[p] = pageSide(p, path.dirname(p), true) || true;
    }

    /** The preload in the main script's text ("preload: path.join(__dirname, 'a.js')"), when no window came in time. */
    function named() {
        var m = /\bpreload\s*:\s*([^\n]*)/.exec(text), part, names = [], strings = /(["'`])([^"'`]*)\1/g;
        while (m && (part = strings.exec(m[1]))) {
            names.push(part[2]);
            if (/\.[cm]?js$/.test(part[2])) return path.join.apply(path, [dir].concat(names));
        }
        return '';
    }

    if (!fs.realpathSync) fs.realpathSync = path.resolve; // asked for by those who write a settings file
    try {
        text = fs.readFileSync(at, 'utf8');
        if (!mainSide(at, dir, true)) throw new Error(at);
        isReady = true;
        app.emit('will-finish-launching', event());
        app.emit('ready', event(), {});
        tellReady();
    } catch (e) {
        end(e);
    }
    (function later(turns) { // the page's first script comes after all that is done in this turn
        if (turns) return soon(function () { later(turns - 1); });
        if (!opened && named()) runPreload(named());
    })(500);
    setTimeout(end, 10000, ''); // a channel nobody has by now is one the game never had
})();
