"""What a page may receive for each kind of person, and other rules that must not break again."""
from test_api import H, STRONG, User, add_user, admin, env, first_login, post  # noqa: F401  (env is a fixture)
from test_security import org_with_units

# What a signed-in page may receive, per kind of person. A new key in the data reaches nobody until
# app/store.py VIEW_KEYS names it and this list is updated.
COMMON = {"answers", "assign", "audit", "avotes", "cats", "comments", "dassign", "dreview", "extra", "follows", "inbox",
          "marks", "mentor", "misses", "notes", "onboard", "org", "pcat", "quiz", "recent", "regions", "reviews", "roles",
          "seq", "solved", "units", "users", "v10", "v11", "v8", "v9", "votes"}
OPTIONAL = {"accept", "trash", "over", "stepimg", "pextra", "pnotes", "steps", "opened", "nread", "learn", "path",
            "paths", "drills", "drillres", "logos", "pw10"}
KEYS = {"admin": COMMON | {"status"}, "dana": COMMON, "yossi": COMMON}
WAITING = {"answers", "assign", "audit", "avotes", "cats", "comments", "extra", "follows", "inbox", "marks", "mentor",
           "misses", "onboard", "org", "path", "pcat", "quiz", "recent", "regions", "reviews", "roles", "seq", "solved",
           "units", "users", "v10", "v11", "v8", "v9", "votes", "waiting"}


def _people(env):
    a = org_with_units(env)
    a.change(lambda D: post(D, "g1", "System Admin", title="Printer driver"))
    return a, first_login(env, "dana"), first_login(env, "yossi")


def test_each_kind_of_person_gets_the_listed_keys(env):
    a, d, y = _people(env)
    from app import db
    m = db.load_master()
    m["somethingNew"] = {"secret": 1}  # a key added later by mistake reaches nobody
    m["packs"] = {"x": {"by": "Admin"}}
    with db.tx() as c:
        db.save_master(c, m, ["somethingNew", "packs"])
        db.set_meta(c, "version", db.version() + 1)
    for name, u in (("admin", a), ("dana", d), ("yossi", y)):
        u.refresh()
        got = set(u.D)
        assert KEYS[name] <= got, (name, KEYS[name] - got)
        assert got <= KEYS[name] | OPTIONAL, (name, got - KEYS[name] - OPTIONAL)
    add_user(a, "p9", "temp", ["u4"])
    w = User(env, "temp", "Tmp-Temporary-7731-ab")
    assert set(w.D) <= WAITING | OPTIONAL and w.D["waiting"] == 1


def test_searches_that_found_nothing_go_to_editors_only(env):
    a, d, y = _people(env)
    # an employee records a search through the server; the list is not sent to him
    r = y.c.post("/api/miss", json={"q": "vpn token reset"}, headers=H).json()
    assert r["logged"] == 1
    y.refresh()
    assert y.D["misses"] == []
    a.refresh()
    assert "vpn token reset" in a.D["misses"]
    d.refresh()
    assert "vpn token reset" in d.D["misses"]  # dana manages people, so she sees the gaps screen
    # a search that the page would have found is not a gap
    assert y.c.post("/api/miss", json={"q": "printer"}, headers=H).json()["logged"] == 0
    # code, or text that is too long, is not kept
    for q in ("<svg onload=alert(1)>", "x" * 500, "ab"):
        assert y.c.post("/api/miss", json={"q": q}, headers=H).json()["logged"] == 0
    # free text in a save is ignored: the list is the server's
    before = list(a.D["misses"])
    st, j = y.change(lambda D: D["misses"].append("anything I like"))
    assert st == 200, j
    a.refresh()
    assert a.D["misses"] == before
    # typing on replaces the shorter search
    y.c.post("/api/miss", json={"q": "vpn token reset now"}, headers=H)
    a.refresh()
    assert "vpn token reset now" in a.D["misses"] and "vpn token reset" not in a.D["misses"]
    # the page of a signed-out visitor, and one without the header, cannot add
    from fastapi.testclient import TestClient
    assert TestClient(env["app"].main.app).post("/api/miss", json={"q": "abc def"}, headers=H).status_code == 401
    assert y.c.post("/api/miss", json={"q": "abc def"}).status_code == 403


