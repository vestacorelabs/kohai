"""The box of photos, videos and links in a post is drawn again in the background (an upload's progress, a video that
is ready). What is being typed there, the caret and an error message must stay.

  python3 tests/e2e/mediabox.py http://127.0.0.1:8611 PASSWORD     (demo data from tests/e2e/prep.py)
"""
import sys
from playwright.sync_api import sync_playwright
B, PW = sys.argv[1].rstrip('/'), sys.argv[2]
res = []
def ck(n, c, x=''):
    res.append(bool(c)); print(('PASS ' if c else 'FAIL ') + n + ('' if c else '  ' + str(x)[:300]), flush=True)
with sync_playwright() as p:
    b = p.chromium.launch(); g = b.new_context(viewport={'width': 1280, 'height': 900}).new_page(); er = []; g.on('pageerror', lambda e: er.append(str(e)))
    g.goto(B + '/'); g.fill('#lu', 'admin'); g.fill('#lp', PW); g.click('button[data-onclick="doLogin()"]'); g.wait_for_timeout(1500)
    g.evaluate("window.__inline=1;if(M)closeModal();NP={type:'guide',vis:'org',title:'',body:'',tags:''};go('new')"); g.wait_for_timeout(700)
    g.fill('#np-lU','javascript:alert(1)'); g.click('button[data-onclick="mAddLink(\'np\')"]'); g.evaluate("mRefresh('np')")
    ck('the link error stays when the box is drawn again',len(g.evaluate("$('np-lnk-err').textContent"))>0)
    g.fill('#np-lU','https://example.com/a'); g.click('button[data-onclick="mAddLink(\'np\')"]')
    ck('and goes after a good link',g.evaluate("$('np-lnk-err').textContent===''&&NPM.links.length===1"))
    g.click('#np-lT'); g.keyboard.type('abc'); g.evaluate("mRefresh('np')"); g.keyboard.type('def')
    ck('typing goes on while the box is drawn again',g.evaluate("$('np-lT').value")=='abcdef',g.evaluate("$('np-lT').value"))
    g.evaluate("$('np-lT').setSelectionRange(1,1);mRefresh('np')"); g.keyboard.type('X')
    ck('the caret stays in its place',g.evaluate("$('np-lT').value")=='aXbcdef',g.evaluate("$('np-lT').value"))
    with g.expect_file_chooser() as fc: g.evaluate("picPick('np')") if g.evaluate("typeof picPick==='function'") else g.click('button[data-onclick*="pic"]')
    fc.value.set_files({'name':'x.png','mimeType':'image/png','buffer':b'not a picture'}); g.wait_for_timeout(1200)
    ck('a broken picture says so',len(g.evaluate("($('np-pic-err')||{}).textContent||''"))>0)
    ck('no page errors',not er,er)
    b.close()
print(f'{sum(res)}/{len(res)} passed')
sys.exit(0 if all(res) else 1)
