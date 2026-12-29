/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.util.Map;
import java.util.TreeMap;

/** A page game's saves in a file of its folder: which of the two counts, and when the file is written. */
public class AgvnHtmlStoreTest extends AgvnHtmlStoreFixture {
    @Test
    public void theSavesOutliveThePagesStorage() throws Exception {
        Map<String, String> page = new TreeMap<>();
        play(game, page, "\"slot 1\"", "\"a \\\"quoted\\\" line\\nTi\u1ebfng Vi\u1ec7t \\ud83d\"");
        play(game, page, "\"config\"", "\"{}\"");
        assertEquals(text(last, "\"config\":\"{}\"", "\"slot 1\":\"a \\\"quoted\\\" line\\nTi\u1ebfng Vi\u1ec7t \\ud83d\""), read(file));
        assertEquals(1, game.list().length);

        Map<String, String> cleared = new TreeMap<>(); // the app's data was cleared, its settings with it
        last = AgvnHtmlStoreFile.NONE;
        play(game, cleared, "\"slot 2\"", "\"b\"");
        assertEquals(3, cleared.size());
        assertEquals(cleared, data(read(file)));
        assertEquals(1, game.list().length);
    }

    @Test
    public void aPageWithSavesKeepsThem() throws Exception {
        play(game, new TreeMap<>(), "\"slot\"", "\"1\"");
        AgvnHtmlStore store = open(game);
        assertNull(store.read(false));
        // a game that empties its storage itself, then loads its page again, is not given its old saves
        store.begin();
        store.done(true);
        assertNull(store.read(true));
        end(store);
        assertEquals(text(last, ""), read(file).replace("{\n}}", "{\n\n}}"));
        assertTrue(data(open(game).read(true)).isEmpty()); // nor at its next start
    }

    @Test
    public void aFileThePageTookInPartIsTakenAgain() throws Exception {
        play(game, new TreeMap<>(), "\"slot\"", "\"1\"");
        assertEquals(read(file), open(game).read(true)); // the app is closed before the page has all of it
        assertTrue(mark.isFile());
        AgvnHtmlStore store = open(game);
        assertEquals(read(file), store.read(false)); // now the page has a part, and is not empty
        store.taken(true);
        assertFalse(mark.exists());
        assertNull(store.read(false));
    }

    @Test
    public void theFileIsWrittenOnlyForSomethingNew() throws Exception {
        AgvnHtmlStore store = open(game);
        store.begin();
        end(store); // cut off before the page had handed over anything
        store = open(game);
        store.begin();
        store.done(true);
        end(store);
        assertEquals(0, game.list().length); // a game that keeps nothing gets no file

        Map<String, String> page = new TreeMap<>();
        play(game, page, "\"slot\"", "\"1\"");
        String before = read(file);
        assertTrue(file.setLastModified(1_700_000_000_000L)); // the day of that save
        play(game, page, "\"slot\"", "\"1\"");
        assertEquals(before, read(file));
        assertEquals(1_700_000_000_000L, file.lastModified());

        store = open(game);
        store.begin();
        store.put("\"other\"", "\"part\"");
        end(store); // all the page has is not known: a part of it is not written
        assertEquals(before, read(file));
    }

    @Test
    public void aGameThatSavesAllTheTimeIsWrittenNowAndThen() throws Exception {
        AgvnHtmlStore store = open(game);
        store.begin();
        store.put("\"clock\"", "\"1\"");
        store.done(false);
        for (int i = 0; last == AgvnHtmlStoreFile.NONE && i < 500; i++) Thread.sleep(10);
        assertEquals("\"1\"", data(read(file)).get("\"clock\""));
        store.put("\"clock\"", "\"2\"");
        store.done(false);
        Thread.sleep(100);
        assertEquals("\"1\"", data(read(file)).get("\"clock\""));
        store.put("\"clock\"", "\"3\"");
        store.done(true); // the page is being left
        end(store);
        assertEquals("\"3\"", data(read(file)).get("\"clock\""));
    }

