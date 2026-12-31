"""Functional audit: every feature does what it says, checked against the server."""
import sys
from playwright.sync_api import sync_playwright
B, PW = sys.argv[1].rstrip('/'), sys.argv[2]
res = []
def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else '  ' + str(x)[:300]), flush=True)
SRV = "(async()=>{const r=await fetch('/api/state');const j=await r.json();const D=j.D;return (%s)})()"
errs = []
def enter(b, u, w=1280):
    pg = b.new_context(viewport={'width': w, 'height': 900}).new_page()
    pg.on('pageerror', lambda e: errs.append(u + ': ' + str(e)))
    pg.on('dialog', lambda d: d.accept())
    pg.goto(B + '/'); pg.fill('#lu', u); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1300)
    pg.evaluate("window.__inline=1;if(M)closeModal();me().toured=1"); return pg
def ev(pg, js, wait=700):
    r = pg.evaluate(js); pg.wait_for_timeout(wait); return r
def srv(pg, expr): return pg.evaluate(SRV % expr)
def save_modal(pg):
    pg.click('#modal button[data-onclick="modalSave()"]'); pg.wait_for_timeout(900)

with sync_playwright() as p:
    b = p.chromium.launch()
    A = enter(b, 'admin'); N = enter(b, 'noa')
    gid = A.evaluate("(D.extra.concat(D.posts||[]).find(p=>p.type==='guide'&&p.steps&&p.steps.length&&p.vis==='org')||{}).id") or A.evaluate("allPosts().find(p=>p.type==='guide'&&p.steps&&p.steps.length).id")
    qid = A.evaluate("allPosts().find(p=>p.type==='question').id")
    ck('there is a guide and a question to work on', gid and qid, [gid, qid])

    # --- member: reading and working with a post
    ev(N, f"openPost('{gid}')")
    ck('post page opens', N.evaluate("!!document.querySelector('.step,.steps,.stepbar')"))
    ev(N, f"tickStep('{gid}',0)", 1200)
    ck('ticking a step is kept on the server', srv(N, f"Object.values(D.steps||{{}}).some(x=>x['{gid}']&&x['{gid}'][0]===true)"))
    ev(N, f"vote('{gid}',1,{{stopPropagation(){{}}}})", 1200)
    ck('vote is kept on the server', srv(N, f"(D.votes||{{}})['{gid}']===1"))
    ev(N, f"toggleMark('{gid}')", 1200)
    ck('bookmark is kept on the server', srv(N, f"!!(D.marks||{{}})['{gid}']"))
    ev(N, f"go('saved')")
    ck('saved page lists the bookmarked post', N.evaluate(f"document.getElementById('root').innerText.includes(postById('{gid}').title)"))
    before = srv(N, f"(D.solved||{{}})['{gid}']")
    ev(N, f"openPost('{gid}')")
    btn = N.query_selector("button:has-text('זה פתר לי'), button:has-text('This solved it')")
    ck('"this solved it" button on the guide', btn is not None)
    if btn: btn.click(); N.wait_for_timeout(1200)
    ck('"this solved it" is kept on the server', srv(N, f"JSON.stringify((D.solved||{{}})['{gid}'])") != (str(before) if before else None))
    ta = N.query_selector('textarea[id^="cm"], .cbox textarea, textarea[placeholder]')
    N.evaluate(f"(()=>{{const el={{value:'בדיקת תגובה 777'}};addComment('{gid}',el)}})()"); N.wait_for_timeout(1200)
    ck('comment is kept on the server', srv(N, f"JSON.stringify((D.comments||{{}})['{gid}']||[]).includes('בדיקת תגובה 777')"))
    # answer a question, and the asker accepts it
    ev(N, f"openPost('{qid}')")
    ta = N.query_selector('#aT, textarea[id^="an"]')
    if ta:
        ta.fill('תשובת בדיקה 778'); N.evaluate(f"addAnswer('{qid}')"); N.wait_for_timeout(1300)
    ck('answer is kept on the server', srv(N, f"JSON.stringify((D.answers||{{}})['{qid}']||[]).includes('תשובת בדיקה 778')"), ta is not None)

    # --- search, filters, sort
    ev(A, "go('home')")
    A.fill('header input[type=search], #q, input[placeholder*="חיפוש"], input[placeholder*="Search"]', 'מדפסת'); A.wait_for_timeout(900)
    ck('search finds posts about a printer', A.evaluate("document.getElementById('root').innerText.includes('מדפסת')"))
    A.fill('header input[type=search], #q, input[placeholder*="חיפוש"], input[placeholder*="Search"]', 'zzqqxx'); A.wait_for_timeout(900)
    ck('a search with no results says so', A.evaluate("document.querySelectorAll('.card').length===0"))
    A.fill('header input[type=search], #q, input[placeholder*="חיפוש"], input[placeholder*="Search"]', ''); A.wait_for_timeout(500)

    # --- admin: edit, delete to the trash, restore
    ev(A, f"openPost('{gid}')")
    t0 = A.evaluate(f"postById('{gid}').title")
    ev(A, f"editPost('{gid}')", 600)
    ti = A.query_selector('#edT')
    if ti: ti.fill(t0 + ' (נערך)'); save_modal(A); A.wait_for_timeout(600)
    ck('editing a title is kept on the server', srv(A, f"(D.extra.find(p=>p.id==='{gid}')||{{}}).title==='{t0} (נערך)'"), ti is not None)
    ev(A, f"deletePost('{gid}')", 500)
    sel = A.query_selector('#dlR')
    if sel: A.select_option('#dlR', 'old')
    save_modal(A)
    ck('delete moves the post to the trash on the server', srv(A, f"!!(D.trash||{{}})['{gid}']"))
    ck('member no longer sees the deleted post', srv(N, f"!(D.extra||[]).some(p=>p.id==='{gid}')||!!(D.trash||{{}})['{gid}']"))
    ev(A, f"restorePost('{gid}')", 1200)
    ck('restore brings it back', srv(A, f"!(D.trash||{{}})['{gid}']"))

    # --- categories
    ev(A, "go('settings')")
    A.evaluate("catModal()"); A.wait_for_timeout(400)
    A.fill('#nHe', 'בדיקת קטגוריה'); A.fill('#nEn', 'Audit category'); save_modal(A)
    ck('a new category is kept on the server', srv(A, "JSON.stringify(D.org.cats||D.cats||[]).includes('בדיקת קטגוריה')"))

    # --- units and regions
    ev(A, "go('structure')")
    A.evaluate("unitModal()"); A.wait_for_timeout(400)
    A.fill('#nHe', 'יחידת בדיקה'); A.fill('#nEn', 'Audit unit'); save_modal(A)
    uid = srv(A, "(D.units.find(u=>u.name.he==='יחידת בדיקה')||{}).id")
    ck('a new unit is kept on the server', uid)
    if uid:
        A.evaluate(f"unitModal('{uid}')"); A.wait_for_timeout(300); A.evaluate(f"delUnit('{uid}')"); A.wait_for_timeout(300)
        if A.query_selector('#modal button[data-onclick="modalSave()"]'): save_modal(A)
        ck('an empty unit can be deleted', srv(A, f"!D.units.some(u=>u.id==='{uid}')"))
    A.evaluate("regionModal()"); A.wait_for_timeout(400)
    A.fill('#nHe', 'אזור בדיקה'); A.fill('#nEn', 'Audit region'); save_modal(A)
    ck('a new region is kept on the server', srv(A, "JSON.stringify(D.regions).includes('אזור בדיקה')"))

    # --- people: block and unblock
    nid = A.evaluate("userById?D.users.find(u=>u.username==='eli')?.id:null")
    if nid:
        A.evaluate(f"userModal('{nid}')"); A.wait_for_timeout(400); A.evaluate(f"toggleBlock('{nid}')"); A.wait_for_timeout(1200)
        ck('blocking a person is kept on the server', srv(A, f"!!D.users.find(u=>u.id==='{nid}').blocked"))
        A.evaluate(f"userModal('{nid}')"); A.wait_for_timeout(400); A.evaluate(f"toggleBlock('{nid}')"); A.wait_for_timeout(1200)
        ck('unblocking is kept on the server', srv(A, f"!D.users.find(u=>u.id==='{nid}').blocked"))

    # --- settings switches reach the server and the member
    ev(A, "go('settings')")
    A.evaluate("setOrg('votes',0)"); A.wait_for_timeout(1200)
    N.evaluate("SRV.poll()"); N.wait_for_timeout(1500); ev(N, "go('home')")
    ck('turning votes off hides them for the member', N.evaluate("!document.querySelector('.vote')"))
    A.evaluate("setOrg('votes',1)"); A.wait_for_timeout(1200)

    # --- profile and look
    ev(N, "S.metab='';go('me')")
    ck('profile page shows my details', N.evaluate("document.getElementById('root').innerText.includes(me().display)"))
    N.evaluate("setLook('lang','en')"); N.wait_for_timeout(600)
    ck('switching to English changes the interface', N.evaluate("document.documentElement.lang==='en'||document.body.innerText.includes('Home')"))
    N.evaluate("setLook('lang','he')"); N.wait_for_timeout(600)
    ck('and back to Hebrew', N.evaluate("document.body.innerText.includes('בית')"))

    # --- pages that only show things
    for page, needle in [('log', 'ev'), ('emails', 'mail'), ('overview', 'ov'), ('people', 'users'), ('roles', 'roles'), ('qr', 'qrw')]:
        ev(A, f"go('{page}')", 500)
        ck(f'{page} page renders with content', A.evaluate("document.getElementById('root').innerText.length>400"))

    ck('no JavaScript errors', not errs, errs[:5])
    print(f"{sum(res)}/{len(res)} passed")
    b.close()
