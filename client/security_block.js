/* ================= Security events, the annual check, encrypted backups =================
   The server side is app/secure.py. Here: three sections for the administrator in Settings, and a reminder in December. */
Object.assign(I18N.he,{'sec.t':'אירועי אבטחה','sec.h':'תקנה 11: כל אירוע אבטחה נרשם, עם מה שנעשה בעקבותיו. חלק נרשמים לבד.',
 'sec.add':'אירוע חדש','sec.addPh':'מה קרה, מתי, ומי גילה','sec.save':'רישום','sec.none':'לא נרשמו אירועים.',
 'sec.k.reads':'פתיחה של הרבה פרסומים בזמן קצר','sec.k.logins':'כניסות שנכשלו מכתובת אחת לכמה חשבונות','sec.k.manual':'נרשם ביד',
 'sec.done':'מה נעשה','sec.donePh':'למשל: דיברנו עם העובד, החלפנו סיסמה, חסמנו את הכתובת','sec.doneSave':'שמירה','sec.open':'פתוח','sec.closed':'טופל',
 'an.t':'הבדיקה השנתית','an.h':'התקנות מבקשות לעבור על אלה פעם בשנה, עד 31 בדצמבר.','an.perm':'עברתי על ההרשאות: מי מנהל, מי עורך, ומי כבר לא צריך גישה',
 'an.data':'עברתי על המידע שנשמר: אין יותר ממה שצריך, וחשבונות של מי שעזב נחסמו','an.proc':'עדכנתי את נוהל אבטחת המידע של הארגון',
 'an.when':'סומן ב-{d}','an.due':'הבדיקה השנתית של {y} עוד לא הושלמה.','an.go':'לבדיקה',
 'bk.enc':'גיבוי מוצפן','bk.encH':'הגיבויים נשמרים מוצפנים בסיסמה הזו. בלעדיה אי אפשר לשחזר אותם, גם לא מנהל המערכת, אז שומרים אותה במקום בטוח.',
 'bk.encOn':'הגיבויים מוצפנים.','bk.encOff':'הגיבויים לא מוצפנים.','bk.encPh':'לפחות 12 תווים','bk.encSet':'הצפנה בסיסמה הזו','bk.encChange':'החלפת הסיסמה','bk.encStop':'הפסקת ההצפנה',
 'bk.encShort':'הסיסמה צריכה לפחות 12 תווים.','bk.encStopQ':'הגיבויים הבאים יישמרו בלי הצפנה. להמשיך?',
 'nts.secAlert':'אירוע אבטחה: {x}, {n}','ev.incident':'אירוע אבטחה נרשם','ev.incidentDone':'נרשם טיפול באירוע אבטחה','mfa.adminForced':'מנהלי מערכת נכנסים תמיד עם קוד במייל, כי מוגדר שרת מייל.'});
Object.assign(I18N.en,{'sec.t':'Security events','sec.h':'Regulation 11: every security event is recorded, with what was done about it. Some are recorded by the server.',
 'sec.add':'A new event','sec.addPh':'What happened, when, and who found it','sec.save':'Record','sec.none':'No events were recorded.',
 'sec.k.reads':'Very many posts opened in a short time','sec.k.logins':'Failed sign-ins from one address to several accounts','sec.k.manual':'Recorded by hand',
 'sec.done':'What was done','sec.donePh':'For example: talked with the person, changed a password, blocked the address','sec.doneSave':'Save','sec.open':'Open','sec.closed':'Handled',
 'an.t':'The annual check','an.h':'The regulations ask to go over these once a year, by 31 December.','an.perm':'I went over the permissions: who is an administrator, who edits, who no longer needs access',
 'an.data':'I went over the data kept: nothing more than needed, and accounts of people who left are blocked','an.proc':'I updated the organization\'s information security procedure',
 'an.when':'Marked on {d}','an.due':'The annual check of {y} is not done yet.','an.go':'Open the check',
 'bk.enc':'Encrypted backups','bk.encH':'Backups are kept encrypted with this passphrase. Without it nobody can restore them, the administrator included, so keep it somewhere safe.',
 'bk.encOn':'Backups are encrypted.','bk.encOff':'Backups are not encrypted.','bk.encPh':'At least 12 characters','bk.encSet':'Encrypt with this passphrase','bk.encChange':'Change the passphrase','bk.encStop':'Stop encrypting',
 'bk.encShort':'The passphrase needs at least 12 characters.','bk.encStopQ':'The next backups will be kept without encryption. Go on?',
 'nts.secAlert':'Security event: {x}, {n}','ev.incident':'A security event was recorded','ev.incidentDone':'Handling of a security event was recorded','mfa.adminForced':'Administrators always sign in with a code by email, because a mail server is set.'});
