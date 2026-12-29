# -*- coding: utf-8 -*-
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# What AGVN Player's start file does for a Ren'Py 6 or 7 game before Ren'Py 7.8.7 runs (main.py beside this file,
# which librenpython7.so starts as ANDROID_PRIVATE/main.py). The same as for Ren'Py 8 (app/src/main/renpy/main.py),
# in Python 2.7:
#   - AGVN_RENPY_BASEDIR, AGVN_RENPY_NAME: the game's folder and launcher name; Ren'Py finds game/ from them, as
#     "renpy.py <folder>" does on a PC.
#   - AGVN_RENPY_QUIT_FILE: the app creates this file for "Thoat game"; the game then quits as when its window is
#     closed on a PC.
#   - AGVN_RENPY_STRETCH: "1" for "Toan man hinh cho moi game": config.adjust_view_size, unless the game sets it.
#   - Ren'Py waits for the app to be in front instead of closing, and empties its image cache when Android says
#     memory is short (agvn_mobile.py, the file Ren'Py 8 gets too): Ren'Py 7.8.7 has the same two spots.
#   - AGVN_RENPY_READING, AGVN_RENPY_LANGUAGE: text size, font, reading aloud from the app's menu, and a new game's
#     language (agvn_reading.py, the file Ren'Py 8 gets too).
#   - AGVN_RENPY_LIVE2D_MISSING: what a Live2D game says instead of closing with no word (agvn_live2d.py).
#   - AGVN_RENPY_RESET_VOLUME: the sound levels the game keeps go into log.txt at each start, and back to full when
#     the app asks (agvn_volume.py, the file Ren'Py 8 gets too).
# Ren'Py 7 compares a script with its compiled file by the plain MD5 every Ren'Py 6.99 to 7.8 used, so a game's
# .rpyc files are used as they are without help.
# Written in what Python 2.7 and Python 3 both read: the test (tools/agvn/tests/test_renpy7_start.py) runs it on the
# build machine's Python 3, and checks that nothing in it is Python 3 only.

from __future__ import print_function

import os
import sys
import threading
import time


def game_argv(environ):
    """sys.argv for the game in AGVN_RENPY_BASEDIR; None when the app gave no folder."""

    basedir = environ.get("AGVN_RENPY_BASEDIR")

    if not basedir:
        return None

    return [os.path.join(basedir, environ.get("AGVN_RENPY_NAME") or "main") + ".py", basedir]


def post_quit(path, modules):
    """Asks the game to quit when the quit file is there. True when it asked."""

    if not os.path.exists(path):
        return False

    pygame = modules.get("pygame_sdl2")
    pygame.event.post(pygame.event.Event(pygame.QUIT))
    os.unlink(path)
    return True


def watch_quit(path):
    while True:
        time.sleep(0.25)

        try:
            post_quit(path, sys.modules)
        except Exception as e:
            # Ren'Py not started yet: try again a little later
            print("AGVN: quit request waits: %s" % (e,))
            time.sleep(2)


def whole_screen(width, height):
    return width, height


def stretch(modules):
    """
    Sets config.adjust_view_size once Ren'Py's config is there and the game has not set it; the name goes into the
    list Ren'Py's backup of its modules leaves out, as a function of this file cannot be pickled. True when the
    setting is in place (ours or the game's), or this Ren'Py keeps no such list.
    """

    config = modules.get("renpy.config")
    blacklist = getattr(modules.get("renpy"), "name_blacklist", None)

    if config is None or not hasattr(config, "adjust_view_size"):
        return False

    if not isinstance(blacklist, set):
        return True

    if config.adjust_view_size is None:
        blacklist.add("renpy.config.adjust_view_size")
        config.adjust_view_size = whole_screen

    return True


