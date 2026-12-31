"""The fixes through the interface: two-step sign-in on a phone, the quiz checked on the server,
and the settings for two-step sign-in and Microsoft 365. Against a server with the demo data where nobody
must change the password, and its data folder (to read the code from the mail queue).

  python3 tests/e2e/signin.py http://localhost:8611 PASSWORD /var/lib/kohai
"""
import json, re, sqlite3, sys
from playwright.sync_api import sync_playwright
B, PW, DATA = sys.argv[1].rstrip('/'), sys.argv[2], sys.argv[3]
res = []
def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else ' ' + str(x)), flush=True)
def enter(b, user, **kw):
    pg = b.new_context(**kw).new_page(); pg.on('pageerror', lambda e: errs.append(str(e)))
    pg.goto(B + '/'); pg.fill('#lu', user); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200)
    return pg
errs = []
with sync_playwright() as p:
    b = p.chromium.launch()
    A = enter(b, 'admin', viewport={'width': 1280, 'height': 900})
    A.evaluate("window.__inline=1;go('settings')"); A.wait_for_timeout(500)
    ck('two-step row in settings', A.evaluate("document.body.innerText.includes(t('mfa.set'))"))
    ck('Microsoft 365 option for mail', A.evaluate("[...$('sS').options].some(o=>o.value==='graph')"))
    A.select_option('#sS', 'graph'); A.wait_for_timeout(200)
    ck('graph fields shown, host hidden', A.evaluate("$('gBox').style.display===''&&$('sH').parentElement.style.display==='none'"))
    A.evaluate("setOrg('mfa','all')"); A.wait_for_timeout(1500)
    Y = enter(b, 'yossi', viewport={'width': 390, 'height': 844}, is_mobile=True, has_touch=True)
    ck('code page shown', Y.query_selector('#mfaC') is not None)
    db = sqlite3.connect(DATA + '/kohai.db')
    body = db.execute("SELECT body FROM mail_outbox ORDER BY id DESC LIMIT 1").fetchone()[0]
    code = re.search(r'\b(\d{6})\b', body).group(1)
    ck('code mail has no link', 'http' not in body, body)
    Y.fill('#mfaC', '000000'); Y.click('button[data-onclick="doMfa()"]'); Y.wait_for_timeout(800)
    ck('wrong code shows an error under the field', Y.evaluate("$('mfaE').textContent.length>0"))
    Y.fill('#mfaC', code); Y.check('#mfaR'); Y.click('button[data-onclick="doMfa()"]'); Y.wait_for_timeout(1500)
    ck('signed in after the code', Y.evaluate("S.me") == 'p3')
    A.evaluate("setOrg('mfa','off')"); A.wait_for_timeout(1200)
    N = enter(b, 'noa', viewport={'width': 1280, 'height': 900})
    ck('quiz arrives from the server', N.evaluate("Object.keys(QUIZ).length") > 0)
    N.evaluate("window.__inline=1;quizModal(pathItems(me().id).find(x=>x.id==='a2'))"); N.wait_for_timeout(300)
    N.evaluate("QZ.qs.forEach(q=>QZ.pick[q.i]=0)"); N.click('#modal button[data-onclick="modalSave()"]'); N.wait_for_timeout(1200)
    first_try = N.evaluate("D.onboard[me().id].a2")
    order = json.loads(db.execute("SELECT value FROM meta WHERE key='quiz_order'").fetchone()[0])['a2']
    # each person has an order of their own (app/quiz.py, user_order): the same shuffle, from the salt in the database
    import hashlib, hmac, random
    salt = bytes.fromhex(db.execute("SELECT value FROM meta WHERE key='quiz_salt'").fetchone()[0])
    def mine(i, base, uid='p4'):
        perm = list(range(len(base)))
        random.Random(int.from_bytes(hmac.new(salt, f"{uid}|a2|{i}".encode(), hashlib.sha256).digest()[:8], 'big')).shuffle(perm)
        return [base[k] for k in perm]
    order = [mine(i, o) for i, o in enumerate(order)]
    N.evaluate(f"QZ.qs.forEach((q,i)=>QZ.pick[q.i]={json.dumps([o.index(0) for o in order])}[i])")
    N.click('#modal button[data-onclick="modalSave()"]'); N.wait_for_timeout(1500)
    ck('quiz passed on the server with the right answers', N.evaluate("D.onboard[me().id].a2") == 'done', first_try)
    ck('no JavaScript errors', not errs, errs[:3])
    b.close()
print(f'{sum(res)}/{len(res)} passed')
sys.exit(0 if all(res) else 1)
