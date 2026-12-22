/* ================= open pages, on every request =================
   Every request to the server carries this page's id, and the server refuses a page that was pushed out
   (409 "tabs"). The page then shows the same screen as when the check every 30 seconds finds it. */
(function(){if(typeof window==='undefined'||!window.fetch||window.__kohaiTabFetch)return;window.__kohaiTabFetch=1;
 const tabId=()=>{try{return (typeof R10!=='undefined'&&R10.tid)||sessionStorage.getItem('inf.tab')||''}catch(e){return ''}};
 const ours=u=>{try{const x=new URL(typeof u==='string'?u:(u&&u.url)||'',location.href);return x.origin===location.origin&&x.pathname.startsWith('/api/')}catch(e){return false}};
 const stopped=()=>{try{if(typeof R10!=='undefined'&&R10.tab!=='blocked'){R10.tab='blocked';render()}}catch(e){}};
 const f0=window.fetch.bind(window);
 window.fetch=function(u,o){if(!ours(u))return f0(u,o);o=Object.assign({},o||{});const id=tabId();
  if(id){const h=new Headers(o.headers||(typeof u!=='string'&&u&&u.headers)||{});h.set('x-kohai-tab',id);o.headers=h}
  return f0(u,o).then(r=>{if(r.status===409&&!/\/api\/tab$/.test(new URL(typeof u==='string'?u:u.url,location.href).pathname))
   r.clone().json().then(j=>{if(j&&j.detail==='tabs')stopped()}).catch(()=>{});return r})};
 const op=XMLHttpRequest.prototype.open,sd=XMLHttpRequest.prototype.send;
 XMLHttpRequest.prototype.open=function(m,u){this.__kt=ours(u);return op.apply(this,arguments)};
 XMLHttpRequest.prototype.send=function(){if(this.__kt){const id=tabId();if(id)try{this.setRequestHeader('x-kohai-tab',id)}catch(e){}}return sd.apply(this,arguments)}})();
/* ================= server mode =================
   The data now lives on the server. The page starts from what the server sent
   (window.__SRV), every save sends the data back with the version it started
   from, and the server decides what this user may change. Sign-in, sign-out and
   passwords go through the server. Demo-only parts are removed. */
Object.assign(I18N.he,{'login.notHttps':'הכתובת נפתחה ב-HTTP, ובה הדפדפן לא שומר את הכניסה. צריך לפתוח אותה ב-HTTPS: {u}','srv.loginBad':'שם המשתמש או הסיסמה לא נכונים.','srv.denied':'אין לך הרשאה לשינוי הזה. הנתונים חזרו למצב שבשרת.',
 'srv.offline':'אין חיבור לשרת. השינוי יישלח כשהחיבור יחזור.','srv.reload':'הנתונים התעדכנו בשרת. הדף נטען מחדש.',
 'srv.testBtn':'שליחת מייל בדיקה','srv.testOk':'מייל הבדיקה נשלח אל {to} דרך {s}.','srv.testFail':'השליחה נכשלה: {e}',
 'srv.testMail.s':'מייל בדיקה מ-{org}','srv.testMail':'אם המייל הזה הגיע, שרת המייל מוגדר נכון.','srv.noMail':'אין כתובת מייל לשליחה.',
 'srv.big':'הקובץ גדול מדי לשמירה בשרת.','srv.slow':'יותר מדי שמירות בבת אחת. השינוי יישמר בעוד כמה שניות.','srv.saveFail':'השמירה בשרת נכשלה. נסה שוב.',
 'smtp.note':'המיילים יוצאים דרך השרת שמוגדר כאן. עד שמגדירים שרת, המיילים מחכים בתור ויוצאים ברגע שיש שרת. הסיסמה נשמרת מוצפנת ולא מוצגת שוב.',
 'smtp.passSet':'שמורה סיסמה. השאר ריק כדי לא לשנות אותה.','demo.bar':'תצוגה','srv.selfDelOff':'הארגון לא מאפשר למחוק חשבון לבד. פנה למנהל.',
 'ev.backup':'גיבוי נשמר: {x}','ev.install':'המערכת הותקנה','ev.denied':'השרת סירב לשינוי: {x}','ev.logout':'יציאה','ev.mailTest':'נשלח מייל בדיקה אל {x}'});
Object.assign(I18N.en,{'login.notHttps':'This address was opened over HTTP, where the browser does not keep the sign-in. Open it over HTTPS: {u}','srv.loginBad':'The user name or password is wrong.','srv.denied':'You are not allowed to make this change. The data is back to what the server has.',
 'srv.offline':'No connection to the server. The change will be sent when the connection is back.','srv.reload':'The data changed on the server. Reloading the page.',
 'srv.testBtn':'Send a test email','srv.testOk':'The test email was sent to {to} through {s}.','srv.testFail':'Sending failed: {e}',
 'srv.testMail.s':'Test email from {org}','srv.testMail':'If this email arrived, the mail server is set up correctly.','srv.noMail':'There is no email address to send to.',
 'srv.big':'The file is too big to save on the server.','srv.slow':'Too many saves at once. The change will be saved in a few seconds.','srv.saveFail':'Saving on the server failed. Try again.',
 'smtp.note':'Email goes out through the server set here. Until a server is set, emails wait in the queue and go out once there is one. The password is stored encrypted and is not shown again.',
 'smtp.passSet':'A password is saved. Leave empty to keep it.','demo.bar':'Display','srv.selfDelOff':'The organization does not let people delete their own account. Ask a manager.',
 'ev.backup':'Backup saved: {x}','ev.install':'The system was installed','ev.denied':'The server refused a change: {x}','ev.logout':'Signed out','ev.mailTest':'Test email sent to {x}'});