NOTE_ICON.secAlert='gpp_maybe';
noteText=(function(prev){return function(n){if(n.k==='secAlert'){const v=n.v||{};return t('nts.secAlert',{x:t('sec.k.'+v.x)!=='sec.k.'+v.x?t('sec.k.'+v.x):(v.x||''),n:v.n||''})}return prev(n)}})(noteText);

let SEC={items:null,busy:false};
function secLoad(){if(SEC.busy)return;SEC.busy=true;SRV.api('/api/admin/incidents').then(r=>r.json()).then(j=>{SEC.items=j.items||[];SEC.busy=false;secDraw()}).catch(()=>{SEC.busy=false})}
function secSend(body){SRV.api('/api/admin/incidents',{method:'POST',body:JSON.stringify(body)}).then(r=>r.json()).then(j=>{if(j.items){SEC.items=j.items;secDraw()}else toast(t('srv.offline'))}).catch(()=>toast(t('srv.offline')))}
function secAdd(){const v=($('secNew')||{}).value||'';if(!v.trim())return;secSend({text:v.trim()})}
function secDone(id){const v=($('secD-'+id)||{}).value||'';secSend({id,done:v.trim()})}
function secHtml(){const L=SEC.items;
 return `<h4>${ms('gpp_maybe')}${t('sec.t')}</h4><p class="small muted" style="margin:0 0 8px">${t('sec.h')}</p>
 <div class="secadd"><textarea id="secNew" rows="2" dir="auto" placeholder="${esc(t('sec.addPh'))}" aria-label="${esc(t('sec.add'))}"></textarea><button class="btn sm" onclick="secAdd()">${ms('add')}${t('sec.save')}</button></div>
 ${L==null?'':!L.length?`<p class="small muted">${t('sec.none')}</p>`:L.slice(0,30).map(x=>`<div class="secitem ${x.done?'done':''}"><div class="sectop"><b>${t('sec.k.'+x.kind)}</b><span class="lvchip ${x.done?'ok':'bad'}">${x.done?t('sec.closed'):t('sec.open')}</span></div>
  <small class="muted">${fmt(x.ts*1000)}${x.who?' · <bdi>'+esc(x.who)+'</bdi>':''}</small><div dir="auto">${esc(x.text)}</div>
  ${x.done?`<div class="secdone" dir="auto">${ms('task_alt')}<span>${esc(x.done)}<small class="muted"> · ${esc(x.doneBy||'')} · ${fmt((x.doneTs||0)*1000)}</small></span></div>`
   :`<div class="secadd"><input id="secD-${x.id}" dir="auto" placeholder="${esc(t('sec.donePh'))}" aria-label="${esc(t('sec.done'))}"><button class="btn sm line" onclick="secDone('${x.id}')">${t('sec.doneSave')}</button></div>`}</div>`).join('')}`}
function secDraw(){const s=$('secSec');if(s)s.innerHTML=secHtml()}

/* the annual check (regulation 2 of the data security regulations: once a year, by 31 December). It does not sit open
   with bare boxes (a status line says where the year stands, and the list opens when there is something
   to do: from October, when it was started, or when the administrator opens it. Done: it closes to one line. */
const AN={open:null};
Object.assign(I18N.he,{'an.h':'פעם בשנה, עד 31 בדצמבר, עוברים על 3 הדברים האלה ומסמנים. כך דורשות תקנות אבטחת המידע.',
 'an.k.perm':'ההרשאות','an.x.perm':'מי מנהל, מי עורך, ומי כבר לא צריך גישה.','an.k.data':'המידע שנשמר','an.x.data':'אין יותר ממה שצריך, וחשבונות של מי שעזב נחסמו.',
 'an.k.proc':'נוהל אבטחת המידע','an.x.proc':'הנוהל ומסמך הגדרות המאגר מעודכנים למה שהשתנה השנה.',
 'an.st.done':'הבדיקה של {y} הושלמה ב-{d}.','an.st.left':'סומנו {a} מתוך 3. נשארו {n} ימים, עד 31 בדצמבר.','an.st.left1':'סומנו {a} מתוך 3. היום היום האחרון.','an.st.wait':'סומנו {a} מתוך 3. הבדיקה של {y} נסגרת ב-31 בדצמבר.',
 'an.open':'מעבר על הבדיקה','an.close':'סגירה','an.people':'לעמוד העובדים','an.mark':'עברתי על זה'});
