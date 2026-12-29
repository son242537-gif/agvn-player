"""Tests for tools/agvn/dang-ban-cap-nhat.ps1, the script that releases AGVN Player: what must stop a release stops it.

The script itself runs, in Windows PowerShell, in the made-up world of ban_gia.py. Elsewhere the tests are skipped.
"""
import os
import sys
import time
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ban_gia  # noqa: E402
import cong_cu_gia  # noqa: E402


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
        self.assertEqual([], os.listdir(self.world.env["PUBLIC"]), "the copies made for the scanner are gone")

    def test_a_clean_release_goes_through(self):
        self.world.file("ghi-chu-rieng.txt", "a note beside the sources, not in the APK\n")
        code, said = self.rehearse()
        self.assertEqual(0, code, said)
        with open(os.path.join(self.world.source, "build", "agvn-update", "agvn-update.txt"), encoding="utf-8") as f:
            version = f.read().splitlines()
        self.assertIn("versionCode=164", version)
        self.assertIn("sha256=" + ban_gia.sha256(self.world.apk), version)
        self.assertEqual("", self.world.said("gh"), "a rehearsal asks GitHub nothing")

    def test_the_version_file_has_the_notes_in_every_language_there_is(self):
        for name, text in ("", "Sửa lỗi:\n- Một = hai\n"), (".en", "Fixed:\n\n- One = two\n"), (".th", "แก้แล้ว\n"):
            self.world.file("docs/agvn/release/ghi-chu-phat-hanh-v0.1.149%s.txt" % name, text)
        self.world.commit()
        code, said = self.rehearse()
        self.assertEqual(0, code, said)
        with open(os.path.join(self.world.source, "build", "agvn-update", "agvn-update.txt"), encoding="utf-8") as f:
            notes = [line for line in f.read().splitlines() if line.startswith("notes")]
        self.assertEqual(["notes=Sửa lỗi:", "notes=- Một = hai", "notes.en=Fixed:", "notes.en=- One = two",
                          "notes.th=แก้แล้ว"], notes)
        self.assertNotIn("khách nước ngoài thấy ghi chú tiếng Việt", said)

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

    def test_a_size_the_install_guide_does_not_name_is_said(self):
        for size, right in ("khoảng 640 MB (có máy ghi 613 MB", False), ("khoảng 1 MB (có máy ghi 1 MB", True):
            self.world.file("docs/agvn/release/HUONG-DAN-CAI-AGVN-PLAYER.txt", "- File nặng %s, vẫn là đủ)\n" % size)
            self.world.commit()
            code, said = self.rehearse()
            self.assertEqual(0, code, said)
            for words in "Nhắc: hướng dẫn cài và trang tải ghi khoảng", "Đúng lúc đăng bản chính (bản thử thì chưa) hãy sửa":
                self.assertEqual(right, words not in said, said)

    def test_a_virus_in_the_apk_stops_it_until_that_alarm_is_known_to_be_false(self):
        ban_gia.make_apk(self.world.apk, 164, "0.1.149", holds=cong_cu_gia.SUSPECT)
        self.stops("- Trojan:Thu/Nghiem!x: AGVN-Player.apk->assets/data.bin", True)
        self.stops("- Trojan:Thu/Nghiem!x: AGVN-Player.apk", True, "-ChoQuaQuet", "Trojan:Thu/Khac")
        code, said = self.rehearse("-ChoQuaQuet", "'Trojan:Thu/Khac;Trojan:Thu/Nghiem!x'")
        self.assertEqual(0, code, said)

    def test_a_virus_in_a_package_the_app_downloads_later_stops_it(self):
        # Proton 11 is only on its release: this PC never had it
        ban_gia.write(os.path.join(self.world.root, "tep", "thanh-phan-1", "proton-11.0-3-arm64ec.wcp"), cong_cu_gia.SUSPECT)
        self.world.file("app/src/main/assets/wine-mono-9.3.1-x86.tar.xz", cong_cu_gia.SUSPECT)
        self.world.commit()
        self.stops("- Trojan:Thu/Nghiem!x: proton-11.0-3-arm64ec.wcp\n"
                   "- Trojan:Thu/Nghiem!x: wine-mono-9.3.1-x86.tar.xz\n", True)

    def test_a_phone_on_the_last_version_gets_a_patch(self):
        engine = os.urandom(200_000)
        self.world.publish(163, "0.1.149-thu163", "ban-thu", engine)
        self.world.publish(165, "0.1.150")
        self.world.version(166, "0.1.151")
        self.world.commit()
        ban_gia.make_apk(self.world.apk, 166, "0.1.151", engine=engine)
        code, said = self.rehearse()
        self.assertEqual(0, code, said)
        self.assertIn("Bản 0.1.150 khác quá nhiều", said)
        out = os.path.join(self.world.source, "build", "agvn-update")
        patch, old = os.path.join(out, "ban-va-tu-ma-163.bin"), os.path.join(self.world.root, "tep", "ban-thu", "AGVN-Player.apk")
        with open(os.path.join(out, "agvn-update.txt"), encoding="utf-8") as f:
            lines = [line for line in f.read().splitlines() if line.startswith("patch=")]
        self.assertLess(os.path.getsize(patch), 5000)
        self.assertEqual(["patch=163 %d %d %s" % (os.path.getsize(old), os.path.getsize(patch), ban_gia.sha256(patch))], lines)
        self.assertIn("ĐẠT   máy ở mã 163 chỉ phải tải 1 MB", said)

    def test_a_package_that_is_not_there_to_be_scanned_stops_it(self):
        gone = "proton-9.0-x86_64_container_pattern.tzst"
        os.remove(os.path.join(self.world.source, "app", "src", "main", "assets", gone))
        self.world.commit()
        self.stops("Không quét virus được gói " + gone, True)

    def test_a_scanner_that_does_not_scan_never_means_clean(self):
        for how in ("mu", "hong"):
            self.world.env["AGVN_GIA_QUET"] = how
            self.stops("- khong-quet-duoc: Windows Defender không nhận ra tệp mẫu", True)
        os.remove(os.path.join(self.world.env["ProgramW6432"], "Windows Defender", "MpCmdRun.cmd"))
        self.stops("- khong-quet-duoc: máy này không có Windows Defender", True)


