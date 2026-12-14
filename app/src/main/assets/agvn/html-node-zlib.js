/* AGVN Player - Node's require('zlib') for a page game written for NW.js. Copyright (c) 2026 agvn.io - MIT License.
 * A game unpacked its data with require('zlib').inflateSync as it started, got an empty stand-in and stopped at
 * "TypeError: require(...).inflateSync is not a function" (12/2026). Loaded after html-node-modules.js, whose table
 * html-compat.js's require hands out. Unpacking is whole: inflate, inflateRaw, gunzip and unzip, at once (…Sync) or
 * with a callback. Packing writes stored blocks (no smaller, and any zlib reads them), which is enough for a game
 * that packs its own saves. No streams (createInflate…) and no brotli: those throw an error the game can catch.
 */
(function () {
    'use strict';
    var table = window.__agvnNodeModules = window.__agvnNodeModules || {};
    if (table.zlib) return;

    var LEN_BASE = [3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31, 35, 43, 51, 59, 67, 83, 99, 115, 131, 163,
        195, 227, 258];
    var LEN_EXTRA = [0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0];
    var DIST_BASE = [1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193, 257, 385, 513, 769, 1025, 1537, 2049,
        3073, 4097, 6145, 8193, 12289, 16385, 24577];
    var DIST_EXTRA = [0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13];
    var ORDER = [16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15];

    function bad(message, code) {
        var e = new Error(message);
        e.code = code || 'Z_DATA_ERROR';
        e.errno = -3;
        return e;
    }

    function bytes(v) {
        if (typeof v === 'string') return new TextEncoder().encode(v);
        var tag = Object.prototype.toString; // by its kind, not instanceof: data may come from a frame of the game
        if (v && tag.call(v) === '[object ArrayBuffer]') return new Uint8Array(v);
        if (v && v.buffer && tag.call(v.buffer) === '[object ArrayBuffer]') {
            return new Uint8Array(v.buffer, v.byteOffset, v.byteLength);
        }
        throw new TypeError('The "buffer" argument must be of type string or an instance of Buffer, TypedArray, '
            + 'DataView, or ArrayBuffer');
    }

    function out(u8) {
        return window.Buffer && typeof window.Buffer.from === 'function' ? window.Buffer.from(u8) : u8;
    }

    // canonical Huffman code: counts of each length, and the symbols in order
    function table_(lengths, from, n) {
        var count = new Uint16Array(16), symbol = new Uint16Array(n), offs = new Uint16Array(16), i;
        for (i = 0; i < n; i++) count[lengths[from + i]]++;
        count[0] = 0;
        for (i = 1; i < 16; i++) offs[i] = offs[i - 1] + count[i - 1];
        for (i = 0; i < n; i++) if (lengths[from + i]) symbol[offs[lengths[from + i]]++] = i;
        return { count: count, symbol: symbol };
    }

    var fixedLit, fixedDist;
    function fixed() {
        if (fixedLit) return;
        var l = new Uint8Array(288), i;
        for (i = 0; i < 144; i++) l[i] = 8;
        for (; i < 256; i++) l[i] = 9;
        for (; i < 280; i++) l[i] = 7;
        for (; i < 288; i++) l[i] = 8;
        fixedLit = table_(l, 0, 288);
        var d = new Uint8Array(30);
        for (i = 0; i < 30; i++) d[i] = 5;
        fixedDist = table_(d, 0, 30);
    }

    /** Raw deflate data in `src` from byte `pos`: { data, end } (end: the byte after the last block). */
    function inflateRaw(src, pos) {
        var bit = 0, hold = 0, dst = new Uint8Array(Math.max(1024, (src.length - pos) * 4)), n = 0;
        function need(k) {
            while (bit < k) {
                if (pos >= src.length) throw bad('unexpected end of file', 'Z_BUF_ERROR');
                hold |= src[pos++] << bit;
                bit += 8;
            }
        }
        function bits(k) {
            if (!k) return 0;
            need(k);
            var v = hold & ((1 << k) - 1);
            hold >>>= k;
            bit -= k;
            return v;
        }
        function decode(t) {
            var code = 0, first = 0, index = 0;
            for (var len = 1; len < 16; len++) {
                code |= bits(1);
                var c = t.count[len];
                if (code - c < first) return t.symbol[index + (code - first)];
                index += c;
                first = (first + c) << 1;
                code <<= 1;
            }
            throw bad('invalid code');
        }
        function room(k) {
            if (n + k <= dst.length) return;
            var bigger = new Uint8Array(Math.max(dst.length * 2, n + k));
            bigger.set(dst.subarray(0, n));
            dst = bigger;
        }
        var last;
        do {
            last = bits(1);
            var type = bits(2);
            if (type === 0) {
                hold = 0;
                bit = 0;
                if (pos + 4 > src.length) throw bad('unexpected end of file', 'Z_BUF_ERROR');
                var len = src[pos] | (src[pos + 1] << 8), inv = src[pos + 2] | (src[pos + 3] << 8);
                pos += 4;
                if ((len ^ 0xffff) !== inv) throw bad('invalid stored block lengths');
                if (pos + len > src.length) throw bad('unexpected end of file', 'Z_BUF_ERROR');
                room(len);
                dst.set(src.subarray(pos, pos + len), n);
                n += len;
                pos += len;
                continue;
            }
            if (type === 3) throw bad('invalid block type');
            var lit, dist;
            if (type === 1) {
                fixed();
                lit = fixedLit;
                dist = fixedDist;
            } else {
                var nlen = bits(5) + 257, ndist = bits(5) + 1, ncode = bits(4) + 4, lengths = new Uint8Array(320), i;
                if (nlen > 286 || ndist > 30) throw bad('too many length or distance symbols');
                for (i = 0; i < ncode; i++) lengths[ORDER[i]] = bits(3);
                var codes = table_(lengths, 0, 19);
                lengths = new Uint8Array(320);
                for (i = 0; i < nlen + ndist;) {
                    var sym = decode(codes), rep = 0, val = 0;
                    if (sym < 16) { lengths[i++] = sym; continue; }
                    if (sym === 16) {
                        if (!i) throw bad('invalid bit length repeat');
                        val = lengths[i - 1];
                        rep = 3 + bits(2);
                    } else if (sym === 17) rep = 3 + bits(3);
                    else rep = 11 + bits(7);
                    if (i + rep > nlen + ndist) throw bad('invalid bit length repeat');
                    while (rep--) lengths[i++] = val;
                }
                if (!lengths[256]) throw bad('invalid code -- missing end-of-block');
                lit = table_(lengths, 0, nlen);
                dist = table_(lengths, nlen, ndist);
            }
            for (;;) {
                var s = decode(lit);
                if (s < 256) {
                    room(1);
                    dst[n++] = s;
                    continue;
                }
                if (s === 256) break;
                s -= 257;
                if (s >= 29) throw bad('invalid literal/length code');
                var length = LEN_BASE[s] + bits(LEN_EXTRA[s]), ds = decode(dist);
                if (ds >= 30) throw bad('invalid distance code');
                var back = DIST_BASE[ds] + bits(DIST_EXTRA[ds]);
                if (back > n) throw bad('invalid distance too far back');
                room(length);
                for (var k = 0; k < length; k++, n++) dst[n] = dst[n - back];
            }
        } while (!last);
        return { data: dst.subarray(0, n), end: pos - (bit >> 3) };
    }

    function adler32(u8) {
        var a = 1, b = 0;
        for (var i = 0; i < u8.length;) {
            for (var stop = Math.min(u8.length, i + 3800); i < stop; i++) { a += u8[i]; b += a; }
            a %= 65521;
            b %= 65521;
        }
        return ((b << 16) | a) >>> 0;
    }

    var crcTable;
    function crc32(u8, start) {
        if (!crcTable) {
            crcTable = new Uint32Array(256);
            for (var t = 0; t < 256; t++) {
                var c = t;
                for (var k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
                crcTable[t] = c >>> 0;
            }
        }
        var crc = ~(start || 0);
        for (var i = 0; i < u8.length; i++) crc = crcTable[(crc ^ u8[i]) & 0xff] ^ (crc >>> 8);
        return ~crc >>> 0;
    }

    function zlibBody(src) {
        if (src.length < 2 || (src[0] & 0x0f) !== 8 || ((src[0] << 8) | src[1]) % 31) throw bad('incorrect header check');
        if (src[1] & 0x20) throw bad('a preset dictionary is not supported', 'Z_NEED_DICT');
        var r = inflateRaw(src, 2), e = r.end;
        if (e + 4 <= src.length) {
            var sum = ((src[e] << 24) | (src[e + 1] << 16) | (src[e + 2] << 8) | src[e + 3]) >>> 0;
            if (sum !== adler32(r.data)) throw bad('incorrect data check');
        }
        return r.data;
    }

    function gzipBody(src) {
        if (src.length < 10 || src[0] !== 0x1f || src[1] !== 0x8b || src[2] !== 8) throw bad('incorrect header check');
        var flags = src[3], pos = 10;
        if (flags & 4) pos += 2 + (src[pos] | (src[pos + 1] << 8));
        if (flags & 8) { while (pos < src.length && src[pos]) pos++; pos++; }
        if (flags & 16) { while (pos < src.length && src[pos]) pos++; pos++; }
        if (flags & 2) pos += 2;
        var r = inflateRaw(src, pos), e = r.end;
        if (e + 4 <= src.length) {
            var sum = (src[e] | (src[e + 1] << 8) | (src[e + 2] << 16) | (src[e + 3] << 24)) >>> 0;
            if (sum !== crc32(r.data)) throw bad('incorrect data check');
        }
        return r.data;
    }

    // packing: stored blocks of up to 65535 bytes
    function stored(src) {
        var blocks = Math.max(1, Math.ceil(src.length / 65535)), dst = new Uint8Array(src.length + blocks * 5), n = 0;
        for (var i = 0, b = 0; b < blocks; b++, i += 65535) {
            var len = Math.min(65535, src.length - i);
            dst[n++] = b === blocks - 1 ? 1 : 0;
            dst[n++] = len & 0xff;
            dst[n++] = len >> 8;
            dst[n++] = ~len & 0xff;
            dst[n++] = (~len >> 8) & 0xff;
            dst.set(src.subarray(i, i + len), n);
            n += len;
        }
        return dst;
    }

    function wrap(head, body, tail) {
        var all = new Uint8Array(head.length + body.length + tail.length);
        all.set(head, 0);
        all.set(body, head.length);
        all.set(tail, head.length + body.length);
        return all;
    }

    var work = {
        inflate: function (b) { return zlibBody(b); },
        inflateRaw: function (b) { return inflateRaw(b, 0).data; },
        gunzip: function (b) { return gzipBody(b); },
        unzip: function (b) { return b[0] === 0x1f && b[1] === 0x8b ? gzipBody(b) : zlibBody(b); },
        deflateRaw: function (b) { return stored(b); },
        deflate: function (b) {
            var a = adler32(b);
            return wrap([0x78, 0x01], stored(b), [a >>> 24, (a >>> 16) & 0xff, (a >>> 8) & 0xff, a & 0xff]);
        },
        gzip: function (b) {
            var c = crc32(b), l = b.length;
            return wrap([0x1f, 0x8b, 8, 0, 0, 0, 0, 0, 0, 0xff], stored(b), [c & 0xff, (c >>> 8) & 0xff,
                (c >>> 16) & 0xff, c >>> 24, l & 0xff, (l >>> 8) & 0xff, (l >>> 16) & 0xff, (l >>> 24) & 0xff]);
        }
    };

    var zlib = { constants: { Z_NO_FLUSH: 0, Z_SYNC_FLUSH: 2, Z_FINISH: 4, Z_OK: 0, Z_STREAM_END: 1, Z_DATA_ERROR: -3,
        Z_BUF_ERROR: -5, Z_NO_COMPRESSION: 0, Z_BEST_SPEED: 1, Z_BEST_COMPRESSION: 9, Z_DEFAULT_COMPRESSION: -1 },
        crc32: function (data, start) { return crc32(bytes(data), start); } };
    Object.keys(work).forEach(function (name) {
        zlib[name + 'Sync'] = function (data) { return out(work[name](bytes(data))); };
        zlib[name] = function (data, options, callback) { // (buffer[, options], callback), answered after this turn
            var cb = typeof options === 'function' ? options : callback, result, error = null;
            try { result = zlib[name + 'Sync'](data); } catch (e) { error = e; }
            setTimeout(function () { if (typeof cb === 'function') cb(error, result); }, 0);
        };
    });
    ['createInflate', 'createInflateRaw', 'createGunzip', 'createUnzip', 'createDeflate', 'createDeflateRaw', 'createGzip',
        'brotliDecompressSync', 'brotliCompressSync', 'brotliDecompress', 'brotliCompress'].forEach(function (name) {
        zlib[name] = function () { throw new Error('zlib.' + name + ' chưa có trong AGVN Player'); };
    });
    table.zlib = zlib;
})();
