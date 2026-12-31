"""The first-run browser setup: the code gate, creating the org and admin, and the certificate check."""
import importlib
import os

import pytest


@pytest.fixture
def fresh(tmp_path, monkeypatch):
    d = tmp_path / "data"
    d.mkdir()
    monkeypatch.setenv("KOHAI_DATA", str(d))
    monkeypatch.setenv("KOHAI_SETUP", "web")
    monkeypatch.setenv("KOHAI_HOSTS", "*")
    monkeypatch.setenv("KOHAI_STATUS_CHECK", "0")
    import app.config, app.db, app.mail, app.seed, app.setup, app.store, app.auth, app.main
    for m in (app.config, app.db, app.auth, app.mail, app.seed, app.setup, app.store, app.main):
        importlib.reload(m)
    app.db.reset_for_tests()
    from fastapi.testclient import TestClient
    with TestClient(app.main.app) as c:
        yield {"app": app, "dir": d, "client": c}


H = {"X-Kohai": "1"}


def _selfsigned(cn="kb.example.com"):
    from cryptography import x509
    from cryptography.x509.oid import NameOID
    from cryptography.hazmat.primitives import hashes, serialization
    from cryptography.hazmat.primitives.asymmetric import rsa
    import datetime
    key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    name = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, cn)])
    crt = (x509.CertificateBuilder().subject_name(name).issuer_name(name).public_key(key.public_key())
           .serial_number(x509.random_serial_number())
           .not_valid_before(datetime.datetime.now(datetime.timezone.utc))
           .not_valid_after(datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(days=30))
           .sign(key, hashes.SHA256()))
    cert_pem = crt.public_bytes(serialization.Encoding.PEM)
    key_pem = key.private_bytes(serialization.Encoding.PEM, serialization.PrivateFormat.TraditionalOpenSSL,
                               serialization.NoEncryption())
    return cert_pem, key_pem, key


def test_state_and_index_in_setup_mode(fresh):
    c = fresh["client"]
    assert c.get("/api/setup/state").json()["needed"] is True
    assert "· Setup" in c.get("/").text  # the brand name, then · Setup


def test_wrong_code_is_rejected(fresh):
    c = fresh["client"]
    r = c.post("/api/setup", json={"code": "NOPE-NOPE-NOPE", "org": "X", "username": "admin",
                                   "email": "a@b.example", "password": "abcdefghij"}, headers=H)
    assert r.status_code == 403
    assert c.get("/api/setup/state").json()["needed"] is True  # still not set up


def test_setup_creates_org_and_admin_without_a_temp_password(fresh):
    app = fresh["app"]
    c = fresh["client"]
    code = app.setup.code()
    r = c.post("/api/setup", json={"code": code, "lang": "he", "org": "Field Team", "username": "owner",
                                   "email": "admin@kb.example.com", "password": "StrongPass-2026"}, headers=H)
    assert r.json() == {"ok": True}
    assert c.get("/api/setup/state").json()["needed"] is False
    # the chosen password works straight away, no "must change" step
    login = c.post("/api/auth/login", json={"username": "owner", "password": "StrongPass-2026"}, headers=H)
    assert login.status_code == 200 and login.json().get("ok")
    me = c.get("/api/state").json()["D"]
    assert me["org"]["name"]["he"] == "Field Team"
    # setup is closed now
    assert c.post("/api/setup", json={"code": code, "org": "x", "username": "a2",
                                      "email": "a@b.example", "password": "abcdefghij"}, headers=H).status_code == 409


def test_setup_rejects_a_short_password_and_bad_username(fresh):
    app = fresh["app"]
    c = fresh["client"]
    code = app.setup.code()
    short = c.post("/api/setup", json={"code": code, "org": "X", "username": "admin",
                                       "email": "a@b.example", "password": "short"}, headers=H)
    assert short.status_code == 400 and short.json()["error"] == "pw"
    baduser = c.post("/api/setup", json={"code": code, "org": "X", "username": "a b!",
                                         "email": "a@b.example", "password": "abcdefghij"}, headers=H)
    assert baduser.json()["error"] == "user"


