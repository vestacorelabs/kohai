"""The organization data, what each user may see, and what each user may change.

The browser works on one data object (the same shape the demo used). When it
saves, it sends the whole object back together with the version it started
from. The server compares the two, so it knows exactly what this user changed,
checks every change against the user's roles and scope, and applies only those
changes on top of the current data. Changes made meanwhile by other people are
kept. If any change is not allowed, nothing is saved.
"""
import os
import copy
import json
import re
import time
from collections import OrderedDict

from . import auth, config, content, db, mail, media, notify, orgset, pubnames, pubnet, quiz, practice, semlex, validate

# Every write that reads the shared data, changes it and writes it back holds this lock from the read to the write.
# Without it two saves at the same moment both read the same data, and the second write dropped the first one's change
# while both got "ok". It is the lock of db.tx() as well, so no other write lands in between.
SAVE_LOCK = db._wlock

# Personal data: every user has their own copy. Totals for others are added on the server.
PERSONAL = {"votes": dict, "avotes": dict, "solved": dict, "marks": dict, "follows": dict, "recent": list}
# Fields of other people's records that only the people who manage them receive.
MANAGER_ONLY = {"mustChange", "blocked", "del", "link", "origin", "mfa", "pub"}
# Notifications other people may leave, and what they may contain.
INBOX_KEYS = {"at", "kind", "x", "reason", "note", "by"}
# Lists of records with an id.
RECORD_LISTS = {"units", "regions", "roles", "users", "extra", "cats", "reviews", "logos"}
POST_TYPES = {"guide", "question", "issue", "file"}
# Maps keyed by post id.
BY_POST = {"answers", "comments", "accept", "trash", "pcat", "over", "stepimg"}
# Maps keyed by user id.
BY_USER = {"onboard", "mentor", "pextra", "pnotes", "steps", "opened", "nread", "learn"}
# Kept by the server, changes from the browser are ignored.
SERVER_OWNED = {"seq", "v8", "v9", "v10", "v11", "quiz", "waiting", "status", "notes", "drills", "drillres", "learn",
                "dassign", "dreview", "packs"}
# Fields of a post or answer counted by the server from everybody's personal data.
COUNTED = {"extra": {"votes", "saved"}}

USER_SECRET = {"pw", "fails", "lockUntil"}
# Fields only the server sets on a record. A copy without them never removes them.
SERVER_FIELDS = {"byId"}
SELF_LOOK = {"lang", "theme", "mode", "toured", "fs", "density", "sp", "hc", "rm", "ul", "fr", "ff", "notif", "mailPref", "digest"}
SELF_LOCKED = {"id", "username", "units", "blocked", "origin", "link", "mustChange", "pw", "region_locked", "del", "job"}
# set only by the server: the confirmed email (public network), and the link between the two accounts
SERVER_SET = {"verified", "pub", "orglink", "terms"}
# what other people do not see of a public account: the personal email and phone
PUBLIC_HIDDEN = {"email", "phone", "orglink"}


# ---------------------------------------------------------------- helpers

class _Index:
    """Lookups built once per version of the shared data (people, roles, assignments, unit tree).
    For data being changed in a save, they are built fresh every time."""

    def __init__(self, m):
        self.users = {u["id"]: u for u in m.get("users", [])}
        self.parent = {x["id"]: x.get("parent") for x in m.get("units", [])}
        self.roles = {r["id"]: set(r.get("perms", [])) for r in m.get("roles", [])}
        self.by_user = {}
        self.sysadmins = set()
        for a in m.get("assign", []):
            self.by_user.setdefault(a.get("user"), []).append((self.roles.get(a.get("role"), set()), a.get("scope")))
            if a.get("role") == "sys_admin":
                self.sysadmins.add(a.get("user"))
        self.under = {}


def _ix(m):
    if m is db._ro["m"]:
        c = db._ro["personal"]
        if "_ix" not in c:
            c["_ix"] = _Index(m)
        return c["_ix"]
    return _Index(m)


def users(m):
    return _ix(m).users if m is db._ro["m"] else {u["id"]: u for u in m.get("users", [])}


def unit_parent(m):
    return {x["id"]: x.get("parent") for x in m.get("units", [])}


def is_under(m, unit, top, ix=None):
    ix = ix or _ix(m)
    key = (unit, top)
    if key in ix.under:
        return ix.under[key]
    par = ix.parent
    seen = set()
    u = unit
    res = False
    while u and u not in seen:
        if u == top:
            res = True
            break
        seen.add(u)
        u = par.get(u)
    ix.under[key] = res
    return res


def roles(m):
    return {r["id"]: set(r.get("perms", [])) for r in m.get("roles", [])}


def has(m, uid, perm, unit=None):
    """Does the user hold this permission, for this unit (or anywhere when unit is None)?"""
    ix = _ix(m)
    for perms, scope in ix.by_user.get(uid, ()):
        if perm not in perms:
            continue
        if scope == "org" or unit is None or is_under(m, unit, scope, ix):
            return True
    return False


def is_admin(m, uid):
    return has(m, uid, "admin")


def owner(m):
    """The primary admin: one person, who alone manages the other system admins.
    Set in org.owner; without it (or when that person is no longer an active admin), the first active system admin."""
    ix = _ix(m)
    us = ix.users
    ok = lambda x: x in ix.sysadmins and x in us and not us[x].get("blocked") and not us[x].get("del")
    o = (m.get("org") or {}).get("owner")
    if ok(o):
        return o
    for a in m.get("assign", []):
        if a.get("role") == "sys_admin" and ok(a.get("user")):
            return a.get("user")
    return None


def manages(m, uid, target):
    """May this user manage the target user (create, edit, block, reset)?"""
    ix = _ix(m)
    if target.get("id") in ix.sysadmins and target.get("id") != uid:
        return owner(m) == uid  # another system admin: only the primary admin manages them
    if is_admin(m, uid):
        return True
    if target.get("id") in ix.sysadmins:
        return False
    for perms, scope in ix.by_user.get(uid, ()):
        if "manage_users" not in perms:
            continue
        if scope == "org":
            return True
        if any(is_under(m, x, scope, ix) for x in target.get("units", [])):
            return True
    return False


def can_build_path(m, uid):
    """The onboarding path belongs to the whole organization: admins, and editors whose role covers all of it."""
    if is_admin(m, uid):
        return True
    rl = roles(m)
    return any(a.get("user") == uid and a.get("scope") == "org" and "edit_all" in rl.get(a.get("role"), set())
               for a in m.get("assign", []))


def post_by_id(m, pid):
    return next((p for p in m.get("extra", []) if p.get("id") == pid), None)


def wrote(u, rec):
    """Did this user write the record? By the user id the server stored, never by the shown name."""
    if not u or not isinstance(rec, dict):
        return False
    if rec.get("byId"):
        return rec["byId"] == u.get("id")
    return False


def comment_by(u, c):
    return isinstance(c, list) and len(c) >= 3 and c[2] == u.get("id")


def perms_at(m, uid, unit):
    """Every permission the user holds that covers this unit ('org' means the whole organization)."""
    rp = roles(m)
    out = set()
    for a in m.get("assign", []):
        if a.get("user") != uid:
            continue
        if a.get("scope") == "org" or (unit not in (None, "org") and is_under(m, unit, a.get("scope"))):
            out |= rp.get(a.get("role"), set())
    return out


def curates(m, uid, p):
    """Who approves a post that waits (org.review): an editor or admin over its unit, anyone of them for a post with no unit."""
    unit = (p or {}).get("unit") or None
    return is_admin(m, uid) or has(m, uid, "curate", unit) or has(m, uid, "edit_all", unit)


def review_needed(m, uid, p):
    """A new post waits for an editor when the organization (or network) asks for it and its writer is not one."""
    return bool((m.get("org") or {}).get("review")) and not curates(m, uid, p)


def can_see(m, u, p):
    """Same rule as the interface: unit posts reach the unit and the units under it."""
    if not u or not p:
        return False
    # a post that waits for approval is seen by its writer and by who approves it, nobody else (the mark
    # was the page's only, and every browser got the post)
    if p.get("pending") and not (wrote(u, p) or curates(m, u.get("id"), p)):
        return False
    if pubnet.is_public():
        # a public network: every post is public, for everyone signed in who is not blocked
        return bool(p.get("public")) and not u.get("blocked")
    if p.get("public"):
        return False  # an organization never holds public posts (they live on the public server)
    if not u.get("units"):
        return False
    if wrote(u, p):
        return True
    if (p.get("vis") or "org") == "org":
        return True
    # one index for this check (on data being saved it is built fresh, so it was built again for every unit pair)
    ix = _ix(m)
    if any(scope == "org" and "edit_all" in perms for perms, scope in ix.by_user.get(u["id"], ())):
        return True
    return any(is_under(m, x, t, ix) for x in u.get("units", []) for t in audience(p))


def audience(p):
    """The units a unit post is for: the chosen units, or the one unit of an older post."""
    if p.get("vis") == "units" and isinstance(p.get("units"), list):
        return [x for x in p["units"] if isinstance(x, str) and x]
    return [p.get("unit")] if p.get("unit") else []


def can_edit_post(m, u, p):
    if not p:
        return is_admin(m, u["id"])
    units = [p.get("unit")] + (audience(p) if p.get("vis") == "units" else [])
    return wrote(u, p) or any(has(m, u["id"], "edit_all", x) or has(m, u["id"], "curate", x) for x in units)


def related(m, uid, sub):
    """May this user see onboarding and other per-person data of `sub`?"""
    if sub == uid:
        return True
    if (m.get("mentor") or {}).get(sub) == uid:
        return True
    target = users(m).get(sub)
    return bool(target) and manages(m, uid, target)


def migrate(m):
    """Records written by name (the demo and content packs) get the id of the person who wrote them, and the proxy
    given at install reaches the settings. Returns True when something changed."""
    by_name = {}
    for u in m.get("users", []):
        by_name.setdefault((u.get("display") or "").strip(), u["id"])
    changed = False
    # the proxy given at install (--proxy) shows in the settings, where it can be changed
    # once per value: a valid address only, an address the admin cleared does not come back,
    # and "kohai proxy off" clears what the install had put there
    org_ = m.get("org")
    px = os.environ.get("KOHAI_PROXY_IPS", "").strip()
    if isinstance(org_, dict):
        was = org_.get("proxyFromInstall") or ""
        if px and px != was and orgset.parse_proxies(px):
            org_["proxyIps"], org_["proxyFromInstall"] = px, px
            changed = True
        elif not px and was:
            if (org_.get("proxyIps") or "") == was:
                org_["proxyIps"] = ""
            org_.pop("proxyFromInstall", None)
            changed = True
    for p in m.get("extra", []):
        if not p.get("byId") and p.get("by") in by_name:
            p["byId"] = by_name[p["by"]]
            changed = True
    for lst in (m.get("answers") or {}).values():
        for a in lst or []:
            if isinstance(a, dict) and not a.get("byId") and a.get("by") in by_name:
                a["byId"] = by_name[a["by"]]
                changed = True
    for lst in (m.get("comments") or {}).values():
        for c in lst or []:
            if isinstance(c, list) and len(c) == 2 and c[0] in by_name:
                c.append(by_name[c[0]])
                changed = True
    for t in (m.get("trash") or {}).values():
        if isinstance(t, dict) and not t.get("byId") and t.get("by") in by_name:
            t["byId"] = by_name[t["by"]]
            changed = True
    return changed