function canIn(perm,unit){const sc=scopeUnits(S.me,perm);return sc==='all'||!!(sc&&sc.has&&sc.has(unit))}
var SRV={v:window.__SRV.v,busy:false,again:false,timer:null,fail:0,snap:{},
 api(path,opt){opt=opt||{};return fetch(path,Object.assign({credentials:'same-origin',headers:Object.assign({'Content-Type':'application/json','X-Kohai':'1'},opt.h||{})},opt))},
 queue(){if(!S.me)return;this.dirty=true;clearTimeout(this.timer);this.timer=setTimeout(()=>{this.timer=null;this.push()},120)},
 /* before leaving the page: send what is waiting, and wait for the answer */
 async flush(){const t0=Date.now();while((this.timer||this.busy||this.again)&&Date.now()-t0<5000){if(this.timer&&!this.busy){clearTimeout(this.timer);this.timer=null;await this.push()}else await new Promise(r=>setTimeout(r,40))}},
 /* the parts of D as the server last sent them, to send back only what changed */
 shot(keys){(keys||Object.keys(D)).forEach(k=>{this.snap[k]=JSON.stringify(D[k])})},
 apply(d,v){D=d;this.v=v;this.snap={};this.clean();this.shot()},
 /* only what changed arrives: a whole part, records by id ($ids, $upd), or keys of a map ($sub, $del) */
 patch(P,gone,v){Object.keys(P).forEach(k=>{const x=P[k];
   if(x&&typeof x==='object'&&!Array.isArray(x)&&x.$ids){const map={};(Array.isArray(D[k])?D[k]:[]).forEach(r=>{if(r&&r.id!==undefined)map[r.id]=r});Object.assign(map,x.$upd||{});D[k]=x.$ids.map(id=>map[id]).filter(Boolean)}
   else if(x&&typeof x==='object'&&!Array.isArray(x)&&x.$sub){const o=Object.assign({},(D[k]&&typeof D[k]==='object')?D[k]:{},x.$sub);(x.$del||[]).forEach(z=>delete o[z]);D[k]=o}
   else D[k]=x});
  (gone||[]).forEach(k=>delete D[k]);this.v=v;this.clean();this.shot(Object.keys(P))},
 path(){PATH.length=0;(D.path||[]).forEach(x=>PATH.push(x))},
 clean(){if(typeof PATH!=='undefined')this.path();D.votes=D.votes||{};D.solved=D.solved||{};D.marks=D.marks||{};D.misses=D.misses||[];D.audit=D.audit||[]},
 idle(){const a=document.activeElement;return !M&&!(a&&/^(INPUT|TEXTAREA|SELECT)$/.test(a.tagName))},
 changed(){const P={};Object.keys(D).forEach(k=>{const s=JSON.stringify(D[k]);if(s!==this.snap[k])P[k]=D[k]});return P},
 got(j,ok){if(j.D)this.apply(j.D,j.v);else if(j.P)this.patch(j.P,j.gone,j.v)},
 async push(){if(this.busy){this.again=true;return}this.busy=true;this.dirty=false;let r,j;const P=this.changed();
  if(!Object.keys(P).length){this.busy=false;return}
  try{r=await this.api('/api/state',{method:'POST',body:JSON.stringify({base:this.v,D:P,partial:1})});j=await r.json().catch(()=>({}))}
  catch(e){this.busy=false;this.fail++;toast(t('srv.offline'));setTimeout(()=>this.push(),Math.min(30000,2000*this.fail));return}
  this.busy=false;this.fail=0;
  if(r.status===429){toast(t('srv.slow'));setTimeout(()=>this.push(),1000*Math.min(60,+r.headers.get('Retry-After')||10));return}  /* kept, sent again */
  /* 409: the server no longer has the version this page started from (restart, another tab saved many times).
     401: the session ended. In both cases the change is kept: rebased on fresh data and sent again,
     or kept in the browser until the person is signed in again */
  if(r.status===409){if(this.rebased<2&&await this.rebase()){this.rebased++;this.push()}else{this.keep();toast(t('srv.reload'));setTimeout(()=>location.reload(),900)}return}
  if(r.status===401){this.keep();toast(t('srv.signedOut'));setTimeout(()=>location.reload(),1400);return}
  this.rebased=0;
  if(j.gone===true){location.href=location.pathname;return}
  if(D.waiting&&((j.D&&!j.D.waiting)||(j.gone&&j.gone.includes&&j.gone.includes('waiting')))){location.reload();return}  /* the new password is set: load everything */
  if(r.status===413){toast(t('srv.big'))}
  if(this.dirty&&r.ok)this.again=true;  /* something changed while this save was on its way: keep it, send again */
  if(j.D||j.P){if(!r.ok){if(M)closeModal();this.got(j);render()}else if(!this.again&&this.idle()){this.got(j);render()}}
  if(r.status===403)toast(srvDenied(j.errors));else if(!r.ok&&r.status!==413)toast(t('srv.saveFail'));
  if(this.again){this.again=false;this.push()}},
 async poll(){if(!S.me||this.busy||this.again||document.hidden||!this.idle())return;
  try{const r=await this.api('/api/state?have='+this.v,{h:{'X-Kohai-Poll':'1'}});if(r.status===401){this.keep();location.reload();return}const j=await r.json();
   /* a change made while this answer was on its way is not overwritten by it */
   if((j.D||j.P)&&!this.busy&&!this.timer&&!this.again&&this.idle()&&!Object.keys(this.changed()).length){const y=scrollY;this.got(j);render();scrollTo(0,y)}}catch(e){}}
};
/* ---- keeping work that the server could not take (B1) ----
   mine(): what this page changed, with the part as the server last sent it.
   merge(): puts my changes on top of fresh data from the server, record by record, so changes of
   others in the same part stay. Records with an id are matched by id; a list without ids that only
   grew at one end gets the new items at the same end; a map gets my keys; anything else is mine. */
const jeq=(a,b)=>JSON.stringify(a)===JSON.stringify(b);
const isObj=x=>x&&typeof x==='object'&&!Array.isArray(x);
const byIds=a=>Array.isArray(a)&&a.every(r=>isObj(r)&&r.id!==undefined&&r.id!==null);
function srvMerge(old,mine,fresh){
 if(jeq(old,mine))return fresh;
 if(old===undefined||fresh===undefined)return mine;
 if(Array.isArray(mine)&&Array.isArray(old)){const F=Array.isArray(fresh)?fresh.slice():[];
  if(byIds(mine)&&byIds(old)&&byIds(F)){
   const O={},Mi={};old.forEach(r=>O[r.id]=r);mine.forEach(r=>Mi[r.id]=r);
   let out=F.filter(r=>!(O[r.id]&&!Mi[r.id]));  /* removed by me */
   mine.forEach((r,i)=>{const at=out.findIndex(x=>x.id===r.id);
    if(!O[r.id]){if(at<0)out.splice(Math.min(i,out.length),0,r)}  /* added by me, at the same place */
    else if(!jeq(O[r.id],r)&&at>=0)out[at]=srvMerge(O[r.id],r,out[at])});  /* changed by me; gone at the server: stays gone */
   return out}
  /* already there: the same item, or the server's copy of it with fields it adds at the end (who wrote it) */
  const n=old.length,had=x=>F.some(y=>jeq(y,x)||(Array.isArray(x)&&Array.isArray(y)&&y.length>x.length&&jeq(y.slice(0,x.length),x))),seen={has:x=>had(JSON.parse(x))};
  if(mine.length>=n&&jeq(mine.slice(0,n),old))return F.concat(mine.slice(n).filter(x=>!seen.has(JSON.stringify(x))));  /* added at the end */
  if(mine.length>=n&&jeq(mine.slice(mine.length-n),old))return mine.slice(0,mine.length-n).filter(x=>!seen.has(JSON.stringify(x))).concat(F);  /* at the start */
  return mine}
 if(isObj(mine)&&isObj(old)){const out=isObj(fresh)?Object.assign({},fresh):{};
  new Set([...Object.keys(old),...Object.keys(mine)]).forEach(k=>{
   if(!(k in mine)){if(k in old&&jeq(old[k],out[k]))delete out[k]}
   else if(!jeq(old[k],mine[k]))out[k]=srvMerge(old[k],mine[k],out[k])});
  return out}
 return mine}
