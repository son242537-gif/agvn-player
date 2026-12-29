"""Tests for the AGVN PC toolkit. Run: python -m unittest discover -s tools/agvn/tests"""
import importlib.util
import io
import json
import os
import shutil
import subprocess
import struct
import sys
import tempfile
import unittest
import zlib
from contextlib import redirect_stdout, redirect_stderr

HERE = os.path.dirname(os.path.abspath(__file__))
TOOLS = os.path.dirname(HERE)
REPO = os.path.dirname(os.path.dirname(TOOLS))
sys.path.insert(0, TOOLS)

from agvn_profile_lib import CONTROLS, ProfileError, controls_for, detect_engine, resolve_exe, validate  # noqa: E402
from texture_headers import read_texture  # noqa: E402


def load_script(name):
    spec = importlib.util.spec_from_file_location(name.replace("-", "_"), os.path.join(TOOLS, name))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def touch(root, rel, data=b""):
    path = os.path.join(root, *rel.split("/"))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(data)
    return path


def dds(width, height, fourcc, mips):
    head = bytearray(128)
    head[:4] = b"DDS "
    struct.pack_into("<IIIII", head, 4, 124, 0x1007, height, width, 0)
    struct.pack_into("<I", head, 28, mips)
    struct.pack_into("<II4s", head, 76, 32, 0x4, fourcc)
    return bytes(head)


def png(width, height):
    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + struct.pack(">I", 13) + b"IHDR" + ihdr + struct.pack(">I", zlib.crc32(b"IHDR" + ihdr))


def jpg(width, height):
    app0 = b"\xff\xe0" + struct.pack(">H", 16) + b"JFIF\x00" + b"\x00" * 9
    sof = b"\xff\xc0" + struct.pack(">HBHHB", 11, 8, height, width, 1) + b"\x01\x11\x00"
    return b"\xff\xd8" + app0 + sof + b"\xff\xd9"


class ProfileRulesTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.ue = os.path.join(self.tmp.name, "MyGame")
        touch(self.ue, "MyGame.exe")
        touch(self.ue, "MyGame/Binaries/Win64/MyGame-Win64-Shipping.exe")

    def tearDown(self):
        self.tmp.cleanup()

    def test_unreal_uses_shipping(self):
        self.assertEqual("UNREAL", detect_engine(self.ue))
        p = {"schemaVersion": 1, "name": "My Game", "exe": "MyGame.exe"}
        self.assertEqual("MyGame/Binaries/Win64/MyGame-Win64-Shipping.exe", validate(p, self.ue))

    def test_unity_and_generic(self):
        u = os.path.join(self.tmp.name, "unity")
        for rel in ("UnityCrashHandler64.exe", "Launcher.exe", "Cool Game.exe", "UnityPlayer.dll", "Cool Game_Data/globalgamemanagers"):
            touch(u, rel)
        self.assertEqual("UNITY", detect_engine(u))
        self.assertEqual("Cool Game.exe", resolve_exe(u, "UNITY"))
        g = os.path.join(self.tmp.name, "gm")
        for rel in ("unins000.exe", "GameLauncher.exe", "game.exe", "data.win"):
            touch(g, rel)
        self.assertEqual("game.exe", resolve_exe(g, detect_engine(g)))
        helpers = os.path.join(self.tmp.name, "helpers")
        for rel in ("AutoUpdate.exe", "CrashReporter.exe", "Game.exe", "oalinst.exe", "x.dll"):
            touch(helpers, rel)
        self.assertEqual("Game.exe", resolve_exe(helpers, detect_engine(helpers)))
        kotone = os.path.join(self.tmp.name, "kotone")  # the engine's settings tool sorts first: エ before コ
        for rel in ("エンジン設定.exe", "コトネイロ.exe"):
            touch(kotone, rel)
        self.assertEqual("コトネイロ.exe", resolve_exe(kotone, detect_engine(kotone)))

    def test_rejections(self):
        touch(self.tmp.name, "evil.exe")
        bad = [{"exe": "../evil.exe"}, {"exe": "C:/evil.exe"}, {"args": ["a;b"]}, {"env": {"A": "$(x)"}},
               {"resolution": "320x240"}, {"fpsLimit": 5}, {"texturePool": 9000}, {"ueEngineIni": {"[x]": {}}},
               {"name": " : "}, {"name": "x" * 81}, {"schemaVersion": 2}, {"locale": "japanese"}, {"locale": "ja_JP;x"}, {"runner": "exe"}]
        for extra in bad:
            p = {"schemaVersion": 1, "name": "g"}
            p.update(extra)
            with self.assertRaises(ProfileError, msg=str(extra)):
                validate(p, self.ue)

    def test_runner_values(self):
        game = os.path.join(self.tmp.name, "RenPyGame")
        for rel in ("MyGame.exe", "MyGame.py", "game/script.rpyc", "renpy/common/00start.rpyc"):
            touch(game, rel)
        for runner in ("html", "renpy", "rgss", "godot", "wine"):
            self.assertEqual("MyGame.exe", validate({"schemaVersion": 1, "name": "g", "runner": runner}, game))

    def test_rejects_wine_in_path(self):
        g = os.path.join(self.tmp.name, "Red wine 2")
        touch(g, "game.exe")
        with self.assertRaises(ProfileError):
            validate({"schemaVersion": 1, "name": "g"}, g)

    def test_a_name_a_file_cannot_have_is_made_fit_for_one(self):
        # "Tên game: Phụ đề", the usual kind of name, was refused (03/11/2026): as AgvnProfile.cleanName
        touch(self.ue, "MyGame.exe")
        p = {"schemaVersion": 1, "name": "Tên game: Phụ đề"}
        validate(p, self.ue)
        self.assertEqual("Tên game - Phụ đề", p["name"])
        p = {"schemaVersion": 1, "name": " -ZERO-  Two "}
        validate(p, self.ue)
        self.assertEqual("-ZERO-  Two", p["name"], "a name it can have stays as it is")

    def test_games_chay_nhe_runs_need_no_exe(self):
        # as AgvnLightGameTest.java: copies made for phones, and a web game without NW.js (03/11/2026)
        root = self.tmp.name
        web = os.path.join(root, "Web")
        touch(web, "index.html")
        touch(web, "package.json", b'{"name":"web","main":"index.html","window":{"width":1280}}')
        mv = os.path.join(root, "MV")
        touch(mv, "www/index.html")
        touch(mv, "www/js/rpg_core.js")
        ace = os.path.join(root, "Ace")
        touch(ace, "Game.ini", b"[Game]\nLibrary=System\\RGSS301.dll\nRTP=RPGVXAce\n")
        touch(ace, "Game.rgss3a")
        renpy = os.path.join(root, "Renpy")
        touch(renpy, "game/script.rpyc")
        touch(renpy, "game/script_version.txt", b"(8, 3, 7)")
        for game in (web, mv, ace, renpy):
            self.assertEqual("Game.exe", validate({"schemaVersion": 1, "name": "g"}, game), game)
        self.assertEqual("Game.exe", validate({"schemaVersion": 1, "name": "g", "runner": "html"}, web))
        node = os.path.join(root, "Node")
        touch(node, "index.html")
        touch(node, "package.json", b'{"main":"index.html","window":{},"node-main":"boot.js"}')
        page = os.path.join(root, "Page")
        touch(page, "index.html")
        renpy7 = os.path.join(root, "Renpy7")
        touch(renpy7, "game/script.rpyc")
        touch(renpy7, "game/script_version.txt", b"(7, 4, 11)")
        for game in (node, page, renpy7):
            with self.assertRaises(ProfileError, msg=game):
                validate({"schemaVersion": 1, "name": "g"}, game)

    def test_dll_overrides_can_turn_a_dll_off(self):
        # as GameDllOverrides.MODE: "d", "disabled" and "" turn a DLL off, as Wine reads them (07/11/2026)
        game = os.path.join(self.tmp.name, "NetGame")
        touch(game, "Game.exe")
        for mode in ("d", "disabled", "", "n,b"):
            validate({"schemaVersion": 1, "name": "g", "exe": "Game.exe", "dllOverrides": {"mlang": mode}}, game)
        with self.assertRaises(ProfileError):
            validate({"schemaVersion": 1, "name": "g", "exe": "Game.exe", "dllOverrides": {"mlang": "native"}}, game)

    def test_shared_example_profile_is_valid(self):
        with open(os.path.join(REPO, "docs", "agvn", "agvn-profile.example.json"), encoding="utf-8") as f:
            example = json.load(f)
        game = os.path.join(self.tmp.name, "AVDirector")
        touch(game, example["exe"])
        self.assertEqual(example["exe"], validate(example, game))


