"""Names on a public network, enforced by the server (Until part fourteen the page applied a member's name choice (full / first name and initial / no name) and "post
without a name", while /api/state sent every full name and every post's real writer to every member. Here the
server sends a member only what the writer chose to show.

How it works, and why this way:
- Posts, answers, comments, follows and the inbox are keyed by a person's display name, in the page and in the app.
  A member who does not show the full name is sent under a key, "@" + the record id, with the name to show next to
  it ("shown": "Dana L.", or "" for no name). Two people shown as "Dana L." stay two people.
- A post without a name is sent as written by "~" + its own id, with no byId, job title or company: nothing ties
  two such posts to each other or to a person, and an editor can still leave its writer a note (the inbox key).
- Administrators and people who manage accounts get the real names: they answer for the network.
- A person always gets their own name and their own posts as they are.
- A save comes back with the keys in it. unmask() puts the real names back into the copy the save started from
  and into the new one, so the checks and the merge work on real data and a key never reaches the stored data.
"""
import copy

from . import db

# the page's PRIVDEF, with the default it sets for the name (template.html, "defaults that share less")
PRIVDEF = {"photo": 1, "name": "initial", "company": 1, "role": 1, "field": 1, "profile": "all", "follow": 1,
           "experts": 1, "activity": 1}
KEY, ANON = "@", "~"
POST_FIELDS = ("by", "byId", "role", "company")


def priv(u):
    p = (u or {}).get("priv")
    return dict(PRIVDEF, **{k: v for k, v in p.items() if k in PRIVDEF}) if isinstance(p, dict) else dict(PRIVDEF)


def short_name(name):
    """First name and the first letter of the second word: the page's shortName()."""
    w = str(name or "").split()
    if len(w) > 1:
        return w[0] + " " + w[1][:1] + "."
    return w[0] if w else ""


def key_of(u):
    """The name other members get in place of the display name."""
    return (u.get("display") or "") if priv(u)["name"] == "full" else KEY + str(u.get("id", ""))


def shown_of(u):
    """What other members read: the full name, the short one, or "" (the page writes "anonymous")."""
    n = priv(u)["name"]
    return (u.get("display") or "") if n == "full" else short_name(u.get("display")) if n == "initial" else ""


def is_key(s):
    return isinstance(s, str) and s[:1] in (KEY, ANON)


def mask_user(q, x):
    """q: the record strangers get, x: the stored one. Returns q with the name choice applied."""
    pv = priv(x)
    q = dict(q, priv={k: pv[k] for k in PRIVDEF})
    if pv["name"] != "full":
        q["display"] = key_of(x)
        q["shown"] = shown_of(x)
    for f in ("role", "company", "field"):
        if not pv[f] and f in q:
            q[f] = ""
    return q


class Names:
    """The people of one version of the data, by id and by name."""

    def __init__(self, m):
        self.by_id = {u.get("id"): u for u in m.get("users", [])}
        self.by_name = {}
        for u in m.get("users", []):
            self.by_name.setdefault((u.get("display") or "").strip(), u)

    def writer(self, rec, name=None):
        u = self.by_id.get(rec.get("byId")) if isinstance(rec, dict) and rec.get("byId") else None
        return u or self.by_name.get(str((rec.get("by") if isinstance(rec, dict) else name) or "").strip())

    def key(self, name, uid=None):
        u = self.by_id.get(uid) if uid else None
        u = u or self.by_name.get(str(name or "").strip())
        return key_of(u) if u else name

    def real(self, s):
        """The stored name behind a key; anything else as it is."""
        if isinstance(s, str) and s[:1] == KEY and s[1:] in self.by_id:
            return self.by_id[s[1:]].get("display") or s
        return s


def names(m):
    cache = db._ro["personal"]
    if m is db._ro["m"]:
        if "_names" not in cache:
            cache["_names"] = Names(m)
        return cache["_names"]
    return Names(m)


def mask_post(p, nm):
    if p.get("anon"):
        q = dict(p, by=ANON + str(p.get("id", "")), role="", company="")
        q.pop("byId", None)
        return q
    u = nm.writer(p)
    if not u:
        return p
    pv = priv(u)
    ch = {}
    if pv["name"] != "full":
        ch["by"] = key_of(u)
    for f in ("role", "company"):
        if not pv[f] and p.get(f):
            ch[f] = ""
    return dict(p, **ch) if ch else p


def mask_answer(a, nm):
    if not isinstance(a, dict):
        return a
    if a.get("anon"):
        q = dict(a, by=ANON + str(a.get("id", "")))
        q.pop("byId", None)
        return q
    u = nm.writer(a)
    return dict(a, by=key_of(u)) if u and priv(u)["name"] != "full" else a