Object.assign(SRV,{rebased:0,PEND:KEY+'-pending',
 mine(){const old={},mine={};Object.keys(D).forEach(k=>{const s=JSON.stringify(D[k]);if(s!==this.snap[k]){mine[k]=D[k];old[k]=this.snap[k]===undefined?null:JSON.parse(this.snap[k])}});return {old,mine}},
 onto(fresh,v,ch){this.apply(fresh,v);Object.keys(ch.mine).forEach(k=>{const o=ch.old[k]===null?undefined:ch.old[k];D[k]=srvMerge(o,ch.mine[k],D[k])})},
 async rebase(){const ch=this.mine();let r,j;
  try{r=await this.api('/api/state');if(!r.ok)return false;j=await r.json()}catch(e){return false}
  if(!j.D)return false;this.onto(j.D,j.v,ch);if(!M)render();return true},
 /* the session ended or the page must load again: what was not saved waits in this browser, for this person only */
 keep(){if(!S.me)return;const ch=this.mine();if(!Object.keys(ch.mine).length)return;
  try{localStorage.setItem(this.PEND,JSON.stringify({u:S.me,at:Date.now(),old:ch.old,mine:ch.mine}))}catch(e){}},
 restore(){let x;try{x=JSON.parse(localStorage.getItem(this.PEND)||'null')}catch(e){}
  if(!x)return;if(Date.now()-x.at>7*86400000){localStorage.removeItem(this.PEND);return}
  if(!S.me||x.u!==S.me||D.waiting)return;  /* another person signed in here: it waits for its owner */
  localStorage.removeItem(this.PEND);this.onto(D,this.v,{old:x.old,mine:x.mine});
  if(!Object.keys(this.changed()).length)return;  /* it reached the server after all */
  /* the server checks it like any save; the page shows it now and sends it */
  this.dirty=true;setTimeout(()=>{this.push();toast(t('srv.restored'))},300)}});
Object.assign(I18N.he,{'srv.signedOut':'החיבור נותק. השינוי שמור בדפדפן ויישלח אחרי שתיכנס שוב.','srv.restored':'השינוי שלא נשמר לפני הניתוק נשלח עכשיו.'});
Object.assign(I18N.en,{'srv.signedOut':'You were signed out. The change is kept in this browser and will be sent after you sign in again.','srv.restored':'The change that was not saved before you were signed out is sent now.'});
SRV.shot();
SRV.restore();
setInterval(()=>SRV.poll(),15000);
document.addEventListener('visibilitychange',()=>{if(!document.hidden)SRV.poll()});

/* sign-in and sign-out through the server */
doLogin=async function(){const name=$('lu').value.trim(),pw=$('lp').value;
 if(!name||!pw){S.loginErr=t('srv.loginBad');render();return}
 let r,j;try{r=await SRV.api('/api/auth/login',{method:'POST',body:JSON.stringify({username:name,password:pw})});j=await r.json()}
 catch(e){S.loginErr=t('srv.offline');render();return}
 if(j.ok){DIRTY.page=DIRTY.modal=false;location.reload();return}
 const er=j.error||{key:'srv.loginBad',vars:{}};S.loginErr=t(er.key,er.vars||{});render();const p=$('lp');if(p)p.focus()};
logout=async function(){await SRV.flush();try{localStorage.removeItem(SRV.PEND)}catch(e){}try{await SRV.api('/api/auth/logout',{method:'POST',body:'{}'})}catch(e){}
 const l=lookOf();S.guest={lang:l.lang,theme:l.theme,mode:l.mode};try{localStorage.setItem(KEY+'-ui',JSON.stringify({view:S.view,guest:S.guest}))}catch(e){}
 location.href=location.pathname};
resetDemo=function(){location.reload()};

/* the login page without the demo accounts, and without public sign-up (not in this version) */
loginView=(function(prev){return function(){const h=prev();const box=document.createElement('div');box.innerHTML=h;
 box.querySelectorAll('.card').forEach((c,i)=>{if(i>0)c.remove()});
 box.querySelectorAll('[onclick^="joinModal"]').forEach(b=>{const row=b.parentElement;if(row)row.remove()});
 return box.innerHTML}})(loginView);

/* the mail server form: password, and a real test */
saveSmtp=(function(prev){return function(){const w=$('sW');const pw=w?w.value:'';if(pw)D.org.smtpPass=pw;prev();}})(saveSmtp);
async function testMail(){const b=$('srvTest');if(b)b.disabled=true;let j={};
 try{const r=await SRV.api('/api/admin/mail/test',{method:'POST',body:'{}'});j=await r.json()}catch(e){j={ok:false,error:t('srv.offline')}}
 if(b)b.disabled=false;if(!j.ok&&/no mail server/.test(String(j.error||'')))j.error=t('srv.noMail');toast(j.ok?t('srv.testOk',{to:j.to,s:j.server}):t('srv.testFail',{e:j.error?t(j.error)!==j.error?t(j.error):j.error:'?'}))}
(function(){const prevRender=render;render=function(){prevRender();
 const sb=document.querySelector('button[onclick="saveSmtp()"]');
 if(sb&&!$('srvTest')){const b=document.createElement('button');b.className='btn sm line';b.id='srvTest';b.type='button';b.innerHTML=ms('outgoing_mail')+t('srv.testBtn');b.onclick=testMail;sb.after(b)}
 const w=$('sW');if(w&&D.org.smtpPassSet&&!w.placeholder)w.placeholder=t('smtp.passSet');
 document.querySelectorAll('.picker .asgrp,.picker > .lbl').forEach(x=>x.remove());
 document.querySelectorAll('.picker button[onclick="resetDemo()"]').forEach(x=>x.parentElement.remove())}})();
/* switching to another user without signing in is a demo tool, not part of a real system */
demoAs=function(){};
/* the sample notifications belong to the demo; real notifications come in a later stage */
myNotes=function(){return []};

/* demo content is not shipped with a real organization */
POSTS.length=0;PUB.length=0;GAPS.length=0;SRV.path();
[ANS,COMMENTS,ACC].forEach(o=>Object.keys(o).forEach(k=>delete o[k]));

/* the email page previews every template with sample people. A real organization
   may not have them, so the preview borrows sample ones for the moment it draws. */
mailData=(function(prev){return function(k,L){
 const he=L==='he',sv={D,path:PATH.length,ans:ANS.q1};
 const fake=(id,u,d,e)=>({id,username:u,display:d,email:e,units:[],lang:L});
 const add=[['p3','yossi',he?'יוסי כהן':'Yossi Cohen','yossi@example.com'],['p6','ron',he?'רון אדלר':'Ron Adler','ron@example.com'],['p4','noa',he?'נועה ברק':'Noa Barak','noa@example.com']]
  .filter(x=>!D.users.some(u=>u.id===x[0])).map(x=>fake(...x));
 const q1=(D.extra||[]).some(p=>p.id==='q1')?[]:[{id:'q1',type:'question',title:he?'קורא כרטיסים לא מזוהה אחרי עדכון':'Card reader not detected after an update',by:'',tags:[]}];
 const un=(D.units||[]).some(x=>x.id==='u2')?[]:[{id:'u2',name:{he:'צוות שטח',en:'Field team'},parent:null}];
 try{D=Object.assign({},D,{users:[...D.users,...add],extra:[...q1,...(D.extra||[])],units:[...(D.units||[]),...un]});
  while(PATH.length<5)PATH.push({id:'smp'+PATH.length,stage:'week',kind:'task',he:'להתקין מדפסת רשת בעמדה ולצלם את דף הניסיון',en:'Install a network printer at a desk and photo the test page'});
  if(!ANS.q1)ANS.q1=[{id:'smpa',text:he?'במנהל ההתקנים מחזירים את הדרייבר של היצרן, ואז חוסמים את העדכון.':'In Device Manager, roll back to the vendor driver, then block the update.'}];
  return prev(k,L)}
 finally{D=sv.D;PATH.length=sv.path;if(sv.ans)ANS.q1=sv.ans;else delete ANS.q1}}})(mailData);

/* temporary passwords: 4 random groups, much harder to guess than the demo's short form */
genPw=function(){const A='ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789',a=new Uint32Array(16);crypto.getRandomValues(a);
 return [0,1,2,3].map(g=>[0,1,2,3].map(i=>A[a[g*4+i]%A.length]).join('')).join('-')};

