"""One real click must be enough: every navigation control is pressed once, as a hand presses it, and must act.

A click can seem to work "only the second time" in Chrome. A press is not one event: the button goes
down, stays down for a moment, and comes up, and the page may draw itself again in between (a save that came back, a
timer). If the element under the finger is replaced between down and up, the browser gives no click. So every control
is pressed with a real pause between down and up (80 and 250 ms), right after the page was drawn and again after it
settled, and the page must change each time: another screen, another post, a window, or another list.

  python3 tests/e2e/oneclick.py http://localhost:8611 admin [PASSWORD]     (data from tests/e2e/prep.py)
"""
import sys
from playwright.sync_api import sync_playwright
base, user = sys.argv[1].rstrip("/") + "/", sys.argv[2]; pw = sys.argv[3] if len(sys.argv) > 3 else "Demo-Pass-2026"
# "acted": the page changed after the press (anything in it was added, removed or re-marked), or another page loaded
WATCH = "window.__mut=0;new MutationObserver(m=>{window.__mut+=m.length}).observe(document.documentElement,{subtree:true,childList:true,attributes:true,characterData:true})"
# the controls that move somewhere: the bars, the tabs, the chips, the cards
PICK = """()=>{const out=[];const seen=new Set();
 document.querySelectorAll('nav a,nav button,.bnav a,.bnav button,.side a,.side button,.tabs button,.chips .chip,.pfilter .chip,article.post,.mailitem,.topbar button,.pagebar button').forEach(e=>{
  const b=e.getBoundingClientRect();if(b.width<8||b.height<8||b.bottom<0||b.top>innerHeight||b.right<0||b.left>innerWidth)return;
  if(e.disabled||e.closest('[hidden]'))return;const oc=e.getAttribute('data-onclick')||e.getAttribute('href')||'';
  if(/logout|doLogout|signOut|a11y|setLook|toggleA11y|window\\.open|mailto:|^https?:/.test(oc))return;
  if(e.classList.contains('on')||e.getAttribute('aria-current')||e.getAttribute('aria-pressed')==='true')return;   // already there: pressing it changes nothing
  const k=(oc||e.textContent).trim().slice(0,90);if(!k||seen.has(k))return;seen.add(k);
  const el=document.elementFromPoint(b.left+b.width/2,b.top+b.height/2);if(!el||!(e===el||e.contains(el)))return;   // covered by something else
  out.push({k,x:b.left+b.width/2,y:b.top+b.height/2,t:(e.textContent||'').trim().slice(0,30)})});return out}"""
pages = ["home", "path", "learn", "saved", "me", "overview", "people", "structure", "emails", "log", "about"]
bad = 0; total = 0
with sync_playwright() as p:
    b = p.chromium.launch()
    for vp in ((390, 844), (1366, 768)):
        for hold, settle in ((80, 0), (250, 0), (80, 900)):
            ctx = b.new_context(viewport={"width": vp[0], "height": vp[1]}, is_mobile=vp[0] < 820, has_touch=False); pg = ctx.new_page()
            errs = []; pg.on("pageerror", lambda e: errs.append(e.message[:120]))
            pg.add_init_script("addEventListener('DOMContentLoaded',()=>{" + WATCH + "})")
            pg.goto(base); pg.wait_for_timeout(600); pg.fill("#lu", user); pg.fill("#lp", pw); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1300)
            pg.evaluate("(()=>{me().toured=1})()")
            for name in pages:
                try: pg.evaluate(f"go('{name}')")
                except Exception: pass
                pg.wait_for_timeout(500); pg.wait_for_load_state("load")
                for c in pg.evaluate(PICK):
                    try: pg.wait_for_load_state("load"); pg.keyboard.press("Escape"); pg.evaluate(f"(()=>{{if(typeof closeModal==='function')try{{closeModal()}}catch(e){{}};S.post=null;if(S.site!=='{name}')go('{name}')}})()")
                    except Exception: pg.wait_for_timeout(500)
                    pg.wait_for_timeout(350 + settle)
                    try: pg.wait_for_load_state("load")
                    except Exception: pass
                    now = [x for x in pg.evaluate(PICK) if x["k"] == c["k"]]
                    if not now: continue
                    c = now[0]; url = pg.url
                    pg.mouse.move(c["x"], c["y"]); pg.wait_for_timeout(120)   # the pointer arrives, and what its arrival draws (a hover) is not the press
                    pg.evaluate("window.__mut=0")
                    pg.mouse.down(); pg.wait_for_timeout(hold); pg.mouse.up(); pg.wait_for_timeout(450)
                    total += 1
                    try: acted = pg.url != url or pg.evaluate("window.__mut||0") > 0
                    except Exception: acted = True   # another page is loading: the press acted
                    if not acted:
                        bad += 1; print("NO EFFECT", vp[0], "hold", hold, "settle", settle, "|", name, "|", c["t"], "|", c["k"][:70])
            if errs: print("page errors", vp, sorted(set(errs))[:3])
            ctx.close()
    b.close()
print("presses", total, "with no effect", bad)
