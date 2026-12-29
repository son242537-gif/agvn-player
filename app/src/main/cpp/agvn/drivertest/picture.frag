/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
#version 450
// A square's share of this layer: whole steps of 1/255, so that the sum is known to the last bit. The loop only takes
// time, for the GPU to be interrupted in; its result never equals push.never, which the compiler cannot know.
layout(push_constant) uniform Push { uint layer, work, never; } push;
layout(location = 0) flat in uint seed;
layout(location = 0) out vec4 color;

void main() {
    uint x = seed * 2u + 1u;
    for (uint i = 0u; i < push.work; i++) x = x * 1664525u + 1013904223u;
    uint h = seed * 2654435761u;
    color = x == push.never ? vec4(1.0) : vec4((h >> 8) % 41u, (h >> 16) % 41u, (h >> 24) % 41u, 40u) / 255.0;
}
