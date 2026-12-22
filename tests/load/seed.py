"""KOHAI_PEOPLE people (default 200) in 5 units and 300 posts, written straight into a fresh database (no password changes needed)."""
import os, sys, random, time
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))  # the project folder
from app import auth, db, seed, store
seed.ensure_initialized("Load Org", "he", "admin@load.test")
m = db.load_master()
m["units"] = [{"id": "u1", "name": {"en": "Top", "he": "ראשי"}, "parent": None}] + \
    [{"id": f"u{i}", "name": {"en": f"Team {i}", "he": f"צוות {i}"}, "parent": "u1"} for i in range(2, 7)]
users, assign = [m["users"][0]], [{"user": "p1", "role": "sys_admin", "scope": "org"}]
m["users"][0]["mustChange"] = False
for i in range(2, 2 + int(os.environ.get("KOHAI_PEOPLE", "200"))):
    unit = f"u{2 + i % 5}"
    users.append({"id": f"p{i}", "username": f"user{i}", "display": f"Tech {i}", "email": f"user{i}@load.test", "phone": "",
                  "units": [unit], "region": "", "mustChange": False, "blocked": False, "lang": "device", "theme": "material", "mode": "device", "toured": 1})
    assign.append({"user": f"p{i}", "role": "member", "scope": "org"})
    if i % 40 == 0:
        assign.append({"user": f"p{i}", "role": "unit_admin", "scope": unit})
m["users"], m["assign"] = users, assign
body = "שלב 1. מדפיסים דף הגדרות ומחפשים את השורה IPv4.\n" * 20
m["extra"] = [{"id": f"g{i}", "type": "guide", "lang": "he", "title": f"מדריך {i}", "body": body, "tags": ["מדפסות"],
               "unit": f"u{2 + i % 5}", "vis": "org" if i % 3 else "unit", "by": f"Tech {2 + i % 200}", "byId": f"p{2 + i % 200}",
               "d": "1.12.2026"} for i in range(300)]
m["answers"], m["comments"] = {}, {}
h = auth.hash_password("Load-Test-Pass-2026")
with db.tx() as c:
    db.save_master(c, m, m.keys())
    c.execute("DELETE FROM credentials")
    for u in users:
        c.execute("INSERT INTO credentials(user_id,pw_hash,temp_set) VALUES(?,?,0)", (u["id"], h))
    db.set_meta(c, "version", db.version() + 1)
print("seeded", len(users), "people,", len(m["extra"]), "posts")
