"""Demo data for the app screenshots: everyone with one password, no forced change, no mail host."""
import os, sys
sys.path.insert(0, sys.argv[2])
from app import auth, db, demo, seed
pw = sys.argv[1]
seed.ensure_initialized("Example Field Services", "he", "admin@kohai.example")
demo.load_demo(pw)
m = db.load_master()
for u in m["users"]:
    u["mustChange"] = False; u["toured"] = 1
m["org"].update(maxTabs=0)
h = auth.hash_password(pw)
with db.tx() as c:
    db.save_master(c, m, ["users", "org"])
    c.execute("UPDATE credentials SET pw_hash=?, temp_set=0", (h,))
    db.set_meta(c, "version", db.version() + 1)
print("ready", len(m["users"]), [ (u["username"]) for u in m["users"]][:20])
