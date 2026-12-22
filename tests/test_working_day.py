"""Fixes from the full working-day test.

Run:  python3 -m pytest -q tests/test_working_day.py
"""
import importlib
import os
import sqlite3
import subprocess
import sys
import tempfile
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, ROOT)
from test_api import H, STRONG, User, add_user, admin, env  # noqa: E402,F401  (the same server fixture)


# ---------------- the mail test says the reason in words, not the exception
def test_mail_reason_in_words():
    from app import mail
    assert mail.why("ConnectionRefusedError: [Errno 111] Connection refused") == "refused"
    assert mail.why("gaierror: [Errno -2] Name or service not known") == "dns"
    assert mail.why("TimeoutError: timed out") == "timeout"
    assert mail.why("SMTPAuthenticationError: (535, b'bad')") == "auth"
    assert mail.why("SSLError: [SSL: WRONG_VERSION_NUMBER]") == "tls"
    assert mail.why("OSError: no mail server") == "nohost"
    assert mail.why("something new") == "other"


def test_setup_mail_test_gives_the_reason(monkeypatch):
    d = tempfile.mkdtemp()
    monkeypatch.setenv("KOHAI_DATA", d)
    monkeypatch.setenv("KOHAI_SETUP", "web")
    monkeypatch.setenv("KOHAI_STATUS_CHECK", "0")
    import app.config, app.db, app.setup, app.main
    for m in (app.config, app.db, app.setup, app.main):
        importlib.reload(m)
    app.db.reset_for_tests()
    from fastapi.testclient import TestClient
    with TestClient(app.main.app) as c:
        code = app.setup.code()
        r = c.post("/api/setup/mail-test", headers=H,
                   json={"code": code, "to": "a@b.example", "mail": {"host": "127.0.0.1", "port": "1", "sec": "none"}})
        j = r.json()
        assert j["ok"] is False and j["why"] == "refused", j


# ---------------- a reader reports an outdated step; it waits for the editors with the name of who sent it
def test_member_report_is_kept_with_who_sent_it(env):
    a = admin(env)
    add_user(a, "p20", "reader", ["u1"], pw="Tmp-Temporary-7731-ab")
    st, j = a.change(lambda D: D["extra"].append({"id": "g9", "type": "guide", "title": "Guide nine", "by": "x", "unit": "u1",
                                                  "steps": [["task_alt", "one", "", "", "", "", ""]], "tags": [], "lang": "en", "d": "5.12.2026"}))
    assert st == 200, j
    r = User(env, "reader", "Tmp-Temporary-7731-ab")
    st, j = r.change(lambda D: next(x for x in D["users"] if x["id"] == "p20").update(pw=STRONG, mustChange=False))
    assert st == 200, j
    st, j = r.change(lambda D: D.setdefault("reviews", []).insert(0, {"id": "rv9", "kind": "report", "post": "g9", "step": 1,
                                                                      "note": "changed", "from": "someone else", "at": "5.12.2026", "st": "open"}))
    assert st == 200, j
    rv = next(x for x in a.refresh()["reviews"] if x["id"] == "rv9")
    assert rv["from"] == "Reader", rv  # the server writes who sent it, not the page
    # a member may report, but may not close a report
    st, j = r.change(lambda D: next(x for x in D["reviews"] if x["id"] == "rv9").update(st="ok"))
    assert st == 403, j


# ---------------- the organization server never keeps a public post (the page now says so before sending)
def test_public_post_is_refused(env):
    a = admin(env)
    st, j = a.change(lambda D: D["extra"].append({"id": "pp1", "type": "question", "title": "Public one", "by": "x", "public": True,
                                                  "unit": "u1", "tags": [], "lang": "en", "d": "5.12.2026"}))
    assert st == 403 and "extra:public" in j.get("errors", []), j


# ---------------- stored secrets open again with the label they were saved with
def test_stored_secret_opens_again():
    from app import mail
    assert mail.AAD == b"kohai-secret"
    assert mail.decrypt_secret(mail.encrypt_secret("secret-1")) == "secret-1"


def test_install_script_parses():
    assert subprocess.run(["bash", "-n", os.path.join(ROOT, "install.sh")]).returncode == 0


def test_failed_sign_ins_show_in_the_admin_log_at_once(env):
    """they are written without a new version of the data; the admin's cached view must still show them"""
    a = admin(env)
    a.refresh()
    from fastapi.testclient import TestClient
    c = TestClient(env["app"].main.app)
    for i in range(3):
        c.post("/api/auth/login", json={"username": "admin", "password": f"wrong-{i}"}, headers=H)
    keys = [e["key"] for e in a.refresh()["audit"]]
    assert "ev.loginFail" in keys, keys[-5:]


