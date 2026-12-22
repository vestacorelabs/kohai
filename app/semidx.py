"""Search and suggestions by meaning, with the model in sem.py.

  GET  /api/sem/status            is the model on (the page shows the features only then)
  GET  /api/sem/search?q=         posts by meaning, for the search box (next to the search by words)
  POST /api/sem/similar           while writing: posts that may already say it, and the category most like it
  GET  /api/sem/related/{pid}     at the bottom of a post: the posts closest to it
  POST /api/sem/picked            a post opened from a search: the search learns it ({q, pid})
  GET  /api/sem/gaps              for editors: the searches that found nothing, grouped by meaning, each with the
                                  post that comes nearest (when there is one)

Every answer lists only posts the person may see (the same filter as the data the page gets, store.view).

The vectors of the posts are kept in <data>/models/index.npz by post id and a hash of the text, and made in a
background thread: about 0.08 s a post with bge-m3, so 1,000 posts take about a minute and a half once, and after
that only what changed. A search does not wait for it: posts not in the index yet are found by words.
"""
import hashlib
import json
import threading
import time

from fastapi import APIRouter, Body, HTTPException, Request

from . import config, db, sem, semlex, store

router = APIRouter()
_ix = {"ids": [], "h": {}, "v": None, "c": {}, "ver": -1, "busy": False}
_lock = threading.Lock()
INDEX = config.DATA_DIR / "models" / "index.npz"


def post_text(p):
    """What a post says, as one text: title, when to use it, tags, what is needed, the steps and the body."""
    parts = [p.get("title", ""), p.get("when", "")]
    for k in ("tags", "need"):
        v = p.get(k)
        if isinstance(v, list):
            parts.append(", ".join(str(x) for x in v))
    for st in p.get("steps") or []:
        if isinstance(st, (list, tuple)):
            parts += [str(x) for x in st[1:3]]
        elif isinstance(st, dict):
            parts += [str(st.get("t", "")), str(st.get("b", ""))]
    for k in ("body", "text", "q"):
        if isinstance(p.get(k), str):
            parts.append(p[k])
    return "\n".join(x.strip() for x in parts if str(x).strip())[:2000]


def _load_file():
    try:
        import numpy as np
        z = np.load(INDEX, allow_pickle=False)
        meta = json.loads(str(z["meta"]))
        if meta.get("model") != sem.NAME:
            return  # another model: made again
        _ix["ids"], _ix["h"], _ix["v"] = meta["ids"], dict(zip(meta["ids"], meta["h"])), z["v"].astype("float32")
        cv, at = z["cv"].astype("float32"), 0
        for pid, n in zip(meta["ids"], meta["cn"]):
            _ix["c"][pid] = cv[at:at + n]; at += n
    except Exception:
        pass


def _save_file():
    try:
        import numpy as np
        INDEX.parent.mkdir(parents=True, exist_ok=True)
        tmp = INDEX.with_suffix(".tmp.npz")
        cs = [_ix["c"].get(i, np.zeros((0, _ix["v"].shape[1]), dtype="float32")) for i in _ix["ids"]]
        meta = json.dumps({"model": sem.NAME, "ids": _ix["ids"], "h": [_ix["h"][i] for i in _ix["ids"]], "cn": [len(c) for c in cs]})
        np.savez(tmp, v=_ix["v"].astype("float16"), cv=np.concatenate(cs).astype("float16"), meta=np.array(meta))
        tmp.replace(INDEX)
    except Exception:
        pass


