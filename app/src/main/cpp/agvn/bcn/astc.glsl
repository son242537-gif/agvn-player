/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
// Packs the 16 texels as one ASTC 4x4 block: one colour, or a line of colours with a weight per texel. Which of ASTC's
// many layouts to use (0x242 and 0x442) is after leegao/bcn_layer's astc_pack.slang (MIT, 68b7292f); how the line is
// found, the second weight for alpha and the sums in place of its tables are ours.
struct Line {
    uvec2 stored[8]; // r0 r1 g0 g1 b0 b1 a0 a1: the bits and the trit of each end
    uint weights[2]; // 4 bits a texel
    float error;
};

uvec4 result;
uint filled;

void put(uint value, uint count) {
    uint word = filled >> 5u, shift = filled & 31u;
    result[word] |= value << shift;
    if (shift + count > 32u) result[word + 1u] |= value >> (32u - shift);
    filled += count;
}

// The nearest of the `levels` (3 * 2^n) values an end can have: its bits, its trit, and what it is read back as
uvec3 quantise(float v, uint levels) {
    uint i = uint(v * float(levels - 1u) / 255.0 + 0.5);
    bool high = i >= levels / 2u;
    if (high) i = levels - 1u - i;
    uint x = i / 3u, trit = i % 3u;
    uint back = levels == 192u ? 4u * x + trit : (65u * x + 22u * trit) >> 2u;
    return uvec3(x << 1u | uint(high), trit, high ? 255u - back : back);
}

// The ends of the line that lies closest to the texels, in the channels of `mask`
void fit(vec4 mask, out vec4 from, out vec4 to) {
    vec4 mean = vec4(0.0);
    for (uint i = 0u; i < 16u; i++) mean += texel[i] / 16.0;
    mat4 spread = mat4(0.0);
    for (uint i = 0u; i < 16u; i++) {
        vec4 d = (texel[i] - mean) * mask;
        spread += outerProduct(d, d);
    }
    uint widest = 0u;
    for (uint c = 1u; c < 4u; c++) if (spread[c][c] > spread[widest][widest]) widest = c;
    vec4 axis = spread[widest] / max(spread[widest][widest], 1e-3);
    for (uint i = 0u; i < 4u; i++) {
        axis = spread * axis;
        vec4 size = abs(axis);
        axis /= max(max(max(size.x, size.y), max(size.z, size.w)), 1e-3);
    }
    float low = 0.0, high = 0.0, len = max(dot(axis, axis), 1e-6);
    for (uint i = 0u; i < 16u; i++) {
        float t = dot((texel[i] - mean) * mask, axis) / len;
        low = min(low, t);
        high = max(high, t);
    }
    from = clamp(mean + axis * low, 0.0, 255.0);
    to = clamp(mean + axis * high, 0.0, 255.0);
}