class EngineDetectionTest(unittest.TestCase):
    """Same fixtures as GameExeResolverTest.java: both sides must agree on every engine."""

    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()

    def tearDown(self):
        self.tmp.cleanup()

    def game(self, name, *paths):
        root = os.path.join(self.tmp.name, name)
        os.makedirs(root)
        for rel in paths:
            if rel.endswith("/"):
                os.makedirs(os.path.join(root, *rel.strip("/").split("/")))
            else:
                touch(root, rel)
        return root

    def check(self, expected, name, *paths):
        root = self.game(name, *paths)
        self.assertEqual(expected, detect_engine(root), name)
        return root

    def test_siglus_is_not_godot(self):
        siglus = self.check("SIGLUS", "siglus", "SiglusEngine.exe", "Scene.pck", "Gameexe.dat", "g00/")
        self.check("SIGLUS", "siglus2", "Game.exe", "Gameexe.dat")
        self.check("GODOT", "godot", "Game.exe", "Game.pck")
        self.assertEqual("SiglusEngine.exe", resolve_exe(siglus, "SIGLUS"))

    def test_godot_in_one_exe(self):
        # "Embed PCK": the exe, the pack ("GDPC", format, major, minor, patch...), the pack's size, "GDPC"
        pck = struct.pack("<4s4I", b"GDPC", 3, 4, 5, 1) + bytes(76)
        root = self.game("embedded", "readme.txt")
        with open(os.path.join(root, "Game.exe"), "wb") as f:
            f.write(b"MZ... the engine ..." + pck + struct.pack("<Q", len(pck)) + b"GDPC")
        self.assertEqual("GODOT", detect_engine(root))
        with open(os.path.join(root, "Game.exe"), "wb") as f:  # a size bigger than the file: not a pack
            f.write(b"MZ... the engine ..." + pck + struct.pack("<Q", 1 << 40) + b"GDPC")
        self.assertEqual("UNKNOWN", detect_engine(root))

    def test_magine_by_its_packs(self):
        # Idol Ikusei Simulator (22/11/2026): content/catalog.json and content/*.pak that start with GEPK0001
        root = self.game("magine", "HuntingWoman3Gamma.exe", "content/catalog.json")
        with open(os.path.join(root, "content", "base.pak"), "wb") as f:
            f.write(b"GEPK0001 rest")
        self.assertEqual("MAGINE", detect_engine(root))
        self.assertEqual("HuntingWoman3Gamma.exe", resolve_exe(root, "MAGINE"))
        with open(os.path.join(root, "content", "base.pak"), "wb") as f:
            f.write(b"PK\x03\x04 zip")
        self.assertEqual("UNKNOWN", detect_engine(root))

    def test_rpgmaker_families(self):
        mv = self.check("RPGMAKER_MV", "mv", "Game.exe", "notification_helper.exe", "nw.dll", "www/js/rpg_core.js")
        self.assertEqual("Game.exe", resolve_exe(mv, "RPGMAKER_MV"))
        self.check("RPGMAKER_MV", "mz", "Game.exe", "js/rmmz_core.js")
        self.check("RPGMAKER", "vxace", "Game.exe", "Game.ini", "Game.rgss3a", "System/RGSS301.dll")
        self.check("RPGMAKER", "xp", "Game.exe", "Game.ini", "RGSS104E.dll")
        self.check("RPGMAKER", "vx", "Game.exe", "Game.ini", "Data/Map001.rvdata")
        self.check("RPGMAKER", "rm2k3", "RPG_RT.exe", "RPG_RT.ldb", "RPG_RT.ini")
        self.check("UNKNOWN", "iniOnly", "Game.exe", "Game.ini")

    def test_wolf_skips_config_exe(self):
        wolf = self.check("WOLFRPG", "wolf", "Config.exe", "Game.exe", "Data.wolf", "GuruguruSMF4.dll")
        self.assertEqual("Game.exe", resolve_exe(wolf, "WOLFRPG"))
        self.check("WOLFRPG", "wolf2", "Game.exe", "Data/BasicData.wolf")
        self.check("WOLFRPG", "wolf3", "Game.exe", "GuruguruSMF4.dll", "Data/BasicData/")
        srpg = self.check("SRPG_STUDIO", "srpg", "game.exe", "game.ini", "data.dts", "runtime.rts", "Save/")
        self.assertEqual("game.exe", resolve_exe(srpg, "SRPG_STUDIO"))

    def test_visual_novel_engines(self):
        self.check("KIRIKIRI", "krkr", "game.exe", "data.xp3", "plugin/wuvorbis.dll")
        self.check("NSCRIPTER", "ons", "nscr.exe", "arc.nsa", "0.txt")
        self.check("UNKNOWN", "electron", "Game.exe", "chrome_100_percent.pak", "resources/app.asar", "data.xp3")
        self.check("UNKNOWN", "nwjs", "Game.exe", "package.nw", "arc.nsa")
        self.check("NSCRIPTER", "ons2", "nscr.exe", "nscript.dat")
        self.check("TYRANO", "tyrano", "Game.exe", "index.html", "tyrano/libs.js")
        self.check("TYRANO", "tyrano2", "Game.exe", "Data/System/Config.tjs")
        self.check("RENPY", "renpy", "Game.exe", "renpy/", "lib/")
        self.check("RENPY", "renpy2", "Game.exe", "game/archive.rpa")
        self.check("RENPY", "renpy3", "Game.exe", "game/script.rpyc")
        self.check("UNKNOWN", "plain", "Game.exe", "game/readme.txt")

    def test_japanese_novel_engines_by_their_archives(self):
        ald = bytes(32) + struct.pack("<IIQ", 0x014c4e, 16, 1)
        for engine, name, data in (
                ("BGI", "data01000.arc", b"PackFile    rest"), ("BGI", "sysprg.arc", b"BURIKO ARC20rest"),
                ("MAJIRO", "data.arc", b"MajiroArcV3.000\0"), ("CATSYSTEM2", "scene.int", b"KIF\0\1\0\0\0"),
                ("YURIS", "pac/data.ypf", b"YPF\0rest"), ("ARTEMIS", "root.pfs", b"pf8rest"),
                ("ALICESOFT", "GameData.afa", b"AFAHrest"), ("ALICESOFT", "GameGA.ald", ald),
                ("LIVEMAKER", "game.ext", b"vf\x66\0\0\0rest"), ("LIVEMAKER", "Start.exe", b"MZ..vf\x66\0\0\0rest\4\0\0\0lv")):
            with self.subTest(name=name):
                root = self.game(engine + name.replace("/", "_"), "Game.exe")
                touch(root, name, data)
                self.assertEqual(engine, detect_engine(root))
                touch(root, name, b"of something else")
                self.assertEqual("UNKNOWN", detect_engine(root))
        self.check("REALLIVE", "reallive", "RealLive.exe", "REALLIVEDATA/Gameexe.ini", "REALLIVEDATA/Seen.txt")
        self.check("UNKNOWN", "seen", "Game.exe", "seen.txt")
        self.check("ALICESOFT", "alice", "System40.exe", "System40.ini")

    def test_renpy_runs_its_64bit_exe(self):
        def pe(machine):
            head = bytearray(0x100)
            head[0:2], head[0x3c:0x40] = b"MZ", (0x80).to_bytes(4, "little")
            head[0x80:0x84], head[0x84:0x86] = b"PE\0\0", machine.to_bytes(2, "little")
            return bytes(head)
        game = os.path.join(self.tmp.name, "adik")
        touch(game, "BeingADIK.exe", pe(0x8664))
        touch(game, "BeingADIK-32.exe", pe(0x14c))
        touch(game, "game/archive.rpa")
        for lib in ("windows-i686", "windows-x86_64"):
            os.makedirs(os.path.join(game, "lib", lib))
        self.assertEqual("BeingADIK.exe", resolve_exe(game, detect_engine(game)))
        shutil.rmtree(os.path.join(game, "lib", "windows-x86_64"))
        self.assertEqual("BeingADIK-32.exe", resolve_exe(game, "RENPY"), "no 64-bit Python beside it")

    def test_gamemaker_skips_its_dotnet_launcher(self):
        def pe(clr):
            head = bytearray(0x200)
            head[0:2], head[0x3c:0x40] = b"MZ", (0x80).to_bytes(4, "little")
            head[0x80:0x84], head[0x94:0x96] = b"PE\0\0", (96 + 16 * 8).to_bytes(2, "little")
            head[0x98:0x9a], head[0x98 + 92:0x98 + 96] = (0x10b).to_bytes(2, "little"), (16).to_bytes(4, "little")
            if clr:
                head[0x98 + 96 + 112:0x98 + 96 + 120] = (0x2008).to_bytes(4, "little") + (0x48).to_bytes(4, "little")
            return bytes(head)
        game = os.path.join(self.tmp.name, "gm")
        touch(game, "Choi Game.exe", pe(True))
        touch(game, "TenGame.exe", pe(False))
        touch(game, "data.win", b"FORM")
        self.assertEqual("GAMEMAKER", detect_engine(game))
        self.assertEqual("TenGame.exe", resolve_exe(game, "GAMEMAKER"))
        self.assertEqual("Choi Game.exe", resolve_exe(game, "UNKNOWN"), "an engine AGVN does not know keeps its .NET exe")

    def test_controls_kind(self):
        self.assertEqual(("pc", "vn", "rpg", "2d", "action", "mouse"), CONTROLS)
        for engine, kind in (("RENPY", "vn"), ("KIRIKIRI", "vn"), ("TYRANO", "vn"), ("SIGLUS", "vn"), ("NSCRIPTER", "vn"),
                             ("BGI", "vn"), ("LIVEMAKER", "vn"), ("RPGMAKER", "rpg"), ("RPGMAKER_MV", "rpg"), ("WOLFRPG", "rpg"), ("GAMEMAKER", "2d"),
                             ("SRPG_STUDIO", "rpg"), ("GODOT", "2d"), ("UNREAL", "pc"), ("UNITY", "pc"),
                             ("UNKNOWN", "pc")):
            self.assertEqual(kind, controls_for(engine), engine)
        self.assertEqual("action", controls_for("RENPY", {"controls": "action"}))
        game = self.game("g", "game.exe", "data.xp3")
        for kind in CONTROLS:
            validate({"schemaVersion": 1, "name": "g", "controls": kind}, game)
        for bad in ("VN", "gamepad", "", 1):
            with self.assertRaises(ProfileError, msg=repr(bad)):
                validate({"schemaVersion": 1, "name": "g", "controls": bad}, game)


