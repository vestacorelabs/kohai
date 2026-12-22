/* ================= Privacy, the update check and signing out ================= */
/* ---------- the full privacy policy as a page of the system: a wizard in Settings fills a template that
   follows the Privacy Protection Law and amendment 13 (app/privpage.py says which sections), the page is
   /privacy-policy, and the "full privacy policy" link points to it when it is published and no other link is set. */
Object.assign(I18N.he,{
 'pp.t':'מדיניות פרטיות מלאה','pp.h':'עמוד מדיניות פרטיות שנבנה מתבנית לפי חוק הגנת הפרטיות ותיקון 13. ממלאים כמה פרטים, והמערכת מפרסמת אותו בכתובת ‎/privacy-policy.',
 'pp.on':'מפורסמת','pp.off':'עוד לא פורסמה','pp.open':'אשף מדיניות הפרטיות','pp.view':'פתיחת העמוד',
 'pp.step':'שלב {a} מתוך {b}','pp.next':'הבא','pp.back':'הקודם','pp.pub':'שמירה ופרסום','pp.unpub':'הסרת הפרסום',
 'pp.s1':'מי אחראי','pp.s1h':'השם, איש הקשר והמייל לפניות נלקחים מהשדות של "פרטיות ופניות". כאן מוסיפים מה שעוד חסר בעמוד.',
 'pp.addr':'כתובת הארגון','pp.dpoName':'הממונה על הגנת הפרטיות','pp.dpoNameH':'אם הארגון מינה ממונה. ריק: לא יופיע.','pp.dpoMail':'מייל הממונה',
 'pp.s2':'איזה מידע נשמר ולמה','pp.s2h':'מסמנים מה באמת נשמר אצלכם. בלי סימון: כל הרשימה.','pp.data':'המידע','pp.purp':'המטרות','pp.otherD':'מידע נוסף','pp.otherP':'מטרה נוספת',
 'pp.s3':'למי המידע מועבר וכמה זמן נשמר','pp.share':'גורמים שמטפלים במידע בשם הארגון','pp.shareH':'בלי סימון: העמוד יכתוב שהמידע לא מועבר החוצה.','pp.otherS':'גורם נוסף',
 'pp.abroad':'העברה אל מחוץ לישראל','pp.abroadH':'למשל אם השרת או שרת המייל בחו"ל. ריק: לא יופיע.','pp.keep':'כמה זמן המידע נשמר','pp.keepH':'ריק: הנוסח הרגיל, עם תקופת יומן הפעולות מההגדרות.',
 'pp.s4':'בדיקה ופרסום','pp.s4h':'העמוד מוכן. הוא תבנית ולא ייעוץ משפטי, ולכן כדאי שמי שאחראי על הפרטיות בארגון יעבור עליו לפני הפרסום.',
 'pp.saved':'מדיניות הפרטיות פורסמה','pp.removed':'הפרסום הוסר','pp.linkSet':'הקישור למדיניות המלאה מצביע עכשיו לעמוד הזה.'});
Object.assign(I18N.en,{
 'pp.t':'Full privacy policy','pp.h':'A privacy policy page built from a template that follows the Privacy Protection Law and amendment 13. Fill in a few details and the system publishes it at /privacy-policy.',
 'pp.on':'Published','pp.off':'Not published yet','pp.open':'Privacy policy wizard','pp.view':'Open the page',
 'pp.step':'Step {a} of {b}','pp.next':'Next','pp.back':'Back','pp.pub':'Save and publish','pp.unpub':'Unpublish',
 'pp.s1':'Who is responsible','pp.s1h':'The name, contact and email for requests come from the "Privacy and requests" fields. Add here what the page still needs.',
 'pp.addr':'Organization address','pp.dpoName':'Privacy protection officer','pp.dpoNameH':'If the organization appointed one. Empty: not shown.','pp.dpoMail':'Officer’s email',
 'pp.s2':'What data is kept and why','pp.s2h':'Tick what you really keep. Nothing ticked: the whole list.','pp.data':'The data','pp.purp':'The purposes','pp.otherD':'Other data','pp.otherP':'Another purpose',
 'pp.s3':'Who gets the data and how long it is kept','pp.share':'Those who handle the data on the organization’s behalf','pp.shareH':'Nothing ticked: the page says the data is not passed outside.','pp.otherS':'Someone else',
 'pp.abroad':'Transfer outside Israel','pp.abroadH':'For example if the server or the mail server is abroad. Empty: not shown.','pp.keep':'How long the data is kept','pp.keepH':'Empty: the usual wording, with the log period from Settings.',
 'pp.s4':'Check and publish','pp.s4h':'The page is ready. It is a template, not legal advice, so the person responsible for privacy in the organization should read it before it is published.',
 'pp.saved':'The privacy policy is published','pp.removed':'Unpublished','pp.linkSet':'The full policy link now points to this page.'});
const PPW={step:1,cat:null,v:null};
function ppData(){return Object.assign({on:false,data:[],purposes:[],share:[]},(D.org&&D.org.privacyPolicy)||{})}
function ppCat(){if(PPW.cat)return Promise.resolve(PPW.cat);return fetch('/api/privacy-policy/catalog').then(r=>r.json()).then(j=>PPW.cat=j)}
function ppOpen(){ppCat().then(()=>{PPW.step=1;PPW.v=JSON.parse(JSON.stringify(ppData()));openModal(`${ms('policy')} ${t('pp.t')}`,ppBody,null);ppFoot()})}
function ppKeep(){const v=PPW.v,g=id=>{const e=$(id);return e?e.value.trim():null};
 const set=(k,id)=>{const x=g(id);if(x!==null)v[k]=x.slice(0,600)};
 set('addr','ppAddr');set('dpoName','ppDpoN');set('dpoMail','ppDpoM');set('dataOther','ppOD');set('purposeOther','ppOP');set('shareOther','ppOS');set('abroad','ppAb');set('keep','ppKeepT');
 ['data','purposes','share'].forEach(k=>{const box=document.querySelectorAll(`[data-pp="${k}"]`);if(box.length)v[k]=[...box].filter(x=>x.checked).map(x=>x.value)})}
