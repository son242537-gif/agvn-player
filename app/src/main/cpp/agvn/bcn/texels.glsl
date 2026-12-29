/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
// The colour formats' result: RGBA8 texels, or the block packed again as ASTC 4x4, which takes a quarter of their room.
layout(constant_id = 1) const bool ASTC = false;

vec4 texel[16]; // 0 to 255

#include "astc.glsl"

void writeTexels() {
    if (ASTC) {
        uvec4 packed128 = astcBlock();
        uint first = strip.to + (at.y * strip.size.x + at.x) * 4u;
        for (uint i = 0u; i < 4u; i++) words[first + i] = packed128[i];
        return;
    }
    for (uint i = 0u; i < 16u; i++) {
        uvec4 v = uvec4(texel[i] + 0.5);
        writeWord(i >> 2u, 4u, i & 3u, v.r | v.g << 8 | v.b << 16 | v.a << 24);
    }
}
