/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** "Tự sửa lỗi": game-problems.json read with the lines Wine, DXVK, Godot and Unity really print. */
public class AgvnDoctorTest {
    private static final Set<String> FIXES = new HashSet<>(Arrays.asList("restore-good", "reset", "quality-down",
            "quality-up", "dxvk-other", "dxvk-old", "dxvk-arm64ec", "driver-other", "wined3d", "godot-renderer", "godot-angle", "godot-undo",
            "render-gmem", "render-auto", "emulator-stable", "emulator-fast", "emulator-fexcore", "wincomponent", "power-save-settings",
            "app-settings", "send-logs", "run-windows", "rgss-frameskip", "rgss-light", "renpy-volume", "easyrpg-light", "wrapper-constants", "wrapper-clip", "wine-mono",
            "wine-old", "dxvk-back", "render-sysmem", "turnip-nolrz", "turnip-noubwc", "async-off", "present-sync",
            "bcn-full", "bcn-astc", "bcn-cpu", "unity-quality-own", "audio-other", "locale-ja", "locale-zh", "godot-light",
            "godot-light-renderer", "mods-off", "raw-mouse", "ue-wait", "exe-64", "exe-main", "dll-wine", "emulator-order",
            "esync-off", "emulator-wowbox64", "page-light", "media-old", "wine-new", "wine-11", "vk-no-shared",
            "present-wait-off", "gdiplus-text", "renpy-light", "renpy-angle", "large-address", AgvnStartHang.FIX,
            AgvnUnityGc.FIX, AgvnGoodParts.FIX, AgvnTurnipChips.EARLY, AgvnTurnipChips.FLUSH, AgvnTurnipChips.HINT,
            AgvnSmcFix.OFF, AgvnSmcFix.FULL, AgvnWineRtp.FIX, AgvnLargeAddress.LESS, "unity-gfx-direct", "fex-new",
            "memory-opaque", "memory-ahb", "dxvk-sarek", AgvnDx12.FIX, AgvnDirectDraw.CNC, AgvnDirectDraw.D7VK,
            "runtime-mfc", "runtime-openal", "runtime-physx", AgvnFontConfig.FIX, AgvnVramTold.FIX, AgvnDirectAudio.FIX,
            AgvnMidiFix.FIX, AgvnEngineRules.HEAP, AgvnEngineRules.UNREAL_11, AgvnEngineRules.MOVIE));
    private static final Set<String> CONDITIONS = new HashSet<>(Arrays.asList("failed", "no-start", "crash", "ended",
            "ended-early", "godot-switched", "changed", "small-screen", "killed-low-memory", "killed-background", "low-ram",
            "ram-saved", "live", "light", "script-error", "page-crash", "frozen", "reported", "module-code",
            "closed-on-start", "dx12-ended", "froze", "chromium", "helper-exe", "guarded", "media-new", "gpu-room", "killed-ram-limit",
            "swapchain-last", "gpu-stopped", "dotnet-crash", "movie-end", "windows", "at-rest", "loading"));
    static AgvnProblemCatalog catalog;

    @BeforeClass
    public static void load() throws IOException {
        try (Reader in = Files.newBufferedReader(new File("src/main/assets/" + AgvnProblemCatalog.ASSET).toPath(), StandardCharsets.UTF_8)) {
            catalog = AgvnProblemCatalog.parse(in);
        }
    }

    /** A game that closed by itself before drawing its window, having printed {@code lines}. */
    private static AgvnEvidence noStart(String... lines) {
        AgvnEvidence ev = new AgvnEvidence();
        ev.endedByGame = true;
        ev.seconds = 8;
        ev.lines.addAll(Arrays.asList(lines));
        return ev;
    }

    private static String found(AgvnEvidence ev) {
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        return f != null ? f.id() : null;
    }

    @Test
    public void everyProblemIsComplete() {
        Set<String> ids = new HashSet<>();
        for (AgvnProblemCatalog.Problem p : catalog.all()) {
            assertTrue("duplicate " + p.id, ids.add(p.id));
            assertFalse(p.id, p.title == null || p.title.isEmpty() || p.cause == null || p.cause.isEmpty());
            assertFalse(p.id + " has no fix", p.fixes == null || p.fixes.isEmpty());
            for (String fix : p.fixes) assertTrue(p.id + ": unknown fix " + fix, FIXES.contains(fix));
            if (p.when != null) for (String c : p.when) assertTrue(p.id + ": unknown condition " + c, CONDITIONS.contains(c));
        }
        for (String live : Arrays.asList("slow-gpu", "slow-cpu", "slow", "slow-unknown", "power-save"))
            assertNotNull(live, catalog.byId(live));
        for (String ranOut : AgvnMemorySaver.OUT_OF_RAM) assertNotNull(ranOut, catalog.byId(ranOut));
    }

    @Test
    public void missingDllNamesTheFile() {
        AgvnEvidence ev = noStart("0024:err:module:import_dll Library MSVCP140.dll (which is needed by L\"C:\\\\Games\\\\Cleaner\\\\Game.exe\") not found",
                "0024:err:module:loader_init Importing dlls for L\"C:\\\\Games\\\\Cleaner\\\\Game.exe\" failed, status c0000135");
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        assertEquals("missing-dll", f.id());
        assertEquals("Game thiếu file MSVCP140.dll", f.title());
        assertTrue(f.cause(), f.cause().contains("MSVCP140.dll"));
        assertEquals("steam", found(noStart("0024:err:module:import_dll Library steam_api64.dll (which is needed by L\"C:\\\\g\\\\a.exe\") not found")));
        assertEquals("bad-dll", found(noStart("0024:err:module:import_dll Loading library fmod.dll (which is needed by "
                + "L\"C:\\\\g\\\\a.exe\") failed (error c000007b).")));
        assertEquals("dotnet", found(noStart("0110:err:mscoree:CLRRuntimeInfo_GetRuntimeHost Wine Mono is not installed")));
    }

    @Test
    public void directXErrorsOfDxvk() {
        assertEquals("dxvk-no-adapter", found(noStart("warn:  DXVK: No adapters found. Please check your device filter settings "
                + "and Vulkan setup. A Vulkan 1.3 capable driver is required.")));
        assertEquals("directx", found(noStart("err:   DxvkAdapter: Failed to create device",
                "err:   D3D11InternalCreateDevice: Failed to create D3D11 device")));
        assertEquals("directx", found(noStart("InitializeEngineGraphics failed"))); // Unity's Player.log
        AgvnEvidence ran = noStart("err:   D3D11InternalCreateDevice: Minimum required feature level D3D_FEATURE_LEVEL_11_1 not supported");
        ran.started = true; // it tried 11_1, then ran on 11_0: nothing to fix
        ran.endedByGame = false;
        ran.playerQuit = true;
        assertNull(found(ran));
        AgvnEvidence lost = new AgvnEvidence();
        lost.started = lost.endedByGame = true;
        lost.lines.add("err:   DxvkSubmissionQueue: Command submission failed: VK_ERROR_DEVICE_LOST");
        assertEquals("gpu-lost", found(lost));
        lost.lines.set(0, "Could not allocate memory: System out of memory!");
        assertEquals("memory", found(lost));
    }

    @Test
    public void aThirtyTwoBitGameGetsNoGpuMemory() {
        // Being Adik 0.12.1 (Ren'Py 7.4.10, BeingADIK-32.exe) on a realme RMX3686 (Mali-G68), 17/10/2026: Zink did not
        // start, DXVK made no device for ANGLE, and the window stayed black until the player quit minutes later: no
        // problem was found, so such a run could count as one that went well.
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.playerQuit = true;
        ev.seconds = 200;
        ev.lines.addAll(Arrays.asList("failed to load driver: zink",
                "err:   DxvkMemoryAllocator: Mapping memory failed with VK_ERROR_MEMORY_MAP_FAILED",
                "err:   DxvkMemoryAllocator: Memory allocation failed",
                "err:   D3D11CoreCreateDevice: Failed to create D3D11 device"));
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        assertEquals("dxvk-map-32", f.id());
        assertEquals("its 64-bit exe first; a Mali phone has no other driver", Arrays.asList(AgvnExe64.FIX, "driver-other",
                "memory-opaque", "memory-ahb", "wined3d", "send-logs"), f.fixes());
        assertEquals("then a game that cannot start DirectX", AgvnExe64.FIX, catalog.finding("directx",
                Collections.<String, String>emptyMap()).fixes().get(0));
    }

