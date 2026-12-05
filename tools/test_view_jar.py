"""Tests for view_jar.py's name rules (no jar needed).

  python3 -m unittest discover -s tools
"""
import gzip
import os
import tempfile
import unittest

from view_jar import Remap


class RemapTest(unittest.TestCase):
    def setUp(self):
        rows = ["C\tNEW\tOLD", "C\tPar\tOldPar", "H\tNEW\tPar", "M\tPar\tn\t(LNEW;)V\tOldPar\to\t(LOLD;)V",
                "F\tNEW\tf\tI\tOLD\tg\tI"]
        handle, path = tempfile.mkstemp(suffix=".tsv.gz")
        os.close(handle)
        self.addCleanup(os.remove, path)
        with gzip.open(path, "wt", encoding="utf-8") as f:
            f.write("\n".join(rows) + "\n")
        self.remap = Remap(path)

    def test_types_in_descriptors_and_signatures(self):
        self.assertEqual(self.remap.type("(ILNEW;[LPar;)LNEWER;"), "(ILOLD;[LOldPar;)LNEWER;")
        self.assertEqual(self.remap.type("LPar<LNEW;>;"), "LOldPar<LOLD;>;")
        self.assertEqual(self.remap.cls("[LNEW;"), "[LOLD;")
        self.assertEqual(self.remap.cls("NEW"), "OLD")

    def test_inherited_members_come_from_the_ancestor(self):
        self.assertEqual(self.remap.member(self.remap.methods, "NEW", "n", "(LNEW;)V"), "o")
        self.assertEqual(self.remap.member(self.remap.methods, "NEW", "other", "()V"), "other")
        self.assertEqual(self.remap.member(self.remap.fields, "NEW", "f", "I"), "g")

    def test_an_override_without_a_row_takes_the_ancestors_name(self):
        self.assertEqual(self.remap.declared("NEW", "n", "(LNEW;)V", 0x0004), "o")
        self.assertEqual(self.remap.declared("NEW", "n", "(LNEW;)V", 0x0002), "n")  # private: overrides nothing


if __name__ == "__main__":
    unittest.main()
