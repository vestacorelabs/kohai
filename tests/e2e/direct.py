"""Every page opened by its own address (a fresh load), as it is from the menu: no script error, and the page is drawn."""
import sys
from playwright.sync_api import sync_playwright
base,user=sys.argv[1],sys.argv[2]
with sync_playwright() as p:
    b=p.chromium.launch();bad=0
    for vp in ((390,844),(1366,768)):
        ctx=b.new_context(viewport={'width':vp[0],'height':vp[1]},is_mobile=vp[0]<820);pg=ctx.new_page();errs=[]
        pg.on('pageerror',lambda e:errs.append(e.message[:140]))
        pg.goto(base);pg.wait_for_timeout(600);pg.fill('#lu',user);pg.fill('#lp','Demo-Pass-2026');pg.click('button[data-onclick="doLogin()"]');pg.wait_for_timeout(1200)
        slugs=pg.evaluate("Object.values(typeof SLUG!=='undefined'?SLUG:{})")+['']
        for s in slugs:
            errs.clear();pg.goto(base+('?page='+s if s else ''));pg.wait_for_timeout(900)
            n=pg.evaluate("(document.getElementById('root')||document.body).innerText.trim().length")
            if errs or n<40: bad+=1;print('BAD',vp[0],s or 'home','text',n,errs[:2])
        ctx.close()
    print(base,user,'pages',len(slugs),'bad',bad);b.close()
