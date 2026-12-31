import sys, collections
from playwright.sync_api import sync_playwright
base,user=sys.argv[1],sys.argv[2]
SC=sys.argv[3].split(',')
JS=r"""()=>{const out=[];for(const e of document.querySelectorAll('#root *, #modal *')){const r=e.getBoundingClientRect();if(r.height<8||r.width<40)continue;
 const s=getComputedStyle(e);if(s.visibility==='hidden'||+s.opacity<.1)continue;
 const bg=s.backgroundColor,hasBg=!/rgba\(0, 0, 0, 0\)|transparent/.test(bg)||s.backgroundImage!=='none'||parseFloat(s.borderTopWidth)>0&&parseFloat(s.borderBottomWidth)>0;
 if(!hasBg)continue;if(e.textContent.trim())continue;if(e.matches('input,textarea,select,img,svg,canvas,video,iframe,hr,progress,button,.av,.avatar,[class*=ava],[class*=bar],[class*=track],[class*=fill],[class*=dot],[class*=skel],[class*=cover],[class*=banner],[class*=hero],[class*=bg]'))continue;
 if(e.querySelector('input,textarea,select,img,svg,canvas,video,iframe,button'))continue;
 out.push(e.tagName+'.'+String(e.className).slice(0,40)+'#'+e.id+' '+Math.round(r.width)+'x'+Math.round(r.height))}return out}"""
found=collections.defaultdict(set)
with sync_playwright() as p:
    b=p.chromium.launch()
    for w in (390,1366):
        pg=b.new_page(viewport={'width':w,'height':844},is_mobile=w<820)
        pg.goto(base);pg.wait_for_timeout(500);pg.fill("#lu",user);pg.fill("#lp","Demo-Pass-2026");pg.click('button[data-onclick="doLogin()"]');pg.wait_for_timeout(1200)
        pg.evaluate("setLook('lang','he');setLook('mode','light')");pg.wait_for_timeout(400)
        for s in SC:
            try:
                pg.evaluate("openPost(D.extra[0].id)" if s=='post' else f"go('{s}')");pg.wait_for_timeout(800)
                for x in pg.evaluate(JS): found[x.rsplit(' ',1)[0]].add(f"{s}/{w}")
            except Exception as e: found['ERR '+str(e)[:60]].add(s)
        pg.close()
for k,ws in sorted(found.items()): print(k, sorted(ws)[:4])
