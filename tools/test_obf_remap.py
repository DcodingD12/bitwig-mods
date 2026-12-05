"""Tests for obf_remap.py (rows only, no files).

  python3 -m unittest discover -s tools
"""
import unittest

from obf_remap import strip_row, translate_row


class ObfRemapTest(unittest.TestCase):
    def test_translate_puts_compile_jar_names_on_the_source_side(self):
        self.assertEqual(translate_row(["C", "aCZ", "aCO"]), ["C", "bitwig/obf/aCZ", "aCO"])
        self.assertEqual(
            translate_row(["M", "aCZ", "cdX", "()Lcom/bitwig/x/bMt;", "aCO", "Hg1", "()Lcom/bitwig/x/esF;"]),
            ["M", "bitwig/obf/aCZ", "cdX", "()Lcom/bitwig/x/bMt;", "aCO", "Hg1", "()Lcom/bitwig/x/esF;"])
        self.assertEqual(
            translate_row(["M", "dUD", "beI", "(LdxM;[LaZJ;Ljava/lang/String;)V", "dUD", "sxw", "(Ldxz;)V"])[3],
            "(Lbitwig/obf/dxM;[Lbitwig/obf/aZJ;Ljava/lang/String;)V")
        self.assertEqual(translate_row(["F", "mLC", "beI", "Lcom/bitwig/base/geom/mLC;", "hGj", "sxw", "x"])[1],
                         "bitwig/obf/mLC")
        self.assertEqual(translate_row(["H", "aCZ", "java/lang/Object"]), ["H", "bitwig/obf/aCZ", "java/lang/Object"])

    def test_classes_in_a_package_keep_their_name(self):
        self.assertEqual(translate_row(["C", "com/bitwig/flt/app/Hvv", "com/bitwig/flt/app/ZCd"]),
                         ["C", "com/bitwig/flt/app/Hvv", "com/bitwig/flt/app/ZCd"])

    def test_strip_keeps_only_unpackaged_class_rows(self):
        self.assertEqual(strip_row(["C", "aCZ", "aCO"]), ["C", "bitwig/obf/aCZ", "aCZ"])
        self.assertIsNone(strip_row(["C", "com/bitwig/flt/app/Hvv", "com/bitwig/flt/app/ZCd"]))
        self.assertIsNone(strip_row(["M", "aCZ", "cdX", "()V", "aCO", "Hg1", "()V"]))


if __name__ == "__main__":
    unittest.main()