    @Test
    public void theDriverRefusesGpuMemoryThatIsThere() {
        // An Unreal Engine 5 game (Shipping, DX11) on a Xiaomi 2510DPC44G (Adreno 830), 30/10/2026: its shared 4 MB
        // render target refused in every memory type with 448 MB of a 3355 MB budget used; it froze or showed
        // "CreateTexture2D(...) failed with error E_INVALIDARG", and was read as running out of graphics memory
        String[] refused = {"err:   DxvkMemoryAllocator: Memory allocation failed", "err:     Size:      4145152",
                "err:     Alignment: 4096", "err:     Mem types: 0,1,2",
                "err:   Heap  Size (MiB)  Allocated   Used        Reserved    Budget",
                "err:    0:     8341         448         193         207        3355"};
        AgvnEvidence froze = new AgvnEvidence();
        froze.started = froze.playerQuit = true;
        froze.seconds = 80;
        froze.frozenS = 55;
        froze.frozenPresses = 9;
        froze.lines.addAll(Arrays.asList(refused));
        AgvnProblemCatalog.Finding f = catalog.find(froze);
        assertEquals("gpu-refused", f.id());
        assertEquals("the memory types: only for a 32-bit game that has one (AgvnMemoryType)", Arrays.asList("memory-opaque",
                "memory-ahb", "vk-no-shared", "driver-other", "dxvk-other", "dxvk-sarek", "send-logs"), f.fixes());
        assertFalse("not running out of RAM", AgvnMemorySaver.ranOutOfRam(f.id()));

        AgvnEvidence full = noStart(refused);
        full.lines.set(5, "err:    0:     8341        3290        3100        3300        3355");
        full.crashed = true;
        assertEquals("a heap at its budget ran out", "gpu-memory", found(full));
        assertTrue(AgvnGpuAlloc.roomLeft(Arrays.asList(refused)));

        // DXVK 1.10.3's own lines (Mali's default)
        assertTrue(AgvnGpuAlloc.roomLeft(Arrays.asList("err:   DxvkMemoryAllocator: Memory allocation failed",
                "  Size:      4145152", "  Alignment: 4096", "  Mem flags: 0x1", "  Mem types: 0x7",
                "err:   Heap 0: 448 MB allocated, 193 MB used, 450 MB allocated (driver), 3355 MB budget (driver), 8341 MB total",
                "err:   DxvkMemoryAllocator: Memory allocation failed")));
        assertFalse(AgvnGpuAlloc.roomLeft(Arrays.asList("err:   DxvkMemoryAllocator: Memory allocation failed",
                "  Size:      67108864", "err:   Heap 0: 3200 MB allocated, 3100 MB used, 3300 MB allocated (driver), "
                        + "3355 MB budget (driver), 8341 MB total")));
        assertFalse("no heap listed", AgvnGpuAlloc.roomLeft(Collections.singletonList("err:   DxvkMemoryAllocator: Memory allocation failed")));

        assertEquals("version=turnip26.2.0;blacklistedExtensions=VK_KHR_external_memory_fd;resourceType=ahb",
                AgvnGpuAlloc.withHidden("version=turnip26.2.0;blacklistedExtensions="));
        assertEquals("version=System;blacklistedExtensions=VK_EXT_a,VK_KHR_external_memory_fd;resourceType=ahb;gpuName=Device",
                AgvnGpuAlloc.withHidden("version=System;blacklistedExtensions=VK_EXT_a;resourceType=auto;gpuName=Device"));
        String once = "blacklistedExtensions=VK_KHR_external_memory_fd";
        assertEquals(once, AgvnGpuAlloc.withHidden(once));
    }

    @Test
    public void aDotNetGameThatEndedWithACrashCode() {
        // a .NET game (GDI+, POCO F8 Pro, 07/11/2026): 0xC0000005 at its first Vietnamese menu, no line in Wine's log;
        // agvn-winhandler.exe reported the code, and it read as a game that closed by itself
        AgvnEvidence ev = noStart();
        ev.dotNet = ev.exitCrash = true;
        ev.params.put("crash", "mã thoát 0xC0000005 (lỗi truy cập bộ nhớ)");
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        assertEquals("dotnet-crash", f.id());
        assertEquals(AgvnMlangFix.FIX, f.fixes().get(0));
        assertTrue(f.cause(), f.cause().contains("mã thoát 0xC0000005"));
        AgvnEvidence wine = noStart("wine: Unhandled page fault on read access to 000000E0 at address 7B0A1234");
        wine.crashed = wine.dotNet = true;
        assertEquals("Wine's own crash report too", "dotnet-crash", found(wine));
        AgvnEvidence other = noStart();
        other.exitCrash = true;
        assertNotEquals("not a .NET game", "dotnet-crash", found(other));
        AgvnEvidence fine = noStart();
        fine.dotNet = true;
        assertNotEquals("a .NET game that just closed", "dotnet-crash", found(fine));
        AgvnEvidence mono = noStart("err:mscoree:load_mono Could not load Mono into this process");
        mono.dotNet = mono.exitCrash = true;
        assertEquals("Mono's own line names it first", "dotnet-load", found(mono));
    }

    @Test
    public void wineFailsInsideItsRpc() {
        // Three Gals (Unreal 5, Proton 10 arm64ec) on a Xiaomi 2510DPC44G (Adreno 830), 18/10/2026: an access violation
        // in rpcrt4 under OpenSCManagerW, then Unreal's crash handler kept a black screen. Wine printed no crash of its
        // own, the player swiped the app away, and nothing was asked.
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.playerQuit = true;
        ev.seconds = 210;
        ev.lines.addAll(Arrays.asList(
                "0134:warn:seh:dispatch_exception backtrace: --- Exception 0xc0000005.",
                "0134:warn:seh:dispatch_exception EXCEPTION_ACCESS_VIOLATION exception (code=c0000005) raised",
                "0134:warn:seh:virtual_unwind backtrace: 0000006FFF773ADC: L\"rpcrt4.dll\" + 0000000000053ADC.",
                "0134:warn:seh:virtual_unwind backtrace: 0000006FFFB8B044: L\"sechost.dll\" + 000000000001B044.",
                "0134:warn:seh:virtual_unwind backtrace: 000000014463DF1E: L\"ThreeGals-Win64-Shipping.exe\" + 000000000463DF1E."));
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        assertEquals("wine-rpc-crash", f.id());
        assertEquals("Proton 9 first", Arrays.asList("wine-old", "emulator-stable", "send-logs"), f.fixes());
        AgvnEvidence game = new AgvnEvidence();
        game.started = game.playerQuit = true;
        game.seconds = 210;
        game.lines.addAll(Arrays.asList(ev.lines.get(0), ev.lines.get(1), ev.lines.get(4)));
        assertNull("an exception of the game's own, that it handles", catalog.find(game));
    }

