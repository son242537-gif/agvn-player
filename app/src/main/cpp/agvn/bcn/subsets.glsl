/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
// How BC6H and BC7 split a block into two or three subsets of texels. The patterns are the formats' own, packed from
// the tables of Granite's decoders (Copyright (c) 2020-2024 Hans-Kristian Arntzen, MIT) in leegao/bcn_layer 68b7292f.

const uint TWO[32] = uint[]( // a bit a texel, two patterns a word
    0x8888ccccu, 0xecc8eeeeu, 0xfeecc880u, 0xec80fec8u, 0xffecc800u, 0xe800fe80u, 0xff00ffe8u, 0xf000fff0u,
    0x008ef710u, 0x08ce7100u, 0x7310008cu, 0x8cce3100u, 0x3110088cu, 0x366c6666u, 0x0ff017e8u, 0x399c718eu,
    0xf0f0aaaau, 0x33cc5a5au, 0x55aa3c3cu, 0xa55a9696u, 0x13c873ceu, 0x3bdc324cu, 0xc33c6996u, 0x06609966u,
    0x04e40272u, 0x27204e40u, 0x936cc936u, 0x639c39c6u, 0x9cc69336u, 0xe718817eu, 0x0fccccf0u, 0xee227744u);

// The texel of subset 1 whose index is a bit shorter, 4 bits a pattern (in subset 0 it is always texel 0)
const uint ANCHOR[8] = uint[](
    0xffffffffu, 0xffffffffu, 0xf882282fu, 0x22882282u, 0xff8286ffu, 0x6ff22282u, 0x22ff8626u, 0xf22fffffu);

uint subsetOfTwo(uint pattern, uint i) {
    return bitfieldExtract(TWO[pattern >> 1u], int((pattern & 1u) * 16u + i), 1);
}

uint nibble(uint eight, uint i) {
    return bitfieldExtract(eight, int(4u * (i & 7u)), 4);
}

// What an index of `n` bits weighs, of 64
int weight(uint index, uint n) {
    uint last = (1u << n) - 1u;
    return int((index * 128u + last) / (2u * last));
}
