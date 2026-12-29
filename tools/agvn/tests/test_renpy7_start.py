"""Tests for app/src/main/renpy7/agvn7.py, the start of a Ren'Py 6/7 game on Ren'Py 7.8.7 (Python 2.7), and that the
files Python 2.7 will read hold nothing only Python 3 has.

Run: python -m unittest discover -s tools/agvn/tests
"""
import ast
import os
import sys
import tempfile
import types
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
MAIN = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(HERE))), "app", "src", "main")
RENPY7 = os.path.join(MAIN, "renpy7")
sys.path.insert(0, RENPY7)
import agvn7  # noqa: E402

# The files librenpython7.so's Python 2.7 reads: the two start files, and those shared with Ren'Py 8
PYTHON2_FILES = [os.path.join(RENPY7, "main.py"), os.path.join(RENPY7, "agvn7.py"),
                 os.path.join(MAIN, "renpy", "agvn_mobile.py"), os.path.join(MAIN, "renpy", "agvn_reading.py"),
                 os.path.join(MAIN, "renpy", "agvn_language.py")]


class Python2Reads(unittest.TestCase):
    def test_nothing_python_3_only(self):
        for path in PYTHON2_FILES:
            with open(path, "rb") as f:
                raw = f.read()
            if any(b > 127 for b in bytearray(raw)):
                self.assertIn(b"coding: utf-8", raw.split(b"\n", 2)[0] + raw.split(b"\n", 2)[1], path)
            tree = ast.parse(raw.decode("utf-8"), path)
            for node in ast.walk(tree):
                name = type(node).__name__
                self.assertNotIn(name, ("JoinedStr", "AnnAssign", "Nonlocal", "YieldFrom", "AsyncFunctionDef",
                                        "Await", "NamedExpr", "MatMult", "Starred", "Match", "TryStar"),
                                 "%s line %s" % (path, getattr(node, "lineno", "?")))
                if isinstance(node, (ast.FunctionDef, ast.Lambda)):
                    args = node.args
                    self.assertFalse(args.kwonlyargs or getattr(args, "posonlyargs", None), path)
                    self.assertFalse(any(a.annotation for a in args.args), path)
                if isinstance(node, ast.FunctionDef):
                    self.assertIsNone(node.returns, path)
                if isinstance(node, ast.Call) and getattr(node.func, "id", "") == "print":
                    # Python 2's print statement prints one bracketed value as it is; more would print a tuple
                    self.assertTrue(len(node.args) == 1 and not node.keywords or "agvn_mobile" in path,
                                    "%s line %s" % (path, node.lineno))
                if isinstance(node, ast.Call) and getattr(node.func, "id", "") == "super":
                    self.assertTrue(node.args, path)


class Start(unittest.TestCase):
    def test_the_games_folder_becomes_argv(self):
        self.assertIsNone(agvn7.game_argv({}))
        self.assertEqual(agvn7.game_argv({"AGVN_RENPY_BASEDIR": "/sd/Game", "AGVN_RENPY_NAME": "MyGame"}),
                         [os.path.join("/sd/Game", "MyGame.py"), "/sd/Game"])
        self.assertEqual(agvn7.game_argv({"AGVN_RENPY_BASEDIR": "/sd/Game"}),
                         [os.path.join("/sd/Game", "main.py"), "/sd/Game"])

    def test_the_quit_file_asks_the_game_once(self):
        posted = []
        pygame = types.SimpleNamespace(QUIT=12, event=types.SimpleNamespace(
            Event=lambda kind: ("event", kind), post=posted.append))
        path = os.path.join(tempfile.mkdtemp(), "quit")
        self.assertFalse(agvn7.post_quit(path, {"pygame_sdl2": pygame}))
        open(path, "w").close()
        self.assertTrue(agvn7.post_quit(path, {"pygame_sdl2": pygame}))
        self.assertEqual(posted, [("event", 12)])
        self.assertFalse(os.path.exists(path), "asked once")
        open(path, "w").close()
        with self.assertRaises(AttributeError):  # Ren'Py not up yet: the watcher tries again, the file stays
            agvn7.post_quit(path, {})
        self.assertTrue(os.path.exists(path))

    def test_the_whole_screen_unless_the_game_chose(self):
        renpy = types.SimpleNamespace(name_blacklist=set())
        config = types.SimpleNamespace(adjust_view_size=None)
        self.assertFalse(agvn7.stretch({}), "Ren'Py's config is not there yet")
        self.assertTrue(agvn7.stretch({"renpy": renpy, "renpy.config": config}))
        self.assertEqual(config.adjust_view_size(1280, 720), (1280, 720))
        self.assertIn("renpy.config.adjust_view_size", renpy.name_blacklist)
        own = lambda w, h: (w // 2, h)  # noqa: E731
        config = types.SimpleNamespace(adjust_view_size=own)
        self.assertTrue(agvn7.stretch({"renpy": renpy, "renpy.config": config}))
        self.assertIs(config.adjust_view_size, own, "the game's own setting stays")
        config = types.SimpleNamespace(adjust_view_size=None)
        self.assertTrue(agvn7.stretch({"renpy": types.SimpleNamespace(), "renpy.config": config}))
        self.assertIsNone(config.adjust_view_size, "a Ren'Py whose backup this does not know is left alone")

    def test_the_formatter_class_older_games_patch_is_back(self):
        import string
        self.assertFalse(agvn7.old_formatter({}, string), "Ren'Py's substitutions are not imported yet")
        half = types.SimpleNamespace()
        self.assertFalse(agvn7.old_formatter({"renpy.substitutions": half}, string), "imported, not whole yet")
        renpy = types.SimpleNamespace(name_blacklist=set())
        subs = types.SimpleNamespace(substitute=lambda s: s, formatter=string.Formatter())
        self.assertTrue(agvn7.old_formatter({"renpy": renpy, "renpy.substitutions": subs}, string))
        self.assertTrue(issubclass(subs.Formatter, string.Formatter))
        self.assertIn("renpy.substitutions.Formatter", renpy.name_blacklist, "Ren'Py's backup leaves it out")
        # what the game's translation patch did at its start: no AttributeError now
        subs.Formatter.get_field = lambda self, name, args, kwargs: ("x", name)
        mine = subs.Formatter
        self.assertTrue(agvn7.old_formatter({"renpy": renpy, "renpy.substitutions": subs}, string))
        self.assertIs(subs.Formatter, mine, "put back once")
        own = types.SimpleNamespace(substitute=lambda s: s, Formatter=dict)
        self.assertTrue(agvn7.old_formatter({"renpy.substitutions": own}, string))
        self.assertIs(own.Formatter, dict, "an engine that has the class keeps its own")

    def test_the_interface_is_patched_once_it_is_imported(self):
        installed = []
        self.assertFalse(agvn7.patch_once({}, False, installed.append))
        half = types.SimpleNamespace()
        self.assertFalse(agvn7.patch_once({"renpy.display.core": half}, False, installed.append), "still importing")
        core = types.SimpleNamespace(Interface=object)
        self.assertTrue(agvn7.patch_once({"renpy.display.core": core}, False, installed.append))
        self.assertTrue(agvn7.patch_once({"renpy.display.core": core}, True, installed.append))
        self.assertEqual(installed, [core])


if __name__ == "__main__":
    unittest.main()
