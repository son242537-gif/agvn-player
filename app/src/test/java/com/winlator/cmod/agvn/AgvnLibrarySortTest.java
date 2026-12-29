/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The library's order: names as a person reads them, the games played or added last first; and how it is searched. */
public class AgvnLibrarySortTest {
    @Test
    public void smallLettersAndAccentsStandInTheirPlace() {
        List<String> names = new ArrayList<>(Arrays.asList("Zelda", "an Bình", "Đường Về", "Ánh Dương", "ba lô", "Elf", "7 Days", "Dao"));
        names.sort(AgvnLibrarySort.byName(n -> n));
        assertEquals(Arrays.asList("7 Days", "an Bình", "Ánh Dương", "ba lô", "Dao", "Đường Về", "Elf", "Zelda"), names);
        List<String> same = new ArrayList<>(Arrays.asList("mơ", "Mơ", "Mo"));
        same.sort(AgvnLibrarySort.byName(n -> n));
        assertEquals("the same on every phone", Arrays.asList("Mo", "Mơ", "mơ"), same);
    }

    @Test
    public void whatWasPlayedOrAddedLastComesFirstAndTheRestByName() {
        List<String> names = Arrays.asList("A", "B", "C", "D");
        Map<String, Long> played = Map.of("B", 100L, "D", 300L), added = Map.of("C", 7L);
        assertEquals(names, sort(names, AgvnLibrarySort.Order.NAME, played, added));
        assertEquals(Arrays.asList("D", "B", "A", "C"), sort(names, AgvnLibrarySort.Order.PLAYED, played, added));
        assertEquals("a game from before days were kept has none", Arrays.asList("C", "A", "B", "D"),
                sort(names, AgvnLibrarySort.Order.ADDED, played, added));
    }

    private static List<String> sort(List<String> names, AgvnLibrarySort.Order order, Map<String, Long> played, Map<String, Long> added) {
        return AgvnLibrarySort.sort(names, order, n -> played.getOrDefault(n, 0L), n -> added.getOrDefault(n, 0L));
    }

    @Test
    public void theGameToContinueIsTheOnePlayedLast() {
        Map<String, Long> played = Map.of("B", 100L, "D", 300L);
        assertEquals("D", toContinue(played, "A", "B", "C", "D"));
        assertEquals("the last one was removed", "B", toContinue(played, "A", "B", "C"));
        assertNull("nothing was played yet", toContinue(played, "A", "C"));
        assertNull("a library of one game has its button already", toContinue(played, "D"));
        assertNull(toContinue(played));
    }

    private static String toContinue(Map<String, Long> played, String... names) {
        return AgvnLibrarySort.toContinue(Arrays.asList(names), n -> played.getOrDefault(n, 0L));
    }

    @Test
    public void theChoiceIsRememberedAndByNameWithoutOne() {
        for (AgvnLibrarySort.Order order : AgvnLibrarySort.Order.values())
            assertEquals(order, AgvnLibrarySort.order(order.name()));
        assertEquals(AgvnLibrarySort.Order.NAME, AgvnLibrarySort.order(null));
        assertEquals("of a later version", AgvnLibrarySort.Order.NAME, AgvnLibrarySort.order("RATING"));
    }

    @Test
    public void onlyANewGameGetsTheDay() throws Exception {
        assertEquals("500", AgvnLibrarySort.day(false, Collections.emptyMap(), 500));
        Map<String, String> card = Collections.singletonMap(AgvnLibrarySort.EXTRA_ADDED, "200");
        assertEquals("added again over its card", "200", AgvnLibrarySort.day(true, card, 500));
        assertNull("one from before days were kept", AgvnLibrarySort.day(true, Collections.emptyMap(), 500));
        // every way a card is made: from a folder, as a copy, and from what an installer left on the Windows desktop
        assertTrue(read("agvn/AgvnGameImporter.java").contains("AgvnLibrarySort.added(shortcut, old);"));
        assertTrue(read("agvn/AgvnDuplicate.java").contains("AgvnLibrarySort.added(card, Collections.emptyMap());"));
        String manager = read("container/ContainerManager.java").replaceAll("\\s+", " ");
        assertTrue(manager.contains("new Shortcut(container, desktopFile), Collections.emptyMap())"));
        assertTrue(manager.contains("shortcuts.sort(com.winlator.cmod.agvn.AgvnLibrarySort.byName(a -> a.name));"));
    }

    @Test
    public void oneSearchForBothDirectionsWithoutAccents() throws Exception {
        String library = read("ui/library/BitmapComposeCompat.kt");
        assertTrue(library.contains("AgvnGameTitle.matches(it.name, list.query)"));
        assertEquals("held upright and sideways", 3, library.split("AgvnLibrarySearchField\\(list, ", -1).length);
        assertFalse("a field on the bar of its own went on filtering, unseen, once the phone was turned",
                read("ShortcutsFragment.java").contains("SearchView"));
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
