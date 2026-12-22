"""Notifications (B8) and the emails that go with them (B7).

The server writes notifications itself, from changes it already checked and saved. The page only marks
them as read (D.nread, like before). Who gets what:

  comment    a comment on my post                      -> the writer of the post
  answer     an answer to my question                  -> the person who asked
  accepted   my answer was marked as the one that worked -> the person who answered
  taskWait   a new hire sent a task for approval       -> the mentor
  taskOk     the mentor approved my task               -> the new hire
  taskBack   the mentor sent my task back with a note  -> the new hire

Each person chooses in Profile, Settings, which kinds ring the bell, and whether they also come by
email: no, right away, or a weekly summary. Editors and managers also get the weekly list of searches
that found nothing (knowledge gaps), unless they turn it off.
"""
import json
import time

from . import db, mail

PREF = {"comment": "comment", "answer": "answer", "accepted": "accepted",
        "taskWait": "task", "taskOk": "task", "taskBack": "task", "sureWrong": "task", "secAlert": "task",
        "drillSet": "task", "reviewWait": "task", "reviewSoft": "task", "reviewReply": "task", "reviewOk": "task", "reviewBack": "task",
        "contact": "task", "postWait": "task"}
# practice sent to someone has an email too: it is a task given to them, like a task in onboarding
NO_MAIL = {"contact", "postWait", "sureWrong", "secAlert", "reviewWait", "reviewSoft", "reviewReply", "reviewOk", "reviewBack"}  # the bell only: the mentor sees it in "what to check today" on the onboarding page
ICON = {"comment": "chat", "answer": "forum", "accepted": "verified",
        "taskWait": "pending_actions", "taskOk": "task_alt", "taskBack": "undo", "sureWrong": "priority_high", "secAlert": "gpp_maybe",
        "drillSet": "assignment", "reviewWait": "rate_review", "reviewSoft": "rate_review", "reviewReply": "chat", "reviewOk": "task_alt", "reviewBack": "undo",
        "contact": "support_agent", "postWait": "hourglass_top"}
KEEP = 60  # newest notifications each person gets with the data
NOTIFDEF = {"comment": 1, "answer": 1, "accepted": 1, "newtag": 1, "task": 1, "mail": "off", "gaps": 1}


def prefs(user, master=None):
    p = dict(NOTIFDEF)
    org = (master or {}).get("org") or {}
    if org.get("mailDef") in ("off", "now", "day", "week"):
        p["mail"] = org["mailDef"]  # the organization default, until the person chooses
    if isinstance(user.get("notif"), dict):
        p.update(user["notif"])
    return p


def _cap(master):
    try:
        n = int(((master.get("org") or {}).get("mailCap")) if ((master.get("org") or {}).get("mailCap")) is not None else 10)
    except (TypeError, ValueError):
        n = 10
    return n if n in (0, 5, 10, 20) else 10


def _title(master, item, lang):
    """The name of a path item or a post, in the reader's language."""
    if not isinstance(item, dict):
        return ""
    if item.get("ref"):
        p = next((x for x in master.get("extra", []) if x.get("id") == item["ref"]), None)
        return (p or {}).get("title", "")
    return item.get(lang) or item.get("en") or item.get("he") or ""


def _path_item(master, uid, item_id):
    for it in (master.get("path") or []) + list((master.get("pextra") or {}).get(uid, []) or []):
        if isinstance(it, dict) and it.get("id") == item_id:
            return it
    return None


