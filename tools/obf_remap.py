"""Remap tables for BML's helper remapper that read freshly compiled classes (compile-jar names: Bitwig's
classes without a package are bitwig/obf/X there, see modkit README).

  python3 obf_remap.py translate <remap src__dst.tsv.gz> <out.tsv.gz>
      copy of an official remap whose SOURCE side uses bitwig/obf/X: compiled classes -> dst names.
  python3 obf_remap.py strip <remap src__dst.tsv.gz> <out.tsv.gz>
      only class rows bitwig/obf/X -> X for every source class: compiled classes -> plain source names
      (what modkit finish does to the names, without its check against a jar of the source version).

Used by tools/finish-remapped.sh when the installed Bitwig is newer than the names the source uses."""
import gzip
import re
import sys


def obf(name):
    """The compile jar's name of a Bitwig class (classes in a package keep their name)."""
    return name if "/" in name or name.startswith("[") else "bitwig/obf/" + name


def obf_desc(desc):
    return re.sub(r"L([^;]+);", lambda m: "L" + obf(m.group(1)) + ";", desc)


def translate_row(parts):
    """One remap row with its source side in compile-jar names (destination side unchanged)."""
    p = list(parts)
    if p[0] == "C":
        p[1] = obf(p[1])
    elif p[0] in ("M", "F"):
        p[1] = obf(p[1])
        p[3] = obf_desc(p[3])
    elif p[0] == "H":
        p[1] = obf(p[1])
        p[2] = obf(p[2])
    return p


def strip_row(parts):
    """bitwig/obf/X -> X for a class row of the source side; None for every other row."""
    if parts[0] != "C" or "/" in parts[1]:
        return None
    return ["C", obf(parts[1]), parts[1]]


def main(mode, src, out):
    convert = {"translate": translate_row, "strip": strip_row}[mode]
    with gzip.open(src, "rt", encoding="utf-8") as f, gzip.open(out, "wt", encoding="utf-8") as w:
        for line in f:
            row = convert(line.rstrip("\n").split("\t"))
            if row is not None:
                w.write("\t".join(row) + "\n")


if __name__ == "__main__":
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    main(*sys.argv[1:4])
