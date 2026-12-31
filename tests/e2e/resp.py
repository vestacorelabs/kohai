"""Responsive scan: every screen (and optionally every window it opens) at many screen sizes, text sizes and both
languages. Reports: page wider than the screen, elements past the screen edge, text cut inside its box, interactive
elements on top of each other, windows that run off the screen without scrolling.
  python3 resp.py LANG FS "WxH,WxH" [modals]"""
import asyncio, sys, json, collections
CNT=[0]
from playwright.async_api import async_playwright
URL='http://127.0.0.1:8811/'
LANG,FS,VPS=sys.argv[1],sys.argv[2],[tuple(map(int,v.split('x'))) for v in sys.argv[3].split(',')]
MODALS=len(sys.argv)>4
SCREENS=[('home',"go('home')"),('post',"openPost('g1')"),('new',"NP.type='guide';go('new')"),('path',"go('path')"),('learn',"go('learn')"),('saved',"go('saved')"),
 ('me',"S.metab='profile';go('me')"),('mesettings',"S.metab='settings';go('me')"),('about',"go('about')"),('overview',"go('overview')"),('people',"go('people')"),
 ('structure',"go('structure')"),('emails',"go('emails')"),('log',"go('log')"),('settings',"go('settings')"),('qr',"QW.post=null;go('qr')"),('packs',"go('packs')"),('search',"S.q='printer';go('home')")]
