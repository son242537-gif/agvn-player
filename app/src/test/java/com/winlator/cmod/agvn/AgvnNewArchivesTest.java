/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Which archive in Download the library offers to unpack: new, a game's size, whole, and once. */
public class AgvnNewArchivesTest {
    private static final long NOW = 1_800_000_000_000L, MIN = 60_000L, HOUR = 60 * MIN, GB = 1L << 30;
    private static final Set<String> NONE = Collections.emptySet();

    private static AgvnNewArchives.Entry file(String name, long size, long ago) {
        return new AgvnNewArchives.Entry(name, size, NOW - ago);
    }

    private static List<AgvnNewArchives.Entry> folder(AgvnNewArchives.Entry... files) {
        return new ArrayList<>(Arrays.asList(files));
    }

    private static String offered(List<AgvnNewArchives.Entry> files, Set<String> known) {
        AgvnNewArchives.Entry e = AgvnNewArchives.decide(files, known, false, NOW).offer;
        return e == null ? null : e.name;
    }

    @Test
    public void atTheFirstLookOldDownloadsBecomeKnownAndTodaysGameIsOffered() {
        List<AgvnNewArchives.Entry> files = folder(file("Old game.zip", 2 * GB, 30 * 24 * HOUR),
                file("Yesterday.rar", GB, 25 * HOUR), file("New game.7z", 5 * GB, 30 * MIN),
                file("photo.jpg", GB, MIN));
        AgvnNewArchives.Found found = AgvnNewArchives.decide(files, NONE, true, NOW);
        assertEquals("New game.7z", found.offer.name);
        assertEquals(new HashSet<>(Arrays.asList("Old game.zip|" + 2 * GB, "Yesterday.rar|" + GB)), found.known);
        // what the player unpacked before the first look stays known
        Set<String> unpacked = Collections.singleton(AgvnNewArchives.key("New game.7z", 5 * GB));
        found = AgvnNewArchives.decide(files, unpacked, true, NOW);
        assertNull(found.offer);
        assertEquals(3, found.known.size());
    }

    @Test
    public void laterOnlyWhatIsNewIsOffered() {
        Set<String> known = new HashSet<>(Arrays.asList("Old game.zip|" + GB));
        List<AgvnNewArchives.Entry> files = folder(file("Old game.zip", GB, 9 * 24 * HOUR));
        assertNull(offered(files, known));
        files.add(file("Game A.zip", GB, 3 * 24 * HOUR)); // however old its time: a browser may keep the host's
        files.add(file("Game B.rar", 2 * GB, 10 * MIN));
        assertEquals("the newest first", "Game B.rar", offered(files, known));
        known.add(AgvnNewArchives.key("Game B.rar", 2 * GB)); // offered: remembered, whatever the answer
        assertEquals("Game A.zip", offered(files, known));
        known.add(AgvnNewArchives.key("Game A.zip", GB));
        assertNull(offered(files, known));
        files.set(1, file("Game A.zip", GB + 5, MIN)); // downloaded again, another file under the name
        assertEquals("Game A.zip", offered(files, known));
    }

    @Test
    public void onlyAGamesSizeAndOnlyArchives() {
        long small = AgvnNewArchives.MIN_BYTES - 1;
        assertNull(offered(folder(file("save.zip", small, MIN), file("video.mp4", GB, MIN),
                file("app.apk", GB, MIN)), NONE));
        assertEquals("game.zip", offered(folder(file("game.zip", AgvnNewArchives.MIN_BYTES, MIN)), NONE));
    }

    @Test
    public void aFileStillComingInWaits() {
        assertNull(offered(folder(file("Game.zip", GB, 2_000)), NONE));
        assertEquals("Game.zip", offered(folder(file("Game.zip", GB, AgvnNewArchives.SETTLE_MS)), NONE));
        assertEquals("a clock that ran ahead does not hide it for good", "Game.zip",
                offered(folder(file("Game.zip", GB, -HOUR)), NONE));
    }

    @Test
    public void aBrowsersUnfinishedDownloadHoldsEverythingBack() {
        for (String part : new String[]{"Game.part2.rar.crdownload", "x.zip.part", "y.tmp", "Game.zip.AbCd1234.part"}) {
            List<AgvnNewArchives.Entry> files = folder(file("Game.part1.rar", GB, 20 * MIN), file(part, GB, MIN));
            assertTrue(part, AgvnNewArchives.downloading(files, NOW));
            assertNull(part, offered(files, NONE));
        }
        List<AgvnNewArchives.Entry> gaveUp = folder(file("Game.zip", GB, 20 * MIN),
                file("x.zip.crdownload", GB, 3 * HOUR));
        assertFalse(AgvnNewArchives.downloading(gaveUp, NOW));
        assertEquals("Game.zip", offered(gaveUp, NONE));
    }