function ppChecks(k,cat,sel){const i=S.L==='he'?0:1;return `<div class="ppchk">${Object.entries(cat).map(([id,l])=>`<label class="ppc"><input type="checkbox" data-pp="${k}" value="${id}" ${sel.includes(id)?'checked':''}><span>${esc(l[i])}</span></label>`).join('')}</div>`}
function ppBody(){const v=PPW.v,c=PPW.cat,f=(id,lbl,val,h,ta)=>`<label for="${id}">${t(lbl)}</label>${ta?`<textarea id="${id}" rows="2">${esc(val||'')}</textarea>`:`<input id="${id}" value="${esc(val||'')}">`}${h?`<small class="fhint">${t(h)}</small>`:''}`;
 let b=`<p class="small muted ppstep">${t('pp.step',{a:PPW.step,b:4})}</p>`;
 if(PPW.step===1)b+=`<h4>${t('pp.s1')}</h4><p class="small muted">${t('pp.s1h')}</p>${f('ppAddr','pp.addr',v.addr)}<div class="grid2"><div>${f('ppDpoN','pp.dpoName',v.dpoName,'pp.dpoNameH')}</div><div>${f('ppDpoM','pp.dpoMail',v.dpoMail)}</div></div>`;
 if(PPW.step===2)b+=`<h4>${t('pp.s2')}</h4><p class="small muted">${t('pp.s2h')}</p><b class="pplbl">${t('pp.data')}</b>${ppChecks('data',c.data,v.data)}${f('ppOD','pp.otherD',v.dataOther)}<b class="pplbl">${t('pp.purp')}</b>${ppChecks('purposes',c.purposes,v.purposes)}${f('ppOP','pp.otherP',v.purposeOther)}`;
 if(PPW.step===3)b+=`<h4>${t('pp.s3')}</h4><b class="pplbl">${t('pp.share')}</b><p class="small muted">${t('pp.shareH')}</p>${ppChecks('share',c.share,v.share)}${f('ppOS','pp.otherS',v.shareOther)}${f('ppAb','pp.abroad',v.abroad,'pp.abroadH',1)}${f('ppKeepT','pp.keep',v.keep,'pp.keepH',1)}`;
 if(PPW.step===4)b+=`<h4>${t('pp.s4')}</h4><p class="small muted">${t('pp.s4h')}</p>${v.on?`<p><a class="whoa" href="/privacy-policy" target="_blank" rel="noopener">${ms('open_in_new')} ${t('pp.view')}</a></p>`:''}`;
 return b}
function ppFoot(){const m=$('mBody');if(!m)return;const old=m.querySelector('.ppnav');if(old)old.remove();
 m.insertAdjacentHTML('beforeend',`<div class="ppnav">${PPW.step>1?`<button class="btn line" onclick="ppGo(-1)">${t('pp.back')}</button>`:'<span></span>'}
  ${PPW.step<4?`<button class="btn" onclick="ppGo(1)">${t('pp.next')}</button>`:`<span class="ppend">${PPW.v.on?`<button class="btn line" onclick="ppPub(false)">${t('pp.unpub')}</button>`:''}<button class="btn" onclick="ppPub(true)">${ms('publish')}${t('pp.pub')}</button></span>`}</div>`)}
function ppGo(d){ppKeep();PPW.step=Math.max(1,Math.min(4,PPW.step+d));renderModal();ppFoot();const b=$('mBody');if(b)b.scrollTop=0}
function ppPub(on){ppKeep();const v=PPW.v;v.on=!!on;v.updated=new Date().toLocaleDateString('he-IL');D.org.privacyPolicy=v;
 const url=location.origin+'/privacy-policy';let linked=false;
 if(on&&(!D.org.privacyUrl||D.org.privacyUrl===url)){D.org.privacyUrl=url;linked=true}
 if(!on&&D.org.privacyUrl===url)D.org.privacyUrl='';
 log('ev.orgSet',{x:t('pp.t')});save();closeModal();render();toast(on?t('pp.saved')+(linked?' '+t('pp.linkSet'):''):t('pp.removed'))}
/* the line in Settings, under "Privacy and requests" */
(function(){const prev=render;render=function(){prev();try{const pu=document.getElementById('pU');if(!pu||document.getElementById('ppRow'))return;
 const grid=pu.closest('.grid2');if(!grid)return;const on=ppData().on;
 grid.insertAdjacentHTML('afterend',`<div id="ppRow" class="pprow"><div><b>${t('pp.t')}</b> <span class="ppst ${on?'on':''}">${t(on?'pp.on':'pp.off')}</span><small class="fhint">${t('pp.h')}</small></div>
  <div class="ppbtns">${on?`<a class="btn sm line" href="/privacy-policy" target="_blank" rel="noopener">${ms('open_in_new')}${t('pp.view')}</a>`:''}<button class="btn sm" onclick="ppOpen()">${ms('policy')}${t('pp.open')}</button></div></div>`)}catch(e){console.error(e)}}})();
