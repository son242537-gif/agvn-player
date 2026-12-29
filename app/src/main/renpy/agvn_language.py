# -*- coding: utf-8 -*-
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# A game that runs for the first time starts in the app's language (AGVN_RENPY_LANGUAGE) when it has that translation.
# Ren'Py can do so itself by the phone's language, but config.enable_language_autodetect is off in almost every game,
# and many Vietnamese phones are kept in English. The same two spots of Ren'Py are used, once per game: Ren'Py asks for
# the language only while the game has no persistent data, so a game that ran before keeps the language it has, and the
# player's own choice later stays. agvn_reading.py puts it on, for Ren'Py 8 and 7 (Python 2.7 reads this file too).

import os

# The names games give their translations (game/tl/<name>), by the app's language: small letters and digits only.
LANGUAGES = {
    "vi": ("vietnamese", "vietnam", "viet", "vi", "vn", "tiengviet"),
    "en": ("english", "en", "eng"),
    "th": ("thai", "th"),
    "in": ("indonesian", "indonesia", "bahasaindonesia", "bahasa", "id"),
    "tl": ("filipino", "tagalog", "fil", "tl"),
    "zh": ("simplifiedchinese", "chinesesimplified", "schinese", "chs", "zhcn", "chinese", "zh", "cn"),
}

original = []


def translation(code, known):
    """The name of the game's translation into the app's language, among those it has; None without one."""

    names = dict(("".join(c for c in name.lower() if c.isalnum()), name) for name in known)

    for name in LANGUAGES.get(code, ()):
        if name in names:
            return names[name]

    return None


def detect_user_locale():
    """
    renpy.translation.detect_user_locale, which Ren'Py calls as a game runs for the first time, once its scripts are
    up. Answers nothing when it set the language itself, or when only the app asked and the game has no such language.
    """

    import renpy
    name = translation(os.environ.get("AGVN_RENPY_LANGUAGE"), renpy.translation.known_languages())

    if name is not None:
        renpy.config.default_language = name
        renpy.display.log.write("%s", "AGVN: the game's first run, in its translation '%s': the app's language" % name)
    elif renpy.config.enable_language_autodetect is True:
        return original[0]()  # the game wants the phone's language

    return None, None


def install(config, module):
    """config, module: renpy.config and renpy.translation. Only a function of this file goes on: see agvn_reading.py."""

    if module.detect_user_locale is not detect_user_locale:
        original[:] = [module.detect_user_locale]
        module.detect_user_locale = detect_user_locale

        if not config.enable_language_autodetect:
            config.enable_language_autodetect = 1  # Ren'Py asks; not True, by which the game's own wish is known
