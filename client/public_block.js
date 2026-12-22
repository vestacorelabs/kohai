/* Notes on the public network.
   The activity log said "עדכון אנשים: דנה: דנה (תואר)" for a person who changed their own profile: the name came
   twice (the server's subject and fix_block's name), a person's own profile read as "updated people", and fields the
   page has no name for (privacy, company, field) left the line with nothing after the name. Now:
   - the person's own change: "עדכון הפרופיל (privacy, field)" (the server marks it with me:1);
   - someone else's: "עדכון הפרטים של <name> (what changed)", the name once;
   - every field has a name; one with none is "details". On a public network "role" is the job the person wrote. */
Object.assign(I18N.he,{'r38.self':'עדכון הפרופיל','r38.other':'עדכון הפרטים של {n}','fixf.company':'חברה','fixf.field':'תחום','fixf.priv':'פרטיות','fixf.other':'פרטים','fixf.verified':'אישור מייל','fixf.mfa':'אימות דו-שלבי'});
Object.assign(I18N.en,{'r38.self':'Profile updated','r38.other':'Details of {n} updated','fixf.company':'company','fixf.field':'field','fixf.priv':'privacy','fixf.other':'details','fixf.verified':'email confirmed','fixf.mfa':'two-step sign-in'});
if(typeof r9LogText==='function'){const _lt=r9LogText;r9LogText=function(e){const v=(e&&e.vars)||{};
 if(!e||e.key!=='ev.change'||v.k!=='users'||v.op!=='change')return _lt(e);
 const pub=(window.__SRV||{}).kind==='public';
 const f=[...new Set((v.f||[]).map(x=>x==='role'&&pub?t('fixf.job'):I18N.en['fixf.'+x]?t('fixf.'+x):t('fixf.other')))];
 const u=v.id&&typeof userById==='function'?userById(v.id):null;const n=(u&&u.display)||v.t||'';
 const head=v.me?t('r38.self'):t('r38.other',{n:`<bdi>${esc(n)}</bdi>`},1);
 return head+(f.length?` (${esc(f.join(', '))})`:'')}}

/* Editing a person on a public network:
   the list shows the job the person wrote (role), while the form offered the organization's onboarding jobs, which a
   public network does not have (no onboarding there). On a public network the form shows the job the person wrote. */
if((window.__SRV||{}).kind==='public'&&typeof userForm==='function'){
 userForm=(function(prev){return function(){const d=draft;if(d.role===undefined)d.role=d.id?((userById(d.id)||{}).role||''):'';
  let h=prev();const box=document.createElement('div');box.innerHTML=h;const j=box.querySelector('.r10job');
  if(j)j.outerHTML=`<div class="r10job"><label for="fRole">${t('pv.role')}</label><input id="fRole" dir="auto" maxlength="80" value="${esc(d.role)}" oninput="draft.role=this.value"></div>`;
  return box.innerHTML}})(userForm);
 saveUser=(function(prev){return function(){const role=draft&&typeof draft.role==='string'?draft.role.trim():null;const id=draft&&draft.id;const name=draft&&draft.username;
  const ok=prev.apply(this,arguments);if(ok!==false&&role!==null){const u=id?userById(id):D.users.find(x=>x.username===name);if(u){u.role=role;delete u.job}}return ok}})(saveUser)}

/* the icon of a field sits in the middle of its box */
(function(){const s=document.createElement('style');s.textContent=`.pnfrow>.kpick{justify-content:center}.pnfrow>.kpick .kpv{flex:0 0 auto}`;document.head.appendChild(s)})();

/* Hebrew dual forms:
   every text with a number goes through here, so "2 שעות" is "שעתיים", "ל-2 ימים" is "ליומיים", "1 ימים" is "יום". */
const R38_DUAL={'שעות':['שעה','שעתיים'],'ימים':['יום','יומיים'],'שבועות':['שבוע','שבועיים'],'חודשים':['חודש','חודשיים'],'שנים':['שנה','שנתיים'],'דקות':['דקה',null]};
function r38Dual(s){return s.replace(/(^|[^\d.,:\/א-ת-])([1-2]) (שעות|ימים|שבועות|חודשים|שנים|דקות)(?![א-ת])/g,(m,a,n,w)=>{const f=R38_DUAL[w][n-1];return f?a+f:m})
 .replace(/(^|[^א-ת])([בלמו])-([1-2]) (שעות|ימים|שבועות|חודשים|שנים|דקות)(?![א-ת])/g,(m,a,p,n,w)=>{const f=R38_DUAL[w][n-1];return f?a+p+f:m})}
t=(function(prev){return function(k,v,r){const s=prev(k,v,r);return v&&S.L==='he'&&typeof s==='string'&&/[12] /.test(s)?r38Dual(s):s}})(t);

/* The page jumped to the top on every switch on a phone, on a public network and in an organization (notes: "the screen refreshes for a second on every switch", "every press in the settings moves the screen"). r35
   keeps the card at its place by its title, but took the first title of that text on the page: on a public network the
   groups list has the same titles ("הרשת"), hidden or outside the card, so the page was scrolled to a title at 0.
   Now the card that is drawn on the screen wins. */
steadyFind=function(key){if(!key)return null;const hs=[...document.querySelectorAll('#root main h4,#root main h3,#root main h2')].filter(x=>(steadyOwn(x)||x.textContent.replace(/\s+/g,' ').trim())===key);
 const seen=e=>{const r=e.getBoundingClientRect();return r.height>0&&r.width>0};
 for(const h of hs){const c=steadyCard(h);if(c&&seen(c))return c}return null};

/* "The changes were not saved" on About with nothing written. A mark left
   from earlier (a window closed another way, a field that is gone) counted on a page with nothing to write in. The mark
   counts now only where something can still be lost: the page has a field to write in, or a window is open. */
(function(){if(typeof DIRTY==='undefined')return;let p=!!DIRTY.page,m=!!DIRTY.modal;
 const SKIP=typeof DIRTY_SKIP==='string'?DIRTY_SKIP:'[data-nodirty]';
 const fields=root=>!!root&&[...root.querySelectorAll('input,textarea,select')].some(x=>!x.matches(SKIP)&&!x.disabled&&x.type!=='hidden');
 const open=()=>{const e=document.getElementById('modal');return !!(typeof M!=='undefined'&&M&&e&&!e.hidden)};
 Object.defineProperty(DIRTY,'page',{get(){return p&&fields(document.querySelector('#root main')||document.getElementById('root'))},set(v){p=!!v},configurable:true});
 Object.defineProperty(DIRTY,'modal',{get(){return m&&open()},set(v){m=!!v},configurable:true})})();

/* "Emails the system sends", which emails to send (a picture, "completely broken"): the card is split in
   two columns, and the switches' own two columns did not fit in half a card, so each switch sat on the next text.
   Two columns only where each has room for its text and switch. */
(function(){const s=document.createElement('style');s.textContent=`#root .r9mk{grid-template-columns:repeat(auto-fill,minmax(min(100%,250px),1fr))!important}#root .r9mk>.sw{min-width:0}`;document.head.appendChild(s)})();

/* About on a public network: the design of the organization's About (a head card, then a
   card per subject, the text across the card, "Who is behind" last), a much fuller text, and no action buttons (To my
   profile, What is kept about me: the profile and the privacy notice have their own places). */
