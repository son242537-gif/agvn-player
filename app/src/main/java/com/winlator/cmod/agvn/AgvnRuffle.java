/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * Ruffle 0.8.0 (MIT or Apache 2.0, https://ruffle.rs), a Flash player in WebAssembly, for {@link AgvnFlashGame}: the web
 * package its project publishes, as it is ({@link AgvnEnginePart}).
 */
final class AgvnRuffle {
    /**
     * Not published yet: docs/agvn/thanh-phan-tai-khi-can.md says where the file is and how the two values missing here
     * are written once {@link AgvnParts#TAG} holds it. Size 0 keeps every Flash game as it was.
     */
    static final AgvnParts.Part PART = new AgvnParts.Part("Ruffle 0.8.0", "ruffle-0.8.0-web-selfhosted.zip", 0, "", false);
    static final AgvnEnginePart WEB = new AgvnEnginePart(PART, "ruffle", 48L << 20);

    private AgvnRuffle() {}
}
