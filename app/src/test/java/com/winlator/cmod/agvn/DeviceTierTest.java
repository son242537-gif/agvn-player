package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DeviceTierTest {
    private static DeviceTierRules rules;

    @BeforeClass
    public static void load() throws Exception {
        rules = DeviceTierRules.parse(new String(Files.readAllBytes(
                Paths.get("src/main/assets/agvn/device-tiers.json")), StandardCharsets.UTF_8));
    }

    @Test
    public void classifiesByGpu() {
        assertEquals(DeviceTier.FLAGSHIP, rules.classify("Adreno (TM) 830", "SM8750", 11000));
        // weak until version 2 of the rules: 3DMark Wild Life Extreme puts the 870 (1224) and 888 (1508) well over the
        // 7s Gen 2 (792, Adreno 710), a phone of the middle here; no higher, for the 888 runs hot
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Adreno (TM) 650", "SM8250", 11000));
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Adreno (TM) 660", "SM8350", 11000));
        assertEquals(DeviceTier.YEU, rules.classify("Adreno (TM) 619", "SM6375", 7500));
        assertEquals(DeviceTier.YEU, rules.classify("Mali-G57", "MT6833", 7500));
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Mali-G715", "MT6985", 11000));
    }

    /** Adreno numbers are not generations: 725-750 are the 8 Gen 1-3 class, 810 is mid-range, 70x entry level. */
    @Test
    public void adrenoByClassNotByFirstDigit() {
        for (String flagship : new String[]{"725", "730", "732", "735", "740", "750", "825", "830", "840"})
            assertEquals(flagship, DeviceTier.FLAGSHIP, rules.classify("Adreno (TM) " + flagship, "", 11000));
        for (String mid : new String[]{"650", "660", "710", "720", "722", "810"})
            assertEquals(mid, DeviceTier.TRUNG_BINH, rules.classify("Adreno (TM) " + mid, "", 11000));
        for (String weak : new String[]{"702", "506", "610", "640", "644"})
            assertEquals(weak, DeviceTier.YEU, rules.classify("Adreno (TM) " + weak, "", 11000));
        // a letter after the number (778G's 642L) no longer hides the GPU and leaves the tier to the SoC
        assertEquals(DeviceTier.YEU, rules.classify("Adreno (TM) 642L", "SM7325", 7500));
        assertEquals(DeviceTier.FLAGSHIP, rules.classify("Turnip Adreno (TM) 750", "", 11000));
    }

    @Test
    public void otherGpus() {
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Mali-G610 MC6", "MT6895", 11000)); // Dimensity 8100
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Mali-G615 MC6", "MT6897", 11000)); // Dimensity 8300
        assertEquals(DeviceTier.YEU, rules.classify("Mali-G610 MC4", "MT6886", 11000)); // Dimensity 7200
        assertEquals(DeviceTier.YEU, rules.classify("Mali-G615 MC2", "MT6878", 7500)); // Dimensity 7300
        assertEquals(DeviceTier.YEU, rules.classify("Mali-G68 MC4", "MT6877", 7500));
        assertEquals(DeviceTier.YEU, rules.classify("Mali-G78 MP20", "GS101", 11000)); // Tensor G1
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Mali-G710 MC10", "MT6983", 11000));
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Immortalis-G925 MC12", "MT6991", 11000));
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Mali-G1-Ultra MC12", "MT6993", 11000)); // Dimensity 9500
        assertEquals(DeviceTier.YEU, rules.classify("Mali-G1-Pro MC4", "", 11000)); // 5 cores at most
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Samsung Xclipse 940", "s5e9945", 11000));
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Maleoon 910", "", 11000));
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("PowerVR D-Series DXT-48-1536", "", 11000)); // Tensor G5
        assertEquals(DeviceTier.YEU, rules.classify("PowerVR B-Series BXM-8-256", "MT6855", 7500));
        assertEquals(DeviceTier.YEU, rules.classify("PowerVR Rogue GE8320", "MT6765", 3700));
    }

    @Test
    public void fallsBackToSocWhenGpuUnknown() {
        assertEquals(DeviceTier.FLAGSHIP, rules.classify("", "SM8650", 11000));
        assertEquals(DeviceTier.FLAGSHIP, rules.classify("Unknown", "SM8450", 11000));
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify(null, "SM8250", 11000)); // 865/870: Adreno 650
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify(null, "SM8350", 11000)); // 888: Adreno 660
        assertEquals(DeviceTier.YEU, rules.classify(null, "SM8150", 11000)); // 855: Adreno 640
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify(null, "SM6450", 11000)); // 6 Gen 1: Adreno 710
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify(null, "SM7550", 11000));
        assertEquals(DeviceTier.YEU, rules.classify(null, "SM7325", 11000));
        assertEquals(DeviceTier.YEU, rules.classify(null, "SM6375", 11000));
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify(null, "MT6991", 11000)); // Dimensity 9400
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify(null, "MT6897", 11000)); // Dimensity 8300
        assertEquals(DeviceTier.YEU, rules.classify(null, "MT6789", 11000)); // Helio G99
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify(null, "s5e9925", 11000)); // Exynos 2200
        assertEquals(DeviceTier.YEU, rules.classify(null, "s5e8835", 11000)); // Exynos 1380
        assertEquals(DeviceTier.YEU, rules.classify(null, "T606", 11000)); // Unisoc
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify(null, "unknown-chip", 11000));
    }

    /** What version 2 of the rules raised, and nothing else: any other phone counts as before for every game. */
    @Test
    public void onlyThesePhonesWereRaised() {
        List<String> names = new ArrayList<>(Arrays.asList("Mali-G1-Ultra MC12", "Mali-G1-Premium MC8", "Mali-G1-Pro MC4",
                "Mali-G52", "Mali-G57 MC2", "Mali-G68 MC4", "Mali-G610 MC6", "Mali-G615 MC2", "Mali-G78 MP20",
                "Mali-G710 MC10", "Immortalis-G925 MC12", "Mali-T880", "PowerVR Rogue GE8320", "Samsung Xclipse 940"));
        for (int n = 200; n < 900; n++) names.add("Adreno (TM) " + n);
        List<String> raised = new ArrayList<>();
        for (String gpu : names) if (before(gpu, "") != rules.classify(gpu, "", 11000)) raised.add(gpu);
        assertEquals(Arrays.asList("Mali-G1-Ultra MC12", "Mali-G1-Premium MC8", "Adreno (TM) 650", "Adreno (TM) 660"), raised);
        for (String gpu : raised) {
            assertEquals(gpu, DeviceTier.YEU, before(gpu, ""));
            assertEquals(gpu, DeviceTier.TRUNG_BINH, rules.classify(gpu, "", 11000));
        }
        for (int n = 4000; n < 9000; n++) // Snapdragon 865, 870 and 888 (SM8250, SM8325, SM8350), without the GPU's name
            assertEquals("SM" + n, n / 100 == 82 || n / 100 == 83, before("", "SM" + n) != rules.classify("", "SM" + n, 11000));
    }

    /** What the phone counted as when a game without a mark was added. */
    private static DeviceTier before(String gpu, String soc) {
        return rules.classify(gpu, soc, 11000, DeviceTierRules.versionOf(""));
    }

    /**
     * "Tự động" works its RAM savings out again at each start: a game that was there before its phone counted as stronger
     * keeps them, whatever strength it was set up for, and one added now gets those of the phone's strength now.
     */
    @Test
    public void aGameThereBeforeKeepsItsStep() throws Exception {
        AgvnQuality.Level then = AgvnQuality.recommended(before("Adreno (TM) 650", "SM8250"));
        assertEquals(AgvnQuality.Level.LOW, then);
        assertTrue(AgvnMemorySaver.unityLowestQuality(then));
        assertEquals(192, AgvnMemorySaver.renpyCacheMb(then));
        assertTrue(AgvnMemorySaver.dxvkOptions(then).contains(AgvnMemorySaver.DXVK_FREE_PIPELINES));
        String mark = String.valueOf(rules.newest()); // as the importer writes it
        assertEquals(AgvnQuality.Level.MEDIUM, AgvnQuality.recommended(
                rules.classify("Adreno (TM) 650", "SM8250", 11000, DeviceTierRules.versionOf(mark))));
        assertEquals("a mark nobody can read: as none", 1, DeviceTierRules.versionOf("x"));
        assertEquals(1, DeviceTierRules.versionOf(null));
        assertEquals("rules without versions", 1, DeviceTierRules.parse("{}").newest());
        // only a new entry gets the mark, and nothing works out the step of a game from the phone alone
        String add = source("AgvnGameImporter"), put = "if (old.isEmpty()) shortcut.putExtra(EXTRA_TIER_RULES, ";
        assertTrue(add.indexOf(put) > add.indexOf("AgvnReimport.keep(shortcut, old, gave)"));
        for (String user : new String[]{"AgvnMemorySaver", "AgvnQuality", "AgvnFixes"})
            assertFalse(user, source(user).contains("DeviceTierManager.current("));
        assertTrue(source("AgvnRenpyGame").contains("extras.get(AgvnGameImporter.EXTRA_TIER_RULES)"));
    }

    private static String source(String name) throws Exception {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/winlator/cmod/agvn/" + name + ".java")),
                StandardCharsets.UTF_8);
    }

    @Test
    public void explainsTheTier() {
        String why = rules.why("Adreno (TM) 830", "SM8750", 5600);
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Adreno (TM) 830", "SM8750", 5600));
        assertTrue(why, why.startsWith("GPU \"Adreno (TM) 830\" → FLAGSHIP"));
        assertTrue(why, why.contains("RAM 5600 MB → TRUNG_BINH"));
        assertTrue(why, why.endsWith("= TRUNG_BINH"));
        String bySoc = rules.why("Unknown", "SM6375", 7500);
        assertTrue(bySoc, bySoc.contains("GPU \"Unknown\" không khớp; chip \"SM6375\" → YEU"));
        assertTrue(rules.why(null, null, 7500).contains("không rõ → TRUNG_BINH"));
    }

    @Test
    public void ramCapsTheTier() {
        assertEquals(DeviceTier.TRUNG_BINH, rules.classify("Adreno (TM) 830", "SM8750", 5600));
        assertEquals(DeviceTier.YEU, rules.classify("Adreno (TM) 830", "SM8750", 3700));
    }

    @Test
    public void presetsMatchTable() {
        assertEquals(24, rules.preset(DeviceTier.YEU).fps);
        assertEquals("854x480", rules.preset(DeviceTier.YEU).resolution);
        assertEquals(512, rules.preset(DeviceTier.YEU).texturePool);
        assertEquals(30, rules.preset(DeviceTier.FLAGSHIP).fps);
        assertEquals(768, DeviceTierRules.parse("{}").preset(DeviceTier.TRUNG_BINH).texturePool);
    }

    @Test
    public void weakTierCapsProfile() throws Exception {
        AgvnProfile p = AgvnProfile.parse("{\"schemaVersion\":1,\"name\":\"g\",\"resolution\":\"1280x720\",\"fpsLimit\":30,\"texturePool\":1024}");
        LaunchPresetResolver.Effective weak = LaunchPresetResolver.resolve(p, DeviceTier.YEU, rules.preset(DeviceTier.YEU));
        assertEquals("854x480", weak.resolution);
        assertEquals(24, weak.fps);
        assertEquals(512, weak.texturePool);

        LaunchPresetResolver.Effective strong = LaunchPresetResolver.resolve(p, DeviceTier.FLAGSHIP, rules.preset(DeviceTier.FLAGSHIP));
        assertEquals("1280x720", strong.resolution);
        assertEquals(30, strong.fps);
        assertEquals(1024, strong.texturePool);
    }

    @Test
    public void weakDeviceBlockWinsOnWeakTier() throws Exception {
        AgvnProfile p = AgvnProfile.parse("{\"schemaVersion\":1,\"name\":\"g\",\"fpsLimit\":30,"
                + "\"weakDevice\":{\"resolution\":\"960x544\",\"fpsLimit\":20}}");
        LaunchPresetResolver.Effective e = LaunchPresetResolver.resolve(p, DeviceTier.YEU, rules.preset(DeviceTier.YEU));
        assertEquals("960x544", e.resolution);
        assertEquals(20, e.fps);
        assertEquals(512, e.texturePool);
    }

    @Test
    public void missingProfileValuesUseTierPreset() throws Exception {
        AgvnProfile p = AgvnProfile.parse("{\"schemaVersion\":1,\"name\":\"g\"}");
        LaunchPresetResolver.Effective e = LaunchPresetResolver.resolve(p, DeviceTier.TRUNG_BINH, rules.preset(DeviceTier.TRUNG_BINH));
        assertEquals("960x544", e.resolution);
        assertEquals(30, e.fps);
        assertEquals(768, e.texturePool);
    }
}
