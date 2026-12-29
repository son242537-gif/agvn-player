/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import com.winlator.cmod.agvn.AgvnGameFit.Facts;
import com.winlator.cmod.agvn.AgvnGameFit.Fit;
import com.winlator.cmod.agvn.GameExeResolver.Engine;

import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * The games whose result is known, from docs/agvn/tu-sua-loi.md, giam-ram.md and the team's own phone (Adreno 830, 12 GB).
 * A new result comes here first. RAM is what the phone reports, less than it is sold with.
 */
public class AgvnGameFitTest {
    private static final int VULKAN_11 = 1 << 22 | 1 << 12, VULKAN_13 = 1 << 22 | 3 << 12;
    private static final String POWERVR = "PowerVR BXM-8-256";
    private static DeviceTierRules rules;

    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    @BeforeClass
    public static void load() throws Exception {
        rules = DeviceTierRules.parse(new String(Files.readAllBytes(
                Paths.get("src/main/assets/agvn/device-tiers.json")), StandardCharsets.UTF_8));
    }

    @Test
    public void gamesThatNeverCameUp() {
        assertEquals("Unity 2020, DirectX 11: no graphics in five starts",
                Fit.NO_DRIVER, unity(phone(POWERVR, VULKAN_11, 7300), 1500));
        assertEquals("WOLF RPG, DirectX 9: black in five starts",
                Fit.NO_32BIT, windows32(phone("Mali-G57 MC2", VULKAN_11, 7300), Engine.WOLFRPG));
        assertEquals("Ren'Py 7, its 32-bit exe: every way to draw failed",
                Fit.NO_32BIT, windows32(phone("Mali-G68 MC4", VULKAN_11, 7300), Engine.RENPY));
    }

    @Test
    public void gamesTooHeavyForTheirPhone() {
        assertEquals("black, or a menu without its background after 29 minutes",
                Fit.HEAVY, unreal(phone("Mali-G68", VULKAN_11, 7300)));
        assertEquals("the driver could not make its shaders", Fit.HEAVY, unreal(phone("Mali-G610 MC4", VULKAN_13, 7300)));
        assertEquals("killed for RAM while loading", Fit.HEAVY, unreal(phone("Mali-G610 MC6", VULKAN_13, 7300)));
        assertEquals("black, came up only with two settings changed",
                Fit.HEAVY, unreal(phone("Mali-G615 MC2", VULKAN_13, 7300)));
        assertEquals("over a minute of black, then a menu at 25 FPS",
                Fit.HEAVY, unreal(phone("Adreno (TM) 640", VULKAN_11, 5500)));
        assertEquals("killed for RAM at the same scene four times",
                Fit.HEAVY, unity(phone("Mali-G610 MC4", VULKAN_13, 7300), 10147));
        assertEquals("killed for RAM while loading, five times", Fit.HEAVY, unity(phone("Mali-G925", VULKAN_13, 11100), 3480));
        assertEquals("killed for RAM while loading", Fit.HEAVY, unity(ours(), 8900));
        assertEquals("killed for RAM while loading", Fit.HEAVY, unity(ours(), 9500));
        assertEquals("4 to 9 FPS", Fit.HEAVY, unity(ours(), 20400));
    }

    @Test
    public void gamesThatRunWithLowerGraphics() {
        assertEquals("the 8900 MB game made smaller: killed after 80 s", Fit.LOWER, unity(ours(), 5600));
        assertEquals("smaller still: plays, 681 MB of RAM left", Fit.LOWER, unity(ours(), 3900));
        assertEquals("the 9500 MB game made smaller: 27 to 29 FPS", Fit.LOWER, unity(ours(), 6300));
        assertEquals("the 20400 MB game made smaller: 17 to 20 FPS", Fit.LOWER, unity(ours(), 5500));
        assertEquals("draws as it should, 43 s of loading", Fit.LOWER, unity(phone("Mali-G57 MC2", VULKAN_13, 7300), 1430));
        assertEquals("stops for 1 to 5 s, 600 MB of RAM left",
                Fit.LOWER, unreal(phone("Mali-G925-Immortalis MC12", VULKAN_13, 11100)));
        assertEquals("stable with 12 GB of RAM, not known with 8 GB",
                Fit.LOWER, unreal(phone("Adreno (TM) 830", VULKAN_13, 7300)));
    }

    @Test
    public void gamesThatRunWell() {
        assertEquals("Unreal 5, DirectX 11: a stable 30 FPS", Fit.GOOD, unreal(ours()));
        assertEquals("29 to 30 FPS", Fit.GOOD, unity(ours(), 2870));
        assertEquals("30 FPS", Fit.GOOD, unity(ours(), 670));
        assertEquals("long loading, then it draws", Fit.GOOD, unity(phone("Adreno (TM) 725", VULKAN_13, 7300), 1280));
        for (Engine engine : new Engine[]{Engine.WOLFRPG, Engine.KIRIKIRI, Engine.GAMEMAKER, Engine.RENPY})
            assertEquals(engine + " in Windows, 32-bit", Fit.GOOD, windows32(ours(), engine));
        assertEquals("VX Ace", Fit.GOOD, light(phone("Mali-G57", VULKAN_11, 7300), Engine.RPGMAKER));
        assertEquals("VX Ace", Fit.GOOD, light(phone("Adreno (TM) 610", VULKAN_11, 3700), Engine.RPGMAKER));
        assertEquals("MV", Fit.GOOD, light(phone("Mali-G610 MC6", VULKAN_13, 7300), Engine.RPGMAKER_MV));
        assertEquals("Ren'Py 8", Fit.GOOD, light(phone("Adreno (TM) 750", VULKAN_13, 11100), Engine.RENPY));
        assertEquals("Godot 4, 3D", Fit.GOOD, light(ours(), Engine.GODOT));
    }

