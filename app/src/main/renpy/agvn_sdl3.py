# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# Ren'Py 8.6 runs on SDL 3, whose Java classes have the names of SDL 2's (org.libsdl.app), which the app has for Ren'Py
# 8.5.3, 7.8.7 and EasyRPG: one app cannot hold two classes of one name. SDL 3's, and Ren'Py's activity on it, are in
# the app under names of the same length (app/agvn-renpy86.gradle, which writes them into the library too). Ren'Py's
# Python code asks for its Java classes by the names it knows, through jnius.autoclass: here it gets the app's.
# main.py puts install() on jnius as Ren'Py imports it.

NAMES = (("org.libsdl.app.", "org.libsd3.app."), ("org.renpy.android.", "org.renpy.sdl3."))
original = []


def autoclass(name, *args, **kwargs):
    # not inside install(): Ren'Py's backup of its modules pickles what they hold by name
    for known, here in NAMES:
        if name.startswith(known):
            name = here + name[len(known):]

    return original[0](name, *args, **kwargs)


def install(jnius):
    original[:] = [jnius.autoclass]
    jnius.autoclass = autoclass
