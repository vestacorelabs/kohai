"""The public network as a server of its own: the same code in "public" kind, and linking from an
organization through the browser, without the two servers ever talking to each other."""
import importlib
import os
import re
import sqlite3
import tempfile

import pytest

from test_api import H, STRONG, User, add_user, admin, env, first_login  # noqa: F401


@pytest.fixture()
def pubenv(monkeypatch):
    d = tempfile.mkdtemp()
    monkeypatch.setenv("KOHAI_DATA", d)
    monkeypatch.setenv("KOHAI_KIND", "public")
    monkeypatch.setenv("SMTP_HOST", "127.0.0.1")
    monkeypatch.setenv("SMTP_PORT", "1")
    monkeypatch.setenv("KOHAI_HOSTS", "*")
    monkeypatch.setenv("KOHAI_STATUS_CHECK", "0")
    import app.config, app.db, app.main, app.mail, app.notify, app.seed, app.store, app.auth, app.media, app.quiz, \
        app.mfa, app.content, app.video, app.orgset, app.backup, app.practice, app.pubnet
    for m in (app.config, app.db, app.orgset, app.auth, app.media, app.video, app.mail, app.notify, app.quiz,
              app.content, app.practice, app.pubnet, app.store, app.mfa, app.seed, app.backup, app.main):
        importlib.reload(m)
    app.db.reset_for_tests()
    pw = app.seed.ensure_initialized("Kohai Public", "he", "admin@pub.local")
    # sign-up opens with the privacy policy and the terms published, and the operator's confirmation
    with app.db.tx() as c:
        m = app.db.load_master()
        m["org"]["privacyPolicy"] = {"on": True, "ack": True}
        app.db.save_master(c, m, ["org"])
        app.db.set_meta(c, "version", app.db.version() + 1)
    from fastapi.testclient import TestClient
    with TestClient(app.main.app) as c:
        yield {"client": c, "pw": pw, "app": app, "dir": d}
    app.pubnet.forget()


def _code(env, email):
    rows = env["app"].db.q("SELECT body FROM mail_outbox WHERE to_addr=? ORDER BY id DESC", (email,))
    if not rows:
        return ""
    found = re.findall(r"\b\d{6}\b", rows[0][0])
    return found[-1] if found else ""


def _register(env, name, email, pw="Plenty-Long-Pass-5521", field="it", code=True):
    """Signs up, and with the code from the mail finishes it (the account exists only after the code)."""
    from fastapi.testclient import TestClient
    c = TestClient(env["app"].main.app)
    r = c.post("/api/pub/register", json={"name": name, "email": email, "password": pw, "field": field,
                                          "company": "NetFix", "role": "Tech", "terms": True}, headers=H)
    if not code or r.status_code != 200 or not r.json().get("pending"):
        return c, r
    k = _code(env, email)
    if not k:
        return c, r
    return c, c.post("/api/pub/register/code", json={"pending": r.json()["pending"], "code": k}, headers=H)


def _pubpost(pid, by, **kw):
    p = {"id": pid, "public": True, "field": "it", "type": "question", "lang": "en", "title": "Title " + pid,
         "tags": [], "by": by, "d": "6.12.2026", "votes": 0, "vis": "public"}
    p.update(kw)
    return p


