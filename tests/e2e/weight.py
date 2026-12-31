"""What a signed-in page costs: every request of a fresh load, its size on the wire, and the time to the first full draw.
  python3 weight.py BASE USER [WIDTH]"""
import sys, time
from playwright.sync_api import sync_playwright
base, user = sys.argv[1], sys.argv[2]; w = int(sys.argv[3]) if len(sys.argv) > 3 else 390
with sync_playwright() as p:
    b = p.chromium.launch(); ctx = b.new_context(viewport={"width": w, "height": 844}); pg = ctx.new_page()
    pg.goto(base); pg.wait_for_timeout(500); pg.fill("#lu", user); pg.fill("#lp", "Demo-Pass-2026"); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1500)
    for label, cache in (("first visit (empty cache)", True), ("second visit (cache)", False)):
        cdp = ctx.new_cdp_session(pg); cdp.send("Network.enable")
        if cache: cdp.send("Network.clearBrowserCache")
        rows = {}; 
        cdp.on("Network.responseReceived", lambda e: rows.__setitem__(e["requestId"], [e["response"]["url"].replace(base, ""), e["response"]["headers"].get("content-encoding", e["response"]["headers"].get("Content-Encoding", "-")), 0, e["response"].get("fromDiskCache", False)]))
        cdp.on("Network.loadingFinished", lambda e: rows.get(e["requestId"], [0, 0, 0, 0]).__setitem__(2, e["encodedDataLength"]))
        t0 = time.time(); pg.goto(base + "/?page=home"); pg.wait_for_selector("#root .card, #root article, #root .post", timeout=8000); t1 = time.time(); pg.wait_for_timeout(1500)
        nav = pg.evaluate("(()=>{const n=performance.getEntriesByType('navigation')[0];return [Math.round(n.responseEnd),Math.round(n.domContentLoadedEventEnd),Math.round(n.loadEventEnd)]})()")
        heap = pg.evaluate("performance.memory?Math.round(performance.memory.usedJSHeapSize/1048576):0"); dom = pg.evaluate("document.getElementsByTagName('*').length")
        tot = sum(r[2] for r in rows.values())
        print(f"== {label}: {len(rows)} requests, {tot/1024:.0f} KB on the wire, first posts drawn after {1000*(t1-t0):.0f} ms; html {nav[0]} ms, DOM ready {nav[1]} ms, load {nav[2]} ms; JS heap {heap} MB; {dom} elements")
        for r in sorted(rows.values(), key=lambda r: -r[2])[:9]: print(f"   {r[2]/1024:8.1f} KB  {r[1]:5} {'cache' if r[3] else '     '} {r[0][:70]}")
        cdp.detach()
    b.close()
