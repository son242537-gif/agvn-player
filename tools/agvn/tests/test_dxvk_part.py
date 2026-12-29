"""Tests for scripts/agvn/dxvk/make-dxvk-part.py: the packages of DXVK, DXVK-Sarek and VKD3D-Proton, as the app reads one.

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
JAVA = os.path.join(REPO, "app", "src", "main", "java", "com", "winlator", "cmod")


def load():
    path = os.path.join(REPO, "scripts", "agvn", "dxvk", "make-dxvk-part.py")
    spec = importlib.util.spec_from_file_location("make_dxvk_part", path)
    script = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(script)
    return script


def source(*path):
    with open(os.path.join(JAVA, *path), encoding="utf-8") as f:
        return f.read()


def release(top, more=()):
    """An archive laid out as the project's own, each DLL holding the name it has there."""
    out = io.BytesIO()
    dlls = ["%s/%s.dll" % (a, b) for a in ("x32", "x64") for b in ("d3d8", "d3d9", "d3d10core", "d3d11", "dxgi")]
    with tarfile.open(fileobj=out, mode="w:gz") as tar:
        for name in dlls + list(more):
            info = tarfile.TarInfo(top + name)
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

    def make(self, archive, *build):
        """The files of the package made from `archive`, and its name."""
        with open(self.archive, "wb") as f:
            f.write(archive)
        self.script.pin = lambda _: hashlib.sha256(archive).hexdigest()
        with redirect_stdout(io.StringIO()) as said:
            self.script.main(["", *build, self.archive])
        name, = os.listdir(self.script.OUT)
        out = os.path.join(self.script.OUT, name)
        with open(out, "rb") as f:
            self.assertIn(hashlib.sha256(f.read()).hexdigest(), said.getvalue())
        files, folders = {}, {""}  # core/TarCompressorUtils.java stops at a file whose folder had no entry before it
        with tarfile.open(out, "r:xz") as tar:
            for m in tar.getmembers():
                if m.isdir():
                    folders.add(m.name)
                else:
                    self.assertIn(os.path.dirname(m.name), folders)
                    files[m.name] = tar.extractfile(m).read()
        return files, name

    def check(self, files, version):
        # contents/ContentsManager.java: the keys it reads, every file there, only DLLs a DXVK package may replace
        profile = json.loads(files["profile.json"])
        self.assertEqual(["DXVK", version, 1], [profile[k] for k in ("type", "versionName", "versionCode")])
        self.assertIn("description", profile)
        self.assertEqual(set(files) - {"profile.json"}, {f["source"] for f in profile["files"]})
        trusted = re.search(r"DXVK_TRUST_FILES = \{(.*?)\};", source("contents", "ContentsManager.java"), re.S).group(1)
        for f in profile["files"]:
            self.assertIn('"%s"' % f["target"], trusted)
        self.assertEqual(b"x64/d3d11.dll", files["system32/d3d11.dll"])
        self.assertEqual(b"x32/d3d11.dll", files["syswow64/d3d11.dll"])
        self.assertEqual(11, len(files))

    def test_the_app_takes_the_package(self):
        files, name = self.make(release("dxvk-2.7.1/"))
        self.check(files, "2.7.1")
        self.assertEqual("dxvk-2.7.1.wcp", name)

    def test_sareks_package_is_the_one_the_fix_asks_for(self):
        # its own archive: the DLLs under build/, a ddraw.dll the app does not take from a DXVK package, its sources
        files, name = self.make(release("dxvk-sarek-1.15.0/build/", ["x32/ddraw.dll"]), "sarek")
        fix = source("agvn", "AgvnSarek.java")
        version = re.search(r'String VERSION = "([^"]+)"', fix).group(1)
        self.check(files, version)
        self.assertIn("sarek", version)  # AgvnDxvkPick.isSarek: the wrapper's settings for a Sarek
        self.assertIn('"agvn/%s"' % name, source("agvn", "AgvnParts.java"))

    def test_the_pair_for_proton_11_is_what_the_fix_asks_for(self):
        fix = source("agvn", "AgvnDxvk3.java")
        dxvk, vkd3d = re.search(r'String DXVK = "([^"]+)", VKD3D = "([^"]+)"', fix).groups()
        files, name = self.make(release("dxvk-3.2.1/"), "dxvk3")
        self.check(files, dxvk)
        self.assertIn('"agvn/%s"' % name, source("agvn", "AgvnParts.java"))
        os.remove(os.path.join(self.script.OUT, name))

        self.script.unpacked = lambda archive: archive  # its .tar.zst, once opened
        self.assertEqual(".tar.zst", self.script.BUILDS["vkd3d3"]["end"])
        dlls = ["%s/%s.dll" % (a, b) for a in ("x86", "x64") for b in ("d3d12", "d3d12core")]
        files, name = self.make(release("vkd3d-proton-3.2/", dlls + ["setup_vkd3d_proton.sh"]), "vkd3d3")
        self.assertIn('"agvn/%s"' % name, source("agvn", "AgvnParts.java"))
        profile = json.loads(files["profile.json"])
        self.assertEqual(["VKD3D", vkd3d, 1], [profile[k] for k in ("type", "versionName", "versionCode")])
        trusted = re.search(r"VKD3D_TRUST_FILES = \{(.*?)\};", source("contents", "ContentsManager.java"), re.S).group(1)
        self.assertEqual(4, len(profile["files"]))
        for f in profile["files"]:
            self.assertIn('"%s"' % f["target"], trusted)
        self.assertEqual(b"x64/d3d12core.dll", files["system32/d3d12core.dll"])
        self.assertEqual(b"x86/d3d12.dll", files["syswow64/d3d12.dll"])

    def test_another_archive_is_refused(self):
        with open(self.archive, "wb") as f:
            f.write(release("dxvk-2.7.1/"))
        for build in self.script.BUILDS:
            self.assertRegex(self.script.pin(self.script.BUILDS[build]), "^[0-9a-f]{64}$")
            with self.assertRaises(SystemExit):
                self.script.main(["", build, self.archive])
        self.assertFalse(os.path.exists(self.script.OUT))


if __name__ == "__main__":
    unittest.main()
