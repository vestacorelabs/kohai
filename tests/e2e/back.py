"""The back arrow goes to the screen that opened the page, once from any tab, no loops.

  python3 tests/e2e/back.py http://127.0.0.1:8612 PASSWORD     (demo data from tests/e2e/prep.py)
"""
import sys
from playwright.sync_api import sync_playwright
B,PW=sys.argv[1].rstrip('/'),sys.argv[2]
res=[]
def ck(n,c,x=''):
    res.append(bool(c));print(('PASS ' if c else 'FAIL ')+n+('' if c else '  '+str(x)[:200]),flush=True)
with sync_playwright() as p:
    b=p.chromium.launch(); c=b.new_context(viewport={'width':1280,'height':900}); pg=c.new_page()
    errs=[]; pg.on('pageerror',lambda e:errs.append(str(e)))
    pg.goto(B+'/'); pg.fill('#lu','admin'); pg.fill('#lp',PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1500)
    pg.evaluate("if(typeof M!=='undefined'&&M)closeModal()")
    W=lambda ms=1300: pg.wait_for_timeout(ms)
    def click(sel): pg.click(sel); W()
    def back(): pg.click('a.backbtn'); W()
    url=lambda: pg.evaluate("location.href").replace(B,'')
    # 1. from the Saved section to settings, through 3 tabs, back once -> Saved
    pg.evaluate("go('saved')"); W(800)
    pg.evaluate("go('settings')"); W()
    ck('settings opened', 'page=settings' in url(), url())
    click('nav.pagetabs a[href*="page=people"]'); click('nav.pagetabs a[href*="page=log"]'); click('nav.pagetabs a[href*="page=units"]')
    ck('back label names Saved', any(w in (pg.get_attribute('a.backbtn','title') or '') for w in ('Saved', 'שמורים')), pg.get_attribute('a.backbtn','title'))   # in the interface's language
    back(); ck('one back from the 4th tab -> Saved section', url().endswith('#saved'), url())
    # 2. from a post page to the profile, back -> the post, back -> home
    pg.goto(B+'/#home'); W()
    pg.evaluate("location.href='/?page=post&id=g1'"); W()
    pg.evaluate("go('me')"); W()
    back(); ck('profile opened from a post -> back to the post', 'page=post&id=g1' in url(), url())
    back(); ck('post opened from home -> back home', url().endswith('#home'), url())
    # 3. loop: home -> settings -> post (link) -> tab link settings -> back -> home (no loop)
    pg.evaluate("go('settings')"); W()
    pg.evaluate("location.href='/?page=post&id=g1'"); W()
    pg.evaluate("location.href='/?page=settings'"); W()
    back(); ck('settings reached again from a post it opened -> back home (no loop)', url().endswith('#home'), url())
    # 4. no referrer -> home
    pg.goto(B+'/?page=log'); W()
    back(); ck('typed address -> back home', url().endswith('#home'), url())
    # 5. from Onboarding section -> overview -> emails tab -> back -> #path
    pg.evaluate("go('path')"); W(800); h=url()
    pg.evaluate("go('overview')"); W(); click('nav.pagetabs a[href*="page=emails"]')
    back(); ck('back to the onboarding section', url()==h, (url(),h))
    # 6. writing page -> publishing -> the post: back skips the empty form
    pg.goto(B+'/#home'); W(); pg.evaluate("go('saved')"); W(600)
    pg.evaluate("location.href='/?page=new-post'"); W()
    pg.evaluate("location.href='/?page=post&id=g1'"); W()
    back(); ck('a post reached from the writing page -> back to where writing started', url().endswith('#saved'), url())
    # 7. Hebrew label
    pg.evaluate("location.href='/?page=settings'"); W(); pg.evaluate("setLook('lang','he')"); W(900)
    ck('Hebrew title', 'חזרה' in (pg.get_attribute('a.backbtn','aria-label') or ''), pg.get_attribute('a.backbtn','aria-label'))
    pg.evaluate("setLook('lang','en')"); W(900)  # back to English, so the next run starts the same way
    ck('one back arrow on the screen', pg.evaluate("document.querySelectorAll('a.backbtn').length")==1)
    print('errors',errs)
print(sum(res),'/',len(res))
sys.exit(0 if all(res) and not errs else 1)
