"""Learning that stays.

What the server keeps for it:

  Spaced review   Every question of an onboarding quiz comes back for one short daily review, mixed across topics.
                  A right answer moves it further away, a wrong one brings it back tomorrow (master["learn"][uid]["q"]).
  Confidence      Each answer says how sure the person was: a guess, fairly sure, certain. A right guess comes back
                  tomorrow; a wrong answer given as certain goes to the mentor as "a confident mistake" (flags).
  Skills          The sign-off items keep their three marks (saw, did it with help, does it alone) in "onboard";
                  the fourth, "teaches others", lives here (teach).
  Before day one  The mentor's short checklist before a new person starts (prep).

Only the server writes "learn" (it is in SERVER_OWNED). The answers are checked against the hidden order of quiz.py.
"""
import random
import time

from fastapi import APIRouter, Body, Request
from fastapi.responses import JSONResponse

from . import db, notify, quiz, store

router = APIRouter()
DAY = 86400
GAPS = [1, 3, 7, 14, 30]          # days until the next review, by box
CONF = ("guess", "sure", "certain")
PREP = ("access", "equipment", "first", "buddy", "welcome")   # the keys of the mentor's checklist (texts in the page)
MAX_FLAGS = 40


def _rec(m, uid):
    return m.setdefault("learn", {}).setdefault(uid, {})


def schedule(rec: dict, ok: bool, conf: str, now: float) -> dict:
    """The next review of one question. Wrong: tomorrow, from the start. Right by a guess: tomorrow, same box.
    Right and sure: one box up. Right and certain: two boxes up."""
    box = int(rec.get("box") or 0)
    if not ok:
        box, days = 0, 1
    elif conf == "guess":
        days = 1
    else:
        box = min(box + (2 if conf == "certain" else 1), len(GAPS) - 1)
        days = GAPS[box]
    rec.update(box=box, due=int(now + days * DAY), ok=bool(ok), conf=conf, last=int(now),
               n=int(rec.get("n") or 0) + 1, miss=int(rec.get("miss") or 0) + (0 if ok else 1))
    return rec


def seed(m, uid, item, now=None):
    """After an item's quiz is passed: its questions join the reviews, the first one tomorrow."""
    now = now or time.time()
    qs = quiz.bank().get(item) or []
    q = _rec(m, uid).setdefault("q", {})
    for i in range(len(qs)):
        q.setdefault(f"{item}:{i}", {"box": 0, "due": int(now + DAY), "n": 0, "miss": 0})


def _right_pos(item, i, uid=None):
    """Where the right option of question i is shown to this person (each person has an order of their own)."""
    return quiz.user_order(uid, item, i).index(0)


def _answer(req: Request, body: dict):
    from .main import check_csrf, client_ip, require_user
    check_csrf(req)
    uid = require_user(req)
    item = str(body.get("item", ""))[:64]
    try:
        i, pick = int(body.get("i")), int(body.get("pick"))
    except (TypeError, ValueError):
        return None, JSONResponse({"ok": False, "error": "learn:shape"}, status_code=400)
    conf = body.get("conf") if body.get("conf") in CONF else "sure"
    qs = quiz.bank().get(item) or []
    if not 0 <= i < len(qs) or not 0 <= pick < len(qs[i]["o"]["en"]):
        return None, JSONResponse({"ok": False, "error": "learn:item"}, status_code=400)
    m = db.load_master()
    ch = store.Change(m, uid, client_ip(req))
    if ch._path_item(uid, item) is None:
        return None, JSONResponse({"ok": False, "error": "learn:item"}, status_code=400)
    right = _right_pos(item, i, uid)
    ok = pick == right
    now = time.time()
    r = _rec(m, uid)
    rec = schedule(dict((r.get("q") or {}).get(f"{item}:{i}") or {}), ok, conf, now)
    r.setdefault("q", {})[f"{item}:{i}"] = rec
    evs = []
    if not ok and conf == "certain":
        flags = [f for f in (r.get("flags") or []) if f.get("q") != f"{item}:{i}"]
        # the mentor sees the options in another order, so the flag keeps the text of what was picked
        txt = {lg: qs[i]["o"][lg][quiz.user_order(uid, item, i)[pick]] for lg in ("he", "en")}
        flags.append({"q": f"{item}:{i}", "item": item, "ts": int(now), "pick": pick, "txt": txt})
        r["flags"] = flags[-MAX_FLAGS:]
        mentor = (m.get("mentor") or {}).get(uid)
        if mentor:
            evs.append((mentor, "sureWrong", {"n": store.users(m)[uid].get("display", ""), "item": item, "owner": uid}))
    return (m, uid, evs, {"ok": ok, "right": right, "due": rec["due"], "box": rec["box"]}), None


