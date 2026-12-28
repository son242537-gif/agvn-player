/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.agvn.AgvnClientQueueTest.FakeSocket;
import com.winlator.cmod.xconnector.XOutputStream;
import com.winlator.cmod.xconnector.XStreamLock;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** {@link AgvnClientQueue} with any mix of events and replies, read in pieces of any size, by a client that stops often. */
public class AgvnClientQueueMixTest {
    private final FakeSocket socket = new FakeSocket(), all = new FakeSocket();
    private final XOutputStream stream = stream(socket), whole = stream(all);

    private static XOutputStream stream(FakeSocket socket) {
        XOutputStream stream = new XOutputStream(64);
        stream.setByteOrder(ByteOrder.LITTLE_ENDIAN);
        stream.agvnQueue = new AgvnClientQueue(socket);
        return stream;
    }

    /** The client reads {@code room} bytes' worth. */
    private void read(int room) {
        socket.room = room;
        while (socket.watched && socket.room > 0) stream.agvnQueue.drain();
    }

    @Test
    public void nothingElseIsLostNorChangesPlace() throws IOException {
        Random random = new Random(7);
        List<byte[]> sent = new ArrayList<>();
        ByteArrayOutputStream copy = new ByteArrayOutputStream();
        int replies = 0;
        for (int i = 0; i < 20000; i++) {
            int kind = random.nextInt(12), size = kind == 11 ? 32 + 4 * random.nextInt(5000) : 32;
            byte[] message = new byte[size];
            random.nextBytes(message);
            message[0] = (byte) (kind < 8 ? 6 : kind == 11 ? 1 : 4);
            if (kind < 8) Arrays.fill(message, 12, 16, (byte) 1); // most moves are in one window, with no button
            if (kind < 7) Arrays.fill(message, 28, 30, (byte) 0);
            if (kind == 11) replies++;
            sent.add(message);
            for (XOutputStream out : new XOutputStream[]{stream, whole}) {
                all.room = Integer.MAX_VALUE;
                try (XStreamLock lock = out.lock()) {
                    out.write(message);
                }
            }
            if (random.nextInt(4) == 0) read(random.nextInt(2000));
            if (random.nextInt(50) == 0) {
                read(Integer.MAX_VALUE); // it catches up, then stops again: the next message is refused whole
                socket.room = 0;
            }
        }
        read(Integer.MAX_VALUE);
        assertTrue(replies > 1000);
        for (byte[] message : sent) copy.write(message);
        assertArrayEquals("one that reads", copy.toByteArray(), all.got.toByteArray());

        byte[] got = socket.got.toByteArray();
        int at = 0, left = 0;
        for (int i = 0; i < sent.size(); i++) {
            byte[] message = sent.get(i);
            if (at + message.length <= got.length && Arrays.equals(message, Arrays.copyOfRange(got, at, at + message.length))) {
                at += message.length;
                continue;
            }
            byte[] next = sent.get(i + 1);
            assertTrue("message " + i, message[0] == 6 && next[0] == 6 && next.length == 32
                    && Arrays.equals(Arrays.copyOfRange(message, 12, 16), Arrays.copyOfRange(next, 12, 16))
                    && Arrays.equals(Arrays.copyOfRange(message, 28, 30), Arrays.copyOfRange(next, 28, 30)));
            left++;
        }
        assertEquals("nothing after the last", got.length, at);
        assertTrue("moves left out: " + left, left > 1000);
    }
}
