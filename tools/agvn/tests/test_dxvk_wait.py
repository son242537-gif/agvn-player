"""Tests for the bytes agvn/AgvnDxvkKeyedMutex.java changes: each is where the app's own DXVK 2.3.1 has it, once.

A DXVK package made anew would leave a movie of an Unreal game with stripes, and no other test would notice.
Run: python -m unittest discover -s tools/agvn/tests
"""
import importlib.util
import os
import subprocess
import unittest

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))


def load():
    path = os.path.join(REPO, "scripts", "agvn", "dxvk", "shared-texture-test.py")
    spec = importlib.util.spec_from_file_location("shared_texture_test", path)
    script = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(script)
    return script


class DxvkWait(unittest.TestCase):
    def test_every_place_is_in_the_dll_once(self):
        script = load()
        table = script.places()
        self.assertEqual([2, 2], [len(build) for build in table])
        dlls = []
        for build in script.BUILDS:
            try:
                dlls.append(script.dll(build, "d3d11.dll"))
            except (OSError, subprocess.CalledProcessError):
                self.skipTest("no tar here that reads zstd")
        for i, dll in enumerate(dlls):
            self.assertEqual(b"MZ", dll[:2])
            for n, build in enumerate([[script.NAME]] + table):
                for made, new in build:
                    self.assertEqual(len(made), len(new))
                    self.assertEqual(made[0], new[0])  # AgvnDxvkKeyedMutex.only looks for the first byte
                    self.assertEqual(1 if n in (0, i + 1) else 0, dll.count(made), made.hex())
                    self.assertEqual(0, dll.count(new), new.hex())
            changed = script.changed(dll, [script.NAME] + table[i])
            self.assertEqual(len(dll), len(changed))
            self.assertLess(sum(a != b for a, b in zip(dll, changed)), 16)


if __name__ == "__main__":
    unittest.main()
