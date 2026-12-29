"""Tests for app/src/main/renpy/agvn_reading.py: a Ren'Py game's text size, font, reading aloud and language set from the
app's menu.

Run: python -m unittest discover -s tools/agvn/tests
"""
import io
import json
import os
import pickle
import shutil
import subprocess
import sys
import tempfile
import types
import unittest

from renpy_stand_in import RENPY_DIR, Restart, WithEngine, agvn_language, agvn_reading, engine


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


class WithApp(WithEngine):
    def app(self, name, **methods):
        """A class of the app, as jnius finds it."""

        jnius = types.ModuleType("jnius")
        jnius.autoclass = {"com.winlator.cmod.agvn." + name: types.SimpleNamespace(**methods)}.__getitem__
        saved = sys.modules.get("jnius")
        sys.modules["jnius"] = jnius
        self.addCleanup(lambda: sys.modules.pop("jnius") if saved is None else sys.modules.update(jnius=saved))


class Keys(WithApp):
    """The app's "Lưu", "Tải" and "Tự chạy": Ren'Py's quick save, quick load and auto-forward."""

    def setUp(self):
        WithApp.setUp(self)
        self.said = []
        self.app("AgvnRenpyKeys", said=lambda key, word: self.said.append((key, word)))
        self.path = os.path.join(tempfile.mkdtemp(), "reading")
        self.sensitive = True
        self.renpy.store.QuickSave = lambda: self.action("quick save")
        self.renpy.store.QuickLoad = lambda: self.action("quick load")
        self.renpy.exports.is_sensitive = lambda action: self.sensitive

    def action(self, name, error=None):
        def act():
            self.renpy.done.append(name)
            if error:
                raise error
            return "a value that would end the interaction"
        return act

    def tap(self, *keys):
        """The app's side (AgvnRenpyKeys.press), one look of this side, and what waits for Ren'Py's own thread."""

        for key in keys:
            open(self.path + "." + key, "w").close()
        agvn_reading.look(self.path)
        self.assertEqual([], os.listdir(os.path.dirname(self.path)), "each tap is taken once")
        return self.frame()

    def frame(self):
        done, self.renpy.done[:] = [i for i in self.renpy.done if i[0] == "later"], []
        for _, run, args in done:
            self.assertIsNone(run(*args), "a value would end the game's interaction")
        done, self.renpy.done[:] = list(self.renpy.done), []
        return done

    def test_save_and_load_are_the_games_own(self):
        self.assertEqual([], self.tap())
        self.assertEqual(["quick save"], self.tap("AGVN_SAVE"))
        self.assertEqual(["quick load"], self.tap("AGVN_LOAD"))
        self.assertEqual(["quick save", "quick load"], self.tap("AGVN_LOAD", "AGVN_SAVE"), "both in one look: saved first")
        self.assertEqual([], self.said)

    def test_the_app_is_told_when_the_game_cannot(self):
        self.sensitive = False
        self.assertEqual([], self.tap("AGVN_SAVE", "AGVN_LOAD"))
        self.assertEqual([("AGVN_SAVE", "no"), ("AGVN_LOAD", "none")], self.said)
        self.sensitive, self.said[:] = True, []
        self.renpy.store.QuickSave = lambda: self.action("quick save", ValueError("cannot pickle"))
        self.assertEqual(["quick save"], self.tap("AGVN_SAVE"))
        self.assertEqual([("AGVN_SAVE", "no")], self.said, "a game that cannot be saved goes on")

    def test_a_save_loaded_from_the_main_menu_goes_there(self):
        self.renpy.store.QuickLoad = lambda: self.action("quick load", Restart())
        self.assertRaises(Restart, self.tap, "AGVN_LOAD")
        self.assertEqual([], self.said)

    def test_auto_forward_on_and_off(self):
        prefs = self.renpy.game.preferences
        self.assertEqual(["restart"], self.tap("AGVN_AUTO"))
        self.assertEqual((True, 15), (prefs.afm_enable, prefs.afm_time), "a game that never set a time")
        self.tap()
        self.tap()
        self.assertEqual([("AGVN_AUTO", "on")], self.said, "said once")
        prefs.afm_time = 8  # the game's own slider
        prefs.afm_enable = False  # a tap on the game ends it, in Ren'Py
        self.tap()
        self.assertEqual([("AGVN_AUTO", "on"), ("AGVN_AUTO", "off")], self.said)
        self.tap("AGVN_AUTO")
        self.assertEqual((True, 8), (prefs.afm_enable, prefs.afm_time), "the player's own time stays")
        self.tap("AGVN_AUTO")
        self.assertEqual((False, 8), (prefs.afm_enable, prefs.afm_time))

    def test_auto_forward_of_an_old_game_goes_by_its_time(self):
        """Ren'Py turns afm_enable on at each start of one: left on, the time would start the next game by itself."""

        prefs = self.renpy.game.preferences
        self.renpy.config.default_afm_enable, prefs.afm_enable = None, True
        self.tap()
        self.assertEqual([], self.said)
        self.tap("AGVN_AUTO")
        self.assertEqual((True, 15), (prefs.afm_enable, prefs.afm_time))
        self.tap("AGVN_AUTO")
        self.assertEqual((True, 0), (prefs.afm_enable, prefs.afm_time))
        self.tap()
        self.assertEqual([("AGVN_AUTO", "on"), ("AGVN_AUTO", "off")], self.said)

    def test_nothing_while_the_games_scripts_start(self):
        self.renpy.game.preferences.afm_enable, self.renpy.game.preferences.afm_time = True, 15
        for contexts in ([], [types.SimpleNamespace(init_phase=True)]):
            self.renpy.game.contexts = contexts
            self.tap()
            self.assertEqual([], self.said)
        self.renpy.game.contexts = [types.SimpleNamespace(init_phase=False)]
        self.tap()
        self.assertEqual([("AGVN_AUTO", "on")], self.said, "left on when the game was last closed")


