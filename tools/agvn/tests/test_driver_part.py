"""Tests for scripts/agvn/turnip: the package of a graphics driver, as agvn/AgvnDriverPackage.java reads one.

Run: python -m unittest discover -s tools/agvn/tests
"""
import importlib.util
import io
import json
import os
import re
import tempfile
import unittest
import unittest.mock
import zipfile
from contextlib import redirect_stdout

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
AGVN = os.path.join(REPO, "app", "src", "main", "java", "com", "winlator", "cmod", "agvn")
HERE = os.path.join(REPO, "scripts", "agvn", "turnip")
ELF = b"\x7fELF\x02\x01\x01" + bytes(9) + b"\x03\x00\xb7\x00"


def load():
    spec = importlib.util.spec_from_file_location("make_driver_part", os.path.join(HERE, "make-driver-part.py"))
    script = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(script)
    return script


def text(*path):
    with open(os.path.join(*path), encoding="utf-8") as f:
        return f.read()


class DriverPart(unittest.TestCase):
    def setUp(self):
        self.script = load()
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.dir = folder.name
        self.script.OUT = os.path.join(self.dir, "out")

    def file(self, name, data):
        path = os.path.join(self.dir, name)
        with open(path, "wb") as f:
            f.write(data)
        return path

    def make(self, *args):
        with redirect_stdout(io.StringIO()) as said:
            self.script.main(["", *args])
        name, = os.listdir(self.script.OUT)
        with open(os.path.join(self.script.OUT, name), "rb") as f:
            data = f.read()
        self.assertIn("%d byte" % len(data), said.getvalue())
        with zipfile.ZipFile(io.BytesIO(data)) as z:
            return name, data, {n: z.read(n) for n in z.namelist()}

    def library(self, build, lacks=None):
        return ELF + b"\0".join(t.encode() for t in self.script.BUILDS[build]["says"] if t != lacks)

    def test_turnip_as_the_app_installs_it(self):
        lib = self.file("lib.so", self.library("turnip"))
        notice = self.file("license.rst", b"MIT")
        name, data, files = self.make("turnip", lib, notice)
        meta = json.loads(files["meta.json"])
        self.assertEqual(set(files), {"meta.json", "NOTICE.txt", meta["libraryName"]})
        self.assertIn('new Driver("%s", AgvnParts.TURNIP_26_3,' % meta["name"], text(AGVN, "AgvnDriverParts.java"))
        self.assertIn('"agvn/%s"' % name, text(AGVN, "AgvnParts.java"))
        self.assertEqual(data, self.make("turnip", lib, notice)[1], "the same file each time")
        # with the OpenGL of the same Mesa, under the name the app looks for
        opengl = self.make("turnip", lib, notice, self.file("gl.tzst", b"gl"))[2]
        name = re.search(r'FILE = "([^"]+)"', text(AGVN, "AgvnGlPair.java")).group(1)
        self.assertEqual(b"gl", opengl[name])

    def test_a_library_without_a_chip_the_app_offers_it_for_is_refused(self):
        notice = self.file("license.rst", b"MIT")
        for library in self.library("turnip", "Adreno (TM) 831"), self.library("turnip")[4:]:
            with self.assertRaises(SystemExit):
                self.make("turnip", self.file("lib.so", library), notice)

    def test_a_drivers_own_archive_is_packed_for_the_app(self):
        parts = text(AGVN, "AgvnDriverParts.java")
        for kind in (k for k, b in self.script.BUILDS.items() if "pin" in b):
            build = self.script.BUILDS[kind]
            archive = self.file("theirs.zip", b"")
            with zipfile.ZipFile(archive, "w") as z:
                z.writestr("meta.json", '{"name": "theirs"}')
                z.writestr(build["library"], self.library(kind))
                z.writestr("NOTICE.txt", b"MIT")
            self.assertRegex(self.script.pin(build), "^[0-9a-f]{64}$")
            with self.assertRaises(SystemExit):  # not the file that was looked at when its SHA-256 was written down
                self.make(kind, archive)
            with open(archive, "rb") as f:
                sha = self.script.hashlib.sha256(f.read()).hexdigest()
            with unittest.mock.patch.object(self.script, "pin", lambda _: sha):
                name, _, files = self.make(kind, archive)
            os.remove(os.path.join(self.script.OUT, name))
            meta = json.loads(files["meta.json"])
            self.assertEqual({"meta.json", "NOTICE.txt", meta["libraryName"]}, set(files))
            android = re.search(r'new Driver\("%s", AgvnParts\.\w+, (\d+),' % re.escape(meta["name"]), parts).group(1)
            self.assertEqual(int(android), meta["minApi"])
            self.assertIn('"agvn/%s"' % name, text(AGVN, "AgvnParts.java"))

    def test_the_lock_names_whole_commits(self):
        lock = text(HERE, "sources.lock")
        picks = re.findall(r"^pick (\S+) \S", lock, re.M)
        self.assertEqual(5, len(picks))
        for commit in picks:
            self.assertRegex(commit, r"^[0-9a-f]{40}$")
        tag, tag_object, commit = re.search(r"^mesa (\S+) (\S+) (\S+) https://", lock, re.M).groups()
        self.assertIn(tag.replace("mesa-", ""), self.script.BUILDS["turnip"]["says"])
        self.assertEqual(tag_object == "-", commit == "-")  # both, once the tag is there
        self.assertRegex(lock, r"(?m)^kgsl [0-9a-f]{40} https://\S+$")


if __name__ == "__main__":
    unittest.main()
