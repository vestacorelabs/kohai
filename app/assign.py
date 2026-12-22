"""Practice given straight to people, and written answers that a person checks.

Assignments
  master["dassign"] = [{id, drill, kind: user|unit|job, target, by, byId, at}]
  Who assigns: whoever builds practice sets (r10.can_build), and a manager to the people they manage or to their unit.
  The people it reaches get a bell, see it first on the Practice page, and their manager sees it on their page.
  A unit assignment reaches the units under it too; a job assignment reaches everyone with that job.

Written answers checked by a person
  master["dreview"] = [{id, drill, item, uid, a, at, st: wait|ok|back, by?, note?, done?}]
  A try whose other answers were all right waits for the check; the drill passes when every waiting answer is approved.
  Who checks: the person's mentor, whoever builds practice sets, and the person's managers.
"""
import secrets
import time

from . import practice, store

KINDS = ("user", "unit", "job")
MAX_ASSIGN = 2000
MAX_REVIEW = 3000


def _units_under(m, unit_id):
    out, todo = set(), [unit_id]
    units = m.get("units") or []
    while todo:
        u = todo.pop()
        if u in out:
            continue
        out.add(u)
        todo += [x.get("id") for x in units if isinstance(x, dict) and x.get("parent") == u]
    return out


def reach(m, a):
    """The ids of the people an assignment reaches (active ones only)."""
    us = [u for u in m.get("users") or [] if isinstance(u, dict) and not u.get("blocked") and not u.get("del") and u.get("units")]
    k, t = a.get("kind"), a.get("target")
    if k == "user":
        return [u["id"] for u in us if u.get("id") == t]
    if k == "unit":
        under = _units_under(m, t)
        return [u["id"] for u in us if any(x in under for x in u.get("units") or [])]
    if k == "job":
        return [u["id"] for u in us if u.get("job") == t]
    return []


ASSIGN_PERMS = ("admin", "curate", "edit_all", "manage_users")


def _org_wide(m, uid):
    """Holds one of the assigning permissions for the whole organization."""
    for perms, scope in store._ix(m).by_user.get(uid, ()):
        if scope == "org" and any(p in perms for p in ASSIGN_PERMS):
            return True
    return False


def can_assign(m, uid, kind, target):
    """The whole organization for whoever builds or manages it; otherwise only inside the units of one's own scope."""
    if _org_wide(m, uid):
        return True
    if kind == "unit":
        return any(store.has(m, uid, p, target) for p in ASSIGN_PERMS)
    if kind == "user":
        t = store.users(m).get(target)
        return bool(t) and (store.manages(m, uid, t) or any(store.has(m, uid, p, x) for p in ASSIGN_PERMS for x in t.get("units") or []))
    return False


def assign(m, uid, did, kind, target):
    """-> (assignment, people reached, error)."""
    d = next((x for x in m.get("drills") or [] if x.get("id") == did), None)
    if not d:
        return None, [], "drill:gone"
    if kind not in KINDS or not isinstance(target, str) or not target:
        return None, [], "drill:assign"
    if kind == "unit" and not any(u.get("id") == target for u in m.get("units") or []):
        return None, [], "drill:assign"
    if kind == "user" and target not in store.users(m):
        return None, [], "drill:assign"
    if kind == "job" and not target.strip():
        return None, [], "drill:assign"
    if not can_assign(m, uid, kind, target):
        return None, [], "drill:assignPerm"
    lst = m.setdefault("dassign", [])
    if any(a.get("drill") == did and a.get("kind") == kind and a.get("target") == target for a in lst):
        return None, [], "drill:assigned"
    if len(lst) >= MAX_ASSIGN:
        return None, [], "drill:assignMany"
    me = store.users(m).get(uid) or {}
    a = {"id": "da" + secrets.token_hex(5), "drill": did, "kind": kind, "target": target,
         "by": me.get("display", ""), "byId": uid, "at": int(time.time())}
    lst.append(a)
    return a, reach(m, a), None


def unassign(m, uid, aid):
    lst = m.get("dassign") or []
    a = next((x for x in lst if x.get("id") == aid), None)
    if not a:
        return "drill:gone"
    if a.get("byId") != uid and not can_assign(m, uid, a.get("kind"), a.get("target")):
        return "drill:assignPerm"
    m["dassign"] = [x for x in lst if x.get("id") != aid]
    return None