    @Test
    public void dxvkCannotReadACompressedTexture() {
        // Av Director Life (Unreal 5) on a vivo V2405A (Mali-G925), 15/10/2026, DXVK 2.3.1: Unreal's box
        // "CreateShaderResourceView(...) failed with error E_INVALIDARG", OK, and Wine ended with 0 after 30 s
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.endedByGame = true;
        ev.seconds = 30;
        ev.lines.addAll(Arrays.asList("warn:  DXGI: MakeWindowAssociation: Ignoring flags",
                "err:   D3D11: Cannot create shader resource view:", "err:     Resource type:   3",
                "err:     Resource usage:  8", "err:     Resource format: 70", "err:     View format:     72",
                "err:     View plane:      0"));
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        assertEquals("dxvk-view", f.id());
        assertEquals(Arrays.asList("dxvk-old", "bcn-astc", "driver-other", "send-logs"), f.fixes());
        ev.endedByGame = false; // the player quit a game that was still running: nothing to ask
        ev.playerQuit = true;
        assertNull(found(ev));
    }

    @Test
    public void unrealsOwnCrashBoxIsNamed() {
        // its title, as the app reads it from the box's window (AgvnUnrealBox), among Wine's lines
        String box = AgvnUnrealBox.LINE + "The UE-AVDirectorLife Game has crashed and will close";
        assertTrue(AgvnUnrealBox.crashBox("The UE4-Legend Game has crashed and will close"));
        assertFalse(AgvnUnrealBox.crashBox("AVDirectorLife"));
        assertFalse(AgvnUnrealBox.crashBox(null));
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.endedByGame = true;
        ev.seconds = 30;
        ev.lines.add(box);
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        assertEquals("ue-crash-box", f.id());
        assertEquals("dxvk-other", f.fixes().get(0));
        ev.endedByGame = false; // quit from the AGVN bar behind the box: the box still said it
        ev.playerQuit = true;
        assertEquals("ue-crash-box", found(ev));
        // DXVK's own line names the cause better (Av Director Life on DXVK 2.3.1)
        ev.endedByGame = true;
        ev.lines.add(0, "err:   D3D11: Cannot create shader resource view:");
        assertEquals("dxvk-view", found(ev));
    }

    @Test
    public void aGpuWithoutWhatDirectX11AndOpenGlNeed() {
        // Thorn Sin (Unity 2020.3) on a PowerVR BXM-8-256, Vulkan 1.1 (06/10): DXVK 1.10.3 had no feature level to
        // give, then WineD3D, the next fix, had no OpenGL, as Zink did not start on that driver
        AgvnProblemCatalog.Finding dxvk = catalog.find(noStart(
                "info:  D3D11CoreCreateDevice: Probing D3D_FEATURE_LEVEL_11_0",
                "err:   D3D11CoreCreateDevice: Requested feature level not supported",
                "InitializeEngineGraphics failed"));
        assertEquals("dx11-features", dxvk.id());
        assertEquals("another DXVK needs the same", Arrays.asList("driver-other", "wined3d", "send-logs"),
                dxvk.fixes());
        AgvnProblemCatalog.Finding gl = catalog.find(noStart(
                "WARNING: Some incorrect rendering might occur because the selected Vulkan device (Wrapper(PowerVR "
                        + "BXM-8-256)) doesn't support base Zink requirements: feats.features.fillModeNonSolid ",
                "glx: failed to create drisw screen",
                "failed to load driver: zink",
                "d3d11: failed to create factory (887a0004).",
                "InitializeEngineGraphics failed"));
        assertEquals(AgvnOpenGlCheck.PROBLEM, gl.id());
        assertEquals(Arrays.asList("dxvk-back", "driver-other", "send-logs"), gl.fixes());
        assertEquals("a Zink that only warns still starts", "directx", found(noStart(
                "WARNING: Some incorrect rendering might occur because the selected Vulkan device (Wrapper(Mali-G57)) "
                        + "doesn't support base Zink requirements: feats.features.fillModeNonSolid",
                "InitializeEngineGraphics failed")));
        assertEquals("System@24", AgvnOpenGlCheck.key("System", 24));
    }

    @Test
    public void godotGetsItsOwnAdvice() {
        AgvnEvidence ev = noStart("Godot Engine v4.3.stable.official.77dcf97d8 - https://godotengine.org");
        ev.engine = "GODOT";
        assertEquals("godot-no-start", found(ev));
        assertArrayEquals(new int[]{4, 3}, AgvnGodotGame.fromLines(ev.lines));
        ev.lines.add("WARNING: Your video card drivers seem not to support the required OpenGL 3.3 version, switching to ANGLE.");
        assertEquals("godot-opengl", found(ev));
        assertArrayEquals(new int[]{3, 5}, AgvnGodotGame.fromLines(Collections.singletonList("Godot Engine v3.5.2.stable.official.170ba337a")));
        assertEquals(AgvnFixEdits.GODOT3_ARGS, AgvnFixEdits.godotArgs("3"));
        assertEquals(AgvnFixEdits.GODOT4_ARGS, AgvnFixEdits.godotArgs(null));
    }

    @Test
    public void aGameThatRefusesASmallScreen() {
        // "The current resolution is too low to run this game.": an error box, nothing in the log
        AgvnEvidence ev = noStart();
        ev.smallScreen = true;
        ev.params.put("screen", "640×360");
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        assertEquals("low-resolution", f.id());
        assertEquals("Game không chạy ở độ phân giải 640×360", f.title());
        assertEquals(Arrays.asList("quality-up", "restore-good"), f.fixes());
        ev.smallScreen = false;
        ev.changed = true;
        assertEquals("no-start-after-change", found(ev));
        ev.changed = false;
        assertEquals("no-start", found(ev));
    }

    @Test
    public void whoEndedTheGameMatters() {
        AgvnEvidence quit = new AgvnEvidence();
        quit.playerQuit = true;
        quit.seconds = 5;
        assertNull("left at once: nothing to say", found(quit));
        quit.seconds = 15;
        assertEquals("only an error box for 15 s", "no-start", found(quit));
        quit.bigWindowSeen = true; // a Ren'Py presplash: still loading
        assertNull(found(quit));
        AgvnEvidence played = new AgvnEvidence();
        played.started = played.playerQuit = true;
        played.seconds = 600;
        assertNull(found(played));
        assertTrue(played.good());
        AgvnEvidence crash = new AgvnEvidence();
        crash.crashed = crash.started = true;
        crash.params.put("crash", "page fault đọc 0x0 trong game.exe+0x1234");
        AgvnProblemCatalog.Finding f = catalog.find(crash);
        assertEquals("crash", f.id());
        assertTrue(f.cause(), f.cause().contains("page fault đọc 0x0"));
        assertFalse(crash.good());
        crash.changed = true;
        assertEquals("crash-after-change", found(crash));
    }

    @Test
    public void aGameThatFrozeBeforeItClosedDidNotRunWell() {
        // Party Me (Godot on ANGLE) on a Mali-G615: no frame for 22 s while the player tapped on, then it closed itself
        // 88 s in. 0.1.17 kept that run as good, which forgot the renderers tried, so the app went round them again.
        long start = 5_000_000;
        AgvnSessionTrack.start(start);
        assertEquals("not ended yet", -1, AgvnSessionTrack.frozenSecondsAtEnd());
        for (int i = 0; i < AgvnSessionTrack.STARTED_UPDATES; i++) AgvnSessionTrack.onFrame(start + 30_000 + i * 33);
        AgvnSessionTrack.onFrame(start + 60_000);
        for (int i = 0; i < 3; i++) AgvnSessionTrack.onPress();
        AgvnSessionTrack.onFrame(start + 66_000); // it answered
        assertEquals(0, AgvnSessionTrack.pressesWithoutFrame());
        for (int i = 0; i < 18; i++) AgvnSessionTrack.onPress();
        AgvnSessionTrack.noteEnd(start + 88_000);
        AgvnSessionTrack.noteEnd(start + 90_000); // the player's exit after Wine's: the first end counts
        assertEquals(22, AgvnSessionTrack.frozenSecondsAtEnd());
        assertEquals(18, AgvnSessionTrack.pressesWithoutFrame());

        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.endedByGame = true;
        ev.seconds = 88;
        ev.frozenS = AgvnSessionTrack.frozenSecondsAtEnd();
        ev.frozenPresses = AgvnSessionTrack.pressesWithoutFrame();
        assertTrue(ev.frozeAtEnd());
        assertFalse(ev.good());
        assertNull("nothing new to ask", found(ev));
        ev.frozenPresses = 2; // a static screen the player hardly touched
        assertTrue(ev.good());
        ev.frozenPresses = 18;
        ev.frozenS = 3; // its last frame just before a menu's "Thoát"
        assertTrue(ev.good());
        AgvnSessionTrack.start(start + 100_000);
        AgvnSessionTrack.onFrame(start + 101_000); // one frame through Present, then EGL or DisplayX
        for (int i = 0; i < 30; i++) AgvnSessionTrack.onPress();
        AgvnSessionTrack.noteEnd(start + 400_000);
        assertEquals("too few frames to judge", -1, AgvnSessionTrack.frozenSecondsAtEnd());
    }