CHECK=r"""()=>{const W=innerWidth,H=innerHeight,out=[];
 const sig=e=>{let s=e.tagName.toLowerCase();if(e.id)s+='#'+e.id;const c=[...e.classList].filter(x=>!/^(on|r28nt|more)$/.test(x)).slice(0,2);if(c.length)s+='.'+c.join('.');
   const p=e.parentElement;let ps=p?(p.id?'#'+p.id:(p.classList[0]?'.'+p.classList[0]:p.tagName.toLowerCase())):'';return ps+'>'+s};
 const txt=e=>(e.innerText||e.value||e.getAttribute('aria-label')||'').trim().replace(/\s+/g,' ').slice(0,28);
 const vis=e=>{const r=e.getBoundingClientRect();if(r.width<1||r.height<1)return false;if(e.closest('details:not([open]) > :not(summary)'))return false;const cs=getComputedStyle(e);return cs.visibility!=='hidden'&&cs.opacity!=='0'};
 const sx=e=>{for(let p=e.parentElement;p&&p!==document.body;p=p.parentElement){const o=getComputedStyle(p).overflowX;if(o==='auto'||o==='scroll'||o==='hidden'||o==='clip')return p}return null};
 if(document.documentElement.scrollWidth>W+1)out.push(['page-wider',`${document.documentElement.scrollWidth}>${W}`,'']);
 const root=document.querySelector('#modal:not([hidden])')||document.getElementById('root')||document.body;
 const MO=document.querySelector('#modal:not([hidden])');const all=[...document.querySelectorAll(MO?'#modal:not([hidden]) *':'#root *, header *, nav *, .bnav *')].filter(vis);
 for(const e of all){const r=e.getBoundingClientRect();const cs=getComputedStyle(e);
  if(cs.position!=='fixed'&&(r.right>W+1||r.left<-1)&&!sx(e)&&r.width<W*2)out.push(['past-edge',sig(e),txt(e)+` [${Math.round(r.left)},${Math.round(r.right)}/${W}]`]);
  if(e.classList.contains('ms')||e.closest('.ms')||e.closest('.sr14,.sr-only,.vh'))continue;const leaf=e.children.length===0||[...e.childNodes].some(n=>n.nodeType===3&&n.textContent.trim());
  if(leaf&&/hidden|clip/.test(cs.overflowX+cs.overflow)&&cs.textOverflow!=='ellipsis'&&e.scrollWidth>e.clientWidth+2&&e.clientWidth>0&&!['INPUT','TEXTAREA','SELECT','IMG','VIDEO','CANVAS','svg'].includes(e.tagName))out.push(['text-cut-x',sig(e),txt(e)+` ${e.scrollWidth}>${e.clientWidth}`]);
  if(leaf&&/hidden|clip/.test(cs.overflowY+cs.overflow)&&e.scrollHeight>e.clientHeight+3&&e.clientHeight>0&&e.clientHeight<200&&!/-webkit-box/.test(cs.display)&&!['INPUT','TEXTAREA','SELECT','IMG','VIDEO','CANVAS'].includes(e.tagName))out.push(['text-cut-y',sig(e),txt(e)+` ${e.scrollHeight}>${e.clientHeight}`]);
 }
 // text spilling out of a button/chip box (not clipped, just overflowing)
 for(const e of all.filter(e=>e.matches('button,.btn,.chip,a.btn,label.sw,.tab,[role=tab]'))){const cs=getComputedStyle(e);if(cs.overflow!=='visible')continue;
   if(e.scrollWidth>e.clientWidth+3&&e.clientWidth>0)out.push(['spill',sig(e),txt(e)+` ${e.scrollWidth}>${e.clientWidth}`])}
 // interactive things on top of each other
 const ia=all.filter(e=>e.matches('button,a[href],input:not([type=hidden]),select,textarea,[role=button],[role=tab],label.sw')&&!e.closest('[aria-hidden=true]'));
 const clipR=e=>{let r=e.getBoundingClientRect();let L=r.left,T=r.top,Rr=r.right,B=r.bottom;for(let p=e.parentElement;p&&p!==document.body;p=p.parentElement){const c=getComputedStyle(p);if(/auto|scroll|hidden|clip/.test(c.overflowX+c.overflowY)){const q=p.getBoundingClientRect();L=Math.max(L,q.left);T=Math.max(T,q.top);Rr=Math.min(Rr,q.right);B=Math.min(B,q.bottom)}}return {left:L,top:T,right:Rr,bottom:B}};const R=ia.map(clipR);
 for(let i=0;i<ia.length;i++)for(let j=i+1;j<ia.length;j++){if(ia[i].contains(ia[j])||ia[j].contains(ia[i]))continue;if(ia[i].parentElement===ia[j].parentElement&&ia[i].parentElement.classList.contains('pwwrap'))continue;const a=R[i],b=R[j];
   const ox=Math.min(a.right,b.right)-Math.max(a.left,b.left),oy=Math.min(a.bottom,b.bottom)-Math.max(a.top,b.top);
   if(ox>6&&oy>6){const fa=getComputedStyle(ia[i]).position==='fixed'||ia[i].closest('.bnav,header'),fb=getComputedStyle(ia[j]).position==='fixed'||ia[j].closest('.bnav,header');if(!!fa!==!!fb)continue;
     out.push(['overlap',sig(ia[i])+' ~ '+sig(ia[j]),txt(ia[i])+' ~ '+txt(ia[j])])}}
 // text sitting right on top of a button (no room between)
 const tx=all.filter(e=>[...e.childNodes].some(n=>n.nodeType===3&&n.textContent.trim().length>1)&&!e.closest('button,a,label.sw,.btn,[role=tab],input,select,textarea'));
 for(const b of ia){if(!b.matches('button,a.btn,[role=tab]'))continue;const q=b.getBoundingClientRect();if(q.height<20)continue;
   for(const t of tx){if(t.contains(b))continue;const r=t.getBoundingClientRect();const gap=q.top-r.bottom;const ov=Math.min(q.right,r.right)-Math.max(q.left,r.left);
     if(gap>-1&&gap<3&&ov>10){out.push(['tight',sig(t)+' / '+sig(b),txt(t)+' / '+txt(b)+' gap='+gap.toFixed(1)]);break}}}
 // a window that runs off the screen and cannot be scrolled
 const sh=document.querySelector('#modal:not([hidden]) .sheet');if(sh){const r=sh.getBoundingClientRect();const m=document.getElementById('modal');
   const can=sh.scrollHeight>sh.clientHeight+2?/auto|scroll/.test(getComputedStyle(sh).overflowY):true;const mcan=/auto|scroll/.test(getComputedStyle(m).overflowY);
   if((r.bottom>H+2||r.top<-2)&&!mcan)out.push(['window-off',sig(sh),`${Math.round(r.top)}..${Math.round(r.bottom)}/${H}`]);
   if(sh.scrollHeight>sh.clientHeight+2&&!/auto|scroll/.test(getComputedStyle(sh).overflowY)&&getComputedStyle(sh).overflowY!=='visible')out.push(['window-clipped',sig(sh),`${sh.scrollHeight}>${sh.clientHeight}`]);
   if(r.right>innerWidth+1||r.left<-1)out.push(['window-wide',sig(sh),`${Math.round(r.left)}..${Math.round(r.right)}/${W}`])}
 return out}"""