class ProfileScriptTest(unittest.TestCase):
    def test_generate_and_check(self):
        mod = load_script("tao-agvn-profile.py")
        with tempfile.TemporaryDirectory() as tmp:
            game = os.path.join(tmp, "Game")
            touch(game, "Game/Binaries/Win64/Game-Win64-Shipping.exe")
            with redirect_stdout(io.StringIO()):
                self.assertEqual(0, mod.main([game, "--name", "Trò chơi", "--ram-mb", "6000"]))
            with open(os.path.join(game, "agvn-profile.json"), encoding="utf-8") as f:
                p = json.load(f)
            self.assertEqual("Game/Binaries/Win64/Game-Win64-Shipping.exe", p["exe"])
            self.assertEqual(768, p["texturePool"])
            self.assertEqual(512, p["weakDevice"]["texturePool"])
            self.assertTrue(p["simulatedTouchscreen"])
            with redirect_stdout(io.StringIO()), redirect_stderr(io.StringIO()):
                self.assertEqual(3, mod.main([game]))           # no overwrite without --force
                self.assertEqual(0, mod.main([game, "--check"]))
                self.assertEqual(1, mod.main([game, "--force", "--fps", "500"]))

    def test_controls_option(self):
        mod = load_script("tao-agvn-profile.py")
        with tempfile.TemporaryDirectory() as tmp:
            game = os.path.join(tmp, "Game")
            touch(game, "Game.exe")
            touch(game, "data.xp3")
            out = io.StringIO()
            with redirect_stdout(out):
                self.assertEqual(0, mod.main([game]))
            self.assertIn("Bộ phím: vn", out.getvalue())
            with open(os.path.join(game, "agvn-profile.json"), encoding="utf-8") as f:
                self.assertNotIn("controls", json.load(f))
            with redirect_stdout(io.StringIO()):
                self.assertEqual(0, mod.main([game, "--force", "--controls", "mouse"]))
            with open(os.path.join(game, "agvn-profile.json"), encoding="utf-8") as f:
                self.assertEqual("mouse", json.load(f)["controls"])

    def test_no_exe(self):
        mod = load_script("tao-agvn-profile.py")
        with tempfile.TemporaryDirectory() as tmp, redirect_stderr(io.StringIO()):
            self.assertEqual(1, mod.main([tmp]))