Object.assign(I18N.en,{'an.h':'Once a year, by 31 December, go over these 3 things and mark them. The data security regulations require it.',
 'an.k.perm':'Permissions','an.x.perm':'Who is an administrator, who edits, and who no longer needs access.','an.k.data':'The data that is kept','an.x.data':'No more than is needed, and the accounts of people who left are blocked.',
 'an.k.proc':'The information security procedure','an.x.proc':'The procedure and the database definitions document match what changed this year.',
 'an.st.done':'The check of {y} was completed on {d}.','an.st.left':'{a} of 3 marked. {n} days left, until 31 December.','an.st.left1':'{a} of 3 marked. Today is the last day.','an.st.wait':'{a} of 3 marked. The check of {y} closes on 31 December.',
 'an.open':'Go over the check','an.close':'Close','an.people':'To the people page','an.mark':'I went over this'});
function anHtml(){const a=(D.org&&D.org.annual)||{};const now=new Date(),y=now.getFullYear();const K=['perm','data','proc'];
 const ok=k=>a[k]&&new Date(a[k]).getFullYear()===y;const n=K.filter(ok).length;const left=Math.max(0,Math.round((new Date(y,11,31)-new Date(y,now.getMonth(),now.getDate()))/864e5));
 const late=now.getMonth()>=9;const open=AN.open===null?(n<3&&(late||n>0)):AN.open;
 const st=n===3?`<p class="okbox">${ms('verified',1)}<span>${t('an.st.done',{y,d:fmt(Math.max(...K.map(k=>a[k])))})}</span></p>`
  :`<p class="${late?'warnbox':'anwait'}">${ms(late?'schedule':'event_available',1)}<span>${late?(left?t('an.st.left',{a:n,n:left}):t('an.st.left1',{a:n})):t('an.st.wait',{a:n,y})}</span></p>`;
 const rows=K.map(k=>`<div class="anrow ${ok(k)?'on':''}"><label><input type="checkbox" ${ok(k)?'checked':''} onchange="anSet('${k}',this.checked)" aria-label="${esc(t('an.'+k))}"><span><b>${t('an.k.'+k)}</b><small>${t('an.x.'+k)}</small>${ok(k)?`<small class="anwhen">${ms('check',1)}${t('an.when',{d:fmt(a[k])})}</small>`:''}</span></label>${k!=='proc'?`<a class="btn sm ghost" href="${pageUrl('people')}">${t('an.people')}</a>`:''}</div>`).join('');
 return `<h4>${ms('event_available')}${t('an.t')}</h4><p class="small muted" style="margin:0 0 8px">${t('an.h')}</p>${st}
  ${open?`<div class="anlist">${rows}</div>`:''}<button class="btn sm ${open?'ghost':'line'}" style="margin-top:8px" aria-expanded="${open}" onclick="AN.open=${!open};anDraw()">${ms(open?'expand_less':'checklist')}${t(open?'an.close':'an.open')}</button>`}
function anDraw(){const s=$('anSec');if(s)s.innerHTML=anHtml()}
function anSet(k,on){D.org.annual=Object.assign({},D.org.annual||{});if(on)D.org.annual[k]=Date.now();else delete D.org.annual[k];if(AN.open===null)AN.open=true;save();anDraw()}
function anMissing(){const a=(D.org&&D.org.annual)||{};const y=new Date().getFullYear();return ['perm','data','proc'].some(k=>!a[k]||new Date(a[k]).getFullYear()!==y)}