/* the notice's "full privacy policy" link falls back to the page when it is published */
if(typeof pvVal==='function'){const _pv27=pvVal;pvVal=function(k){const v=_pv27(k);if(k==='privacyUrl'&&!v&&ppData&&typeof D!=='undefined'&&D&&D.org&&ppData().on)return location.origin+'/privacy-policy';return v}}
(function(){const s=document.createElement('style');s.textContent=`
.pprow{display:flex;gap:12px;align-items:center;justify-content:space-between;flex-wrap:wrap;margin:14px 0 4px;padding:12px 14px;border:1px solid var(--line);border-radius:12px}
.pprow>div:first-child{flex:1 1 260px;min-width:0}.ppbtns{display:flex;gap:8px;flex-wrap:wrap}
.ppst{font-size:12px;color:var(--muted);margin-inline-start:6px}.ppst.on{color:var(--ok,#1a7f37);font-weight:600}
.ppchk{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(100%,240px),1fr));gap:2px 18px;margin:4px 0 10px}
#modal .ppc{display:flex!important;gap:10px;align-items:flex-start;font-weight:400;margin:0!important;padding:6px 0;line-height:1.45;cursor:pointer}#modal .ppc input{margin:3px 0 0!important;flex:none;width:18px!important;height:18px;min-height:0!important}
.pplbl{display:block;margin-top:14px}#modal:has(.ppnav) #mAct{display:none}.ppstep{margin:0 0 6px}
.ppnav{display:flex;justify-content:space-between;gap:8px;margin-top:16px;padding-top:12px;border-top:1px solid var(--line)}.ppend{display:flex;gap:8px;flex-wrap:wrap}
`;document.head.appendChild(s)})();
/* ---------- the automatic update check (off until a system administrator turns it on, so a
   new install makes no outbound connection by itself. A switch in "Updates and license"; "Check now" stays. */
Object.assign(I18N.he,{'r27.auto':'בדיקה אוטומטית של עדכונים','r27.autoH':'כשמופעל, השרת בודק פעם ב-6 שעות ב-GitHub אם יצאה גרסה חדשה. כשכבוי, השרת לא פונה החוצה, ואפשר לבדוק ידנית בכפתור "בדיקה עכשיו".','r27.autoFixed':'נקבע בהתקנה (KOHAI_STATUS_CHECK), ולא משתנה מכאן.'});
Object.assign(I18N.en,{'r27.auto':'Check for updates automatically','r27.autoH':'When on, the server checks GitHub every 6 hours for a new version. When off, the server makes no outbound connection, and "Check now" still works by hand.','r27.autoFixed':'Set at install (KOHAI_STATUS_CHECK); it cannot be changed here.'});
function r27Auto(on){licApi('/api/admin/license/auto',{on:!!on}).then(j=>{LIC.info=j;render();toast(t('common.saved'))})}
(function(){const prev=render;render=function(){prev();try{const s=document.getElementById('licSec');if(!s||document.getElementById('r27auto')||!LIC||!LIC.info||LIC.info.auto===undefined)return;
 const i=LIC.info;const h=`<div id="r27auto" style="margin-top:10px">${sw(i.auto,`r27Auto(this.checked)`,t('r27.auto'),t(i.autoFixed?'r27.autoFixed':'r27.autoH'))}</div>`;
 const h4=s.querySelector('h4');if(h4)h4.insertAdjacentHTML('afterend',h);else s.insertAdjacentHTML('afterbegin',h);
 if(i.autoFixed){const c=s.querySelector('#r27auto input');if(c)c.disabled=true}}catch(e){console.error(e)}}})();

/* ---------- the authenticator app.
   In Settings for everyone on a server: a QR code and the key, a code to confirm, and a code to
   turn it off. At sign-in the code from the app replaces the email code. A lost phone: a manager's temporary password
   removes it. */
Object.assign(I18N.he,{'totp.title':'אפליקציית אימות',
 'totp.about':'קוד בן 6 ספרות מאפליקציה בטלפון, כמו Google Authenticator או Microsoft Authenticator. הקוד מתחלף כל 30 שניות ועובד גם בלי אינטרנט. אחרי ההפעלה מזינים אותו בכל כניסה, במקום הקוד במייל.',
 'totp.lost':'אם הטלפון אובד, מנהל נותן סיסמה זמנית חדשה, וזה מסיר גם את האפליקציה.',
 'totp.start':'הפעלה','totp.open':'הוספה לאפליקציית האימות','totp.here':'אם אפליקציית האימות מותקנת בטלפון הזה, הכפתור מוסיף אליה את החשבון.','totp.scan':'סורקים את הקוד באפליקציית האימות.','totp.key':'אם אי אפשר לסרוק, מקלידים באפליקציה את המפתח:',
 'totp.enter':'אחר כך מזינים כאן את הקוד שהאפליקציה מציגה.','totp.code':'הקוד מהאפליקציה','totp.confirm':'אישור',
 'totp.done':'אפליקציית האימות הופעלה.','totp.onNow':'מופעלת. בכל כניסה מזינים את הקוד מהאפליקציה.','totp.stop':'כיבוי',
 'totp.stopP':'לכיבוי מזינים קוד נוכחי מהאפליקציה.','totp.stopped':'אפליקציית האימות כובתה.',
 'mfa.leadApp':'מזינים את הקוד בן 6 הספרות מאפליקציית האימות.','mfa.codeApp':'הקוד מהאפליקציה',
 'srv.mfaApp':'הקוד מגיע מאפליקציית האימות, לא במייל.',
 'ev.totpOn':'הופעלה אפליקציית אימות בחשבון','ev.totpOff':'כובתה אפליקציית האימות בחשבון'});
