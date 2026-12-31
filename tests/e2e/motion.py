"""Motion and bars at each screen size.
Prints, per size: the top bar (height, how it
sticks), how a page comes in, how a window opens (sheet and dark layer) and how a pop-up list opens. Lines that are
not the same at every size are marked DIFF.

  python3 tests/e2e/motion.py http://127.0.0.1:8611 admin
"""
import sys, json
from playwright.sync_api import sync_playwright
base, user = sys.argv[1], sys.argv[2]
A = "e=>{if(!e)return '-';const c=getComputedStyle(e);const a=c.animationName==='none'?'':c.animationName+' '+c.animationDuration+' '+c.animationTimingFunction;const t=c.transitionDuration==='0s'?'':'tr '+c.transitionProperty.slice(0,40)+' '+c.transitionDuration+' '+c.transitionTimingFunction;return (a+' '+t).trim()||'none'}"
JS = "()=>{const A=%s;const q=s=>document.querySelector(s);const h=q('header');const hc=h?getComputedStyle(h):null;" \
     "return {bar:h?Math.round(h.getBoundingClientRect().height)+'px '+hc.position+' blur:'+(hc.backdropFilter||'none').slice(0,18)+' '+A(h):'-',page:A(q('main'))+' | first child: '+A(q('main>*')),card:A(q('main .card,main .panel'))}}" % A
MOD = "()=>{const A=%s;const q=s=>document.querySelector(s);const m=q('#modal:not([hidden])');if(!m)return null;const s=m.querySelector('.sheet');const r=s.getBoundingClientRect();" \
      "return {layer:A(m),sheet:A(s),radius:getComputedStyle(s).borderRadius,where:r.bottom>=innerHeight-2&&r.width>=innerWidth-2?'bottom sheet':'centered'}}" % A
rows = {}
with sync_playwright() as p:
    b = p.chromium.launch()
    for (w, h) in ((390, 844), (820, 1180), (1024, 768), (1366, 768)):
        pg = b.new_context(viewport={"width": w, "height": h}, is_mobile=w <= 820, has_touch=w <= 820).new_page()
        pg.goto(base); pg.wait_for_timeout(500); pg.fill("#lu", user); pg.fill("#lp", "Demo-Pass-2026"); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1100)
        pg.evaluate("me().lang='he';me().toured=1;save()"); pg.wait_for_timeout(300)
        pg.evaluate("go('saved')"); pg.wait_for_timeout(60); r = pg.evaluate(JS)
        pg.evaluate("openNotifs()"); pg.wait_for_timeout(80); m = pg.evaluate(MOD) or {}
        pg.evaluate("closeModal()"); pg.wait_for_timeout(350)
        try:
            pg.evaluate("go('me');S.metab='settings';render()"); pg.wait_for_timeout(300)
            pg.evaluate("document.querySelector('#root .kpick').click()"); pg.wait_for_timeout(60)
            r["list"] = pg.evaluate("()=>{const A=%s;return A(document.querySelector('.kpop,.kp-pop,[role=listbox]'))}" % A)
        except Exception as e:
            r["list"] = "?"
        for k, v in {**r, **{"window " + k: v for k, v in m.items()}}.items():
            rows.setdefault(k, {})[w] = v
        pg.context.close()
    b.close()
for k, by in rows.items():
    same = len(set(by.values())) == 1
    print(("same " if same else "DIFF ") + k)
    if same: print("     all sizes:", list(by.values())[0])
    else:
        for w, v in by.items(): print("    ", w, v)
