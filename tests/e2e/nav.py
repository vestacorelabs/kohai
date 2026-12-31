"""The menus at each screen size: which bars show, what each lists (in order, with group titles), and how they move."""
import sys,json
from playwright.sync_api import sync_playwright
base,user=sys.argv[1],sys.argv[2]
JS=r"""()=>{const v=e=>e&&e.getBoundingClientRect().width>1&&getComputedStyle(e).display!=='none';
 const L=s=>[...document.querySelectorAll(s)].filter(v).map(e=>e.classList.contains('lbl')?'['+e.innerText.trim()+']':e.classList.contains('sep')||e.tagName==='HR'?'|':(e.innerText||'').trim().split('\n').pop()).filter(x=>x).join(' ');
 const side=document.querySelector('.side'),bn=document.querySelector('.bnav'),hb=[...document.querySelectorAll('header button,header a')].filter(v).map(e=>e.getAttribute('aria-label')||e.innerText.trim().split('\n').pop()).join(',');
 const tr=e=>e?getComputedStyle(e).transition.slice(0,60)+' / '+getComputedStyle(e).animation.slice(0,50):'';
 return {side:v(side)?L('.side .navb,.side .lbl,.side .sep'):'-',bnav:v(bn)?L('.bnav button,.bnav a'):'-',header:hb,navbTr:tr(document.querySelector('.side .navb')),bnTr:tr(document.querySelector('.bnav button,.bnav a'))}}"""
DR=r"""()=>{const d=document.querySelector('#modal:not([hidden]) nav.drawer');if(!d)return null;const sh=d.closest('.sheet');
 return {drawer:[...d.querySelectorAll('.navb,.lbl,hr')].map(e=>e.classList.contains('lbl')?'['+e.innerText.trim()+']':e.tagName==='HR'?'|':(e.innerText||'').trim().split('\n').pop()).join(' '),anim:getComputedStyle(sh).animation.slice(0,70),tr:getComputedStyle(d.querySelector('.navb')).transition.slice(0,60)}}"""
with sync_playwright() as p:
    b=p.chromium.launch()
    for (w,h) in ((390,844),(820,1180),(1024,768),(1366,768)):
        pg=b.new_context(viewport={'width':w,'height':h},is_mobile=w<=820,has_touch=w<=820).new_page()
        pg.goto(base);pg.wait_for_timeout(500);pg.fill('#lu',user);pg.fill('#lp','Demo-Pass-2026');pg.click('button[data-onclick="doLogin()"]');pg.wait_for_timeout(1200)
        pg.evaluate("me().lang='he';me().toured=1;save()");pg.wait_for_timeout(400)
        r=pg.evaluate(JS)
        try: pg.evaluate("openDrawer()");pg.wait_for_timeout(450);r['dr']=pg.evaluate(DR)
        except Exception as e: r['dr']=None
        print(w,json.dumps(r,ensure_ascii=False))
    b.close()
