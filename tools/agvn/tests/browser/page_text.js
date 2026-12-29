/* What "Chạy nhẹ" does to the text of a page, for app_server.js: AgvnHtmlFiles.inject, AgvnHtmlResponse.charset and
 * withCompat, AgvnHtmlViewport.screenWide, written again here. Copyright (c) 2026 agvn.io - MIT License. */

/** AgvnHtmlResponse.charset and named: what the answer names, null for nothing. */
function charsetOf(type, bytes) {
  try { new TextDecoder('utf-8', { fatal: true }).decode(bytes); return 'UTF-8'; } catch (e) { /* not UTF-8 */ }
  const m = /charset\s*=\s*["']?\s*([a-z0-9_.:-]+)/.exec(bytes.toString('latin1', 0, 4096).toLowerCase());
  return type !== 'text/html' || m && m[1] !== 'utf-8' && m[1] !== 'utf8' ? null : 'UTF-8';
}

/** AgvnHtmlFiles.inject: the app's script ({src}) in the head or before the first one, else after the doctype. */
function inject(html, src) {
  const tags = [...html.matchAll(/<!--[\s\S]*?-->|<!doctype[^>]*>|<head(?:\s[^>]*)?>|<script/gi)].filter(m => m[0][2] !== '-');
  const tag = tags.find(m => m[0][1] !== '!') || tags.pop();
  const at = tag ? tag.index + (/^<script/i.test(tag[0]) ? 0 : tag[0].length) : html.startsWith('\uFEFF') ? 1 : 0;
  return html.slice(0, at) + '<script src="' + src + '"></script>' + html.slice(at);
}

/** AgvnHtmlResponse.withCompat. */
function withCompat(bytes, charset, src) {
  const mark = bytes.toString('hex', 0, 2), as = mark === 'fffe' ? 'utf16le' : charset ? 'utf8' : 'latin1';
  if (mark === 'feff') return withCompat(Buffer.from(bytes).swap16(), charset, src).swap16();
  return Buffer.from(inject(bytes.toString(as), src), as);
}

/** AgvnHtmlViewport.screenWide, for an RPG Maker page. */
function screenWide(html) {
  const page = html.toString('latin1'), tags = [...page.matchAll(/<!--[\s\S]*?-->|<meta\b[^>]*>|<head(?:\s[^>]*)?>/gi)];
  const own = tags.find(m => /^<meta[\s\S]*name\s*=\s*["']?viewport/i.test(m[0])), head = tags.find(m => /^<head/i.test(m[0]));
  const content = own && /content\s*=\s*("[^"]*"|'[^']*')/i.exec(own[0]);
  if (own ? !content || /\b(?:width|initial-scale)\s*=/i.test(content[1]) : !head) return html;
  const at = own ? own.index + content.index + content[0].length - content[1].length + 1 : head.index + head[0].length;
  const line = !own ? '<meta name="viewport" content="width=device-width, user-scalable=no">'
    : content[1].length > 2 ? 'width=device-width, ' : 'width=device-width';
  return Buffer.from(page.slice(0, at) + line + page.slice(at), 'latin1');
}

module.exports = { charsetOf, screenWide, withCompat };