def rename(m, uid, old, new):
    """A person's shown name changed: every place that shows it follows."""
    if not old or old == new:
        return
    for p in m.get("extra", []):
        if p.get("byId") == uid:
            p["by"] = new
    for lst in (m.get("answers") or {}).values():
        for a in lst or []:
            if isinstance(a, dict) and a.get("byId") == uid:
                a["by"] = new
    for lst in (m.get("comments") or {}).values():
        for c in lst or []:
            if isinstance(c, list) and len(c) >= 3 and c[2] == uid:
                c[0] = new
    for t in (m.get("trash") or {}).values():
        if isinstance(t, dict) and t.get("byId") == uid:
            t["by"] = new
    inbox = m.get("inbox") or {}
    if old in inbox:
        inbox[new] = inbox.pop(old) + inbox.get(new, [])


# ---------------------------------------------------------------- the view

def vote(x):
    """One person's vote: -1, 0 or 1, whatever was stored."""
    try:
        return max(-1, min(1, int(x)))
    except (TypeError, ValueError):
        return 0


def count(x):
    try:
        return max(0, int(x or 0))
    except (TypeError, ValueError):
        return 0


VIEW_KEEP_WAITING = ("org", "units", "regions", "roles", "cats")
# The parts of the data a signed-in page reads. A new key reaches the page only once it is added here.
VIEW_KEYS = ("org", "users", "units", "regions", "roles", "cats", "logos", "extra", "reviews", "assign", "path", "paths",
             "drills", "drillres", "dassign", "dreview", "inbox", "seq", "v8", "v9", "v10", "v11", "pw10") \
    + tuple(sorted(BY_POST)) + tuple(sorted(BY_USER))


def _totals():
    """Everybody's votes and saves summed per post and per answer, once per version."""
    cache = db._ro["personal"]
    if "_totals" not in cache:
        pv, ps, av = {}, {}, {}
        for who, v in db.all_personal("votes").items():
            for pid, x in (v.items() if isinstance(v, dict) else []):
                pv[pid] = pv.get(pid, 0) + vote(x)
        for who, v in db.all_personal("solved").items():
            for pid, x in (v.items() if isinstance(v, dict) else []):
                if x:
                    ps[pid] = ps.get(pid, 0) + 1
        for who, v in db.all_personal("avotes").items():
            for aid, x in (v.items() if isinstance(v, dict) else []):
                av[aid] = av.get(aid, 0) + vote(x)
        cache["_totals"] = (pv, ps, av)
    return cache["_totals"]


_view_cache = OrderedDict()  # (version, user) -> view; views share unchanged parts with the cached data


_audit_seen = {}  # admin views: the newest log line they were built with


def view(m, uid):
    """The data this user's browser receives.

    Built from the shared read-only data without copying it whole: only the parts that differ per person
    are new objects. Cached per version and person, so 200 people polling cost one build each."""
    with db._lock:
        shared = m is db._ro["m"]
        key = (db._ro["v"], uid)
    if shared and key in _view_cache:
        _view_cache.move_to_end(key)
        d = _view_cache[key]
        # failed sign-ins and locks are written to the log without a new version of the data, so an admin's
        # cached view showed them only after the next change by someone
        if key in _audit_seen and _audit_seen[key] != db.audit_last_id():
            d = dict(d, audit=db.recent_audit(days=log_days(m.get("org", {}))))
            _view_cache[key] = d
            _audit_seen[key] = db.audit_last_id()
        return d
    d = _build_view(m, uid)
    if shared:
        if d.get("audit"):
            _audit_seen[key] = db.audit_last_id()
        _view_cache[key] = d
        while len(_view_cache) > 400:
            _audit_seen.pop(_view_cache.popitem(last=False)[0], None)
    return d


def delta(old, new):
    """What changed between two views of the same person, as small as possible.

    A top-level part that did not change is left out. A list of records with ids (posts, people) comes as
    {"$ids": order, "$upd": {id: record}} with only the records that changed; a map (comments, answers by post)
    comes as {"$sub": {key: value}, "$del": [keys]}. Equality is Python's own (fast, no JSON)."""
    out = {}
    for k, nv in new.items():
        ov = old.get(k, _MISSING)
        if ov is not _MISSING and ov == nv:
            continue
        if ov is not _MISSING and isinstance(nv, list) and isinstance(ov, list) and nv and \
                all(isinstance(x, dict) and "id" in x for x in nv) and all(isinstance(x, dict) and "id" in x for x in ov):
            om = {x["id"]: x for x in ov}
            upd = {x["id"]: x for x in nv if om.get(x["id"]) != x}
            out[k] = {"$ids": [x["id"] for x in nv], "$upd": upd}
        elif ov is not _MISSING and isinstance(nv, dict) and isinstance(ov, dict) and k not in ("org", "status"):
            sub = {x: y for x, y in nv.items() if ov.get(x, _MISSING) != y}
            out[k] = {"$sub": sub, "$del": [x for x in ov if x not in nv]}
        else:
            out[k] = nv
    return out, [k for k in old if k not in new]


_MISSING = object()


_built = {"posts": {}, "answers": {}, "users": {}}  # what the last version built, reused when its source is unchanged


def _public_users(m):
    """People as someone who does not manage them sees them, once per version."""
    cache = db._ro["personal"]
    if m is db._ro["m"] and "_pub" in cache:
        return cache["_pub"]
    prev = _built["users"]
    pub = []
    for x in m.get("users", []):
        old = prev.get(x.get("id"))
        pub.append(old[1] if old and old[0] is x else
                   {k: v for k, v in x.items() if k not in USER_SECRET and k not in MANAGER_ONLY})
    _built["users"] = {x.get("id"): (x, px) for x, px in zip(m.get("users", []), pub)}
    if m is db._ro["m"]:
        cache["_pub"] = pub
    return pub


def _shared_posts(m):
    """Posts and answers with everybody's votes added, built once per version and shared by all views."""
    cache = db._ro["personal"]
    if m is db._ro["m"] and "_posts" in cache:
        return cache["_posts"]
    pv, ps, av = _totals()
    prev_p, prev_a = _built["posts"], _built["answers"]
    posts = {}
    for p in m.get("extra", []):
        if "id" not in p:
            continue
        votes, saved = count(p.get("votes")) + pv.get(p["id"], 0), count(p.get("saved")) + ps.get(p["id"], 0)
        old = prev_p.get(p["id"])
        # same record and same totals as the version before: the same object, so old views cost nothing extra
        posts[p["id"]] = old[3] if old and old[0] is p and old[1] == votes and old[2] == saved \
            else dict(p, votes=votes, saved=saved)
        prev_p[p["id"]] = (p, votes, saved, posts[p["id"]])
    answers = {}
    for pid, lst in (m.get("answers") or {}).items():
        lst = lst or []
        tot = tuple(av.get(a.get("id"), 0) if isinstance(a, dict) else 0 for a in lst)
        old = prev_a.get(pid)
        answers[pid] = old[2] if old and old[0] is lst and old[1] == tot else \
            [dict(a, votes=count(a.get("votes")) + t) if isinstance(a, dict) else a for a, t in zip(lst, tot)]
        prev_a[pid] = (lst, tot, answers[pid])
    if len(prev_p) > 2 * len(posts) + 100:  # deleted posts
        _built["posts"] = {k: prev_p[k] for k in posts}
    if len(prev_a) > 2 * len(answers) + 100:
        _built["answers"] = {k: prev_a[k] for k in answers}
    if m is db._ro["m"]:
        cache["_posts"] = (posts, answers)
    return posts, answers


def names_masked(m, uid):
    """Does this person get people's names as each chose to show them? Members of a public network do; its
    administrators and the people who manage accounts get the stored names."""
    return pubnet.is_public() and not (is_admin(m, uid) or has(m, uid, "manage_users"))


