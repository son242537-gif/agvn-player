# -*- coding: utf-8 -*-
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# The game's sound levels as Ren'Py keeps them in its persistent data (_preferences.volumes and .mute, per mixer:
# main, music, sfx, voice and the game's own). A player of Champion Of Realms (Ren'Py 8.5.3, "Chạy nhẹ", nubia
# NX769J, 09/12/2026) dragged the music slider and lost every sound, at that start and at every one after: the
# levels are kept with the game. main.py (agvn7.py for Ren'Py 7, so this is written in what Python 2.7 reads too) puts
# install() on renpy.persistent as Ren'Py imports it:
#   - every start writes the levels to log.txt, so a log the player sends says whether one is 0 or muted;
#   - with AGVN_RENPY_RESET_VOLUME=1 ("Tự sửa lỗi": "Đặt lại âm lượng của game") every level goes back to full and
#     nothing stays muted, as a new game has them; Ren'Py saves that with the persistent data as it always does.
# Only module-level functions are put on renpy.persistent: Ren'Py's backup of its modules pickles them by name.

import os

original = []


def levels(prefs):
    """'main=1.00 music=0.00 (muted: sfx)' for the log."""
    volumes = getattr(prefs, "volumes", None) or {}
    mute = getattr(prefs, "mute", None) or {}
    text = " ".join("%s=%.2f" % (k, volumes[k]) for k in sorted(volumes))
    muted = sorted(k for k in mute if mute[k])
    return (text or "(none)") + (" (muted: %s)" % ", ".join(muted) if muted else "")


def reset(prefs):
    """Every level full, nothing muted. True when something changed."""
    changed = False
    volumes = getattr(prefs, "volumes", None)
    mute = getattr(prefs, "mute", None)
    if isinstance(volumes, dict):
        for k in list(volumes):
            if volumes[k] != 1.0:
                volumes[k] = 1.0
                changed = True
    if isinstance(mute, dict):
        for k in list(mute):
            if mute[k]:
                mute[k] = False
                changed = True
    return changed


def write(text):
    print(text)
    try:
        import renpy
        renpy.display.log.write("%s", text)
    except Exception:
        pass


def init():
    """renpy.persistent.init, then the levels told (and reset when asked)."""
    persistent = original[0]()
    try:
        prefs = getattr(persistent, "_preferences", None)
        if prefs is not None:
            write("AGVN: sound levels kept by the game: " + levels(prefs))
            if os.environ.get("AGVN_RENPY_RESET_VOLUME") == "1":
                changed = reset(prefs)
                write("AGVN: sound levels reset to full, nothing muted" + ("" if changed else " (they were already)"))
    except Exception as e:
        print("AGVN: sound levels: %s" % (e,))
    return persistent


def install(module):
    """module: renpy.persistent, just imported."""
    if getattr(module, "init", None) is init:
        return
    original[:] = [module.init]
    module.init = init
