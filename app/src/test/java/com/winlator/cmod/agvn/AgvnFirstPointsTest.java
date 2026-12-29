/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/** The three bubbles over the first game: only for who has just installed the app, and only until they are closed. */
public class AgvnFirstPointsTest {
    private final Map<String, Object> kept = new HashMap<>();

    @Test
    public void theyComeOnceAndNotToWhoHadTheApp() {
        assertFalse("who had it before the bubbles were made", AgvnFirstPoints.INSTANCE.isDue(preferences()));
        assertFalse(AgvnFirstPoints.isFirstInstall(1000, 2000));
        assertTrue(AgvnFirstPoints.isFirstInstall(1000, 1000));
        kept.put("agvn_first_points", true);
        assertTrue("still due the next time, when nothing was added yet", AgvnFirstPoints.INSTANCE.isDue(preferences()));
        AgvnFirstPoints.INSTANCE.seen(preferences());
        assertFalse(AgvnFirstPoints.INSTANCE.isDue(preferences()));
    }

    @Test
    public void playFirstThenTheMenuThenAnotherGameWhicheverWayTheLibraryIsShown() throws IOException {
        assertEquals("[PLAY, MENU, ADD]", java.util.Arrays.toString(AgvnPoint.values()));
        String cards = read("ui/library/BitmapComposeCompat.kt"), pager = read("ui/library/LandscapePagerCore.kt");
        for (String point : new String[]{"PLAY", "MENU", "ADD"}) assertTrue(point, cards.contains("agvnPoint(AgvnPoint." + point + ")"));
        assertTrue("sideways", pager.contains("agvnPoint(AgvnPoint.PLAY)"));
        assertTrue("the guide's first opening is what makes them due", read("agvn/AgvnGuideActivity.kt").contains("AgvnFirstPoints.firstStart("));
    }

    private SharedPreferences preferences() {
        ClassLoader loader = getClass().getClassLoader();
        Object[] editor = new Object[1];
        editor[0] = Proxy.newProxyInstance(loader, new Class<?>[]{SharedPreferences.Editor.class}, (proxy, method, args) -> {
            if (method.getName().equals("remove")) kept.remove(args[0]);
            return method.getReturnType() == void.class ? null : editor[0];
        });
        return (SharedPreferences) Proxy.newProxyInstance(loader, new Class<?>[]{SharedPreferences.class}, (proxy, method, args) ->
                method.getName().equals("edit") ? editor[0] : kept.getOrDefault(args[0], args[1]));
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + file).toPath()), StandardCharsets.UTF_8);
    }
}
