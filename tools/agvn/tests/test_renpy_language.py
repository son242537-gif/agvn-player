"""Tests for app/src/main/renpy/agvn_language.py: a new Ren'Py game started in the app's language.

Run: python -m unittest discover -s tools/agvn/tests
"""
import os
import unittest

from renpy_stand_in import WithEngine, agvn_language, engine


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


if __name__ == "__main__":
    unittest.main()
