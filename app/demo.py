"""Optional sample organization, taken from the demo (people, units, posts, answers, onboarding).

Used by `install.sh --demo` to try the system with content. Every sample person
gets the same temporary password and must change it at the first sign-in.
"""
import copy
import time

from . import auth, db, sample, seed

SKIP_USER_KEYS = {"pw", "fails", "lockUntil", "link"}


def load_demo(password: str | None = None, lang: str = "en") -> str:
    src = sample.source(lang)
    d = copy.deepcopy(src["D"])
    users = [u for u in d["users"] if u.get("origin") != "public"]
    keep = {u["id"] for u in users}
    for u in users:
        for k in SKIP_USER_KEYS:
            u.pop(k, None)
        u["mustChange"] = True
    org = d["org"]
    org.update({"pubBrowse": 0, "pubPost": 0})
    posts = []
    for p in src["POSTS"]:
        if p.get("public"):
            continue
        p = copy.deepcopy(p)
        p.setdefault("vis", "org")
        posts.append(p)
    pids = {p["id"] for p in posts}
    master = {
        "org": org, "units": d["units"], "regions": d["regions"], "roles": d["roles"], "users": users,
        "assign": [a for a in d["assign"] if a["user"] in keep],
        "onboard": {k: v for k, v in d.get("onboard", {}).items() if k in keep},
        "mentor": {k: v for k, v in d.get("mentor", {}).items() if k in keep},
        "misses": [], "extra": posts,
        "answers": {k: v for k, v in src["ANS"].items() if k in pids},
        "comments": {k: v for k, v in src["COMMENTS"].items() if k in pids},
        "accept": {k: v for k, v in src["ACC"].items() if k in pids},
        "reviews": [r for r in d.get("reviews", []) if r.get("post") in pids],
        "cats": d.get("cats", seed.CATS), "pcat": {k: v for k, v in d.get("pcat", {}).items() if k in pids},
        "path": src["PATH"], "seq": 1000, "v8": 1, "v9": 1, "v10": 1, "v11": 1,
    }
    from . import store
    store.migrate(master)  # who wrote what, by id
    pw = password or seed.temp_password()
    h = auth.hash_password(pw)
    with db.tx() as c:
        c.execute("DELETE FROM collections")
        c.execute("DELETE FROM credentials")
        c.execute("DELETE FROM sessions")
        c.execute("DELETE FROM personal")
        db.save_master(c, master, master.keys())
        for u in users:
            c.execute("INSERT INTO credentials(user_id,pw_hash,temp_set) VALUES(?,?,?)", (u["id"], h, int(time.time())))
        db.set_meta(c, "version", db.version() + 1)
        db.set_meta(c, "initialized", 1)
        db.audit(c, None, "ev.install", {"x": "demo"})
    return pw
