"""Day one of a new organization, with real clicks, from the setup wizard on an empty data folder
. The server must start in web-setup mode on a fresh folder:

  rm -rf /tmp/f1 && KOHAI_DATA=/tmp/f1 KOHAI_SETUP=web KOHAI_STATUS_CHECK=0 uvicorn app.main:app --port 8642 &
  KOHAI_DATA=/tmp/f1 python3 tests/e2e/firstday.py http://127.0.0.1:8642 [shots-folder]

The mail server is not set (as on most first days): what needs mail must say so clearly.
"""
import os, re, sqlite3, sys
from playwright.sync_api import sync_playwright

B = sys.argv[1].rstrip('/')
SHOTS = sys.argv[2] if len(sys.argv) > 2 else ''
DATA = os.environ.get('KOHAI_DATA', '/tmp/f1')
PW = 'First-Day-Pass-2026'
HERE = os.path.dirname(os.path.abspath(__file__))
PIC, PDF = '/tmp/firstday-pic.jpg', '/tmp/firstday-doc.pdf'
try:
    from PIL import Image
    Image.new('RGB', (800, 600), (30, 120, 200)).save(PIC)
except ImportError:
    import shutil; shutil.copy(os.path.join(HERE, '..', '..', 'brand', 'kohai-icon.png'), PIC)
open(PDF, 'wb').write(b'%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj 2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj '
                      b'3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 200 200]>>endobj\ntrailer<</Root 1 0 R>>\n%%EOF\n')
res, errs = [], []


def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else '  ' + str(x)[:300]), flush=True)


def shot(pg, name):
    if SHOTS:
        os.makedirs(SHOTS, exist_ok=True); pg.screenshot(path=f'{SHOTS}/{name}.png', full_page=True)


def meta(key):
    con = sqlite3.connect(os.path.join(DATA, 'kohai.db'))
    r = con.execute('SELECT value FROM meta WHERE key=?', (key,)).fetchone()
    return r[0] if r else None


def text(pg):
    return pg.evaluate('document.body.innerText')


def srv(pg, expr):
    return pg.evaluate("(async()=>{const r=await fetch('/api/state');const j=await r.json();const D=j.D;return (%s)})()" % expr)


def page(pg, js, wait=1500):
    try:
        pg.evaluate(js)
    except Exception:
        pass  # pages of their own load a new document
    pg.wait_for_timeout(wait)