/* deleting your own account is done by the server, in one step */
deleteMe=(function(prev){return function(){prev();if(!M)return;
 M.onSave=()=>{const v=$('delU').value.trim();if(v!==me().username)return fe('delU',t('gd.typeWrong'));
  SRV.api('/api/me/delete',{method:'POST',body:JSON.stringify({username:v})}).then(r=>r.json()).then(j=>{
   if(j.ok){toast(t('gd.deleted'));setTimeout(()=>{location.href=location.pathname},700)}else fe('delU',t(j.error||'srv.saveFail'))})
   .catch(()=>toast(t('srv.offline')));return false}}})(deleteMe);

/* changes from others wait while a window is open, and arrive when it closes */
closeModal=(function(prev){return function(){prev();setTimeout(()=>SRV.poll(),60)}})(closeModal);

/* ================= server mode: fixes after the security review ================= */
Object.assign(I18N.he,{'srv.tempExpired':'הסיסמה הזמנית פגה אחרי {h} שעות. בקש מהמנהל סיסמה חדשה.',
 'srv.mustChange':'קודם בוחרים סיסמה חדשה.','srv.content':'השרת לא שמר: בטקסט יש {x}. מוחקים את זה ושומרים שוב.',
 'mfa.title':'קוד אימות','mfa.lead':'שלחנו קוד של 6 ספרות למייל שלך. הוא תקף ל-10 דקות.','mfa.code':'הקוד מהמייל',
 'mfa.remember':'לא לבקש קוד במכשיר הזה 30 יום','mfa.go':'אישור','mfa.again':'שליחת קוד חדש','mfa.sent':'נשלח קוד חדש.','mfa.noSend':'לא הצלחנו לשלוח את הקוד: שרת המייל של הארגון לא קיבל אותו. כדאי לפנות למנהל המערכת.',
 'mfa.back':'חזרה לכניסה','srv.mfaBad':'הקוד לא נכון.','srv.mfaExpired':'הקוד פג או שנוסה יותר מדי פעמים. נכנסים שוב.',
 'srv.mfaWait':'נשלחו כבר 3 קודים ב-15 הדקות האחרונות. מחכים קצת ומנסים שוב.','srv.mfaNoMail':'לחשבון אין כתובת מייל לשליחת הקוד. פנה למנהל.',
 'mail.mfa.s':'קוד הכניסה שלך: {code}','mail.mfa':'הקוד לכניסה ל-{org}: {code}\nהוא תקף ל-{m} דקות. אם לא ניסית להיכנס, אפשר להתעלם מהמייל.',
 'mfa.set':'אימות דו-שלבי','mfa.setH':'קוד במייל אחרי הסיסמה. "זכור מכשיר זה" חוסך את הקוד ל-30 יום.',
 'mfa.off':'כבוי','mfa.user':'לבחירת כל אחד','mfa.admins':'למנהלים','mfa.all':'לכולם',
 'mfa.pwNote':'סיסמה קצרה מ-10 תווים מותרת רק כשהאימות הדו-שלבי פועל לכולם.',
 'mfa.mine':'אימות דו-שלבי בחשבון שלי','mfa.mineH':'אחרי הסיסמה יישלח קוד למייל שלך.',
 'graph.sec':'Microsoft 365 (Graph)','graph.tenant':'מזהה הדייר (Tenant ID)','graph.client':'מזהה האפליקציה (Client ID)',
 'graph.secret':'סוד האפליקציה (Client secret)','graph.note':'בלי סיסמת תיבה: אפליקציה רשומה ב-Entra ID עם ההרשאה Mail.Send. כתובת השולח היא התיבה שממנה נשלח.',
 'graph.need':'צריך את שלושת השדות וכתובת שולח.','quiz.fail':'{a} מתוך {b} נכונות. עוברים שוב על המדריך ומנסים שוב.',
 'ev.read':'קריאה: {p}{f}','ev.mfaSent':'נשלח קוד אימות','ev.mfaFail':'קוד אימות שגוי','ev.quizFail':'מבחן לא עבר: {x}'});
Object.assign(I18N.en,{'srv.tempExpired':'The temporary password expired after {h} hours. Ask your manager for a new one.',
 'srv.mustChange':'First choose a new password.','srv.content':'The server did not save it: the text has {x}. Remove it and save again.',
 'mfa.title':'Sign-in code','mfa.lead':'We sent a 6-digit code to your email. It is valid for 10 minutes.','mfa.code':'The code from the email',
 'mfa.remember':'Do not ask for a code on this device for 30 days','mfa.go':'Confirm','mfa.again':'Send a new code','mfa.sent':'A new code was sent.','mfa.noSend':'We could not send the code: the organization\'s mail server did not take it. Contact your system administrator.',
 'mfa.back':'Back to sign-in','srv.mfaBad':'The code is wrong.','srv.mfaExpired':'The code expired or was tried too many times. Sign in again.',
 'srv.mfaWait':'3 codes were already sent in the last 15 minutes. Wait a little and try again.','srv.mfaNoMail':'This account has no email address for the code. Ask a manager.',
 'mail.mfa.s':'Your sign-in code: {code}','mail.mfa':'Your code to sign in to {org}: {code}\nIt is valid for {m} minutes. If you did not try to sign in, you can ignore this email.',
 'mfa.set':'Two-step sign-in','mfa.setH':'A code by email after the password. "Remember this device" skips it for 30 days.',
 'mfa.off':'Off','mfa.user':'Each person chooses','mfa.admins':'Managers','mfa.all':'Everyone',
 'mfa.pwNote':'Passwords shorter than 10 characters are allowed only when two-step sign-in is on for everyone.',
 'mfa.mine':'Two-step sign-in for my account','mfa.mineH':'After the password, a code is sent to your email.',
 'graph.sec':'Microsoft 365 (Graph)','graph.tenant':'Tenant ID','graph.client':'Application (client) ID',
 'graph.secret':'Client secret','graph.note':'No mailbox password: an app registered in Entra ID with the Mail.Send permission. The sender address is the mailbox it sends from.',
 'graph.need':'All three fields and a sender address are needed.','quiz.fail':'{a} of {b} right. Go over the guide again and retry.',
 'ev.read':'Read: {p}{f}','ev.mfaSent':'Sign-in code sent','ev.mfaFail':'Wrong sign-in code','ev.quizFail':'Quiz not passed: {x}'});
Object.assign(ORGDEF,{mfa:'off'});

/* the quiz questions come with the data, and only the server knows the right answers */
SRV.clean=(function(prev){return function(){prev.call(SRV);Object.keys(QUIZ).forEach(k=>delete QUIZ[k]);Object.assign(QUIZ,D.quiz||{})}})(SRV.clean);
SRV.clean();

