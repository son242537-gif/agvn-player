/* AgvnHtmlTrueHead for app_server.js: the first 16 bytes of a PNG, a WebP, a JPEG or an Ogg sound that are hidden by a key
 * nobody has, told from the bytes after them; null when it is not sure. Copyright (c) 2026 agvn.io - MIT License. */
const { crc32 } = require('./samples.js');
const PNG = Buffer.from('89504e470d0a1a0a0000000d49484452', 'hex');
const known = b => /^(\x89PNG\r\n\x1a\n\0{3}\rIHDR|RIFF.{4}WEBP|\xff\xd8\xff|OggS|.{4}ftyp)/s.test(b.toString('latin1', 0, 16));
const isPng = b => b.length > 32 && crc32(Buffer.concat([PNG.subarray(12), b.subarray(16, 29)])) === b.readUInt32BE(29);

function webp(b) {
  if (b.length < 34) return null;
  const chunk = b.readUInt32LE(16), end = 20 + chunk + chunk % 2, next = b.toString('latin1', 30, 34);
  const name = chunk === 10 && end < b.length ? /^(VP8 |VP8L|ALPH|ANIM|ICCP)$/.test(next) && 'VP8X'
    : end !== b.length && end - 1 !== b.length ? null : b[20] === 0x2f ? 'VP8L' : b.toString('hex', 23, 26) === '9d012a' && 'VP8 ';
  const size = Buffer.alloc(4);
  size.writeUInt32LE(b.length - 8);
  return name ? Buffer.concat([Buffer.from('RIFF'), size, Buffer.from('WEBP' + name)]) : null;
}

function jpeg(b) {
  let parts = 0;
  if (b.length < 24 || b[18] || b[19]) return null;
  for (let at = 20; at + 4 <= Math.min(b.length, 4096) && b[at + 1] !== 0xda; at += 2 + b.readUInt16BE(at + 2), parts++)
    if (b[at] !== 0xff || b[at + 1] < 0xc0 || b[at + 1] === 0xff || b[at + 1] >= 0xd0 && b[at + 1] <= 0xd9) return null;
  return parts < 2 ? null : Buffer.concat([Buffer.from('ffd8ffe000104a46494600010100', 'hex'), b.subarray(16, 18)]);
}

function ogg(b) {
  const length = b.length < 28 ? 0 : 27 + b[26] + b.subarray(27, 27 + b[26]).reduce((sum, n) => sum + n, 0);
  if (length < 28 || b.toString('latin1', length, length + 4) !== 'OggS') return null;
  const page = Buffer.concat([Buffer.from('4f67675300020000000000000000', 'hex'), b.subarray(length + 14, length + 16), b.subarray(16, length)]);
  const told = page.readInt32LE(22);
  page.fill(0, 22, 26);
  let crc = 0;
  for (const x of page) {
    crc ^= x << 24;
    for (let i = 0; i < 8; i++) crc = crc < 0 ? crc << 1 ^ 0x04c11db7 : crc << 1;
  }
  return crc === told ? page.subarray(0, 16) : null;
}

module.exports = { known, trueHead: b => isPng(b) ? PNG : webp(b) || jpeg(b) || ogg(b) };