Object.assign(I18N.en,{'totp.title':'Authenticator app',
 'totp.about':'A 6-digit code from an app on your phone, such as Google Authenticator or Microsoft Authenticator. It changes every 30 seconds and works without internet. Once it is on, you enter it at every sign-in instead of the email code.',
 'totp.lost':'If the phone is lost, a manager gives a new temporary password, which also removes the app.',
 'totp.start':'Turn on','totp.open':'Add to the authenticator app','totp.here':'If an authenticator app is installed on this phone, the button adds the account to it.','totp.scan':'Scan the code with your authenticator app.','totp.key':'If you cannot scan it, type this key in the app:',
 'totp.enter':'Then enter the code the app shows.','totp.code':'The code from the app','totp.confirm':'Confirm',
 'totp.done':'The authenticator app is on.','totp.onNow':'On. At every sign-in, enter the code from the app.','totp.stop':'Turn off',
 'totp.stopP':'To turn it off, enter a current code from the app.','totp.stopped':'The authenticator app is off.',
 'mfa.leadApp':'Enter the 6-digit code from your authenticator app.','mfa.codeApp':'The code from the app',
 'srv.mfaApp':'The code comes from the authenticator app, not by email.',
 'ev.totpOn':'An authenticator app was turned on for the account','ev.totpOff':'The authenticator app was turned off for the account'});
const TOTP={on:null,busy:false,secret:'',uri:'',stop:false,err:''};
function totpLoad(){if(TOTP.busy)return;TOTP.busy=true;SRV.api('/api/me').then(r=>r.json()).then(j=>{TOTP.busy=false;if(j&&j.ok){TOTP.on=!!j.totp;render()}}).catch(()=>{TOTP.busy=false})}
function totpReset(){Object.assign(TOTP,{secret:'',uri:'',stop:false,err:''})}
async function totpBegin(){let j={};try{j=await SRV.api('/api/me/totp/begin',{method:'POST',body:'{}'}).then(r=>r.json())}catch(e){}
 if(j.ok){Object.assign(TOTP,{secret:j.secret,uri:j.uri,err:''});render();const c=$('totpC');if(c)c.focus()}else toast(t('srv.offline'))}
async function totpGo(){const code=(($('totpC')||{}).value||'').replace(/\D/g,'');if(code.length!==6){TOTP.err=t('srv.mfaBad');render();return}
 const was=TOTP.stop;let j={};try{j=await SRV.api(was?'/api/me/totp/off':'/api/me/totp/confirm',{method:'POST',body:JSON.stringify({code})}).then(r=>r.json())}catch(e){j={error:{key:'srv.offline'}}}
 if(j.ok){totpReset();TOTP.on=!was;render();toast(t(was?'totp.stopped':'totp.done'))}else{TOTP.err=t((j.error||{}).key||'srv.mfaBad');render();const c=$('totpC');if(c)c.focus()}}
function totpQr(text){let M;try{M=QR.encode(text,'M')}catch(e){return ''}const n=M.length,q=4,s=n+2*q;let d='';M.forEach((r,y)=>r.forEach((c,x)=>{if(c)d+=`M${x+q} ${y+q}h1v1h-1z`}));
 return `<svg viewBox="0 0 ${s} ${s}" width="180" height="180" shape-rendering="crispEdges" role="img" aria-label="QR" style="display:block;border-radius:8px"><rect width="${s}" height="${s}" fill="#fff"/><path d="${d}" fill="#000"/></svg>`}
function totpSection(){const head=`<h4>${ms('verified_user')}${t('totp.title')}</h4>`;
 const field=`<label for="totpC">${t('totp.code')}</label><input id="totpC" dir="ltr" inputmode="numeric" autocomplete="one-time-code" maxlength="6" style="max-width:220px" onkeydown="if(event.key==='Enter')totpGo()"><div class="err">${esc(TOTP.err||'')}</div>
  <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:8px"><button class="btn sm" onclick="totpGo()">${ms(TOTP.stop?'lock_open':'check')}${t(TOTP.stop?'totp.stop':'totp.confirm')}</button><button class="btn sm ghost" onclick="totpReset();render()">${t('common.cancel')}</button></div>`;
 let body;
 if(TOTP.on&&!TOTP.stop)body=`<p class="small">${t('totp.onNow')}</p><button class="btn sm line" onclick="TOTP.stop=true;TOTP.err='';render()">${ms('lock_open')}${t('totp.stop')}</button>`;
 else if(TOTP.stop)body=`<p class="small">${t('totp.stopP')}</p>${field}`;
 else if(TOTP.secret)body=`<p class="small">${t('totp.scan')}</p>${totpQr(TOTP.uri)}${typeof R15_PHONE!=='undefined'&&R15_PHONE?`<p style="margin:10px 0 0"><a class="btn sm line" href="${esc(TOTP.uri)}">${ms('open_in_new')}${t('totp.open')}</a></p><p class="small muted" style="margin:4px 0 0">${t('totp.here')}</p>`:''}<p class="small" style="margin-top:10px">${t('totp.key')}</p>
  <p dir="ltr" style="font-family:ui-monospace,Consolas,monospace;font-size:15px;letter-spacing:.5px;user-select:all;word-break:break-all;margin:4px 0 10px">${esc(TOTP.secret.match(/.{1,4}/g).join(' '))}</p><p class="small">${t('totp.enter')}</p>${field}`;
 else body=`<p class="small">${t('totp.about')}</p><p class="small muted">${t('totp.lost')}</p><button class="btn sm" onclick="totpBegin()">${ms('verified_user')}${t('totp.start')}</button>`;
 return `<section class="panel glass setsec" id="totpSec">${head}${body}</section>`}
