/* license_block: updates and license status (app/licensing.py).
   - Organization settings get "Updates and license": version, newest version, last check, license key.
   - System admins see a line on the home page when a newer version exists.
   - A locked installation shows one page that says so. Admins can still enter a license key and download a backup. */
Object.assign(I18N.he,{
 'lic.title':'עדכונים ורישיון','lic.ver':'הגרסה המותקנת','lic.latest':'הגרסה החדשה ביותר','lic.unknown':'עוד לא נבדק','lic.unknownErr':'לא התקבלה תשובה','lic.stOk':'הגרסה עדכנית','lic.stNew':'יש גרסה חדשה','lic.upToDate':'זו הגרסה החדשה ביותר.',
 'lic.newer':'יש גרסה חדשה: {v}','lic.howUpdate':'מעדכנים בשרת, מתוך תיקיית ההתקנה:','lic.checked':'בדיקה אחרונה','lic.never':'עוד לא נבדק',
 'lic.checkNow':'בדיקה עכשיו','lic.err':'הבדיקה האחרונה לא הצליחה ({e}). נשמר המצב מהבדיקה שהצליחה לפני כן.',
 'lic.unsigned':'קובץ הסטטוס לא חתום, ולכן הוא משמש רק כדי לדעת על גרסה חדשה.','lic.signed':'קובץ הסטטוס חתום ונבדק.',
 'lic.key':'מפתח רישיון','lic.keyH':'אם קיבלת מפתח רישיון, מדביקים אותו כאן. המפתח עצמו לא נשמר, רק טביעת אצבע שלו (hash).','lic.keySaved':'המפתח נשמר ונבדק.','lic.keyHave':'יש מפתח שמור.',
 'lic.save':'שמירת המפתח','lic.mode.open':'קוד פתוח: המערכת לא ננעלת כשאין חיבור לרשת.','lic.mode.licensed':'ברישיון: צריך בדיקה מוצלחת לפחות פעם ב-{d} ימים.',
 'lic.newLine':'יש גרסה חדשה של Kohai ({v}).','lic.newGo':'פרטים',
 'lock.title':'המערכת לא זמינה','lock.all':'הגרסה הזו הושבתה על ידי Vesta Core Labs.','lock.revoked':'ההתקנה הזו הושבתה.',
 'lock.license':'אין לשרת הזה רישיון בתוקף.','lock.offline':'השרת לא הצליח לבדוק את הרישיון במשך {d} ימים. צריך לאפשר לו גישה לאינטרנט.',
 'lock.data':'המידע לא נמחק. כשהבעיה תיפתר, המערכת תחזור לעבוד כמו קודם.','lock.admin':'למנהל המערכת','lock.backup':'הורדת גיבוי','lock.signin':'כניסת מנהל'});
Object.assign(I18N.he,{
 'ann.title':'הודעות מ-Vesta Core Labs','ann.hide':'הסתרה','ann.from':'הודעה מ-Vesta Core Labs',
 'ct.title':'יצירת קשר ותמיכה',
 'ct.body':'זו מערכת בקוד פתוח של Vesta Core Labs. אין תמיכה קבועה ואין מענה ישיר: לא בטלפון, לא במייל ולא בהודעות, בשום נושא.',
 'ct.gh':'תקלות והצעות לשיפור כותבים ב-GitHub. שם כל אחד יכול לקרוא, לענות ולתרום קוד, ואין התחייבות לזמן תגובה.',
 'ct.org':'שאלות על הארגון עצמו, כמו סיסמה, יחידה או תפקיד, שולחים למנהל המערכת בארגון.',
 'ct.issue':'דיווח על תקלה','ct.code':'הקוד ב-GitHub','ct.mine':'משהו לא עובד? פונים למנהל המערכת בארגון. המערכת עצמה היא קוד פתוח, בלי תמיכה ישירה.'});
