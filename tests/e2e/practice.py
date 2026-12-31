"""Practice, paths by job and linked accounts in the browser, against a real server with the demo organization (tests/e2e/prep.py).

  python3 tests/e2e/practice.py http://127.0.0.1:8611 PASSWORD

Linked accounts that really switch, a section link that survives the sign-in, the back button, a post for chosen
units, an issue marked as fixed, onboarding on the home screen, practice sets, a path by job, the organization's
about text and jobs, and the limit of open tabs.
"""
import sys
from playwright.sync_api import sync_playwright
B, PW = sys.argv[1].rstrip('/'), sys.argv[2]
res, errs = [], []
def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else '  ' + str(x)[:300]), flush=True)
SRV = "(async()=>{const r=await fetch('/api/state');const j=await r.json();const D=j.D;return (%s)})()"
def srv(pg, expr): return pg.evaluate(SRV % expr)
def ctx(b, w=1280):
    c = b.new_context(viewport={'width': w, 'height': 900})
    pg = c.new_page()
    pg.on('pageerror', lambda e: errs.append(str(e)))
    pg.on('dialog', lambda d: d.accept())
    return pg
def enter(b, u, w=1280, url='/'):
    pg = ctx(b, w)
    pg.goto(B + url); pg.fill('#lu', u); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1500)
    pg.evaluate("if(typeof M!=='undefined'&&M)closeModal();if(me())me().toured=1")
    return pg
def ev(pg, js, wait=700):
    r = pg.evaluate(js); pg.wait_for_timeout(wait); return r
def who(pg): return pg.evaluate("me()?me().units.length?'org':'pub':'none'")

