"""Resetting the whole system from Settings.
The same as `kohai reinstall` on the server, from the website: a backup first, then on the way up every
piece of data goes (the database with all the accounts, the files and pictures, the logo), and the server waits for
the setup wizard again. The certificate, the model files and the backups stay, so phones and the proxy keep working and
the reset can be undone by restoring the backup it made.

Only the primary admin, with the password and a typed word. The setup code is made here and shown to the person who
reset, so the wizard can be finished from the same browser.
"""
import json
import os
import secrets
import shutil
import threading

from fastapi import APIRouter, Body, Request
from fastapi.responses import JSONResponse

from . import auth, backup, config, db, setup as setupmod, store

router = APIRouter()
PENDING = "reset-pending"
WORD = {"he": "איפוס", "en": "reset"}
KEEP = {"tls", "models", "backups", "app", "secret256.key", "restore-pending", PENDING}


def apply_pending():
    """On the way up, before the database opens: empty the data and wait for the wizard with the code made before."""
    mark = config.DATA_DIR / PENDING
    if not mark.is_file():
        return False
    try:
        info = json.loads(mark.read_text() or "{}")
    except ValueError:
        info = {}
    d = config.DATA_DIR
    for x in list(d.iterdir()):
        if x.name in KEEP:
            continue
        if x.is_dir():
            shutil.rmtree(x, ignore_errors=True)
        else:
            try:
                x.unlink()
            except OSError:
                pass
    idx = d / "models" / "index.npz"  # the search index was made from the content that is gone
    if idx.exists():
        idx.unlink()
    config.MEDIA_DIR.mkdir(parents=True, exist_ok=True)
    db.connect()
    with db.tx() as c:
        db.set_meta(c, "setup_code", info.get("code") or setupmod.code())
        db.audit(c, info.get("by"), "ev.sysReset", {}, info.get("ip", ""))
    mark.unlink()
    return True


@router.post("/api/admin/system/reset")
def reset(req: Request, body: dict = Body(...)):
    from .main import check_csrf, client_ip, require_user
    check_csrf(req)
    uid = require_user(req)
    m = db.master_ro()
    if store.owner(m) != uid:
        return JSONResponse({"ok": False, "error": "sr:owner"}, status_code=403)
    if str(body.get("confirm", "")).strip() not in WORD.values():
        return JSONResponse({"ok": False, "error": "sr:confirm"}, status_code=400)
    rows = db.q("SELECT pw_hash FROM credentials WHERE user_id=?", (uid,))
    if not rows or not auth.check_password(rows[0][0], str(body.get("password", ""))[:200]):
        return JSONResponse({"ok": False, "error": "rs:password"}, status_code=403)
    try:
        backup.run_backup("-before-reset")  # what is there now, first: the reset can be undone by restoring it
    except Exception:
        return JSONResponse({"ok": False, "error": "sr:backup"}, status_code=500)
    code = "-".join("".join(secrets.choice(setupmod.string_digits_upper()) for _ in range(4)) for _ in range(3))
    u = store.users(m).get(uid) or {}
    with db.tx() as c:
        db.audit(c, u.get("display"), "ev.sysResetStart", {}, client_ip(req), uid=uid)
    (config.DATA_DIR / PENDING).write_text(json.dumps({"code": code, "by": u.get("display", ""), "ip": client_ip(req)}))
    if os.environ.get("KOHAI_RESTORE_EXIT", "1") == "1":
        threading.Timer(1.0, lambda: os._exit(0)).start()  # Docker starts the server again, and startup() empties it
    return {"ok": True, "restart": True, "code": code}


@router.post("/api/admin/users/{target}/signout")
def sign_out_everywhere(req: Request, target: str):
    """Signs a person out of every device: the website and the app.
    Their sessions and the devices that skip the sign-in code go; the password stays. Whoever manages the person may do
    it, and anyone may do it for themselves (this session too)."""
    from .main import check_csrf, client_ip, require_user
    check_csrf(req)
    uid = require_user(req)
    m = db.master_ro()
    people = store.users(m)
    if target not in people:
        return JSONResponse({"ok": False, "error": "so:gone"}, status_code=404)
    if target != uid and not store.manages(m, uid, people[target]):
        return JSONResponse({"ok": False, "error": "so:denied"}, status_code=403)
    from . import mfa
    me = people.get(uid) or {}
    n = db.q("SELECT COUNT(*) FROM sessions WHERE user_id=?", (target,))[0][0]
    with db.tx() as c:
        auth.end_user_sessions(c, target)
        mfa.forget_devices(c, target)
        db.audit(c, me.get("display"), "ev.signOutAll", {"x": (people.get(target) or {}).get("display", "")}, client_ip(req), uid=uid)
    return {"ok": True, "n": n}


@router.post("/api/admin/mail/secret")
def mail_secret(req: Request):
    """The saved password of the mail server, for the system administrator who set it.
    Every look is written to the log."""
    from .main import check_csrf, client_ip
    from .deploy import _admin
    from . import mail as mailmod
    check_csrf(req)
    uid, _ = _admin(req)
    enc = db.get_meta("smtp_pass_enc")
    if not enc:
        return JSONResponse({"ok": False, "error": "smtp:noPass"}, status_code=404)
    try:
        pw = mailmod.decrypt_secret(enc)
    except Exception:
        return JSONResponse({"ok": False, "error": "smtp:noPass"}, status_code=404)
    me = store.users(db.master_ro()).get(uid) or {}
    with db.tx() as c:
        db.audit(c, me.get("display"), "ev.mailPassShown", {}, client_ip(req), uid=uid)
    return {"ok": True, "password": pw}