def _build_view(m, uid):
    u = users(m).get(uid)
    if u and u.get("mustChange"):
        return waiting_view(m, u)
    # top level only, and only the parts the page reads; every part that changes below is replaced by a new object
    d = {k: m[k] for k in VIEW_KEYS if k in m}
    admin = is_admin(m, uid)
    public = _public_users(m)  # shared by every view of this version
    manager = bool(u) and (admin or has(m, uid, "manage_users"))
    ulist = []
    pub_kind = pubnet.is_public()
    for x, px in zip(m.get("users", []), public):
        if x.get("id") == uid or (manager and manages(m, uid, x)):
            ulist.append({k: v for k, v in x.items() if k not in USER_SECRET})
        elif pub_kind:
            # a public network: strangers see a person as their posts show them, and nothing to sign in with. The user
            # name came from the email's first part, so it was both a login and half an address
            q = {k: v for k, v in px.items() if k not in PUBLIC_HIDDEN and k not in SELF_LOOK}
            # the record id in place of the user name: the page and the save check need a name of the right form
            q.update(username=str(x.get("id", "")), units=[], region="")
            ulist.append(q if manager else pubnames.mask_user(q, x))
        else:
            ulist.append(px)
    d["users"] = ulist
    masked = pub_kind and not manager  # a member gets the names people chose to show (pubnames.py)
    if pub_kind and not manager:
        # who holds which permission is the admins' business; a member sees their own and who the admins and editors are
        # (the people search finds them by their role)
        d["assign"] = [a for a in m.get("assign", []) if a.get("user") == uid or a.get("role") in ("sys_admin", "editor")]
    org = dict(m.get("org") or {})
    org.pop("smtpPass", None)
    org.pop("graphSecret", None)
    if not admin:
        for k in [k for k in org if k.startswith("smtp") or k.startswith("graph") or k == "mailFrom"]:
            org.pop(k, None)
    if db.get_meta("smtp_pass_enc"):
        org["smtpPassSet"] = 1
    if admin and db.get_meta("graph_secret_enc"):
        org["graphSecretSet"] = 1
    if admin and db.get_meta("backup_pass_enc"):
        org["backupPassSet"] = 1
    d["org"] = org
    trash = m.get("trash") or {}
    visible = set()
    for p in m.get("extra", []):
        if not can_see(m, u, p):
            continue
        t = trash.get(p.get("id"))
        if t and not (can_edit_post(m, u, p) or wrote(u, t)):
            continue  # a deleted post stays with the people who can bring it back
        visible.add(p["id"])
    mine = db.load_personal(uid)
    for k, typ in PERSONAL.items():
        d[k] = mine.get(k, typ()) if isinstance(mine.get(k), typ) else typ()
    myv = d["votes"] if isinstance(d["votes"], dict) else {}
    mys = d["solved"] if isinstance(d["solved"], dict) else {}
    mya = d["avotes"] if isinstance(d["avotes"], dict) else {}
    sposts, sanswers = _shared_posts(m)
    real_answers = sanswers
    if masked:
        mposts, manswers, mcomments = pubnames.masked(m, sposts, sanswers)
        sposts = {pid: (p if p.get("byId") == uid else mposts[pid]) for pid, p in sposts.items()}
        sanswers = {pid: [a if isinstance(a, dict) and a.get("byId") == uid else b for a, b in zip(lst, manswers[pid])]
                    for pid, lst in real_answers.items()}
    extra = []
    for p in m.get("extra", []):
        pid = p.get("id")
        if pid not in visible:
            continue
        sp = sposts[pid]
        mv, ms = vote(myv.get(pid)), (1 if mys.get(pid) else 0)
        # the totals shown leave out this person's own vote and save (the page adds them itself)
        extra.append(sp if not (mv or ms) else dict(sp, votes=sp["votes"] - mv, saved=sp["saved"] - ms))
    d["extra"] = extra
    for k in BY_POST:
        if k in m:
            d[k] = {pid: v for pid, v in m[k].items() if pid in visible}
    if "answers" in d:
        d["answers"] = {pid: [a if not (isinstance(a, dict) and vote(mya.get(a.get("id")))) else
                              dict(a, votes=a["votes"] - vote(mya.get(a.get("id")))) for a in sanswers.get(pid, [])]
                        for pid in d["answers"]}
    d["reviews"] = [r for r in m.get("reviews", []) if r.get("post") in visible]
    me_name = u.get("display") if u else None
    inbox = m.get("inbox") or {}
    d["inbox"] = {me_name: inbox.get(me_name, [])} if me_name in inbox else {}
    if masked:
        nm = pubnames.names(m)
        if "comments" in d:
            d["comments"] = {pid: [c if isinstance(c, list) and len(c) > 2 and c[2] == uid else mc
                                   for c, mc in zip(lst, mcomments.get(pid, lst))] if isinstance(lst, list) else lst
                             for pid, lst in d["comments"].items()}
        if isinstance(d.get("trash"), dict):
            d["trash"] = {pid: (dict(t, by=nm.key(t.get("by"), t.get("byId"))) if isinstance(t, dict) and t.get("byId") != uid
                                else t) for pid, t in d["trash"].items()}
        # who reported a post is for the people who handle reports; a member sees their own name on their own
        d["reviews"] = [r if r.get("from") in (None, me_name) else dict(r, **{"from": nm.key(r.get("from"))})
                        for r in d["reviews"]]
        d["inbox"] = {k: [dict(it, by=nm.key(it["by"])) if isinstance(it, dict) and it.get("by") else it for it in lst]
                      for k, lst in d["inbox"].items()}
        if isinstance(d.get("follows"), dict):
            d["follows"] = {nm.key(k): v for k, v in d["follows"].items()}
    if isinstance(m.get("drillres"), dict):
        d["drillres"] = {sub: v for sub, v in m["drillres"].items() if related(m, uid, sub)}
    if u and u.get("units"):
        from . import assign
        d["dassign"] = assign.for_view(m, uid)
        d["dreview"] = assign.reviews_for_view(m, uid)
    if not (u and u.get("units")):
        for k in ("drills", "drillres", "paths", "dassign", "dreview"):
            d.pop(k, None)  # a public account sees nothing of the organization's learning material
    # onboarding and other per-person data: yourself, the people you mentor, the people you manage
    for k in BY_USER:
        if isinstance(m.get(k), dict):
            d[k] = {sub: v for sub, v in m[k].items() if related(m, uid, sub) or (k == "mentor" and v == uid)}
    d["audit"] = db.recent_audit(days=log_days(m.get("org", {}))) if u and admin else []
    # searches that found nothing go to the people who see the gaps screen
    d["misses"] = list(m.get("misses") or []) if u and sees_gaps(m, uid) else []
    d["quiz"] = quiz.for_client(uid) if not pub_kind else {}
    d["notes"] = notify.for_view(uid, m) if u else []
    if u and admin:
        d["status"] = {"backupAt": int(db.get_meta("last_backup", "0") or 0), "backupErr": db.get_meta("backup_error", "") or ""}
    return d


def sees_gaps(m, uid):
    """Who sees the searches that found nothing: the same people the page shows the gaps to."""
    return is_admin(m, uid) or any(has(m, uid, p) for p in ("curate", "edit_all", "manage_users"))


MISS_MAX = 120


def record_miss(m, uid, q):
    """A search that found nothing, kept by the server. Returns True when it was added.
    Nothing is added when the words appear in a post this person can see: the page would have found it."""
    u = users(m).get(uid)
    q = " ".join(str(q or "").split())
    if not u or not u.get("units") or len(q) < 3 or len(q) > MISS_MAX or not q.isprintable() \
            or validate.CODE.search(q):
        return False
    for p in m.get("extra", []):
        if can_see(m, u, p) and semlex.has_all(q, p):
            return False
    lst = [x for x in (m.get("misses") or []) if isinstance(x, str)]
    if q in lst:
        return False
    # typing on: the longer search replaces the shorter one it started with
    lst = [x for x in lst if not (q.startswith(x) or x.startswith(q))]
    lst.append(q)
    m["misses"] = lst[-1000:]
    return True


def log_days(org):
    """How long the log is kept: 12 months at the least (PCI DSS 10.5.1), 24 by default (privacy regulation 10(d))."""
    try:
        return max(365, int(org.get("logDays") or 730))
    except (TypeError, ValueError):
        return 730


def waiting_view(m, u):
    """Someone who still has a temporary password sees only what the password page needs."""
    me_ = {k: v for k, v in u.items() if k not in USER_SECRET}
    d = {k: copy.deepcopy(m.get(k)) for k in VIEW_KEEP_WAITING if k in m}
    org = d.get("org", {})
    for k in [k for k in org if k.startswith("smtp") or k.startswith("graph") or k == "mailFrom"]:
        org.pop(k, None)
    d.update({"users": [me_], "assign": [a for a in m.get("assign", []) if a.get("user") == u["id"]],
              "extra": [], "answers": {}, "comments": {}, "onboard": {}, "mentor": {}, "reviews": [], "pcat": {},
              "inbox": {}, "misses": [], "audit": [], "path": [], "quiz": {}, "waiting": 1})
    for k, typ in PERSONAL.items():
        d[k] = typ()
    for k in ("seq", "v8", "v9", "v10", "v11"):
        if k in m:
            d[k] = m[k]
    return d


# ---------------------------------------------------------------- what changed

def _eq(a, b):
    if a is b:
        return True
    return json.dumps(a, sort_keys=True, ensure_ascii=False) == json.dumps(b, sort_keys=True, ensure_ascii=False)


def _by_id(lst):
    out = OrderedDict()
    for x in lst or []:
        if isinstance(x, dict) and x.get("id") is not None:
            out[str(x["id"])] = x
    return out