    @Test
    public void aGameWhoseFileIsGone() {
        // Monster Black Market on a Mali-G615: Wine's box from winhandler.exe, then the game closed 7 s in;
        // 0.1.17 said "Game không chạy với cấu hình mới"
        AgvnEvidence ev = noStart("00cc:trace:msgbox:MSGBOX_OnInit L\"File not found.\\r\\n\"");
        assertEquals("file-not-found", found(ev));
        ev.changed = true;
        assertEquals("file-not-found", found(ev));
        assertEquals("only Wine's box", "no-start", found(noStart("File not found: save1.dat")));
    }

    @Test
    public void aGameThatEndsAsItsMovieBeginsIsOfferedProton10() {
        // Demonion II (WMV movies through wmvcore, Proton 9, Xiaomi 2510DPC44G, 10/11/2026): 2 min 40 s of play, then
        // Wine began a movie and the game was gone 1.8 s later, Wine saying nothing more
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = true;
        ev.endedByGame = true;
        ev.seconds = 160;
        ev.movieEndMs = 1800;
        ev.lines.addAll(Arrays.asList(
                "0:00:00.124088125 22712 0xb40000773b2cc9e0 WARN                    WINE wg_parser.c:1466:pad_removed_cb: No pin matching pad \"src_0\" found.",
                "0:00:00.145314219 22712 0xb40000773b2cf500 WARN                    WINE wg_parser.c:999:sink_event_cb: Ignoring \"stream-start\" event."));
        assertEquals("movie-crash", found(ev));
        assertEquals(Arrays.asList("wine-new", "emulator-stable", "kirikiri-movie", "wine-11", "wine-old", "send-logs"),
                catalog.byId("movie-crash").fixes);
        assertFalse("not a good run", ev.good());
        ev.exitKnown = true;
        ev.exitCrash = true; // agvn-winhandler.exe told a crash code
        assertEquals("movie-crash", found(ev));

        ev.exitCrash = false; // code 0 or the game's own: it quit after its movie
        assertNull(found(ev));
        assertTrue(ev.good());
        ev.exitKnown = false;
        ev.movieEndMs = 8000; // the movie began long before
        assertNull(found(ev));
        ev.movieEndMs = 1800;
        ev.endedByGame = false;
        ev.playerQuit = true;
        assertNull("the player quit", found(ev));
    }

    @Test
    public void aMovieThatNeedsSteamsConverterIsReadTheOldWay() {
        // Tenants of the Dead (Unity 2019.4, Mali-G57, 0.1.69, 26/10/2026): black at a scene change; the player quit
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = true;
        ev.playerQuit = true;
        ev.seconds = 360;
        ev.newMediaSource = true;
        ev.lines.addAll(Arrays.asList(
                "0:00:02.164378100 22842 0xb400007c7b4a32e0 ERROR                   WINE wg_source.c:449:sink_event_caps: Cannot decode caps audio/mpeg, mpegversion=(int)1, rate=(int)44100, channels=(int)2",
                "winegstreamer: failed to create protondemuxer, are 64-bit GStreamer \"proton\" plugins installed?",
                "0:00:02.174336062 22842 0xb400007c7b4a32e0 ERROR                   WINE wg_source.c:777:initialize_transcoding: Failed to re-initialize source 0xb400007d4b45dbb0"));
        assertEquals("movie-transcode", found(ev));
        assertEquals(Arrays.asList("media-old", "send-logs"), catalog.byId("movie-transcode").fixes);
        ev.newMediaSource = false;
        assertNull("read the old way already: asked no more", found(ev));
        assertTrue(AgvnMediaFoundation.oldSource("1"));
        assertTrue(AgvnMediaFoundation.oldSource(" 2 "));
        assertFalse(AgvnMediaFoundation.oldSource("0"));
        assertFalse("atoi(\"yes\") is 0", AgvnMediaFoundation.oldSource("yes"));
        assertFalse(AgvnMediaFoundation.oldSource((String) null));
        assertEquals("âm thanh MP3", AgvnMediaFoundation.kind("audio/mpeg, mpegversion=(int)1, rate=(int)44100, channels=(int)2"));
        assertEquals("âm thanh AAC", AgvnMediaFoundation.kind("audio/mpeg, mpegversion=(int)4, rate=(int)48000"));
        assertEquals("video/x-wmv", AgvnMediaFoundation.kind("video/x-wmv, wmvversion=(int)3"));
        assertNull(AgvnMediaFoundation.kind(null));
    }

    @Test
    public void wineThatLostItsServerAsItStartedIsNoGameProblem() {
        // Kinjo No Hitozuma (Unity), MEIZU 20 Pro, 06/11/2026: Wine ended with 1 within a second, three starts in a row;
        // the first was read as a screen too small (854x480), and "quality-up" and "reset" changed nothing
        AgvnEvidence ev = noStart("esync: up and running.", "Failed to open /etc/machine-id, error No such file or directory.",
                "wine client error:0: recvmsg: Connection reset by peer");
        ev.engine = "UNITY";
        ev.seconds = 1;
        ev.smallScreen = true;
        ev.params.put("screen", "854×480");
        assertEquals("wine-gone", found(ev));
        assertEquals(Arrays.asList("esync-off", "wine-new", "wine-11", "wine-old", "send-logs"),
                catalog.byId("wine-gone").fixes);
        assertEquals("low-resolution", found(noStartSmall("esync: up and running.")));
    }

    private static AgvnEvidence noStartSmall(String... lines) {
        AgvnEvidence ev = noStart(lines);
        ev.smallScreen = true;
        return ev;
    }

    @Test
    public void aGameThatFrozeRightAfterItsSwapChainWasMadeAgainIsOfferedNoPresentWait() {
        // Unity 2022.3, D3D11, Adreno 830, 0.1.74 (03/11/2026): its logo, then black at 0% CPU, the player tapping
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = true;
        ev.playerQuit = true;
        ev.seconds = 90;
        ev.shownS = 4;
        ev.frozenS = 80;
        ev.frozenPresses = 9;
        ev.lines.addAll(AgvnSwapchainStuckTest.REPORT);
        assertEquals("swapchain-frozen", found(ev));
        // it was not the wait on a frame but Unity's garbage collector (AgvnSwapchainStuck): those two go first
        assertEquals(Arrays.asList(AgvnStartHang.FIX, AgvnUnityGc.FIX, "present-wait-off", "present-sync"),
                catalog.byId("swapchain-frozen").fixes.subList(0, 4));
        ev.lines.add(AgvnLockWatch.NOTE + " luồng chính chờ khoá");
        assertEquals("a lock the app saw is the cause first", "deadlock", found(ev));
        ev.lines.remove(ev.lines.size() - 1);
        ev.frozenS = 2;
        ev.shownS = 85;
        assertNull("one that ran on after it", found(ev));
    }

