"""Backup of the data folder: the database and the files.

When it runs is the organization's choice on the settings page: off, daily, weekly or monthly, at an hour it
picks, keeping the number of copies it picks, with or without the files. One ZIP per run in KOHAI_BACKUP_DIR.
Point that folder at another disk or a network share for a real copy.

The encryption key (secret256.key) is not in the backup: with it, anyone holding a
backup could read the mail server password. After a restore on a new machine,
enter the mail server password again in the settings.
"""
import os
import threading
import time
import zipfile
from pathlib import Path

from . import config, db, orgset

BACKUP_DIR = Path(os.environ.get("KOHAI_BACKUP_DIR", config.DATA_DIR / "backups"))
_thread = None


_running = threading.Lock()
EVERY = {"day": 86400, "week": 7 * 86400, "month": 30 * 86400}



def _zips():
    """Backups by date."""
    return sorted(list(BACKUP_DIR.glob("kohai-*.zip")) + list(BACKUP_DIR.glob("kohai-*.kbak")),
                  key=lambda f: f.name.split("-", 1)[1])

def _no_mail(snap):
    """The mail queue stays out of every backup: its emails carry codes, first passwords and sign-in links, and a
    restored queue would send old emails again. secure_delete writes over the deleted text in the file itself."""
    import sqlite3
    con = sqlite3.connect(str(snap))
    try:
        con.execute("PRAGMA secure_delete=ON")
        con.execute("DELETE FROM mail_outbox")
        con.commit()
    finally:
        con.close()


def run_backup(tag: str = "") -> Path:
    with _running:
        return _run(tag)


def _run(tag):
    BACKUP_DIR.mkdir(parents=True, exist_ok=True)
    stamp = time.strftime("%Y-%m-%d_%H%M%S")  # seconds: two backups in one minute (the one before an update and one by hand) overwrote each other
    # what a backup cut off earlier left behind (the server stopped in the middle): one backup runs at a time
    for f in list(BACKUP_DIR.glob(".snapshot-*.db")) + list(BACKUP_DIR.glob("kohai-*.part")):
        try:
            f.unlink()
        except OSError:
            pass
    snap = BACKUP_DIR / f".snapshot-{stamp}.db"
    out = BACKUP_DIR / f"kohai-{stamp}{tag}.zip"
    n = 2
    while out.exists():  # never write over a backup of the same second
        out = BACKUP_DIR / f"kohai-{stamp}{tag}-{n}.zip"; n += 1
    tmp = out.with_suffix(".part")
    try:
        db.q(f"VACUUM INTO '{snap}'")  # a consistent copy while the server keeps running
        _no_mail(snap)
        _write(snap, tmp)
    except BaseException:
        # a failed backup leaves nothing behind: no half ZIP, no copy of the database lying in the folder
        for f in (tmp, snap):
            try:
                f.unlink()
            except OSError:
                pass
        raise
    tmp.chmod(0o600)
    from . import secure
    pw = secure.passphrase()
    if pw:  # Encrypted with the passphrase from Settings, Backup
        enc = out.with_suffix(".kbak")
        part = enc.with_suffix(".kpart")
        try:
            secure.encrypt_file(tmp, part, pw)
            part.chmod(0o600)
            part.replace(enc)
        finally:
            for f in (tmp, part):
                try:
                    f.unlink()
                except OSError:
                    pass
        snap.unlink()
        return _after(enc)
    tmp.replace(out)
    snap.unlink()
    return _after(out)


def _write(snap, tmp):
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as z:
        z.write(snap, "kohai.db")
        for name in ("branding.json",):
            p = config.DATA_DIR / name
            if p.exists():
                z.write(p, name)
        for f in sorted(config.MEDIA_DIR.glob("*")) if orgset.get("backupMedia") else []:
            if f.is_file():
                # pictures, PDFs and videos are compressed already: stored as they are, which saves time and CPU
                z.write(f, f"media/{f.name}", compress_type=zipfile.ZIP_STORED)


def _after(out):
    old = sorted(_zips())[:-orgset.get("backupKeep")]
    for f in old:
        f.unlink()
    with db.tx() as c:
        db.set_meta(c, "last_backup", int(time.time()))
        db.set_meta(c, "backup_error", "")
        db.audit(c, None, "ev.backup", {"x": out.name})
        db.set_meta(c, "version", db.version() + 1)  # open pages hear about the new backup at their next poll
    return out


def _loop():
    while True:
        try:
            if due(time.time(), int(db.get_meta("last_backup", "0"))):
                run_backup()
        except Exception as e:  # keep trying; the administrator sees the error on the settings page
            print("backup failed:", e, flush=True)
            try:
                with db.tx() as c:
                    db.set_meta(c, "backup_error", f"{type(e).__name__}: {e}"[:300])
                    db.audit(c, None, "ev.backupFail", {"x": str(e)[:200]})
            except Exception:
                pass
        time.sleep(600)


def due(now, last):
    """At the chosen hour (server time, TZ in .env), once the chosen period has passed since the last copy."""
    when = orgset.get("backupWhen")
    if when == "off":
        return False
    if time.localtime(now).tm_hour != orgset.get("backupHour"):
        return False
    return now - last >= EVERY[when] - 2 * 3600


def status():
    files = sorted(_zips()) if BACKUP_DIR.exists() else []
    return {"last": int(db.get_meta("last_backup", "0") or 0), "error": db.get_meta("backup_error", "") or "",
            "count": len(files), "running": _running.locked()}


def start_now():
    """The "Back up now" button: runs in the background, the page asks for the status."""
    if _running.locked():
        return False

    def go():
        try:
            run_backup("-manual")
        except Exception as e:
            with db.tx() as c:
                db.set_meta(c, "backup_error", f"{type(e).__name__}: {e}"[:300])
    threading.Thread(target=go, name="backup-now", daemon=True).start()
    return True


def start():
    global _thread
    if _thread is None and os.environ.get("KOHAI_BACKUP", "1") == "1":
        _thread = threading.Thread(target=_loop, name="backup", daemon=True)
        _thread.start()