/* what the server refused, in words */
function srvDenied(errs){errs=errs||[];if(errs.some(e=>String(e).indexOf('code:')===0))return t('chk.code.t')+'. '+t('chk.code');
 {const pw=errs.find(e=>String(e).indexOf('users:pwlen')===0);if(pw){const w=String(pw).split(':')[2];return w?t('pw.why.'+w,{n:Math.max(8,O('pwMin')||10)}):t('srv.pwRule')}}if(errs.includes('users:taken'))return t('srv.taken');
 const c=errs.find(e=>String(e).indexOf('content:')===0);
 if(c)return t('srv.content',{x:t(c.slice(8)+'.t')});if(errs.includes('mustChange'))return t('srv.mustChange');
 /* a value in a shape the server does not take is not a matter of permission */
 if(errs.some(e=>/^invalid:.*(email|mail)/i.test(String(e))))return t('acc.badMail');if(errs.some(e=>String(e).indexOf('invalid:')===0))return t('srv.invalid');
 if(errs.includes('org:mfaNoMail'))return t('srv.mfaNoMail');if(errs.includes('org:pwMin'))return t('srv.pwMin8');if(errs.some(e=>String(e).indexOf('org:')===0))return t('srv.orgBad');return t('srv.denied')}

/* two-step sign-in: the code page after the password */
let MFA=null;
/* the email with the code: when the mail server refuses it or does not answer, the page says so (with no working mail server the page went on saying "we sent a code" and the person waited for nothing) */
function mfaWatch(){const tk=MFA&&MFA.ticket;let n=0;const go=async()=>{if(!MFA||MFA.ticket!==tk||n++>12)return;
 try{const r=await SRV.api('/api/auth/mfa/state',{method:'POST',body:JSON.stringify({ticket:tk})});const j=await r.json();
  if(j.state==='failed'){if(MFA&&MFA.ticket===tk){MFA.err=t('mfa.noSend');render()}return}if(j.state==='sent')return}catch(e){}setTimeout(go,2500)};setTimeout(go,1500)}
doLogin=(function(prev){return async function(){const name=$('lu').value.trim(),pw=$('lp').value;
 if(!name||!pw){S.loginErr=t('srv.loginBad');render();return}
 const keep=!!($('lrm')&&$('lrm').checked);
 let r,j;try{r=await SRV.api('/api/auth/login',{method:'POST',body:JSON.stringify({username:name,password:pw,remember:keep})});j=await r.json()}
 catch(e){S.loginErr=t('srv.offline');render();return}
 if(j.ok){if(!j.mustChange)await kSaveCred(name,pw);DIRTY.page=DIRTY.modal=false;location.reload();return}
 if(j.mfa){if(j.lang==='he'||j.lang==='en')S.guest.lang=j.lang;MFA={ticket:j.ticket,err:'',keep,cred:[name,pw],app:j.via==='app'};S.loginErr='';render();const c=$('mfaC');if(c)c.focus();if(!MFA.app)mfaWatch();return}
 const er=j.error||{key:'srv.loginBad',vars:{}};S.loginErr=t(er.key,er.vars||{});render();const u=$('lu');if(u&&!u.value)u.value=name;const p=$('lp');if(p)p.focus()}})(doLogin);
/* saved passwords, as in other sites (after signing in, the browser offers to save the password
   (Credential Management API, Chrome and Edge; other browsers use their own form detection), and on the sign-in page it
   offers a saved one. Any failure is quiet: signing in by hand always works. */
async function kSaveCred(id,password){try{if(window.PasswordCredential&&navigator.credentials)await navigator.credentials.store(new PasswordCredential({id,password,name:id}))}catch(e){}}
let kCredAsked=false;
/* the temporary password is not saved; the new one is, once it is chosen */
doPw=(function(prev){return function(){const u=me(),a=$('p1')?$('p1').value:'';const was=u&&u.mustChange;prev();
 /* saved only once the server took it (a password the server refused was saved) */
 if(was&&u&&!u.mustChange&&a)(async()=>{try{await SRV.flush();const j=await SRV.api('/api/me').then(r=>r.json());if(j&&j.ok&&!j.mustChange)kSaveCred(u.username,a)}catch(e){}})()}})(doPw);
async function kOfferCred(){if(kCredAsked||!window.PasswordCredential||!navigator.credentials||!$('lu'))return;kCredAsked=true;
 try{const c=await navigator.credentials.get({password:true,mediation:'required'});if(c&&c.password&&$('lu')&&$('lp')&&!$('lu').value){$('lu').value=c.id;$('lp').value=c.password;doLogin()}}catch(e){}}
async function doMfa(){const code=($('mfaC').value||'').replace(/\D/g,'');if(code.length!==6){MFA.err=t('srv.mfaBad');render();return}
 let j={};try{const r=await SRV.api('/api/auth/mfa',{method:'POST',body:JSON.stringify({ticket:MFA.ticket,code,remember:$('mfaR').checked,keep:!!MFA.keep})});j=await r.json()}catch(e){j={error:{key:'srv.offline'}}}
 if(j.ok){if(MFA&&MFA.cred&&!j.mustChange)await kSaveCred(MFA.cred[0],MFA.cred[1]);DIRTY.page=DIRTY.modal=false;location.reload();return}const k=(j.error||{}).key||'srv.mfaBad';if(k==='srv.mfaExpired'){MFA=null;S.loginErr=t(k)}else MFA.err=t(k);render();const c=$('mfaC');if(c)c.focus()}
async function mfaAgain(){let j={};try{const r=await SRV.api('/api/auth/mfa/resend',{method:'POST',body:JSON.stringify({ticket:MFA.ticket})});j=await r.json()}catch(e){}
 if(j.ok){MFA.err='';toast(t('mfa.sent'));mfaWatch()}else{const k=(j.error||{}).key||'srv.mfaWait';if(k==='srv.mfaExpired'){MFA=null;S.loginErr=t(k)}else MFA.err=t(k)}render()}
loginView=(function(prev){return function(){const h0=prev();
 /* "remember me": without it, the session ends after 2 hours without activity and when the browser closes */
 const h=MFA?h0:h0.replace(/(<button[^>]*onclick="doLogin\(\)")/,`<label class="tcheck" style="margin:10px 0 2px"><input type="checkbox" id="lrm">${t('login.keep')}</label><p class="small muted" style="margin:0 0 8px">${t('login.keepH')}</p>$1`);
 if(!MFA)return h;const box=document.createElement('div');box.innerHTML=h;
 const card=box.querySelector('.card');if(!card)return h;const head=card.firstElementChild?card.firstElementChild.outerHTML:'';
 card.innerHTML=head+`<h3 style="margin:8px 0 4px">${t('mfa.title')}</h3><p class="small muted">${t(MFA.app?'mfa.leadApp':'mfa.lead')}</p>
  <label for="mfaC">${t(MFA.app?'mfa.codeApp':'mfa.code')}</label><input id="mfaC" dir="ltr" inputmode="numeric" autocomplete="one-time-code" maxlength="6" onkeydown="if(event.key==='Enter')doMfa()">
  <div class="err" id="mfaE">${esc(MFA.err||'')}</div>
  <label class="tcheck" style="margin-top:8px"><input type="checkbox" id="mfaR">${t('mfa.remember')}</label>
  <button class="btn" style="width:100%;margin-top:12px" onclick="doMfa()">${ms('verified_user')}${t('mfa.go')}</button>
  <div style="display:flex;gap:8px;justify-content:space-between;margin-top:10px;flex-wrap:wrap">${MFA.app?'<span></span>':`<button class="btn sm line" onclick="mfaAgain()">${ms('forward_to_inbox')}${t('mfa.again')}</button>`}<button class="btn sm ghost" onclick="MFA=null;render()">${t('mfa.back')}</button></div>`;
 return box.innerHTML}})(loginView);

