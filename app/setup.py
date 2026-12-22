"""First-run setup in the browser.

When the server starts for the first time in web-setup mode (KOHAI_SETUP=web, which install.sh sets for an
organization install), the database is left empty and a setup page is served instead of the app. The page is gated
by a setup code printed to the container logs, so only whoever can read the logs on the machine can finish setup.

What the wizard does, in one step on the server (POST /api/setup):
- creates the organization and the first system administrator with the password chosen here (no temporary password),
- optionally saves the outgoing mail server (and can send a test first, POST /api/setup/mail-test),
- optionally takes the organization's TLS certificate (POST /api/setup/cert), staged for the next restart.

The code is kept in the database (survives a restart) so the same code k_eeps working until setup is done.
"""
import hmac
import os
import secrets
import time

from . import auth, config, db, pubnet, seed

ATTEMPTS = {"n": 0, "until": 0.0}  # a short lockout after wrong codes, so the code cannot be guessed


def web_mode() -> bool:
    """KOHAI_SETUP=web, or a wizard that was started here and never finished: its code is in the database. Without the
    second part, starting again without the setting (install.sh run again by "kohai proxy" before the wizard was done)
    made the server create "My organization" with a temporary admin password in the log."""
    if os.environ.get("KOHAI_SETUP", "") == "web":
        return True
    try:
        return bool(db.get_meta("setup_code")) and db.get_meta("initialized") != "1"
    except Exception:
        return False


def needed() -> bool:
    """True while the server is waiting for setup in the browser."""
    return web_mode() and db.get_meta("initialized") != "1"


def code() -> str:
    """The setup code, made once and kept until setup is done."""
    db.connect()
    c = db.get_meta("setup_code")
    if not c:
        c = "-".join("".join(secrets.choice(string_digits_upper()) for _ in range(4)) for _ in range(3))
        with db.tx() as cur:
            db.set_meta(cur, "setup_code", c)
    return c


def string_digits_upper():
    # no 0/O or 1/I, so the code is easy to read off the screen and type
    return "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"


def code_ok(given: str) -> bool:
    now = time.time()
    if ATTEMPTS["until"] > now:
        return False
    ok = hmac.compare_digest((given or "").strip().upper(), code().upper())
    if ok:
        ATTEMPTS["n"] = 0
    else:
        ATTEMPTS["n"] += 1
        if ATTEMPTS["n"] >= 5:
            ATTEMPTS["until"] = now + 60  # five wrong tries: wait a minute
            ATTEMPTS["n"] = 0
    return ok


def _valid_email(e: str) -> bool:
    e = (e or "").strip()
    return 3 < len(e) <= 254 and e.count("@") == 1 and "." in e.split("@")[1] and " " not in e


def run(body: dict) -> tuple:
    """Create the organization and the first administrator. Returns (ok, error_or_none)."""
    if db.get_meta("initialized") == "1":
        return False, "done"
    org = str(body.get("org") or "").strip()
    if not 1 <= len(org) <= 80:
        return False, "org"
    lang = body.get("lang") if body.get("lang") in ("he", "en") else "en"
    username = str(body.get("username") or "").strip().lower()
    if not (3 <= len(username) <= 32) or not all(ch.isalnum() or ch in "._-" for ch in username):
        return False, "user"
    email = str(body.get("email") or "").strip()
    if not _valid_email(email):
        return False, "email"
    pw = str(body.get("password") or "")
    if len(pw) < 10 or len(pw) > 200:
        return False, "pw"

    # the kind is the installation's (install.sh, KOHAI_KIND), not a choice in the wizard: an organization made in the
    # public network's folder kept its port, data and backups apart from the real one
    kind = pubnet.kind()
    master = (pubnet.initial_master if kind == "public" else seed.initial_master)(org, lang, email)
    master["users"][0]["username"] = username
    master["users"][0]["email"] = email
    master["users"][0]["mustChange"] = False  # the password chosen here is the real one, no temporary step

    mail = body.get("mail") or {}
    host = str(mail.get("host") or "").strip()
    secret = None
    if host:
        try:
            port = int(mail.get("port") or 587)
        except (TypeError, ValueError):
            return False, "mailPort"
        if not 1 <= port <= 65535 or mail.get("sec") not in ("starttls", "tls", "none"):
            return False, "mail"
        # a full address or none: a bare name was kept, and Gmail put the account's address in its place
        mfrom = str(mail.get("from") or "").strip()
        if mfrom and not _valid_email(mfrom):
            return False, "mailFrom"
        master["org"].update(smtpHost=host, smtpPort=str(port), smtpSec=mail.get("sec"),
                             smtpUser=str(mail.get("user") or "").strip(),
                             mailFrom=str(mail.get("from") or "").strip())
        secret = str(mail.get("password") or "")

    with db.tx() as c:
        db.save_master(c, master, master.keys())
        c.execute("INSERT INTO credentials(user_id,pw_hash,temp_set) VALUES(?,?,?)",
                  ("p1", auth.hash_password(pw), 0))
        if secret:
            from . import mail as mailmod
            db.set_meta(c, "smtp_pass_enc", mailmod.encrypt_secret(secret))
        db.set_meta(c, "version", db.version() + 1)  # above anything a start may have read, so no one keeps the empty data
        pubnet.set_kind(c, kind)
        db.set_meta(c, "initialized", 1)
        db.set_meta(c, "setup_code", "")  # the code stops working the moment setup is done
        db.audit(c, None, "ev.install", {"x": org})
    return True, None


def save_cert(cert_pem: bytes, key_pem: bytes) -> tuple:
    """Stage the organization's certificate. Checked here; it takes effect when the server restarts
    (uvicorn reads the certificate once, at start)."""
    tls = config.DATA_DIR / "tls"
    try:
        from cryptography.hazmat.primitives.serialization import load_pem_private_key
        from cryptography import x509
        crt = x509.load_pem_x509_certificate(cert_pem)
        key = load_pem_private_key(key_pem, password=None)
        if crt.public_key().public_numbers() != key.public_key().public_numbers():
            return False, "match"
    except Exception:
        return False, "parse"
    tls.mkdir(parents=True, exist_ok=True)
    (tls / "cert.pem").write_bytes(cert_pem)
    kp = tls / "key.pem"
    kp.write_bytes(key_pem)
    try:
        kp.chmod(0o600)
        (tls / ".org").write_text("1")
    except OSError:
        pass
    return True, None
