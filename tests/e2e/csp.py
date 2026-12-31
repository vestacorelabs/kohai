"""The page under its content policy: nothing of the page's own is blocked, and a slipped-in script element or inline handler does not run.

  python3 tests/e2e/csp.py http://localhost:8611 admin        (data from tests/e2e/prep.py or prep_pub.py)

Signs in through the form, walks every page of the menu and opens a post, and collects every block the browser
reports. Then it adds a script element and an onclick by hand (must not run) and presses a data-onclick button (must run).
"""
import sys
from playwright.sync_api import sync_playwright
base, user = sys.argv[1].rstrip("/"), sys.argv[2]
with sync_playwright() as p:
    b = p.chromium.launch(); pg = b.new_context(viewport={"width": 1280, "height": 900}).new_page()
    blocked = []; errs = []
    pg.add_init_script("window.__csp=[];document.addEventListener('securitypolicyviolation',e=>window.__csp.push(e.violatedDirective+' '+(e.blockedURI||'inline')+' '+(e.sample||'')))")
    walking = [True]   # the console's own report of the test at the end is not a block of the page
    pg.on("console", lambda m: walking[0] and m.type == "error" and "Content Security Policy" in m.text and blocked.append(m.text[:160]))
    pg.on("pageerror", lambda e: errs.append(e.message[:160]))
    r = pg.goto(base); head = r.headers.get("content-security-policy", "")
    print("policy:", "nonce-" in head and "script-src-attr 'none'" in head)
    pg.wait_for_timeout(600); pg.fill("#lu", user); pg.fill("#lp", "Demo-Pass-2026"); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(2500)
    pg.wait_for_function("typeof me==='function'&&!!me()", timeout=8000); pg.evaluate("me().toured=1")
    names = pg.evaluate("Object.keys(typeof SLUG!=='undefined'?SLUG:{})") or []
    seen = 0
    def take():
        # a page with an address of its own is a fresh load: asked in the middle of it, the page is not there to answer
        for _ in range(3):
            try:
                pg.wait_for_load_state("load"); return pg.evaluate("(window.__csp||[]).splice(0)")
            except Exception:
                pg.wait_for_timeout(400)
        return pg.evaluate("(window.__csp||[]).splice(0)")
    for n in names:
        try: pg.evaluate("n=>{try{go(n)}catch(e){}}", n)
        except Exception: pass
        pg.wait_for_timeout(350); seen += 1
        blocked += take()
    first = pg.evaluate("(D.extra||[]).map(p=>p.id)[0]")
    if first: pg.evaluate("id=>openPost(id)", first); pg.wait_for_timeout(600); seen += 1
    pg.reload(); pg.wait_for_timeout(1200); blocked += pg.evaluate("window.__csp.splice(0)")
    walking[0] = False
    # a script element that did not come from the server and carries no stamp
    ran = pg.evaluate("(()=>{const s=document.createElement('script');s.textContent='window.__slipped=1';document.head.appendChild(s);return window.__slipped===1})()")
    slipped = pg.evaluate("window.__csp.splice(0)")
    # a slipped-in inline handler does not run; a button of the page (data-onclick, read by handlers.js) does
    pg.evaluate("(()=>{const d=document.createElement('div');d.innerHTML='<button id=cspbad onclick=\"window.__bad=1\">x</button><button id=cspbtn data-onclick=\"S.cspTest=1\">y</button>';document.body.appendChild(d)})()")
    pg.click("#cspbad"); pg.click("#cspbtn"); pg.wait_for_timeout(150)
    inline_ran = pg.evaluate("window.__bad===1"); pressed = pg.evaluate("S.cspTest===1")
    # what the reader refuses: the browser's own network and code tools
    pg.evaluate("(()=>{const d=document.createElement('div');d.innerHTML='<button id=cspnet data-onclick=\"window.__n=typeof fetch\">z</button>';document.body.appendChild(d)})()")
    pg.click("#cspnet"); pg.wait_for_timeout(150); net = pg.evaluate("window.__n!==undefined")
    b.close()
errs = [e for e in errs if "fetch is not defined" not in e]   # the refused try above
bad = len(blocked) + len(errs) + (1 if ran else 0) + (0 if pressed else 1) + (0 if slipped else 1) + (1 if inline_ran else 0) + (1 if net else 0)
print("pages", seen, "| blocked of the page's own:", len(blocked), blocked[:3], "| page errors:", len(errs), errs[:2])
print("slipped-in script ran:", ran, "(reported:", len(slipped), ") | slipped-in onclick ran:", inline_ran, "| button handler ran:", pressed, "| fetch reached:", net)
print("bad", bad)
sys.exit(1 if bad else 0)
