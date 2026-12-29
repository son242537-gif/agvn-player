"""Tests for tools/agvn/thu-tren-may.py with a made-up phone (dien_thoai_gia.py): no adb runs, a sleep takes no time."""
import contextlib
import glob
import io
import os
import re
import struct
import sys
import unittest
import zlib
from unittest import mock

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from dien_thoai_gia import APP, HOME, ICON, ROOT, WINDOWS, Game, OnAPhone, tool, window  # noqa: E402

STEPS = "[00:00:01] Các bước mở game (ms): cấu hình 75 · chạy Wine 6 · cộng 401"
UP = "[00:00:05] Game đã lên, tính từ lúc chạy Wine (ms): cửa sổ đầu tiên 843"
CRASH = """12-29 00:16:46.425 E/AndroidRuntime( 8982): FATAL EXCEPTION: pool-9-thread-1
12-29 00:16:46.425 E/AndroidRuntime( 8982): Process: com.agvn.player, PID: 8982
12-29 00:16:46.425 E/AndroidRuntime( 8982): java.lang.StringIndexOutOfBoundsException: begin 0, end -1, length 0
12-29 00:16:46.425 E/AndroidRuntime( 8982): 	at java.lang.String.substring(String.java:2060)"""
CRASHED = ("app văng: FATAL EXCEPTION: pool-9-thread-1 | Process: com.agvn.player, PID: 8982"
           " | java.lang.StringIndexOutOfBoundsException: begin 0, end -1, length 0")
STOPPED = "Chạy nhẹ game stopped: TypeError: x"
QUIT = "Game và mọi tiến trình của game đã tắt, mã thoát 1"
LIBRARY = APP + "/com.winlator.cmod.MainActivity"
ALL_GOOD = ["windows=Hầm Trú Ẩn", "html=It's Mine", "renpy=Moon"]


