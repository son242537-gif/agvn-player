/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What a player with poor sight needs of every screen: a name on each button that is only a picture, and rows to hit. */
public class AgvnSwitchRowTest {
    private static final File MAIN = new File("src/main");

    @Test
    public void everyIconButtonHasAName() throws IOException {
        List<String> nameless = new ArrayList<>();
        Pattern icon = Pattern.compile("IconButton\\(onClick = [^\\n]*\\bIcon\\([^,\\n]*, null");
        for (File f : kotlin()) if (icon.matcher(read(f)).find()) nameless.add(f.getName());
        assertEquals(new ArrayList<String>(), nameless);
        for (String layout : new String[]{"controls_editor_activity", "magnifier_view", "number_picker"}) {
            Matcher button = Pattern.compile("<ImageButton[^>]*>").matcher(read(new File(MAIN, "res/layout/" + layout + ".xml")));
            while (button.find()) assertTrue(layout + button.group(), button.group().contains("android:contentDescription=\"@string/"));
        }
    }

    @Test
    public void aNumberIsChangedWithAFinger() throws IOException {
        Matcher button = Pattern.compile("<ImageButton[^>]*>").matcher(read(new File(MAIN, "res/layout/number_picker.xml")));
        for (int i = 0; i < 2; i++) {
            assertTrue(button.find());
            assertTrue(button.group(), button.group().contains("layout_width=\"48dp\"") && button.group().contains("layout_height=\"48dp\""));
        }
    }

    /** A switch that only its own few pixels turn: the row it is in must be the switch. */
    @Test
    public void aRowTurnsItsSwitch() throws IOException {
        List<String> alone = new ArrayList<>();
        Pattern own = Pattern.compile("\\bSwitch\\(([^()]|\\([^()]*\\))*onCheckedChange = (?!null)");
        for (File f : kotlin()) if (own.matcher(read(f)).find()) alone.add(f.getName());
        assertEquals(new ArrayList<String>(), alone);
    }

    private static List<File> kotlin() throws IOException {
        try (Stream<java.nio.file.Path> files = Files.walk(new File(MAIN, "java/com/winlator/cmod").toPath())) {
            return files.map(java.nio.file.Path::toFile).filter(f -> f.getName().endsWith(".kt")).collect(Collectors.toList());
        }
    }

    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }
}
