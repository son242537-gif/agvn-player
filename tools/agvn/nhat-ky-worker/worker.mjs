/* AGVN Player: trạm nhận nhật ký. Copyright (c) 2026 agvn.io - MIT License.
 *
 * A Cloudflare Worker at nhat-ky.agvn.io. The app posts the log zip a player chose to send ("Gửi cho AGVN"); this
 * passes it on to one Discord channel through a webhook kept here as the secret DISCORD_WEBHOOK. The webhook is never
 * in the APK: anyone holding it can flood the channel or delete the webhook. Nothing is stored here.
 *
 * Request: POST /, body = the zip, headers X-AGVN-Game, X-AGVN-App, X-AGVN-Device, X-AGVN-Note and X-AGVN-Summary
 * (each UTF-8, percent-encoded; apps before the code of a log send no summary). Answers 200 "ok <code>": the code is in
 * the channel's message too, the player gives it to support and support searches the channel for it. Those older apps
 * read the status alone. Or 4xx/5xx with a short reason.
 */
export const MAX_BYTES = 9 * 1024 * 1024; // Discord takes files up to 10 MB
const MESSAGE_CHARS = 2000; // and a message of up to this many characters
// Logs an hour. From one address: the phones of one mobile network or one home can share it, so a few players' logs must
// fit in. From everyone together: a flood from many addresses must not fill the channel.
export const PER_HOUR = 30, ALL_PER_HOUR = 200;

export default {
  async fetch(request, env) {
    return handle(request, env, { fetch: (url, init) => fetch(url, init), cache: caches.default, now: Date.now() });
  },
};

function text(status, body) {
  return new Response(body, { status, headers: { 'content-type': 'text/plain; charset=utf-8' } });
}

function decoded(value) {
  try {
    return decodeURIComponent(value || '');
  } catch (e) {
    return value; // not percent-encoded: taken as it is
  }
}

function tidy(s, max) {
  s = s.replace(/[\u0000-\u001f\u007f]+/g, ' ').replace(/[`@]/g, "'").trim();
  return s.length > max ? s.slice(0, max) + '…' : s;
}

/** A header's text for the Discord message: decoded, one line, no mentions or code marks, at most max characters. */
export function clean(value, max) {
  return tidy(decoded(value), max);
}

/** As clean, for the summary: its lines stay lines, as many as fit whole into max characters. */
export function cleanLines(value, max) {
  let all = '';
  for (const line of decoded(value).split('\n')) {
    const s = tidy(line, 300);
    if (!s) continue;
    if (all.length + s.length + 1 > max) break;
    all += (all ? '\n' : '') + s;
  }
  return all;
}

// no letter or digit that reads as another (0 O, 1 I L), and no vowel, so that it spells no word
const CODE = '23456789BCDFGHJKMNPQRSTVWXYZ';

/** The code of a log: six characters, one of 480 million. */
export function newCode() {
  return Array.from(crypto.getRandomValues(new Uint8Array(6)), b => CODE[b % CODE.length]).join('');
}

/**
 * True while fewer than max logs came this hour from who (an address, or 'all'); a cache that fails lets the log
 * through. The count is kept in Cloudflare's cache under an address of this site (origin), which no browser can read:
 * every request to the site comes here first. Each data centre has a cache of its own, so players far apart are counted
 * apart.
 */
export async function allow(cache, origin, who, max, now) {
  try {
    const key = origin + '/__rate/' + encodeURIComponent(who) + '/' + Math.floor(now / 3600000);
    const hit = await cache.match(key);
    const count = hit ? Number(await hit.text()) || 0 : 0;
    if (count >= max) return false;
    await cache.put(key, new Response(String(count + 1), { headers: { 'cache-control': 'max-age=3600' } }));
  } catch (e) {
    // no cache here (a preview, workers.dev): not a reason to lose a player's log
  }
  return true;
}

export function fileName(game, now) {
  const safe = (game || 'game').normalize('NFKD').replace(/[^A-Za-z0-9]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 40);
  const at = new Date(now).toISOString().replace(/[-:]/g, '').slice(0, 15);
  return 'AGVN-nhat-ky-' + (safe || 'game') + '-' + at + '.zip';
}

export async function handle(request, env, io) {
  if (request.method === 'GET') {
    return text(200, 'AGVN Player: trạm nhận nhật ký. Gửi bằng nút "Gửi cho AGVN" trong app.');
  }
  if (request.method !== 'POST') return text(405, 'chỉ nhận POST');
  if (!env || !env.DISCORD_WEBHOOK) return text(503, 'trạm chưa có DISCORD_WEBHOOK');
  const length = Number(request.headers.get('content-length') || 0);
  if (length > MAX_BYTES) return text(413, 'tệp nhật ký lớn hơn 9 MB');
  const ip = request.headers.get('cf-connecting-ip') || 'unknown';
  const origin = new URL(request.url).origin;
  if (!(await allow(io.cache, origin, ip, PER_HOUR, io.now))) {
    return text(429, 'mạng này đã gửi nhiều lần, thử lại sau một giờ');
  }
  const body = new Uint8Array(await request.arrayBuffer());
  if (body.length > MAX_BYTES) return text(413, 'tệp nhật ký lớn hơn 9 MB');
  if (body.length < 22 || body[0] !== 0x50 || body[1] !== 0x4b) return text(400, 'không phải tệp nhật ký (.zip)');
  // last, so what was refused above uses up nothing of what everyone shares
  if (!(await allow(io.cache, origin, 'all', ALL_PER_HOUR, io.now))) {
    return text(429, 'trạm vừa nhận quá nhiều nhật ký, thử lại sau một giờ');
  }

  const game = clean(request.headers.get('x-agvn-game'), 80);
  const app = clean(request.headers.get('x-agvn-app'), 40);
  const device = clean(request.headers.get('x-agvn-device'), 120);
  const note = clean(request.headers.get('x-agvn-note'), 600);
  const code = newCode();
  const lines = ['**' + (game || 'Không rõ game') + '**', 'Mã nhật ký: ' + code,
    'App: ' + (app || '?') + ' · Máy: ' + (device || '?')];
  if (note) lines.push('Ghi chú: ' + note);
  let content = lines.join('\n');
  const summary = cleanLines(request.headers.get('x-agvn-summary'), MESSAGE_CHARS - content.length - 10);
  if (summary) content += '\n```\n' + summary + '\n```';

  const form = new FormData();
  form.append('payload_json', JSON.stringify({ content, allowed_mentions: { parse: [] } }));
  form.append('files[0]', new Blob([body], { type: 'application/zip' }), fileName(game, io.now));
  let sent;
  try {
    sent = await io.fetch(env.DISCORD_WEBHOOK, { method: 'POST', body: form });
  } catch (e) {
    return text(502, 'không tới được Discord');
  }
  if (!sent.ok) return text(502, 'Discord trả lỗi ' + sent.status);
  return text(200, 'ok ' + code);
}
