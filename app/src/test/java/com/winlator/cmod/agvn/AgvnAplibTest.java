/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class AgvnAplibTest {
    /** What a packer of others made: letters as they are, copies of one byte and short copies. */
    private static final byte[] FOX = "T\0he quick\u00ecb\u000erown\u00cef\u00aex\u0080jumps\u00ed\u00e4veur`t?lazy\u00ead\u00feg\u00c0\0"
            .getBytes(StandardCharsets.ISO_8859_1);

    @Test
    public void aBlockOfAnotherPackerIsRead() throws Exception {
        assertEquals("The quick brown fox jumps over the lazy dog", new String(AgvnAplib.unpack(FOX, 1000), StandardCharsets.US_ASCII));
    }

    @Test
    public void longCopiesAndTheLastDistance() throws Exception {
        Bits b = new Bits('a').literal('b').literal('c');
        b.bits("10").number(3).raw(3).number(7); // from 3 back, under 128: 7 + 2 bytes
        b.literal('d');
        b.bits("10").number(2).number(4); // the same distance once more
        b.bits("111").bits("0000"); // a zero
        assertArrayEquals("abcabcabcabcdbcdb\0".getBytes(StandardCharsets.US_ASCII), AgvnAplib.unpack(b.end(), 100));
    }

    @Test
    public void aDamagedBlockIsAnErrorAndNeverMoreThanTheFile() {
        for (byte[] bad : new byte[][]{Arrays.copyOf(FOX, 20), new Bits('a').bits("110").raw(9 << 1).end(), {}}) {
            try {
                AgvnAplib.unpack(bad, 1000);
                fail();
            } catch (IOException expected) {
                // no garbage, no crash
            }
        }
        try {
            AgvnAplib.unpack(FOX, 10);
            fail();
        } catch (IOException expected) {
            // a block that says more than its file has
        }
    }

    /** Writes a block by hand: the tag byte stands where its first bit is needed. */
    static final class Bits {
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private byte[] out;
        private int tagAt = -1, used = 8;

        Bits(int first) {
            raw(first);
        }

        Bits bits(String bits) {
            for (char c : bits.toCharArray()) {
                if (used == 8) {
                    tagAt = bytes.size();
                    bytes.write(0);
                    used = 0;
                }
                if (c == '1') {
                    out = bytes.toByteArray();
                    out[tagAt] |= (byte) (0x80 >> used);
                    bytes.reset();
                    bytes.write(out, 0, out.length);
                }
                used++;
            }
            return this;
        }

        Bits raw(int b) {
            bytes.write(b);
            return this;
        }

        Bits literal(int b) {
            return bits("0").raw(b);
        }

        Bits number(int n) {
            String binary = Integer.toBinaryString(n);
            for (int i = 1; i < binary.length(); i++) bits(binary.charAt(i) + (i + 1 < binary.length() ? "1" : "0"));
            return this;
        }

        byte[] end() {
            return bits("110").raw(0).bytes.toByteArray();
        }
    }
}
