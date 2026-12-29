/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
#version 450
// 32 x 32 squares that fill the picture, one instance each; six layers of them are added up (draw-test.h)
layout(push_constant) uniform Push { uint layer, work, never; } push;
layout(location = 0) flat out uint seed;

void main() {
    const vec2 corners[6] = vec2[](vec2(0, 0), vec2(1, 0), vec2(0, 1), vec2(0, 1), vec2(1, 0), vec2(1, 1));
    uint cell = uint(gl_InstanceIndex);
    gl_Position = vec4((vec2(cell % 32u, cell / 32u) + corners[gl_VertexIndex]) / 16.0 - 1.0, 0.0, 1.0);
    seed = cell * 8u + push.layer;
}
