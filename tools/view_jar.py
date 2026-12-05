"""Writes a copy of the installed bitwig.jar in an OLDER build's names, so the probes (which use Bitwig's real
classes) keep working after a Bitwig update while the sources stay in the older names.

  python3 view_jar.py <installed bitwig.jar> <remap installed__older.tsv.gz> <out.jar>

The remap is the inverse of BML's official one (tools/invert_remap.py, H rows from the installed jar). Only the
constant pools, member declarations and signatures are renamed; code and stack maps stay byte for byte.
For tests only: the copy is Bitwig's code (never share or commit it), and what the remap doesn't know keeps its
new name (a class whose new name is already taken by an old one gets the suffix "_new").
"""
import gzip
import re
import struct
import sys
import zipfile

CLASS_IN_TYPE = re.compile(r"(?<=L)[\w/$-]+(?=[;<])")
LAMBDA_FACTORY = "java/lang/invoke/LambdaMetafactory"


class Remap:
    def __init__(self, path):
        self.classes, self.methods, self.fields, self.parents = {}, {}, {}, {}
        with gzip.open(path, "rt", encoding="utf-8") as f:
            for line in f:
                p = line.rstrip("\n").split("\t")
                if p[0] == "C":
                    self.classes[p[1]] = p[2]
                elif p[0] == "M":
                    self.methods[(p[1], p[2], p[3])] = p[5]
                elif p[0] == "F":
                    self.fields[(p[1], p[2], p[3])] = p[5]
                elif p[0] == "H":
                    self.parents.setdefault(p[1], []).append(p[2])

    def cls(self, name):
        """An internal class name or an array descriptor."""
        return self.type(name) if name.startswith("[") else self.classes.get(name, name)

    def type(self, text):
        """A descriptor or generic signature. Inner class parts after '.' keep their name."""
        return CLASS_IN_TYPE.sub(lambda m: self.classes.get(m.group(0), m.group(0)), text)

    def member(self, table, owner, name, desc):
        """New name of a member referred to on owner, looking at the ancestors for inherited ones."""
        pending, seen = [owner], set()
        while pending:
            c = pending.pop(0)
            if c not in seen:
                seen.add(c)
                new = table.get((c, name, desc))
                if new is not None:
                    return new
                pending += self.parents.get(c, [])
        return name

    def declared(self, owner, name, desc, flags):
        """New name of a method declared in owner. The remap has no row for some overrides: they take the name of
        the ancestor's method (not for private, static and constructor methods, which override nothing)."""
        if flags & (0x0002 | 0x0008) or name.startswith("<"):
            return self.methods.get((owner, name, desc), name)
        return self.member(self.methods, owner, name, desc)


