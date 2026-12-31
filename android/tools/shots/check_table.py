"""The app's content check next to the site's, on the same texts: check_table.py SERVER [TEXTS.json]

  The site's scan() runs in a browser against a running organization server (admin, Demo-Pass-2026); the app's
  Check.scan runs in the shot project (CheckTable.kt). Each text is checked as an organization post and as a public
  one. Prints every text where the two differ, and the count.
  First: python3 state.py SERVER admin Demo-Pass-2026 /tmp/kohai-shots
"""
import json, os, subprocess, sys
from playwright.sync_api import sync_playwright
here = os.path.dirname(os.path.abspath(__file__))
server = sys.argv[1]; src = os.path.abspath(sys.argv[2] if len(sys.argv) > 2 else os.path.join(here, "check_texts.json"))
work = os.environ.get("KOHAI_WORK", "/tmp/kohai-shots"); out = os.path.join(work, "check-app.json")
texts = json.load(open(src, encoding="utf8"))
with sync_playwright() as p:
    b = p.chromium.launch(); pg = b.new_page(); pg.goto(server); pg.wait_for_timeout(600)
    pg.fill("#lu", "admin"); pg.fill("#lp", "Demo-Pass-2026"); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1300)
    pg.evaluate("setLook('lang','he')"); pg.wait_for_timeout(300)
    site = pg.evaluate("(tx)=>tx.map(s=>['org','public'].map(v=>scan(s,v).map(([lv,k,vars])=>lv+' '+k+' '+JSON.stringify(Object.keys(vars||{}).sort().map(x=>[x,String(vars[x])])))))", texts)
    b.close()
r = subprocess.run(["sh", os.path.join(here, "check_table.sh"), src, out]); assert r.returncode == 0, "the app's side did not run: see " + work + "/chk.log"
app = json.load(open(out, encoding="utf8")); bad = 0
for t, s, a in zip(texts, site, app):
    for i, kind in enumerate(("org", "public")):
        if sorted(s[i]) != sorted(a[i]) or s[i] != a[i]:
            bad += 1; print("DIFFERENT", kind, "|", t); print("   site:", s[i]); print("   app :", a[i])
print("texts", len(texts), "checks", len(texts) * 2, "different", bad)