def refresh():
    """Bring the index up to the posts that are there now (only what changed is made again)."""
    if not sem.enabled() or _ix["busy"]:
        return
    ver = db.version()
    if ver == _ix["ver"]:
        return
    _ix["busy"] = True
    try:
        import numpy as np
        if _ix["v"] is None:
            _load_file()
        m = db.load_master()
        posts = [p for p in m.get("extra", []) if isinstance(p, dict) and p.get("id") and not p.get("del")]
        want = {p["id"]: hashlib.sha1(post_text(p).encode(), usedforsecurity=False).hexdigest()[:16] for p in posts}
        have = dict(zip(_ix["ids"], range(len(_ix["ids"])))) if _ix["v"] is not None else {}
        todo = [p for p in posts if _ix["h"].get(p["id"]) != want[p["id"]]]
        vecs = {}
        for i in range(0, len(todo), 16):
            chunk = todo[i:i + 16]
            v = sem.embed([post_text(p) for p in chunk])
            if v is None:
                return
            vecs.update({p["id"]: v[j] for j, p in enumerate(chunk)})
            # the parts of the same posts, in one go
            parts = [post_parts(p) for p in chunk]
            flat = [x for ps in parts for x in ps]
            pv = sem.embed(flat) if flat else None
            at = 0
            for p, ps in zip(chunk, parts):
                if pv is not None and ps:
                    _ix["c"][p["id"]] = pv[at:at + len(ps)]
                at += len(ps)
        ids = [p["id"] for p in posts]
        dim = (next(iter(vecs.values())).shape[0] if vecs else (_ix["v"].shape[1] if _ix["v"] is not None else 0))
        if not ids or not dim:
            with _lock:
                _ix.update(ids=[], h={}, v=None, ver=ver)
            return
        mat = np.zeros((len(ids), dim), dtype="float32")
        for k, pid in enumerate(ids):
            mat[k] = vecs[pid] if pid in vecs else _ix["v"][have[pid]]
        with _lock:
            _ix.update(ids=ids, h=want, v=mat, ver=ver)
            for gone in [k for k in _ix["c"] if k not in want]:
                del _ix["c"][gone]
        if todo or len(ids) != len(have):
            _save_file()
    finally:
        _ix["busy"] = False


def start():
    """The background thread: the index follows the data, checked every 15 seconds."""
    if not sem.enabled():
        return

    def loop():
        time.sleep(3)
        while True:
            try:
                refresh()
            except Exception:
                pass
            time.sleep(15)
    threading.Thread(target=loop, name="sem-index", daemon=True).start()


def post_parts(p):
    """A post as its parts, each compared with a search on its own: a short search meets a short text."""
    parts = [p.get("title", ""), p.get("when", "")]
    for k in ("tags", "need"):
        v = p.get(k)
        if isinstance(v, list) and v:
            parts.append(", ".join(str(x) for x in v))
    for st in p.get("steps") or []:
        if isinstance(st, (list, tuple)):
            parts.append(". ".join(str(x) for x in st[1:3] if x))
    for k in ("body", "fix"):
        if isinstance(p.get(k), str):
            parts += [x for x in p[k].split("\n") if len(x.strip()) > 3][:6]
    return [x.strip()[:400] for x in parts if str(x).strip()][:24]


def _visible(m, uid):
    return {p.get("id") for p in store.view(m, uid).get("extra", [])}


def _rank(vec, ok, skip=(), n=8, floor=0.0):
    with _lock:
        ids, mat = _ix["ids"], _ix["v"]
    if mat is None or vec is None:
        return []
    s = mat @ vec
    order = s.argsort()[::-1]
    out = []
    for i in order:
        pid = ids[i]
        if pid in ok and pid not in skip and s[i] >= floor:
            out.append([pid, round(float(s[i]), 3)])
            if len(out) >= n:
                break
    return out


def _user(req):
    from .main import require_user
    uid = require_user(req)
    return uid, db.load_master()


@router.get("/api/sem/status")
def status(req: Request):
    _user(req)
    return {"ok": True, "on": sem.enabled() and sem.status().startswith("ready"), "model": sem.NAME, "n": len(_ix["ids"])}


