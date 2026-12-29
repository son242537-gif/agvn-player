/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** "Chia sẻ cấu hình" on one phone, "Nhận cấu hình" on another ({@link AgvnConfigRead}). */
public class AgvnConfigReadTest {
    private static final String DEVICE = "AGVN Player: thông tin máy\nGPU: Adreno (TM) 830\n";
    private final Map<String, String> theirs = new LinkedHashMap<>(), mine = new LinkedHashMap<>(), here = new LinkedHashMap<>();

    @Before
    public void bothPhonesHaveTheSameEnvironment() {
        here.put("wineVersion", "proton-9.0-arm64ec");
        here.put("screenSize", "1280x720");
        here.put("dxwrapper", "dxvk");
        here.put("dxwrapperConfig", "version=2.4.1,framerate=0,async=0");
        here.put("graphicsDriverConfig", "vulkanVersion=1.3;version=turnip26.0.0");
        here.put("envVars", "WINEESYNC=1");
    }

    private AgvnConfigRead sent(String keys) {
        AgvnConfigRead read = AgvnConfigRead.of(AgvnConfigShare.compose("Wizard School", "UNITY", "", theirs, here, keys, DEVICE));
        assertNotNull(read);
        return read;
    }

    private AgvnConfigRead.Changes got(boolean sameGpu) {
        return sent(null).changes(mine, here, sameGpu, false);
    }

    @Test
    public void whatOnePhoneSendsTheOtherGets() {
        theirs.put("screenSize", "960x544");
        theirs.put("nativeFpsLimit", "30");
        theirs.put("dxwrapperConfig", "version=1.10.3,framerate=30,async=1");
        theirs.put("envVars", "DXVK_FRAME_RATE=30\nWINEESYNC=1");
        theirs.put("execArgs", "-force-d3d11-singlethreaded");
        theirs.put("lc_all", "ja_JP.UTF-8");
        AgvnConfigRead read = sent(null);
        assertEquals("Wizard School", read.game);
        assertEquals("UNITY", read.engine);
        assertEquals("wine", read.runner);
        assertEquals("Adreno (TM) 830", read.gpu);
        assertEquals("proton-9.0-arm64ec", read.wine);
        AgvnConfigRead.Changes changes = read.changes(mine, here, true, false);
        assertEquals(Collections.emptyList(), changes.left);
        theirs.put("envVars", "DXVK_FRAME_RATE=30 WINEESYNC=1");
        assertEquals(theirs, changes.settings);
        mine.putAll(changes.settings);
        assertTrue("taken twice: nothing is left to change", read.changes(mine, here, true, false).settings.isEmpty());
    }

    @Test
    public void whatTheFriendLeavesToTheEnvironmentReplacesMyOwn() {
        mine.put("dxwrapper", "wined3d");
        mine.put("nativeFpsLimit", "60");
        theirs.put("screenSize", "960x544");
        AgvnConfigRead.Changes changes = got(true);
        assertEquals("dxvk", changes.settings.get("dxwrapper"));
        assertFalse("the text does not name it", changes.settings.containsKey("nativeFpsLimit"));
        assertNull("\"Chạy nhẹ\" asks no environment", sent(null).changes(mine, here, true, true).settings.get("dxwrapper"));
    }

