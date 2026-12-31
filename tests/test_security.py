"""Tests for the fixes after the security review.

Each test tries the attack that worked before the fix and checks that it is refused now.
Run:  python3 -m pytest -q tests
"""
import base64
import json
import os
import sqlite3
import time

from test_api import H, STRONG, User, add_user, admin, env, first_login, jpeg_with_gps, post  # noqa: F401


def org_with_units(env):
    """Admin, and units: u1 (top) > u2 (field), u1 > u4 (desk). Dana manages u2, Yossi is in u2, Noa is in u4."""
    a = admin(env)

    def f(D):
        D["units"] += [{"id": "u2", "name": {"en": "Field", "he": "שטח"}, "parent": "u1"},
                       {"id": "u4", "name": {"en": "Desk", "he": "מוקד"}, "parent": "u1"}]
    assert a.change(f)[0] == 200
    add_user(a, "p2", "dana", ["u2"], role="unit_admin", scope="u2")
    add_user(a, "p3", "yossi", ["u2"])
    add_user(a, "p4", "noa", ["u4"])
    return a


def denied(st, j, part):
    return st == 403 and any(part in e for e in j.get("errors", []))


# ------------------------------------------------------------------ C1, M2: who wrote it

def test_taking_another_name_does_not_give_their_posts(env):
    a = org_with_units(env)
    d = first_login(env, "dana")
    assert d.change(lambda D: post(D, "i2", "x", unit="u2", vis="unit"))[0] == 200
    n = first_login(env, "noa")
    assert "i2" not in [p["id"] for p in n.D["extra"]]
    st, j = n.change(lambda D: next(u for u in D["users"] if u["id"] == "p4").update(display="Dana"))
    assert denied(st, j, "users:displayTaken")
    n.refresh()
    assert "i2" not in [p["id"] for p in n.D["extra"]]


def test_a_new_name_moves_with_your_posts(env):
    org_with_units(env)
    y = first_login(env, "yossi")
    y.change(lambda D: post(D, "g9", "x", unit="u2"))
    y.change(lambda D: D.setdefault("comments", {}).setdefault("g9", []).append(["x", "hello"]))
    st, j = y.change(lambda D: next(u for u in D["users"] if u["id"] == "p3").update(display="Yossi C."))
    assert st == 200, j
    p = next(p for p in y.D["extra"] if p["id"] == "g9")
    assert p["by"] == "Yossi C." and p["byId"] == "p3"
    assert y.D["comments"]["g9"][-1][:2] == ["Yossi C.", "hello"]
    # the old name is free now, and taking it gives nothing
    n = first_login(env, "noa")
    assert n.change(lambda D: next(u for u in D["users"] if u["id"] == "p4").update(display="Yossi"))[0] == 200
    n.refresh()
    st, j = n.change(lambda D: next(p for p in D["extra"] if p["id"] == "g9").update(title="mine now"))
    assert denied(st, j, "extra:change")


def test_a_post_cannot_be_moved_to_another_name(env):
    org_with_units(env)
    y = first_login(env, "yossi")
    y.change(lambda D: post(D, "i1", "x", unit="u2"))
    st, j = y.change(lambda D: next(p for p in D["extra"] if p["id"] == "i1").update(by="System Admin"))
    assert denied(st, j, "extra:by")


def test_a_post_never_becomes_public(env):
    org_with_units(env)
    y = first_login(env, "yossi")
    y.change(lambda D: post(D, "p1", "x", unit="u2"))
    st, j = y.change(lambda D: next(p for p in D["extra"] if p["id"] == "p1").update(public=True))
    assert denied(st, j, "extra:public")


# ------------------------------------------------------------------ C2: roles inside your own units

def test_a_unit_manager_cannot_reach_beyond_his_unit(env):
    org_with_units(env)
    d = first_login(env, "dana")
    for a_ in ({"user": "p2", "role": "unit_admin", "scope": "u1"},
               {"user": "p3", "role": "unit_admin", "scope": "u4"},
               {"user": "p2", "role": "editor", "scope": "u4"}):
        st, j = d.change(lambda D: D["assign"].append(a_))
        assert st == 403, (a_, j)
    # inside the unit it works
    st, j = d.change(lambda D: D["assign"].append({"user": "p3", "role": "editor", "scope": "u2"}))
    assert st == 200, j
    # and a person cannot be moved into another unit by him
    st, j = d.change(lambda D: next(u for u in D["users"] if u["id"] == "p3").update(units=["u2", "u4"]))
    assert denied(st, j, "users:units")
    # nor can he reset the password of someone outside his units
    st, j = d.change(lambda D: next((u for u in D["users"] if u["id"] == "p4"), {}).update(pw="Chosen-123456789"))
    assert st == 403 or "p4" not in [u["id"] for u in d.D["users"]]


# ------------------------------------------------------------------ C3: temporary passwords

def test_a_temporary_password_opens_only_the_password_page(env):
    a = org_with_units(env)
    a.change(lambda D: post(D, "g1", "x", unit="u1"))
    n = User(env, "noa", "Tmp-Temporary-7731-ab")
    assert n.login_status == 200
    assert n.D["extra"] == [] and [u["id"] for u in n.D["users"]] == ["p4"]
    st, j = n.change(lambda D: D.setdefault("votes", {}).update({"g1": 1}) or D["extra"].append({"id": "z", "title": "x"}))
    assert denied(st, j, "mustChange")
    assert n.c.post("/api/seen", json={"post": "g1"}, headers=H).status_code == 403
    st, j = n.change(lambda D: next(u for u in D["users"] if u["id"] == "p4").update(pw=STRONG + "n", mustChange=False))
    assert st == 200, j
    n.refresh()
    assert any(p["id"] == "g1" for p in n.D["extra"])


