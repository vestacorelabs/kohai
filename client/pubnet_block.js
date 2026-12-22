/* ================= the public network as a server of its own =================
   The same page runs on two kinds of server (window.__SRV.kind):
   - org: no public area inside. "Public" goes to the public server's address (Settings), another site with its own
     sign-in. Linking: the browser goes there with a one-time value, the person signs in there and confirms, and
     comes back with a link token. The organization keeps the token and the public name only.
   - public: anyone registers with a personal email, confirms it with a code before the first post, and writes by
     field. The administrator edits the fields. There are no units, onboarding, practice or stickers. */
const KIND=(window.__SRV&&window.__SRV.kind)==='public'?'public':'org';
/* why a password is not taken, in words */
Object.assign(I18N.he,{'pw.why.length':'הסיסמה צריכה {n} תווים לפחות, ועד 64.','pw.why.simple':'בסיסמה צריכים להיות לפחות 3 תווים שונים.',
 'pw.why.common':'הסיסמה הזו מופיעה ברשימת הסיסמאות שדלפו ונפוצות ביותר, ולכן קל לנחש אותה. בוחרים אחרת.',
 'srv.pwRule':'אי אפשר להשתמש בסיסמה הזו: היא קצרה מדי או נפוצה מדי.'});
Object.assign(I18N.en,{'pw.why.length':'The password needs at least {n} characters, and at most 64.','pw.why.simple':'The password needs at least 3 different characters.',
 'pw.why.common':'This password is on the list of the most common leaked passwords, so it is easy to guess. Choose another.',
 'srv.pwRule':'This password cannot be used: it is too short or too common.'});
Object.assign(I18N.he,{
 'pn.regOff':'ההרשמה עוד סגורה: לרשת הזו עוד לא הוגדר שרת מייל, ובלעדיו קוד האישור לא מגיע.','pn.regLink':'אין לך חשבון? הרשמה','pn.regT':'הרשמה לרשת הציבורית','pn.regLead':'נרשמים עם מייל אישי. נשלח אליו קוד, ואחרי האישור אפשר לפרסם.',
 'pn.name':'שם','pn.mail':'מייל אישי','pn.pw2':'אישור סיסמה','pn.company':'חברה','pn.role':'תפקיד','pn.field':'תחום','pn.opt':'לא חובה',
 'pn.regGo':'הרשמה','pn.back':'חזרה לכניסה','pn.pwDiff':'הסיסמאות לא זהות.','pn.pwShort':'לפחות {n} תווים.',
 'pn.vfCode':'הקוד מהמייל',
 'pn.badField':'צריך לבחור תחום.',
 'pub.codeBad':'הקוד לא נכון.','pub.codeOld':'הקוד פג. אפשר לשלוח קוד חדש.','pub.codeWait':'נשלחו יותר מדי קודים. אפשר לנסות שוב בעוד שעה.',
 'pub.slow':'יותר מדי הרשמות מהכתובת הזו. אפשר לנסות שוב בעוד כמה דקות.','pub.badOrg':'כתובת הארגון לא תקינה.','pub.noMail':'אין מייל בחשבון.',
 'acc.moved':'החשבונות הציבוריים עברו לשרת הציבורי. נכנסים אליהם שם.','acc.linkOld':'הקישור פג או שלא התחיל מכאן. מתחילים שוב מהפרופיל.',
 'pn.lkT':'קישור לחשבון בארגון','pn.lkP':'החשבון שלך כאן, {me}, יקושר לחשבון שלך בארגון שבכתובת:','pn.lkSafe':'הארגון יקבל רק את השם שלך כאן. לא את המייל, לא את הסיסמה ולא את הפרסומים.',
 'pn.lkGo':'לקשר ולחזור לארגון','pn.lkNo':'ביטול','pn.lkBad':'הקישור לא שלם. מתחילים אותו מהפרופיל בארגון.','pn.lkHave':'החשבון כבר מקושר לארגון בכתובת {org}. קישור חדש יחליף אותו.',
 'pn.backOrg':'חזרה לארגון','pn.orgT':'חשבון בארגון','pn.orgLine':'מקושר לחשבון בארגון','pn.orgNone':'לא מקושר לארגון. מקשרים מהפרופיל שבאתר של הארגון.','pn.unlink':'ביטול קישור','pn.unlinked':'הקישור בוטל.',
 'pn.goT':'הרשת הציבורית','pn.goP':'הרשת הציבורית היא אתר נפרד עם חשבון משלו, בכתובת {url}. שם נכנסים או נרשמים עם מייל אישי, מאשרים את הקישור וחוזרים לכאן.',
 'pn.goSafe':'מה שנכתב בארגון נשאר בארגון. לאתר הציבורי עובר רק השם שלך כאן, כדי להציג אותו באישור.','pn.goGo':'להמשיך לרשת הציבורית',
 'pn.linked':'החשבון קושר ל-{n} ברשת הציבורית.','pn.myPub':'מקושר ל-{n}','pn.toPub':'לרשת הציבורית','pn.pubT':'חשבון ברשת הציבורית',
 'pn.urlT':'כתובת השרת הציבורי','pn.urlH':'ריק: אין מעבר לרשת הציבורית. למשל https://pub.example.org','pn.urlSave':'שמירה','pn.urlBad':'צריך כתובת שמתחילה ב-https:// או http://',
 'pn.fIcon':'הסמל של התחום','pn.fieldsT':'תחומים','pn.fieldsH':'התחומים בבית ובטופס הפרסום. מספיק שם בשפה אחת.','pn.fAdd':'הוספת תחום','pn.fName':'שם התחום','pn.fUsed':'יש בתחום {n} פרסומים, ולכן אי אפשר למחוק אותו.',
 'pn.fLast':'צריך לפחות תחום אחד.','pn.fDel':'מחיקת התחום','pn.fDup':'כבר יש תחום בשם הזה.','pn.fNeed':'צריך שם לתחום.',
 'mail.verify.s':'קוד לאישור המייל ב-{org}','mail.verify':'זה הקוד לאישור המייל. הוא בתוקף {m} דקות. אם לא נרשמת, אפשר להתעלם מהמייל.',
 'ev.verified':'אישר את המייל','ev.join':'{x} נרשם לרשת הציבורית'});