(function(){const prev=render;render=function(){prev();try{
 if(typeof SRV==='undefined'||!me()||S.site!=='me'||S.post||S.metab!=='settings'){if(S.site!=='me')totpReset();return}
 if(TOTP.on===null){totpLoad();return}
 const old=$('totpSec');const html=totpSection();
 if(old){old.outerHTML=html;return}
 const anchor=$('mfaMine')||document.querySelector('.setgrid>section.setsec');if(anchor)anchor.insertAdjacentHTML('afterend',html)}catch(e){console.error(e)}}})();

/* ---------- the phone menu in groups, as in the app (Learning, Admin, Account, a small title over
   each one and a line between them; signing out sits in Account with About */
Object.assign(I18N.he,{'side.gLearn':'למידה','side.gMe':'החשבון'});
Object.assign(I18N.en,{'side.gLearn':'Learning','side.gMe':'Account'});
const R27_GROUPS={learn:'gLearn',overview:'admin',people:'admin',structure:'admin',emails:'admin',log:'admin',packs:'admin',settings:'admin',qr:'admin',about:'gMe'};
function r27Groups(h){let last='',first=true;
 h=h.replace(/<hr class="r20hr">/,'');
 return h.replace(/<button class="navb[^"]*" onclick="closeModal\(\);(?:go\('([\w-]+)'\)|logout\(\))"/g,(m,id)=>{const g=id?(R27_GROUPS[id]||(R27_MAIN.includes(id)?'main':last)||'gMe'):'gMe';
  if(g===last)return m;last=g;
  /* the main screens stay on top with no title, as in the side menu on a computer (scan: Home and Saved
     sat under "Account") */
  const head=g==='main'?(first?'':'<hr class="r20hr">'):`${first?'':'<hr class="r20hr">'}<div class="lbl r27lbl">${t('side.'+g)}</div>`;first=false;return head+m})}
const R27_MAIN=['home','saved','path','new'];
(function(){const prev=openDrawer;openDrawer=function(){prev();if(!M||!M.bodyFn||M.r27g)return;M.r27g=1;const f=M.bodyFn;M.bodyFn=()=>r27Groups(f());renderModal();
 const sh=document.querySelector('#modal .sheet');if(sh)sh.classList.add('drawer-sheet')}})();
(function(){const s=document.createElement('style');s.textContent=`.drawer .r27lbl{font-size:12px;font-weight:600;color:var(--muted);padding:8px 12px 2px;letter-spacing:.3px}
/* the menu taller than the screen scrolls inside itself */
html body #modal .sheet.drawer-sheet{overflow-y:auto!important;overscroll-behavior:contain;-webkit-overflow-scrolling:touch}
.drawer .r27lbl{padding-top:6px}
.drawer .r20hr{margin:6px}`;document.head.appendChild(s)})();

/* ---------- the public network's explanation in Settings:
   it comes after the public server's address it explains, closed, with its title as
   the line to open it */
(function(){const prev=render;render=function(){prev();try{const box=document.querySelector('.r22pn:not(.r27pn)');if(!box)return;
 const row=[...document.querySelectorAll('.setrow b')].find(b=>b.textContent.trim()===t('pn.urlT'));const after=row&&row.closest('.setrow');
 const b=box.querySelector('b');const d=document.createElement('details');d.className='r22pn r27pn';
 d.innerHTML=`<summary>${b?b.innerHTML:t('r22.pn.t')}</summary>`+[...box.querySelectorAll('p')].map(p=>p.outerHTML).join('');
 box.replaceWith(d);if(after)after.after(d)}catch(e){console.error(e)}}})();
(function(){const s=document.createElement('style');s.textContent=`.r27pn summary{cursor:pointer;font-weight:600;list-style-position:inside}.r27pn[open] summary{margin-bottom:6px}`;document.head.appendChild(s)})();

/* ---------- a step's warning in red, on the post as in the editor's preview */
(function(){const s=document.createElement('style');s.textContent=`html body .step .warnbox{background:rgba(192,57,43,.10)!important;color:#c0392b!important}
html body .dark .step .warnbox,html.dark body .step .warnbox{background:rgba(255,138,128,.12)!important;color:#ff8a80!important}`;document.head.appendChild(s)})();

/* ---------- an empty message box marked hidden showed as a grey bar:
   .warnbox sets display:flex, which beat the hidden attribute */
(function(){const s=document.createElement('style');s.textContent=`[hidden].warnbox,.warnbox[hidden],[hidden]{display:none!important}`;document.head.appendChild(s)})();

/* ---------- the top bar on a phone keeps its buttons on one line:
   the name gives way and ends with "…".
   An English name on a Hebrew page lost its beginning ("a Core Labs"): the name now takes its own
   direction, so it is cut at its end with "…" */
(function(){const s=document.createElement('style');s.textContent=`@media (max-width:640px){
html body header.topbar>.brand{flex:1 1 0;min-width:0;overflow:hidden}
html body header.topbar>.brand>div{min-width:0;overflow:hidden;display:block;flex:0 1 auto}
html body header.topbar>.brand>div>:is(b,small){display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
html body header.topbar>.brand>div>:is(b,small){unicode-bidi:plaintext;text-align:right}
html[dir=ltr] body header.topbar>.brand>div>:is(b,small){text-align:left}
html body header.topbar>:not(.brand):not(.search){flex:none}
html body header.topbar>.tb-act{display:flex;flex-wrap:nowrap}}`;document.head.appendChild(s)})();

