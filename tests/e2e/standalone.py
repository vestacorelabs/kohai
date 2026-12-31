"""The single-file version with no server: videos and PDFs in the browser, YouTube, links, the PDF viewer.

  python3 client/build_standalone.py && python3 tests/e2e/standalone.py
Needs in /tmp: vland.mp4, notvideo.bin, manual.pdf (see tests/e2e/media.py)
"""
import sys, time
from pathlib import Path
from playwright.sync_api import sync_playwright
F = (Path(__file__).resolve().parents[2] / 'dist' / 'kohai-standalone.html').as_uri()
res, errs = [], []
def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else ' ' + str(x)), flush=True)
def pick(pg, sel, path):
    with pg.expect_file_chooser() as fc:
        pg.click(sel)
    fc.value.set_files(path)
def wait(pg, js, ms=20000):
    end = time.time() + ms / 1000
    while time.time() < end:
        if pg.evaluate(js):
            return True
        pg.wait_for_timeout(300)
    return False

with sync_playwright() as p:
    b = p.chromium.launch()
    for name, kw in (('desktop', dict(viewport={'width': 1400, 'height': 900})),
                     ('phone', dict(viewport={'width': 390, 'height': 844}, is_mobile=True, has_touch=True))):
        pg = b.new_context(locale='he-IL', **kw).new_page()
        pg.on('pageerror', lambda e: errs.append(str(e)))
        pg.on('requestfailed', lambda r: not r.url.startswith(('blob:', 'data:')) and errs.append('net ' + r.url[:80]))
        pg.goto(F); pg.wait_for_timeout(800)
        ck(f'{name}: fonts inside the file', pg.evaluate("document.fonts.check('16px \"IBM Plex Sans Hebrew\"')"))
        pg.evaluate("window.__inline=1;resetDemo();D.users.forEach(u=>u.toured=1);save()")
        pg.fill('#lu', 'ron'); pg.fill('#lp', 'demo1234'); pg.evaluate("doLogin()"); pg.wait_for_timeout(500)
        ck(f'{name}: signed in', pg.evaluate("!!me()"))
        pg.evaluate("NP={type:'guide',vis:'unit',title:'',body:'',tags:''};go('new')"); pg.wait_for_timeout(400)
        pg.fill('#npT', 'החלפת טונר במדפסת')
        pg.fill('#npB', 'שלב 1. פותחים את המכסה\nשלב 2. מוציאים את הטונר\nשלב 3. מכניסים טונר חדש')
        pick(pg, 'button[data-onclick="mPickVid(\'np\',0)"]', '/tmp/notvideo.bin')
        ck(f'{name}: not a video refused', wait(pg, "$('np-vid-err').textContent.length>0", 5000))
        pick(pg, 'button[data-onclick="mPickVid(\'np\',0)"]', '/tmp/vland.mp4')
        ck(f'{name}: video kept in the browser', wait(pg, "NPM.vids.length===1&&/^idb:/.test(NPM.vids[0].u||'')"))
        pg.select_option('#np-media select', '0')
        pg.click('button[data-onclick="mYtOpen(\'np\')"]'); pg.fill('#np-ytIn', 'https://www.youtube.com/watch?v=dQw4w9WgXcQ'); pg.click('button[data-onclick="mAddYt(\'np\')"]')
        pg.fill('#np-lT', 'מדריך יצרן'); pg.fill('#np-lU', 'https://support.brother.com/'); pg.click('button[data-onclick="mAddLink(\'np\')"]')
        pg.evaluate("NP.cat=NP.cat||'print';publish()"); pg.wait_for_timeout(800)
        ck(f'{name}: published with video, YouTube and link', pg.evaluate("(()=>{const p=D.extra[0];return p.vids&&p.vids.length===2&&p.links&&p.links.length===1})()"))
        ck(f'{name}: video plays inside step 1', wait(pg, "(()=>{const v=document.querySelector('.steps .step video');return v&&v.src.startsWith('blob:')})()", 8000))
        ck(f'{name}: video has length', wait(pg, "(()=>{const v=document.querySelector('.steps video');return v&&v.readyState>=1&&v.duration>5})()", 8000))
        ck(f'{name}: YouTube opens on YouTube (file has no address)', pg.evaluate("document.querySelector('.ytplay small').textContent===t('vid.ytOpen')"))
        pg.goto(F); pg.wait_for_timeout(800); pg.evaluate("window.__inline=1;openPost(D.extra[0].id)"); pg.wait_for_timeout(500)
        ck(f'{name}: video still there after reload', wait(pg, "(()=>{const v=document.querySelector('.steps video');return v&&v.src.startsWith('blob:')})()", 8000))
        # PDF
        pg.evaluate("NP={type:'file',vis:'unit',title:'',body:'',tags:''};go('new')"); pg.wait_for_timeout(400)
        pg.fill('#npT', 'רשימת בדיקה')
        pick(pg, 'button[data-onclick="pickFile(\'file\')"]', '/tmp/manual.pdf')
        wait(pg, "NP.file&&/^idb:/.test(NP.file.data)", 5000)
        pg.evaluate("NP.cat=NP.cat||'proc';publish()"); pg.wait_for_timeout(800)
        ck(f'{name}: download link works', wait(pg, "(()=>{const a=document.querySelector('a[download]');return a&&a.href.startsWith('blob:')})()", 5000))
        pg.click('button[data-onclick^="openPdfPost"]')
        ck(f'{name}: PDF viewer draws pages', wait(pg, "document.querySelectorAll('#pdfv canvas').length>=1", 15000))
        ck(f'{name}: 5 pages', '5' in pg.evaluate("$('pvn').textContent"))
        pg.keyboard.press('Escape')
        # edit: remove YouTube, saved only with Save
        pid = pg.evaluate("D.extra[1].id")
        pg.evaluate(f"openPost('{pid}');editPost('{pid}')"); pg.wait_for_timeout(300)
        pg.evaluate("mRmVid('ed',1)"); pg.click('#modal button[data-onclick="modalSave()"]'); pg.wait_for_timeout(300)
        ck(f'{name}: edit removed one video', pg.evaluate(f"postById('{pid}').vids.length") == 1)
        pg.close()
    ck('no page errors, nothing loaded from the network', not errs, errs[:5])
    b.close()
print(f"{sum(res)}/{len(res)} passed")
sys.exit(0 if all(res) else 1)
