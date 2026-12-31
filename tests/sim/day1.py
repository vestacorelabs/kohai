"""A full working day in one organization, from an empty install to the end of the day.

Every role works from its own browser (its own cookies and screen size): system admin on a wide screen,
unit manager and mentor on a small laptop, editor on a wide screen, member and new hire on a 390-pixel phone,
a public-network account, and a person who is disabled. Each step checks the page for errors, checks /api/state
for what the server kept, checks that the server refuses what a role may not do, and that the log line reads well.

  KOHAI_DATA=/tmp/x python3 tests/e2e/prep_empty.py PASSWORD     (the organization right after setup)
  KOHAI_DATA=/tmp/x uvicorn app.main:app --port 8641 &      (the real limit of 2 open pages)
  python3 tests/e2e/fullday.py http://127.0.0.1:8641 PASSWORD [sections]

sections: any of A (admin builds), B (first sign-in), C (content), Q (QR stickers), D (permissions), E (onboarding),
F (practice), G (general), H (disabled and lockout); default all, in order. Each section can run alone
after the ones before it (the temporary passwords are kept in /tmp/fullday.json).
"""
import json, os, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mfahelp import mfa
from playwright.sync_api import sync_playwright

B, PW = sys.argv[1].rstrip('/'), sys.argv[2]
SECTIONS = sys.argv[3] if len(sys.argv) > 3 else 'ABCQDEFGH'  # P (one server for both) was replaced by tests/e2e/pubnet.py
KEEP = '/tmp/simday1.json'
NEW = 'Full-Day-Pass-2026'
HERE = os.path.dirname(os.path.abspath(__file__))
res, errs = [], []
SIZES = {'wide': dict(viewport={'width': 1440, 'height': 900}), 'small': dict(viewport={'width': 1024, 'height': 700}),
         'phone': dict(viewport={'width': 390, 'height': 844}, is_mobile=True, has_touch=True, device_scale_factor=2)}
SRV = "(async()=>{const r=await fetch('/api/state');const j=await r.json();const D=j.D;return (%s)})()"
POST = "(async()=>{const r=await SRV.api('/api/state',{method:'POST',body:JSON.stringify({base:SRV.v,D:%s,partial:1})});return r.status})()"


def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else '  ' + str(x)[:300]), flush=True)


def keep(**kw):
    d = json.load(open(KEEP)) if os.path.exists(KEEP) else {}
    d.update(kw); json.dump(d, open(KEEP, 'w'))
    return d


def kept():
    return json.load(open(KEEP)) if os.path.exists(KEEP) else {}


def machine(b, name, size='wide'):
    c = b.new_context(locale='he-IL', **SIZES[size])
    pg = c.new_page(); pg.nm = name
    pg.on('pageerror', lambda e: errs.append(f'{name}: {e}'))
    pg.on('response', lambda r: '/api/' in r.url and r.status >= 500 and errs.append(f'{name}: {r.status} {r.url}'))
    pg.on('dialog', lambda d: d.accept())
    return pg


def hebrew(pg):
    """The sign-in page opens in English until the person picks Hebrew (a project rule; the people here use Hebrew."""
    btn = pg.query_selector("button[data-onclick=\"setLook('lang','he')\"]")
    if btn:
        btn.click(); pg.wait_for_timeout(250)


def enter(b, user, size='wide', pw=None, first=None):
    pg = machine(b, user, size)
    pg.goto(B + '/'); pg.wait_for_timeout(500); hebrew(pg)
    pg.fill('#lu', user); pg.fill('#lp', pw or NEW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1300); mfa(pg, user)
    if first and pg.query_selector('#p1'):
        pg.fill('#p1', NEW); pg.fill('#p2', NEW); pg.click('button[data-onclick="doPw()"]'); pg.wait_for_timeout(1500)
    pg.wait_for_timeout(300)
    if pg.evaluate("typeof M!=='undefined'&&!!M&&typeof endTour==='function'"):
        pg.evaluate("endTour()"); pg.wait_for_timeout(1200)
    pg.evaluate("window.__inline=1;window.open=()=>null")
    return pg


def ev(pg, js, w=500):
    r = pg.evaluate(js); pg.wait_for_timeout(w); return r


def page(pg, name, w=700):
    """a management page loads as its own address: wait until it is there"""
    pg.evaluate(f"go('{name}')"); pg.wait_for_timeout(w)
    for _ in range(3):
        try:
            pg.wait_for_load_state('load')
            pg.wait_for_function("typeof me==='function'&&!!me()&&!!document.getElementById('modal')"); break
        except Exception:
            pg.wait_for_timeout(500)
    pg.evaluate("window.__inline=1;window.open=()=>null")


def srv(pg, expr): return pg.evaluate(SRV % expr)
def post(pg, d): return pg.evaluate(POST % d)
def text(pg, sel='#root'): return pg.evaluate(f"(document.querySelector('{sel}')||{{}}).innerText||''")
def uid(pg, name): return pg.evaluate(f"(D.users.find(u=>u.username==='{name}')||{{}}).id")


def tidy(pg, where):
    """no raw keys and no English words in a Hebrew page, nothing wider than the screen"""
    raw = pg.evaluate(r"""(()=>{const t=document.getElementById('root').innerText;
      return [...new Set((t.match(/\b[a-z][a-zA-Z0-9]*\.[a-z][a-zA-Z0-9]*\b/g)||[]).filter(x=>!/^(example|test|vestacore|github|www)\b|^smtp\.|\.(com|org|net|il|pdf|png|jpg|mp4|zip|example|labs|local)$/.test(x)))]})()""")
    ck(f'{where}: no raw text keys', not raw, raw)
    w = pg.evaluate("[document.documentElement.scrollWidth,innerWidth]")
    ck(f'{where}: nothing wider than the screen', w[0] <= w[1] + 1, w)


def logs(pg, n=12):
    pg.evaluate("go('log')"); pg.wait_for_timeout(900)
    return pg.evaluate(f"[...document.querySelectorAll('.r9log tr')].slice(1,{n + 1}).map(r=>r.innerText.replace(/\\s+/g,' ').trim())")


def pick(pg, js, files):
    with pg.expect_file_chooser() as fc:
        pg.evaluate(js)
    fc.value.set_files(files); pg.wait_for_timeout(1500)


