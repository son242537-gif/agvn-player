/* AGVN Player - a script written with import and export as one that Node's require can run. Copyright (c) 2026 agvn.io -
 * MIT License. For the main script of an Electron game (html-electron-main.js): a page loads modules only from web
 * addresses, and import {app} from 'electron' names none. window.__agvnEsm(code) gives the script to run in the place of
 * {code}, line by line the same:
 *  - each import becomes a require, each export a property of exports that reads the script's own name;
 *  - import(x) gives what require(x) does, in a promise; import.meta.url is the file's address (__agvnUrl);
 *  - with an await outside a function the script goes on by itself, and what asked for it does not wait.
 * It reads the text, not the grammar: a line that looks like an import inside a string is changed too.
 */
(function () {
    'use strict';
    var IMPORT = /(^|[;\n}])([ \t]*)import(?:\s*([\w$*{][^'"();]*?)\s*from)?\s*(["'])([^'"\n]+)\4/g;
    var AGAIN = /(^|[;\n}])([ \t]*)export\s*(\*(?:\s*as\s+[\w$]+)?|\{[^}]*\})\s*from\s*(["'])([^'"\n]+)\4/g;
    var LIST = /(^|[;\n}])([ \t]*)export\s*\{([^}]*)\}/g;
    var NAMED = /(^|[;\n}])([ \t]*)export\s+((?:default\s+)?(?:const|let|var|class|(?:async\s+)?function\s*\*?)\s+([\w$]+))/g;
    var DEFAULT = /(^|[;\n}])([ \t]*)export\s+default\b/g;
    // what the script gets on its first line: a whole module, and the default one of a script that has no such thing
    var HEAD = "function __agvnAll(m) { return m && m.__agvnEsm ? m : Object.create(Object(m), {'default': {value: m}}); }"
        + 'function __agvnImport(n) { return Promise.resolve().then(function () { return __agvnAll(require(n)); }); }';

    function names(list) { // "a as b, c": pairs of names
        return list.split(',').map(function (n) { return n.trim().split(/\s+as\s+/); }).filter(function (n) { return n[0]; });
    }

    function own(name, value) {
        return 'Object.defineProperty(exports, ' + JSON.stringify(name.replace(/^["']|["']$/g, ''))
            + ', {enumerable: true, configurable: true, get: function () { return ' + value + '; }});';
    }

    window.__agvnEsm = function (code) {
        var count = 0, head = '', esm = false;

        function named(text, start, space, what, quote, from) {
            var m = '__agvn' + count++, parts = what ? /^([\w$]+)?\s*,?\s*(?:\*\s*as\s+([\w$]+)|\{([\s\S]*)\})?$/.exec(what) : [];
            if (!parts) return text;
            esm = true;
            return start + space + 'const ' + m + ' = require(' + quote + from + quote + ')'
                + (parts[1] ? ', ' + parts[1] + ' = __agvnAll(' + m + ')["default"]' : '')
                + (parts[2] ? ', ' + parts[2] + ' = __agvnAll(' + m + ')' : '')
                + (parts[3] ? ', {' + names(parts[3]).map(function (n) { return n.join(': '); }).join(', ') + '} = ' + m : '')
                + text.replace(/[^\n]/g, ''); // its lines
        }

        function again(text, start, space, what, quote, from) {
            var m = '__agvn' + count++, as = /^\*\s*as\s+(.*)$/.exec(what);
            esm = true;
            return start + space + 'const ' + m + ' = require(' + quote + from + quote + ');' + (as ? own(as[1], '__agvnAll(' + m + ')')
                : what === '*' ? 'Object.keys(' + m + ').forEach(function (k) { if (!(k in exports)) exports[k] = ' + m + '[k]; })'
                : names(what.slice(1, -1)).map(function (n) {
                    return own(n[1] || n[0], '__agvnAll(' + m + ')[' + JSON.stringify(n[0]) + ']');
                }).join('')) + text.replace(/[^\n]/g, '');
        }

        code = code.replace(/^#!.*/, '').replace(IMPORT, named).replace(AGAIN, again).replace(LIST, function (text, start, space, list) {
            esm = true;
            head += names(list).map(function (n) { return own(n[1] || n[0], n[0]); }).join('');
            return start + space + text.replace(/[^\n]/g, '') + ';';
        }).replace(NAMED, function (text, start, space, what, name) {
            esm = true;
            var whole = /^default\s+/.test(what);
            head += own(whole ? 'default' : name, name);
            return start + space + what.replace(/^default\s+/, '');
        }).replace(DEFAULT, function (text, start, space) {
            esm = true;
            return start + space + 'exports["default"] =';
        }).replace(/\bimport\s*\(/g, '__agvnImport(').replace(/\bimport\.meta\.(url|dirname|filename)\b/g, function (text, what) {
            esm = true;
            return what === 'url' ? '__agvnUrl' : '__' + what;
        });
        if (!esm) return HEAD + code;
        head = HEAD + 'Object.defineProperty(exports, "__agvnEsm", {value: true});' + head;
        // a block, for a script with a __dirname of its own; an await of the script itself needs a function that may wait
        try {
            new Function('exports', 'require', 'module', '__filename', '__dirname', '__agvnUrl', '{' + head + code + '\n}'); // eslint-disable-line no-new-func
            return '{' + head + code + '\n}';
        } catch (e) {
            return 'return (async function () {' + head + code + '\n})();';
        }
    };
})();
