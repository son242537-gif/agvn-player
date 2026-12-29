"""Tests for tools/agvn/ban-va.py, which makes the patch a phone turns its installed APK into the new one with. That the app
reads what it writes is AgvnUpdatePatchTest's."""
import importlib.util
import io
import mmap
import os
import subprocess
import sys
import tempfile
import unittest
import zipfile

TOOL = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "ban-va.py")
spec = importlib.util.spec_from_file_location("ban_va", TOOL)
ban_va = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ban_va)


def apk(files, seal=b""):
    """An APK of these (name, bytes, packed or not), with bytes of a signature between its files and its list of them."""
    out = io.BytesIO()
    with zipfile.ZipFile(out, "w") as z:
        for name, data, packed in files:
            z.writestr(zipfile.ZipInfo(name), data, zipfile.ZIP_DEFLATED if packed else zipfile.ZIP_STORED)
        z.fp.write(seal)
        z.start_dir = z.fp.tell()
    return laid(out.getvalue())


def laid(data):
    """Bytes as the tool sees a file."""
    there = mmap.mmap(-1, len(data))
    there[:] = data
    return there


class Patches(unittest.TestCase):
    def setUp(self):
        self.big, self.text = os.urandom(3 << 20), b"a line that packs well\n" * 9000

    def patch(self, old, new):
        out = io.BytesIO()
        ban_va.make(old, new, out)
        self.assertEqual(new[:], b"".join(ban_va.rebuilt(old, io.BytesIO(out.getvalue()))), "to the byte")
        return out.getvalue()

    def test_only_what_changed_is_in_it(self):
        old = apk([("classes.dex", b"old" * 99, 0), ("lib/a.so", self.big, 0), ("b.txt", self.text, 1)], b"key" * 500)
        new = apk([("classes.dex", b"new code" * 99, 0), ("lib/a.so", self.big, 0), ("b.txt", self.text, 1),
                   ("c.txt", b"one more", 1)], b"another" * 500)
        self.assertLess(len(self.patch(old, new)), 3000)
        whole = [end - begin for begin, end, at in ban_va.pieces(old, new) if at is not None]
        self.assertEqual(1, len(whole), "files that lie together are one piece")

    def test_a_file_that_moved_or_got_another_name_is_not_in_it(self):
        old = apk([("lib/a.so", self.big, 0), ("classes3.dex", self.text, 0)])
        new = apk([("classes2.dex", self.text, 0), ("lib/renamed.so", self.big, 0)])
        self.assertLess(len(self.patch(old, new)), 3000)

    def test_the_same_checksum_is_not_taken_for_the_same_file(self):
        new = apk([("lib/a.so", self.big, 0)])
        old = laid(new[:])
        old[2 << 20] ^= 1  # the zip still names the checksum of the file as it was
        self.assertGreater(len(self.patch(old, new)), len(self.big))

    def test_a_patch_that_ends_early_is_refused(self):
        old = apk([("lib/a.so", self.big, 0)])
        patch = self.patch(old, apk([("lib/a.so", self.big, 0), ("b", self.big[:5000], 0)]))
        for broken in patch[:2000], b"x" + patch[1:]:
            with self.assertRaises((ValueError, EOFError)):
                b"".join(ban_va.rebuilt(old, io.BytesIO(broken)))

    def test_from_files_as_the_release_script_calls_it(self):
        with tempfile.TemporaryDirectory() as folder:
            paths = [os.path.join(folder, name) for name in ("cu.apk", "moi.apk", "va.bin")]
            for path, more in zip(paths, (b"1", b"2")):
                with open(path, "wb") as f:
                    f.write(apk([("a.so", self.big, 0), ("v", more, 0)])[:])
            done = subprocess.run([sys.executable, TOOL, *paths], stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
            self.assertEqual(0, done.returncode, done.stdout)
            self.assertLess(os.path.getsize(paths[2]), 3000)


if __name__ == "__main__":
    unittest.main()