with sync_playwright() as p:
    b = p.chromium.launch()
    A = enter(b, 'admin')
    ev(A, "setOrg('pubBrowse',1)", 1200)

    # ---------------- a section link survives the sign-in
    S0 = ctx(b)
    S0.goto(B + '/#onboarding'); S0.wait_for_timeout(700)
    S0.fill('#lu', 'ron'); S0.fill('#lp', PW); S0.click('button[data-onclick="doLogin()"]'); S0.wait_for_timeout(1800)
    ck('a #onboarding link opens Onboarding after signing in', S0.evaluate("S.site") == 'path', S0.evaluate("S.site+' '+location.href"))
    S0.context.close()

    # linked accounts: the public network is a separate server; tests/e2e/pubnet.py covers it
    R = enter(b, 'ron')

    # ---------------- the back button goes to the screen that opened the page (before: always home)
    R.goto(B + '/#home'); R.wait_for_timeout(1000)
    R.evaluate("go('me')"); R.wait_for_timeout(1500)
    R.evaluate("pageBack()"); R.wait_for_timeout(1500)
    ck('back from the profile opened from home leads home', '#home' in R.evaluate("location.href"), R.evaluate("location.href"))
    R.goto(B + '/?page=post&id=g1'); R.wait_for_timeout(1300)
    R.evaluate("go('me')"); R.wait_for_timeout(1500)
    R.evaluate("pageBack()"); R.wait_for_timeout(1500)
    ck('back from the profile opened from a post leads to the post', 'page=post&id=g1' in R.evaluate("location.href"), R.evaluate("location.href"))

    # ---------------- a post for chosen units
    ev(N := enter(b, 'noa'), "go('new')", 900)
    ck('a member is not offered chosen units', not N.evaluate("[...document.querySelectorAll('button.scope')].some(b=>/NP.vis='units'/.test(b.getAttribute('data-onclick')))"))
    N.close(run_before_unload=True)  # a page that closes says goodbye, so it does not hold a tab
    Dn = enter(b, 'dana')
    Dn.goto(B + '/?page=new-post'); Dn.wait_for_timeout(1300)
    ck('the writing page is titled by the kind', Dn.evaluate("document.querySelector('.pagehead h1').textContent") == Dn.evaluate("t('r10.new.guide')"))
    ck('the writing page has subheadings', Dn.evaluate("document.querySelectorAll('h3.npsec').length") >= 5)
    ev(Dn, "NP.vis='units';render()", 500)
    ck('choosing units shows the list of units', Dn.evaluate("document.querySelectorAll('.r10units input').length") >= 3)
    ev(Dn, "publish()", 500)
    ck('publishing with no unit chosen is stopped under the field', Dn.evaluate("($('npUnits-err')||{}).textContent") == Dn.evaluate("t('r10.v.none')"))
    ev(Dn, "r10PickUnit('u3',true)", 400)
    Dn.fill('#npT', 'מדריך לצוות תשתיות בלבד 991')
    Dn.fill('#npB', 'שלב 1: לפתוח\nשלב 2: לסגור')
    ev(Dn, "catSel(document.querySelector('.catopt'),(D.cats[0]||{}).id,'NP','npCat-err')", 300)
    Dn.evaluate("publish()"); Dn.wait_for_timeout(3000)
    post = srv(Dn, "(D.extra||[]).find(p=>p.title==='מדריך לצוות תשתיות בלבד 991')")
    ck('the server keeps the post for the chosen unit', post and post.get('vis') == 'units' and post.get('units') == ['u3'], post)
    pid = post and post['id']
    E = enter(b, 'eli'); N = enter(b, 'noa')
    ck('someone in the chosen unit sees it', pid and srv(E, f"D.extra.some(p=>p.id==='{pid}')"))
    ck('someone in another unit does not', pid and not srv(N, f"D.extra.some(p=>p.id==='{pid}')"))
    ck('someone in the writer\'s own unit does not either', pid and not srv(R, f"D.extra.some(p=>p.id==='{pid}')"))
    Dn.goto(B + f'/?page=post&id={pid}'); Dn.wait_for_timeout(1300)
    ck('the post shows the unit it is for', Dn.evaluate("nm(unitById('u3').name)") in Dn.evaluate("document.querySelector('.prail').innerText"))

    # ---------------- an issue marked as fixed, with the fix in full
    Dn.goto(B + '/?page=post&id=i2'); Dn.wait_for_timeout(1300)
    ck('an open issue says it is open, with a button for its writer', Dn.evaluate("!!document.querySelector('.r10issue.open button')"))
    ev(Dn, "r10FixModal('i2')", 400)
    Dn.fill('#r10Fix', 'מפעילים מחדש את שירות ההדפסה\nמוסיפים את המדפסת מחדש לפי כתובת')
    ev(Dn, "modalSave()", 1800)
    i2 = srv(Dn, "D.extra.find(p=>p.id==='i2')")
    ck('the fix is kept on the server, line by line', i2.get('fixed') is True and '\n' in (i2.get('fix') or '') and i2.get('fixedBy'), i2)
    ck('the fixed issue shows the whole fix', 'כתובת' in Dn.evaluate("(document.querySelector('.r10issue.fixed .r10fix')||{}).textContent||''"))
    ev(Dn, "r10Reopen('i2')", 1500)
    ck('reopening is kept on the server', srv(Dn, "D.extra.find(p=>p.id==='i2').fixed") is False)
    R.goto(B + '/?page=post&id=i2'); R.wait_for_timeout(1300)
    ck('someone else in the unit sees how to suggest a fix, without the button', R.evaluate("!document.querySelector('.r10issue button')&&!!document.querySelector('.r10issue')"))

    # ---------------- onboarding on the home screen
    R.goto(B + '/#home'); R.wait_for_timeout(1300)
    rows = R.evaluate("[...document.querySelectorAll('.waitrow')].map(x=>x.innerText)")
    ck('the trainee sees the onboarding, not questions or issues', rows and all('?' not in r for r in rows) and R.evaluate("t('w.title')") in R.evaluate("document.querySelector('.waitbox').innerText"), rows)
    Y = enter(b, 'yossi')
    yr = Y.evaluate("[...document.querySelectorAll('.waitrow')].map(x=>x.innerText).join(' | ')")
    ck('the mentor sees who sent a task for approval', 'רון' in yr or 'Ron' in yr, yr)

    # ---------------- practice sets
    ev(A, "go('learn')", 900)
    ck('the practice page opens', A.evaluate("S.site") == 'learn' and A.evaluate("!!document.querySelector('.pagehead h1')"))
    ev(A, "drillNew()", 600)
    A.fill('#dbT', 'מדפסות: בדיקה קצרה')
    A.fill('#dbq0', 'איזה פורט משמש להדפסה ישירה?')
    A.fill('#dbo0', '9100\n80\n22')
    ev(A, "dbKeep();render()", 400)
    ev(A, "dbSet(0,'key',0)", 300)
    ev(A, "dbAdd('tf')", 400)
    A.fill('#dbq1', 'מכבים את המדפסת לפני שפותחים אותה')
    ev(A, "dbSet(1,'key',true)", 300)
    ev(A, "drillSave()", 2000)
    ds = srv(A, "D.drills||[]")
    ck('an admin builds a practice set and the server keeps it', len(ds) == 1 and len(ds[0]['items']) == 2, ds)
    did = ds and ds[0]['id']
    ck('the right answers are not in the page data', ds and all('key' not in it for it in ds[0]['items']))
    ev(N, "SRV.poll()", 1500)  # the page asks the server for news every few seconds; here, now
    ev(N, "go('learn')", 900)
    ev(N, f"drillOpen('{did}')", 600)
    ev(N, f"drillSet(D.drills[0].items[0].id,0)", 300)
    ev(N, "R10.dr.i=1;render()", 300)
    ev(N, f"drillSet(D.drills[0].items[1].id,true)", 300)
    ev(N, "drillSubmit()", 2000)
    ck('a member passes it, checked by the server', N.evaluate("R10.dr&&R10.dr.res&&R10.dr.res.pass") is True)
    ck('the result is kept', srv(N, f"(((D.drillres||{{}})[me().id]||{{}})['{did}']||{{}}).pass") == 1)

    # ---------------- a path by job, with the practice set on it
    ev(A, "userById('p6').job='service-desk-dispatcher';save()", 1500)
    ev(A, "pathEditor('job:service-desk-dispatcher')", 700)
    ck('the path editor shows which path is edited', A.evaluate("document.querySelector('#modal .r10pt select').value") == 'job:service-desk-dispatcher')
    ev(A, "PE.items.push({id:'pj1',stage:'day',kind:'note',he:'היכרות עם המוקד',en:'Meet the desk'});PE.items.push({id:'pj2',stage:'day',kind:'drill',drill:'%s',he:'מבחן',en:'Test'});renderModal()" % did, 400)
    ev(A, "modalSave()", 1800)
    ck('the job path is kept on the server', srv(A, "JSON.stringify(D.paths||{})").find('pj2') >= 0)
    R.goto(B + '/#onboarding'); R.reload(); R.wait_for_timeout(1500)
    ck('the dispatcher gets the path of the job', R.evaluate("pathItems(me().id).some(x=>x.id==='pj1')") and 'r10yours' in R.evaluate("document.querySelector('main').innerHTML"))
    ev(R, "SRV.poll()", 1500)
    ev(R, f"drillOpen('{did}')", 600)
    ev(R, "drillSet(D.drills[0].items[0].id,0);R10.dr.i=1;drillSet(D.drills[0].items[1].id,true)", 300)
    ev(R, "drillSubmit()", 2000)
    ck('passing the practice set closes it on the path', srv(R, "(D.onboard[me().id]||{}).pj2") == 'done')

    # ---------------- settings: about the organization, its jobs
    ev(A, "go('settings')", 900)
    A.fill('#r10AbHe', 'צוות הטכנאים של הארגון.\nמשרד ראשי בתל אביב.')
    ev(A, "r10SaveAbout()", 1500)
    ck('the about text is kept', 'תל אביב' in (srv(A, "JSON.stringify(D.org.about||{})") or ''))
    A.fill('#r10JHe', 'אחראי ציוד')
    ev(A, "r10AddJob()", 1500)
    ck('an own job is kept', srv(A, "(D.org.jobs||[]).length") == 1)
    ev(N, "go('about')", 900)
    ck('the about page shows the organization first', 'תל אביב' in N.evaluate("(document.querySelector('.r10about')||{}).innerText||''"))

    # ---------------- system admins out of reach
    ev(A, "D.users.push({id:'p77',username:'boss2',display:'Boss Two',email:'boss2@example.com',phone:'',units:['u1'],region:'',pw:'Boss-Two-Temp-9911',mustChange:true,blocked:false,lang:'device',theme:'material',mode:'device'});D.assign.push({user:'p77',role:'sys_admin',scope:'org'},{user:'p77',role:'member',scope:'org'});save()", 1800)
    ev(A, "userById('p77').blocked=true;save()", 1800)
    ck('the primary admin blocks another system admin', srv(A, "!!(D.users.find(u=>u.id==='p77')||{}).blocked"))
    ck('the settings name the primary admin', A.evaluate("go('settings');document.querySelector('main').innerText.includes(t('own.you'))"))

    # ---------------- the open-tabs limit is fixed by the server (tests/test_practice.py), not a setting
    ck('there is no tabs setting', A.evaluate("go('settings');!document.querySelector('main').innerText.includes(t('r10.maxTabs'))"))

    ck('no errors in the pages', not errs, errs[:5])
    b.close()
print(f"{sum(res)}/{len(res)}")
sys.exit(0 if all(res) else 1)
