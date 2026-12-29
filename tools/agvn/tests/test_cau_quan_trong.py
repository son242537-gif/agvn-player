"""Tests for tools/agvn/cau-quan-trong.py: the sheets native readers get hold the app's own sentences."""
import csv
import importlib.util
import os
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("sheets", os.path.join(os.path.dirname(HERE), "cau-quan-trong.py"))
sheets = importlib.util.module_from_spec(spec)
spec.loader.exec_module(sheets)


class Sheets(unittest.TestCase):
    def test_a_sheet_a_language_as_the_player_reads_it(self):
        with tempfile.TemporaryDirectory() as folder:
            sheets.main(folder)
            for lang in sheets.LANGS:
                with open(os.path.join(folder, lang + ".csv"), encoding="utf-8-sig", newline="") as f:
                    head, *rows = csv.reader(f)
                self.assertIn(sheets.LANGS[lang], head[3])
                self.assertEqual(len(rows), len({row[5] for row in rows}), "no sentence twice")
                self.assertGreater(len(rows), 90, "most names are still the app's")
                ask = next(row for row in rows if row[5] == "agvn_nc_luu_restore_ask")
                self.assertIn("\n", ask[3], "a new line is one, not a code")
                self.assertTrue(all("\\" not in row[3] and row[2] and row[4] == "" for row in rows), lang)


if __name__ == "__main__":
    unittest.main()
