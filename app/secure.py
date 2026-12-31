"""What the Israeli data security regulations and Amendment 13 ask for, as chosen for the project.

  Security events    Regulation 11: a record of security events and what was done. Kept in meta "incidents". Some are
                     written by the server itself (a person opening very many posts in a short time, one address failing
                     to sign in to many accounts), and every administrator gets a bell for those.
  Encrypted backups  A passphrase chosen in Settings, Backup. The ZIP becomes kohai-<time>.kbak: AES-256-GCM in 1 MB
                     chunks, the key from scrypt. Without the passphrase nobody, the server included, can open an old one.
  Administrators     with a real mail server set, an administrator always signs in with a code by email (mfa.required).
  The annual check   kept in org["annual"] by the page (permissions, data kept, the security procedure), until 31 December.
"""
import json
import os
import secrets
import struct
import threading
import time

from . import db, notify, store

_lock = threading.Lock()
_reads = {}          # user id -> times of opened posts
_seen = {}           # (kind, who) -> last event time, one event an hour for the same thing
READS_N, READS_WINDOW = 40, 600
MAX_INC = 500


def incidents():
    raw = db.get_meta("incidents")
    try:
        v = json.loads(raw) if raw else []
    except ValueError:
        v = []
    return v if isinstance(v, list) else []


def _admins(m):
    return [u["id"] for u in m.get("users", []) if not u.get("blocked") and store.has(m, u["id"], "admin")]


def record(kind, text, who="", auto=True):
    """A new security event. Automatic ones ring every administrator, once an hour for the same person or address."""
    now = time.time()
    with _lock:
        if auto and now - _seen.get((kind, who), 0) < 3600:
            return None
        _seen[(kind, who)] = now
    item = {"id": "in" + secrets.token_hex(5), "ts": int(now), "kind": kind, "text": str(text)[:2000], "who": str(who)[:120],
            "auto": 1 if auto else 0, "done": "", "doneTs": 0}
    m = db.master_ro()
    with db.tx() as c:
        lst = incidents()
        lst.append(item)
        db.set_meta(c, "incidents", json.dumps(lst[-MAX_INC:], ensure_ascii=False))
        db.audit(c, None, "ev.incident", {"x": kind, "n": who}, "")
        if auto:
            notify.store_events(c, m, [(a, "secAlert", {"n": who, "x": kind}) for a in _admins(m)], "Kohai")
        db.set_meta(c, "version", db.version() + 1)  # open pages hear about the bell at their next poll
    return item


def opened(uid):
    """Called when a person opens a post. Many in a short time looks like copying the knowledge out."""
    now = time.time()
    with _lock:
        t = [x for x in _reads.get(uid, []) if now - x < READS_WINDOW]
        t.append(now)
        _reads[uid] = t
        if len(_reads) > 20000:
            _reads.clear()
        many = len(t) >= READS_N
    if many:
        name = store.users(db.master_ro()).get(uid, {}).get("display", uid)
        record("reads", f"{len(t)} posts in {READS_WINDOW // 60} minutes", name)


def login_burst(ip):
    record("logins", "many failed sign-ins from one address, to several accounts", ip)


# ---------------------------------------------------------------- encrypted backups

MAGIC = b"KOHAIBK1"
CHUNK = 1 << 20


def _key(passphrase: str, salt: bytes) -> bytes:
    from cryptography.hazmat.primitives.kdf.scrypt import Scrypt
    return Scrypt(salt=salt, length=32, n=2 ** 15, r=8, p=1).derive(passphrase.encode())


def encrypt_file(src, dst, passphrase: str):
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM
    salt, prefix = os.urandom(16), os.urandom(8)
    aes = AESGCM(_key(passphrase, salt))
    size = os.path.getsize(src)
    with open(src, "rb") as f, open(dst, "wb") as out:
        out.write(MAGIC + salt + prefix)
        n, done = 0, 0
        while True:
            block = f.read(CHUNK)
            done += len(block)
            last = done >= size
            ct = aes.encrypt(prefix + struct.pack(">I", n), block, b"last" if last else b"more")
            out.write(struct.pack(">I", len(ct)) + ct)
            n += 1
            if last:
                break


def decrypt_file(src, dst, passphrase: str):
    """Raises ValueError on a wrong passphrase, a cut file or a changed one."""
    from cryptography.exceptions import InvalidTag
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM
    with open(src, "rb") as f, open(dst, "wb") as out:
        head = f.read(32)
        if head[:8] != MAGIC:
            raise ValueError("not an encrypted Kohai backup")
        aes = AESGCM(_key(passphrase, head[8:24]))
        prefix, n = head[24:32], 0
        while True:
            ln = f.read(4)
            if len(ln) < 4:
                raise ValueError("the file is cut")
            ct = f.read(struct.unpack(">I", ln)[0])
            nonce = prefix + struct.pack(">I", n)
            try:
                block = aes.decrypt(nonce, ct, b"more")
                last = False
            except InvalidTag:
                try:
                    block = aes.decrypt(nonce, ct, b"last")
                    last = True
                except InvalidTag:
                    raise ValueError("wrong passphrase, or the file was changed")
            out.write(block)
            n += 1
            if last:
                if f.read(1):
                    raise ValueError("data after the end")
                return


def passphrase():
    from .mail import decrypt_secret
    enc = db.get_meta("backup_pass_enc")
    return decrypt_secret(enc) if enc else ""