def test_a_public_network_account_gets_no_learning_material_or_gaps(monkeypatch):
    import test_pubnet
    gen = test_pubnet.pubenv.__wrapped__(monkeypatch) if hasattr(test_pubnet.pubenv, "__wrapped__") else None
    env_ = next(gen) if gen else None
    if env_ is None:
        import pytest
        pytest.skip("fixture not callable here")
    c, r = test_pubnet._register(env_, "Pub Person", "pub@mail.example")
    assert r.status_code == 200, r.text
    D = c.get("/api/state").json()["D"]
    got = set(D)
    assert got <= COMMON | OPTIONAL | {"status"}, got - COMMON - OPTIONAL
    assert D["misses"] == [] and D["quiz"] == {} and not {"drills", "paths", "dassign", "dreview"} & got
    assert c.post("/api/miss", json={"q": "abc def ghi"}, headers=H).json()["logged"] == 0


def test_media_is_checked_each_time_and_leaves_the_cache_at_sign_out(env):
    """A picture is kept by the browser, but shown only after the server agrees (304), and sign-out clears it."""
    from test_api import jpeg_with_gps
    a = admin(env)
    st, _ = a.change(lambda D: D.setdefault("stepimg", {}).update({"g1": {"0": [jpeg_with_gps()]}}) or post(D, "g1", "System Admin"))
    assert st == 200, _
    url = a.D["stepimg"]["g1"]["0"][0]
    r = a.c.get(url)
    assert r.status_code == 200 and r.headers["cache-control"] == "private, no-cache" and r.headers["etag"]
    again = a.c.get(url, headers={"If-None-Match": r.headers["etag"]})
    assert again.status_code == 304 and not again.content and again.headers["etag"] == r.headers["etag"]
    assert a.c.get(url, headers={"If-None-Match": '"other"'}).status_code == 200
    from fastapi.testclient import TestClient
    assert TestClient(env["app"].main.app).get(url, headers={"If-None-Match": r.headers["etag"]}).status_code == 401
    out = a.c.post("/api/auth/logout", headers=H)
    assert out.headers["clear-site-data"] == '"cache"'


def test_container_has_resource_limits_and_upload_writes_off_the_loop():
    """The container has memory, processor and process limits, and an upload is written off the event loop."""
    import inspect
    import pathlib
    import yaml
    from app import main
    app_ = yaml.safe_load((pathlib.Path(main.__file__).parent.parent / "docker-compose.yml").read_text())["services"]["app"]
    assert app_["mem_limit"] and app_["cpus"] and app_["pids_limit"]
    src = inspect.getsource(main.upload_video)
    assert "run_in_threadpool(fh.write" in src and "fh.write(chunk)" not in src


def test_a_written_answer_checked_by_the_person_is_marked_apart(env):
    """Practice outside onboarding with a written answer passes as before, and is marked "self" for managers."""
    a, d, y = _people(env)
    a.change(lambda D: D["cats"].append({"id": "net", "name": {"en": "Net", "he": "רשת"}}) if not any(
        c.get("id") == "net" for c in D["cats"]) else None)

    def build(title, items):
        r = a.c.post("/api/drill", json={"drill": {"cat": "net", "kind": "quiz", "title": title, "items": items}}, headers=H)
        assert r.status_code == 200, r.text
        dd = next(x for x in r.json()["D"]["drills"] if x["title"] == title)
        return dd["id"], [i["id"] for i in dd["items"]]

    did, ids = build("Write it", [{"t": "text", "q": "Explain DNS", "mode": "review"},
                                  {"t": "one", "q": "Port of DNS", "opts": ["53", "80"], "key": 0}])
    j = y.c.post(f"/api/drill/{did}/check", json={"answers": {ids[0]: "it turns names into addresses", ids[1]: 0}},
                 headers=H).json()
    assert j["pass"] is True and j["self"] == [ids[0]], j  # the learner's flow: passed, as before
    a.refresh()
    rec = a.D["drillres"]["p3"][did]
    assert rec["pass"] == 1 and rec["self"] == 1
    # a set with no written answer passes without the mark
    did2, ids2 = build("Pick it", [{"t": "one", "q": "Port of DNS", "opts": ["53", "80"], "key": 0}])
    assert y.c.post(f"/api/drill/{did2}/check", json={"answers": {ids2[0]: 0}}, headers=H).json()["pass"] is True
    a.refresh()
    assert "self" not in a.D["drillres"]["p3"][did2]


