/* Checks the page AgvnHtmlPages answers with for a folder asked for without its "/" ("/command-select"): it goes to the
 * folder's own address, keeps "?…" and "#…", and leaves nothing to come back to.
 * Copyright (c) 2026 agvn.io - MIT License. */
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path');
const dir = path.join(__dirname, '..', '..', '..', 'app', 'src', 'main', 'java', 'com', 'winlator', 'cmod', 'agvn');
const java = fs.readFileSync(path.join(dir, 'AgvnHtmlPages.java'), 'utf8');

const literal = /String TO_FOLDER = ((?:"(?:[^"\\]|\\.)*"[\s+]*)+);/.exec(java);
assert(literal, 'TO_FOLDER not found in AgvnHtmlPages.java');
const page = literal[1].match(/"(?:[^"\\]|\\.)*"/g).map((s) => JSON.parse(s)).join('');
assert(page.startsWith('<!DOCTYPE html>'), page);
const script = /<script>([\s\S]*)<\/script>/.exec(page)[1];

function goes(from) { // where the page sends the window; location.href = or assign() would leave it in the history
  const to = [];
  vm.runInNewContext(script, { URL, location: { href: from, replace: (url) => to.push(url) } });
  assert.strictEqual(to.length, 1, 'location.replace called once');
  return to[0];
}

const host = 'https://a1b2.agvn.game';
assert.strictEqual(goes(host + '/command-select'), host + '/command-select/');
assert.strictEqual(goes(host + '/a/b?go=title&x=1/2#top'), host + '/a/b/?go=title&x=1/2#top');
assert.strictEqual(goes(host + '/Ch%C6%B0%C6%A1ng%201'), host + '/Ch%C6%B0%C6%A1ng%201/', 'its escapes stay');
assert.strictEqual(goes(host + '//x'), host + '//x/', 'on the same host, not on one named x');
console.log('html_pages_sim: ok');
