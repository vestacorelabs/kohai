"""Text scan of every screen and the windows it opens: words that do not belong (organization words on a public network),
Hebrew lines that start with a Latin word, the other language left in a screen."""
import sys,re,collections
from playwright.sync_api import sync_playwright
base,user,lang,vp=sys.argv[1:5];w,h=map(int,vp.split('x'));pub=len(sys.argv)>5
SC=[('home',"go('home')"),('new',"NP.type='guide';go('new')"),('newq',"NP.type='question';go('new')"),('path',"go('path')"),('learn',"go('learn')"),('saved',"go('saved')"),('me',"S.metab='profile';go('me')"),('mes',"S.metab='settings';go('me')"),('about',"go('about')"),('overview',"go('overview')"),('people',"go('people')"),('structure',"go('structure')"),('emails',"go('emails')"),('log',"go('log')"),('settings',"go('settings')"),('qr',"QW.post=null;go('qr')"),('packs',"go('packs')")]
GET=r"""()=>{const out=[];const root=document.querySelector('#modal:not([hidden])')||document.body;
 const tw=document.createTreeWalker(root,NodeFilter.SHOW_TEXT);let n;
 while(n=tw.nextNode()){const e=n.parentElement;if(!e||e.closest('script,style,code,pre,.ms,[hidden],bdi[dir=ltr],.brandname'))continue;const r=e.getBoundingClientRect();if(r.width<1||r.height<1)continue;
  const s=n.textContent.replace(/\s+/g,' ').trim();if(s.length>1)out.push(s)}
 for(const e of root.querySelectorAll('input[placeholder],textarea[placeholder]'))if(e.offsetParent)out.push('PH:'+e.placeholder);
 for(const e of root.querySelectorAll('[title]'))if(e.offsetParent&&e.title)out.push('TT:'+e.title);
 for(const e of root.querySelectorAll('[aria-label]'))if(e.offsetParent)out.push('AL:'+e.getAttribute('aria-label'));
 return [...new Set(out)]}"""
ORG_HE=re.compile(r'ארגון|עובד|יחיד[הו]|חפיפ|חונך|מעסיק');ORG_EN=re.compile(r'organi[sz]ation|employee|\bunits?\b|onboarding|mentor|workplace',re.I)
found=collections.defaultdict(set)
def judge(where,texts):
    for s in texts:
        if len(s)>300: continue
        he=bool(re.search(r'[א-ת]',s));body=re.sub(r'^(PH:|TT:|AL:)','',s)
        if pub and (ORG_HE.search(s) or ORG_EN.search(s)): found[('ORGWORD',s[:130])].add(where)
        if lang=='he' and he and re.match(r'[A-Za-z]',body): found[('LATIN-FIRST',s[:110])].add(where)
        if lang=='he' and not he and re.search(r'[a-z]{3,} [a-z]{2,} [a-z]{2,}',body): found[('ENGLISH-IN-HE',s[:110])].add(where)
        if lang=='en' and he: found[('HEBREW-IN-EN',s[:110])].add(where)
with sync_playwright() as p:
    b=p.chromium.launch();ctx=b.new_context(locale='he-IL',viewport={'width':w,'height':h},is_mobile=w<820,has_touch=w<820);pg=ctx.new_page()
    errs=[];pg.on('pageerror',lambda e:errs.append(e.message[:120]))
    pg.goto(base);pg.wait_for_timeout(600)
    if lang=='he': 
        try: pg.click('text=עברית',timeout=1500);pg.wait_for_timeout(300)
        except Exception: pass
    judge('login',pg.evaluate(GET))
    pg.fill('#lu',user);pg.fill('#lp','Demo-Pass-2026');pg.click('button[data-onclick="doLogin()"]');pg.wait_for_timeout(1400)
    pg.evaluate(f"me().lang='{lang}';me().toured=1;save()");pg.wait_for_timeout(500)
    only=sys.argv[6].split(',') if len(sys.argv)>6 else None
    for n,js in SC:
        if only and n not in only: continue
        try: pg.evaluate("closeModal();S.post=null;S.q='';"+js)
        except Exception: pass
        pg.wait_for_timeout(1000);judge(n,pg.evaluate(GET))
        if w<820:
            try: pg.evaluate("openDrawer()");pg.wait_for_timeout(250);judge(n+'/drawer',pg.evaluate(GET));pg.evaluate("typeof closeDrawer==='function'&&closeDrawer()")
            except Exception: pass
        idx=pg.evaluate("""()=>[...document.querySelectorAll('#root button, header button')].filter(b=>b.offsetParent&&!/del|remove|logout|reset|archive|restore|send|lock|delete|signout|purge/i.test((b.getAttribute('data-onclick')||''))).map((b,i)=>{b.dataset.rsp=i;return i})""")
        for i in idx[:45]:
            try:
                pg.evaluate(f"(document.querySelector('[data-rsp=\"{i}\"]')||{{click(){{}}}}).click()");pg.wait_for_timeout(220)
                if pg.evaluate("!document.getElementById('modal').hidden"):
                    t=pg.evaluate("(document.querySelector('#modal h3,#modal h2,#modal h4')||{}).innerText||'?'");judge(n+' / '+t[:22],pg.evaluate(GET));pg.evaluate("closeModal()")
                if 'page=' in pg.url and SC and False: pass
            except Exception: pass
    b.close()
for k in sorted(found): print(k[0],'|',k[1],'|',' ; '.join(sorted(found[k])[:3]))
print('errors',set(errs))