function bkHtml(){const on=!!(D.org&&D.org.backupPassSet);
 return `<b class="bkh" style="display:flex;align-items:center;gap:6px;margin-bottom:6px">${ms('enhanced_encryption')}${t('bk.enc')}</b><p class="small muted" style="margin:0 0 8px">${t('bk.encH')}</p><p class="small"><b>${t(on?'bk.encOn':'bk.encOff')}</b></p>
 <div class="secadd"><input id="bkPass" type="password" dir="ltr" autocomplete="new-password" placeholder="${esc(t('bk.encPh'))}" aria-label="${esc(t('bk.enc'))}"><button class="btn sm" onclick="bkSet()">${t(on?'bk.encChange':'bk.encSet')}</button></div>
 ${on?`<button class="btn sm ghost" style="margin-top:6px" onclick="bkStop()">${t('bk.encStop')}</button>`:''}`}
function bkSet(){const v=($('bkPass')||{}).value||'';if(v.length<12){toast(t('bk.encShort'));return}D.org.backupPass=v;save();setTimeout(()=>{const s=$('bkEnc');if(s)s.innerHTML=bkHtml()},1500)}
function bkStop(){if(!confirm(t('bk.encStopQ')))return;D.org.backupPassOff=1;save();setTimeout(()=>{const s=$('bkEnc');if(s)s.innerHTML=bkHtml()},1500)}

(function(){let q=false;new MutationObserver(()=>{if(q)return;q=true;requestAnimationFrame(()=>{q=false;try{
  if(!me()||!can('admin'))return;
  const g=$('setgrid-server');if(g){
   /* inside the backup card, one card for backups */
   if(!$('bkEnc')){const bs=[...document.querySelectorAll('section.setsec')].find(x=>setIcon(x)==='backup');
    if(bs)bs.insertAdjacentHTML('beforeend',`<div id="bkEnc" class="bkin" style="border-top:1px solid var(--line);margin-top:14px;padding-top:12px">${bkHtml()}</div>`);
    else g.insertAdjacentHTML('beforeend',`<section class="panel glass setsec" id="bkEnc">${bkHtml()}</section>`)}
   if(!$('secSec')){g.insertAdjacentHTML('beforeend',`<section class="panel glass setsec" id="secSec">${secHtml()}</section>`);secLoad()}}
  const o=$('setgrid-org');if(o&&!$('anSec'))o.insertAdjacentHTML('beforeend',`<section class="panel glass setsec" id="anSec">${anHtml()}</section>`);
  // December, and the annual check is not done: a line at the top of the overview
  if(S.site==='overview'&&new Date().getMonth()===11&&anMissing()&&!$('anDue')){const m=document.querySelector('main .pagehead');
   if(m)m.insertAdjacentHTML('afterend',`<div class="panel glass lvflag" id="anDue" style="display:flex;gap:10px;align-items:center;justify-content:space-between;flex-wrap:wrap"><span>${ms('event_available')} ${t('an.due',{y:new Date().getFullYear()})}</span><button class="btn sm" onclick="go('settings')">${t('an.go')}</button></div>`)}
 }catch(e){}})}).observe(document.documentElement,{childList:true,subtree:true})})();
(function(){const s=document.createElement('style');s.textContent=`
.anwait{display:flex;gap:8px;align-items:center;margin:0;padding:10px 12px;border-radius:12px;background:var(--soft);border:1px solid var(--line);font-size:14px}.anwait .ms{color:var(--primary)}
.anlist{display:grid;gap:8px;margin-top:10px}.anrow{display:flex;gap:10px;align-items:center;justify-content:space-between;flex-wrap:wrap;padding:12px 14px;border:1px solid var(--line);border-radius:12px;background:var(--soft)}
.anrow.on{border-color:color-mix(in srgb,var(--ok,#1a7f4b) 45%,var(--line))}.anrow label{display:flex;gap:12px;align-items:flex-start;margin:0;cursor:pointer;flex:1 1 260px;min-width:0}
.anrow input{width:20px;height:20px;margin:2px 0 0;flex:0 0 auto;accent-color:var(--primary)}.anrow b{display:block;font-size:14.5px}.anrow small{display:block;color:var(--muted);font-size:13px;line-height:1.45}
.anrow .anwhen{display:flex;align-items:center;gap:4px;color:var(--ok,#1a7f4b);margin-top:2px}.anrow .anwhen .ms{font-size:16px}
.secadd{display:flex;gap:8px;align-items:flex-start;margin:8px 0}.secadd textarea,.secadd input{flex:1;min-width:0}
.secitem{border-top:1px solid var(--line);padding:10px 0;display:grid;gap:4px}.sectop{display:flex;justify-content:space-between;gap:8px;align-items:center}
.secdone{display:flex;gap:6px;align-items:flex-start;font-size:13.5px}.secdone .ms{color:#1b7f4b;font-size:18px}
`;document.head.appendChild(s)})();