class Change:
    """Collects the effects of one save: checks, audit lines and mail."""

    def __init__(self, master, uid, ip):
        self.m = master
        self.uid = uid
        self.u = users(master).get(uid)
        self.ip = ip
        self.errors = []
        self.touched = set()
        self.personal = {}
        self.audit = []
        self.mails = []  # (user, kind, vars)
        self.credentials = {}  # uid -> plain password to hash
        self.temporary = set()  # users whose new password is temporary
        self.logout_users = set()
        self.renames = []  # (uid, old name, new name)
        self.secrets = {}  # meta key -> secret to store encrypted
        self.texts = []  # (kind, record) to pass the content check
        self.changes = []  # (collection, operation, id) for the server's own log line
        self.waiting = []  # new posts that wait for an editor: the editors are told (notify.py, "postWait")

    def deny(self, why):
        self.errors.append(why)

    # -- record lists -------------------------------------------------
    def record_list(self, key, base, new):
        b, n = _by_id(base), _by_id(new)
        mlist = self.m.setdefault(key, [])
        mmap = _by_id(mlist)
        ignore = COUNTED.get(key, set())
        for rid in n:
            if rid not in b:
                rec = n[rid]
                if rid in mmap:
                    # sent again from an older copy: never resend a password or a mail
                    rec = {k: v for k, v in rec.items() if k != "pw"}
                    if _eq({k: v for k, v in mmap[rid].items() if k not in ignore},
                           {k: v for k, v in rec.items() if k not in ignore}):
                        continue
                    self._check_record(key, "change", mmap[rid], rec)
                    self._merge(mmap[rid], mmap[rid], rec, ignore)
                else:
                    rec = copy.deepcopy(rec)
                    self._check_record(key, "add", None, rec)
                    self.changes.append((key, "add", rid))
                    for f in ignore:
                        rec.pop(f, None)
                    if key == "extra":
                        mlist.insert(0, rec)
                    else:
                        mlist.append(rec)
                self.touched.add(key)
            elif not _eq(b[rid], n[rid]):
                if rid not in mmap:
                    self.deny(f"{key}:{rid}:gone")
                    continue
                self._check_record(key, "change", b[rid], n[rid], mmap[rid])
                self._merge(mmap[rid], b[rid], n[rid], ignore)
                fields = sorted(k for k in set(b[rid]) | set(n[rid])
                                if b[rid].get(k) != n[rid].get(k) and k not in USER_SECRET)[:8]
                # a person's own look and reading settings are not "updated people" in the log
                if not (key == "users" and rid == self.uid and fields and all(f in SELF_LOOK or f.startswith("a_") for f in fields)):
                    # a person's own profile is said as such in the log, not "updated people"
                    self.changes.append((key, "change", rid, fields if key == "users" else None,
                                         {"me": 1} if key == "users" and rid == self.uid else None))
                self.touched.add(key)
        for rid in b:
            if rid not in n and rid in mmap:
                self._check_record(key, "remove", mmap[rid], None)
                self.changes.append((key, "remove", rid))
                mlist[:] = [x for x in mlist if str(x.get("id")) != rid]
                self.touched.add(key)

    @staticmethod
    def _merge(target, old, new, ignore=()):
        for f in set(old) | set(new):
            if f in ignore or _eq(old.get(f), new.get(f)):
                continue
            if f in new:
                target[f] = copy.deepcopy(new[f])
            elif f not in SERVER_FIELDS:
                # a browser that has not yet received a field the server set (byId) does not remove it
                target.pop(f, None)

    def _check_record(self, key, kind, old, new, current=None):
        m, u, uid = self.m, self.u, self.uid
        if key in ("units", "regions", "roles", "logos"):
            if not is_admin(m, uid):
                self.deny(f"{key}:{kind}")
            if key == "roles" and kind != "add" and (old or {}).get("locked") and not _eq(
                    {k: v for k, v in (old or {}).items() if k != "name"}, {k: v for k, v in (new or {}).items() if k != "name"}):
                self.deny("roles:locked")
            # a role that gives the admin permission makes system admins: only the primary admin makes them
            if key == "roles" and owner(m) != uid and \
                    ("admin" in ((old or {}).get("perms") or [])) | ("admin" in ((new or {}).get("perms") or [])):
                self.deny(f"roles:{kind}:admin")
            return
        if key == "cats":
            if not (is_admin(m, uid) or has(m, uid, "curate")):
                self.deny(f"cats:{kind}")
            return
        if key == "reviews":
            if kind == "add" and (new or {}).get("kind") == "report":
                new["from"] = u.get("display")
                return
            if not (has(m, uid, "curate") or has(m, uid, "edit_all")):
                self.deny(f"reviews:{kind}")
            return
        if key == "extra":
            self._check_post(kind, old, new, current)
            return
        if key == "users":
            self._check_user(kind, old, new, current)
            return
        self.deny(f"{key}:unknown")

    def _check_post(self, kind, old, new, current):
        m, u, uid = self.m, self.u, self.uid
        # a post leaves for good only from the recycle bin: removed through the general save
        # while it is not in the bin, it is refused, so nothing is lost without the 30 days in the bin
        if kind == "remove" and str((old or {}).get("id")) not in (m.get("trash") or {}):
            return self.deny("extra:remove")
        # a known kind of post only ("tip" was kept and the home page showed "type.tip")
        if new is not None and new.get("type", "guide") not in POST_TYPES:
            return self.deny("extra:type")
        if pubnet.is_public():
            if new is not None:
                # a public network holds public posts only, each in one of its fields, with no unit
                if not new.get("public"):
                    return self.deny("extra:notPublic")
                if new.get("field") not in pubnet.field_ids(m):
                    return self.deny("extra:field")
                new["vis"] = "public"
                new.pop("units", None)
                new["unit"] = ""
        elif new is not None and new.get("public"):
            # the organization server never holds a public post: not when it is written, not in an edit
            return self.deny("extra:public")
        if kind == "add":
            if not has(m, uid, "post"):
                return self.deny("extra:add")
            new["by"] = u.get("display")
            new["byId"] = uid
            new["votes"] = 0
            new["saved"] = 0
            if new.get("unit") and new["unit"] not in u.get("units", []) and not has(m, uid, "edit_all", new["unit"]):
                return self.deny("extra:unit")
            if not self._vis_ok(new):
                return
            if pubnet.is_public():
                new["company"] = str(u.get("company") or "")[:80]  # who wrote it, as the person set it
                new["role"] = str(u.get("role") or "")[:80]
            # waits for an editor when Settings ask for it: decided here, whatever the page sent
            if review_needed(m, uid, new):
                new["pending"] = 1
                self.waiting.append(new)
            else:
                new.pop("pending", None)
            self.texts.append(("post", new))
            return
        p = current or old
        if not can_edit_post(m, u, p):
            return self.deny(f"extra:{kind}")
        if kind == "change":
            # the name and the id of who wrote it are set by the server, and only an account deletion moves them
            if new.get("by") != p.get("by") or new.get("byId", p.get("byId")) != p.get("byId"):
                return self.deny("extra:by")
            if bool(new.get("pending")) != bool(p.get("pending")):
                if p.get("pending") and not curates(m, uid, p):
                    return self.deny("extra:approve")
                if not p.get("pending"):
                    new.pop("pending", None)  # an approved post does not go back to waiting by an edit
                else:
                    new.pop("pending", None)
            if new.get("unit") != p.get("unit") and new.get("unit") and \
                    new["unit"] not in u.get("units", []) and not has(m, uid, "edit_all", new["unit"]):
                return self.deny("extra:unit")
            if not self._vis_ok(new):
                return
            self.texts.append(("post", new))

    def _vis_ok(self, p):
        """Who reads it: the whole organization, the writer's unit, or chosen units (at least one)."""
        v = p.get("vis") or "org"
        if pubnet.is_public():
            if v != "public":
                self.deny("extra:vis")
                return False
            return True
        if v not in ("org", "unit", "units"):
            self.deny("extra:vis")
            return False
        if v == "units":
            # choosing units is for editors, unit managers and admins; a member writes for the unit or everyone
            if not any(has(self.m, self.uid, k) for k in ("edit_all", "curate", "manage_users", "admin")):
                self.deny("extra:unitsPerm")
                return False
            ids = {x["id"] for x in self.m.get("units", [])}
            us = p.get("units")
            if not isinstance(us, list) or not 1 <= len(us) <= 50 or len(set(us)) != len(us) or any(x not in ids for x in us):
                self.deny("extra:units")
                return False
        elif "units" in p:
            p.pop("units", None)
        return True

    def _check_user(self, kind, old, new, current):
        m, u, uid = self.m, self.u, self.uid
        if kind == "add":
            if not manages(m, uid, new):
                return self.deny("users:add")
            if pubnet.is_public() and new.get("units"):
                return self.deny("users:units")
            for k in SERVER_SET:
                new.pop(k, None)
            if pubnet.is_public():
                new["verified"] = True  # the administrator typed the address himself
            if any(x["id"] == new["id"] for x in m.get("users", [])):
                return self.deny("users:dup")
            name = (new.get("username") or "").lower()
            mail_ = (new.get("email") or "").lower()
            disp = (new.get("display") or "").strip()
            for x in m.get("users", []):
                if x.get("username", "").lower() in (name, mail_) or \
                        (mail_ and (x.get("email") or "").lower() in (mail_, name)):
                    return self.deny("users:taken")
                if disp and (x.get("display") or "").strip() == disp:
                    # posts and answers are signed with the display name, so it must stay unique
                    return self.deny("users:displayTaken")
            pw = new.pop("pw", None) or ""
            for k in ("fails", "lockUntil"):
                new.pop(k, None)
            if not pw:
                return self.deny("users:nopw")
            if not self._pw_ok(pw, new):
                return self.deny("users:pwlen:" + self._pw_why(pw, new))
            if not disp or len(disp) > 60 or pubnames.is_key(disp):
                return self.deny("users:display")
            if not is_admin(m, uid) and any(x not in self._my_units("manage_users") for x in new.get("units", [])):
                return self.deny("users:units")
            new["mustChange"] = True
            self.credentials[new["id"]] = pw
            self.temporary.add(new["id"])
            self.mails.append((new, "welcome", {"user": new.get("username"), "pw": pw}))
            return
        target = current or old
        if kind == "remove":
            if target["id"] == uid:
                # deleting your own account follows the organization settings, through its own request
                return self.deny("users:remove-self")
            if manages(m, uid, target):
                self.logout_users.add(target["id"])
                return
            return self.deny("users:remove")
        changed = {f for f in set(old) | set(new) if not _eq(old.get(f), new.get(f))} - {"fails", "lockUntil"}
        if changed & SERVER_SET:
            return self.deny("users:server:" + ",".join(sorted(changed & SERVER_SET)))
        pw = new.pop("pw", None)
        if pw is not None and self._same_password(target["id"], pw):
            # the browser still holds a password it already sent: nothing new
            pw = None
            if not new.get("mustChange") and target.get("mustChange") is False:
                new["mustChange"] = False
            changed.discard("mustChange")
        changed.discard("pw")
        if target["id"] == uid and not manages(m, uid, target):
            bad = changed & SELF_LOCKED
            if pw is not None:
                # the forced change after a temporary password
                if not target.get("mustChange"):
                    return self.deny("users:pw")
                if not self._pw_ok(pw, target):
                    return self.deny("users:pwlen:" + self._pw_why(pw, target))
                bad -= {"mustChange"}
                if new.get("mustChange"):
                    return self.deny("users:pw")
                self.credentials[uid] = pw
            if bad:
                return self.deny("users:self:" + ",".join(sorted(bad)))
            if "display" in changed:
                self._check_display(target, new)
            if "email" in changed:
                self._unique_login(target, new)
            return
        if not manages(m, uid, target):
            return self.deny("users:change")
        if "display" in changed:
            self._check_display(target, new)
        if "job" in changed and new.get("job") and new["job"] not in practice.job_ids(m):
            return self.deny("users:job")
        if "username" in changed or "email" in changed:
            if not self._unique_login(target, new):
                return
        if pw is not None:
            if not self._pw_ok(pw, new):
                return self.deny("users:pwlen:" + self._pw_why(pw, new))
            if target["id"] == uid:
                new["mustChange"] = False
            else:
                # a manager resets the password: the user must choose a new one
                new["mustChange"] = True
                self.mails.append((target, "reset", {"pw": pw}))
                self.logout_users.add(target["id"])
                self.temporary.add(target["id"])
            self.credentials[target["id"]] = pw
        if new.get("blocked") and not old.get("blocked"):
            self.logout_users.add(target["id"])
        if "units" in changed and not is_admin(m, uid):
            mine = self._my_units("manage_users")
            added = set(new.get("units", [])) - set(old.get("units", []))
            removed = set(old.get("units", [])) - set(new.get("units", []))
            if any(x not in mine for x in added | removed):
                self.deny("users:units")

    def _check_display(self, target, new):
        """Posts, answers and comments show this name, so it must be unique and non-empty."""
        name = (new.get("display") or "").strip()
        if not name or len(name) > 60 or pubnames.is_key(name):  # "@" and "~" open the keys of pubnames.py
            return self.deny("users:display")
        if any((x.get("display") or "").strip() == name for x in self.m.get("users", []) if x["id"] != target["id"]):
            return self.deny("users:displayTaken")
        self.renames.append((target["id"], target.get("display"), name))

    def _pw_why(self, pw, who):
        return auth.password_problem(pw, int(self.m.get("org", {}).get("pwMin") or 10), who)

    def _pw_ok(self, pw, who):
        """Every password the server stores, temporary ones too: the organization's minimum,
        at most 64, and not the person's own user name or a common password (NIST SP 800-63B)."""
        return auth.password_problem(pw, int(self.m.get("org", {}).get("pwMin") or 10), who) is None

    def _unique_login(self, target, new):
        """A user name and an email address sign in to one account only."""
        name = (new.get("username") or "").lower()
        mail_ = (new.get("email") or "").lower()
        if not validate.USERNAME.match(name):
            self.deny("users:username")
            return False
        for x in self.m.get("users", []):
            if x["id"] == target["id"]:
                continue
            if (x.get("username") or "").lower() in (name, mail_) or (mail_ and (x.get("email") or "").lower() in (mail_, name)):
                self.deny("users:taken")
                return False
        return True

    def _my_units(self, perm):
        """Every unit where this user holds the permission, including the units under it."""
        m, uid = self.m, self.uid
        rp = roles(m)
        all_units = [x["id"] for x in m.get("units", [])]
        out = set()
        for a in m.get("assign", []):
            if a.get("user") != uid or perm not in rp.get(a.get("role"), set()):
                continue
            if a.get("scope") == "org":
                return set(all_units) | {"org"}
            out |= {x for x in all_units if is_under(m, x, a.get("scope"))}
        return out

    @staticmethod
    def _same_password(user_id, pw):
        rows = db.q("SELECT pw_hash FROM credentials WHERE user_id=?", (user_id,))
        return bool(rows) and auth.check_password(rows[0][0], pw)

    # -- role assignments --------------------------------------------
    def assignments(self, base, new):
        key = lambda a: (a.get("user"), a.get("role"), a.get("scope"))
        b = {key(a) for a in base or []}
        n = {key(a) for a in new or []}
        if b == n:
            return
        ulist = users(self.m)
        rp = roles(self.m)
        admin = is_admin(self.m, self.uid)
        mine = self._my_units("manage_users")
        for kind, items in (("add", n - b), ("remove", b - n)):
            for (who, role, scope) in items:
                target = ulist.get(who)
                if role not in rp:
                    self.deny("assign:role")
                    continue
                if scope != "org" and scope not in {x["id"] for x in self.m.get("units", [])}:
                    self.deny("assign:scope")
                    continue
                if who != self.uid and who in _ix(self.m).sysadmins and owner(self.m) != self.uid:
                    self.deny(f"assign:{kind}:sysadmin")
                    continue
                if who == owner(self.m) and who != self.uid:
                    self.deny(f"assign:{kind}:owner")  # the primary admin hands the role over first
                    continue
                # a new system admin (the role, or any role with the admin permission) only from the primary admin:
                # another admin could otherwise make admins of his own, past the one who manages them
                if who != self.uid and "admin" in rp[role] and owner(self.m) != self.uid:
                    self.deny(f"assign:{kind}:sysadmin")
                    continue
                if admin:
                    continue
                if role == "sys_admin" or (scope == "org" and role != "member"):
                    self.deny(f"assign:{kind}:{role}")
                    continue
                if target is None or not manages(self.m, self.uid, target):
                    self.deny(f"assign:{kind}")
                    continue
                # a manager gives roles only inside the units he manages,
                # and never more than he holds there himself
                if scope != "org" and scope not in mine:
                    self.deny(f"assign:{kind}:scope")
                    continue
                if not rp[role] <= perms_at(self.m, self.uid, scope if scope != "org" else None) | {"read", "post"}:
                    self.deny(f"assign:{kind}:perms")
                    continue
        for (w, r, sc) in sorted(n - b):
            self.changes.append(("assign", "add", f"{w}:{r}:{sc}"))
        for (w, r, sc) in sorted(b - n):
            self.changes.append(("assign", "remove", f"{w}:{r}:{sc}"))
        cur = [a for a in self.m.get("assign", []) if key(a) not in (b - n)]
        have = {key(a) for a in cur}
        cur += [{"user": w, "role": r, "scope": s} for (w, r, s) in sorted(n - b) if (w, r, s) not in have]
        self.m["assign"] = cur
        self.touched.add("assign")

    # -- maps keyed by post or by user ---------------------------------
    def keyed(self, key, base, new):
        base, new = base or {}, new or {}
        mk = self.m.setdefault(key, {})
        for sub in set(base) | set(new):
            if sub in base and sub in new and _eq(base[sub], new[sub]):
                continue
            old_v, new_v = base.get(sub), new.get(sub)
            if not self._check_keyed(key, sub, old_v, new_v):
                continue
            if key in ("answers", "pextra"):
                mk[sub] = self._merge_list_by_id(mk.get(sub, []), old_v or [], new_v or [], key)
            elif key == "comments":
                mk[sub] = self._merge_pairs(mk.get(sub, []), old_v or [], new_v or [])
            elif sub in new:
                mk[sub] = copy.deepcopy(new_v)
            else:
                mk.pop(sub, None)
            # what was written, in short, so the log says what was answered or commented on which post
            extra = None
            if key in ("comments", "answers") and sub in new:
                def _txt(x):
                    if isinstance(x, (list, tuple)) and len(x) > 1: return str(x[1])
                    if isinstance(x, dict): return str(x.get("text") or "")
                    return ""
                was = {_txt(x) for x in (old_v or [])}
                added = [_txt(x) for x in (new_v or []) if _txt(x) and _txt(x) not in was]
                if added:
                    one = " ".join(added[-1].split())
                    extra = {"x": one[:80] + ("…" if len(one) > 80 else "")}
                elif len(new_v or []) < len(old_v or []):
                    extra = {"op": "remove"}
            self.changes.append((key, "change" if sub in new else "remove", sub, None, extra))
            self.touched.add(key)

    def _merge_list_by_id(self, cur, old, new, key):
        o, n = _by_id(old), _by_id(new)
        out = [x for x in cur if str(x.get("id")) not in o or str(x.get("id")) in n]
        have = {str(x.get("id")) for x in out}
        for rid, rec in n.items():
            if rid in have:
                if rid in o and not _eq(o[rid], rec):
                    for x in out:
                        if str(x.get("id")) == rid:
                            self._merge(x, o[rid], rec, {"votes"})
            else:
                out.append(copy.deepcopy(rec))
        return out

    @staticmethod
    def _merge_pairs(cur, old, new):
        out = list(cur)
        o = [json.dumps(x, ensure_ascii=False) for x in old]
        n = [json.dumps(x, ensure_ascii=False) for x in new]
        for x in o:
            if x in n:
                n.remove(x)
            else:
                for i, y in enumerate(out):
                    if json.dumps(y, ensure_ascii=False) == x:
                        del out[i]
                        break
        for x in n:
            out.append(json.loads(x))
        return out

    def _check_keyed(self, key, sub, old_v, new_v):
        m, u, uid = self.m, self.u, self.uid
        if key in BY_POST:
            p = post_by_id(m, sub)
            unit = (p or {}).get("unit")
            curate = has(m, uid, "curate", unit) if p is not None else is_admin(m, uid)
            # a post in the trash takes no new answer or comment (only the page hid the box; the server took them)
            binned = str(sub) in (m.get("trash") or {})
            if key == "answers":
                o, n = _by_id(old_v), _by_id(new_v)
                for rid, rec in n.items():
                    if rid not in o:
                        if p is None or binned or not can_see(m, u, p) or not isinstance(rec.get("text", ""), str):
                            self.deny("answers:add")
                            return False
                        rec["by"] = u.get("display")
                        rec["byId"] = uid
                        rec["votes"] = 0
                        self.texts.append(("answer", rec))
                    elif not _eq(o[rid], rec):
                        if not wrote(u, o[rid]) and not curate:
                            self.deny("answers:change")
                            return False
                        if rec.get("by") != o[rid].get("by") or rec.get("byId") != o[rid].get("byId"):
                            self.deny("answers:by")
                            return False
                        self.texts.append(("answer", rec))
                for rid in o:
                    if rid not in n and not wrote(u, o[rid]) and not curate:
                        self.deny("answers:remove")
                        return False
                return True
            if key == "comments":
                olds = [json.dumps(x, ensure_ascii=False) for x in (old_v or [])]
                for i, c in enumerate(new_v or []):
                    s = json.dumps(c, ensure_ascii=False)
                    if s in olds:
                        olds.remove(s)
                    else:
                        if p is None or binned or not can_see(m, u, p) or not isinstance(c, list) or len(c) < 2 \
                                or not isinstance(c[1], str):
                            self.deny("comments:add")
                            return False
                        c[:] = [u.get("display"), c[1], uid]
                        self.texts.append(("comment", {"text": c[1]}))
                for s in olds:
                    c = json.loads(s)
                    if c and not comment_by(u, c) and not curate:
                        self.deny("comments:remove")
                        return False
                return True
            if key == "trash" and new_v is None:  # restore
                if not (curate or has(m, uid, "edit_all", unit) or wrote(u, old_v or {})):
                    self.deny("trash:restore")
                    return False
                return True
            if key == "trash" and isinstance(new_v, dict):
                new_v["by"] = u.get("display")
                new_v["byId"] = uid
            if key == "accept" and p is not None and wrote(u, p):
                return True
            if not can_edit_post(m, u, p):
                self.deny(f"{key}:{sub}")
                return False
            return True
        if key == "inbox":
            if sub == u.get("display"):
                return True
            # notes to someone else come only from the review queue and from deleting a post,
            # so only editors may leave them, and only the fields those notes use
            if not (has(m, uid, "curate") or has(m, uid, "edit_all")):
                self.deny("inbox")
                return False
            if new_v and isinstance(new_v, list) and len(new_v) >= len(old_v or []) and \
                    _eq(new_v[len(new_v) - len(old_v or []):], old_v or []):
                cur = m.setdefault("inbox", {}).setdefault(sub, [])
                for item in reversed(new_v[:len(new_v) - len(old_v or [])]):
                    if not isinstance(item, dict):
                        continue
                    item = {k: v for k, v in item.items() if k in INBOX_KEYS}
                    for k in ("x", "note"):
                        if not isinstance(item.get(k, ""), str):
                            item[k] = ""
                        item[k] = item.get(k, "")[:500]
                    if not re.fullmatch(r"[a-z]{0,20}", str(item.get("reason", ""))) or \
                            not re.fullmatch(r"[a-z]{0,20}", str(item.get("kind", ""))):
                        continue
                    item["by"] = u.get("display")
                    cur.insert(0, item)
                self.touched.add("inbox")
                return False  # applied here, skip the generic apply
            self.deny("inbox")
            return False
        if key in BY_USER:
            target = users(m).get(sub) or {"id": sub, "units": []}
            if key in ("steps", "opened", "nread"):
                if sub != uid:
                    self.deny(f"{key}:other")
                    return False
                return True
            if key == "mentor":
                if not manages(m, uid, target):
                    self.deny("mentor")
                    return False
                if new_v and (new_v not in users(m) or new_v == sub):
                    self.deny("mentor:who")
                    return False
                if new_v and new_v != old_v:
                    mentor_name = users(m)[new_v].get("display")
                    n_items = len(practice.effective_path(m, sub)[0]) + len((m.get("pextra") or {}).get(sub, []))
                    self.mails.append((target, "onbStart", {"m": mentor_name, "n": n_items}))
                return True
            boss = (m.get("mentor") or {}).get(sub) == uid or (sub != uid and manages(m, uid, target))
            if key == "onboard" and sub == uid and not boss:
                # leaving onboarding is for the mentor or a manager
                if new_v is None and old_v is not None:
                    self.deny("onboard:remove")
                    return False
                return self._self_onboard(sub, old_v or {}, new_v or {})
            if key == "pnotes" and sub == uid and not boss:
                return self._self_pnotes(old_v or {}, new_v or {})
            if key == "pextra" and sub == uid and not boss:
                self.deny("pextra:self")
                return False
            if sub == uid or boss:
                return True
            self.deny(f"{key}:{sub}")
            return False
        if key == "org":
            if not is_admin(m, uid):
                self.deny("org")
                return False
            return True
        self.deny(f"{key}:unknown")
        return False

    PATH_KINDS, MAX_PATH = ("read", "note", "tool", "task", "drill"), 60
    # an onboarding item may be a ride-along with a senior (ride, with) or a sign-off for a kind of work (sign):
    # the mentor marks it "saw", "assist" (did it with help) or done (cleared to do it alone)

    def paths(self, old, new):
        """Paths by job and by unit. Each key is checked and merged on its own, like the organization path."""
        old = old if isinstance(old, dict) else {}
        new = new if isinstance(new, dict) else None
        if new is None or len(new) > 400:
            return self.deny("path:shape")
        cur_all = self.m.setdefault("paths", {})
        for key in sorted(set(old) | set(new)):
            o, n = old.get(key) or [], new.get(key) or []
            if _eq(o, n):
                continue
            if not practice.path_key_ok(self.m, key):
                self.deny("path:key")
                continue
            if not practice.can_build_key(self.m, self.uid, key):
                self.deny("path:perm")
                continue
            if not self._path_items_ok(n):
                continue
            out = self._merge_path(cur_all.get(key) or [], o, n, key)
            if out:
                cur_all[key] = out
            else:
                cur_all.pop(key, None)
        self.touched.add("paths")

    def _path_items_ok(self, new):
        if not isinstance(new, list) or len(new) > self.MAX_PATH:
            self.deny("path:shape")
            return False
        ids = set()
        for it in new:
            if not isinstance(it, dict) or set(it) - {"id", "stage", "kind", "ref", "he", "en", "photo", "drill", "ride", "with", "sign"}:
                self.deny("path:shape")
                return False
            if it.get("id") in ids or it.get("stage") not in stage_ids(self.m) or it.get("kind") not in self.PATH_KINDS:
                self.deny("path:shape")
                return False
            ids.add(it["id"])
            if it["kind"] == "read":
                p = post_by_id(self.m, it.get("ref"))
                if not p or p.get("public") or (p.get("vis") or "org") != "org" or p.get("del"):
                    self.deny("path:ref")
                    return False
            elif it["kind"] == "drill":
                if not any(d.get("id") == it.get("drill") for d in self.m.get("drills") or []):
                    self.deny("path:drill")
                    return False
            elif not any(isinstance(it.get(L), str) and it[L].strip() for L in ("he", "en")):
                self.deny("path:text")
                return False
            if any(len(str(it.get(L) or "")) > 300 for L in ("he", "en")):
                self.deny("path:text")
                return False
            if it.get("photo") not in (None, 0, 1) or (it.get("photo") and it["kind"] != "task"):
                self.deny("path:shape")
                return False
        return True

    def _merge_path(self, cur_list, old, new, label):
        olds = {x.get("id"): x for x in old if isinstance(x, dict)}
        news = {x["id"]: x for x in new}
        cur = {x.get("id"): x for x in cur_list if isinstance(x, dict)}
        out = []
        for i, it in news.items():
            if i in olds and _eq(olds[i], it) and i in cur:
                out.append(cur[i])
            elif i in olds and i not in cur and _eq(olds[i], it):
                continue
            else:
                out.append(it)
        out += [x for i, x in cur.items() if i not in olds and i not in news]
        for i in news:
            if i not in olds:
                self.changes.append((label, "add", i))
            elif not _eq(olds[i], news[i]):
                self.changes.append((label, "edit", i))
        for i in olds:
            if i not in news:
                self.changes.append((label, "del", i))
        return copy.deepcopy(out[:self.MAX_PATH])

    def path(self, old, new):
        """The onboarding path of the organization: built by editors of the whole organization and by admins.
        Each item has a stage and a kind; a reading item points to a post everyone in the organization sees."""
        if not can_build_path(self.m, self.uid):
            return self.deny("path:perm")
        if not isinstance(new, list) or len(new) > self.MAX_PATH:
            return self.deny("path:shape")
        ids = set()
        for it in new:
            if not isinstance(it, dict) or set(it) - {"id", "stage", "kind", "ref", "he", "en", "photo", "drill", "ride", "with", "sign"}:
                return self.deny("path:shape")
            if it.get("id") in ids or it.get("stage") not in stage_ids(self.m) or it.get("kind") not in self.PATH_KINDS:
                return self.deny("path:shape")
            ids.add(it["id"])
            if it["kind"] == "read":
                p = post_by_id(self.m, it.get("ref"))
                if not p or p.get("public") or (p.get("vis") or "org") != "org" or p.get("del"):
                    return self.deny("path:ref")
            elif it["kind"] == "drill":
                if not any(d.get("id") == it.get("drill") for d in self.m.get("drills") or []):
                    return self.deny("path:drill")
            elif not any(isinstance(it.get(L), str) and it[L].strip() for L in ("he", "en")):
                return self.deny("path:text")
            if any(len(str(it.get(L) or "")) > 300 for L in ("he", "en")):
                return self.deny("path:text")
            if it.get("photo") not in (None, 0, 1) or (it.get("photo") and it["kind"] != "task"):
                return self.deny("path:shape")
        olds = {x.get("id"): x for x in old if isinstance(x, dict)}
        news = {x["id"]: x for x in new}
        # on top of what is stored now: an item I did not touch keeps the version of whoever changed it
        # meanwhile, and an item someone else added meanwhile stays
        cur = {x.get("id"): x for x in (self.m.get("path") or []) if isinstance(x, dict)}
        out = []
        for i, it in news.items():
            if i in olds and _eq(olds[i], it) and i in cur:
                out.append(cur[i])
            elif i in olds and i not in cur and _eq(olds[i], it):
                continue  # removed meanwhile, and I did not change it
            else:
                out.append(it)
        out += [x for i, x in cur.items() if i not in olds and i not in news]
        self.m["path"] = copy.deepcopy(out[:self.MAX_PATH])
        self.touched.add("path")
        for i in news:
            if i not in olds:
                self.changes.append(("path", "add", i))
            elif not _eq(olds[i], news[i]):
                self.changes.append(("path", "edit", i))
        for i in olds:
            if i not in news:
                self.changes.append(("path", "del", i))
        return True

    def _path_item(self, uid, item_id):
        for it in list(practice.effective_path(self.m, uid)[0]) + list((self.m.get("pextra") or {}).get(uid, []) or []):
            if isinstance(it, dict) and it.get("id") == item_id:
                return it
        return None

    def _self_onboard(self, uid, old, new):
        """The person in onboarding: may send a task for approval and close a reading item.
        A task is closed only by the mentor or the manager, and a quiz only by passing it on the server."""
        for item in set(old) | set(new):
            before, after = old.get(item), new.get(item)
            if before == after:
                continue
            it = self._path_item(uid, item)
            if it is None:
                self.deny("onboard:item")
                return False
            if it.get("sign"):
                self.deny("onboard:sign")  # only the mentor or a manager clears someone for a kind of work
                return False
            if after == "wait" and it.get("kind") == "task" and before != "done":
                continue
            if after == "done" and it.get("kind") not in ("task", "drill") and not quiz.has(item):
                continue
            if before == "done" and after in (None, "") and it.get("kind") not in ("task", "drill"):
                continue  # reopening your own reading item only lowers your progress
            self.deny("onboard:self")
            return False
        return True

    def _self_pnotes(self, old, new):
        """Your own notes on your onboarding: what you did and a photo. The score and the feedback are not yours to set."""
        for item in set(old) | set(new):
            a, b = (old.get(item) or {}), (new.get(item) or {})
            if not isinstance(b, dict):
                self.deny("pnotes:shape")
                return False
            for f in set(a) | set(b):
                if f == "fb" and not b.get(f):
                    continue  # sending a task again clears the mentor's note; writing one is the mentor's
                if f in ("quiz", "fb", "ok", "tries", "lastFail", "fails") and not _eq(a.get(f), b.get(f)):
                    self.deny("pnotes:self")
                    return False
        return True

    # -- the organization settings ------------------------------------
    def org(self, base, new):
        if _eq(base, new):
            return
        if not is_admin(self.m, self.uid):
            return self.deny("org")
        new = copy.deepcopy(new)
        # a few settings may be removed at once (a logo, a yearly date); more than that, or the name, is a broken page
        # or a hand-made request, and it emptied the whole settings
        gone = set(base or {}) - set(new) - {"smtpPassSet", "graphSecretSet", "backupPassSet"}
        nm_ = new.get("name")
        if len(gone) > 3 or "name" in gone or not (isinstance(nm_, dict) and any(str(x or "").strip() for x in nm_.values()) or (isinstance(nm_, str) and nm_.strip())):
            return self.deny("org:remove")
        if isinstance(new.get("backupPass"), str) and 0 < len(new["backupPass"]) < 12:
            return self.deny("org:backupPass")
        if new.pop("backupPassOff", None):
            self.secrets["backup_pass_enc"] = None
        for k, meta in (("smtpPass", "smtp_pass_enc"), ("graphSecret", "graph_secret_enc"), ("backupPass", "backup_pass_enc")):
            pw = new.pop(k, None)
            if pw:
                if not isinstance(pw, str) or len(pw) > 500:
                    return self.deny("org:secret")
                self.secrets[meta] = pw
        for k in ("smtpPassSet", "graphSecretSet", "backupPassSet"):
            new.pop(k, None)
        # limits the regulation and the spec set (section 22)
        try:
            pw_min = int(new.get("pwMin") or 10)
            log_days_ = int(new.get("logDays") or 730)
            lock_n, lock_min = int(new.get("lockN") or 10), int(new.get("lockMin") or 15)
        except (TypeError, ValueError):
            return self.deny("org:numbers")
        mfa = new.get("mfa") or "off"
        if mfa not in ("off", "all", "admins", "user"):
            return self.deny("org:mfa")
        has_mail = bool((new.get("smtpHost") or "").strip() or config.SMTP_DEFAULT_HOST or new.get("smtpSec") == "graph")
        if mfa != "off" and ((base or {}).get("mfa") or "off") == "off" and not has_mail:
            return self.deny("org:mfaNoMail")  # the codes go out by email: without a server everybody is locked out
        if pw_min < 10 and not (pw_min >= 8 and mfa == "all"):
            return self.deny("org:pwMin")
        if log_days_ < 365:
            return self.deny("org:logDays")
        if not (1 <= lock_n <= 50 and 1 <= lock_min <= 1440):
            return self.deny("org:lock")
        if not stages_ok(new.get("stages")):
            return self.deny("org:stages")
        if not pubnet.fields_ok(new.get("fields")):
            return self.deny("org:fields")
        if new.get("pubUrl"):
            o = pubnet.origin(new["pubUrl"])
            if not o or pubnet.is_public():
                return self.deny("org:pubUrl")
            new["pubUrl"] = o
        if not pubnet.is_public():
            new["pubBrowse"] = 1 if new.get("pubUrl") else 0  # the public button shows when there is an address
            new["pubPost"] = 0
        if isinstance(new.get("qrBase"), str):
            # the site address in small letters at the start: a phone keyboard wrote "Https://", and the welcome email's
            # link to the app came out as raw [[...]]
            new["qrBase"] = config.url_fix(new["qrBase"])
        px = new.get("proxyIps") or ""
        if not isinstance(px, str) or len(px) > 400 or orgset.parse_proxies(px) is None or len(px.replace(",", " ").split()) > 20:
            return self.deny("org:proxy")
        if new.get("smtpSec") not in (None, "", "none", "starttls", "tls", "graph"):
            return self.deny("org:smtpSec")
        if (new.get("owner") or None) != ((base or {}).get("owner") or None):
            to = new.get("owner")
            if owner(self.m) != self.uid or not to or to == self.uid or to not in _ix(self.m).sysadmins or \
                    (users(self.m).get(to) or {}).get("blocked"):
                return self.deny("org:owner")
        mo = self.m.setdefault("org", {})
        self._merge(mo, {k: v for k, v in (base or {}).items() if k not in ("smtpPassSet", "graphSecretSet")}, new)
        keys = sorted(k for k in set(base or {}) | set(new) if not _eq((base or {}).get(k), new.get(k)) and "Pass" not in k
                      and "Secret" not in k)
        self.changes.append(("org", "change", ",".join(keys)[:200]))
        self.touched.add("org")


