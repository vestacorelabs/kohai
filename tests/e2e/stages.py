"""Onboarding by the organization's own timeline: stages, the ready template, a ride-along and a sign-off.

  KOHAI_DATA=/tmp/x python3 tests/e2e/prep.py PASSWORD   (then start the server)
  python3 tests/e2e/stages.py http://localhost:8131 PASSWORD
"""
import sys
from playwright.sync_api import sync_playwright
B, PW = sys.argv[1].rstrip('/'), sys.argv[2]
res, errs = [], []
SRV = "(async()=>{const r=await fetch('/api/state');const j=await r.json();const D=j.D;return (%s)})()"


def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else '  ' + str(x)[:300]), flush=True)


def enter(b, u):
    pg = b.new_context(viewport={'width': 1280, 'height': 900}).new_page()
    pg.on('pageerror', lambda e: errs.append(u + ': ' + str(e)))
    pg.on('dialog', lambda d: d.accept())
    pg.goto(B + '/'); pg.fill('#lu', u); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1300)
    pg.evaluate("window.__inline=1;if(M)closeModal();me().toured=1"); return pg


with sync_playwright() as p:
    b = p.chromium.launch()
    A = enter(b, 'admin')
    A.evaluate("pathEditor()"); A.wait_for_timeout(500)
    ck('the editor shows the stages box', A.locator('.stgbox').count() == 1)
    A.evaluate("stgTemplate()"); A.wait_for_timeout(400)
    ck('the template fills 6 stages', A.evaluate("STG.length") == 6, A.evaluate("STG.length"))
    ck('the template has a ride-along and sign-offs', A.evaluate("PE.items.some(i=>i.ride)&&PE.items.filter(i=>i.sign).length===2"))
    # a stage of the organization's own: rename the first one and save the stages
    A.fill('#stH0', 'לפני שמתחילים'); A.evaluate("stgSave()"); A.wait_for_timeout(1200)
    ck('the stages are kept on the server', A.evaluate(SRV % "(D.org.stages||[]).length===6&&D.org.stages[0].he==='לפני שמתחילים'"))
    A.evaluate("modalSave()"); A.wait_for_timeout(1500)
    ck('the path from the template is kept on the server', A.evaluate(SRV % "(D.path||[]).some(i=>i.sign)&&(D.path||[]).every(i=>['pre','d1','w1','w2','m2','ok'].includes(i.stage))"))
    # the organization's mentor marks a sign-off for noa
    uid = A.evaluate("D.users.find(u=>u.username==='noa').id")
    mentor = A.evaluate(f"D.mentor['{uid}']")
    mname = A.evaluate(f"(userById('{mentor}')||{{}}).username") if mentor else None
    ck('noa has a mentor', mname, mentor)
    if not A.evaluate(f"!!D.onboard['{uid}']"):
        A.evaluate(f"startPath('{uid}')"); A.wait_for_timeout(1200)
    if mname:
        Mn = enter(b, mname)
        Mn.evaluate("go('path')"); Mn.wait_for_timeout(700)
        ck('the mentor sees the sign-offs with three marks', Mn.locator('.sgrow').count() >= 2, Mn.locator('.sgrow').count())
        Mn.locator('.sgrow').first.locator('button').nth(1).click(); Mn.wait_for_timeout(1500)
        sid = Mn.evaluate(f"pathItems('{uid}').find(i=>i.sign).id")
        ck('the mark is kept on the server', Mn.evaluate(SRV % f"(D.onboard['{uid}']||{{}})['{sid}']==='assist'"))
    N = enter(b, 'noa')
    N.evaluate("go('path')"); N.wait_for_timeout(800)
    ck('the new hire sees the stage names and goals', N.evaluate("document.querySelector('main').innerText.includes('לפני שמתחילים')||document.querySelector('main').innerText.includes('Before day 1')") and N.locator('.stgoal').count() >= 1)
    ck('the sign-off shows its level and no send button', N.locator('.k-sign .sgsteps').count() >= 1 and N.locator('.k-sign button').count() == 0)
    ck('no errors in the pages', not errs, errs[:5])
    b.close()
print(f"{sum(res)}/{len(res)} passed")
