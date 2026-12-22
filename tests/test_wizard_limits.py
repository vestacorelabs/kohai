"""A wizard that was started stays the wizard, and the rate limit counts people, not the proxy."""
import importlib

import pytest


def _reload(monkeypatch, d, setup):
    monkeypatch.setenv("KOHAI_DATA", str(d))
    monkeypatch.setenv("KOHAI_HOSTS", "*")
    monkeypatch.setenv("KOHAI_STATUS_CHECK", "0")
    if setup:
        monkeypatch.setenv("KOHAI_SETUP", setup)
    else:
        monkeypatch.delenv("KOHAI_SETUP", raising=False)
    import app.config, app.db, app.mail, app.seed, app.setup, app.store, app.auth, app.orgset, app.main
    for m in (app.config, app.db, app.auth, app.mail, app.seed, app.setup, app.store, app.orgset, app.main):
        importlib.reload(m)
    app.db.reset_for_tests()
    return app


def test_a_started_wizard_survives_a_start_without_the_setting(tmp_path, monkeypatch):
    """kohai proxy right after a fresh install ran install.sh again, which dropped KOHAI_SETUP=web; the server then
    made "My organization" with an admin and a temporary password in the log."""
    d = tmp_path / "data"
    d.mkdir()
    app = _reload(monkeypatch, d, "web")
    app.main.startup()
    assert app.setup.needed()
    code = app.db.get_meta("setup_code")
    assert code
    app = _reload(monkeypatch, d, None)  # install.sh again: the setting is gone
    app.main.startup()
    assert app.setup.needed(), "the wizard must still wait"
    assert app.db.get_meta("initialized") != "1"
    assert app.db.get_meta("setup_code") == code, "the same code keeps working"
    assert not app.db.load_master().get("users")


def test_without_a_started_wizard_the_headless_start_is_unchanged(tmp_path, monkeypatch):
    d = tmp_path / "data"
    d.mkdir()
    app = _reload(monkeypatch, d, None)
    app.main.startup()
    assert not app.setup.needed()
    assert app.db.get_meta("initialized") == "1"


def test_after_the_wizard_the_server_is_no_longer_in_setup(tmp_path, monkeypatch):
    d = tmp_path / "data"
    d.mkdir()
    app = _reload(monkeypatch, d, "web")
    app.main.startup()
    ok, err = app.setup.run({"org": "Lab", "username": "boss", "email": "boss@example.com", "password": "Kohai-2026-ok"})
    assert ok, err
    app = _reload(monkeypatch, d, None)
    app.main.startup()
    assert not app.setup.needed()
    assert not app.setup.web_mode()


def test_the_rate_limit_counts_the_person_behind_the_proxy(tmp_path, monkeypatch):
    d = tmp_path / "data"
    d.mkdir()
    app = _reload(monkeypatch, d, None)
    app.main.startup()
    m = app.db.load_master()
    m["org"]["proxyIps"] = "10.0.0.5"
    with app.db.tx() as c:
        app.db.save_master(c, m, ["org"])
        app.db.set_meta(c, "version", app.db.version() + 1)
    app.orgset._cache["t"] = 0
    assert app.main._real_ip("10.0.0.5", "192.168.1.7", "") == "192.168.1.7"
    assert app.main._real_ip("10.0.0.5", "1.1.1.1, 192.168.1.7, 10.0.0.5", "") == "192.168.1.7"
    # from anyone who is not the proxy, the header is ignored
    assert app.main._real_ip("192.168.1.9", "8.8.8.8", "") == "192.168.1.9"
    # the bucket of one person behind the proxy runs out; another person behind the same proxy is not touched
    bucket = app.main.Bucket(1, 3)
    for _ in range(3):
        assert bucket.take(app.main._real_ip("10.0.0.5", "192.168.1.7", ""))
    assert not bucket.take(app.main._real_ip("10.0.0.5", "192.168.1.7", ""))
    assert bucket.take(app.main._real_ip("10.0.0.5", "192.168.1.8", ""))
