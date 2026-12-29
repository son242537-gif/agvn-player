"""Tests for app/src/main/renpy/agvn_sdl3.py: Ren'Py 8.6's Python code gets the Java classes the app has for it.

Run: python -m unittest discover -s tools/agvn/tests
"""
import json
import os
import pickle
import shutil
import subprocess
import sys
import tempfile
import types
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
RENPY_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(HERE))), "app", "src", "main", "renpy")
sys.path.insert(0, RENPY_DIR)
import agvn_sdl3  # noqa: E402

# Stands in for Ren'Py's renpy.py: asks for the classes Ren'Py 8.6.2 asks for, by both ways its code does
FAKE_RENPY = '''
import json, os
import jnius
from jnius import autoclass
names = ["org.renpy.android.PythonSDLActivity", "org.libsdl.app.SDLActivity", "android.os.Build",
         "com.winlator.cmod.agvn.AgvnRenpyVoice"]
with open(os.environ["TEST_REPORT"], "w") as f:
    json.dump([autoclass(n) for n in names] + [jnius.autoclass(names[0])], f)
'''


class Names(unittest.TestCase):
    def setUp(self):
        self.asked = []
        self.jnius = types.SimpleNamespace(autoclass=lambda *args, **kwargs: self.asked.append((args, kwargs)))
        agvn_sdl3.install(self.jnius)
        self.addCleanup(agvn_sdl3.original.clear)

    def test_only_sdls_and_renpys_own_classes_have_other_names(self):
        for name in ("org.renpy.android.PythonSDLActivity", "org.libsdl.app.SDLActivity", "android.os.Build",
                     "org.renpy.iap.Store", "java.util.Locale"):
            self.jnius.autoclass(name, include_private=False)
        self.assertEqual(["org.renpy.sdl3.PythonSDLActivity", "org.libsd3.app.SDLActivity", "android.os.Build",
                          "org.renpy.iap.Store", "java.util.Locale"], [args[0] for args, _ in self.asked])
        self.assertEqual({"include_private": False}, self.asked[0][1])

    def test_sdls_names_fit_in_the_library_in_the_place_of_the_others(self):
        known, here = agvn_sdl3.NAMES[0]
        self.assertEqual(len(known), len(here))

    def test_renpys_backup_can_name_it(self):
        """renpy/__init__.py pickles what its modules hold: a function inside a function would stop the game there."""

        self.assertIs(self.jnius.autoclass, pickle.loads(pickle.dumps(self.jnius.autoclass, 2)))


class OnStart(unittest.TestCase):
    def ask(self, **env):
        with tempfile.TemporaryDirectory() as tmp:
            for name in ("main.py", "agvn_sdl3.py"):
                shutil.copy(os.path.join(RENPY_DIR, name), tmp)
            os.makedirs(os.path.join(tmp, "jnius"))
            for name, text in (("renpy.py", FAKE_RENPY), ("jnius/__init__.py", "from .reflect import *\n"),
                               ("jnius/reflect.py", "def autoclass(name, include_private=True):\n    return name\n")):
                with open(os.path.join(tmp, name), "w") as f:
                    f.write(text)
            report = os.path.join(tmp, "report.json")
            subprocess.run([sys.executable, os.path.join(tmp, "main.py")], env=dict(os.environ, TEST_REPORT=report, **env),
                           check=True, timeout=30, cwd=tmp, stdout=subprocess.DEVNULL)
            with open(report) as f:
                return json.load(f)

    def test_on_renpy_8_6_only(self):
        android, sdl = "org.renpy.android.PythonSDLActivity", "org.libsdl.app.SDLActivity"
        others = ["android.os.Build", "com.winlator.cmod.agvn.AgvnRenpyVoice"]
        self.assertEqual([android, sdl] + others + [android], self.ask())
        here = "org.renpy.sdl3.PythonSDLActivity"
        self.assertEqual([here, "org.libsd3.app.SDLActivity"] + others + [here], self.ask(AGVN_RENPY_SDL3="1"))


if __name__ == "__main__":
    unittest.main()
