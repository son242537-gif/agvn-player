/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.ContextWrapper;

import com.winlator.cmod.contentdialog.DriverRepo;
import com.winlator.cmod.contents.RemoteDriverCatalog;
import com.winlator.cmod.ui.settings.DriverOption;
import com.winlator.cmod.ui.settings.RuntimeSettingsSupportKt;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.BuildersKt;

/** A list that came in part, or is old by now, can be asked for again: "Tải thêm" stays until the list is whole. */
public class AgvnMoreListAgainTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private final Context phone = new ContextWrapper(null) {
        @Override
        public File getCacheDir() {
            return tmp.getRoot();
        }
    };

    @After
    public void tearDown() {
        AgvnMoreList.DRIVERS.forget();
    }

    /** One repository answers and one is gone, which is an answer too; the others may answer later. */
    @Test
    public void whoIsAskedAgain() throws Exception {
        List<String> silent = new ArrayList<>();
        for (int status : new int[]{200, 404, 403, 429, 503, 0}) { // 0: cut off on the way
            try (AgvnPartHost host = new AgvnPartHost("[]".getBytes())) {
                if (status == 0) host.cuts = host.cutAfter = 1;
                else if (status != 200) host.refuse = status;
                RemoteDriverCatalog.load(Collections.singletonList(new DriverRepo("" + status, host.url())), silent);
            }
        }
        assertEquals(Arrays.asList("403", "429", "503", "0"), silent);
    }

    @Test
    public void theListIsWholeOnceAllHaveAnswered() {
        List<String> away = new ArrayList<>(Arrays.asList("B", "C"));
        AgvnMoreList<String> list = new AgvnMoreList<>((context, shown, silent) -> {
            silent.addAll(away);
            return away.contains("A") ? null : "of A";
        });
        list.fetch(phone);
        assertEquals("one of three answers: its part is shown", "of A", list.getFound());
        assertFalse(list.getWhole());

        away.add("A");
        list.fetch(phone);
        assertEquals("nobody answers now: what is shown stays", "of A", list.getFound());
        assertFalse(list.getWhole());

        away.clear();
        list.fetch(phone);
        assertTrue(list.getWhole());
    }

    /** Its owner put another file there after the list came: the old list refuses it until the app ends. */
    @Test
    public void afterAFailedInstallTheListCanBeAskedForAgain() throws Exception {
        AgvnMoreListTest.came(AgvnMoreList.DRIVERS, new ArrayList<>());
        assertTrue(AgvnMoreList.DRIVERS.getWhole());
        try (AgvnPartHost host = new AgvnPartHost(new byte[]{1, 2, 3})) {
            AgvnGithubFile old = AgvnGithubFile.ofRelease(3, "sha256:00");
            DriverOption driver = new DriverOption("T", "T", false, host.url(), old);
            assertNull(BuildersKt.runBlocking(EmptyCoroutineContext.INSTANCE, (scope, done) ->
                    RuntimeSettingsSupportKt.installAdrenoDriver(phone, driver, done)));
            assertEquals("it was downloaded", 1, host.asked.size());
        }
        assertFalse(AgvnMoreList.DRIVERS.getWhole());
    }
}
