/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.BufferOverflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only the app's requests are taken by agvn-winhandler.exe, not another app's to the same port. */
public class AgvnHelperKeyTest {
    private static byte[] sent(ByteBuffer requests, int version) {
        return Arrays.copyOf(requests.array(), AgvnHelperKey.length(version));
    }

    @Test
    public void theHelperIsToldTheKeyEachRequestEndsWith() {
        AgvnHelperKey key = new AgvnHelperKey();
        Matcher told = Pattern.compile("agvn-winhandler\\.exe /key ([0-9a-f]{16})").matcher(key.starter(AgvnRawMouse.EXE));
        assertTrue(told.matches());
        ByteBuffer requests = key.requests();
        requests.put(new byte[]{2, 7, 7});
        byte[] packet = sent(requests, 7);
        assertEquals(72, packet.length);
        StringBuilder end = new StringBuilder();
        for (byte b : Arrays.copyOfRange(packet, 64, 72)) end.append(String.format("%02x", b));
        assertEquals(told.group(1), end.toString());
        assertArrayEquals("the request itself, as before", new byte[]{2, 7, 7, 0}, Arrays.copyOf(packet, 4));
    }

    @Test
    public void aNewKeyAtEachStart() {
        assertFalse(new AgvnHelperKey().starter(AgvnRawMouse.EXE).equals(new AgvnHelperKey().starter(AgvnRawMouse.EXE)));
    }

    /** They read 64 bytes and lose a longer packet: touches and the process list would be gone. */
    @Test
    public void winlatorsHelperAndAnOlderOneGetTheirRequestsAsBefore() {
        assertEquals("winhandler.exe", new AgvnHelperKey().starter(AgvnRawMouse.WINLATOR_EXE));
        for (int version = 0; version < 7; version++) assertEquals(64, AgvnHelperKey.length(version));
    }

    @Test
    public void theKeyStaysBesideTheOtherFlags() {
        String starter = new AgvnHelperKey().starter(AgvnHeapPad.starter(AgvnRawMouse.EXE, "SRPG_STUDIO"));
        assertTrue(starter, starter.matches("agvn-winhandler\\.exe /heappad /key [0-9a-f]{16}"));
        AgvnHeapPad.takeNote();
    }

    /** A request too long to fit still fails, as with 64 bytes, instead of writing over the key. */
    @Test(expected = BufferOverflowException.class)
    public void aLongRequestDoesNotReachTheKey() {
        ByteBuffer requests = new AgvnHelperKey().requests();
        requests.rewind();
        requests.put(new byte[65]);
    }

    /** moi-truong.txt is in the log a player sends. */
    @Test
    public void theLogHasTheCommandWithoutTheKey() {
        String rest = " /dir D:\\\\Game \"Game.exe\" /key 1";
        String command = "wine explorer /desktop=shell,1280x720 " + new AgvnHelperKey().starter(AgvnRawMouse.EXE) + rest;
        assertEquals("wine explorer /desktop=shell,1280x720 agvn-winhandler.exe" + rest, AgvnHelperKey.hidden(command));
        assertNull(AgvnHelperKey.hidden(null));
    }

    /** The exe itself: scripts/agvn/winhandler/test/key-test.py. */
    @Test
    public void openingAFileDoesNotGoOnToEndAProgram() throws Exception {
        String source = new String(Files.readAllBytes(new File("src/main/cpp/winlator/winhandler.c").toPath()),
                StandardCharsets.UTF_8);
        assertTrue(Pattern.compile("handleExec\\(buffer \\+ 5, len - 5\\);\\s+break;").matcher(source).find());
    }

    /** The exe in the assets is built apart from the app: an older one would take /key for the game and start nothing. */
    @Test
    public void theShippedHelperKnowsTheKey() throws Exception {
        String exe = new String(Files.readAllBytes(new File("src/main/assets/agvn/" + AgvnRawMouse.EXE).toPath()),
                StandardCharsets.ISO_8859_1);
        String flag = new String((AgvnHelperKey.FLAG + "\0").getBytes(StandardCharsets.UTF_16LE), StandardCharsets.ISO_8859_1);
        assertTrue(exe.contains(flag));
        String source = new String(Files.readAllBytes(new File("src/main/cpp/winlator/winhandler.c").toPath()),
                StandardCharsets.UTF_8);
        Matcher version = Pattern.compile("#define AGVN_VERSION (\\d+)").matcher(source);
        assertTrue(version.find());
        assertEquals("the helper of this source gets the key", 72, AgvnHelperKey.length(Integer.parseInt(version.group(1))));
    }
}
