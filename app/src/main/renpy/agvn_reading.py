# -*- coding: utf-8 -*-
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# What Ren'Py already has for a player who finds a game hard to read (text size, line spacing, font, reading aloud, the
# game's language), worked from the app's menu: "Chữ và giọng đọc" (AgvnReadingPanel). Ren'Py keeps most of it in a
# screen in English that only the keys Shift+A open. Ren'Py 8 (main.py) and Ren'Py 7 (agvn7.py) both have this file, so
# it is written in what Python 2.7 reads too:
#   - AGVN_RENPY_READING: the file the app writes what it wants in, a line each ("size=120"). It is taken within a
#     quarter of a second and done on Ren'Py's own thread, by the actions Ren'Py's screen has. How things are then goes
#     into the same name + ".state", for the app's panel. An empty file only asks.
#   - The same name + "." + one of KEYS, an empty file: that key was tapped on the app's column of keys (AgvnRenpyKeys).
#   - Reading aloud: the app speaks, in a voice of the text's language (AgvnRenpyVoice). Ren'Py's own speaker reads
#     every language with the phone's default voice.
#   - "Khung đọc" (AgvnReadFrame): each sentence goes to the app as it comes up, who says it and what (say). hear() sets
#     that as Ren'Py imports renpy.character: main.py and agvn7.py put it among their hooks.
#   - A game's first language: agvn_language.py.
# patch() puts only functions and classes of these files on Ren'Py's modules: Ren'Py's backup of them pickles by name.

import io
import os
import sys
import threading
import time

import agvn_language

# What Ren'Py says around the text it reads, in English in nearly every game.
SAID = (u"Self-voicing enabled. ", u"Self-voicing disabled.")

# "Lưu", "Tải" and "Tự chạy", by their names in the app's key sets: Ren'Py's quick save, quick load and auto-forward.
KEYS = ("AGVN_SAVE", "AGVN_LOAD", "AGVN_AUTO")

original = []
fonts = {}

# Ren'Py's own display_say, behind say().
own_say = []

# Whether "Tự chạy" is lit in the app.
lit = [False]


def translation():
    """The code of the translation the game shows ("vi"), "" for none or one without a code."""

    import renpy

    # "indonesian" is "id": letters do not tell the languages of the Latin alphabet apart, the translation does
    chosen = renpy.game.preferences.language
    codes = [code for code, name in renpy.translation.locales.items() if name == chosen]
    return min(codes, key=len) if codes else ""


def say(who, what, *args, **kwargs):
    """
    In the place of renpy.character.display_say, which shows a sentence once its variables are in: tells the app, then
    does what Ren'Py does. A failure never stops the game.
    """

    try:
        from jnius import autoclass
        import renpy
        plain = renpy.text.extras.filter_alt_text
        name = plain(who) if hasattr(who, "strip") else u""  # a name may be a picture, or nobody's
        autoclass("com.winlator.cmod.agvn.AgvnRenpyLines").said(name, plain(what), translation())
    except Exception as e:
        print("AGVN: a sentence could not be read: %s" % (e,))

    return own_say[0](who, what, *args, **kwargs)


def hear(character):
    """
    character: renpy.character, just imported; renpy.exports takes say() from it. Not for patch(), whose thread comes at
    any moment: inside Ren'Py's backup of its modules that stops the game (PicklingError, "it's not the same object").
    """

    own_say[:] = [character.display_say]
    character.display_say = say


class Voice(object):
    """In the place of Ren'Py's AndroidTTS."""

    def __init__(self):
        from jnius import autoclass
        self.app = autoclass("com.winlator.cmod.agvn.AgvnRenpyVoice")

    def speak(self, s):
        import renpy

        for said in SAID:
            s = s.replace(said, u"")

        if not s.strip():
            self.app.stop()
            return

        # Ren'Py 8.6 has a speed of its own, in its own screen
        speed = getattr(renpy.game.preferences, "tts_speed", 1.0)
        self.app.speak(s, translation(), speed)

    def stop(self):
        self.app.stop()

    def is_speaking(self):
        """Ren'Py 8.6 asks this while text goes on by itself, reading aloud or not."""

        return self.app.speaking()

    def get_tts_voices(self):
        """The voices Ren'Py 8.6 lists in its own screen: none, the voice follows the text."""

        return []


def dejavusans(font):
    """
    Ren'Py 7's "DejaVu Sans" as Ren'Py 8 has it: letters that font lacks (Thai, Chinese, Japanese...) stay in the
    game's own font. Ren'Py 7 drew a box for each.
    """

    import renpy

    if font not in fonts:
        group = renpy.text.font.FontGroup()
        group.add("DejaVuSans.ttf", 0x20, 0x7ff)
        group.add("DejaVuSans.ttf", 0x1e00, 0x2e7f)
        group.add(font, None, None)
        fonts[font] = group

    return fonts[font]


def init():
    """
    renpy.display.tts.init, which Ren'Py runs once the game's scripts are up, and after each change of language. The
    line "Self-voicing enabled. Press 'v' to disable." is not kept over the game's picture: a phone has no such key.
    """

    original[0]()

    import renpy
    callbacks = renpy.config.interact_callbacks
    callbacks[:] = [i for i in callbacks if not getattr(i, "__name__", "").endswith("__show_self_voicing")]

    if renpy.version_tuple[0] < 8:
        renpy.config.font_transforms["dejavusans"] = dejavusans


