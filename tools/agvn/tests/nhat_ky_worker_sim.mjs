/* Plays tools/agvn/nhat-ky-worker/worker.mjs with a stand-in for Discord and for Cloudflare's cache: what it takes,
 * what it refuses, and what reaches the channel. Run: node tools/agvn/tests/nhat_ky_worker_sim.mjs
 * Copyright (c) 2026 agvn.io - MIT License. */
import assert from 'node:assert';
import { handle, clean, allow, fileName, MAX_BYTES, PER_HOUR, ALL_PER_HOUR } from '../nhat-ky-worker/worker.mjs';

const WEBHOOK = 'https://discord.invalid/api/webhooks/1/secret';
const NOW = Date.UTC(2026, 11, 1, 16, 30, 5);

function cache() {
  const kept = new Map();
  return { kept, match: async k => (kept.has(k) ? new Response(kept.get(k)) : undefined),
    put: async (k, r) => { kept.set(k, await r.text()); } };
}

function zip(bytes) {
  const b = new Uint8Array(bytes);
  b[0] = 0x50; b[1] = 0x4b; b[2] = 3; b[3] = 4;
  return b;
}

function post(body, headers = {}) {
  return new Request('https://nhat-ky.agvn.io/', { method: 'POST', body,
    headers: { 'content-length': String(body.length), 'cf-connecting-ip': '203.0.113.7', ...headers } });
}

function discord(status = 204) {
  const calls = [];
  return { calls, fetch: async (url, init) => { calls.push({ url, init }); return new Response(null, { status }); } };
}

// a log a player sends: one message with the zip, and nothing in it can ping the channel
{
  const d = discord(), c = cache();
  const r = await handle(post(zip(4096), {
    'x-agvn-game': encodeURIComponent('Kim Dung Quần Hiệp Truyện 5'), 'x-agvn-app': '0.1.116-thu118 (118)',
    'x-agvn-device': encodeURIComponent('Xiaomi 25053RT47C · Android 17 · Adreno 825'),
    'x-agvn-note': encodeURIComponent('vào là văng @everyone `x`\nZalo 09xx'),
  }), { DISCORD_WEBHOOK: WEBHOOK }, { fetch: d.fetch, cache: c, now: NOW });
  assert.equal(r.status, 200);
  assert.equal(await r.text(), 'ok');
  assert.equal(d.calls.length, 1);
  assert.equal(d.calls[0].url, WEBHOOK);
  const form = d.calls[0].init.body;
  const payload = JSON.parse(form.get('payload_json'));
  assert.deepEqual(payload.allowed_mentions, { parse: [] });
  assert.equal(payload.content, "**Kim Dung Quần Hiệp Truyện 5**\nApp: 0.1.116-thu118 (118) · Máy: Xiaomi 25053RT47C · "
    + "Android 17 · Adreno 825\nGhi chú: vào là văng 'everyone 'x' Zalo 09xx");
  const file = form.get('files[0]');
  assert.equal(file.size, 4096);
  assert.equal(file.name, 'AGVN-nhat-ky-Kim-Dung-Qua-n-Hie-p-Truye-n-5-20261201T163005.zip');
}

// refused before Discord is asked: not a zip, too large, another method, no webhook set
{
  const d = discord(), io = { fetch: d.fetch, cache: cache(), now: NOW }, env = { DISCORD_WEBHOOK: WEBHOOK };
  assert.equal((await handle(post(new Uint8Array(4096)), env, io)).status, 400);
  assert.equal((await handle(post(zip(10)), env, io)).status, 400);
  assert.equal((await handle(post(zip(MAX_BYTES + 1)), env, io)).status, 413);
  const lied = new Request('https://nhat-ky.agvn.io/', { method: 'POST', body: zip(MAX_BYTES + 1),
    headers: { 'content-length': '100' } });
  assert.equal((await handle(lied, env, io)).status, 413, 'the body is measured, not the header');
  const put = new Request('https://nhat-ky.agvn.io/', { method: 'PUT', body: 'x' });
  assert.equal((await handle(put, env, io)).status, 405);
  assert.equal((await handle(post(zip(4096)), {}, io)).status, 503);
  const page = await handle(new Request('https://nhat-ky.agvn.io/'), env, io);
  assert.equal(page.status, 200);
  assert.ok((await page.text()).includes('trạm nhận nhật ký'));
  assert.equal(d.calls.length, 0);
}

