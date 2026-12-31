"""Helpers for the content-pack writers: a step list into the stored shape, a Hebrew word first, and writing the file."""
import json, os, re
from fixrtl import fix
LAT = re.compile(r'^[A-Za-z0-9/\-~.\[]')


def S(icon, title, desc="", warn="", tip="", note="", result=""):
    return [icon, title, desc, warn, tip, note, result]


def G(key, cat, icon, title, when, tags, need, steps, links):
    for st in steps:
        for i in range(1, 7):
            r = fix(st[i])
            if r is None:
                raise SystemExit(f"starts with a Latin letter, write a Hebrew word first: {key}: {st[i][:50]}")
            st[i] = r
    return dict(key=key, cat=cat, type="guide", icon=icon, title=title, when=when, tags=tags, need=need, steps=steps,
                links=[{"t": t, "u": u} for t, u in links])


def write(pack):
    keys = {p["key"] for p in pack["posts"]} | {d["key"] for d in pack["drills"]}
    for x in pack["path"]:
        assert x.get("post", x.get("drill", "x")) in keys | {"x"}, x
    for d in pack["drills"]:
        for it in d["items"]:
            assert "<" not in json.dumps(it, ensure_ascii=False) and ">" not in json.dumps(it, ensure_ascii=False), it
    out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "web", "packs", pack["id"] + ".json")
    json.dump(pack, open(out, "w"), ensure_ascii=False, indent=1)
    print(pack["id"], len(pack["posts"]), "guides,", len(pack["drills"]), "practice sets,", len(pack["path"]), "path items")
