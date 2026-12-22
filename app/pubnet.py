"""The public network as a server of its own (project decisions).

The same code runs in one of two kinds, chosen once in the setup wizard and kept in the database:
- "org": an organization. It has no public posts and no public accounts. Its settings hold the address of a
  public server (empty = off). The "public" button goes to that address, a different site with its own sign-in.
- "public": a public network. Anyone registers with a personal email, writes by field, and confirms the email
  before the first post. There are no units, onboarding, practice or stickers. The administrator edits the fields.

Linking the two accounts: the person does it himself, in the browser, with the password of
the public account typed only on the public site. The public server makes a random link token and sends the
browser back to the organization with it. The organization keeps only that token, the public name and the
address. Neither server ever calls the other.
"""
import hashlib
import hmac
import json
import os
import re
import secrets
import threading
import time

from . import auth, db, mail

KINDS = ("org", "public")

# the fields a new public network starts with; the administrator edits them in Settings
FIELDS = [
    {"id": "it", "i": "lan", "name": {"he": "מחשוב ורשתות", "en": "IT and networks"}},
    {"id": "elec", "i": "bolt", "name": {"he": "חשמל", "en": "Electrical"}},
    {"id": "hvac", "i": "mode_fan", "name": {"he": "מיזוג אוויר", "en": "HVAC"}},
    {"id": "cctv", "i": "videocam", "name": {"he": "מצלמות ואבטחה", "en": "Cameras and security"}},
    {"id": "solar", "i": "solar_power", "name": {"he": "סולארי", "en": "Solar"}},
    {"id": "plumb", "i": "plumbing", "name": {"he": "אינסטלציה", "en": "Plumbing"}},
    {"id": "other", "i": "category", "name": {"he": "כללי", "en": "General"}},
]
MAX_FIELDS = 40

CODE_MIN = 30          # a confirmation code works for half an hour
CODE_TRIES = 5
SENDS_PER_HOUR = 5
LINK_STATE_MIN = 15    # an organization waits this long for the person to come back from the public site

_kind = {"v": None, "conn": None}
# sending and checking a code read, change and write one record: one at a time, so parallel requests cannot
# send more codes or try more guesses than the limits allow
_code_lock = threading.Lock()


def kind() -> str:
    """The kind of this server. The database decides once it is set; before that, KOHAI_KIND (default org)."""
    if _kind["v"] is None or _kind["conn"] is not db._conn:
        _kind["conn"] = db._conn
        v = db.get_meta("kind")
        if v not in KINDS:
            v = os.environ.get("KOHAI_KIND", "org")
            v = v if v in KINDS else "org"
        _kind["v"] = v
    return _kind["v"]


def is_public() -> bool:
    return kind() == "public"


def set_kind(c, v):
    db.set_meta(c, "kind", v)
    _kind["v"], _kind["conn"] = v, db._conn


def forget():
    """For tests and restores: read the kind from the database again."""
    _kind["v"] = None


def fields(m):
    f = (m.get("org") or {}).get("fields")
    return f if isinstance(f, list) and f else FIELDS


def field_ids(m):
    return {x.get("id") for x in fields(m) if isinstance(x, dict)}


_ID = re.compile(r"^[a-z0-9_-]{1,24}$")
_ICON = re.compile(r"^[a-z0-9_]{1,40}$")


def fields_ok(lst) -> bool:
    if lst is None:
        return True
    if not isinstance(lst, list) or not 1 <= len(lst) <= MAX_FIELDS:
        return False
    seen = set()
    for f in lst:
        if not isinstance(f, dict) or set(f) - {"id", "i", "name"}:
            return False
        if not _ID.match(str(f.get("id") or "")) or f["id"] in seen:
            return False
        seen.add(f["id"])
        if f.get("i") is not None and not _ICON.match(str(f.get("i"))):
            return False
        n = f.get("name")
        if not isinstance(n, dict) or set(n) - {"he", "en"}:
            return False
        if not any(isinstance(n.get(k), str) and n.get(k).strip() for k in ("he", "en")):
            return False  # one language is enough
        if any(not isinstance(v, str) or len(v) > 60 for v in n.values()):
            return False
    return True


def initial_master(name: str, lang: str, admin_email: str) -> dict:
    """A new public network: one administrator, the fields, no units."""
    from . import seed
    return {
        "org": {"name": {"en": name, "he": name}, "lang": lang, "theme": "material", "vis": "public",
                "pwMin": 10, "lockN": 10, "lockMin": 15, "logDays": 730, "fields": FIELDS,
                "comments": 1, "votes": 1, "answering": 1},
        "units": [], "regions": [], "roles": [dict(r, name={"en": "Member", "he": "חבר"}) if r["id"] == "member" else r
                  for r in seed.ROLES if r["id"] != "unit_admin"],  # no units here
        "users": [{"id": "p1", "username": "admin", "display": seed.ADMIN_NAME.get(lang, seed.ADMIN_NAME["en"]),
                   "email": admin_email, "phone": "", "units": [], "region": "", "mustChange": True, "blocked": False,
                   "lang": "device", "theme": "material", "mode": "device", "role": "", "company": "", "field": "",
                   "verified": True, "toured": 1}],
        "assign": [{"user": "p1", "role": "sys_admin", "scope": "org"}],
        "onboard": {}, "mentor": {}, "misses": [], "extra": [], "answers": {}, "comments": {},
        "reviews": [], "cats": seed.CATS, "pcat": {}, "seq": 100,  # the organization's base categories
        "v8": 1, "v9": 1, "v10": 1, "v11": 1,
    }


