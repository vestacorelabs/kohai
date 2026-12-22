/* ================= layout fixes, loaded last ================= */
/* settings: the panels are grouped by category, each group with its own heading and grid
   Panels added by later blocks used to be appended after the grid and touched each other. A panel is known by its icon. */
const SETCATS=[['org','corporate_fare',['corporate_fare','apartment','badge','shield_person','category']],
 ['content','menu_book',['edit_note','school','quiz','perm_media','public']],
 ['security','lock',['lock','privacy_tip','lan']],
 ['mail','mail',['mail','forward_to_inbox']],
 ['server','dns',['language','backup','system_update','support_agent']]];
Object.assign(I18N.he,{'setcat.org':'הארגון','setcat.content':'תוכן ולמידה','setcat.security':'אבטחה ופרטיות','setcat.mail':'מיילים','setcat.server':'שרת ותחזוקה','setcat.nav':'קטגוריות של ההגדרות'});
Object.assign(I18N.en,{'setcat.org':'Organization','setcat.content':'Content and learning','setcat.security':'Security and privacy','setcat.mail':'Email','setcat.server':'Server and maintenance','setcat.nav':'Settings categories'});
function setCatOf(sec){const ic=(sec.querySelector('h4 .ms')||{}).textContent||'';const c=SETCATS.find(x=>x[2].includes(ic));return c?c[0]:'server'}
function setCatGo(k){const e=document.getElementById('setcat-'+k);if(e)e.scrollIntoView({behavior:'smooth',block:'start'})}
siteSettings=(function(prev){return function(){const h=prev();if(h.indexOf('<div class="setgrid"')<0)return h;
 const tp=document.createElement('template');tp.innerHTML=h;const g=tp.content.querySelector('.setgrid');if(!g)return h;
 const secs=[...g.querySelectorAll(':scope>section.setsec'),...[...tp.content.children].filter(c=>c.tagName==='SECTION'&&c.classList.contains('setsec'))];
 const by={};secs.forEach(s=>{const k=setCatOf(s);(by[k]=by[k]||[]).push(s)});
 const wrap=document.createElement('div');wrap.className='setcats';
 const nav=document.createElement('nav');nav.className='setnav';nav.setAttribute('aria-label',t('setcat.nav'));
 SETCATS.forEach(([k,icon,icons])=>{const list=(by[k]||[]).sort((a,b)=>icons.indexOf(setIcon(a))-icons.indexOf(setIcon(b)));if(!list.length&&k!=='server')return;
  nav.insertAdjacentHTML('beforeend',`<button type="button" onclick="setCatGo('${k}')">${ms(icon)}${t('setcat.'+k)}</button>`);
  const box=document.createElement('div');box.className='setcat';box.id='setcat-'+k;box.innerHTML=`<h2 class="setcath">${ms(icon)}${t('setcat.'+k)}</h2>`;
  const grid=document.createElement('div');grid.className='setgrid';grid.id='setgrid-'+k;list.forEach(s=>grid.appendChild(s));box.appendChild(grid);wrap.appendChild(box)});
 const notes=[...g.children].filter(c=>c.tagName!=='SECTION');g.replaceWith(...notes,nav,wrap);return tp.innerHTML}})(siteSettings);
function setIcon(s){return (s.querySelector('h4 .ms')||{}).textContent||''}
/* the license and contact panels are added after drawing, into the first grid: move them to their category */
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{if(S.site==='settings'){const sys=document.getElementById('setgrid-server');
 if(sys)['licSec','ctSec'].forEach(id=>{const e=document.getElementById(id);if(e&&e.parentElement!==sys)sys.appendChild(e)})}}catch(e){console.error(e)}return r}})(render);
/* the last update check: the explanation takes the whole width, the date and the button go under it */
if(typeof licSection==='function'){const _ls=licSection;licSection=function(){const h=_ls();
 return h.replace(/<div class="setrow">(<div><b>[^<]*<\/b><small>[^<]*<\/small>(?:<small>[^<]*<\/small>)?<\/div>\s*<span style="display:flex;gap:8px;align-items:center">)/,'<div class="setrow stack">$1')}}