Object.assign(I18N.en,{
 'pn.regOff':'Signing up is not open yet: this network has no mail server, and without one the confirmation code cannot arrive.','pn.regLink':'No account? Sign up','pn.regT':'Sign up to the public network','pn.regLead':'Sign up with a personal email. A code goes to it, and once confirmed you can post.',
 'pn.name':'Name','pn.mail':'Personal email','pn.pw2':'Confirm password','pn.company':'Company','pn.role':'Role','pn.field':'Field','pn.opt':'optional',
 'pn.regGo':'Sign up','pn.back':'Back to sign-in','pn.pwDiff':'The passwords do not match.','pn.pwShort':'At least {n} characters.',
 'pn.vfCode':'The code from the email',
 'pn.badField':'Choose a field.',
 'pub.codeBad':'The code is wrong.','pub.codeOld':'The code expired. Send a new one.','pub.codeWait':'Too many codes were sent. Try again in an hour.',
 'pub.slow':'Too many sign-ups from this address. Try again in a few minutes.','pub.badOrg':'The organization address is not valid.','pub.noMail':'The account has no email.',
 'acc.moved':'Public accounts moved to the public server. Sign in to them there.','acc.linkOld':'The link expired or did not start here. Start again from your profile.',
 'pn.lkT':'Link to an organization account','pn.lkP':'Your account here, {me}, will be linked to your account at the organization at:','pn.lkSafe':'The organization gets only your name here. Not your email, your password or your posts.',
 'pn.lkGo':'Link and go back','pn.lkNo':'Cancel','pn.lkBad':'This link is not complete. Start it from your profile in the organization.','pn.lkHave':'This account is already linked to the organization at {org}. A new link replaces it.',
 'pn.backOrg':'Back to the organization','pn.orgT':'Organization account','pn.orgLine':'Linked to an organization account','pn.orgNone':'Not linked to an organization. Link it from your profile on the organization site.','pn.unlink':'Unlink','pn.unlinked':'The link was removed.',
 'pn.goT':'The public network','pn.goP':'The public network is a separate site with its own account, at {url}. Sign in or sign up there with a personal email, confirm the link and come back here.',
 'pn.goSafe':'What is written in the organization stays there. Only your name here goes to the public site, to show it in the confirmation.','pn.goGo':'Continue to the public network',
 'pn.linked':'Your account is linked to {n} on the public network.','pn.myPub':'Linked to {n}','pn.toPub':'To the public network','pn.pubT':'Public network account',
 'pn.urlT':'Public server address','pn.urlH':'Empty: no way to the public network. For example https://pub.example.org','pn.urlSave':'Save','pn.urlBad':'The address starts with https:// or http://',
 'pn.fIcon':'The field icon','pn.fieldsT':'Fields','pn.fieldsH':'The fields on the home page and in the post form. A name in one language is enough.','pn.fAdd':'Add a field','pn.fName':'Field name','pn.fUsed':'This field has {n} posts, so it cannot be deleted.',
 'pn.fLast':'At least one field is needed.','pn.fDel':'Delete the field','pn.fDup':'There is already a field with this name.','pn.fNeed':'The field needs a name.',
 'mail.verify.s':'Your email confirmation code for {org}','mail.verify':'This is the code to confirm your email. It works for {m} minutes. If you did not sign up, ignore this email.',
 'ev.verified':'Confirmed the email','ev.join':'{x} joined the public network'});