def test_public_kind_register_confirm_then_post(pubenv):
    a = admin(pubenv)
    assert a.D["org"]["fields"] and not a.D["units"]
    # no account before the code: a wrong code, then the right one signs in, with the email confirmed
    c, r = _register(pubenv, "Dana Levi", "dana@mail.example", code=False)
    assert r.status_code == 200 and r.json()["pending"] and "D" not in r.json()
    assert c.get("/api/state").status_code in (401, 403) or not c.get("/api/state").json().get("me")
    pend = r.json()["pending"]
    assert c.post("/api/pub/register/code", json={"pending": pend, "code": "000000"}, headers=H).status_code == 400
    r = c.post("/api/pub/register/code", json={"pending": pend, "code": _code(pubenv, "dana@mail.example")}, headers=H)
    assert r.status_code == 200, r.text
    st = c.get("/api/state").json()
    me = next(x for x in st["D"]["users"] if x["display"] == "Dana Levi")
    assert me["verified"] is True and me["company"] == "NetFix"
    # the person cannot set it on himself either way
    st = c.get("/api/state").json()
    D = st["D"]
    next(x for x in D["users"] if x["id"] == me["id"])["verified"] = False
    assert c.post("/api/state", json={"base": st["v"], "D": D}, headers=H).status_code == 403
    st = c.get("/api/state").json()
    D = st["D"]
    D["extra"].insert(0, _pubpost("q1", "Dana Levi"))
    r = c.post("/api/state", json={"base": st["v"], "D": D}, headers=H)
    assert r.status_code == 200, r.text
    p = next(x for x in r.json()["D"]["extra"] if x["id"] == "q1")
    assert p["company"] == "NetFix" and p["role"] == "Tech" and p["vis"] == "public" and p["unit"] == ""
    # a post outside the fields, or not public, is refused
    st = c.get("/api/state").json()
    D = st["D"]
    D["extra"].insert(0, _pubpost("q2", "Dana Levi", field="nope"))
    assert c.post("/api/state", json={"base": st["v"], "D": D}, headers=H).status_code == 403
    D = c.get("/api/state").json()["D"]
    D["extra"].insert(0, _pubpost("q3", "Dana Levi", public=False))
    assert c.post("/api/state", json={"base": c.get("/api/state").json()["v"], "D": D}, headers=H).status_code == 403
    # another person sees the post, but not Dana's personal email
    c2, r = _register(pubenv, "Omer Haddad", "omer@mail.example")
    st2 = c2.get("/api/state").json()
    assert any(x["id"] == "q1" for x in st2["D"]["extra"])
    # and her name as she shows it: first name and initial until she chooses otherwise (pubnames.py)
    dana = next(x for x in st2["D"]["users"] if x["id"] == me["id"])
    assert "email" not in dana and "phone" not in dana
    assert dana["display"] == "@" + me["id"] and dana["shown"] == "Dana L." and "Dana Levi" not in str(st2["D"])
    # the administrator sees it, to manage the account
    a.refresh()
    assert next(x for x in a.D["users"] if x["display"] == "Dana Levi")["email"] == "dana@mail.example"


def test_public_kind_refuses_duplicates_and_floods(pubenv):
    c, r = _register(pubenv, "Dana Levi", "dana@mail.example")
    assert r.status_code == 200
    # an address that has an account gets the same answer as any other, and a mail that says so in place of a code
    r2 = _register(pubenv, "Someone Else", "DANA@mail.example", code=False)[1]
    assert r2.status_code == 200 and r2.json()["pending"] and set(r2.json()) == {"ok", "pending"}
    assert _code(pubenv, "dana@mail.example") == ""  # the last mail to Dana has no code
    assert _register(pubenv, "Dana Levi", "other@mail.example")[1].json()["error"] == "acc.nameUsed"
    assert _register(pubenv, "Short Pass", "s@mail.example", pw="short")[1].json()["error"] == "pw.why.length"
    # from one address: a few at once, then wait
    codes = [_register(pubenv, f"Person {i}", f"p{i}@mail.example")[1].status_code for i in range(6)]
    assert 429 in codes


def test_public_kind_signup_waits_for_the_policy_and_terms(pubenv):
    app = pubenv["app"]
    with app.db.tx() as c:
        m = app.db.load_master()
        m["org"]["privacyPolicy"] = {"on": True, "ack": False}
        app.db.save_master(c, m, ["org"])
        app.db.set_meta(c, "version", app.db.version() + 1)
    assert _register(pubenv, "Too Early", "e@mail.example", code=False)[1].json()["error"] == "pn.regOff"
    c = pubenv["client"]
    assert c.get("/api/kind").json()["signupPolicy"] is False  # the app says "waits for the policy", not "no mail server"
    assert "בלי אחריות" not in c.get("/terms-of-use?lang=he").text
    with app.db.tx() as cc:
        m = app.db.load_master()
        m["org"]["privacyPolicy"] = {"on": True, "ack": True, "terms": "שורה של המפעיל"}
        app.db.save_master(cc, m, ["org"])
        app.db.set_meta(cc, "version", app.db.version() + 1)
    page = c.get("/terms-of-use?lang=he").text
    assert "בלי אחריות" in page and "שורה של המפעיל" in page and "<script" not in page
    assert "זו רשת ציבורית" in c.get("/privacy-policy?lang=he").text
    assert c.get("/api/kind").json()["signupPolicy"] is True
    assert _register(pubenv, "In Time", "e@mail.example", code=False)[1].json()["pending"]


def test_public_kind_signup_needs_the_terms(pubenv):
    c, r = _register(pubenv, "No Terms", "t@mail.example", code=False)
    r = c.post("/api/pub/register", json={"name": "No Terms", "email": "t@mail.example",
                                          "password": "Plenty-Long-Pass-5521"}, headers=H)
    assert r.json()["error"] == "pn.needTerms"