(function(){const s=document.createElement('style');s.textContent=`
/* categories of the settings */
.setnav{display:flex;flex-wrap:wrap;gap:6px;margin:0 0 16px}
.setnav button{display:inline-flex;align-items:center;gap:6px;padding:7px 14px;border-radius:var(--rsearch);border:1px solid var(--line);background:var(--soft);color:var(--text);font-size:13.5px}
.setnav button:hover{border-color:var(--primary)}
.setnav .ms{font-size:18px;color:var(--primary)}
.setcat{margin-bottom:22px;scroll-margin-top:80px}
.setcath{display:flex;align-items:center;gap:8px;font-size:17px;font-weight:600;margin:0 2px 10px;color:var(--text)}
.setcath .ms{font-size:21px;color:var(--primary)}
/* a select inside a settings row: as compact as the choice buttons next to it, in the same colors */
.th .setrow>select,.th .setrow select.bkhour{width:auto;min-width:96px;max-width:100%;background:var(--soft);border:1px solid var(--line);border-radius:var(--rsearch);padding:7px 12px;font-size:14px;color:var(--text);margin-inline-start:auto}
.th .setrow>select option{background:var(--bg,#fff);color:var(--text)}
.dark .setrow>select option,.dark .setrow select.bkhour option{background:#1b2740;color:#e8edf2}
/* the text of a row keeps a readable width; when the control does not fit beside it, the control moves under it */
.setrow>span{flex:1 1 240px;min-width:0}
.setrow>.seg,.setrow>.swi,.setrow>select,.setrow>span+span{margin-inline-start:auto}
.setrow.stack>div{flex:1 1 100%}
.setrow.stack>span{margin-inline-start:0}
/* small headings and bold lines inside a settings panel: the same size as the rest of the panel */
.setsec>b,.setsec>p>b{font-size:14px;font-weight:600}
.setsec>b{display:block;margin:14px 0 4px}
.setsec details>summary{font-size:14px;font-weight:600;cursor:pointer;margin-top:12px}
.setsec .r9how{font-size:12.5px;color:var(--muted);line-height:1.6;border-top:1px solid var(--line);padding-top:12px}
.setsec .r9how b{color:var(--text);font-weight:600}
.setsec textarea{margin-bottom:10px}
.setsec label+textarea,.setsec label+input{margin-top:4px}
`;document.head.appendChild(s)})();
/* ================= the Kohai name and slogan as pictures, from the logo kit ================= */
/* both colors are in the page, and the theme shows the right one; a renamed product keeps the text */
const LOCKUP=!!(window.__SRV&&window.__SRV.lockup);
function lockImg(kind,cls,alt){if(S.L==='he'&&(kind==='name'||kind==='lockup'))kind+='-rtl';/* in Hebrew the mark sits on the right */
 return `<span class="lk ${cls||''}"><img class="lk-l" src="/brand/${kind}-light.svg" alt="${esc(alt||'Kohai')}"><img class="lk-d" src="/brand/${kind}-dark.svg" alt="" aria-hidden="true"></span>`}
if(LOCKUP){
 loginView=(function(prev){return function(){const h=prev();
  return h.replace(/<img src="[^"]*" alt="" style="width:44px;height:44px;border-radius:11px"><div><h2 style="font-size:20px">[^<]*<\/h2>(<div class="brand-slogan"[^>]*>[^<]*<\/div>)?/,
   `<div class="lk-login">${lockImg('lockup','lk-wide','Kohai. '+BRAND_SLOGAN)}`)}})(loginView);
 pwView=(function(prev){return function(){return prev().replace(/<div class="brand-slogan"[^>]*>[^<]*<\/div>/,`<div class="lk-pw">${lockImg('lockup','lk-wide','Kohai. '+BRAND_SLOGAN)}</div>`)}})(pwView);
 siteAbout=(function(prev){return function(){return prev().replace(/<header class="abhead panel glass"><img [^>]*class="abhead-ic"><div class="abhead-t"><small>([^<]*)<\/small><h1>[^<]*<\/h1>(<div class="about-line"[^>]*>[^<]*<\/div>)?/,
  /* no "About" word over the logo (the logo sits higher instead */
  ()=>`<header class="abhead panel glass abhead-c"><div class="abhead-t"><h1 class="lk-h1">${lockImg('about','lk-about','Kohai. '+BRAND_ABOUT)}</h1>`)}})(siteAbout);
 /* the top bar keeps the mark beside two lines of text, the name over the organization (the
    name drawn as one picture with the mark put the mark over the organization line, and it looked odd) */
}
(function(){const s=document.createElement('style');s.textContent=`
.lk{display:inline-block;line-height:0}.lk img{display:block;height:100%;width:auto;max-width:100%}
.lk .lk-d{display:none}.dark .lk .lk-l{display:none}.dark .lk .lk-d{display:block}
.lk-wide{height:64px}.lk-login{display:flex;flex-direction:column;gap:6px;align-items:flex-start;width:100%}
.lk-pw{display:flex;justify-content:center;margin:6px 0 12px}
.lk-name{height:26px;margin-bottom:2px}
html body .topbar .brand{display:flex;align-items:center;gap:10px}
html body .topbar .brand .vlogo-img{width:40px!important;height:40px!important;border-radius:10px!important;flex:none}
html body .topbar .brand>div{display:flex;flex-direction:column;align-items:flex-start;line-height:1.15}
html body .topbar .brand>div>b{font-size:19px;letter-spacing:.2px}
html body .topbar .brand>div>small{font-size:12px;color:var(--muted);margin-top:2px}
.lk-brand>div{display:flex;flex-direction:column;align-items:flex-start}
.lk-login{align-items:flex-start}
[dir=rtl] .lk-brand>div{align-items:flex-start}
.abhead.abhead-c{display:block;text-align:center;padding-top:16px}
.abhead.abhead-c .abhead-t{display:flex;flex-direction:column;align-items:center;gap:8px;max-width:1000px;margin:0 auto}
.abhead.abhead-c .abhead-t p{margin:0;max-width:none;text-wrap:pretty}
.lk-h1{margin:0;line-height:0}.lk-about{height:132px}
@media (max-width:600px){.lk-about{height:108px}.lk-wide{height:54px}}
/* one text style per kind of text in the settings (the same kind of text looks the same) */
.setsec h4{font-size:15px;font-weight:600;flex-wrap:wrap}
.setsec h4 small{display:block;flex-basis:100%;margin-inline-start:0;font-size:12.5px;font-weight:400;color:var(--muted);margin-top:4px;line-height:1.5}
.setsec>p,.setsec>.small,.setsec>p.small,.setsec .small.muted,.setsec .fhint{font-size:12.5px;color:var(--muted);line-height:1.55;font-weight:400}
.setsec>p>b,.setsec>p.small>b{font-size:14px;font-weight:500;color:var(--text)}
.setsec label:not(.sw):not(.swi){font-size:12.5px;font-weight:500;color:var(--muted)}
.setrow b,.sw b,label.sw b{font-size:14px;font-weight:500;color:var(--text)}
.setrow small,.sw small{font-size:12.5px;font-weight:400;color:var(--muted)}
.setsec>b,.setsec details>summary{font-size:14px;font-weight:600;color:var(--text)}
.setsec .r9must{font-size:13px}
.setsec .proofl>b{font-size:14px;font-weight:600;color:var(--text)}
.setsec .proofl span:not(.ms){font-size:13px}
`;document.head.appendChild(s)})();
/* ================= the activity log: a readable name for every setting, and for what the server refused ================= */
Object.assign(I18N.he,{'set.k.backupHour':'שעת הגיבוי','set.k.backupKeep':'מספר עותקי הגיבוי','set.k.backupMedia':'גיבוי הקבצים','set.k.backupWhen':'תדירות הגיבוי','set.k.delContent':'פרסומים של חשבון שנמחק','set.k.digestDay':'יום הסיכום השבועי','set.k.digestHour':'שעת הסיכום','set.k.drillShow':'הצגת התשובות בתרגול','set.k.gapsTo':'מי מקבל את רשימת החיפושים','set.k.idleH':'ניתוק אחרי חוסר פעילות','set.k.mailCap':'מיילים מיידיים ביום','set.k.mailDef':'ברירת המחדל למיילים','set.k.mailOn':'אילו מיילים לשלוח','set.k.mfa':'אימות דו-שלבי','set.k.rateLevel':'הגבלת בקשות','set.k.rememberD':'משך "להישאר מחובר"','set.k.selfDelete':'מחיקת חשבון לבד','set.k.vidMaxMb':'גודל מרבי לסרטון','set.k.vidMaxMin':'אורך מרבי לסרטון','set.k.vidQ':'איכות הסרטונים','set.k.ytOn':'סרטונים מ-YouTube','fix.ytOff':'סרטונים מ-YouTube כבויים בארגון.'});
Object.assign(I18N.en,{'set.k.backupHour':'backup hour','set.k.backupKeep':'backup copies','set.k.backupMedia':'backing up files','set.k.backupWhen':'backup frequency','set.k.delContent':'posts of a deleted account','set.k.digestDay':'weekly summary day','set.k.digestHour':'summary hour','set.k.drillShow':'showing answers in practice','set.k.gapsTo':'who gets the list of searches','set.k.idleH':'sign out after no activity','set.k.mailCap':'instant emails per day','set.k.mailDef':'default for emails','set.k.mailOn':'which emails to send','set.k.mfa':'two-step sign-in','set.k.rateLevel':'request limits','set.k.rememberD':'"stay signed in" length','set.k.selfDelete':'deleting one\'s own account','set.k.vidMaxMb':'largest video','set.k.vidMaxMin':'longest video','set.k.vidQ':'video quality','set.k.ytOn':'YouTube videos','fix.ytOff':'YouTube videos are off in the organization.'});
function fixDenied(x){return String(x||'').split(/,\s*/).filter(Boolean).map(c=>{
 if(c==='org:pwMin')return t('srv.pwMin8');if(c==='org:mfaNoMail')return t('srv.mfaNoMail');if(c==='yt:off')return t('fix.ytOff');
 const m=/^org:([A-Za-z0-9]+)$/.exec(c);if(m){const k='set.k.'+m[1];return t(k)!==k?t(k):m[1]}return c}).join(' ')}
