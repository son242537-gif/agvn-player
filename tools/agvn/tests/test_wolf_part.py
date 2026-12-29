"""Tests for scripts/agvn/wolf/make-wolf-part.py: the zip of wolf-web as the app's page and AgvnWolfWeb want it.

Run: python -m unittest discover -s tools/agvn/tests
"""
import hashlib
import importlib.util
import io
import os
import re
import tarfile
import tempfile
import unittest
import zipfile
from contextlib import redirect_stdout

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))


def load():
    path = os.path.join(REPO, "scripts", "agvn", "wolf", "make-wolf-part.py")
    spec = importlib.util.spec_from_file_location("make_wolf_part", path)
    script = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(script)
    return script


def release(names, top=""):
    out = io.BytesIO()
    with tarfile.open(fileobj=out, mode="w:gz") as tar:
        for name in names:
            info = tarfile.TarInfo(top + name)
            info.size = len(name)
            tar.addfile(info, io.BytesIO(name.encode()))
    return out.getvalue()


class WolfPart(unittest.TestCase):
    def setUp(self):
        self.script = load()
        self.dir = tempfile.TemporaryDirectory()
        self.addCleanup(self.dir.cleanup)
        self.pinned = self.script.pin()
        self.name = os.path.basename(self.script.OUT)
        self.script.OUT = os.path.join(self.dir.name, "out", self.name)

    def make(self, archive, pinned=True):
        path = os.path.join(self.dir.name, "wolf-web.tar.gz")
        with open(path, "wb") as f:
            f.write(archive)
        if pinned:
            self.script.pin = lambda: hashlib.sha256(archive).hexdigest()
        with redirect_stdout(io.StringIO()) as said:
            self.script.main(["", path])
        with open(self.script.OUT, "rb") as f:
            data = f.read()
        self.assertIn("%d byte, SHA-256 %s" % (len(data), hashlib.sha256(data).hexdigest()), said.getvalue())
        return data

    def test_the_zip_has_every_file_at_its_top(self):
        names = list(self.script.NEEDED) + ["build.json"]
        for top in ("", "./"):
            data = self.make(release(names + list(self.script.LEFT_OUT), top))
            with zipfile.ZipFile(io.BytesIO(data)) as z:
                self.assertEqual({n: n.encode() for n in names}, {n: z.read(n) for n in z.namelist()})
        self.assertEqual(data, self.make(release(names + list(self.script.LEFT_OUT), "./")))  # the same zip each time

    def test_the_app_and_the_page_ask_for_it(self):
        with open(os.path.join(REPO, "app/src/main/java/com/winlator/cmod/agvn/AgvnWolfWeb.java"), encoding="utf-8") as f:
            self.assertIn('"%s"' % self.name, f.read())
        with open(os.path.join(REPO, "app/src/main/assets/agvn/wolf.html"), encoding="utf-8") as f:
            asked = re.findall(r"ENGINE \+ '([^']+)'", f.read())
        self.assertEqual(2, len(asked))
        self.assertLessEqual(set(asked), set(self.script.NEEDED))

    def test_another_archive_is_refused(self):
        self.assertRegex(self.pinned, "^[0-9a-f]{64}$")
        for archive, pinned in ((release(self.script.NEEDED), False), (release(self.script.NEEDED[1:]), True)):
            with self.assertRaises(SystemExit):
                self.make(archive, pinned)
        self.assertFalse(os.path.exists(self.script.OUT))


if __name__ == "__main__":
    unittest.main()
