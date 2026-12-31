"""Real flows through the interface, against a running server with an SMTP sink.

  python3 tests/e2e/flows.py http://localhost:8811 ADMIN_PASSWORD /tmp/smtp.log
"""
import json, re, sys, time
from playwright.sync_api import sync_playwright

URL, ADMIN_PW, SMTP_LOG = sys.argv[1].rstrip('/') + '/', sys.argv[2], sys.argv[3]
TAL = 'tal' + str(int(time.time()) % 100000)
TALD = 'טל ' + TAL[3:]
ok = []
def check(name, cond, extra=''):
    ok.append((name, bool(cond)))
    print(('PASS ' if cond else 'FAIL ') + name + (' ' + str(extra) if extra and not cond else ''), flush=True)

def login(pg, user, pw):
    pg.goto(URL); pg.wait_for_timeout(400)
    pg.fill('#lu', user); pg.fill('#lp', pw); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200)

def smtp_count():
    return open(SMTP_LOG, encoding='utf-8', errors='replace').read().count('Subject:')

with sync_playwright() as p:
    b = p.chromium.launch()
    A = b.new_context(viewport={'width': 1280, 'height': 900}).new_page()
    errs = []
    A.on('pageerror', lambda e: errs.append('A ' + str(e)))
    login(A, 'admin', ADMIN_PW)
    check('admin signed in', A.evaluate("S.me") == 'p1')
    A.evaluate("me().toured=1;save()"); A.wait_for_timeout(500)

    # 1. a new person through the People page, with a real welcome email
    before = smtp_count()
    A.evaluate("window.__inline=1;go('people')"); A.wait_for_timeout(300)
    A.evaluate("userModal()"); A.wait_for_timeout(200)
    A.fill('#fUser', TAL); A.fill('#fDisp', TALD); A.fill('#fMail', TAL + '@example.com')
    A.locator('#modal [data-unit="u2"]').check()
    A.select_option('#aRole', 'member'); A.select_option('#aScope', 'org'); A.evaluate("addAssign()"); A.wait_for_timeout(200)
    A.click('#modal button[data-onclick="modalSave()"]'); A.wait_for_timeout(1500)
    temp = A.evaluate("(document.querySelector('#modal code, #modal .r22pw')||{}).textContent||''")
    check('temporary password shown', re.fullmatch(r'\w{4}-\w{4}-\w{4}-\w{4}', temp), temp)
    A.evaluate("closeModal()")
    time.sleep(1.5)
    log = open(SMTP_LOG, encoding='utf-8', errors='replace').read()
    check('welcome email sent with the password', smtp_count() > before and temp in log)

    # 2. the new person signs in, must change the password
    T = b.new_context(viewport={'width': 1280, 'height': 900}).new_page()
    T.on('pageerror', lambda e: errs.append('T ' + str(e)))
    login(T, TAL, temp)
    check('forced password change', T.query_selector('#p1') is not None)
    T.fill('#p1', 'short'); T.fill('#p2', 'short'); T.click('button[data-onclick="doPw()"]'); T.wait_for_timeout(400)
    check('short password refused', T.query_selector('#p1') is not None)
    T.fill('#p1', 'Tal-Strong-Pass-2026'); T.fill('#p2', 'Tal-Strong-Pass-2026'); T.click('button[data-onclick="doPw()"]'); T.wait_for_timeout(1500)
    T.reload(); T.wait_for_timeout(1000)
    check('new password kept on the server', T.evaluate("me()&&!me().mustChange"))
    T.evaluate("me().toured=1;save()"); T.wait_for_timeout(500)

    # 3. a question from tal, answered by the admin, with votes from both
    T.evaluate("window.__inline=1;NP={type:'question',vis:'org',title:'',body:'',tags:''};go('new')"); T.wait_for_timeout(400)
    T.fill('#npT', 'איך מאפסים טלפון IP לברירת מחדל?')
    if T.query_selector('#npB'): T.fill('#npB', 'הטלפון לא עולה אחרי החלפת מתג.')
    T.evaluate("NP.cat='phone';publish()"); T.wait_for_timeout(1500)
    q = T.evaluate("(D.extra||[]).find(p=>p.title.startsWith('איך מאפסים'))")
    check('question saved on the server', q and q.get('by') == TALD, q)
    qid = q['id'] if q else ''
    # SRV.poll() waits while the page was just used (idle), so the test takes what the poll would bring
    A.evaluate("(async()=>{const r=await fetch('/api/state');const j=await r.json();SRV.got(j);render()})()"); A.wait_for_timeout(1500)
    check('admin sees it without reloading', A.evaluate(f"!!postById('{qid}')"))
    A.evaluate(f"window.__inline=1;openPost('{qid}')"); A.wait_for_timeout(400)
    A.fill('#ansT', 'מחזיקים את מקש הכוכבית בזמן ההדלקה, ובוחרים איפוס.')
    A.evaluate(f"addAnswer('{qid}')"); A.wait_for_timeout(1200)
    A.evaluate(f"vote('{qid}',1)"); A.wait_for_timeout(1200)
    T.evaluate(f"vote('{qid}',1)"); T.wait_for_timeout(1200)
    T.reload(); T.wait_for_timeout(1000)
    check('answer visible to tal', T.evaluate(f"answersOf(postById('{qid}')).length") == 1)
    check('votes from two people counted', T.evaluate(f"votesN(postById('{qid}'))") == 2)

    # 4. tal tries to change the admin's post from the console: the server refuses
    adm = A.evaluate("(D.extra||[]).find(p=>p.by==='System Admin')||D.extra.find(p=>p.by!=='"+TALD+"')")
    T.evaluate(f"(D.extra.find(p=>p.id==='{adm['id']}')||{{}}).title='hacked';save()"); T.wait_for_timeout(1500)
    check('server refused and restored', T.evaluate(f"D.extra.find(p=>p.id==='{adm['id']}').title") != 'hacked')
    T.evaluate("D.org.name.en='hacked';save()"); T.wait_for_timeout(1500)
    A.reload(); A.wait_for_timeout(1000)
    check('organization settings untouched', A.evaluate("D.org.name.en") != 'hacked')

    # 5. reset password by the admin: email, and tal's sessions end
    before = smtp_count()
    A.evaluate("window.__inline=1;resetPw('" + A.evaluate("D.users.find(u=>u.username==='" + TAL + "').id") + "')"); A.wait_for_timeout(1500)
    time.sleep(1.5)
    check('reset email sent', smtp_count() > before)
    T.reload(); T.wait_for_timeout(1000)
    check('tal signed out after the reset', T.query_selector('#lu') is not None)

    # 6. test email from the mail server settings
    before = smtp_count()
    A.goto(URL); A.wait_for_timeout(800)
    A.evaluate("window.__inline=1;closeModal();go('settings')"); A.wait_for_timeout(800)
    btn = A.query_selector('#srvTest')
    check('test email button present', btn is not None, A.evaluate("[location.href,S.site,!!document.getElementById('sH'),!!M,document.getElementById('root').innerText.slice(0,200)]"))
    if btn:
        btn.click(); A.wait_for_timeout(2500)
        check('test email sent', smtp_count() > before)

    # 7. sign out
    A.evaluate("logout()"); A.wait_for_timeout(1200)
    check('signed out', A.query_selector('#lu') is not None)
    r = A.request.get(URL + 'api/state')
    check('no data after sign-out', r.status == 401)
    check('no JavaScript errors', not errs, errs[:3])
    b.close()
print(f"{sum(1 for _, x in ok if x)}/{len(ok)} passed")
sys.exit(0 if all(x for _, x in ok) else 1)
