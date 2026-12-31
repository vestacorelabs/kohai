"""Clicks every button on every screen as one user, against a running server.

Reports JavaScript errors, server refusals (403) and server errors (5xx).
A refusal for something the interface offers means the interface and the
server rules disagree.

  python3 tests/e2e/crawl.py http://localhost:8811 admin Demo-Pass-2026 [max_clicks_per_screen]
"""
import asyncio, json, sys
from playwright.async_api import async_playwright

URL, USER, PW = sys.argv[1].rstrip('/') + '/', sys.argv[2], sys.argv[3]
MAXC = int(sys.argv[4]) if len(sys.argv) > 4 else 400
NEWPW = 'Strong-Pass-2026-' + USER
SCREENS = [('home', "go('home')"), ('post', "openPost('g1')"), ('postq', "openPost('q1')"), ('posti', "openPost('i2')"),
           ('new', "NP.type='guide';go('new')"), ('path', "go('path')"), ('learn', "R10.dr=null;R10.db=null;go('learn')"), ('saved', "go('saved')"),
           ('me', "S.metab='profile';go('me')"), ('mesettings', "S.metab='settings';go('me')"), ('about', "go('about')"),
           ('overview', "go('overview')"), ('people', "go('people')"), ('structure', "go('structure')"),
           ('emails', "go('emails')"), ('log', "go('log')"), ('settings', "go('settings')"), ('qr', "QW.post=null;go('qr')"), ('packs', "go('packs')")]
# optional 5th argument: which screens, as a slice ("0:4"), so a run stays short
PART = SCREENS[slice(*[int(x) if x else None for x in sys.argv[5].split(':')])] if len(sys.argv) > 5 else SCREENS
SKIP = ['logout', 'התנתקות', 'Sign out', 'מחיקת החשבון', 'Delete my account', 'Delete account', 'srvTest', 'שליחת מייל בדיקה', 'Send a test email']
LIST = """()=>{const els=[...document.querySelectorAll('#root button, #root [data-onclick], #root a[href], #modal button, #root label.sw, #root input[type=checkbox]')].filter(e=>{const r=e.getBoundingClientRect();return r.width>2&&r.height>2&&getComputedStyle(e).visibility!=='hidden'&&!e.closest('.picker')});
 return els.map((e,i)=>{e.setAttribute('data-ck',i);return ((e.id||'')+' '+(e.innerText||e.getAttribute('aria-label')||e.title||e.className||e.tagName)).replace(/\\s+/g,' ').trim().slice(0,50)})}"""


async def main():
    out = {'user': USER, 'errors': [], 'denied': [], 'server': [], 'clicked': 0}
    async with async_playwright() as p:
        b = await p.chromium.launch()
        ctx = await b.new_context(locale='he-IL', viewport={'width': 1280, 'height': 900})
        pg = await ctx.new_page()
        cur = {'s': ''}
        pg.on('pageerror', lambda e: out['errors'].append(cur['s'] + ': ' + str(e)[:200]))
        pg.on('dialog', lambda d: asyncio.ensure_future(d.accept()))
        pg.on('console', lambda m: m.type == 'error' and 'Content Security Policy' in m.text and out['errors'].append(cur['s'] + ': CSP ' + m.text[:160]))

        def onresp(r):
            if '/api/' in r.url and r.status >= 400 and not r.url.endswith('/api/auth/login'):
                (out['denied'] if r.status in (403, 409) else out['server']).append(f"{cur['s']}: {r.status} {r.url.split('/api/')[1][:40]}")
        pg.on('response', onresp)
        await pg.goto(URL); await pg.wait_for_timeout(500)
        await pg.fill('#lu', USER); await pg.fill('#lp', PW); await pg.click('button[data-onclick="doLogin()"]'); await pg.wait_for_timeout(1200)
        if await pg.query_selector('#p1'):
            await pg.fill('#p1', NEWPW); await pg.fill('#p2', NEWPW); await pg.click('button[data-onclick="doPw()"]'); await pg.wait_for_timeout(1200)
        await pg.evaluate("me().toured=1;save()"); await pg.wait_for_timeout(600)

        async def goto(js):
            if '?' in pg.url or not pg.url.startswith(URL):
                await pg.goto(URL); await pg.wait_for_timeout(400)
            await pg.evaluate("window.__inline=1;window.open=()=>null;window.print=()=>{};S.post=null;S.chip='all';S.cat='all';S.q='';closeModal()")
            await pg.evaluate(js); await pg.wait_for_timeout(120)

        for name, js in PART:
            cur['s'] = name
            try:
                await goto(js)
            except Exception as e:
                out['errors'].append(f'{name}: open failed {str(e)[:100]}'); continue
            labels = await pg.evaluate(LIST)
            for i, lab in enumerate(labels[:MAXC]):
                if any(x in lab for x in SKIP):
                    continue
                cur['s'] = f'{name} [{i}] {lab}'
                try:
                    await goto(js); await pg.evaluate(LIST)
                    el = pg.locator(f'[data-ck="{i}"]')
                    if await el.count() == 0:
                        continue
                    await el.first.click(timeout=1500, force=True); await pg.wait_for_timeout(250)
                    out['clicked'] += 1
                except Exception as e:
                    pass
            print(name, len(labels), 'errors', len(out['errors']), 'denied', len(out['denied']), 'server', len(out['server']), flush=True)
        await pg.wait_for_timeout(800)
        await b.close()
    json.dump(out, open(f'/tmp/crawl_{USER}.json', 'w'), ensure_ascii=False, indent=1)
    print('clicked', out['clicked'])

asyncio.run(main())
