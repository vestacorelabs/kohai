"""Onboarding by job and by unit, practice sets in every category, and open tabs.

Onboarding paths
  The organization path (m["path"]) stays the default. m["paths"] holds more paths:
  "job:<job id>" for a job title (a dispatcher, a field technician) and "unit:<unit id>" for a unit.
  A person gets the path of their job; without one, the path of their unit (or the nearest unit above it);
  without one, the organization path.

Practice sets ("drills")
  Quizzes, walk-throughs and hands-on checklists, each in a category. Anyone in the organization practices,
  editors build. The right answers stay on the server (meta drill_keys): the page gets the questions only,
  and the server checks. A drill can be an item on an onboarding path, and passing it closes that item.

Open tabs
  One account may have at most N pages open at once (Settings, default 2). A third page shows a notice
  and does not load the system. Pages say they are alive every 30 seconds and say goodbye when they close.
"""
import json
import random
import re
import secrets
import threading
import time
import unicodedata

from . import db, sem, validate

WAIT = "wait"  # a written answer that a person checks

# ---------------------------------------------------------------- jobs

# the built-in list of job titles; an organization can add its own (org.jobs)
JOB_IDS = None


def job_ids(m):
    """Every job id this organization knows: the built-in list (web/jobs.json) and its own."""
    global JOB_IDS
    if JOB_IDS is None:
        from . import config
        p = config.WEB_DIR / "jobs.json"
        try:
            JOB_IDS = {j["id"] for g in json.loads(p.read_text(encoding="utf-8")) for j in g["jobs"]}
        except (OSError, ValueError, KeyError, TypeError):
            JOB_IDS = set()
    own = {j.get("id") for j in ((m.get("org") or {}).get("jobs") or []) if isinstance(j, dict)}
    return JOB_IDS | own


# ---------------------------------------------------------------- paths

def path_key_ok(m, key):
    if not isinstance(key, str):
        return False
    kind, _, ref = key.partition(":")
    if kind == "job":
        return ref in job_ids(m)
    if kind == "unit":
        return any(u.get("id") == ref for u in m.get("units", []))
    return False


def effective_path(m, uid):
    """The path this person goes through: by job, then by unit (walking up), then the organization's."""
    from . import store
    u = store.users(m).get(uid) or {}
    paths = m.get("paths") or {}
    job = u.get("job")
    if job and paths.get("job:" + job):
        return paths["job:" + job], "job:" + job
    parent = store.unit_parent(m)
    for unit in u.get("units") or []:
        x, seen = unit, set()
        while x and x not in seen:
            seen.add(x)
            if paths.get("unit:" + x):
                return paths["unit:" + x], "unit:" + x
            x = parent.get(x)
    return m.get("path") or [], ""


def all_path_items(m):
    out = [x for x in (m.get("path") or []) if isinstance(x, dict)]
    for v in (m.get("paths") or {}).values():
        out += [x for x in (v or []) if isinstance(x, dict)]
    return out


def can_build_key(m, uid, key):
    """The organization path and job paths: whoever builds the organization path.
    A unit path: also an editor or a manager of that unit."""
    from . import store
    if store.can_build_path(m, uid):
        return True
    if isinstance(key, str) and key.startswith("unit:"):
        unit = key[5:]
        return store.has(m, uid, "edit_all", unit) or store.has(m, uid, "manage_users", unit)
    return False


# ---------------------------------------------------------------- drills

KINDS = ("quiz", "walk", "task")
ITEM_TYPES = ("info", "one", "many", "tf", "order", "text", "do", "match", "hot", "scene", "card")
TEXT_MODES = ("exact", "points", "review")
LONG = 2000  # a written answer checked by key points or by a person
# interactive items (match pairs by dragging, a spot on a picture, a branching scene, a flash card
MAX_PAIRS, MAX_SPOTS, MAX_STEPS, MAX_CHOICES, MAX_PATH = 8, 5, 10, 4, 60
MEDIA_URL = re.compile(r"^/api/media/[\w-]{10,40}$")
MAX_ITEMS, MAX_OPTS, MAX_DRILLS = 40, 8, 500
_lock = threading.Lock()