class TriedOnAPhone(OnAPhone):
    def setUp(self):
        super().setUp()
        self.phone.games.update({  # three kinds that play, and a slow one
            "Hầm Trú Ẩn": Game(WINDOWS, events=[STEPS, UP]),
            "It's Mine": Game("AgvnHtmlActivity", log="W/AgvnHtml( 1): Uncaught TypeError: reading 'close'",
                              shows=window(("Chơi mới", "", 0.5, 0.5), inside="android.webkit.WebView")),
            "Moon": Game("AgvnRenpyActivity", shows=window(("FPS 60", "", 0.1, 0.1), ("☰", "", 0.5, 0.05))),
            "Chậm": Game(WINDOWS, slow=100, moves=1e9)})

    def test_every_kind_of_game_that_plays(self):
        code, said = self.tried(*ALL_GOOD)
        self.assertEqual(0, code, said)
        self.assertEqual(3, len(re.findall("(?m)^ĐẠT ", said)), said)
        self.assertIn("Thử AGVN Player 0.1.147 (148)", said)
        self.assertIn("Chưa thử cách chạy: renpy7, rgss, easyrpg, krkr2, godot, godot48, onscripter", said)
        self.assertEqual((HOME, 70), (self.phone.top, self.phone.volume), "closed, and as loud as before")
        self.assertIn("volume --stream 3 --set 0 ", self.touched()[0], "silent before the first game")
        self.assertEqual("shell -T am force-stop " + APP, self.touched()[-2])
        self.assertEqual(3, sum("am stack remove" in c for c in self.touched()), "each closed as by a swipe")
        self.assertFalse(os.path.exists(self.lock))
        kept = glob.glob(self.results + "/0.1.147-*/01-windows/*")
        self.assertLessEqual({"su-kien.txt", "logcat.txt"}, set(map(os.path.basename, kept)))
        with open(max(f for f in kept if f.endswith(".png")), "rb") as f:
            png = f.read()
        self.assertEqual((126, 58, 8, 6), struct.unpack_from(">IIBB", png, 16))
        rows = zlib.decompress(png[41:41 + struct.unpack_from(">I", png, 33)[0]])
        self.assertEqual(58 * (1 + 126 * 4), len(rows))
        self.assertEqual(bytes((100, 80, 90, 255)), rows[20 * 505 + 1 + 50 * 4:][:4], "the pixel at 100, 40")

    def test_a_broken_game_says_why(self):
        words = window(("Game chưa mở được", "android:id/alertTitle", 0.5, 0.3), ("Lỗi: khong_co", "", 0.5, 0.6))
        loading = window(("Đang khởi động", APP + ":id/LaunchStatus", 0.1, 0.9))
        for runner, game, why in (
                ("windows", Game(WINDOWS, log=CRASH, lasts=0), CRASHED),
                ("renpy", Game("AgvnRenpyActivity", shows=words), "màn hình: Game chưa mở được · Lỗi: khong_co"),
                ("html", Game("AgvnHtmlActivity", log="12-29 W/AGVN ( 1): " + STOPPED), "vì lỗi: " + STOPPED),
                ("rgss", Game("AgvnRgssActivity", slow=1e9), "giữa màn hình chỉ có một màu"),
                ("html", Game(WINDOWS, events=[STEPS, UP]), "đang ở màn %s chứ không phải AgvnHtml" % WINDOWS),
                ("windows", Game(WINDOWS, events=[STEPS]), "app chưa thấy game vẽ liên tục"),
                ("windows", Game(WINDOWS, shows=loading), "chữ trên màn hình: Đang khởi động"),
                ("windows", Game(WINDOWS, events=[STEPS, "[00:00:09] " + QUIT]), "app ghi: " + QUIT),
                ("windows", Game(WINDOWS, lasts=20, after=LIBRARY), "app về thư viện"),
                ("godot", Game("AgvnGodotActivity", lasts=20), "app không còn trên màn hình, trên cùng là: " + HOME)):
            with self.subTest(why):
                self.phone.games["Hỏng"] = game
                code, said = self.tried(runner + "=Hỏng", "renpy=Moon")
                self.assertEqual(1, code, said)
                self.assertRegex(said, r"(?m)^HỎNG +%s +Hỏng: .*%s" % (runner, re.escape(why)))
                self.assertRegex(said, r"(?m)^ĐẠT +renpy +Moon$")
                self.assertIn("1 đạt, 1 hỏng", said)

    def test_a_slow_game_gets_its_time(self):
        self.phone.loses = 1  # a start right after another app was closed
        self.assertEqual(0, self.tried("windows=Chậm")[0])

    def test_a_phone_that_hides_the_log_gives_no_verdict(self):
        self.phone.games["Moon"].log = ""  # its logcat does not know --uid
        code, said = self.tried(*ALL_GOOD)
        self.assertEqual(1, code)
        self.assertIn("HỎNG: điện thoại không cho đọc nhật ký", said)
        self.assertNotRegex(said, "ĐẠT +renpy")

    def test_a_phone_in_use_is_not_touched(self):
        service = "  * ServiceRecord{4f0a2d2 u0 %s/%s c:%s}\n    isForeground=%s\n"
        services = service % (APP, "a.Other", APP, "false") + service % (APP, "a.AgvnUnpackService", APP, "true")
        for where, name, value, why in (
                (self.phone, "top", LIBRARY, "đang mở trên màn hình: " + LIBRARY),
                (self.phone, "wine", "wineserver  /data/x/wineserver\n", "còn game đang chạy: wineserver"),
                (self.phone, "services", services, "app đang làm việc ngầm: a.AgvnUnpackService\n"),
                (tool, "unity_builds", lambda: True, "Unity đang build")):
            for old_lock in (False, True):  # one nobody wrote for long gives no right to a phone in use
                with self.subTest(why, old_lock=old_lock), mock.patch.object(where, name, value):
                    if old_lock:
                        self.held("codex-abc | 00:10 29/12/2026 | Game khác", minutes=40)
                    code, said = self.tried("--cai", "moi.apk", *ALL_GOOD)
                    self.assertEqual((2, []), (code, self.touched()), said)
                    self.assertIn("BẬN: " + why, said)
                    self.assertEqual(old_lock, os.path.exists(self.lock))
                    if old_lock:
                        os.remove(self.lock)

    def test_the_turn_on_the_shared_phone(self):
        for other in ("codex-abc | 00:10 29/12/2026 | Game khác", "thu-tren-may-1 | 00:10 29/12/2026 | thử bản mới"):
            self.held(other, minutes=14)
            code, said = self.tried(*ALL_GOOD)
            self.assertEqual((2, []), (code, self.touched()), said)
            self.assertIn("phiên khác đang giữ khoá (14 phút): " + other, said)
            self.assertEqual(other, self.lock_line())
        self.held("codex-abc | 00:10 29/12/2026 | Game khác")

        code, said = self.tried("--phien", "codex-abc", *ALL_GOOD)  # the session that holds it runs the script itself
        self.assertEqual(0, code, said)
        self.assertTrue(self.lock_line().startswith("codex-abc | "), "it keeps its lock afterwards")

        self.held(other, minutes=16)
        self.assertEqual(0, self.tried(*ALL_GOOD)[0])
        self.assertEqual([], glob.glob(self.lock + "*"), "taken over, then given back")

    def test_hands_off_when_another_session_takes_the_phone(self):
        def taken_meanwhile(command, answer=self.phone.answer):
            if "am start" in command:
                self.held("codex-abc | 00:20 29/12/2026 | Game khác")
            return answer(command)

        self.phone.answer = taken_meanwhile
        code, said = self.tried("windows=Chậm", "renpy=Moon")
        self.assertEqual(2, code, said)
        self.assertIn("BẬN: mất khoá điện thoại giữa chừng: codex-abc", said)
        self.assertFalse([c for c in self.touched() if "am stack" in c or "force-stop" in c])
        self.assertEqual(1, sum("am start" in c for c in self.touched()))
        self.assertTrue(self.lock_line().startswith("codex-abc"))

    def test_installs_first_and_opens_the_library(self):
        code, said = self.tried("--cai", "build/moi.apk", "renpy=Moon")
        self.assertEqual(0, code, said)
        self.assertRegex(said, r"(?s)Trên máy: 0\.1\.147 \(148\).*Thử AGVN Player 0\.1\.148 \(149\).*"
                               r"ĐẠT +thu-vien.*ĐẠT +renpy +Moon")
        order = [re.search(r"install|\w+Activity", c)[0] for c in self.touched() if re.search("install|am start", c)]
        self.assertEqual(["install", "SplashActivity", WINDOWS], order)
        self.phone.games[ICON].moves = 200  # it unpacks a new system image: that must never be cut short
        self.phone.commands.clear()
        self.assertEqual(0, self.tried("--cai", "build/moi.apk", "renpy=Moon")[0])
        looks = [c for c in self.phone.commands[:self.phone.commands.index("shell -T am stack remove 1234 2>&1")]
                 if "screencap" in c]
        self.assertGreaterEqual(len(looks) * tool.STEP, 200)
        self.phone.refuses = "adb: failed to install moi.apk: Failure [INSTALL_FAILED_USER_RESTRICTED]"
        self.phone.commands.clear()
        code, said = self.tried("--cai", "build/moi.apk", "renpy=Moon")
        self.assertEqual((1, ["install -r build/moi.apk"]), (code, self.touched()))
        self.assertIn("INSTALL_FAILED_USER_RESTRICTED", said)
        self.assertFalse(os.path.exists(self.lock))

    def test_a_cable_that_slips_is_no_verdict(self):
        for self.phone.drops, passed in (("su-kien.txt", 0), ("force-stop", 3)):
            code, said = self.tried(*ALL_GOOD)
            self.assertEqual((1, passed), (code, len(re.findall("(?m)^ĐẠT ", said))), said)
            self.assertIn("HỎNG: điện thoại rớt kết nối", said)
            self.assertEqual((HOME, 70, False), (self.phone.top, self.phone.volume, os.path.exists(self.lock)))

    def test_the_games_from_a_file(self):
        path = os.path.join(self.folder, "game.txt")
        with open(path, "w", encoding="utf-8-sig") as f:
            f.write("windows=Hầm Trú Ẩn\n\n# POCO\nrenpy=Moon\n")
        self.assertIn("2 đạt, 0 hỏng", self.tried("@" + path)[1])
        for wrong in ("Moon", "unity=Moon", "renpy="):
            with contextlib.redirect_stderr(io.StringIO()) as said, self.assertRaises(SystemExit):
                self.tried(wrong)
            self.assertIn("phải có dạng cách=tên thẻ", said.getvalue())

    def test_the_app_still_says_what_the_script_looks_for(self):
        def source(name):
            with open(os.path.join(ROOT, "app", "src", "main", name), encoding="utf-8") as f:
                return f.read()

        java = "java/com/winlator/cmod/agvn/"
        for file, text in ((java + "AgvnLaunchSteps.java", '"Các bước mở game'),
                           (java + "AgvnLaunchSteps.java", '"Game đã lên'),
                           (java + "AgvnGameEnd.java", '"Game và mọi tiến trình của game đã tắt'),
                           (java + "AgvnLightSession.java", '"Chạy nhẹ game stopped: "'),
                           ("res/layout/preloader_dialog.xml", "@+id/LaunchStatus"),
                           ("res/layout/download_progress_dialog.xml", "@+id/TVProgress")):
            self.assertIn(text, source(file), file)
        light = re.findall(r'android:name="com\.winlator\.cmod\.agvn\.(\w+)"[^>]*?android:process=":(\w+)"',
                           source("AndroidManifest.xml"))
        games = {name for name, process in light if process not in ("rec", "driver")} | {"AgvnHtmlActivity", WINDOWS}
        self.assertEqual(games, set(tool.RUNNERS.values()), "every screen a game runs in can be tried")


if __name__ == "__main__":
    unittest.main()