@router.get("/api/sem/search")
def search(req: Request, q: str = ""):
    uid, m = _user(req)
    q = q.strip()[:200]
    if len(q) < 2:
        return {"ok": True, "res": []}
    # words first (semlex.py): a post that has the word, or the same word in the other language, is always found
    seen = [p for p in store.view(m, uid).get("extra", []) if isinstance(p, dict) and not p.get("del")]
    ok = {p.get("id") for p in seen}
    lex = semlex.score(q, seen)
    sem_s = {}
    if sem.enabled():
        v = sem.embed([q])
        if v is not None:
            floor = sem.RELATED - 0.05
            sem_s = dict(_rank(v[0], ok, n=12, floor=floor))
            # by parts: each post scores as its closest part (title, a step...), so "ip" meets the step that says IP
            with _lock:
                cs = {k: c for k, c in _ix["c"].items() if k in ok and len(c)}
            for pid, c in cs.items():
                x = float((c @ v[0]).max())
                if x >= floor + 0.05 and x > sem_s.get(pid, 0.0):
                    sem_s[pid] = round(x, 3)
            if sem_s:
                top = max(sem_s.values())
                # only what is near the best by meaning: a search with no real match returns little, not 12 random posts
                sem_s = {k: x for k, x in sem_s.items() if x >= top - 0.12}
    # what people opened after this same search before: the team teaches the search its own words
    # (a bare short term like "bsod" that no post says can not be found by meaning alone; after one person opens the
    # right guide from it, the next one finds it)
    # a pick counts the people who chose the post, not the clicks;
    # an older count stays as it was
    picks = {k: (len(n) if isinstance(n, list) else int(n or 0)) for k, n in (_picks().get(semlex.norm(q)) or {}).items() if k in ok}
    for pid, n in picks.items():
        lex[pid] = max(lex.get(pid, 0.0), min(1.0, 0.5 + 0.25 * n))
    both = {pid: round(sem_s.get(pid, 0.0) + 0.35 * lex.get(pid, 0.0) + (0.2 if pid in lex and pid not in sem_s else 0.0), 3)
            for pid in set(lex) | set(sem_s)}
    res = sorted(([pid, sc] for pid, sc in both.items()), key=lambda r: -r[1])[:8]
    return {"ok": True, "res": res, "words": sorted(lex, key=lambda k: -lex[k])[:8]}


_pv = {}  # the vectors of the places' texts, by text: the same few hundred texts come back with every search


def _place_vecs(texts):
    new = [x for x in dict.fromkeys(texts) if x not in _pv]
    if new:
        v = sem.embed(new)
        if v is None:
            return None
        if len(_pv) + len(new) > 4000:  # a bound: the texts come from the page, so a stranger list can not fill the memory
            _pv.clear()
        _pv.update(zip(new, v))
    return [_pv.get(x) for x in texts]


@router.post("/api/sem/places")
def places(req: Request, body: dict = Body(...)):
    """The global search: the pages and settings the person can open, found by words and by meaning.
    The page sends its own list ([id, the words shown]), since only it knows what this person sees there; the answer
    is the ids, best first. Posts are found by /api/sem/search, as before."""
    from .main import check_csrf
    check_csrf(req)
    _user(req)
    q = str(body.get("q") or "").strip()[:200]
    raw = body.get("places")
    if len(q) < 2 or not isinstance(raw, list):
        return {"ok": True, "res": []}
    items = []
    for x in raw[:150]:
        if isinstance(x, list) and len(x) == 2 and isinstance(x[0], str) and isinstance(x[1], str) and x[0] and x[1].strip():
            items.append((x[0][:60], x[1].strip()[:300]))
    if not items:
        return {"ok": True, "res": []}
    # the first line is the title: it counts more, as a post's title does
    lex = semlex.score(q, [{"id": i, "title": t.split("\n")[0], "body": t} for i, t in items])
    got = {}
    if sem.enabled():
        qv = sem.embed([q])
        vs = _place_vecs([t for _, t in items]) if qv is not None else None
        if vs is not None:
            floor = sem.RELATED - 0.05
            s = {i: float(v @ qv[0]) for (i, _), v in zip(items, vs) if v is not None}
            s = {i: x for i, x in s.items() if x >= floor}
            if s:
                top = max(s.values())
                got = {i: x for i, x in s.items() if x >= top - 0.12}
    both = {i: round(got.get(i, 0.0) + 0.35 * lex.get(i, 0.0) + (0.2 if i in lex and i not in got else 0.0), 3)
            for i in set(lex) | set(got)}
    return {"ok": True, "res": sorted(([i, x] for i, x in both.items()), key=lambda r: -r[1])[:10]}


def _picks():
    try:
        return json.loads(db.get_meta("sem_picks", "{}") or "{}")
    except Exception:
        return {}