const PN_ICONS=['lan','android','terminal','window','bolt','mode_fan','videocam','solar_power','plumbing','category','build','construction','handyman','medical_services','restaurant','local_shipping','school','computer','security','home_repair_service','engineering','science','agriculture'];
async function pnApi(path,body){let r,j={};try{r=await SRV.api(path,{method:'POST',body:JSON.stringify(body||{})});j=await r.json().catch(()=>({}))}catch(e){return {ok:false,error:'srv.offline'}}
 if(!r.ok&&!j.error)j.error=r.status===429?'pub.slow':'srv.saveFail';return j}
const pnErr=k=>{const s=t(k,{n:Math.max(8,O('pwMin')||10)});return s===k?t('srv.saveFail'):s};

/* the fields come from the server (Settings, public network only) */
function pnFields(){const f=D&&D.org&&Array.isArray(D.org.fields)&&D.org.fields.length?D.org.fields:null;if(!f)return;
 const key=JSON.stringify(f);if(key===pnFields.k)return;pnFields.k=key;
 Object.keys(FIELDS).forEach(k=>delete FIELDS[k]);
 f.forEach(x=>{if(!x||!x.id)return;const n=x.name||{};FIELDS[x.id]={he:n.he||n.en||x.id,en:n.en||n.he||x.id,i:x.i||'category'}})}
render=(function(prev){return function(){pnFields();return prev.apply(this,arguments)}})(render);

/* arriving from the other site: see XS_JS in app/main.py (it has to run before any other script) */
const pnPage=()=>new URLSearchParams(location.search).get('page')||'';