Object.assign(I18N.en,{
 'ann.title':'Messages from Vesta Core Labs','ann.hide':'Hide','ann.from':'A message from Vesta Core Labs',
 'ct.title':'Contact and support',
 'ct.body':'Kohai is open source by Vesta Core Labs. There is no ongoing support and no direct answer, not by phone, email or messages, whatever the subject.',
 'ct.gh':'Problems and suggestions go to GitHub. Anyone can read, answer and contribute code there, and there is no promised response time.',
 'ct.org':'Questions about your organization, such as a password, unit or role, go to your system admin.',
 'ct.issue':'Report a problem','ct.code':'Code on GitHub','ct.mine':'Something not working? Your system admin is the one to ask. Kohai itself is open source without direct support.'});
Object.assign(I18N.en,{
 'lic.title':'Updates and license','lic.ver':'Installed version','lic.latest':'Newest version','lic.unknown':'Not checked yet','lic.unknownErr':'No answer received','lic.stOk':'Up to date','lic.stNew':'Update available','lic.upToDate':'This is the newest version.',
 'lic.newer':'A new version is out: {v}','lic.howUpdate':'Update on the server, from the install folder:','lic.checked':'Last check','lic.never':'Not checked yet',
 'lic.checkNow':'Check now','lic.err':'The last check failed ({e}). The result of the last good check is kept.',
 'lic.unsigned':'The status file is not signed, so it is only used to learn about new versions.','lic.signed':'The status file is signed and verified.',
 'lic.key':'License key','lic.keyH':'If you got a license key, paste it here. Only its hash is stored.','lic.keySaved':'The key was saved and checked.','lic.keyHave':'A key is saved.',
 'lic.save':'Save the key','lic.mode.open':'Open source: the system does not lock when there is no network.','lic.mode.licensed':'Licensed: a successful check is needed at least every {d} days.',
 'lic.newLine':'A new version of Kohai is out ({v}).','lic.newGo':'Details',
 'lock.title':'The system is not available','lock.all':'Vesta Core Labs turned this version off.','lock.revoked':'This installation was turned off.',
 'lock.license':'This server has no valid license.','lock.offline':'The server could not check its license for {d} days. It needs internet access.',
 'lock.data':'No data was deleted. Once this is solved, the system works as before.','lock.admin':'For the system admin','lock.backup':'Download a backup','lock.signin':'Admin sign-in'});

const GH='https://github.com/vestacorelabs/kohai';
function annHidden(){try{return JSON.parse(localStorage.getItem('inf-ann-hidden')||'[]')}catch(e){return[]}}
function annHide(id){const h=annHidden();h.push(id);try{localStorage.setItem('inf-ann-hidden',JSON.stringify(h))}catch(e){}const el=document.getElementById('ann-'+id);if(el)el.remove()}
function annText(a){return a[S.L]||a.he||a.en||''}
/* why the last check failed, in words and not the error's name */
Object.assign(I18N.he,{'lic.err':'הבדיקה האחרונה לא הצליחה: {e}. נשמר המצב מהבדיקה שהצליחה לפני כן.','lic.why.http':'עמוד העדכונים של Kohai לא ענה','lic.why.net':'מהשרת הזה אין גישה לאינטרנט','lic.why.time':'עמוד העדכונים לא ענה בזמן','lic.why.bad':'התשובה מעמוד העדכונים לא נקראה',
 'lic.mode.open':'גם בלי חיבור לאינטרנט המערכת ממשיכה לעבוד כרגיל. הבדיקה רק מודיעה כשיש גרסה חדשה.'});
Object.assign(I18N.en,{'lic.err':'The last check failed: {e}. The result of the last good check is kept.','lic.why.http':'the Kohai updates page did not answer','lic.why.net':'this server has no access to the internet','lic.why.time':'the updates page did not answer in time','lic.why.bad':'the answer from the updates page could not be read',
 'lic.mode.open':'Without an internet connection the system keeps working as usual. The check only tells you when there is a new version.'});
