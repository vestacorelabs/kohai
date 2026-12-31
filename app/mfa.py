"""Two-step sign-in with a code by email.

Off by default. The system administrator turns it on for everyone, for managers
only, or leaves it to each person. A 6-digit code, valid for 10 minutes, up to 5
tries per code and 3 codes in 15 minutes. "Remember this device" skips the code
on the same device for 30 days.

An authenticator app:
TOTP as in RFC 6238 (HMAC-SHA1, 30 seconds, 6 digits), the form Google Authenticator, Microsoft Authenticator
and the others read from a QR code. Whoever turns it on gets the app's code at every sign-in instead of an email, even
when the organization leaves two-step off. A code is used once. Lost phone: a manager gives a new temporary password,
which removes the app, and the person adds it again.
"""
import base64
import struct
import hashlib
import hmac
import secrets
import time

from . import config, db, mail, store

CODE_MIN = 10
TRIES = 5
SENDS, SEND_WINDOW = 3, 15 * 60
DEVICE_DAYS = 30
STEP, DIGITS, DRIFT = 30, 6, 1  # TOTP: 30 seconds, 6 digits, one step either side for a clock a little off
DEVICE_COOKIE = "__Host-inf_device" if config.COOKIE_SECURE else "inf_device"


def _h(x: str) -> str:
    return hashlib.sha256(x.encode()).hexdigest()


def required(master, user) -> bool:
    org = master.get("org") or {}
    mode = org.get("mfa") or "off"
    # With a real mail server (not the test inbox) that has already delivered an email, an administrator always
    # gets a code. A server that was typed in and never worked locks nobody out.
    host = "graph" if org.get("smtpSec") == "graph" else (org.get("smtpHost") or "").strip()
    if host and db.get_meta("mail_ok_host") == host and \
            (store.has(master, user["id"], "admin") or store.has(master, user["id"], "manage_users")):
        return True
    if mode == "all":
        return True
    if mode == "admins":
        return store.has(master, user["id"], "manage_users") or store.has(master, user["id"], "admin")
    if mode == "user":
        return bool(user.get("mfa"))
    return False


def device_ok(user_id, token) -> bool:
    if not token:
        return False
    rows = db.q("SELECT until FROM mfa_devices WHERE token_hash=? AND user_id=?", (_h(token), user_id))
    return bool(rows) and rows[0][0] > time.time()


def remember_device(user_id) -> str:
    token = secrets.token_urlsafe(32)
    with db.tx() as c:
        c.execute("DELETE FROM mfa_devices WHERE until<?", (int(time.time()),))
        c.execute("INSERT INTO mfa_devices(token_hash,user_id,until) VALUES(?,?,?)",
                  (_h(token), user_id, int(time.time()) + DEVICE_DAYS * 86400))
    return token


def forget_devices(c, user_id):
    c.execute("DELETE FROM mfa_devices WHERE user_id=?", (user_id,))


def start(master, user, ip, brand_name, ticket=None):
    """Send a code. Returns (ticket, None) or (None, error key)."""
    if not user.get("email"):
        return None, "srv.mfaNoMail"
    now = int(time.time())
    sent = db.q("SELECT COUNT(*) FROM mfa_sends WHERE user_id=? AND ts>?", (user["id"], now - SEND_WINDOW))[0][0]
    if sent >= SENDS:
        # the limit is on emails, not on signing in.
        # A new sign-in, with the password checked, carries on with the last code if it is
        # still valid: no new email, the same 5 tries. Asking for another code (ticket given) still waits.
        if ticket is None:
            row = db.q("SELECT created,tries FROM mfa_codes WHERE user_id=?", (user["id"],))
            if row and now - row[0][0] < CODE_MIN * 60 and row[0][1] < TRIES:
                ticket = secrets.token_urlsafe(24)
                with db.tx() as c:
                    c.execute("UPDATE mfa_codes SET ticket_hash=? WHERE user_id=?", (_h(ticket), user["id"]))
                if user["id"] in _last:
                    _sent[_h(ticket)] = _last[user["id"]]
                return ticket, None
        return None, "srv.mfaWait"
    code = f"{secrets.randbelow(1_000_000):06d}"
    ticket = ticket or secrets.token_urlsafe(24)
    with db.tx() as c:
        c.execute("DELETE FROM mfa_sends WHERE ts<?", (now - SEND_WINDOW,))
        c.execute("INSERT INTO mfa_sends(user_id,ts) VALUES(?,?)", (user["id"], now))
        c.execute("INSERT INTO mfa_codes(user_id,code_hash,created,tries,ticket_hash,ip) VALUES(?,?,?,?,?,?) "
                  "ON CONFLICT(user_id) DO UPDATE SET code_hash=excluded.code_hash, created=excluded.created, "
                  "tries=0, ticket_hash=excluded.ticket_hash, ip=excluded.ip",
                  (user["id"], _h(user["id"] + ":" + code), now, 0, _h(ticket), ip))
        sub, body, html = mail.compose(master, user, "mfa", brand_name, code=code, m=CODE_MIN)
        mid = mail.queue_mail(c, user.get("email"), sub, body, html)
        db.audit(c, user.get("display"), "ev.mfaSent", {}, ip)
    mail.kick(mid)
    _sent[_h(ticket)] = mid
    _last[user["id"]] = mid
    if len(_sent) > 5000:
        _sent.clear()
        _last.clear()
    return ticket, None


