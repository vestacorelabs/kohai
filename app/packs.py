"""Content packs: ready guides, an onboarding path and practice sets for a job, kept as templates.

  GET  /api/packs                 the packs on this server, with what each holds and whether it was loaded
  GET  /api/packs/{pid}           one pack in full, to read before loading
  POST /api/packs/{pid}/load      {"target": "job:<id>" | "unit:<id>" | "org"}: the guides become posts of the
                                  organization (by the one who loads), the practice sets become practice sets, and the
                                  path becomes the onboarding of the target (added after what is there, or after the
                                  path the target followed until now)
  POST /api/packs/{pid}/remove    takes out what the pack added (posts, practice sets, path items)

After loading everything is ordinary content: edited, moved or deleted like anything else. The packs themselves are
JSON files in web/packs (a pack is a template; loading copies it).
Who: system admins and whoever may edit all posts (edit_all) or curate.
"""
import copy
import json
import re
import secrets
import time

from fastapi import APIRouter, Body, HTTPException, Request
from fastapi.responses import JSONResponse

from . import config, db, practice, store

router = APIRouter()
DIR = config.WEB_DIR / "packs"


def _can(m, uid):
    return store.is_admin(m, uid) or store.has(m, uid, "curate") or store.has(m, uid, "edit_all")


def _user(req):
    from .main import require_user
    uid = require_user(req)
    m = db.load_master()
    u = store.users(m).get(uid)
    if not u or not u.get("units") or not _can(m, uid):
        raise HTTPException(403, "pack:perm")
    return uid, m, u


def _all():
    out = {}
    if DIR.is_dir():
        for f in sorted(DIR.glob("*.json")):
            try:
                p = json.loads(f.read_text(encoding="utf-8"))
            except ValueError:
                continue
            if isinstance(p, dict) and p.get("id"):
                out[p["id"]] = p
    return out


def _summary(p, m):
    done = (m.get("packs") or {}).get(p["id"])
    return {"id": p["id"], "v": p.get("v", 1), "title": p.get("title"), "desc": p.get("desc"), "job": p.get("job"),
            "posts": len(p.get("posts") or []), "drills": len(p.get("drills") or []), "path": len(p.get("path") or []),
            "loaded": {"at": done.get("at"), "by": done.get("by"), "target": done.get("target")} if done else None}


@router.get("/api/packs")
def packs(req: Request):
    uid, m, u = _user(req)
    return {"ok": True, "packs": [_summary(p, m) for p in _all().values()]}


@router.get("/api/packs/{pid}")
def pack(req: Request, pid: str):
    uid, m, u = _user(req)
    p = _all().get(pid[:60])
    if not p:
        raise HTTPException(404, "pack:gone")
    return {"ok": True, "pack": p, "loaded": _summary(p, m)["loaded"]}


def _cat_for(m, c):
    """The organization's category for a pack's category: the same name, else the same icon, else a new one."""
    cats = m.setdefault("cats", [])
    he, en = (c.get("name") or {}).get("he", ""), (c.get("name") or {}).get("en", "")
    for x in cats:
        n = x.get("name") or {}
        if (he and n.get("he") == he) or (en and n.get("en", "").lower() == en.lower()):
            return x["id"]
    for x in cats:
        n = (x.get("name") or {}).get("he", "")
        if he and n.split()[:1] == he.split()[:1]:
            return x["id"]
    for x in cats:
        if c.get("icon") and x.get("icon") == c.get("icon"):
            return x["id"]
    nid = "c" + secrets.token_hex(4)
    cats.append({"id": nid, "icon": c.get("icon") or "category", "name": {"he": he or en, "en": en or he}})
    return nid


def _inherited(m, target):
    """The path the people of a job or unit go through while it has none of its own: a unit's nearest unit above it
    with a path, else the organization's."""
    from . import store
    paths = m.get("paths") or {}
    if target.startswith("unit:"):
        parent = store.unit_parent(m)
        x, seen = parent.get(target[5:]), set()
        while x and x not in seen:
            seen.add(x)
            if paths.get("unit:" + x):
                return paths["unit:" + x]
            x = parent.get(x)
    return m.get("path") or []


