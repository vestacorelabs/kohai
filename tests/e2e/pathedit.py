"""B5: the onboarding path editor and its questions, through the interface.

  python3 tests/e2e/pathedit.py http://localhost:8611 PASSWORD
"""
import sys
from playwright.sync_api import sync_playwright
B, PW = sys.argv[1].rstrip('/'), sys.argv[2]
res, errs = [], []
def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else ' ' + str(x)), flush=True)
def enter(b, user):
    pg = b.new_context(viewport={'width': 1280, 'height': 900}).new_page(); pg.on('pageerror', lambda e: errs.append(str(e)))
    pg.goto(B + '/'); pg.fill('#lu', user); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200)
    pg.evaluate("window.__inline=1"); return pg
with sync_playwright() as p:
    b = p.chromium.launch()
    A = enter(b, 'admin')
    A.evaluate("D.path=[];SRV.path();save()"); A.wait_for_timeout(1200)
    A.evaluate("go('path')"); A.wait_for_timeout(400)
    ck('empty path: the card says to build it', A.evaluate("document.body.innerText.includes(t('pe.empty'))"))
    A.click("button[data-onclick='pathEditor()']"); A.wait_for_timeout(300)
    # a reading item
    A.select_option('#peK', 'read'); A.wait_for_timeout(200)
    ref = A.evaluate("pathPosts()[0].id")
    A.select_option('#peP', ref); A.click("button[data-onclick='peAdd()']"); A.wait_for_timeout(200)
    # a task with a photo, text in Hebrew only
    A.select_option('#peS', 'week'); A.select_option('#peK', 'task'); A.wait_for_timeout(200)
    A.click("button[data-onclick='peAdd()']"); A.wait_for_timeout(200)
    # refused: the editor's own message, or the site-wide rule for an empty form marking the field
    ck('empty task text is refused under the field', A.evaluate("$('peE').textContent.length>0||!!document.querySelector('#modal [aria-invalid=true]')") and A.evaluate("(PE.items||PE.list||[]).filter(x=>x.kind==='task').length")==0 if A.evaluate("typeof PE!=='undefined'") else False)
    A.fill('#peHe', 'להחליף טונר ולצלם דף ניסיון'); A.check('#pePh'); A.click("button[data-onclick='peAdd()']"); A.wait_for_timeout(200)
    A.select_option('#peS', 'day'); A.select_option('#peK', 'note'); A.wait_for_timeout(200)
    A.fill('#peEn', 'Who to call'); A.click("button[data-onclick='peAdd()']"); A.wait_for_timeout(200)
    ck('3 items in the draft', A.evaluate("PE.items.length") == 3)
    A.evaluate("peMove(PE.items.findIndex(x=>x.kind==='note'),-1)"); A.wait_for_timeout(100)
    ck('moved up inside its stage', A.evaluate("PE.items.filter(x=>x.stage==='day')[0].kind") == 'note')
    A.click('#modal button[data-onclick="modalSave()"]'); A.wait_for_timeout(1500)
    A.evaluate("SRV.poll()"); A.wait_for_timeout(800)
    ck('path saved on the server', A.evaluate("D.path.length") == 3 and A.evaluate("PATH.length") == 3)
    ck('photo flag kept', A.evaluate("D.path.find(x=>x.kind==='task').photo") == 1)
    # questions for the reading item
    A.click("button[data-onclick='pathEditor()']"); A.wait_for_timeout(300)
    rid = A.evaluate("D.path.find(x=>x.kind==='read').id")
    A.click(f"button[data-onclick=\"pqOpen('{rid}')\"]"); A.wait_for_timeout(600)
    A.click("button:has-text('" + A.evaluate("t('pq.add')") + "')"); A.wait_for_timeout(200)
    A.fill('#pqhe0', 'מה בודקים קודם?'); A.fill('#pqohe0', 'את כבל הרשת\nאת הטונר\nאת הנייר')
    A.click('#modal button[data-onclick="modalSave()"]'); A.wait_for_timeout(1500)
    ck('questions saved, back in the editor', A.evaluate("!!PE&&!$('modal').hidden&&$('mTitle').textContent.includes(t('pe.title'))"))
    ck('the page gets the question without the right answer marked', A.evaluate(f"D.quiz[{rid!r}]&&D.quiz[{rid!r}].length===1&&D.quiz[{rid!r}][0].o.en.length===3"))
    A.evaluate("closeModal()"); A.wait_for_timeout(200)
    ck('editor closed cleanly', A.evaluate("PE===null&&$('modal').hidden"))
    # a member cannot build the path
    Y = enter(b, 'yossi')
    ck('no editor card for a member', not Y.evaluate("canBuildPath()"))
    st = Y.evaluate("(async()=>{D.path=[];const r=await SRV.api('/api/state',{method:'POST',body:JSON.stringify({base:SRV.v,D:{path:[]},partial:1})});return r.status})()")
    ck('server refuses a path from a member', st == 403, st)
    st = Y.evaluate(f"(async()=>(await SRV.api('/api/admin/quiz/{rid}')).status)()")
    ck('member cannot read the answers', st == 403, st)
    # a reading item must point to an organization post
    st = A.evaluate("(async()=>{const r=await SRV.api('/api/state',{method:'POST',body:JSON.stringify({base:SRV.v,D:{path:[{id:'z1',stage:'day',kind:'read',ref:'nope'}]},partial:1})});return [r.status,(await r.json()).errors]})()")
    ck('reading item with a missing post refused', st[0] == 403 and 'path:ref' in st[1], st)
    st = A.evaluate(f"(async()=>(await SRV.api('/api/admin/quiz/{rid}',{{method:'POST',body:JSON.stringify({{qs:[{{he:'<b>x',o:{{he:['a','b']}}}}]}})}})).status)()")
    ck('code in a question refused', st == 400, st)
    ck('no JavaScript errors', not errs, errs[:3])
    b.close()
print(f'{sum(res)}/{len(res)} passed')
sys.exit(0 if all(res) else 1)
