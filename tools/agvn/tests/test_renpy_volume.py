#!/usr/bin/env python3
"""app/src/main/renpy/agvn_volume.py: a Ren'Py game's sound levels logged and put back to full on request.
Copyright (c) 2026 agvn.io - MIT License."""
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..", "app", "src", "main", "renpy"))
import agvn_volume  # noqa: E402


class Prefs:
    def __init__(self, volumes, mute):
        self.volumes = volumes
        self.mute = mute


class Persistent:
    def __init__(self, prefs):
        self._preferences = prefs


class Module:
    pass


class VolumeTest(unittest.TestCase):
    def setUp(self):
        os.environ.pop("AGVN_RENPY_RESET_VOLUME", None)

    def install(self, persistent):
        module = Module()
        module.init = lambda: persistent
        agvn_volume.install(module)
        agvn_volume.install(module)  # twice: still one wrapper
        self.assertIs(module.init, agvn_volume.init)
        return module

    def test_the_levels_are_told_and_kept(self):
        prefs = Prefs({"main": 1.0, "music": 0.0, "sfx": 0.5}, {"sfx": True, "music": False})
        self.assertEqual("main=1.00 music=0.00 sfx=0.50 (muted: sfx)", agvn_volume.levels(prefs))
        module = self.install(Persistent(prefs))
        module.init()
        self.assertEqual(0.0, prefs.volumes["music"], "nothing changes unless asked")

    def test_a_reset_puts_every_level_back_to_full(self):
        prefs = Prefs({"main": 0.0, "music": 0.2, "voice": 1.0}, {"main": True, "sfx": False})
        os.environ["AGVN_RENPY_RESET_VOLUME"] = "1"
        module = self.install(Persistent(prefs))
        module.init()
        self.assertEqual({"main": 1.0, "music": 1.0, "voice": 1.0}, prefs.volumes)
        self.assertEqual({"main": False, "sfx": False}, prefs.mute)
        self.assertFalse(agvn_volume.reset(prefs), "already full")

    def test_a_persistent_without_preferences_goes_on(self):
        module = self.install(Persistent(None))
        os.environ["AGVN_RENPY_RESET_VOLUME"] = "1"
        self.assertIsNotNone(module.init())
        self.assertEqual("(none)", agvn_volume.levels(Prefs(None, None)))


if __name__ == "__main__":
    unittest.main()