def state():
    """How things are now, in the words of the two files."""

    import renpy
    prefs = renpy.game.preferences

    return {
        "size": "%d" % round(prefs.font_size * 100),
        "spacing": "%d" % round(prefs.font_line_spacing * 100),
        "font": prefs.font_transform or "",
        "voice": "1" if prefs.self_voicing else "0",
        "language": prefs.language or "",
        "languages": ",".join(sorted(renpy.translation.known_languages())),
    }


def change(wanted, now):
    """Does what is wanted and is not so already, each by the action behind a button of Ren'Py's own screens."""

    import renpy
    new = dict((name, wanted[name]) for name in now if wanted.get(name, now[name]) != now[name])

    def act(name, value=None):
        renpy.exports.run(renpy.store.Preference(name, value))

    if "language" in new:
        renpy.exports.change_language(new["language"] or None)
    if "size" in new:
        act("font size", int(new["size"]) / 100.0)
    if "spacing" in new:
        act("font line spacing", int(new["spacing"]) / 100.0)
    if "font" in new:
        act("font transform", new["font"] or None)
    if "voice" in new:
        act("self voicing", "enable" if new["voice"] == "1" else "disable")
    if wanted.get("screen") == "1":
        act("accessibility menu")


def answer(wanted, path):
    """On Ren'Py's own thread, between two frames. Returns nothing: a value would end the game's interaction."""

    try:
        change(wanted, state())

        with io.open(path + ".new", "w", encoding="utf-8") as f:
            f.write(u"".join(u"%s=%s\n" % i for i in sorted(state().items())))

        if os.path.exists(path):
            os.unlink(path)

        os.rename(path + ".new", path)
    except Exception as e:
        print("AGVN: text and voice: %s" % (e,))


def take(path):
    """Hands what the app wrote to Ren'Py's own thread."""

    import renpy
    taken = path + ".taken"
    os.rename(path, taken)

    with io.open(taken, encoding="utf-8") as f:
        wanted = dict(line.strip().split(u"=", 1) for line in f if u"=" in line)

    os.unlink(taken)
    renpy.exports.invoke_in_main_thread(answer, wanted, path + ".state")


def auto():
    """Whether the text goes on by itself now, by the app's key or by the game's own button."""

    import renpy
    prefs = renpy.game.preferences
    return bool(prefs and prefs.afm_enable and prefs.afm_time)


def turn_auto(on):
    """
    As the game's own button does. A game that never set a time gets the one of Ren'Py's template, 15 seconds for 250
    letters. A game from before Ren'Py had a switch for it (Ren'Py turns that on at each start) goes by the time alone.
    """

    import renpy
    prefs = renpy.game.preferences

    if on:
        prefs.afm_time = prefs.afm_time or 15

    if renpy.config.default_afm_enable is not None:
        prefs.afm_enable = on
    elif not on:
        prefs.afm_time = 0

    renpy.exports.restart_interaction()


def tell(key, word):
    """To the app, on Ren'Py's own thread."""

    from jnius import autoclass
    autoclass("com.winlator.cmod.agvn.AgvnRenpyKeys").said(key, word)


def press(key):
    """One of KEYS, on Ren'Py's own thread, between two frames. Returns nothing, as answer()."""

    import renpy

    if key == "AGVN_AUTO":
        turn_auto(not auto())
        return

    save = key == "AGVN_SAVE"
    action = renpy.store.QuickSave() if save else renpy.store.QuickLoad()

    if not renpy.exports.is_sensitive(action):
        tell(key, "no" if save else "none")  # not in the main menu; no quick save yet
        return

    try:
        renpy.exports.run(action)
    except renpy.game.CONTROL_EXCEPTIONS:
        raise  # the main menu loads at once: this is how Ren'Py goes there
    except Exception as e:
        print("AGVN: %s: %s" % (key, e))
        tell(key, "no")


def look(path):
    """Hands the keys tapped since the last look to Ren'Py's own thread, and "Tự chạy" going on or off to the app."""

    import renpy

    if not renpy.game.contexts or renpy.game.contexts[-1].init_phase:
        return  # the game's scripts still start: no keys on the screen yet

    for key in KEYS:
        tapped = path + "." + key

        if os.path.exists(tapped):
            os.unlink(tapped)
            renpy.exports.invoke_in_main_thread(press, key)

    now = auto()

    if now != lit[0]:
        renpy.exports.invoke_in_main_thread(tell, "AGVN_AUTO", "on" if now else "off")
        lit[0] = now


def patch(modules):
    """
    Puts this in Ren'Py's place as soon as its modules are there; True when it is. Asked again and again, should a
    game that restarts Ren'Py (renpy.utter_restart) get the modules back as they were.
    """

    config, tts, lang = [modules.get("renpy." + name) for name in ("config", "display.tts", "translation")]

    if not (hasattr(config, "enable_language_autodetect") and hasattr(tts, "displayable")
            and hasattr(lang, "detect_user_locale")):
        return False

    if tts.init is not init:
        original[:] = [tts.init]
        tts.init, tts.AndroidTTS = init, Voice

    agvn_language.install(config, lang)
    return True


def watch(path):
    while sys:  # Python 2 empties this file's names as the game closes
        ready = False

        try:
            ready = patch(sys.modules)

            if ready and path:
                if os.path.exists(path):
                    take(path)

                look(path)
        except Exception as e:
            print("AGVN: text and voice wait: %s" % (e,))

        time.sleep(0.25 if ready else 0.02)


def begin(environ=os.environ):
    thread = threading.Thread(target=watch, name="agvn-reading", args=(environ.get("AGVN_RENPY_READING"),))
    thread.daemon = True
    thread.start()
