"""Interactive practice: build each new kind of item in the page, then play it as a member.

  KOHAI_DATA=/tmp/x python3 tests/e2e/prep.py PASSWORD   (then start the server)
  python3 tests/e2e/act.py http://localhost:8131 PASSWORD
"""
import sys
from playwright.sync_api import sync_playwright
B, PW = sys.argv[1].rstrip('/'), sys.argv[2]
res, errs = [], []


def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else '  ' + str(x)[:300]), flush=True)


def enter(b, u):
    pg = b.new_context(viewport={'width': 1280, 'height': 900}).new_page()
    pg.on('pageerror', lambda e: errs.append(u + ': ' + str(e)))
    pg.on('dialog', lambda d: d.accept())
    pg.goto(B + '/'); pg.fill('#lu', u); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1300)
    pg.evaluate("window.__inline=1;if(M)closeModal();me().toured=1"); return pg


def png():
    """a real 200x100 picture, as the picker would give it"""
    import base64, io
    from PIL import Image
    buf = io.BytesIO(); Image.new('RGB', (200, 100), (40, 90, 170)).save(buf, 'PNG')
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()


PNG = png()

with sync_playwright() as p:
    b = p.chromium.launch()
    A = enter(b, 'admin')
    A.evaluate("go('learn')"); A.wait_for_timeout(500)
    A.evaluate("drillNew()"); A.wait_for_timeout(400)
    A.fill('#dbT', 'פעילויות בדיקה')
    for ty in ('match', 'hot', 'scene', 'card'):
        A.evaluate(f"dbAdd('{ty}')"); A.wait_for_timeout(200)
    A.evaluate("dbRm(0)"); A.wait_for_timeout(200)  # the empty first question
    # match
    A.fill('#dbq0', 'כבל לפורט')
    for k, (l, r) in enumerate([('RJ45', 'רשת'), ('HDMI', 'מסך')]):
        A.fill(f'#dbpl0_{k}', l); A.fill(f'#dbpr0_{k}', r)
    # hot: the picture comes as a data: URL, as the picker would give it
    A.fill('#dbq1', 'איפה הפורט')
    A.evaluate(f"dbKeep();Object.assign(R10.db.items[1],{{img:'{PNG}',ar:0.5}});render()"); A.wait_for_timeout(300)
    box = A.locator('.acthot.build').bounding_box()
    A.mouse.click(box['x'] + box['width'] * 0.8, box['y'] + box['height'] * 0.5); A.wait_for_timeout(300)
    ck('a spot is marked in the builder', A.evaluate("R10.db.items[1].key.length===1"))
    # scene: step 1 -> step 2 or a mistake; step 2 -> good end or a mistake
    A.fill('#dbq2', 'מדפסת לא מדפיסה')
    A.evaluate("dbStepAdd(2)"); A.wait_for_timeout(200)
    A.fill('#dbst2_0', 'המשתמש מתקשר'); A.fill('#dbsc2_0_0', 'לבדוק נייר'); A.select_option('#dbsg2_0_0', '1'); A.fill('#dbsf2_0_0', 'נכון')
    A.fill('#dbsc2_0_1', 'להתקין מחדש'); A.select_option('#dbsg2_0_1', 'bad')
    A.fill('#dbst2_1', 'יש נייר'); A.fill('#dbsc2_1_0', 'דף ניסיון'); A.select_option('#dbsg2_1_0', 'end')
    A.fill('#dbsc2_1_1', 'להחליף מדפסת'); A.select_option('#dbsg2_1_1', 'bad')
    # card
    A.fill('#dbq3', 'פורט ההדפסה הישירה'); A.fill('#dbbk3', '9100')
    A.evaluate("drillSave()"); A.wait_for_timeout(1500)
    did = A.evaluate("((D.drills||[]).find(d=>d.title==='פעילויות בדיקה')||{}).id")
    ck('the set with the four new kinds is saved', did, A.evaluate("R10.db&&R10.db.err"))

    N = enter(b, 'noa')
    N.evaluate("go('learn')"); N.wait_for_timeout(500)
    N.evaluate(f"drillOpen('{did}')"); N.wait_for_timeout(500)
    # match: tap the item, then the place
    it = N.evaluate(f"drillById('{did}').items[0]")
    for k, want in enumerate(['רשת', 'מסך']):
        ri = it['right'].index(want)
        N.evaluate(f"actPick('{it['id']}',{ri})")
        N.wait_for_timeout(150); N.locator('.actslot').nth(k).click(); N.wait_for_timeout(200)
    ck('match: both places filled', N.evaluate(f"drillAns(drillById('{did}').items[0])"))
    N.evaluate("R10.dr.i=1;render()"); N.wait_for_timeout(300)
    box = N.locator('.acthot').bounding_box()
    N.mouse.click(box['x'] + box['width'] * 0.81, box['y'] + box['height'] * 0.5); N.wait_for_timeout(200)
    ck('hot: a place is marked', N.locator('.acthit').count() == 1)
    N.evaluate("R10.dr.i=2;render()"); N.wait_for_timeout(300)
    N.locator('.actstep .r10opt').nth(1).click(); N.wait_for_timeout(200)  # a mistake first
    ck('scene: a wrong choice says so', N.locator('.actstep .warnbox').count() == 1)
    N.evaluate("actSceneReset(drillById(R10.dr.id).items[2].id)"); N.wait_for_timeout(200)
    N.locator('.actstep .r10opt').nth(0).click(); N.wait_for_timeout(200)
    N.locator('.actstep .r10opt').nth(0).click(); N.wait_for_timeout(200)
    ck('scene: reaches the end', N.locator('.t-scene .okbox').count() == 1)
    N.evaluate("R10.dr.i=3;render()"); N.wait_for_timeout(300)
    N.click('.actcard'); N.wait_for_timeout(500)
    N.get_by_text('ידעתי').click() if N.get_by_text('ידעתי').count() else N.get_by_text('I knew it').click()
    N.wait_for_timeout(200)
    N.evaluate("drillSubmit()"); N.wait_for_timeout(1500)
    r = N.evaluate("R10.dr&&R10.dr.res")
    ck('the server passes the whole set', r and r.get('pass') and r.get('right') == 4, r)
    ck('no errors in the pages', not errs, errs[:5])
    b.close()
print(f"{sum(res)}/{len(res)} passed")
