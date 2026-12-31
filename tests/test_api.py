"""Server tests: sign-in, permissions checked on the server, personal data, files and mail.

Run:  python3 -m pytest -q tests
"""
import base64
import copy
import importlib
import io
import os
import sqlite3
import sys
import tempfile

import pytest
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, ROOT)
H = {"X-Kohai": "1"}
STRONG = "Correct-Horse-9-Battery"


@pytest.fixture()
def env(monkeypatch):
    d = tempfile.mkdtemp()
    monkeypatch.setenv("KOHAI_DATA", d)
    monkeypatch.setenv("SMTP_HOST", "127.0.0.1")
    monkeypatch.setenv("SMTP_PORT", "1")
    monkeypatch.setenv("KOHAI_HOSTS", "*")
    monkeypatch.setenv("KOHAI_STATUS_CHECK", "0")  # no network in tests
    import app.config, app.db, app.main, app.mail, app.notify, app.seed, app.store, app.auth, app.media, app.quiz, app.mfa, app.content, app.video, app.orgset, app.backup, app.practice
    for m in (app.config, app.db, app.orgset, app.auth, app.media, app.video, app.mail, app.notify, app.quiz, app.content, app.practice, app.store, app.mfa, app.seed,
              app.backup, app.main):
        importlib.reload(m)
    app.db.reset_for_tests()
    pw = app.seed.ensure_initialized("Test Org", "he", "admin@test.local")
    from fastapi.testclient import TestClient
    with TestClient(app.main.app) as c:
        yield {"app": app, "pw": pw, "dir": d, "client": c}


class User:
    def __init__(self, env, name, pw):
        from fastapi.testclient import TestClient
        self.c = TestClient(env["app"].main.app)
        r = self.c.post("/api/auth/login", json={"username": name, "password": pw}, headers=H)
        self.login_status = r.status_code
        self.login_body = r.json()
        if r.status_code == 200:
            self.refresh()

    def refresh(self):
        j = self.c.get("/api/state").json()
        self.v, self.D = j["v"], j["D"]
        return self.D

    def save(self, D):
        r = self.c.post("/api/state", json={"base": self.v, "D": D}, headers=H)
        j = r.json()
        if "D" in j:
            self.v, self.D = j["v"], j["D"]
        return r.status_code, j

    def change(self, fn):
        D = copy.deepcopy(self.D)
        fn(D)
        return self.save(D)


def admin(env):
    u = User(env, "admin", env["pw"])
    assert u.login_status == 200
    st, j = u.change(lambda D: next(x for x in D["users"] if x["id"] == "p1").update(pw=STRONG, mustChange=False))
    assert st == 200, j
    return u


def add_user(a, uid, username, units, role="member", scope="org", pw="Tmp-Temporary-7731-ab"):
    def f(D):
        D["users"].append({"id": uid, "username": username, "display": username.title(), "email": f"{username}@test.local",
                           "phone": "", "units": units, "region": "", "pw": pw, "mustChange": True, "blocked": False,
                           "lang": "device", "theme": "material", "mode": "device"})
        D["assign"].append({"user": uid, "role": "member", "scope": "org"})
        if role != "member":
            D["assign"].append({"user": uid, "role": role, "scope": scope})
    return a.change(f)


def first_login(env, username, pw="Tmp-Temporary-7731-ab"):
    u = User(env, username, pw)
    assert u.login_status == 200, u.login_body
    me = next(x for x in u.D["users"] if x["username"] == username)
    st, j = u.change(lambda D: next(x for x in D["users"] if x["id"] == me["id"]).update(pw=STRONG + username[::-1], mustChange=False))
    assert st == 200, j
    u.id = me["id"]
    return u


def post(D, pid, by, unit="u1", vis="org", **kw):
    p = {"id": pid, "type": "guide", "lang": "he", "title": "כותרת " + pid, "tags": [], "unit": unit, "vis": vis,
         "by": by, "d": "3.12.2026", "votes": 0}
    p.update(kw)
    D["extra"].insert(0, p)
    return p


