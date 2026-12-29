"""Tests for scripts/agvn/dxvk/make-dxvk-part.py: the package of DXVK 2.7.1, as the app reads one.

Run: python -m unittest discover -s tools/agvn/tests
"""
import hashlib
import importlib.util
import io
import json
import os
import re
import tarfile
import tempfile
import unittest
from contextlib import redirect_stdout

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))


def load():
    path = os.path.join(REPO, "scripts", "agvn", "dxvk", "make-dxvk-part.py")
    spec = importlib.util.spec_from_file_location("make_dxvk_part", path)
    script = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(script)
    return script


def release():
    """An archive laid out as DXVK's own, each DLL holding the name it has there."""
    out = io.BytesIO()
    with tarfile.open(fileobj=out, mode="w:gz") as tar:
        for name in ("%s/%s.dll" % (a, b) for a in ("x32", "x64") for b in ("d3d8", "d3d9", "d3d10core", "d3d11", "dxgi")):
            info = tarfile.TarInfo("dxvk-2.7.1/" + name)
            info.size = len(name)
            tar.addfile(info, io.BytesIO(name.encode()))
    return out.getvalue()


class DxvkPart(unittest.TestCase):
    def setUp(self):
        self.script = load()
        self.dir = tempfile.TemporaryDirectory()
        self.addCleanup(self.dir.cleanup)
        self.script.OUT = os.path.join(self.dir.name, "out")
        self.archive = os.path.join(self.dir.name, "dxvk.tar.gz")
        with open(self.archive, "wb") as f:
            f.write(release())

    def test_the_app_takes_the_package(self):
        with open(self.archive, "rb") as f:
            sha = hashlib.sha256(f.read()).hexdigest()
        self.script.pin = lambda: sha
        with redirect_stdout(io.StringIO()) as said:
            self.script.main(["", self.archive])
        out = os.path.join(self.script.OUT, "dxvk-2.7.1.wcp")
        with open(out, "rb") as f:
            self.assertIn(hashlib.sha256(f.read()).hexdigest(), said.getvalue())
        with tarfile.open(out, "r:xz") as tar:
            files = {m.name: tar.extractfile(m).read() for m in tar.getmembers()}
        # contents/ContentsManager.java: the keys it reads, every file there, only DLLs a DXVK package may replace
        profile = json.loads(files["profile.json"])
        self.assertEqual(["DXVK", "2.7.1", 1], [profile[k] for k in ("type", "versionName", "versionCode")])
        self.assertIn("description", profile)
        self.assertEqual(set(files) - {"profile.json"}, {f["source"] for f in profile["files"]})
        java = os.path.join(REPO, "app", "src", "main", "java", "com", "winlator", "cmod", "contents", "ContentsManager.java")
        with open(java, encoding="utf-8") as f:
            trusted = re.search(r"DXVK_TRUST_FILES = \{(.*?)\};", f.read(), re.S).group(1)
        for f in profile["files"]:
            self.assertIn('"%s"' % f["target"], trusted)
        self.assertEqual(b"x64/d3d11.dll", files["system32/d3d11.dll"])
        self.assertEqual(b"x32/d3d11.dll", files["syswow64/d3d11.dll"])
        self.assertEqual(11, len(files))

    def test_another_archive_is_refused(self):
        self.assertRegex(self.script.pin(), "^[0-9a-f]{64}$")
        with self.assertRaises(SystemExit):
            self.script.main(["", self.archive])
        self.assertFalse(os.path.exists(self.script.OUT))


if __name__ == "__main__":
    unittest.main()