if((window.__SRV||{}).kind==='public'&&typeof siteAbout==='function'){
 Object.assign(I18N.he,{'pab2.lead':'זו רשת ידע פתוחה לאנשי מקצוע. כל מי שנרשם עם מייל יכול לקרוא, לשאול, לענות ולכתוב מדריכים, לפי התחום שלו. מה שנכתב כאן נשאר כאן, ומי שמגיע אחריך מוצא אותו בחיפוש במקום להתקשר למישהו.',
  'pab2.howT':'איך משתמשים ברשת','pab2.h1':'מחפשים קודם','pab2.h1p':'כותבים את התקלה, הדגם או קוד השגיאה. החיפוש מוצא גם פרסומים שכתובים במילים אחרות.',
  'pab2.h2':'כותבים מה עבד','pab2.h2p':'פתרת משהו? כותבים את השלבים פעם אחת, עם תמונה או סרטון אם יש. בפעם הבאה שולחים קישור.',
  'pab2.h3':'"זה פתר לי"','pab2.h3p':'לחיצה אחת בסוף הפרסום. כך רואים אילו מדריכים באמת עוזרים, והם עולים למעלה.',
  'pab2.h4':'לא מצאת? שואלים','pab2.h4p':'שאלה בתחום הנכון מגיעה למי שמכיר אותו. מי ששאל מסמן איזו תשובה עבדה.',
  'pab2.inT':'מה יש כאן','pab2.i1':'מדריכים עם שלבים, תמונות וסרטונים, גם בטלפון.','pab2.i2':'שאלות ותשובות, עם סימון של התשובה שעבדה.',
  'pab2.i3':'תקלות שנפתרו: מה היה, מה ניסו ומה עבד בסוף.','pab2.i4':'חיפוש לפי משמעות, בעברית ובאנגלית.',
  'pab2.i5':'מעקב אחרי אנשים ותחומים, והתראות על מה שחדש.','pab2.i6':'בדיקה בזמן הכתיבה: סיסמאות נחסמות, ופרטי רשת פנימית מסומנים.',
  'pab2.i7':'בחירה איך השם שלך מופיע, ואפשרות לפרסם בלי שם.','pab2.i8':'אפליקציה לאנדרואיד, עם פרסומים שמורים שנפתחים גם בלי קליטה.',
  'pab2.privT':'הפרטיות שלך','pab2.p1':'מה רואים כולם','pab2.p1p':'ליד כל פרסום ותשובה: השם, התפקיד והחברה, כפי שבחרת להציג אותם. הפרסומים עצמם גלויים לכל מי שרשום לרשת.',
  'pab2.p2':'מה רואים מנהלי הרשת','pab2.p2p':'את כתובת המייל שלך, את הפרטים שמילאת ביצירת החשבון, ואת יומן הפעולות במערכת (כניסות, פרסומים ושינויים). שאר החברים לא רואים את המייל.',
  'pab2.p3':'מה בידיים שלך','pab2.p3p':'בפרופיל בוחרים שם מלא, שם פרטי ואות, או בלי שם, ומי יכול לפתוח את הפרופיל. אפשר לפרסם פרסום אחד בלי שם גם אם בחרת אחרת.',
  'pab2.p4':'עזיבה','pab2.p4p':'אפשר למחוק את החשבון. הודעת הפרטיות של הרשת מפרטת מה נמחק ומה נשאר אחריו.',
  'pab2.runWarn':'כל אחד יכול להתקין שרת ציבורי של Kohai. מי שמפעיל את השרת הזה מחזיק את הנתונים שלך ורואה את מה שמנהלי הרשת רואים. לא כותבים כאן שום דבר שלא היית מפרסם בפומבי.'});
 Object.assign(I18N.en,{'pab2.lead':'An open knowledge network for professionals. Anyone who signs up with an email can read, ask, answer and write guides, by their field. What is written here stays here, and whoever comes next finds it by searching instead of calling someone.',
  'pab2.howT':'How the network is used','pab2.h1':'Search first','pab2.h1p':'Type the fault, the model or the error code. The search also finds posts written in other words.',
  'pab2.h2':'Write what worked','pab2.h2p':'Fixed something? Write the steps once, with a photo or a video if you have one. Next time, send a link.',
  'pab2.h3':'"Fixed it"','pab2.h3p':'One press at the end of a post. It shows which guides really help, and they rise to the top.',
  'pab2.h4':'Not found? Ask','pab2.h4p':'A question in the right field reaches the people who know it. The asker marks the answer that worked.',
  'pab2.inT':'What is inside','pab2.i1':'Guides with steps, photos and videos, on the phone too.','pab2.i2':'Questions and answers, with the answer that worked marked.',
  'pab2.i3':'Fixed faults: what happened, what was tried and what worked in the end.','pab2.i4':'Search by meaning, in Hebrew and English.',
  'pab2.i5':'Follow people and fields, with notifications of what is new.','pab2.i6':'A check while you write: passwords are blocked, internal network details are flagged.',
  'pab2.i7':'Choose how your name appears, or post without a name.','pab2.i8':'An Android app, with saved posts that open without signal.',
  'pab2.privT':'Your privacy','pab2.p1':'What everyone sees','pab2.p1p':'Next to each post and answer: the name, job title and company, as you chose to show them. The posts are seen by everyone signed up to the network.',
  'pab2.p2':'What the network admins see','pab2.p2p':'Your email address, the details you gave when you signed up, and the log of actions in the system (sign-ins, posts and changes). Other members do not see your email.',
  'pab2.p3':'What is up to you','pab2.p3p':'In your profile you choose a full name, a first name and initial, or no name, and who can open your profile. One post can go without a name even if you chose otherwise.',
  'pab2.p4':'Leaving','pab2.p4p':'You can delete your account. The network\'s privacy notice says what is deleted and what stays after it.',
  'pab2.runWarn':'Anyone can install a public Kohai server. Whoever runs this one holds your data and sees what the network admins see. Do not write anything here that you would not publish openly.'});
 siteAbout=(function(prev){return function(){const tp=document.createElement('template');tp.innerHTML=prev.apply(this,arguments);
  try{const doc=tp.content.querySelector('.aboutdoc')||tp.content;const pab=doc.querySelector('section.pab');const head=doc.querySelector('.abhead');if(!pab||!head)return tp.innerHTML;
   const lead=head.querySelector('p span');if(lead)lead.textContent=t('pab2.lead');
   const part=i=>pab.querySelectorAll(':scope>.pab-s')[i];const sec=(cls,inner)=>`<section class="panel glass pab2 ${cls}">${inner}</section>`;
   const fields=part(0),write=part(1),run=part(3),kohai=part(4);
   if(run){const p=run.querySelector('p');if(p)p.insertAdjacentHTML('afterend',`<div class="warnbox pab2warn">${ms('shield_person',1)}<span>${t('pab2.runWarn')}</span></div>`)}
   const how=sec('',`<h2 class="abh">${t('pab2.howT')}</h2><div class="r9day">${[1,2,3,4].map(i=>`<div><span class="n">${i}</span><b>${t('pab2.h'+i)}</b><p>${t('pab2.h'+i+'p')}</p></div>`).join('')}</div>`);
   const IN=['menu_book','forum','build','manage_search','notifications','shield','badge','phone_android'];
   const inside=sec('',`<h2 class="abh">${t('pab2.inT')}</h2><div class="ab-list">${IN.map((ic,i)=>`<div>${ms(ic)}<span>${t('pab2.i'+(i+1))}</span></div>`).join('')}</div>`);
   const PV=['visibility','admin_panel_settings','tune','logout'];
   const priv=sec('',`<h2 class="abh">${t('pab2.privT')}</h2><div class="ab-cols">${PV.map((ic,i)=>`<div class="ab-c">${ms(ic)}<div><b>${t('pab2.p'+(i+1))}</b><p>${t('pab2.p'+(i+1)+'p')}</p></div></div>`).join('')}</div>`);
   const cards=[kohai&&sec('qa-name',kohai.innerHTML),fields&&sec('',fields.innerHTML),how,inside,write&&sec('',write.innerHTML),priv,run&&sec('',run.innerHTML)].filter(Boolean).join('');
   pab.outerHTML=cards}catch(e){console.error(e)}
  return tp.innerHTML}})(siteAbout);
 (function(){const s=document.createElement('style');s.textContent=`.pab2 p,.pab2 dd{max-width:none}.pab2warn{margin:10px 0}.pab2 .pab-fields{margin-top:6px}.aboutdoc>.pab2{margin-top:14px}`;document.head.appendChild(s)})()}

/* Profile, settings tab:
   - "Connect the app on a phone" is one line, as the other rows: the words and one button. The code opens in a window
     (on a computer, to scan with the phone); on the phone itself the button opens the app. The same in an organization.
   - "A copy of my data": ZIP, readable page and JSON are three buttons of one kind (JSON had no border).
   - The "This is a public network" note had no room under it before "Change password". */
