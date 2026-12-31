"""Restoring a backup from the website.

The steps, so a running server never swaps its database under its own feet:
  1. The administrator picks a backup in Settings, server (or uploads one from the computer), types the passphrase of an
     encrypted one, the word that confirms, and the own password again.
  2. The server checks the file (it opens, it is a ZIP with kohai.db, the database is whole), takes a backup of what is
     there now, and unpacks the chosen one into DATA_DIR/restore-pending.
  3. The process exits, and Docker starts it again (restart: unless-stopped). On the way up, before the database opens,
     apply_pending() puts the files in place. Everybody signs in again, because sessions live in the database.
The encryption keys are not in a backup, so on another machine the mail server password is typed again.
"""
import json
import os
import shutil
import sqlite3
import tempfile
import threading
import time
import zipfile
from pathlib import Path

from fastapi import APIRouter, Body, HTTPException, Request
from fastapi.responses import JSONResponse

from . import backup, config, db, secure, store

router = APIRouter()
PENDING = "restore-pending"
MAX_UPLOAD = 20 * 1024 ** 3
WORD = {"he": "שחזור", "en": "restore"}


def _dir():
    return backup.BACKUP_DIR


def _list():
    out = []
    for f in reversed(backup._zips()):
        st = f.stat()
        out.append({"name": f.name, "size": st.st_size, "ts": int(st.st_mtime), "enc": f.suffix == ".kbak"})
    return out


def _admin(req):
    from .main import require_user
    uid = require_user(req)
    m = db.master_ro()
    if not store.has(m, uid, "admin"):
        raise HTTPException(403, "admin")
    return uid, m


@router.get("/api/admin/backups")
def list_backups(req: Request):
    _admin(req)
    return {"ok": True, "items": _list(), "dir": str(_dir())}


@router.post("/api/admin/backups/upload")
async def upload(req: Request):
    """A backup from the computer, sent as the raw body. It lands next to the others as uploaded-<time>.zip or .kbak."""
    from .main import check_csrf
    check_csrf(req)
    _admin(req)
    _dir().mkdir(parents=True, exist_ok=True)
    tmp = _dir() / f".upload-{int(time.time())}.part"
    n = 0
    head = b""
    with open(tmp, "wb") as f:
        async for chunk in req.stream():
            n += len(chunk)
            if n > MAX_UPLOAD:
                f.close()
                tmp.unlink()
                return JSONResponse({"ok": False, "error": "rs:big"}, status_code=413)
            if len(head) < 8:
                head += chunk[:8]
            f.write(chunk)
    ext = ".kbak" if head[:8] == secure.MAGIC else ".zip" if head[:2] == b"PK" else ""
    if not ext:
        tmp.unlink()
        return JSONResponse({"ok": False, "error": "rs:notBackup"}, status_code=400)
    out = _dir() / f"kohai-{time.strftime('%Y-%m-%d_%H%M%S')}-uploaded{ext}"
    tmp.chmod(0o600)
    tmp.replace(out)
    return {"ok": True, "items": _list()}


def _check_zip(path: Path) -> zipfile.ZipFile:
    z = zipfile.ZipFile(path)
    names = z.namelist()
    if "kohai.db" not in names:
        raise ValueError("rs:noDb")
    for n in names:  # nothing may point outside the data folder
        if n.startswith("/") or ".." in Path(n).parts:
            raise ValueError("rs:paths")
    # what it unpacks to must fit on the disk, with room to spare (a small file that unpacks to more than the disk)
    total = sum(i.file_size for i in z.infolist())
    if total > shutil.disk_usage(config.DATA_DIR).free - 512 * 1048576:
        raise ValueError("rs:notBackup")
    return z


def prepare(name: str, passphrase: str = "") -> Path:
    """Checks the backup and unpacks it into DATA_DIR/restore-pending. Raises ValueError with an error key."""
    src = _dir() / Path(name).name
    if not src.exists() or src not in backup._zips():
        raise ValueError("rs:noFile")
    work = Path(tempfile.mkdtemp(dir=config.DATA_DIR))
    try:
        zpath = src
        if src.suffix == ".kbak":
            if not passphrase:
                raise ValueError("rs:needPass")
            zpath = work / "b.zip"
            try:
                secure.decrypt_file(src, zpath, passphrase)
            except ValueError:
                raise ValueError("rs:badPass")
        try:
            z = _check_zip(zpath)
        except zipfile.BadZipFile:
            raise ValueError("rs:notBackup")
        out = work / "x"
        z.extractall(out)
        dbf = out / "kohai.db"
        c = sqlite3.connect(dbf)
        try:
            ok = c.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
            has = c.execute("SELECT COUNT(*) FROM sqlite_master WHERE name='collections'").fetchone()[0] == 1
        finally:
            c.close()
        if not (ok and has):
            raise ValueError("rs:broken")
        pend = config.DATA_DIR / PENDING
        shutil.rmtree(pend, ignore_errors=True)
        out.rename(pend)
        return pend
    finally:
        shutil.rmtree(work, ignore_errors=True)