    @Test
    public void aGameFrozenAtRestAfterItRanPastItsSwapChainIsOfferedTheLockFixes() {
        // Fuck Everything (Unity 6000.3 Mono, Adreno 825, 0.1.112, 30/11/2026): its logo, steam_api64.dll, then no
        // frame for 245 s, the busiest thread at 1% of a core; Present Wait and frame sync off or on alike
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = true;
        ev.playerQuit = true;
        ev.seconds = 270;
        ev.shownS = 6;
        ev.frozenS = 245;
        ev.frozenPresses = 16;
        ev.frozenCpu = 0.01;
        ev.lines.addAll(AgvnSwapchainStuckTest.FUCK_EVERYTHING);
        assertEquals("froze-waiting", found(ev));
        // a new start, then Unity's collector; "Chạy nhẹ" before the others, for the games that have one: it has neither
        // the CPU emulator nor Wine
        assertEquals(Arrays.asList(AgvnStartHang.FIX, AgvnUnityGc.FIX, "rgss-light", "easyrpg-light", "renpy-light",
                "page-light", "emulator-order", "esync-off"), catalog.byId("froze-waiting").fixes.subList(0, 8));
        ev.frozenCpu = 0.67;
        assertNull("frozen while a thread works: loading or a loop, not threads waiting", found(ev));
        ev.frozenCpu = -1;
        assertNull("not measured (paused, then quit)", found(ev));
        ev.frozenCpu = 0.01;
        ev.runner = AgvnHtmlGame.RUNNER_RENPY;
        assertNull("a \"Chạy nhẹ\" game has no FEX nor Wine", found(ev));
    }

    @Test
    public void aStillGameNobodyAskedAnythingOfDidNotFreeze() {
        // a Win32 sample that paints only when it has something new (POCO, 29/12/2026): 14 s untouched, "Thoát game"
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = true;
        ev.playerQuit = true;
        ev.seconds = 17;
        ev.shownS = 2;
        ev.frozenS = 14;
        ev.frozenCpu = 0.01;
        assertNull(found(ev));
        assertFalse("nor is it known to run well", ev.good());
        ev.frozenPresses = 1;
        assertEquals("a press it did not answer", "froze-waiting", found(ev));
        ev.playerQuit = false;
        ev.endedByGame = ev.exitKnown = ev.exitClean = true;
        assertNull("left from its own menu, which it answered by ending", found(ev));
        ev.frozenPresses = AgvnEvidence.FROZEN_PRESSES;
        assertEquals("pressed again and again", "froze-waiting", found(ev));
    }

    @Test
    public void aGameFrozenWhileItSearchesForAMissingFileIsToldSo() {
        // Kameko (Unity 6000.0 Mono, POCO F8 Pro, 01/12/2026): Mono looked for UnityEditor.CoreModule 250,000 times;
        // libagvnfastdir.so says so in Wine's output from the 10,000th answer on
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = true;
        ev.playerQuit = true;
        ev.seconds = 120;
        ev.shownS = 5;
        ev.frozenS = 100;
        ev.frozenPresses = 8;
        ev.frozenCpu = 0.1;
        ev.lines.addAll(AgvnSwapchainStuckTest.FUCK_EVERYTHING);
        ev.lines.add("[AGVN] Tra tệp: 10000 lần tìm tệp không có trong thư mục game được trả lời từ danh sách đã đọc, lần"
                + " cuối: /data/user/0/com.agvn.player/files/imagefs/home/xuser/.wine/dosdevices/f:/AGVN/KAMEKO/Kameko_Data"
                + "/Managed/Facades/UnityEditor.CoreModule.exe");
        assertEquals("not the threads, nor the CPU emulator", "froze-probing", found(ev));
        assertEquals(Arrays.asList("send-logs"), catalog.byId("froze-probing").fixes);
    }

    @Test
    public void aFrozenGameAtRestRightAfterItsSwapChainIsStillTheSwapChainsFirst() {
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = true;
        ev.playerQuit = true;
        ev.seconds = 90;
        ev.shownS = 4;
        ev.frozenS = 80;
        ev.frozenPresses = 9;
        ev.frozenCpu = 0;
        ev.lines.addAll(AgvnSwapchainStuckTest.REPORT);
        assertEquals("swapchain-frozen", found(ev));
    }

    @Test
    public void anElectronGameStuckOnItsFirstPageGetsItsPageInChayNhe() {
        // Electron 18 + Cocos Creator 2.4, Snapdragon 8 Elite, 0.1.68 (26/10/2026): its page and a loading bar at 0%,
        // then no frame for the last minute, the player pressing 11 times; Wine ended with 137 as the player quit
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = true;
        ev.playerQuit = true;
        ev.seconds = 200;
        ev.frozenS = 60;
        ev.frozenPresses = 11;
        ev.chromium = true;
        assertEquals("chromium-frozen", found(ev));
        // Proton 10 first: it ran that game at 30 FPS, Steam included (27/10/2026); its page in Chạy nhẹ has no Steam
        assertEquals(Arrays.asList("wine-new", "page-light", "emulator-stable", "emulator-order", "esync-off", "wine-11",
                        "send-logs"),
                catalog.byId("chromium-frozen").fixes);
        ev.frozenPresses = 0;
        ev.shownS = 3; // its first frames only: a loading screen
        assertEquals("chromium-frozen", found(ev));
        ev.chromium = false;
        assertNull("another game that froze is not told about Chromium", found(ev));
        ev.chromium = true;
        ev.frozenS = 2;
        ev.shownS = 190;
        assertNull("one that ran", found(ev));
        assertEquals(Arrays.asList("wine-new", "page-light"), catalog.byId("report-freeze").fixes.subList(0, 2));
    }

    @Test
    public void anElectronGameThatClosesAsItStartsGetsItsPageInChayNhe() {
        // Electron 44 on a POCO F8 Pro (31/10/2026): its page loaded, then all its processes ended after 6 s with no
        // window and no error; agvn-winhandler.exe 3 now ends then, and Wine with it
        AgvnEvidence ev = new AgvnEvidence();
        ev.endedByGame = true;
        ev.seconds = 9;
        ev.chromium = true;
        assertEquals("chromium-closed", found(ev));
        assertEquals(Arrays.asList("page-light", "wine-new", "wine-11", "send-logs"), catalog.byId("chromium-closed").fixes);
        ev.chromium = false;
        assertEquals("no-start", found(ev));
        ev.chromium = true;
        ev.started = true;
        ev.seconds = 900;
        ev.endedByGame = true;
        assertNull("one that ran a quarter of an hour, then closed from its own menu", found(ev));
        assertEquals("0", AgvnGameEnd.code(0));
        assertEquals("0xC0000005 (lỗi truy cập bộ nhớ)", AgvnGameEnd.code(0xC0000005));
    }

    @Test
    public void aDllThatCannotRunFromSharedStorage() {
        // an RPG Maker VX Ace game in Download on Proton 10 + FEX (POCO F8 Pro, 14/10/2026): RGSS301.dll's DllMain hit an
        // access violation, and Game.exe showed Wine's text of ERROR_NOACCESS, whether the game window drew or not
        String box = "0124:trace:msgbox:MSGBOX_OnInit L\"No access to memory location.\\r\\n\"";
        assertEquals("dll-no-access", found(noStart(
                "0124:warn:virtual:map_file_into_view noexec filesystem, mapped 0x1440000-0x154a000 without PROT_EXEC",
                "0124:warn:module:process_attach Initialization of L\"RGSS301.dll\" failed", box)));
        AgvnEvidence drew = new AgvnEvidence();
        drew.lines.add(box);
        assertEquals("dll-no-access", found(drew));
        // Proton 9 failed the same way, inside FEX (21/10/2026): the other 32-bit emulator before it
        assertEquals(Arrays.asList("rgss-light", AgvnEmulatorNoExec.FIX, "wine-old", "send-logs"),
                catalog.byId("dll-no-access").fixes);
        assertEquals("no box, no finding", "no-start", found(noStart("0124:warn:module:process_attach Initialization of "
                + "L\"RGSS301.dll\" failed")));
    }