/* ---------- restoring a backup from the site (Settings, server) ---------- */
Object.assign(I18N.he,{'rs.t':'שחזור מגיבוי','rs.h':'מחזיר את המערכת למצב של גיבוי. קודם נשמר גיבוי של מה שיש עכשיו. השרת עולה מחדש תוך כחצי דקה, וכולם נכנסים שוב.',
 'rs.none':'אין עדיין גיבויים בתיקייה.','rs.go':'שחזור','rs.upload':'העלאת גיבוי מהמחשב','rs.uploading':'מעלה…','rs.enc':'מוצפן',
 'rs.q':'שחזור מ-{n}','rs.warn':'כל מה שנכתב אחרי הגיבוי הזה יוחלף. גיבוי של המצב הנוכחי נשמר לפני השחזור, כך שאפשר לחזור אליו.',
 'rs.pass':'סיסמת הגיבוי המוצפן','rs.pw':'הסיסמה שלך','rs.word':'כדי לאשר, כותבים: שחזור','rs.wordPh':'שחזור','rs.doing':'משחזר. השרת עולה מחדש, והדף ייטען לבד.',
 'rs:password':'הסיסמה שלך לא נכונה.','rs:confirm':'צריך לכתוב "שחזור".','rs:needPass':'זה גיבוי מוצפן: צריך את הסיסמה שלו.','rs:badPass':'סיסמת הגיבוי לא נכונה, או שהקובץ השתנה.',
 'rs:noDb':'בקובץ אין מסד נתונים של Kohai.','rs:notBackup':'הקובץ הוא לא גיבוי של Kohai.','rs:broken':'מסד הנתונים בגיבוי פגום.','rs:noFile':'הגיבוי לא נמצא.','rs:big':'הקובץ גדול מדי.','rs:paths':'בקובץ יש נתיבים לא תקינים.',
 'ev.restored':'המערכת שוחזרה מגיבוי','ev.restoreStart':'התחיל שחזור מגיבוי'});
Object.assign(I18N.en,{'rs.t':'Restore from a backup','rs.h':'Brings the system back to a backup. A backup of what is there now is taken first. The server starts again in about half a minute, and everybody signs in again.',
 'rs.none':'No backups in the folder yet.','rs.go':'Restore','rs.upload':'Upload a backup from the computer','rs.uploading':'Uploading…','rs.enc':'Encrypted',
 'rs.q':'Restore from {n}','rs.warn':'Everything written after this backup is replaced. A backup of the current state is kept first, so you can go back to it.',
 'rs.pass':'The passphrase of the encrypted backup','rs.pw':'Your password','rs.word':'To confirm, type: restore','rs.wordPh':'restore','rs.doing':'Restoring. The server starts again and the page reloads by itself.',
 'rs:password':'Your password is wrong.','rs:confirm':'Type "restore".','rs:needPass':'This backup is encrypted: its passphrase is needed.','rs:badPass':'The backup passphrase is wrong, or the file was changed.',
 'rs:noDb':'The file has no Kohai database.','rs:notBackup':'The file is not a Kohai backup.','rs:broken':'The database in the backup is damaged.','rs:noFile':'The backup was not found.','rs:big':'The file is too big.','rs:paths':'The file has paths that are not allowed.',
 'ev.restored':'The system was restored from a backup','ev.restoreStart':'A restore from a backup started'});