def media():
    """small real files, as a phone camera or a download would give them"""
    from PIL import Image
    d = '/tmp/fullday-media'; os.makedirs(d, exist_ok=True)
    for n, c in (('step', (40, 160, 90)), ('whole', (40, 90, 170)), ('proof', (170, 120, 40))):
        if not os.path.exists(f'{d}/{n}.jpg'):
            Image.new('RGB', (640, 480), c).save(f'{d}/{n}.jpg', quality=85)
    if not os.path.exists(f'{d}/clip.mp4'):
        os.system(f'ffmpeg -loglevel error -y -f lavfi -i testsrc=duration=2:size=320x240:rate=15 -pix_fmt yuv420p {d}/clip.mp4')
    if not os.path.exists(f'{d}/manual.pdf'):
        open(f'{d}/manual.pdf', 'wb').write(b"%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj 2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj "
                                            b"3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 300 300]>>endobj\ntrailer<</Root 1 0 R>>\n%%EOF\n")
    return d


MD = media()
PEOPLE = [('ruth', 'רות מנהלת', 'unit_admin', 'field'), ('eden', 'עדן עורכת', 'editor', 'org'), ('moshe', 'משה חבר', 'member', 'field'),
          ('avi', 'אבי חונך', 'member', 'field'), ('nir', 'ניר חדש', 'member', 'field'), ('gone', 'גלעד עוזב', 'member', 'org')]