def keys():
    raw = db.get_meta("drill_keys")
    return json.loads(raw) if raw else {}


def can_build(m, uid):
    from . import store
    return store.is_admin(m, uid) or store.has(m, uid, "curate") or store.has(m, uid, "edit_all")


def norm(s):
    s = unicodedata.normalize("NFKC", str(s or "")).lower()
    s = re.sub(r"[֑-ׇ]", "", s)  # Hebrew points
    return re.sub(r"[\s\"'`.,;:!?()\-]+", " ", s).strip()


def clean(m, raw, old=None):
    """A drill as the builder sent it -> (public part, answer keys) or (None, error)."""
    if not isinstance(raw, dict):
        return None, "drill:shape"
    cat = raw.get("cat")
    if not any(c.get("id") == cat for c in m.get("cats", []) if isinstance(c, dict)):
        return None, "drill:cat"
    kind = raw.get("kind")
    if kind not in KINDS:
        return None, "drill:kind"
    title = str(raw.get("title") or "").strip()
    desc = str(raw.get("desc") or "").strip()
    if not 2 <= len(title) <= 120 or len(desc) > 2000:
        return None, "drill:title"
    items = raw.get("items")
    if not isinstance(items, list) or not 1 <= len(items) <= MAX_ITEMS:
        return None, "drill:items"
    out_items, key = [], {}
    ids = set()
    for it in items:
        if not isinstance(it, dict) or it.get("t") not in ITEM_TYPES:
            return None, "drill:item|%d" % len(out_items)
        iid = it.get("id") if isinstance(it.get("id"), str) and validate.ID.match(it.get("id") or "") else \
            "q" + secrets.token_hex(4)
        while iid in ids:
            iid = "q" + secrets.token_hex(4)
        ids.add(iid)
        t = it["t"]
        q = str(it.get("q") or "").strip()
        body = str(it.get("body") or "").strip()
        if not q or len(q) > 500 or len(body) > 4000:
            return None, "drill:text|%d" % len(out_items)
        x = {"id": iid, "t": t, "q": q}
        if body:
            x["body"] = body
        if t in ("one", "many", "order"):
            opts = [str(o or "").strip() for o in (it.get("opts") or []) if str(o or "").strip()]
            if not 2 <= len(opts) <= MAX_OPTS or any(len(o) > 200 for o in opts):
                return None, "drill:opts|%d" % len(out_items)
            k = it.get("key")
            if t == "one":
                if not isinstance(k, int) or not 0 <= k < len(opts):
                    return None, "drill:key|%d" % len(out_items)
                x["opts"], key[iid] = opts, k
            elif t == "many":
                if not isinstance(k, list) or not k or any(not isinstance(i, int) or not 0 <= i < len(opts) for i in k):
                    return None, "drill:key|%d" % len(out_items)
                x["opts"], key[iid] = opts, sorted(set(k))
            else:
                # the builder writes the steps in the right order; the page gets them shuffled
                order = list(range(len(opts)))
                while len(order) > 1 and order == sorted(order):
                    random.shuffle(order)
                x["opts"] = [opts[i] for i in order]
                key[iid] = [order.index(i) for i in range(len(opts))]
        elif t == "tf":
            if not isinstance(it.get("key"), bool):
                return None, "drill:key|%d" % len(out_items)
            key[iid] = it["key"]
        elif t == "text":
            # three ways to check a written answer (accepted answers, key points, or a person
            mode = it.get("mode") if it.get("mode") in TEXT_MODES else "exact"
            if mode == "points":
                pts = [str(a or "").strip() for a in (it.get("points") or []) if str(a or "").strip()]
                if not 1 <= len(pts) <= 8 or any(len(a) > 200 for a in pts):
                    return None, "drill:key|%d" % len(out_items)
                need = it.get("need")
                need = need if isinstance(need, int) and not isinstance(need, bool) and 1 <= need <= len(pts) else len(pts)
                key[iid] = {"m": "points", "p": pts, "n": need}
            elif mode == "review":
                smp = [str(a or "").strip() for a in (it.get("key") or []) if str(a or "").strip()]
                if len(smp) > 3 or any(len(a) > 1000 for a in smp):
                    return None, "drill:key|%d" % len(out_items)
                key[iid] = {"m": "review", "s": smp}
            else:
                acc = [str(a or "").strip() for a in (it.get("key") or []) if str(a or "").strip()]
                if not 1 <= len(acc) <= 5 or any(len(a) > 100 for a in acc):
                    return None, "drill:key|%d" % len(out_items)
                key[iid] = acc
            if mode != "exact":
                x["mode"] = mode
        elif t == "match":
            pairs = [[str(a or "").strip() for a in p[:2]] for p in (it.get("pairs") or []) if isinstance(p, list) and len(p) >= 2]
            pairs = [p for p in pairs if p[0] and p[1]]
            if not 2 <= len(pairs) <= MAX_PAIRS or any(len(a) > 200 for p in pairs for a in p):
                return None, "drill:pairs|%d" % len(out_items)
            order = list(range(len(pairs)))
            while len(order) > 1 and order == sorted(order):
                random.shuffle(order)
            x["left"] = [p[0] for p in pairs]
            x["right"] = [pairs[i][1] for i in order]
            key[iid] = [order.index(i) for i in range(len(pairs))]  # left i goes with right key[i]
        elif t == "hot":
            img = it.get("img")
            if not isinstance(img, str) or not MEDIA_URL.match(img):
                return None, "drill:img|%d" % len(out_items)
            try:
                ar = float(it.get("ar"))
            except (TypeError, ValueError):
                return None, "drill:img|%d" % len(out_items)
            spots = []
            for sp in (it.get("key") or [])[:MAX_SPOTS]:
                try:
                    sx, sy, sr = float(sp["x"]), float(sp["y"]), float(sp["r"])
                except (TypeError, ValueError, KeyError):
                    return None, "drill:spots|%d" % len(out_items)
                if not (0 <= sx <= 1 and 0 <= sy <= 1 and 0.01 <= sr <= 0.5):
                    return None, "drill:spots|%d" % len(out_items)
                spots.append({"x": round(sx, 4), "y": round(sy, 4), "r": round(sr, 4)})
            if not spots or not 0.1 <= ar <= 10:
                return None, "drill:spots|%d" % len(out_items)
            x["img"], x["ar"] = img, round(ar, 4)
            key[iid] = spots
        elif t == "scene":
            steps = it.get("steps")
            if not isinstance(steps, list) or not 1 <= len(steps) <= MAX_STEPS:
                return None, "drill:scene|%d" % len(out_items)
            out, ends = [], 0
            for st in steps:
                if not isinstance(st, dict):
                    return None, "drill:scene|%d" % len(out_items)
                txt = str(st.get("text") or "").strip()
                chs = [c for c in (st.get("choices") or []) if isinstance(c, dict) and str(c.get("c") or "").strip()]
                if not txt or len(txt) > 1000 or not 2 <= len(chs) <= MAX_CHOICES:
                    return None, "drill:scene|%d" % len(out_items)
                cs = []
                for c in chs:
                    go = c.get("go")
                    if not (go in ("end", "bad") or (isinstance(go, int) and not isinstance(go, bool) and 0 <= go < len(steps))):
                        return None, "drill:scene|%d" % len(out_items)
                    fb = str(c.get("fb") or "").strip()
                    if len(str(c["c"])) > 200 or len(fb) > 600:
                        return None, "drill:scene|%d" % len(out_items)
                    ends += go == "end"
                    cs.append({"c": str(c["c"]).strip(), "fb": fb, "go": go})
                if not any(c["go"] != "bad" for c in cs):
                    return None, "drill:scene|%d" % len(out_items)  # every step has a way forward
                out.append({"text": txt, "choices": cs})
            if not ends:
                return None, "drill:sceneEnd|%d" % len(out_items)
            x["steps"] = out  # the page needs the whole scene to tell what each choice leads to
        elif t == "card":
            back = str(it.get("back") or "").strip()
            if not back or len(back) > 1000:
                return None, "drill:card|%d" % len(out_items)
            x["back"] = back
        out_items.append(x)
    if not any(x["t"] != "info" for x in out_items):
        return None, "drill:items"  # a set with nothing to answer or do
    d = {"id": (old or {}).get("id") or "dr" + secrets.token_hex(5), "cat": cat, "kind": kind, "title": title,
         "items": out_items}
    if desc:
        d["desc"] = desc
    probs = validate.check({"drills": [d]})
    if probs:
        return None, "drill:code"
    return d, key


