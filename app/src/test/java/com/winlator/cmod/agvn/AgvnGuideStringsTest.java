package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

/** The customer guide must stay complete in every language and only quote button labels the app really shows. */
public class AgvnGuideStringsTest {
    private static final String[] TOPICS = {"add", "pc", "play", "graphics", "controls", "mouse", "trouble", "install", "expert"};
    private static final String[] LANGUAGES = {"values", "values-en", "values-in", "values-th", "values-tl", "values-zh-rCN"};
    private static final String GUIDE = "agvn_guide_strings.xml";
    private static final File JAVA = new File("src/main/java");
    private static final File AGVN = new File(JAVA, "com/winlator/cmod/agvn");

    @Test
    public void everyTopicHasTitleSummaryAndSteps() throws Exception {
        for (String language : LANGUAGES) {
            Document doc = parse(new File("src/main/res/" + language, GUIDE));
            for (String topic : TOPICS) {
                assertTrue(language + " " + topic + " title", hasString(doc, "agvn_guide_" + topic + "_title"));
                assertTrue(language + " " + topic + " summary", hasString(doc, "agvn_guide_" + topic + "_summary"));
                assertTrue(language + " " + topic + " steps", steps(doc, topic).size() >= 3);
            }
        }
    }

    @Test
    public void theTopicsAreTheOnesOfTheScreen() throws IOException {
        String screen = read(new File(AGVN, "AgvnGuideContent.kt"));
        List<String> ids = new ArrayList<>();
        Matcher m = Pattern.compile("const val (\\w+) = \"(\\w+)\"").matcher(screen);
        while (m.find()) {
            ids.add(m.group(2));
            assertTrue(m.group(1) + " is shown", screen.contains("AgvnGuideTopic(" + m.group(1) + ", "));
        }
        assertEquals(Arrays.asList(TOPICS), ids);
    }

    @Test
    public void quotedLabelsExistInTheApp() throws Exception {
        StringBuilder code = new StringBuilder();
        appendSources(JAVA, code);
        List<String> missing = new ArrayList<>();
        Pattern quoted = Pattern.compile("[\"“]([^\"”]+)[\"”]");
        for (String language : LANGUAGES) {
            File res = new File("src/main/res/" + language);
            StringBuilder texts = new StringBuilder(); // the app's labels in this language, but not the guide's own words
            File[] files = res.listFiles((dir, name) -> name.endsWith(".xml") && !name.equals(GUIDE));
            if (files != null) for (File f : files) texts.append(plain(read(f)));
            boolean cover = new File(res, "agvn_ui_nc_phim_strings.xml").exists(); // the words over a paused game
            Document doc = parse(new File(res, GUIDE));
            for (String topic : TOPICS) {
                List<String> steps = steps(doc, topic);
                for (int i = 0; i < steps.size(); i++) {
                    if (topic.equals("play") && i == 3 && !cover) continue; // they come with another branch
                    Matcher m = quoted.matcher(steps.get(i));
                    while (m.find()) {
                        String label = m.group(1);
                        boolean word = label.codePoints().anyMatch(Character::isLetter); // "⌨", "＋" are in the code
                        if (texts.indexOf(label) < 0 && (word || code.indexOf("\"" + label + "\"") < 0))
                            missing.add(language + " " + topic + ": " + label);
                    }
                }
            }
        }
        assertEquals("guide quotes labels the app does not show", new ArrayList<String>(), missing);
    }

    @Test
    public void itOpensFromARunningGameAndLeadsBackToTheLibrary() throws IOException {
        for (String menu : new String[]{"AgvnSidebarLogs.java", "AgvnLightMenu.java"}) { // Windows games, "Chạy nhẹ" games
            String code = read(new File(AGVN, menu));
            assertTrue(menu, code.contains("R.string.agvn_guide_title") && code.contains("AgvnGuideActivity.open("));
        }
        String library = read(new File(JAVA, "com/winlator/cmod/MainActivity.java"));
        assertTrue(library.contains("AgvnGuideActivity.onResume(this)"));
        // dark before it is attached: else a phone in light mode makes it anew right then, and the screen opened is gone
        int dark = library.indexOf("AppCompatDelegate.setDefaultNightMode(");
        assertTrue(dark > 0 && dark < library.indexOf("super.attachBaseContext("));
    }

    /** The menu of a running Windows game opens with the panel used last: the guide says to look at its end. */
    @Test
    public void everyPanelOfTheMenuEndsWithIt() throws Exception {
        String sidebar = read(new File(AGVN, "AgvnSidebarLogs.java"));
        NodeList panels = parse(new File("src/main/res/layout/left_sidebar_original.xml")).getElementsByTagName("ScrollView");
        assertTrue(panels.getLength() > 1);
        for (int i = 0; i < panels.getLength(); i++) {
            String id = ((Element) panels.item(i)).getAttribute("android:id").replace("@+id/", "R.id.");
            assertTrue(id, sidebar.contains(id));
        }
    }

    /** After its 24 hours the phone wants the player back in that setting; one who only installs again is blocked again. */
    @Test
    public void theWaitForAnUnverifiedDeveloperEndsWithAConfirmation() throws Exception {
        for (String language : LANGUAGES) {
            String wait = "";
            for (String step : steps(parse(new File("src/main/res/" + language, GUIDE)), "install")) if (step.contains("24")) wait = step;
            assertTrue(language, wait.contains("PIN") && wait.contains(" 7 "));
        }
    }

    @Test
    public void itHasNoLinks() throws IOException { // the site's name is plain text here: CLAUDE.md, hard rule 3
        for (String language : LANGUAGES) assertFalse(language, read(new File("src/main/res/" + language, GUIDE)).contains("://"));
    }

    private static List<String> steps(Document doc, String topic) {
        List<String> out = new ArrayList<>();
        NodeList arrays = doc.getElementsByTagName("string-array");
        for (int i = 0; i < arrays.getLength(); i++) {
            Element array = (Element) arrays.item(i);
            if (!("agvn_guide_" + topic + "_steps").equals(array.getAttribute("name"))) continue;
            NodeList items = array.getElementsByTagName("item");
            for (int j = 0; j < items.getLength(); j++) out.add(plain(items.item(j).getTextContent()));
        }
        return out;
    }

    /** A resource's text as it is shown: without the backslashes before quotes. */
    private static String plain(String text) {
        return text.replace("\\\"", "\"").replace("\\'", "'");
    }

    private static boolean hasString(Document doc, String name) {
        NodeList strings = doc.getElementsByTagName("string");
        for (int i = 0; i < strings.getLength(); i++) {
            Element e = (Element) strings.item(i);
            if (name.equals(e.getAttribute("name")) && !e.getTextContent().trim().isEmpty()) return true;
        }
        return false;
    }

    private static void appendSources(File dir, StringBuilder out) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) appendSources(f, out);
            else if (f.getName().endsWith(".java") || f.getName().endsWith(".kt")) out.append(read(f));
        }
    }

    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private static Document parse(File f) throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f);
    }
}