@router.post("/api/learn/answer")
def answer(req: Request, body: dict = Body(...)):
    """One question, from the daily review or after reading a guide, with how sure the person was."""
    with store.SAVE_LOCK:  # from reading the data to writing it (see store.SAVE_LOCK)
        got, err = _answer(req, body)
        if err:
            return err
        m, uid, evs, out = got
        return _commit(req, m, uid, evs, out)


def _commit(req, m, uid, evs, out):
    from .main import brand
    with db.tx() as c:
        db.save_master(c, m, ["learn"])
        if evs:
            notify.store_events(c, m, evs, brand()["name"])
        db.set_meta(c, "version", db.version() + 1)
    ver = db.ro_version()
    v = store.view(db.master_ro(), uid)
    from . import auth
    store.remember_view(auth.session_key(req.cookies.get(auth.COOKIE)), ver, v)
    return JSONResponse(dict(out, v=ver, D=v))


def _mentor_of(req, body):
    """The mentor of `uid`, or someone who manages them. Returns (master, me, the person) or an error response."""
    from .main import check_csrf, require_user
    check_csrf(req)
    me = require_user(req)
    sub = str(body.get("uid", ""))[:64]
    m = db.load_master()
    if sub == me or sub not in store.users(m) or not store.related(m, me, sub):
        return None, JSONResponse({"ok": False, "error": "learn:perm"}, status_code=403)
    return (m, me, sub), None


@router.post("/api/learn/seen")
def flag_seen(req: Request, body: dict = Body(...)):
    """The mentor went over a confident mistake with the person: it leaves the list."""
    with store.SAVE_LOCK:  # from reading the data to writing it (see store.SAVE_LOCK)
        return _flag_seen(req, body)


def _flag_seen(req, body):
    got, err = _mentor_of(req, body)
    if err:
        return err
    m, me, sub = got
    r = _rec(m, sub)
    q = str(body.get("q", ""))[:80]
    r["flags"] = [f for f in (r.get("flags") or []) if f.get("q") != q]
    return _commit(req, m, me, [], {"ok": True})


@router.post("/api/learn/teach")
def teach(req: Request, body: dict = Body(...)):
    """The fourth step of a skill: the person already teaches it to others. Only after "does it alone"."""
    with store.SAVE_LOCK:  # from reading the data to writing it (see store.SAVE_LOCK)
        return _teach(req, body)


def _teach(req, body):
    got, err = _mentor_of(req, body)
    if err:
        return err
    m, me, sub = got
    item = str(body.get("item", ""))[:64]
    if (m.get("onboard") or {}).get(sub, {}).get(item) != "done":
        return JSONResponse({"ok": False, "error": "learn:notYet"}, status_code=400)
    t = _rec(m, sub).setdefault("teach", {})
    if body.get("on"):
        t[item] = {"by": store.users(m)[me].get("display", ""), "ts": int(time.time())}
    else:
        t.pop(item, None)
    return _commit(req, m, me, [], {"ok": True})


@router.post("/api/learn/prep")
def prep(req: Request, body: dict = Body(...)):
    """One line of the mentor's checklist before the person's first day."""
    with store.SAVE_LOCK:  # from reading the data to writing it (see store.SAVE_LOCK)
        return _prep(req, body)


def _prep(req, body):
    got, err = _mentor_of(req, body)
    if err:
        return err
    m, me, sub = got
    k = str(body.get("k", ""))
    if k not in PREP:
        return JSONResponse({"ok": False, "error": "learn:shape"}, status_code=400)
    p = _rec(m, sub).setdefault("prep", {})
    if body.get("on"):
        p[k] = int(time.time())
    else:
        p.pop(k, None)
    return _commit(req, m, me, [], {"ok": True})


def due(m, uid, now=None, limit=5):
    """The questions due for review, mixed so two of the same item do not follow each other."""
    now = now or time.time()
    bank = quiz.bank()
    q = (((m.get("learn") or {}).get(uid) or {}).get("q") or {})
    items = [k for k, v in q.items() if int(v.get("due") or 0) <= now and k.split(":")[0] in bank]
    random.shuffle(items)
    items.sort(key=lambda k: q[k].get("box", 0))
    out, last = [], None
    while items and len(out) < limit:
        k = next((x for x in items if x.split(":")[0] != last), items[0])
        items.remove(k)
        out.append(k)
        last = k.split(":")[0]
    return out
