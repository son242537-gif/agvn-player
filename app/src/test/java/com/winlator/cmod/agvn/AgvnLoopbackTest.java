/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Assume;
import org.junit.Test;

import java.io.File;
import java.net.ConnectException;
import java.net.DatagramPacket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** The app's ports for Wine are reached from the phone itself only, not from the Wi-Fi it is on. */
public class AgvnLoopbackTest {
    @Test
    public void theAddressWineSendsTo() {
        assertArrayEquals(new byte[]{127, 0, 0, 1}, AgvnLoopback.address().getAddress());
        assertTrue("IPv4: Wine's side knows no ::1", AgvnLoopback.address() instanceof Inet4Address);
    }

    @Test
    public void aPortThereIsShutOnTheNetwork() throws Exception {
        InetAddress network = null;
        for (NetworkInterface card : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!card.isUp() || card.isLoopback()) continue;
            for (InetAddress a : Collections.list(card.getInetAddresses())) if (a instanceof Inet4Address) network = a;
        }
        try (ServerSocket server = new ServerSocket(0, 0, AgvnLoopback.address())) {
            new Socket(AgvnLoopback.address(), server.getLocalPort()).close();
            Assume.assumeTrue("this PC is on no network", network != null);
            try (Socket other = new Socket()) {
                other.connect(new InetSocketAddress(network, server.getLocalPort()), 3000);
                fail("reached through " + network);
            } catch (ConnectException | java.net.SocketTimeoutException refused) {
                // as it should be
            }
        }
    }

    /** Any app on the phone may hold a port of 127.0.0.2, also one Wine's helper holds on 127.0.0.1. */
    @Test
    public void onlyTheHelpersOwnPacketsAreRead() throws Exception {
        InetAddress other = InetAddress.getByAddress(new byte[]{127, 0, 0, 2});
        assertTrue(AgvnLoopback.sentFrom(7946, new DatagramPacket(new byte[2], 2, AgvnLoopback.address(), 7946)));
        assertFalse(AgvnLoopback.sentFrom(7946, new DatagramPacket(new byte[2], 2, AgvnLoopback.address(), 7945)));
        assertFalse(AgvnLoopback.sentFrom(7946, new DatagramPacket(new byte[2], 2, other, 7946)));
        String receiver = new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/winhandler/WinHandler.java")
                .toPath()), StandardCharsets.UTF_8);
        assertTrue(receiver.contains("AgvnLoopback.sentFrom(CLIENT_PORT, receivePacket)) continue;"));
    }

    /** A socket of the app's made without an address listens on all of them: none is. */
    @Test
    public void noPortOfTheAppIsOpenToTheNetwork() throws Exception {
        Pattern open = Pattern.compile("new (ServerSocket|InetSocketAddress)\\([^,()]*\\)|\\(InetAddress\\) ?null"
                + "|new DatagramSocket\\((?!null\\))[^,()]*\\)");
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(new File("src/main/java").toPath())) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                Matcher m = open.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
                while (m.find()) found.add(file.getFileName() + ": " + m.group());
            }
        }
        assertEquals(Collections.emptyList(), found);
    }
}