def test_a_temporary_password_expires(env):
    a = org_with_units(env)
    db = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    db.execute("UPDATE credentials SET temp_set=? WHERE user_id='p4'", (int(time.time()) - 73 * 3600,))
    db.commit()
    n = User(env, "noa", "Tmp-Temporary-7731-ab")
    assert n.login_status == 401 and n.login_body["error"]["key"] == "srv.tempExpired"


# ------------------------------------------------------------------ H1, M3: votes

def test_votes_are_one_per_person_and_cannot_break_the_page(env):
    a = org_with_units(env)
    a.change(lambda D: post(D, "g1", "x", unit="u1"))
    y = first_login(env, "yossi")
    assert denied(*y.change(lambda D: D.update(votes={"g1": "x"})), "votes:type")
    assert denied(*y.change(lambda D: D.update(votes={"g1": 5000})), "votes:type")
    assert y.change(lambda D: D.update(votes={"g1": 1}))[0] == 200
    # even data that slipped in earlier does not stop the page
    db = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    db.execute("INSERT OR REPLACE INTO personal(user_id,key,data) VALUES('p3','votes',?)", (json.dumps({"g1": "x"}),))
    db.commit()
    assert a.c.get("/api/state").status_code == 200


def test_a_new_answer_starts_with_no_votes(env):
    a = org_with_units(env)
    a.change(lambda D: post(D, "q1", "x", unit="u1", type="question"))
    y = first_login(env, "yossi")
    st, j = y.change(lambda D: D.setdefault("answers", {}).setdefault("q1", []).append({"id": "a1", "text": "hi", "votes": 777}))
    assert st == 200, j
    assert y.D["answers"]["q1"][-1]["votes"] == 0 and y.D["answers"]["q1"][-1]["byId"] == "p3"


# ------------------------------------------------------------------ H2: onboarding

def onboarding(env):
    a = org_with_units(env)

    def f(D):
        if not any(p.get("id") == "g1" for p in D["extra"]):
            post(D, "g1", "System Admin", byId="p1")  # a reading item points to a post the organization sees
        D["path"] = [{"id": "a1", "stage": "day", "kind": "note", "en": "n"}, {"id": "a2", "stage": "day", "kind": "read", "ref": "g1"},
                     {"id": "a5", "stage": "week", "kind": "task", "en": "t"}]
        D["onboard"] = {"p3": {}}
        D["mentor"] = {"p3": "p2"}
    st, j = a.change(f)
    assert st == 200, j
    return a


def test_onboarding_tasks_are_closed_by_the_mentor_only(env):
    onboarding(env)
    y = first_login(env, "yossi")
    assert denied(*y.change(lambda D: D["onboard"]["p3"].update(a5="done")), "onboard:self")
    assert y.change(lambda D: D["onboard"]["p3"].update(a5="wait"))[0] == 200
    assert y.change(lambda D: D["onboard"]["p3"].update(a1="done"))[0] == 200
    # reopening your own reading item is allowed, reopening an approved task is not
    assert y.change(lambda D: D["onboard"]["p3"].pop("a1"))[0] == 200
    assert denied(*y.change(lambda D: D.setdefault("pnotes", {}).setdefault("p3", {}).update(a5={"fb": "great"})), "pnotes:self")
    d = first_login(env, "dana")
    assert d.change(lambda D: D["onboard"]["p3"].update(a5="done"))[0] == 200
    y.refresh()
    assert denied(*y.change(lambda D: D["onboard"]["p3"].pop("a5")), "onboard:self")


def test_a_quiz_is_passed_only_on_the_server(env):
    onboarding(env)
    from app import quiz
    y = first_login(env, "yossi")
    # a2 is a quiz in the built page; sending "done" is refused
    assert quiz.has("a2")
    assert denied(*y.change(lambda D: D["onboard"]["p3"].update(a2="done")), "onboard:self")
    # the page never receives which answer is right
    assert "o" in y.D["quiz"]["a2"][0] and "right" not in json.dumps(y.D["quiz"])
    n = len(y.D["quiz"]["a2"])
    order = [quiz.user_order("p3", "a2", i) for i in range(len(quiz.bank()["a2"]))]  # yossi's own order
    wrong = [o.index(1) for o in order]
    r = y.c.post("/api/onboard/quiz", json={"item": "a2", "picks": wrong}, headers=H).json()
    assert r["ok"] is False and r["wrong"] == list(range(n))
    right = [o.index(0) for o in order]
    r = y.c.post("/api/onboard/quiz", json={"item": "a2", "picks": right}, headers=H).json()
    assert r["ok"] is True and r["D"]["onboard"]["p3"]["a2"] == "done"


# ------------------------------------------------------------------ H3: content check on the server

def test_the_content_check_runs_on_the_server(env):
    org_with_units(env)
    y = first_login(env, "yossi")
    st, j = y.change(lambda D: post(D, "s1", "x", unit="u2", body="the router password: Summer2026!"))
    assert denied(st, j, "content:chk.pwVal")
    st, j = y.change(lambda D: post(D, "s2", "x", unit="u2", body="customer id 123456782"))
    assert denied(st, j, "content:chk.id")
    st, j = y.change(lambda D: post(D, "s3", "x", unit="u2", body="printer at 10.0.0.25, password of the admin is in the safe"))
    assert st == 200, j


# ------------------------------------------------------------------ M1, M4, M5, L4

