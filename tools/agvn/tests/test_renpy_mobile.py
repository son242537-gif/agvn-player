"""Tests for app/src/main/renpy/agvn_mobile.py: Ren'Py waits for the app to be in front instead of closing, empties its
image cache when Android says the phone is short of memory, and tells the app how fast it draws what moves.

Run: python -m unittest discover -s tools/agvn/tests
"""
import os
import sys
import types
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
RENPY_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(HERE))), "app", "src", "main", "renpy")
sys.path.insert(0, RENPY_DIR)
import agvn_mobile  # noqa: E402


class WaitForFocus(unittest.TestCase):
    def test_in_front_already(self):
        lines = []
        self.assertEqual(agvn_mobile.wait_for_focus(lambda: True, lines.append, sleep=self.fail), 0.0)
        self.assertEqual(lines, [])

    def test_waits_as_long_as_it_takes(self):
        lines, slept = [], []
        answers = iter([False] * 400 + [True])  # 100 s behind another app
        waited = agvn_mobile.wait_for_focus(lambda: next(answers), lines.append, sleep=slept.append)
        self.assertEqual(len(slept), 400)
        self.assertAlmostEqual(waited, 100.0)
        self.assertEqual(len(lines), 2, "said once as the wait starts, once as it ends")
        self.assertIn("waiting, not closing", lines[0])
        self.assertIn("100.0 s", lines[1])


class LowMemory(unittest.TestCase):
    LOW = 0x103

    def test_the_cache_is_emptied_once_in_thirty_seconds(self):
        cleared, lines, last = [], [], [0.0]

        def free(event, now):
            return agvn_mobile.free_on_low_memory(event, self.LOW, lambda: cleared.append(now), now, lines.append, last)

        self.assertFalse(free(0x300, 1000.0), "a key press is not low memory")
        self.assertTrue(free(self.LOW, 1000.0))
        self.assertFalse(free(self.LOW, 1010.0), "Android repeats it: not emptied again at once")
        self.assertTrue(free(self.LOW, 1031.0))
        self.assertEqual(cleared, [1000.0, 1031.0])
        self.assertEqual(len(lines), 2)

    def test_a_pygame_without_the_event(self):
        self.assertFalse(agvn_mobile.free_on_low_memory(None, None, self.fail, 1000.0, self.fail, [0.0]))


class FramesASecond(unittest.TestCase):
    """measure() around a stand-in for Interface.draw_screen, on a clock of its own."""

    def setUp(self):
        self.now, self.said = [100.0], []
        test = self

        class Interface:
            def draw_screen(self, root_widget, fullscreen_video, draw):
                test.now[0] += draw
                return "renpy's answer"

        agvn_mobile.measure(Interface, self.said.append, lambda: self.now[0])
        self.interface = Interface()

    def play(self, seconds, draw, wait, root="scene"):
        end = self.now[0] + seconds
        while self.now[0] < end:
            self.assertEqual(self.interface.draw_screen(root, False, draw), "renpy's answer")
            self.now[0] += wait

    def test_a_scene_that_moves(self):
        self.play(10, 0.015, 0.0017)  # the phone keeps up
        self.assertEqual(set(self.said), {60})
        self.said.clear()
        self.play(10, 0.1, 0.01)
        self.assertEqual(self.said[-1], 9)

    def test_a_picture_that_waits_a_clock_a_movie(self):
        self.play(20, 0.03, 3600)
        self.play(20, 0.03, 0.97)  # a clock that ticks once a second
        self.play(20, 0.01, 0.056)  # a movie of 15 frames a second
        self.assertEqual(self.said, [])

    def test_text_skipped_draws_each_line_once(self):
        for line in range(100):
            self.play(0.1, 0.2, 0.01, root=line)
        self.assertEqual(self.said, [])

    def test_a_short_move_after_a_long_wait_says_nothing_old(self):
        self.play(1.5, 0.1, 0.01)
        self.now[0] += 60
        self.play(1.0, 0.1, 0.01)
        self.assertEqual(self.said, [])

    def test_a_failure_never_reaches_the_game(self):
        def broken(fps):
            raise RuntimeError("no such class")

        class Interface:
            def draw_screen(self, root_widget, fullscreen_video, draw):
                return "renpy's answer"

        agvn_mobile.measure(Interface, broken, lambda: self.now[0])
        self.interface = Interface()
        for _ in range(100):
            self.now[0] += 0.1
            self.assertEqual(self.interface.draw_screen("scene", False, True), "renpy's answer")


class Install(unittest.TestCase):
    """install() on a stand-in for renpy.display.core, with Ren'Py's own and pyjnius's modules faked."""

    def setUp(self):
        self.saved = {name: sys.modules.get(name) for name in ("renpy", "jnius")}
        self.log, self.cleared, self.suspended = [], [], []
        renpy = types.ModuleType("renpy")
        renpy.display = types.SimpleNamespace(
            log=types.SimpleNamespace(write=lambda fmt, *args: self.log.append(fmt % args)),
            im=types.SimpleNamespace(cache=types.SimpleNamespace(clear=lambda: self.cleared.append(1))))
        self.activity = types.SimpleNamespace(mHasFocus=True)
        jnius = types.ModuleType("jnius")
        jnius.autoclass = lambda name: self.activity
        sys.modules["renpy"], sys.modules["jnius"] = renpy, jnius
        test = self

        class Interface:
            def check_android_start(self):
                raise SystemExit("Ren'Py's own: closes the game")

            def check_suspend(self, ev):
                test.suspended.append(ev.type)
                return "renpy's answer"

        self.core = types.SimpleNamespace(Interface=Interface, pygame=types.SimpleNamespace(APP_LOWMEMORY=0x103))
        agvn_mobile.last_freed[0] = 0.0
        agvn_mobile.install(self.core)

    def tearDown(self):
        for name, module in self.saved.items():
            if module is None:
                sys.modules.pop(name, None)
            else:
                sys.modules[name] = module

    def test_the_first_screen_does_not_close_the_game(self):
        self.core.Interface().check_android_start()  # in front: goes on, nothing said
        self.assertEqual(self.log, [])

    def test_low_memory_empties_the_cache_and_renpy_still_sees_the_event(self):
        interface = self.core.Interface()
        self.assertEqual(interface.check_suspend(types.SimpleNamespace(type=0x103)), "renpy's answer")
        self.assertEqual(interface.check_suspend(types.SimpleNamespace(type=0x102)), "renpy's answer")
        self.assertEqual(self.cleared, [1])
        self.assertEqual(self.suspended, [0x103, 0x102])
        self.assertIn("image cache emptied", self.log[0])


if __name__ == "__main__":
    unittest.main()