/* the organization settings: two-step sign-in, and Microsoft 365 for mail */
siteSettings=(function(prev){return function(){let h=prev();const lab=t('set.pwMin');const i=h.indexOf(lab);if(i<0)return h;
 const at=h.lastIndexOf('<div class="setrow',i);if(at<0)return h;
 const add=row(t('mfa.set'),t('mfa.setH'),pick(O('mfa'),['off','user','admins','all'],"setOrg('mfa','$')",v=>t('mfa.'+v)))+
  (O('pwMin')<10&&O('mfa')!=='all'?`<div class="warnbox">${ms('error',1)}<span>${t('mfa.pwNote')}</span></div>`:`<p class="small muted" style="margin:4px 0 0">${t('mfa.pwNote')}</p>`);
 return h.slice(0,at)+add+h.slice(at)}})(siteSettings);
saveSmtp=(function(prev){return function(){const sel=$('sS');if(sel&&sel.value==='graph'){
  const tn=$('gT').value.trim(),cl=$('gC').value.trim(),sc=$('gS').value,from=$('sF').value.trim();
  if(!tn||!cl||(!sc&&!D.org.graphSecretSet)||!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(from))return fe('gT',t('graph.need'));
  Object.assign(D.org,{smtpSec:'graph',graphTenant:tn,graphClient:cl,mailFrom:from});if(sc)D.org.graphSecret=sc;log('ev.orgSet',{x:t('graph.sec')});save();render();toast(t('common.saved'));return}
 return prev()}})(saveSmtp);
function graphFields(){const sel=$('sS');if(!sel)return;
 if(![...sel.options].some(o=>o.value==='graph')){const o=document.createElement('option');o.value='graph';o.textContent=t('graph.sec');sel.appendChild(o);if(O('smtpSec')==='graph')sel.value='graph'}
 let box=$('gBox');if(!box){box=document.createElement('div');box.id='gBox';box.className='grid2';box.style.marginTop='10px';
  box.innerHTML=`<p class="small muted" style="grid-column:1/-1;margin:0">${t('graph.note')}</p><div><label for="gT">${t('graph.tenant')}</label><input id="gT" dir="ltr" value="${esc(O('graphTenant')||'')}"></div><div><label for="gC">${t('graph.client')}</label><input id="gC" dir="ltr" value="${esc(O('graphClient')||'')}"></div><div><label for="gS">${t('graph.secret')}</label><input id="gS" type="password" dir="ltr" autocomplete="new-password" placeholder="${D.org.graphSecretSet?t('smtp.passSet'):''}"></div>`;
  const grid=sel.closest('.grid2');if(grid)grid.after(box)}
 const show=sel.value==='graph';box.style.display=show?'':'none';['sH','sP','sU','sW'].forEach(id=>{const e=$(id);if(e&&e.parentElement)e.parentElement.style.display=show?'none':''});
 sel.onchange=graphFields}

/* my own two-step setting, when the organization leaves it to each person */
function mfaMine(){if(O('mfa')!=='user'||!me()||S.site!=='me'||S.post||S.metab!=='settings'||$('mfaMine'))return;const first=document.querySelector('.setsec');if(!first)return;
 const sec=document.createElement('section');sec.className='panel glass setsec';sec.id='mfaMine';
 sec.innerHTML=`<h4>${ms('verified_user')}${t('mfa.mine')}</h4>${sw(me().mfa,"me().mfa=this.checked?1:0;save()",t('mfa.mine'),t('mfa.mineH'))}`;first.before(sec)}

/* passing a quiz: the server checks the answers */
quizModal=function(it){const u=me();const L=S.L==='he'?'he':'en';if(!QUIZ[it.id])return;
 const qs=QUIZ[it.id].map((q,i)=>({i,q:q[L],opts:q.o[L].map((txt,k)=>({k,txt}))}));
 QZ={id:it.id,qs,pick:{},wrong:[]};
 openModal(`${ms('quiz')} ${esc(pathTitle(it))}`,()=>`${QZ.msg?`<div class="warnbox">${ms('error',1)}<span>${QZ.msg}</span></div>`:''}<p class="small muted">${t('pf.quizLead',{n:QZ.qs.length})}</p>${QZ.qs.map((q,n)=>`<fieldset class="qz ${QZ.wrong.includes(q.i)?'bad':''}"><legend dir="auto">${n+1}. ${esc(q.q)}</legend>${q.opts.map(o=>`<label class="qopt"><input type="radio" name="qz${q.i}" value="${o.k}" ${QZ.pick[q.i]===o.k?'checked':''} onchange="QZ.pick[${q.i}]=${o.k}"><span dir="auto">${esc(o.txt)}</span></label>`).join('')}<div class="err">${QZ.wrong.includes(q.i)?t('pf.wrong'):''}</div></fieldset>`).join('')}`,
  ()=>{const miss=QZ.qs.filter(q=>QZ.pick[q.i]===undefined);if(miss.length){$('mErr').innerHTML=t('pf.answerAll');return false}
   const picks=QZ.qs.map(q=>QZ.pick[q.i]);
   SRV.api('/api/onboard/quiz',{method:'POST',body:JSON.stringify({item:it.id,picks})}).then(r=>r.json()).then(j=>{
    if(j.D){SRV.apply(j.D,j.v)}
    if(j.ok){closeModal();render();toast(t('pf.passed'))}
    else if(j.error==='quiz:wait'){QZ.msg=t('quiz.wait',{m:j.m||10});renderModal()}
    else{QZ.wrong=j.wrong||[];QZ.msg=t('quiz.fail',{a:j.right||0,b:j.n||QZ.qs.length});renderModal()}}).catch(()=>toast(t('srv.offline')));
   return false});
 M.yes=t('pf.check');renderModal()};

/* who read which post goes to the log (privacy regulation 10) */
openPost=(function(prev){return function(id){try{if(S.me)SRV.api('/api/seen',{method:'POST',body:JSON.stringify({post:id})}).catch(()=>{})}catch(e){}return prev(id)}})(openPost);

/* keyboard and screen readers: every clickable thing can be reached with Tab and has a name */
const A11Y_NATIVE=/^(BUTTON|A|INPUT|SELECT|TEXTAREA|LABEL|SUMMARY|OPTION)$/;
function a11y(){
 document.querySelectorAll('[onclick]').forEach(e=>{if(A11Y_NATIVE.test(e.tagName)||e.closest('button,a'))return;
  const oc=e.getAttribute('onclick')||'';if(/^\s*event\.stopPropagation\(\);?\s*$/.test(oc))return;
  if(e.querySelector('button,a,input,select,textarea,[tabindex]')){
   /* a card with buttons inside: its title is the keyboard way in, so controls are not nested */
   const h=e.querySelector('h1,h2,h3,h4,.title,.pt');if(h&&!h.hasAttribute('tabindex')){h.tabIndex=0;h.setAttribute('role','link');h.dataset.opens='1'}
   return}
  if(!e.hasAttribute('tabindex'))e.tabIndex=0;if(!e.getAttribute('role'))e.setAttribute('role','button')});
 document.querySelectorAll('input:not([type=hidden]):not([type=radio]):not([type=checkbox]),select,textarea').forEach(el=>{
  if((el.labels&&el.labels.length)||el.getAttribute('aria-label')||el.getAttribute('aria-labelledby'))return;
  let lab=null;for(const n of [el,el.parentElement]){if(!n)continue;let p=n.previousElementSibling;while(p&&p.tagName!=='LABEL')p=p.previousElementSibling;if(p){lab=p;break}}
  if(lab&&!lab.htmlFor&&!lab.querySelector('input,select,textarea')){if(!el.id)el.id='f'+Math.random().toString(36).slice(2,9);lab.htmlFor=el.id}
  else if(el.placeholder)el.setAttribute('aria-label',el.placeholder);
  else{const s=el.closest('.setrow,div');const b=s&&s.querySelector('b');if(b)el.setAttribute('aria-label',b.textContent.trim())}});
 const lu=$('lu');if(lu&&document.activeElement===document.body&&!matchMedia('(pointer:coarse)').matches)lu.focus()}