with sync_playwright() as p:
    b = p.chromium.launch()
    ctx = b.new_context(viewport={'width': 1366, 'height': 768}, locale='he-IL')
    pg = ctx.new_page()
    pg.on('pageerror', lambda e: errs.append(str(e)[:200]))
    pg.on('response', lambda r: '/api/' in r.url and r.status >= 500 and errs.append(f'{r.status} {r.url}'))
    pg.on('dialog', lambda d: d.accept())

    # ---------------- the setup wizard
    pg.goto(B + '/'); pg.wait_for_timeout(800)
    ck('an empty install opens the setup wizard', pg.query_selector('#code') is not None, pg.url)
    shot(pg, '01-wizard')
    code = meta('setup_code')
    pg.fill('#code', 'WRONG1'); pg.fill('#org', 'חברת בדיקה'); pg.fill('#user', 'admin'); pg.fill('#email', 'admin@test.example')
    pg.fill('#pw', PW); pg.fill('#pw2', PW); pg.click('#go'); pg.wait_for_timeout(800)
    ck('a wrong setup code is refused with a reason next to the field', (pg.inner_text('#eCode') or '').strip() != '' and pg.is_visible('#eCode'), pg.inner_text('#mainNote'))
    pg.fill('#code', code); pg.click('#go'); pg.wait_for_timeout(2500)
    ck('setup finishes', pg.is_visible('#doneCard'), text(pg)[:300])
    shot(pg, '02-done')
    pg.click('#goApp'); pg.wait_for_timeout(1500)

    # ---------------- first sign-in
    pg.click("button[data-onclick=\"setLook('lang','he')\"]"); pg.wait_for_timeout(200)
    pg.fill('#lu', 'admin'); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(2000)
    ck('the first admin signs in', pg.evaluate("typeof me==='function'&&!!me()"))
    ck('the first sign-in shows the welcome tour', pg.evaluate("!!(typeof M!=='undefined'&&M)"))
    skip = pg.query_selector('#modal button:has-text("דילוג")')
    if skip:
        skip.click(); pg.wait_for_timeout(400)
    ck('the organization starts empty', srv(pg, "(D.extra||[]).length===0&&(D.users||[]).length===1"))
    pg.evaluate("(()=>{if(typeof M!=='undefined'&&M)closeModal()})()")
    shot(pg, '03-home-empty')

    # ---------------- a unit and a person
    page(pg, "go('structure')")
    n_units = srv(pg, "D.units.length")
    pg.evaluate("unitModal()"); pg.wait_for_timeout(600)
    pg.fill('#nHe', 'שטח')
    pg.click("#modal button[data-onclick='modalSave()']"); pg.wait_for_timeout(1200)
    ck('a unit is added', srv(pg, "D.units.length") == n_units + 1, srv(pg, "JSON.stringify(D.units)"))
    page(pg, "go('people')")
    pg.evaluate("userModal()"); pg.wait_for_timeout(600)
    pg.fill('#fUser', 'tal'); pg.fill('#fDisp', 'טל טכנאית'); pg.fill('#fMail', 'tal@test.example')
    pg.check("#modal input[data-unit] >> nth=-1")
    pg.click("#modal button[data-onclick='modalSave()']"); pg.wait_for_timeout(1200)
    temp = pg.evaluate("(document.querySelector('#modal .r22pw,#modal code')||{}).textContent||''")
    note = pg.evaluate("(document.querySelector('#modal')||{}).innerText||''")
    ck('a person is added and gets a temporary password', len(temp) >= 10, note)
    ck('the window says the details were not emailed, because there is no mail server', 'דואר' in note or 'מייל' in note, note)
    shot(pg, '04-temp-password')
    pg.evaluate("closeModal()"); pg.wait_for_timeout(300)

    # ---------------- a guide with steps, a picture, a file and a YouTube link
    page(pg, "S.site='home';go('home')")
    page(pg, "go('new')")
    pg.get_by_role('button', name='מדריך').first.click(); pg.wait_for_timeout(400)
    pg.fill('#npT', 'הגדרת מדפסת רשת')
    pg.fill('#npB', 'שלב 1: מחברים את הכבל\nשלב 2: מדפיסים דף הגדרות\nשלב 3: מזינים את הכתובת במחשב')
    pg.wait_for_timeout(300)
    ck('the steps preview shows three steps', pg.evaluate("document.querySelectorAll('#stepprev li,#stepprev .st,#stepprev > *').length") >= 3)
    if not pg.query_selector('button[data-onclick^="mYtOpen"]'):
        pg.evaluate("setOrg('ytOn',1)"); pg.wait_for_timeout(800)  # YouTube is off until the organization turns it on
        pg.evaluate("render()"); pg.wait_for_timeout(300)
    yb = pg.query_selector('button[data-onclick^="mYtOpen"]')
    ck('YouTube can be added once the organization allows it', yb is not None)
    if pg.evaluate("!!(typeof M!=='undefined'&&M)"):
        print('  (a window is open: ' + pg.evaluate("document.querySelector('#modal').innerText.slice(0,200)") + ')')
        shot(pg, '05a-window')
    if yb:
        yb.click(); pg.wait_for_timeout(200)
        inp = pg.query_selector('.vyt:not([hidden]) input')
        inp.fill('https://www.youtube.com/watch?v=dQw4w9WgXcQ'); inp.press('Enter'); pg.wait_for_timeout(300)
    pg.get_by_role('radio', name='מחשבים ותוכנה').first.click(); pg.wait_for_timeout(200)
    with pg.expect_file_chooser() as fc:
        pg.locator('button:has-text("מהגלריה")').first.click()
    fc.value.set_files(PIC); pg.wait_for_timeout(1500)
    ck('a picture is added to the guide', pg.evaluate("document.querySelectorAll('#root img[src^=\"data:\"],#root img[src*=\"/api/media/\"],#root img[src^=\"blob:\"]').length") >= 1)
    pg.locator('#root button:has-text("כל חברת בדיקה")').first.click(); pg.wait_for_timeout(200)  # the default is "my unit"
    shot(pg, '05-editor')
    pg.evaluate("publish()"); pg.wait_for_timeout(1500)
    gid = srv(pg, "((D.extra||[]).find(p=>p.title==='הגדרת מדפסת רשת')||{}).id")
    ck('the guide is published', bool(gid))
    ck('the guide keeps its steps', srv(pg, f"((D.extra||[]).find(p=>p.id==='{gid}')||{{}}).steps.length===3"))
    shot(pg, '05-guide')

    # ---------------- a question, an answer, solved
    page(pg, "go('new')")
    pg.get_by_role('button', name='שאלה').first.click(); pg.wait_for_timeout(400)
    pg.fill('#npT', 'למה המדפסת לא מקבלת כתובת?')
    pg.fill('#npB', 'היא מראה 169.254')
    pg.get_by_role('radio', name='מדפסות').first.click(); pg.wait_for_timeout(200)
    pg.evaluate("publish()"); pg.wait_for_timeout(1500)
    qid = srv(pg, "((D.extra||[]).find(p=>p.title==='למה המדפסת לא מקבלת כתובת?')||{}).id")
    ck('the question is published', bool(qid))
    # an answer, and the asker marks it as the one that worked
    page(pg, f"openPost('{qid}')")
    box = pg.query_selector('#ansT')
    shot(pg, '06-question')
    if box:
        box.fill('בודקים את הכבל ואת ה-DHCP'); pg.locator(f"button[data-onclick=\"addAnswer('{qid}')\"]").first.click(); pg.wait_for_timeout(1500)
    ck('an answer is kept', srv(pg, f"((D.answers||{{}})['{qid}']||[]).length>=1"), srv(pg, f"JSON.stringify((D.answers||{{}})['{qid}']||null)"))
    acc = pg.locator("button[data-onclick^=\"acceptAns(\"]").first
    if acc.count():
        acc.click(); pg.wait_for_timeout(1200)
    ck('the answer that worked is marked', srv(pg, f"!!(D.accept||{{}})['{qid}']"), srv(pg, "JSON.stringify(D.accept||null)"))
    # a file
    page(pg, "go('new')")
    pg.get_by_role('button', name='קובץ').first.click(); pg.wait_for_timeout(400)
    pg.fill('#npT', 'רשימת בדיקה לפתיחת אתר')
    pg.get_by_role('radio', name='נהלים').first.click(); pg.wait_for_timeout(200)
    with pg.expect_file_chooser() as fc:
        pg.get_by_role('button', name='בחירת קובץ PDF').click()
    fc.value.set_files(PDF)
    pg.wait_for_timeout(1500)
    pg.evaluate("publish()"); pg.wait_for_timeout(1500)
    ck('the file is published', srv(pg, "(D.extra||[]).some(p=>p.title==='רשימת בדיקה לפתיחת אתר')"))

    # ---------------- content packs
    j = pg.evaluate("(async()=>{const r=await SRV.api('/api/packs');return [r.status,await r.json()]})()")
    ck('the content packs list answers', j[0] == 200, j)
    packs = (j[1] or {}).get('packs') or []
    if packs:
        pid = packs[0]['id']
        pv = pg.evaluate(f"(async()=>{{const r=await SRV.api('/api/packs/{pid}');return r.status}})()")
        ck('a pack can be previewed', pv == 200, pv)
        n0 = srv(pg, "(D.extra||[]).length")
        ld = pg.evaluate(f"(async()=>{{const r=await SRV.api('/api/packs/{pid}/load',{{method:'POST',body:JSON.stringify({{target:'org'}})}});return r.status}})()")
        n1 = srv(pg, "(D.extra||[]).length")
        ck('a pack loads its posts', ld == 200 and n1 > n0, (ld, n0, n1))
        rm = pg.evaluate(f"(async()=>{{const r=await SRV.api('/api/packs/{pid}/remove',{{method:'POST',body:'{{}}'}});return r.status}})()")
        ck('a pack is removed again', rm == 200 and srv(pg, "(D.extra||[]).length") == n0, rm)

    # ---------------- privacy policy and About
    page(pg, "go('settings')", 2200)
    shot(pg, '06-settings')
    st = pg.evaluate("(async()=>{const r=await fetch('/privacy-policy');return [r.status,(await r.text()).length]})()")
    ck('the privacy policy page answers', st[0] in (200, 404), st)
    page(pg, "go('about')", 2500)
    ck('About has the line', pg.evaluate("[...document.querySelectorAll('.abhead img')].some(i=>i.alt.includes('Kohai today. Senpai tomorrow.'))"))
    shot(pg, '07-about')

    # ---------------- two-step sign-in without a mail server: a clear message
    page(pg, "S.metab='settings';go('me')")
    msg = pg.evaluate("(async()=>{const u=me();const r=await SRV.api('/api/admin/mail/test',{method:'POST',body:JSON.stringify({to:'admin@test.example'})});return [r.status,await r.text()]})()")
    ck('a mail test without a mail server answers with a reason', msg[0] in (200, 400, 409, 503) and len(msg[1]) > 5, msg)

    # ---------------- backup now, then sign out
    bk = pg.evaluate("(async()=>{const r=await SRV.api('/api/admin/backup',{method:'POST',body:'{}'});return r.status})()")
    ck('a backup is made', bk == 200, bk)
    page(pg, "S.metab='profile';go('me')")
    out = pg.locator('#root button:has-text("יציאה")').first
    if out.count():
        out.click(); pg.wait_for_timeout(1500)
    ck('sign-out returns to the sign-in page', pg.query_selector('#lu') is not None)
    ck('signed out on the server too', pg.evaluate("(async()=>(await fetch('/api/state')).status)()") == 401)

    # ---------------- the person's first sign-in: forced new password
    p2 = b.new_context(viewport={'width': 390, 'height': 844}, is_mobile=True, has_touch=True, locale='he-IL').new_page()
    p2.on('pageerror', lambda e: errs.append('tal: ' + str(e)[:200]))
    p2.goto(B + '/'); p2.wait_for_timeout(600)
    p2.click("button[data-onclick=\"setLook('lang','he')\"]"); p2.wait_for_timeout(200)
    p2.fill('#lu', 'tal'); p2.fill('#lp', temp); p2.click('button[data-onclick="doLogin()"]'); p2.wait_for_timeout(1500)
    ck('the temporary password asks for a new one', p2.query_selector('#p1') is not None, text(p2)[:200])
    shot(p2, '08-new-password')
    p2.fill('#p1', 'Tal-New-Password-77'); p2.fill('#p2', 'Tal-New-Password-77'); p2.click('button[data-onclick="doPw()"]'); p2.wait_for_timeout(2000)
    ck('the new password is kept and the site opens', p2.evaluate("typeof me==='function'&&!!me()&&!me().mustChange"))
    ck('the new person sees the guide', srv(p2, f"(D.extra||[]).some(p=>p.id==='{gid}')"))
    shot(p2, '09-tal-home')
    ck('no page errors', not errs, errs[:5])
    b.close()
print(f'{sum(res)}/{len(res)} passed')