# ---------------------------------------------------------------- saving

_views = OrderedDict()  # session key -> OrderedDict(version -> view) the browser may still be working from
VIEWS_PER_SESSION = 8  # versions one browser may still work from (tabs of the same browser share them)
MAX_VIEW_SESSIONS = 1000  # tabs closed without signing out drop off the oldest end


def remember_view(skey, ver, v):
    hist = _views.get(skey)
    if hist is None:
        hist = _views[skey] = OrderedDict()
    _views.move_to_end(skey)
    hist[ver] = v
    while len(hist) > VIEWS_PER_SESSION:
        hist.popitem(last=False)
    while len(_views) > MAX_VIEW_SESSIONS:
        _views.popitem(last=False)


def base_view(skey, ver):
    return _views.get(skey, {}).get(ver)


def forget(skey):
    _views.pop(skey, None)


EV_KEY = re.compile(r"^ev\.\w{1,40}$")
# Only these keys may be changed while the person still has a temporary password.
WAITING_KEYS = {"users", "audit"}


def personal_ok(key, value):
    """Your own votes, saved posts and marks: the shape the interface uses, nothing else."""
    if key == "recent":
        return isinstance(value, list)
    if not isinstance(value, dict) or len(value) > 5000:
        return False
    for k, v in value.items():
        if not isinstance(k, str) or len(k) > 120:
            return False
        if key in ("votes", "avotes"):
            if isinstance(v, bool) or not isinstance(v, int) or v not in (-1, 0, 1):
                return False
        elif not (v is None or isinstance(v, (bool, int, float)) or (isinstance(v, str) and len(v) <= 200)):
            return False
    return True