class Aloud(WithApp):
    def setUp(self):
        WithApp.setUp(self)
        self.said = []
        self.app("AgvnRenpyVoice", speak=lambda text, code, speed: self.said.append((text, code, speed)),
                 stop=lambda: self.said.append("stop"), speaking=lambda: self.said == ["reading"])
        self.voice = agvn_reading.Voice()

    def test_the_text_goes_with_its_translation(self):
        self.voice.speak(u"Hello.")
        self.renpy.game.preferences.language = "vietnamese"
        self.voice.speak(u"Xin chào.")
        self.renpy.game.preferences.language = "klingon"
        self.voice.speak(u"nuqneH")
        self.assertEqual([(u"Hello.", "", 1.0), (u"Xin chào.", "vi", 1.0), (u"nuqneH", "", 1.0)], self.said)

    def test_what_renpy_8_6_asks_of_its_speaker(self):
        self.renpy.game.preferences.tts_speed = 1.5
        self.voice.speak(u"Hello.")
        self.assertEqual([(u"Hello.", "", 1.5)], self.said)
        self.assertFalse(self.voice.is_speaking(), "asked while text goes on by itself, reading aloud or not")
        self.said[:] = ["reading"]
        self.assertTrue(self.voice.is_speaking())
        self.assertEqual([], self.voice.get_tts_voices(), "the voice follows the text: nothing to pick")

    def test_renpys_english_words_are_not_read(self):
        self.voice.speak(u"Self-voicing enabled. Xin chào.")
        self.voice.speak(u"Self-voicing enabled. ")
        self.voice.speak(u"Self-voicing disabled.")
        self.voice.stop()
        self.assertEqual([(u"Xin chào.", "", 1.0), "stop", "stop", "stop"], self.said)