def test_others_get_only_what_they_need(env):
    onboarding(env)
    n = first_login(env, "noa")
    dana = next(u for u in n.D["users"] if u["id"] == "p2")
    assert "mustChange" not in dana and "blocked" not in dana
    assert "p3" not in n.D.get("onboard", {})
    d = first_login(env, "dana")
    assert "p3" in d.D["onboard"]  # dana is the mentor


def test_notes_to_others_come_only_from_editors(env):
    a = org_with_units(env)
    n = first_login(env, "noa")
    st, j = n.change(lambda D: D.setdefault("inbox", {}).update({"System Admin": [{"x": "reset at http://evil", "at": 1}]}))
    assert denied(st, j, "inbox")


def test_deleting_yourself_goes_through_the_settings(env):
    org_with_units(env)
    y = first_login(env, "yossi")
    st, j = y.change(lambda D: D.update(users=[u for u in D["users"] if u["id"] != "p3"]))
    assert denied(st, j, "users:remove-self")


def test_a_deleted_post_stays_with_who_can_restore_it(env):
    a = org_with_units(env)
    a.change(lambda D: post(D, "g5", "x", unit="u1"))
    a.change(lambda D: D.setdefault("trash", {}).update({"g5": {"at": 1, "reason": "old"}}))
    n = first_login(env, "noa")
    assert "g5" not in [p["id"] for p in n.D["extra"]]
    a.refresh()
    assert "g5" in [p["id"] for p in a.D["extra"]]


# ------------------------------------------------------------------ M7: two-step sign-in

def last_code(env):
    db = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    body = db.execute("SELECT body FROM mail_outbox ORDER BY id DESC LIMIT 1").fetchone()[0]
    import re
    return re.search(r"\b(\d{6})\b", body).group(1)


def test_two_step_sign_in_with_a_code_by_email(env):
    a = org_with_units(env)
    first_login(env, "yossi")
    a.refresh()
    assert a.change(lambda D: D["org"].update(mfa="all"))[0] == 200
    from fastapi.testclient import TestClient
    c = TestClient(env["app"].main.app)
    r = c.post("/api/auth/login", json={"username": "yossi", "password": STRONG + "issoy"}, headers=H).json()
    assert r.get("mfa") and r["ticket"] and "inf_session" not in c.cookies
    bad = c.post("/api/auth/mfa", json={"ticket": r["ticket"], "code": "000000"}, headers=H)
    assert bad.status_code == 401
    ok = c.post("/api/auth/mfa", json={"ticket": r["ticket"], "code": last_code(env), "remember": True}, headers=H)
    assert ok.status_code == 200 and c.cookies.get("inf_session") and c.cookies.get("inf_device")
    # the same device does not need a code again
    c.post("/api/auth/logout", headers=H)
    r2 = c.post("/api/auth/login", json={"username": "yossi", "password": STRONG + "issoy"}, headers=H).json()
    assert r2.get("ok") is True


def test_a_fourth_sign_in_carries_on_with_the_last_code(env):
    """After 3 codes in 15 minutes a sign-in with the right password was locked out. Now it carries
    on with the last code (no new email); asking for another code still waits."""
    a = org_with_units(env)
    first_login(env, "yossi")
    a.refresh()
    assert a.change(lambda D: D["org"].update(mfa="all"))[0] == 200
    from fastapi.testclient import TestClient
    c = TestClient(env["app"].main.app)
    login = {"username": "yossi", "password": STRONG + "issoy"}
    for _ in range(3):
        assert c.post("/api/auth/login", json=login, headers=H).json().get("mfa")
    code = last_code(env)
    db = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    n = db.execute("SELECT COUNT(*) FROM mail_outbox").fetchone()[0]
    r = c.post("/api/auth/login", json=login, headers=H).json()
    assert r.get("mfa") and r["ticket"]
    assert db.execute("SELECT COUNT(*) FROM mail_outbox").fetchone()[0] == n  # no new email
    again = c.post("/api/auth/mfa/resend", json={"ticket": r["ticket"]}, headers=H).json()
    assert (again.get("error") or {}).get("key") == "srv.mfaWait"
    # a wrong password still gets nothing
    assert not c.post("/api/auth/login", json={**login, "password": "wrong-password-1"}, headers=H).json().get("mfa")
    ok = c.post("/api/auth/mfa", json={"ticket": r["ticket"], "code": code}, headers=H)
    assert ok.status_code == 200 and c.cookies.get("inf_session")


def test_codes_that_were_used_do_not_lock_out_the_next_device(env):
    """Two-week simulation: four real sign-ins within 15 minutes (each code used) left the fourth device
    waiting 15 minutes. A used code proves the mailbox, so only codes never used count toward the limit of 3."""
    import re, time as _t
    a = org_with_units(env)
    first_login(env, "yossi")
    a.refresh()
    assert a.change(lambda D: D["org"].update(mfa="all"))[0] == 200
    from fastapi.testclient import TestClient
    login = {"username": "yossi", "password": STRONG + "issoy"}

    def newest():  # through the server's own connection
        return env["app"].main.db.q("SELECT id, body FROM mail_outbox ORDER BY id DESC LIMIT 1")[0]
    for i in range(5):  # five devices one after another, each signs in with its code
        before = newest()[0]
        c = TestClient(env["app"].main.app)
        r = c.post("/api/auth/login", json=login, headers=H).json()
        assert r.get("mfa") and r["ticket"], (i, r)
        for _ in range(40):  # the email of this sign-in (a new one each time: no "wait 15 minutes")
            mid, body = newest()
            if mid > before:
                break
            _t.sleep(0.05)
        assert mid > before, (i, "no new code email")
        code = re.search(r"\b(\d{6})\b", body).group(1)
        ok = c.post("/api/auth/mfa", json={"ticket": r["ticket"], "code": code}, headers=H)
        assert ok.status_code == 200, (i, ok.text)


