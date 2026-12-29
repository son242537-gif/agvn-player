# -*- coding: utf-8 -*-
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# A Live2D game on Ren'Py 7.8.7, whose Android build has no Live2D Cubism Core (check_live2d in Ren'Py 8's main.py is
# for the same). Ren'Py's live2dmodel.load() says that the library is missing only once; from its second call on it
# says True, and the next Live2D model calls a function never loaded: the game closes at once, with no traceback. Seen
# on Ren'Py 7.8.7's own PC build on 29/12/2026, with has_live2d() and then a model, and with two models. Here the first
# answer stays: has_live2d() says False, and a game that makes a Live2D model anyway stops on Ren'Py's error screen,
# which says why in the app's language (AGVN_RENPY_LIVE2D_MISSING).
# agvn7.py puts install() on renpy.gl2.live2d as Ren'Py imports it, before Ren'Py's backup of its modules: the backup
# pickles load() by its name, so a reload keeps it.

import os

MISSING = os.environ.get("AGVN_RENPY_LIVE2D_MISSING") or "Could not load Live2D."

if isinstance(MISSING, bytes):  # Python 2.7, whose Ren'Py shows an error's text only when it is unicode
    MISSING = MISSING.decode("utf-8", "replace")

original = []
answers = []


def load(dll):
    """renpy.gl2.live2dmodel.load(), asked once."""

    if not answers:
        answers.append(False)  # it can raise too, for a library of an older Live2D
        answers[0] = bool(original[0](dll))

    if not answers[0]:
        raise Exception(MISSING)

    return True


def install(live2d):
    """live2d: renpy.gl2.live2d, just imported."""

    model = getattr(live2d, "live2dmodel", None)

    if model is None or model.load is load:
        return  # not built in: Ren'Py says so itself

    original[:] = [model.load]
    model.load = load
