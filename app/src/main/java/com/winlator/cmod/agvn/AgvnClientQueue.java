/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.core.EnvVars;

import java.nio.ByteBuffer;

/**
 * What a client of the X server has not read yet. Wine reads a window's events in that window's own thread: a game that
 * loads there for seconds, or that the app paused, reads none. The app wrote each event with a call that waits for
 * room, and a socket has room for a few hundred. The thread that sent the next one then stood still: the UI thread for
 * a touch, holding the window lock every other client needs. The app hung with the game until it read again.
 *
 * Now what the socket does not take waits here, in order, and is sent when the client reads again
 * ({@code XConnectorEpoll.agvnHandleWritable}). Keys, clicks, window changes and replies are never left out. The one thing
 * that is: a pointer move whose very next message is a newer move, in the same window with the same buttons and keys
 * held. The client loses the way between the two points, not where the pointer is, nor where it was at a click.
 */
public final class AgvnClientQueue {
    static final String ENV = "AGVN_XQUEUE";
    private static final int EVENT = 32, WINDOW_AT = 12, STATE_AT = 28; // an X11 event's size, and two fields of a move
    private static final byte MOVE = 6; // MotionNotify; a reply starts with 1, an error with 0
    private static final int ROOM = 4096;

    /** The client's end of the connection. Neither call waits. */
    public interface Socket {
        /** How many bytes it took: 0 when it is full, -1 when the client has gone. */
        int send(ByteBuffer data, int offset, int length);

        /** Whether {@link #drain} is to be called while the socket takes data. */
        void watch(boolean on);
    }

    private final Socket socket;
    private ByteBuffer waiting; // from position to limit; null: the client has it all
    private int lastMove = -1; // where the last message waiting starts, when it is a pointer move
    private boolean closed;

    public AgvnClientQueue(Socket socket) {
        this.socket = socket;
    }

    /** "0" in the container's or the game's variables: the app waits for a client as it did before. */
    public static boolean wanted(EnvVars env) {
        return env == null || !env.get(ENV).equals("0");
    }

    /** One whole message, or several: sent now as far as the client takes it, the rest later. */
    public synchronized void send(ByteBuffer message) {
        if (closed) return;
        int taken = 0;
        if (waiting == null) {
            taken = socket.send(message, message.position(), message.remaining());
            if (taken < 0 || taken == message.remaining()) return; // gone: its connection is closed when it is read
            message.position(message.position() + taken);
            waiting = room(message.remaining(), message);
            lastMove = -1; // it was a place in the buffer before this one
            socket.watch(true);
        }
        boolean move = taken == 0 && message.remaining() == EVENT && message.get(message.position()) == MOVE;
        if (!move || !replacesLast(message)) lastMove = move ? waiting.limit() : -1;
        else waiting.limit(lastMove);
        append(message);
    }

    /** The client reads again: more of what waits. Called until nothing does. */
    public synchronized void drain() {
        int taken = waiting == null ? -1 : socket.send(waiting, waiting.position(), waiting.remaining());
        if (taken >= 0 && taken < waiting.remaining()) {
            waiting.position(waiting.position() + taken);
            return;
        }
        waiting = null;
        socket.watch(false);
    }

    /** Before the socket is closed: its number may be the next client's, and a thread may still have an event to send. */
    public synchronized void close() {
        closed = true;
        waiting = null;
    }

    /** False once the client got a part of the last move. */
    private boolean replacesLast(ByteBuffer move) {
        int at = move.position();
        return lastMove >= waiting.position()
                && move.getInt(at + WINDOW_AT) == waiting.getInt(lastMove + WINDOW_AT)
                && move.getShort(at + STATE_AT) == waiting.getShort(lastMove + STATE_AT);
    }

    private void append(ByteBuffer message) {
        int start = waiting.position(), end = waiting.limit(), length = message.remaining();
        if (waiting.capacity() - end < length) {
            ByteBuffer larger = room(end - start + length, waiting);
            larger.limit(end - start);
            larger.duplicate().put(waiting);
            waiting = larger;
            if (lastMove >= 0) lastMove -= start;
            end -= start;
        }
        waiting.limit(end + length);
        ByteBuffer tail = waiting.duplicate();
        tail.position(end);
        tail.put(message);
    }

    /** Empty, for twice {@code length}; numbers read as in {@code like}. */
    private static ByteBuffer room(int length, ByteBuffer like) {
        ByteBuffer room = ByteBuffer.allocateDirect(Math.max(ROOM, 2 * length)).order(like.order());
        room.limit(0);
        return room;
    }
}