// Discord says no, or cannot be reached: the app is told, to keep the zip and offer "Chia sẻ"
{
  const env = { DISCORD_WEBHOOK: WEBHOOK };
  const r = await handle(post(zip(4096)), env, { fetch: discord(413).fetch, cache: cache(), now: NOW });
  assert.equal(r.status, 502);
  assert.equal(await r.text(), 'Discord trả lỗi 413');
  const down = async () => { throw new Error('network'); };
  assert.equal((await handle(post(zip(4096)), env, { fetch: down, cache: cache(), now: NOW })).status, 502);
}

// one address: PER_HOUR logs an hour, then 429 until the next hour; another address is not held back
{
  const d = discord(), c = cache(), env = { DISCORD_WEBHOOK: WEBHOOK };
  for (let i = 0; i < PER_HOUR; i++) {
    assert.equal((await handle(post(zip(4096)), env, { fetch: d.fetch, cache: c, now: NOW })).status, 200);
  }
  assert.equal((await handle(post(zip(4096)), env, { fetch: d.fetch, cache: c, now: NOW })).status, 429);
  assert.equal(d.calls.length, PER_HOUR);
  const other = post(zip(4096), { 'cf-connecting-ip': '198.51.100.9' });
  assert.equal((await handle(other, env, { fetch: d.fetch, cache: c, now: NOW })).status, 200);
  assert.equal((await handle(post(zip(4096)), env, { fetch: d.fetch, cache: c, now: NOW + 3600000 })).status, 200);
  const broken = { match: async () => { throw new Error('no cache'); }, put: async () => {} };
  const site = 'https://nhat-ky.agvn.io';
  assert.equal(await allow(broken, site, '203.0.113.7', PER_HOUR, NOW), true, 'a failing cache loses no log');
  assert.ok([...c.kept.keys()].every(k => k.startsWith(site + '/__rate/')), 'counted under this site');
}

// a few players behind one mobile network's address: the seventh log in a row was refused
{
  const d = discord(), io = { fetch: d.fetch, cache: cache(), now: NOW }, env = { DISCORD_WEBHOOK: WEBHOOK };
  for (let i = 1; i <= 7; i++) assert.equal((await handle(post(zip(4096)), env, io)).status, 200, 'log ' + i);
  assert.equal(d.calls.length, 7);
}

// everyone together: ALL_PER_HOUR logs an hour, from however many addresses; what is no log does not count
{
  const d = discord(), io = { fetch: d.fetch, cache: cache(), now: NOW }, env = { DISCORD_WEBHOOK: WEBHOOK };
  const from = i => ({ 'cf-connecting-ip': '198.51.100.' + i % 250 });
  for (let i = 0; i < ALL_PER_HOUR; i++) {
    assert.equal((await handle(post(new Uint8Array(4096), from(i)), env, io)).status, 400);
    assert.equal((await handle(post(zip(4096), from(i)), env, io)).status, 200);
  }
  assert.equal((await handle(post(zip(4096), { 'cf-connecting-ip': '203.0.113.99' }), env, io)).status, 429);
  assert.equal(d.calls.length, ALL_PER_HOUR);
  const later = { ...io, now: NOW + 3600000 };
  assert.equal((await handle(post(zip(4096), { 'cf-connecting-ip': '203.0.113.99' }), env, later)).status, 200);
}

assert.equal(clean('a%20b', 80), 'a b');
assert.equal(clean('100% sure', 80), '100% sure', 'not percent-encoded: as it is');
assert.equal(clean('x'.repeat(100), 10), 'x'.repeat(10) + '…');
assert.equal(clean(null, 10), '');
assert.equal(fileName('', NOW), 'AGVN-nhat-ky-game-20261201T163005.zip');
console.log('nhat_ky_worker_sim: ok');