    /** No guess is better than a wrong one: nothing is known of these, or it does not tell. */
    @Test
    public void saysNothingWhereNoResultIsKnown() {
        assertEquals("a game of an unknown engine that draws with OpenGL",
                Fit.UNKNOWN, windows32(phone("Mali-G57 MC2", VULKAN_11, 7300), Engine.UNKNOWN));
        assertEquals("the same on a strong phone", Fit.UNKNOWN, windows32(ours(), Engine.UNKNOWN));
        for (String gpu : new String[]{"", "Adreno (TM) 845", "Adreno (TM) 850", "Adreno (TM) 540", "Samsung Xclipse 960",
                "Maleoon 910", "PowerVR DXT-48-1536"}) {
            assertEquals(gpu, Fit.UNKNOWN, unity(phone(gpu, VULKAN_13, 11100), 3000));
            assertEquals(gpu, Fit.UNKNOWN, unreal(phone(gpu, VULKAN_13, 11100)));
        }
        assertEquals("a small Unity game on a phone with 4 GB",
                Fit.UNKNOWN, unity(phone("Adreno (TM) 619", VULKAN_11, 3700), 300));
        assertEquals("a Unity game whose files are not where its exe says", Fit.UNKNOWN, unity(ours(), 0));
        assertEquals("a PowerVR driver with Vulkan 1.3 has what DirectX 11 needs",
                Fit.UNKNOWN, unity(phone(POWERVR, VULKAN_13, 7300), 700));
        assertEquals("a web page on a weak phone", Fit.UNKNOWN, light(phone("Mali-G57", VULKAN_13, 7300), Engine.RPGMAKER_MV));
        assertEquals("Godot on a phone of the middle", Fit.UNKNOWN, light(phone("Mali-G610 MC6", VULKAN_13, 7300), Engine.GODOT));
        assertEquals("a phone with 2 GB", Fit.UNKNOWN, light(phone("Mali-G57", VULKAN_11, 1800), Engine.RPGMAKER));
        assertEquals("a 2D game in Windows on a weak phone",
                Fit.UNKNOWN, windows32(phone("Mali-G57 MC2", VULKAN_13, 7300), Engine.WOLFRPG));
    }

    /** The two "probably cannot" lines keep to what they are about. */
    @Test
    public void onlyTheKnownDriversCannot() {
        assertEquals("needs no DirectX", Fit.GOOD, light(phone(POWERVR, VULKAN_11, 7300), Engine.RPGMAKER));
        assertEquals("Vulkan 1.3 does not help a Rogue", Fit.NO_DRIVER, unreal(phone("PowerVR Rogue GE8322", VULKAN_13, 3700)));
        assertEquals("not known: no driver version", Fit.UNKNOWN, unity(phone(POWERVR, 0, 7300), 700));
        Facts exe64 = phone("Mali-G68 MC4", VULKAN_11, 7300);
        exe64.engine = Engine.RENPY;
        assertEquals("the 64-bit exe reaches all memory", Fit.UNKNOWN, AgvnGameFit.of(exe64));
        assertEquals("Turnip gives a 32-bit game its memory",
                Fit.GOOD, windows32(phone("Adreno (TM) 730", VULKAN_11, 7300), Engine.WOLFRPG));
        Facts d3d = phone("Mali-G57 MC2", VULKAN_11, 7300);
        d3d.direct3d = true;
        assertEquals(Fit.NO_32BIT, windows32(d3d, Engine.UNKNOWN));
    }

    @Test
    public void filmsAndSoundDoNotCountAsTheGamesSize() throws Exception {
        File data = folder.newFolder("Game_Data");
        file(data, "resources.assets", 3);
        file(data, "sharedassets0.resource", 9); // the sound of resources.assets' kind of file
        File bundles = new File(data, "StreamingAssets/aa");
        file(bundles, "windows.ab", 2);
        file(bundles, "video.ab", 9);
        file(new File(data, "StreamingAssets/Movies"), "1.dat", 9);
        file(bundles, "opening.MP4", 9);
        assertEquals(5, AgvnGameFit.dataMb(data, 100));
        assertEquals("no folder", 0, AgvnGameFit.dataMb(null, 100));
    }

    @Test
    public void stopsReadingOnceTheSizeSaysEnough() throws Exception {
        File data = folder.newFolder("Big_Data");
        for (int i = 0; i < 5; i++) file(data, "level" + i, 4);
        assertEquals(8, AgvnGameFit.dataMb(data, 6));
    }

    private static Facts phone(String gpu, int vulkan, long ramMb) {
        Facts f = new Facts();
        f.gpu = gpu;
        f.vulkan = vulkan;
        f.ramMb = ramMb;
        f.tier = rules.classify(gpu, "", ramMb);
        return f;
    }

    private static Facts ours() {
        return phone("Adreno (TM) 830", VULKAN_13, 11100);
    }

    private static Fit unity(Facts f, long dataMb) {
        f.engine = Engine.UNITY;
        f.dataMb = dataMb;
        return AgvnGameFit.of(f);
    }

    private static Fit unreal(Facts f) {
        f.engine = Engine.UNREAL;
        return AgvnGameFit.of(f);
    }

    private static Fit windows32(Facts f, Engine engine) {
        f.engine = engine;
        f.exe32 = true;
        return AgvnGameFit.of(f);
    }

    private static Fit light(Facts f, Engine engine) {
        f.engine = engine;
        f.light = true;
        return AgvnGameFit.of(f);
    }

    private static void file(File dir, String name, int mb) throws IOException {
        dir.mkdirs();
        try (RandomAccessFile f = new RandomAccessFile(new File(dir, name), "rw")) {
            f.setLength((long) mb << 20);
        }
    }
}
