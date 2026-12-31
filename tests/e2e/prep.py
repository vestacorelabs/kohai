"""A fresh data folder with the demo organization, where everyone has the same password and nobody must change it.

  KOHAI_DATA=/tmp/x python3 tests/e2e/prep.py PASSWORD
"""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
from app import auth, db, demo, seed
pw = sys.argv[1]
seed.ensure_initialized("Example Field Services", "he", "admin@kohai.example")
demo.load_demo(pw)
m = db.load_master()
for u in m["users"]:
    u["mustChange"] = False
    u["toured"] = 1
m["org"].update(smtpHost="127.0.0.1", smtpPort=os.environ.get("TEST_SMTP", "1"), smtpSec="none" if os.environ.get("TEST_SMTP") else "starttls", maxTabs=0)  # maxTabs 0: tests open many pages of one account  # mail is queued (and fails): enough for two-step tests; TEST_SMTP=2525 sends it to a test mail server (flows.py)
h = auth.hash_password(pw)
with db.tx() as c:
    db.save_master(c, m, ["users", "org"])
    c.execute("UPDATE credentials SET pw_hash=?, temp_set=0", (h,))
    db.set_meta(c, "version", db.version() + 1)
print("ready", len(m["users"]), "people")
