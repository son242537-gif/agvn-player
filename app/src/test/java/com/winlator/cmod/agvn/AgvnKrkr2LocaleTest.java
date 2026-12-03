/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The KiriKiri engine's own menus in the app's language: which texts it is told to load, and the Vietnamese ones. */
public class AgvnKrkr2LocaleTest {
    private static final String LOCALE = "src/main/assets/agvn/krkr2/locale/";
    private static final Pattern ITEM = Pattern.compile("<Item id=\"([^\"]+)\" text=\"([^\"]*)\"/>");

    private static byte[] bytes(String path) throws Exception {
        return Files.readAllBytes(new File(path).toPath());
    }

    private static Map<String, String> texts(String file) throws Exception {
        Map<String, String> texts = new LinkedHashMap<>();
        Matcher m = ITEM.matcher(new String(bytes(LOCALE + file), StandardCharsets.UTF_8));
        while (m.find()) assertNull(file + ": " + m.group(1) + " twice", texts.put(m.group(1), m.group(2)));
        return texts;
    }

    @Test
    public void theEngineIsToldTheLanguageTheAppShows() throws Exception {
        assertEquals("vi_vn", AgvnKrkr2Game.localeName(new Locale("vi")));
        assertEquals("vi_vn", AgvnKrkr2Game.localeName(new Locale("vi", "US")));
        assertEquals("ja_jp", AgvnKrkr2Game.localeName(Locale.JAPAN));
        assertEquals("zh_cn", AgvnKrkr2Game.localeName(Locale.SIMPLIFIED_CHINESE));
        assertEquals("zh_tw", AgvnKrkr2Game.localeName(Locale.TRADITIONAL_CHINESE));
        assertEquals("zh_tw", AgvnKrkr2Game.localeName(new Locale("zh", "HK")));
        // a language the engine has no texts for: English, as the engine itself falls back
        for (String code : new String[] {"en", "th", "in", "tl", "ko", ""}) {
            assertEquals(code, "en_us", AgvnKrkr2Game.localeName(new Locale(code)));
        }
        assertEquals("en_us", AgvnKrkr2Game.localeName(null));
        // every name is a file the engine finds
        for (String name : new String[] {"vi_vn", "ja_jp", "zh_cn", "zh_tw", "en_us"}) {
            assertTrue(name, new File(LOCALE + name + ".xml").isFile());
        }
        // the app's own picks, as AgvnLanguage names them
        assertEquals("vi_vn", AgvnKrkr2Game.localeName(AgvnLanguage.locale("vi", Locale.US)));
        assertEquals("zh_cn", AgvnKrkr2Game.localeName(AgvnLanguage.locale("zh-CN", Locale.US)));
        assertEquals("ja_jp", AgvnKrkr2Game.localeName(AgvnLanguage.locale(AgvnLanguage.SYSTEM, Locale.JAPAN)));
        String activity = new String(bytes("src/main/java/com/winlator/cmod/agvn/AgvnKrkr2Activity.java"),
                StandardCharsets.UTF_8);
        assertTrue(activity.contains("sLocaleName = AgvnKrkr2Game.localeName("));
        assertTrue(activity.indexOf("sLocaleName = ") < activity.indexOf("super.onCreate(savedInstanceState)"));
        String engine = new String(bytes("src/krkr2/java/org/tvp/kirikiri2/KR2Activity.java"),
                StandardCharsets.UTF_8);
        assertTrue(engine.contains("if (sLocaleName != null) return sLocaleName;"));
    }

    @Test
    public void theVietnameseTextsNameEveryItemOfTheEnglishOnes() throws Exception {
        Map<String, String> english = texts("en_us.xml"), vietnamese = texts("vi_vn.xml");
        assertEquals(english.keySet(), vietnamese.keySet());
        Pattern filled = Pattern.compile("%[0-9d]"); // what the engine fills in: "%d files", "%1 is not ..."
        for (Map.Entry<String, String> e : english.entrySet()) {
            String vi = vietnamese.get(e.getKey());
            Matcher m = filled.matcher(e.getValue());
            while (m.find()) assertTrue(e.getKey() + " lost " + m.group(), vi.contains(m.group()));
            boolean bare = vi.matches(".*(<|&(?!amp;|quot;|lt;|#10;)).*");
            assertFalse(e.getKey() + ": a bare < or & is not XML", bare);
        }
        // the app sends nothing and opens no page: the engine's "about" text names none of its makers' sites
        assertFalse(vietnamese.get("about_content").contains("http"));
        assertTrue(vietnamese.get("about_content").contains("agvn.io"));
        assertEquals("Thoát", vietnamese.get("menu_exit"));
    }

    @Test
    public void aRebuildOfTheEngineKeepsTheVietnameseTexts() throws Exception {
        // build-krkr2.sh makes the engine's assets anew from the fork's package, then lays AGVN's own files on top
        assertArrayEquals(bytes("../scripts/agvn/kirikiri/assets/locale/vi_vn.xml"), bytes(LOCALE + "vi_vn.xml"));
        String build = new String(bytes("../scripts/agvn/kirikiri/build-krkr2.sh"), StandardCharsets.UTF_8);
        int taken = build.indexOf("apk-assets.py"), laid = build.indexOf("cp -a \"$HERE/assets/.\" \"$OUT/assets/\"");
        int app = build.indexOf("cp -a \"$OUT/assets\" \"$APP/assets/agvn/krkr2\"");
        assertTrue(taken > 0 && laid > taken && app > laid);
    }
}
