/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Where the app's ports for Wine listen: 127.0.0.1, which only programs on this phone reach. WinHandler (UDP 7947),
 * MidiHandler (UDP 7942) and {@link AgvnWinePort} (TCP 20000) listened on every address, so while a game ran anyone on
 * the same Wi-Fi could open a page on the phone, read what it had copied, or send packets a game's helper never sends.
 * <p>
 * Not InetAddress.getLoopbackAddress(): Android answers ::1, and Wine's side of the three sends to 127.0.0.1.
 */
public final class AgvnLoopback {
    private AgvnLoopback() {}

    public static InetAddress address() {
        try {
            return InetAddress.getByAddress("localhost", new byte[]{127, 0, 0, 1});
        } catch (UnknownHostException e) { // thrown only for an address that is not 4 or 16 bytes
            throw new IllegalStateException(e);
        }
    }

    /** True for a packet from {@code port} of 127.0.0.1 itself: another app may hold that port on 127.0.0.2. */
    public static boolean sentFrom(int port, DatagramPacket packet) {
        return packet.getPort() == port && address().equals(packet.getAddress());
    }
}
