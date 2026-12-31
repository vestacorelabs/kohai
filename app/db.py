"""SQLite storage.

Shared organization data is kept one row per collection (users, posts, units,
answers and so on) as JSON. Things that must never reach the browser live in
their own tables: password hashes, sessions, the audit log, uploaded files and
the mail queue. Personal marks (votes, saved, follows) are stored per user.
"""
import hashlib
import hmac
import os
import json
import sqlite3
import threading
import time
import contextvars
from contextlib import contextmanager

from . import config, syslog

_lock = threading.RLock()
# Held by every write transaction, and by a write that reads the shared data first (store.SAVE_LOCK), from the read to
# the write, so no transaction lands in between and is overwritten. Always taken before _lock, never inside it.
_wlock = threading.RLock()
_conn = None

SCHEMA = """
CREATE TABLE IF NOT EXISTS meta(key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS collections(key TEXT PRIMARY KEY, data TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS personal(user_id TEXT NOT NULL, key TEXT NOT NULL, data TEXT NOT NULL,
  PRIMARY KEY(user_id, key));
CREATE TABLE IF NOT EXISTS credentials(user_id TEXT PRIMARY KEY, pw_hash TEXT NOT NULL,
  fails INTEGER NOT NULL DEFAULT 0, lock_until INTEGER NOT NULL DEFAULT 0, temp_set INTEGER NOT NULL DEFAULT 0);
CREATE TABLE IF NOT EXISTS sessions(token_hash TEXT PRIMARY KEY, user_id TEXT NOT NULL,
  created INTEGER NOT NULL, last_seen INTEGER NOT NULL, ip TEXT, agent TEXT, remember INTEGER NOT NULL DEFAULT 1);
CREATE TABLE IF NOT EXISTS audit_log(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL,
  actor TEXT, key TEXT NOT NULL, vars TEXT NOT NULL, ip TEXT, hash TEXT, actor_id TEXT);
CREATE TABLE IF NOT EXISTS media(id TEXT PRIMARY KEY, mime TEXT NOT NULL, size INTEGER NOT NULL,
  owner TEXT, created INTEGER NOT NULL, name TEXT, state TEXT NOT NULL DEFAULT 'ready', info TEXT);
CREATE TABLE IF NOT EXISTS mfa_codes(user_id TEXT PRIMARY KEY, code_hash TEXT NOT NULL, created INTEGER NOT NULL,
  tries INTEGER NOT NULL DEFAULT 0, ticket_hash TEXT NOT NULL, ip TEXT);
CREATE TABLE IF NOT EXISTS mfa_sends(user_id TEXT NOT NULL, ts INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS mfa_fails(user_id TEXT NOT NULL, ts INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS mfa_devices(token_hash TEXT PRIMARY KEY, user_id TEXT NOT NULL, until INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS mfa_totp(user_id TEXT PRIMARY KEY, secret TEXT NOT NULL, on_since INTEGER NOT NULL DEFAULT 0,
  last_step INTEGER NOT NULL DEFAULT 0);
CREATE TABLE IF NOT EXISTS mfa_pending_totp(user_id TEXT PRIMARY KEY, secret TEXT NOT NULL, created INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS notes(id INTEGER PRIMARY KEY AUTOINCREMENT, user_id TEXT NOT NULL, ts INTEGER NOT NULL,
  kind TEXT NOT NULL, vars TEXT NOT NULL, mailed INTEGER NOT NULL DEFAULT 0);
CREATE INDEX IF NOT EXISTS notes_user ON notes(user_id, id);
CREATE TABLE IF NOT EXISTS mail_outbox(id INTEGER PRIMARY KEY AUTOINCREMENT, created INTEGER NOT NULL,
  to_addr TEXT NOT NULL, subject TEXT NOT NULL, body TEXT NOT NULL, status TEXT NOT NULL,
  tries INTEGER NOT NULL DEFAULT 0, last_error TEXT, html TEXT);
"""


class _Result:
    def __init__(self, rows, lastrowid):
        self._rows, self.lastrowid = rows, lastrowid

    def fetchall(self):
        return self._rows


class _Apsw:
    """apsw ships its own SQLite (3.54 or newer, as the spec requires), with the same calls the code uses."""

    def __init__(self, path):
        import apsw
        self.c = apsw.Connection(str(path))
        self.c.set_busy_timeout(5000)

    def execute(self, sql, args=()):
        rows = [tuple(r) for r in self.c.execute(sql, args)]
        return _Result(rows, self.c.last_insert_rowid())

    def executescript(self, sql):
        for _ in self.c.execute(sql):
            pass

    def close(self):
        self.c.close()


def sqlite_version():
    try:
        import apsw
        return apsw.sqlite_lib_version()
    except ImportError:
        return sqlite3.sqlite_version