def test_setup_saves_the_mail_server(fresh):
    app = fresh["app"]
    c = fresh["client"]
    code = app.setup.code()
    r = c.post("/api/setup", json={"code": code, "org": "X", "username": "admin", "email": "a@b.example",
                                   "password": "abcdefghij", "mail": {"host": "smtp.example.com", "port": "587",
                                   "sec": "starttls", "user": "u@example.com", "from": "no-reply@example.com",
                                   "password": "mailsecret"}}, headers=H)
    assert r.json()["ok"]
    org = app.db.master_ro()["org"]
    assert org["smtpHost"] == "smtp.example.com" and org["smtpSec"] == "starttls"
    assert app.db.get_meta("smtp_pass_enc")  # the password is kept encrypted, not in the clear


def test_certificate_upload_checks_the_pair(fresh):
    app = fresh["app"]
    c = fresh["client"]
    code = app.setup.code()
    cert, key, _ = _selfsigned()
    _, otherkey, _ = _selfsigned("other")
    bad = c.post("/api/setup/cert", data={"code": code},
                 files={"cert": ("c.pem", cert), "key": ("k.pem", otherkey)}, headers=H)
    assert bad.json()["error"] == "match"
    good = c.post("/api/setup/cert", data={"code": code},
                  files={"cert": ("c.pem", cert), "key": ("k.pem", key)}, headers=H)
    assert good.json()["ok"]
    assert (fresh["dir"] / "tls" / "cert.pem").exists() and (fresh["dir"] / "tls" / ".org").exists()


def test_code_locks_out_after_five_wrong_tries(fresh):
    app = fresh["app"]
    c = fresh["client"]
    app.setup.ATTEMPTS.update(n=0, until=0.0)
    for _ in range(5):
        c.post("/api/setup", json={"code": "X", "org": "x", "username": "admin",
                                   "email": "a@b.example", "password": "abcdefghij"}, headers=H)
    # even the right code is refused during the one-minute lockout
    assert app.setup.code_ok(app.setup.code()) is False


def test_signing_in_right_after_the_wizard_on_a_fresh_start(fresh):
    """A real install: the server read the empty data at start, the one-time rename moved the data version
    to 1, the wizard wrote version 1 again, and the server kept the empty data: the first sign-in said "wrong"."""
    import importlib
    from app import packs
    importlib.reload(packs)
    a, c = fresh["app"], fresh["client"]
    a.db.master_ro()            # what a start reads before anyone has set anything up
    packs.rename_products()     # what a start runs
    a.db.master_ro()
    code = a.setup.code()
    r = c.post("/api/setup", json={"code": code, "org": "Field Team", "username": "boss", "email": "boss@example.com",
                                   "password": "Wizard-Pass-2026"}, headers=H)
    assert r.status_code == 200, r.text
    r = c.post("/api/auth/login", json={"username": "boss", "password": "Wizard-Pass-2026"}, headers=H)
    assert r.json().get("ok") is True, r.text


def test_setup_kind_is_the_installations(tmp_path, monkeypatch):
    """The wizard offered both kinds; the kind is the installation's, a different one in the body is ignored."""
    from app import setup as setupmod, pubnet
    monkeypatch.setattr(pubnet, "kind", lambda: "public")
    src = open(setupmod.__file__, encoding="utf-8").read()
    assert 'kind = pubnet.kind()' in src and 'body.get("kind")' not in src


def test_setup_mail_sender_must_be_an_address():
    """A bare name as the sender was kept; the site's own settings already ask for a full address."""
    from app import setup as setupmod
    src = open(setupmod.__file__, encoding="utf-8").read()
    assert 'return False, "mailFrom"' in src
    assert setupmod._valid_email("no-reply@kohai.example") and not setupmod._valid_email("kohai-admin")
