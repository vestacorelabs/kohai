"""Everything a person did, as a picture.


  GET /api/person/{uid}/activity    for the person, their mentor, their managers and system admins (store.related)

Days with something done over half a year (for the grid of days), the count of each kind of action, and the latest
actions. Sign-in and security lines are left out: they stay in the system log, for admins.
"""
import time

from fastapi import APIRouter, HTTPException, Request

from . import db, store

router = APIRouter()
DAYS = 182
HIDDEN = {"ev.login", "ev.loginFail", "ev.lock", "ev.mfaSent", "ev.mfaFail", "ev.denied", "ev.pw", "ev.reset",
          "ev.logout", "ev.change", "ev.selfDel", "ev.install", "ev.mailTest", "ev.backup", "ev.backupFail"}


@router.get("/api/person/{uid}/activity")
def activity(req: Request, uid: str):
    from .main import require_user
    me = require_user(req)
    m = db.load_master()
    u = store.users(m).get(uid)
    if not u or not (store.related(m, me, uid) or store.is_admin(m, me)):
        raise HTTPException(403, "perm")
    since = int((time.time() - DAYS * 86400) * 1000)
    # by id where the line has one; older lines by the name
    rows = db.q("SELECT ts,key,vars FROM audit_log WHERE ts>=? AND (actor_id=? OR (actor_id IS NULL AND actor=?)) "
                "ORDER BY id DESC LIMIT 20000", (since, uid, u.get("display", "")))
    days, kinds, latest = {}, {}, []
    import json
    for ts, key, vars_ in rows:
        if key in HIDDEN:
            continue
        d = time.strftime("%Y-%m-%d", time.localtime(ts / 1000))
        days[d] = days.get(d, 0) + 1
        kinds[key] = kinds.get(key, 0) + 1
        if key != "ev.read" and len(latest) < 40:
            try:
                v = json.loads(vars_)
            except Exception:
                v = {}
            latest.append({"ts": ts, "key": key, "vars": v if isinstance(v, dict) else {}})
    from . import pubnet
    if pubnet.is_public():
        # a public network:
        # its admins see what a person put on the network, for running it, not when they come or what they
        # read. No grid of days and no reads.
        kinds.pop("ev.read", None)
        return {"ok": True, "days": {}, "kinds": kinds, "latest": latest, "from": since, "pub": True}
    return {"ok": True, "days": days, "kinds": kinds, "latest": latest, "from": since}
