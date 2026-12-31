"""Stored script injection: puts a payload in every text field people can fill, then opens every screen.

  python3 tests/e2e/xss.py http://localhost:8811 ADMIN_PASSWORD
A payload that runs records its field name in window.__xss.
"""
import sys
from playwright.sync_api import sync_playwright
URL, PW = sys.argv[1].rstrip('/') + '/', sys.argv[2]
P = lambda f: f'"><img src=x onerror="(window.__xss=window.__xss||[]).push(\'{f}\')"><svg onload="(window.__xss=window.__xss||[]).push(\'{f}s\')">'
INJECT = """(P)=>{
 const u=D.users.find(x=>x.id!=='p1');
 D.org.name={en:P('orgEn'),he:P('orgHe')};
 D.units[0].name={en:P('unitEn'),he:P('unitHe')};
 (D.cats||[])[0]&&(D.cats[0].name={en:P('catEn'),he:P('catHe')});
 if(u){u.role=P('role');u.company=P('company');}
 const p={id:'xss1',type:'guide',lang:'he',vis:'org',unit:D.units[0].id,title:P('title'),when:P('when'),body:P('body'),tags:[P('tag')],
  need:[P('need')],steps:[['task_alt',P('stepT'),P('stepD'),P('stepW')]],by:me().display,d:'1.1.2026',votes:0,fix:P('fix'),file:{name:P('fname'),size:1}};
 const q={id:'xss2',type:'question',lang:'he',vis:'org',unit:D.units[0].id,title:P('qtitle'),body:P('qbody'),tags:[],by:me().display,d:'1.1.2026',votes:0};
 const f={id:'xss3',type:'file',lang:'he',vis:'org',unit:D.units[0].id,title:'f',file:P('fileStr'),tags:[],by:me().display,d:'1.1.2026',votes:0};
 D.extra=[p,q,f,...D.extra];
 D.answers=D.answers||{};D.answers.xss2=[{id:'xa1',by:me().display,lang:'he',d:'1.1',votes:0,text:P('answer')}];
 D.comments=D.comments||{};D.comments.xss1=[[me().display,P('comment')]];
 D.misses.push(P('miss'));
 D.pextra=D.pextra||{};if(u)D.pextra[u.id]=[{id:'xt1',stage:'day',kind:'task',he:P('taskHe'),en:P('taskEn')}];
 D.reviews=D.reviews||[];D.reviews.push({id:'xr1',kind:'report',post:'xss1',step:0,note:P('review'),from:me().display,at:'1.1',st:'open'});
 D.trash=D.trash||{};
 log('ev.post',{x:P('logVar')});
 save();return true}"""
SCREENS = ["go('home')", "openPost('xss1')", "openPost('xss2')", "openPost('xss3')", "go('path')", "go('saved')",
           "S.metab='profile';go('me')", "S.metab='settings';go('me')", "go('about')", "go('overview')", "go('people')",
           "go('structure')", "go('emails')", "go('log')", "go('settings')", "QW.post=null;go('qr')", "QW.post='xss1';go('qr')",
           "S.q='img';go('home')", "userModal(D.users.find(u=>u.id!=='p1').id)", "openTour(0)"]
with sync_playwright() as p:
    b = p.chromium.launch()
    pg = b.new_page(viewport={'width': 1280, 'height': 900})
    pg.goto(URL); pg.fill('#lu', 'admin'); pg.fill('#lp', PW); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200)
    if pg.query_selector('#p1'):
        pg.fill('#p1', 'Strong-Pass-2026-admin'); pg.fill('#p2', 'Strong-Pass-2026-admin'); pg.click('button[data-onclick="doPw()"]'); pg.wait_for_timeout(1200)
    pg.evaluate("me().toured=1;save()"); pg.wait_for_timeout(500)
    JSP = "f=>'\\\"><img src=x onerror=\\\"(window.__xss=window.__xss||[]).push(\\''+f+'\\')\\\"><svg onload=\\\"(window.__xss=window.__xss||[]).push(\\''+f+'s\\')\\\">'"
    pg.evaluate("(()=>{const P=" + JSP + ";return (" + INJECT + ")(P)})()")
    pg.wait_for_timeout(1500)
    hits = set()
    for view in ['site', 'app']:
        for js in SCREENS:
            pg.goto(URL); pg.wait_for_timeout(500)
            try:
                pg.evaluate(f"window.__inline=1;closeModal();S.view='{view}';{js}"); pg.wait_for_timeout(300)
                pg.mouse.move(400, 400)
            except Exception as e:
                print('screen error', js, str(e)[:80])
            got = pg.evaluate("window.__xss||[]")
            for g in got:
                hits.add((g, js))
    # and as another person, who did not write any of it
    print('injected payload ran:' if hits else 'no payload ran', sorted(hits)[:40])
    b.close()
    sys.exit(1 if hits else 0)