class TextureTest(unittest.TestCase):
    def test_headers(self):
        with tempfile.TemporaryDirectory() as tmp:
            bc1 = read_texture(touch(tmp, "a.dds", dds(1024, 1024, b"DXT1", 11)))
            self.assertEqual((1024, 1024, "DXT1", 11), bc1[:4])
            self.assertAlmostEqual(1024 * 1024 * 0.5 * 4 / 3, bc1[4], delta=2048)
            bc3 = read_texture(touch(tmp, "b.dds", dds(512, 256, b"DXT5", 1)))
            self.assertEqual(512 * 256, bc3[4])
            p = read_texture(touch(tmp, "c.png", png(2048, 1024)))
            self.assertEqual((2048, 1024), p[:2])
            self.assertEqual(int(2048 * 1024 * 4 * 4 / 3), p[4])
            j = read_texture(touch(tmp, "d.jpg", jpg(640, 480)))
            self.assertEqual((640, 480), j[:2])
            self.assertIsNone(read_texture(touch(tmp, "e.png", b"not a png")))

    def test_report(self):
        mod = load_script("do-bo-nho-anh.py")
        with tempfile.TemporaryDirectory() as tmp:
            touch(tmp, "Game/Content/big.dds", dds(2048, 2048, b"DXT5", 1))
            touch(tmp, "Game/Content/ui.png", png(256, 256))
            touch(tmp, "Game/Content/Paks/pakchunk0.pak", b"x" * 1000)
            touch(tmp, "Game/Content/tex.ubulk", b"x" * 4096)
            out = io.StringIO()
            with redirect_stdout(out):
                self.assertEqual(0, mod.main([tmp, "--csv", os.path.join(tmp, "r.csv")]))
            text = out.getvalue()
            self.assertIn("Số texture: 3", text)
            self.assertIn("gói Unreal", text)
            with open(os.path.join(tmp, "r.csv"), encoding="utf-8") as f:
                lines = f.read().splitlines()
            self.assertTrue(lines[1].startswith("Game/Content/big.dds,2048,2048,DXT5,1,4.00"))


class CatalogTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.game = os.path.join(self.tmp.name, "MyGame")
        touch(self.game, "MyGame/Binaries/Win64/MyGame-Win64-Shipping.exe")
        touch(self.game, "agvn-profile.json", json.dumps({"schemaVersion": 1, "name": "My Game", "fpsLimit": 30}).encode())
        self.catalog = os.path.join(self.tmp.name, "game-profiles.json")
        with open(self.catalog, "w", encoding="utf-8") as f:
            json.dump({"schemaVersion": 1, "entries": []}, f)

    def tearDown(self):
        self.tmp.cleanup()

    def test_adds_then_replaces_entry(self):
        kho = load_script("them-vao-kho-cau-hinh.py")
        entry = kho.entry_for(self.game)
        self.assertEqual("my-game", entry["id"])
        self.assertEqual(["MyGame/Binaries/Win64/MyGame-Win64-Shipping.exe"], entry["match"])
        self.assertEqual(1, kho.add(self.catalog, entry))
        self.assertEqual(1, kho.add(self.catalog, entry))
        # each change raises the list's version: a phone takes the list on Releases only when it is the newer one
        with open(self.catalog, encoding="utf-8") as f:
            catalog = json.load(f)
        self.assertEqual(2, catalog["catalogVersion"])
        self.assertEqual(["schemaVersion", "catalogVersion", "entries"], list(catalog))

    def test_generic_exe_needs_a_second_file(self):
        kho = load_script("them-vao-kho-cau-hinh.py")
        self.assertFalse(kho.is_specific(["Game.exe"]))
        self.assertTrue(kho.is_specific(["Game.exe", "www/data/System.json"]))
        self.assertFalse(kho.is_specific(["../x.exe"]))

    def test_bundled_catalog_is_valid(self):
        kho = load_script("them-vao-kho-cau-hinh.py")
        with open(kho.CATALOG, encoding="utf-8") as f:
            catalog = json.load(f)
        self.assertEqual(1, catalog["schemaVersion"])
        self.assertGreaterEqual(catalog["catalogVersion"], 1)
        for e in catalog["entries"]:
            self.assertTrue(kho.is_specific(e["match"]), e["id"])
            self.assertEqual(1, e["profile"]["schemaVersion"], e["id"])


