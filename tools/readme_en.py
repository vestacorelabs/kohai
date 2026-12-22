"""The two pictures at the top of README.md, with everything in English.

The demo data is partly in Hebrew, so a data folder made by tests/e2e/prep.py is first put into English here (names,
titles, tags, the answers of the open question), and then the home page is drawn on a computer and on a phone.

  KOHAI_DATA=/tmp/ken python3 tests/e2e/prep.py Demo-Pass-2026
  KOHAI_DATA=/tmp/ken python3 tools/readme_en.py data
  KOHAI_DATA=/tmp/ken uvicorn app.main:app --port 8613 &
  python3 tools/readme_en.py shoot http://localhost:8613
"""
import os
import sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))

NAMES = {"דנה לוי": "Dana Levi", "נועה ברק": "Noa Barak", "רון אדלר": "Ron Adler", "מנהל המערכת": "System Admin"}
POSTS = {
    "g1": {"title": "Connect a network printer by its IP address", "when": "When a new printer does not show up on the computer by itself.", "tags": ["Printers", "Windows"]},
    "q1": {"title": "Card reader not recognized after a Windows update. Anyone seen this?", "tags": ["Card readers", "Updates"]},
    "i1": {"title": "Blue screen after a network card driver update", "tags": ["Windows", "Drivers"]},
    "f1": {"title": "Checklist before opening a new site"},
    "i2": {"title": "Shared printer disappears from the list every morning", "tags": ["Printers"]},
}
ANSWERS = {"q1a": "It happened to us at three branches. The update replaced the driver with Microsoft's generic one. In Device Manager: update the driver, pick from the list, and put the manufacturer's driver back.",
           "q1b": "Without admin rights on the station, open a call with the update's KB number and ask for a remote rollback.",
           "q1c": "Same here. Rolling the driver back fixed it."}


def data():
    from app import db
    m = db.load_master()
    en = lambda n: NAMES.get(n, n)
    for u in m["users"]:
        u["display"] = en(u.get("display"))
    for p in m.get("extra", []):
        p["by"] = en(p.get("by"))
        if p.get("id") in POSTS:
            p.update(POSTS[p["id"]], lang="en")
    for lst in (m.get("answers") or {}).values():
        for a in lst:
            a["by"] = en(a.get("by"))
            if a.get("id") in ANSWERS:
                a.update(text=ANSWERS[a["id"]], lang="en")
    for lst in (m.get("comments") or {}).values():
        for c in lst:
            if isinstance(c, list) and c:
                c[0] = en(c[0])
    m["org"]["lang"] = "en"
    with db.tx() as c:
        db.save_master(c, m, ["users", "extra", "answers", "comments", "org"])
        db.set_meta(c, "version", db.version() + 1)
    print("data in English:", len(m["users"]), "people", len(m.get("extra", [])), "posts")


def shoot(base):
    from playwright.sync_api import sync_playwright
    out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs", "img")
    with sync_playwright() as p:
        b = p.chromium.launch()
        for name, w, h, scheme, mobile in (("home-desktop", 1200, 750, "light", False), ("home-phone-dark", 390, 844, "dark", True)):
            pg = b.new_context(viewport={"width": w, "height": h}, is_mobile=mobile, color_scheme=scheme,
                               device_scale_factor=2, locale="en-US").new_page()
            pg.goto(base); pg.wait_for_timeout(600)
            pg.fill("#lu", "dana"); pg.fill("#lp", "Demo-Pass-2026"); pg.click('button[onclick="doLogin()"]'); pg.wait_for_timeout(1300)
            pg.evaluate(f"(()=>{{const u=me();u.toured=1;u.lang='en';u.mode='{scheme}';S.L='en';go('home')}})()"); pg.wait_for_timeout(1200)
            hebrew = pg.evaluate("(document.body.innerText.match(/[\\u0590-\\u05FF]+/g)||[]).slice(0,5)")
            pg.screenshot(path=os.path.join(out, name + ".png"))
            print(name, "Hebrew left on the page:", hebrew)


if __name__ == "__main__":
    data() if sys.argv[1] == "data" else shoot(sys.argv[2])
