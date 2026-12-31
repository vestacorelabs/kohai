"""A fresh data folder with an empty organization (as after a real install): only the administrator,
with a known password that does not have to be changed.

  KOHAI_DATA=/tmp/x python3 tests/e2e/prep_empty.py PASSWORD
"""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
from app import auth, db, seed
pw = sys.argv[1]
seed.ensure_initialized("Example Field Services", "he", "admin@kohai.example")
m = db.load_master()
for u in m["users"]:
    u["mustChange"] = False
m["org"]["maxTabs"] = 0  # tests open many pages of one account
if os.environ.get("KOHAI_KIND") == "public":  # sign-up opens only with a published policy and a mail server
    m["org"].update(privacyPolicy={"on": True, "ack": True}, smtpHost="127.0.0.1", smtpPort="1", smtpSec="starttls")
with db.tx() as c:
    db.save_master(c, m, ["users", "org"])
    c.execute("UPDATE credentials SET pw_hash=?, temp_set=0", (auth.hash_password(pw),))
    db.set_meta(c, "version", db.version() + 1)
print("ready")