Object.assign(I18N.he,{'r38.appShow':'הצגת הקוד'});Object.assign(I18N.en,{'r38.appShow':'Show the code'});
if(typeof appSection==='function'){
 window.r38AppCode=function(){const fp=(window.__SRV&&__SRV.fp)||'';const noBase=!((D.org||{}).qrBase||'').trim();
  openModal(t('app.t'),()=>`<div class="r15app r38app"><div>${r15Qr(r15Setup())}</div><div class="r15app-t"><p class="small">${t('app.lead')}</p>${r15Row(t('app.addr'),r15Base())}${fp?r15Row(t('app.fp'),fp):''}${noBase?`<p class="small muted">${t('app.noBase')}</p>`:''}</div></div>`,null)};
 appSection=function(){return `<section class="panel glass setsec" id="r15app"><h4>${ms('phone_android')}${t('app.t')}</h4>
  <div class="r38row"><p class="small">${t('app.lead')}</p>${R15_PHONE?`<a class="btn sm line" href="${esc(r15Setup())}">${ms('open_in_new')}${t('app.open')}</a>`:`<button type="button" class="btn sm line" onclick="r38AppCode()">${ms('qr_code_2')}${t('r38.appShow')}</button>`}</div></section>`}}
(function(){const s=document.createElement('style');s.textContent=`
.r38row{display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap}.r38row>p{flex:1 1 220px;margin:0}.r38row>.btn{flex:0 0 auto}
#root .r9ex>.btn{background:transparent;border:1px solid color-mix(in srgb,var(--text) 22%,transparent);color:var(--text)}
#root main .pubwarn{margin-bottom:14px}`;document.head.appendChild(s)})();

/* The network settings look like the organization's:
   the groups are a row of buttons above the page at every width, as the organization's groups bar,
   not a list beside it; the page takes the width as the organization's does. */
(function(){const s=document.createElement('style');s.textContent=`@media(min-width:1000px){
#root .pset{display:block!important}
#root .psnav{flex-direction:row!important;flex-wrap:wrap;position:static!important;gap:6px!important;margin:0 0 16px!important;padding:0!important;overflow:visible}
#root .psnav button{width:auto!important;align-items:center!important;padding:7px 14px!important;border:1px solid var(--line)!important;background:var(--soft)!important;border-radius:var(--rsearch)!important}
#root .psnav button span{flex-direction:row!important}#root .psnav button small{display:none!important}
#root .psnav button:hover{border-color:var(--primary)!important}
#root .psnav button.on{background:var(--primary)!important;border-color:var(--primary)!important;color:var(--on-primary,#fff)!important}
#root .psnav button.on b,#root .psnav button.on .ms{color:inherit!important}}`;document.head.appendChild(s)})();

/* Help and contact: "System admins: X." with no way to reach them. A message to the
   system admins goes where notifications already go (the bell, and the device's notification when the site is in the
   background; /api/contact/admins). */
Object.assign(I18N.he,{'r38.ctGo':'פנייה למנהלי המערכת','r38.ctT':'פנייה למנהלי המערכת','r38.ctL':'מה צריך?','r38.ctH':'ההודעה מגיעה למנהלי המערכת בפעמון, עם השם שלך. הם עונים מחוץ למערכת או בפרסום, לפי מה שצריך.','r38.ctSend':'שליחה','r38.ctSent':'ההודעה נשלחה למנהלי המערכת',
 'ct.short':'צריך לכתוב מה צריך.','ct.rate':'נשלחו כבר 3 הודעות בשעה האחרונה. אפשר לנסות שוב אחר כך.','ct.noAdmin':'אין מנהל מערכת פעיל אחר.','nts.contact':'פנייה מ{n}: "{x}"','ev.contact':'פנייה למנהלי המערכת'});
Object.assign(I18N.en,{'r38.ctGo':'Contact the system admins','r38.ctT':'Contact the system admins','r38.ctL':'What do you need?','r38.ctH':'The message reaches the system admins in the bell, with your name. They answer outside the system or in a post, as needed.','r38.ctSend':'Send','r38.ctSent':'The message was sent to the system admins',
 'ct.short':'Write what you need.','ct.rate':'3 messages were already sent in the last hour. Try again later.','ct.noAdmin':'There is no other active system admin.','nts.contact':'A message from {n}: “{x}”','ev.contact':'A message to the system admins'});
window.r38Contact=function(){openModal(t('r38.ctT'),()=>`<label for="r38ct">${t('r38.ctL')}</label><textarea id="r38ct" dir="auto" rows="5" maxlength="1000"></textarea><p class="small muted">${t('r38.ctH')}</p><div class="err" id="r38ct-err"></div>
 <div style="margin-top:10px"><button class="btn" onclick="r38ContactSend(this)">${ms('send')}${t('r38.ctSend')}</button></div>`,null)};
window.r38ContactSend=async function(b){const v=(($('r38ct')||{}).value||'').trim();const e=$('r38ct-err');if(v.length<3){e.textContent=t('ct.short');return}b.disabled=true;
 let j=null;try{const r=await fetch('/api/contact/admins',{method:'POST',credentials:'same-origin',headers:{'content-type':'application/json','x-kohai':'1'},body:JSON.stringify({text:v})});j=await r.json()}catch(x){}
 b.disabled=false;if(j&&j.ok){DIRTY.modal=false;closeModal();toast(t('r38.ctSent'));return}e.textContent=t((j&&j.error)||'srv.saveFail')};
if(typeof contactSection==='function'){const _cs=contactSection;contactSection=function(full){let h=_cs(full);if(full)return h;
 const ad=(typeof orgAdmins==='function'?orgAdmins():[]).filter(u=>u.id!==S.me);if(!ad.length)return h;
 return h.replace(/<\/section>\s*$/,`<div class="r38row"><span></span><button type="button" class="btn sm line" onclick="r38Contact()">${ms('support_agent')}${t('r38.ctGo')}</button></div></section>`)}}

/* People search: whoever cannot open the People page still finds the
   system people (system admins, editors, unit managers) and anyone who turned on "people can find me". The switch is
   the person's own, in "What people see about you": off by default on a public network, on in an organization. */
Object.assign(I18N.he,{'r38.find':'אפשר למצוא אותי בחיפוש אנשים','r38.findH':'כשזה פועל, השם שלך מופיע כשמחפשים אנשים בחיפוש הכללי. מנהלי מערכת ועורכים מופיעים תמיד.','r38.role.sys_admin':'מנהל מערכת','r38.role.editor':'עורך','r38.role.unit_admin':'מנהל יחידה'});
Object.assign(I18N.en,{'r38.find':'People can find me in the people search','r38.findH':'When on, your name shows when people search for people in the global search. System admins and editors always show.','r38.role.sys_admin':'System admin','r38.role.editor':'Editor','r38.role.unit_admin':'Unit manager'});
function r38Findable(u){const p=(u&&u.priv)||{};return p.find===undefined?(window.__SRV||{}).kind!=='public':!!p.find}
function r38Staff(u){const R=['sys_admin','editor','unit_admin'];const a=(D.assign||[]).filter(x=>x.user===u.id&&R.includes(x.role)).map(x=>x.role);return R.find(r=>a.includes(r))||''}
if(typeof mySettings==='function'){const _ms=mySettings;mySettings=function(){const h=_ms.apply(this,arguments);try{const tp=document.createElement('template');tp.innerHTML=h;
 const i=[...tp.content.querySelectorAll('input[type=checkbox]')].find(x=>/'priv','experts'/.test(x.getAttribute('onchange')||''));if(!i)return h;
 i.closest('label').insertAdjacentHTML('afterend',sw(r38Findable(me()),"setMine('priv','find',this.checked?1:0)",t('r38.find'),t('r38.findH')));return tp.innerHTML}catch(e){return h}}}
if(typeof gsPeople==='function'){const _gp=gsPeople;gsPeople=function(){const all=_gp();if(all.length)return all;
 return (D.users||[]).filter(u=>!u.deleted&&!u.del&&!u.blocked&&!('shown' in u&&!u.shown)&&(r38Staff(u)||r38Findable(u)))}}
if(typeof gsGo==='function'){const _gg=gsGo;gsGo=function(kind,id){if(kind==='person'&&!(GS.ix||[]).some(x=>x.id==='page:people')){const u=userById(id);gsClose();GS.dropOff=1;if(u)profileModal(u.display,0,(window.__SRV||{}).kind==='public');return}return _gg.apply(this,arguments)}}

/* ================= a public network: the privacy policy wizard is stricter, with the terms of use, and sign-up asks
   for both. The server opens sign-up only once both are published and
   the operator confirmed what running a public network means; /terms-of-use is the terms page. */