/* ---------- unsaved changes and the phone's back button:
   the back button skipped the question that the page's own buttons ask. Once something is
   typed, one extra step goes into the history; the back button then takes that step, and the page asks first. */
(function(){let armed=false;
 document.addEventListener('input',()=>{if(armed||!(DIRTY.page||DIRTY.modal))return;armed=true;try{history.pushState({kdirty:1},'',location.href)}catch(e){}},true);
 addEventListener('popstate',e=>{if(!(DIRTY.page||DIRTY.modal)){armed=false;return}
  e.stopImmediatePropagation();armed=false;
  try{history.pushState({kdirty:1},'',location.href);armed=true}catch(x){}
  if(document.getElementById('leaveBox'))return;
  askLeave(()=>{if(DIRTY.modal&&M){DIRTY.modal=false;closeModal()}else{DIRTY.page=false;armed=false;history.go(-2)}})},true);
})();

/* ---------- signing a person out of every device, from their window */
Object.assign(I18N.he,{'so.btn':'ניתוק מכל המכשירים','so.btnH':'מנתק את {n} מהאתר ומהאפליקציה בכל המכשירים. הסיסמה לא משתנה.','so.q':'לנתק את {n} מכל המכשירים?',
 'so.p':'החיבורים באתר ובאפליקציה ייסגרו, ו"לא לבקש קוד במכשיר הזה" יתבטל. הסיסמה נשארת. בכניסה הבאה נכנסים שוב כרגיל.','so.done':'{n} נותק מכל המכשירים.','so.doneMe':'נותקת מכל המכשירים.',
 'so:denied':'אין לך הרשאה לנתק את החשבון הזה.','so:gone':'החשבון לא נמצא.','ev.signOutAll':'חשבון נותק מכל המכשירים: {x}'});
Object.assign(I18N.en,{'so.btn':'Sign out everywhere','so.btnH':'Signs {n} out of the site and the app on every device. The password stays.','so.q':'Sign {n} out of every device?',
 'so.p':'The sessions on the site and in the app end, and "do not ask for a code on this device" is cleared. The password stays. The next sign-in works as usual.','so.done':'{n} was signed out of every device.','so.doneMe':'You were signed out of every device.',
 'so:denied':'You may not sign this account out.','so:gone':'The account was not found.','ev.signOutAll':'An account was signed out of every device: {x}'});
function soAsk(id){const u=userById(id);if(!u)return;
 openModal(`${ms('devices_off')} ${esc(t('so.q',{n:u.display}))}`,()=>`<p>${t('so.p')}</p>`,()=>{
  SRV.api('/api/admin/users/'+encodeURIComponent(id)+'/signout',{method:'POST',body:'{}'}).then(r=>r.json()).then(j=>{
   if(!j.ok){toast(t(j.error||'srv.offline'));return}
   if(id===S.me){location.reload();return}toast(t('so.done',{n:u.display}))}).catch(()=>toast(t('srv.offline')));return true});
 M.yes=t('so.btn');renderModal()}
userModal=(function(prev){return function(id){prev(id);const u=id?userById(id):null;if(!M||!u||typeof SRV==='undefined')return;
 const bf=M.bodyFn;M.bodyFn=()=>{const h=bf();const b=`<button type="button" class="btn sm line" title="${esc(t('so.btnH',{n:u.display}))}" onclick="soAsk('${u.id}')">${ms('devices_off')}${t('so.btn')}</button>`;
  const i=h.lastIndexOf('</div></div>');return h.indexOf('acctools-b')>=0&&i>0?h.slice(0,i)+b+h.slice(i):h};renderModal()}})(userModal);

/* ---------- resetting the whole system, in the server settings, for the primary admin */
Object.assign(I18N.he,{'sr.t':'איפוס המערכת','sr.h':'מחזיר את המערכת למצב של התקנה חדשה: כל המשתמשים, הפרסומים, החפיפה, הקבצים וההגדרות נמחקים, ואשף ההתקנה נפתח שוב. קודם נשמר גיבוי של הכל, כך שאפשר לחזור אליו בשחזור מגיבוי. התעודה נשארת.',
 'sr.btn':'איפוס המערכת','sr.q':'לאפס את כל המערכת?','sr.warn':'כל המשתמשים וכל התוכן יימחקו, וכולם ינותקו. גיבוי של המצב הנוכחי נשמר לפני האיפוס.',
 'sr.pw':'הסיסמה שלך','sr.word':'כדי לאשר, כותבים: איפוס','sr.wordPh':'איפוס','sr.doing':'המערכת מתאפסת. זה הקוד לאשף ההתקנה, שומרים אותו:','sr.next':'הדף ייטען מחדש לבד כשהשרת יעלה.',
 'sr:owner':'רק המנהל הראשי יכול לאפס את המערכת.','sr:confirm':'צריך לכתוב "איפוס".','sr:backup':'הגיבוי לפני האיפוס לא הצליח, ולכן שום דבר לא נמחק.','ev.sysReset':'המערכת אופסה','ev.sysResetStart':'התחיל איפוס של המערכת'});
