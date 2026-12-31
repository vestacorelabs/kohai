"""Security events, encrypted backups, administrators always with a code when mail is set."""
import zipfile

from test_api import H, STRONG, User, admin, env, first_login  # noqa: F401  (env is a fixture)
from test_security import onboarding


def test_incidents_admin_only(env):
    a = onboarding(env)
    r = a.c.post("/api/admin/incidents", json={"text": "a laptop was lost"}, headers=H).json()
    assert r["ok"] and r["items"][0]["kind"] == "manual"
    iid = r["items"][0]["id"]
    r = a.c.post("/api/admin/incidents", json={"id": iid, "done": "remote wipe, password changed"}, headers=H).json()
    assert r["items"][0]["done"].startswith("remote wipe")
    y = first_login(env, "yossi")
    assert y.c.get("/api/admin/incidents").status_code == 403


def test_many_reads_ring_the_admins(env):
    from app import secure
    a = onboarding(env)
    for _ in range(secure.READS_N):
        secure.opened("p3")
    assert any(i["kind"] == "reads" for i in secure.incidents())
    assert any(n["k"] == "secAlert" for n in a.refresh()["notes"])
    n = len(secure.incidents())
    secure.opened("p3")  # once an hour for the same person
    assert len(secure.incidents()) == n


def test_encrypted_backup(env, tmp_path):
    from app import backup, secure
    a = admin(env)
    st, j = a.change(lambda D: D["org"].update(backupPass="short"))
    assert st == 403
    st, j = a.change(lambda D: D["org"].update(backupPass="a long passphrase 2026"))
    assert st == 200 and j["D"]["org"].get("backupPassSet") == 1 and "backupPass" not in j["D"]["org"]
    out = backup.run_backup()
    assert out.suffix == ".kbak" and out.read_bytes()[:8] == secure.MAGIC
    z = tmp_path / "b.zip"
    secure.decrypt_file(out, z, "a long passphrase 2026")
    assert "kohai.db" in zipfile.ZipFile(z).namelist()
    st, j = a.change(lambda D: D["org"].update(backupPassOff=1))
    assert st == 200 and not j["D"]["org"].get("backupPassSet")
    assert backup.run_backup().suffix == ".zip"


def test_admin_needs_a_code_with_mail(env):
    a = admin(env)
    st, j = a.change(lambda D: D["org"].update(smtpHost="mail.test.local", mailFrom="kb@test.local"))
    assert st == 200, j
    # typed in but never delivered: no code yet
    from starlette.testclient import TestClient as _TC
    c0 = _TC(env["app"].main.app)
    c0.get("/")
    assert c0.post("/api/auth/login", json={"username": "admin", "password": STRONG}, headers=H).json().get("mfa") is not True
    with env["app"].db.tx() as c:
        env["app"].db.set_meta(c, "mail_ok_host", "mail.test.local")
    from starlette.testclient import TestClient
    c = TestClient(env["app"].main.app)
    c.get("/")
    r = c.post("/api/auth/login", json={"username": "admin", "password": STRONG}, headers=H).json()
    assert r.get("mfa") is True


def test_restore_from_the_site(env, monkeypatch):
    from app import backup, config, db, restore
    monkeypatch.setenv("KOHAI_RESTORE_EXIT", "0")
    a = admin(env)
    a.change(lambda D: D["org"].update(name={"en": "Before", "he": "Before"}))
    f = backup.run_backup()
    a.change(lambda D: D["org"].update(name={"en": "After", "he": "After"}))
    items = a.c.get("/api/admin/backups").json()["items"]
    assert items[0]["name"] == f.name
    r = a.c.post("/api/admin/restore", json={"name": f.name, "confirm": "restore", "password": "wrong"}, headers=H)
    assert r.status_code == 403
    r = a.c.post("/api/admin/restore", json={"name": f.name, "confirm": "no", "password": STRONG}, headers=H)
    assert r.status_code == 400
    r = a.c.post("/api/admin/restore", json={"name": "../etc/x.zip", "confirm": "restore", "password": STRONG}, headers=H)
    assert r.json()["error"] == "rs:noFile"
    r = a.c.post("/api/admin/restore", json={"name": f.name, "confirm": "שחזור", "password": STRONG}, headers=H).json()
    assert r["ok"] and (config.DATA_DIR / restore.PENDING / "kohai.db").exists()
    # hold the database locks while the files are swapped: a background thread of this test (weekly emails,
    # the mail sender) must not open the old file in between, or SQLite's shared memory under it is cut (Bus error)
    with db._wlock, db._lock:
        db.reset_for_tests()
        assert restore.apply_pending()
    db._ro["v"] = None
    assert db.load_master()["org"]["name"]["en"] == "Before"


def test_upload_checks_the_file(env):
    a = admin(env)
    r = a.c.post("/api/admin/backups/upload", content=b"hello world", headers=H)
    assert r.status_code == 400


def test_a_backup_over_1mb_can_be_uploaded(env):
    """Every other request stops at 1 MB, and the upload of any real backup was refused there."""
    from test_api import H
    a = admin(env)
    big = b"PK" + b"\0" * (3 * 1048576)
    r = a.c.post("/api/admin/backups/upload", content=big, headers=H)
    assert r.status_code == 200 and r.json()["ok"], r.text