def save(m, uid, raw):
    """Create or update. Returns (drill, error)."""
    from . import store
    if not can_build(m, uid):
        return None, "drill:perm"
    did = raw.get("id") if isinstance(raw, dict) else None
    lst = m.setdefault("drills", [])
    old = next((x for x in lst if x.get("id") == did), None) if did else None
    if did and not old:
        return None, "drill:gone"
    if not old and len(lst) >= MAX_DRILLS:
        return None, "drill:many"
    d, key = clean(m, raw, old)
    if d is None:
        return None, key
    u = store.users(m).get(uid) or {}
    d["by"] = (old or {}).get("by") or u.get("display")
    d["byId"] = (old or {}).get("byId") or uid
    d["at"] = (old or {}).get("at") or int(time.time())
    if old:
        d["upd"] = int(time.time())
        lst[lst.index(old)] = d
    else:
        lst.append(d)
    with _lock:
        k = keys()
        k[d["id"]] = key
        return d, k


def remove(m, uid, did):
    if not can_build(m, uid):
        return "drill:perm"
    lst = m.get("drills") or []
    d = next((x for x in lst if x.get("id") == did), None)
    if not d:
        return "drill:gone"
    m["drills"] = [x for x in lst if x.get("id") != did]
    for k in ("dassign", "dreview"):  # Its assignments and waiting answers go with it
        m[k] = [x for x in (m.get(k) or []) if not (isinstance(x, dict) and x.get("drill") == did)]
    for k in ("path",):
        m[k] = [x for x in (m.get(k) or []) if not (isinstance(x, dict) and x.get("drill") == did)]
    for key, v in list((m.get("paths") or {}).items()):
        m["paths"][key] = [x for x in (v or []) if not (isinstance(x, dict) and x.get("drill") == did)]
    return None


