"""Videos, YouTube, manufacturer links and the PDF viewer, through the interface, against a running server
with the demo data where nobody must change the password.

  python3 tests/e2e/media.py http://localhost:8611 PASSWORD DATA_DIR
Needs in /tmp: vland.mp4 (landscape, with a location tag), vport.mov (portrait), notvideo.bin, manual.pdf
"""
import json, subprocess, sys, time
from playwright.sync_api import sync_playwright
B, PW, DATA = sys.argv[1].rstrip('/'), sys.argv[2], sys.argv[3]
res, errs = [], []
def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else ' ' + str(x)), flush=True)
def enter(b, user, **kw):
    pg = b.new_context(**kw).new_page(); pg.on('pageerror', lambda e: errs.append(str(e)))
    pg.on('console', lambda m: m.type == 'error' and 'Content Security Policy' in m.text and errs.append(m.text))
    pg.goto(B + '/'); pg.fill('#lu', user); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200)
    return pg
def pick(pg, selector, path):
    with pg.expect_file_chooser() as fc:
        pg.click(selector)
    fc.value.set_files(path)
def wait(pg, js, ms=60000):
    end = time.time() + ms / 1000
    while time.time() < end:
        if pg.evaluate(js):
            return True
        pg.wait_for_timeout(500)
    return False

