"""A public network must not speak the organization's language (every page, the windows opened
from it and the menus are read as a member and as the administrator, and each text that names an organization, a
unit, an employee, onboarding or "the public network" as another place is printed.

  python3 tests/e2e/pubwords.py http://localhost:8612 [he|en [390|1366 [user ...]]]
"""
import re, sys
from playwright.sync_api import sync_playwright
base = sys.argv[1]; LANGS = (sys.argv[2],) if len(sys.argv) > 2 else ("he", "en"); WIDTHS = (int(sys.argv[3]),) if len(sys.argv) > 3 else (390, 1366); users = sys.argv[4:] or ["dana", "admin"]
WORDS = re.compile(r"ארגונ|ארגון|עובד|יחיד[הות]|חפיפה|חונך|ציבורי|שיחות|טכנאי|מדבק|organization|employee|\bunit|onboard|mentor|public|calls|technician|sticker", re.I)
OK = re.compile(r"רשת ציבורית|שרת ציבורי|public network|public Kohai server|public server|ליחיד|יחידה אחת|עובדת?( גם)? בלי|שעובד|עובדים עליו|לא עובד|עובדת|עבד[ה ]|publish|unit of", re.I)  # the network's own name, and the verb "works"
TXT = r"""(sel)=>{const r=document.querySelector(sel);if(!r)return [];const out=[];const w=document.createTreeWalker(r,NodeFilter.SHOW_TEXT);let n;
 while(n=w.nextNode()){const p=n.parentElement;if(!p||p.closest('.ms,script,style,.card.post,.pcard,article,.ansbody,.postbody'))continue;const b=p.getBoundingClientRect();if(b.width<1||b.height<1)continue;const s=n.textContent.trim().replace(/\s+/g,' ');if(s)out.push(s)}
 [...r.querySelectorAll('[placeholder],[aria-label],[title]')].forEach(e=>['placeholder','aria-label','title'].forEach(a=>{const v=e.getAttribute(a);if(v)out.push(v)}));return out}"""
OPEN = ("openDrawer()", "document.querySelector('header .avatar,header .av,header [data-onclick*=accMenu],header [data-onclick*=userMenu]')?.click()",
        "document.querySelector('.bell,[data-onclick*=openBell],[data-onclick*=notif]')?.click()")
PAGE_OPEN = {"people": ("userModal(D.users[D.users.length-1].id)", "offboardModal(D.users[D.users.length-1].id)", "userModal()"),
             "profile": ("[...document.querySelectorAll('#root button')].find(b=>/^(הגדרות|Settings)$/.test(b.innerText.trim()))?.click()",)}
# what a public network does say about organizations: the link to one, and what Kohai is
FINE = re.compile(r"קישור לארגון|לא מקושר לארגון|מקושר ל|להתקין את המערכת בארגון|הידע של צוות במקום אחד|Link to an organization|not linked to an organization|install the system in an organization|knowledge of a team", re.I)
seen, bad = set(), 0
with sync_playwright() as p:
    b = p.chromium.launch()
    for lang in LANGS:
        for user in users:
            for w in WIDTHS:
                pg = b.new_context(viewport={"width": w, "height": 850}, is_mobile=w < 820, has_touch=w < 820).new_page()
                pg.goto(base); pg.wait_for_timeout(500); pg.fill("#lu", user); pg.fill("#lp", "Demo-Pass-2026"); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1100)
                pg.evaluate("me().lang='%s';me().toured=1;save()" % lang); pg.wait_for_timeout(300)
                slugs = pg.evaluate("Object.values(SLUG)")
                for s in slugs:
                    pg.goto(base + "?page=" + s); pg.wait_for_timeout(450)
                    steps = [None] + list(PAGE_OPEN.get(s, ())) + (list(OPEN) if s == "home" else [])
                    for st in steps:
                        if st:
                            try: pg.evaluate("typeof closeModal==='function'&&closeModal()"); pg.evaluate(st); pg.wait_for_timeout(350)
                            except Exception: continue
                        sel = "#modal:not([hidden])" if st and pg.query_selector("#modal:not([hidden])") else "body"
                        for tx in pg.evaluate(TXT, sel):
                            if WORDS.search(OK.sub("", tx)) and not FINE.search(tx) and (lang, tx) not in seen:
                                seen.add((lang, tx)); bad += 1; print(f"{lang} {user} {w} {s}: {tx[:200]}")
                pg.context.close()
    b.close()
print("texts with the organization's words:", bad)