def connect():
    global _conn
    if _conn is not None:  # every query passes here; the lock is needed only the first time (it was a queue under load)
        return _conn
    with _lock:
        if _conn is None:
            config.DATA_DIR.mkdir(parents=True, exist_ok=True)
            config.MEDIA_DIR.mkdir(parents=True, exist_ok=True)
            try:
                _conn = _Apsw(config.DB_PATH)
            except ImportError:
                _conn = sqlite3.connect(config.DB_PATH, check_same_thread=False, isolation_level=None)
            _conn.execute("PRAGMA journal_mode=WAL")
            _conn.execute("PRAGMA foreign_keys=ON")
            _conn.execute("PRAGMA secure_delete=ON")  # deleted text (old emails with codes) is written over, not left in the file
            _conn.executescript(SCHEMA)
        return _conn


def reset_for_tests():
    global _conn
    with _lock:
        if _conn is not None:
            _conn.close()
        _conn = None


@contextmanager
def tx():
    """One write transaction at a time."""
    c = connect()
    with _wlock, _lock:
        c.execute("BEGIN IMMEDIATE")
        try:
            yield c
            c.execute("COMMIT")
        except BaseException:
            c.execute("ROLLBACK")
            raise


def q(sql, args=()):
    c = connect()
    with _lock:
        return c.execute(sql, args).fetchall()


def get_meta(key, default=None):
    r = q("SELECT value FROM meta WHERE key=?", (key,))
    return r[0][0] if r else default


def set_meta(c, key, value):
    c.execute("INSERT INTO meta(key,value) VALUES(?,?) ON CONFLICT(key) DO UPDATE SET value=excluded.value",
              (key, str(value)))


def version() -> int:
    return int(get_meta("version", "0"))


def load_master() -> dict:
    """A fresh copy of all shared data, safe to change (for the code that writes)."""
    return {k: json.loads(v) for k, v in q("SELECT key,data FROM collections")}


_ro = {"v": None, "m": None, "personal": {}}


def master_ro() -> dict:
    """The shared data for reading, parsed once per version and shared by every request.
    Never change what it returns: write paths use load_master()."""
    c = connect()
    with _lock:
        v = int((c.execute("SELECT value FROM meta WHERE key='version'").fetchall() or [["0"]])[0][0])
        if _ro["v"] != v:
            prev_raw, prev = _ro.get("raw") or {}, _ro.get("m") or {}
            raw = dict(c.execute("SELECT key,data FROM collections").fetchall())
            m = {}
            for k, d in raw.items():
                if k in prev and prev_raw.get(k) == d:
                    m[k] = prev[k]  # unchanged collection: the same object as before
                else:
                    m[k] = _share(json.loads(d), prev.get(k))
            _ro.update(m=m, raw=raw, personal={}, v=v)
        return _ro["m"]


def _share(new, old):
    """Records equal to those of the previous version become those same objects. Views that pages still
    work from hold older versions; this way each version costs only what changed in it, not a full copy
    (the 200-person load test grew to almost 900 MB without it)."""
    if isinstance(new, list) and isinstance(old, list):
        by_id = {r["id"]: r for r in old if isinstance(r, dict) and "id" in r}
        return [by_id[r["id"]] if isinstance(r, dict) and r.get("id") in by_id and by_id[r["id"]] == r else r for r in new]
    if isinstance(new, dict) and isinstance(old, dict):
        return {k: old[k] if k in old and old[k] == x else x for k, x in new.items()}
    return new


def ro_version():
    return _ro["v"]


def save_master(c, master: dict, changed_keys):
    for k in changed_keys:
        if k in master:
            c.execute("INSERT INTO collections(key,data) VALUES(?,?) ON CONFLICT(key) DO UPDATE SET data=excluded.data",
                      (k, json.dumps(master[k], ensure_ascii=False)))
        else:
            c.execute("DELETE FROM collections WHERE key=?", (k,))


def load_personal(user_id: str) -> dict:
    return {k: json.loads(v) for k, v in q("SELECT key,data FROM personal WHERE user_id=?", (user_id,))}


def all_personal(key: str) -> dict:
    """Everybody's votes or saved posts, parsed once per version."""
    master_ro()
    cache = _ro["personal"]
    if key not in cache:
        cache[key] = {u: json.loads(v) for u, v in q("SELECT user_id,data FROM personal WHERE key=?", (key,))}
    return cache[key]


def save_personal(c, user_id, key, value):
    c.execute("INSERT INTO personal(user_id,key,data) VALUES(?,?,?) ON CONFLICT(user_id,key) DO UPDATE SET data=excluded.data",
              (user_id, key, json.dumps(value, ensure_ascii=False)))


_audit_key = {"k": None}


