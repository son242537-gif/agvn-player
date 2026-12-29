"""Tests for app/src/main/renpy/agvn_reading.py: a Ren'Py game's text size, font, reading aloud and language set from the
app's menu.

Run: python -m unittest discover -s tools/agvn/tests
"""
import io
import os
import pickle
import sys
import tempfile
import types
import unittest

from renpy_stand_in import WithEngine, agvn_language, agvn_reading, engine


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
        app = types.SimpleNamespace(speak=lambda text, code, speed: self.said.append((text, code, speed)),
                                    stop=lambda: self.said.append("stop"), speaking=lambda: self.said == ["reading"])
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