def jpeg_with_gps():
    im = Image.new("RGB", (40, 30), (200, 10, 10))
    exif = Image.Exif()
    exif[0x010F] = "SpyCam"  # Make
    exif[0x8825] = {1: "N", 2: (32.0, 5.0, 0.0)}  # GPS
    buf = io.BytesIO()
    im.save(buf, "JPEG", exif=exif)
    raw = buf.getvalue()
    assert b"SpyCam" in raw
    return "data:image/jpeg;base64," + base64.b64encode(raw).decode()


# ------------------------------------------------------------------ sign-in

def test_login_errors_do_not_reveal_accounts(env):
    a = User(env, "nobody", "x")
    b = User(env, "admin", "wrong")
    assert a.login_status == b.login_status == 401
    assert a.login_body["error"]["key"] == b.login_body["error"]["key"] == "srv.loginBad"


def test_csrf_header_required(env):
    r = env["client"].post("/api/auth/login", json={"username": "admin", "password": env["pw"]})
    assert r.status_code == 403


def test_lockout_after_failures(env):
    a = admin(env)
    st, _ = a.change(lambda D: D["org"].update(lockN=3, lockMin=15))
    assert st == 200
    for _ in range(2):
        assert User(env, "admin", "bad").login_body["error"]["key"] == "srv.loginBad"
    third = User(env, "admin", "bad")
    assert third.login_body["error"]["key"] == "login.locked"
    # even the right password is refused while locked
    assert User(env, "admin", STRONG).login_body["error"]["key"] == "login.locked"


