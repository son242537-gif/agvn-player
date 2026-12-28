"""Tests for app/src/main/renpy/agvn_reading.py and agvn_language.py: a Ren'Py game's text size, font, reading aloud and
language set from the app's menu, and a new game started in the app's language.

Run: python -m unittest discover -s tools/agvn/tests
"""
import io
import os
import pickle
import sys
import tempfile
import types
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(HERE))), "app", "src", "main", "renpy"))
import agvn_language  # noqa: E402
import agvn_reading  # noqa: E402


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
    prefs = space(font_size=1.0, font_line_spacing=1.0, font_transform=None, self_voicing=False, language=None)
    renpy.game = space(preferences=prefs)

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
                          invoke_in_main_thread=lambda f, *args: renpy.done.append(("later", f, args)))
    renpy.translation = space(known_languages=lambda: set(languages), detect_user_locale=lambda: ("en", "US"),
                              locales={"vi": "vietnamese", "vie": "vietnamese", "ru": "russian"})
    renpy.config = space(enable_language_autodetect=autodetect, default_language=None, interact_callbacks=[],
                         font_transforms={})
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
        agvn_language.original[:] = []
        agvn_reading.fonts.clear()


class FirstLanguage(WithEngine):
    def test_the_games_translation_into_the_apps_language(self):
        self.assertEqual("vietnamese", agvn_language.translation("vi", ["english", "vietnamese"]))
        self.assertEqual("Tieng_Viet", agvn_language.translation("vi", ["Tieng_Viet"]))
        self.assertEqual("vi", agvn_language.translation("vi", {"vi": 1}))
        self.assertEqual("Chinese_Simplified", agvn_language.translation("zh", ["chinese_traditional", "Chinese_Simplified"]))
        self.assertIsNone(agvn_language.translation("zh", ["tchinese"]))
        self.assertIsNone(agvn_language.translation("vi", ["english", "video"]))
        self.assertIsNone(agvn_language.translation("vi", []))
        self.assertIsNone(agvn_language.translation(None, ["vietnamese"]))

    def start(self, renpy, code):
        """A game's first run: Ren'Py asks only when enable_language_autodetect is set (00start.rpy)."""

        self.use(renpy)
        os.environ["AGVN_RENPY_LANGUAGE"] = code
        agvn_language.install(renpy.config, renpy.translation)
        agvn_language.install(renpy.config, renpy.translation)  # twice: still one
        self.assertTrue(renpy.config.enable_language_autodetect)
        return renpy.translation.detect_user_locale(), renpy.config.default_language

    def test_a_new_game_starts_in_the_apps_language(self):
        renpy = engine()
        self.assertEqual(((None, None), "vietnamese"), self.start(renpy, "vi"))
        self.assertIn("'vietnamese'", renpy.logged[0])

    def test_without_that_translation_nothing_changes(self):
        self.assertEqual(((None, None), None), self.start(engine(), "th"))

    def test_a_game_that_wants_the_phones_language_gets_it(self):
        self.assertEqual((("en", "US"), None), self.start(engine(autodetect=True), "th"))
        agvn_language.original[:] = []
        self.assertEqual(((None, None), "vietnamese"), self.start(engine(autodetect=True), "vi"))


class Asked(WithEngine):
    def test_only_what_is_not_so_already_is_done(self):
        now = agvn_reading.state()
        self.assertEqual({"size": "100", "spacing": "100", "font": "", "voice": "0", "language": "",
                          "languages": "russian,vietnamese"}, now)
        agvn_reading.change(dict(now), now)
        agvn_reading.change({}, now)
        self.assertEqual([], self.renpy.done)
        agvn_reading.change({"size": "140", "spacing": "90", "font": "opendyslexic", "voice": "1", "language": "russian"}, now)
        self.assertEqual([("language", "russian"), ("font size", 1.4), ("font line spacing", 0.9),
                          ("font transform", "opendyslexic"), ("self voicing", "enable")], self.renpy.done)
        self.assertEqual({"size": "140", "spacing": "90", "font": "opendyslexic", "voice": "1", "language": "russian",
                          "languages": "russian,vietnamese"}, agvn_reading.state())

    def test_back_to_the_games_own(self):
        prefs = self.renpy.game.preferences
        prefs.font_transform, prefs.self_voicing, prefs.language = "dejavusans", True, "vietnamese"
        agvn_reading.change({"font": "", "voice": "0", "language": ""}, agvn_reading.state())
        self.assertEqual([("language", None), ("font transform", None), ("self voicing", "disable")], self.renpy.done)

    def test_renpys_own_screen(self):
        agvn_reading.change({"screen": "1"}, agvn_reading.state())
        self.assertEqual([("accessibility menu", None)], self.renpy.done)

    def test_a_request_is_taken_done_and_answered(self):
        path = os.path.join(tempfile.mkdtemp(), "reading")
        with io.open(path, "w", encoding="utf-8") as f:
            f.write(u"size=120\nfont=\n\n")
        agvn_reading.take(path)
        self.assertEqual([], os.listdir(os.path.dirname(path)), "taken once")
        (_, run, args), = self.renpy.done  # on Ren'Py's own thread
        self.assertIsNone(run(*args), "a value would end the game's interaction")
        with io.open(path + ".state", encoding="utf-8") as f:
            self.assertEqual("font=\nlanguage=\nlanguages=russian,vietnamese\nsize=120\nspacing=100\nvoice=0\n", f.read())
        self.assertEqual(["reading.state"], os.listdir(os.path.dirname(path)))

    def test_an_engine_without_an_action_is_not_stopped(self):
        self.renpy.store = types.SimpleNamespace()
        path = os.path.join(tempfile.mkdtemp(), "reading.state")
        self.assertIsNone(agvn_reading.answer({"size": "120"}, path))
        self.assertFalse(os.path.exists(path))