with sync_playwright() as p:
    b = p.chromium.launch()
    A = enter(b, 'admin', viewport={'width': 1280, 'height': 900})
    A.evaluate("window.__inline=1;NP={type:'guide',vis:'org',title:'',body:'',tags:''};go('new')"); A.wait_for_timeout(500)
    ck('media box in the new post form', A.query_selector('#np-media') is not None)
    A.fill('#npT', 'החלפת טונר במדפסת Brother')
    A.fill('#npB', 'שלב 1. פותחים את המכסה הקדמי\nשלב 2. מוציאים את מחסנית הטונר\nשלב 3. מכניסים מחסנית חדשה')
    # a file that is not a video is refused by the server, with the error under the field
    pick(A, 'button[data-onclick="mPickVid(\'np\',0)"]', '/tmp/notvideo.bin')
    ck('not a video: error under the field', wait(A, "$('np-vid-err').textContent.length>0", 15000), A.evaluate("$('np-vid-err').textContent"))
    pick(A, 'button[data-onclick="mPickVid(\'np\',0)"]', '/tmp/vland.mp4')
    ck('upload finished with an address', wait(A, "NPM.vids.length===1&&!!NPM.vids[0].u", 30000), A.evaluate("JSON.stringify(NPM.vids.map(v=>({u:v.u,up:v.up})))"))
    A.select_option('#np-media select', '1')
    ck('step chosen for the video', A.evaluate("NPM.vids[0].step") == 1)
    A.click('button[data-onclick="mYtOpen(\'np\')"]'); A.fill('#np-ytIn', 'not a link'); A.click('button[data-onclick="mAddYt(\'np\')"]')
    ck('bad YouTube link: error', A.evaluate("$('np-vid-err').textContent.length>0"))
    A.fill('#np-ytIn', 'https://youtu.be/dQw4w9WgXcQ?si=abc'); A.click('button[data-onclick="mAddYt(\'np\')"]')
    ck('YouTube id taken from the link', A.evaluate("NPM.vids[1]&&NPM.vids[1].id") == 'dQw4w9WgXcQ')
    A.fill('#np-lU', 'javascript:alert(1)'); A.click('button[data-onclick="mAddLink(\'np\')"]')
    ck('script link refused', A.evaluate("$('np-lnk-err').textContent.length>0&&NPM.links.length===0"))
    A.fill('#np-lT', 'מדריך למשתמש HL-L6400DW'); A.fill('#np-lU', 'https://support.brother.com/g/b/manuallist.aspx?c=il&prod=hll6400dw_us_eu_as')
    A.click('button[data-onclick="mAddLink(\'np\')"]')
    ck('link added', A.evaluate("NPM.links.length") == 1)
    A.evaluate("NP.cat='print';publish()"); A.wait_for_timeout(2000)
    pid = A.evaluate("S.post")
    post = A.evaluate(f"JSON.stringify(postById('{pid}'))")
    ck('post keeps the videos and the link', '"vids"' in post and '"links"' in post, post)
    ck('saved on the server', wait(A, f"fetch('/api/state',{{credentials:'same-origin'}}).then(r=>r.json()).then(j=>JSON.stringify(j.D.extra.find(x=>x.id==='{pid}')||{{}}).includes('dQw4w9WgXcQ'))", 10000))
    # the converted video plays, can jump (Range), and has no location left
    ck('video becomes ready and plays in the step', wait(A, "!!document.querySelector('.steps .step video')", 90000), A.evaluate("document.querySelector('.vids')&&document.querySelector('.vids').innerHTML.slice(0,300)"))
    url = A.evaluate("NPM&&0||postById(S.post).vids[0].u")
    r = A.evaluate(f"fetch('{url}',{{headers:{{Range:'bytes=0-99'}}}}).then(r=>[r.status,r.headers.get('content-range'),r.headers.get('content-type')])")
    ck('Range answer 206 with video/mp4', r[0] == 206 and r[2] == 'video/mp4', r)
    mid = url.rsplit('/', 1)[1]
    tags = subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'format_tags:stream=width,height,codec_name', '-of', 'json', f'{DATA}/media/{mid}'], capture_output=True, text=True).stdout
    ck('no location in the converted file', 'location' not in tags and '31.76' not in tags, tags)
    ck('converted to H.264 at most 1280 wide', '"h264"' in tags and '"width": 1280' in tags, tags)
    ck('poster picture served', A.evaluate(f"fetch('{url}/poster').then(r=>r.status)") == 200)
    ck('a played video survives a refresh of the page', A.evaluate("(()=>{const v=document.querySelector('.steps video');render();return document.querySelector('.steps video')===v})()"))
    # YouTube: nothing loads until the play button, then the privacy-mode address with the origin as referrer
    ck('no YouTube frame before the click', A.query_selector('iframe') is None)
    A.click('.ytplay'); A.wait_for_timeout(300)
    fr = A.evaluate("(()=>{const f=document.querySelector('iframe');return f?[f.src,f.referrerPolicy,f.getAttribute('sandbox')]:null})()")
    ck('privacy-mode frame after the click', fr and fr[0].startswith('https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ') and fr[1] == 'strict-origin-when-cross-origin', fr)
    ck('manufacturer link opens outside, without referrer', A.evaluate("(()=>{const a=document.querySelector('.vlinks a');return a&&a.target==='_blank'&&a.rel.includes('noreferrer')})()"))
    # another person sees the video; a video nobody uses is only for the one who uploaded it
    N = enter(b, 'noa', viewport={'width': 390, 'height': 844}, is_mobile=True, has_touch=True)
    N.evaluate(f"window.__inline=1;openPost('{pid}')"); N.wait_for_timeout(1500)
    ck('team member sees the video on a phone', wait(N, "!!document.querySelector('video')", 10000))
    A.evaluate("window.__inline=1;NP={type:'issue',vis:'org',title:'',body:'',tags:''};go('new')"); A.wait_for_timeout(500)
    pick(A, 'button[data-onclick="mPickVid(\'np\',0)"]', '/tmp/vport.mov')
    wait(A, "NPM.vids.length===1&&!!NPM.vids[0].u", 30000)
    loose = A.evaluate("NPM.vids[0].u")
    ck('unused video closed to others', N.evaluate(f"fetch('{loose}/info').then(r=>r.status)") == 404)
    ck('unused video open to its owner', A.evaluate(f"fetch('{loose}/info').then(r=>r.status)") == 200)
    ck('upload without the header is refused', N.evaluate("fetch('/api/upload/video',{method:'POST',body:'x'}).then(r=>r.status)") == 403)
    # edit: remove the YouTube video, nothing changes until Save
    A.evaluate(f"window.__inline=1;openPost('{pid}');editPost('{pid}')"); A.wait_for_timeout(500)
    ck('media box in the edit dialog', A.query_selector('#ed-media') is not None)
    A.evaluate("mRmVid('ed',1)")
    ck('not changed before Save', A.evaluate(f"postById('{pid}').vids.length") == 2)
    A.click('#modal button[data-onclick="modalSave()"]'); A.wait_for_timeout(1500)
    ck('changed after Save', A.evaluate(f"postById('{pid}').vids.length") == 1)
    # a PDF opens in the viewer inside the page
    A.evaluate("window.__inline=1;NP={type:'file',vis:'org',title:'',body:'',tags:''};go('new')"); A.wait_for_timeout(500)
    ck('manufacturer guide note under the PDF upload', A.evaluate("document.body.innerText.includes(t('nf.vendorPdf'))"))
    A.fill('#npT', 'רשימת בדיקה לפתיחת אתר')
    pick(A, 'button[data-onclick="pickFile(\'file\')"]', '/tmp/manual.pdf'); A.wait_for_timeout(500)
    A.evaluate("NP.cat='proc';publish()"); A.wait_for_timeout(2500)
    ck('open button on the file post', A.query_selector('button[data-onclick^="openPdfPost"]') is not None)
    A.click('button[data-onclick^="openPdfPost"]')
    ck('viewer draws the pages', wait(A, "document.querySelectorAll('#pdfv canvas').length>=1", 20000))
    ck('page count shown', A.evaluate("$('pvn').textContent").startswith('5') or '5' in A.evaluate("$('pvn').textContent"))
    A.evaluate("pdfZoom(1)"); A.wait_for_timeout(800)
    ck('zoom redraws', A.evaluate("document.querySelectorAll('#pdfv canvas').length>=1"))
    A.keyboard.press('Escape'); A.wait_for_timeout(200)
    ck('Esc closes the viewer', A.query_selector('#pdfv') is None)
    ck('no page errors or CSP blocks', not errs, errs[:5])
    b.close()
print(f"{sum(res)}/{len(res)} passed")
sys.exit(0 if all(res) else 1)