def _seen_only(m, u, key, before, now):
    """Votes and saves count for everybody, so a new one on a post the person may not see is dropped, not kept."""
    new = {k for k, v in now.items() if v != before.get(k)}
    if not new:
        return now
    hidden = {p.get("id") for p in m.get("extra", []) if not can_see(m, u, p)}
    if key == "avotes":
        hidden = {a.get("id") for pid in hidden for a in (m.get("answers") or {}).get(pid, []) if isinstance(a, dict)}
    return {k: v for k, v in now.items() if k not in new or k not in hidden}


def _youtube(v, out=None, key=None):
    """The YouTube ids in the videos of posts and steps."""
    out = set() if out is None else out
    if isinstance(v, dict):
        if key == "vids" and v.get("k") == "y":
            out.add(str(v.get("id")))
        for k, x in v.items():
            _youtube(x, out, k if k == "vids" else (key if key == "vids" else None))
    elif isinstance(v, list):
        for x in v:
            _youtube(x, out, key)
    return out


def apply_save(uid, base, new, ip, brand_name, keep_session=None, sent=None):
    """Check and apply what this user changed between `base` and `new`. Returns (ok, errors).

    `sent` is the set of keys the page sent (a partial save); the other keys are the base itself."""
    with SAVE_LOCK:
        return _apply_save(uid, base, new, ip, brand_name, keep_session, sent)


