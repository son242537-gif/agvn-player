/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.SecureRandom;

/**
 * The key agvn-winhandler.exe 7 knows the app by, new at each start. The helper takes requests on UDP 7946 of the phone,
 * where any app can send, and one of them runs a program as AGVN Player. It gets the key on its command line and drops
 * each packet that does not end with it (app/src/main/cpp/agvn/app-key.h). The key goes only that way, never back: the
 * app's own port may be listened to. An older helper and Winlator's read 64 bytes and lose a longer packet, so they get
 * the requests as before. Pure Java.
 */
public final class AgvnHelperKey {
    static final String FLAG = "/key";
    private static final int REQUEST = 64, SIZE = 8, SINCE = 7;
    private final byte[] key = new byte[SIZE];

    public AgvnHelperKey() {
        new SecureRandom().nextBytes(key);
    }

    /** The buffer the app writes its requests in: 64 bytes, as before, and the key after its limit. */
    public ByteBuffer requests() {
        ByteBuffer buffer = ByteBuffer.allocate(REQUEST + SIZE).order(ByteOrder.LITTLE_ENDIAN);
        System.arraycopy(key, 0, buffer.array(), REQUEST, SIZE);
        buffer.limit(REQUEST);
        return buffer;
    }

    /** How many bytes of that buffer a helper of {@code version} gets (0: Winlator's, or not told yet). */
    public static int length(int version) {
        return version >= SINCE ? REQUEST + SIZE : REQUEST;
    }

    /** {@code starter} (with its flags) and the key; Winlator's helper, which knows no key, as it is. */
    String starter(String starter) {
        if (!starter.startsWith(AgvnRawMouse.EXE)) return starter;
        StringBuilder s = new StringBuilder(starter).append(' ').append(FLAG).append(' ');
        for (byte b : key) s.append(String.format(java.util.Locale.ROOT, "%02x", b));
        return s.toString();
    }

    /** {@code command} for a log: without the key. */
    static String hidden(String command) {
        return command != null ? command.replaceFirst(" " + FLAG + " [0-9a-f]{" + 2 * SIZE + "}", "") : null;
    }
}