let RS={items:null};
const rsSize=n=>n>1073741824?(n/1073741824).toFixed(1)+' GB':n>1048576?(n/1048576).toFixed(1)+' MB':Math.max(1,Math.round(n/1024))+' KB';
function rsLoad(){SRV.api('/api/admin/backups').then(r=>r.json()).then(j=>{RS.items=j.items||[];rsDraw()}).catch(()=>{})}
function rsHtml(){const L=RS.items;return `<h4>${ms('settings_backup_restore')}${t('rs.t')}</h4><p class="small muted" style="margin:0 0 8px">${t('rs.h')}</p>
 ${L==null?'':!L.length?`<p class="small muted">${t('rs.none')}</p>`:L.slice(0,12).map(x=>`<div class="secitem" style="grid-template-columns:1fr auto;align-items:center"><div><bdi dir="ltr" class="small">${esc(x.name)}</bdi><br><small class="muted" data-keepdir><bdi dir="ltr">${fmt(x.ts*1000)}</bdi> · <bdi dir="ltr">${rsSize(x.size)}</bdi>${x.enc?' · '+ms('lock')+t('rs.enc'):''}</small></div><button class="btn sm line" onclick="rsAsk('${esc(x.name)}',${x.enc?1:0})">${ms('restore')}${t('rs.go')}</button></div>`).join('')}
 <label class="btn sm ghost" style="margin-top:8px">${ms('upload')}${t('rs.upload')}<input type="file" accept=".zip,.kbak" hidden onchange="rsUpload(this)"></label><span id="rsUp" class="small muted"></span>`}
function rsDraw(){const s=$('rsSec');if(s)s.innerHTML=rsHtml()}
function rsUpload(inp){const f=inp.files&&inp.files[0];if(!f)return;$('rsUp').textContent=' '+t('rs.uploading');
 SRV.api('/api/admin/backups/upload',{method:'POST',body:f,h:{'Content-Type':'application/octet-stream'}}).then(r=>r.json()).then(j=>{$('rsUp').textContent='';if(j.items){RS.items=j.items;rsDraw()}else toast(t(j.error||'srv.offline'))}).catch(()=>{$('rsUp').textContent='';toast(t('srv.offline'))})}
function rsAsk(name,enc){openModal(`${ms('settings_backup_restore')} ${esc(t('rs.q',{n:'\u0001'})).replace('\u0001','<bdi dir="ltr">'+esc(name)+'</bdi>')}`,()=>`<div class="warnbox">${ms('warning',1)}<span>${t('rs.warn')}</span></div>
  ${enc?`<label class="field"><span>${t('rs.pass')}</span><input id="rsPass" type="password" dir="ltr" autocomplete="off"></label>`:''}
  <label class="field"><span>${t('rs.pw')}</span><input id="rsPw" type="password" dir="ltr" autocomplete="current-password"></label>
  <label class="field"><span>${t('rs.word')}</span><input id="rsWord" placeholder="${t('rs.wordPh')}" autocomplete="off"></label>`,
  ()=>{const body={name,pass:($('rsPass')||{}).value||'',password:$('rsPw').value,confirm:$('rsWord').value.trim()};
   SRV.api('/api/admin/restore',{method:'POST',body:JSON.stringify(body)}).then(r=>r.json()).then(j=>{
    if(!j.ok){$('mErr').innerHTML=t(j.error||'srv.offline');return}
    closeModal();rsWait()}).catch(()=>{$('mErr').innerHTML=t('srv.offline')});return false});
 M.yes=t('rs.go');renderModal()}
function rsWait(){document.body.insertAdjacentHTML('beforeend',`<div class="rswait" role="status"><div class="panel glass">${ms('settings_backup_restore')}<p>${t('rs.doing')}</p></div></div>`);
 let down=false;const tick=()=>fetch('/api/health',{cache:'no-store'}).then(r=>{if(r.ok&&down)location.reload();else setTimeout(tick,1500)}).catch(()=>{down=true;setTimeout(tick,1500)});setTimeout(tick,1500)}
(function(){let q=false;new MutationObserver(()=>{if(q)return;q=true;requestAnimationFrame(()=>{q=false;try{if(!me()||!can('admin'))return;
 const g=$('setgrid-server');if(g&&!$('rsSec')){g.insertAdjacentHTML('beforeend',`<section class="panel glass setsec" id="rsSec">${rsHtml()}</section>`);rsLoad()}}catch(e){}})}).observe(document.documentElement,{childList:true,subtree:true})})();
(function(){const s=document.createElement('style');s.textContent=`.rswait{position:fixed;inset:0;z-index:10001;display:grid;place-items:center;background:rgba(10,20,35,.55)}.rswait .panel{display:flex;gap:12px;align-items:center;max-width:420px}`;document.head.appendChild(s)})();