def test_public_kind_fields_are_the_admins(pubenv):
    a = admin(pubenv)
    st, j = a.change(lambda D: D["org"].update(fields=[{"id": "it", "i": "lan", "name": {"he": "מחשוב"}},
                                                       {"id": "kitchen", "i": "restaurant", "name": {"en": "Kitchens"}}]))
    assert st == 200, j
    for bad in ([], [{"id": "Bad Id", "name": {"he": "x"}}], [{"id": "a", "name": {}}],
                [{"id": "a", "name": {"he": "x"}}, {"id": "a", "name": {"he": "y"}}]):
        st, j = a.change(lambda D: D["org"].update(fields=bad))
        assert st == 403, bad
    # an organization address makes no sense on a public server
    assert a.change(lambda D: D["org"].update(pubUrl="https://pub.example"))[0] == 403


def test_public_kind_link_gives_a_token_and_keeps_no_address_or_name(pubenv):
    """The public server keeps that a link exists, not the organization's address or the name there."""
    c, r = _register(pubenv, "Dana Levi", "dana@mail.example")
    assert c.post("/api/pub/link", json={"org": "javascript:alert(1)", "who": "x"}, headers=H).status_code == 400
    r = c.post("/api/pub/link", json={"org": "https://kb.org.example/?page=linked", "who": "Dana L."}, headers=H)
    j = r.json()
    assert r.status_code == 200 and len(j["token"]) >= 20 and j["org"] == "https://kb.org.example" and j["name"] == "Dana Levi"
    me = next(x for x in c.get("/api/state").json()["D"]["users"] if x["display"] == "Dana Levi")
    assert me["orglink"] and "token" not in str(me["orglink"])
    assert "kb.org.example" not in str(me["orglink"]) and "Dana L." not in str(me["orglink"])
    from app import db
    assert not db.q("SELECT 1 FROM audit_log WHERE vars LIKE '%kb.org.example%'")
    r = c.post("/api/pub/unlink", headers=H)
    assert "orglink" not in next(x for x in r.json()["D"]["users"] if x["id"] == me["id"])
    # the organization's own calls do not exist here
    assert c.post("/api/account/link/start", headers=H).status_code == 404