# ---------------------------------------------------------------- confirming the email (before the first post)

def _h(x: str) -> str:
    return hashlib.sha256(x.encode()).hexdigest()


# ---------------------------------------------------------------- linking (both sides)

_ORIGIN = re.compile(r"^https?://[a-z0-9.-]{1,200}(:\d{1,5})?$")


def origin(s) -> str:
    """The scheme, host and port of an address, or "" when it is not a plain web address."""
    s = str(s or "").strip().rstrip("/").lower()
    m = re.match(r"^(https?://[^/?#\s]+)", s)
    s = m.group(1) if m else ""
    return s if _ORIGIN.match(s) else ""


def new_token() -> str:
    return secrets.token_urlsafe(24)


def token_hash(tok: str) -> str:
    return _h("kohai-link:" + str(tok or ""))


def start_state(uid) -> str:
    """The organization side: a one-time value the browser carries to the public site and back."""
    st = secrets.token_urlsafe(16)
    with db.tx() as c:
        db.set_meta(c, "lstate:" + uid, json.dumps({"h": _h(st), "at": int(time.time())}))
    return st


def take_state(uid, st) -> bool:
    key = "lstate:" + uid
    rec = json.loads(db.get_meta(key) or "{}")
    ok = bool(rec.get("h")) and time.time() - rec.get("at", 0) < LINK_STATE_MIN * 60 and \
        hmac.compare_digest(rec["h"], _h(str(st or "")))
    if rec:
        with db.tx() as c:
            c.execute("DELETE FROM meta WHERE key=?", (key,))
    return ok


def password_ok(master, pw, user):
    return auth.password_problem(pw, int((master.get("org") or {}).get("pwMin") or 10), user)


# ---------------------------------------------------------------- a sign-up that waits for its code
# The sign-up told anyone that an address already has an account. Now nothing is
# created before the code: the sign-up waits under a random token, every address gets the same answer, the owner of
# an address that already has an account gets "you already have an account" in place of a code, and that token's
# code never works. The token lives CODE_MIN minutes.

def pending_start(master, data, existing, brand_name):
    """Keeps the sign-up, sends the code (or the "you have an account" mail) and returns the token."""
    now = int(time.time())
    token = secrets.token_urlsafe(18)
    code = f"{secrets.randbelow(1_000_000):06d}"
    rec = {"d": data, "at": now, "tries": 0, "sends": [now], "h": "" if existing else _h(token + ":" + code),
           "x": existing.get("id") if existing else ""}
    with db.tx() as c:
        # sign-ups that were never finished go after their time
        for k, v in c.execute("SELECT key,value FROM meta WHERE key LIKE 'signup:%'").fetchall():
            try:
                old = json.loads(v).get("at", 0)
            except ValueError:
                old = 0
            if now - old > CODE_MIN * 60:
                c.execute("DELETE FROM meta WHERE key=?", (k,))
        db.set_meta(c, "signup:" + token, json.dumps(rec))
        mid = _pending_mail(c, master, rec, code, brand_name)
    mail.kick(mid)
    return token


def _pending_mail(c, master, rec, code, brand_name):
    d = rec["d"]
    if rec.get("x"):
        u = next((x for x in master.get("users", []) if x.get("id") == rec["x"]), None) or {}
        sub, body, html = mail.compose(master, u, "exists", brand_name)
        return mail.queue_mail(c, u.get("email") or d["email"], sub, body, html)
    who = {"display": d["name"], "email": d["email"], "lang": d.get("lang") or "device"}
    sub, body, html = mail.compose(master, who, "verify", brand_name, code=code, m=CODE_MIN)
    return mail.queue_mail(c, d["email"], sub, body, html)


def pending_get(token):
    if not isinstance(token, str) or not re.fullmatch(r"[A-Za-z0-9_-]{16,40}", token):
        return None
    rec = json.loads(db.get_meta("signup:" + token) or "{}")
    if not rec or time.time() - rec.get("at", 0) > CODE_MIN * 60:
        return None
    return rec


def pending_resend(master, token, brand_name):
    with _code_lock:
        rec = pending_get(token)
        if not rec:
            return "pub.codeOld"
        now = int(time.time())
        sends = [x for x in rec.get("sends", []) if now - x < 3600]
        if len(sends) >= SENDS_PER_HOUR:
            return "pub.codeWait"
        code = f"{secrets.randbelow(1_000_000):06d}"
        rec.update(sends=sends + [now], tries=0)
        if rec.get("h"):
            rec["h"] = _h(token + ":" + code)
        with db.tx() as c:
            db.set_meta(c, "signup:" + token, json.dumps(rec))
            mid = _pending_mail(c, master, rec, code, brand_name)
        mail.kick(mid)
        return None


def pending_check(token, code):
    """(data, None) when the code is right (the sign-up is forgotten), or (None, error key)."""
    with _code_lock:
        rec = pending_get(token)
        if not rec or rec.get("tries", 0) >= CODE_TRIES:
            return None, "pub.codeOld"
        ok = bool(rec.get("h")) and hmac.compare_digest(rec["h"], _h(token + ":" + str(code or "").strip()))
        with db.tx() as c:
            if ok:
                c.execute("DELETE FROM meta WHERE key=?", ("signup:" + token,))
            else:
                rec["tries"] = rec.get("tries", 0) + 1
                db.set_meta(c, "signup:" + token, json.dumps(rec))
        return (rec["d"], None) if ok else (None, "pub.codeBad")