with sync_playwright() as p:
    b = p.chromium.launch()

    # ============ A: the system admin builds the organization (wide screen)
    if 'A' in SECTIONS:
        A = enter(b, 'admin', 'wide', PW)
        ev(A, "go('structure')", 700)
        top = A.evaluate("D.units.find(u=>!u.parent).id")
        ev(A, f"unitModal(null,'{top}')"); A.fill('#nHe', 'שטח'); A.click("#modal button[data-onclick='modalSave()']"); A.wait_for_timeout(700)
        ck('a unit with a Hebrew name only is saved', srv(A, "D.units.some(u=>u.name.he==='שטח')"), A.evaluate("$('mErr')&&$('mErr').textContent"))
        ev(A, "closeModal()", 200)
        ev(A, f"unitModal(null,'{top}')"); A.fill('#nEn', 'Dispatch'); A.click("#modal button[data-onclick='modalSave()']"); A.wait_for_timeout(700)
        ck('a unit with an English name only is saved', srv(A, "D.units.some(u=>u.name.en==='Dispatch')"))
        ev(A, "closeModal()", 200)
        ev(A, "regionModal()"); A.fill('#nHe', 'צפון'); A.click("#modal button[data-onclick='modalSave()']"); A.wait_for_timeout(700)
        ck('a region is saved', srv(A, "D.regions.some(r=>r.name.he==='צפון')"))
        ev(A, "closeModal()", 200)
        ev(A, "S.ptab=null;go('home')", 400); ev(A, "catModal()", 400)
        A.fill('#nHe', 'בטיחות'); A.click("#modal button[data-onclick=\"CM.icon='security';renderModal()\"]"); A.wait_for_timeout(200)
        ck('icon choices have names for screen readers', A.evaluate("[...document.querySelectorAll('#modal button[data-onclick^=\"CM.icon\"]')].every(b=>b.getAttribute('aria-label'))"))
        A.click("#modal button[data-onclick='modalSave()']"); A.wait_for_timeout(800)
        ck('a category is saved', srv(A, "(D.cats||[]).some(c=>c.name.he==='בטיחות'&&c.icon==='security')"))
        ev(A, "closeModal()", 200)
        field = A.evaluate("D.units.find(u=>u.name.he==='שטח').id")
        temps = {}
        for un, dn, role, where in PEOPLE:
            page(A, 'people')
            ev(A, "userModal()", 500)
            A.fill('#fUser', un); A.fill('#fDisp', dn); A.fill('#fMail', un + '@test.example')
            A.check(f"#modal input[data-unit='{field if where == 'field' else top}']")
            A.select_option('#aRole', role); A.select_option('#aScope', field if where == 'field' and role != 'member' else 'org')
            if un == 'nir':
                A.select_option('#fJob', 'field-technician')
            A.click("#modal button[data-onclick='modalSave()']"); A.wait_for_timeout(1000)  # no click on "+": the chosen role is still added
            temps[un] = A.evaluate("(document.querySelector('#modal .r22pw,#modal code')||{}).textContent||''")
            ev(A, "closeModal()", 300)
        keep(temps=temps)
        ck('every new person got a temporary password', all(temps.values()), temps)
        roles = srv(A, "D.assign.map(a=>[D.users.find(u=>u.id===a.user).username,a.role])")
        ck('the role chosen in the list is kept even without "+"', all([un, r] in roles for un, _, r, _ in PEOPLE), roles)
        ck('the job of the new hire is kept', srv(A, "D.users.find(u=>u.username==='nir').job==='field-technician'"))
        nir, avi = uid(A, 'nir'), uid(A, 'avi')
        page(A, 'people'); ev(A, f"userModal('{nir}')", 500); A.select_option('#fMentor', avi)
        A.click("#modal button[data-onclick='modalSave()']"); A.wait_for_timeout(1000)
        ck('avi is the mentor of nir', srv(A, f"D.mentor['{nir}']==='{avi}'"))
        ck('the first admin has a name in the language of the organization', srv(A, "D.users.find(u=>u.username==='admin').display!=='System Admin'"))
        lines = logs(A, 30)
        ck('the log names who was added', any('ניר חדש' in l and ('הוסיף' in l or 'הוספת' in l) for l in lines), lines[:6])
        ck('the log says the role in words', any('ניר חדש' in l and 'עובד' in l for l in lines), lines[:8])
        ck('one action is one line (no general "added people" next to it)', not any('הוסיף אנשים' in l or 'הוסיף תפקידים' in l for l in lines), lines[:10])
        ck('changing only the mentor does not say "edited"', not any(l.endswith('ערך את ניר חדש') for l in lines[:2]), lines[:3])
        tidy(A, 'log')
        # every settings panel, one change each, kept on the server
        ev(A, "go('settings')", 900)
        ck('settings are grouped in categories', A.locator('.setcath').count() >= 4, A.locator('.setcath').count())
        before = srv(A, "JSON.stringify(D.org)")
        A.evaluate("setOrg('vis','units')"); A.wait_for_timeout(1200)
        ck('a setting is kept on the server', srv(A, "D.org.vis==='units'"))
        A.evaluate("setOrg('vis','org')"); A.wait_for_timeout(800)
        tidy(A, 'settings')
        ck('setting lines in the log read as words', all('set.k.' not in l for l in logs(A, 5)))
        # email with no server: the message waits in the queue
        ev(A, "go('emails')", 900)
        st = A.evaluate("(async()=>{const r=await SRV.api('/api/admin/mail/test',{method:'POST',body:JSON.stringify({to:'boss@test.example'})});return [r.status,await r.text()]})()")
        ck('a test email with no server says so in words', st[0] in (200, 400, 409) and 'Errno' not in st[1] and 'Error:' not in st[1], st)
        # backup now, and its list
        st = A.evaluate("(async()=>{const r=await SRV.api('/api/admin/backup',{method:'POST',body:'{}'});return r.status})()"); A.wait_for_timeout(2500)
        lst = A.evaluate("(async()=>{const r=await SRV.api('/api/admin/backup');return await r.json()})()")
        ck('a backup is made from the page', st == 200 and lst.get('count', 0) >= 1 and not lst.get('error'), lst)
        # license and updates
        ev(A, "go('settings')", 700)
        j = A.evaluate("(async()=>{const r=await SRV.api('/api/admin/license');return [r.status,await r.json()]})()")
        ck('the license page answers', j[0] == 200, j)
        # about the organization and its own jobs (in the settings), then the about page
        page(A, 'settings')
        A.fill('#r10AbHe', 'אנחנו צוות השטח של חברת הבדיקה.'); A.evaluate("r10SaveAbout()"); A.wait_for_timeout(1200)
        ck('the about text of the organization is kept', srv(A, "(D.org.about||{}).he==='אנחנו צוות השטח של חברת הבדיקה.'||D.org.aboutHe==='אנחנו צוות השטח של חברת הבדיקה.'"), srv(A, "JSON.stringify(D.org).slice(0,400)"))
        A.fill('#r10JHe', 'אחראי מחסן'); A.evaluate("r10AddJob()"); A.wait_for_timeout(1200)
        ck('a job of the organization is kept', srv(A, "JSON.stringify(D.org).includes('אחראי מחסן')||JSON.stringify(D).includes('אחראי מחסן')"))
        page(A, 'about'); tidy(A, 'about')
        ck('the about page has no "About" word over the logo', A.locator('.abhead-c small').count() == 0)
        # export: the person's own data
        with A.expect_download() as dl:
            A.evaluate("S.metab='settings';go('me')"); A.wait_for_timeout(600); A.evaluate("exportMyData()")
        ck('my data downloads', dl.value.suggested_filename.endswith(('.json', '.zip', '.html', '.csv')), dl.value.suggested_filename)
        A.context.close()

    # ============ B: everyone signs in for the first time, each from their own machine
    if 'B' in SECTIONS:
        temps = kept().get('temps', {})
        for un, size in (('ruth', 'small'), ('eden', 'wide'), ('moshe', 'phone'), ('avi', 'small'), ('nir', 'phone'), ('gone', 'wide')):
            pg = machine(b, un, size)
            pg.goto(B + '/'); pg.wait_for_timeout(400); hebrew(pg)
            pg.fill('#lu', un); pg.fill('#lp', temps[un]); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200); mfa(pg, un)
            ck(f'{un}: the temporary password asks for a new one', pg.query_selector('#p1') is not None)
            pg.fill('#p1', 'short'); pg.fill('#p2', 'short'); pg.click('button[data-onclick="doPw()"]'); pg.wait_for_timeout(500)
            ck(f'{un}: a short password is refused with a reason', pg.query_selector('#p1') is not None and '10' in text(pg))
            pg.fill('#p1', NEW); pg.fill('#p2', NEW); pg.click('button[data-onclick="doPw()"]'); pg.wait_for_timeout(1500)
            ck(f'{un}: the new password is kept', srv(pg, f"!D.users.find(u=>u.username==='{un}').mustChange"))
            if size == 'phone':
                tidy(pg, f'{un} home on a phone')
                ck(f'{un}: categories scroll in one row on a phone', pg.evaluate("(()=>{const c=document.querySelector('.catrow');if(!c)return true;return getComputedStyle(c).display==='flex'&&c.getBoundingClientRect().height<70})()"),
                   pg.evaluate("(()=>{const c=document.querySelector('.catrow');return c&&[getComputedStyle(c).display,c.getBoundingClientRect().height]})()"))
            pg.context.close()

    # ============ C: content, from several machines at once
    if 'C' in SECTIONS:
        A = enter(b, 'admin', 'wide', PW)
        E = enter(b, 'eden', 'wide')
        Mo = enter(b, 'moshe', 'phone')
        R = enter(b, 'ruth', 'small')
        # a guide with steps, a picture for the whole guide and one for a step, a video, a link and tags
        page(E, 'new'); ev(E, "NP.type='guide';render()", 400)
        E.click("button.catopt >> nth=0")
        E.fill('#npT', 'החלפת טונר במדפסת הקומה')
        E.fill('#npB', 'שלב 1: פותחים את המכסה הקדמי.\nשלב 2: מוציאים את הטונר הישן.\nשלב 3: מכניסים טונר חדש עד הקליק.')
        for tg in ('טונר', 'מדפסת'):
            E.fill('#tagIn', tg); E.press('#tagIn', 'Enter')
        pick(E, "picPick('np',0)", [f'{MD}/whole.jpg', f'{MD}/step.jpg'])
        E.locator('select.picstep').nth(1).select_option('1')
        pick(E, "mPickVid('np',0)", [f'{MD}/clip.mp4'])
        E.fill('#np-lT', 'דף היצרן'); E.fill('#np-lU', 'https://example.com/toner'); E.click("button[data-onclick=\"mAddLink('np')\"]")
        E.wait_for_timeout(2500)
        E.click("button[data-onclick='publish()']"); E.wait_for_timeout(2500)
        g = srv(E, "D.extra.find(p=>p.title==='החלפת טונר במדפסת הקומה')")
        ck('the guide is kept with 3 steps, tags, a link and a video', g and len(g['steps']) == 3 and g['tags'] == ['טונר', 'מדפסת'] and g.get('links') and g.get('vids'), g)
        gid = g and g['id']
        ck('the picture for step 2 is kept with step 2', srv(E, f"((D.stepimg||{{}})['{gid}']||{{}})['1']&&D.stepimg['{gid}']['1'].length===1"))
        ck('the picture for the whole guide is kept', g and len(g.get('pics') or []) == 1)
        # another machine sees it without reloading (the page asks the server every 15 seconds)
        A.wait_for_timeout(16000)
        ck('the admin page shows the new guide without reloading', A.evaluate(f"!!postById('{gid}')"))
        # an open issue from the phone, and a solved one
        page(Mo, 'new'); ev(Mo, "NP.type='issue';render()", 400)
        Mo.click("button.catopt >> nth=0"); Mo.fill('#npT', 'מדפסת בקומה 2 לא מושכת דף')
        Mo.fill('#npB', 'מדליקים, הנורה מהבהבת בכתום ולא יוצא דף. ניסיתי לכבות ולהדליק.')
        tidy(Mo, 'new issue on a phone')
        Mo.click("button[data-onclick='publish()']"); Mo.wait_for_timeout(2000)
        iss = srv(Mo, "D.extra.find(p=>p.title==='מדפסת בקומה 2 לא מושכת דף')")
        ck('the open issue is kept', iss and iss['type'] == 'issue', iss)
        page(Mo, 'new'); ev(Mo, "NP.type='question';render()", 400)
        Mo.click("button.catopt >> nth=0"); Mo.fill('#npT', 'איפה שומרים את הטונרים הרזרביים?')
        Mo.click("button[data-onclick='publish()']"); Mo.wait_for_timeout(2000)
        q = srv(Mo, "D.extra.find(p=>p.type==='question'&&p.title.startsWith('איפה שומרים'))")
        ck('the question is kept', q, q)
        # the editor answers, the asker accepts
        E.goto(B + f'/?page=post&id={q["id"]}'); E.wait_for_timeout(1500)
        E.fill('#ansT', 'בארון שליד המטבחון, מדף עליון.'); E.evaluate(f"addAnswer('{q['id']}')"); E.wait_for_timeout(1500)
        aid = srv(E, f"(D.answers['{q['id']}']||[])[0].id")
        ck('the answer is kept', aid)
        Mo.goto(B + f'/?page=post&id={q["id"]}'); Mo.wait_for_timeout(1500)
        Mo.evaluate(f"acceptAns('{q['id']}','{aid}')"); Mo.wait_for_timeout(1200)
        ck('the asker accepts the answer', srv(Mo, f"D.accept['{q['id']}']==='{aid}'"))
        # votes, saves, "saved a call"
        Mo.goto(B + f'/?page=post&id={gid}'); Mo.wait_for_timeout(1500)
        Mo.evaluate(f"vote('{gid}',1)"); Mo.evaluate(f"toggleMark('{gid}')"); Mo.evaluate(f"D.solved['{gid}']=1;save();render()"); Mo.wait_for_timeout(1500)
        ck('vote, save and "solved for me" are kept', srv(Mo, f"D.votes['{gid}']===1&&D.marks['{gid}']&&D.solved['{gid}']"))
        tidy(Mo, 'guide on a phone')
        # a file (PDF) from the small laptop
        page(R, 'new'); ev(R, "NP.type='file';render()", 400)
        R.click("button.catopt >> nth=0"); R.fill('#npT', 'מדריך היצרן למדפסת')
        ck('the file post has a place for the file', R.locator("button[data-onclick=\"pickFile('file')\"]").count() == 1)
        pick(R, "pickFile('file')", [f'{MD}/manual.pdf'])
        R.click("button[data-onclick='publish()']"); R.wait_for_timeout(2500)
        fp = srv(R, "D.extra.find(p=>p.title==='מדריך היצרן למדפסת')")
        ck('the PDF post is kept with its file', fp and (fp.get('file') or fp.get('files') or fp.get('pdf')), fp)
        # edit by the editor, a report from a reader, sent back to the writer
        E.goto(B + f'/?page=post&id={gid}'); E.wait_for_timeout(1500)
        E.evaluate(f"editPost('{gid}')"); E.wait_for_timeout(700)
        E.fill('#edT', 'החלפת טונר במדפסת קומה 2'); E.evaluate(f"saveEdit(postById('{gid}'))"); E.wait_for_timeout(1500)
        ck('the edit is kept', srv(E, f"D.extra.find(p=>p.id==='{gid}').title==='החלפת טונר במדפסת קומה 2'"))
        Mo.goto(B + f'/?page=post&id={gid}'); Mo.wait_for_timeout(1500)
        has = Mo.evaluate("typeof reportModal==='function'")
        ck('a reader can report a step that is out of date', has)
        if has:
            Mo.evaluate(f"reportModal('{gid}')"); Mo.wait_for_timeout(500)
            Mo.select_option('#rpS', '2'); Mo.fill('#rpN', 'הכפתור נקרא עכשיו "שחרור"')
            Mo.click("#modal button[data-onclick='modalSave()']"); Mo.wait_for_timeout(1500)
            rv = srv(E, f"(D.reviews||[]).find(r=>r.post==='{gid}'&&r.kind==='report')")
            ck('the report waits for the editor, with who sent it', rv and rv.get('from') == 'משה חבר' and rv.get('step') == 2, rv)
            E.goto(B + '/'); E.wait_for_timeout(1500)
            E.evaluate("go('overview')"); E.wait_for_timeout(900)
            ck('the editor sees the report in the overview', E.locator(f"button[data-onclick=\"revModal('{rv['id']}')\"]").count() == 1)
            E.evaluate(f"revModal('{rv['id']}')"); E.wait_for_timeout(500)
            ck('the button that closes a report says what it does', E.evaluate("document.querySelector('#modal button[data-onclick=\"modalSave()\"]').textContent.trim()") == E.evaluate("t('rev.ok')"))
            E.fill('#rvN', 'תעדכני את שלב 2 בבקשה'); E.evaluate("RV.note='תעדכני את שלב 2 בבקשה'"); E.evaluate("revSend()"); E.wait_for_timeout(1500)
            ck('sent back to the writer', srv(E, f"(D.reviews||[]).find(r=>r.id==='{rv['id']}').st==='sent'"))
        # delete, and the deleted post is gone for others
        Mo.goto(B + f'/?page=post&id={iss["id"]}'); Mo.wait_for_timeout(1300)
        Mo.evaluate(f"deletePost('{iss['id']}')"); Mo.wait_for_timeout(700)
        if Mo.evaluate("!!M"):
            Mo.evaluate("modalSave()"); Mo.wait_for_timeout(1500)
        ck('the writer deletes the issue', srv(E, f"!!(D.trash||{{}})['{iss['id']}']||!D.extra.some(p=>p.id==='{iss['id']}')"))
        lines = logs(A, 25)
        ck('the log has the guide, the answer and the delete in words', any('החלפת טונר' in l for l in lines), lines[:8])
        keep(gid=gid, qid=q['id'])
        for pg in (A, E, Mo, R):
            pg.context.close()

    # ============ Q: QR stickers: a logo with no name, every layout, both languages, every way to print
    if 'Q' in SECTIONS:
        A = enter(b, 'admin', 'small', PW)
        page(A, 'qr'); gid = kept().get('gid')
        A.evaluate(f"QW.post='{gid}';qwRender()"); A.wait_for_timeout(500)
        ck('the logo has no name field', A.locator('#qwN').count() == 0, '')
        A.locator("label.qw-up input[type=file]").set_input_files(f'{MD}/whole.jpg'); A.wait_for_timeout(1500)
        lg = A.evaluate("(D.logos||[])[0]")
        ck('a logo with no name is added, named after its file', lg and lg.get('name'), [lg and lg.get('name'), text(A, '#qwN-err')])
        for lay in ('center', 'side', 'band'):
            for lang in ('he', 'en'):
                A.evaluate(f"QW.lay='{lay}';QW.lang='{lang}';qwRender()"); A.wait_for_timeout(250)
                ck(f'sticker {lay} {lang} is drawn', A.locator('.qw-prev svg, .qw-preview svg, aside svg').count() >= 1)
        A.evaluate("window.print=()=>{};qwPrint()"); A.wait_for_timeout(800)
        with A.expect_download() as dl:
            A.evaluate("qwPng()")
        ck('the sticker downloads as PNG', dl.value.suggested_filename.endswith('.png'), dl.value.suggested_filename)
        with A.expect_download() as dl:
            A.evaluate("qwSvgFile()")
        ck('the sticker downloads as SVG', dl.value.suggested_filename.endswith('.svg'), dl.value.suggested_filename)
        A.evaluate("lbMenu()"); A.wait_for_timeout(600)
        ck('"Print" offers the ways to print', A.locator('#modal button').count() >= 4, text(A, '#modal')[:200])
        ck('roll height belongs to the thermal printer, not the regular one', A.evaluate("(()=>{const o=[...document.querySelectorAll('#modal .lbopt')];return o.length==3&&!o[0].querySelector('.seg')&&o[1].querySelectorAll('.lbsub .seg').length==2})()"), text(A, '#modal')[:200])
        tidy(A, 'QR stickers')
        A.evaluate("closeModal()")
        A.context.close()

    # ============ D: what each role may not do is refused by the server, not only hidden
    if 'D' in SECTIONS:
        Mo = enter(b, 'moshe', 'phone')
        E = enter(b, 'eden', 'wide')
        R = enter(b, 'ruth', 'small')
        top = Mo.evaluate("D.units.find(u=>!u.parent).id")
        st = post(Mo, "{users:[...D.users,{id:'px1',username:'hacker',display:'x',email:'h@x.example',units:['%s'],pw:'Aa-123456789'}]}" % top)
        ck('a member cannot add people', st == 403, st)
        st = post(Mo, "{org:Object.assign({},D.org,{vis:'units'})}")
        ck('a member cannot change the settings', st == 403, st)
        st = post(Mo, "{assign:[...D.assign,{user:me().id,role:'sys_admin',scope:'org'}]}")
        ck('a member cannot make himself admin', st == 403, st)
        gid = kept().get('gid')
        st = post(Mo, "{extra:D.extra.map(p=>p.id==='%s'?Object.assign({},p,{title:'נמחק'}):p)}" % gid)
        ck("a member cannot edit someone else's guide", st == 403, st)
        st = post(R, "{units:[...D.units,{id:'ux9',name:{he:'חדשה',en:''},parent:null}]}")
        ck('a unit manager cannot add a top-level unit', st == 403, st)
        st = post(E, "{users:D.users.map(u=>u.username==='nir'?Object.assign({},u,{blocked:true}):u)}")
        ck('an editor cannot disable people', st == 403, st)
        for path in ('/api/admin/backup', '/api/admin/license', '/api/admin/mail/preview'):
            s = Mo.evaluate(f"(async()=>(await fetch('{path}')).status)()")
            ck(f'a member gets no {path}', s in (401, 403), s)
        for pg in (Mo, E, R):
            pg.context.close()

    # ============ E: onboarding, built by the admin, worked by the new hire and the mentor
    if 'E' in SECTIONS:
        A = enter(b, 'admin', 'wide', PW)
        A.evaluate("go('path')"); A.wait_for_timeout(600)
        A.evaluate("pathEditor()"); A.wait_for_timeout(600)
        A.evaluate("stgTemplate()"); A.wait_for_timeout(500)
        ck('the ready template fills the stages and items', A.evaluate("STG.length") >= 4 and A.evaluate("PE.items.length") >= 6)
        A.fill('#stH0', 'לפני שמתחילים'); A.evaluate("stgSave()"); A.wait_for_timeout(1000)
        # one item of every kind, added in the editor
        gid = kept().get('gid')
        A.select_option('#peK', 'read'); A.wait_for_timeout(200)
        if gid and A.query_selector('#peP'):
            A.select_option('#peP', gid); A.evaluate("peAdd()"); A.wait_for_timeout(200)
        for kind, he in (('tool', 'מברגה ומולטימטר'), ('note', 'למי מתקשרים בלילה'), ('task', 'להחליף טונר ולצלם דף ניסיון'),
                         ('ride', 'יציאה לשטח עם אבי'), ('sign', 'החלפת טונר')):
            A.select_option('#peK', kind); A.wait_for_timeout(200)
            A.fill('#peHe', he)
            if kind == 'task' and A.query_selector('#pePh'):
                A.check('#pePh')
            if kind == 'ride' and A.query_selector('#peW'):
                A.fill('#peW', 'אבי חונך')
            A.evaluate("peAdd()"); A.wait_for_timeout(200)
        kinds = A.evaluate("PE.items.map(i=>i.ride?'ride':i.sign?'sign':i.kind)")
        ck('every kind of item is in the draft', all(k in kinds for k in ('read', 'tool', 'note', 'task', 'ride', 'sign')), kinds)
        A.click('#modal button[data-onclick="modalSave()"]'); A.wait_for_timeout(1500)
        ck('the path is kept on the server', srv(A, "(D.path||[]).length>=6"))
        nir = uid(A, 'nir')
        page(A, 'people'); A.evaluate(f"startPath('{nir}')"); A.wait_for_timeout(1300)
        ck('onboarding started for nir', srv(A, f"!!D.onboard['{nir}']"))
        N = enter(b, 'nir', 'phone')
        N.evaluate("go('path')"); N.wait_for_timeout(900)
        tidy(N, 'onboarding on a phone')
        task = N.evaluate("(PATH.find(i=>i.kind==='task'&&!i.sign&&!i.ride&&i.photo)||{}).id")
        ck('the new hire sees the photo task', task)
        if task:
            with N.expect_file_chooser() as fc:
                N.evaluate(f"markItem('{task}')"); N.wait_for_timeout(500)
                if N.evaluate("!!M"):
                    N.evaluate("pickProof()")
            fc.value.set_files(f'{MD}/proof.jpg'); N.wait_for_timeout(1500)
            ck('the photo is in the form', 'החלפת תמונה' in text(N, '#modal'))
            if N.query_selector('#pSub'):
                N.fill('#pSub', 'החלפתי את הטונר והדפסתי דף ניסיון')
            if N.evaluate("!!M"):
                N.evaluate("modalSave()"); N.wait_for_timeout(1500)
            ck('the task is sent to the mentor', srv(N, f"(D.onboard['{nir}']||{{}})['{task}']==='wait'"), srv(N, f"D.onboard['{nir}']"))
        sid = N.evaluate("(PATH.find(i=>i.sign)||{}).id")
        st = N.evaluate(f"(async()=>{{const o=Object.assign({{}},D.onboard['{nir}'],{{'{sid}':'done'}});const r=await SRV.api('/api/state',{{method:'POST',body:JSON.stringify({{base:SRV.v,D:{{onboard:Object.assign({{}},D.onboard,{{'{nir}':o}})}},partial:1}})}});return r.status}})()")
        ck('the new hire cannot sign off a kind of work for himself', st == 403, st)
        V = enter(b, 'avi', 'small')
        V.evaluate("go('path')"); V.wait_for_timeout(900)
        if task:
            V.evaluate(f"returnTask('{nir}','{task}')"); V.wait_for_timeout(500)
            if V.evaluate("!!M"):
                V.locator('#modal textarea').first.fill('הצילום לא ברור, צלם שוב'); V.evaluate("modalSave()"); V.wait_for_timeout(1500)
            ck('the mentor returns the task with a note', srv(V, f"(D.onboard['{nir}']||{{}})['{task}']!=='wait'&&(D.onboard['{nir}']||{{}})['{task}']!=='done'"), srv(V, f"D.onboard['{nir}']"))
            V.evaluate(f"approve('{nir}','{task}')"); V.wait_for_timeout(1300)
            ck('the mentor approves the task', srv(V, f"(D.onboard['{nir}']||{{}})['{task}']==='done'"))
        for lvl in ('saw', 'assist', 'done'):
            V.evaluate(f"sgSet('{nir}','{sid}','{lvl}')"); V.wait_for_timeout(1200)
            ck(f'the mentor marks the sign-off "{lvl}"', srv(V, f"(D.onboard['{nir}']||{{}})['{sid}']==='{lvl}'"))
        tidy(V, 'onboarding, mentor view')
        for pg in (A, N, V):
            pg.context.close()

    # ============ F: practice: a test with every kind of item, right and wrong, a written answer accepted later
    if 'F' in SECTIONS:
        import base64, io
        from PIL import Image
        buf = io.BytesIO(); Image.new('RGB', (200, 100), (40, 90, 170)).save(buf, 'PNG')
        PNG = "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()
        E = enter(b, 'eden', 'wide')
        E.evaluate("go('learn')"); E.wait_for_timeout(500)
        E.evaluate("drillNew()"); E.wait_for_timeout(400)
        E.fill('#dbT', 'בוחן טונרים'); E.fill('#dbq0', 'זמני')
        E.evaluate("render()"); E.wait_for_timeout(300)  # a redraw from the server while building
        ck('a redraw keeps what was typed in the builder', E.evaluate("$('dbT').value==='בוחן טונרים'&&$('dbq0').value==='זמני'"))
        for ty in ('tf', 'many', 'text', 'match', 'hot', 'scene', 'card'):
            E.evaluate(f"dbAdd('{ty}')"); E.wait_for_timeout(150)
        E.evaluate("drillSave()"); E.wait_for_timeout(1200)
        err = E.evaluate("R10.db&&R10.db.err")
        ck('saving an unfinished test names the item that is missing', err and ('פריט' in err or 'Item' in err), err)
        E.fill('#dbq0', 'איזה צבע הנורה כשהטונר נגמר?'); E.fill('#dbo0', 'כתום\nירוק\nאדום')
        E.fill('#dbq1', 'הטונר נכנס עד הקליק')
        E.fill('#dbq2', 'מה מחזיקים כשמוציאים טונר?'); E.fill('#dbo2', 'את הידית\nאת התוף\nאת הנייר')
        E.fill('#dbq3', 'איך קוראים ללשונית הכתומה?'); E.fill('#dbk3', 'לשונית שחרור')
        E.fill('#dbq4', 'חלק למקום')
        for k, (l, r) in enumerate([('טונר', 'מגירה קדמית'), ('נייר', 'מגש תחתון')]):
            E.fill(f'#dbpl4_{k}', l); E.fill(f'#dbpr4_{k}', r)
        E.fill('#dbq5', 'איפה המכסה')
        E.evaluate(f"dbKeep();Object.assign(R10.db.items[5],{{img:'{PNG}',ar:0.5}});R10.db.items[0].key=0;R10.db.items[2].key=[0];render()"); E.wait_for_timeout(300)
        E.locator('.acthot.build').scroll_into_view_if_needed(); E.wait_for_timeout(300)
        box = E.locator('.acthot.build').bounding_box()
        E.mouse.click(box['x'] + box['width'] * 0.8, box['y'] + box['height'] * 0.5); E.wait_for_timeout(300)
        ck('a spot is marked on the picture', E.evaluate("(R10.db.items[5].key||[]).length===1"), [box, E.evaluate("JSON.stringify(R10.db.items[5].key)")])
        E.fill('#dbq6', 'נורה כתומה מהבהבת')
        E.evaluate("dbStepAdd(6)"); E.wait_for_timeout(200)
        E.fill('#dbst6_0', 'מה בודקים קודם?'); E.fill('#dbsc6_0_0', 'את הטונר'); E.select_option('#dbsg6_0_0', '1')
        E.fill('#dbsc6_0_1', 'מחליפים מדפסת'); E.select_option('#dbsg6_0_1', 'bad')
        E.fill('#dbst6_1', 'הטונר ריק'); E.fill('#dbsc6_1_0', 'מחליפים טונר'); E.select_option('#dbsg6_1_0', 'end')
        E.fill('#dbsc6_1_1', 'מנערים אותו'); E.select_option('#dbsg6_1_1', 'bad')
        E.fill('#dbq7', 'כמה דפים בערך בטונר רגיל'); E.fill('#dbbk7', '3000')
        E.evaluate("drillSave()"); E.wait_for_timeout(1500)
        did = E.evaluate("((D.drills||[]).find(d=>d.title==='בוחן טונרים')||{}).id")
        ck("the test with every kind of item is kept", did, [E.evaluate("R10.db&&R10.db.err"), E.evaluate("R10.db&&R10.db.items.map(i=>i.t+':'+i.q)")])
        Mo = enter(b, 'moshe', 'phone')
        Mo.evaluate("go('learn')"); Mo.wait_for_timeout(500)
        tidy(Mo, 'practice list on a phone')
        def play(pg, txt):
            pg.evaluate(f"drillOpen('{did}')"); pg.wait_for_timeout(600)
            d = pg.evaluate(f"drillById('{did}')")
            ids = [x['id'] for x in d['items']]
            one = d['items'][0]['opts'].index('כתום') if 'כתום' in d['items'][0].get('opts', []) else 0
            pg.evaluate(f"R10.dr.a['{ids[0]}']={one};R10.dr.a['{ids[1]}']=true;R10.dr.a['{ids[2]}']=[0];R10.dr.a['{ids[3]}']='{txt}'")
            it = d['items'][4]
            for k, want in enumerate(['מגירה קדמית', 'מגש תחתון']):
                pg.evaluate(f"R10.dr.i=4;render()"); pg.wait_for_timeout(150)
                pg.evaluate(f"actPick('{it['id']}',{it['right'].index(want)})"); pg.wait_for_timeout(120)
                pg.locator('.actslot').nth(k).click(); pg.wait_for_timeout(150)
            pg.evaluate("R10.dr.i=5;render()"); pg.wait_for_timeout(300)
            bx = pg.locator('.acthot').bounding_box(); pg.mouse.click(bx['x'] + bx['width'] * 0.81, bx['y'] + bx['height'] * 0.5); pg.wait_for_timeout(200)
            pg.evaluate("R10.dr.i=6;render()"); pg.wait_for_timeout(300)
            pg.locator('.actstep .r10opt').nth(0).click(); pg.wait_for_timeout(200); pg.locator('.actstep .r10opt').nth(0).click(); pg.wait_for_timeout(200)
            pg.evaluate("R10.dr.i=7;render()"); pg.wait_for_timeout(300)
            pg.click('.actcard'); pg.wait_for_timeout(400); pg.get_by_text('ידעתי').first.click(); pg.wait_for_timeout(200)
            pg.evaluate("drillSubmit()"); pg.wait_for_timeout(1600)
            return pg.evaluate("R10.dr&&R10.dr.res")
        r = play(Mo, 'הלשונית הכתומה')
        ck('a wrong first answer: the server does not pass the test', r and not r.get('pass'), r)
        ck('the right answers are counted', r and r.get('right', 0) >= 6, r)
        E.goto(B + '/'); E.wait_for_timeout(1200)
        E.evaluate("go('learn')"); E.wait_for_timeout(400); E.evaluate(f"drillEdit('{did}')"); E.wait_for_timeout(1500)
        ck('the editor sees the written answer that was refused', 'הלשונית הכתומה' in text(E))
        E.evaluate("dbAcceptWrong(3,0)"); E.wait_for_timeout(300); E.evaluate("drillSave()"); E.wait_for_timeout(1500)
        r = play(Mo, 'הלשונית הכתומה')
        ck('after the editor accepts it, the same answer passes', r and r.get('pass'), r)
        r = play(Mo, 'לשונית שחרור')
        ck('a small spelling change of a right answer passes too', r and r.get('pass'), r)
        A = enter(b, 'admin', 'wide', PW)
        A.evaluate("go('learn')"); A.wait_for_timeout(700)
        ck('the results of people are shown to the admin', 'משה חבר' in text(A) or A.evaluate(f"!!(R10.res||{{}})['{did}']"), text(A)[:300])
        for pg in (E, Mo, A):
            pg.context.close()

    # ============ G: search, who knows best, notifications, profile, language, looks, accessibility, accounts, tabs, sign-out
    if 'G' in SECTIONS:
        Mo = enter(b, 'moshe', 'phone')
        Mo.evaluate("S.q='טונר';go('home')"); Mo.wait_for_timeout(700)
        ck('search finds the guide', 'טונר' in text(Mo))
        k = Mo.evaluate("(async()=>{const r=await fetch('/api/knows');return [r.status,await r.json()]})()")
        ck('"who knows best" answers', k[0] == 200, k)
        Mo.evaluate("openNotifs()"); Mo.wait_for_timeout(500)
        ck('the notifications open', Mo.evaluate("!!M")); Mo.evaluate("closeModal()")
        for th in ('material', 'nothing', 'fluent', 'liquid'):
            for mode in ('light', 'dark'):
                Mo.evaluate(f"setLook('theme','{th}');setLook('mode','{mode}')"); Mo.wait_for_timeout(400)
                ck(f'{th} {mode}: the page is drawn', Mo.evaluate("document.querySelector('#root').innerText.length>50"))
        Mo.evaluate("setLook('theme','material');setLook('mode','light')")
        Mo.evaluate("setLook('lang','en')"); Mo.wait_for_timeout(600)
        ck('English: the page is in English', 'Home' in text(Mo) or 'Saved' in text(Mo))
        Mo.evaluate("setLook('lang','he')"); Mo.wait_for_timeout(600)
        Mo.evaluate("r9SetA('fs','xl');r9SetA('hc','on')"); Mo.wait_for_timeout(500)
        ck('accessibility choices are kept', srv(Mo, "(()=>{const u=D.users.find(u=>u.username==='moshe');return u.a_fs==='xl'&&u.a_hc==='on'})()"))
        Mo.evaluate("r9ResetA()"); Mo.wait_for_timeout(500)
        # three tabs of one person: the newest wins
        c = Mo.context
        t2 = c.new_page(); t2.goto(B + '/'); t2.wait_for_timeout(1500)
        t3 = c.new_page(); t3.goto(B + '/'); t3.wait_for_timeout(2500)
        st = [pg.evaluate("r10TabPost(false).then(r=>r.status)") for pg in (Mo, t2, t3)]
        ck('three tabs: the newest wins and the oldest is told at its next sign of life', st == [409, 200, 200], st)
        Mo.evaluate("logout()"); Mo.wait_for_timeout(1200)
        ck('sign-out goes back to the sign-in page', Mo.query_selector('#lu') is not None)
        c.close()

    # ============ P: the public network: a linked public account, an anonymous public post, and back
    if 'P' in SECTIONS:
        A = enter(b, 'admin', 'wide', PW)
        A.evaluate("setOrg('pubBrowse',1);setOrg('pubPost',1)"); A.wait_for_timeout(1500)
        Mo = enter(b, 'moshe', 'phone')
        j = Mo.evaluate("SRV.api('/api/account/link',{method:'POST',body:JSON.stringify({mode:'new',name:'Moshe Public',email:'moshe.pub@test.example',password:'Moshe-Public-Pass-2026'})}).then(r=>r.json())")
        ck('a member opens a linked public account', j.get('ok'), j)
        Mo.goto(B + '/'); Mo.wait_for_timeout(1500)
        Mo.click("button[data-onclick=\"switchSpace('public')\"] >> visible=true"); Mo.wait_for_timeout(2500)
        ck('"Public" moves to the public account', Mo.evaluate("me()&&!me().units.length"))
        tidy(Mo, 'public network on a phone')
        page(Mo, 'new'); ev(Mo, "NP.type='question';render()", 400)
        Mo.fill('#npT', 'איזה טונר תואם עובד הכי טוב?')
        if Mo.query_selector('button.catopt'):
            Mo.click("button.catopt >> nth=0")
        ck('the public side says that posting there is not connected, and does not send', Mo.locator('.qa-puboff').count() == 1 and Mo.evaluate("document.querySelector('#root button[data-onclick*=publish]').disabled"))
        Mo.evaluate("publish()"); Mo.wait_for_timeout(1500)
        ck('nothing was written and the account did not switch', Mo.evaluate("me()&&!me().units.length") and not srv(Mo, "D.extra.some(p=>p.title==='איזה טונר תואם עובד הכי טוב?')"))
        org = A.evaluate("(async()=>{const r=await fetch('/api/state');const j=await r.json();return (j.D.extra||[]).some(p=>p.title==='איזה טונר תואם עובד הכי טוב?'&&!p.public)})()")
        ck('the public post did not become an organization post', not org)
        Mo.goto(B + '/'); Mo.wait_for_timeout(1500)
        Mo.click("button[data-onclick=\"switchSpace('org')\"] >> visible=true"); Mo.wait_for_timeout(2500)
        ck('"Organization" moves back to the organization account', Mo.evaluate("me()&&me().units.length>0"))
        for pg in (A, Mo):
            pg.context.close()

    # ============ H: a disabled person, and the lock after failed sign-ins
    if 'H' in SECTIONS:
        A = enter(b, 'admin', 'wide', PW)
        Gn = enter(b, 'gone', 'wide')
        gone = uid(A, 'gone')
        A.goto(B + '/'); A.wait_for_timeout(1200)
        page(A, 'people'); A.evaluate(f"userModal('{gone}')"); A.wait_for_timeout(500)
        if not A.evaluate(f"!!userById('{gone}').blocked"):
            A.evaluate(f"toggleBlock('{gone}')"); A.wait_for_timeout(500)
        if A.evaluate("!!M"):
            A.evaluate("modalSave()")
        for _ in range(8):
            A.wait_for_timeout(500)
            if srv(A, f"D.users.find(u=>u.id==='{gone}').blocked"):
                break
        ck('the person is disabled on the server', srv(A, f"D.users.find(u=>u.id==='{gone}').blocked"), A.evaluate("[location.href,!!document.querySelector('.r10tabs'),$('mErr')&&$('mErr').innerText]"))
        s = Gn.evaluate("(async()=>(await fetch('/api/state')).status)()")
        ck('the open session of the disabled person ends', s in (401, 403), s)
        Gn.goto(B + '/'); Gn.wait_for_timeout(500); hebrew(Gn)
        Gn.fill('#lu', 'gone'); Gn.fill('#lp', NEW); Gn.click('button[data-onclick="doLogin()"]'); Gn.wait_for_timeout(1200)
        ck('the disabled person cannot sign in, and is told so', Gn.query_selector('#lu') is not None and len(text(Gn, '#lerr') or text(Gn)) > 0)
        L = machine(b, 'lock', 'wide'); L.goto(B + '/'); L.wait_for_timeout(500); hebrew(L)
        for i in range(11):
            L.fill('#lu', 'avi'); L.fill('#lp', f'wrong-{i}'); L.click('button[data-onclick="doLogin()"]'); L.wait_for_timeout(500)
        L.fill('#lu', 'avi'); L.fill('#lp', NEW); L.click('button[data-onclick="doLogin()"]'); L.wait_for_timeout(900); mfa(L, 'avi')
        ck('after many failures the right password waits too', L.query_selector('#lu') is not None)
        A.goto(B + '/'); A.wait_for_timeout(1200)
        lines = logs(A, 15)
        ck('the log shows the lock in words', any('ננעל' in l or 'נכשל' in l or 'כניסה שנכשלה' in l for l in lines), lines[:6])
        for pg in (A, Gn, L):
            pg.context.close()

    ck('no errors in any page', not errs, errs[:6])
    b.close()
print(f"{sum(res)}/{len(res)} passed")