document.addEventListener('keydown',e=>{const x=e.target;if(!(e.key==='Enter'||e.key===' ')||!x||!x.getAttribute)return;
 if(x.getAttribute('role')==='button'&&x.hasAttribute('onclick')&&!A11Y_NATIVE.test(x.tagName)){e.preventDefault();x.click()}
 else if(x.dataset&&x.dataset.opens){const c=x.closest('[onclick]');if(c){e.preventDefault();c.click()}}});
(function(){const st=document.createElement('style');st.textContent=
 '.tag[data-t],.tag[onclick]{min-height:24px;display:inline-flex;align-items:center}'+
 '@media (pointer:coarse){.tag{min-height:28px;display:inline-flex;align-items:center}}'+
 '.aud{color:inherit!important;opacity:.85}'+
 '[role=button]:focus-visible{outline:2px solid var(--primary);outline-offset:2px}';document.head.appendChild(st)})();
(function(){const prevRender=render;render=function(){prevRender();try{graphFields();mfaMine();a11y()}catch(e){}}})();

/* free text never carries code: the live check while writing says so, the server refuses it anyway */
Object.assign(I18N.he,{'chk.code.t':'קוד או תגית HTML','chk.code':'המערכת לא שומרת תגיות HTML, קישורי javascript או תווים שהופכים כיוון טקסט. כותבים את זה במילים.',
 'srv.taken':'שם המשתמש או המייל כבר שייכים לחשבון אחר.','srv.pwRule':'הסיסמה לא מתאימה: קצרה מדי, נפוצה, או שיש בה את שם המשתמש. בוחרים אחרת.'});
Object.assign(I18N.en,{'chk.code.t':'Code or an HTML tag','chk.code':'The system does not keep HTML tags, javascript links or characters that flip text direction. Write it in words.',
 'srv.taken':'The user name or email already belongs to another account.','srv.pwRule':'This password cannot be used: too short, too common, or it holds the user name. Choose another.'});
const CODE_RE=/<[\/!?]?[A-Za-z]|<!--|(?:java|vb)script\s*:|data\s*:\s*text\/html|[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f\u202a-\u202e\u2066-\u2069]/i;
scan=(function(prev){return function(text,vis){const r=prev(text,vis);if(CODE_RE.test(String(text||'')))r.unshift(['block','chk.code',{}]);return r}})(scan);

/* changing your own password, and the backup state for the administrator */
Object.assign(I18N.he,{'login.keep':'להישאר מחובר','login.keepH':'בלי סימון: יוצאים אחרי זמן בלי פעילות, וכשסוגרים את הדפדפן. במכשיר משותף לא מסמנים.','pwc.title':'החלפת סיסמה','pwc.lead':'הסיסמה החדשה מנתקת את שאר המכשירים שלך, ונשלח לך מייל על השינוי.',
 'pwc.cur':'הסיסמה הנוכחית','pwc.new':'סיסמה חדשה','pwc.again':'שוב את הסיסמה החדשה','pwc.go':'החלפה','pwc.done':'הסיסמה הוחלפה.',
 'srv.pwCurrent':'הסיסמה הנוכחית לא נכונה.','quiz.wait':'אחרי 3 ניסיונות שלא עברו מחכים {m} דקות. בינתיים עוברים שוב על המדריך.',
 'mail.pwChanged.s':'הסיסמה שלך ב-{org} הוחלפה','mail.pwChanged':'הסיסמה של החשבון שלך הוחלפה עכשיו, ושאר המכשירים נותקו. אם זה לא אתה, פנה מיד למנהל המערכת.',
 'bk.late':'הגיבוי האחרון ישן יותר ממה שנקבע בהגדרות.','bk.err':'הגיבוי האחרון נכשל: {e}','bk.never':'עוד לא נשמר גיבוי.',
 'ev.change':'עודכן: {k}','ev.backupFail':'הגיבוי נכשל: {x}'});
Object.assign(I18N.en,{'login.keep':'Stay signed in','login.keepH':'Unchecked: you are signed out after a while without activity, and when the browser closes. Leave it unchecked on a shared device.','pwc.title':'Change password','pwc.lead':'A new password signs out your other devices, and you get an email about it.',
 'pwc.cur':'Current password','pwc.new':'New password','pwc.again':'The new password again','pwc.go':'Change','pwc.done':'The password was changed.',
 'srv.pwCurrent':'The current password is wrong.','quiz.wait':'After 3 tries that did not pass, wait {m} minutes. Meanwhile, go over the guide again.',
 'mail.pwChanged.s':'Your password at {org} was changed','mail.pwChanged':'The password of your account was just changed, and your other devices were signed out. If this was not you, tell the system administrator at once.',
 'bk.late':'The last backup is older than the settings call for.','bk.err':'The last backup failed: {e}','bk.never':'No backup was saved yet.',
 'ev.change':'Updated: {k}','ev.backupFail':'Backup failed: {x}'});
function pwMine(){if(!me()||S.site!=='me'||S.post||S.metab!=='settings'||$('pwMine'))return;const first=document.querySelector('.setsec');if(!first)return;
 const sec=document.createElement('section');sec.className='panel glass setsec';sec.id='pwMine';
 sec.innerHTML=`<h4>${ms('password')}${t('pwc.title')}</h4><p class="small muted" style="margin-top:0">${t('pwc.lead')}</p>
  <div class="grid2"><div><label for="pcC">${t('pwc.cur')}</label><input id="pcC" type="password" autocomplete="current-password" dir="ltr"></div>
  <div><label for="pcN">${t('pwc.new')}</label><input id="pcN" type="password" autocomplete="new-password" dir="ltr"></div>
  <div><label for="pcA">${t('pwc.again')}</label><input id="pcA" type="password" autocomplete="new-password" dir="ltr"></div></div>
  <div class="err" id="pcE"></div><button class="btn sm" style="margin-top:8px" onclick="pwChange()">${ms('save')}${t('pwc.go')}</button>`;
 first.before(sec)}
async function pwChange(){const c=$('pcC').value,n=$('pcN').value,a=$('pcA').value;const e=$('pcE');e.textContent='';
 if(n.length<O('pwMin')){e.textContent=t('pw.shortN',{n:O('pwMin')});return}if(n!==a){e.textContent=t('pw.mismatch');return}
 let j={};try{const r=await SRV.api('/api/me/password',{method:'POST',body:JSON.stringify({current:c,new:n})});j=await r.json()}catch(x){j={error:{key:'srv.offline'}}}
 if(j.ok){['pcC','pcN','pcA'].forEach(id=>$(id).value='');kSaveCred(me().username,n);toast(t('pwc.done'))}else{const er=j.error||{};e.textContent=t(er.key||'srv.saveFail',er.vars||{})}}
