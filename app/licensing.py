"""Updates and license status, checked against a signed status file published by the maintainer.

How it works
- Installations carry no id. The check is a plain GET of the public status file, the same request for
  everyone, and the only filtering (a revoked license key) happens on the installation itself. Only outgoing
  HTTPS to one host is needed, nothing comes in. KOHAI_STATUS_CHECK=0 turns the check off completely.
- The status file is JSON: {"payload": "<json text>", "sig": "<base64 Ed25519 signature>",
  "sig_mldsa65": "<base64 ML-DSA-65 signature>"}. Both are checked (hybrid, post-quantum).
  Only a payload signed with the maintainer's private key can lock a system, and only one that took a license
  key (Settings): an installation with no key is never locked from outside. The matching public key is
  app/release_key.pub (JSON with both public keys). Without that file nothing is ever locked, and the
  check is used only to say that a newer version exists.
- Payload fields:
    latest   newest version, e.g. "1.0"
    notes    {"he": "...", "en": "..."} what changed
    zip      download address of the newest package, and sha256 its hash (used by update.sh)
    mode     "open" (default: never locks because of the network) or "licensed" (installations with a key)
    grace_days  in "licensed" mode: how many days without a successful check before the system locks
    licenses    in "licensed" mode: list of sha256 hashes of valid license keys, or {"hash": "...", "until": "YYYY-MM-DD"}
    revoked  list of license-key hashes that are locked at once
    lock_all true locks every installation that has a license key
    message  {"he": "...", "en": "..."} shown on the lock page
    announce list of messages from the maintainer to system admins:
             {"id": "a1", "he": "...", "en": "...", "until": "YYYY-MM-DD", "level": "info"|"warn"}
             Every installation sees every message. Only a signed file can carry them.
    licenses items may carry "features": ["name", ...]: extra abilities a valid license key turns on
- A locked system keeps all its data. Sign-in, reading and saving stop; a system admin can still
  download a backup. When the status file stops listing the installation, it opens again on the next check.
"""
import base64
import hashlib
import json
import os
import threading
import time
import urllib.request

from . import config, db
from .version import VERSION

STATUS_URL = os.environ.get("KOHAI_STATUS_URL", "https://raw.githubusercontent.com/vestacorelabs/kohai/main/status.json")
CHECK_EVERY = int(os.environ.get("KOHAI_STATUS_EVERY", str(6 * 3600)))  # seconds
PUBKEY_FILE = config.ROOT / "app" / "release_key.pub"
_lock = threading.Lock()


def forget_old_id():
    """An installation id is never kept: one left by an earlier build is removed, with everything tied to it."""
    if db.get_meta("install_id") is not None:
        with db.tx() as c:
            c.execute("DELETE FROM meta WHERE key='install_id'")


def _pubkeys():
    """The maintainer's public keys: (Ed25519, ML-DSA-65 or None).

    release_key.pub is JSON {"ed25519": b64, "mldsa65": b64} (hybrid, post-quantum). A file with only a base64
    Ed25519 key (the first format) still works, with the classical signature alone."""
    try:
        text = PUBKEY_FILE.read_text().strip()
    except OSError:
        return None, None
    try:
        from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PublicKey
        if text.startswith("{"):
            d = json.loads(text)
            ed = Ed25519PublicKey.from_public_bytes(base64.b64decode(d["ed25519"]))
            pq = None
            if d.get("mldsa65"):
                from cryptography.hazmat.primitives.asymmetric.mldsa import MLDSA65PublicKey
                pq = MLDSA65PublicKey.from_public_bytes(base64.b64decode(d["mldsa65"]))
            return ed, pq
        return Ed25519PublicKey.from_public_bytes(base64.b64decode(text)), None
    except Exception:
        return None, None


def verify(envelope):
    """Returns (payload dict, signed?). With a hybrid key both signatures must be valid: the file stays
    trusted as long as either algorithm holds, and a forger has to break both."""
    payload = envelope.get("payload")
    if isinstance(payload, dict):  # an unsigned file written by hand
        return payload, False
    try:
        data = json.loads(payload)
    except (TypeError, ValueError):
        return None, False
    ed, pq = _pubkeys()
    if not ed or not envelope.get("sig"):
        return data, False
    try:
        ed.verify(base64.b64decode(envelope["sig"]), payload.encode())
        if pq is not None:
            pq.verify(base64.b64decode(envelope.get("sig_mldsa65") or ""), payload.encode())
        return data, True
    except Exception:
        return data, False


def key_hash(key):
    return hashlib.sha256((key or "").strip().encode()).hexdigest()


def _vtuple(v):
    try:
        return tuple(int(x) for x in str(v).split("."))
    except ValueError:
        return (0,)


def state():
    try:
        return json.loads(db.get_meta("lic_state", "{}") or "{}")
    except ValueError:
        return {}


def _save(st):
    with db.tx() as c:
        db.set_meta(c, "lic_state", json.dumps(st, ensure_ascii=False))