function licWhy(e){e=String(e||'');if(/HTTPError|^\d{3}$|status/i.test(e))return t('lic.why.http');if(/timeout|timed out/i.test(e))return t('lic.why.time');if(/URLError|Connection|gaierror|OSError|unreachable|refused|resolve/i.test(e))return t('lic.why.net');if(/JSON|Value|decode|signature/i.test(e))return t('lic.why.bad');return e}
function contactSection(full){return `<section class="panel glass setsec" id="ctSec"><h4>${ms('support_agent')}${t('ct.title')}</h4>${full?`<p class="ctp">${t('ct.body')}</p><p class="ctp">${t('ct.gh')}</p><p class="ctp">${t('ct.org')}</p><div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px"><a class="btn sm line" href="${GH}/issues" target="_blank" rel="noopener noreferrer">${ms('bug_report')}${t('ct.issue')}</a><a class="btn sm ghost" href="${GH}" target="_blank" rel="noopener noreferrer">${ms('code')}${t('ct.code')}</a></div>`:`<p class="ctp">${t('ct.mine')}</p>`}</section>`}
const LIC={info:(window.__SRV&&window.__SRV.lic)||{},busy:false};
function licApi(path,body){return fetch(path,{method:body?'POST':'GET',credentials:'same-origin',headers:{'content-type':'application/json','x-kohai':'1'},body:body?JSON.stringify(body):undefined}).then(r=>r.json())}
function licDate(ts){if(!ts)return t('lic.never');const d=new Date(ts*1000);return `${d.getDate()}.${d.getMonth()+1}.${d.getFullYear()} ${d.toTimeString().slice(0,5)}`}
function licLoad(){if(LIC.busy||!S.me||!hasOrg(S.me,'admin'))return;LIC.busy=true;licApi('/api/admin/license').then(j=>{LIC.info=j;LIC.busy=false;render()}).catch(()=>{LIC.busy=false})}
function licCheck(){licApi('/api/admin/license/check',{}).then(j=>{LIC.info=j;render();toast(t('lic.checked')+': '+licDate(j.checked_at))})}
function licSaveKey(){const v=($('licKey')||{}).value||'';licApi('/api/admin/license/key',{key:v}).then(j=>{LIC.info=j;render();toast(t('lic.keySaved'));if(!j.lock&&window.__SRV&&window.__SRV.lic&&window.__SRV.lic.lock)location.reload()})}
function licSection(){const i=LIC.info||{};const notes=(i.notes&&(i.notes[S.L]||i.notes.he||i.notes.en))||'';
 return `<section class="panel glass setsec" id="licSec"><h4>${ms('system_update')}${t('lic.title')}</h4>
  <div class="setrow"><div><b>${t('lic.ver')}</b></div><span class="num" dir="ltr">${esc(i.version||'')}</span></div>
  <div class="setrow"><div><b>${t('lic.latest')}</b>${i.newer&&notes?`<small dir="auto">${esc(notes)}</small>`:''}</div>${i.latest?`<span style="display:flex;gap:8px;align-items:center"><span class="chip ${i.newer?'warn':'ok'}" style="font-size:12px;padding:2px 9px;border-radius:99px;background:${i.newer?'var(--warn-bg,#fff3d6)':'var(--ok-bg,#e3f6ea)'};color:${i.newer?'var(--warn,#8a5a00)':'var(--ok,#1c7a43)'}">${t(i.newer?'lic.stNew':'lic.stOk')}</span><span class="num" dir="ltr">${esc(i.latest)}</span></span>`:`<span class="small muted">${t(i.error?'lic.unknownErr':'lic.unknown')}</span>`}</div>
  ${i.newer?`<div class="warnbox" style="margin:10px 0">${ms('system_update',1)}<span style="flex:1">${t('lic.newer',{v:esc(i.latest)})}. ${t('lic.howUpdate')} <code dir="ltr">sudo ./update.sh</code></span></div>`:''}
  <div class="setrow"><div><b>${t('lic.checked')}</b><small>${i.error?t('lic.err',{e:esc(licWhy(i.error))}):(i.signed?t('lic.signed'):t('lic.unsigned'))}</small><small>${i.mode==='licensed'?t('lic.mode.licensed',{d:i.grace||14}):t('lic.mode.open')}</small></div>
   <span style="display:flex;gap:8px;align-items:center"><span class="small muted">${licDate(i.checked_at)}</span><button class="btn sm line" onclick="licCheck()">${ms('refresh')}${t('lic.checkNow')}</button></span></div>
  ${(i.announce||[]).length?`<div class="annlist"><b>${t('ann.title')}</b>${i.announce.map(a=>`<div class="annitem ${a.level==='warn'?'warn':''}" dir="auto">${esc(annText(a))}</div>`).join('')}</div>`:''}
  <label for="licKey">${t('lic.key')}</label><input id="licKey" dir="ltr" autocomplete="off" spellcheck="false" placeholder="${i.has_license?t('lic.keyHave'):'XXXX-XXXX-XXXX'}">
  <p class="small muted" style="margin-top:4px">${t('lic.keyH')}</p>
  <button class="btn sm" style="margin-top:8px" onclick="licSaveKey()">${ms('key')}${t('lic.save')}</button></section>`}

/* settings: the section, after the other ones */
(function(){const prev=render;render=function(){prev();try{
 if(S.site==='home'&&S.me&&hasOrg(S.me,'admin')&&(!LIC.info||LIC.info.version===undefined)&&!LIC.busy&&!LIC.triedHome){LIC.triedHome=1;licLoad()}
 if(S.site==='settings'&&S.me&&hasOrg(S.me,'admin')&&!$('licSec')){if(!LIC.info||LIC.info.version===undefined)licLoad();
  const grid=document.querySelector('.setgrid');if(grid&&LIC.info&&LIC.info.version!==undefined)grid.insertAdjacentHTML('beforeend',licSection())}  /* help and contact moved to the About page */
 if(S.site==='me'&&S.metab==='settings'&&!$('ctSec')){const grid=document.querySelector('.setgrid');if(grid)grid.insertAdjacentHTML('beforeend',contactSection(0))}
 if(S.site==='home'&&!S.post&&S.me&&hasOrg(S.me,'admin')&&LIC.info&&(LIC.info.announce||[]).length&&!document.querySelector('.annbar')){const hid=annHidden();const at=document.querySelector('.waitbox, .panel.glass');
  if(at)LIC.info.announce.filter(a=>!hid.includes(a.id)).forEach(a=>at.insertAdjacentHTML('beforebegin',`<div class="annbar lictip ${a.level==='warn'?'warn':''}" id="ann-${esc(a.id)}">${ms('campaign')}<span dir="auto"><b>${t('ann.from')}:</b> ${esc(annText(a))}</span><button class="btn sm ghost" onclick="annHide('${esc(a.id)}')">${t('ann.hide')}</button></div>`))}
 /* home: one quiet line for system admins when a newer version exists */
 if(S.site==='home'&&!S.post&&S.me&&hasOrg(S.me,'admin')&&LIC.info&&LIC.info.newer&&!$('licLine')){const h=document.querySelector('#root .main h1, #root main h1, #root h1');
  const at=document.querySelector('.waitbox, .panel.glass');if(at)at.insertAdjacentHTML('beforebegin',`<div id="licLine" class="lictip">${ms('system_update')}<span>${t('lic.newLine',{v:esc(LIC.info.latest)})}</span><button class="btn sm ghost" onclick="go('settings');setTimeout(()=>{const s=$('licSec');if(s)s.scrollIntoView({behavior:'smooth'})},200)">${t('lic.newGo')}</button></div>`)}
 }catch(e){}}})();

/* a locked installation: one page, nothing else */
function licLockPage(){if(S.me&&hasOrg(S.me,'admin')&&!(LIC.info&&LIC.info.version)&&!LIC.busy)setTimeout(licLoad,0);const L=(LIC.info&&LIC.info.lock)||(window.__SRV&&window.__SRV.lic&&window.__SRV.lic.lock)||{};
 const why=L.why==='all'?t('lock.all'):L.why==='revoked'?t('lock.revoked'):L.why==='offline'?t('lock.offline',{d:L.days||14}):t('lock.license');
 const msg=L.message&&(L.message[S.L]||L.message.he||L.message.en)||'';const admin=S.me&&hasOrg(S.me,'admin');
 return `<div class="lockpage"><div class="panel glass">${ms('lock',1)}<h1>${t('lock.title')}</h1><p>${why}</p>${msg?`<p dir="auto">${esc(msg)}</p>`:''}<p class="small muted">${t('lock.data')}</p>
  ${admin?`<div class="lockadmin"><h4>${t('lock.admin')}</h4><label for="licKey">${t('lic.key')}</label><input id="licKey" dir="ltr" autocomplete="off" spellcheck="false">
   <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px"><button class="btn" onclick="licSaveKey()">${ms('key')}${t('lic.save')}</button><button class="btn line" onclick="licCheck()">${ms('refresh')}${t('lic.checkNow')}</button>
   <a class="btn line" href="/api/admin/backup" download>${ms('download')}${t('lock.backup')}</a></div></div>`
  :(!S.me?`<button class="btn line" onclick="LIC.signin=1;render()">${ms('login')}${t('lock.signin')}</button>`:'')}</div></div>`}
(function(){const prev=render;render=function(){const L=(LIC.info&&LIC.info.lock)||(window.__SRV&&window.__SRV.lic&&window.__SRV.lic.lock);
 if(!L||(!S.me&&LIC.signin))return prev();
 const r=document.getElementById('root');if(!r)return prev();let th=r.querySelector('.th');if(!th){prev();th=r.querySelector('.th')}
 if(th)th.innerHTML=licLockPage();else r.innerHTML=licLockPage()}})();
/* the server answers 503 "locked" to everything else: reload into the lock page */
(function(){const f=window.fetch;window.fetch=function(){return f.apply(this,arguments).then(r=>{if(r.status===503&&!(window.__SRV&&window.__SRV.lic&&window.__SRV.lic.lock)){r.clone().json().then(j=>{if(j&&j.error==='locked')location.reload()}).catch(()=>{})}return r})}})();

(function(){const s=document.createElement('style');s.textContent=`
.lictip{display:flex;align-items:center;gap:10px;padding:10px 14px;margin:0 0 12px;border-radius:12px;background:color-mix(in srgb,var(--primary) 12%,transparent);font-size:14px}
.lictip>span:not(.ms){flex:1}
.annlist{margin:12px 0;display:flex;flex-direction:column;gap:6px}
.annitem{padding:8px 12px;border-radius:10px;background:var(--soft);font-size:14px;line-height:1.55}
.annitem.warn,.lictip.warn{background:color-mix(in srgb,#c98a12 18%,transparent)}
.ctp{margin:6px 0;line-height:1.6;font-size:14px}
#licSec code{font-size:13px;padding:2px 6px;border-radius:6px;background:var(--soft)}
.lockpage{min-height:100vh;display:grid;place-items:center;padding:20px}
.lockpage .panel{max-width:480px;width:100%;padding:28px;text-align:center}
.lockpage .panel>.ms{font-size:44px;opacity:.75}
.lockpage h1{font-size:22px;margin:10px 0}
.lockpage p{margin:8px 0;line-height:1.6}
.lockadmin{text-align:start;margin-top:18px;padding-top:16px;border-top:1px solid var(--line)}
.lockadmin h4{border:0!important;padding:0!important;margin:0 0 8px}
`;document.head.appendChild(s)})();
/* "Help and contact" at the end of Settings took half a line in the two-column layout (it
   spans the whole width, under both columns */
(function(){const s=document.createElement('style');s.textContent='.setgrid>#ctSec{column-span:all;grid-column:1/-1;width:auto}';document.head.appendChild(s)})();
