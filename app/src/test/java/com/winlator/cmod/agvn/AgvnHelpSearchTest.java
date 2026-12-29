/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;

/** The search of the guide, over the texts the app really has. */
public class AgvnHelpSearchTest {
    private static final String[][] LANGUAGES = {{"", "values"}, {"-en", "values-en"}, {"-in", "values-in"},
            {"-th", "values-th"}, {"-tl", "values-tl"}, {"-zh", "values-zh-rCN"}};
    private static final String[] TOPICS = {"add", "pc", "play", "graphics", "controls", "mouse", "trouble", "install", "expert"};

    /** What customers type → the entry they need, first. */
    @Test
    public void whatCustomersTypeFindsTheFix() throws Exception {
        assertFirst(LANGUAGES[0], new String[][]{
                {"không có tiếng", "reported:report-sound"},
                {"khong co tieng", "reported:report-sound"},
                {"game bị mất tiếng", "reported:report-sound"},
                {"game lag quá", "reported:report-slow"},
                {"giật lag", "reported:report-slow"},
                {"sao game chạy chậm vậy ạ", "reported:report-slow"},
                {"thoát game kiểu gì", "topic:play"},
                {"màn hình đen", "reported:report-black"},
                {"den man hinh", "reported:report-black"},
                {"game bị văng", "reported:report-crash"},
                {"đang chơi tự thoát ra", "reported:report-crash"},
                {"đứng hình", "reported:report-freeze"},
                {"game bị đơ", "reported:report-freeze"},
                {"hết ram", "problem:memory"},
                {"máy nóng quá", "topic:graphics"},
                {"chữ ô vuông", "reported:report-text"},
                {"lỗi font chữ", "reported:report-text"},
                {"chạm không ăn", "reported:report-touch"},
                {"hình nhấp nháy", "reported:report-flicker"},
                {"không mở được game", "problem:no-start"},
                {"cách thêm game", "topic:add"},
                {"chỉnh phím ảo", "topic:controls"},
                {"chuột phải", "topic:mouse"},
                {"giới hạn fps", "setting:Giới hạn FPS"},
                {"độ phân giải", "setting:Độ phân giải"},
                {"sao lưu save", "setting:Tự sao lưu save cho mọi game"},
        });
    }

    @Test
    public void inTheOtherLanguagesToo() throws Exception {
        assertFirst(LANGUAGES[1], new String[][]{{"no sound", "reported:report-sound"}, {"black screen", "reported:report-black"},
                {"game keeps crashing", "reported:report-crash"}, {"phone gets hot", "topic:graphics"}, {"lag", "reported:report-slow"}});
        assertFirst(LANGUAGES[2], new String[][]{{"tidak ada suara", "reported:report-sound"}, {"layar hitam", "reported:report-black"},
                {"hp panas", "topic:graphics"}});
        assertFirst(LANGUAGES[3], new String[][]{{"ไม่มีเสียง", "reported:report-sound"}, {"จอดำ", "reported:report-black"},
                {"เกมเด้ง", "reported:report-crash"}, {"เครื่องร้อน", "topic:graphics"}});
        assertFirst(LANGUAGES[4], new String[][]{{"walang tunog", "reported:report-sound"}, {"black screen", "reported:report-black"},
                {"umiinit ang phone", "topic:graphics"}});
        assertFirst(LANGUAGES[5], new String[][]{{"没有声音", "reported:report-sound"}, {"黑屏", "reported:report-black"},
                {"闪退", "reported:report-crash"}, {"手机发热", "topic:graphics"}, {"卡", "reported:report-slow"}});
    }

    @Test
    public void aWordHalfTypedAndNothingAtAll() throws Exception {
        AgvnHelpSearch search = search(LANGUAGES[0]);
        assertEquals("reported:report-sound", search.find("không có tiế").get(0).id);
        assertTrue(search.find("xyzzy").isEmpty());
        assertTrue(search.find("  ?! ").isEmpty());
        assertTrue(search.find("game").size() <= 20);
    }