def check(did, items, answers):
    """Which questions were answered right. `answers` is {item id: answer}."""
    key = keys().get(did) or {}
    answers = answers if isinstance(answers, dict) else {}
    res = {}
    for it in items:
        iid, t = it["id"], it["t"]
        if t == "info":
            continue
        a = answers.get(iid)
        k = key.get(iid)
        if t == "do":
            ok = a is True
        elif t == "one":
            ok = isinstance(a, int) and not isinstance(a, bool) and a == k
        elif t == "many":
            ok = isinstance(a, list) and sorted(set(x for x in a if isinstance(x, int))) == k and len(a) == len(set(a))
        elif t == "order":
            ok = isinstance(a, list) and a == k
        elif t == "tf":
            ok = isinstance(a, bool) and a == k
        elif t == "text":
            if isinstance(k, dict) and k.get("m") == "points":
                ok = isinstance(a, str) and len(a) <= LONG and points_ok(a, k.get("p") or [], int(k.get("n") or 1))
            elif isinstance(k, dict) and k.get("m") == "review":
                ok = WAIT if isinstance(a, str) and a.strip() and len(a) <= LONG else False
            else:
                ok = isinstance(a, str) and len(a) < 200 and (text_ok(a, k or []) or sem.same(a, k or []))
        elif t == "match":
            ok = isinstance(a, list) and all(isinstance(v, int) and not isinstance(v, bool) for v in a) and a == k
        elif t == "hot":
            ok = False
            if isinstance(a, dict) and k:
                try:
                    ax, ay = float(a.get("x")), float(a.get("y"))
                except (TypeError, ValueError):
                    ax = ay = None
                if ax is not None:
                    ar = float(it.get("ar") or 1)
                    ok = any(((ax - sp["x"]) ** 2 + ((ay - sp["y"]) * ar) ** 2) ** 0.5 <= sp["r"] for sp in k)
        elif t == "scene":
            ok = scene_ok(it.get("steps") or [], a)
        elif t == "card":
            ok = a is True
        else:
            ok = False
        res[iid] = ok
    return res


