/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.Callback;
import com.winlator.cmod.core.ProcessHelper;

import org.junit.Test;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Android 18 blocks the hidden field the app read a started process' pid from. */
public class AgvnProcessPidTest {
    private abstract static class Started extends Process {
        @Override public OutputStream getOutputStream() { return null; }
        @Override public InputStream getInputStream() { return null; }
        @Override public InputStream getErrorStream() { return null; }
        @Override public int waitFor() { return 0; }
        @Override public int exitValue() { return 0; }
        @Override public void destroy() {}
    }

    /** An Android with Process.pid() (API 37.2); its hidden field no longer tells. */
    private static final class New extends Started {
        public long pid() { return 4321; }
    }

    /** An older one: the hidden field alone. */
    private static final class Old extends Started {
        private final int pid = 1234;
    }

    private static final class Neither extends Started {}

    private static final class Broken extends Started {
        private final int pid = 1234;
        public long pid() { throw new IllegalStateException("blocked"); }
    }

    private static Method pid() throws NoSuchMethodException {
        return Process.class.getMethod("pid");
    }

    @Test
    public void thePublicMethodWhereAndroidHasIt() throws Exception {
        assertEquals(4321, AgvnProcessPid.of(new New(), pid()));
        assertEquals("looked up on this Java, which has it", 4321, AgvnProcessPid.of(new New()));
    }

    @Test
    public void theHiddenFieldOnAnOlderAndroid() {
        assertEquals(1234, AgvnProcessPid.of(new Old(), null));
    }

    @Test
    public void theFieldWhenTheMethodFails() throws Exception {
        assertEquals(1234, AgvnProcessPid.of(new Broken(), pid()));
        assertEquals("a process class without its own pid()", 1234, AgvnProcessPid.of(new Old(), pid()));
    }

    /** It threw, and the game's output was not read nor its end told. */
    @Test
    public void neitherIsNoPidAndNoException() throws Exception {
        assertEquals(-1, AgvnProcessPid.of(new Neither(), null));
        assertEquals(-1, AgvnProcessPid.of(new Neither(), pid()));
        assertEquals(-1, AgvnProcessPid.of(new Neither()));
    }

    /** ProcessHelper.exec with a real process: its pid, what it writes and the code it ends with. */
    @Test
    public void aStartedProcessIsReadToItsEnd() throws Exception {
        boolean windows = File.separatorChar == '\\';
        List<String> lines = Collections.synchronizedList(new ArrayList<>());
        CompletableFuture<Integer> end = new CompletableFuture<>();
        Callback<String> output = lines::add;
        ProcessHelper.addDebugCallback(output);
        try {
            int pid = ProcessHelper.exec(windows ? "cmd.exe /c ver" : "uname -s", new String[0], null, end::complete);
            assertTrue("pid " + pid, pid > 0);
            assertEquals(0, (int) end.get(60, TimeUnit.SECONDS));
            for (int i = 0; i < 100 && lines.isEmpty(); i++) Thread.sleep(50);
            assertTrue(lines.toString(), lines.stream().anyMatch(line -> line.contains(windows ? "Windows" : "n")));
        } finally {
            ProcessHelper.removeDebugCallback(output);
        }
    }
}