    @Test
    public void aFileWineCannotRun() {
        // Yarisutemesubuta Cheat02 on an Adreno 610: Wine's box at the first start, which 0.1.19 read as "no-start";
        // then its exe, a .NET program, with no Wine Mono yet: the first fix installs it
        assertEquals("bad-exe", found(noStart("00d0:trace:msgbox:MSGBOX_OnInit L\"Bad EXE format for \"")));
        assertEquals("dotnet", found(noStart("00e4:err:mscoree:CLRRuntimeInfo_GetRuntimeHost Wine Mono is not installed")));
        // the engine's own exe first, for a .NET launcher beside it (GameMaker, 24/10/2026); else Wine Mono
        // "wine-old": a .NET game on Proton 10 or 11, whose own Wine Mono the app may not have
        assertEquals(Arrays.asList("exe-main", "wine-mono", "wine-old", "send-logs"), catalog.byId("dotnet").fixes);
        // Wine Mono there, but Wine could not load it or mscoree.dll: installing it again would not help
        assertEquals("dotnet-load", found(noStart("0110:err:mscoree:load_mono Could not load Mono into this process")));
        assertEquals("dotnet-load", found(noStart("0024:err:module:fixup_imports_ilonly mscoree.dll not found, "
                + "IL-only binary L\"Launcher.exe\" cannot be loaded")));
        assertFalse(catalog.byId("dotnet-load").fixes.contains("wine-mono"));
        assertEquals(AgvnExeMain.FIX, catalog.byId("dotnet-load").fixes.get(0));
    }

    @Test
    public void androidEndingTheApp() {
        AgvnEvidence ev = new AgvnEvidence();
        ev.killedReason = AgvnEvidence.REASON_LOW_MEMORY;
        assertEquals("killed-low-memory", found(ev));
        ev.ramSaved = true; // it already started with the most RAM savings: Lg Light's last run
        assertEquals("killed-low-memory-saved", found(ev));
        assertFalse(catalog.find(ev).fixes().contains("quality-down"));
        ev.ramSaved = false;
        ev.killedReason = AgvnEvidence.REASON_SIGNALED;
        ev.killedImportance = 125; // in the background, kept by AGVN's notification
        assertEquals("killed-background", found(ev));
        ev.killedImportance = 100; // on screen: not a background clean-up
        assertNull(found(ev));
        ev.killedReason = AgvnEvidence.REASON_TOO_MUCH; // Android's "excessive resource usage", behind another app
        ev.killedImportance = 400;
        assertEquals("killed-background", found(ev));
        assertTrue(AgvnExitReason.describe(9).contains("EXCESSIVE_RESOURCE_USAGE"));
        assertTrue("an unknown reason keeps its number", AgvnExitReason.describe(99).contains("99"));
        ev.killedReason = 10; // the player swiped AGVN away
        assertNull(found(ev));
    }

    @Test
    public void theAppWentOverTheRamAndroid17LetsItHold() {
        AgvnEvidence ev = new AgvnEvidence();
        ev.killedReason = new AgvnExitReason.Exit(13, 100, "MemoryLimiter:AnonSwap").cause();
        ev.killedImportance = 100;
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        assertEquals("killed-ram-limit", f.id());
        assertTrue("other apps are not to blame", f.cause().contains("đóng bớt app khác cũng không giúp được"));
        assertTrue("its next starts save the most RAM", AgvnMemorySaver.ranOutOfRam(f.id()));
        assertTrue(ev.ramBasis(null), ev.ramBasis(null).startsWith("Android báo đã tắt app vì app dùng quá mức RAM"));
        ev.killedImportance = 400; // behind another app, where the limit is lower: not a clean-up of the phone's
        assertEquals("killed-ram-limit", found(ev));
        ev.ramSaved = true;
        assertEquals("killed-ram-limit-saved", found(ev));
        assertFalse(catalog.find(ev).fixes().contains("quality-down"));
        assertTrue(AgvnMemorySaver.ranOutOfRam(found(ev)));
    }

    @Test
    public void onlyTheGamesProcessWentOverThatRam() {
        // the app lives, and Wine gives code 0 for a process the kernel ended: it read as a game that left by itself
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.endedByGame = ev.exitKnown = ev.exitClean = true;
        ev.seconds = 600;
        assertNull(found(ev));
        ev.processEnded = true;
        assertEquals("killed-ram-limit", found(ev));
        assertTrue(ev.ramBasis("0"), ev.ramBasis("0").contains("tắt một tiến trình của game"));
        ev.endedByGame = false;
        ev.playerQuit = true; // the game went on without that process, and the player left it
        assertNull(found(ev));
    }

    @Test
    public void aGameThatClosedAsRamRanOut() {
        // With The Devilish Her (Unity) on a Mali-G610 with 7.2 GB: Wine ended (code 0) at the same scene in every run,
        // without a crash or an out-of-memory line, 7-17 s after the RAM bar (641 and 525 MB free)
        long start = 1_000_000;
        AgvnSessionTrack.start(start);
        AgvnSessionTrack.memory(start + 160_000, 900, 737); // above the level of a 7.2 GB phone: not kept
        assertEquals(-1, AgvnSessionTrack.lowRamFreeMb(start + 165_000, AgvnDoctor.LOW_RAM_RECENT_MS));
        AgvnSessionTrack.memory(start + 165_000, 641, 737);
        assertEquals(641, AgvnSessionTrack.lowRamFreeMb(start + 172_000, AgvnDoctor.LOW_RAM_RECENT_MS));
        assertEquals("long before the end", -1, AgvnSessionTrack.lowRamFreeMb(start + 200_000, AgvnDoctor.LOW_RAM_RECENT_MS));
        AgvnSessionTrack.start(start + 300_000);
        assertEquals("a new game", -1, AgvnSessionTrack.lowRamFreeMb(start + 301_000, AgvnDoctor.LOW_RAM_RECENT_MS));

        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.endedByGame = true;
        ev.seconds = 169;
        ev.lowRamFreeMb = 641;
        ev.params.put("free", "641");
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        assertEquals("low-ram-end", f.id());
        assertTrue(f.cause(), f.cause().contains("chỉ còn trống 641 MB RAM"));
        assertEquals(Arrays.asList("restore-good", "quality-down", "bcn-astc", "bcn-cpu", "dxvk-sarek", "send-logs"), f.fixes());
        ev.endedByGame = false;
        ev.playerQuit = true;
        assertNull("the player quit with AGVN's own button", found(ev));
        ev.playerQuit = false;
        ev.endedByGame = true;
        ev.lowRamFreeMb = -1;
        assertNull("RAM to spare: the game closed itself, from its menu", found(ev));
        ev.lowRamFreeMb = 641;
        ev.crashed = true;
        assertEquals("a crash names its own cause", "crash", found(ev));
    }

