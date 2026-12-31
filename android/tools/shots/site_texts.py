"""Site screens at a phone's width, with their texts, to compare with the app's: siteshots.py BASE USER OUT langs looks pages"""
import sys, os, json
from playwright.sync_api import sync_playwright
base, user, out = sys.argv[1], sys.argv[2], sys.argv[3]
langs = sys.argv[4].split(","); looks = sys.argv[5].split(","); pages = sys.argv[6].split(",")
os.makedirs(out, exist_ok=True)
with sync_playwright() as p:
    b = p.chromium.launch()
    pg = b.new_context(viewport={"width": 390, "height": 844}, is_mobile=True, device_scale_factor=2).new_page()
    errs = []; pg.on("pageerror", lambda e: errs.append(e.message[:160]))
    pg.goto(base); pg.wait_for_timeout(600)
    pg.fill("#lu", user); pg.fill("#lp", "Demo-Pass-2026"); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1300)
    for lang in langs:
        for lm in looks:
            l, m = lm.split(":")
            pg.evaluate(f"(()=>{{me().toured=1;setLook('lang','{lang}');setLook('theme','{l}');setLook('mode','{m}')}})()"); pg.wait_for_timeout(500)
            print(lang, lm, "page lang", pg.evaluate("document.documentElement.lang+' '+document.documentElement.dir"))
            for name in pages:
                errs.clear()
                if name.startswith("post."):
                    pg.evaluate(f"openPost('{name[5:]}')")
                else:
                    pg.evaluate(f"go('{name}')")
                pg.wait_for_timeout(900)
                f = os.path.join(out, f"{user}_{name}-{lang}-{l}-{m}")
                pg.screenshot(path=f + ".png", full_page=True)
                txt = pg.evaluate("""()=>{const r=document.getElementById('root')||document.body;const out=[];const w=document.createTreeWalker(r,NodeFilter.SHOW_TEXT);let n;
                  while(n=w.nextNode()){const p=n.parentElement;if(!p||p.closest('script,style,.ms,.material-symbols-outlined,.material-icons,[class*=icon]'))continue;const b=p.getBoundingClientRect();if(b.width<1||b.height<1)continue;const s=n.textContent.replace(/\\s+/g,' ').trim();if(s)out.push(s)}
                  r.querySelectorAll('[placeholder]').forEach(e=>{const b=e.getBoundingClientRect();if(b.width>0)out.push(e.getAttribute('placeholder'))});return out}""")
                open(f + ".txt", "w", encoding="utf8").write("\n".join(txt))
                if errs: print("ERR", name, lang, lm, errs[:2])
    b.close()
print("done")
