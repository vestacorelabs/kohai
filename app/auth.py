"""Passwords (Argon2), sessions and sign-in with lockout."""
import hashlib
import secrets
import time

from argon2 import PasswordHasher
from argon2.exceptions import InvalidHashError, VerificationError, VerifyMismatchError

from . import config, db

# Argon2id with the OWASP baseline (19 MiB, 2 iterations, 1 lane): about 23 ms per check here, against 123 ms
# with the library's default (64 MiB, 3, 4). Older hashes are redone at the next sign-in (check_needs_rehash).
_ph = PasswordHasher(time_cost=2, memory_cost=19456, parallelism=1)
COOKIE = "__Host-inf_session" if config.COOKIE_SECURE else "inf_session"  # __Host-: only this site, only HTTPS, path /
IDLE_HOURS = float(__import__("os").environ.get("KOHAI_IDLE_HOURS", "2"))
# Argon2 takes about 64 MB and a core for a moment: at most this many at once, so a crowd signing in
# together waits in line instead of filling the memory.
_slots = __import__("threading").BoundedSemaphore(int(__import__("os").environ.get("KOHAI_HASH_SLOTS",
                                                                                   str(__import__("os").cpu_count() or 2))))


def hash_password(pw: str) -> str:
    with _slots:
        return _ph.hash(pw)


def check_password(pw_hash: str, pw: str) -> bool:
    try:
        with _slots:
            return _ph.verify(pw_hash, pw)
    except (VerifyMismatchError, VerificationError, InvalidHashError):
        return False


def _token_hash(token: str) -> str:
    return hashlib.sha256(token.encode()).hexdigest()


MAX_SESSIONS = 10  # per person; the oldest ones end


def create_session(user_id: str, ip: str, agent: str, remember: bool = False) -> str:
    token = secrets.token_urlsafe(32)
    now = int(time.time())
    with db.tx() as c:
        c.execute("INSERT INTO sessions(token_hash,user_id,created,last_seen,ip,agent,remember) VALUES(?,?,?,?,?,?,?)",
                  (_token_hash(token), user_id, now, now, ip, (agent or "")[:200], 1 if remember else 0))
        c.execute("DELETE FROM sessions WHERE user_id=? AND token_hash NOT IN (SELECT token_hash FROM sessions "
                  "WHERE user_id=? ORDER BY last_seen DESC LIMIT ?)", (user_id, user_id, MAX_SESSIONS))
    return token


def session_user(token: str | None, active: bool = True):
    """User id for a valid session token, or None.

    Without "remember me" a session ends after IDLE_HOURS (2) without activity; with it, after the organization's rememberD days.
    Background polling is not activity (`active=False`), so an open, untouched tab still signs out."""
    if not token:
        return None
    th = _token_hash(token)
    rows = db.q("SELECT user_id,last_seen,remember FROM sessions WHERE token_hash=?", (th,))
    if not rows:
        return None
    uid, last, remember = rows[0]
    now = int(time.time())
    from . import orgset
    idle = orgset.get("idleH") if "KOHAI_IDLE_HOURS" not in __import__("os").environ else IDLE_HOURS
    limit = orgset.get("rememberD") * 86400 if remember else idle * 3600
    if now - last > limit:
        end_session(token)
        return None
    if active and now - last > 30:
        with db.tx() as c:
            c.execute("UPDATE sessions SET last_seen=? WHERE token_hash=?", (now, th))
    return uid


def session_key(token: str) -> str:
    return _token_hash(token)


def end_session(token: str):
    with db.tx() as c:
        c.execute("DELETE FROM sessions WHERE token_hash=?", (_token_hash(token),))


def end_user_sessions(c, user_id: str):
    c.execute("DELETE FROM sessions WHERE user_id=?", (user_id,))


TEMP_HOURS = 72  # a temporary password works this long; after that a manager sends a new one
_pair_fails = {}  # (user id, address) -> recent failure times
_pair_lock = {}  # (user id, address) -> locked until (seconds)


def _prune(now):
    if len(_pair_fails) > 10000:
        for k in [k for k, v in _pair_fails.items() if not v or now - v[-1] > 3600]:
            _pair_fails.pop(k, None)
            _pair_lock.pop(k, None)