def test_two_step_needs_it_for_everyone_before_short_passwords(env):
    a = admin(env)
    st, j = a.change(lambda D: D["org"].update(pwMin=8))
    assert denied(st, j, "org:pwMin")
    st, j = a.change(lambda D: D["org"].update(logDays=30))
    assert denied(st, j, "org:logDays")


# ------------------------------------------------------------------ M12: lockout per account and address

def test_someone_elsewhere_cannot_lock_you_out(env):
    from app import auth, db
    org_with_units(env)
    first_login(env, "yossi")
    m = db.load_master()
    for i in range(10):
        auth.login(m, "yossi", "wrong", "10.9.9.9")
    assert auth.login(m, "yossi", STRONG + "issoy", "10.9.9.9")[1]["key"] == "login.locked"
    user, err = auth.login(m, "yossi", STRONG + "issoy", "10.1.1.1")
    assert err is None and user["id"] == "p3"


# ------------------------------------------------------------------ M8: the log

def test_the_log_is_a_chain(env):
    a = admin(env)
    from app import db
    n, bad = db.verify_log()
    assert n > 0 and bad is None
    con = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    con.execute("UPDATE audit_log SET actor='someone else' WHERE id=(SELECT MIN(id)+1 FROM audit_log)")
    con.commit()
    assert db.verify_log()[1] is not None


def test_reading_a_post_is_logged(env):
    a = admin(env)
    a.change(lambda D: post(D, "g1", "x"))
    assert a.c.post("/api/seen", json={"post": "g1"}, headers=H).status_code == 200
    con = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    assert con.execute("SELECT COUNT(*) FROM audit_log WHERE key='ev.read'").fetchone()[0] == 1
    assert all(e["key"] != "ev.read" for e in a.refresh()["audit"])  # not in the admin page list


# ------------------------------------------------------------------ M10, L1, L3, A1, A2

def test_request_size_is_counted_without_content_length(env):
    a = admin(env)
    big = json.dumps({"base": a.v, "D": {"misses": ["x" * 1000] * 70000}}).encode()

    def chunks():
        for i in range(0, len(big), 65536):
            yield big[i:i + 65536]
    r = a.c.post("/api/state", content=chunks(), headers=H)
    assert r.status_code == 413


def test_files_of_a_refused_save_are_removed(env):
    org_with_units(env)
    y = first_login(env, "yossi")
    before = set(os.listdir(os.path.join(env["dir"], "media")))
    st, j = y.change(lambda D: D.setdefault("stepimg", {}).update({"zz": {"0": [jpeg_with_gps()]}}))
    assert st == 403
    assert set(os.listdir(os.path.join(env["dir"], "media"))) == before


def test_svg_is_downloaded_not_shown(env):
    a = admin(env)
    svg = "data:image/svg+xml;base64," + base64.b64encode(b'<svg xmlns="http://www.w3.org/2000/svg"><script>1</script></svg>').decode()
    a.change(lambda D: D.setdefault("logos", []).append({"id": "l1", "src": svg}) or True)
    url = a.D["logos"][-1]["src"]
    assert a.c.get(url).headers.get("content-disposition") == "attachment"


def test_host_names(env, monkeypatch):
    from app import config, main
    monkeypatch.setattr(config, "ALLOWED_HOSTS", ["kb.lab"])
    assert main.Guard.host_ok("kb.lab:8443") and main.Guard.host_ok("192.168.1.50:8080")
    assert not main.Guard.host_ok("evil.example") and not main.Guard.host_ok("8.8.8.8")


def test_page_is_compressed_and_fonts_are_local(env):
    c = env["client"]
    r = c.get("/", headers={"Accept-Encoding": "gzip"})
    assert r.headers.get("content-encoding") == "gzip"
    assert "fonts.googleapis" not in r.text and "fonts.googleapis" not in r.headers["content-security-policy"]
    assert c.get("/fonts/fonts.css").status_code == 200
    assert c.get("/fonts/ms-rounded.woff2").status_code == 200
    assert c.get("/fonts/../app/main.py").status_code == 404


# ------------------------------------------------------------------ M11: mail

def test_mail_password_is_never_sent_in_the_clear(env):
    a = admin(env)
    a.change(lambda D: D["org"].update(smtpHost="mail.example.com", smtpPort="25", smtpUser="u", smtpSec="none", smtpPass="secret"))
    from app import db, mail
    with db.tx() as c:
        mid = mail.queue_mail(c, "x@example.com", "s", "b")
    ok, err = mail.send_now(mid)
    assert not ok and "encryption" in err


def test_an_older_copy_without_the_writer_id_keeps_it(env):
    """The browser sends a new post again before it received the id the server gave it (a second quick save)."""
    org_with_units(env)
    y = first_login(env, "yossi")
    base = y.v
    import copy as _c
    D = _c.deepcopy(y.D)
    post(D, "n7", "Yossi", unit="u2")  # the interface signs with the shown name
    st, j = y.save(D)
    assert st == 200
    # the same post again, from the older copy, with a category
    D2 = _c.deepcopy(D)
    D2.setdefault("pcat", {})["n7"] = "print"
    r = y.c.post("/api/state", json={"base": base, "D": D2}, headers=H)
    assert r.status_code == 200, r.json().get("errors")
    p = next(p for p in r.json()["D"]["extra"] if p["id"] == "n7")
    assert p["byId"] == "p3"


