"""Rebuilds prefixes.txt from the keys SiteText.kt holds (the list had gone stale: 2,013 keys from the listed
prefixes against 3,038 in the file). A prefix is listed when every site key under it is in the file; otherwise its
longer prefixes, down to single keys.

  python3 site_i18n.py "*" /tmp/all.json http://127.0.0.1:8611/
  python3 mk_prefixes.py /tmp/all.json ../app/src/main/java/org/vestacorelabs/kohai/SiteText.kt prefixes.txt
"""
import json, re, sys
site = set(json.load(open(sys.argv[1], encoding="utf-8"))["he"])
want = set(re.findall(r'm\["s\.([^"]+)"\]', open(sys.argv[2], encoding="utf-8").read()))
gone = sorted(want - site)
want &= site
out = []


def walk(prefix, keys):
    """keys: the site keys that start with prefix"""
    if keys <= want:
        out.append(prefix); return
    if not keys & want:
        return
    nxt = {}
    for k in keys:
        rest = k[len(prefix):]
        m = re.match(r"[^.:]*[.:]", rest)
        nxt.setdefault(prefix + (m.group(0) if m else rest), set()).add(k)
    for p in sorted(nxt):
        if p == prefix:  # cannot split further: single keys
            out.extend(sorted(nxt[p] & want))
        else:
            walk(p, nxt[p])


tops = {}
for k in site:
    m = re.match(r"[^.:]*[.:]", k)
    tops.setdefault(m.group(0) if m else k, set()).add(k)
for p in sorted(tops):
    walk(p, tops[p])
got = {k for k in site if any(k.startswith(p) for p in out)}
assert want <= got, sorted(want - got)[:10]
more = sorted(got - want)  # a single key listed as a prefix also takes the keys that begin with it
open(sys.argv[3], "w", encoding="utf-8").write(",".join(out) + "\n")
print(len(out), "prefixes give", len(got), "keys,", len(more), "more than the file", more[:8], ";", len(gone), "keys in the file are no longer on the site", gone[:12])
