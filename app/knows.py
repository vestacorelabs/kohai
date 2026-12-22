"""Who knows a topic best (rules and a small model that learns as it goes).

Light on purpose: plain Python, no libraries, a few milliseconds even for a large organization, and computed
again only when the data changes (at most once a minute).

1. Evidence. For every person and every topic (a tag, or a category as "cat:<id>") the server counts what the
   person did there: guides written, issues fixed, answers accepted, other answers, comments, votes and saves
   their posts got, and practice sets passed in the category. Older work counts less (half after a year).
2. Weights. The score is the evidence times a weight for each kind. The weights start from fixed values
   (a fixed issue counts more than a comment), and a small logistic model moves them: every accepted answer
   and every fixed issue is an example of who turned out to know the topic, against the others who were
   active on it at the time. The model is pulled back to the starting values, so a few examples
   cannot turn it upside down.
3. The page gets, for each topic, the top people with the reasons, so the answer can always be explained.
"""
import math
import threading
import time

from . import db

KINDS = ("guides", "fixes", "accepted", "answers", "comments", "votes", "saves", "drills")
PRIOR = (3.0, 4.0, 4.0, 1.0, 0.4, 0.6, 0.3, 2.0)
HALF_LIFE_DAYS = 365
LR, L2, EPOCHS = 0.05, 0.5, 30
TOP = 3

_lock = threading.Lock()
_cache = {"v": None, "t": 0.0, "out": None}
_per_user = {"v": None, "out": {}}


def _age_factor(d, now):
    """'28.11.2026' -> 1.0 for today, 0.5 a year ago."""
    try:
        dd, mm, yy = (int(x) for x in str(d).split(".")[:3])
        ts = time.mktime((yy, mm, dd, 12, 0, 0, 0, 0, -1))
    except (ValueError, TypeError, OverflowError):
        return 1.0
    days = max(0.0, (now - ts) / 86400)
    return 0.5 ** (days / HALF_LIFE_DAYS)


def _topics(m, post):
    tags = post.get("tags") if isinstance(post.get("tags"), list) else []
    out = [str(x) for x in tags if isinstance(x, str) and x.strip()][:12]
    cat = (m.get("pcat") or {}).get(post.get("id")) or post.get("cat")
    if cat:
        out.append("cat:" + str(cat))
    return out


def evidence(m, now=None):
    """{topic: {person: [8 numbers]}} and the training examples [(topic, winner, others)]."""
    now = now or time.time()
    ev = {}
    examples = []

    def add(topic, who, k, amount):
        if not who or amount <= 0:
            return
        row = ev.setdefault(topic, {}).setdefault(who, [0.0] * len(KINDS))
        row[k] += amount

    posts = [p for p in m.get("extra") or [] if isinstance(p, dict) and not p.get("anon")]
    by_id = {p.get("id"): p for p in posts}
    for p in posts:
        f = _age_factor(p.get("d"), now)
        topics = _topics(m, p)
        who = p.get("by")
        for tp in topics:
            if p.get("type") == "guide":
                add(tp, who, 0, f)
            try:
                add(tp, who, 5, math.log1p(max(0, int(p.get("votes") or 0))) * f)
                add(tp, who, 6, math.log1p(max(0, int(p.get("saved") or 0))) * f)
            except (TypeError, ValueError):
                pass
        if p.get("type") == "issue" and p.get("fixed"):
            fixer = p.get("fixedBy") or who
            for tp in topics:
                add(tp, fixer, 1, _age_factor(p.get("fixedAt") or p.get("d"), now))
            others = {c[0] for c in (m.get("comments") or {}).get(p.get("id")) or [] if isinstance(c, list) and c}
            for tp in topics:
                examples.append((tp, fixer, others - {fixer}))
    accept = m.get("accept") or {}
    for pid, lst in (m.get("answers") or {}).items():
        p = by_id.get(pid)
        if not p or not isinstance(lst, list):
            continue
        topics = _topics(m, p)
        acc = accept.get(pid)
        winner, others = None, set()
        for a in lst:
            if not isinstance(a, dict) or a.get("anon"):
                continue
            f = _age_factor(a.get("d"), now)
            who = a.get("by")
            for tp in topics:
                if a.get("id") == acc:
                    add(tp, who, 2, f)
                else:
                    add(tp, who, 3, f)
                try:
                    add(tp, who, 5, math.log1p(max(0, int(a.get("votes") or 0))) * f * 0.5)
                except (TypeError, ValueError):
                    pass
            if a.get("id") == acc:
                winner = who
            else:
                others.add(who)
        if winner:
            for tp in topics:
                examples.append((tp, winner, others - {winner}))
    for pid, lst in (m.get("comments") or {}).items():
        p = by_id.get(pid)
        if not p or not isinstance(lst, list):
            continue
        for c in lst:
            if isinstance(c, list) and c:
                for tp in _topics(m, p):
                    add(tp, c[0], 4, 1.0)
    # practice passed in a category
    names = {u.get("id"): u.get("display") for u in m.get("users") or [] if isinstance(u, dict)}
    cat_of = {d.get("id"): d.get("cat") for d in m.get("drills") or [] if isinstance(d, dict)}
    for uid, rec in (m.get("drillres") or {}).items():
        for did, r in (rec or {}).items() if isinstance(rec, dict) else []:
            if isinstance(r, dict) and r.get("pass") and cat_of.get(did):
                add("cat:" + cat_of[did], names.get(uid), 7, _age_factor(time.strftime("%d.%m.%Y", time.localtime(r.get("at") or now)), now))
    return ev, examples