def test_onboarding_states_cannot_carry_code(env):
    """A mentor could put HTML in a state, and it ran on the new hire's page."""
    onboarding(env)
    d = first_login(env, "dana")
    st, j = d.change(lambda D: D["onboard"]["p3"].update(a5='"><img src=x onerror=alert(1)>'))
    assert denied(st, j, "invalid:onboard")
    st, j = d.change(lambda D: D.setdefault("pnotes", {}).setdefault("p3", {}).update(a5={"quiz": "<b>3</b>"}))
    assert denied(st, j, "invalid:pnotes")


# ------------------------------------------------------------------

def test_free_text_never_carries_code(env):
    org_with_units(env)
    y = first_login(env, "yossi")
    for text in ("<script>alert(1)</script>", "see <img src=x onerror=alert(1)>", "click javascript:alert(1)",
                 "abc‮def", "<!-- hidden -->"):
        st, j = y.change(lambda D: post(D, "c1", "Yossi", unit="u2", body=text))
        assert st == 403 and any(e.startswith("code:") for e in j["errors"]), text
        y.refresh()
    for field in ("comments", "misses"):
        if field == "comments":
            y.change(lambda D: post(D, "c2", "Yossi", unit="u2"))
            st, j = y.change(lambda D: D.setdefault("comments", {}).setdefault("c2", []).append(["x", "<b>hi</b>"]))
        else:
            st, j = y.change(lambda D: D["misses"].append("<svg onload=alert(1)>"))
        assert st == 403 and any(e.startswith("code:") for e in j["errors"]), field
    # ordinary technical text passes
    st, j = y.change(lambda D: post(D, "c3", "Yossi", unit="u2", body="if load < 5 then restart; ping 10.0.0.1 -> ok"))
    assert st == 200, j


def test_old_text_does_not_block_new_saves(env):
    """Text stored before the rule (here written straight into the database) does not stop other changes."""
    a = admin(env)
    a.change(lambda D: post(D, "o1", "System Admin"))
    from app import db
    m = db.load_master()
    next(p for p in m["extra"] if p["id"] == "o1")["title"] = "old <b>title</b>"
    with db.tx() as c:
        db.save_master(c, m, ["extra"])
        db.set_meta(c, "version", db.version() + 1)
    a.refresh()
    assert a.change(lambda D: D["misses"].append("printer"))[0] == 200


def test_passwords_set_by_managers_follow_the_rules(env):
    a = org_with_units(env)
    for pw in ("1", "passwordpassword", "aaaaaaaaaaaaaaaaaa"):
        st, j = a.change(lambda D: next(u for u in D["users"] if u["id"] == "p3").update(pw=pw))
        assert denied(st, j, "users:pwlen"), pw
    st, j = add_user(a, "p9", "short", ["u2"], pw="Tmp-1")
    assert denied(st, j, "users:pwlen")


def test_user_names_and_emails_stay_unique(env):
    a = org_with_units(env)
    st, j = a.change(lambda D: next(u for u in D["users"] if u["id"] == "p3").update(username="noa"))
    assert denied(st, j, "users:taken")
    st, j = a.change(lambda D: next(u for u in D["users"] if u["id"] == "p3").update(email="noa@test.local"))
    assert denied(st, j, "users:taken")
    y = first_login(env, "yossi")
    st, j = y.change(lambda D: next(u for u in D["users"] if u["id"] == "p3").update(email="admin@test.local"))
    assert denied(st, j, "users:taken")


def test_changing_your_own_password(env):
    org_with_units(env)
    y = first_login(env, "yossi")
    old = STRONG + "issoy"
    r = y.c.post("/api/me/password", json={"current": "wrong", "new": "Another-Good-Pass-77"}, headers=H)
    assert r.status_code == 400 and r.json()["error"]["key"] == "srv.pwCurrent"
    r = y.c.post("/api/me/password", json={"current": old, "new": "passwordpassword"}, headers=H)
    assert r.json()["error"]["key"].startswith("pw.why.")
    other = User(env, "yossi", old)
    r = y.c.post("/api/me/password", json={"current": old, "new": "Another-Good-Pass-77"}, headers=H)
    assert r.json()["ok"] is True
    assert other.c.get("/api/state").status_code == 401  # the other session ended
    assert User(env, "yossi", "Another-Good-Pass-77").login_status == 200


def test_the_server_logs_every_change_itself(env):
    a = org_with_units(env)
    y = first_login(env, "yossi")
    y.change(lambda D: post(D, "l1", "Yossi", unit="u2"))  # the page wrote no log line
    con = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    rows = [json.loads(v) for (v,) in con.execute("SELECT vars FROM audit_log WHERE key='ev.change'")]
    assert any({"k": "extra", "op": "add", "id": "l1"}.items() <= r.items() for r in rows)
    # and it names what changed: the post's title
    assert any(r.get("id") == "l1" and r.get("t") for r in rows)
    # a line the page writes without a change is dropped, and page lines are marked
    n = con.execute("SELECT COUNT(*) FROM audit_log WHERE key='ev.approve'").fetchone()[0]
    y.change(lambda D: D["audit"].append({"key": "ev.approve", "vars": {"x": "everything"}}))
    assert con.execute("SELECT COUNT(*) FROM audit_log WHERE key='ev.approve'").fetchone()[0] == n


def test_text_has_a_size_limit(env):
    org_with_units(env)
    y = first_login(env, "yossi")
    st, j = y.change(lambda D: post(D, "big", "Yossi", unit="u2", body="A" * 70000))
    assert st == 403


def test_quiz_waits_after_three_wrong_tries(env):
    onboarding(env)
    from app import quiz
    y = first_login(env, "yossi")
    order = [quiz.user_order("p3", "a2", i) for i in range(len(quiz.bank()["a2"]))]  # yossi's own order
    wrong = [o.index(1) for o in order]
    for _ in range(3):
        y.c.post("/api/onboard/quiz", json={"item": "a2", "picks": wrong}, headers=H)
    r = y.c.post("/api/onboard/quiz", json={"item": "a2", "picks": [o.index(0) for o in order]}, headers=H)
    assert r.status_code == 429 and r.json()["error"] == "quiz:wait"


