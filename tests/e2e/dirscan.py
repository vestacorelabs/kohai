import sys, json, collections
from playwright.sync_api import sync_playwright
base, user = sys.argv[1], sys.argv[2]
JS = r"""()=>{const HE=/[֐-׿]/,ST=/[֐-׿A-Za-z]/;const out=[];
 const vis=e=>{const r=e.getBoundingClientRect();return r.width>1&&r.height>1};
 // first strong letter of the element's own text, skipping nested isolates (bdi, [dir])
 const first=e=>{for(const n of e.childNodes){if(n.nodeType===3){const m=n.textContent.match(ST);if(m)return m[0]}else if(n.nodeType===1){if(n.tagName==='BDI'||n.hasAttribute('dir')||n.classList.contains('ms')||/^(SCRIPT|STYLE)$/.test(n.tagName))continue;const f=first(n);if(f)return f}}return null};
 for(const e of document.querySelectorAll('#root *, #modal *')){if(!vis(e)||e.closest('.ms,svg,code,pre,input,textarea,select'))continue;
  const own=[...e.childNodes].filter(n=>n.nodeType===3).map(n=>n.textContent).join('').trim();if(!own||!ST.test(e.textContent))continue;
  const d=e.matches(':dir(rtl)')?'rtl':'ltr';
  const isIso=(e.tagName==='BDI'&&!/^(rtl|ltr)$/.test(e.getAttribute('dir')||''))||e.getAttribute('dir')==='auto';  // a bdi with a set direction keeps it
  if(isIso&&!first(e)&&/[(),.:;\-·]/.test(own)){out.push(['ISO-NO-LETTER',d,e.textContent.trim().slice(0,70),e.tagName+'.'+e.className]);continue}
  const f=first(e);if(!f)continue;const want=HE.test(f)?'rtl':'ltr';
  // a run with punctuation at its edges shows the problem; plain words look the same either way
  const txt=e.textContent.trim();if(!/^[(\[#.,:\-]|[)\].,:!?]$/.test(txt))continue;
  if(want!==d)out.push(['DIR-MISMATCH',d+'!='+want,txt.slice(0,70),e.tagName+'.'+String(e.className).slice(0,30)])}
 return out}"""
SC = ["home","saved","me","about","people","settings","log","new"]
found = collections.defaultdict(set)
with sync_playwright() as p:
    b = p.chromium.launch()
    for lang in ("he","en"):
        for w in (390,1366):
            pg = b.new_page(viewport={"width":w,"height":800})
            pg.goto(base); pg.wait_for_timeout(600); pg.fill("#lu",user); pg.fill("#lp","Demo-Pass-2026"); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1300)
            pg.evaluate(f"setLook('lang','{lang}')"); pg.wait_for_timeout(500)
            for s in SC + ["post"]:
                pg.evaluate("openPost((D.extra[0]).id)" if s=="post" else f"go('{s}')"); pg.wait_for_timeout(500)
                for k,d,t,el in pg.evaluate(JS): found[(k,d,t,el)].add(f"{s}/{lang}-{w}")
            pg.close()
for (k,d,t,el),ws in sorted(found.items()): print(k,d,repr(t),el,sorted(ws)[:3])
