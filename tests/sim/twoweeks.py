"""One working day of the two-week simulation, after tests/e2e/fullday.py built the organization (day 1).

  python3 twoweeks.py URL ADMIN_PW DAY EPOCH

Every role signs in from its own browser at the simulated date and does that day's work through the interface.
Reports: page errors, server errors (5xx), refusals of things the role may do (403), failed actions, and what the
server kept. Prints one JSON line at the end.
"""
import json, os, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mfahelp import mfa
from datetime import datetime, timezone
from playwright.sync_api import sync_playwright

B, APW, DAY, EPOCH = sys.argv[1].rstrip('/'), sys.argv[2], int(sys.argv[3]), float(sys.argv[4])
NEW = 'Full-Day-Pass-2026'
SIZES = {'wide': dict(viewport={'width': 1440, 'height': 900}), 'small': dict(viewport={'width': 1024, 'height': 700}),
         'phone': dict(viewport={'width': 390, 'height': 844}, is_mobile=True, has_touch=True)}
out = {'day': DAY, 'errors': [], 'server': [], 'denied': [], 'failed': [], 'done': [], 'notes': {}}
SRV = "(async()=>{const r=await fetch('/api/state');const j=await r.json();const D=j.D;return (%s)})()"


def act(who, name, fn):
    try:
        r = fn()
        out['done'].append(f'{who}:{name}')
        return r
    except Exception as e:
        out['failed'].append(f'{who}:{name}: {str(e).splitlines()[0][:160]}')


def enter(b, user, size, pw=NEW):
    ctx = b.new_context(ignore_https_errors=True, locale='he-IL', **SIZES[size])
    ctx.clock.set_system_time(datetime.fromtimestamp(EPOCH, timezone.utc))
    pg = ctx.new_page()
    pg.on('pageerror', lambda e: out['errors'].append(f'{user}: {str(e)[:160]}'))
    pg.on('dialog', lambda d: d.accept())

    def resp(r):
        if '/api/' not in r.url or r.url.endswith('/api/auth/login'):
            return
        if r.status >= 500:
            out['server'].append(f'{user}: {r.status} {r.url.split("/api/")[1][:50]}')
        elif r.status == 403:
            out['denied'].append(f'{user}: 403 {r.url.split("/api/")[1][:50]}')
    pg.on('response', resp)
    pg.goto(B + '/'); pg.wait_for_timeout(500)
    if pg.locator("text=עברית").count():
        pg.click("text=עברית"); pg.wait_for_timeout(200)
    pg.fill('#lu', user); pg.fill('#lp', pw); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1500)
    try:
        mfa(pg, user)
    except Exception as e:
        out['failed'].append(f'{user}: {e}')
    if pg.query_selector('#p1'):  # a temporary password from the admin: the person sets the usual one
        pg.fill('#p1', NEW); pg.fill('#p2', NEW); pg.click('button[data-onclick="doPw()"]'); pg.wait_for_timeout(1500)
    ok = pg.evaluate("!!(window.__SRV&&window.__SRV.me)")
    if not ok:
        out['failed'].append(f'{user}: sign-in failed: ' + pg.evaluate("(document.body.innerText||'').slice(0,120)").replace('\n', ' '))
        ctx.close()
        return None
    pg.evaluate("window.__inline=1;window.open=()=>null;window.print=()=>{};try{me().toured=1}catch(e){}"); pg.wait_for_timeout(200)
    pg.evaluate("closeModal()")
    return pg


def ev(pg, js, w=600):
    r = pg.evaluate(js); pg.wait_for_timeout(w); return r


def srv(pg, e): return pg.evaluate(SRV % e)


def posts(pg, kind=None):
    return pg.evaluate("allPosts().filter(p=>!(D.trash||{})[p.id]%s).map(p=>p.id)" % (f"&&p.type==='{kind}'" if kind else ''))


