"""A fresh data folder with a public network that has people and posts in it: the administrator, an editor and four
members from different companies, and the demo's posts spread over the fields. Everyone has the same password.

  KOHAI_DATA=/tmp/x KOHAI_KIND=public python3 tests/e2e/prep_pub.py PASSWORD
"""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
import copy, json
from app import auth, config, db, pubnet, seed
pw = sys.argv[1]
assert pubnet.kind() == "public", "run with KOHAI_KIND=public"
seed.ensure_initialized("Example Field Services", "he", "admin@kohai.example")
posts = [copy.deepcopy(p) for p in json.loads((config.WEB_DIR / "demo.json").read_text(encoding="utf-8"))["POSTS"] if not p.get("public")]
m = db.load_master()
fids = [x["id"] for x in pubnet.fields(m)]
PEOPLE = (("dana", "דנה לוי", "מנהלת צוות שטח", "צפון תקשורת", 0, "editor"), ("yossi", "Yossi Cohen", "Cabling installer", "Cohen Networks", 0, "member"),
          ("noa", "נועה ברק", "חשמלאית", "ברק חשמל", 1, "member"), ("eli", "Eli Mizrahi", "HVAC installer", "", 2, "member"),
          ("ron", "רון אדלר", "מתקין מצלמות", "אדלר מיגון", 3, "member"))
admin = m["users"][0]
admin.update(mustChange=False, toured=1, verified=True)
names = {}
for i, (un, name, role, company, f, perm) in enumerate(PEOPLE, 2):
    u = {"id": f"p{i}", "username": un, "display": name, "email": un + "@example.com", "phone": "", "units": [], "region": "",
         "mustChange": False, "blocked": False, "lang": "he", "theme": "", "mode": "", "toured": 1, "company": company,
         "role": role, "field": fids[f % len(fids)], "verified": True}
    m["users"].append(u)
    m["assign"].append({"user": u["id"], "role": "member", "scope": "org"})
    if perm == "editor":
        m["assign"].append({"user": u["id"], "role": "editor", "scope": "org"})
    names[name] = u
for n, p in enumerate(posts):
    for k in ("unit", "region", "units"):
        p.pop(k, None)
    p.update(public=True, vis="public", field=fids[n % min(4, len(fids))])
if posts:
    m["extra"] = posts
# what each person shows (app/pubnames.py): Yossi the full name, Noa no name, Ron hides the company, and Dana
# and Eli keep the default (first name and initial). One post and one answer are without a name.
for name, pv in (("Yossi Cohen", {"name": "full"}), ("נועה ברק", {"name": "hidden"}), ("רון אדלר", {"company": 0})):
    names[name]["priv"] = pv
for p in posts:
    w = names.get(p.get("by"))
    if w:
        p.update(byId=w["id"], role=w["role"], company=w["company"])
    if p["id"] == "i1":
        p["anon"] = True
    if p["id"] == "f1":
        w = names["רון אדלר"]
        p.update(by=w["display"], byId=w["id"], role=w["role"], company=w["company"])
if posts:
    y, n, e, r = (names[k] for k in ("Yossi Cohen", "נועה ברק", "Eli Mizrahi", "רון אדלר"))
    m["comments"] = {"g1": [[n["display"], "עבד לי גם במדפסת ישנה.", n["id"]], [y["display"], "Worked on the second try.", y["id"]],
                            [e["display"], "Thanks, saved me a visit.", e["id"]]]}
    m["answers"] = {"q1": [{"id": "a1", "by": e["display"], "byId": e["id"], "text": "Check the breaker first.", "d": "2.12.2026", "votes": 0},
                           {"id": "a2", "by": r["display"], "byId": r["id"], "text": "אצלנו זה היה הכבל.", "d": "3.12.2026", "votes": 0, "anon": True}]}
m["org"].update(smtpHost="127.0.0.1", smtpPort="1", smtpSec="starttls", maxTabs=0)
h = auth.hash_password(pw)
with db.tx() as c:
    for u in m["users"][1:]:
        c.execute("INSERT INTO credentials(user_id,pw_hash,temp_set) VALUES(?,?,0)", (u["id"], h))
    db.save_master(c, m, ["users", "assign", "org"] + (["extra", "comments", "answers"] if posts else []))
    c.execute("UPDATE credentials SET pw_hash=?, temp_set=0", (h,))
    db.set_meta(c, "version", db.version() + 1)
print("ready", len(m["users"]), "people", len(posts), "posts")
