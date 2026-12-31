"""Onboarding and account deletion through the interface (demo data: ron learns, yossi is his mentor).

  python3 tests/e2e/onboarding.py http://localhost:8811 Demo-Pass-2026
"""
import sys
from playwright.sync_api import sync_playwright
URL, PW = sys.argv[1].rstrip('/') + '/', sys.argv[2]
res = []
def check(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else ' ' + str(x)), flush=True)

def enter(b, user):
    pg = b.new_context(viewport={'width': 1280, 'height': 900}).new_page()
    pg.goto(URL); pg.fill('#lu', user); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200)
    if pg.query_selector('#p1'):
        np = 'Strong-Pass-2026-' + user[::-1]
        pg.fill('#p1', np); pg.fill('#p2', np); pg.click('button[data-onclick="doPw()"]'); pg.wait_for_timeout(1200)
    pg.evaluate("me().toured=1;save()"); pg.wait_for_timeout(500)
    return pg

with sync_playwright() as p:
    b = p.chromium.launch()
    errs = []
    R = enter(b, 'ron'); R.on('pageerror', lambda e: errs.append(str(e)))
    Y = enter(b, 'yossi'); Y.on('pageerror', lambda e: errs.append(str(e)))
    A = enter(b, 'admin')
    # ron sends a hands-on task for approval
    item = R.evaluate("(()=>{const it=PATH.find(x=>x.kind==='task'&&!(D.onboard[me().id]||{})[x.id]);return it&&it.id})()")
    check('ron has an open task', item, item)
    R.evaluate(f"D.onboard[me().id]=D.onboard[me().id]||{{}};D.onboard[me().id]['{item}']='wait';save()"); R.wait_for_timeout(1200)
    Y.evaluate("closeModal()"); Y.wait_for_timeout(1500)
    dbg = Y.evaluate("[SRV.idle(),SRV.busy,SRV.again,document.hidden,!!M,document.activeElement&&document.activeElement.tagName,SRV.v]")
    Y.evaluate("SRV.poll()"); Y.wait_for_timeout(1500)
    check('mentor sees it waiting', Y.evaluate(f"(D.onboard.p6||{{}})['{item}']") == 'wait', dbg)
    Y.evaluate(f"D.onboard.p6['{item}']='done';save()"); Y.wait_for_timeout(1200)
    R.reload(); R.wait_for_timeout(1000)
    check('ron sees it approved', R.evaluate(f"D.onboard.p6['{item}']") == 'done')
    # someone who is not the mentor or a manager cannot approve
    E = enter(b, 'eli')
    E.evaluate("D.onboard.p6=D.onboard.p6||{};D.onboard.p6.a1='wait';save()"); E.wait_for_timeout(1500)
    A.reload(); A.wait_for_timeout(800)
    check('others cannot change ron\'s onboarding', A.evaluate("D.onboard.p6.a1") == 'done')
    # self deletion: off by default, then on
    A.evaluate("D.org.selfDelete=1;D.org.delContent='anon';save()"); A.wait_for_timeout(1200)
    E.reload(); E.wait_for_timeout(1000)
    E.evaluate("window.__inline=1;S.metab='settings';go('me')"); E.wait_for_timeout(400)
    E.evaluate("deleteMe()"); E.wait_for_timeout(300)
    E.fill('#delU', 'eli'); E.click('#modal button[data-onclick="modalSave()"]'); E.wait_for_timeout(2000)
    check('eli is signed out', E.query_selector('#lu') is not None)
    A.reload(); A.wait_for_timeout(1000)
    check('eli is gone from the people list', not A.evaluate("D.users.some(u=>u.username==='eli')"))
    check('his post stays without his name', A.evaluate("!!postById('g2')&&postById('g2').by!=='Eli Mizrahi'"), A.evaluate("postById('g2')&&postById('g2').by"))
    r = E.request.post(URL + 'api/auth/login', data={'username': 'eli', 'password': 'Strong-Pass-2026-eli'}, headers={'X-Kohai': '1'})
    check('eli cannot sign in again', r.status == 401)
    check('no JavaScript errors', not errs, errs[:3])
    b.close()
print(f"{sum(res)}/{len(res)} passed"); sys.exit(0 if all(res) else 1)