    @Test
    public void aSplitArchiveIsOneOfferWhenItsLastPartIsWhole() {
        long part = 10L << 20;
        List<AgvnNewArchives.Entry> files = folder(file("Game.part1.rar", part, 30 * MIN),
                file("Game.part2.rar", part, 20 * MIN), file("Game.part3.rar", part, 2_000));
        assertNull("the last part was written two seconds ago", offered(files, NONE));
        files.set(2, file("Game.part3.rar", part, MIN));
        AgvnNewArchives.Entry e = AgvnNewArchives.decide(files, NONE, false, NOW).offer;
        assertEquals("Game.part1.rar", e.name);
        assertEquals("small parts, a game together", 3 * part, e.total);
        assertEquals(part, e.size);
        Set<String> known = Collections.singleton(AgvnNewArchives.key("Game.part1.rar", part));
        assertNull("its later parts are not archives of their own", offered(files, known));
        List<AgvnNewArchives.Entry> numbered = folder(file("G.7z.001", GB, HOUR), file("G.7z.002", GB, HOUR));
        assertEquals("G.7z.001", offered(numbered, NONE));
    }

    private static String names(List<AgvnNewArchives.Entry> files) {
        StringBuilder out = new StringBuilder();
        for (AgvnNewArchives.Entry e : files) out.append(e.name).append(' ');
        return out.toString().trim();
    }

    @Test
    public void thePickerListsTheNewestFirst() {
        long part = 10L << 20;
        List<AgvnNewArchives.Entry> files = folder(file("b.zip", GB, 9 * HOUR), file("Bo.part1.rar", part, 5 * HOUR),
                file("anh.jpg", GB, MIN), file("Bo.part2.rar", part, 2 * HOUR), file("C.7z", GB, 3 * HOUR),
                file("A.zip", GB, 9 * HOUR), file("nho.zip", 5, 4 * HOUR));
        List<AgvnNewArchives.Entry> sorted = AgvnNewArchives.newestFirst(files);
        assertEquals("a set counts from its last part; the same time: by name", "Bo.part1.rar C.7z nho.zip A.zip b.zip", names(sorted));
        assertEquals("the size shown is all of the set", 2 * part, sorted.get(0).total);
        assertEquals("and its date the last part's", NOW - 2 * HOUR, sorted.get(0).latest);
    }

    @Test
    public void whatWasSkippedWaitsWhileItsFileIsThere() {
        long part = 10L << 20;
        List<AgvnNewArchives.Entry> files = folder(file("Cu.zip", GB, 9 * HOUR), file("Bo.part1.rar", part, 5 * HOUR),
                file("Bo.part2.rar", part, 2 * HOUR), file("Chua hoi.zip", GB, MIN));
        assertEquals("", names(AgvnNewArchives.waiting(files, NONE)));
        Set<String> offered = new HashSet<>(Arrays.asList(AgvnNewArchives.key("Cu.zip", GB), AgvnNewArchives.key("Bo.part1.rar", part),
                AgvnNewArchives.key("Da xoa.zip", GB)));
        assertEquals("Bo.part1.rar Cu.zip", names(AgvnNewArchives.waiting(files, offered)));
        files.set(0, file("Cu.zip", GB + 5, MIN)); // another file under that name: offered on its own
        assertEquals("Bo.part1.rar", names(AgvnNewArchives.waiting(files, offered)));
    }

    @Test
    public void whatIsKnownStaysBounded() {
        Set<String> known = new HashSet<>();
        for (int i = 0; i <= AgvnNewArchives.KEPT; i++) known.add("gone" + i + ".zip|5");
        known.add(AgvnNewArchives.key("Here.zip", GB));
        AgvnNewArchives.Found found = AgvnNewArchives.decide(folder(file("Here.zip", GB, HOUR)), known, false, NOW);
        assertEquals(Collections.singleton("Here.zip|" + GB), found.known);
        assertNull(found.offer);
        Set<String> few = new HashSet<>(Arrays.asList("gone.zip|5", "Here.zip|" + GB));
        assertEquals(few, AgvnNewArchives.decide(folder(file("Here.zip", GB, HOUR)), few, false, NOW).known);
    }
}
