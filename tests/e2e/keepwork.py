"""B1: work is not lost when the server answers 409 or 401.

  1. the server restarts while a page is open, then the page saves
  2. a second tab of the same browser saves 10 times, then the first tab saves
  3. the session ends while the person works; after signing in again the change arrives

Needs a server made with tests/e2e/prep.py and a restart script:
  python3 tests/e2e/keepwork.py http://localhost:8611 PASSWORD DATA_DIR RESTART_SCRIPT
"""
import sqlite3, subprocess, sys
from playwright.sync_api import sync_playwright
B, PW, DATA, RESTART = sys.argv[1].rstrip('/'), sys.argv[2], sys.argv[3], sys.argv[4]
res, errs = [], []
def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else ' ' + str(x)), flush=True)
def login(pg, user):
    pg.goto(B + '/'); pg.fill('#lu', user); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1300)
def server_comments(pg, pid):
    pg.evaluate("SRV.poll()"); pg.wait_for_timeout(700)
    r = pg.request.get(B + '/api/state', headers={'X-Kohai': '1'})
    return [c[1] for c in (r.json()['D'].get('comments') or {}).get(pid, [])]
def first_post(pg):
    return pg.evaluate("(D.extra||[]).find(p=>p.type==='guide'&&!p.public).id")
def comment(pg, pid, text):
    pg.evaluate(f"addComment({pid!r},{{value:{text!r},parentElement:null,tagName:'TEXTAREA'}})")

with sync_playwright() as p:
    b = p.chromium.launch()
    ctx = b.new_context(viewport={'width': 1280, 'height': 900})
    A = ctx.new_page(); A.on('pageerror', lambda e: errs.append(str(e)))
    seen = []; A.on('response', lambda r: seen.append(r.status) if '/api/state' in r.url and r.request.method == 'POST' else None)
    login(A, 'admin')
    pid = first_post(A)

    # 1. restart
    A.evaluate("window.__mark=1")
    subprocess.run([RESTART, DATA], check=True, capture_output=True)
    comment(A, pid, 'after restart')
    A.wait_for_timeout(2500)
    ck('the server did answer 409', 409 in seen, seen)
    ck('page did not reload after the restart', A.evaluate("window.__mark===1"))
    ck('comment saved after the restart', 'after restart' in server_comments(A, pid), server_comments(A, pid))

    # 2. a second tab saves many times; the first tab is stale
    Bt = ctx.new_page(); Bt.on('pageerror', lambda e: errs.append(str(e)))
    Bt.goto(B + '/'); Bt.wait_for_timeout(1200)
    A.evaluate("SRV.poll=()=>{}")  # the first tab must not catch up by itself
    for i in range(10):
        comment(Bt, pid, f'tab two {i}'); Bt.wait_for_timeout(450)
    comment(A, pid, 'stale tab')
    A.wait_for_timeout(2500)
    ck('409 again for the stale tab', seen.count(409) >= 2, seen)
    cs = server_comments(Bt, pid)
    ck('stale tab comment saved', 'stale tab' in cs, cs)
    ck('the second tab comments stay', all(f'tab two {i}' in cs for i in range(10)), cs)
    ck('no comment twice', len(cs) == len(set(cs)), cs)
    ck('first tab shows both', A.evaluate("commentsOf(%r).map(c=>c[1])" % pid).count('tab two 9') == 1)

    # 3. the session ends while working
    C = b.new_context(viewport={'width': 1280, 'height': 900}).new_page(); C.on('pageerror', lambda e: errs.append(str(e)))
    login(C, 'yossi')
    db = sqlite3.connect(DATA + '/kohai.db')
    db.execute("DELETE FROM sessions WHERE user_id='p3'"); db.commit()
    subprocess.run([RESTART, DATA], check=True, capture_output=True)  # sessions may be cached in memory
    comment(C, pid, 'while signed out')
    C.wait_for_timeout(2600)
    ck('sign-in page after the session ended', C.query_selector('#lu') is not None)
    ck('the change waits in the browser', C.evaluate("!!localStorage.getItem(KEY+'-pending')"))
    C.fill('#lu', 'yossi'); C.fill('#lp', PW); C.click('button[data-onclick="doLogin()"]'); C.wait_for_timeout(2500)
    cs = server_comments(C, pid)
    ck('change sent after signing in again', 'while signed out' in cs, cs)
    ck('nothing left waiting', not C.evaluate("localStorage.getItem(KEY+'-pending')"))
    C.reload(); C.wait_for_timeout(1500)
    ck('not sent twice after another load', server_comments(C, pid).count('while signed out') == 1)

    # another person on the same browser does not get it
    D2 = b.new_context(viewport={'width': 1280, 'height': 900}).new_page()
    login(D2, 'noa')
    D2.evaluate("localStorage.setItem(KEY+'-pending',JSON.stringify({u:'p3',at:Date.now(),old:{},mine:{comments:{}}}))")
    D2.reload(); D2.wait_for_timeout(1200)
    ck('pending work of another person is not sent', bool(D2.evaluate("localStorage.getItem(KEY+'-pending')")))
    ck('no JavaScript errors', not errs, errs[:3])
    b.close()
print(f'{sum(res)}/{len(res)} passed')
sys.exit(0 if all(res) else 1)