Object.assign(I18N.en,{'sr.t':'Reset the system','sr.h':'Brings the system back to a new install: all the users, posts, onboarding, files and settings are deleted, and the setup wizard opens again. A backup of everything is taken first, so you can go back to it with a restore. The certificate stays.',
 'sr.btn':'Reset the system','sr.q':'Reset the whole system?','sr.warn':'All the users and all the content are deleted, and everybody is signed out. A backup of the current state is taken before the reset.',
 'sr.pw':'Your password','sr.word':'To confirm, type: reset','sr.wordPh':'reset','sr.doing':'The system is resetting. This is the code for the setup wizard, keep it:','sr.next':'The page reloads by itself when the server is up.',
 'sr:owner':'Only the primary admin can reset the system.','sr:confirm':'Type "reset".','sr:backup':'The backup before the reset did not work, so nothing was deleted.','ev.sysReset':'The system was reset','ev.sysResetStart':'A reset of the system started'});
function srAsk(){openModal(`${ms('restart_alt')} ${t('sr.q')}`,()=>`<div class="warnbox">${ms('warning',1)}<span>${t('sr.warn')}</span></div>
  <label class="field"><span>${t('sr.pw')}</span><input id="srPw" type="password" dir="ltr" autocomplete="current-password"></label>
  <label class="field"><span>${t('sr.word')}</span><input id="srWord" placeholder="${t('sr.wordPh')}" autocomplete="off"></label>`,()=>{
  SRV.api('/api/admin/system/reset',{method:'POST',body:JSON.stringify({password:$('srPw').value,confirm:$('srWord').value.trim()})}).then(r=>r.json()).then(j=>{
   if(!j.ok){$('mErr').innerHTML=t(j.error||'srv.offline');return}
   DIRTY.modal=false;closeModal();
   document.body.insertAdjacentHTML('beforeend',`<div class="rswait" role="status"><div class="panel glass" style="flex-direction:column;align-items:stretch">${ms('restart_alt')}<p>${t('sr.doing')}</p><code dir="ltr" style="font-size:22px;letter-spacing:2px;text-align:center;user-select:all">${esc(j.code)}</code><p class="small muted">${t('sr.next')}</p></div></div>`);
   let down=false;const tick=()=>fetch('/api/health',{cache:'no-store'}).then(r=>{if(r.ok&&down)setTimeout(()=>location.replace('/'),2500);else setTimeout(tick,1500)}).catch(()=>{down=true;setTimeout(tick,1500)});setTimeout(tick,1500)
  }).catch(()=>{$('mErr').innerHTML=t('srv.offline')});return false});
 M.yes=t('sr.btn');renderModal()}
(function(){let q=false;new MutationObserver(()=>{if(q)return;q=true;requestAnimationFrame(()=>{q=false;try{if(!me()||typeof r10Owner!=='function'||r10Owner()!==S.me)return;
 const g=$('setgrid-server');if(g&&!$('srSec'))g.insertAdjacentHTML('beforeend',`<section class="panel glass setsec" id="srSec"><h4>${ms('restart_alt')}${t('sr.t')}</h4><p class="small muted" style="margin:0 0 10px">${t('sr.h')}</p><button class="btn line danger" onclick="srAsk()">${ms('restart_alt')}${t('sr.btn')}</button></section>`)}catch(e){}})}).observe(document.documentElement,{childList:true,subtree:true})})();

/* ---------- the side menu did not scroll on the test phone and its end was cut (with a larger
   text size in Accessibility the page is zoomed, and the menu's full-screen height was zoomed with it, so the menu
   ran past the bottom of the screen and had nothing left to scroll. The height is divided back by the zoom. */
(function(){const s=document.createElement('style');s.textContent=`
html.a-fs-l body #modal .sheet.drawer-sheet{height:calc(100dvh / 1.12);max-height:calc(100dvh / 1.12)!important}
html.a-fs-xl body #modal .sheet.drawer-sheet{height:calc(100dvh / 1.25);max-height:calc(100dvh / 1.25)!important}
html.a-fs-xxl body #modal .sheet.drawer-sheet{height:calc(100dvh / 1.4);max-height:calc(100dvh / 1.4)!important}`;document.head.appendChild(s)})();

/* ---------- About: the code, report and projects buttons share the width evenly;
   on a phone each takes the full row */
(function(){const s=document.createElement('style');s.textContent=`html body .ab-btns{display:flex;flex-wrap:wrap;gap:8px}
html body .ab-btns>.btn{flex:1 1 200px;justify-content:center}`;document.head.appendChild(s)})();

/* ---------- windows ran past the top and bottom of the screen with a larger text size:
   the zoomed page zoomed the window's height limit too.
   The limit is divided back by the zoom, as for the side menu above. */
(function(){const s=document.createElement('style');s.textContent=[['l',1.12],['xl',1.25],['xxl',1.4]].map(([k,z])=>
 `html.a-fs-${k} body #modal .sheet:not(.drawer-sheet){max-height:calc((100dvh - 32px) / ${z})!important}`).join('\n');document.head.appendChild(s)})();

/* ---------- large text fields grow with what is in them, the hint included, so nothing has to be scrolled inside a
   field. Chrome sizes by field-sizing; elsewhere the height is measured on input and when a
   field appears. */
(function(){const s=document.createElement('style');s.textContent=`html body textarea{field-sizing:content;min-height:4.2em;overflow-y:hidden;resize:vertical}`;document.head.appendChild(s);
 const fit=el=>{if(!el||el.tagName!=='TEXTAREA')return;const v=el.value;let swap=false;if(!v&&el.placeholder){el.value=el.placeholder;swap=true}
  el.style.height='auto';el.style.height=(el.scrollHeight+2)+'px';if(swap)el.value=''};
 document.addEventListener('input',e=>fit(e.target),true);
 const all=()=>document.querySelectorAll('textarea').forEach(fit);if(document.fonts)document.fonts.ready.then(()=>setTimeout(all,50));addEventListener('resize',all);
 let q=false;new MutationObserver(()=>{if(q)return;q=true;requestAnimationFrame(()=>{q=false;document.querySelectorAll('textarea').forEach(el=>{if(el.dataset.fitW!=String(el.clientWidth)){el.dataset.fitW=el.clientWidth;fit(el)}})})}).observe(document.documentElement,{childList:true,subtree:true})})();

