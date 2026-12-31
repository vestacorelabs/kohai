"""A written answer checked by key points and by a person, and practice given straight to
people without a path or a mentor. Demo data from tests/e2e/prep.py (noa's mentor is dana).

  python3 tests/e2e/assign.py http://127.0.0.1:8612 PASSWORD
"""
import sys
from playwright.sync_api import sync_playwright
B, PW = sys.argv[1].rstrip('/'), sys.argv[2]
res, errs = [], []
def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else '  ' + str(x)[:300]), flush=True)
def enter(b, u):
    c = b.new_context(viewport={'width': 1280, 'height': 900}); pg = c.new_page()
    pg.on('pageerror', lambda e: errs.append(u + ': ' + str(e)))
    pg.goto(B + '/'); pg.fill('#lu', u); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1500)
    pg.evaluate("if(typeof M!=='undefined'&&M)closeModal();if(me())me().toured=1")
    return pg
def ev(pg, js, wait=700):
    r = pg.evaluate(js); pg.wait_for_timeout(wait); return r
def sync(pg): ev(pg, "SRV.pull?SRV.pull():0", 300); ev(pg, "(async()=>{const r=await fetch('/api/state');const j=await r.json();SRV.got(j);render()})()", 900)

with sync_playwright() as p:
    b = p.chromium.launch()
    A = enter(b, 'admin')
    # 1. the builder: a key-points item and an item a person checks
    ev(A, "drillNew()")
    ev(A, "R10.db.items=[{t:'text',q:'',body:'',opts:'',key:null}];render()")
    ev(A, "document.querySelector('.r22tm button:nth-child(2)').click()")
    ck('key points box shows', A.locator('#dbp0').count() == 1)
    A.fill('#dbT', 'כתובת המדפסת'); A.fill('#dbq0', 'איך מוצאים את כתובת ה-IP של מדפסת?')
    A.fill('#dbp0', 'מדפיסים דף הגדרות כדי לראות את כתובת ה-IP\nבודקים ברשימת הלקוחות בנתב'); ev(A, "dbKeep();render()")
    A.select_option('#dbn0', '1')
    ev(A, "dbAdd('text')"); ev(A, "document.querySelectorAll('.r22tm')[1].querySelector('button:nth-child(3)').click()")
    A.fill('#dbq1', 'למה כדאי לתת למדפסת כתובת קבועה?'); A.fill('#dbk1', 'כדי שהמחשבים ימצאו אותה גם אחרי הפעלה מחדש')
    ev(A, "drillSave()", 1500)
    d = A.evaluate("(D.drills||[]).find(x=>x.title==='כתובת המדפסת')")
    ck('saved with both ways', d and [i.get('mode') for i in d['items']] == ['points', 'review'], d)
    did = d['id'] if d else ''
    # the edit page brings the points back
    ev(A, f"drillEdit('{did}')", 1500)
    ck('edit brings the key points back', A.evaluate("R10.db&&R10.db.items[0].mode==='points'&&R10.db.items[0].points.split('\\n').length===2&&R10.db.items[0].need===1"), A.evaluate("JSON.stringify(R10.db&&R10.db.items[0])"))
    ev(A, "drillClose()")
    # 2. assign to noa without a path
    ev(A, "go('learn')", 900)
    ck('Assign button on the card', A.locator(f"button[data-onclick=\"r22Assign('{did}')\"]").count() == 1)
    ev(A, f"r22Assign('{did}')"); ev(A, "S.r22k='user';renderModal()")
    A.select_option('#r22t', 'p4'); ev(A, "modalSave()", 1300)
    ck('assignment saved', A.evaluate(f"(D.dassign||[]).some(a=>a.drill==='{did}'&&a.target==='p4')"))
    ck('list shows 0 of 1 passed', '0' in A.inner_text('.r22as') and '1' in A.inner_text('.r22as'), A.inner_text('#mBody')[:300])
    ev(A, "closeModal()")
    # 3. noa: the bell, the home page, the practice page
    N = enter(b, 'noa')
    ck('noa got a notification', N.evaluate("(D.notes||[]).some(n=>n.k==='drillSet')"))
    ck('home shows it for her', 'כתובת המדפסת' in N.inner_text('main') or 'כתובת המדפסת' in N.inner_text('body'))
    ev(N, "go('learn')", 900)
    ck('Given to you on the practice page', N.locator('.r22mine').count() == 1 and 'כתובת המדפסת' in N.inner_text('.r22mine'))
    ev(N, f"drillOpen('{did}')")
    ck('a text box for a free answer', N.locator(f"textarea[id^='dt_']").count() == 1)
    ev(N, "R10.dr.a[drillById(R10.dr.id).items[0].id]='בודקים בדף ההגדרות של המדפסת מה הכתובת שלה';R10.dr.a[drillById(R10.dr.id).items[1].id]='שלא תשתנה';R10.dr.i=1;render()")
    ev(N, "drillSubmit()", 2000)
    ck('given without a path: passes at once', N.evaluate("R10.dr.res&&R10.dr.res.pass===true&&!R10.dr.res.wait"), N.evaluate("JSON.stringify(R10.dr.res)"))
    ck('the sample answer to compare', 'כדי שהמחשבים ימצאו' in N.inner_text('main'))
    # the one who gave it may respond, as on a post
    sync(A); ev(A, "R10.dr=null;R10.db=null;go('learn')", 900)
    ck('admin (who gave it) sees it to respond', A.locator('.r22qi').count() == 1 and 'שלא תשתנה' in A.inner_text('.r22q'))
    rid = A.evaluate("D.dreview.find(r=>r.st==='wait').id")
    ev(A, f"r22Review('{rid}',false)"); A.fill('#r22note', 'יפה, ותחשוב גם על המחשבים'); ev(A, "modalSave()", 1300)
    sync(N); ev(N, "R10.dr=null;go('learn')", 900)
    ck('noa sees the response, still passed', 'יפה, ותחשוב גם על המחשבים' in N.inner_text('.r22mine') and N.evaluate(f"!!(D.drillres[S.me]['{did}']||{{}}).pass"))
    ck('noa got the response bell', N.evaluate("(D.notes||[]).some(n=>n.k==='reviewReply')"))
    # inside onboarding the same set waits for her mentor
    ev(A, f"(D.pextra=D.pextra||{{}},(D.pextra['p4']=D.pextra['p4']||[]).push({{id:'tx1',stage:(D.path[0]||{{}}).stage||'s1',kind:'drill',drill:'{did}',he:'כתובת המדפסת',en:'Printer address'}}),save())", 1500)
    sync(N); ev(N, f"drillOpen('{did}')")
    ev(N, "R10.dr.a[drillById(R10.dr.id).items[0].id]='בודקים בדף ההגדרות של המדפסת מה הכתובת שלה';R10.dr.a[drillById(R10.dr.id).items[1].id]='שלא תשתנה';R10.dr.i=1;render()")
    ev(N, "drillSubmit()", 2000)
    ck('in onboarding: meaning accepted, the other waits', N.evaluate("R10.dr.res&&R10.dr.res.wait===true"), N.evaluate("JSON.stringify(R10.dr.res)"))
    Dn = enter(b, 'dana')
    ck('dana (mentor) got the bell', Dn.evaluate("(D.notes||[]).some(n=>n.k==='reviewWait')"))
    ev(Dn, "go('learn')", 900)
    rid = Dn.evaluate("(D.dreview.find(r=>r.st==='wait'&&!r.soft)||{}).id")
    ev(Dn, f"r22Review('{rid}',false)"); Dn.fill('#r22note', 'תסביר מה קורה למחשבים'); ev(Dn, "modalSave()", 1300)
    ck('sent back', Dn.evaluate(f"D.dreview.find(r=>r.id==='{rid}').st==='back'"))
    sync(N); ev(N, f"drillOpen('{did}')")
    ev(N, "R10.dr.a[drillById(R10.dr.id).items[0].id]='בודקים בדף ההגדרות של המדפסת מה הכתובת שלה';R10.dr.a[drillById(R10.dr.id).items[1].id]='כדי שהמחשבים ימצאו אותה אחרי הפעלה מחדש';R10.dr.i=1;render()")
    ev(N, "drillSubmit()", 2000)
    sync(Dn); ev(Dn, "go('learn')", 900)
    rid2 = Dn.evaluate("(D.dreview.find(r=>r.st==='wait'&&!r.soft)||{}).id")
    ev(Dn, f"r22Review('{rid2}',true)", 1500)
    sync(N)
    ck('passed after the approval', N.evaluate(f"!!((D.drillres[S.me]||{{}})['{did}']||{{}}).pass&&!((D.drillres[S.me]||{{}})['{did}']||{{}}).wait"))
    ck('noa got the approval', N.evaluate("(D.notes||[]).some(n=>n.k==='reviewOk')"))
    # 6. a unit manager assigns only inside her units
    ev(Dn, f"r22Assign('{did}')"); ev(Dn, "S.r22k='unit';renderModal()")
    opts = Dn.evaluate("[...document.querySelectorAll('#r22t option')].map(o=>o.value)")
    ck('dana is offered her units only', opts and 'u4' not in opts and 'u2' in opts, opts)
    ev(Dn, "closeModal()")
    j = Dn.evaluate(f"(async()=>{{const r=await SRV.api('/api/drill/{did}/assign',{{method:'POST',body:JSON.stringify({{kind:'unit',target:'u4'}})}});return [r.status,(await r.json()).error]}})()")
    ck('the server refuses another unit', j == [403, 'drill:assignPerm'], j)
    # 7. a job: everyone with it
    j = A.evaluate(f"(async()=>{{const r=await SRV.api('/api/drill/{did}/assign',{{method:'POST',body:JSON.stringify({{kind:'unit',target:'u2'}})}});return (await r.json()).n}})()")
    ck('a unit reaches its people', j == 3, j)
    ck('no page errors', not errs, errs)
    b.close()
print(f"{sum(res)}/{len(res)}")
sys.exit(0 if all(res) else 1)
