package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class AgvnNightTest {
    private static final String CODE = "src/main/java/com/winlator/cmod/", LIGHT = "src/main/res/values/agvn_light.xml";

    @Test
    public void whiteIsLightAndEveryOtherThemeDark() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, AgvnNight.mode("white"));
        for (String theme : new String[]{"black", "amoled", "blue", "red", "purple"})
            assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AgvnNight.mode(theme));
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AgvnNight.mode(AgvnNight.PHONE));
    }

    @Test
    public void asThePhoneIsWhiteOrBlack() {
        assertEquals("white", AgvnNight.shown(AgvnNight.PHONE, true));
        assertEquals("black", AgvnNight.shown(AgvnNight.PHONE, false));
        assertEquals("the phone does not change a theme that was picked", "blue", AgvnNight.shown("blue", true));
        assertEquals("white", AgvnNight.shown("white", false));
    }

    /** A second reader of the stored theme would not know "Theo máy", a second writer would part the two again. */
    @Test
    public void theStoredThemeIsReadAndWrittenInOnePlace() throws IOException {
        List<String> others = new ArrayList<>();
        try (Stream<Path> files = Files.walk(new File(CODE).toPath())) {
            for (Path file : files.filter(Files::isRegularFile).collect(Collectors.toList()))
                if (read(file.toString()).contains("\"winlator_ui_theme\"")) others.add(file.getFileName().toString());
        }
        assertEquals("[AgvnNight.java]", others.toString());
    }

    @Test
    public void theScreensOfTheAppTakeItAndTheGamesDoNot() throws IOException {
        for (String screen : new String[]{"MainActivity.java", "ui/settings/ContainersSettingsActivity.kt", "agvn/AgvnGuideActivity.kt"})
            assertTrue(screen, read(CODE + screen).contains("AgvnNight.start(this)"));
        assertFalse(read(CODE + "XServerDisplayActivity.java").contains("AgvnNight.start("));
        assertFalse(read(CODE + "contentdialog/ContentDialog.java").contains("\"dark_mode\""));
    }

    @Test
    public void everyTextOfTheWhiteThemeCanBeRead() throws IOException {
        for (String text : new String[]{"text", "text_muted", "accent", "blue", "orange", "yellow"})
            assertTrue(text, contrast(color(text), color("surface")) >= 4.5);
        assertTrue(contrast(color("text"), color("button")) >= 4.5);
    }

    private static int color(String name) throws IOException {
        Matcher m = Pattern.compile("name=\"agvn_light_" + name + "\">#(\\w{6})<").matcher(read(LIGHT));
        assertTrue(name, m.find());
        return Integer.parseInt(m.group(1), 16);
    }

    private static double contrast(int a, int b) {
        double x = light(a), y = light(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    private static double light(int rgb) {
        double[] weight = {0.0722, 0.7152, 0.2126};
        double sum = 0;
        for (int i = 0; i < 3; i++) {
            double c = (rgb >> 8 * i & 0xFF) / 255.0;
            sum += weight[i] * (c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
        }
        return sum;
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File(file).toPath()), StandardCharsets.UTF_8);
    }
}