# ---------------------------------------------------------------- written answers
# A small local checker, plain Python and light:
# the same words in any order, Hebrew prefix letters, a typo or two, or the answer inside a slightly longer one.
# It learns from the builders: wrong answers are kept per item (meta drill_wrong), the builder sees them in
# the editor and accepts one with a tap, and from then on it is a right answer.
_PREFIX = re.compile(r"^(?:ו|ה|ב|ל|מ|ש|כ|וה|וב|ול|ומ|וש|שה|שב|של|מה|כש|לכ)(?=[א-ת]{2,})")
_STOP = {"the", "a", "an", "to", "of", "and", "את", "של", "על", "עם", "זה", "זו", "גם"}


def _words(s):
    out = []
    for w in norm(s).split():
        w2 = _PREFIX.sub("", w)
        if w2 and w2 not in _STOP:
            out.append(w2)
    return out


def _close(a, b):
    import difflib
    if a == b:
        return True
    n = max(len(a), len(b))
    if n < 4:
        return False
    return difflib.SequenceMatcher(None, a, b).ratio() >= (0.8 if n >= 8 else 0.86)


def text_ok(answer, accepted):
    """Right when it matches one accepted answer: exactly, word by word (any order, prefixes and small typos),
    or with all its words inside an answer at most 3 words longer."""
    a_norm, a_words = norm(answer), _words(answer)
    if not a_words:
        return False
    for acc in accepted:
        k_norm, k_words = norm(acc), _words(acc)
        if not k_words:
            continue
        if a_norm == k_norm or _close(a_norm, k_norm):
            return True
        left = list(a_words)
        if all(any(_close(kw, aw) and not left.remove(aw) for aw in list(left)) for kw in k_words) \
                and len(a_words) <= len(k_words) + 3:
            return True
    return False


def point_words_ok(answer, point):
    """Every word of the point is in the answer (any order, prefix letters and small typos)."""
    def forms(s):  # a word with and without the prefix letters, since "כבל" itself starts with one
        out = []
        for w in norm(s).split():
            f = {w, _PREFIX.sub("", w)} - {""}
            if f and not (f & _STOP):
                out.append(f)
        return out
    a_words, k_words = forms(answer), forms(point)
    return bool(k_words) and all(any(_close(k, a) for aw in a_words for a in aw for k in kw) for kw in k_words)


def points_ok(answer, points, need):
    """At least `need` of the key points are in the answer: by their words, or by meaning with the small model."""
    if not str(answer).strip():
        return False
    found = [point_words_ok(answer, p) for p in points]
    if sum(found) < need:
        by_meaning = sem.points_found(answer, points)
        if by_meaning:
            found = [f or m for f, m in zip(found, by_meaning)]
    return sum(found) >= need


def note_wrong(c, did, items, answers, res):
    """Keep the written answers that were marked wrong, for the builder (20 an item at most)."""
    raw = db.get_meta("drill_wrong")
    store = json.loads(raw) if raw else {}
    changed = False
    for it in items:
        if it.get("t") != "text" or res.get(it["id"]) is not False:
            continue
        a = (answers or {}).get(it["id"]) if isinstance(answers, dict) else None
        if not isinstance(a, str) or not a.strip() or len(a) > 120:
            continue
        rec = store.setdefault(did, {}).setdefault(it["id"], {})
        key = a.strip()
        rec[key] = int(rec.get(key, 0)) + 1
        if len(rec) > 20:
            for drop in sorted(rec, key=rec.get)[:len(rec) - 20]:
                rec.pop(drop, None)
        changed = True
    if changed:
        db.set_meta(c, "drill_wrong", json.dumps(store, ensure_ascii=False))


