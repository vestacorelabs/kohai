"""Notifications, their emails, the onboarding path editor and the quiz editor."""
from test_api import H, STRONG, User, add_user, admin, env, first_login, post  # noqa: F401  (env is a fixture)


def mails(env):
    return env["app"].db.q("SELECT to_addr,subject,body,html FROM mail_outbox ORDER BY id")


def notes_of(u):
    return [(n["k"], n["v"]) for n in u.refresh().get("notes", [])]


def test_comment_and_answer_ring_the_writer(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    a.change(lambda D: post(D, "q1", "System Admin", type="question", byId="p1"))
    d = first_login(env, "dana")
    d.change(lambda D: D.setdefault("comments", {}).setdefault("q1", []).append(["Dana", "worked for me"]))
    d.change(lambda D: D.setdefault("answers", {}).setdefault("q1", []).append({"id": "an1", "by": "Dana", "text": "restart the spooler"}))
    got = notes_of(a)
    assert [k for k, _ in got] == ["answer", "comment"]
    assert got[1][1]["n"] == "Dana" and got[1][1]["post"] == "q1"
    assert notes_of(d) == []  # nothing about your own actions
    # accepting the answer rings the person who answered
    a.change(lambda D: D.setdefault("accept", {}).__setitem__("q1", "an1"))
    assert [k for k, _ in notes_of(d)] == ["accepted"]


def test_switch_off_and_mail_now(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    a.change(lambda D: post(D, "g1", "System Admin", byId="p1"))
    before = len(mails(env))
    # comments off: no bell; then on with email right away
    a.change(lambda D: next(x for x in D["users"] if x["id"] == "p1").update(notif={"comment": 0}))
    d = first_login(env, "dana")
    d.change(lambda D: D.setdefault("comments", {}).setdefault("g1", []).append(["Dana", "one"]))
    assert notes_of(a) == []
    st, j = a.change(lambda D: (next(x for x in D["users"] if x["id"] == "p1").update(notif={"comment": 1, "mail": "now"}),
                                D["org"].update(qrBase="https://kb.test/")))
    assert st == 200, j
    d.refresh()
    d.change(lambda D: D.setdefault("comments", {}).setdefault("g1", []).append(["Dana", "two & 5<6"]))
    assert [k for k, _ in notes_of(a)] == ["comment"]
    new = [m for m in mails(env)[before:] if m[0] == "admin@test.local"]
    assert len(new) == 1
    to, sub, body, html = new[0]
    assert "two & 5<6" in body and "two &amp; 5&lt;6" in html  # the quote is in the email, escaped in HTML
    assert "https://kb.test/?page=post&id=g1" in body


def test_onboarding_task_notifications(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    add_user(a, "p3", "ron", ["u1"])
    a.change(lambda D: D.update(path=[{"id": "t1", "stage": "day", "kind": "task", "he": "משימה", "en": "Task"}]))
    a.change(lambda D: (D["onboard"].__setitem__("p3", {}), D["mentor"].__setitem__("p3", "p2")))
    r = first_login(env, "ron")
    d = first_login(env, "dana")
    st, j = r.change(lambda D: (D["onboard"]["p3"].__setitem__("t1", "wait"),
                                D.setdefault("pnotes", {}).setdefault("p3", {}).__setitem__("t1", {"note": "done it"})))
    assert st == 200, j
    got = notes_of(d)
    assert got[0][0] == "taskWait" and got[0][1]["x_en"] == "Task" and got[0][1]["q"] == "done it"
    d.change(lambda D: D["onboard"]["p3"].__setitem__("t1", "done"))
    assert [k for k, _ in notes_of(r)] == ["taskOk"]


def test_weekly_summary_and_gaps(env, monkeypatch):
    app = env["app"]
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    a.change(lambda D: post(D, "g1", "System Admin", byId="p1"))
    a.change(lambda D: next(x for x in D["users"] if x["id"] == "p1").update(notif={"mail": "week"}))
    d = first_login(env, "dana")
    d.change(lambda D: D.setdefault("comments", {}).setdefault("g1", []).append(["Dana", "x"]))
    assert d.c.post("/api/miss", json={"q": "שגיאה 0x80070005"}, headers=H).json()["logged"] == 1
    before = len(mails(env))
    import time
    now = int(time.time())
    with app.db.tx() as c:
        app.db.set_meta(c, "weekly_at", now - 2 * 86400)
    assert app.notify.weekly("Kohai", now=now) == 0  # not a week yet
    with app.db.tx() as c:
        app.db.set_meta(c, "weekly_at", now - 8 * 86400)
    n = app.notify.weekly("Kohai", now=now)
    new = mails(env)[before:]
    subs = [m[1] for m in new]
    assert n == 2 and any("1" in s for s in subs), subs  # the summary and the gaps, both to the admin
    assert any("0x80070005" in m[2] for m in new)
    assert app.notify.weekly("Kohai", now=now + 3600) == 0  # once a week


def test_path_editor_rules(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    add_user(a, "p3", "eli", ["u1"], role="editor", scope="u1")
    a.change(lambda D: post(D, "g1", "System Admin", byId="p1"))
    ok = [{"id": "r1", "stage": "day", "kind": "read", "ref": "g1"}, {"id": "k1", "stage": "week", "kind": "task", "he": "x", "photo": 1}]
    st, j = a.change(lambda D: D.update(path=ok))
    assert st == 200, j
    d = first_login(env, "dana")
    st, j = d.change(lambda D: D.update(path=[]))
    assert st == 403 and "path:perm" in j["errors"]
    e = first_login(env, "eli")  # an editor of one unit only: the path is the whole organization's
    st, j = e.change(lambda D: D.update(path=[]))
    assert st == 403
    a.refresh()
    for bad in ([{"id": "z", "stage": "year", "kind": "note", "he": "x"}], [{"id": "z", "stage": "day", "kind": "note"}],
                [{"id": "z", "stage": "day", "kind": "note", "he": "x", "photo": 1}], [{"id": "z", "stage": "day", "kind": "read", "ref": "nope"}],
                [{"id": "z", "stage": "day", "kind": "note", "he": "x", "onclick": "1"}]):
        st, j = a.change(lambda D: D.update(path=bad))
        assert st == 403, bad


def test_quiz_editor(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    a.change(lambda D: post(D, "g1", "System Admin", byId="p1"))
    a.change(lambda D: D.update(path=[{"id": "r1", "stage": "day", "kind": "read", "ref": "g1"}]))
    a.change(lambda D: D["onboard"].__setitem__("p2", {}))
    qs = [{"he": "מה קודם?", "o": {"he": ["כבל", "טונר", "נייר"]}}]
    r = a.c.post("/api/admin/quiz/r1", json={"qs": qs}, headers=H)
    assert r.status_code == 200 and r.json()["n"] == 1
    assert a.c.get("/api/admin/quiz/r1").json()["qs"][0]["o"]["en"] == ["כבל", "טונר", "נייר"]  # empty English takes Hebrew
    d = first_login(env, "dana")
    assert d.c.get("/api/admin/quiz/r1").status_code == 403
    shown = d.D["quiz"]["r1"][0]["o"]["he"]
    assert sorted(shown) == sorted(["כבל", "טונר", "נייר"])
    # reading alone does not close an item that has questions; the right answer does
    st, _ = d.change(lambda D: D["onboard"]["p2"].__setitem__("r1", "done"))
    assert st == 403
    r = d.c.post("/api/onboard/quiz", json={"item": "r1", "picks": [shown.index("כבל")]}, headers=H)
    assert r.json()["ok"] is True
    assert a.c.post("/api/admin/quiz/r1", json={"qs": [{"he": "<script>", "o": {"he": ["a", "b"]}}]}, headers=H).status_code == 400


def test_org_logo_travels_inside_the_email(env, monkeypatch):
    import base64, io
    from PIL import Image
    app = env["app"]
    buf = io.BytesIO()
    Image.new("RGB", (32, 32), (0, 83, 197)).save(buf, "PNG")
    a = admin(env)
    st, j = a.change(lambda D: D["org"].update(logo="data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()))
    assert st == 200, j
    sent = []

    class Fake:
        def __init__(self, *a, **k): pass
        def __enter__(self): return self
        def __exit__(self, *a): return False
        def send_message(self, m): sent.append(m)
    # the fake server is in place before the email is queued: the background sender may take the email first, and it
    # must meet the same fake (in a full run it met the real address and the test failed now and then)
    monkeypatch.setattr(app.mail.smtplib, "SMTP", Fake)
    add_user(a, "p2", "dana", ["u1"])
    mid, html = app.db.q("SELECT id,html FROM mail_outbox ORDER BY id DESC LIMIT 1")[0]
    assert 'src="cid:orglogo"' in html
    ok, err = app.mail.send_now(mid)
    assert ok, err
    sent[:] = [m for m in sent if "<orglogo." in m.as_string()][-1:]  # other queued emails may have passed the fake too
    # besides the organization logo, the Kohai and Vesta Core Labs marks travel inside every email
    # a Content-ID of its own in every email, and the HTML points to that one
    parts = [p for p in sent[0].walk() if p.get_content_type() == "image/png" and str(p["Content-ID"]).startswith("<orglogo.")]
    assert len(parts) == 1 and parts[0]["Content-ID"].endswith("@kohai>")
    cid = parts[0]["Content-ID"][1:-1]
    assert f'src="cid:{cid}"' in sent[0].get_body(("html",)).get_content()
    # every picture in ONE multipart/related beside the html, not one inside the other
    # 
    rel = [p for p in sent[0].walk() if p.get_content_type() == "multipart/related"]
    assert len(rel) == 1
    kids = [p.get_content_type() for p in rel[0].iter_parts()]
    assert kids[0] == "text/html" and kids.count("image/png") == len(kids) - 1 >= 3, kids
    html_now = sent[0].get_body(("html",)).get_content()
    for p_ in rel[0].iter_parts():
        if p_.get_content_type() == "image/png":
            assert 'cid:' + p_["Content-ID"][1:-1] in html_now
            # shown in the body, not as a file to download: Gmail showed a broken picture for "attachment"
            assert p_.get_content_disposition() == "inline", p_["Content-Disposition"]
    # the logo removed later: the email goes out without a broken picture
    a.refresh()
    a.change(lambda D: D["org"].update(logo=""))
    sent.clear()
    with app.db.tx() as c:  # an email is sent once; queue it again to see it built without the logo
        c.execute("UPDATE mail_outbox SET status='queued' WHERE id=?", (mid,))
    ok, err = app.mail.send_now(mid)
    body = sent[0].get_body(("html",)).get_content()
    assert ok and "cid:orglogo" not in body


def test_youtube_off_is_enforced_on_the_server(env):
    a = admin(env)
    vid = {"k": "y", "id": "dQw4w9WgXcQ"}
    st, j = a.change(lambda D: post(D, "g1", "System Admin", byId="p1", vids=[vid]))
    assert st == 200, j
    a.change(lambda D: D["org"].update(ytOn=0))
    a.refresh()
    st, j = a.change(lambda D: post(D, "g2", "System Admin", byId="p1", vids=[{"k": "y", "id": "aaaaaaaaaaa"}]))
    assert st == 403 and j["errors"] == ["yt:off"]
    # a video that was there before stays, and other edits of that post still save
    st, j = a.change(lambda D: next(p for p in D["extra"] if p["id"] == "g1").update(title="new title"))
    assert st == 200, j


def test_failed_backup_leaves_nothing(env, monkeypatch):
    app = env["app"]
    d = app.backup.BACKUP_DIR
    d.mkdir(parents=True, exist_ok=True)
    (d / ".snapshot-old.db").write_text("x")
    (d / "kohai-old.part").write_text("x")

    def boom(snap, tmp):
        tmp.write_text("half")
        raise OSError("disk full")
    monkeypatch.setattr(app.backup, "_write", boom)
    try:
        app.backup.run_backup()
    except OSError:
        pass
    assert [f.name for f in d.iterdir()] == []


def test_high_quality_raises_the_ceiling(env):
    a = admin(env)
    app = env["app"]
    assert app.video.rate() == ("2500k", "5000k")
    a.change(lambda D: D["org"].update(vidQ="high"))
    app.orgset.forget()
    assert app.video.rate() == ("5000k", "10000k")


def test_notes_feed_and_mark_read(env):
    """The light feed the Android app polls: text in the reader's language, unread count, marking read."""
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    a.change(lambda D: post(D, "q1", "System Admin", type="question", byId="p1"))
    d = first_login(env, "dana")
    d.change(lambda D: D.setdefault("comments", {}).setdefault("q1", []).append(["Dana", "one"]))
    d.change(lambda D: D.setdefault("answers", {}).setdefault("q1", []).append({"id": "an1", "by": "Dana", "text": "two"}))
    j = a.c.get("/api/notes").json()
    assert j["unread"] == 2 and len(j["items"]) == 2
    assert all(i["text"] and "{" not in i["text"] for i in j["items"])
    assert j["items"][0]["link"] == "?page=post&id=q1"
    # nothing newer than the last one
    assert a.c.get("/api/notes", params={"after": j["last"]}).json()["items"] == []
    # without the custom header the request is refused
    assert a.c.post("/api/notes/read", json={"all": True}).status_code == 403
    # marking one, then all
    r = a.c.post("/api/notes/read", json={"ids": [j["items"][0]["id"], "sn999999"]}, headers=H).json()
    assert r["ok"] and r["unread"] == 1
    r = a.c.post("/api/notes/read", json={"all": True}, headers=H).json()
    assert r["ok"] and r["unread"] == 0
    assert a.c.get("/api/notes").json()["unread"] == 0
    # someone else's ids are ignored, and a guest gets 401
    assert d.c.post("/api/notes/read", json={"ids": [j["items"][1]["id"]]}, headers=H).json()["unread"] == 0
    from fastapi.testclient import TestClient
    assert TestClient(env["app"].main.app).get("/api/notes").status_code == 401


def test_site_address_with_a_capital_scheme_still_links_the_app(env):
    """The site address was saved as "Https://..." (a phone keyboard), and the welcome email
    showed "[[open the Kohai app|Https://.../app]]" as raw text. It is saved in small letters, and an old one still links."""
    a = admin(env)
    a.change(lambda D: D["org"].__setitem__("qrBase", "Https://kohai.example.com"))
    assert a.refresh()["org"]["qrBase"] == "https://kohai.example.com"
    m = env["app"].main.db.load_master()
    m["org"]["qrBase"] = "Https://kohai.example.com"  # one saved before the fix
    sub, body, html = env["app"].mail.compose(m, m["users"][0], "welcome", "Kohai", u="admin", pw="Xy7-kM2q-Rt9w", h=72, n=10)
    assert "[[" not in body and "[[" not in html
    assert 'href="https://kohai.example.com/app"' in html
