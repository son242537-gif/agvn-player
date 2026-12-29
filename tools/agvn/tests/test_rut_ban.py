"""Tests for tools/agvn/rut-ban.ps1, which takes a bad version back, and kiem-ban-dang.ps1, which looks at the releases
page as a phone does. Both run in Windows PowerShell in the made-up world of ban_gia.py. Elsewhere they are skipped.
"""
import functools
import http.server
import os
import sys
import threading
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ban_gia  # noqa: E402
import cong_cu_gia  # noqa: E402


class LikeGitHub(http.server.SimpleHTTPRequestHandler):
    """The releases page over http: every file is a redirect to another host, as on GitHub."""

    def do_GET(self):
        self.server.agents.add(self.headers["User-Agent"])
        if self.path.startswith("/kho/"):
            self.path = self.path[4:]
            super().do_GET()
            return
        self.send_response(302)
        self.send_header("Location", "http://localhost:%d/kho%s" % (self.server.server_port, self.path))
        self.end_headers()

    def log_message(self, *args):
        pass


@unittest.skipUnless(ban_gia.READY, "needs Windows PowerShell and git")
class TakenBack(unittest.TestCase):
    def setUp(self):
        self.world = ban_gia.World()
        self.addCleanup(self.world.folder.cleanup)
        self.world.publish(161, "0.1.147")
        self.world.publish(162, "0.1.148")
        self.world.attach("ho-so-game", ["ho-so.txt"])
        self.world.publish(164, "0.1.149")

    def releases(self):
        return cong_cu_gia.load(self.world.root)["releases"]

    def page(self, path):
        with open(os.path.join(self.world.page, *path.split("/")), encoding="utf-8") as f:
            return f.read()

    def test_the_version_before_it_is_the_latest_again(self):
        code, said = self.world.run("rut-ban.ps1", "-Ban", "0.1.149")
        self.assertEqual(0, code, said)
        self.assertIn("versionName=0.1.148", self.page("latest/download/agvn-update.txt"))
        self.assertEqual("AGVN Player 0.1.149 (đã rút)", self.releases()["v0.1.149"]["title"])
        self.assertIn("AGVN-Player.apk", self.releases()["v0.1.149"]["files"], "nothing is deleted")
        self.assertIn("mã từ 165 trở lên", said, "a phone that has it needs a higher code")
        # the one before may be bad as well
        code, said = self.world.run("rut-ban.ps1", "-Ban", "0.1.148")
        self.assertEqual(0, code, said)
        self.assertEqual("v0.1.147", self.world.latest())

    def test_the_code_of_a_version_taken_back_is_not_used_again(self):
        self.world.run("rut-ban.ps1", "-Ban", "0.1.149")
        for version, passes in (((164, "0.1.150"), False), ((165, "0.1.150"), True)):
            self.world.version(*version)
            self.world.commit()
            self.world.git("push", "-q")
            code, said = self.world.run("dang-ban-cap-nhat.ps1")
            self.assertEqual(passes, code == 0, said)
            self.assertEqual(passes, "không mới hơn bản đang đăng (mã 164)" not in said, said)
        self.assertEqual("v0.1.150", self.world.latest())

    def test_a_rehearsal_and_a_wrong_name_change_nothing(self):
        before = self.releases()
        code, said = self.world.run("rut-ban.ps1", "-Ban", "0.1.149", "-DryRun")
        self.assertEqual(0, code, said)
        self.assertIn("từ 0.1.149 (mã 164) trở lại 0.1.148 (mã 162)", said)
        code, said = self.world.run("rut-ban.ps1", "-Ban", "0.1.148")
        self.assertEqual(1, code, said)
        self.assertEqual(before, self.releases())
        self.assertNotIn("release edit", self.world.said("gh"))

    def test_without_a_whole_version_before_it_nothing_is_changed(self):
        for name in ("0.1.147", "0.1.148"):
            os.remove(os.path.join(self.world.page, "download", "v" + name, "AGVN-Player.apk"))
        code, said = self.world.run("rut-ban.ps1", "-Ban", "0.1.149")
        self.assertEqual(1, code, said)
        self.assertEqual("v0.1.149", self.world.latest())

    def test_a_test_build_is_offered_to_no_phone_any_more(self):
        self.world.publish(165, "0.1.150-thu165", tag="ban-thu")
        code, said = self.world.run("rut-ban.ps1", "-Ban", "0.1.149")
        self.assertIn("rut-ban.ps1 -Ban 0.1.150-thu165", said, "the test build is newer still, and may be bad too")
        code, said = self.world.run("rut-ban.ps1", "-Ban", "0.1.150-thu165")
        self.assertEqual(0, code, said)
        left = self.page("download/ban-thu/agvn-update.txt")
        self.assertNotIn("apk=", left)
        self.assertIn("versionCode=165", left, "the next version must be newer than this one")
        self.assertEqual("v0.1.148", self.world.latest())
        code, said = self.world.run("kiem-ban-dang.ps1", "-BanThu")
        self.assertEqual(1, code, said)

    def test_phones_on_a_test_build_taken_back_get_the_next_version_as_a_patch(self):
        engine = os.urandom(200_000)
        self.world.publish(165, "0.1.150-thu165", "ban-thu", engine)
        code, said = self.world.run("rut-ban.ps1", "-Ban", "0.1.150-thu165")
        self.assertEqual(0, code, said)
        self.world.version(166, "0.1.150")
        self.world.commit()
        ban_gia.make_apk(self.world.apk, 166, "0.1.150", engine=engine)
        code, said = self.world.run("dang-ban-cap-nhat.ps1", "-DryRun")
        self.assertEqual(0, code, said)
        with open(os.path.join(self.world.source, "build", "agvn-update", "agvn-update.txt"), encoding="utf-8") as f:
            self.assertIn("\npatch=165 ", f.read())
        self.assertIn("ĐẠT   máy ở mã 165 chỉ phải tải 1 MB", said)

    def test_the_page_is_read_over_the_network_as_a_phone_reads_it(self):
        server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), functools.partial(
            LikeGitHub, directory=self.world.page))
        server.agents = set()
        threading.Thread(target=server.serve_forever, daemon=True).start()
        self.addCleanup(server.server_close)
        self.addCleanup(server.shutdown)
        folder, self.world.page = self.world.page, "http://127.0.0.1:%d" % server.server_port
        code, said = self.world.run("kiem-ban-dang.ps1")
        self.assertEqual(0, code, said)
        self.assertEqual(4, said.count("ĐẠT   "), said)
        self.assertEqual({"AGVN-Player"}, server.agents, "nothing else about who asks")
        ban_gia.make_apk(os.path.join(folder, "download", "v0.1.149", "AGVN-Player.apk"), 164, "0.1.149")
        code, said = self.world.run("kiem-ban-dang.ps1")
        self.assertEqual(1, code, said)
        self.assertIn("HỎNG  APK tải về khác", said)


if __name__ == "__main__":
    unittest.main()
