"""Tests for app/src/main/renpy/agvn_rpyc.py: a script compiled by an older Ren'Py is used as it is, one whose .rpy
was changed since is compiled again.

Run: python -m unittest discover -s tools/agvn/tests
"""
import hashlib
import os
import sys
import tempfile
import types
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
RENPY_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(HERE))), "app", "src", "main", "renpy")
sys.path.insert(0, RENPY_DIR)
import agvn_rpyc  # noqa: E402

NOW = b"_2025-07-06"
RPY = "label start:\n    \"Xin chào\"\n".encode("utf-8")


def digest(rpy, mark):
    return hashlib.md5(rpy + mark).digest()


class OlderMark(unittest.TestCase):
    def test_this_renpys_own_is_left_to_it(self):
        self.assertIsNone(agvn_rpyc.older_mark(RPY, digest(RPY, NOW), NOW))

    def test_each_older_way_is_known(self):
        self.assertEqual(agvn_rpyc.older_mark(RPY, digest(RPY, b""), NOW), b"", "6.99 to 8.3.7")
        self.assertEqual(agvn_rpyc.older_mark(RPY, digest(RPY, b"_2025-06-16"), NOW), b"_2025-06-16")
        self.assertEqual(agvn_rpyc.older_mark(RPY, digest(RPY, b"_2025-06-10"), NOW), b"_2025-06-10")

    def test_renpy_8_6_takes_what_8_5_compiled_and_never_the_other_way_round(self):
        later = b"_2026-08-05"
        self.assertEqual(agvn_rpyc.older_mark(RPY, digest(RPY, NOW), later), NOW)
        self.assertIsNone(agvn_rpyc.older_mark(RPY, digest(RPY, later), later), "its own")
        self.assertIsNone(agvn_rpyc.older_mark(RPY, digest(RPY, later), NOW), "8.5 cannot read what 8.6 compiled")

    def test_a_script_changed_since_is_compiled_again(self):
        translated = RPY.replace(b"Xin", b"Hello")
        for mark in (b"", b"_2025-06-16", NOW):
            self.assertIsNone(agvn_rpyc.older_mark(translated, digest(RPY, mark), NOW))

    def test_text_line_ends_are_not_guessed(self):
        windows = RPY.replace(b"\n", b"\r\n")
        self.assertIsNone(agvn_rpyc.older_mark(windows, digest(RPY, b""), NOW), "Ren'Py 6.18 and older")


class FakeScript(object):
    """Decides as Ren'Py 8.5.3's Script.load_appropriate_file does, with the module's mark at the time."""

    def __init__(self, module):
        self.module = module
        self.loaded = []

    def load_appropriate_file(self, compiled, source_extensions, dir, fn, initcode):
        if dir is None:
            self.loaded.append((fn, "archive"))
            return "archive"
        with open(dir + "/" + fn + source_extensions[0], "rb") as f:
            rpydigest = hashlib.md5(f.read() + self.module.RPYC_MAGIC).digest()
        with open(dir + "/" + fn + compiled, "rb") as f:
            f.seek(-16, 2)
            rpycdigest = f.read(16)
        if fn == "broken":
            raise ValueError("cannot be loaded")
        self.loaded.append((fn, "rpyc" if rpydigest == rpycdigest else "compiled"))
        return self.loaded[-1][1]


class Install(unittest.TestCase):
    def setUp(self):
        self.module = types.ModuleType("script")
        self.module.RPYC_MAGIC = NOW
        self.module.Script = type("Script", (FakeScript,), {})
        self.lines = []
        agvn_rpyc.said[0] = False
        agvn_rpyc.install(self.module, write=self.lines.append)
        self.script = self.module.Script(self.module)
        self.dir = tempfile.mkdtemp()

    def write(self, fn, rpy, mark, source=".rpy"):
        with open(os.path.join(self.dir, fn + source), "wb") as f:
            f.write(rpy)
        with open(os.path.join(self.dir, fn + ".rpyc"), "wb") as f:
            f.write(b"RENPY RPC2" + b"\0" * 40 + digest(RPY, mark))

    def load(self, fn, sources=(".rpy",)):
        return self.script.load_appropriate_file(".rpyc", list(sources), self.dir, fn, [])

    def test_an_older_renpys_script_is_used(self):
        self.write("script", RPY, b"")
        self.assertEqual(self.load("script"), "rpyc")
        self.assertEqual(self.module.RPYC_MAGIC, NOW, "Ren'Py's own mark is back afterwards")
        self.assertEqual(len(self.lines), 1)
        self.assertIn("script.rpyc", self.lines[0])
        self.write("second", RPY, b"_2025-06-16")
        self.assertEqual(self.load("second"), "rpyc")
        self.assertEqual(len(self.lines), 1, "said once a start")

    def test_this_renpys_script_and_a_changed_one_go_as_before(self):
        self.write("own", RPY, NOW)
        self.assertEqual(self.load("own"), "rpyc")
        self.write("translated", RPY + b"# sua\n", b"")
        self.assertEqual(self.load("translated"), "compiled")
        self.assertEqual(self.lines, [])

    def test_the_mark_is_back_after_a_failure(self):
        self.write("broken", RPY, b"")
        with self.assertRaises(ValueError):
            self.load("broken")
        self.assertEqual(self.module.RPYC_MAGIC, NOW)

    def test_archives_and_odd_folders_are_left_to_renpy(self):
        self.assertEqual(self.script.load_appropriate_file(".rpyc", [".rpy"], None, "packed", []), "archive")
        self.write("both", RPY, b"")
        self.write("both", RPY, b"", source="_ren.py")
        self.assertIsNone(agvn_rpyc.mark_on_disk(self.dir, "both", ".rpyc", [".rpy", "_ren.py"], NOW))
        self.assertIsNone(agvn_rpyc.mark_on_disk(self.dir, "missing", ".rpyc", [".rpy"], NOW))
        with open(os.path.join(self.dir, "short.rpy"), "wb") as f:
            f.write(RPY)
        with open(os.path.join(self.dir, "short.rpyc"), "wb") as f:
            f.write(b"abc")
        self.assertIsNone(agvn_rpyc.mark_on_disk(self.dir, "short", ".rpyc", [".rpy"], NOW))

    def test_it_runs_after_a_hook_that_was_there(self):
        hooks, order = {"renpy.script": lambda module: order.append("py2")}, []
        agvn_rpyc.hook(hooks)
        module = types.ModuleType("script")
        module.RPYC_MAGIC = NOW
        module.Script = type("Script", (FakeScript,), {})
        hooks["renpy.script"](module)
        self.assertEqual(order, ["py2"])
        self.assertNotEqual(module.Script.load_appropriate_file, FakeScript.load_appropriate_file)


if __name__ == "__main__":
    unittest.main()
