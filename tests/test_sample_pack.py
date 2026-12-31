"""The sample pack: loading it and taking it away.
"""
from test_api import H, admin, env  # noqa: F401


def _ids(a):
    a.refresh()
    return [p["id"] for p in a.D.get("extra", [])]


def test_the_sample_is_removed_everywhere(env):
    a = admin(env)
    before = _ids(a)
    r = a.c.post("/api/admin/sample", json={"op": "load"}, headers=H)
    assert r.status_code == 200, r.text
    loaded = [i for i in _ids(a) if i not in before]
    assert loaded and all(i.startswith("smp-") for i in loaded)
    a.refresh()
    assert any(it.get("ref") in loaded for it in a.D.get("path", []))
    r = a.c.post("/api/admin/sample", json={"op": "remove"}, headers=H)
    assert r.status_code == 200, r.text
    after = _ids(a)
    assert not [i for i in after if i.startswith("smp-")], after
    a.refresh()
    assert not [it for it in a.D.get("path", []) if str(it.get("ref", "")).startswith("smp-")]


def test_the_sample_is_removed_even_when_its_list_was_lost(env):
    a = admin(env)
    assert a.c.post("/api/admin/sample", json={"op": "load"}, headers=H).status_code == 200
    with env["app"].main.db.tx() as c:  # the list of what was loaded, gone (a restore, an older version)
        env["app"].main.db.set_meta(c, "sample_ids", "{}")
    r = a.c.post("/api/admin/sample", json={"op": "remove"}, headers=H)
    assert r.status_code == 200, r.text
    assert not [i for i in _ids(a) if i.startswith("smp-")]
    # nothing left: said, not a silent "done"
    assert a.c.post("/api/admin/sample", json={"op": "remove"}, headers=H).json().get("error") == "sample:none"