def test_passwords_are_hashed_and_never_sent(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    con = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    hashes = [h for (h,) in con.execute("SELECT pw_hash FROM credentials")]
    assert all(h.startswith("$argon2") for h in hashes)
    assert "Tmp-Temporary-7731-ab" not in open(os.path.join(env["dir"], "kohai.db"), "rb").read().decode("latin1")
    for u in a.refresh()["users"]:
        assert "pw" not in u and "fails" not in u


def test_forced_change_checks_length(env):
    u = User(env, "admin", env["pw"])
    st, j = u.change(lambda D: next(x for x in D["users"] if x["id"] == "p1").update(pw="short", mustChange=False))
    assert st == 403 and "users:pwlen:length" in j["errors"]


def test_logout_ends_session(env):
    a = admin(env)
    assert a.c.post("/api/auth/logout", headers=H).status_code == 200
    assert a.c.get("/api/state").status_code == 401


# ------------------------------------------------------------------ permissions

def test_member_cannot_change_org_users_or_roles(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    st, j = d.change(lambda D: D["org"]["name"].update(en="Hacked"))
    assert st == 403
    st, j = d.change(lambda D: D["assign"].append({"user": d.id, "role": "sys_admin", "scope": "org"}))
    assert st == 403
    st, j = d.change(lambda D: D["users"].append({"id": "px", "username": "evil", "display": "Evil", "email": "e@x",
                                                  "units": ["u1"], "pw": "aaaaaaaaaaaaaaaa"}))
    assert st == 403
    # the denied save returned the server's data, unchanged
    assert d.D["org"]["name"]["en"] == "Test Org"
    st, j = d.change(lambda D: next(x for x in D["users"] if x["id"] == d.id).update(units=["u1", "u2"]))
    assert st == 403


def test_posts_belong_to_their_author(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    add_user(a, "p3", "yossi", ["u1"])
    st, _ = a.change(lambda D: post(D, "a1", "System Admin"))
    assert st == 200
    d = first_login(env, "dana")
    # a post written as someone else is saved under the real author
    st, _ = d.change(lambda D: post(D, "d1", "System Admin"))
    assert st == 200
    assert next(p for p in d.D["extra"] if p["id"] == "d1")["by"] == "Dana"
    st, j = d.change(lambda D: next(p for p in D["extra"] if p["id"] == "a1").update(title="changed"))
    assert st == 403
    st, j = d.change(lambda D: D.update(extra=[p for p in D["extra"] if p["id"] != "a1"]))
    assert st == 403
    st, _ = d.change(lambda D: next(p for p in D["extra"] if p["id"] == "d1").update(title="mine, edited"))
    assert st == 200
    # an editor may edit other people's posts
    st, _ = a.change(lambda D: D["assign"].append({"user": "p3", "role": "editor", "scope": "org"}))
    assert st == 200
    y = first_login(env, "yossi")
    st, _ = y.change(lambda D: next(p for p in D["extra"] if p["id"] == "d1").update(title="fixed by editor"))
    assert st == 200


def test_unit_posts_are_hidden_from_other_units(env):
    a = admin(env)
    a.change(lambda D: D["units"].extend([{"id": "u2", "name": {"en": "A", "he": "א"}, "parent": "u1"},
                                         {"id": "u3", "name": {"en": "B", "he": "ב"}, "parent": "u1"}]))
    add_user(a, "p2", "dana", ["u2"])
    add_user(a, "p3", "yossi", ["u3"])
    d = first_login(env, "dana")
    d.change(lambda D: post(D, "d1", "Dana", unit="u2", vis="unit"))
    d.change(lambda D: D.setdefault("comments", {}).setdefault("d1", []).append(["Dana", "secret note"]))
    y = first_login(env, "yossi")
    assert not any(p["id"] == "d1" for p in y.D["extra"])
    assert "d1" not in y.D.get("comments", {})
    # and cannot comment on it blindly
    st, j = y.change(lambda D: D.setdefault("comments", {}).setdefault("d1", []).append(["Yossi", "hi"]))
    assert st == 403
    # the admin (org scope) sees it
    assert any(p["id"] == "d1" for p in a.refresh()["extra"])


def test_comments_and_answers_are_signed_by_the_server(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    a.change(lambda D: post(D, "q1", "System Admin", type="question"))
    d = first_login(env, "dana")
    d.change(lambda D: D.setdefault("comments", {}).setdefault("q1", []).append(["System Admin", "fake"]))
    assert d.D["comments"]["q1"][-1][:2] == ["Dana", "fake"]  # the third item is the writer's id
    d.change(lambda D: D.setdefault("answers", {}).setdefault("q1", []).append({"id": "an1", "by": "System Admin", "text": "x"}))
    assert d.D["answers"]["q1"][0]["by"] == "Dana"
    a.refresh()
    st, _ = a.change(lambda D: D["comments"]["q1"].clear())  # an admin can curate
    assert st == 200 and d.refresh()["comments"].get("q1", []) == []
    assert st == 200


def test_votes_are_personal_and_counted_for_everyone(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    add_user(a, "p3", "yossi", ["u1"])
    a.change(lambda D: post(D, "a1", "System Admin"))
    d = first_login(env, "dana")
    y = first_login(env, "yossi")
    d.change(lambda D: D["votes"].update(a1=1))
    y.change(lambda D: D["votes"].update(a1=1))
    a.refresh()
    assert next(p for p in a.D["extra"] if p["id"] == "a1")["votes"] == 2
    assert a.D["votes"] == {}
    y.refresh()
    assert next(p for p in y.D["extra"] if p["id"] == "a1")["votes"] == 1 and y.D["votes"] == {"a1": 1}
    # the count itself cannot be set from the browser
    d.change(lambda D: next(p for p in D["extra"] if p["id"] == "a1").update(votes=999))
    assert next(p for p in a.refresh()["extra"] if p["id"] == "a1")["votes"] == 2


def test_two_people_working_at_once_keep_both_changes(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    a.refresh(); d.refresh()
    st1, _ = a.change(lambda D: post(D, "a1", "System Admin"))
    st2, _ = d.change(lambda D: post(D, "d1", "Dana"))  # dana's copy did not have a1
    assert st1 == st2 == 200
    ids = {p["id"] for p in a.refresh()["extra"]}
    assert {"a1", "d1"} <= ids


def test_last_admin_cannot_be_blocked(env):
    a = admin(env)
    st, j = a.change(lambda D: next(x for x in D["users"] if x["id"] == "p1").update(blocked=True))
    assert st == 403 and "last-admin" in j["errors"]


def test_unit_manager_scope(env):
    a = admin(env)
    a.change(lambda D: D["units"].extend([{"id": "u2", "name": {"en": "A", "he": "א"}, "parent": "u1"},
                                         {"id": "u3", "name": {"en": "B", "he": "ב"}, "parent": "u1"}]))
    add_user(a, "p2", "dana", ["u2"], role="unit_admin", scope="u2")
    add_user(a, "p3", "yossi", ["u3"])
    d = first_login(env, "dana")
    st, _ = add_user(d, "p4", "ron", ["u2"])
    assert st == 200
    st, j = add_user(d, "p5", "noa", ["u3"])
    assert st == 403
    st, j = d.change(lambda D: next(x for x in D["users"] if x["id"] == "p3").update(blocked=True))
    assert st == 403


def test_blocked_user_is_signed_out(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    a.refresh()
    a.change(lambda D: next(x for x in D["users"] if x["id"] == "p2").update(blocked=True))
    assert d.c.get("/api/state").status_code == 401
    assert User(env, "dana", STRONG + "anad").login_body["error"]["key"] == "login.blocked"


# ------------------------------------------------------------------ files and mail

def test_images_lose_exif_and_need_sign_in(env):
    a = admin(env)
    st, _ = a.change(lambda D: D.setdefault("stepimg", {}).update({"g1": {"0": [jpeg_with_gps()]}}) or post(D, "g1", "System Admin"))
    assert st == 200, _
    url = a.D["stepimg"]["g1"]["0"][0]
    assert url.startswith("/api/media/")
    r = a.c.get(url)
    assert r.status_code == 200 and r.headers["content-type"] == "image/jpeg"
    assert b"SpyCam" not in r.content
    assert not Image.open(io.BytesIO(r.content)).getexif()
    from fastapi.testclient import TestClient
    assert TestClient(env["app"].main.app).get(url).status_code == 401


def test_files_are_typed_by_content(env):
    a = admin(env)
    fake = "data:image/png;base64," + base64.b64encode(b"<html><script>alert(1)</script></html>").decode()
    st, _ = a.change(lambda D: post(D, "f1", "System Admin", type="file", file={"name": "x.png", "data": fake}))
    assert st == 200
    url = next(p for p in a.D["extra"] if p["id"] == "f1")["file"]["data"]
    r = a.c.get(url)
    assert r.headers["content-type"] == "application/octet-stream"
    assert r.headers.get("content-disposition") == "attachment"


def test_new_user_and_reset_send_mail(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    a.change(lambda D: next(x for x in D["users"] if x["id"] == "p2").update(pw="Tmp-Reset-Value-9999-zz", mustChange=True))
    con = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    rows = con.execute("SELECT to_addr,subject,body FROM mail_outbox ORDER BY id").fetchall()
    assert [r[0] for r in rows] == ["dana@test.local", "dana@test.local"]
    assert "Tmp-Temporary-7731-ab" in rows[0][2] and "Tmp-Reset-Value-9999-zz" in rows[1][2]
    # the reset password works and must be changed
    u = User(env, "dana", "Tmp-Reset-Value-9999-zz")
    assert u.login_status == 200
    assert next(x for x in u.D["users"] if x["id"] == "p2")["mustChange"] is True


def test_smtp_password_is_encrypted_and_hidden(env):
    a = admin(env)
    st, _ = a.change(lambda D: D["org"].update(smtpHost="smtp.example.com", smtpPass="app-secret-123"))
    assert st == 200
    assert "smtpPass" not in a.D["org"] and a.D["org"].get("smtpPassSet") == 1
    raw = open(os.path.join(env["dir"], "kohai.db"), "rb").read()
    assert b"app-secret-123" not in raw
    assert env["app"].mail.smtp_settings()["password"] == "app-secret-123"


def test_audit_entries_are_signed_by_the_server(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    # a line from the page counts only with a real change, and it is marked as coming from the page
    d.change(lambda D: post(D, "a1", "Dana") and D["audit"].append({"ts": 1, "actor": "System Admin", "key": "ev.post", "vars": {"x": "t"}}))
    log = a.refresh()["audit"]
    e = [x for x in log if x["key"] == "ev.post"][-1]
    assert e["actor"] == "Dana" and e["ts"] > 1 and e["vars"].get("ui") == 1
    assert d.D["audit"] == []  # only administrators read the log


def test_self_delete_follows_the_settings(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    d.change(lambda D: post(D, "d1", "Dana"))
    r = d.c.post("/api/me/delete", json={"username": "dana"}, headers=H)
    assert r.status_code == 400 and r.json()["error"] == "srv.selfDelOff"
    a.refresh()
    a.change(lambda D: D["org"].update(selfDelete=1, delContent="anon"))
    assert d.c.post("/api/me/delete", json={"username": "wrong"}, headers=H).json()["error"] == "gd.typeWrong"
    assert d.c.post("/api/me/delete", json={"username": "dana"}, headers=H).status_code == 200
    D = a.refresh()
    assert not any(u["id"] == "p2" for u in D["users"])
    assert next(p for p in D["extra"] if p["id"] == "d1")["by"] != "Dana"
    assert User(env, "dana", STRONG + "anad").login_status == 401
    # the only administrator cannot delete themselves
    assert a.c.post("/api/me/delete", json={"username": "admin"}, headers=H).json()["error"] == "users.lastAdmin"


def test_display_names_stay_unique(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    st, j = a.change(lambda D: D["users"].append({"id": "p3", "username": "dana2", "display": "Dana",
                                                  "email": "d2@test.local", "units": ["u1"], "pw": "Tmp-Temporary-7731-ab"}))
    assert st == 403 and "users:displayTaken" in j["errors"], j


def test_password_sent_twice_is_not_refused(env):
    u = User(env, "admin", env["pw"])
    base_v, base_D = u.v, copy.deepcopy(u.D)
    st, _ = u.change(lambda D: next(x for x in D["users"] if x["id"] == "p1").update(pw=STRONG, mustChange=False))
    assert st == 200
    # an older copy that still holds the same password, saved again with another change
    D = copy.deepcopy(base_D)
    next(x for x in D["users"] if x["id"] == "p1").update(pw=STRONG, mustChange=False, toured=1)
    r = u.c.post("/api/state", json={"base": base_v, "D": D}, headers=H)
    assert r.status_code == 200, r.json()


def test_new_post_and_its_comment_in_one_save(env):
    a = admin(env)
    def f(D):
        post(D, "n1", "System Admin")
        D.setdefault("comments", {})["n1"] = [["System Admin", "first"]]
    st, j = a.change(f)
    assert st == 200, j
    # the server signs the comment with the admin's name, which follows the language of the organization
    assert [c[:2] for c in a.D["comments"]["n1"]] == [["מנהל המערכת", "first"]]


@pytest.mark.parametrize("field,value", [
    ("icon", "print</span><img src=x onerror=alert(1)>"),
    ("d", "<img src=x onerror=alert(1)>"),
    ("type", "guide\" onmouseover=\"alert(1)"),
    ("id", "x');alert(1);('"),
    ("unit", "u1' onclick='alert(1)"),
])
def test_fields_put_into_html_are_checked(env, field, value):
    a = admin(env)
    st, j = a.change(lambda D: post(D, "z1", "System Admin", **{field: value}))
    assert st == 403 and any(e.startswith("invalid:") for e in j["errors"]), j


def test_step_icons_and_pictures_are_checked(env):
    a = admin(env)
    st, j = a.change(lambda D: post(D, "z1", "System Admin", steps=[["x\"><script>", "t", "d"]]))
    assert st == 403
    st, j = a.change(lambda D: next(u for u in D["users"] if u["id"] == "p1").update(photo="javascript:alert(1)"))
    assert st == 403
    # HTML in text people type is refused on the server (no code in free text); other signs are kept
    st, j = a.change(lambda D: post(D, "z2", "System Admin", title="<b>bold</b>"))
    assert st == 403 and any(e.startswith("code:") for e in j["errors"])
    a.refresh()
    st, _ = a.change(lambda D: post(D, "z3", "System Admin", title="bold & \"quotes\" and a < b"))
    assert st == 200 and next(p for p in a.D["extra"] if p["id"] == "z3")["title"] == "bold & \"quotes\" and a < b"


def test_files_follow_the_visibility_of_their_post(env):
    a = admin(env)
    a.change(lambda D: D["units"].extend([{"id": "u2", "name": {"en": "A", "he": "א"}, "parent": "u1"},
                                         {"id": "u3", "name": {"en": "B", "he": "ב"}, "parent": "u1"}]))
    add_user(a, "p2", "dana", ["u2"])
    add_user(a, "p3", "yossi", ["u3"])
    d = first_login(env, "dana")
    st, _ = d.change(lambda D: post(D, "d1", "Dana", unit="u2", vis="unit") and None
                     or D.setdefault("stepimg", {}).update({"d1": {"0": [jpeg_with_gps()]}}))
    assert st == 200, _
    url = d.D["stepimg"]["d1"]["0"][0]
    assert d.c.get(url).status_code == 200
    y = first_login(env, "yossi")
    assert y.c.get(url).status_code == 404  # outside the unit: as if it did not exist
    assert a.c.get(url).status_code == 200  # the administrator sees every unit


def test_new_password_ends_other_sessions(env):
    u1 = User(env, "admin", env["pw"])
    u2 = User(env, "admin", env["pw"])
    st, _ = u1.change(lambda D: next(x for x in D["users"] if x["id"] == "p1").update(pw=STRONG, mustChange=False))
    assert st == 200
    assert u1.c.get("/api/state").status_code == 200
    assert u2.c.get("/api/state").status_code == 401


def test_page_has_security_headers(env):
    r = env["client"].get("/")
    assert "frame-ancestors" in r.headers["content-security-policy"]
    assert r.headers["x-content-type-options"] == "nosniff"


def test_many_failures_from_one_address_are_slowed(env):
    codes = [User(env, f"nobody{i}", "x").login_status for i in range(31)]
    assert codes[-1] == 429


def test_backup_keeps_database_and_files_but_not_the_key(env):
    import zipfile
    a = admin(env)
    a.change(lambda D: D.setdefault("stepimg", {}).update({"g1": {"0": [jpeg_with_gps()]}}) or post(D, "g1", "System Admin"))
    env["app"].mail.encrypt_secret("x")  # creates the key file
    from app import backup
    importlib.reload(backup)
    out = backup.run_backup()
    names = zipfile.ZipFile(out).namelist()
    # the key stays on the machine: with it, a backup would reveal the mail server password
    assert "kohai.db" in names and "secret256.key" not in names and any(n.startswith("media/") for n in names)
    for i in range(16):
        (backup.BACKUP_DIR / f"kohai-2000-01-{i:02d}_0000.zip").write_bytes(b"x")
    backup.run_backup()
    assert len(list(backup.BACKUP_DIR.glob("kohai-*.zip"))) == 8


def test_backup_without_media_when_the_org_turns_it_off(env):
    import zipfile
    a = admin(env)
    a.change(lambda D: D.setdefault("stepimg", {}).update({"g1": {"0": [jpeg_with_gps()]}}) or post(D, "g1", "System Admin"))
    st, j = a.change(lambda D: D["org"].update({"backupMedia": 0}))
    assert st == 200, j
    from app import backup
    importlib.reload(backup)
    names = zipfile.ZipFile(backup.run_backup()).namelist()
    assert "kohai.db" in names and not any(n.startswith("media/") for n in names)


def test_forwarded_address_only_from_a_listed_proxy(env):
    from types import SimpleNamespace as NS
    m = env["app"].main
    def req(peer, xff):
        return NS(client=NS(host=peer), headers={"x-forwarded-for": xff} if xff else {})
    # nothing listed: the header is ignored
    assert m.client_ip(req("10.0.0.5", "1.2.3.4")) == "10.0.0.5"
    a = admin(env)
    st, j = a.change(lambda D: D["org"].update({"proxyIps": "not-an-ip"}))
    assert st != 200 or "org:proxy" in str(j)
    st, j = a.change(lambda D: D["org"].update({"proxyIps": "10.0.0.5, 172.18.0.0/16"}))
    assert st == 200, j
    env["app"].orgset.forget()
    assert m.client_ip(req("10.0.0.5", "1.2.3.4")) == "1.2.3.4"
    # a client that writes its own header in front: the address the proxy added (rightmost) counts
    assert m.client_ip(req("10.0.0.5", "9.9.9.9, 1.2.3.4")) == "1.2.3.4"
    # two proxies in a row, both listed
    assert m.client_ip(req("10.0.0.5", "1.2.3.4, 172.18.0.7")) == "1.2.3.4"
    # someone who is not the proxy cannot pick an address
    assert m.client_ip(req("8.8.8.8", "1.2.3.4")) == "8.8.8.8"
    # garbage from the proxy: fall back to the proxy itself
    assert m.client_ip(req("10.0.0.5", "junk")) == "10.0.0.5"


def test_page_carries_a_store_id_and_drops_an_unknown_cookie(env):
    c = env["client"]
    r = c.get("/")
    assert '"inst":' in r.text and "inf-inst" in r.text  # the id and the script that clears old browser data
    sid = env["app"].main.store_id()
    assert sid and env["app"].db.get_meta("store_id") == sid
    c.cookies.set(env["app"].auth.COOKIE, "from-an-old-installation")
    r2 = c.get("/")
    sc = r2.headers.get("set-cookie", "")
    assert env["app"].auth.COOKIE in sc and ("Max-Age=0" in sc or "expires=" in sc.lower())


def test_log_lines_with_names_are_accepted(env):
    a = admin(env)
    st, j = a.change(lambda D: D["audit"].append({"ts": 1, "key": "ev.assign", "vars": {"user": "דנה לוי", "role": "x y"}}))
    assert st == 200, j


def test_first_admin_name_follows_the_language():
    """The first administrator was "System Admin" even in a Hebrew organization"""
    from app import seed
    assert seed.initial_master("ארגון", "he", "a@b.example")["users"][0]["display"] == "מנהל המערכת"
    assert seed.initial_master("Org", "en", "a@b.example")["users"][0]["display"] == "System Admin"


def test_new_categories_are_for_any_team():
    """General categories, fewer technician-only ones"""
    from app import seed
    ids = [c["id"] for c in seed.initial_master("Org", "en", "a@b.example")["cats"]]
    assert {"general", "proc", "equip", "safety"} <= set(ids) and not {"cctv", "cable", "card"} & set(ids)


def test_a_post_in_the_trash_takes_no_comment_or_answer(env):
    """The page hid the box, but the server still took a comment on a binned post."""
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    a.change(lambda D: post(D, "q9", "System Admin", type="question"))
    st, j = a.change(lambda D: D.setdefault("trash", {}).update(q9={"at": 1}))
    assert st == 200, j
    d = first_login(env, "dana")
    st, j = d.change(lambda D: D.setdefault("comments", {}).setdefault("q9", []).append(["Dana", "hi"]))
    assert st == 403
    st, j = d.change(lambda D: D.setdefault("answers", {}).setdefault("q9", []).append({"id": "an9", "text": "x"}))
    assert st == 403