@router.post("/api/packs/{pid}/load")
def load(req: Request, pid: str, body: dict = Body(...)):
    from .main import _fresh, check_csrf, client_ip
    check_csrf(req)
    uid, m, u = _user(req)
    p = _all().get(pid[:60])
    if not p:
        raise HTTPException(404, "pack:gone")
    target = str(body.get("target") or "org")[:80]
    with db.tx() as c:
        m = db.load_master()
        if (m.get("packs") or {}).get(p["id"]):
            return JSONResponse({"ok": False, "error": "pack:loaded"}, status_code=400)
        if target != "org" and not (target.startswith("job:") or target.startswith("unit:")):
            return JSONResponse({"ok": False, "error": "pack:target"}, status_code=400)
        if target.startswith("unit:") and not any(x.get("id") == target[5:] for x in m.get("units") or []):
            return JSONResponse({"ok": False, "error": "pack:target"}, status_code=400)
        today = time.strftime("%-d.%-m.%Y")
        cats = {x.get("key"): _cat_for(m, x) for x in p.get("cats") or []}
        ids, posts = {}, []
        for x in p.get("posts") or []:
            q = {k: copy.deepcopy(v) for k, v in x.items() if k not in ("key", "cat")}
            nid = f"pk-{p['id']}-{x['key']}"
            ids[x["key"]] = nid
            q.update(id=nid, by=u.get("display", ""), byId=uid, vis="org", unit="", region="", d=today, votes=0, saved=0,
                     lang=x.get("lang", "he"), pack=p["id"])
            posts.append(nid)
            m.setdefault("extra", []).insert(0, q)
            if x.get("cat") in cats:
                m.setdefault("pcat", {})[nid] = cats[x["cat"]]
        drills, all_keys = {}, None
        for x in p.get("drills") or []:
            raw = copy.deepcopy({k: v for k, v in x.items() if k != "key"})
            raw["cat"] = cats.get(x.get("cat")) or ((m.get("cats") or [{}])[0].get("id"))
            d, k = practice.save(m, uid, raw)
            if d is None:
                return JSONResponse({"ok": False, "error": "pack:drill", "which": x.get("key"), "why": k}, status_code=400)
            drills[x["key"]] = d["id"]
            # each save reads the stored keys afresh, so the keys of the earlier sets in this pack are kept here,
            # or only the last practice set of a pack could be answered right
            all_keys = dict(all_keys or {}, **{d["id"]: k[d["id"]]}) if all_keys else dict(k)
        stages = [s.get("id") for s in ((m.get("org") or {}).get("stages") or [])] or ["day", "week", "month"]
        items = []
        for x in p.get("path") or []:
            it = {k: copy.deepcopy(v) for k, v in x.items() if k not in ("post", "drill")}
            it["id"] = "pk" + secrets.token_hex(4)
            if it.get("stage") not in stages:
                it["stage"] = stages[min(len(stages) - 1, ["day", "week", "month"].index(it.get("stage"))
                                         if it.get("stage") in ("day", "week", "month") else 0)]
            if x.get("post"):
                if x["post"] not in ids:
                    continue
                it.update(kind="read", ref=ids[x["post"]])
            if x.get("drill"):
                if x["drill"] not in drills:
                    continue
                d = next(dd for dd in m["drills"] if dd["id"] == drills[x["drill"]])
                it.update(kind="drill", drill=d["id"], he=d["title"][:300], en=d["title"][:300])
            items.append(it)
        if target == "org":
            m["path"] = list(m.get("path") or []) + items
        else:
            have = (m.get("paths") or {}).get(target)
            base = None
            if not have:
                # a job or unit with no path of its own followed the one above it (practice.effective_path): its new
                # path starts as that one, with the pack's items after it. With the pack's items alone, the people
                # there lost the path they were in the middle of. The items keep their ids, so their progress stays
                have = copy.deepcopy(_inherited(m, target))
                base = [i.get("id") for i in have]
            m.setdefault("paths", {})[target] = list(have) + items
        m.setdefault("packs", {})[p["id"]] = {"at": int(time.time()), "by": u.get("display", ""), "target": target,
                                              "posts": posts, "drills": list(drills.values()),
                                              "path": [i["id"] for i in items]}
        if target != "org" and base is not None:
            m["packs"][p["id"]]["base"] = base   # the path copied in: removing the pack leaves the target as it was
        if all_keys is not None:
            db.set_meta(c, "drill_keys", json.dumps(all_keys, ensure_ascii=False))
        db.save_master(c, m, ["extra", "pcat", "cats", "drills", "path", "paths", "packs"])
        db.audit(c, u.get("display"), "ev.packLoad", {"x": (p.get("title") or {}).get("he", p["id"])}, client_ip(req))
        db.set_meta(c, "version", db.version() + 1)
    return _fresh(req, uid, {"posts": len(posts), "drills": len(drills), "path": len(items)})


