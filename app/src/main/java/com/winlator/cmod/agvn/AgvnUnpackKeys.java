/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.agvn.AgvnUnpackException.Reason;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The passwords an archive is tried with before the player is asked: the one given with it (the outer archive's, for
 * one found inside it), those that opened archives before ({@link AgvnPasswords}), then what the player copied last, as
 * a rule from the game's page. The one that opens it is remembered. Pure Java (JVM-testable); slow, never on the main
 * thread.
 */
final class AgvnUnpackKeys {
    interface Unpacker {
        /** Throws {@link Reason#NEED_PASSWORD} or {@link Reason#WRONG_PASSWORD} when {@code password} is not the archive's. */
        AgvnUnpack.Result unpack(String password) throws AgvnUnpackException;
    }

    /**
     * A wrong password shows at once in most archives, in some only after their first file, however big that is: no
     * remembered one is tried after the first of these times, and nothing any more after the second.
     */
    private static final long SAVED_MS = 4_000, COPIED_MS = 10_000;
    /** A longer copied text is no password. */
    private static final int LONGEST = 100;

    private final Unpacker unpacker;
    private final AgvnPasswords saved;
    private final Set<String> tried = new HashSet<>();
    private final long start = System.nanoTime();
    /** The password that opened the archive; null when none was needed. */
    String opened;

    AgvnUnpackKeys(Unpacker unpacker, AgvnPasswords saved) {
        this.unpacker = unpacker;
        this.saved = saved;
    }

    /**
     * Unpacks without asking. {@code given}: tried first, null for none. {@code trying}: told before each remembered one
     * is tried: a wrong one can take as long as unpacking the first file. {@code copied}: gives what the player copied
     * last or null; called once, and only when nothing else opens the archive (Android tells the player of it).
     */
    AgvnUnpack.Result guess(String given, Runnable trying, Supplier<String> copied) throws AgvnUnpackException {
        AgvnUnpackException locked;
        try {
            tried.add(given);
            AgvnUnpack.Result result = unpacker.unpack(given);
            opened = given;
            return result;
        } catch (AgvnUnpackException e) {
            if (!asks(e)) throw e;
            locked = e;
        }
        for (String password : saved.read()) {
            if (late(SAVED_MS)) break;
            if (!tried.contains(password)) trying.run();
            AgvnUnpack.Result result = tryOne(password);
            if (result != null) return result;
        }
        String text = late(COPIED_MS) ? null : AgvnArchiveNames.trimPassword(copied.get());
        if (text != null && text.length() <= LONGEST && text.indexOf('\n') < 0) {
            AgvnUnpack.Result result = tryOne(text);
            if (result != null) return result;
        }
        throw locked;
    }

    /** Unpacks with the password the player typed. */
    AgvnUnpack.Result typed(String password) throws AgvnUnpackException {
        AgvnUnpack.Result result = unpacker.unpack(password);
        opened = password;
        saved.remember(password);
        return result;
    }

    /** Null when {@code password} is not the archive's. */
    private AgvnUnpack.Result tryOne(String password) throws AgvnUnpackException {
        if (!tried.add(password)) return null;
        try {
            return typed(password);
        } catch (AgvnUnpackException e) {
            if (!asks(e)) throw e;
            return null;
        }
    }

    private static boolean asks(AgvnUnpackException e) {
        return e.reason == Reason.NEED_PASSWORD || e.reason == Reason.WRONG_PASSWORD;
    }

    private boolean late(long ms) {
        return System.nanoTime() - start > ms * 1_000_000;
    }
}