if(KIND==='public'){
 /* the administrator of a public network reaches the admin pages from the public area */
 ['people','log','settings'].forEach(k=>{if(!PUBLIC_OK.includes(k))PUBLIC_OK.push(k)});
 /* no units, overview of onboarding, emails page of the organization, or stickers on a public network */
 SITE.forEach(x=>{if(['structure','overview','path','learn','qr','emails'].includes(x[0]))x[2]=()=>false});
 Object.assign(I18N.he,{'org.adminsT':'מי מנהל את הרשת','org.adminsS':'מנהלי המערכת משנים את ההגדרות בעמוד הזה, את התחומים ואת החשבונות.','side.settings':'הגדרות הרשת','side.people':'אנשים','set.lead':'מה שנקבע כאן חל על כל הרשת הציבורית.'});
 Object.assign(I18N.en,{'org.adminsT':'Who manages the network','org.adminsS':'System admins change the settings on this page, the fields and the accounts.','side.settings':'Network settings','side.people':'People','set.lead':'What is set here applies to the whole public network.'});
 /* ---- signing up ---- */
 var RG=null;
 loginView=(function(prev){return function(){const h=prev();if(typeof MFA!=='undefined'&&MFA)return h;
  const box=document.createElement('div');box.innerHTML=h;const card=box.querySelector('.card');if(!card)return h;
  if(!RG){const note=[...card.querySelectorAll('p,small')].find(x=>x.textContent.trim()===t('login.note'));if(note)note.remove();
   /* no mail server: the code could never arrive, so there is no sign-up */
   card.insertAdjacentHTML('beforeend',(window.__SRV&&__SRV.signup===false)?`<div class="pnreg"><p class="small muted" role="note">${ms('mail',1)} ${t('pn.regOff')}</p></div>`:`<div class="pnreg"><button class="btn line" style="width:100%" onclick="RG={err:{}};render()">${ms('person_add')}${t('pn.regLink')}</button></div>`);return box.innerHTML}
  const head=card.firstElementChild?card.firstElementChild.outerHTML:'';const e=k=>`<div class="err" id="${k}-err">${esc((RG.err||{})[k]||'')}</div>`;
  const v=k=>esc((RG.v||{})[k]||'');
  card.innerHTML=head+`<h3 style="margin:8px 0 4px">${t('pn.regT')}</h3><p class="small muted">${t('pn.regLead')}</p>
   <label for="rgN">${t('pn.name')}</label><input id="rgN" dir="auto" maxlength="60" value="${v('rgN')}" autocomplete="name">${e('rgN')}
   <label for="rgM">${t('pn.mail')}</label><input id="rgM" dir="ltr" type="email" value="${v('rgM')}" autocomplete="email">${e('rgM')}
   <label for="rgP">${t('login.pass')}</label><input id="rgP" type="password" dir="ltr" autocomplete="new-password"><small class="fhint">${t('pn.pwShort',{n:O('pwMin')||10})}</small>${e('rgP')}
   <label for="rgP2">${t('pn.pw2')}</label><input id="rgP2" type="password" dir="ltr" autocomplete="new-password">${e('rgP2')}
   <div class="grid2"><div><label for="rgC">${t('pn.company')} <small class="muted">(${t('pn.opt')})</small></label><input id="rgC" dir="auto" maxlength="80" value="${v('rgC')}"></div>
   <div><label for="rgR">${t('pn.role')} <small class="muted">(${t('pn.opt')})</small></label><input id="rgR" dir="auto" maxlength="80" value="${v('rgR')}"></div></div>
   <label for="rgF">${t('pn.field')}</label><select id="rgF">${Object.entries(FIELDS).map(([k,f])=>`<option value="${esc(k)}" ${(RG.v||{}).rgF===k?'selected':''}>${esc(nm(f))}</option>`).join('')}</select>
   <div class="err" id="rgAll">${esc((RG.err||{}).all||'')}</div>
   <button class="btn" style="width:100%;margin-top:12px" onclick="pnRegister()" ${RG.busy?'disabled':''}>${ms('person_add')}${t('pn.regGo')}</button>
   <button class="btn sm ghost" style="margin-top:8px" onclick="RG=null;render()">${t('pn.back')}</button>`;
  return box.innerHTML}})(loginView);
 window.pnRegister=async function(){const g=id=>($(id)||{}).value||'';RG.v={};['rgN','rgM','rgC','rgR','rgF'].forEach(k=>RG.v[k]=g(k).trim());RG.err={};
  const pw=g('rgP'),min=O('pwMin')||10;
  if(RG.v.rgN.length<2)RG.err.rgN=t('acc.needName');
  if(!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(RG.v.rgM))RG.err.rgM=t('acc.badMail');
  if(pw.length<min)RG.err.rgP=t('pn.pwShort',{n:min});else if(pw!==g('rgP2'))RG.err.rgP2=t('pn.pwDiff');
  if(Object.keys(RG.err).length){render();const f=Object.keys(RG.err)[0];if($(f))$(f).focus();return}
  RG.busy=1;render();
  const j=await pnApi('/api/pub/register',{name:RG.v.rgN,email:RG.v.rgM,password:pw,company:RG.v.rgC,role:RG.v.rgR,field:RG.v.rgF,lang:S.L==='en'?'en':'he'});
  RG.busy=0;if(j.ok){DIRTY.page=DIRTY.modal=false;location.reload();return}
  const k=j.error||'srv.saveFail';if(j.field)RG.err[j.field]=pnErr(k);else RG.err.all=pnErr(k);render();if(j.field&&$(j.field))$(j.field).focus()};

 /* ---- writing: the field of the post ---- */
 newPage=(function(prev){return function(){let h=prev();if(!me())return h;NP.field=FIELDS[NP.field]?NP.field:(FIELDS[me().field]?me().field:Object.keys(FIELDS)[0]);
  const sel=`<div class="pnfield"><label for="npF">${t('pn.field')}</label><select id="npF" onchange="NP.field=this.value">${Object.entries(FIELDS).map(([k,f])=>`<option value="${esc(k)}" ${NP.field===k?'selected':''}>${esc(nm(f))}</option>`).join('')}</select></div>`;
  const i=h.indexOf('id="npT"');if(i<0)return h;const at=h.lastIndexOf('<label',i);return at<0?h:h.slice(0,at)+sel+h.slice(at)}})(newPage);
 publish=(function(prev){return function(){const u=me();
  if(!u)return prev.apply(this,arguments);const keep=u.field;u.field=NP.field||keep;try{return prev.apply(this,arguments)}finally{u.field=keep}}})(publish);
 const _den=srvDenied;srvDenied=function(errs){errs=errs||[];if(errs.includes('extra:field'))return t('pn.badField');return _den(errs)};

 /* ---- the link to an organization account ---- */
 /* the organization's address stays in this browser only: the public server keeps that a link exists, not where to */
 const pnOrgKey=()=>'kohai-orglink-'+((me()||{}).id||'');
 const pnOrgUrl=()=>{const u=me();if(!u||!u.orglink)return '';try{return localStorage.getItem(pnOrgKey())||''}catch(e){return ''}};
 const pnOrgSet=v=>{try{if(v)localStorage.setItem(pnOrgKey(),v);else localStorage.removeItem(pnOrgKey())}catch(e){}};
 showSpaces=function(){return !!pnOrgUrl()};
 switchSpace=function(k){const o=pnOrgUrl();if(k==='org'&&o){location.href=o+'/?from=pub'}};
 pubStrip=function(){const u=me(),o=pnOrgUrl();return `<div class="spstrip">${ms('public',1)}<span>${t('acc.strip',{n:u.display})}</span>${o?`<a class="btn sm line" href="${esc(o)}/?from=pub">${ms('corporate_fare')}${t('pn.backOrg')}</a>`:''}</div>`};
 const pnLinkPage=()=>{const u=me(),q=new URLSearchParams(location.search);const org=String(q.get('org')||'').trim(),st=q.get('state')||'';
  const ok=/^https?:\/\/[^\/?#\s]+$/i.test(org.replace(/\/+$/,''))&&st;
  return `<div class="app pagemode">${pageBar()}<main class="pageonly"><section class="panel glass pnlink"><h2>${ms('link')}${t('pn.lkT')}</h2>
   ${ok?`<p>${t('pn.lkP',{me:`<b dir="auto">${esc(u.display)}</b>`},1)}</p><p class="pnorg" dir="ltr">${esc(org)}</p>
   ${pnOrgUrl()&&pnOrgUrl()!==org.replace(/\/+$/,'').toLowerCase()?`<div class="warnbox">${ms('info',1)}<span>${t('pn.lkHave',{org:pnOrgUrl()})}</span></div>`:''}
   <div class="okbox">${ms('shield',1)}<span>${t('pn.lkSafe')}</span></div><div class="err" id="lkE"></div>
   <div class="btnrow"><button class="btn" onclick="pnLinkGo()">${ms('link')}${t('pn.lkGo')}</button><a class="btn line" href="./">${t('pn.lkNo')}</a></div>`
   :`<p>${t('pn.lkBad')}</p>`}</section></main></div>`};
 window.pnLinkGo=async function(){const q=new URLSearchParams(location.search);const org=String(q.get('org')||'').trim().replace(/\/+$/,'');
  const j=await pnApi('/api/pub/link',{org});if(!j.ok){const e=$('lkE');if(e)e.textContent=pnErr(j.error);return}
  pnOrgSet(j.org);location.href=j.org+'/?page=linked#t='+encodeURIComponent(j.token)+'&s='+encodeURIComponent(q.get('state')||'')+'&n='+encodeURIComponent(j.name)};
 siteView=(function(prev){return function(){if(me()&&pnPage()==='link')return pnLinkPage();return prev()}})(siteView);
 window.pnUnlinkPub=async function(){const j=await pnApi('/api/pub/unlink');if(j.ok){pnOrgSet('');SRV.got(j);render();toast(t('pn.unlinked'))}else toast(pnErr(j.error))};
 mePage=(function(prev){return function(){let h=prev();const u=me();if(!u)return h;const tp=document.createElement('template');tp.innerHTML=h;
  tp.content.querySelectorAll('section.linkedacc').forEach(s=>s.remove());
  const box=`<section class="panel glass linkedacc"><h4>${ms('corporate_fare')}${t('pn.orgT')}</h4>${u.orglink?`<div class="person"><span class="pnico">${ms('corporate_fare',1)}</span><div style="flex:1;min-width:0"><b dir="auto">${t('pn.orgLine')}</b>${pnOrgUrl()?`<small dir="ltr">${esc(pnOrgUrl())}</small>`:''}</div></div>
   <div class="accbtns">${pnOrgUrl()?`<a class="btn sm" href="${esc(pnOrgUrl())}/?from=pub">${ms('swap_horiz')}${t('pn.backOrg')}</a>`:''}<button class="btn sm line" onclick="pnUnlinkPub()">${ms('link_off')}${t('pn.unlink')}</button></div>`
   :`<p class="small muted">${t('pn.orgNone')}</p>`}</section>`;
  const prevSec=[...tp.content.querySelectorAll('section')].find(s=>/preview/.test((s.querySelector('h4 .ms')||{}).textContent||''));
  if(!prevSec)return tp.innerHTML;prevSec.insertAdjacentHTML('afterend',box);return tp.innerHTML}})(mePage);

 /* ---- settings of a public network: no units, onboarding or practice; the fields instead ---- */
 const PN_HIDE=['apartment','badge','shield_person','category','school','quiz','public'];
 siteSettings=(function(prev){return function(){const h=prev();const tp=document.createElement('template');tp.innerHTML=h;
  tp.content.querySelectorAll('section.setsec').forEach(s=>{if(PN_HIDE.includes(setIcon(s)))s.remove()});
  /* who reads a new post: on a public network, everyone */
  tp.content.querySelectorAll('[onclick*="\'vis\'"]').forEach(x=>{const r=x.closest('.setrow');if(r)r.remove()});
  const g=tp.content.getElementById('setgrid-org')||tp.content.querySelector('.setgrid');
  if(g)g.insertAdjacentHTML('beforeend',pnFieldsSec());
  tp.content.querySelectorAll('.setcat').forEach(c=>{if(!c.querySelector('section')){const b=tp.content.querySelector(`.setnav button[onclick="setCatGo('${c.id.replace('setcat-','')}')"]`);if(b)b.remove();c.remove()}});
  return tp.innerHTML}})(siteSettings);
 var PNF={err:''};
 function pnFieldsSec(){const f=(D.org.fields||[]);const used={};(D.extra||[]).forEach(p=>{if(p.field)used[p.field]=(used[p.field]||0)+1});
  return `<section class="panel glass setsec" id="pnFields"><h4>${ms('category')}${t('pn.fieldsT')}<small>${t('pn.fieldsH')}</small></h4>
  <div class="pnflist">${f.map((x,i)=>`<div class="pnfrow"><select data-icons="1" aria-label="${t('pn.fIcon')}" onchange="pnFieldSet(${i},'i',this.value)">${PN_ICONS.concat(PN_ICONS.includes(x.i)?[]:[x.i||'category']).map(ic=>`<option value="${ic}" ${x.i===ic?'selected':''}>${ic}</option>`).join('')}</select><span class="pnfi">${ms(x.i||'category')}</span>
   <input dir="auto" aria-label="${t('pn.fName')} (עברית)" placeholder="עברית" maxlength="60" value="${esc((x.name||{}).he||'')}" onchange="pnFieldSet(${i},'he',this.value)">
   <input dir="ltr" aria-label="${t('pn.fName')} (English)" placeholder="English" maxlength="60" value="${esc((x.name||{}).en||'')}" onchange="pnFieldSet(${i},'en',this.value)">
   <em class="num">${used[x.id]||0}</em><button class="icon-btn" aria-label="${t('pn.fDel')}" onclick="pnFieldDel(${i})">${ms('delete')}</button></div>`).join('')}</div>
  <div class="err">${esc(PNF.err||'')}</div><button class="btn sm line" onclick="pnFieldAdd()">${ms('add')}${t('pn.fAdd')}</button></section>`}
 function pnSaveFields(f){D.org.fields=f;log('ev.orgSet',{x:t('pn.fieldsT')});save();render()}
 window.pnFieldSet=function(i,k,v){const f=JSON.parse(JSON.stringify(D.org.fields||[]));const x=f[i];if(!x)return;PNF.err='';
  if(k==='i'){x.i=v}else{v=String(v||'').trim();x.name=x.name||{};if(v)x.name[k]=v;else delete x.name[k];
   if(!x.name.he&&!x.name.en){PNF.err=t('pn.fNeed');render();return}}
  pnSaveFields(f)};
 window.pnFieldAdd=function(){const f=JSON.parse(JSON.stringify(D.org.fields||[]));let n=f.length+1,id='f'+n;while(f.some(x=>x.id===id))id='f'+(++n);
  f.push({id,i:'category',name:S.L==='en'?{en:t('pn.fName')+' '+n}:{he:t('pn.fName')+' '+n}});PNF.err='';pnSaveFields(f)};
 window.pnFieldDel=function(i){const f=JSON.parse(JSON.stringify(D.org.fields||[]));const x=f[i];if(!x)return;
  const n=(D.extra||[]).filter(p=>p.field===x.id).length;if(n){PNF.err=t('pn.fUsed',{n});render();return}if(f.length<2){PNF.err=t('pn.fLast');render();return}
  f.splice(i,1);PNF.err='';pnSaveFields(f)};
}else{
 /* ================= an organization: the public network is another site ================= */
 const pubUrl=()=>String(O('pubUrl')||'').replace(/\/+$/,'');
 showSpaces=function(){const u=me();return isOrgAcc(u)&&!!pubUrl()};
 switchSpace=function(k){const u=me();if(k!=='public'||!pubUrl())return;if(!u.pub)return linkModal();toast(t('pn.goT'));location.href=pubUrl()+'/?from=org'};
 linkModal=function(){openModal(`${ms('public')} ${t('pn.goT')}`,()=>`<p>${t('pn.goP',{url:`<bdi dir="ltr">${esc(pubUrl())}</bdi>`},1)}</p>
  <div class="okbox" style="margin-top:10px">${ms('shield',1)}<span>${t('pn.goSafe')}</span></div><div class="err" id="mErr"></div>`,()=>{pnStartLink();return false});M.yes=t('pn.goGo');renderModal()};
 window.pnStartLink=async function(){const j=await pnApi('/api/account/link/start');if(!j.ok){const e=$('mErr');if(e)e.textContent=pnErr(j.error);return}
  const u=me();location.href=j.url+'/?page=link&org='+encodeURIComponent(location.origin)+'&state='+encodeURIComponent(j.state)};
 unlinkAcc=async function(){const j=await pnApi('/api/account/unlink');if(j.ok){SRV.got(j);render();toast(t('pn.unlinked'))}else toast(pnErr(j.error))};
 /* back from the public site: #t=<token>&s=<state>&n=<public name> */
 (async function(){if(pnPage()!=='linked'||!window.__SRV.me)return;const h=new URLSearchParams(String(window.__HASH0||location.hash).replace(/^#/,''));
  history.replaceState(null,'',location.pathname);
  const j=await pnApi('/api/account/link',{token:h.get('t')||'',state:h.get('s')||'',name:h.get('n')||''});
  if(j.ok){SRV.got(j);render();toast(t('pn.linked',{n:h.get('n')||''}))}else{render();toast(pnErr(j.error))}})();
 /* the profile: the linked public account, by its name only */
 mePage=(function(prev){return function(){let h=prev();const u=me();if(!u||!isOrgAcc(u))return h;const tp=document.createElement('template');tp.innerHTML=h;
  const s=tp.content.querySelector('section.linkedacc');if(!s)return h;
  s.innerHTML=`<h4>${ms('public')}${t('pn.pubT')}</h4>${u.pub?'':'<span class="r10now" hidden></span>'}${u.pub?`<div class="person"><span class="pnico">${ms('public',1)}</span><div style="flex:1;min-width:0"><b dir="auto">${t('pn.myPub',{n:u.pub.name})}</b><small dir="ltr">${esc(pubUrl())}</small></div></div>
   <div class="accbtns">${pubUrl()?`<a class="btn sm" href="${esc(pubUrl())}/?from=org">${ms('swap_horiz')}${t('pn.toPub')}</a>`:''}<button class="btn sm line" onclick="unlinkAcc()">${ms('link_off')}${t('acc.unlink')}</button></div>`
   :pubUrl()?`<p class="small muted">${t('acc.noneOrg')}</p><button class="btn sm" onclick="linkModal()">${ms('link')}${t('acc.linkBtn')}</button>`:`<p class="small muted">${t('acc.offOrg')}</p>`}`;
  return tp.innerHTML}})(mePage);
 /* settings: the address of the public server, instead of the on/off choice */
 siteSettings=(function(prev){return function(){const h=prev();const tp=document.createElement('template');tp.innerHTML=h;
  const s=[...tp.content.querySelectorAll('section.setsec')].find(x=>setIcon(x)==='public');if(!s)return h;
  const row=`<div class="setrow stack"><div><b>${t('pn.urlT')}</b><small>${t('pn.urlH')}</small></div>
   <span class="pnurl"><input id="pnUrl" dir="ltr" type="url" placeholder="https://pub.example.org" value="${esc(O('pubUrl')||'')}" onkeydown="if(event.key==='Enter')pnSaveUrl()"><button class="btn sm" onclick="pnSaveUrl()">${t('pn.urlSave')}</button></span>
   <div class="err" id="pnUrl-err">${esc(PNU.err)}</div></div>`;
  s.innerHTML=s.querySelector('h4').outerHTML+row;return tp.innerHTML}})(siteSettings);
 var PNU={err:''};
 window.pnSaveUrl=function(){const v=(($('pnUrl')||{}).value||'').trim();
  const m=v.match(/^(https?:\/\/[^\/?#\s]+)/i);if(v&&!m){PNU.err=t('pn.urlBad');render();const i=$('pnUrl');if(i){i.value=v;i.focus()}return}
  PNU.err='';D.org.pubUrl=m?m[1].toLowerCase():'';D.org.pubBrowse=D.org.pubUrl?1:0;log('ev.orgSet',{x:t('pn.urlT')});save();render()};
 Object.assign(I18N.he,{'set.k.pubUrl':'כתובת השרת הציבורי'});Object.assign(I18N.en,{'set.k.pubUrl':'public server address'});
}
(function(){const s=document.createElement('style');s.textContent=`
.pnreg{margin-top:14px;padding-top:12px;border-top:1px solid var(--line)}
.pnfield{margin:0 0 4px}.pnfield select{width:100%}
.pnlink{max-width:560px;margin:24px auto}.pnlink h2{display:flex;gap:8px;align-items:center}.pnorg{font-weight:600;padding:8px 12px;border-radius:10px;background:var(--soft);margin:6px 0 12px;word-break:break-all}
.pnlink .btnrow{display:flex;gap:8px;flex-wrap:wrap;margin-top:14px}
.pnico{display:inline-grid;place-items:center;width:40px;height:40px;border-radius:50%;background:var(--soft);color:var(--primary)}
.pnurl{display:flex;gap:8px;width:100%}.pnurl input{flex:1;min-width:0}
.pnflist{display:flex;flex-direction:column;gap:6px;margin:6px 0 8px}
.pnfrow{display:grid;grid-template-columns:minmax(0,7em) 28px minmax(0,1fr) minmax(0,1fr) 2.2em 36px;gap:6px;align-items:center}
.pnfrow select{font-size:12px}.pnfi .ms{color:var(--primary)}.pnfrow .num{text-align:center;color:var(--muted);font-style:normal}
@media (max-width:620px){.pnfrow{grid-template-columns:28px minmax(0,1fr) minmax(0,1fr) 36px}.pnfrow select,.pnfrow .num{display:none}}
.sr{position:absolute;width:1px;height:1px;overflow:hidden;clip:rect(0 0 0 0)}`;document.head.appendChild(s)})();