with sync_playwright() as p:
    b = p.chromium.launch()
    # ---- a member on a phone: search, read, work through a guide, vote, save, comment, ask
    Mo = enter(b, 'moshe', 'phone')
    if Mo:
        act('moshe', 'search', lambda: ev(Mo, "S.q='מדפסת';go('home')"))
        act('moshe', 'search finds', lambda: Mo.evaluate("document.querySelectorAll('#root article').length") > 0 or (_ for _ in ()).throw(Exception('no results for מדפסת')))
        ev(Mo, "S.q='';go('home')")
        g = posts(Mo, 'guide')
        if g:
            pid = g[DAY % len(g)]
            act('moshe', 'open guide', lambda: ev(Mo, f"openPost('{pid}')"))
            act('moshe', 'tick a step', lambda: ev(Mo, f"tickStep('{pid}',0)", 900))
            act('moshe', 'vote', lambda: ev(Mo, f"vote('{pid}',1,{{stopPropagation(){{}}}})", 900))
            act('moshe', 'save', lambda: ev(Mo, f"toggleMark('{pid}')", 900))
            act('moshe', 'comment', lambda: ev(Mo, f"addComment('{pid}',{{value:'יום {DAY}: עבד לי, תודה'}})", 1200))
            act('moshe', 'comment kept', lambda: srv(Mo, f"JSON.stringify((D.comments||{{}})['{pid}']||[]).includes('יום {DAY}:')") or (_ for _ in ()).throw(Exception('comment not on the server')))
        if DAY % 3 == 0:
            def ask():
                ev(Mo, "NP={type:'question',vis:'org',title:'',body:'',tags:''};go('new')", 600)
                Mo.fill('#npT', f'שאלה מיום {DAY}: איך מאפסים את הנתב בקומה {DAY}?')
                if Mo.query_selector('#npB'):
                    Mo.fill('#npB', 'הנורית מהבהבת כתום ואין רשת בכל הקומה.')
                ev(Mo, "NP.cat=(D.cats&&D.cats[0]&&D.cats[0].id)||NP.cat;publish()", 2200)
                if not srv(Mo, f"(D.extra||[]).some(p=>p.title.startsWith('שאלה מיום {DAY}:'))"):
                    raise Exception('question not on the server: ' + Mo.evaluate("(document.getElementById('npErr')||{}).textContent||''"))
            act('moshe', 'ask a question', ask)
        Mo.context.close()

    # ---- the editor: answers what waits, edits, deletes and restores
    E = enter(b, 'eden', 'wide')
    if E:
        qs = E.evaluate("allPosts().filter(p=>p.type==='question'&&!(D.trash||{})[p.id]&&!answersOf(p).length).map(p=>p.id)")
        for q in qs[:2]:
            def answer(q=q):
                ev(E, f"openPost('{q}')")
                E.fill('#ansT', f'יום {DAY}: מכבים את הנתב לחצי דקה, ואם לא עזר מתקשרים למוקד.')
                ev(E, f"addAnswer('{q}')", 1300)
                if not srv(E, f"JSON.stringify((D.answers||{{}})['{q}']||[]).includes('יום {DAY}:')"):
                    raise Exception('answer not on the server')
            act('eden', 'answer', answer)
        if DAY == 7:
            g = posts(E, 'guide')
            def delete():
                pid = g[-1]
                ev(E, f"openPost('{pid}')"); ev(E, f"deletePost('{pid}')")
                if E.query_selector('#dlR'):
                    E.select_option('#dlR', 'old')
                E.click('#modal button[data-onclick="modalSave()"]'); E.wait_for_timeout(1300)
                if not srv(E, f"!!(D.trash||{{}})['{pid}']"):
                    raise Exception('not in the trash: ' + E.evaluate("document.getElementById('modal').innerText.slice(0,120)"))
                out['notes']['deleted'] = pid
            act('eden', 'delete a guide', delete)
        if DAY == 8:
            def restore():
                pid = E.evaluate("Object.keys(D.trash||{})[0]")
                if not pid:
                    raise Exception('nothing in the trash')
                ev(E, f"restorePost('{pid}')", 1300)
                if srv(E, f"!!(D.trash||{{}})['{pid}']"):
                    raise Exception('still in the trash')
            act('eden', 'restore from the trash', restore)
        E.context.close()

    # ---- the new hire: the next items of the path, and the practice page
    N = enter(b, 'nir', 'phone')
    if N:
        ev(N, "go('path')", 900)
        nid = N.evaluate("S.me")
        items = N.evaluate("(typeof PATH!=='undefined'?PATH:[]).filter(i=>!i.photo&&!i.sign&&!i.ride&&!['done','wait'].includes((D.onboard[S.me]||{})[i.id])).map(i=>[i.id,i.kind==='read'&&i.ref||''])")
        for it, ref in items[:2]:
            def mark(it=it, ref=ref):
                if ref:  # a reading item: the person opens the post first, as the path asks
                    ev(N, f"openPost('{ref}')", 900); ev(N, "S.post=null;go('path')", 700)
                ev(N, f"markItem('{it}')", 600)
                if N.evaluate("!!M&&typeof QZ!=='undefined'&&!!QZ"):  # a short quiz on the reading: the right answers
                    N.evaluate("""(()=>{const q=QUIZ[QZ.id||Object.keys(QUIZ).find(k=>document.getElementById('modal').innerText)];return 0})()""")
                    out['notes'].setdefault('quizzes', 0); out['notes']['quizzes'] += 1
                if N.evaluate("!!M"):
                    ta = N.query_selector('#modal textarea')
                    if ta:
                        ta.fill(f'יום {DAY}: סיימתי')
                    ev(N, "modalSave()", 1200)
                st = srv(N, f"(D.onboard[S.me]||{{}})['{it}']")
                if st not in ('done', 'wait'):
                    raise Exception(f'item {it} is "{st}"')
            act('nir', 'mark an item', mark)
        out['notes']['nir progress'] = N.evaluate("JSON.stringify(pathProgress(S.me))")
        act('nir', 'practice page', lambda: ev(N, "R10.dr=null;R10.db=null;go('learn')", 900))
        N.context.close()

    # ---- the mentor: approves what waits
    V = enter(b, 'avi', 'small')
    if V:
        ev(V, "go('path')", 900)
        waits = V.evaluate("Object.entries(D.onboard||{}).flatMap(([u,o])=>Object.entries(o||{}).filter(([k,s])=>s==='wait').map(([k])=>[u,k]))")
        for u, k in waits:
            def ok(u=u, k=k):
                ev(V, f"approve('{u}','{k}')", 1300)
                if srv(V, f"(D.onboard['{u}']||{{}})['{k}']") != 'done':
                    raise Exception(f'{k} not approved')
            act('avi', 'approve', ok)
        V.context.close()

    # ---- the unit manager: overview and people
    R = enter(b, 'ruth', 'small')
    if R:
        act('ruth', 'overview', lambda: ev(R, "go('overview')", 900))
        act('ruth', 'people', lambda: ev(R, "go('people')", 900))
        R.context.close()

    # ---- the system admin: log, settings, people changes on some days, a backup
    A = enter(b, 'admin', 'wide', APW)
    if A:
        act('admin', 'log', lambda: ev(A, "go('log')", 900))
        act('admin', 'settings', lambda: ev(A, "go('settings')", 900))
        if DAY == 5:
            def add():
                ev(A, "go('people')"); ev(A, "userModal()")
                A.fill('#fUser', 'tamar'); A.fill('#fDisp', "תמר צ'רקסקי"); A.fill('#fMail', 'tamar@test.example')
                top = A.evaluate("D.units.find(u=>!u.parent).id")
                A.check(f"#modal input[data-unit='{top}']")
                A.select_option('#aRole', 'member'); A.select_option('#aScope', 'org')
                A.click("#modal button[data-onclick='modalSave()']"); A.wait_for_timeout(1300)
                pw = A.evaluate("(document.querySelector('#modal .r22pw,#modal code')||{}).textContent||''")
                shown = A.evaluate("document.getElementById('modal').innerText")
                if "&#39;" in shown or '&amp;' in shown:
                    raise Exception('escaped text in the window: ' + shown[:120])
                json.dump({'tamar': pw}, open('/tmp/sim_temps.json', 'w'))
                if not pw:
                    raise Exception('no temporary password')
            act('admin', 'add tamar', add)
        if DAY == 10:
            def offboard():
                gid = A.evaluate("(D.users.find(u=>u.username==='gone')||{}).id")
                if not gid:
                    out['notes']['gone'] = 'not there (removed on day 1)'
                    return
                st = A.evaluate("(async()=>{const r=await SRV.api('/api/state',{method:'POST',body:JSON.stringify({base:SRV.v,D:{users:D.users.map(u=>u.username==='gone'?Object.assign({},u,{blocked:true}):u)},partial:1})});return r.status})()")
                if st != 200:
                    raise Exception(f'block answered {st}')
            act('admin', 'block a leaver', offboard)
        if DAY == 12:
            act('admin', 'backup now', lambda: ev(A, "(async()=>{const r=await SRV.api('/api/admin/backup',{method:'POST'});return r.status})()", 3000))
        out['notes']['backups'] = A.evaluate("(async()=>{const r=await SRV.api('/api/admin/backups');const j=await r.json();return (j.items||[]).length})()")
        out['notes']['log lines'] = A.evaluate("(D.audit||[]).length")
        A.context.close()

    if DAY >= 6:  # the person added on day 5 signs in with the temporary password, then works
        if DAY == 6:
            T = enter(b, 'tamar', 'phone', json.load(open('/tmp/sim_temps.json')).get('tamar', ''))
        else:
            T = enter(b, 'tamar', 'phone')
        if T:
            act('tamar', 'home', lambda: ev(T, "go('home')", 800))
            T.context.close()

    if DAY >= 11:  # the person blocked on day 10 cannot sign in
        ctx = b.new_context(ignore_https_errors=True)
        pg = ctx.new_page(); pg.goto(B + '/'); pg.wait_for_timeout(400)
        pg.fill('#lu', 'gone'); pg.fill('#lp', NEW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200)
        if pg.evaluate("!!(window.__SRV&&window.__SRV.me)"):
            out['failed'].append('gone: a blocked person signed in')
        ctx.close()
    b.close()
print(json.dumps(out, ensure_ascii=False))