const R38PUB=(window.__SRV||{}).kind==='public';
Object.assign(I18N.he,{'pp.h':'עמוד מדיניות פרטיות שנבנה מתבנית לפי חוק הגנת הפרטיות ותיקון 13. ממלאים כמה פרטים, והמערכת מפרסמת אותו בכתובת ‎/privacy-policy.',
 'r38.ppHPub':'ברשת ציבורית ההרשמה נפתחת רק אחרי שמדיניות הפרטיות ותנאי השימוש מפורסמים. כל אחד עם מייל יכול להירשם, ולכן העמודים מחמירים יותר מבארגון.',
 'r38.s4':'תנאי שימוש ואחריות המפעיל','r38.s4h':'תנאי השימוש נבנים מתבנית: מי מפעיל את הרשת, מה אסור לפרסם, שהמידע עלול להיות שגוי, הסרה של תוכן וחשבונות, ובלי אחריות. כאן מוסיפים תנאים משלכם.',
 'r38.terms':'תנאים נוספים (לא חובה)','r38.termsH':'כל שורה היא פסקה בעמוד התנאים.',
 'r38.riskT':'מה המשמעות של הפעלת רשת ציבורית','r38.risk1':'כל אחד עם מייל יכול להירשם ולפרסם. אתם אחראים לטפל בתוכן אסור ובחשבונות שמפרים את התנאים.',
 'r38.risk2':'אתם מחזיקים מידע אישי של זרים: מיילים, יומן פעולות וכתובות IP. החוק מחייב לאבטח אותו, לענות לבקשות עיון ומחיקה, ולדווח על אירוע אבטחה חמור.',
 'r38.risk3':'השרת צריך תעודה אמיתית (Let\'s Encrypt), עדכונים וגיבויים. שרת ציבורי שלא מתעדכן הוא סיכון לכל מי שנרשם אליו.',
 'r38.ack':'קראתי, ואני אחראי להפעלת הרשת לפי הדברים האלה','r38.needAck':'צריך לסמן את האישור לפני הפרסום.',
 'r38.s5':'בדיקה ופרסום','r38.s5h':'העמודים מוכנים. הם תבנית ולא ייעוץ משפטי, ולכן כדאי לעבור עליהם לפני הפרסום. אחרי הפרסום ההרשמה נפתחת.',
 'r38.viewT':'פתיחת תנאי השימוש',
 'pn.terms':'קראתי את {p} ואת {t}, והם מקובלים עליי','pn.termsP':'מדיניות הפרטיות','pn.termsT':'תנאי השימוש','pn.needTerms':'צריך לקרוא ולאשר את מדיניות הפרטיות ואת תנאי השימוש.',
 'pn.regPolicy':'ההרשמה תיפתח אחרי שמנהלי הרשת יפרסמו מדיניות פרטיות ותנאי שימוש.',
 'pn.codeT':'בדקו את המייל','pn.codeP':'שלחנו מייל אל {m}. אם זו כתובת חדשה, יש בו קוד בן 6 ספרות. אם כבר יש לכתובת הזו חשבון, המייל אומר את זה, ונכנסים עם הסיסמה הקיימת.',
 'pn.codeGo':'סיום ההרשמה','pn.codeAgain':'שליחה מחדש','pn.codeSent':'נשלח שוב','mail.exists.s':'כבר יש לך חשבון ב-{org}','mail.exists':'מישהו ניסה להירשם ל-{org} עם כתובת המייל הזו, וכבר יש לה חשבון. אם ניסית להירשם, נכנסים עם הסיסמה הקיימת, וסיסמה שנשכחה מאפסים בעמוד הכניסה. אם לא ניסית, אפשר להתעלם מהמייל: אף אחד לא נכנס לחשבון.'});
Object.assign(I18N.en,{'r38.ppHPub':'On a public network, sign-up opens only once the privacy policy and the terms of use are published. Anyone with an email can sign up, so the pages are stricter than in an organization.',
 'r38.s4':'Terms of use and the operator\'s responsibility','r38.s4h':'The terms of use are built from a template: who runs the network, what may not be posted, that information may be wrong, removal of content and accounts, and no warranty. Add terms of your own here.',
 'r38.terms':'Further terms (optional)','r38.termsH':'Each line is a paragraph on the terms page.',
 'r38.riskT':'What running a public network means','r38.risk1':'Anyone with an email can sign up and post. You are responsible for dealing with forbidden content and accounts that break the terms.',
 'r38.risk2':'You hold personal data of strangers: emails, an activity log and IP addresses. The law requires securing it, answering requests to see and delete it, and reporting a serious security incident.',
 'r38.risk3':'The server needs a real certificate (Let\'s Encrypt), updates and backups. A public server that is not kept up to date is a risk to everyone signed up to it.',
 'r38.ack':'I have read this, and I am responsible for running the network accordingly','r38.needAck':'Tick the confirmation before publishing.',
 'r38.s5':'Check and publish','r38.s5h':'The pages are ready. They are a template, not legal advice, so read them before publishing. Once published, sign-up opens.',
 'r38.viewT':'Open the terms of use',
 'pn.terms':'I have read the {p} and the {t}, and I accept them','pn.termsP':'privacy policy','pn.termsT':'terms of use','pn.needTerms':'Read and accept the privacy policy and the terms of use.',
 'pn.regPolicy':'Sign-up opens once the network admins publish a privacy policy and terms of use.',
 'pn.codeT':'Check your email','pn.codeP':'We sent an email to {m}. If this is a new address, it has a 6-digit code. If this address already has an account, the email says so, and you sign in with the existing password.',
 'pn.codeGo':'Finish signing up','pn.codeAgain':'Send again','pn.codeSent':'Sent again','mail.exists.s':'You already have an account on {org}','mail.exists':'Someone tried to sign up to {org} with this email address, and it already has an account. If it was you, sign in with your existing password, and if you forgot it you can reset it on the sign-in page. If it was not you, you can ignore this email: nobody got into the account.'});
if(R38PUB&&typeof ppBody==='function'){
 const N=5;const ppBody0=ppBody;
 ppBody=function(){const v=PPW.v;if(PPW.step<4){const h=ppBody0();return h.replace(t('pp.step',{a:PPW.step,b:4}),t('pp.step',{a:PPW.step,b:N}))}
  let b=`<p class="small muted ppstep">${t('pp.step',{a:PPW.step,b:N})}</p>`;
  if(PPW.step===4)b+=`<h4>${t('r38.s4')}</h4><p class="small muted">${t('r38.s4h')}</p><label for="ppTerms">${t('r38.terms')}</label><textarea id="ppTerms" rows="4">${esc(v.terms||'')}</textarea><small class="fhint">${t('r38.termsH')}</small>
   <div class="warnbox r38risk">${ms('shield_person',1)}<div><b>${t('r38.riskT')}</b><ul><li>${t('r38.risk1')}</li><li>${t('r38.risk2')}</li><li>${t('r38.risk3')}</li></ul>
   <label class="ppc"><input type="checkbox" id="ppAck" ${v.ack?'checked':''}><span>${t('r38.ack')}</span></label></div></div><div class="err" id="ppAck-err"></div>`;
  if(PPW.step===5)b+=`<h4>${t('r38.s5')}</h4><p class="small muted">${t('r38.s5h')}</p>${v.on?`<p><a class="whoa" href="/privacy-policy" target="_blank" rel="noopener">${ms('open_in_new')} ${t('pp.view')}</a> · <a class="whoa" href="/terms-of-use" target="_blank" rel="noopener">${t('r38.viewT')}</a></p>`:''}`;
  return b};
 const _keep=ppKeep;ppKeep=function(){_keep();const v=PPW.v;const ta=$('ppTerms');if(ta)v.terms=ta.value.slice(0,3000);const a=$('ppAck');if(a)v.ack=a.checked};
 ppGo=function(d){ppKeep();PPW.step=Math.max(1,Math.min(N,PPW.step+d));renderModal();ppFoot();const b=$('mBody');if(b)b.scrollTop=0};
 ppFoot=function(){const m=$('mBody');if(!m)return;const old=m.querySelector('.ppnav');if(old)old.remove();
  m.insertAdjacentHTML('beforeend',`<div class="ppnav">${PPW.step>1?`<button class="btn line" onclick="ppGo(-1)">${t('pp.back')}</button>`:'<span></span>'}
   ${PPW.step<N?`<button class="btn" onclick="ppGo(1)">${t('pp.next')}</button>`:`<span class="ppend">${PPW.v.on?`<button class="btn line" onclick="ppPub(false)">${t('pp.unpub')}</button>`:''}<button class="btn" onclick="ppPub(true)">${ms('publish')}${t('pp.pub')}</button></span>`}</div>`)};
 const _pub=ppPub;ppPub=function(on){ppKeep();if(on&&!PPW.v.ack){PPW.step=4;renderModal();ppFoot();const e=$('ppAck-err');if(e)e.textContent=t('r38.needAck');return}return _pub(on)};
 /* the line in Settings says it */
 render=(function(prev){return function(){const r=prev.apply(this,arguments);try{const row=document.querySelector('#ppRow .fhint');if(row&&!row.dataset.r38){row.dataset.r38=1;row.insertAdjacentHTML('afterend',`<small class="fhint">${t('r38.ppHPub')}</small>`)}}catch(e){}return r}})(render)}

