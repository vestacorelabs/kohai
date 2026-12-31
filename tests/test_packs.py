"""Content packs: every pack on the server is whole (keys that point somewhere, practice sets the server accepts)."""
import json, pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from test_api import env  # noqa: F401,E402  (a fixture)
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from app import practice

DIR = pathlib.Path(__file__).resolve().parents[1] / "web" / "packs"


def test_packs_are_whole():
    files = sorted(DIR.glob("*.json"))
    assert files
    for f in files:
        p = json.loads(f.read_text(encoding="utf-8"))
        assert p["id"] == f.stem and p["title"]["he"] and p["title"]["en"]
        cats = {c["key"] for c in p["cats"]}
        posts = {x["key"]: x for x in p["posts"]}
        drills = {x["key"]: x for x in p["drills"]}
        for x in posts.values():
            assert x["cat"] in cats and x["steps"] and x["links"] and all(not s[2][:1].isascii() or not s[2][:1].isalnum() for s in x["steps"])
        for x in drills.values():
            assert x["cat"] in cats
            practice.clean({"cats": [], "drills": []}, {"cat": "", "title": x["title"], "desc": x.get("desc", ""), "items": x["items"]})
        for x in p["path"]:
            assert x["stage"] in ("day", "week", "month")
            assert x.get("post") in posts or x.get("drill") in drills or x.get("he")


def test_load_answer_remove(env):
    """Loading copies guides, practice and the path; every practice set of the pack can be answered right; removing
    takes it all out. Found: only the last practice set kept its answers."""
    from test_api import H, add_user, admin, first_login
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    r = a.c.post("/api/packs/it-field/load", json={"target": "unit:u1"}, headers=H).json()
    assert r["ok"] and r["posts"] == 10 and r["drills"] == 2
    assert a.c.post("/api/packs/it-field/load", json={"target": "org"}, headers=H).json()["error"] == "pack:loaded"
    d = first_login(env, "dana")
    pack = json.loads((DIR / "it-field.json").read_text(encoding="utf-8"))
    for pd in pack["drills"]:
        dr = next(x for x in d.D["drills"] if x["title"] == pd["title"])
        one = next((it, src) for it, src in zip(dr["items"], pd["items"]) if src["t"] in ("one", "tf"))
        res = d.c.post(f"/api/drill/{dr['id']}/check", json={"answers": {one[0]["id"]: one[1]["key"]}}, headers=H).json()
        assert res["res"][one[0]["id"]] is True, pd["key"]
    assert a.c.post("/api/packs/it-field/remove", headers=H).json()["ok"]
    a.refresh()
    assert not [p for p in a.D["extra"] if p.get("pack")] and not (a.D.get("paths") or {}).get("unit:u1")


def test_a_pack_for_a_unit_keeps_the_path_its_people_followed(env):
    """A unit with no path of its own followed the organization's: the pack's items alone replaced it."""
    from test_api import H, admin
    a = admin(env)
    st, j = a.change(lambda D: D.update(path=[{"id": "o1", "stage": "day", "kind": "note", "he": "ברוכים הבאים", "en": "Welcome"}]))
    assert st == 200, j
    assert a.c.post("/api/packs/it-field/load", json={"target": "unit:u1"}, headers=H).json()["ok"]
    a.refresh()
    ids = [x["id"] for x in a.D["paths"]["unit:u1"]]
    assert ids[0] == "o1" and len(ids) > 1          # the organization's item first, the same id, then the pack's
    assert a.c.post("/api/packs/it-field/remove", headers=H).json()["ok"]
    a.refresh()
    assert not (a.D.get("paths") or {}).get("unit:u1")    # back to following the organization's path
