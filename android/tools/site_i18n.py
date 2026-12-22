import json, sys
from playwright.sync_api import sync_playwright
# site_i18n.py "<prefixes>" out.json [server address]. Prefixes: comma separated, or @prefixes.txt, or * for every key
pre = sys.argv[1]
if pre.startswith("@"): pre = open(pre[1:], encoding="utf-8").read().strip()
pre = [""] if pre == "*" else [x for x in pre.split(",") if x]
URL = sys.argv[3] if len(sys.argv) > 3 else "http://127.0.0.1:8614/"
with sync_playwright() as p:
    b = p.chromium.launch(); pg = b.new_page(); pg.goto(URL); pg.wait_for_timeout(800)
    d = pg.evaluate("(pre)=>{const o={};for(const L of ['en','he']){o[L]={};for(const k of Object.keys(I18N[L]))if(pre.some(x=>k.startsWith(x)))o[L][k]=I18N[L][k]}return o}", pre)
    json.dump(d, open(sys.argv[2], "w"), ensure_ascii=False, indent=0)
    print(len(d["en"]), len(d["he"]))