def _dot(w, x):
    return sum(a * b for a, b in zip(w, x))


def learn(ev, examples):
    """Weights near PRIOR, moved by who turned out to know (a logistic model over the evidence).
    Each example's own contribution is taken out of the winner's evidence first, so it does not predict itself."""
    w = list(PRIOR)
    rows = []
    for tp, winner, others in examples:
        people = ev.get(tp) or {}
        if winner not in people:
            continue
        x = list(people[winner])
        x[1] = max(0.0, x[1] - 1)
        x[2] = max(0.0, x[2] - 1)
        rows.append((x, 1.0))
        for o in others:
            if o in people:
                rows.append((list(people[o]), 0.0))
    if not rows:
        return w, 0
    scale = [max(1.0, max(r[0][k] for r in rows)) for k in range(len(KINDS))]
    for _ in range(EPOCHS):
        for x, y in rows:
            xs = [x[k] / scale[k] for k in range(len(KINDS))]
            z = _dot(w, xs) - 2.0
            p = 1 / (1 + math.exp(-max(-30.0, min(30.0, z))))
            for k in range(len(KINDS)):
                grad = (p - y) * xs[k] + L2 * (w[k] - PRIOR[k]) / max(1, len(rows))
                w[k] = max(0.0, w[k] - LR * grad)
    return [round(v, 3) for v in w], len(rows)


def ranking(m=None):
    """{topics: {topic: [{who, s, why}]}, w: weights, n: examples}. Cached by data version."""
    v = db.version()
    now = time.monotonic()
    with _lock:
        if _cache["out"] is not None and (_cache["v"] == v or now - _cache["t"] < 60):
            return _cache["out"]
    m = m or db.master_ro()
    ev, examples = evidence(m)
    w, n = learn(ev, examples)
    topics = {}
    for tp, people in ev.items():
        scored = sorted(((round(_dot(w, x), 2), who, x) for who, x in people.items()), key=lambda r: -r[0])
        topics[tp] = [{"who": who, "s": s, "why": {KINDS[k]: round(x[k], 2) for k in range(len(KINDS)) if x[k] > 0}}
                      for s, who, x in scored[:TOP] if s > 0]
    out = {"topics": topics, "w": dict(zip(KINDS, w)), "n": n}
    with _lock:
        _cache.update(v=v, t=now, out=out)
    return out


def visible_part(m, uid):
    """The part of the data this person may read: posts of other units, pending posts and their answers and
    comments are left out, so the ranking cannot show their tags, categories or writers."""
    from . import store
    u = store.users(m).get(uid)
    if not u:
        return {"users": m.get("users") or []}
    posts = [p for p in m.get("extra") or [] if isinstance(p, dict) and store.can_see(m, u, p)]
    ids = {p.get("id") for p in posts}
    keep = lambda d: {pid: v for pid, v in (d or {}).items() if pid in ids}
    return {"extra": posts, "answers": keep(m.get("answers")), "comments": keep(m.get("comments")),
            "accept": keep(m.get("accept")), "pcat": keep(m.get("pcat")), "users": m.get("users") or [],
            "drills": m.get("drills") or [], "drillres": m.get("drillres") or {}}


def ranking_for(uid):
    """The ranking built from what this person may read. Kept per person until the data changes."""
    v = db.version()
    with _lock:
        if _per_user["v"] != v:
            _per_user.update(v=v, out={})
        hit = _per_user["out"].get(uid)
    if hit is not None:
        return hit
    m = visible_part(db.master_ro(), uid)
    ev, examples = evidence(m)
    w, n = learn(ev, examples)
    topics = {}
    for tp, people in ev.items():
        scored = sorted(((round(_dot(w, x), 2), who, x) for who, x in people.items()), key=lambda r: -r[0])
        topics[tp] = [{"who": who, "s": s, "why": {KINDS[k]: round(x[k], 2) for k in range(len(KINDS)) if x[k] > 0}}
                      for s, who, x in scored[:TOP] if s > 0]
    out = {"topics": topics, "w": dict(zip(KINDS, w)), "n": n}
    with _lock:
        if _per_user["v"] == v and len(_per_user["out"]) < 2000:
            _per_user["out"][uid] = out
    return out
