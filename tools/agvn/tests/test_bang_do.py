"""Tests for bang-do.py, the weekly table of support cases per 1,000 downloads, with made-up cases and releases."""
import json
import os
import subprocess
import sys
import tempfile
import unittest

SCRIPT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "bang-do.py")


def release(tag, taken, draft=False):
    return {"tag_name": tag, "draft": draft, "assets": [{"name": "AGVN-Player.apk", "download_count": taken},
                                                       {"name": "agvn-update.txt", "download_count": 9 * taken}]}


class TheTable(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.cases, self.releases = os.path.join(folder.name, "ca.csv"), os.path.join(folder.name, "phat-hanh.json")

    def write(self, text, *releases):
        with open(self.cases, "w", encoding="utf-8-sig", newline="") as f:
            f.write(text)
        with open(self.releases, "w", encoding="utf-8") as f:
            json.dump(releases, f)

    def run_it(self, today):
        done = subprocess.run([sys.executable, "-X", "utf8", SCRIPT, self.cases, "--phat-hanh", self.releases, "--hom-nay", today],
                              capture_output=True, encoding="utf-8")
        return done.returncode, done.stdout + done.stderr

    def test_by_version_by_group_and_by_week(self):
        cases = ("Ngày;Bản;Nhóm;Ghi chú;Xong\r\n"
                 "20/12/2026;0.1.147;Màn đen;tên khách;x\r\n"
                 "2026-12-21;v0.1.147;Màn đen;;\r\n"
                 "21/12/2026;0.1.147;Kẹt lúc mở;;\r\n"
                 "21/12/2026;0.1.99;Kẹt lúc mở;;x\r\n"
                 "22/12/2026;0.1.148-thu162;Màn đen;;\r\n"
                 "22/12/2026;;;;\r\n")
        out = (release("v0.1.147", 2000), release("v0.1.99", 100), release("ban-thu", 50), release("thanh-phan-1", 7),
               release("v0.1.71", 5, draft=True))
        self.write(cases + ";;;;\r\n", *out)
        code, said = self.run_it("2026-12-22")
        self.assertEqual(0, code, said)
        for line in ("| 0.1.147 | 2000 | 3 | 1.5 | 33% |", "| 0.1.99 | 100 | 1 | 10.0 | 100% |", "| bản thử | 50 | 1 | 20.0 | 0% |",
                     "| không rõ bản | - | 1 | - | 0% |", "| Nhóm | Tổng số ca | bản thử | 0.1.147 | 0.1.99 |",
                     "| Màn đen | 3 | 20.0 | 1.0 | 0.0 |", "| chưa xếp nhóm | 1 | 0.0 | 0.0 | 0.0 |"):
            self.assertIn(line, said)
        self.assertIn("lần chạy sau", said)
        self.assertNotIn("tên khách", said)

        self.write(cases + "24/12/2026;0.1.147;Màn đen;;\r\n30/12/2026;0.1.147;Màn đen;;\r\n",
                   release("v0.1.147", 2400), release("v0.1.99", 100), release("ban-thu", 10), release("v0.1.149", 100))
        for _ in range(2):  # again on the same day: the same table, not a second week
            code, said = self.run_it("2026-12-29")
            self.assertEqual(0, code, said)
        for line in ("| Nhóm | 22/12-29/12 |", "| Lượt tải mới | 500 |", "| Mọi nhóm | 2.0 |", "| Màn đen | 2.0 |", "| Kẹt lúc mở | 0.0 |"):
            self.assertIn(line, said)

    def test_a_file_it_cannot_read_is_named(self):
        self.write("ngày,bản\n20/12/2026,0.1.147\n", release("v0.1.147", 1))
        self.assertIn("ngày, bản, nhóm", self.run_it("2026-12-22")[1])
        self.write("ngày,bản,nhóm\n20 tháng 12,0.1.147,A\n", release("v0.1.147", 1))
        code, said = self.run_it("2026-12-22")
        self.assertEqual(1, code)
        self.assertIn("Dòng 2", said)
        for kind in ("cp1252", "utf-16"):  # what Excel writes as plain "CSV" and as "Unicode Text"
            with open(self.cases, "wb") as f:
                f.write("ngày,bản,nhóm\n20/12/2026,0.1.147,Màn đen\n".encode(kind, "replace"))
            code, said = self.run_it("2026-12-22")
            self.assertEqual(1, code)
            self.assertIn("kiểu \"CSV UTF-8\"", said)
            self.assertNotIn("Traceback", said)


if __name__ == "__main__":
    unittest.main()
