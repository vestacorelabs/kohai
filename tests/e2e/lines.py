"""Two detectors: a line right under another line with nothing between them (any distance), and
empty room at the end of a page."""
import sys
from playwright.sync_api import sync_playwright
base,vp=sys.argv[1],sys.argv[2];w,h=map(int,vp.split('x'))
SC=sys.argv[3].split(',') if len(sys.argv)>3 else ['home','path','learn','saved','me','about','overview','people','structure','emails','log','settings','packs']
JS=r"""()=>{const out=[];const vis=e=>{const r=e.getBoundingClientRect();const d=e.closest('details:not([open])');return r.width>40&&r.height>0&&getComputedStyle(e).visibility!=='hidden'&&!(d&&!e.closest('summary'))};
 const hasB=(e,side)=>{const c=getComputedStyle(e);if(parseFloat(c.borderLeftWidth)>0||parseFloat(c.borderRightWidth)>0)return false;return parseFloat(c['border'+side+'Width'])>0&&c['border'+side+'Style']!=='none'&&!/, 0\)$/.test(c['border'+side+'Color'])};
 const sig=e=>e.tagName.toLowerCase()+(e.className&&typeof e.className==='string'?'.'+e.className.trim().split(/\s+/).slice(0,2).join('.'):'');
 const all=[...document.querySelectorAll('#root *')].filter(vis);
 const tops=all.filter(e=>(hasB(e,'Top')||e.tagName==='HR')&&!e.closest('.bnav')),bots=all.filter(e=>hasB(e,'Bottom')||e.tagName==='HR');
 for(const a of bots){const ra=a.getBoundingClientRect();const ya=ra.bottom;
  for(const b of tops){if(a===b||a.contains(b)&&!hasB(b,'Top')||b.contains(a))continue;const rb=b.getBoundingClientRect();const yb=rb.top;
   if(yb<ya-1||yb-ya>40)continue;if(Math.min(ra.right,rb.right)-Math.max(ra.left,rb.left)<60)continue;
   // anything drawn between the two lines?
   const mid=(ya+yb)/2;let between=false;for(const e of all){if(e===a||e===b||e.contains(a)||e.contains(b))continue;const r=e.getBoundingClientRect();if(r.top>=ya-0.5&&r.bottom<=yb+0.5&&r.height>2&&(e.innerText||'').trim()){between=true;break}}
   if(!between&&yb-ya<40)out.push('DOUBLE '+sig(a)+' -> '+sig(b)+' gap '+(yb-ya).toFixed(0)+' "'+(a.innerText||'').trim().replace(/\s+/g,' ').slice(0,22)+'"')}}
 /* the end of the page: where the last thing drawn ends, against how far the page scrolls */
 const leaf=[...document.querySelectorAll('#root *')].filter(e=>{if(!vis(e))return false;const c=getComputedStyle(e);if(c.position==='fixed'||c.position==='sticky'||e.closest('.bnav,.r20ax,header'))return false;return e.children.length===0||e.matches('section,.panel,.card,button,input,table')});
 if(leaf.length){const lb=Math.max(...leaf.map(e=>e.getBoundingClientRect().bottom+scrollY));const D=document.documentElement.scrollHeight;const bn=document.querySelector('.bnav');const bar=bn&&getComputedStyle(bn).display!=='none'&&bn.getBoundingClientRect().height>1?bn.getBoundingClientRect().height:0;
  if(D>innerHeight+2&&lb+bar<=innerHeight)out.push('SCROLL-EMPTY the page fits ('+Math.round(lb)+' of '+innerHeight+') and still scrolls '+(D-innerHeight)+'px');
  else if(D>innerHeight+2&&D-lb-bar>70)out.push('ROOM-END '+Math.round(D-lb-bar)+'px')}
 return [...new Set(out)]}"""
with sync_playwright() as p:
    b=p.chromium.launch();pg=b.new_context(viewport={'width':w,'height':h},is_mobile=w<820).new_page()
    pg.goto(base);pg.wait_for_timeout(500);pg.fill('#lu','admin');pg.fill('#lp','Demo-Pass-2026');pg.click('button[data-onclick="doLogin()"]');pg.wait_for_timeout(1200)
    pg.evaluate("me().lang='he';me().toured=1;save()");n=0
    for s in SC:
        try: pg.evaluate(f"closeModal();S.post=null;{'S.metab=`settings`;' if s=='me' else ''}go('{s}')")
        except Exception: pass
        pg.wait_for_timeout(900)
        for r in pg.evaluate(JS): n+=1;print(s,'|',r[:150])
    print(base[-5:],vp,'findings',n);b.close()
