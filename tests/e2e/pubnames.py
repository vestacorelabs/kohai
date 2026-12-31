"""Names on a public network come from the server as each person chose to show them (app/pubnames.py).
Two things are checked as a member, at a phone's and a computer's size:
  1. the data: no full name of a person who does not show it, and no writer on a post without a name;
  2. the pages: a key ("@p4", "~i1") is never written to the screen, in text or in an attribute people hear or see.

  python3 tests/e2e/pubnames.py http://localhost:8612        (data from tests/e2e/prep_pub.py)
"""
import json
import re
import sys
from playwright.sync_api import sync_playwright
base = sys.argv[1]; bad = 0
HIDDEN = ("דנה לוי", "נועה ברק", "Eli Mizrahi", "רון אדלר")     # yossi shows his full name, the others do not
KEY = re.compile(r"(?<![\w.])[@~](?:p\d+|[a-z]\d+)\b")
SEEN = """()=>{const out=[document.body.innerText];document.querySelectorAll('*').forEach(e=>{for(const a of ['title','aria-label','alt','placeholder','value','data-s'])
 {const v=e.getAttribute&&e.getAttribute(a);if(v)out.push(v)}});return out.join('\\n')}"""
STEPS = [("home", "go('home')")] + [("post " + i, f"openPost('{i}')") for i in ("g1", "q1", "g2", "i1", "f1", "i2")] + \
        [("people", "go('people')"), ("me", "go('me')"), ("saved", "go('saved')"), ("search", "S.q='מדפסת';go('home')")] + \
        [("profile " + k, f"go('home');profileModal('{k}',0,1)") for k in ("@p2", "@p4", "@p5", "@p6", "~i1", "Yossi Cohen")]
with sync_playwright() as p:
    b = p.chromium.launch()
    for user in ("yossi", "noa"):
        for w, h in ((390, 844), (1366, 768)):
            pg = b.new_context(viewport={"width": w, "height": h}, is_mobile=w < 820).new_page(); errs = []
            pg.on("pageerror", lambda e: errs.append(str(e)[:160]))
            pg.goto(base); pg.wait_for_timeout(500); pg.fill("#lu", user); pg.fill("#lp", "Demo-Pass-2026"); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200)
            pg.evaluate("me().toured=1")
            if w == 390:
                data = pg.evaluate("()=>JSON.stringify(D)")
                d = json.loads(data)
                mine = next(u["display"] for u in d["users"] if u["username"] == user)
                leaks = [n for n in HIDDEN if n in data and n != mine]
                anon = [x["id"] for x in d["extra"] if x.get("anon") and x.get("byId") != next(u["id"] for u in d["users"] if u["username"] == user)
                        and (x.get("byId") or not x["by"].startswith("~") or x.get("company") or x.get("role"))]
                if leaks or anon: bad += 1; print(user, "DATA", leaks, anon)
            own = "@" + next(u["id"] for u in json.loads(pg.evaluate("()=>JSON.stringify(D.users)")) if u["username"] == user)
            for name, js in STEPS:
                if name == "profile " + own:
                    continue  # nobody receives their own key
                pg.evaluate(js); pg.wait_for_timeout(450)
                txt = pg.evaluate(SEEN); keys = sorted(set(KEY.findall(txt)))
                if keys or errs: bad += 1; print(user, w, name, "KEYS", keys, errs[:2])
                # and the shown name is there: the short one on the home page, "a member" on a profile without a name
                want = {"home": "דנה ל.", "post g2": "Eli M.", "profile @p4": pg.evaluate("t('pv.anonName')")}.get(name)
                if want and want not in txt: bad += 1; print(user, w, name, "MISSING", want)
                errs.clear()
                pg.evaluate("typeof closeModal==='function'&&closeModal()")
            pg.context.close()
print("public names checked", len(STEPS) * 4, "bad", bad)
