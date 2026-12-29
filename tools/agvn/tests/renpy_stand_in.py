"""A stand-in for Ren'Py that test_renpy_reading.py and test_renpy_language.py share, with app/src/main/renpy on the path."""
import os
import sys
import types
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
RENPY_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(HERE))), "app", "src", "main", "renpy")
sys.path.insert(0, RENPY_DIR)
import agvn_language  # noqa: E402
import agvn_reading  # noqa: E402


class Restart(Exception):
    """One of the exceptions Ren'Py goes elsewhere in the game by."""


class Group(object):
    """renpy.text.font.FontGroup, as far as it goes here."""

    def __init__(self):
        self.parts = []

    def add(self, font, start, end):
        self.parts.append((font, start, end))


def engine(version=8, languages=("russian", "vietnamese"), autodetect=False):
    """A stand-in for the parts of Ren'Py the two files use; done: what Ren'Py was told to do."""

    space = types.SimpleNamespace
    renpy = types.ModuleType("renpy")
    renpy.done, renpy.logged = [], []
    renpy.version_tuple = (version, 0, 0)
    prefs = space(font_size=1.0, font_line_spacing=1.0, font_transform=None, self_voicing=False, language=None,
                  afm_enable=False, afm_time=0)
    renpy.game = space(preferences=prefs, contexts=[space(init_phase=False)], CONTROL_EXCEPTIONS=(Restart,))

    def preference(name, value=None):
        def act():
            renpy.done.append((name, value))
            field = {"font size": "font_size", "font line spacing": "font_line_spacing",
                     "font transform": "font_transform"}.get(name)
            if field:
                setattr(prefs, field, value)
            elif name == "self voicing":
                prefs.self_voicing = value == "enable"
            return "a value that would end the interaction"
        return act

    def change_language(name):
        renpy.done.append(("language", name))
        prefs.language = name

    renpy.store = space(Preference=preference)
    renpy.exports = space(run=lambda action: action(), change_language=change_language,
                          restart_interaction=lambda: renpy.done.append("restart"),
                          invoke_in_main_thread=lambda f, *args: renpy.done.append(("later", f, args)))
    renpy.translation = space(known_languages=lambda: set(languages), detect_user_locale=lambda: ("en", "US"),
                              locales={"vi": "vietnamese", "vie": "vietnamese", "ru": "russian"})
    renpy.config = space(enable_language_autodetect=autodetect, default_language=None, interact_callbacks=[],
                         font_transforms={}, default_afm_enable=False)
    renpy.display = space(log=space(write=lambda f, *args: renpy.logged.append(f % args)))
    renpy.text = space(font=space(FontGroup=Group))
    return renpy


class WithEngine(unittest.TestCase):
    def setUp(self):
        self.saved = sys.modules.get("renpy")
        self.use(engine())
        self.addCleanup(self.restore)

    def use(self, renpy):
        self.renpy = sys.modules["renpy"] = renpy
        return renpy

    def restore(self):
        if self.saved is None:
            sys.modules.pop("renpy", None)
        else:
            sys.modules["renpy"] = self.saved
        os.environ.pop("AGVN_RENPY_LANGUAGE", None)
        agvn_reading.original[:] = []
        agvn_reading.own_say[:] = []
        agvn_language.original[:] = []
        agvn_reading.fonts.clear()
        agvn_reading.lit[0] = False