class Sentences(WithApp):
    """For the app's "Khung đọc"."""

    def setUp(self):
        WithApp.setUp(self)
        self.told, self.shown = [], []
        self.app("AgvnRenpyLines", said=lambda *line: self.told.append(line))
        self.renpy.text.extras = types.SimpleNamespace(filter_alt_text=lambda s: s.replace(u"{b}", u"").replace(u"{/b}", u""))
        self.character = types.SimpleNamespace(display_say=self.own)
        agvn_reading.hear(self.character)
        self.exports = types.SimpleNamespace(display_say=self.character.display_say)  # as Ren'Py imports it from there

    def own(self, who, what, *args, **kwargs):
        self.shown.append((who, what, args, kwargs))
        return "own"

    def test_each_is_told_and_shown_as_before(self):
        self.assertEqual("own", self.character.display_say(u"{b}Lan{/b}", u"Xin {b}chào{/b}.", "show", interact=True))
        self.renpy.game.preferences.language = "vietnamese"
        self.exports.display_say(None, u"Trời mưa.")
        self.exports.display_say(object(), u"...")  # a name that is a picture
        self.assertEqual([(u"Lan", u"Xin chào.", ""), (u"", u"Trời mưa.", "vi"), (u"", u"...", "vi")], self.told)
        self.assertEqual((u"{b}Lan{/b}", u"Xin {b}chào{/b}.", ("show",), {"interact": True}), self.shown[0])
        self.assertEqual(3, len(self.shown))

    def test_the_thread_leaves_it_alone(self):
        """It comes at any moment: inside Ren'Py's backup, and once a game put a function of its own there."""

        before = self.exports.display_say
        own = self.exports.display_say = lambda who, what: before(who, what)
        late = types.SimpleNamespace(display_say=self.own)
        tts = types.SimpleNamespace(init=lambda: None, AndroidTTS=object, displayable=None)
        self.assertTrue(agvn_reading.patch({"renpy.config": self.renpy.config, "renpy.translation": self.renpy.translation,
                                            "renpy.display.tts": tts, "renpy.character": late, "renpy.exports": self.exports}))
        self.assertEqual((self.own, own), (late.display_say, self.exports.display_say))
        self.exports.display_say(None, u"Một.")
        self.assertEqual((1, 1), (len(self.told), len(self.shown)))

    def test_a_failure_does_not_stop_the_game(self):
        self.renpy.text.extras = None
        self.assertEqual("own", self.character.display_say(None, u"Một."))
        self.assertEqual([], self.told)

    def test_renpys_backup_can_name_it(self):
        self.assertIs(agvn_reading.say, pickle.loads(pickle.dumps(agvn_reading.say, 2)))


# Stands in for Ren'Py's renpy.py: imports its modules, then backs them up at once, as renpy.import_all does
FAKE_RENPY = '''
import json, os, pickle
import renpy.exports
with open(os.environ["TEST_REPORT"], "w") as f:
    json.dump([m.display_say.__module__ for m in (renpy.character, renpy.exports)
               if pickle.loads(pickle.dumps(m.display_say, 2)) is m.display_say], f)
'''


class OnStart(unittest.TestCase):
    def test_the_sentences_are_heard_before_renpy_backs_up_its_modules(self):
        with tempfile.TemporaryDirectory() as tmp:
            for name in ("main.py", "agvn_reading.py", "agvn_language.py"):
                shutil.copy(os.path.join(RENPY_DIR, name), tmp)
            os.makedirs(os.path.join(tmp, "renpy"))
            for name, text in (("renpy.py", FAKE_RENPY), ("renpy/__init__.py", ""),
                               ("renpy/character.py", "def display_say(who, what):\n    pass\n"),
                               ("renpy/exports.py", "import renpy.character\nfrom renpy.character import display_say\n")):
                with open(os.path.join(tmp, name), "w") as f:
                    f.write(text)
            report = os.path.join(tmp, "report.json")
            subprocess.run([sys.executable, os.path.join(tmp, "main.py")], env=dict(os.environ, TEST_REPORT=report),
                           check=True, timeout=30, cwd=tmp, stdout=subprocess.DEVNULL)
            with open(report) as f:
                self.assertEqual(["agvn_reading", "agvn_reading"], json.load(f))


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
