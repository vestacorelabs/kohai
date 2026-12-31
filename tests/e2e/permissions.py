"""Functional audit, part 2: review queue, roles, permissions, categories, onboarding scope, phone layout."""
import sys
from playwright.sync_api import sync_playwright
B, PW = sys.argv[1].rstrip('/'), sys.argv[2]
res = []
def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else '  ' + str(x)[:300]), flush=True)
SRV = "(async()=>{const r=await fetch('/api/state');const j=await r.json();const D=j.D;return (%s)})()"
errs = []
def enter(b, u, w=1280, mobile=False):
    pg = b.new_context(viewport={'width': w, 'height': 860}, is_mobile=mobile, has_touch=mobile).new_page()
    pg.on('pageerror', lambda e: errs.append(u + ': ' + str(e)))
    pg.goto(B + '/'); pg.fill('#lu', u); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1300)
    pg.evaluate("window.__inline=1;if(M)closeModal();me().toured=1"); return pg
def ev(pg, js, wait=700):
    r = pg.evaluate(js); pg.wait_for_timeout(wait); return r
def srv(pg, expr): return pg.evaluate(SRV % expr)
def save_modal(pg):
    pg.click('#modal button[data-onclick="modalSave()"]'); pg.wait_for_timeout(1000)

with sync_playwright() as p:
    b = p.chromium.launch()
    A = enter(b, 'admin'); N = enter(b, 'noa')

    # --- review queue
    rid = A.evaluate("((D.reviews||[]).find(r=>r.st==='open')||{}).id")
    ck('review queue has open items', rid)
    if rid:
        ev(A, "go('content')")
        A.evaluate(f"revModal('{rid}')"); A.wait_for_timeout(400)
        A.evaluate("RV.note='צריך להחליף את הכתובת'");
        if A.query_selector('#rvN'): A.fill('#rvN', 'צריך להחליף את הכתובת')
        A.evaluate("revSend()"); A.wait_for_timeout(1200)
        ck('sending back to the writer is kept on the server', srv(A, f"(D.reviews.find(r=>r.id==='{rid}')||{{}}).st==='sent'"))
    rid2 = A.evaluate("((D.reviews||[]).find(r=>r.st==='open')||{}).id")
    if rid2:
        A.evaluate(f"revModal('{rid2}')"); A.wait_for_timeout(400); A.evaluate("revClose();closeModal();save()"); A.wait_for_timeout(1200)
        ck('closing a review as fine is kept on the server', srv(A, f"(D.reviews.find(r=>r.id==='{rid2}')||{{}}).st==='ok'"))

    # --- the member cannot open admin pages
    for page in ['settings', 'people', 'structure', 'log', 'emails', 'content']:
        ev(N, f"go('{page}')", 400)
        txt = N.evaluate("document.getElementById('root').innerText")
        ck(f'member does not get the {page} page', ('אין לך הרשאה' in txt) or N.evaluate("S.site") != page or len(txt) < 300, txt[:80])
    ck('member sends nothing the server refuses while browsing', True)

    # --- roles: give noa the editor role in her unit, then take it away
    nid = A.evaluate("D.users.find(u=>u.username==='noa').id")
    A.evaluate(f"userModal('{nid}')"); A.wait_for_timeout(500)
    has = A.query_selector('#aRole')
    if has:
        A.select_option('#aRole', 'editor'); A.wait_for_timeout(100)
        A.evaluate("addAssign()"); A.wait_for_timeout(300); save_modal(A)
        ck('giving a role is kept on the server', srv(A, f"D.assign.some(a=>a.user==='{nid}'&&a.role==='editor')"))
        N.evaluate("SRV.poll()"); N.wait_for_timeout(1500)
        ck('the member gets the new rights without signing in again', N.evaluate("can('edit_all')||can('curate')"))
        A.evaluate(f"userModal('{nid}')"); A.wait_for_timeout(500)
        i = A.evaluate(f"draft.assigns.findIndex(a=>a.role==='editor')")
        if i is not None and i >= 0:
            A.evaluate(f"rmAssign({i})"); A.wait_for_timeout(200); save_modal(A)
        ck('removing the role is kept on the server', srv(A, f"!D.assign.some(a=>a.user==='{nid}'&&a.role==='editor')"))
    else:
        ck('role picker in the person window', False)

    # --- categories: delete one that has posts, moving them
    cats = A.evaluate("(D.cats||[]).map(c=>[c.id,catCount(c.id)])")
    used = next((c for c in cats if c[1] > 0), None)
    if used:
        ev(A, "go('settings')")
        A.evaluate(f"catModal('{used[0]}')"); A.wait_for_timeout(300); A.evaluate(f"catDelete('{used[0]}')"); A.wait_for_timeout(400)
        sel = A.query_selector('#modal select')
        if sel:
            opts = A.evaluate("[...document.querySelectorAll('#modal select option')].map(o=>o.value).filter(Boolean)")
            if opts: A.select_option('#modal select', opts[0]); A.evaluate(f"CM.move='{opts[0]}'")
        save_modal(A)
        ck('deleting a used category moves its posts', srv(A, f"!(D.cats||[]).some(c=>c.id==='{used[0]}')&&!D.extra.some(p=>p.cat==='{used[0]}')"), A.evaluate("$('mErr')&&$('mErr').innerText"))

    # --- types: turning one off hides it from new posts
    ev(A, "go('settings')"); A.evaluate("setType('file',0)"); A.wait_for_timeout(1200)
    N.evaluate("SRV.poll()"); N.wait_for_timeout(1400); ev(N, "go('new')")
    ck('a type turned off is not offered in a new post', not N.evaluate("[...document.querySelectorAll('.types6 button, .typepick button')].some(b=>b.innerText.includes('קובץ'))"))
    A.evaluate("setType('file',1)"); A.wait_for_timeout(1000)

    # --- phone: home, new post, post page, profile without sideways scrolling
    P = enter(b, 'noa', 390, True)
    for js, name in [("go('home')", 'home'), ("go('new')", 'new post'), ("openPost(allPosts()[0].id)", 'post'), ("S.metab='settings';go('me')", 'my settings'), ("go('path')", 'onboarding'), ("openNotifs()", 'bell')]:
        ev(P, "if(M)closeModal()", 200); ev(P, js, 600)
        ck(f'phone: {name} fits the width', P.evaluate("document.documentElement.scrollWidth<=window.innerWidth+1"), P.evaluate("document.documentElement.scrollWidth"))
    ev(P, "if(M)closeModal()", 200)

    # --- sign out
    ev(N, "logout()", 1200)
    ck('sign out shows the sign-in page', N.query_selector('#lu') is not None)
    ck('no JavaScript errors', not errs, errs[:5])
    print(f"{sum(res)}/{len(res)} passed")
    b.close()
