"""Resetting the system from Settings, and signing a person out of every device."""
import os

from test_api import H, STRONG, add_user, admin, env, first_login  # noqa: F401


def test_sign_a_person_out_everywhere(env):
    a = admin(env)
    add_user(a, "p3", "yossi", ["u1"])
    y = first_login(env, "yossi")
    assert y.c.get("/api/me").status_code == 200
    r = a.c.post("/api/admin/users/p3/signout", headers=H).json()
    assert r["ok"] and r["n"] >= 1
    assert y.c.get("/api/me").status_code == 401
    # someone who does not manage the person may not
    from fastapi.testclient import TestClient
    c = TestClient(env["app"].main.app)
    c.post("/api/auth/login", json={"username": "yossi", "password": STRONG + "issoy"}, headers=H)
    assert c.post("/api/admin/users/p1/signout", headers=H).status_code == 403


def test_the_reset_asks_and_empties_the_data_on_the_way_up(env, monkeypatch):
    monkeypatch.setenv("KOHAI_RESTORE_EXIT", "0")
    a = admin(env)
    bad = a.c.post("/api/admin/system/reset", json={"password": "wrong", "confirm": "reset"}, headers=H)
    assert bad.status_code == 403
    assert a.c.post("/api/admin/system/reset", json={"password": STRONG, "confirm": "no"}, headers=H).status_code == 400
    r = a.c.post("/api/admin/system/reset", json={"password": STRONG, "confirm": "איפוס"}, headers=H).json()
    assert r["ok"] and r["code"]
    from app import sysreset, db, setup, config
    assert (config.DATA_DIR / sysreset.PENDING).is_file()
    # the next start: data gone, the wizard waits with the code shown to the person who reset
    # hold the database locks while the files are swapped: a background thread of this test (weekly emails,
    # the mail sender) must not open the old file in between, or SQLite's shared memory under it is cut (Bus error)
    with db._wlock, db._lock:
        db.reset_for_tests()
        assert sysreset.apply_pending()
    assert not (config.DATA_DIR / sysreset.PENDING).exists()
    assert db.get_meta("setup_code") == r["code"] and setup.web_mode()
    assert not db.q("SELECT COUNT(*) FROM credentials")[0][0]
