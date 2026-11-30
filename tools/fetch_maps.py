"""Fetches only the Windows and Linux name tables (map.json, remap 6.1.4 -> platform) out of BML's release ZIPs
with HTTP range requests (about 50 MB of traffic per platform for the ZIP index, a few MB kept), and checks
their hashes against map.json. Normally called by check-platforms.sh, only when the cache is missing.

  python3 -I fetch_maps.py <BML version> <target folder>
"""
import io, sys, re, os, json, hashlib, zipfile, urllib.request
class Remote(io.RawIOBase):
    def __init__(s, url):
        r = urllib.request.urlopen(urllib.request.Request(url, headers={"Range": "bytes=0-0", "User-Agent": "map-check"}))
        s.url = url; s.size = int(r.headers["Content-Range"].split("/")[1]); s.pos = 0; s.got = 0
    def seekable(s): return True
    def readable(s): return True
    def tell(s): return s.pos
    def seek(s, o, w=0):
        s.pos = o if w == 0 else s.pos + o if w == 1 else s.size + o; return s.pos
    def readinto(s, b):
        if s.pos >= s.size: return 0
        end = min(s.size, s.pos + len(b)) - 1
        r = urllib.request.urlopen(urllib.request.Request(s.url, headers={"Range": f"bytes={s.pos}-{end}", "User-Agent": "map-check"}))
        assert r.status == 206
        d = r.read(); b[:len(d)] = d; s.pos += len(d); s.got += len(d); return len(d)
version, out = sys.argv[1], sys.argv[2]
for plat in ("windows", "linux"):
    raw = Remote(f"https://github.com/shaboogen-dev/Patchbay/releases/download/{version}/BML-{version}-{plat}.zip")
    z = zipfile.ZipFile(io.BufferedReader(raw, 1 << 16))
    n = 0
    for name in z.namelist():
        m = re.search(r"maps/(%s-[^/]+)/(map\.json|remap/macos-6\.1\.4__%s-[^/]+\.tsv\.gz)$" % (plat, plat), name)
        if not m: continue
        dst = os.path.join(out, m.group(1), m.group(2)); os.makedirs(os.path.dirname(dst), exist_ok=True)
        open(dst, "wb").write(z.read(name)); n += 1
    print(plat, "files", n, "bytes fetched", raw.got)
bad = 0
for d in sorted(os.listdir(out)):
    mj = open(os.path.join(out, d, "map.json")).read()
    for f in os.listdir(os.path.join(out, d, "remap")):
        h = hashlib.sha256(open(os.path.join(out, d, "remap", f), "rb").read()).hexdigest()
        ok = h in mj; bad += not ok; print(d, f, "hash ok" if ok else "HASH NOT FOUND")
sys.exit(bad)