@router.post("/api/sem/picked")
def picked(req: Request, body: dict = Body(...)):
    """A post opened from the results of a search: remembered for that search (at most 2,000 searches, the newest)."""
    from .main import check_csrf
    check_csrf(req)
    uid, m = _user(req)
    q = semlex.norm(str(body.get("q") or ""))[:80]
    pid = str(body.get("pid") or "")
    if len(q) < 2 or not pid or pid not in _visible(m, uid):
        return {"ok": True}
    with db.tx() as c:
        cur = _picks()
        row = cur.pop(q, {})
        who = row.get(pid)
        who = who if isinstance(who, list) else []
        if uid not in who:
            who = (who + [uid])[-50:]
        row[pid] = who
        cur[q] = row
        while len(cur) > 2000:
            cur.pop(next(iter(cur)))
        db.set_meta(c, "sem_picks", json.dumps(cur, ensure_ascii=False))
    return {"ok": True}


@router.post("/api/sem/similar")
def similar(req: Request, body: dict = Body(...)):
    from .main import check_csrf
    check_csrf(req)
    uid, m = _user(req)
    title = str(body.get("title") or "")[:300]
    text = (title + "\n" + str(body.get("body") or "")[:1500]).strip()
    if len(title.strip()) < 4 or not sem.enabled():
        return {"ok": True, "res": [], "cat": None}
    named = _cat_by_name(m, title, text)
    v = sem.embed([text])
    if v is None:
        return {"ok": True, "res": [], "cat": None}
    skip = {str(body.get("id") or "")}
    ok = _visible(m, uid)
    near = _rank(v[0], ok, skip=skip, n=12, floor=0.3)
    # the posts that may already say it: a short
    # title is far from a whole post, so each post also counts by its closest part (its title, a step), as the search
    # does, and a post whose title has the words of this title counts too
    best = {pid: s for pid, s in near}
    with _lock:
        cs = {k: c for k, c in _ix["c"].items() if k in ok and k not in skip and len(c)}
    for pid, c in cs.items():
        x = float((c @ v[0]).max())
        if x > best.get(pid, 0.0):
            best[pid] = round(x, 3)
    seen = [p for p in store.view(m, uid).get("extra", []) if isinstance(p, dict) and not p.get("del") and p.get("id") not in skip]
    words = _title_words(title, seen)
    both = {pid: max(best.get(pid, 0.0), sem.SIMILAR if pid in words else 0.0) for pid in set(best) | set(words)}
    res = sorted(([pid, round(x, 3)] for pid, x in both.items() if x >= sem.SIMILAR), key=lambda r: -r[1])[:5]
    # the category: first a category whose
    # own name is in the text ("מדפסת" for Printers); otherwise the one most of the posts that are really close to it
    # are in (by meaning, as Discourse suggests one), and only when they agree; otherwise none
    pcat, votes = m.get("pcat") or {}, {}
    for pid, s in near[:8]:
        c = pcat.get(pid)
        if c and s >= sem.SIMILAR:
            votes[c] = votes.get(c, 0) + s
    top = sorted(votes.values(), reverse=True)
    cat = named or (max(votes, key=votes.get) if top and top[0] >= 1.2 and (len(top) == 1 or top[0] >= 2 * top[1]) else None)
    return {"ok": True, "res": res, "cat": cat}


# small words that say nothing about the subject, left out when a title is matched by its words
_STOP = {"איך", "מה", "למה", "מתי", "איפה", "אין", "יש", "של", "את", "עם", "על", "לא", "כל", "זה", "זו", "גם", "אחרי", "לפני",
         "משהו", "אחר", "אחרת", "צריך", "אפשר", "רוצה", "עובד", "עובדת", "עובדים", "בעיה", "תקלה", "שאלה",
         "how", "what", "why", "when", "the", "and", "not", "does", "doesn't", "with", "for", "can", "cannot"}