def old_formatter(modules, string_module):
    """
    Gives renpy.substitutions its Formatter class back: Ren'Py up to 7.4 had it, 7.8.7 has only the formatter
    object, and a game or its translation that patches the class (get_field, convert_field) stopped as it started
    with "'module' object has no attribute 'Formatter'" (The Secret of the House, Ren'Py 7.4.11, 18/12/2026).
    The class is string.Formatter's own child and nothing of Ren'Py 7.8.7 calls it: the game starts, and what its
    patch changed in how text is filled in is not there. True once the name is in place (or was there already).
    """

    subs = modules.get("renpy.substitutions")
    renpy = modules.get("renpy")

    if subs is None or not hasattr(subs, "substitute"):
        return False

    if hasattr(subs, "Formatter"):
        return True

    class Formatter(string_module.Formatter):
        pass

    blacklist = getattr(renpy, "name_blacklist", None)

    if isinstance(blacklist, set):
        blacklist.add("renpy.substitutions.Formatter")

    subs.Formatter = Formatter
    print("AGVN: renpy.substitutions.Formatter put back for an older game's patch")
    return True


def keep_old_names():
    import string

    while not old_formatter(sys.modules, string):
        time.sleep(0.02)


def stretch_to_screen():
    while True:
        time.sleep(1.0 if stretch(sys.modules) else 0.05)


def patch_once(modules, done, install):
    """Runs install on renpy.display.core as soon as it is imported whole. True once it has run."""

    if done:
        return True

    core = modules.get("renpy.display.core")

    if core is None or not hasattr(core, "Interface"):
        return False

    install(core)
    return True


def patch_when_imported(install):
    done = False

    while not done:
        try:
            done = patch_once(sys.modules, done, install)
        except Exception as e:
            print("AGVN: mobile: %s" % (e,))
            return

        time.sleep(0.05)


class WhenImported(object):
    """
    Runs a function on a module of Ren'Py's (hooks: by the module's name) once it is imported, before Ren'Py goes on. A
    thread that looks for the module, as above, can come too late: Ren'Py backs up its modules right after it imported
    them, and a reload brings them back as they were then. Whatever goes wrong here, Ren'Py goes on as it is.
    """

    def __init__(self, hooks):
        self.hooks = hooks

    def find_module(self, name, path=None):
        return self if name in self.hooks else None

    def load_module(self, name):
        hook = self.hooks.pop(name)  # so the import below is Python's own
        __import__(name)
        module = sys.modules[name]

        try:
            hook(module)
        except Exception as e:
            print("AGVN: %s: %s" % (name, e))

        return module


def import_hooks():
    hooks = {}

    try:
        import agvn_live2d
        hooks["renpy.gl2.live2d"] = agvn_live2d.install
        import agvn_volume
        hooks["renpy.persistent"] = agvn_volume.install
        import agvn_reading
        hooks["renpy.character"] = agvn_reading.hear
    except Exception as e:
        print("AGVN: Live2D, sound levels, sentences: %s" % (e,))

    return hooks


def background(target, name, args=()):
    thread = threading.Thread(target=target, name=name, args=args)
    thread.daemon = True
    thread.start()
    return thread


def begin(environ=os.environ):
    """Before Ren'Py: the game's argv, and the threads that serve the app's settings."""

    argv = game_argv(environ)

    if argv:
        sys.argv = argv

    try:
        import agvn_mobile
        background(patch_when_imported, "agvn-mobile", (agvn_mobile.install,))
    except Exception as e:
        print("AGVN: mobile: %s" % (e,))

    try:
        import agvn_reading
        agvn_reading.begin(environ)
    except Exception as e:
        print("AGVN: text and voice: %s" % (e,))

    sys.meta_path.insert(0, WhenImported(import_hooks()))
    background(keep_old_names, "agvn-old-names")

    if environ.get("AGVN_RENPY_STRETCH") == "1":
        background(stretch_to_screen, "agvn-stretch")

    if environ.get("AGVN_RENPY_QUIT_FILE"):
        background(watch_quit, "agvn-quit", (environ["AGVN_RENPY_QUIT_FILE"],))
