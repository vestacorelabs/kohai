"""How long each page keeps changing after it is opened.
For every page, opened from the menu
and by its own address: when the last change to the page happened, what was added or moved late, how far things
jumped (layout shift), pictures that arrived late, and animations still running.

  python3 tests/e2e/settle.py http://127.0.0.1:8611 admin 1366x768 [page,page]
"""
import sys, json
from playwright.sync_api import sync_playwright
base, user, vp = sys.argv[1], sys.argv[2], sys.argv[3]; w, h = map(int, vp.split("x"))
INIT = r"""window.__st={t0:performance.now(),mut:[],shift:0,shifts:[]};
(function(){const S=window.__st;const sig=e=>e.nodeType!==1?'#text':e.tagName.toLowerCase()+(e.id?'#'+e.id:'')+(typeof e.className==='string'&&e.className?'.'+e.className.trim().split(/\s+/).slice(0,2).join('.'):'');
 const start=()=>{new MutationObserver(ms=>{const now=Math.round(performance.now()-S.t0);for(const m of ms){if(m.type==='childList'){m.addedNodes.forEach(n=>{if(n.nodeType===1&&!n.closest('#toast,.toast'))S.mut.push([now,'+'+sig(n)+' in '+sig(m.target)])})}else if(m.type==='attributes'&&m.attributeName==='style'&&m.target.closest&&m.target.closest('#root'))S.mut.push([now,'~'+sig(m.target)])}}).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['style','hidden','class']})};
 if(document.documentElement)start();else document.addEventListener('readystatechange',start,{once:true});
 try{new PerformanceObserver(l=>{for(const e of l.getEntries()){if(e.hadRecentInput)continue;S.shift+=e.value;S.shifts.push([Math.round(e.startTime-S.t0),+e.value.toFixed(4),(e.sources||[]).slice(0,2).map(s=>s.node?sig(s.node):'?').join(',')])}}).observe({type:'layout-shift',buffered:true})}catch(e){}
 window.__mark=()=>{S.t0=performance.now();S.mut=[];S.shift=0;S.shifts=[]}})();"""
READ = r"""()=>{const S=window.__st;const late=S.mut.filter(m=>m[0]>120);const last=S.mut.length?S.mut[S.mut.length-1][0]:0;
 const by={};late.forEach(m=>{const k=m[1];by[k]=by[k]||[m[0],0];by[k][1]++;});
 const imgs=[...document.querySelectorAll('#root img,header img')].filter(i=>i.getBoundingClientRect().width>0).map(i=>{const e=performance.getEntriesByName(i.currentSrc||i.src).pop();return {src:(i.currentSrc||i.src).slice(0,60),done:i.complete&&i.naturalWidth>0,ms:e?Math.round(e.responseEnd-S.t0):null,lazy:i.loading,dec:i.decoding,wh:i.getAttribute('width')?1:0}}).filter(i=>!i.src.startsWith('data:')||!i.done);
 const an=document.getAnimations().filter(a=>a.playState==='running').map(a=>{const t=a.effect&&a.effect.getComputedTiming();const e=a.effect&&a.effect.target;return (e?e.tagName.toLowerCase()+'.'+String(e.className).split(' ')[0]:'?')+' '+(a.animationName||a.transitionProperty||'')+' '+(t?Math.round(t.duration)+'ms+'+Math.round(t.delay)+(t.iterations===Infinity?' loop':''):'')});
 return {last,shift:+S.shift.toFixed(3),shifts:S.shifts.filter(s=>s[1]>0.005).slice(0,6),late:Object.entries(by).sort((a,b)=>b[1][0]-a[1][0]).slice(0,8).map(([k,v])=>v[0]+'ms x'+v[1]+' '+k),imgs:imgs.slice(0,6),anim:[...new Set(an)].slice(0,8)}}"""
with sync_playwright() as p:
    b = p.chromium.launch(); ctx = b.new_context(viewport={"width": w, "height": h}, is_mobile=w < 820, has_touch=w < 820); ctx.add_init_script(INIT); pg = ctx.new_page()
    pg.goto(base); pg.wait_for_timeout(500); pg.fill("#lu", user); pg.fill("#lp", "Demo-Pass-2026"); pg.click('button[data-onclick="doLogin()"]'); pg.wait_for_timeout(1200)
    pg.evaluate("me().lang='he';me().toured=1;save()"); pg.wait_for_timeout(500)
    keys = sys.argv[4].split(",") if len(sys.argv) > 4 else pg.evaluate("Object.keys(SLUG)")
    slug = pg.evaluate("SLUG")
    for k in keys:
        for how in ("menu", "address"):
            if how == "menu":
                pg.evaluate("__mark();try{closeModal()}catch(e){};S.post=null;go('%s')" % k)
            else:
                pg.goto(base + "?page=" + slug.get(k, k))
            pg.wait_for_timeout(1500)
            r = pg.evaluate(READ)
            flag = "SLOW " if r["last"] > 400 or r["shift"] > 0.02 else "ok   "
            print(flag + k, how, "last change", r["last"], "ms, shift", r["shift"])
            if flag == "SLOW ":
                for x in r["late"][:6]: print("    late", x[:150])
                for x in r["shifts"][:4]: print("    jump", x)
            for x in r["imgs"]:
                if not x["done"] or (x["ms"] or 0) > 300: print("    img", json.dumps(x))
            if r["anim"]: print("    anim", r["anim"][:5])
    b.close()
