package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AgvnSettingLevelsTest {
    private static final String UI = "src/main/java/com/winlator/cmod/ui/shortcut/";
    private static final Collection<String> NONE = Collections.emptySet();

    private static List<String> tabs(boolean light, boolean all, Collection<String> changed) {
        List<String> shown = new ArrayList<>();
        for (String tab : AgvnSettingLevels.TABS.keySet()) if (AgvnSettingLevels.tabShown(tab, light, all, changed)) shown.add(tab);
        return shown;
    }

    private static Set<String> find(String file, String regex) throws IOException {
        String text = new String(Files.readAllBytes(new File(UI + file).toPath()), StandardCharsets.UTF_8);
        Set<String> found = new TreeSet<>();
        for (Matcher m = Pattern.compile(regex).matcher(text); m.find(); ) found.add(m.group(1));
        return found;
    }

    @Test
    public void theSimpleLevelHasThreeTabsAndTheOtherAllOfThem() {
        assertEquals("[Chung, Hình ảnh, Điều khiển]", tabs(false, false, NONE).toString());
        assertEquals(new ArrayList<>(AgvnSettingLevels.TABS.keySet()), tabs(false, true, NONE));
        assertTrue(AgvnSettingLevels.shown("screen", false, false, NONE));
        assertFalse(AgvnSettingLevels.shown("dxvk", false, false, NONE));
        assertTrue(AgvnSettingLevels.shown("dxvk", false, true, NONE));
    }

    @Test
    public void aChangedSettingIsAlwaysShown() {
        assertTrue(AgvnSettingLevels.shown("dxvk", false, false, Collections.singleton("dxvk")));
        assertEquals("[Chung, Hình ảnh, Tương thích, Điều khiển]", tabs(false, false, Collections.singleton("dxvk")).toString());
    }

    @Test
    public void aLightGameHasNoWindowsSettings() {
        assertEquals("[Chung, Điều khiển]", tabs(true, true, NONE).toString());
        assertFalse(AgvnSettingLevels.shown("dxvk", true, true, Collections.singleton("dxvk")));
        assertTrue(AgvnSettingLevels.shown("controls", true, false, NONE));
    }

    /** "Toàn màn hình cho mọi game" stretches these games too, and only this switch leaves one of them out. */
    @Test
    public void aLightGameHasTheSwitchItsRunnerReads() throws IOException {
        assertTrue(AgvnSettingLevels.shown("fullscreen", true, false, NONE));
        String[][] runners = {{AgvnHtmlGame.RUNNER_HTML, "Html"}, {AgvnHtmlGame.RUNNER_RENPY, "Renpy"}, {AgvnHtmlGame.RUNNER_RGSS, "Rgss"},
                {AgvnHtmlGame.RUNNER_GODOT, "Godot"}, {AgvnHtmlGame.RUNNER_EASYRPG, "EasyRpg"}, {AgvnHtmlGame.RUNNER_KRKR2, "Krkr2"},
                {AgvnHtmlGame.RUNNER_ONS, "Ons"}};
        for (String[] runner : runners) {
            String code = new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/agvn/Agvn" + runner[1]
                    + "Activity.java").toPath()), StandardCharsets.UTF_8);
            assertEquals(runner[0], code.contains("AgvnFullscreen.INTENT"), AgvnFullscreen.canStretch(runner[0]));
        }
        assertTrue("Windows", AgvnFullscreen.canStretch(AgvnHtmlGame.RUNNER_WINE) && AgvnFullscreen.canStretch(""));
    }

    /** A row the levels do not know would show at "Nâng cao" only, and its tab might be missing. */
    @Test
    public void everySettingOfTheScreenIsKnownHere() throws IOException {
        Set<String> known = new TreeSet<>();
        for (List<String> ids : AgvnSettingLevels.TABS.values()) known.addAll(ids);
        Set<String> rows = find("ShortcutEditorV2.kt", "(?:row|shows)\\(\"(\\w+)\"\\)");
        assertTrue(rows.toString(), rows.size() > 60 && known.containsAll(rows));
        known.removeAll(rows);
        assertEquals("[name, saves, variables]", known.toString()); // these stand alone
        assertEquals("no row is outside a card of the shown ones", 1, // the name's
                find("ShortcutEditorV2.kt", "( SettingsCard \\{ SettingText\\()").size());
        assertEquals(1, find("ShortcutEditorV2.kt", "(?m)^( {12}SettingsCard \\{.*)$").size());
    }

    /** All but what "Về khuyến nghị" leaves alone can carry the mark. */
    @Test
    public void whatTheButtonPutsBackCanBeMarked() throws IOException {
        Set<String> known = new TreeSet<>(), marked = find("AgvnSettingChanges.kt", "\"(\\w+)\" to \\{");
        for (List<String> ids : AgvnSettingLevels.TABS.values()) known.addAll(ids);
        assertTrue(known.containsAll(marked));
        known.removeAll(marked);
        assertEquals("[controls, customScreen, environment, hud, name, openEnvironment, saves]", known.toString());
    }

    @Test
    public void theCopyIsReadWithoutItsPictures() {
        assertEquals("[Desktop Entry]\nExec=wine a.exe\n\n[Extra Data]\nuuid=1\n\n", AgvnRecommended.withoutPictures(
                "[Desktop Entry]\nExec=wine a.exe\nIcon=A\n\n[Extra Data]\ncustomCoverArtPath=/a.png\nuuid=1\n"));
    }
}