def test_org_kind_links_through_the_browser(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    # no public server set: nothing to link to
    assert d.c.post("/api/account/link/start", headers=H).json()["error"] == "acc.pubOff"
    assert a.change(lambda D: D["org"].update(pubUrl="not a url"))[0] == 403
    st, j = a.change(lambda D: D["org"].update(pubUrl="https://pub.example/some/page"))
    assert st == 200 and j["D"]["org"]["pubUrl"] == "https://pub.example" and j["D"]["org"]["pubBrowse"] == 1
    r = d.c.post("/api/account/link/start", headers=H).json()
    assert r["url"] == "https://pub.example" and r["state"]
    tok = "T" * 32
    # a wrong state (a link someone else started) is refused, and the state works once only
    assert d.c.post("/api/account/link", json={"token": tok, "state": "nope", "name": "Dana P"}, headers=H).status_code == 400
    st2 = d.c.post("/api/account/link/start", headers=H).json()["state"]
    r = d.c.post("/api/account/link", json={"token": tok, "state": st2, "name": "Dana P"}, headers=H)
    assert r.status_code == 200
    me = next(x for x in r.json()["D"]["users"] if x["id"] == "p2")
    assert me["pub"]["name"] == "Dana P"
    assert d.c.post("/api/account/link", json={"token": tok, "state": st2, "name": "Dana P"}, headers=H).status_code == 400
    # only a hash of the token is kept
    db = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    assert tok not in str(db.execute("SELECT value FROM meta").fetchall())
    # another member does not see the link
    add_user(a, "p3", "omer", ["u1"])
    o = first_login(env, "omer")
    assert "pub" not in next(x for x in o.D["users"] if x["id"] == "p2")
    # unlink; the old switch between accounts in one server is gone; no public posts here
    r = d.c.post("/api/account/unlink", headers=H)
    assert "pub" not in next(x for x in r.json()["D"]["users"] if x["id"] == "p2")
    assert d.c.post("/api/account/switch", json={"to": "x"}, headers=H).status_code == 410
    assert d.c.post("/api/pub/register", json={}, headers=H).status_code == 404
    d.refresh()
    st, j = d.change(lambda D: D["extra"].insert(0, {"id": "x1", "public": True, "field": "it", "type": "question",
                                                      "title": "t", "by": "Dana", "vis": "org", "unit": "u1"}))
    assert st == 403


def test_app_asks_who_and_which_kind(pubenv):
    from fastapi.testclient import TestClient
    c = TestClient(pubenv["app"].main.app)
    assert c.get("/api/kind").json()["kind"] == "public"
    assert c.get("/api/me").status_code == 401
    c, r = _register(pubenv, "Dana Levi", "dana@mail.example")
    j = c.get("/api/me").json()
    assert j["kind"] == "public" and j["me"].startswith("p")


def test_public_kind_takes_no_signups_without_a_mail_server(pubenv, monkeypatch):
    """With no mail server the code never arrives, so signing up is closed"""
    app, c = pubenv["app"], pubenv["client"]
    assert c.get("/api/kind").json()["signup"] is True
    monkeypatch.setattr(app.config, "SMTP_DEFAULT_HOST", "")
    assert c.get("/api/kind").json()["signup"] is False
    _, r = _register(pubenv, "No Mail", "nomail@example.com")
    assert r.status_code == 403 and r.json()["error"] == "pn.regOff"


def test_public_kind_summary_email_speaks_of_posts_only(pubenv):
    """No onboarding words on a public network"""
    m = pubenv["app"].mail
    assert "onboarding" not in m.t("en", "mail.digest").lower() and "חפיפה" not in m.t("he", "mail.digestDay")


def test_public_kind_members_see_no_logins_or_permissions(pubenv):
    """A member of a public network sees others as their posts show them: no user name (it is the email's first part
    and the login), no settings, and of the permissions only their own and who the admins are."""
    a = admin(pubenv)
    _register(pubenv, "Dana Levi", "dana@mail.example")
    c2, _ = _register(pubenv, "Omer Haddad", "omer@mail.example")
    D = c2.get("/api/state").json()["D"]
    dana = next(x for x in D["users"] if x.get("shown") == "Dana L.")  # the name she shows (pubnames.py)
    assert dana["username"] == dana["id"] and dana["units"] == [] and "lang" not in dana and "theme" not in dana
    assert dana["company"] == "NetFix" and dana["role"] == "Tech"
    adm = next(x for x in D["users"] if x["id"] == "p1")
    assert adm["username"] == "p1"
    me = next(x for x in D["users"] if x["display"] == "Omer Haddad")
    assert me["username"] == "omer"
    assert {x["role"] for x in D["assign"] if x["user"] != me["id"]} <= {"sys_admin"}
    # the admin still sees everything to manage the accounts
    a.refresh()
    assert next(x for x in a.D["users"] if x["display"] == "Dana Levi")["username"] == "dana"
    # and saving one's own settings still works with the shortened list
    r = c2.post("/api/state", json={"base": c2.get("/api/state").json()["v"], "partial": True,
                                    "D": {"users": [dict(x, lang="he") if x["id"] == me["id"] else x for x in D["users"]]}},
                headers=H)
    assert r.status_code == 200, r.text


def test_public_kind_basic_role_is_member_not_employee(pubenv):
    """A public network has members: the rename that gives an organization's basic role one name ("Employee") must
    not reach it."""
    a = admin(pubenv)
    a.refresh()
    assert next(r for r in a.D["roles"] if r["id"] == "member")["name"] == {"en": "Member", "he": "חבר"}


def test_public_kind_review_waits_and_hides(pubenv):
    """Settings, "an editor approves a new post": the server marks it, hides it from everyone but its
    writer and who approves it, tells the approvers, and only they take the mark off."""
    a = admin(pubenv)
    assert a.change(lambda D: D["org"].update(review=True))[0] == 200
    c, r = _register(pubenv, "Dana Levi", "dana@mail.example")
    c2, r2 = _register(pubenv, "Omer Haddad", "omer@mail.example")
    st = c.get("/api/state").json()
    D = st["D"]
    D["extra"].insert(0, _pubpost("w1", "Dana Levi"))
    r = c.post("/api/state", json={"base": st["v"], "D": D}, headers=H)
    assert r.status_code == 200, r.text
    assert next(x for x in r.json()["D"]["extra"] if x["id"] == "w1")["pending"] == 1
    assert not any(x["id"] == "w1" for x in c2.get("/api/state").json()["D"]["extra"])
    # the writer cannot take the mark off
    st = c.get("/api/state").json()
    D = st["D"]
    next(x for x in D["extra"] if x["id"] == "w1")["pending"] = 0
    assert c.post("/api/state", json={"base": st["v"], "D": D}, headers=H).status_code == 403
    # the admin was told and approves it
    a.refresh()
    assert any(n.get("k") == "postWait" for n in a.D.get("notes", []))
    st, j = a.change(lambda D: next(x for x in D["extra"] if x["id"] == "w1").update(pending=0))
    assert st == 200, j
    assert any(x["id"] == "w1" for x in c2.get("/api/state").json()["D"]["extra"])