def _log_key():
    """The key of the log chain, in a file next to the database and never inside it (nor in a backup), so whoever
    can only edit the database cannot write lines that pass the check."""
    if _audit_key["k"] is None:
        from . import config
        p = config.DATA_DIR / "audit.key"
        try:
            k = p.read_bytes()
        except FileNotFoundError:
            k = b""
        if len(k) != 32:
            k = os.urandom(32)
            fd = os.open(str(p), os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
            with os.fdopen(fd, "wb") as f:
                f.write(k)
        _audit_key["k"] = k
    return _audit_key["k"]


def _row_hash(prev, ts, actor, key, vars_json, ip, actor_id=None):
    row = [prev, ts, actor, key, vars_json, ip, actor_id]
    return hmac.new(_log_key(), json.dumps(row, ensure_ascii=False).encode(), hashlib.sha256).hexdigest()


# the signed-in person of the request being served, set when the session is read (app/main.py current_user)
request_uid = contextvars.ContextVar("request_uid", default=None)
# the phone the request came from (the app sends its device id and the phone's own address; the address the server
# sees is often a proxy's, the same for everyone): set from the request in app/main.py client_ip and current_user
request_dev = contextvars.ContextVar("request_dev", default=None)


def _actor_id(actor, uid):
    """The id of the person a line is about. Given, or the signed-in person of this request when the name is theirs."""
    if uid is not None or actor is None:
        return uid
    rid = request_uid.get()
    if rid is None:
        return None
    for u in (master_ro().get("users") or []):
        if u.get("id") == rid:
            return rid if u.get("display") == actor else None
    return None


def audit(c, actor, key, vars_=None, ip=None, ts=None, uid=None):
    """One line in the log. Each line carries a hash of the line before it, so a changed or
    deleted line breaks the chain (python -m app.cli verify-log). A copy goes to syslog when set.
    The line keeps the person's id next to the name, so a new name does not split the history."""
    ts = int(ts or time.time() * 1000)
    dev = request_dev.get()
    if dev and not (vars_ or {}).get("dev"):
        # what the organization settings allow to keep (logDev, logDevIp); the person cannot turn it off in the app
        try:
            from . import orgset
            add = {}
            if dev.get("dev") and orgset.get("logDev"):
                add["dev"] = dev["dev"]
            if dev.get("dip") and orgset.get("logDevIp"):
                add["dip"] = dev["dip"]
            if add:
                vars_ = {**(vars_ or {}), **add}
        except Exception:
            pass
    vj = json.dumps(vars_ or {}, ensure_ascii=False)
    aid = _actor_id(actor, uid)
    r = c.execute("SELECT hash FROM audit_log ORDER BY id DESC LIMIT 1").fetchall()
    prev = (r[0][0] if r else "") or ""
    h = _row_hash(prev, ts, actor, key, vj, ip, aid)
    c.execute("INSERT INTO audit_log(ts,actor,key,vars,ip,hash,actor_id) VALUES(?,?,?,?,?,?,?)",
              (ts, actor, key, vj, ip, h, aid))
    syslog.send(ts, actor, key, vars_ or {}, ip, aid)


PRUNED = "ev.logPruned"


def verify_log():
    """(lines checked, id of the first line that does not match, or None).
    The first line must follow the start of the log, or the last line the retention removed: the retention writes
    that line's hash into the log itself (PRUNED), so lines removed from the start by hand are found too."""
    anchor = ""
    r = q("SELECT vars FROM audit_log WHERE key=? ORDER BY id DESC LIMIT 1", (PRUNED,))
    if r:
        try:
            anchor = str(json.loads(r[0][0]).get("anchor") or "")
        except (ValueError, AttributeError):
            anchor = None
    prev, n = anchor, 0
    for rid, ts, actor, key, vj, ip, h, aid in q("SELECT id,ts,actor,key,vars,ip,hash,actor_id FROM audit_log ORDER BY id"):
        if prev is None or _row_hash(prev, ts, actor, key, vj, ip, aid) != h:
            return n, rid
        prev = h
        n += 1
    return n, None


def audit_last_id():
    """The newest line of the log, to know when an admin's view needs the log read again."""
    r = q("SELECT MAX(id) FROM audit_log")
    return (r[0][0] if r else 0) or 0



def recent_audit(limit=1000, days=730):
    """The log as the admin page shows it, one line per action, with the address it came from. Reading lines
    (ev.read) stay in the database and in syslog."""
    since = int((time.time() - days * 86400) * 1000)
    rows = q("SELECT ts,actor,key,vars,ip FROM audit_log WHERE ts>=? AND key NOT IN ('ev.read', ?) ORDER BY id DESC LIMIT ?",
             (since, PRUNED, limit))
    return [{"ts": ts, "actor": a, "key": k, "vars": json.loads(v), "n": 1, "ip": ip or ""} for ts, a, k, v, ip in reversed(rows)]


def prune_audit(days):
    since = int((time.time() - days * 86400) * 1000)
    with tx() as c:
        last = c.execute("SELECT id,hash FROM audit_log WHERE ts<? ORDER BY id DESC LIMIT 1", (since,)).fetchall()
        c.execute("DELETE FROM audit_log WHERE ts<?", (since,))
        if last:
            # the chain now starts after this line: keep its hash in the log, so verify_log knows where it starts
            first = c.execute("SELECT id FROM audit_log ORDER BY id LIMIT 1").fetchall()
            if first:
                audit(c, None, PRUNED, {"anchor": last[0][1], "upto": last[0][0], "first": first[0][0]})
