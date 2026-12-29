/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * "Kéo giãn mềm" in numbers. The renderer (window_stretch.frag, SoftStretch.h) fills the width of the view, the middle of
 * the picture nearly in proportion and its sides wider, so what shows under a finger is not what a plain full screen has
 * there: up to an 18th of the width beside it, 70 pixels of a 1280 wide game. The touches ({@code TouchpadView}) are read
 * by the same curve. Pure Java (JVM-testable).
 */
public final class AgvnSoftStretch {
    /** The renderer's stretchStrength and stretchProfile (VulkanRendererContext.h). */
    static final float STRENGTH = 0.40f, PROFILE = 0.60f;

    private AgvnSoftStretch() {}

    /** What shows at {@code x} of a {@code width} wide view: where a plain full screen has it. */
    public static float flat(float x, float width) {
        double at = 2.0 * x / width - 1; // -1 at the left edge, 1 at the right
        if (!(Math.abs(at) < 1)) return x; // the edges stay where they are, and so does a finger off them
        double sine = Math.sin(0.5 * Math.PI * at);
        double quintic = 0.5 * Math.pow(at, 5) - 1.5 * Math.pow(at, 3) + 2 * at;
        double curved = sine + (quintic - sine) * PROFILE;
        return (float) ((at + (curved - at) * STRENGTH + 1) * width / 2);
    }
}
