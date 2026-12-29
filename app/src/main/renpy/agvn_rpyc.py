# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# A game's compiled scripts from an older Ren'Py are used as they are (GVNVH18 Player changes its Ren'Py for this:
# docs/agvn/hoc-tu-app-khac.md, A6). main.py puts install() on renpy.script as Ren'Py imports it.
#
# Ren'Py keeps, in the last 16 bytes of a .rpyc, the MD5 of the .rpy it was made from, and compiles the .rpy again
# when the .rpy on disk has another. Since 8.4 the MD5 is taken over the .rpy and a mark ("_2025-07-06"), to make
# 8.4 compile again what an older Ren'Py compiled. So a game made with Ren'Py 6.99 to 8.3 that comes with its .rpy
# files is compiled whole the first time it starts: minutes on a phone, and memory a weak phone does not have. A game
# whose scripts are packed in an archive is never compiled again: Ren'Py runs its old .rpyc as they are.
#
# Here a .rpyc on disk is used when its MD5 is its .rpy's as an older Ren'Py took it. A .rpy that was changed since
# (a translation or a mod copied over it) has another MD5 and is compiled, as before. A .rpyc that does not load is
# compiled from its .rpy by Ren'Py itself.
#
# How each Ren'Py took the MD5 (renpy/script.py at its release tags, read 01/12/2026):
#   6.99 to 8.3.7 and 7.8.7   md5(rpy)
#   8.4 before its release    md5(rpy + "_2025-06-10"), then md5(rpy + "_2025-06-16")
#   8.4.0 to 8.5.3            md5(rpy + "_2025-07-06")
#   8.6.2                     md5(rpy + "_2026-08-05") (from its SDK, 29/12/2026); it runs what 8.3 and 8.5 compiled
# Ren'Py 6.18 and older read the .rpy as text first (line ends as "\n"); their games are compiled again as before.

import hashlib
import os

# The marks older versions put after the .rpy, the most common first.
OLDER = (b"", b"_2025-07-06", b"_2025-06-16", b"_2025-06-10")
MD5_SIZE = 16
said = [False]


def older_mark(rpy, kept, current, older=OLDER):
    """
    The mark an older Ren'Py took the MD5 of the script `rpy` (bytes) with, when `kept`, the MD5 at the end of its
    .rpyc, is that one. None when the .rpyc is this Ren'Py's own, or was made from another .rpy.
    """

    if hashlib.md5(rpy + current).digest() == kept:
        return None

    for mark in older:
        if mark != current and hashlib.md5(rpy + mark).digest() == kept:
            return mark

    return None


def mark_on_disk(directory, fn, compiled, source_extensions, current):
    """
    The older mark for the script `fn` in `directory`, as Script.load_appropriate_file names it; None when Ren'Py
    should decide by itself (a script in an archive, no .rpyc, no .rpy or two of them, or files that cannot be read).
    """

    if directory is None:
        return None

    rpyc = directory + "/" + fn + compiled
    sources = [directory + "/" + fn + i for i in source_extensions]
    sources = [i for i in sources if os.path.exists(i)]

    if len(sources) != 1 or not os.path.exists(rpyc) or os.path.getsize(rpyc) < MD5_SIZE:
        return None

    with open(rpyc, "rb") as f:
        f.seek(-MD5_SIZE, 2)
        kept = f.read(MD5_SIZE)

    with open(sources[0], "rb") as f:
        return older_mark(f.read(), kept, current)


def install(script, write=print):
    """Puts the check around Script.load_appropriate_file of the module `script` (renpy.script)."""

    original = script.Script.load_appropriate_file
    current = script.RPYC_MAGIC

    def load_appropriate_file(self, compiled, source_extensions, dir, fn, initcode):  # noqa: A002 (Ren'Py's name)
        try:
            mark = mark_on_disk(dir, fn, compiled, source_extensions, current)
        except Exception:
            mark = None

        if mark is None:
            return original(self, compiled, source_extensions, dir, fn, initcode)

        if not said[0]:
            said[0] = True
            write("AGVN: scripts compiled by an older Ren'Py are used as they are (the first: " + fn + compiled + ")")

        # Ren'Py compares the .rpyc with the MD5 it takes itself, with this mark
        script.RPYC_MAGIC = mark

        try:
            return original(self, compiled, source_extensions, dir, fn, initcode)
        finally:
            script.RPYC_MAGIC = current

    script.Script.load_appropriate_file = load_appropriate_file


def hook(hooks):
    """Adds install() to what main.py's ModuleHooks runs on renpy.script, after a hook that is there already."""

    before = hooks.get("renpy.script")

    def both(module):
        if before is not None:
            before(module)
        install(module)

    hooks["renpy.script"] = both