def mine(m, uid):
    """The drill ids given to this person, newest first."""
    out = []
    for a in sorted(m.get("dassign") or [], key=lambda x: -int(x.get("at") or 0)):
        if uid in reach(m, a) and a.get("drill") not in out:
            out.append(a.get("drill"))
    return out


def for_view(m, uid):
    """The assignments a person gets with the data: their own, and those of the people they look after."""
    if _org_wide(m, uid):
        return list(m.get("dassign") or [])
    out = []
    for a in m.get("dassign") or []:
        if a.get("byId") == uid or any(p == uid or store.related(m, uid, p) for p in reach(m, a)):
            out.append(a)
    return out


# ---------------------------------------------------------------- reviews

def can_review(m, uid, target):
    if target == uid:
        return False
    if (m.get("mentor") or {}).get(target) == uid:
        return True
    return can_assign(m, uid, "user", target)


def reviewers(m, target, did=None):
    """Who gets the bell for a written answer: whoever gave this set to the person; else the mentor; without one,
    the person's managers and the builders."""
    us = store.users(m)
    if did:
        by = [a.get("byId") for a in sorted(m.get("dassign") or [], key=lambda x: -int(x.get("at") or 0))
              if a.get("drill") == did and a.get("byId") in us and a.get("byId") != target and target in reach(m, a)]
        if by:
            return by[:1]
    mentor = (m.get("mentor") or {}).get(target)
    if mentor and mentor in us:
        return [mentor]
    out = [x for x in us if x != target and can_review(m, x, target) and not us[x].get("blocked")]
    return out[:10]


def open_reviews(m, uid, did, items, answers, res, only=None, soft=False):
    """Written answers for a person to check. Returns their ids.

    soft: outside onboarding the try already passed, and the answer goes to the checker only to respond to, as with
    any post."""
    lst = m.setdefault("dreview", [])
    # an older open answer of the same set is replaced by the new try
    lst[:] = [r for r in lst if not (r.get("uid") == uid and r.get("drill") == did and r.get("st") == "wait")]
    ids = []
    for it in items:
        if (it["id"] not in only) if only is not None else (res.get(it["id"]) != practice.WAIT):
            continue
        a = (answers or {}).get(it["id"]) if isinstance(answers, dict) else ""
        rid = "dr" + secrets.token_hex(5)
        lst.append({"id": rid, "drill": did, "item": it["id"], "q": it.get("q", "")[:500], "uid": uid,
                    "a": str(a or "")[:practice.LONG], "at": int(time.time()), "st": "wait", **({"soft": 1} if soft else {})})
        ids.append(rid)
    if len(lst) > MAX_REVIEW:
        done = [r for r in lst if r.get("st") != "wait"]
        for r in sorted(done, key=lambda x: int(x.get("done") or 0))[:len(lst) - MAX_REVIEW]:
            lst.remove(r)
    return ids


def decide(m, uid, rid, ok, note):
    """-> (review, passed now, error)."""
    r = next((x for x in m.get("dreview") or [] if x.get("id") == rid), None)
    if not r:
        return None, False, "drill:gone"
    if r.get("st") != "wait":
        return None, False, "drill:decided"
    if not can_review(m, uid, r.get("uid")):
        return None, False, "drill:reviewPerm"
    me = store.users(m).get(uid) or {}
    r.update(st="ok" if ok else "back", by=me.get("display", ""), byId=uid, done=int(time.time()), note=str(note or "")[:500])
    rec = ((m.get("drillres") or {}).get(r["uid"]) or {}).get(r["drill"])
    passed = False
    if r.get("soft"):  # a response only: the try already passed
        return r, False, None
    if rec and isinstance(rec.get("wait"), list) and rid in rec["wait"]:
        if not ok:
            rec.pop("wait", None)
        else:
            others = [x for x in m.get("dreview") or [] if x.get("id") in rec["wait"]]
            if all(x.get("st") == "ok" for x in others):
                rec.pop("wait", None)
                rec["pass"] = 1
                n = rec.get("last", "0/0").split("/")[-1]
                rec["last"] = rec["best"] = f"{n}/{n}"
                passed = True
    return r, passed, None


def reviews_for_view(m, uid):
    out = []
    for r in m.get("dreview") or []:
        if r.get("uid") == uid or (r.get("st") == "wait" and can_review(m, uid, r.get("uid"))) or \
                (r.get("st") != "wait" and store.related(m, uid, r.get("uid"))):
            out.append(r)
    return out[-300:]