_sent = {}  # ticket hash -> the email with its code, so the page can say when it could not be sent
_last = {}  # user id -> the last email with a code, for a sign-in that carries on with it


def send_state(ticket):
    """Where the email with the code stands: "sent", "failed" (the mail server refused or did not answer), or "wait"."""
    mid = _sent.get(_h(ticket or ""))
    if not mid:
        return "wait"
    r = db.q("SELECT status FROM mail_outbox WHERE id=?", (mid,))
    st = r[0][0] if r else ""
    return "sent" if st == "sent" else "failed" if st in ("retry", "failed") else "wait"


def user_for_ticket(ticket):
    rows = db.q("SELECT user_id FROM mfa_codes WHERE ticket_hash=?", (_h(ticket or ""),))
    return rows[0][0] if rows else None


APP_FAILS = 10           # wrong authenticator-app codes per person in APP_FAIL_WINDOW, across sign-ins
APP_FAIL_WINDOW = 15 * 60


def app_locked(uid) -> bool:
    """Too many wrong app codes lately. Counted per person, not per sign-in: a new sign-in with the password
    must not give a fresh set of guesses."""
    return db.q("SELECT COUNT(*) FROM mfa_fails WHERE user_id=? AND ts>?",
                (uid, int(time.time()) - APP_FAIL_WINDOW))[0][0] >= APP_FAILS


def app_failed(c, uid):
    now = int(time.time())
    c.execute("DELETE FROM mfa_fails WHERE ts<?", (now - APP_FAIL_WINDOW,))
    c.execute("INSERT INTO mfa_fails(user_id,ts) VALUES(?,?)", (uid, now))


def finish(ticket, code):
    """Check a code. Returns (user id, None) or (None, error key)."""
    rows = db.q("SELECT user_id,code_hash,created,tries FROM mfa_codes WHERE ticket_hash=?", (_h(ticket or ""),))
    if not rows:
        return None, "srv.mfaExpired"
    uid, code_hash, created, tries = rows[0]
    if time.time() - created > CODE_MIN * 60 or tries >= TRIES:
        with db.tx() as c:
            c.execute("DELETE FROM mfa_codes WHERE user_id=?", (uid,))
        return None, "srv.mfaExpired"
    if code_hash == APP and app_locked(uid):
        with db.tx() as c:
            c.execute("DELETE FROM mfa_codes WHERE user_id=?", (uid,))
        return None, "srv.mfaExpired"
    good = totp_check(uid, code) if code_hash == APP else hmac.compare_digest(code_hash, _h(uid + ":" + str(code or "").strip()))
    if not good:
        with db.tx() as c:
            c.execute("UPDATE mfa_codes SET tries=tries+1 WHERE user_id=?", (uid,))
            if code_hash == APP:
                app_failed(c, uid)
        return None, "srv.mfaBad"
    with db.tx() as c:
        c.execute("DELETE FROM mfa_codes WHERE user_id=?", (uid,))
        c.execute("DELETE FROM mfa_fails WHERE user_id=?", (uid,))
        # a code that was used proves the mailbox is the person's: the emails sent so far stop counting toward the
        # limit of 3 in 15 minutes, which is there against a stranger who has the password. A person signing in on a
        # fourth device within 15 minutes was locked out.
        c.execute("DELETE FROM mfa_sends WHERE user_id=?", (uid,))
    return uid, None


# ---------------------------------------------------------------- the authenticator app (TOTP)

def _hotp(key: bytes, counter: int) -> str:
    d = hmac.new(key, struct.pack(">Q", counter), hashlib.sha1).digest()
    o = d[-1] & 0x0F
    return f"{(struct.unpack('>I', d[o:o + 4])[0] & 0x7FFFFFFF) % 10 ** DIGITS:0{DIGITS}d}"


def _key(secret_b32: str) -> bytes:
    s = secret_b32.strip().replace(" ", "").upper()
    return base64.b32decode(s + "=" * (-len(s) % 8))