/* sign-up: the terms are ticked, then the code from the email, then the account (a list) */
if(R38PUB&&typeof loginView==='function'){
 loginView=(function(prev){return function(){const h=prev();if(typeof MFA!=='undefined'&&MFA)return h;
  const box=document.createElement('div');box.innerHTML=h;const card=box.querySelector('.card');if(!card)return h;
  if(!RG){const off=card.querySelector('.pnreg p');if(off&&__SRV.signupPolicy===false){off.innerHTML=`${ms('policy',1)} ${t('pn.regPolicy')}`}return box.innerHTML}
  if(RG.pend){const head=card.firstElementChild?card.firstElementChild.outerHTML:'';
   card.innerHTML=head+`<h3 style="margin:8px 0 4px">${t('pn.codeT')}</h3><p class="small muted">${t('pn.codeP',{m:`<bdi dir="ltr">${esc(RG.pend.m)}</bdi>`},1)}</p>
    <label for="vfC">${t('pn.vfCode')}</label><input id="vfC" dir="ltr" inputmode="numeric" autocomplete="one-time-code" maxlength="6" placeholder="000000" onkeydown="if(event.key==='Enter')r38Code()">
    <div class="err" id="vfC-err">${esc(RG.pend.err||'')}</div>
    <button class="btn" style="width:100%;margin-top:12px" onclick="r38Code()" ${RG.busy?'disabled':''}>${ms('verified')}${t('pn.codeGo')}</button>
    <button class="btn sm line" style="margin-top:8px" onclick="r38CodeAgain()">${ms('forward_to_inbox')}${t('pn.codeAgain')}</button>
    <button class="btn sm ghost" style="margin-top:8px" onclick="RG=null;render()">${t('pn.back')}</button>`;return box.innerHTML}
  const go=card.querySelector('button[onclick="pnRegister()"]');
  if(go&&!card.querySelector('#rgT')){const lk=(u,k)=>`<a href="${u}" target="_blank" rel="noopener">${t(k)}</a>`;
   go.insertAdjacentHTML('beforebegin',`<label class="ppc r38terms"><input type="checkbox" id="rgT" ${(RG.v||{}).rgT?'checked':''}><span>${t('pn.terms',{p:lk('/privacy-policy','pn.termsP'),t:lk('/terms-of-use','pn.termsT')},1)}</span></label><div class="err" id="rgT-err">${esc((RG.err||{}).rgT||'')}</div>`)}
  return box.innerHTML}})(loginView);
 window.pnRegister=async function(){const g=id=>($(id)||{}).value||'';RG.v={};['rgN','rgM','rgC','rgR','rgF'].forEach(k=>RG.v[k]=g(k).trim());RG.v.rgT=!!($('rgT')||{}).checked;RG.err={};
  const pw=g('rgP'),min=O('pwMin')||10;
  if(RG.v.rgN.length<2)RG.err.rgN=t('acc.needName');
  if(!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(RG.v.rgM))RG.err.rgM=t('acc.badMail');
  if(pw.length<min)RG.err.rgP=t('pn.pwShort',{n:min});else if(pw!==g('rgP2'))RG.err.rgP2=t('pn.pwDiff');
  if(!RG.v.rgT)RG.err.rgT=t('pn.needTerms');
  if(Object.keys(RG.err).length){render();const f=Object.keys(RG.err)[0];if($(f))$(f).focus();return}
  RG.busy=1;render();
  const j=await pnApi('/api/pub/register',{name:RG.v.rgN,email:RG.v.rgM,password:pw,company:RG.v.rgC,role:RG.v.rgR,field:RG.v.rgF,lang:S.L==='en'?'en':'he',terms:true});
  RG.busy=0;if(j.ok&&j.pending){RG.pend={tok:j.pending,m:RG.v.rgM,err:''};DIRTY.page=DIRTY.modal=false;render();const i=$('vfC');if(i)i.focus();return}
  const k=j.error||'srv.saveFail';if(j.field)RG.err[j.field]=pnErr(k);else RG.err.all=pnErr(k);render();if(j.field&&$(j.field))$(j.field).focus()};
 window.r38Code=async function(){const c=(($('vfC')||{}).value||'').replace(/\D/g,'');if(c.length!==6){RG.pend.err=t('pub.codeBad');render();return}
  RG.busy=1;render();const j=await pnApi('/api/pub/register/code',{pending:RG.pend.tok,code:c});RG.busy=0;
  if(j.ok){DIRTY.page=DIRTY.modal=false;location.reload();return}RG.pend.err=pnErr(j.error);render();const i=$('vfC');if(i)i.focus()};
 window.r38CodeAgain=async function(){const j=await pnApi('/api/pub/register/again',{pending:RG.pend.tok});if(j.ok){RG.pend.err='';toast(t('pn.codeSent'))}else RG.pend.err=pnErr(j.error);render()}}
(function(){const s=document.createElement('style');s.textContent=`.r38terms{display:flex;gap:8px;align-items:flex-start;margin:12px 0 0;font-size:13.5px;line-height:1.5}.r38terms input{margin-top:3px}.r38risk{margin-top:12px;align-items:flex-start}.r38risk ul{margin:6px 0;padding-inline-start:18px}.r38risk .ppc{margin-top:8px}`;document.head.appendChild(s)})();

/* "All activity" of a person on a public network:
   the admins see what the person put on the network, not reads, active days or the grid of days. The server
   leaves them out too (app/person.py). The same in the app. */
if(typeof actBody==='function'){const _ab=actBody;actBody=function(u,j){const h=_ab(u,j);if(!(j&&j.pub))return h;try{const tp=document.createElement('template');tp.innerHTML=h;const r=tp.content;
 r.querySelectorAll('.acttile').forEach(x=>{const i=(x.querySelector('.ms')||{}).textContent;if(['visibility','calendar_month','quiz','school'].includes(i))x.remove()});
 const g=r.querySelector('.actgrid');if(g){const h4=g.previousElementSibling&&g.previousElementSibling.previousElementSibling;const p=g.previousElementSibling;[h4,p,g,r.querySelector('.actkey')].forEach(x=>x&&x.remove())}
 const cols=r.querySelectorAll('.actcols>section');if(cols[1])cols[1].remove();return tp.innerHTML}catch(e){return h}}}

/* Posts that wait for approval: a list for
   whoever approves, at the top of the home page (a public network has no overview) and of the overview in an
   organization, each with "Approve" and the post a tap away. The bell tells them when one arrives ("postWait"). */