if(typeof r9LogText==='function'){const _lt=r9LogText;r9LogText=function(e){if(e&&e.key==='ev.denied')return t('ev.denied',{x:fixDenied((e.vars||{}).x)});return _lt(e)}}
/* the practice builder: Cancel asks like leaving the page does, and a saved set leaves nothing "unsaved" behind */
/* answers typed while practicing are not unsaved work: only the builder asks before leaving */
document.addEventListener('input',e=>{const x=e.target;if(x&&x.id&&/^dt_/.test(x.id)&&typeof DIRTY!=='undefined')DIRTY.page=false},true);
if(typeof drillClose==='function'&&typeof guardPage==='function'){const _dcl=drillClose;const _dcg=guardPage(_dcl);drillClose=function(){if(R10.db)return _dcg.apply(this,arguments);DIRTY.page=false;return _dcl.apply(this,arguments)};
 const _ds=drillSave;drillSave=async function(){const r=await _ds.apply(this,arguments);if(!R10.db)DIRTY.page=false;return r}}
/* remember the page color of the chosen look, for the first paint of the next load */
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{const th=document.querySelector('#root>.th');
 if(th){const c=getComputedStyle(th).getPropertyValue('--bg').trim();if(/^#[0-9a-fA-F]{3,8}$/.test(c)){document.documentElement.style.setProperty('--paint',c);if(localStorage.getItem('inf-paint')!==c)localStorage.setItem('inf-paint',c)}}}catch(e){}return r}})(render);
/* writing a post: every box says what goes in it ("The file" twice, "The issue" over an empty box) */
Object.assign(I18N.he,{'r10.s.body.issue':'מה קרה ומה כבר ניסית','r10.s.body.file':'תיאור הקובץ','nf.file':'העלאת הקובץ',
 'nf.openH':'תקלה פתוחה מסומנת כ"עוד לא נפתרה", ואחרים יכולים להציע פתרון בתגובות. כשמוצאים פתרון, מסמנים שהיא נפתרה.'});
Object.assign(I18N.en,{'r10.s.body.issue':'What happened and what you already tried','r10.s.body.file':'About the file','nf.file':'Upload the file',
 'nf.openH':'An open issue is marked “Not fixed yet”, and others can suggest a fix in the comments. Once there is a fix, mark it fixed.'});
/* switching between the organization and the public account reloads the page, so the message is shown after the load, long enough to read */
Object.assign(I18N.he,{'fix.nowPub':'עברת לחשבון הציבורי. כאן רואים את הרשת הציבורית, בלי התוכן של הארגון.','fix.nowOrg':'עברת לחשבון הארגוני. כאן רואים את התוכן של הארגון.'});
Object.assign(I18N.en,{'fix.nowPub':'You are now in your public account. You see the public network here, without the organization content.','fix.nowOrg':'You are now in your organization account. You see the organization content here.'});
if(typeof r9Switch==='function'){const _sw=r9Switch;r9Switch=function(id){const to=userById(id);try{sessionStorage.setItem('inf-switched',to&&!(to.units||[]).length?'pub':'org')}catch(e){}return _sw.apply(this,arguments)}}
setTimeout(()=>{try{const k=sessionStorage.getItem('inf-switched');if(!k||!S.me)return;sessionStorage.removeItem('inf-switched');toast(t(k==='pub'?'fix.nowPub':'fix.nowOrg'),-1000)}catch(e){}},150);
/* ================= names: one language is enough ================= */
Object.assign(I18N.he,{'fix.orgName1':'כותבים את שם הארגון בעברית, באנגלית או בשתיהן.','qrw.logoName':'שם החברה (לא חובה)','qrw.logoNameP':'אם לא כותבים, השם נלקח משם הקובץ','fix.useOrg':'שם הארגון:'});
Object.assign(I18N.en,{'fix.orgName1':'Write the organization name in Hebrew, in English, or in both.','qrw.logoName':'Company name (optional)','qrw.logoNameP':'Left empty, the name comes from the file name','fix.useOrg':'Organization name:'});
/* a logo without a name takes it from the file name: "acme-logo_final.png" -> "acme" */
function fixNameFromFile(f){let n=String(f&&f.name||'').replace(/\.[a-z0-9]{2,5}$/i,'').replace(/[_\-.]+/g,' ').replace(/\b(logo|final|copy|new|v\d+)\b/gi,'').replace(/\s+/g,' ').trim();return n.slice(0,60)||'Logo'}
if(typeof qwUpload==='function'){const _qu=qwUpload;qwUpload=function(inp){const f=inp.files&&inp.files[0];if(f&&!String(QW.name||'').trim())QW.name=fixNameFromFile(f);return _qu.apply(this,arguments)}}
/* the organization's own name, in either language, one tap away */
if(typeof qrWizard==='function'){const _qw=qrWizard;qrWizard=function(){const h=_qw();const n=(D.org&&D.org.name)||{};const names=[...new Set([n.he,n.en].map(x=>String(x||'').trim()).filter(Boolean))];
 if(!names.length)return h;const chips=`<div class="fixchips"><span class="small muted">${t('fix.useOrg')}</span>${names.map(x=>`<button type="button" class="chip" dir="auto" onclick="QW.name=${esc(JSON.stringify(x))};qwRender('qwN')">${esc(x)}</button>`).join('')}</div>`;
 return h.replace(/(<input id="qwN"[^>]*>)/,'$1'+chips)}}
(function(){const s=document.createElement('style');s.textContent=`.fixchips{display:flex;flex-wrap:wrap;gap:6px;align-items:center;margin:6px 0 4px}.fixchips .chip{padding:4px 10px;border-radius:999px;border:1px solid var(--line);background:var(--soft);font-size:13px;color:var(--text)}`;document.head.appendChild(s)})();
/* ================= who knows best: from the server (app/knows.py), with the reasons ================= */
Object.assign(I18N.he,{'kn.why':'למה: {x}','kn.guides':'{n} מדריכים','kn.fixes':'{n} תקלות שפתר','kn.accepted':'{n} תשובות שעבדו','kn.answers':'{n} תשובות','kn.comments':'{n} תגובות','kn.votes':'הצבעות','kn.saves':'שמירות','kn.drills':'תרגולים שעבר'});
Object.assign(I18N.en,{'kn.why':'Why: {x}','kn.guides':'{n} guides','kn.fixes':'{n} issues fixed','kn.accepted':'{n} answers that worked','kn.answers':'{n} answers','kn.comments':'{n} comments','kn.votes':'votes','kn.saves':'saves','kn.drills':'practice passed'});
const KN={data:null,v:null,busy:0,t:0};
function knLoad(){if(KN.busy||!S.me||!(typeof SRV!=='undefined'&&SRV.api)||(KN.v===SRV.v&&KN.data)||Date.now()-KN.t<60000&&KN.data)return;const u=me();if(!u||!(u.units||[]).length)return;
 KN.busy=1;KN.t=Date.now();const v=SRV.v;SRV.api('/api/knows').then(r=>r.ok?r.json():null).then(j=>{KN.busy=0;if(!j)return;const first=!KN.data;KN.data=j;KN.v=v;if(first)render()}).catch(()=>{KN.busy=0})}
function knWhy(why){return Object.entries(why||{}).filter(([k])=>!['votes','saves'].includes(k)).map(([k,n])=>t('kn.'+k,{n:Math.round(n)||1})).join(', ')}
if(typeof experts==='function'){const _ex=experts;experts=function(){knLoad();if(!KN.data)return _ex();const out=[];
 Object.entries(KN.data.topics||{}).forEach(([tg,list])=>{if(tg.startsWith('cat:'))return;const x=(list||[]).find(e=>{try{return privOf(e.who).experts!==false}catch(er){return true}});
  if(x)out.push({tg,who:x.who,score:x.s,why:x.why})});return out.sort((a,b)=>b.score-a.score)}}
/* ================= open pages: the newest one wins =================
   Two pages were open on other devices, and a third could not get in at all. Now opening a page, or
   "Continue here", takes the place of the page seen least recently; that page shows why it stopped. */
Object.assign(I18N.he,{'r10.tabsT':'המערכת נפתחה במקום אחר','r10.tabs1T':'המערכת נפתחה במקום אחר','r10.tabsP':'אפשר לעבוד בעד {n} לשוניות בבת אחת, בכל המכשירים יחד. המערכת נפתחה עכשיו בלשונית או במכשיר אחר, ולכן הלשונית הזאת נעצרה.','r10.tabs1P':'אפשר לעבוד בלשונית אחת בכל פעם, בכל המכשירים יחד. המערכת נפתחה עכשיו במקום אחר, ולכן הלשונית הזאת נעצרה.','r10.tabsRetry':'להמשיך כאן'});
Object.assign(I18N.en,{'r10.tabsT':'The system was opened elsewhere','r10.tabs1T':'The system was opened elsewhere','r10.tabsP':'You can work in up to {n} tabs at once, across all your devices. The system was just opened in another tab or device, so this tab stopped.','r10.tabs1P':'You can work in one tab at a time, across all your devices. The system was just opened elsewhere, so this tab stopped.','r10.tabsRetry':'Continue here'});
r10TabPost=async function(close,open){const body=JSON.stringify({id:R10.tid,close:close?1:0,open:open?1:0});
 const ac=typeof AbortController!=='undefined'?new AbortController():null;const timer=setTimeout(()=>ac&&ac.abort(),4000);
 try{const r=await fetch('/api/tab',{method:'POST',credentials:'same-origin',headers:{'Content-Type':'application/json','x-kohai':'1'},body,signal:ac?ac.signal:undefined});
  const j=await r.json().catch(()=>({}));return {status:r.status,j}}catch(e){return {status:0,j:{}}}finally{clearTimeout(timer)}};
r10TabCheck=async function(){const r=await r10TabPost(false,true);if(r.status===409){R10.tab='blocked';R10.tabMax=r.j.max||2}else R10.tab='ok';render()};
/* the screen of a stopped page wears the person's look: it was black text on a black page */
r10TabScreen=function(){const root=$('root');if(!root)return;let cls='th material light';
 try{const l=lookOf();const dark=l.mode==='dark'||(l.mode!=='light'&&window.matchMedia&&matchMedia('(prefers-color-scheme: dark)').matches);cls=`th ${l.theme||'material'} ${dark?'dark':'light'}`}catch(e){}
 if(R10.tab!=='blocked'){root.innerHTML=`<div class="${cls}"><div class="r10tabs"><p class="muted">${t('r10.tabsWait')}</p></div></div>`;return}
 const n=R10.tabMax||2;
 root.innerHTML=`<div class="${cls}" style="min-height:100vh;background:var(--bg)"><div class="r10tabs"><div class="panel glass">${ms('devices',1)}<h2>${n===1?t('r10.tabs1T'):t('r10.tabsT',{n})}</h2><p>${n===1?t('r10.tabs1P'):t('r10.tabsP',{n})}</p>
  <div class="r10tabs-b"><button class="btn" onclick="R10.tab=null;render();r10TabCheck()">${ms('login')}${t('r10.tabsRetry')}</button><button class="btn line" onclick="logout()">${ms('logout')}${t('r10.tabsOut')}</button></div></div></div></div>`};
/* ================= a picture can belong to a step, like a video (pictures had no such choice) ================= */
PICS.stp=PICS.stp||{np:{},ed:{}};
function fixPicStep(w,i,v){PICS.stp[w]=PICS.stp[w]||{};if(v==='')delete PICS.stp[w][i];else PICS.stp[w][i]=+v}
if(typeof picsBox==='function'){const _pb=picsBox;picsBox=function(w){let h=_pb(w);if(!(w==='np'||w==='ed'))return h;let steps=[];try{steps=mIsGuide(w)?mSteps(w):[]}catch(e){}
 if(!steps.length)return h;const cur=PICS.stp[w]||{};
 return h.replace(/(<button type="button" class="picrm" onclick="picRm\('(?:np|ed)',(\d+)\)")/g,(m,b,i)=>`<select class="picstep" aria-label="${t('vid.all')}" onchange="fixPicStep('${w}',${i},this.value)"><option value="">${t('vid.all')}</option>${steps.map((s,k)=>`<option value="${k}" ${cur[i]===k?'selected':''}>${esc(t('vid.stepT',{n:k+1,t:s.title||''}).slice(0,40))}</option>`).join('')}</select>`+b)}}
/* removing a picture moves the choices of the ones after it */
if(typeof picRm==='function'){const _pr=picRm;picRm=function(w,i){const c=PICS.stp[w]||{};const n={};Object.entries(c).forEach(([k,v])=>{k=+k;if(k<i)n[k]=v;else if(k>i)n[k-1]=v});PICS.stp[w]=n;return _pr(w,i)}}
/* on publish and on save, a picture chosen for a step goes to that step's pictures (up to 4 a step) */
function fixMovePics(w,store){const c=PICS.stp[w]||{};const keep=[];(PICS[w]||[]).forEach((src,i)=>{const st=c[i];
 if(Number.isInteger(st)){const a=store[st]=store[st]||[];if(a.length<4){a.push(src);return}}keep.push(src)});PICS[w]=keep;PICS.stp[w]={}}
if(typeof publish==='function'){const _pu=publish;publish=function(){if(NP.type==='guide'&&Object.keys(PICS.stp.np||{}).length){NP.simg=NP.simg||{};fixMovePics('np',NP.simg)}return _pu.apply(this,arguments)}}
if(typeof saveEdit==='function'){const _se=saveEdit;saveEdit=function(p){if(p&&p.type==='guide'&&Object.keys(PICS.stp.ed||{}).length&&typeof ED!=='undefined'){ED.simg=ED.simg||{};fixMovePics('ed',ED.simg)}return _se.apply(this,arguments)}}
(function(){const s=document.createElement('style');s.textContent=`.picthumb{position:relative}.picstep{position:absolute;inset-inline:4px;bottom:4px;width:calc(100% - 8px)!important;font-size:11.5px!important;padding:3px 6px!important;border-radius:8px!important;background:rgba(0,0,0,.6)!important;color:#fff!important;border:0!important}`;document.head.appendChild(s)})();
/* ================= About: Vesta Core Labs, told plainly (more story, nothing defensive,
   no grid of identical cards, the text lined up with the logo, no link said twice) ================= */
/* rewritten (a bigger logo, more about the lab, the whole part designed again, and the lab is
   not an infrastructure lab: it joins fields that do not usually meet) */
/* a line break where the subject changes, not a paragraph */
Object.assign(I18N.he,{'vcl.h':'מי עומד מאחורי Kohai',
 'vcl.p1':'המעבדה Vesta Core Labs נוסדה בפברואר 2026 ופועלת באופן עצמאי. היא עוסקת בתכנון, בהקמה ובתיעוד של מערכות: סביבות וירטואליזציה, רשתות תקשורת, אבטחת מידע, בית חכם, תוכנה ומכשירים שחלקיהם מודפסים בתלת-ממד.<br>חלק מהעבודה משמש במעבדה עצמה ללימוד ולניסוי, וחלק ממנה מתפרסם כפרויקטים בקוד פתוח.','vcl.p2':'פרויקט שמתפרסם עובר קודם שימוש ובדיקה במעבדה, על ציוד אמיתי. הפרסום כולל התקנה בפקודה אחת, תיעוד ובדיקות אוטומטיות שמורצות לפני כל גרסה.','vcl.p3':'הפרויקטים מתפרסמים ב-GitHub.<br>הפרויקט Armonico מופץ ברישיון MIT, המתיר כל שימוש, לרבות שימוש מסחרי.<br>הפרויקט Kohai מופץ ברישיון AGPL-3.0, המחייב את מי שמשנה את הקוד ומפעיל אותו עבור אחרים למסור להם את קוד המקור של הגרסה שלו.',
 'vcl.projects':'פרויקטים','vcl.arm':'מקלדת MIDI רגילה שהופכת לחלק מהבית: שעון מעורר שמנגן עד שלוחצים על הקליד, מנגינה קצרה שמפעילה אוטומציה, ושיעורים שמלמדים שיר בחלקים קטנים. יש לה גם מכשיר משלה, Armonico Pi.',
 'vcl.koh':'הידע של הצוות במקום אחד: מדריכים עם תמונות, חפיפה לעובד חדש לפי הזמנים של הארגון, ותרגול. רץ על השרת של הארגון.',
 'vcl.more':'עוד פרויקטים באתר GitHub.','vcl.issues':'דיווח על תקלה','vcl.all':'כל הפרויקטים'});
Object.assign(I18N.en,{'vcl.h':'Who\'s behind Kohai',
 'vcl.p1':'Vesta Core Labs was founded in February 2026 and operates independently. The lab designs, deploys and documents systems: virtualization environments, networks, information security, the smart home, software, and devices with 3D-printed parts.<br>Some of this work stays in the lab for learning and experimentation, and some of it is published as open source projects.','vcl.p2':'A project is used and tested in the lab, on real equipment, before it is published. Each release includes a one-command install, documentation, and automated tests that run before every version.','vcl.p3':'The projects are published on GitHub.<br>Armonico is distributed under the MIT license, which permits any use, including commercial use.<br>Kohai is distributed under AGPL-3.0, which requires anyone who modifies the code and runs it for others to provide them with the source of their version.',
 'vcl.projects':'Projects','vcl.arm':'An ordinary MIDI keyboard that becomes part of the home: an alarm that keeps playing until you press the key, a short tune that runs an automation, and lessons that teach a song a few parts at a time. It has a device of its own too, Armonico Pi.',
 'vcl.koh':'A team\'s knowledge in one place: guides with photos, onboarding on the organization\'s own schedule, and practice. Runs on the organization\'s own server.',
 'vcl.more':'More projects on GitHub.','vcl.issues':'Report a problem','vcl.all':'All projects'});
siteAbout=(function(prev){return function(){const h=prev();const b=h.indexOf('class="ab-btns"');if(b<0)return h;const s=h.lastIndexOf('<section',b);const e=h.indexOf('</section>',b);if(s<0||e<0)return h;
 const old=h.slice(s,e);const logo=(old.match(/<div class="plate ab-plate">[\s\S]*?<\/div>/)||[''])[0];
 const facts=(old.match(/<dl[\s\S]*?<\/dl>/)||[''])[0].replace(/<dt>[^<]*<\/dt><dd>(?:(?!<\/dd>)[\s\S])*?github\.com(?:(?!<\/dd>)[\s\S])*?<\/dd>/,'').replace(/<dt>[^<]*<\/dt><dd><bdi>Vesta Core Labs<\/bdi><\/dd>/,'').replace(/<bdi>עברית, English<\/bdi>/,S.L==='he'?'<bdi dir="rtl">עברית, English</bdi>':'<bdi dir="ltr">English, Hebrew</bdi>');
 const proj=(icon,name,txt,url)=>`<a class="vclp" href="${url}" target="_blank" rel="noopener"><span class="vclpi">${icon}</span><span class="vclpt"><b dir="ltr">${name}</b><span>${txt}</span></span>${ms(S.L==='he'?'arrow_back':'arrow_forward')}</a>`;
 const sec=`<section class="panel glass vclsec" style="margin-top:14px">
  <div class="vclmain"><h2 class="abh">${t('vcl.h')}</h2><p>${t('vcl.p1')}</p><p>${t('vcl.p2')}</p><p>${t('vcl.p3')}</p>
   <h3 class="vclph">${t('vcl.projects')}</h3>
   <div class="vclproj">${proj(`<img src="/brand/armonico-icon${document.querySelector('.th.dark')||document.documentElement.classList.contains('dark')?'-dark':''}.svg" alt="">`,'Armonico',t('vcl.arm'),'https://github.com/vestacorelabs/armonico')}${proj(`<img src="${APPICON}" alt="">`,'Kohai',t('vcl.koh'),'https://github.com/vestacorelabs/kohai')}</div>
   <div class="vclfacts">${facts}</div>
   <div class="ab-btns"><a class="btn" href="https://github.com/vestacorelabs/kohai" target="_blank" rel="noopener">${ms('code')}<span>${t('ct.code')}</span></a><a class="btn line" href="https://github.com/vestacorelabs/kohai/issues" target="_blank" rel="noopener">${ms('bug_report')}${t('vcl.issues')}</a><a class="btn line" href="https://github.com/vestacorelabs" target="_blank" rel="noopener">${ms('apps')}${t('vcl.all')}</a></div>
   <div class="vclfoot">${logo}</div></div></section>`;
 return h.slice(0,s)+sec+h.slice(e)}})(siteAbout);
(function(){const s=document.createElement('style');s.textContent=`
html body .vclsec{display:block;padding:26px 28px!important;overflow:hidden}.vclfoot{display:flex;justify-content:center;margin-top:20px;padding-top:18px;border-top:1px solid var(--line)}.vclfoot .ab-plate{margin:0;padding:0;background:none;border:0;box-shadow:none}.vclfoot .ab-plate img{width:220px;max-width:70%;height:auto;object-fit:contain}
html body .vclside{align-self:start;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;gap:14px;padding:22px 16px;border-radius:calc(var(--r) - 4px);background:color-mix(in srgb,var(--primary) 9%,transparent);border:1px solid color-mix(in srgb,var(--primary) 22%,transparent)}
html body .vcllogo .ab-plate{margin:0;padding:0;background:none;border:0;box-shadow:none}
html body .vcllogo .ab-plate img{height:auto;width:100%;max-width:260px;max-height:110px;object-fit:contain}
html body .vcllead{margin:0;font-size:15.5px;line-height:1.6;font-weight:600;max-width:24ch}
html body .vclmain .abh{margin:0 0 10px}
html body .vclmain>p{line-height:1.8;margin:0 0 12px;max-width:74ch}
html body .vclpr{display:flex;flex-direction:column;gap:10px;margin:4px 0 6px;max-width:74ch}html body .vclpr>div{display:grid;grid-template-columns:24px minmax(0,1fr);gap:10px;align-items:start}html body .vclpr .ms{color:var(--primary);font-size:22px}html body .vclpr span{line-height:1.7}html body .vclpr b{display:block;font-size:15px}
html body .vclph{font-size:13.5px;font-weight:700;margin:18px 0 8px;color:var(--muted);letter-spacing:.2px}
html body .vclproj{display:flex;flex-direction:column;gap:0;margin:0 0 6px;border-top:1px solid var(--line)}
html body .vclp{display:grid;grid-template-columns:44px minmax(0,1fr) 24px;gap:14px;align-items:center;padding:12px 4px;border-bottom:1px solid var(--line);color:var(--text);text-decoration:none}
html body .vclp:hover{background:color-mix(in srgb,var(--primary) 6%,transparent)}
html body .vclp>.ms{color:var(--muted)}
html body .vclpi{width:44px;height:44px;border-radius:12px;display:grid;place-items:center;background:color-mix(in srgb,var(--primary) 12%,transparent);color:var(--primary)}
html body .vclpi .ms{font-size:24px}html body .vclpi img{width:30px;height:30px;border-radius:8px}
html body .vclpt{display:flex;flex-direction:column;gap:2px}html body .vclpt b{font-size:15.5px;text-align:start}html body .vclpt span{font-size:13.5px;line-height:1.6;color:var(--muted)}
html body .vclmore{font-size:13.5px;color:var(--muted);margin:8px 0 14px}
html body .vclfacts dl{display:grid;grid-template-columns:auto minmax(0,1fr);gap:4px 14px;font-size:13px;margin:0 0 14px;max-width:74ch}html body .vclfacts dt{color:var(--muted)}html body .vclfacts dd{margin:0}
@media (max-width:860px){html body .vclsec{grid-template-columns:1fr;padding:18px!important;gap:16px}html body .vclside{padding:18px}}
.lk-about{height:150px}
`;document.head.appendChild(s)})();
/* the practice builder: an item's title sat on the card's edge (a fieldset legend). Now it is a heading inside the card */
(function(){const s=document.createElement('style');s.textContent=`
.r10dbi{position:relative;padding-top:14px!important}
.r10dbi>legend{float:inline-start;width:100%;display:flex;align-items:center;gap:8px;padding:0 0 10px;margin:0 0 12px;font-size:15px;font-weight:600;border-bottom:1px solid var(--line);color:var(--text)}
.r10dbi>legend .ms{color:var(--primary);font-size:20px}
.r10dbi>legend+*{clear:both}
`;document.head.appendChild(s)})();
/* ================= any team, not only technicians  ================= */
Object.assign(I18N.he,{'about.lead':'מערכת בקוד פתוח שמרכזת את הידע של צוות, בכל תחום: מדריכים עם תמונות וסרטונים, תקלות שנפתרו, שאלות ותשובות, תרגול, וחפיפה לעובד חדש לפי הזמנים של הארגון. היא רצה על השרת של הארגון, באתר ובאפליקציה, בעברית ובאנגלית, ומי שלמד משהו כותב אותו בשביל מי שמגיע אחריו.',
 'ab.p3':'ברשת הציבורית אנשי מקצוע מארגונים שונים מחליפים ידע לפי תחום, מחשבון ציבורי נפרד.',
 'about.b1':'במרחב של הארגון רואים רק עובדי הארגון, ומה שכל אחד רואה תלוי ביחידה שלו. הרשת הציבורית פתוחה לאנשי מקצוע מכל מקום ומסודרת לפי תחומים. פרסום לא עובר ממרחב אחד לשני.',
 'tour.1p':'כאן אנשי מקצוע מארגונים שונים משתפים ידע, לפי תחומים. קוראים, שואלים ומפרסמים מהחשבון הציבורי שלך.',
 'pub.sub':'ידע מאנשי מקצוע בארגונים אחרים, לפי תחום.','onb.mentorH':'בדרך כלל עובד ותיק מאותה יחידה.','pv.anonName':'חבר צוות',
 'stg.tplH':'ממלאת שלבים ופריטים לדוגמה (צוות שטח), ואפשר לשנות הכל. מחליפה את מה שכבר כתוב כאן.'});
Object.assign(I18N.en,{'about.lead':'Open source software that keeps a team\'s knowledge in one place, in any field: guides with photos and videos, solved issues, questions and answers, practice, and onboarding on the organization\'s own schedule. It runs on the organization\'s own server, on the web and in the app, in Hebrew and English, and whoever learned something writes it for whoever comes next.',
 'ab.p3':'In the public network, people from different organizations share knowledge by field, from a separate public account.',
 'about.b1':'The organization space is closed, and only its people see it, by unit and region. The public network is open to people anywhere, by field. A post never moves between them on its own.',
 'tour.1p':'A network for people from different organizations, by field. You read, ask and post from your public account.',
 'pub.sub':'Knowledge from people in other organizations, by field.','onb.mentorH':'Usually an experienced colleague from the same unit.','pv.anonName':'Team member',
 'stg.tplH':'Fills sample stages and items (a field team), and everything can be changed. It replaces what is written here.'});
/* rows of fields and categories: on a wide screen they wrap to a second line instead of being cut at the edge;
   on a phone they still scroll sideways, and the edge fades so it is clear there is more */
(function(){const s=document.createElement('style');s.textContent=`
@media (min-width:761px){.fields{flex-wrap:wrap!important;overflow:visible!important}}
@media (max-width:760px){.fields,.catrow{-webkit-mask-image:linear-gradient(to left,#000 88%,transparent);mask-image:linear-gradient(to left,#000 88%,transparent)}
 [dir=ltr] .fields,[dir=ltr] .catrow{-webkit-mask-image:linear-gradient(to right,#000 88%,transparent);mask-image:linear-gradient(to right,#000 88%,transparent)}}
`;document.head.appendChild(s)})();
/* the "saved N calls" badge on a card: never squeezed or cut at the end of the row */
(function(){const s=document.createElement('style');s.textContent=`.saved{white-space:nowrap;flex:none;line-height:1.4;max-width:100%}.post .foot,.hero .foot{flex-wrap:wrap;row-gap:6px;overflow:visible}`;document.head.appendChild(s)})();
(function(){const s=document.createElement('style');s.textContent=`.nothing .post .saved,.nothing .hero .saved{padding:3px 10px!important;border-radius:999px;gap:6px}`;document.head.appendChild(s)})();
/* the log names the person whose details changed, and what changed */
Object.assign(I18N.he,{'fixf.display':'שם','fixf.email':'מייל','fixf.phone':'טלפון','fixf.units':'יחידות','fixf.region':'אזור','fixf.job':'תפקיד','fixf.role':'תואר','fixf.blocked':'השבתה','fixf.mustChange':'סיסמה זמנית','fixf.username':'שם משתמש'});
Object.assign(I18N.en,{'fixf.display':'name','fixf.email':'email','fixf.phone':'phone','fixf.units':'units','fixf.region':'region','fixf.job':'job','fixf.role':'title','fixf.blocked':'disabled','fixf.mustChange':'temporary password','fixf.username':'username'});
if(typeof r9LogText==='function'){const _lt2=r9LogText;r9LogText=function(e){const h=_lt2(e);const v=(e&&e.vars)||{};if(!e||e.key!=='ev.change'||v.k!=='users'||!v.id)return h;
 const u=userById(v.id);const f=(v.f||[]).map(x=>I18N.en['fixf.'+x]?t('fixf.'+x):null).filter(Boolean);return h+(u?`: <bdi>${esc(u.display)}</bdi>`:'')+(f.length?` (${esc(f.join(', '))})`:'')}}