def events(master, actor_id, base, new, keys):
    """(target user id, kind, vars) for what this save did. Called after the save was checked."""
    from .store import post_by_id, users
    us = users(master)
    actor = us.get(actor_id) or {}
    who = actor.get("display", "")
    from . import pubnames, pubnet
    public = pubnet.is_public()
    if public:
        # a public network: the name the person chose to show; "" is read as "a member" (pubnames.py)
        who = pubnames.note_name(actor)
    out = []

    def add(target, kind, **v):
        if not target or target == actor_id:
            return
        u = us.get(target)
        if not u or u.get("blocked") or u.get("del"):
            return
        out.append((target, kind, v))

    if "comments" in keys:
        old, cur = base.get("comments") or {}, new.get("comments") or {}
        for pid, lst in cur.items():
            have = len(old.get(pid) or [])
            for c in (lst or [])[have:]:
                if isinstance(c, list) and len(c) > 1:
                    p = post_by_id(master, pid)
                    if p:
                        add(p.get("byId"), "comment", n=who, x=p.get("title", ""), q=str(c[1])[:300], post=pid)
    if "answers" in keys:
        old, cur = base.get("answers") or {}, new.get("answers") or {}
        for qid, lst in cur.items():
            had = {a.get("id") for a in (old.get(qid) or []) if isinstance(a, dict)}
            for a in lst or []:
                if isinstance(a, dict) and a.get("id") not in had:
                    p = post_by_id(master, qid)
                    if p:
                        add(p.get("byId"), "answer", n="" if public and a.get("anon") else who, x=p.get("title", ""),
                            q=str(a.get("text", ""))[:300], post=qid)
    if "accept" in keys:
        old, cur = base.get("accept") or {}, new.get("accept") or {}
        for qid, aid in cur.items():
            if aid and aid != old.get(qid):
                p = post_by_id(master, qid)
                ans = next((a for a in (master.get("answers") or {}).get(qid, []) if isinstance(a, dict) and a.get("id") == aid), None)
                if p and ans:
                    add(ans.get("byId"), "accepted", n="" if public and p.get("anon") else who, x=p.get("title", ""), post=qid)
    if "onboard" in keys:
        old, cur = base.get("onboard") or {}, new.get("onboard") or {}
        notes = master.get("pnotes") or {}
        for uid in set(old) | set(cur):
            a, b = old.get(uid) or {}, cur.get(uid) or {}
            for item in set(a) | set(b):
                before, after = a.get(item), b.get(item)
                if before == after:
                    continue
                it = _path_item(master, uid, item)
                if it is None:
                    continue
                rec = (notes.get(uid) or {}).get(item) or {}
                if after == "wait" and uid == actor_id:
                    add((master.get("mentor") or {}).get(uid), "taskWait", n=who, item=item, owner=uid,
                        q=str(rec.get("note") or "")[:300])
                elif before == "wait" and after == "done":
                    add(uid, "taskOk", m=who, item=item, owner=uid)
                elif before == "wait" and after is None:
                    add(uid, "taskBack", m=who, item=item, owner=uid, q=str(rec.get("fb") or "")[:300])
    return out


def store_events(c, master, evs, brand_name):
    """Inside the save's transaction: the bell, and an email now for whoever asked for it. Returns mail ids."""
    from .store import users
    us = users(master)
    now = int(time.time())
    mail_ids = []
    for target, kind, v in evs:
        u = us.get(target) or {}
        pr = prefs(u, master)
        if not pr.get(PREF[kind], 1):
            continue
        c.execute("INSERT INTO notes(user_id,ts,kind,vars,mailed) VALUES(?,?,?,?,?)",
                  (target, now, kind, json.dumps(v, ensure_ascii=False), 0))
        if pr.get("mail") == "now" and u.get("email") and kind not in NO_MAIL and mail.allowed(master, kind):
            cap = _cap(master)
            sent = c.execute("SELECT COUNT(*) FROM notes WHERE user_id=? AND mailed=1 AND ts>?", (target, now - 86400)).fetchall()[0][0]
            if cap and sent >= cap:
                # past the daily limit: it waits for the next daily summary (mailed=2)
                c.execute("UPDATE notes SET mailed=2 WHERE rowid=last_insert_rowid()")
                continue
            mid = _mail_one(c, master, u, kind, v, brand_name)
            if mid:
                mail_ids.append(mid)
                c.execute("UPDATE notes SET mailed=1 WHERE rowid=last_insert_rowid()")
    # keep the table small: the newest KEEP per person, and nothing older than a year
    for target in {e[0] for e in evs}:
        c.execute("DELETE FROM notes WHERE user_id=? AND id NOT IN (SELECT id FROM notes WHERE user_id=? ORDER BY id DESC LIMIT ?)",
                  (target, target, KEEP * 2))
    c.execute("DELETE FROM notes WHERE ts<?", (now - 365 * 86400,))
    return mail_ids


