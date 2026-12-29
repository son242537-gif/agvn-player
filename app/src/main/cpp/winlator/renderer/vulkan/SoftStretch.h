/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
#pragma once

#include <cmath>

// "Kéo giãn mềm" in numbers, as window_stretch.frag draws it. The stretch is one function of the view, -1 at its left edge
// to 1 at its right: at x shows what the straight picture has at softStretch(x). Every window and the cursor are placed by
// it, and agvn/AgvnSoftStretch.java reads the touches by it, so all three agree wherever the game's window is.
inline float softStretch(float x, float strength, float profile) {
    if (x <= -1.0f || x >= 1.0f) return x;
    const float sine = std::sin(0.5f * 3.14159265358979323846f * x);
    const float x2 = x * x;
    const float quintic = 0.5f * x2 * x2 * x - 1.5f * x2 * x + 2.0f * x;
    const float curved = sine + (quintic - sine) * profile;
    return x + (curved - x) * strength;
}

// Where on the view the straight picture's point p shows. What lies off the view stays where it was.
inline float softStretchPlace(float p, float strength, float profile) {
    if (p <= -1.0f || p >= 1.0f) return p;
    float left = -1.0f, right = 1.0f; // softStretch grows all the way
    for (int i = 0; i < 24; i++) {
        const float middle = 0.5f * (left + right);
        if (softStretch(middle, strength, profile) < p) left = middle;
        else right = middle;
    }
    return 0.5f * (left + right);
}