def test_sign_ins_do_not_stop_the_server(env):
    """Password checks run outside the event loop: other requests keep their speed."""
    import inspect
    from app import main
    for f in (main._login, main.post_state, main._change_password, main.onboard_quiz):
        assert not inspect.iscoroutinefunction(f)


def test_headers_on_every_answer(env):
    c = env["client"]
    r = c.get("/api/state")
    assert r.headers["cache-control"] == "no-store" and r.headers["x-content-type-options"] == "nosniff"
    assert c.get("/api/health").json() == {"ok": True}
    assert c.head("/").status_code == 200


# ---------------------------------------------------------------- Idle sign-out, headers, save rate


def _age_sessions(env, seconds):
    # through the server's own connection: a second SQLite library in one process does not share its locks
    with env["app"].db.tx() as c:
        c.execute("UPDATE sessions SET last_seen=last_seen-?", (seconds,))


def test_without_remember_me_two_idle_hours_sign_out(env):
    a = admin(env)
    assert a.c.get("/api/state").status_code == 200
    _age_sessions(env, 2 * 3600 + 60)
    assert a.c.get("/api/state").status_code == 401


def test_activity_keeps_the_session_but_background_polling_does_not(env):
    a = admin(env)
    _age_sessions(env, 3600 + 60)  # an hour and a minute idle
    assert a.c.get("/api/state", headers={"X-Kohai-Poll": "1"}).status_code == 200
    _age_sessions(env, 3600)  # the poll did not count: now over two hours
    assert a.c.get("/api/state").status_code == 401
    b = admin_again(env)
    _age_sessions(env, 3600 + 60)
    assert b.c.get("/api/state").status_code == 200  # a real request: the clock starts again
    _age_sessions(env, 3600)
    assert b.c.get("/api/state").status_code == 200


def admin_again(env):
    from test_api import User
    u = User(env, "admin", STRONG)
    assert u.login_status == 200
    return u


def test_remember_me_keeps_the_session_for_days(env):
    from fastapi.testclient import TestClient
    admin(env)
    c = TestClient(env["app"].main.app)
    r = c.post("/api/auth/login", json={"username": "admin", "password": STRONG, "remember": True}, headers=H)
    assert r.status_code == 200
    assert "max-age" in r.headers["set-cookie"].lower()
    _age_sessions(env, 3 * 86400)
    assert c.get("/api/state").status_code == 200
    d = TestClient(env["app"].main.app)
    r = d.post("/api/auth/login", json={"username": "admin", "password": STRONG}, headers=H)
    assert "max-age" not in r.headers["set-cookie"].lower()  # ends with the browser


def test_hardening_headers_on_every_answer(env):
    a = admin(env)
    for path in ("/", "/api/state", "/api/health"):
        h = a.c.get(path).headers
        assert h["cross-origin-opener-policy"] == "same-origin"
        assert h["cross-origin-resource-policy"] == "same-origin"
        assert "camera=()" in h["permissions-policy"] and "payment=()" in h["permissions-policy"]
        assert h["x-content-type-options"] == "nosniff"


def test_too_many_saves_wait_and_nothing_is_lost(env, monkeypatch):
    monkeypatch.setattr(env["app"].main, "SAVE_LIMIT", 3)
    a = admin(env)
    codes = []
    for i in range(5):
        st, j = a.change(lambda D: post(D, f"r{i}", "Admin"))
        codes.append(st)
    assert codes[:2] == [200, 200] and 429 in codes  # the admin's own password change was the first save
    a.refresh()
    assert not any(p["id"] == "r4" for p in a.D["extra"])


def test_argon2_follows_owasp_and_old_hashes_are_redone(env):
    from argon2 import PasswordHasher
    auth = env["app"].auth
    admin(env)
    with env["app"].db.tx() as c:
        c.execute("UPDATE credentials SET pw_hash=? WHERE user_id='p1'", (PasswordHasher().hash(STRONG),))
    assert admin_again(env).login_status == 200
    h = env["app"].db.q("SELECT pw_hash FROM credentials WHERE user_id='p1'")[0][0]
    assert "m=19456,t=2,p=1" in h and auth.check_password(h, STRONG)