Object.assign(I18N.he,{'r38.waitT':'מחכים לאישור','r38.waitN':'{n} פרסומים מחכים לאישור שלך','r38.wait1':'פרסום אחד מחכה לאישור שלך','r38.open':'פתיחה','nts.postWait':'{n} פרסם ומחכה לאישור שלך: "{x}"'});
Object.assign(I18N.en,{'r38.waitT':'Waiting for approval','r38.waitN':'{n} posts wait for your approval','r38.wait1':'One post waits for your approval','r38.open':'Open','nts.postWait':'{n} posted and waits for your approval: “{x}”'});
function r38Waiting(){if(!me()||!(can('curate')||(typeof hasOrg==='function'&&hasOrg(S.me,'admin'))))return [];return (D.extra||[]).filter(p=>p&&p.pending&&!p.del&&p.byId!==S.me)}
function r38WaitHtml(){const w=r38Waiting();if(!w.length)return '';
 return `<section class="panel glass r38wait" id="r38wait"><h4>${ms('hourglass_top')}${t('r38.waitT')}<small>${w.length===1?t('r38.wait1'):t('r38.waitN',{n:w.length})}</small></h4>
  ${w.slice(0,8).map(p=>`<div class="r38wrow"><span class="ms" aria-hidden="true">${TYPES[p.type]||'article'}</span><div><b dir="auto">${esc(p.title||'')}</b><small dir="auto">${esc(typeof shownName==='function'?shownName(p.by):p.by||'')}</small></div>
   <button type="button" class="btn sm line" onclick="openPost('${p.id}')">${t('r38.open')}</button><button type="button" class="btn sm" onclick="approvePost('${p.id}')">${ms('check')}${t('rev.approve')}</button></div>`).join('')}</section>`}
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{if(!S.post&&(S.site==='home'||S.site==='overview')&&!document.getElementById('r38wait')){const h=r38WaitHtml();
 if(h){const main=document.querySelector('#root main');const at=main&&(main.querySelector('.r9ov')||main.querySelector('.feedtools')||main.firstElementChild);if(at)at.insertAdjacentHTML('beforebegin',h)}}}catch(e){}return r}})(render);
(function(){const s=document.createElement('style');s.textContent=`.r38wait{margin-bottom:14px}.r38wrow{display:flex;align-items:center;gap:10px;padding:8px 0;border-top:1px solid var(--line)}.r38wrow:first-of-type{border-top:0}.r38wrow>div{flex:1;min-width:0;display:flex;flex-direction:column}.r38wrow>div small{color:var(--muted)}.r38wrow>.ms{color:var(--primary)}`;document.head.appendChild(s)})();

/* Removing someone from the network: the same window can send the person an
   email, from a template that fits (his three: breaking the terms, offensive content or other people's details, an
   inactive or double account), which the admin can change before sending, or no email. The same when someone leaves
   an organization. Sent before the removal is saved, while the address is still known (/api/admin/removal-mail). */
Object.assign(I18N.he,{'r38.rmMail':'מייל לבעל החשבון','r38.rmNone':'בלי מייל','r38.rmTerms':'הפרת תנאי השימוש','r38.rmContent':'תוכן פוגע או פרטים של אחרים','r38.rmIdle':'חשבון לא פעיל או כפול',
 'r38.rmTermsX':'הסיבה: הפעילות בחשבון הפרה את תנאי השימוש של הרשת. אם לדעתך זו טעות, אפשר לענות למייל הזה.',
 'r38.rmContentX':'הסיבה: פורסם מהחשבון תוכן פוגע, או פרטים אישיים של אנשים אחרים בלי רשות. אם לדעתך זו טעות, אפשר לענות למייל הזה.',
 'r38.rmIdleX':'הסיבה: לא היה שימוש בחשבון זמן רב, או שיש לך חשבון נוסף ברשת. אפשר להירשם שוב בכל זמן.',
 'r38.rmText':'הטקסט במייל','r38.rmTextH':'אפשר לשנות לפני השליחה.','r38.rmFail':'המייל לא נשלח, ולכן החשבון לא הוסר. אפשר לנסות שוב או לבחור "בלי מייל".',
 'mail.removed.s':'החשבון שלך ב-{org} הוסר','mail.removed':'מנהלי {org} הסירו את החשבון שלך. זו ההודעה שלהם:','mail.blocked.s':'החשבון שלך ב-{org} הושבת','mail.blocked':'מנהלי {org} השביתו את החשבון שלך. זו ההודעה שלהם:','ev.removalMail':'מייל הסרה אל {x}'});
Object.assign(I18N.en,{'r38.rmMail':'Email to the account\'s owner','r38.rmNone':'No email','r38.rmTerms':'Breaking the terms of use','r38.rmContent':'Offensive content or others\' details','r38.rmIdle':'Inactive or double account',
 'r38.rmTermsX':'The reason: the account\'s activity broke the network\'s terms of use. If you think this is a mistake, you can reply to this email.',
 'r38.rmContentX':'The reason: the account posted offensive content, or other people\'s personal details without permission. If you think this is a mistake, you can reply to this email.',
 'r38.rmIdleX':'The reason: the account was not used for a long time, or you have another account on the network. You can sign up again at any time.',
 'r38.rmText':'The text of the email','r38.rmTextH':'You can change it before sending.','r38.rmFail':'The email was not sent, so the account was not removed. Try again or choose "No email".',
 'mail.removed.s':'Your account on {org} was removed','mail.removed':'The admins of {org} removed your account. This is their message:','mail.blocked.s':'Your account on {org} was disabled','mail.blocked':'The admins of {org} disabled your account. This is their message:','ev.removalMail':'Removal email to {x}'});
const R38RM={k:'none',x:''};
window.r38RmPick=function(k){const ta=$('r38rmX');if(ta&&R38RM.k!=='none'&&ta.value.trim()!==t('r38.rm'+R38RM.k+'X'))R38RM.x=ta.value;R38RM.k=k;
 const box=$('r38rmBox');if(box)box.hidden=k==='none';if(ta&&k!=='none')ta.value=t('r38.rm'+k+'X');
 document.querySelectorAll('.r38rmk button').forEach(b=>b.classList.toggle('on',b.dataset.k===k))};
if(typeof offboardModal==='function'){const _off=offboardModal;offboardModal=function(id){_off(id);if(!M)return;const u=userById(id);R38RM.k='none';
 const bf=M.bodyFn;M.bodyFn=()=>bf().replace(/<div class="okbox"[^>]*>(?:(?!<\/div>).)*?<span><\/span><\/div>/s,'')+(u&&u.email!==undefined?`<div class="r38rm"><b>${t('r38.rmMail')}</b><div class="seg r38rmk" role="group">${[['none','r38.rmNone'],['Terms','r38.rmTerms'],['Content','r38.rmContent'],['Idle','r38.rmIdle']].map(([k,l])=>`<button type="button" data-k="${k}" class="${R38RM.k===k?'on':''}" onclick="r38RmPick('${k}')">${t(l)}</button>`).join('')}</div>
  <div id="r38rmBox" ${R38RM.k==='none'?'hidden':''}><label for="r38rmX">${t('r38.rmText')}</label><textarea id="r38rmX" data-nodirty rows="4" dir="auto">${R38RM.k==='none'?'':esc(t('r38.rm'+R38RM.k+'X'))}</textarea><small class="fhint">${t('r38.rmTextH')}</small></div></div>`:'');
 const orig=M.onSave;M.onSave=()=>{if(R38RM.k==='none')return orig();const text=(($('r38rmX')||{}).value||'').trim();
  (async()=>{let j=null;try{const r=await fetch('/api/admin/removal-mail',{method:'POST',credentials:'same-origin',headers:{'content-type':'application/json','x-kohai':'1'},body:JSON.stringify({id,text,kind:((document.querySelector('input[name=offk]:checked')||{}).value==='block')?'blocked':'removed'})});j=await r.json()}catch(e){}
   if(!(j&&j.ok)){$('mErr').innerHTML=t('r38.rmFail');return}if(orig()===false)return;save();M=null;$('modal').hidden=true;render()})();return false};renderModal()}}
(function(){const s=document.createElement('style');s.textContent=`.r38rm{margin-top:14px;display:flex;flex-direction:column;gap:8px}.r38rmk{display:flex;flex-wrap:wrap;gap:4px}.r38rmk button{padding:6px 12px;border-radius:var(--rsearch);border:1px solid var(--line);background:var(--soft);color:var(--text);font-size:13px}.r38rmk button.on{background:var(--primary);color:var(--on-primary,#fff);border-color:var(--primary)}`;document.head.appendChild(s)})();


/* The fields in the menu: up to 7
   shown as they are; with more, the 6 with the most posts and "All fields (n)", which opens the rest in place. The
   phone menu and the side column on a computer; the app does the same. */