class ClassBytes:
    def __init__(self, data):
        self.head = data[:8]
        count = struct.unpack_from(">H", data, 8)[0]
        self.pool, pos, i = [None] * count, 10, 1
        while i < count:
            tag = data[pos]
            if tag == 1:
                size = 3 + struct.unpack_from(">H", data, pos + 1)[0]
            elif tag in (5, 6):
                size = 9
            elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
                size = 5
            elif tag == 15:
                size = 4
            elif tag in (7, 8, 16, 19, 20):
                size = 3
            else:
                raise ValueError(f"constant pool tag {tag}")
            self.pool[i] = bytearray(data[pos:pos + size])
            pos += size
            i += 2 if tag in (5, 6) else 1
        self.body = bytearray(data[pos:])
        self.utfs = {}

    def u2(self, buf, at):
        return struct.unpack_from(">H", buf, at)[0]

    def put(self, buf, at, value):
        struct.pack_into(">H", buf, at, value)

    def text(self, i):
        return bytes(self.pool[i][3:]).decode("utf-8", "surrogateescape")

    def add(self, entry):
        self.pool.append(bytearray(entry))
        if len(self.pool) > 0xFFFF:
            raise ValueError("constant pool too large")
        return len(self.pool) - 1

    def utf(self, text):
        """Index of a new UTF8 entry (existing ones are never changed: a string constant may share them)."""
        if text not in self.utfs:
            raw = text.encode("utf-8", "surrogateescape")
            self.utfs[text] = self.add(struct.pack(">BH", 1, len(raw)) + raw)
        return self.utfs[text]

    def retext(self, buf, at, convert):
        old = self.text(self.u2(buf, at))
        new = convert(old)
        if new != old:
            self.put(buf, at, self.utf(new))

    def attributes(self, at):
        """(name, content offset, length) of each attribute, and the end offset."""
        found = []
        count = self.u2(self.body, at)
        at += 2
        for _ in range(count):
            length = struct.unpack_from(">I", self.body, at + 2)[0]
            found.append((self.text(self.u2(self.body, at)), at + 6, length))
            at += 6 + length
        return found, at

    def rename(self, remap):
        pool, body = self.pool, self.body
        count = len(pool)
        tag = lambda i: pool[i][0] if pool[i] is not None else 0
        class_names = {i: self.text(self.u2(pool[i], 1)) for i in range(1, count) if tag(i) == 7}
        own = class_names[self.u2(body, 2)]
        interfaces = self.u2(body, 6)
        at = 8 + 2 * interfaces

        # Where the attributes are (needed for the lambdas' bootstrap methods before anything is renamed).
        members = []  # (is method, offset)
        for is_method in (False, True):
            n = self.u2(body, at)
            at += 2
            for _ in range(n):
                members.append((is_method, at))
                at = self.attributes(at + 6)[1]
        class_attributes = self.attributes(at)[0]
        bootstraps = []
        for name, start, _ in class_attributes:
            if name == "BootstrapMethods":
                p = start + 2
                for _ in range(self.u2(body, start)):
                    argc = self.u2(body, p + 2)
                    bootstraps.append((self.u2(body, p), [self.u2(body, p + 4 + 2 * k) for k in range(argc)]))
                    p += 4 + 2 * argc

        # References: each one gets its own NameAndType entry in the new names.
        nats = {i: (self.text(self.u2(pool[i], 1)), self.text(self.u2(pool[i], 3)))
                for i in range(1, count) if tag(i) == 12}
        made = {}

        def nat(name, desc):
            if (name, desc) not in made:
                made[(name, desc)] = self.add(struct.pack(">BHH", 12, self.utf(name), self.utf(desc)))
            return made[(name, desc)]

        indy = []
        for i in range(1, count):
            if tag(i) in (9, 10, 11):
                owner = class_names[self.u2(pool[i], 1)]
                name, desc = nats[self.u2(pool[i], 3)]
                table = remap.fields if tag(i) == 9 else remap.methods
                self.put(pool[i], 3, nat(remap.member(table, owner, name, desc), remap.type(desc)))
            elif tag(i) in (17, 18):
                bsm, args = bootstraps[self.u2(pool[i], 1)]
                name, desc = nats[self.u2(pool[i], 3)]
                handle = self.u2(pool[bsm], 2)  # MethodHandle -> its Methodref
                if tag(i) == 18 and class_names[self.u2(pool[handle], 1)] == LAMBDA_FACTORY:
                    interface = desc[desc.index(")") + 2:-1]
                    erased = self.text(self.u2(pool[args[0]], 1))  # the interface method's MethodType
                    name = remap.member(remap.methods, interface, name, erased)
                indy.append((i, name, remap.type(desc)))
        for i, name, desc in indy:
            self.put(pool[i], 3, nat(name, desc))
        for i in range(1, count):
            if tag(i) == 16:
                self.retext(pool[i], 1, remap.type)
        for i in class_names:
            self.retext(pool[i], 1, remap.cls)

        # Declarations and signatures.
        def signatures(attributes):
            for name, start, _ in attributes:
                if name == "Signature":
                    self.retext(body, start, remap.type)

        for is_method, at in members:
            name, desc = self.text(self.u2(body, at + 2)), self.text(self.u2(body, at + 4))
            if is_method:
                new = remap.declared(own, name, desc, self.u2(body, at))
            else:
                new = remap.fields.get((own, name, desc), name)
            if new != name:
                self.put(body, at + 2, self.utf(new))
            self.retext(body, at + 4, remap.type)
            signatures(self.attributes(at + 6)[0])
        signatures(class_attributes)
        return remap.cls(own)

    def data(self):
        entries = b"".join(bytes(e) for e in self.pool if e is not None)
        return self.head + struct.pack(">H", len(self.pool)) + entries + bytes(self.body)


def main():
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    remap = Remap(sys.argv[2])
    with zipfile.ZipFile(sys.argv[1]) as source:
        names = [n for n in source.namelist() if n.endswith(".class")]
        taken = {remap.cls(n[:-6]) for n in names if n[:-6] in remap.classes}
        for n in names:
            old = n[:-6]
            if old not in remap.classes and old in taken:
                remap.classes[old] = old + "_new"
        with zipfile.ZipFile(sys.argv[3], "w", zipfile.ZIP_DEFLATED, compresslevel=1) as out:
            written = set()
            for entry in source.namelist():
                if entry.endswith("/") or re.match(r"META-INF/.*\.(SF|RSA|DSA)$", entry):
                    continue
                data = source.read(entry)
                if entry.endswith(".class"):
                    c = ClassBytes(data)
                    name = c.rename(remap) + ".class"
                    if entry.startswith("META-INF/"):
                        name = entry
                    data = c.data()
                else:
                    name = entry
                if name in written:
                    sys.exit(f"VIEW_ERROR two entries called {name}")
                written.add(name)
                out.writestr(name, data)
    print("VIEW_JAR_OK", len(names), "classes ->", sys.argv[3])


if __name__ == "__main__":
    main()