def _keep_log(live, restored):
    """The log goes on: the restored database gets the lines of the running one in place of its own, so a restore
    cannot erase or rewrite what was logged. A backup's own lines describe an older state of the same log."""
    if not live.exists():
        return
    con = sqlite3.connect(str(restored))
    try:
        con.execute("ATTACH DATABASE ? AS live", (str(live),))
        made = con.execute("SELECT sql FROM live.sqlite_master WHERE type='table' AND name='audit_log'").fetchall()
        if not made:
            return
        if not con.execute("SELECT 1 FROM main.sqlite_master WHERE type='table' AND name='audit_log'").fetchall():
            con.execute(made[0][0])
        con.execute("DELETE FROM main.audit_log")
        con.execute("INSERT INTO main.audit_log(id,ts,actor,key,vars,ip,hash,actor_id) "
                    "SELECT id,ts,actor,key,vars,ip,hash,actor_id FROM live.audit_log ORDER BY id")
        con.commit()
        con.execute("DETACH DATABASE live")
    finally:
        con.close()


def apply_pending():
    """On the way up, before the database opens: the unpacked backup takes the place of the data."""
    pend = config.DATA_DIR / PENDING
    if not (pend / "kohai.db").exists():
        return False
    d = config.DATA_DIR
    _keep_log(d / "kohai.db", pend / "kohai.db")
    for s in ("", "-wal", "-shm"):
        f = d / f"kohai.db{s}"
        if f.exists():
            f.unlink()
    (pend / "kohai.db").replace(d / "kohai.db")
    if (pend / "branding.json").exists():
        (pend / "branding.json").replace(d / "branding.json")
    if (pend / "media").is_dir():
        shutil.rmtree(config.MEDIA_DIR, ignore_errors=True)
        (pend / "media").replace(config.MEDIA_DIR)
    info = pend / "info.json"
    note = json.loads(info.read_text()) if info.exists() else {}
    shutil.rmtree(pend, ignore_errors=True)
    db.connect()
    with db.tx() as c:
        db.audit(c, note.get("by"), "ev.restored", {"x": note.get("name", "")}, note.get("ip", ""), uid=note.get("uid"))
    return True


@router.post("/api/admin/restore")
def restore(req: Request, body: dict = Body(...)):
    from . import auth
    from .main import check_csrf, client_ip
    check_csrf(req)
    uid, m = _admin(req)
    u = store.users(m)[uid]
    if str(body.get("confirm", "")).strip() not in WORD.values():
        return JSONResponse({"ok": False, "error": "rs:confirm"}, status_code=400)
    rows = db.q("SELECT pw_hash FROM credentials WHERE user_id=?", (uid,))
    if not rows or not auth.check_password(rows[0][0], str(body.get("password", ""))[:200]):
        return JSONResponse({"ok": False, "error": "rs:password"}, status_code=403)
    name = str(body.get("name", ""))[:200]
    try:
        backup.run_backup("-before-restore")  # what is there now, first
        pend = prepare(name, str(body.get("pass", ""))[:500])
    except ValueError as e:
        return JSONResponse({"ok": False, "error": str(e)}, status_code=400)
    (pend / "info.json").write_text(json.dumps({"name": name, "by": u.get("display", ""), "uid": uid, "ip": client_ip(req)}))
    with db.tx() as c:
        db.audit(c, u.get("display"), "ev.restoreStart", {"x": name}, client_ip(req))
    if os.environ.get("KOHAI_RESTORE_EXIT", "1") == "1":
        threading.Timer(1.0, lambda: os._exit(0)).start()  # Docker starts the server again, and startup() applies it
    return {"ok": True, "restart": True}


@router.post("/api/admin/backups/delete")
def delete_backup(req: Request, body: dict = Body(...)):
    """Delete one backup file, picked from the list. Only a name from the list itself: no path can reach anything else."""
    from .main import check_csrf, client_ip
    check_csrf(req)
    uid, m = _admin(req)
    name = str(body.get("name", ""))[:200]
    files = {f.name: f for f in backup._zips()}
    f = files.get(name)
    if f is None or "/" in name or "\\" in name:
        return JSONResponse({"ok": False, "error": "rs:none"}, status_code=404)
    f.unlink()
    side = f.with_name(f.name + ".sha256")
    if side.exists():
        side.unlink()
    u = store.users(m)[uid]
    with db.tx() as c:
        db.audit(c, u.get("display"), "ev.backupDel", {"x": name}, client_ip(req))
    return {"ok": True, "items": _list()}