/* ---------- the mail server's password: the eye shows the saved one, and the field's hint is short enough to read
 */
Object.assign(I18N.he,{'smtp.passSet':'יש סיסמה שמורה','srv.passH':'כשהשדה ריק, הסיסמה השמורה נשארת. העין מציגה אותה.','smtp:noPass':'אין סיסמה שמורה.','ev.mailPassShown':'הצגת הסיסמה של שרת המייל'});
Object.assign(I18N.en,{'smtp.passSet':'A password is saved','srv.passH':'With the field empty, the saved password stays. The eye shows it.','smtp:noPass':'No password is saved.','ev.mailPassShown':'The mail server password was shown'});
document.addEventListener('click',e=>{const b=e.target.closest&&e.target.closest('button');const el=b&&b.parentElement&&b.parentElement.querySelector('#sW');
 if(!el||el.type!=='password'||el.value||!D.org.smtpPassSet||typeof SRV==='undefined')return;
 e.stopImmediatePropagation();e.preventDefault();
 SRV.api('/api/admin/mail/secret',{method:'POST',body:'{}'}).then(r=>r.json()).then(j=>{if(!j.ok){toast(t(j.error||'srv.offline'));return}
  el.value=j.password;b.click()}).catch(()=>toast(t('srv.offline')))},true);

/* ---------- removing the sample content took several presses (the request can take a few
   seconds (the search index is rebuilt), and the button gave no sign that anything was happening, so it was pressed
   again. Now the button waits with "Removing…", a second press does nothing, and the result is said in words. */
Object.assign(I18N.he,{'rd.smpBusyRm':'מסירים…','rd.smpBusyLoad':'מוסיפים…','sample:none':'התוכן לדוגמה כבר הוסר.','sample:loaded':'התוכן לדוגמה כבר נמצא במערכת.'});
Object.assign(I18N.en,{'rd.smpBusyRm':'Removing…','rd.smpBusyLoad':'Adding…','sample:none':'The sample content was already removed.','sample:loaded':'The sample content is already in the system.'});
r21Sample=function(op){
 const run=()=>{if(R21.smpBusy)return;R21.smpBusy=true;
  document.querySelectorAll('.rdrow.smp button').forEach(b=>{b.disabled=true;b.textContent=t(op==='load'?'rd.smpBusyLoad':'rd.smpBusyRm')});
  SRV.api('/api/admin/sample',{method:'POST',body:JSON.stringify({op,lang:S.L})}).then(r=>r.json()).then(j=>{
   if(j.D)SRV.apply(j.D,j.v);toast(t(j.ok?(op==='load'?'rd.smpDone':'rd.smpGone'):(j.error||'srv.saveFail')));
   if(R21.ready)R21.ready.sample=op==='load'?!!j.ok||j.error==='sample:loaded':!(j.ok||j.error==='sample:none')})
  .catch(()=>toast(t('srv.offline'))).finally(()=>{R21.smpBusy=false;r21Load(1);render()})};
 if(op==='remove')confirmModal(t('rd.smpRmQ'),()=>{run()});else run()};

/* ---------- found in a sweep with a larger text size:
   1. a row of tabs (Saved, Opened lately, Solved it for me) pushed its last tab off the screen: the row wraps, and
      each tab keeps its text whole;
   2. a field's hint wider than the field was cut: the hint's letters get smaller until it fits (not under 11px), and a
      field that shared a row with its button (public network address, backup password) gets the row to itself. */
(function(){const s=document.createElement('style');s.textContent=`html body .seg2{flex-wrap:wrap;border-radius:16px}
html body .seg2>button{flex:1 1 auto;white-space:nowrap;box-shadow:0 -1px 0 var(--line)}
html body input.phfit::placeholder{font-size:var(--phs)}
html body :is(.pnurl,.secadd){flex-wrap:wrap}html body :is(.pnurl,.secadd)>input{flex:1 1 200px;min-width:0}`;document.head.appendChild(s);
 const cx=document.createElement('canvas').getContext('2d');
 const fit=e=>{if(!e.placeholder||e.type==='checkbox'||e.type==='radio'||!e.offsetParent)return;e.classList.remove('phfit');const c=getComputedStyle(e);
  const btn=[...e.parentElement.children].some(x=>x!==e&&x.tagName==='BUTTON'&&getComputedStyle(x).position==='absolute')?40:0;
  const avail=e.clientWidth-parseFloat(c.paddingLeft)-parseFloat(c.paddingRight)-btn;if(avail<=0)return;
  const size=parseFloat(c.fontSize);cx.font=c.font;const w=cx.measureText(e.placeholder).width;
  if(w>avail){e.style.setProperty('--phs',Math.max(11,Math.floor(size*avail/w))+'px');e.classList.add('phfit')}};
 let q=false;const all=()=>document.querySelectorAll('input[placeholder]').forEach(fit);
 new MutationObserver(()=>{if(q)return;q=true;requestAnimationFrame(()=>{q=false;all()})}).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['hidden','style','open']});
 addEventListener('resize',all);if(document.fonts)document.fonts.ready.then(all)})();