    @Test
    public void whatCouldNotBeWrittenIsWrittenLater() throws Exception {
        File part = new File(game, "agvn-page-save.json.agvn-part"), in = new File(part, "x");
        assertTrue(in.mkdirs()); // as good as a full phone
        AgvnHtmlStore store = open(game);
        store.begin();
        store.put("\"slot\"", "\"1\"");
        store.done(true);
        Thread.sleep(200);
        assertFalse(file.exists());
        in.delete();
        part.delete();
        for (int i = 0; !file.exists() && i < 500; i++) {
            Thread.sleep(10);
            store.done(true); // the page has nothing new, but asks again
        }
        end(store);
        assertEquals(text(last, "\"slot\":\"1\""), read(file));
    }

    @Test
    public void aFileFromElsewhereIsKeptBesideThePagesSaves() throws Exception {
        Map<String, String> page = new TreeMap<>();
        play(game, page, "\"slot\"", "\"played here\"");
        String other = text(1_750_000_000_000L, "\"slot\":\"another phone\"");
        write(file, other); // copied over with the game's folder
        play(game, page, "\"slot\"", "\"played on\"");
        assertEquals("\"played on\"", data(read(file)).get("\"slot\""));
        String[] names = names();
        assertEquals(2, names.length);
        assertTrue(names[0], names[0].matches("agvn-page-save-\\d{8}-\\d{6}\\.json"));
        assertEquals(other, read(new File(game, names[0])));
        play(game, page, "\"slot\"", "\"and on\"");
        assertEquals(2, game.list().length); // the app's own file is written over
    }

    @Test
    public void whatThePlayerPutThereIsTakenByAPageWithSaves() throws Exception {
        Map<String, String> page = new TreeMap<>();
        play(game, page, "\"slot\"", "\"old\"");
        String put = text(1_750_000_000_000L, "\"slot\":\"put back\"");
        write(file, put);
        AgvnHtmlStoreFile.changed(game);
        AgvnHtmlStore open = open(game); // the game may still be open, with its old saves
        open.begin();
        open.put("\"slot\"", "\"old\"");
        open.done(true);
        end(open);
        assertEquals(put, read(file));
        play(game, page, "\"slot 2\"", "\"new\"");
        assertEquals("\"put back\"", page.get("\"slot\""));
        assertEquals(page, data(read(file)));
        assertEquals(1, game.list().length);

        assertTrue(file.delete()); // to play from the start again
        AgvnHtmlStoreFile.changed(game);
        play(game, page, "\"slot\"", "\"first\"");
        assertEquals(1, page.size());
        assertEquals(1, game.list().length);
    }

    @Test
    public void aFileThePageCannotUseIsKept() throws Exception {
        write(file, "{\"data\":");
        AgvnHtmlStore store = open(game);
        assertEquals("{\"data\":", store.read(true));
        store.taken(false);
        store.begin();
        store.put("\"slot\"", "\"1\"");
        store.done(true);
        end(store);
        assertEquals(text(last, "\"slot\":\"1\""), read(file));
        assertEquals("{\"data\":", read(new File(game, names()[0])));
        assertEquals(2, game.list().length);
    }

    /** "Cách chạy" and the like go by the file: one that is behind would take the place of what the page has. */
    @Test
    public void onlyAFileWithAllThePageHasIsWhole() throws Exception {
        AgvnHtmlStore store = open(game);
        end(store);
        assertFalse("nothing came: a page that did not start in time, or whose renderer died", store.whole());

        store = open(game);
        store.begin();
        store.put("\"slot\"", "\"1\"");
        end(store);
        assertFalse("cut off", store.whole());

        store = open(game);
        store.begin();
        store.put("\"slot\"", "\"1\"");
        store.done(true);
        end(store);
        assertTrue(store.whole());

        File in = new File(game, "agvn-page-save.json.agvn-part/x");
        assertTrue(in.mkdirs()); // as good as a full phone
        store = open(game);
        store.begin();
        store.put("\"slot\"", "\"2\"");
        store.done(true);
        end(store);
        assertFalse("not written", store.whole());
    }
}