def mask_comment(c, nm):
    if not isinstance(c, list) or not c:
        return c
    k = nm.key(c[0], c[2] if len(c) > 2 else None)
    return c if k == c[0] else [k] + list(c[1:])


def masked(m, sposts, sanswers):
    """Posts, answers and comments as a member gets them, built once per version and shared by every member's view."""
    cache = db._ro["personal"]
    shared = m is db._ro["m"]
    if shared and "_masked" in cache:
        return cache["_masked"]
    nm = names(m)
    out = ({pid: mask_post(p, nm) for pid, p in sposts.items()},
           {pid: [mask_answer(a, nm) for a in lst] for pid, lst in sanswers.items()},
           {pid: [mask_comment(c, nm) for c in (lst or [])] for pid, lst in (m.get("comments") or {}).items()
            if isinstance(lst, list)})
    if shared:
        cache["_masked"] = out
    return out


def note_name(u, anon=False):
    """The name a notification or an email carries on a public network; "" reads as "anonymous"."""
    return "" if anon else shown_of(u or {})


# ---------------------------------------------------------------- a save: the real names back


def _own(rec, uid):
    return isinstance(rec, dict) and rec.get("byId") == uid


def _unmask_view(m, uid, d, nm):
    """A copy of a member's view with the stored names in place of the keys. Only the parts that hold names are new."""
    d = dict(d)
    posts = {p.get("id"): p for p in m.get("extra", []) if isinstance(p, dict)}
    if isinstance(d.get("extra"), list):
        out = []
        for rec in d["extra"]:
            cur = posts.get(rec.get("id")) if isinstance(rec, dict) else None
            if cur is not None and not _own(cur, uid):
                rec = dict(rec)
                for f in POST_FIELDS:  # set by the server when the post was written; nobody else changes them
                    if f in cur:
                        rec[f] = cur[f]
                    else:
                        rec.pop(f, None)
            out.append(rec)
        d["extra"] = out
    if isinstance(d.get("answers"), dict):
        res = {}
        for pid, lst in d["answers"].items():
            cur = {a.get("id"): a for a in (m.get("answers") or {}).get(pid, []) if isinstance(a, dict)}
            new = []
            for a in lst if isinstance(lst, list) else []:
                c = cur.get(a.get("id")) if isinstance(a, dict) else None
                if c is not None and not _own(c, uid):
                    a = dict(a)
                    for f in ("by", "byId"):
                        if f in c:
                            a[f] = c[f]
                        else:
                            a.pop(f, None)
                new.append(a)
            res[pid] = new if isinstance(lst, list) else lst
        d["answers"] = res
    if isinstance(d.get("comments"), dict):
        res = {}
        for pid, lst in d["comments"].items():
            cur = [c for c in (m.get("comments") or {}).get(pid, []) if isinstance(c, list) and len(c) > 1]
            new = []
            for c in lst if isinstance(lst, list) else []:
                if isinstance(c, list) and c and is_key(c[0]):
                    same = next((x for x in cur if x[1:] == c[1:]), None)
                    c = [same[0] if same else nm.real(c[0])] + list(c[1:])
                new.append(c)
            res[pid] = new if isinstance(lst, list) else lst
        d["comments"] = res
    if isinstance(d.get("trash"), dict):
        cur = m.get("trash") or {}
        d["trash"] = {pid: (dict(t, by=cur[pid].get("by")) if isinstance(t, dict) and is_key(t.get("by")) and
                            isinstance(cur.get(pid), dict) else t) for pid, t in d["trash"].items()}
    if isinstance(d.get("reviews"), list):
        cur = {r.get("id"): r for r in m.get("reviews", []) if isinstance(r, dict)}
        d["reviews"] = [dict(r, **{"from": cur[r["id"]].get("from")}) if isinstance(r, dict) and is_key(r.get("from"))
                        and r.get("id") in cur else r for r in d["reviews"]]
    if isinstance(d.get("inbox"), dict):
        res = {}
        for k, lst in d["inbox"].items():
            if isinstance(k, str) and k[:1] == ANON:
                p = posts.get(k[1:])
                k = p.get("by") if p else k
            else:
                k = nm.real(k)
            res[k] = [dict(it, by=nm.real(it["by"])) if isinstance(it, dict) and is_key(it.get("by")) else it
                      for it in lst] if isinstance(lst, list) else lst
        d["inbox"] = res
    if isinstance(d.get("follows"), dict):
        d["follows"] = {nm.real(k): v for k, v in d["follows"].items()}
    return d


def unmask(m, uid, base, new):
    """The two sides of a member's save with the stored names. `base` is the server's own copy and is not changed."""
    nm = names(m)
    return _unmask_view(m, uid, base, nm), _unmask_view(m, uid, copy.copy(new), nm)
