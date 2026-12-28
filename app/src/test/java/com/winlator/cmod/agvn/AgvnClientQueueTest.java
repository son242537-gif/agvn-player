/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.xconnector.XOutputStream;
import com.winlator.cmod.xserver.Bitmask;
import com.winlator.cmod.xserver.Window;
import com.winlator.cmod.xserver.events.ButtonPress;
import com.winlator.cmod.xserver.events.ButtonRelease;
import com.winlator.cmod.xserver.events.Event;
import com.winlator.cmod.xserver.events.KeyPress;
import com.winlator.cmod.xserver.events.MotionNotify;

import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** A game that does not read its events (it loads, or the app paused it) holds no thread, and loses no event it needs. */
public class AgvnClientQueueTest {
    private static final int LEFT = 1 << 8;

    /** Takes {@code room} bytes, then none until the client reads. */
    static final class FakeSocket implements AgvnClientQueue.Socket {
        final ByteArrayOutputStream got = new ByteArrayOutputStream();
        int room;
        boolean watched, gone;

        @Override
        public int send(ByteBuffer data, int offset, int length) {
            if (gone) return -1;
            int taken = Math.min(room, length);
            for (int i = 0; i < taken; i++) got.write(data.get(offset + i));
            room -= taken;
            return taken;
        }

        @Override
        public void watch(boolean on) {
            watched = on;
        }
    }

    private final Window root = window(1), game = window(0x200001), other = window(0x200002);
    private final FakeSocket socket = new FakeSocket();
    private final XOutputStream stream = new XOutputStream(64);
    private short sequence;

    @Before
    public void queue() {
        stream.setByteOrder(ByteOrder.LITTLE_ENDIAN);
        stream.agvnQueue = new AgvnClientQueue(socket);
    }

    private static Window window(int id) {
        return new Window(id, null, 0, 0, 640, 480, null);
    }

    private void send(Event event) throws IOException {
        event.send(++sequence, stream);
    }

    private void move(Window window, int x, int state) throws IOException {
        send(new MotionNotify(false, root, window, null, (short) x, (short) 0, (short) x, (short) 0, new Bitmask(state)));
    }

    private void press(int x) throws IOException {
        send(new ButtonPress((byte) 1, root, game, null, (short) x, (short) 0, (short) x, (short) 0, new Bitmask(0)));
    }

    private void release(int x) throws IOException {
        send(new ButtonRelease((byte) 1, root, game, null, (short) x, (short) 0, (short) x, (short) 0, new Bitmask(LEFT)));
    }

    /** The client reads {@code room} bytes' worth: the connector's thread is woken as long as the socket is watched. */
    private void read(int room) {
        socket.room = room;
        while (socket.watched && socket.room > 0) stream.agvnQueue.drain();
    }

    /** "M12": a move to x 12, "P" and "R": the button, "K": a key. */
    private String got() {
        StringBuilder text = new StringBuilder();
        ByteBuffer events = ByteBuffer.wrap(socket.got.toByteArray()).order(ByteOrder.LITTLE_ENDIAN);
        int last = 0;
        for (int at = 0; at < events.limit(); at += 32) {
            assertTrue("Xlib gives up when the numbers go back", events.getShort(at + 2) > last);
            last = events.getShort(at + 2);
            text.append("..KkPRM".charAt(events.get(at))).append(events.getShort(at + 20)).append(' ');
        }
        return text.toString().trim();
    }

    @Test
    public void aClientThatReadsGetsEveryMoveAtOnce() throws IOException {
        socket.room = 1000;
        for (int x = 1; x <= 3; x++) move(game, x, 0);
        press(3);
        assertEquals("M1 M2 M3 P3", got());
        assertFalse(socket.watched);
    }

    @Test
    public void aStalledOneGetsAllButTheMovesBetween() throws IOException {
        socket.room = 64;
        for (int x = 1; x <= 9; x++) move(game, x, 0);
        press(9);
        for (int x = 10; x <= 19; x++) move(game, x, LEFT);
        release(19);
        send(new KeyPress((byte) 38, root, game, null, (short) 19, (short) 0, (short) 19, (short) 0, new Bitmask(0)));
        for (int x = 20; x <= 500; x++) move(game, x, 0);
        assertEquals("nobody waited", "M1 M2", got());
        assertTrue(socket.watched);
        read(100000);
        assertEquals("M1 M2 M9 P9 M19 R19 K19 M500", got());
        assertFalse("all of it is sent", socket.watched);
        move(game, 501, 0);
        assertTrue("at once again", got().endsWith("M500 M501"));
        socket.room = 0;
        for (int x = 502; x <= 509; x++) move(game, x, 0);
        read(100000);
        assertTrue("it stopped reading again", got().endsWith("M500 M501 M509"));
    }

    @Test
    public void aMoveInAnotherWindowOrWithAnotherButtonStays() throws IOException {
        move(game, 1, 0);
        move(other, 2, 0);
        move(other, 3, LEFT);
        move(other, 4, LEFT);
        move(game, 5, LEFT);
        read(100000);
        assertEquals("M1 M2 M4 M5", got());
    }

    @Test
    public void aMoveTheClientHasAPartOfStays() throws IOException {
        move(game, 1, 0);
        read(10);
        move(game, 2, 0);
        move(game, 3, 0);
        read(100000);
        assertEquals("M1 M3", got());
    }

    @Test
    public void aClientThatHasGoneIsLeftAlone() throws IOException {
        move(game, 1, 0);
        socket.gone = true;
        stream.agvnQueue.drain();
        assertFalse(socket.watched);
        socket.gone = false;
        stream.agvnQueue.close();
        socket.room = 1000;
        move(game, 2, 0);
        assertEquals("its socket's number is the next client's", "", got());
    }

    @Test
    public void thePlayerCanHaveTheOldWayBack() {
        EnvVars variables = new EnvVars();
        assertTrue(AgvnClientQueue.wanted(null) && AgvnClientQueue.wanted(variables));
        variables.put(AgvnClientQueue.ENV, "0");
        assertFalse(AgvnClientQueue.wanted(variables));
    }

    /** What a unit test cannot run: a queue nobody drains, or a send that waits, would stop every game. */
    @Test
    public void theConnectorSendsWithoutWaitingAndDrains() throws IOException {
        String epoll = read("src/main/cpp/winlator/xconnector_epoll.c");
        String send = epoll.substring(epoll.indexOf("ClientSocket_agvnSend("));
        assertTrue(send.substring(0, send.indexOf("\n}")).contains("MSG_DONTWAIT"));
        String loop = epoll.substring(epoll.indexOf("XConnectorEpoll_doEpollIndefinitely("));
        assertTrue(loop.substring(0, loop.indexOf("\n}")).contains("\"agvnHandleWritable\", \"(I)V\""));
        String connector = read("src/main/java/com/winlator/cmod/xconnector/XConnectorEpoll.java");
        assertTrue(connector.contains("private void agvnHandleWritable(int fd)"));
        int closed = connector.indexOf("agvnQueue.close()");
        assertTrue("before its number is free", closed > 0 && closed < connector.indexOf("closeFd(client.clientSocket.fd)"));
        assertTrue(read("src/main/java/com/winlator/cmod/xenvironment/components/XServerComponent.java")
                .contains("connector.agvnQueues = AgvnClientQueue.wanted("));
    }

    private static String read(String path) throws IOException {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8).replace("\r", "");
    }
}