// The line between the two ends as ASTC would keep it, with 16 weights, or with 4 for the colour and 4 for alpha
Line measure(vec4 from, vec4 to, uint levels, bool alphaApart) {
    Line l;
    l.weights = uint[](0u, 0u);
    l.error = 0.0;
    vec4 a, b;
    for (uint c = 0u; c < 4u; c++) {
        uvec3 x = quantise(from[c], levels), y = quantise(to[c], levels);
        l.stored[2u * c] = x.xy;
        l.stored[2u * c + 1u] = y.xy;
        a[c] = float(x.z);
        b[c] = float(y.z);
    }
    if (b.r + b.g + b.b < a.r + a.g + a.b) { // ASTC reads the ends another way when the second is the darker one
        vec4 other = a;
        a = b;
        b = other;
        for (uint c = 0u; c < 8u; c += 2u) {
            uvec2 end = l.stored[c];
            l.stored[c] = l.stored[c + 1u];
            l.stored[c + 1u] = end;
        }
    }
    if (levels == 192u) a.a = b.a = 255.0; // not stored
    vec4 way = b - a, colour = vec4(1.0, 1.0, 1.0, alphaApart ? 0.0 : 1.0);
    float len = max(dot(way * colour, way), 1e-6);
    for (uint i = 0u; i < 16u; i++) {
        vec4 off = texel[i] - a;
        float t = clamp(dot(off * colour, way) / len, 0.0, 1.0);
        uint kept;
        vec4 w;
        if (alphaApart) {
            float t2 = way.a == 0.0 ? 0.0 : clamp(off.a / way.a, 0.0, 1.0);
            uvec2 two = uvec2(vec2(t, t2) * 3.0 + 0.5);
            kept = two.x | two.y << 2u;
            vec2 v = vec2(two * 21u + two / 2u) / 64.0; // 0 21 43 64
            w = vec4(v.xxx, v.y);
        } else {
            kept = uint(t * 15.0 + 0.5);
            uint v = kept << 2u | kept >> 2u;
            w = vec4(float(v > 32u ? v + 1u : v) / 64.0);
        }
        vec4 miss = off - way * w;
        l.error += dot(miss, miss);
        l.weights[i >> 3u] |= kept << (4u * (i & 7u));
    }
    return l;
}

// ASTC keeps five trits in 8 bits, spread between the values' own bits
void putEnds(Line l, uint count, uint n) {
    const uint first[5] = uint[](0u, 2u, 4u, 5u, 7u), many[5] = uint[](2u, 2u, 1u, 2u, 1u);
    for (uint group = 0u; group < count; group += 5u) {
        uint t[5];
        for (uint k = 0u; k < 5u; k++) t[k] = group + k < count ? l.stored[group + k].y : 0u;
        uint c = t[2] < 2u ? t[2] << 4u | t[1] << 2u | t[0]
                : t[1] == 2u ? 12u | t[0] : t[1] << 4u | t[0] << 2u | 3u;
        uint trits = t[4] < 2u ? t[4] << 7u | t[3] << 5u | c
                : t[3] == 2u ? (c >> 2u) << 5u | 28u | (c & 3u) : t[3] << 7u | 96u | c;
        for (uint k = 0u; k < 5u && group + k < count; k++) {
            put(l.stored[group + k].x, n);
            put(bitfieldExtract(trits, int(first[k]), int(many[k])), many[k]);
        }
    }
}

uvec4 astcBlock() {
    vec4 low = texel[0], high = texel[0];
    for (uint i = 1u; i < 16u; i++) {
        low = min(low, texel[i]);
        high = max(high, texel[i]);
    }
    if (low == high) { // one colour, kept exactly
        uvec4 v = uvec4(low * 257.0 + 0.5);
        return uvec4(0xfffffdfcu, 0xffffffffu, v.r | v.g << 16, v.b | v.a << 16);
    }
    bool opaque = low.a == 255.0, alphaApart = false;
    vec4 from, to;
    fit(vec4(1.0, 1.0, 1.0, opaque ? 0.0 : 1.0), from, to);
    Line best = measure(from, to, opaque ? 192u : 48u, false);
    if (!opaque && low.a < high.a) {
        fit(vec4(1.0, 1.0, 1.0, 0.0), from, to);
        from.a = low.a;
        to.a = high.a;
        Line apart = measure(from, to, 48u, true);
        alphaApart = apart.error < best.error;
        if (alphaApart) best = apart;
    }
    result = uvec4(0u);
    filled = 0u;
    put(alphaApart ? 0x442u : 0x242u, 13u);   // the weights' layout, and one line of colours
    put(opaque ? 8u : 12u, 4u);               // whose ends are RGB, or RGBA
    putEnds(best, opaque ? 6u : 8u, opaque ? 6u : 4u);
    if (alphaApart) result.y |= 3u << 30u;    // the second weight is alpha's
    result.z = bitfieldReverse(best.weights[1]);
    result.w = bitfieldReverse(best.weights[0]);
    return result;
}