def test_the_authenticator_app(env):
    """TOTP (RFC 6238) from an authenticator app instead of the email code."""
    import time as _t
    a = org_with_units(env)
    first_login(env, "yossi")
    from fastapi.testclient import TestClient
    from app import mfa
    # the RFC 6238 test vectors (SHA-1, 30 seconds), last 6 digits
    k = b"12345678901234567890"
    assert [mfa._hotp(k, T // 30) for T in (59, 1111111109, 1234567890, 2000000000)] == \
        ["287082", "081804", "005924", "279037"]
    c = TestClient(env["app"].main.app)
    login = {"username": "yossi", "password": STRONG + "issoy"}
    assert c.post("/api/auth/login", json=login, headers=H).json().get("ok") is True  # two-step off in the org
    assert c.get("/api/me").json()["totp"] is False
    b = c.post("/api/me/totp/begin", headers=H).json()
    assert b["ok"] and b["uri"].startswith("otpauth://totp/") and "secret=" + b["secret"] in b["uri"]
    now = lambda: mfa._hotp(mfa._key(b["secret"]), int(_t.time() // 30))
    assert c.post("/api/me/totp/confirm", json={"code": "000000" if now() != "000000" else "111111"}, headers=H).status_code == 400
    assert c.post("/api/me/totp/confirm", json={"code": now()}, headers=H).json()["ok"]
    assert c.get("/api/me").json()["totp"] is True
    db = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    assert b["secret"] not in str(db.execute("SELECT secret FROM mfa_totp").fetchall())  # kept encrypted
    # sign-in now asks for the app's code, with no email, even with two-step off in the organization
    c.post("/api/auth/logout", headers=H)
    n = db.execute("SELECT COUNT(*) FROM mail_outbox").fetchone()[0]
    r = c.post("/api/auth/login", json=login, headers=H).json()
    assert r.get("mfa") and r.get("via") == "app"
    # the code screen speaks the account's language (none chosen yet, so none is given
    assert "lang" in r and r["lang"] is None
    mdb = env["app"].main.db
    m = mdb.load_master()
    next(u for u in m["users"] if u.get("username") == "yossi")["lang"] = "he"
    with mdb.tx() as cx:
        mdb.save_master(cx, m, ["users"])
        mdb.set_meta(cx, "version", mdb.version() + 1)
    r = c.post("/api/auth/login", json=login, headers=H).json()
    assert r.get("mfa") and r.get("lang") == "he"
    assert db.execute("SELECT COUNT(*) FROM mail_outbox").fetchone()[0] == n
    assert c.post("/api/auth/mfa/state", json={"ticket": r["ticket"]}, headers=H).json()["state"] == "app"
    assert c.post("/api/auth/mfa/resend", json={"ticket": r["ticket"]}, headers=H).status_code == 400
    # the code used to turn it on was already used: the step is kept, the same code does not open twice
    used = now()
    bad = c.post("/api/auth/mfa", json={"ticket": r["ticket"], "code": used}, headers=H)
    if bad.status_code == 200:  # the clock moved to a new step between the two calls
        c.post("/api/auth/logout", headers=H)
        r = c.post("/api/auth/login", json=login, headers=H).json()
    else:
        with env["app"].main.db.tx() as cx:  # through the app's own connection, not a second SQLite library
            cx.execute("UPDATE mfa_totp SET last_step=last_step-1")
        ok = c.post("/api/auth/mfa", json={"ticket": r["ticket"], "code": used}, headers=H)
        assert ok.status_code == 200
        c.post("/api/auth/logout", headers=H)
        r = c.post("/api/auth/login", json=login, headers=H).json()
        assert c.post("/api/auth/mfa", json={"ticket": r["ticket"], "code": used}, headers=H).status_code == 401
    # a manager's temporary password removes the app (a lost phone)
    a.refresh()

    def temp(D):
        for u in D["users"]:
            if u["username"] == "yossi":
                u["pw"] = "Temp-" + STRONG
    assert db.execute("SELECT COUNT(*) FROM mfa_totp").fetchone()[0] == 1
    assert a.change(temp)[0] == 200
    assert db.execute("SELECT COUNT(*) FROM mfa_totp").fetchone()[0] == 0


def test_youtube_title(env, monkeypatch):
    """A YouTube link shows the video's name, asked from YouTube's oEmbed by the server."""
    import io, urllib.request
    org_with_units(env)
    first_login(env, "yossi")
    from fastapi.testclient import TestClient
    c = TestClient(env["app"].main.app)
    assert c.get("/api/yt/title?id=dQw4w9WgXcQ").status_code == 401  # signed in only
    c.post("/api/auth/login", json={"username": "yossi", "password": STRONG + "issoy"}, headers=H)
    asked = []

    class R(io.BytesIO):
        def __enter__(self): return self
        def __exit__(self, *a): return False
    def fake(req, timeout=0):
        asked.append(req.full_url)
        return R(b'{"title": "How to <b>fix</b> a printer"}')
    monkeypatch.setattr(urllib.request, "urlopen", fake)
    assert c.get("/api/yt/title?id=bad").status_code == 400
    j = c.get("/api/yt/title?id=AAAAAAAAAAA").json()
    assert j == {"ok": True, "title": "How to bfix/b a printer"} and "youtube.com%2Fwatch%3Fv%3DAAAAAAAAAAA" in asked[0]
    c.get("/api/yt/title?id=AAAAAAAAAAA")
    assert len(asked) == 1  # kept, not asked again

    def down(req, timeout=0):
        raise OSError("no way out")
    monkeypatch.setattr(urllib.request, "urlopen", down)
    assert c.get("/api/yt/title?id=BBBBBBBBBBB").json() == {"ok": False}


def test_the_log_keeps_the_phone_an_action_came_from(env):
    """The app sends its device id and the phone's own address; the log keeps them unless the organization turned
    it off, and a badly formed value is dropped."""
    a = org_with_units(env)
    y = first_login(env, "yossi")
    y.c.headers.update({"X-Kohai-Device": "abc123def4567890", "X-Kohai-Device-IP": "10.8.0.5"})
    y.change(lambda D: post(D, "l2", "Yossi", unit="u2"))
    con = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    rows = [json.loads(v) for (v,) in con.execute("SELECT vars FROM audit_log WHERE key='ev.change'")]
    r = next(r for r in rows if r.get("id") == "l2")
    assert r.get("dev") == "abc123def4567890" and r.get("dip") == "10.8.0.5"
    y.c.headers.update({"X-Kohai-Device": "bad value!", "X-Kohai-Device-IP": "not-an-ip"})
    y.change(lambda D: post(D, "l3", "Yossi", unit="u2"))
    rows = [json.loads(v) for (v,) in con.execute("SELECT vars FROM audit_log WHERE key='ev.change'")]
    r = next(r for r in rows if r.get("id") == "l3")
    assert "dev" not in r and "dip" not in r


def test_a_vote_on_a_post_the_person_may_not_see_is_not_kept(env):
    """Votes and saves are counted for everybody: whoever knew the id of a hidden post could raise its count."""
    a = admin(env)
    a.change(lambda D: D["units"].extend([{"id": "ux", "name": {"en": "X", "he": "X"}, "parent": "u1"},
                                          {"id": "uy", "name": {"en": "Y", "he": "Y"}, "parent": "u1"}]))
    assert add_user(a, "px", "xena", ["ux"])[0] == 200 and add_user(a, "py", "yona", ["uy"])[0] == 200
    from app import db, store
    m = db.load_master()
    post = {"id": "hid1", "type": "issue", "title": {"he": "סוד", "en": "Secret"}, "vis": "unit", "unit": "uy", "by": "Yona", "byId": "py"}
    m["extra"].append(post); m["extra"].append(dict(post, id="open1", vis="org"))
    m.setdefault("answers", {})["hid1"] = [{"id": "ans1", "by": "Yona", "byId": "py", "t": "x"}]
    u = store.users(m)["px"]
    assert not store.can_see(m, u, post)
    for key in ("votes", "solved"):
        assert store._seen_only(m, u, key, {}, {"hid1": 1, "open1": 1}) == {"open1": 1}
        assert store._seen_only(m, u, key, {"hid1": 1}, {"hid1": 1, "open1": 1}) == {"hid1": 1, "open1": 1}  # what was there stays
        assert store._seen_only(m, store.users(m)["py"], key, {}, {"hid1": 1}) == {"hid1": 1}
    assert store._seen_only(m, u, "avotes", {}, {"ans1": 1}) == {}


def test_a_request_with_too_many_headers_is_refused(env):
    from fastapi.testclient import TestClient
    c = TestClient(env["app"].main.app)
    assert c.get("/api/health", headers=[(f"X-{i}", "v") for i in range(10000)]).status_code == 431
    assert c.get("/api/health", headers={"X-Big": "a" * 70000}).status_code == 431
    # what a browser behind a proxy sends goes through, also with a long cookie
    assert c.get("/api/health", headers=[(f"X-{i}", "v" * 50) for i in range(60)] + [("Cookie", "a=" + "b" * 8000)]).status_code == 200


def test_pictures_never_reach_the_calculator_of_pillow(env):
    """CVE-2026-137940: a crafted picture stops the process in Pillow's ImageMath (up to 13.0.0). Nothing here uses it."""
    import pathlib
    root = pathlib.Path(env["app"].config.ROOT) / "app"
    assert not [f.name for f in root.rglob("*.py") if "ImageMath" in f.read_text(encoding="utf-8")]


# ------------------------------------------------------------------ the second audit (30.12.2026)

def _app_on(env):
    import time as _t
    from fastapi.testclient import TestClient
    from app import mfa
    org_with_units(env)
    first_login(env, "yossi")
    c = TestClient(env["app"].main.app)
    login = {"username": "yossi", "password": STRONG + "issoy"}
    assert c.post("/api/auth/login", json=login, headers=H).json().get("ok") is True
    b = c.post("/api/me/totp/begin", headers=H).json()
    now = lambda: mfa._hotp(mfa._key(b["secret"]), int(_t.time() // 30))
    assert c.post("/api/me/totp/confirm", json={"code": now()}, headers=H).json()["ok"]
    return c, login, now


def test_app_code_guesses_are_counted_per_person_across_sign_ins(env):
    c, login, now = _app_on(env)
    c.post("/api/auth/logout", headers=H)
    wrong = lambda: "000000" if now() != "000000" else "111111"
    for _ in range(3):  # a new sign-in with the password used to give 5 fresh guesses
        r = c.post("/api/auth/login", json=login, headers=H).json()
        assert r.get("mfa")
        for _ in range(4):
            c.post("/api/auth/mfa", json={"ticket": r["ticket"], "code": wrong()}, headers=H)
    r = c.post("/api/auth/login", json=login, headers=H).json()
    ok = c.post("/api/auth/mfa", json={"ticket": r["ticket"], "code": now()}, headers=H)
    assert ok.status_code != 200 and ok.json()["error"]["key"] == "srv.mfaExpired"


def test_turning_the_app_off_cannot_be_guessed(env):
    c, login, now = _app_on(env)
    wrong = lambda: "000000" if now() != "000000" else "111111"
    codes = [c.post("/api/me/totp/off", json={"code": wrong()}, headers=H).status_code for _ in range(11)]
    assert codes[:10] == [400] * 10 and codes[10] == 429
    assert c.post("/api/me/totp/off", json={"code": now()}, headers=H).status_code == 429


def test_the_content_check_stays_fast_on_hostile_text():
    from app import content
    pats = [content.PW_VALUE, *content.CREDS, *content.KEYS, content.URL_CREDS, content.URL_TOKEN, content.WIFI,
            content.NINE, content.CARD]
    for s in ("admin=" * 10000, "admin:" * 10000, "user: " * 10000, "eyJa" * 15000, "password=" * 6600):
        t = time.time()
        for p in pats:
            p.search(s)
        assert time.time() - t < 1.0, s[:12]
    assert any(p.search("admin: john / Secret12") for p in content.CREDS)


def test_names_in_click_handlers_are_javascript_strings():
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
    page = open(os.path.join(root, "web", "index.html"), encoding="utf-8").read()
    assert "const jsq=" in page
    for old in ("profileModal('${esc(", "profileModal('${r32q(", "profileModal('${q}'", "D.follows['${esc(name)",
                "rsAsk('${esc(x.name)}')"):
        assert old not in page, old
