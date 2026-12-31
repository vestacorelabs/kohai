"""Settings the server follows: backup by choice, video limits, request limits, sessions,
the organization logo, and the designed email."""
import time

from test_api import H, admin, env  # noqa: F401


def set_org(u, **kv):
    st, j = u.change(lambda D: D["org"].update(**kv))
    assert st == 200, j
    u.refresh() if hasattr(u, "refresh") else None


def test_defaults_and_bad_values(env):
    o = env["app"].orgset
    assert o.get("backupWhen") == "week" and o.get("vidMaxMb") == 500 and o.get("rateLevel") == "normal"
    a = admin(env)
    set_org(a, vidMaxMb=12345, backupWhen="hourly", idleH=8)
    o.forget()
    assert o.get("vidMaxMb") == 500 and o.get("backupWhen") == "week" and o.get("idleH") == 8


def test_backup_runs_only_at_the_chosen_hour_and_period(env):
    a = admin(env)
    b, o = env["app"].backup, env["app"].orgset
    now = time.time()
    hour = time.localtime(now).tm_hour
    set_org(a, backupWhen="day", backupHour=hour)
    o.forget()
    assert b.due(now, 0) and not b.due(now, now - 3600)
    set_org(a, backupHour=(hour + 5) % 24)
    o.forget()
    assert not b.due(now, 0)
    set_org(a, backupWhen="off", backupHour=hour)
    o.forget()
    assert not b.due(now, 0)


def test_backup_keeps_the_chosen_number_and_can_skip_files(env):
    a = admin(env)
    set_org(a, backupKeep=4, backupMedia=0)
    env["app"].orgset.forget()
    b = env["app"].backup
    for i in range(1, 8):
        (b.BACKUP_DIR / f"kohai-2000-01-{i:02d}_0000.zip").parent.mkdir(parents=True, exist_ok=True)
        (b.BACKUP_DIR / f"kohai-2000-01-{i:02d}_0000.zip").write_bytes(b"x")
    out = b.run_backup()
    import zipfile
    assert not any(n.startswith("media/") for n in zipfile.ZipFile(out).namelist())
    assert len(list(b.BACKUP_DIR.glob("kohai-*.zip"))) == 4


def test_backup_now_button_is_for_administrators(env):
    a = admin(env)
    r = a.c.post("/api/admin/backup", headers=H, json={})
    assert r.status_code == 200 and "started" in r.json()
    for _ in range(50):
        if not a.c.get("/api/admin/backup").json()["running"]:
            break
        time.sleep(0.1)
    s = a.c.get("/api/admin/backup").json()
    assert s["last"] > 0 and s["count"] >= 1
    from fastapi.testclient import TestClient
    assert TestClient(env["app"].main.app).get("/api/admin/backup").status_code == 401


def test_video_limits_follow_the_settings(env):
    a = admin(env)
    v = env["app"].video
    set_org(a, vidMaxMb=100, vidMaxMin=10, vidQ="high")
    env["app"].orgset.forget()
    assert v.max_mb() == 100 and v.max_min() == 10 and v.crf() == "22"


def test_strict_requests_halve_the_limit(env, monkeypatch):
    a = admin(env)
    m = env["app"].main
    set_org(a, rateLevel="strict")
    env["app"].orgset.forget()
    monkeypatch.setattr(m, "RATE_IP", m.Bucket(5, 20))
    codes = [env["client"].get("/api/health").status_code for _ in range(30)]
    assert codes[:10] == [200] * 10 and codes.count(200) < 20


def test_org_logo_is_stored_as_media(env):
    a = admin(env)
    png = ("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==")
    set_org(a, logo=png)
    logo = a.refresh()["org"]["logo"]
    assert logo.startswith("/api/media/")
    st, j = a.change(lambda D: D["org"].update(logo="javascript:alert(1)"))
    assert st != 200


def test_email_has_a_designed_part(env):
    m = env["app"].mail
    master = env["app"].db.master_ro()
    user = {"display": "רון", "lang": "he", "username": "ron"}
    sub, text, html = m.compose(master, user, "welcome", "Kohai", user="ron", pw="Tmp-1-<b>")
    assert "Tmp-1-<b>" in text and "Tmp-1-&lt;b&gt;" in html and 'dir="rtl"' in html and "<script" not in html
    assert "רון" in html and sub in html


def test_no_mail_server_means_the_mail_waits(env, monkeypatch):
    m = env["app"].mail
    monkeypatch.setattr(m.config, "SMTP_DEFAULT_HOST", "")
    db = env["app"].db
    with db.tx() as c:
        mid = m.queue_mail(c, "x@test.local", "s", "b", "<p>b</p>")
    for _ in range(7):  # more than the 5 tries a failing server gets
        ok, err = m.send_now(mid)
    assert not ok and "no mail server" in err
    status, tries = db.q("SELECT status,tries FROM mail_outbox WHERE id=?", (mid,))[0]
    assert status == "queued" and tries == 0


def test_two_step_needs_a_mail_server(env, monkeypatch):
    a = admin(env)
    monkeypatch.setattr(env["app"].store.config, "SMTP_DEFAULT_HOST", "")
    st, j = a.change(lambda D: D["org"].update(mfa="all"))
    assert st == 403 and "org:mfaNoMail" in j["errors"]
    st, j = a.change(lambda D: D["org"].update(mfa="all", smtpHost="smtp.example.com"))
    assert st == 200, j


def test_mail_link_follows_the_site_address_setting(env):
    a = admin(env)
    set_org(a, qrBase="https://kb.example.co.il/")
    m = env["app"].mail
    sub, text, html = m.compose(env["app"].db.master_ro(), {"display": "Ron", "lang": "en"}, "reset", "Kohai", pw="Tmp-1")
    assert "https://kb.example.co.il/" in text and "https://kb.example.co.il/" in html and "at least" in text