def _match(secret_b32: str, code: str, after: int, now=None):
    """The time step the code belongs to (a step later than `after`), or None."""
    code = "".join(ch for ch in str(code or "") if ch.isdigit())
    if len(code) != DIGITS:
        return None
    key, t = _key(secret_b32), int((now if now is not None else time.time()) // STEP)
    for step in range(t - DRIFT, t + DRIFT + 1):
        if step > after and hmac.compare_digest(_hotp(key, step), code):
            return step
    return None


def _row(user_id):
    r = db.q("SELECT secret,on_since,last_step FROM mfa_totp WHERE user_id=?", (user_id,))
    return (mail.decrypt_secret(r[0][0]), r[0][1], r[0][2]) if r else None


def totp_on(user_id) -> bool:
    r = db.q("SELECT on_since FROM mfa_totp WHERE user_id=?", (user_id,))
    return bool(r and r[0][0])


def totp_begin(user):
    """A new secret, kept until the person confirms it with a code from the app. Returns (secret, otpauth URI)."""
    from urllib.parse import quote
    secret = base64.b32encode(secrets.token_bytes(20)).decode().rstrip("=")
    with db.tx() as c:
        c.execute("INSERT INTO mfa_pending_totp(user_id,secret,created) VALUES(?,?,?) ON CONFLICT(user_id) DO UPDATE SET "
                  "secret=excluded.secret, created=excluded.created", (user["id"], mail.encrypt_secret(secret), int(time.time())))
    issuer = _issuer()
    label = quote(f"{issuer}:{user.get('username') or user['id']}", safe="")
    # SHA-1, 6 digits and 30 seconds are the defaults of the otpauth format, so the link leaves them out (a shorter QR code)
    uri = f"otpauth://totp/{label}?secret={secret}&issuer={quote(issuer, safe='')}"
    return secret, uri


def _issuer():
    """The name the app shows above the code: the organization's, or Kohai."""
    name = (db.master_ro().get("org") or {}).get("name")
    if isinstance(name, dict):
        name = name.get("en") or name.get("he")
    return (str(name or "").strip() or "Kohai").replace(":", " ")[:30]  # 30: the QR code stays small enough


def totp_confirm(user_id, code) -> bool:
    """Turns the app on when the code fits the secret waiting since totp_begin (within 15 minutes)."""
    r = db.q("SELECT secret,created FROM mfa_pending_totp WHERE user_id=?", (user_id,))
    if not r or time.time() - r[0][1] > 15 * 60:
        return False
    secret = mail.decrypt_secret(r[0][0])
    step = _match(secret, code, 0)
    if step is None:
        return False
    with db.tx() as c:
        c.execute("DELETE FROM mfa_pending_totp WHERE user_id=?", (user_id,))
        c.execute("INSERT INTO mfa_totp(user_id,secret,on_since,last_step) VALUES(?,?,?,?) ON CONFLICT(user_id) DO UPDATE SET "
                  "secret=excluded.secret, on_since=excluded.on_since, last_step=excluded.last_step",
                  (user_id, mail.encrypt_secret(secret), int(time.time()), step))
    return True


def totp_check(user_id, code) -> bool:
    """A code from the app, once only (the step is kept, so the same code does not work twice)."""
    row = _row(user_id)
    if not row or not row[1]:
        return False
    step = _match(row[0], code, row[2])
    if step is None:
        return False
    with db.tx() as c:
        c.execute("UPDATE mfa_totp SET last_step=? WHERE user_id=? AND last_step<?", (step, user_id, step))
    return True


def totp_off(c, user_id):
    c.execute("DELETE FROM mfa_totp WHERE user_id=?", (user_id,))
    c.execute("DELETE FROM mfa_pending_totp WHERE user_id=?", (user_id,))


def start_app(user, ip):
    """A sign-in that waits for the app's code: a ticket, no email."""
    ticket = secrets.token_urlsafe(24)
    with db.tx() as c:
        c.execute("INSERT INTO mfa_codes(user_id,code_hash,created,tries,ticket_hash,ip) VALUES(?,?,?,?,?,?) "
                  "ON CONFLICT(user_id) DO UPDATE SET code_hash=excluded.code_hash, created=excluded.created, "
                  "tries=0, ticket_hash=excluded.ticket_hash, ip=excluded.ip",
                  (user["id"], APP, int(time.time()), 0, _h(ticket), ip))
    return ticket


APP = "app"  # code_hash of a sign-in that waits for the authenticator app


def ticket_kind(ticket) -> str:
    rows = db.q("SELECT code_hash FROM mfa_codes WHERE ticket_hash=?", (_h(ticket or ""),))
    return "app" if rows and rows[0][0] == APP else "mail"