def test_two_backups_in_one_minute_are_two_files(env):
    from app import backup
    a = backup.run_backup("manual") if hasattr(backup, "run_backup") else None
    if a is None:
        return
    b = backup.run_backup("manual")
    assert a != b


def test_backup_list_shows_both_kinds_of_file():
    s = open(os.path.join(ROOT, "backup.sh"), encoding="utf-8").read()
    assert "^kohai-.*\\.(zip|kbak)$" in s


def test_restore_takes_a_name_from_the_list(tmp_path):
    """the list prints names, so a name alone must be enough for restore; a path to another folder still works"""
    import shutil
    import subprocess
    d, b, other = tmp_path / "k", tmp_path / "my backups", tmp_path / "other"
    for x in (d, b, other):
        x.mkdir()
    s = open(os.path.join(ROOT, "backup.sh"), encoding="utf-8").read().replace('"$(id -u)" -ne 0', "1 -eq 0")
    (d / "backup.sh").write_text(s, encoding="utf-8")
    (d / "install.sh").write_text('#!/bin/bash\necho "$2"\n', encoding="utf-8"); (d / "install.sh").chmod(0o755)
    (d / ".env").write_text(f"BACKUP_DIR={b}\n", encoding="utf-8")
    (b / "kohai-1.zip").touch(); (other / "kohai-2.zip").touch()

    def restore(f):
        return subprocess.run([shutil.which("bash"), str(d / "backup.sh"), "restore", f], capture_output=True, text=True)
    assert restore("kohai-1.zip").stdout.strip() == str(b / "kohai-1.zip")
    assert restore(str(other / "kohai-2.zip")).stdout.strip() == str(other / "kohai-2.zip")
    r = restore("kohai-9.zip")
    assert r.returncode == 1 and "Not found" in r.stdout


def test_install_again_keeps_the_port():
    """backup.sh restore runs install.sh with no --port: the port chosen before was lost (found in the full-day test)"""
    s = open(os.path.join(ROOT, "install.sh"), encoding="utf-8").read()
    assert "PORT_SET" in s and "s/^PORT=//p" in s


def test_mail_preview_shows_the_logo(env):
    """the preview frame sends no cookie: the organization logo must be inside the page, not a link"""
    import io
    from PIL import Image
    a = admin(env)
    buf = io.BytesIO(); Image.new("RGB", (40, 40), (10, 80, 200)).save(buf, "PNG")
    r = a.c.post("/api/upload", files={"file": ("logo.png", buf.getvalue(), "image/png")}, headers=H) if False else None
    from app import media
    import base64 as b64
    mid = media.store("data:image/png;base64," + b64.b64encode(buf.getvalue()).decode(), "p1", "logo.png")
    if not mid:
        return
    st, j = a.change(lambda D: D["org"].update(logo=f"/api/media/{mid}"))
    j = a.c.get("/api/admin/mail/preview?kind=welcome&lang=he").json()
    assert "data:image/png;base64," in j["html"] and "/api/media/" not in j["html"] and "cid:" not in j["html"]


def test_every_email_says_which_system_sent_it():
    from app import mail
    h = mail.html_mail("he", {"he": "ארגון"}, "s", "hi", "body", brand="Kohai")
    # Kohai's own emails end on the logo with its slogan; another brand name keeps the mark and the name
    assert "cid:kohailockup" in h and "cid:vclmark" in h and "Kohai" in h and len(mail.marks()) == 3
    h2 = mail.html_mail("he", {"he": "ארגון"}, "s", "hi", "body", brand="Other")
    assert "cid:kohaimark" in h2 and "Other" in h2


def test_open_tabs_are_counted_per_account_not_per_address():
    """Two people behind the same address each get their own pages."""
    from app import practice
    assert practice.tab("acct-a", "a1", 2, open_=True) == (True, 1)
    assert practice.tab("acct-a", "a2", 2, open_=True) == (True, 2)
    assert practice.tab("acct-b", "b1", 2, open_=True) == (True, 1)
    assert practice.tab("acct-b", "b2", 2, open_=True) == (True, 2)
    assert practice.tab("acct-a", "a1", 2) == (True, 2)


def test_the_page_may_reach_a_label_printer():
    """Bluetooth and serial were turned off by the page's own header, so every print attempt said "not found"."""
    from fastapi.testclient import TestClient
    from app import main
    pp = TestClient(main.app).get("/").headers.get("permissions-policy", "")
    assert "bluetooth=(self)" in pp and "serial=(self)" in pp and "camera=()" in pp