    @Test
    public void theTextsAreFitToRead() throws Exception {
        for (String[] language : LANGUAGES) {
            Set<String> ids = new HashSet<>(), problems = new HashSet<>();
            for (AgvnProblemCatalog.Problem p : problems(language)) problems.add(p.id);
            for (AgvnHelpSearch.Entry e : search(language).all()) {
                assertTrue(e.id + " twice", ids.add(e.id));
                assertTrue(e.id + " shows a placeholder", !(e.title + e.text).matches("(?s).*\\{\\w+\\}.*"));
            }
            for (String line : words(language)) {
                String id = line.substring(0, line.indexOf('|'));
                assertTrue(language[1] + ": " + id, id.equals("-") || problems.contains(id) || java.util.Arrays.asList(TOPICS).contains(id));
            }
        }
    }

    private static void assertFirst(String[] language, String[][] asked) throws Exception {
        AgvnHelpSearch search = search(language);
        List<String> wrong = new ArrayList<>();
        for (String[] a : asked) {
            List<String> found = new ArrayList<>();
            for (AgvnHelpSearch.Entry e : search.find(a[0])) found.add(e.id);
            if (found.isEmpty() || !found.get(0).equals(a[1])) wrong.add(a[0] + " → " + found.subList(0, Math.min(4, found.size())));
        }
        assertTrue(language[1] + ": " + String.join("\n", wrong), wrong.isEmpty());
    }

    private static AgvnHelpSearch search(String[] language) throws Exception {
        Map<String, AgvnSettingHelp.Entry> settings = AgvnSettingHelp.parse(
                Files.readAllLines(new File("src/main/assets/agvn/setting-help" + language[0] + ".txt").toPath(), StandardCharsets.UTF_8));
        Document guide = xml(language[1], "agvn_guide_strings.xml");
        List<String[]> topics = new ArrayList<>();
        for (String t : TOPICS) {
            topics.add(new String[]{t, text(guide, "string", "agvn_guide_" + t + "_title").get(0),
                    text(guide, "string", "agvn_guide_" + t + "_summary").get(0) + "\n"
                            + String.join("\n", text(guide, "string-array", "agvn_guide_" + t + "_steps"))});
        }
        return AgvnHelpIndex.build(problems(language), settings, topics, words(language));
    }

    private static List<AgvnProblemCatalog.Problem> problems(String[] language) throws IOException {
        AgvnProblemCatalog catalog;
        try (Reader in = reader("")) {
            catalog = AgvnProblemCatalog.parse(in);
        }
        if (!language[0].isEmpty()) try (Reader in = reader(language[0])) {
            catalog.localize(in);
        }
        return catalog.all();
    }

    private static Reader reader(String language) throws IOException {
        return Files.newBufferedReader(new File("src/main/assets/agvn/game-problems" + language + ".json").toPath(), StandardCharsets.UTF_8);
    }

    private static String[] words(String[] language) throws Exception {
        return text(xml(language[1], "agvn_ui_nc_thuvien_strings.xml"), "string-array", "agvn_nc_search_words").toArray(new String[0]);
    }

    private static Document xml(String values, String file) throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File("src/main/res/" + values, file));
    }

    /** The text of a string, or of each item of an array. */
    private static List<String> text(Document doc, String tag, String name) {
        List<String> out = new ArrayList<>();
        NodeList all = doc.getElementsByTagName(tag);
        for (int i = 0; i < all.getLength(); i++) {
            Element e = (Element) all.item(i);
            if (!e.getAttribute("name").equals(name)) continue;
            NodeList items = e.getElementsByTagName("item");
            if (items.getLength() == 0) out.add(e.getTextContent());
            for (int k = 0; k < items.getLength(); k++) out.add(items.item(k).getTextContent());
        }
        return out;
    }
}
