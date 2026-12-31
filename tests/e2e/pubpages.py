"""A public network's home, profile and People are its own pages, at a phone's and a computer's size:
the stream with the writer in front, what waits for help in the page, the profile in three parts, People in two groups.

  python3 tests/e2e/pubpages.py http://localhost:8612
"""
import sys
from playwright.sync_api import sync_playwright
base = sys.argv[1]; bad = 0
CHECKS = (("dana", "home", "", "()=>({stream:document.querySelectorAll('.r32stream article .r32who').length>0,grid:!document.querySelector('.feed.fgrid'),help:!!document.querySelector('main .r32help'),railHelp:![...document.querySelectorAll('aside.rail h4 .ms')].some(m=>m.textContent==='help')})"),
          ("dana", "me", "S.metab='profile'", "()=>({see:!!document.querySelector('.r32see .r32prev .pvcard'),mine:!!document.querySelector('.r32mine .r32cnt'),acct:!!document.querySelector('.r32acct'),boxes:!document.querySelector('.pfstats')})"),
          ("admin", "people", "", "()=>({groups:document.querySelectorAll('.r32ppl .r32grp').length===2,table:!document.querySelector('table.ptab'),find:!!document.getElementById('r32pq')})"))
with sync_playwright() as p:
    b = p.chromium.launch()
    for w, h in ((390, 844), (1366, 768)):
        for user, page, pre, js in CHECKS:
            pg = b.new_context(viewport={"width": w, "height": h}, is_mobile=w < 820).new_page(); errs = []
            pg.on("pageerror", lambda e: errs.append(str(e)[:160]))
            pg.goto(base); pg.wait_for_timeout(500); pg.fill("#lu", user); pg.fill("#lp", "Demo-Pass-2026"); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200)
            pg.evaluate(f"me().toured=1;{pre};go('{page}')"); pg.wait_for_timeout(900)
            r = pg.evaluate(js); miss = [k for k, v in r.items() if not v]
            if miss or errs: bad += 1; print(w, page, "MISSING", miss, errs)
            pg.context.close()
print("public pages checked", len(CHECKS) * 2, "bad", bad)
