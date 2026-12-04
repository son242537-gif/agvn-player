# -*- coding: utf-8 -*-
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# AGVN Player's start file for Ren'Py 6 and 7 games: librenpython7.so (Ren'Py 7.8.7, Python 2.7) runs
# ANDROID_PRIVATE/main.py. agvn7.py sets the game up; then Ren'Py's renpy.py runs unchanged, in this module, so its
# path functions are the ones Ren'Py calls.

import os

try:
    import agvn7
    agvn7.begin()
except Exception as e:
    print("AGVN: start: %s" % (e,))

renpy_py = os.path.join(os.path.dirname(os.path.abspath(__file__)), "renpy.py")

with open(renpy_py, "rb") as f:
    code = compile(f.read(), renpy_py, "exec")

exec(code)