    @Test
    public void aGameThatLeftByItselfWithRamLowDidNotRunOutOfRam() {
        // Wizard School Exchange Student (Unity, 3D) on a POCO with 11 GB, 01/12/2026: its own test called
        // Application.Quit(), exit code 0, with 796 and 738 MB free. Both runs read "low-ram-saved", and the game
        // had started with the most RAM savings ever since. A heavy game is under a tenth of the RAM all the time.
        long level = new AgvnMemoryRules(11_121).lowFreeMb;
        assertEquals(1112, level);
        assertEquals("a quarter of the bar's level", 278, AgvnMemoryRules.floorMb(level, 216));
        assertEquals("Android's own level when higher", 400, AgvnMemoryRules.floorMb(level, 400));
        assertEquals("never above the bar's", level, AgvnMemoryRules.floorMb(level, 5000));
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = ev.endedByGame = ev.exitKnown = ev.exitClean = true;
        ev.seconds = 247;
        ev.lowRamFreeMb = 796;
        ev.lowRamFloorMb = 278;
        ev.ramSaved = true;
        assertFalse(ev.lowRam());
        assertNull("it left by itself: no problem, and a run that went well", found(ev));
        assertTrue(ev.good());
        ev.ramSaved = false;
        assertNull(found(ev));
        // the same end with a code of its own, or a crash code, did fail while RAM was low
        ev.exitClean = false;
        assertEquals("low-ram-end", found(ev));
        assertEquals("RAM trống thấp nhất 30 giây cuối 796 MB (mức sàn 278 MB); mã thoát 0xC0000005 (lỗi truy cập "
                + "bộ nhớ)", ev.ramBasis(AgvnGameEnd.code(0xC0000005)));
        // code 0 with next to no RAM left: Wine gives 0 for a process the kernel killed
        ev.exitClean = true;
        ev.lowRamFreeMb = 150;
        assertEquals("low-ram-end", found(ev));
        assertEquals("RAM trống thấp nhất 30 giây cuối 150 MB (mức sàn 278 MB); mã thoát 0", ev.ramBasis("0"));
        // the floor not known (no memory watch): as before
        ev.lowRamFreeMb = 796;
        ev.lowRamFloorMb = 0;
        assertNull(found(ev));
        ev.exitClean = false; // nor the exit code: a game that closed with RAM low, as The Devilish Her
        assertEquals("low-ram-end", found(ev));
        assertEquals("RAM trống thấp nhất 30 giây cuối 796 MB; mã thoát không rõ", ev.ramBasis(null));
    }

    @Test
    public void aGameThatRanOutOfRamWhileLoadingRanOutOfRam() {
        // Lg Light (Lifeguard Holic, Unity 6) on a Mali-G925 with 11.1 GB: it never showed its first scene, reached
        // 5.6-7.1 GB and closed 10-19 s after free RAM fell to 242 and 367 MB. 0.1.17 read two of those runs as
        // "no-start" and "low-resolution", whose fixes (another DXVK, a higher Đồ họa step) cannot help.
        AgvnEvidence ev = noStart();
        ev.seconds = 87;
        ev.lowRamFreeMb = 242;
        ev.params.put("free", "242");
        ev.params.put("screen", "854×480");
        assertEquals("low-ram-end", found(ev));
        ev.smallScreen = true; // 640x360, the screen it ran out of RAM on, was not refused
        ev.params.put("screen", "640×360");
        assertEquals("low-ram-end", found(ev));
        assertFalse(AgvnDoctor.refusedScreen("low-ram-end", false, Collections.emptyList(), "640x360", null));
        ev.engine = "GODOT";
        assertEquals("not \"godot-no-start\"", "low-ram-end", found(ev));
        ev.engine = "";
        ev.lines.add("err:   DxvkAdapter: Failed to create device");
        assertEquals("what a line names comes first", "directx", found(ev));
        ev.lines.clear();
        ev.crashed = true;
        assertEquals("a crash Wine printed names its own cause", "crash", found(ev));
        ev.crashed = false;

        ev.ramSaved = true; // every one of those runs had Siêu nhẹ's savings: 1600x900 to 640x360 changed nothing
        AgvnProblemCatalog.Finding f = catalog.find(ev);
        assertEquals("low-ram-saved", f.id());
        assertTrue(f.cause(), f.cause().contains("chỉ còn trống 242 MB RAM"));
        assertTrue(f.cause(), f.cause().contains("đã chạy với mức tiết kiệm RAM cao nhất"));
        assertEquals(Arrays.asList("restore-good", "bcn-astc", "bcn-cpu", "dxvk-sarek", "send-logs"), f.fixes());
        assertTrue(AgvnMemorySaver.ranOutOfRam(f.id()));
        ev.lowRamFreeMb = -1;
        assertEquals("RAM to spare", "low-resolution", found(ev));
    }

    @Test
    public void aScreenTheGameRefusedIsRemembered() {
        List<String> screenOnly = Arrays.asList("screenSize", AgvnQuality.EXTRA_QUALITY);
        assertTrue(AgvnDoctor.refusedScreen("low-resolution", false, Collections.emptyList(), "640x360", null));
        assertTrue(AgvnDoctor.refusedScreen("no-start-after-change", true, screenOnly, "640x360", "854x480"));
        assertFalse("larger now", AgvnDoctor.refusedScreen("no-start-after-change", true, screenOnly, "1280x720", "854x480"));
        assertFalse("DXVK changed too", AgvnDoctor.refusedScreen("no-start-after-change", true,
                Arrays.asList("screenSize", "dxwrapperConfig"), "640x360", "854x480"));
        assertFalse(AgvnDoctor.refusedScreen("crash", true, screenOnly, "640x360", "854x480"));
        assertEquals(360, AgvnDoctor.screenLines("640x360"));
        assertEquals(Integer.MAX_VALUE, AgvnDoctor.screenLines("auto"));
    }

    @Test
    public void textsFillTheirValues() {
        assertEquals("a 1 ? b", AgvnProblemCatalog.fill("a {1} {missing} b", Collections.singletonMap("1", "1")));
        assertEquals("no braces", AgvnProblemCatalog.fill("no braces", Collections.emptyMap()));
        assertEquals("open {", AgvnProblemCatalog.fill("open {", Collections.emptyMap()));
    }

    /** A DLL beside the exe (a cheat's version.dll) that forwards only the game's functions: Wine's sound asked for more. */
    @Test
    public void aDllThatLacksAFunctionWineCalls() throws Exception {
        AgvnProblemCatalog.Finding f = catalog.find(noStart( // kernelbase's line, then winedbg's report
                "wine: Unimplemented function version.dll.GetFileVersionInfoSizeW called at address 7BC4B2C8 (thread 0024), starting debugger...",
                "Unhandled exception: unimplemented function version.dll.GetFileVersionInfoSizeW called in 32-bit code (0x7bc4b2c8)."));
        assertEquals("dll-function", f.id());
        assertEquals("File version.dll thiếu hàm", f.title());
        assertEquals("version.dll", f.params.get("1"));
        assertEquals(Arrays.asList("dll-wine", "send-logs"), f.fixes());
        assertEquals("dll-function", found(noStart("Unhandled exception: unimplemented function api-ms-win-core-path-l1-1-0.dll.PathCchCombineEx called in 64-bit code (0x0000000170033dbc).")));

        File exeDir = new File(Files.createTempDirectory("agvn-dll").toFile(), "game");
        assertTrue(exeDir.mkdirs());
        Files.write(new File(exeDir, "Version.DLL").toPath(), new byte[1]);
        assertEquals("version", AgvnDllProxy.dll(exeDir, "version.dll", ""));
        assertEquals("version", AgvnDllProxy.dll(exeDir, "VERSION.dll", "WINEDLLOVERRIDES=winmm=b"));
        assertNull("already Wine's", AgvnDllProxy.dll(exeDir, "version.dll", "WINEDLLOVERRIDES=version=b"));
        assertNull("Wine's own DLL lacks it: nothing to switch", AgvnDllProxy.dll(exeDir, "kernel32.dll", ""));
        assertNull(AgvnDllProxy.dll(exeDir, "../version.dll", ""));
        assertNull(AgvnDllProxy.dll(exeDir, null, ""));
        String env = AgvnDllProxy.apply("WINEDLLOVERRIDES=version=n,b;winmm=n,b DXVK_HUD=0", "version");
        assertTrue(env, env.contains("winmm=n,b") && env.contains("version=b") && !env.contains("version=n"));
        assertNull("once switched, not offered again", AgvnDllProxy.dll(exeDir, "version.dll", env));
    }