function backupNote(){if(!me()||!can('admin')||!$('sS')||$('bkNote'))return;const st=D.status||{};const first=document.querySelector('.setsec');if(!first)return;
 let msg='';if(O('backupWhen')==='off')return;if(st.backupErr)msg=t('bk.err',{e:esc(st.backupErr)});else if(!st.backupAt)msg=t('bk.never');else if(O('backupWhen')!=='off'&&Date.now()/1000-st.backupAt>({day:1,week:7,month:30}[O('backupWhen')]||7)*86400+36*3600)msg=t('bk.late');
 if(!msg)return;const d=document.createElement('div');d.id='bkNote';d.className='warnbox';d.innerHTML=`${ms('error',1)}<span>${msg}</span>`;first.before(d)}
(function(){const prevRender=render;render=function(){prevRender();try{pwMine();backupNote()}catch(e){}}})();

/* display settings: no demo bar in a real system. Language, theme and mode are in Profile; the sign-in page
   has its own language switch, and the choice made there carries into the account (if it has none yet) */
const UIKEY=KEY+'-ui';
(function(){try{const x=JSON.parse(localStorage.getItem(UIKEY)||'{}');if(x.guest)S.guest=Object.assign(S.guest||{},x.guest)}catch(e){}S.view='site'})();
function keepGuest(){try{localStorage.setItem(UIKEY,JSON.stringify({view:'site',guest:S.guest}))}catch(e){}}
pickerBar=function(){return ''};
setLook=(function(prev){return function(f,v){prev(f,v);keepGuest()}})(setLook);
function langSwitch(){const l=lookOf();return `<div class="langsw" role="group" aria-label="Language">${['he','en'].map(x=>`<button type="button" class="${l.lang===x?'on':''}" onclick="setLook('lang','${x}')">${LANG_NAMES[x]}</button>`).join('')}</div>`}
loginView=(function(prev){return function(){return prev().replace('<div class="card glass">','<div class="card glass">'+langSwitch())}})(loginView);
pwView=(function(prev){return function(){return prev().replace('<div class="card glass">','<div class="card glass">'+langSwitch())}})(pwView);
(function(){let done=0;const prevRender=render;render=function(){const u=me();
  if(!done&&u){done=1;let ch=0;['lang','theme','mode'].forEach(f=>{if(S.guest&&S.guest[f]&&(f==='lang'||!u[f]||u[f]==='device')&&u[f]!==S.guest[f]){u[f]=S.guest[f];ch=1}});if(ch)save()}
  prevRender()}})();
(function(){const st=document.createElement('style');st.textContent='.langsw{display:flex;gap:4px;justify-content:flex-end;margin:-4px 0 8px}.langsw button{font:inherit;font-size:13px;border:1px solid var(--line);background:transparent;color:var(--muted);border-radius:8px;padding:4px 10px;cursor:pointer}.langsw button.on{background:var(--tonal);color:var(--on-tonal);border-color:transparent}';document.head.appendChild(st)})();
Object.assign(I18N.he,{'srv.mfaNoMail':'אי אפשר להפעיל אימות דו-שלבי לפני שמגדירים שרת מייל, כי הקודים נשלחים במייל.','srv.pwMin8':'סיסמה של 8 תווים מותרת כשהאימות הדו-שלבי פועל לכולם. קודם מעלים את אורך הסיסמה ל-10, ואז מכבים את האימות.','srv.orgBad':'השרת לא קיבל את ההגדרה הזו.','srv.noMail':'עוד לא הוגדר שרת מייל.',
 'srv.mailS':'דרכו המערכת שולחת מיילים: חשבון חדש, איפוס סיסמה, תחילת חפיפה וקודי כניסה.','mail.lead':'המיילים שהמערכת שולחת. כל אחד מקבל את המייל בשפה שלו.'});
Object.assign(I18N.en,{'srv.mfaNoMail':'Two-step sign-in cannot be turned on before a mail server is set, because the codes go out by email.','srv.pwMin8':'An 8-character password is allowed while two-step sign-in is on for everyone. Raise the length to 10 first, then turn two-step off.','srv.orgBad':'The server did not accept this setting.','srv.noMail':'No mail server is set yet.',
 'srv.mailS':'The system sends email through it: new account, password reset, onboarding start and sign-in codes.','mail.lead':'The emails the system sends. Each person gets the email in their own language.'});
/* leaving the page waits for the save that is on its way (a post was lost when the page changed too soon) */
navTo=function(u){SRV.flush().then(()=>{location.href=u})};
pageBack=(function(prev){return function(){SRV.flush().then(prev)}})(pageBack);
document.addEventListener('click',e=>{const a=e.target.closest&&e.target.closest('a[href]');if(!a||e.defaultPrevented||e.button!==0||e.ctrlKey||e.metaKey||e.shiftKey||a.target==='_blank'||a.hasAttribute('download'))return;
 if(!(SRV.timer||SRV.busy||SRV.again))return;let u;try{u=new URL(a.href,location.href)}catch(x){return}if(u.origin!==location.origin)return;e.preventDefault();navTo(a.href)},false);
addEventListener('pagehide',()=>{if(SRV.busy||SRV.timer)SRV.keep();if(!SRV.timer||!S.me)return;const b=JSON.stringify({base:SRV.v,D:SRV.changed(),partial:1});if(b.length<60000)try{fetch('/api/state',{method:'POST',keepalive:true,credentials:'same-origin',headers:{'Content-Type':'application/json','X-Kohai':'1'},body:b})}catch(e){}});
/* the emails page shows the emails this server sends; the sample unit for the preview */
MAILS.length=0;MAILS.push('welcome','reset','onbStart');
siteEmails=(function(prev){return function(){if(!MAILS.includes(S.mail))S.mail=MAILS[0];return prev()}})(siteEmails);
/* the log: names of the parts in words */
const PARTN={he:{users:'אנשים',assign:'הרשאות',units:'יחידות',regions:'אזורים',roles:'הגדרות תפקידים',cats:'קטגוריות',pcat:'קטגוריה של פרסום',extra:'פרסומים',answers:'תשובות',comments:'תגובות',onboard:'חפיפה',mentor:'חונכים',pnotes:'משימות חפיפה',org:'הגדרות הארגון',path:'מסלול החפיפה',trash:'סל המחזור',over:'עריכת פרסום',logos:'לוגואים למדבקות'},
 en:{users:'people',assign:'roles',units:'units',regions:'regions',roles:'role definitions',cats:'categories',pcat:'post category',extra:'posts',answers:'answers',comments:'comments',onboard:'onboarding',mentor:'mentors',pnotes:'onboarding tasks',org:'organization settings',path:'onboarding path',trash:'trash',over:'post edit',logos:'sticker logos'}};
t=(function(prev){return function(k,v,r){if(k==='ev.change'&&v)v=Object.assign({},v,{k:(PARTN[S.L]||PARTN.en)[v.k]||v.k});return prev(k,v,r)}})(t);
(function(){const st=document.createElement('style');st.textContent='.app{min-height:100vh}.loginwrap{min-height:100vh}';document.head.appendChild(st)})();
render();
Object.assign(I18N.he,{'srv.invalid':'השרת לא קיבל את מה שנכתב באחד השדות. בודקים את הערך ושומרים שוב.'});Object.assign(I18N.en,{'srv.invalid':'The server did not take what was written in one of the fields. Check the value and save again.'});
/* the sign-in page offers a saved password once per page load */
render=(function(prev){return function(){prev();if(!me()&&!MFA&&$('lu'))setTimeout(kOfferCred,300)}})(render);
