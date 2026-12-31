import sys, collections
from playwright.sync_api import sync_playwright
base,user=sys.argv[1],sys.argv[2]
JS=r"""()=>{const P=c=>{const m=c.match(/rgba?\(([^)]+)\)/);if(!m)return null;const a=m[1].split(/[ ,\/]+/).filter(Boolean).map(Number);return [a[0],a[1],a[2],a.length>3?a[3]:1]};
 const L=([r,g,b])=>{const f=v=>{v/=255;return v<=.03928?v/12.92:Math.pow((v+.055)/1.055,2.4)};return .2126*f(r)+.7152*f(g)+.0722*f(b)};
 const bgOf=e=>{let acc=null;for(let x=e;x;x=x.parentElement){const s=getComputedStyle(x);const c=P(s.backgroundColor);if(s.backgroundImage&&s.backgroundImage!=='none'&&!/url/.test(s.backgroundImage)){const g=s.backgroundImage.match(/rgba?\([^)]+\)/);if(g){const cc=P(g[0]);if(cc&&cc[3]>.5)return cc}}if(c&&c[3]>.6)return c}return [255,255,255,1]};
 const out=[];const seen=new Set();
 for(const e of document.querySelectorAll('#root *, #modal *')){if(e.closest('.ms,svg'))continue;const own=[...e.childNodes].some(n=>n.nodeType===3&&n.textContent.trim());if(!own)continue;
  const r=e.getBoundingClientRect();if(r.width<2||r.height<2)continue;const s=getComputedStyle(e);if(s.visibility==='hidden'||+s.opacity<.1)continue;
  const fg=P(s.color);if(!fg)continue;if(fg[3]<.15){out.push(['TRANSPARENT-TEXT',e.tagName,e.textContent.trim().slice(0,40)]);continue}
  const bg=bgOf(e);const a=L(fg),b=L(bg);const cr=(Math.max(a,b)+.05)/(Math.min(a,b)+.05);
  if(cr<2.2){const k=e.tagName+e.textContent.trim().slice(0,40);if(seen.has(k))continue;seen.add(k);out.push(['LOW-CONTRAST '+cr.toFixed(2),e.tagName+'.'+String(e.className).slice(0,25),e.textContent.trim().slice(0,40)])}}
 return out}"""
found=collections.defaultdict(set)
with sync_playwright() as p:
    b=p.chromium.launch()
    for theme in (sys.argv[3] if len(sys.argv)>3 else 'material',):
        for mode in ('dark',):
            pg=b.new_page(viewport={'width':1366,'height':800})
            pg.goto(base);pg.wait_for_timeout(500);pg.fill("#lu",user);pg.fill("#lp","Demo-Pass-2026");pg.click('button[data-onclick="doLogin()"]');pg.wait_for_timeout(1200)
            pg.evaluate(f"setLook('lang','he');setLook('theme','{theme}');setLook('mode','{mode}')");pg.wait_for_timeout(500)
            for s in ('home','me','about','saved','new','people','settings','post','log','emails','path','learn','overview','structure','qr','packs'):
                try:
                    pg.evaluate("openPost(D.extra[0].id)" if s=='post' else f"go('{s}')");pg.wait_for_timeout(700)
                    for k,el,t in pg.evaluate(JS): found[(k.split(' ')[0],el,t)].add(f"{s}/{theme}-{mode} {k.split(' ')[1] if ' ' in k else ''}")
                except Exception as e: found[('ERR',str(e)[:60],'')].add(s)
            pg.close()
for k,ws in sorted(found.items()): print(k, sorted(ws)[:4], len(ws))