@unittest.skipUnless(ban_gia.READY, "needs Windows PowerShell and git")
class Publishing(unittest.TestCase):
    """Without -DryRun, on the made-up gh: the script goes all the way, and looks at the result as a phone does."""

    def setUp(self):
        self.world = ban_gia.World()
        self.addCleanup(self.world.folder.cleanup)
        self.world.publish(162, "0.1.148")

    def test_a_release_is_checked_as_a_phone_gets_it(self):
        code, said = self.world.run("dang-ban-cap-nhat.ps1")
        self.assertEqual(0, code, said)
        self.assertEqual("v0.1.149", self.world.latest())
        self.assertIn("ĐẠT   link tải chung cho người chơi ra đúng bản này", said)
        self.assertNotIn("HỎNG", said)

    def test_the_last_versions_get_patches_and_their_apks_are_kept(self):
        engine = os.urandom(200_000)
        for code in 171, 172, 173, 174, 175:
            self.world.publish(code, "0.1.%d" % (code - 22), engine=engine)
        self.world.publish(178, "0.1.154-thu178", "ban-thu", engine)
        os.remove(os.path.join(self.world.page, "download", "ban-thu", "AGVN-Player.apk"))
        self.world.version(180, "0.1.154")
        self.world.commit()
        self.world.git("push", "-q", "origin", "main")
        ban_gia.make_apk(self.world.apk, 180, "0.1.154", engine=engine)
        kept = os.path.join(self.world.source, "app", "agvn-downloads", "ban-cu")
        ban_gia.write(os.path.join(kept, "AGVN-Player-173.apk"), "a download that broke off")
        ban_gia.write(os.path.join(kept, "AGVN-Player-9.apk"), "of a version long gone")
        code, said = self.world.run("dang-ban-cap-nhat.ps1")
        self.assertEqual(0, code, said)
        patches = ["ban-va-tu-ma-%d.bin" % code for code in (172, 173, 174, 175)]
        self.assertEqual(["AGVN-Player.apk", "agvn-update.txt"] + patches,
                         sorted(os.listdir(os.path.join(self.world.page, "latest", "download"))))
        self.assertEqual(4, said.count("chỉ phải tải 1 MB"), said)
        self.assertIn("không có tệp vá cho bản 0.1.154-thu178, máy ở bản đó phải tải trọn gói", said)
        self.assertEqual(["AGVN-Player-%d.apk" % code for code in (172, 173, 174, 175, 180)], sorted(os.listdir(kept)))

    def test_a_release_that_came_out_broken_is_named_with_the_way_back(self):
        self.world.env["AGVN_GIA_HONG"] = "apk"
        code, said = self.world.run("dang-ban-cap-nhat.ps1")
        self.assertEqual(1, code, said)
        self.assertIn("HỎNG  APK tải về khác dung lượng", said)
        self.assertIn("rut-ban.ps1 -Ban 0.1.149", said)

    def test_a_part_the_app_downloads_must_be_on_its_release(self):
        for gone in ban_gia.PARTS:
            self.world.attach("thanh-phan-1", [p for p in ban_gia.PARTS if p != gone])
            code, said = self.world.run("dang-ban-cap-nhat.ps1")
            self.assertEqual(1, code, said)
            self.assertIn("Release thanh-phan-1 chưa có tệp " + gone, said)
            self.assertNotIn("Dựng AGVN Player", said)

    def test_a_package_the_app_has_begun_to_offer_must_be_there_and_clean(self):
        """DXVK Sarek once AgvnParts has its size, a newer part once its switch is on: neither is in ban_gia.PARTS."""
        for name, off, on in (("AgvnParts", 'sarek-1.15.0.wcp", 0,', 'sarek-1.15.0.wcp", 10_234_567L,'),
                              ("AgvnNewParts", "FEX = false; //", "FEX = true; //")):
            self.assertIn(off, ban_gia.offers_nothing(name), "the app's own lines are what the script reads")
            self.world.file(ban_gia.JAVA % name, ban_gia.offers_nothing(name).replace(off, on))
        self.world.commit()
        self.world.git("push", "-q", "origin", "main")
        there = list(ban_gia.PARTS)
        for package in "FEXCore-2611-gn-14.wcp", "dxvk-sarek-1.15.0.wcp":
            code, said = self.world.run("dang-ban-cap-nhat.ps1")
            self.assertEqual(1, code, said)
            self.assertIn("Release thanh-phan-1 chưa có tệp " + package, said)
            self.assertNotIn("Dựng AGVN Player", said)
            there.append(package)
            self.world.attach("thanh-phan-1", there)
        # this PC holds neither: what is scanned is what the release gives a phone
        ban_gia.write(os.path.join(self.world.page, "download", "thanh-phan-1", package), cong_cu_gia.SUSPECT)
        code, said = self.world.run("dang-ban-cap-nhat.ps1")
        self.assertEqual(1, code, said)
        self.assertIn("Quét virus 7 tệp", said)
        self.assertIn("- Trojan:Thu/Nghiem!x: dxvk-sarek-1.15.0.wcp\n", said)
        self.assertEqual("v0.1.148", self.world.latest(), "nothing went out")

    def test_a_version_to_go_back_to_older_than_a_month_is_said(self):
        words = "bản dự phòng agvn/backup-0.1.%d đã cũ"
        for code, name, backup, days in (165, "0.1.150", 100, 40), (166, "0.1.151", 148, 3):
            self.world.version(code, name)
            self.world.env["GIT_COMMITTER_DATE"] = "@%d +0000" % (time.time() - days * 86400)
            self.world.commit()
            self.world.git("push", "-q", "origin", "main", "main:refs/heads/agvn/backup-0.1.%d" % backup)
            code, said = self.world.run("dang-ban-cap-nhat.ps1")
            self.assertEqual(0, code, said)
            self.assertEqual(days == 40, words % 100 + " 40 ngày" in said, said)
            self.assertNotIn(words % 148, said)

    def test_a_code_below_the_test_build_stops_it(self):
        self.world.publish(170, "0.1.149-thu170", "ban-thu")
        for gone, words in ("", "không mới hơn bản đang đăng (mã 170)"), ("list", "không biết mã của bản thử"):
            self.world.env["AGVN_GIA_HONG"] = gone
            code, said = self.world.run("dang-ban-cap-nhat.ps1")
            self.assertEqual((1, False), (code, "assembleRelease" in self.world.said("gradlew")), said)
            self.assertIn(words, said)

    def test_a_test_build_leaves_the_release_for_every_phone_alone(self):
        ban_gia.make_apk(self.world.apk, 164, "0.1.149-thu164")
        code, said = self.world.run("dang-ban-cap-nhat.ps1", "-BanThu")
        self.assertEqual(0, code, said)
        self.assertEqual("v0.1.148", self.world.latest())
        self.assertIn("điện thoại đọc được: bản 0.1.149-thu164, mã 164", said)


if __name__ == "__main__":
    unittest.main()