def test_log_lines_carry_the_person_id_and_the_chain_holds(env):
    """Each line keeps the id next to the name; a new name keeps the history."""
    import os
    import sqlite3
    from app import db
    a, d, y = _people(env)
    con = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    y.c.post("/api/seen", json={"post": "g1"}, headers=H)
    y.change(lambda D: D["votes"].update({"g1": 1}) or D["solved"].update({"g1": 1}))
    rows = con.execute("SELECT actor,actor_id,key FROM audit_log WHERE actor='Yossi'").fetchall()
    assert rows and all(aid == "p3" for _, aid, _k in rows), rows
    assert ("Yossi", "p3", "ev.login") in rows
    n, bad = db.verify_log()
    assert bad is None and n > 3
    # an id cannot be swapped without breaking the chain
    con.execute("UPDATE audit_log SET actor_id='p2' WHERE id=(SELECT MAX(id) FROM audit_log WHERE actor_id='p3')")
    con.commit()
    assert db.verify_log()[1] is not None
    con.execute("UPDATE audit_log SET actor_id='p3' WHERE actor_id='p2' AND actor='Yossi'")
    con.commit()
    # a new name keeps the history (the activity screen reads by id)
    before = a.c.get("/api/person/p3/activity").json()
    a.change(lambda D: next(u for u in D["users"] if u["id"] == "p3").update(display="Yosef"))
    after = a.c.get("/api/person/p3/activity").json()
    assert sum(after["kinds"].values()) >= sum(before["kinds"].values()) > 0, (before, after)
    # a line about another person's action keeps no wrong id: the name must be the signed-in person's
    assert db._actor_id("Someone Else", None) is None


def test_the_sign_in_code_page_learns_when_the_email_failed(env):
    """With no working mail server the page says the code was not sent, instead of waiting for nothing."""
    import time
    from fastapi.testclient import TestClient
    a, d, y = _people(env)
    assert a.change(lambda D: D["org"].update(mfa="all"))[0] == 200
    c = TestClient(env["app"].main.app)
    r = c.post("/api/auth/login", json={"username": "yossi", "password": STRONG + "issoy"}, headers=H).json()
    tk = r["ticket"]
    from app import mail
    import sqlite3, os
    mid = sqlite3.connect(os.path.join(env["dir"], "kohai.db")).execute("SELECT MAX(id) FROM mail_outbox").fetchone()[0]
    # the test mail server (port 1) refuses it. A sender thread left from an earlier test can take the same email
    # first and put it back in the queue (a test-only race, seen once on a slower machine): send again until it ends.
    for _ in range(25):
        mail.send_now(mid)
        st = c.post("/api/auth/mfa/state", json={"ticket": tk}, headers=H).json()
        if st.get("state") != "wait":
            break
        time.sleep(0.2)
    assert st["ok"] and st["state"] == "failed", st
    assert c.post("/api/auth/mfa/state", json={"ticket": "nope"}, headers=H).status_code == 401
    assert c.post("/api/auth/mfa/state", json={"ticket": tk}).status_code == 403