def _apply_save(uid, base, new, ip, brand_name, keep_session, sent):
    master = db.load_master()
    if uid not in users(master):
        return False, ["no-user"]
    actor = users(master)[uid].get("display")
    if names_masked(master, uid):
        # the page of a member holds keys in place of names: the stored names go back in before anything is checked
        base, new = pubnames.unmask(master, uid, base, new)
    created = []
    state = {"kept": False}
    try:
        return _apply(master, uid, actor, base, new, ip, brand_name, keep_session, created, state, sent)
    finally:
        if created and not state["kept"]:
            media.discard(created)  # files of a save that was refused are not kept


def _log_subject(m, coll, rid, before=None):
    """A short name for what a log line is about: a post's title, a person's name, a unit, a role, a category, a path
    item. Looked up in the data after the change, then before it (a removed thing keeps its name)."""
    lang = ((m.get("org") or {}).get("lang") or "he")

    def nm(x):
        n = x.get("name") if isinstance(x, dict) else None
        if isinstance(n, dict):
            return n.get(lang) or n.get("he") or n.get("en") or ""
        return str(n or "")

    def find(src, key, i):
        for x in (src or {}).get(key) or []:
            if isinstance(x, dict) and str(x.get("id")) == i:
                return x
        return None

    for src in (m, before or {}):
        if coll in ("comments", "answers", "accept", "pcat", "pextra", "extra", "reviews"):
            x = find(src, "extra", rid)
            if x and x.get("title"):
                return str(x["title"])
            r = find(src, "reviews", rid) if coll == "reviews" else None
            if r and r.get("post"):
                p = find(src, "extra", str(r["post"]))
                if p and p.get("title"):
                    return str(p["title"])
        elif coll == "users":
            x = find(src, "users", rid)
            if x:
                return str(x.get("display") or x.get("username") or "")
        elif coll in ("units", "regions", "roles", "cats"):
            x = find(src, coll, rid)
            if x:
                return nm(x)
        elif coll in ("path", "paths"):
            x = find(src, coll, rid)
            if x:
                if x.get("ref"):
                    p = find(src, "extra", str(x["ref"]))
                    if p and p.get("title"):
                        return str(p["title"])
                return str(x.get(lang) or x.get("he") or x.get("en") or x.get("title") or "")
        elif coll == "assign" and rid.count(":") >= 2:
            w, r, sc = rid.split(":", 2)
            u = find(src, "users", w)
            role = find(src, "roles", r)
            unit = find(src, "units", sc)
            parts = [str((u or {}).get("display") or ""), nm(role) if role else "", nm(unit) if unit else ""]
            return " · ".join(x for x in parts if x)
    return ""


def _apply(master, uid, actor, base, new, ip, brand_name, keep_session, created, state, sent=None):
    keys = set(new) if sent is None else set(sent)
    part = {k: new[k] for k in keys if k in new}
    part = media.extract(part, uid, created)  # a refused save removes these again (see apply_save)
    new = dict(new, **part)
    problems = validate.check(part, known=validate.strings({k: base.get(k) for k in part}))
    if problems:
        with db.tx() as c:
            db.audit(c, actor, "ev.denied", {"x": ", ".join(problems[:5])}, ip)
        return False, problems
    # YouTube off in the settings: a new YouTube video is refused here too, not only hidden in the page
    from . import orgset
    if not orgset.get("ytOn") and _youtube(part) - _youtube({k: base.get(k) for k in part}):
        with db.tx() as c:
            db.audit(c, actor, "ev.denied", {"x": "yt:off"}, ip)
        return False, ["yt:off"]
    # the shape of each key first:
    # a key of the wrong type is refused, nothing of it is applied
    bad = []
    for k, v in part.items():
        if v is None:
            # null is not "empty": it wiped the organization settings and whole collections
            #. Only the personal keys, checked below, may come back as nothing.
            if k not in PERSONAL and k not in SERVER_OWNED:
                bad.append(f"{k}:type")
            continue
        if k == "org" or k == "paths" or k in BY_POST or k in BY_USER or k == "inbox":
            ok_ = isinstance(v, dict)
        elif k in RECORD_LISTS:
            ok_ = isinstance(v, list) and all(isinstance(x, dict) and x.get("id") not in (None, "") for x in v)
        elif k == "path":
            ok_ = isinstance(v, list)
        else:
            ok_ = True
        # the inner shape where the code reads it as records (these gave a 500)
        if ok_ and k == "assign":
            ok_ = isinstance(v, list) and all(isinstance(x, dict) for x in v)
        elif ok_ and k in ("comments", "answers"):
            ok_ = all(isinstance(x, list) for x in v.values())
        elif ok_ and k in ("onboard", "pnotes", "steps"):
            ok_ = all(isinstance(x, dict) for x in v.values())
        if not ok_:
            bad.append(f"{k}:type")
    if bad:
        with db.tx() as c:
            db.audit(c, actor, "ev.denied", {"x": ", ".join(bad[:5])}, ip)
        return False, bad
    ch = Change(master, uid, ip)
    waiting = bool(ch.u.get("mustChange"))
    first = ["org", "units", "regions", "roles", "cats", "users", "extra"]
    for key in sorted(set(base) | set(new), key=lambda k: (first.index(k) if k in first else len(first), k)):
        b, n = base.get(key), new.get(key)
        if key in SERVER_OWNED or _eq(b, n):
            continue
        if waiting and key not in WAITING_KEYS and key not in PERSONAL:
            ch.deny("mustChange")
            continue
        if key in PERSONAL:
            if not personal_ok(key, n):
                ch.deny(f"{key}:type")
                continue
            if key == "recent":
                n = [x for x in n if isinstance(x, str) and len(x) < 120][:20]
            elif key in ("votes", "avotes", "solved"):
                n = _seen_only(master, ch.u, key, b or {}, n)
            ch.personal[key] = n
        elif key == "assign":
            pass  # handled after users, so new users exist
        elif key == "org":
            ch.org(b or {}, n or {})
        elif key == "path":
            ch.path(b or [], n if n is not None else [])
        elif key == "paths":
            ch.paths(b or {}, n if n is not None else {})
        elif key in RECORD_LISTS:
            ch.record_list(key, b or [], n or [])
        elif key in BY_POST or key in BY_USER or key == "inbox":
            ch.keyed(key, b or {}, n or {})
        elif key == "audit":
            bl = len(b or [])
            for e in (n or [])[bl:][:50]:
                if isinstance(e, dict) and EV_KEY.match(str(e.get("key", ""))):
                    vars_ = e.get("vars") if isinstance(e.get("vars"), dict) else {}
                    if len(json.dumps(vars_, ensure_ascii=False)) < 2000:
                        ch.audit.append((e["key"], vars_))
        elif key == "misses":
            pass  # the server records searches itself (POST /api/miss); a page open during the update still saves
        else:
            if is_admin(master, uid) and key not in ("public", "inbox"):
                master[key] = copy.deepcopy(n)
                ch.touched.add(key)
            else:
                ch.deny(f"{key}:unknown")
    if not _eq(base.get("assign"), new.get("assign")):
        if waiting:
            ch.deny("mustChange")
        else:
            ch.assignments(base.get("assign") or [], new.get("assign") or [])
    # lines the page writes describe what it did; they count only alongside a real change, and they are marked
    if not (ch.touched or ch.personal or ch.credentials):
        ch.audit = []
    ch.audit = [(k, dict(v, ui=1)) for k, v in ch.audit[:10]]
    # the content check of the interface, again on the server
    for kind, rec in ch.texts:
        found = content.check_record(master.get("org", {}), rec)
        if found:
            ch.deny("content:" + found)
            break
    # someone must always be able to run the system
    if "users" in ch.touched or "assign" in ch.touched:
        ulist = users(master)
        admins = [a for a in master.get("assign", []) if a.get("role") == "sys_admin"
                  and a.get("user") in ulist and not ulist[a["user"]].get("blocked") and not ulist[a["user"]].get("del")]
        if not admins:
            ch.deny("last-admin")
    if ch.errors:
        with db.tx() as c:
            db.audit(c, actor, "ev.denied", {"x": ", ".join(ch.errors[:5])}, ip)
        return False, ch.errors
    for who, old, name in ch.renames:
        rename(master, who, old, name)
        ch.touched |= {"extra", "answers", "comments", "trash", "inbox"}
    mail_ids = []
    evs = notify.events(master, uid, base, new, set(part) & {"comments", "answers", "accept", "onboard"})
    # a new post that waits: the people who approve it are told in the bell
    if ch.waiting:
        us_ = users(master)
        who_ = (us_.get(uid) or {}).get("display", "")
        if pubnet.is_public():
            from . import pubnames
            who_ = pubnames.note_name(us_.get(uid) or {})
        for p_ in ch.waiting:
            for x in us_.values():
                if x.get("id") != uid and not x.get("blocked") and not x.get("del") and curates(master, x.get("id"), p_):
                    evs.append((x["id"], "postWait", {"n": who_, "x": str(p_.get("title") or "")[:120], "post": p_.get("id")}))
    with db.tx() as c:
        db.save_master(c, master, ch.touched)
        mail_ids += notify.store_events(c, master, evs, brand_name)
        for k, v in ch.personal.items():
            db.save_personal(c, uid, k, v)
        for meta, secret in ch.secrets.items():
            if secret is None:
                c.execute("DELETE FROM meta WHERE key=?", (meta,))
            else:
                db.set_meta(c, meta, mail.encrypt_secret(secret))
        for target, pw in ch.credentials.items():
            temp = int(time.time()) if target in ch.temporary else 0
            c.execute("INSERT INTO credentials(user_id,pw_hash,temp_set) VALUES(?,?,?) ON CONFLICT(user_id) DO UPDATE SET "
                      "pw_hash=excluded.pw_hash, fails=0, lock_until=0, temp_set=excluded.temp_set",
                      (target, auth.hash_password(pw), temp))
            if temp and target != uid:
                # a manager's temporary password is also the way back from a lost phone: the authenticator app goes
                # with it, and the person adds it again
                c.execute("DELETE FROM mfa_totp WHERE user_id=?", (target,))
                c.execute("DELETE FROM mfa_pending_totp WHERE user_id=?", (target,))
        for target in ch.logout_users:
            if target != uid:
                auth.end_user_sessions(c, target)
        if uid in ch.credentials and keep_session:
            # a new password ends the other sessions of the same person
            c.execute("DELETE FROM sessions WHERE user_id=? AND token_hash<>?", (uid, keep_session))
        removed = {x for x in ch.logout_users if x not in users(master)}
        for target in removed:
            c.execute("DELETE FROM credentials WHERE user_id=?", (target,))
            c.execute("DELETE FROM personal WHERE user_id=?", (target,))
            c.execute("DELETE FROM mfa_totp WHERE user_id=?", (target,))
            c.execute("DELETE FROM mfa_pending_totp WHERE user_id=?", (target,))
        # the server's own record of every change, whatever the page wrote (bank directive 364, section 61.7)
        for coll, op, rid, *rest in ch.changes[:100]:
            vars_ = {"k": coll, "op": op, "id": str(rid)[:120]}
            if rest and rest[0]:
                vars_["f"] = rest[0]  # which fields of the person changed
            if len(rest) > 1 and rest[1]:
                vars_.update(rest[1])
            # what the line is about, by name at the time (a post's title, a person, a unit, a path item...), so the
            # line says what changed and still reads well after the thing is gone
            # 
            sub = _log_subject(master, coll, str(rid), base if isinstance(base, dict) else None)
            if sub:
                vars_["t"] = sub[:80]
            db.audit(c, actor, "ev.change", vars_, ip)
        for key, vars_ in ch.audit:
            db.audit(c, actor, key, vars_, ip)
        for target, kind, vars_ in ch.mails:
            if not mail.allowed(master, kind):
                continue
            sub, body, html = mail.compose(master, target, kind, brand_name, **vars_)
            mail_ids.append(mail.queue_mail(c, target.get("email"), sub, body, html))
        if ch.touched or ch.personal or ch.credentials or ch.audit or ch.secrets:
            db.set_meta(c, "version", db.version() + 1)
    state["kept"] = True
    from . import orgset
    orgset.forget()
    for mid in mail_ids:
        mail.kick(mid)
    return True, []


