"""Tests for tools/agvn/dang-ban-cap-nhat.ps1, the script that releases AGVN Player: what must stop a release stops it.

The script itself runs, in Windows PowerShell, in the made-up world of ban_gia.py. Elsewhere the tests are skipped.
"""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ban_gia  # noqa: E402


@unittest.skipUnless(ban_gia.READY, "needs Windows PowerShell and git")
class Gates(unittest.TestCase):
    def setUp(self):
        self.world = ban_gia.World()
        self.addCleanup(self.world.folder.cleanup)
        self.world.publish(162, "0.1.148")

    def rehearse(self, *args):
        return self.world.run("dang-ban-cap-nhat.ps1", "-DryRun", *args)

    def stops(self, words, built, *args):
        code, said = self.rehearse(*args)
        self.assertEqual(1, code, said)
        self.assertIn(words, said)
        self.assertEqual(built, "assembleRelease" in self.world.said("gradlew"), said)
        version_file = os.path.join(self.world.source, "build", "agvn-update", "agvn-update.txt")
        self.assertFalse(os.path.exists(version_file), "nothing to publish is left behind")

    def test_a_clean_release_goes_through(self):
        self.world.file("ghi-chu-rieng.txt", "a note beside the sources, not in the APK\n")
        code, said = self.rehearse()
        self.assertEqual(0, code, said)
        with open(os.path.join(self.world.source, "build", "agvn-update", "agvn-update.txt"), encoding="utf-8") as f:
            version = f.read().splitlines()
        self.assertIn("versionCode=164", version)
        self.assertIn("sha256=" + ban_gia.sha256(self.world.apk), version)
        self.assertEqual("", self.world.said("gh"), "a rehearsal asks GitHub nothing")

    def test_a_changed_file_stops_it(self):
        self.world.file("app/App.java", "class App { int half; }\n")
        self.stops(" M app/App.java", False)

    def test_a_new_file_that_would_be_built_in_stops_it(self):
        self.world.file("app/Moi.java", "class Moi {}\n")
        self.stops("?? app/Moi.java", False)

    def test_a_broken_test_stops_it_before_the_build(self):
        self.world.file("tools/agvn/tests/test_hong.py", "raise SystemExit('hong co y')\n")
        self.world.commit()
        self.stops("hong co y", False)

    def test_another_key_stops_it(self):
        ban_gia.make_apk(self.world.apk, 164, "0.1.149", key=ban_gia.OTHER_KEY)
        self.stops(ban_gia.OTHER_KEY, True)

    def test_an_apk_of_another_version_stops_it(self):
        ban_gia.make_apk(self.world.apk, 162, "0.1.148")
        self.stops("(mã 162)", True)

    def test_a_much_larger_apk_stops_it_until_it_is_allowed(self):
        ban_gia.make_apk(self.world.apk, 164, "0.1.149", megabytes=17)
        self.stops("-TangToiDa 17", True)
        code, said = self.rehearse("-TangToiDa", "17")
        self.assertEqual(0, code, said)
        self.assertIn("+17 MB", said)


if __name__ == "__main__":
    unittest.main()