class Aloud(WithEngine):
    def setUp(self):
        WithEngine.setUp(self)
        self.said = []
        app = types.SimpleNamespace(speak=lambda text, code: self.said.append((text, code)),
                                    stop=lambda: self.said.append("stop"))
        jnius = types.ModuleType("jnius")
        jnius.autoclass = {"com.winlator.cmod.agvn.AgvnRenpyVoice": app}.__getitem__
        saved = sys.modules.get("jnius")
        sys.modules["jnius"] = jnius
        self.addCleanup(lambda: sys.modules.pop("jnius") if saved is None else sys.modules.update(jnius=saved))
        self.voice = agvn_reading.Voice()

    def test_the_text_goes_with_its_translation(self):
        self.voice.speak(u"Hello.")
        self.renpy.game.preferences.language = "vietnamese"
        self.voice.speak(u"Xin chào.")
        self.renpy.game.preferences.language = "klingon"
        self.voice.speak(u"nuqneH")
        self.assertEqual([(u"Hello.", ""), (u"Xin chào.", "vi"), (u"nuqneH", "")], self.said)

    def test_renpys_english_words_are_not_read(self):
        self.voice.speak(u"Self-voicing enabled. Xin chào.")
        self.voice.speak(u"Self-voicing enabled. ")
        self.voice.speak(u"Self-voicing disabled.")
        self.voice.stop()
        self.assertEqual([(u"Xin chào.", ""), "stop", "stop", "stop"], self.said)


class InRenpysPlace(WithEngine):
    def modules(self, renpy):
        ran = []
        tts = types.SimpleNamespace(init=lambda: ran.append("init"), AndroidTTS=object, displayable=None)
        return ran, tts, {"renpy": renpy, "renpy.config": renpy.config, "renpy.translation": renpy.translation,
                          "renpy.display.tts": tts}

    def test_once_the_modules_are_whole_and_again_after_a_restart(self):
        ran, tts, modules = self.modules(self.renpy)
        own = tts.init
        for name in ("renpy.config", "renpy.translation", "renpy.display.tts"):
            part = dict(modules)
            part[name] = types.SimpleNamespace()  # still importing
            self.assertFalse(agvn_reading.patch(part))
            del part[name]
            self.assertFalse(agvn_reading.patch(part))
        self.assertIs(own, tts.init)
        for _ in range(2):  # the second time as Ren'Py's own restart leaves it
            tts.init, tts.AndroidTTS = own, object
            self.assertTrue(agvn_reading.patch(modules))
            self.assertTrue(agvn_reading.patch(modules))
            self.assertIs(agvn_reading.init, tts.init)
            self.assertIs(agvn_reading.Voice, tts.AndroidTTS)
        tts.init()
        self.assertEqual(["init"], ran, "Ren'Py's own still runs, once")

    def test_renpys_backup_can_name_all_of_it(self):
        """renpy/__init__.py pickles what its modules hold: a function inside a function would stop the game there."""

        for thing in (agvn_reading.init, agvn_reading.Voice, agvn_reading.dejavusans, agvn_language.detect_user_locale):
            self.assertIs(thing, pickle.loads(pickle.dumps(thing, 2)))

    def begin(self, renpy):
        ran, tts, modules = self.modules(self.use(renpy))

        def _m1_00accessibility__show_self_voicing():  # Ren'Py names it by its file
            pass

        def other():
            pass

        renpy.config.interact_callbacks[:] = [_m1_00accessibility__show_self_voicing, other]
        agvn_reading.patch(modules)
        tts.init()
        self.assertEqual([other], renpy.config.interact_callbacks, "no 'Press v to disable.' over the picture")
        return renpy.config.font_transforms

    def test_renpy_8_keeps_its_font(self):
        self.assertEqual({}, self.begin(engine(8)))

    def test_renpy_7_keeps_letters_the_easy_font_lacks(self):
        font = self.begin(engine(7))["dejavusans"]
        group = font("game.ttf")
        self.assertIs(group, font("game.ttf"), "one for each font: Ren'Py keeps drawn text by it")
        self.assertEqual("DejaVuSans.ttf", group.parts[0][0])
        self.assertEqual(("game.ttf", None, None), group.parts[-1], "Thai, Chinese, Japanese stay in the game's own")


if __name__ == "__main__":
    unittest.main()