def login(master: dict, name: str, pw: str, ip: str):
    """Returns (user, None) on success or (None, error) where error is {key, vars}.

    The error never says whether the account exists. Lockout follows the organization
    settings (default 10 failures, 15 minutes), counted per account and address, so
    someone elsewhere cannot lock a person out. Five times that many failures from
    everywhere together lock the account itself."""
    name = (name or "").strip().lower()
    org = master.get("org", {})
    lock_n = int(org.get("lockN") or 10)
    lock_min = int(org.get("lockMin") or 15)
    # In an organization the user name alone signs in, not the email too.
    # A public network keeps the email, where people sign
    # up with it.
    from . import pubnet as _pn
    by_mail = _pn.is_public()
    found = [u for u in master.get("users", [])
             if u.get("username", "").lower() == name or (by_mail and (u.get("email") or "").lower() == name)]
    user = found[0] if found else None
    generic = {"key": "srv.loginBad", "vars": {}}
    if not user or not name:
        # Spend the same time as a real check so timing does not reveal the account.
        check_password(_dummy_hash(), pw or "x")
        # a name that does not exist locks the same way after the same failures, so the lock does not reveal which
        # accounts exist
        now_s = time.time()
        _prune(now_s)
        pair = ("?" + name[:60], ip)
        if _pair_lock.get(pair, 0) > now_s:
            return None, {"key": "login.locked", "vars": {"m": max(1, int(-(-(_pair_lock[pair] - now_s) // 60)))}}
        recent = [x for x in _pair_fails.get(pair, []) if now_s - x < lock_min * 60] + [now_s]
        _pair_fails[pair] = recent
        with db.tx() as c:
            db.audit(c, None, "ev.loginFail", {"user": name[:60]}, ip)
        if len(recent) >= lock_n:
            _pair_lock[pair] = now_s + lock_min * 60
            _pair_fails[pair] = []
            return None, {"key": "login.locked", "vars": {"m": lock_min}}
        return None, generic
    rows = db.q("SELECT pw_hash,fails,lock_until,temp_set FROM credentials WHERE user_id=?", (user["id"],))
    now_s = time.time()
    now = int(now_s * 1000)
    if not rows:
        return None, generic
    pw_hash, fails, lock_until, temp_set = rows[0]
    pair = (user["id"], ip)
    _prune(now_s)
    if _pair_lock.get(pair, 0) > now_s:
        return None, {"key": "login.locked", "vars": {"m": max(1, int(-(-(_pair_lock[pair] - now_s) // 60)))}}
    if lock_until > now:
        return None, {"key": "login.locked", "vars": {"m": max(1, -(-(lock_until - now) // 60000))}}
    if not check_password(pw_hash, pw or ""):
        recent = [x for x in _pair_fails.get(pair, []) if now_s - x < lock_min * 60] + [now_s]
        _pair_fails[pair] = recent
        fails += 1
        with db.tx() as c:
            db.audit(c, None, "ev.loginFail", {"user": name[:60]}, ip)
            if fails >= lock_n * 5:
                c.execute("UPDATE credentials SET fails=0, lock_until=? WHERE user_id=?",
                          (now + lock_min * 60000, user["id"]))
                db.audit(c, None, "ev.lock", {"user": name[:60]}, ip)
                return None, {"key": "login.locked", "vars": {"m": lock_min}}
            c.execute("UPDATE credentials SET fails=? WHERE user_id=?", (fails, user["id"]))
            if len(recent) >= lock_n:
                _pair_lock[pair] = now_s + lock_min * 60
                _pair_fails[pair] = []
                db.audit(c, None, "ev.lock", {"user": name[:60]}, ip)
                return None, {"key": "login.locked", "vars": {"m": lock_min}}
        return None, generic
    if user.get("blocked") or user.get("del"):
        return None, {"key": "login.blocked", "vars": {}}
    if user.get("mustChange") and temp_set and now_s - temp_set > TEMP_HOURS * 3600:
        return None, {"key": "srv.tempExpired", "vars": {"h": TEMP_HOURS}}
    _pair_fails.pop(pair, None)
    _pair_lock.pop(pair, None)
    with db.tx() as c:
        c.execute("UPDATE credentials SET fails=0, lock_until=0 WHERE user_id=?", (user["id"],))
        if _ph.check_needs_rehash(pw_hash):
            c.execute("UPDATE credentials SET pw_hash=? WHERE user_id=?", (hash_password(pw), user["id"]))
    return user, None


def audit_login(user, ip):
    with db.tx() as c:
        db.audit(c, user.get("display"), "ev.login", {}, ip, uid=user.get("id"))


_DUMMY = None


def _dummy_hash():
    global _DUMMY
    if _DUMMY is None:
        _DUMMY = hash_password(secrets.token_hex(8))
    return _DUMMY


# ---------------------------------------------------------------- password rules (NIST SP 800-63B-4, section 3.1.1.2)

_COMMON = None


def _common():
    """Passwords people use most (the NCSC list in SecLists, MIT license), 8 characters and longer."""
    global _COMMON
    if _COMMON is None:
        import gzip
        from pathlib import Path
        p = Path(__file__).with_name("data") / "common-passwords.txt.gz"
        try:
            _COMMON = set(gzip.open(p, "rt", encoding="utf-8", errors="ignore").read().split("\n"))
        except OSError:
            _COMMON = set()
    return _COMMON


def password_problem(pw: str, min_len: int, who: dict | None = None):
    """None when the password may be used, or the reason it may not."""
    if not isinstance(pw, str) or len(pw) < max(8, min_len) or len(pw) > 64:
        return "length"
    low = pw.lower()
    if len(set(low)) < 3:
        return "simple"
    if low in _common():
        return "common"
    # The user name inside the password is allowed again ("admin" with "admin100").
    # NIST SP 800-63B lists it as a "should" check; the length and the list of leaked passwords stay.
    return None