def _vars_for(master, user, kind, v):
    """What the email template needs, in the reader's language."""
    lang = mail.user_lang(master, user)
    out = {k: v[k] for k in ("n", "m", "x") if k in v}
    if "n" in out:
        out["n"] = _who(v, lang)
    if v.get("item"):
        out["x"] = _title(master, _path_item(master, v.get("owner"), v["item"]), lang)
    return out


def _who(v, lang):
    """The name in a notification. On a public network an empty one is someone who shows no name, or an answer
    without a name: "an anonymous user" in the reader's language (pubnames.py)."""
    n = v.get("n", "")
    if n == "" and "n" in v:
        from . import pubnet
        if pubnet.is_public():
            return mail.t(lang, "pv.anonWho")
    return n


def _link(kind, v):
    if v.get("post"):
        return "?page=post&id=" + v["post"]
    if kind.startswith("task") or kind == "sureWrong":
        return "#onboarding"
    if kind in ("drillSet", "reviewWait", "reviewSoft", "reviewReply", "reviewOk", "reviewBack"):
        return "?page=learn"
    return ""


def _mail_one(c, master, user, kind, v, brand_name):
    sub, body, html = mail.compose(master, user, kind, brand_name, quote=v.get("q") or "",
                                   path=_link(kind, v), **_vars_for(master, user, kind, v))
    return mail.queue_mail(c, user.get("email"), sub, body, html)


def for_view(uid, master):
    """The newest notifications of one person, as the page shows them."""
    rows = db.q("SELECT id,ts,kind,vars FROM notes WHERE user_id=? ORDER BY id DESC LIMIT ?", (uid, KEEP))
    out = []
    for nid, ts, kind, raw in rows:
        try:
            v = json.loads(raw)
        except ValueError:
            continue
        if v.get("item"):
            it = _path_item(master, v.get("owner"), v["item"])
            v["x_he"], v["x_en"] = _title(master, it, "he"), _title(master, it, "en")
        out.append({"id": f"sn{nid}", "ts": ts, "k": kind, "v": v})
    return out


# ---------------------------------------------------------------- weekly emails

WEEK = 7 * 86400


def weekly(brand_name, now=None):
    """Once a week: a summary to whoever chose "weekly summary", and the knowledge gaps to editors and
    managers. Returns how many emails were queued. Safe to call often: it runs once per 7 days."""
    now = int(now or time.time())
    last = int(db.get_meta("weekly_at", "0") or 0)
    if not last:  # a new installation: the first week starts now
        with db.tx() as c:
            db.set_meta(c, "weekly_at", now)
        return 0
    if now - last < WEEK:
        return 0
    master = db.master_ro()
    from .store import has, users
    mail_ids = []
    gaps = _gaps(master)
    with db.tx() as c:
        db.set_meta(c, "weekly_at", now)
        for u in users(master).values():
            if u.get("blocked") or u.get("del") or not u.get("email"):
                continue
            pr = prefs(u, master)
            if pr.get("mail") == "week" and mail.allowed(master, "digest"):
                rows = c.execute("SELECT id,kind,vars FROM notes WHERE user_id=? AND ts>? AND mailed=0 ORDER BY id DESC LIMIT 30",
                                 (u["id"], now - WEEK)).fetchall()
                if rows:
                    lang = mail.user_lang(master, u)
                    lst = []
                    for _, kind, raw in rows:
                        v = json.loads(raw)
                        vv = _vars_for(master, u, kind, v)
                        lst.append((mail.t(lang, f"nts.{kind}", **{k: vv.get(k, "") for k in ("n", "m", "x")}), ""))
                    sub, body, html = mail.compose(master, u, "digest", brand_name, n=len(rows), items=lst)
                    mail_ids.append(mail.queue_mail(c, u["email"], sub, body, html))
                    c.execute("UPDATE notes SET mailed=1 WHERE user_id=? AND ts>?", (u["id"], now - WEEK))
            to_admins = ((master.get("org") or {}).get("gapsTo") == "admin")
            who_ok = has(master, u["id"], "admin") or (not to_admins and has(master, u["id"], "curate"))
            if gaps and who_ok and mail.allowed(master, "gaps"):  # the organization decides
                sub, body, html = mail.compose(master, u, "gaps", brand_name, n=len(gaps), items=[(q, "") for q, _ in gaps[:15]])
                mail_ids.append(mail.queue_mail(c, u["email"], sub, body, html))
        db.set_meta(c, "gaps_seen", json.dumps(sorted(set(master.get("misses") or []))[-1000:], ensure_ascii=False))
    for mid in mail_ids:
        mail.kick(mid)
    return len([m for m in mail_ids if m])