def wrong_for(did):
    raw = db.get_meta("drill_wrong")
    return (json.loads(raw) if raw else {}).get(did) or {}


def scene_ok(steps, path):
    """A branching scene is right when it reached a good end without a wrong choice on the way.
    `path` is every choice in the order it was made; a wrong choice keeps you on the same step."""
    if not isinstance(path, list) or not path or len(path) > MAX_PATH:
        return False
    cur, wrong = 0, False
    for ci in path:
        if not (isinstance(ci, int) and not isinstance(ci, bool)) or cur is None or not 0 <= ci < len(steps[cur]["choices"]):
            return False
        go = steps[cur]["choices"][ci]["go"]
        if go == "bad":
            wrong = True
        elif go == "end":
            cur = None
        else:
            cur = go
    return cur is None and not wrong


def answers_for(did):
    """The right answers, shown after a try only when the organization allows it (drillShow)."""
    return keys().get(did) or {}


# ---------------------------------------------------------------- tabs

TTL = 150  # seconds a page stays counted without a sign of life (background tabs are slowed to once a minute)
_tabs = {}
_tabs_lock = threading.Lock()


def tab(uid, tid, limit, close=False, open_=False):
    """Register a page of this account. Returns (allowed, open pages).

    The newest page wins (after a lock that kept a person out): a page that opens, or asks to
    continue here, takes the place of the page seen least recently. That page is refused at its next sign of
    life and says it was opened elsewhere. A sign of life from a page that is not on the list does not push
    anyone out, so two pages cannot keep taking the place from each other."""
    now = time.time()
    with _tabs_lock:
        mine = {k: v for k, v in _tabs.get(uid, {}).items() if now - v < TTL}
        if close:
            mine.pop(tid, None)
            _tabs[uid] = mine
            return True, len(mine)
        if tid in mine or not limit or len(mine) < limit:
            _out.get(uid, {}).pop(tid, None)
            mine[tid] = now
            _tabs[uid] = mine
            return True, len(mine)
        if open_:
            out = _out.setdefault(uid, {})
            for old in sorted(mine, key=mine.get)[:len(mine) - limit + 1]:
                mine.pop(old, None)
                out[old] = now
            out.pop(tid, None)
            mine[tid] = now
            _tabs[uid] = mine
            return True, len(mine)
        _tabs[uid] = mine
        return False, len(mine)


_out = {}  # uid -> {page id: when it was pushed out}


def tab_may_act(uid, tid, limit, write=True) -> bool:
    """Whether a request of this page may go on. Until now the limit lived only in the page: a page
    that was pushed out, or a script that never asked, could keep reading and saving. Here every request of a
    signed-in browser is checked: a page that was pushed out is refused, and a page that is not on the list is
    refused while the list is full when it writes. A read goes on unless the page was pushed out (a new page reads
    before it registers; pictures and downloads opened by the browser carry no page id)."""
    if not limit:
        return True
    now = time.time()
    with _tabs_lock:
        out = _out.get(uid) or {}
        for k in [k for k, v in out.items() if now - v > 3600]:
            out.pop(k, None)
        if tid and tid in out:
            return False
        # a read goes on: a new page reads before it registers (its first /api/sem/status got 409 and the page showed
        # "opened elsewhere"), and a read with no page id was allowed anyway
        if not write:
            return True
        mine = {k: v for k, v in _tabs.get(uid, {}).items() if now - v < TTL}
        return tid in mine or len(mine) < limit


def forget_tabs(uid=None):
    with _tabs_lock:
        if uid is None:
            _tabs.clear()
            _out.clear()
        else:
            _tabs.pop(uid, None)
            _out.pop(uid, None)
