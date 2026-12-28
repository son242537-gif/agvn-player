/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;

public class AgvnPasswordsTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void theLastOneUsedComesFirstAndOnlyAFewAreKept() {
        File file = new File(tmp.getRoot(), "nho.txt");
        AgvnPasswords saved = new AgvnPasswords(file);
        assertFalse(saved.any());
        assertEquals(Collections.emptyList(), saved.read());
        saved.remember("mật khẩu 1");
        saved.remember(" có dấu cách \r\n");
        assertTrue(saved.any());
        assertEquals("read again from the phone", Arrays.asList(" có dấu cách ", "mật khẩu 1"), new AgvnPasswords(file).read());
        saved.remember("mật khẩu 1");
        saved.remember("mật khẩu 1");
        saved.remember("\n");
        assertEquals("each once", Arrays.asList("mật khẩu 1", " có dấu cách "), saved.read());
        for (int i = 0; i < 9; i++) saved.remember("m" + i);
        assertEquals(AgvnPasswords.KEPT, saved.read().size());
        assertEquals("m8", saved.read().get(0));
        saved.forget();
        assertFalse(saved.any());
        assertFalse(file.exists());
        assertEquals(Collections.emptyList(), saved.read());
    }

    @Test
    public void aPlaceThatCannotBeWrittenOnlyForgets() {
        AgvnPasswords saved = new AgvnPasswords(new File(tmp.getRoot(), "khong-co/nho.txt"));
        saved.remember("pw");
        assertEquals(Collections.emptyList(), saved.read());
    }
}
