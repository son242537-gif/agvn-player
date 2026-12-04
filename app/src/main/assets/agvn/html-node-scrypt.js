/* AGVN Player - scrypt (RFC 7914) for html-node-crypto.js, in plain JavaScript: Node's crypto.scryptSync on a page
 * game. A plugin of an RPG Maker game (NRP_DynamicReadTxt.js) made its key with crypto.scryptSync as it loaded,
 * whether the game's texts were encrypted or not, and the game stopped with "mCrypto.scryptSync is not a function"
 * (02/12/2026).
 * With Node's defaults (N 16384, r 8, p 1) it fills 16 MB once. Kept in window.__agvnNodeScrypt.
 * Copyright (c) 2026 agvn.io - MIT License.
 */
(function (g) {
    'use strict';
    var hashes = g.__agvnNodeHash;
    if (!hashes) return;
    function rotl(x, n) { return (x << n) | (x >>> (32 - n)); }

    /** Salsa20/8 on the 16 words of {@code b}; {@code x} is room to work in. */
    function salsa8(b, x) {
        x.set(b);
        for (var i = 0; i < 4; i++) {
            x[4] ^= rotl(x[0] + x[12], 7); x[8] ^= rotl(x[4] + x[0], 9);
            x[12] ^= rotl(x[8] + x[4], 13); x[0] ^= rotl(x[12] + x[8], 18);
            x[9] ^= rotl(x[5] + x[1], 7); x[13] ^= rotl(x[9] + x[5], 9);
            x[1] ^= rotl(x[13] + x[9], 13); x[5] ^= rotl(x[1] + x[13], 18);
            x[14] ^= rotl(x[10] + x[6], 7); x[2] ^= rotl(x[14] + x[10], 9);
            x[6] ^= rotl(x[2] + x[14], 13); x[10] ^= rotl(x[6] + x[2], 18);
            x[3] ^= rotl(x[15] + x[11], 7); x[7] ^= rotl(x[3] + x[15], 9);
            x[11] ^= rotl(x[7] + x[3], 13); x[15] ^= rotl(x[11] + x[7], 18);
            x[1] ^= rotl(x[0] + x[3], 7); x[2] ^= rotl(x[1] + x[0], 9);
            x[3] ^= rotl(x[2] + x[1], 13); x[0] ^= rotl(x[3] + x[2], 18);
            x[6] ^= rotl(x[5] + x[4], 7); x[7] ^= rotl(x[6] + x[5], 9);
            x[4] ^= rotl(x[7] + x[6], 13); x[5] ^= rotl(x[4] + x[7], 18);
            x[11] ^= rotl(x[10] + x[9], 7); x[8] ^= rotl(x[11] + x[10], 9);
            x[9] ^= rotl(x[8] + x[11], 13); x[10] ^= rotl(x[9] + x[8], 18);
            x[12] ^= rotl(x[15] + x[14], 7); x[13] ^= rotl(x[12] + x[15], 9);
            x[14] ^= rotl(x[13] + x[12], 13); x[15] ^= rotl(x[14] + x[13], 18);
        }
        for (i = 0; i < 16; i++) b[i] = (b[i] + x[i]) | 0;
    }

    /** scryptBlockMix on the 32r words of {@code b}; {@code y}, {@code t} and {@code x} are room to work in. */
    function blockMix(b, y, r, t, x) {
        t.set(b.subarray((2 * r - 1) * 16, 2 * r * 16));
        for (var i = 0; i < 2 * r; i++) {
            for (var k = 0; k < 16; k++) t[k] ^= b[i * 16 + k];
            salsa8(t, x);
            y.set(t, (i % 2 ? r + (i >> 1) : i >> 1) * 16); // the even blocks first, then the odd ones
        }
        b.set(y);
    }

    /** scryptROMix on one block of 128r bytes, in place. */
    function roMix(bytes, N, r) {
        var words = 32 * r, view = new DataView(bytes.buffer, bytes.byteOffset, bytes.length);
        var b = new Int32Array(words), y = new Int32Array(words), t = new Int32Array(16), x = new Int32Array(16);
        var v = new Int32Array(words * N), i, k;
        for (i = 0; i < words; i++) b[i] = view.getInt32(i * 4, true);
        for (i = 0; i < N; i++) {
            v.set(b, i * words);
            blockMix(b, y, r, t, x);
        }
        for (i = 0; i < N; i++) {
            var j = ((b[(2 * r - 1) * 16] >>> 0) % N) * words;
            for (k = 0; k < words; k++) b[k] ^= v[j + k];
            blockMix(b, y, r, t, x);
        }
        for (i = 0; i < words; i++) view.setInt32(i * 4, b[i], true);
    }

    /** The key of {@code length} bytes; password and salt are Uint8Array. Throws as Node does for bad settings. */
    g.__agvnNodeScrypt = function (password, salt, length, N, r, p, maxmem) {
        var ok = N > 1 && N <= 0x80000000 && (N & (N - 1)) === 0 && r >= 1 && p >= 1 && r === (r | 0) && p === (p | 0);
        if (!ok || r * p >= 0x40000000 || 128 * N * r > maxmem || 128 * r * p > maxmem) {
            var e = new RangeError('Invalid scrypt params: memory limit exceeded');
            e.code = 'ERR_CRYPTO_INVALID_SCRYPT_PARAMS';
            throw e;
        }
        var sha256 = hashes.find('sha256');
        var blocks = Uint8Array.from(hashes.pbkdf2(sha256, password, salt, 1, p * 128 * r));
        for (var i = 0; i < p; i++) roMix(blocks.subarray(i * 128 * r, (i + 1) * 128 * r), N, r);
        return hashes.pbkdf2(sha256, password, blocks, 1, length);
    };
})(typeof window !== 'undefined' ? window : this);
