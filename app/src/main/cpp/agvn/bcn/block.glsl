/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
// What the BCn decoders of libagvnbcn.so share (layer.h): one invocation reads one 4x4 block and writes its texels.

layout(local_size_x = 8, local_size_y = 8) in;
layout(constant_id = 0) const uint KIND = 0u; // which format of its family the shader reads (formats.cpp)

layout(set = 0, binding = 0, std140) uniform Strip {
    uvec2 size; // blocks across and down
    uint from;  // the first word of the blocks, which lie close together
    uint to;    // the first word of the result: rows of texels as wide as the strip, or one ASTC block per block
} strip;
layout(set = 0, binding = 1, std430) buffer Words { uint words[]; };

uvec2 at = gl_GlobalInvocationID.xy;
uvec4 block;

// The block's 8 or 16 bytes
void readBlock(uint count) {
    uint first = strip.from + (at.y * strip.size.x + at.x) * count;
    block = uvec4(words[first], words[first + 1u], 0u, 0u);
    if (count == 4u) block.zw = uvec2(words[first + 2u], words[first + 3u]);
}

// `count` bits of the block, 0 to 16 of them, from bit `first` on
uint bits(uint first, uint count) {
    uint word = first >> 5u, shift = first & 31u;
    uint value = block[word] >> shift;
    if (shift + count > 32u) value |= block[word + 1u] << (32u - shift);
    return value & ((1u << count) - 1u);
}

// Word `i` of the `count` words a block has in each of its four rows of texels
void writeWord(uint row, uint count, uint i, uint value) {
    words[strip.to + ((at.y * 4u + row) * strip.size.x + at.x) * count + i] = value;
}

// Texel `i` of one channel of BC3, BC4 or BC5: two 8-bit ends at bit `first`, then sixteen 3-bit steps between them
float ramp(uint first, uint i, bool negative) {
    int a = int(bits(first, 8u)), b = int(bits(first + 8u, 8u));
    if (negative) {
        a = bitfieldExtract(a, 0, 8);
        b = bitfieldExtract(b, 0, 8);
    }
    float low = negative ? -127.0 : 0.0, high = negative ? 127.0 : 255.0;
    float from = max(float(a), low), to = max(float(b), low), nth = float(bits(first + 16u + 3u * i, 3u));
    if (nth < 2.0) return nth == 0.0 ? from : to;
    if (from > to) return mix(from, to, (nth - 1.0) / 7.0); // -128 and -127 are the same end
    return nth == 6.0 ? low : nth == 7.0 ? high : mix(from, to, (nth - 1.0) / 5.0);
}