def _gaps(master):
    """Searches that found nothing and were not in last week's list. The page keeps them as text only."""
    seen = set(json.loads(db.get_meta("gaps_seen", "[]") or "[]"))
    counts = {}
    for q in master.get("misses") or []:
        if isinstance(q, str) and q not in seen:
            counts[q] = counts.get(q, 0) + 1
    return sorted(counts.items(), key=lambda x: -x[1])


DAY = 86400


def _hour(master):
    try:
        h = int((master.get("org") or {}).get("digestHour", 8))
    except (TypeError, ValueError):
        h = 8
    return h if 0 <= h <= 23 else 8


def daily(brand_name, now=None):
    """Once a day, at the summary hour: a summary to whoever chose "daily summary", and to people on "right away"
    whose notifications passed the daily limit. Safe to call often. Returns how many emails were queued."""
    now = int(now or time.time())
    master = db.master_ro()
    lt = time.localtime(now)
    if lt.tm_hour < _hour(master):
        return 0
    today = time.strftime("%Y-%m-%d", lt)
    if db.get_meta("daily_on") == today:
        return 0
    from .store import users
    mail_ids = []
    with db.tx() as c:
        db.set_meta(c, "daily_on", today)
        if not mail.allowed(master, "digestDay"):
            return 0
        for u in users(master).values():
            if u.get("blocked") or u.get("del") or not u.get("email"):
                continue
            mode = prefs(u, master).get("mail")
            if mode == "day":
                rows = c.execute("SELECT id,kind,vars FROM notes WHERE user_id=? AND ts>? AND mailed IN (0,2) ORDER BY id DESC LIMIT 30",
                                 (u["id"], now - DAY - 3600)).fetchall()
            elif mode == "now":
                rows = c.execute("SELECT id,kind,vars FROM notes WHERE user_id=? AND mailed=2 ORDER BY id DESC LIMIT 30",
                                 (u["id"],)).fetchall()
            else:
                continue
            if not rows:
                continue
            lang = mail.user_lang(master, u)
            lst = []
            for _, kind, raw in rows:
                vv = _vars_for(master, u, kind, json.loads(raw))
                lst.append((mail.t(lang, f"nts.{kind}", **{k: vv.get(k, "") for k in ("n", "m", "x")}), ""))
            sub, body, html = mail.compose(master, u, "digestDay", brand_name, n=len(rows), items=lst)
            mail_ids.append(mail.queue_mail(c, u["email"], sub, body, html))
            c.execute(f"UPDATE notes SET mailed=1 WHERE id IN ({','.join(str(r[0]) for r in rows)})")
    for mid in mail_ids:
        mail.kick(mid)
    return len([m for m in mail_ids if m])


# ---------------------------------------------------------------- light feed for the app and the page

def feed(uid, master, after=0):
    """Notifications newer than `after` (a numeric id), already written in the reader's language,
    plus how many are still unread. The Android app polls this instead of the whole data."""
    user = store_users(master).get(uid) or {}
    lang = mail.user_lang(master, user)
    read = set(((master.get("nread") or {}).get(uid)) or [])
    items, unread = [], 0
    for n in for_view(uid, master):
        num = int(n["id"][2:])
        v = n["v"]
        if n["id"] not in read:
            unread += 1
        if num <= after:
            continue
        x = v.get("x_" + lang) or v.get("x") or v.get("x_he") or v.get("x_en") or ""
        items.append({"id": n["id"], "n": num, "ts": n["ts"], "k": n["k"],
                      "text": mail.t(lang, "nts." + n["k"], n=_who(v, lang), m=v.get("m", ""), x=x),
                      "link": _link(n["k"], v), "read": n["id"] in read,
                      # the details a notification opens with in the app (a message to the admins: who and what)
                      "from": v.get("from", ""), "who": _who(v, lang), "x": x})
    return {"items": items, "unread": unread, "last": max([i["n"] for i in items] + [after])}


def store_users(master):
    return {u.get("id"): u for u in (master.get("users") or [])}
