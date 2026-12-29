"""Tests for do-nhip-khung.py, how evenly a game's frames reach the screen, with made-up SurfaceFlinger timestats."""
import os
import subprocess
import sys
import tempfile
import unittest

SCRIPT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "do-nhip-khung.py")
GAME = "SurfaceView[com.agvn.player/com.winlator.cmod.XServerDisplayActivity](BLAST)#812"


def layer(name, **held):
    """One layer as TimeStatsHelper.cpp prints it: every step is there, most of them 0."""
    steps = list(range(34)) + list(range(34, 51, 2)) + list(range(54, 151, 4)) + list(range(200, 1001, 50))
    counts = {int(k[2:]): n for k, n in held.items()}
    row = " ".join("%dms=%d" % (ms, counts.get(ms, 0)) for ms in steps)
    return ("displayRefreshRate = 60 fps\nrenderRate = 60 fps\nuid = 10400\nlayerName = %s\npackageName = \ngameMode = Standard\n"
            "totalFrames = %d\ndroppedFrames = 0\naverageFPS = 30.000\n"
            "post2acquire histogram is as below:\n0ms=5 1ms=9\n"
            "present2present histogram is as below:\n%s\n\n" % (name, sum(counts.values()), row))


class TheMeasure(unittest.TestCase):
    def read(self, dump):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        path = os.path.join(folder.name, "timestats.txt")
        with open(path, "w", encoding="utf-8") as f:
            f.write("SurfaceFlinger TimeStats:\nstatsStart = 1\n" + dump)
        done = subprocess.run([sys.executable, "-X", "utf8", SCRIPT, "--tep", path], capture_output=True, encoding="utf-8")
        return done.returncode, done.stdout + done.stderr

    def test_thirty_frames_that_drift_and_thirty_that_do_not(self):
        code, said = self.read(layer(GAME, ms16=100, ms33=800, ms50=98, ms200=2))
        self.assertEqual(0, code, said)
        self.assertIn("1000 khung", said)
        self.assertIn("thường đứng 33 ms: 80.0% đúng nhịp, 10.0% đứng lâu hơn, 0.20% từ 100 ms trở lên", said)
        self.assertIn("100.0% đúng nhịp", self.read(layer(GAME, ms32=400, ms33=500, ms34=100))[1])

    def test_only_the_games_screen_over_all_refresh_rates(self):
        code, said = self.read(layer("com.agvn.player/com.winlator.cmod.XServerDisplayActivity#9", ms16=9000)
                               + layer("SurfaceView[another.app/Main](BLAST)#3", ms8=9000)
                               + layer(GAME, ms33=300) + layer(GAME, ms33=200))
        self.assertEqual(0, code, said)
        self.assertIn("500 khung", said)

    def test_no_game_on_the_screen(self):
        code, said = self.read(layer("StatusBar#1", ms16=5))
        self.assertEqual(1, code)
        self.assertIn("Không thấy hình của game", said)


if __name__ == "__main__":
    unittest.main()