    @Test
    public void aMessageOfAChatAppIsReadToo() {
        theirs.put("screenSize", "960x544");
        String text = "[21:04] Minh: " + AgvnConfigShare.compose("Wizard School", "UNITY", "", theirs, here, null, DEVICE).replace("\n", "  \r\n");
        AgvnConfigRead read = AgvnConfigRead.of(java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD));
        assertNotNull(read);
        assertEquals("960x544", read.changes(mine, here, true, false).settings.get("screenSize"));
        assertNull(AgvnConfigRead.of("Chào bạn, game này hay lắm"));
        assertNull("only the first line came through", AgvnConfigRead.of(AgvnConfigShare.HEAD + "\nGame: Wizard School\n"));
        assertNull(AgvnConfigRead.of(""));
    }

    @Test
    public void nothingStrangeGetsIn() {
        theirs.put("execArgs", "-popupwindow & cmd /c del C:\\x -screen-width 800");
        theirs.put("envVars", "DXVK_FRAME_RATE=30 LD_PRELOAD=/sdcard/x.so WINEDLLOVERRIDES=d3d11=n BROKEN");
        theirs.put("dxwrapperConfig", "version=../../x,framerate=30,path=/sdcard");
        theirs.put("screenSize", "99999x1");
        theirs.put("Exec", "wine C:\\x.exe");
        theirs.put("audioDriver", "$(reboot)");
        mine.put("envVars", "MY_OWN=1");
        AgvnConfigRead.Changes changes = got(true);
        assertEquals("-popupwindow -screen-width 800", changes.settings.get("execArgs"));
        assertEquals("MY_OWN=1 DXVK_FRAME_RATE=30", changes.settings.get("envVars"));
        assertEquals("version=2.4.1,framerate=30,async=0", changes.settings.get("dxwrapperConfig"));
        for (String key : Arrays.asList("screenSize", "Exec", "audioDriver")) {
            assertFalse(key, changes.settings.containsKey(key));
            assertTrue(key, changes.left.contains(key));
        }
        for (String name : Arrays.asList("LD_PRELOAD", "BROKEN", "version", "path", "&", "cmd")) assertTrue(name, changes.left.contains(name));
    }

    @Test
    public void theGamesOwnArgumentsStay() {
        mine.put("execArgs", "-popupwindow -lang=vi -screen-width 800");
        theirs.put("execArgs", "-lang=vi -popupwindow -force-gfx-direct");
        AgvnConfigRead.Changes changes = got(true);
        assertEquals("-popupwindow -lang=vi -force-gfx-direct", changes.settings.get("execArgs"));
        assertEquals("both games have it: nothing strange", Collections.emptyList(), changes.left);
        mine.putAll(changes.settings);
        assertFalse("in another order, but the same", got(true).settings.containsKey("execArgs"));
        theirs.put("execArgs", "-lang=en");
        changes = got(true);
        assertFalse("nothing the app knows", changes.settings.containsKey("execArgs"));
        assertEquals(Collections.singletonList("-lang=en"), changes.left);
        mine.put("execArgs", "-lang=en -force-vulkan");
        assertEquals("what was added here goes", "-lang=en", got(true).settings.get("execArgs"));
        theirs.put("execArgs", "-lang=en -force-d3d11 -screen-width 1920 -popupwindow");
        changes = got(false);
        assertEquals("how another phone draws is its own", "-lang=en -force-vulkan -popupwindow", changes.settings.get("execArgs"));
        assertTrue(changes.left.toString(), changes.left.isEmpty());
    }

    @Test
    public void howTheGameIsDrawnIsOneRow() {
        Map<String, String> settings = new LinkedHashMap<>();
        settings.put("dxwrapperConfig", "version=1.10.3");
        assertEquals(Collections.singletonList("dxwrapperConfig"), AgvnConfigLabels.rows(settings, 8));
        settings.put("dxwrapper", "wined3d");
        settings.put("startupSelection", "1");
        settings.put(AgvnScreenFit.EXTRA_FIT, "");
        assertEquals(Collections.singletonList("dxwrapper"), AgvnConfigLabels.rows(settings, 8));
        assertEquals("the versions go with that row", 1, AgvnConfigLabels.more(settings, Collections.singletonList("dxwrapper")));
        assertEquals(2, AgvnConfigLabels.more(settings, AgvnConfigLabels.rows(settings, 0)));
    }

    @Test
    public void anotherGpuKeepsItsDriver() {
        theirs.put("graphicsDriverConfig", "vulkanVersion=1.3;version=turnip25.1.0");
        theirs.put("envVars", "TU_DEBUG=sysmem DXVK_FRAME_RATE=30");
        theirs.put("nativeFpsLimit", "30");
        theirs.put("execArgs", "-popupwindow");
        AgvnConfigRead.Changes changes = got(false);
        assertFalse(changes.settings.containsKey("graphicsDriverConfig"));
        assertFalse("what his phone is strong enough for", changes.settings.containsKey("nativeFpsLimit"));
        assertEquals("-popupwindow", changes.settings.get("execArgs"));
        assertEquals("DXVK_FRAME_RATE=30", changes.settings.get("envVars"));
        assertTrue(changes.phone > 0);
        assertTrue("the same GPU takes it", got(true).settings.get("graphicsDriverConfig").contains("turnip25.1.0"));
    }

    @Test
    public void theFixOfThisPhonesBarsStays() {
        String hint = AgvnTurnipChips.FEATURES + "=" + AgvnTurnipChips.HINT_ON;
        mine.put("envVars", hint);
        theirs.put("envVars", "DXVK_FRAME_RATE=30");
        assertEquals(hint + " DXVK_FRAME_RATE=30", got(true).settings.get("envVars"));
        mine.remove("envVars");
        theirs.put("envVars", hint + " DXVK_FRAME_RATE=30");
        AgvnConfigRead.Changes changes = got(true);
        assertEquals("DXVK_FRAME_RATE=30", changes.settings.get("envVars"));
        assertTrue("and the player is told", changes.left.contains(AgvnTurnipChips.FEATURES));
    }

    @Test
    public void aKeySetTravelsWithItsKeys() {
        String keys = "{\"id\":7,\"name\":\"Phím của Minh\",\"cursorSpeed\":1,\"elements\":[{\"type\":\"BUTTON\",\"shape\":\"CIRCLE\","
                + "\"bindings\":[\"KEY_Z\",\"NONE\",\"NONE\",\"NONE\"],\"scale\":1,\"x\":0.5,\"y\":0.5,\"toggleSwitch\":false,\"text\":\"\",\"iconId\":0},"
                + "{\"type\":\"BOMB\"}]}";
        theirs.put(AgvnLayouts.EXTRA_PROFILE, "7");
        AgvnConfigRead read = sent(keys);
        assertEquals("Phím của Minh", AgvnWholeKeys.name(read.keys));
        assertTrue(read.keys.contains("KEY_Z"));
        assertFalse("a control this app cannot load", read.keys.contains("BOMB"));
        assertFalse(read.keysMissing);
        assertFalse("its number says nothing here", read.changes(mine, here, true, false).settings.containsKey(AgvnLayouts.EXTRA_PROFILE));
        assertTrue(sent(null).keysMissing);
        assertFalse(sent(null).changes(mine, here, true, false).settings.containsKey(AgvnLayouts.EXTRA_PROFILE));
        theirs.put(AgvnLayouts.EXTRA_PROFILE, String.valueOf(AgvnControlsFork.RESERVED_FIRST));
        assertFalse(sent(null).keysMissing);
        assertEquals("the app's layouts are on every phone", String.valueOf(AgvnControlsFork.RESERVED_FIRST),
                sent(null).changes(mine, here, true, false).settings.get(AgvnLayouts.EXTRA_PROFILE));
    }

    @Test
    public void theWayBackLeavesWhatThePlayerChangedSince() {
        mine.put("screenSize", "1280x720");
        Map<String, String> after = new LinkedHashMap<>(mine);
        after.put("screenSize", "960x544");
        after.put("nativeFpsLimit", "30");
        after.put("execArgs", "-popupwindow");
        Properties state = new Properties();
        state.setProperty("parts.starts", "1");
        assertFalse(AgvnConfigRead.canGoBack(state));
        AgvnConfigRead.remember(state, mine, after);
        assertTrue(AgvnConfigRead.canGoBack(state));
        after.put("nativeFpsLimit", "45");
        Map<String, String> back = AgvnConfigRead.back(state, after);
        assertEquals("1280x720", back.get("screenSize"));
        assertEquals("it had none", "", back.get("execArgs"));
        assertFalse(back.containsKey("nativeFpsLimit"));
        AgvnConfigRead.forget(state);
        assertEquals(Collections.singleton("parts.starts"), state.stringPropertyNames());
    }
}