@router.post("/api/packs/{pid}/remove")
def remove(req: Request, pid: str):
    from .main import _fresh, check_csrf, client_ip
    check_csrf(req)
    uid, m, u = _user(req)
    with db.tx() as c:
        m = db.load_master()
        rec = (m.get("packs") or {}).get(pid[:60])
        if not rec:
            return JSONResponse({"ok": False, "error": "pack:notLoaded"}, status_code=400)
        posts, drills, path = set(rec.get("posts") or []), set(rec.get("drills") or []), set(rec.get("path") or [])
        m["extra"] = [x for x in m.get("extra") or [] if x.get("id") not in posts]
        for k in list((m.get("pcat") or {}).keys()):
            if k in posts:
                m["pcat"].pop(k, None)
        for did in drills:
            practice.remove(m, uid, did)
        m["path"] = [x for x in m.get("path") or [] if x.get("id") not in path]
        base = set(rec.get("base") or [])
        for k, v in list((m.get("paths") or {}).items()):
            m["paths"][k] = [x for x in v or [] if x.get("id") not in path]
            # empty, or only the copy of the path above it that the pack made: back to following that one
            if not m["paths"][k] or (k == rec.get("target") and base and {x.get("id") for x in m["paths"][k]} <= base):
                m["paths"].pop(k)
        m["packs"].pop(pid[:60], None)
        db.save_master(c, m, ["extra", "pcat", "drills", "path", "paths", "packs"])
        db.audit(c, u.get("display"), "ev.packRemove", {"x": pid[:60]}, client_ip(req))
        db.set_meta(c, "version", db.version() + 1)
    return _fresh(req, uid)


# ---------------------------------------------------------------- product names in content loaded before
# A project decision: names of products and systems stay as they are (Linux, not לינוקס). The packs were fixed; content
# already loaded into an organization from them (categories, practice sets, guides, onboarding items) kept the old
# Hebrew names. This renames them once, on start. Only content that came from packs or the sample is touched, and
# the organization's own categories by their exact name; what people wrote themselves is left alone.
_NAMES = {"לינוקס": "Linux", "ווינדוס": "Windows", "וינדוס": "Windows", "אנדרואיד": "Android", "אובונטו": "Ubuntu",
          "דביאן": "Debian"}
_NAME_RE = re.compile(r"(^|[^֐-׿])([בהולמשכ]{0,2})(" + "|".join(_NAMES) + r")(?![֐-׿])")


def _rename_text(s):
    if not isinstance(s, str) or not any(k in s for k in _NAMES):
        return s
    return _NAME_RE.sub(lambda mt: mt.group(1) + (mt.group(2) + "-" if mt.group(2) else "") + _NAMES[mt.group(3)], s)


def _rename_deep(x):
    if isinstance(x, str):
        return _rename_text(x)
    if isinstance(x, list):
        return [_rename_deep(v) for v in x]
    if isinstance(x, dict):
        return {k: _rename_deep(v) for k, v in x.items()}
    return x


def rename_products():
    if db.get_meta("names_v1"):
        return False
    if db.get_meta("initialized") != "1":
        # a new system: nothing was loaded yet, and the data version is left alone. Moving it here made the server
        # keep the empty data after the setup wizard, and the first sign-in failed
        with db.tx() as c:
            db.set_meta(c, "names_v1", "1")
        return False
    with db.tx() as c:
        m = db.load_master()
        before = json.dumps([m.get(k) for k in ("cats", "extra", "drills", "path", "paths")], ensure_ascii=False, sort_keys=True)
        packs = m.get("packs") or {}
        p_drills = {d for v in packs.values() for d in (v or {}).get("drills", [])}
        p_items = {i for v in packs.values() for i in (v or {}).get("path", [])}
        for x in m.get("cats") or []:
            n = x.get("name")
            if isinstance(n, dict) and n.get("he") in _NAMES:
                n["he"] = _NAMES[n["he"]]
        m["extra"] = [_rename_deep(p) if (p.get("pack") or str(p.get("id", "")).startswith(("pk-", "smp-"))) else p
                      for p in m.get("extra") or []]
        m["drills"] = [_rename_deep(d) if d.get("id") in p_drills else d for d in m.get("drills") or []]
        fix = lambda lst: [_rename_deep(i) if i.get("id") in p_items else i for i in lst or []]
        m["path"] = fix(m.get("path"))
        for k, lst in list((m.get("paths") or {}).items()):
            m["paths"][k] = fix(lst)
        changed = json.dumps([m.get(k) for k in ("cats", "extra", "drills", "path", "paths")], ensure_ascii=False, sort_keys=True) != before
        if changed:
            db.save_master(c, m, [k for k in ("cats", "extra", "drills", "path", "paths") if k in m])
            db.set_meta(c, "version", db.version() + 1)
        db.set_meta(c, "names_v1", "1")
    return changed