async def main():
    agg=collections.defaultdict(set);global CNT
    async with async_playwright() as p:
        b=await p.chromium.launch()
        for (w,h) in VPS:
            ctx=await b.new_context(locale='he-IL',viewport={'width':w,'height':h},is_mobile=w<820,has_touch=w<820)
            pg=await ctx.new_page();errs=[];pg.on('pageerror',lambda e:errs.append(str(e)[:120]))
            await pg.goto(URL);await pg.wait_for_timeout(400)
            # the sign-in screen itself
            for r in await pg.evaluate(CHECK): agg[('login',)+tuple(r[:2])].add(f'{w}x{h}:'+r[2])
            await pg.fill('#lu','admin');await pg.fill('#lp','Demo-Pass-2026');await pg.click('button[data-onclick="doLogin()"]');await pg.wait_for_timeout(1500)
            await pg.evaluate(f"me().lang='{LANG}';me().toured=1;save();r9SetA('fs','{FS}')");await pg.wait_for_timeout(600)
            for n,js in SCREENS:
                try:
                    try: await pg.evaluate("closeModal();S.post=null;S.q='';"+js)
                    except Exception: pass
                    await pg.wait_for_timeout(1500)
                    CNT[0]+=1
                    for r in await pg.evaluate(CHECK): agg[(n,)+tuple(r[:2])].add(f'{w}x{h}:'+r[2])
                    if MODALS:
                        btns=await pg.evaluate("""()=>[...document.querySelectorAll('#root button')].filter(b=>b.offsetParent&&!/del|remove|logout|reset|archive|restore|send|lock|delete/i.test((b.getAttribute('data-onclick')||'')+b.innerText)).map((b,i)=>{b.dataset.rsp=i;return i})""")
                        for i in btns[:40]:
                            try:
                                await pg.evaluate(f"(document.querySelector('[data-rsp=\"{i}\"]')||{{click(){{}}}}).click()");await pg.wait_for_timeout(350)
                                if await pg.evaluate("!document.getElementById('modal').hidden"):
                                    t=await pg.evaluate("(document.querySelector('#modal h3,#modal h2,#modal h4')||{}).innerText||'?'")
                                    for r in await pg.evaluate(CHECK): agg[(n+' / '+t[:24],)+tuple(r[:2])].add(f'{w}x{h}:'+r[2])
                                    await pg.evaluate("closeModal()");await pg.wait_for_timeout(150)
                                if await pg.evaluate("!!KP.open"): await pg.keyboard.press('Escape')
                                
                                try: await pg.evaluate("closeModal();S.post=null;"+js)
                                except Exception: await pg.wait_for_timeout(1200)
                                await pg.wait_for_timeout(300)
                                await pg.evaluate("""()=>{[...document.querySelectorAll('#root button')].filter(b=>b.offsetParent&&!/del|remove|logout|reset|archive|restore|send|lock|delete/i.test((b.getAttribute('data-onclick')||'')+b.innerText)).forEach((b,i)=>b.dataset.rsp=i)}""")
                            except Exception as e: pass
                except Exception as e: agg[(n,'fail',str(e)[:60])].add(f'{w}x{h}')
            if errs: agg[('js-errors','','')].update(errs)
            await ctx.close()
        await b.close()
    print('states checked',CNT[0])
    for k in sorted(agg): 
        v=sorted(agg[k]);print(' | '.join(k),'::',len(v),'::',' ; '.join(v[:3]))
asyncio.run(main())