class HtmlCompatTest(unittest.TestCase):
    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_compat_script_in_simulated_rpg_maker(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_compat_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_node_buffer_and_crypto_match_node(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_node_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_dropped_web_audio_names_work_again(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_audio_compat_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_rpg_maker_map_shaders_are_built_highp(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_rmmv_gfx_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_node_zlib_matches_node(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_zlib_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_games_own_files_load_by_require(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_node_files_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_finger_moves_the_mouse_for_plugins_that_read_it(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_pointer_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_file_that_is_no_text_is_read_as_its_bytes(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_fs_bytes_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_folder_of_a_page_game_goes_to_its_own_address(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_pages_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_webgl2_shaders_get_the_sampler_precision_they_lack(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_shader_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_electron_modules_answer_without_the_main_script(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_electron_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_rpg_maker_saves_are_files_as_on_a_pc(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_saves_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_rpg_maker_mz_moves_while_the_page_shows(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_focus_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_plugin_that_fails_as_it_loads_is_named(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_load_error_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_an_error_that_stops_a_game_is_told_and_one_it_goes_on_from_is_not(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_stop_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_missing_map_or_data_file_reaches_the_engine_as_on_a_pc(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_rpg_files_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_plugin_hears_of_a_missing_picture_and_the_engine_does_not_stop(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_pictures_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_game_that_stops_at_a_missing_picture_runs_as_before_after_a_start_or_two(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_pictures_back_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_tap_on_a_page_field_is_the_browsers(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_form_taps_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_touch_on_a_field_over_the_game_reaches_it_however_the_game_starts(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_touch_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_picture_larger_than_the_gpu_takes_is_drawn_smaller(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_texture_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_video_webgl_refuses_is_read_again_as_the_pages_own(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_video_blob_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_page_field_that_takes_the_focus_brings_the_keyboard_up(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_keyboard_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_page_games_saves_are_in_a_file_too(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_store_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True)
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_a_web_game_keeps_its_speed_at_30_fps(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_cool_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True, encoding="utf-8")
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_an_rpg_maker_game_goes_on_where_it_was_left(self):
        sim = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_resume_sim.js")
        out = subprocess.run(["node", sim], capture_output=True, text=True, encoding="utf-8")
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)

    @unittest.skipIf(shutil.which("node") is None, "node is not installed")
    def test_known_faults_in_a_real_browser(self):
        bench = os.path.join(os.path.dirname(os.path.abspath(__file__)), "html_browser.js")
        out = subprocess.run(["node", bench], capture_output=True, text=True)
        if out.stdout.startswith("SKIPPED"):
            self.skipTest("no Chrome or Edge here")
        self.assertEqual(0, out.returncode, out.stdout + out.stderr)


if __name__ == "__main__":
    unittest.main()