def evaluate(st, now=None):
    """Decide from the stored state whether the system is locked, and why."""
    now = now or time.time()
    p = st.get("payload") or {}
    if not st.get("signed"):
        return None  # only a signed status can lock
    lic = st.get("license_hash")
    if not lic:
        # an installation that never took a license key is never locked from outside: not by "lock_all", and not by a
        # move to "licensed". Open source on the organization's own server stays the organization's to run
        return None
    msg = p.get("message") or {}
    if p.get("lock_all"):
        return {"why": "all", "message": msg}
    revoked = set(p.get("revoked") or [])
    if lic and lic in revoked:
        return {"why": "revoked", "message": msg}
    if p.get("mode") == "licensed":
        ok_at = st.get("ok_at") or 0
        grace = int(p.get("grace_days") or 14)
        if now - ok_at > grace * 86400:
            return {"why": "offline", "message": msg, "days": grace}
        valid = False
        for item in p.get("licenses") or []:
            h, until = (item, None) if isinstance(item, str) else (item.get("hash"), item.get("until"))
            if lic and h == lic and (not until or time.strftime("%Y-%m-%d", time.gmtime(now)) <= until):
                valid = True
        if not valid:
            return {"why": "license", "message": msg}
    return None


def check(fetch=None):
    """Fetch the status file once. Safe to call from a thread. Returns the new state."""
    with _lock:
        st = state()
        st.pop("install_id", None)
        forget_old_id()
        st["license_hash"] = db.get_meta("license_hash") or None
        st["checked_at"] = int(time.time())
        url = STATUS_URL  # nothing is added: the version never leaves the server
        try:
            if fetch:
                envelope = fetch(url)
            else:
                req = urllib.request.Request(url, headers={"User-Agent": "Kohai"})
                with urllib.request.urlopen(req, timeout=10) as r:
                    envelope = json.loads(r.read(200_000).decode())
            payload, signed = verify(envelope)
            if payload is None:
                raise ValueError("bad status file")
            if signed or not st.get("signed"):  # an unsigned answer never replaces a signed one
                st["payload"], st["signed"] = payload, signed
            if signed:
                st["ok_at"] = st["checked_at"]
            st["error"] = ""
        except Exception as e:  # no network, blocked, or a bad file: keep the last good answer
            st["error"] = type(e).__name__
        _save(st)
        return st


def locked():
    return evaluate(state())


def public_info(is_admin):
    """What the page may know. Admins see the details; everyone sees a lock."""
    st = state()
    p = st.get("payload") or {}
    lock = evaluate(st)
    out = {"lock": lock}
    if is_admin:
        latest = p.get("latest")
        out.update({"version": VERSION, "latest": latest,
                    "newer": bool(latest and _vtuple(latest) > _vtuple(VERSION)),
                    "notes": p.get("notes") or {}, "checked_at": st.get("checked_at"), "ok_at": st.get("ok_at"),
                    "signed": bool(st.get("signed")), "keyed": PUBKEY_FILE.exists(), "error": st.get("error") or "",
                    "auto": auto_on(), "autoFixed": os.environ.get("KOHAI_STATUS_CHECK", "") in ("0", "1"),
                    "mode": p.get("mode") or "open", "grace": int(p.get("grace_days") or 14),
                    "has_license": bool(db.get_meta("license_hash")), "url": STATUS_URL,
                    "announce": announcements(), "features": sorted(features())})
    return out


def announcements(now=None):
    """Messages from the maintainer for this installation (signed status only)."""
    st = state()
    if not st.get("signed"):
        return []
    today = time.strftime("%Y-%m-%d", time.gmtime(now or time.time()))
    out = []
    for a in (st.get("payload") or {}).get("announce") or []:
        if not isinstance(a, dict) or not a.get("id"):
            continue
        if a.get("until") and today > a["until"]:
            continue
        if a.get("to"):  # messages to chosen installations are gone with the installation id
            continue
        out.append({k: a.get(k) for k in ("id", "he", "en", "level", "until")})
    return out


def features():
    """Extra abilities that the saved license key turns on (empty while the project is plain open source)."""
    st = state()
    lic = db.get_meta("license_hash") or None
    if not st.get("signed") or not lic:
        return set()
    today = time.strftime("%Y-%m-%d", time.gmtime())
    for item in (st.get("payload") or {}).get("licenses") or []:
        if isinstance(item, dict) and item.get("hash") == lic and (not item.get("until") or today <= item["until"]):
            return set(item.get("features") or [])
    return set()


def set_license(key):
    with db.tx() as c:
        db.set_meta(c, "license_hash", key_hash(key) if key else "")


def auto_on():
    """The automatic check is off until a system administrator turns it on in Settings.
    KOHAI_STATUS_CHECK=1 forces it on, =0 off."""
    env = os.environ.get("KOHAI_STATUS_CHECK", "")
    if env in ("0", "1"):
        return env == "1"
    try:
        return db.get_meta("status_auto") == "1"
    except Exception:
        return False


def set_auto(on):
    with db.tx() as c:
        db.set_meta(c, "status_auto", "1" if on else "0")


def loop():
    time.sleep(5)
    while True:
        try:
            if auto_on():
                check()
        except Exception:
            pass
        time.sleep(max(300, CHECK_EVERY))


_cache = {"at": 0.0, "v": None}
OPEN_WHEN_LOCKED = ("/api/health", "/api/auth/login", "/api/auth/logout", "/api/auth/mfa", "/api/admin/license",
                    "/api/boot")


def open_when_locked(path, method="GET"):
    """Sign-in, the license page and taking a backup stay open. Only the backup itself and its list: uploading,
    deleting or restoring a backup does not (it was a prefix, so /api/admin/backups/upload passed too)."""
    if path.startswith(OPEN_WHEN_LOCKED):
        return True
    if path == "/api/admin/backup":
        return True
    return path == "/api/admin/backups" and method == "GET"


def locked_cached():
    now = time.monotonic()
    if now - _cache["at"] > 10:
        try:
            _cache["v"] = locked()
        except Exception:
            _cache["v"] = None
        _cache["at"] = now
    return _cache["v"]


def forget_cache():
    _cache["at"] = 0.0