def delete_self(uid, confirm, ip):
    """An account deleted by its owner (when the organization allows it).

    The posts go to "deleted account" or are removed, as the settings say.
    Answers and comments always stay, without the name."""
    with SAVE_LOCK:
        return _delete_self(uid, confirm, ip)


def _delete_self(uid, confirm, ip):
    master = db.load_master()
    u = users(master).get(uid)
    org = master.get("org", {})
    if not u:
        return "no-user"
    if not org.get("selfDelete"):
        return "srv.selfDelOff"
    if (confirm or "").strip() != u.get("username"):
        return "gd.typeWrong"
    others = [a for a in master.get("assign", []) if a.get("role") == "sys_admin" and a.get("user") != uid
              and not users(master).get(a.get("user"), {}).get("blocked")]
    if any(a.get("user") == uid and a.get("role") == "sys_admin" for a in master.get("assign", [])) and not others:
        return "users.lastAdmin"
    gone = mail.t("en", "gd.gone")  # the page shows it in the reader's language
    name = u.get("display")
    if org.get("delContent") == "anon":
        for p in master.get("extra", []):
            if p.get("byId") == uid:
                p["by"] = gone
                p.pop("byId", None)
    else:
        master["extra"] = [p for p in master.get("extra", []) if p.get("byId") != uid]
    for lst in master.get("answers", {}).values():
        for a in lst:
            if isinstance(a, dict) and a.get("byId") == uid:
                a["by"] = gone
                a.pop("byId", None)
    for lst in master.get("comments", {}).values():
        for c in lst:
            if isinstance(c, list) and len(c) >= 3 and c[2] == uid:
                c[0] = gone
                c[2] = ""
    master.get("inbox", {}).pop(name, None)
    master["assign"] = [a for a in master.get("assign", []) if a.get("user") != uid]
    master["mentor"] = {k: v for k, v in (master.get("mentor") or {}).items() if v != uid}
    for k in BY_USER:
        master.get(k, {}).pop(uid, None)
    master["users"] = [x for x in master.get("users", []) if x.get("id") != uid]
    with db.tx() as c:
        db.save_master(c, master, ["extra", "answers", "comments", "inbox", "assign", "users", *BY_USER])
        c.execute("DELETE FROM credentials WHERE user_id=?", (uid,))
        c.execute("DELETE FROM personal WHERE user_id=?", (uid,))
        auth.end_user_sessions(c, uid)
        db.audit(c, None, "ev.selfDel", {}, ip)
        db.set_meta(c, "version", db.version() + 1)
    return None


# ---------------------------------------------------------------- who may open a file

_media_index = {"v": -1, "map": {}}
_MEDIA_URL = re.compile(r"/api/media/([\w-]{10,40})")


def _index_media(m):
    """Map every stored file to where it is used. Each place also says who wrote it there, because a place grants
    a file only when the person who uploaded the file could have put it there (may_open_media)."""
    idx = {}

    def add(blob, ctx):
        for mid in _MEDIA_URL.findall(json.dumps(blob, ensure_ascii=False)):
            idx.setdefault(mid, set()).add(ctx)
    for p in m.get("extra", []):
        add(p, ("post", p.get("id"), None))
    for k in BY_POST:
        for pid, v in (m.get(k) or {}).items():
            if k == "answers" and isinstance(v, list):
                for a in v:
                    add(a, ("item", pid, a.get("byId") if isinstance(a, dict) else None))
            elif k == "comments" and isinstance(v, list):
                for c in v:
                    add(c, ("item", pid, c[2] if isinstance(c, list) and len(c) > 2 else None))
            else:
                add(v, ("post", pid, None))
    for uid, v in (m.get("pnotes") or {}).items():
        add(v, ("person", uid, None))
    for uid, v in (m.get("pextra") or {}).items():
        add(v, ("person", uid, None))
    for u in m.get("users", []):
        if isinstance(u, dict):
            add(u, ("user", u.get("id"), None))
    for k in ("logos", "org", "cats", "units"):
        add(m.get(k), ("org", None, None))
    for d in m.get("drills") or []:
        if isinstance(d, dict):
            add(d, ("drill", d.get("id"), None))
    return idx


def stage_ids(m):
    """The stages of onboarding the organization set (each organization sets its own
    timeline), or the first day, week and month."""
    st = (m.get("org") or {}).get("stages")
    if isinstance(st, list) and st:
        return tuple(x.get("id") for x in st if isinstance(x, dict) and x.get("id"))
    return ("day", "week", "month")


def stages_ok(st):
    if st is None:
        return True
    if not isinstance(st, list) or not 1 <= len(st) <= 12:
        return False
    ids = set()
    for x in st:
        if not isinstance(x, dict) or set(x) - {"id", "he", "en", "goalHe", "goalEn", "day"}:
            return False
        sid = x.get("id")
        if not (isinstance(sid, str) and re.fullmatch(r"[a-z0-9]{1,16}", sid)) or sid in ids:
            return False
        ids.add(sid)
        he, en = str(x.get("he") or "").strip(), str(x.get("en") or "").strip()
        if not (he or en) or len(he) > 60 or len(en) > 60:
            return False
        if len(str(x.get("goalHe") or "")) > 300 or len(str(x.get("goalEn") or "")) > 300:
            return False
        d = x.get("day")
        if d is not None and not (isinstance(d, int) and not isinstance(d, bool) and 0 <= d <= 400):
            return False
    return True


def _placed_by_owner(m, owner, kind, ref, author):
    """Could the person who uploaded the file have put it in this place? A link to someone else's file pasted into
    your own post or profile is not a way to open it."""
    if not owner:
        return True  # stored by the system (an import with no uploader)
    us = users(m)
    ou = us.get(owner)
    if kind == "post":
        p = post_by_id(m, ref)
        if not p:
            return False
        return p.get("byId") == owner or bool(ou and can_edit_post(m, ou, p))
    if kind == "item":
        return author == owner
    if kind == "person":
        return ref == owner or bool(ou and related(m, owner, ref))
    if kind == "user":
        target = us.get(ref)
        return ref == owner or bool(ou and target and manages(m, owner, target))
    if kind in ("org", "drill"):
        from . import practice
        return bool(ou) and (is_admin(m, owner) or practice.can_build(m, owner))
    return False


def may_open_media(uid, mid, owner):
    v = db.version()
    if _media_index["v"] != v:
        _media_index["map"] = _index_media(db.master_ro())
        _media_index["v"] = v
    m = db.master_ro()
    u = users(m).get(uid)
    if not u:
        return False
    if owner and owner == uid:
        return True  # your own upload
    places = _media_index["map"].get(mid)
    if not places:
        return False  # uploaded but not used anywhere yet: only the uploader
    for kind, ref, author in places:
        if not _placed_by_owner(m, owner, kind, ref, author):
            continue
        if kind in ("org", "user", "drill"):
            return True
        if kind in ("post", "item") and can_see(m, u, post_by_id(m, ref)):
            return True
        if kind == "person" and (ref == uid or (m.get("mentor") or {}).get(ref) == uid
                                 or manages(m, uid, users(m).get(ref) or {"id": ref, "units": []})):
            return True
    return False