    @Test
    public void aFeatureLevelLineCountsOnlyForAGameThatNeverStarted() {
        // DXVK prints it for a game that asks for 11_1 first and then runs on 11_0; on such a phone every later crash
        // read "Game báo thiếu DirectX" and hid what the crash was (audit of 20/11/2026)
        String line = "err:   D3D11InternalCreateDevice: Minimum required feature level D3D_FEATURE_LEVEL_11_1 not supported";
        assertEquals("never started: DirectX it is", "directx", found(noStart(line)));
        AgvnEvidence later = new AgvnEvidence();
        later.started = later.crashed = true;
        later.seconds = 600;
        later.lines.add(line);
        assertEquals("crash", found(later));
        later.seconds = 20;
        assertEquals("a crash soon after its window too", "crash", found(later));
        later.lines.add("err:   DxvkAdapter: Failed to create device");
        assertEquals("a line that does say so still counts", "directx", found(later));
        assertNotNull(catalog.byId("directx").linesNoStart);
    }

    @Test
    public void aSessionOnTrialOrClosedToStartAgainIsNotKeptAsGood() {
        AgvnEvidence ev = new AgvnEvidence();
        ev.started = true;
        ev.seconds = 300;
        java.util.Properties state = new java.util.Properties();
        assertTrue(AgvnDoctor.keepsGood(ev, state, false));
        assertFalse("\"Mở lại game ngay\": the app closed it", AgvnDoctor.keepsGood(ev, state, true));
        AgvnRepair.begin(state, "report-flicker", Collections.emptyMap());
        AgvnRepair.trying(state, new AgvnFixes.Fix("async-off", "Tắt DXVK async", "0"));
        assertFalse("only the player's answer keeps a fix on trial", AgvnDoctor.keepsGood(ev, state, false));
        AgvnRepair.stopTrying(state);
        assertTrue(AgvnDoctor.keepsGood(ev, state, false));
        ev.crashed = true;
        assertFalse(AgvnDoctor.keepsGood(ev, state, false));

        // the restart as AgvnDoctorStore keeps it: this game's, asked for during this session, a moment ago
        java.util.Properties p = new java.util.Properties();
        p.setProperty("container", "3");
        p.setProperty("shortcut", "/c3/Desktop/Toeha.desktop");
        p.setProperty("time", "100000");
        AgvnDoctorStore.Entry again = new AgvnDoctorStore.Entry(p);
        assertTrue(AgvnDoctorStore.asked(again, 3, "/c3/Desktop/Toeha.desktop", 40_000, 101_000));
        assertFalse("another game's", AgvnDoctorStore.asked(again, 3, "/c3/Desktop/Other.desktop", 40_000, 101_000));
        assertFalse("another container's", AgvnDoctorStore.asked(again, 4, "/c3/Desktop/Toeha.desktop", 40_000, 101_000));
        assertFalse("left from before this session", AgvnDoctorStore.asked(again, 3, "/c3/Desktop/Toeha.desktop", 100_001, 101_000));
        assertFalse("the player stayed in the game", AgvnDoctorStore.asked(again, 3, "/c3/Desktop/Toeha.desktop", 40_000,
                100_000 + AgvnDoctorStore.RELAUNCH_MS + 1));
    }

    @Test
    public void theProblemOfASessionClosedToStartAgainIsDropped() {
        // "Chạy lại, tắt bộ nhớ chia sẻ": the closed session left its crash to ask about, the game started again at
        // once and ran well, and the library then asked about the crash (audit of 20/11/2026)
        java.util.Properties p = new java.util.Properties();
        p.setProperty("container", "3");
        p.setProperty("shortcut", "/c3/Desktop/Toeha.desktop");
        p.setProperty("problem", "crash");
        p.setProperty("time", "100000");
        assertTrue(AgvnDoctorStore.dropped(new AgvnDoctorStore.Entry(p), 3, "/c3/Desktop/Toeha.desktop"));
        assertFalse("another game's problem stays", AgvnDoctorStore.dropped(new AgvnDoctorStore.Entry(p), 3, "/c3/Desktop/B.desktop"));
        assertFalse(AgvnDoctorStore.dropped(new AgvnDoctorStore.Entry(p), 2, "/c3/Desktop/Toeha.desktop"));
        p.setProperty(AgvnDoctorStore.PARAM + AgvnRepairEnd.UNDONE, "Đổi DXVK sang bản 2.3.1");
        assertFalse("a fix that went back is still told", AgvnDoctorStore.dropped(new AgvnDoctorStore.Entry(p), 3, "/c3/Desktop/Toeha.desktop"));
    }

    @Test
    public void aScreenTheDoctorsOwnStepDownGotRefusedIsStillKept() {
        // "Giảm Đồ họa" from the doctor, then the game closes at once: "no-start" now, not "...-after-change", and the
        // screen is refused as before
        List<String> keys = Arrays.asList("screenSize", AgvnQuality.EXTRA_QUALITY);
        assertEquals("no-start-after-change", AgvnDoctor.asChanged("no-start", true));
        assertEquals("no-start", AgvnDoctor.asChanged("no-start", false));
        assertEquals("crash", AgvnDoctor.asChanged("crash", true));
        assertTrue(AgvnDoctor.refusedScreen(AgvnDoctor.asChanged("no-start", true), true, keys, "640x360", "854x480"));
        assertFalse(AgvnDoctor.refusedScreen(AgvnDoctor.asChanged("no-start", false), false, keys, "640x360", "854x480"));
    }

    /**
     * A game whose download did not finish: the player is told so, and how to download it whole (maintainer,
     * 30/11/2026). A Ren'Py game in Wine stopped "Before loading the script" with "error: Error -5 while decompressing
     * data: incomplete or truncated stream": one of its .rpa archives was cut short.
     */
    @Test
    public void aBrokenDownloadIsToldAsSuch() {
        AgvnEvidence renpy = new AgvnEvidence();
        renpy.started = true; // its window showed, then Notepad with traceback.txt; the player closed both
        renpy.playerQuit = true;
        renpy.seconds = 40;
        renpy.lines.addAll(Arrays.asList("  File \"renpy/loader.py\", line 129, in read_index",
                "    index = loads(zlib.decompress(infile.read()))",
                "error: Error -5 while decompressing data: incomplete or truncated stream"));
        assertEquals("corrupt-files", found(renpy));
        String cause = catalog.byId("corrupt-files").cause;
        assertTrue(cause, cause.contains("Cốc Cốc") && cause.contains("ADM") && cause.contains("màn hình"));
        assertEquals("the same words for a file Ren'Py cannot find in Wine", cause, catalog.byId("corrupt-files-wine").cause);

        AgvnEvidence missing = new AgvnEvidence();
        missing.endedByGame = true;
        missing.lines.add("IOError: Couldn't find file 'images/bg room.png'.");
        assertEquals("corrupt-files-wine", found(missing));
        missing.runner = AgvnHtmlGame.RUNNER_RENPY; // Lite Run: Android tells file names by case, not a download
        missing.scriptError = true;
        assertEquals("light-script-error", found(missing));

        AgvnEvidence html = new AgvnEvidence();
        html.runner = AgvnHtmlGame.RUNNER_HTML;
        html.scriptError = true;
        html.lines.add("Failed to load: data/Map012.json");
        assertEquals("corrupt-files", found(html));

        for (String line : new String[]{"The file 'C:/Game/Game_Data/sharedassets3.assets' is corrupted! Remove it and launch",
                "trace:msgbox:MSGBOX_OnInit L\"Corrupt data found, please verify your installation.\"",
                "Error: Couldn't load project data at path \".\". Is the .pck file missing?",
                "trace:msgbox:MSGBOX_OnInit L\"Unable to find file Graphics/Characters/Actor1.\"",
                "Script 'Cache' line 106: Errno::ENOENT occurred. No such file or directory - Graphics/Pictures/title"}) {
            AgvnEvidence ev = new AgvnEvidence();
            ev.started = true;
            ev.lines.add(line);
            assertEquals(line, "corrupt-files", found(ev));
        }
        AgvnEvidence fine = new AgvnEvidence();
        fine.started = true;
        fine.playerQuit = true;
        fine.seconds = 600;
        fine.lines.add("info:  DXVK: Using 8 compiler threads");
        assertNull("a game that ran well is not asked about", found(fine));
    }
}