def _title_words(title, posts):
    """The posts whose title has at least half of the words that carry this title's subject ("מדפסת לא עובדת" -> a
    post titled "מדפסת משותפת נעלמת"), each word as it starts, after Hebrew prefix letters."""
    stop = {semlex.norm(x) for x in _STOP}
    # a prefix letter on a longer word comes off ("למדפסת" -> "מדפסת"); the post's title may have its own
    ws = [w[1:] if len(w) > 4 and w[0] in "ובהלמשכ" else w for w in _stems(title) if w not in stop]
    ws += [w for w in semlex.norm(title).split() if len(w) == 2 and w.isascii() and w.isalnum()]  # IP, AD, PC
    if not ws:
        return set()
    rx = [semlex._pattern(w) for w in dict.fromkeys(ws)]
    out = set()
    for p in posts:
        t = semlex.norm(p.get("title", ""))
        if sum(1 for r in rx if r.search(t)) * 2 >= len(rx):
            out.add(p.get("id"))
    return out


def _stems(name):
    """The words of a category's name as they start in a text: "מדפסות" -> "מדפס", "ואלחוט" -> "אלחוט", "Printers" -> "printer"."""
    out = []
    for w in semlex.norm(name).replace(",", " ").split():
        if w in ("ו", "and", "&", "of", "the"):
            continue
        if len(w) > 3 and w[0] == "ו" and semlex._HEB.match(w):
            w = w[1:]
        for suf in ("ות", "ים", "s"):
            if len(w) > len(suf) + 2 and w.endswith(suf):
                w = w[: -len(suf)]
                break
        if len(w) >= 3:
            out.append(w)
    return out


def _cat_by_name(m, title, text):
    """The category whose name is in the title (counted twice) or the text, when exactly one leads."""
    score = {}
    for c in m.get("cats") or []:
        names = (c.get("name") or {}).values() if isinstance(c.get("name"), dict) else [str(c.get("name") or "")]
        stems = [x for n in names for x in _stems(str(n))]
        if not stems or not c.get("id"):
            continue
        n = sum(2 for x in stems if semlex._pattern(x).search(semlex.norm(title))) + sum(1 for x in stems if semlex._pattern(x).search(semlex.norm(text)))
        if n:
            score[c["id"]] = n
    if not score:
        return None
    best = sorted(score.items(), key=lambda kv: -kv[1])
    return best[0][0] if len(best) == 1 or best[0][1] > best[1][1] else None


@router.get("/api/sem/related/{pid}")
def related(req: Request, pid: str):
    uid, m = _user(req)
    with _lock:
        ids, mat = _ix["ids"], _ix["v"]
    if mat is None or pid not in ids:
        return {"ok": True, "res": []}
    ok = _visible(m, uid)
    if pid not in ok:
        return {"ok": True, "res": []}  # a post this person may not read: not even its neighbors
    return {"ok": True, "res": _rank(mat[ids.index(pid)], ok, skip={pid}, n=5, floor=sem.RELATED)}


@router.get("/api/sem/gaps")
def gaps(req: Request):
    """The searches that found nothing, grouped by meaning: one row per need, with how many asked."""
    uid, m = _user(req)
    if not store.sees_gaps(m, uid):  # the same people who receive the list in the view
        raise HTTPException(403, "perm")
    miss = [str(x).strip() for x in (m.get("misses") or []) if str(x).strip()][-400:]
    if not miss or not sem.enabled():
        return {"ok": True, "groups": []}
    import numpy as np
    count = {}
    for x in miss:
        count[x] = count.get(x, 0) + 1
    uniq = sorted(count, key=lambda x: -count[x])
    v = sem.embed(uniq)
    if v is None:
        return {"ok": True, "groups": []}
    sims = v @ v.T
    used, groups = set(), []
    cut = sem.SIMILAR + 0.05
    for i, q in enumerate(uniq):
        if i in used:
            continue
        members = [j for j in range(len(uniq)) if j not in used and sims[i, j] >= cut]
        used.update(members)
        g = [uniq[j] for j in members]
        centre = v[members].mean(0)
        centre /= max(float(np.linalg.norm(centre)), 1e-9)
        near = _rank(centre, _visible(m, uid), n=1, floor=sem.SIMILAR)
        groups.append({"q": q, "all": g, "n": sum(count[x] for x in g), "near": near[0] if near else None})
    groups.sort(key=lambda g: -g["n"])
    return {"ok": True, "groups": groups[:60]}
