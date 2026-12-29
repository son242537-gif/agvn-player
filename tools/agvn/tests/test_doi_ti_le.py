"""Tests for a version that goes to a share of the phones first: the lines dang-ban-cap-nhat.ps1 writes for it, and for
versions known to be bad, and doi-ti-le.ps1, which changes the share later. The scripts run in Windows PowerShell in the
made-up world of ban_gia.py. Elsewhere the tests are skipped.
"""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ban_gia  # noqa: E402


@unittest.skipUnless(ban_gia.READY, "needs Windows PowerShell and git")
class InSteps(unittest.TestCase):
    def setUp(self):
        self.world = ban_gia.World()
        self.addCleanup(self.world.folder.cleanup)
        self.world.publish(161, "0.1.147")
        self.world.publish(162, "0.1.148")
        self.file = os.path.join(self.world.page, "latest", "download", "agvn-update.txt")

    def lines(self):
        with open(self.file, encoding="utf-8") as f:
            return f.read().splitlines()

    def works(self, script, *args):
        code, said = self.world.run(script, *args)
        self.assertEqual(0, code, said)
        return said

    def test_a_share_of_the_phones_hears_of_it_first_then_all_of_them(self):
        said = self.works("dang-ban-cap-nhat.ps1", "-TiLe", "20")
        self.assertIn("app tự báo cho 20% số máy", said, "what is out, read back as a phone reads it")
        self.assertIn("doi-ti-le.ps1 -Ban 0.1.149 -TiLe 100", said)
        first = self.lines()
        self.assertIn("share=20", first)
        said = self.works("doi-ti-le.ps1", "-Ban", "0.1.149", "-TiLe", "50")
        self.assertIn("app tự báo cho 50% số máy", said, "read back again")
        self.assertNotIn("Tải APK", said, "the APK is the same")
        self.assertEqual(sorted(first), sorted(line.replace("share=50", "share=20") for line in self.lines()))
        self.works("doi-ti-le.ps1", "-Ban", "0.1.149", "-TiLe", "100")
        self.assertEqual([line for line in first if line != "share=20"], self.lines())

    def test_a_rehearsal_a_wrong_name_and_a_wrong_share_change_nothing(self):
        before = self.lines()
        self.assertIn("đổi thành 20%", self.works("doi-ti-le.ps1", "-Ban", "0.1.148", "-TiLe", "20", "-DryRun"))
        for args in ("-Ban 0.1.147 -TiLe 20", "-Ban 0.1.148 -TiLe 101", "-Ban 0.1.148 -TiLe -1"):
            code, said = self.world.run("doi-ti-le.ps1", args)
            self.assertEqual(1, code, said)
        for args in ("-TiLe 101", "-BanLoi v0.1.148", "-BanLoi 0.1.147,x"):
            code, said = self.world.run("dang-ban-cap-nhat.ps1", "-DryRun", args)
            self.assertEqual(1, code, said)
        self.assertEqual("", self.world.said("gradlew"))
        self.assertEqual(before, self.lines())
        self.assertNotIn("release upload", self.world.said("gh"))

    def test_an_upload_that_broke_off_is_put_right_by_the_next_run(self):
        before = self.lines()
        self.world.env["AGVN_GIA_HONG"] = "giua chung"
        code, said = self.world.run("doi-ti-le.ps1", "-Ban", "0.1.148", "-TiLe", "20")
        self.assertEqual(1, code, said)
        self.assertFalse(os.path.exists(self.file), "GitHub is left without the file")
        del self.world.env["AGVN_GIA_HONG"]
        self.works("doi-ti-le.ps1", "-Ban", "0.1.148", "-TiLe", "30")
        self.assertEqual(before + ["share=30"], self.lines())

    def test_every_version_known_to_be_bad_is_named(self):
        self.works("dang-ban-cap-nhat.ps1")
        self.assertFalse([line for line in self.lines() if line.startswith(("share=", "bad="))], "by default, neither")
        self.world.publish(165, "0.1.150-thu165", tag="ban-thu")
        self.works("rut-ban.ps1", "-Ban", "0.1.150-thu165")
        self.works("rut-ban.ps1", "-Ban", "0.1.149")
        for version, args in ((166, "0.1.150"), ["-BanLoi", "0.1.147,0.1.146"]), ((167, "0.1.151"), []):
            self.world.version(*version)
            self.world.commit()
            self.world.git("push", "-q")
            said = self.works("dang-ban-cap-nhat.ps1", *args)
            named = [line for line in self.lines() if line.startswith("bad=")]
            self.assertEqual(["0.1.146", "0.1.147", "0.1.149", "0.1.150-thu165"],
                             sorted("".join(named)[len("bad="):].split(",")), "the next version names them too")
            self.assertIn("ghi là bản lỗi: 0.1.147, 0.1.146", said)


if __name__ == "__main__":
    unittest.main()