Object.assign(I18N.he,{'r38.allF':'כל התחומים ({n})','r38.fewF':'פחות תחומים'});Object.assign(I18N.en,{'r38.allF':'All fields ({n})','r38.fewF':'Fewer fields'});
window.r38FieldCut=function(html){try{const F=typeof FIELDS==='object'?Object.keys(FIELDS):[];if(F.length<=7)return html;
 const n={};(D.extra||[]).forEach(p=>{if(p&&p.field)n[p.field]=(n[p.field]||0)+1});
 const keep=new Set([...F].sort((a,b)=>(n[b]||0)-(n[a]||0)).slice(0,6));if(S.field)keep.add(S.field);
 const tp=document.createElement('template');tp.innerHTML=html;const btns=[...tp.content.querySelectorAll('.navb')].filter(b=>/S\.field='/.test(b.getAttribute('onclick')||''));
 if(!btns.length)return html;
 if(!S.allF)btns.forEach(b=>{const k=((b.getAttribute('onclick')||'').match(/S\.field='([^']+)'/)||[])[1];if(k&&!keep.has(k))b.remove()});
 const last=[...tp.content.querySelectorAll('.navb')].filter(b=>/S\.field='/.test(b.getAttribute('onclick')||'')).pop();
 if(last)last.insertAdjacentHTML('afterend',`<button type="button" class="navb r38allf" onclick="event.stopPropagation();S.allF=!S.allF;if(M&&M.bodyFn)renderModal();else render()">${ms(S.allF?'expand_less':'expand_more')}<span>${S.allF?t('r38.fewF'):t('r38.allF',{n:F.length})}</span></button>`);
 return tp.innerHTML}catch(e){return html}};
if(typeof sideNav==='function'){const _sn=sideNav;sideNav=function(){return r38FieldCut(_sn.apply(this,arguments))}}
if(typeof openDrawer==='function'){const _od=openDrawer;openDrawer=function(){const r=_od.apply(this,arguments);try{if(M&&M.bodyFn&&!M.r38f){const f=M.bodyFn;M.r38f=1;M.bodyFn=()=>r38FieldCut(f());renderModal()}}catch(e){}return r}}

/* "What the public network is" moves from Settings to About.
   Settings keep the address field and its line; About (an organization's) has the explanation
   without the "how to set it" paragraph, which is Settings' own. The app does the same. */
if((window.__SRV||{}).kind!=='public'){
 if(typeof siteSettings==='function'){const _ss=siteSettings;siteSettings=function(){return _ss.apply(this,arguments).replace(/<div class="r22pn[^"]*">[\s\S]*?<\/div>/,'')}}
 if(typeof siteAbout==='function'){const _sa=siteAbout;siteAbout=function(){const h=_sa.apply(this,arguments);
  const card=`<section class="panel glass r38pn"><h2 class="abh">${t('r22.pn.t')}</h2>${['what','where','safe','why'].map(k=>`<p>${t('r22.pn.'+k)}</p>`).join('')}</section>`;
  const i=h.lastIndexOf('<section class="panel glass vcl');return i>0?h.slice(0,i)+card+h.slice(i):h.replace(/<\/div>\s*$/,card+'</div>')}}}

/* "Delete the account" for an admin, beside the account's other tools:
   the removal window with deleting chosen, and the email to the
   person in it. The app has the same button. */
Object.assign(I18N.he,{'r38.delAcc':'מחיקת החשבון'});Object.assign(I18N.en,{'r38.delAcc':'Delete the account'});
window.r38DelAcc=function(id){offboardModal(id);const r=document.querySelector('input[name=offk][value=delete]');if(r){r.checked=true;r.dispatchEvent(new Event('change',{bubbles:true}))}};
/* Every notification opens where it belongs.
   A post opens the post; onboarding tasks the onboarding page;
   practice and reviews the practice page; a message to the admins and a security event open a window with the details
   and the way to act on them. Before this, a tap only marked it read. */
Object.assign(I18N.he,{'r38.nt.msgT':'פנייה למנהלי המערכת','r38.nt.from':'מאת','r38.nt.when':'נשלחה','r38.nt.msg':'ההודעה','r38.nt.person':'פתיחת הפרטים שלו','r38.nt.mail':'מענה במייל','r38.nt.secT':'אירוע אבטחה','r38.nt.secGo':'לאירועי האבטחה','r38.nt.close':'סגירה','r38.nt.mailS':'בעקבות הפנייה שלך'});
Object.assign(I18N.en,{'r38.nt.msgT':'Message to the system admins','r38.nt.from':'From','r38.nt.when':'Sent','r38.nt.msg':'The message','r38.nt.person':'Open their details','r38.nt.mail':'Reply by email','r38.nt.secT':'Security event','r38.nt.secGo':'To the security events','r38.nt.close':'Close','r38.nt.mailS':'About your message'});
(function(){const st=document.createElement('style');st.textContent=`
.r38nt{display:grid;gap:12px}.r38nt .hd{display:flex;gap:12px;align-items:center}.r38nt .hd .ms{font-size:28px;width:48px;height:48px;border-radius:14px;display:grid;place-items:center;background:var(--tonal,rgba(90,140,255,.15));color:var(--primary)}
.r38nt dl{display:grid;grid-template-columns:auto 1fr;gap:6px 14px;margin:0}.r38nt dt{color:var(--muted)}.r38nt dd{margin:0}
.r38nt blockquote{margin:0;padding:12px 14px;border-radius:12px;background:var(--surface2,rgba(127,127,127,.08));border-inline-start:3px solid var(--primary);white-space:pre-wrap;line-height:1.6}
.r38nt .acts{display:flex;gap:8px;flex-wrap:wrap}`;document.head.appendChild(st)})();
function r38NtDetail(n){const v=n.v||{};const sec=n.k==='secAlert';const who=v.from&&userById(v.from);
 const title=sec?t('r38.nt.secT'):t('r38.nt.msgT');
 openModal(`${ms(sec?'gpp_maybe':'support_agent')} ${title}`,()=>{const rows=[[t('r38.nt.from'),esc(v.n||'')],[t('r38.nt.when'),esc(noteDate(n.ts))]].filter(r=>r[1]);
  const acts=[];
  if(sec)acts.push(`<button class="btn sm" onclick="closeModal();go('settings');setTimeout(()=>{const s=$('secSec');if(s)s.scrollIntoView({block:'start'})},300)">${ms('gpp_maybe')}${t('r38.nt.secGo')}</button>`);
  else{if(who&&typeof userModal==='function')acts.push(`<button class="btn sm" onclick="closeModal();userModal('${who.id}')">${ms('person')}${t('r38.nt.person')}</button>`);
   if(who&&who.email)acts.push(`<a class="btn sm line" href="mailto:${encodeURIComponent(who.email)}?subject=${encodeURIComponent(t('r38.nt.mailS'))}">${ms('mail')}${t('r38.nt.mail')}</a>`)}
  acts.push(`<button class="btn sm ghost" onclick="closeModal()">${t('r38.nt.close')}</button>`);
  return `<div class="r38nt"><dl>${rows.map(r=>`<dt>${r[0]}</dt><dd dir="auto">${r[1]}</dd>`).join('')}</dl>
   ${sec?`<blockquote dir="auto">${esc(noteText(n))}</blockquote>`:`<div><b>${t('r38.nt.msg')}</b></div><blockquote dir="auto">${esc(v.x||'')}</blockquote>`}
   <div class="acts">${acts.join('')}</div></div>`},null)}
nt2Go=function(id){markRead(0,id);const n=(D.notes||[]).find(x=>x.id===id);const v=(n&&n.v)||{};
 if(!n){render();return}
 if(v.post){closeModal();openPost(v.post);return}
 if(n.k==='contact'||n.k==='secAlert'){r38NtDetail(n);render();return}
 if(/^task/.test(n.k)||n.k==='sureWrong'){closeModal();go('path');return}
 if(/^(drillSet|review)/.test(n.k)){closeModal();go('learn');return}
 r38NtDetail(n);render()};

/* the readiness card on a public network: people to the network, not the organization */
if((window.__SRV||{}).kind==='public'){Object.assign(I18N.he,{"rd.lead": "מה כבר מסודר ומה עוד חסר לפני שמזמינים אנשים לרשת.", "rd.all": "הכל מסודר. אפשר להזמין אנשים לרשת.", "rd.certLocal": "התעודה נוצרה בהתקנה. דפדפנים יזהירו עד שמתקינים לשרת תעודה מוכרת.", "rd.post": "הפרסום הראשון ברשת", "rd.smpH": "כמה מדריכים ותקלות לדוגמה, כדי לראות איך הרשת נראית עם תוכן. נכתבים על שמך."});Object.assign(I18N.en,{"rd.lead": "What is already in place and what is still missing before you invite people to the network.", "rd.all": "Everything is in place. You can invite people to the network.", "rd.certLocal": "The certificate was made at install. Browsers warn until the server gets a trusted certificate.", "rd.post": "The first post on the network", "rd.smpH": "A few sample guides and issues, to see the network with content. Written under your name."})}
/* ================= the log in the reader's language (scan) =================
   "Setting changed: X" kept X in the language of whoever changed it, so a Hebrew log showed "Proxy in front of the
   server". The line now keeps the text key next to the words (xk), and the log shows the words of the reader's
   language. Old lines keep their words. */
(function(){const keyOf=x=>{if(typeof x!=='string'||!x)return null;const d=I18N[S.L]||{};for(const k in d)if(d[k]===x)return k;return null};
 const _log=log;log=function(key,vars,actor){if(vars&&typeof vars.x==='string'&&!vars.xk&&/^ev\.(orgSet|setting|set)/.test(key)){const k=keyOf(vars.x);if(k)vars=Object.assign({},vars,{xk:k})}return _log(key,vars,actor)};
 if(typeof r9LogText==='function'){const _lt=r9LogText;r9LogText=function(e){const v=e&&e.vars;let k=v&&v.xk;
  /* older lines: the words are looked up in both languages */
  if(v&&!k&&typeof v.x==='string'&&e.key==='ev.orgSet'){for(const L of ['he','en']){const d=I18N[L]||{};for(const kk in d)if(d[kk]===v.x){k=kk;break}if(k)break}}
  if(k&&I18N[S.L]&&I18N[S.L][k]!==undefined){e=Object.assign({},e,{vars:Object.assign({},v,{x:t(k)})})}return _lt(e)}}})();
/* a task's name in the reader's language too: approve, finish, return, quiz and sign-off lines carry
   the name in both languages (xl), because a Hebrew log showed "Install a network printer..." from an English approver */
if(typeof r9LogText==='function'){const _ltX=r9LogText;r9LogText=function(e){const v=e&&e.vars;
 if(v&&v.xl&&typeof v.xl==='object'&&typeof v.xl[S.L]==='string'&&v.xl[S.L])e=Object.assign({},e,{vars:Object.assign({},v,{x:v.xl[S.L]})});return _ltX(e)}}
Object.assign(I18N.he,{'ev.sampleRm':'התוכן לדוגמה הוסר'});Object.assign(I18N.en,{'ev.sampleRm':'The sample content was removed'});

/* One of a thing is said in the singular, in every text with a number ("1 steps found", "1 calls saved"
   on a new post). The same list is in the app (Strings.kt, one()). It runs only when one of the text's own numbers
   is 1, so a title that a person wrote is not touched otherwise. */
const R39_EN={steps:'step',calls:'call',posts:'post',answers:'answer',comments:'comment',guides:'guide',issues:'issue',items:'item',questions:'question',photos:'photo',videos:'video',pages:'page',times:'time',days:'day',hours:'hour',minutes:'minute',weeks:'week',months:'month',tries:'try',updates:'update',notifications:'notification',searches:'search',mistakes:'mistake',links:'link',emails:'email',paths:'path',tabs:'tab',tasks:'task',people:'person',attempts:'attempt',jobs:'job',seconds:'second',characters:'character'};
const R39_HE={'שלבים':'שלב אחד','שיחות':'שיחה אחת','פרסומים':'פרסום אחד','תשובות':'תשובה אחת','תגובות':'תגובה אחת','מדריכים':'מדריך אחד','שאלות':'שאלה אחת','תמונות':'תמונה אחת','סרטונים':'סרטון אחד','עמודים':'עמוד אחד','פעמים':'פעם אחת','פריטים':'פריט אחד','מסלולים':'מסלול אחד','עדכונים':'עדכון אחד','התראות':'התראה אחת','טעויות':'טעות אחת','שניות':'שנייה אחת','עובדים':'עובד אחד','אנשים':'אדם אחד','משימות':'משימה אחת','תקלות':'תקלה אחת','קישורים':'קישור אחד','חיפושים':'חיפוש אחד','מיילים':'מייל אחד','תפקידים':'תפקיד אחד','לשוניות':'לשונית אחת','תרגולים':'תרגול אחד','ניסיונות':'ניסיון אחד','תווים':'תו אחד'};
const R39_ENX=new RegExp('(^|[^\\d.,:/\\w])1 (new |more )?('+Object.keys(R39_EN).join('|')+')\\b','g'),R39_HEX=new RegExp('(^|[^\\d.,:/א-ת-])1 ('+Object.keys(R39_HE).join('|')+')(?=$|[.,)<·])','g');
/* where the verb or the adjective changes with the number */
const R39_HEP=[['מוצגים 1 הימים האחרונים','מוצג היום האחרון'],['ב-1 הימים האחרונים','ביום האחרון'],['נשארו 1 ניסיונות','נשאר ניסיון אחד'],['1 תשובות שעבדו','תשובה אחת שעבדה'],['נשארו 1','נשאר 1'],['1 פרסומים שנכתבו בארגון יישארו','פרסום אחד שנכתב בארגון יישאר'],['1 חיפושים השבוע לא מצאו','חיפוש אחד השבוע לא מצא'],['1 חיפושים לא מצאו','חיפוש אחד לא מצא'],['1 משימות מחכות','משימה אחת מחכה'],['1 משימות חפיפה מחכות','משימת חפיפה אחת מחכה'],['1 שאלות שעוד אין להן','שאלה אחת שעוד אין לה'],['1 תקלות פתוחות','תקלה פתוחה אחת'],['1 תמונות שמורות','תמונה אחת שמורה'],['1 תמונות לשלב הזה. הן יישמרו','תמונה אחת לשלב הזה. היא תישמר'],['1 התראות חדשות','התראה חדשה אחת'],['1 פרסומים מחכים','פרסום אחד מחכה'],['1 מדריכים לא עודכנו','מדריך אחד לא עודכן'],['1 מחכות','אחת מחכה'],['1 חוסמים','אחד חוסם'],['נשלחו 1 מיילים','נשלח מייל אחד'],['נוספו 1 שאלות','נוספה שאלה אחת'],['נמחקו 1 שאלות','נמחקה שאלה אחת'],['שונו 1 שאלות','שונתה שאלה אחת'],['שונו 1 תשובות','שונתה תשובה אחת'],['1 שאלות','שאלה אחת'],['1 פרסומים','פרסום אחד'],['1 תקלות','תקלה אחת'],['1 תמונות','תמונה אחת'],['1 סרטונים','סרטון אחד'],['1 פריטים','פריט אחד'],['1 עובדים','עובד אחד'],['1 עדכונים','עדכון אחד'],['1 לשוניות','לשונית אחת'],['ל-1 אנשים','לאדם אחד']];
const R39_ENP=[['1 people have','1 person has'],['1 posts are','1 post is'],['1 tasks wait','1 task waits'],['1 posts wait','1 post waits'],['1 items have no','1 item has no'],['1 posts written in the organization stay','1 post written in the organization stays'],['1 practice sets','1 practice set'],['the last 1 days','the last day'],['every 1 days','every day']];
function r39One(s,he){for(const [x,y] of (he?R39_HEP:R39_ENP)){const i=s.indexOf(x);if(i>=0&&!(/^1/.test(x)&&/[\d.,:/]/.test(s[i-1]||''))&&!/[\dא-תa-z]/.test(s[i+x.length]||''))s=s.slice(0,i)+y+s.slice(i+x.length)}
 return he?s.replace(R39_HEX,(m,a,w)=>a+R39_HE[w]):s.replace(R39_ENX,(m,a,x,w)=>a+'1 '+(x||'')+R39_EN[w])}
t=(function(prev){return function(k,v,r){const s=prev(k,v,r);return v&&typeof s==='string'&&/1( |$)/.test(s)&&Object.values(v).some(x=>x===1||x==='1')?r39One(s,S.L==='he'):s}})(t);
