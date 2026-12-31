/* ================= Fixes from the full working-day test =================
   Loaded last (build_server.py). Each part says what was found. */
Object.assign(I18N.he,{'common.required':'צריך שם, בעברית או באנגלית (מספיקה שפה אחת).',
 'qa.icon':'סמל {n}','mail.by':'מבית','qa.nameT':'למה Kohai','qa.nameP':'קוהאי (後輩, kōhai) ביפנית הוא הצעיר: מי שהגיע אחרי ולומד ממי שהיה שם לפניו, הסנפאי (先輩, senpai). בשביל הרגע הזה נבנתה המערכת. מי שחדש בצוות או במשימה מוצא את מה שהקודמים כבר כתבו, ולא צריך להתקשר לאף אחד. ומי שלמד כותב בשביל הבא, ומכאן השורה שמתחת ללוגו.','qa.pubOff':'הרשת הציבורית עוד לא מחוברת לשרת הזה, ולכן אי אפשר לפרסם בה מכאן. פרסום לארגון עובד כרגיל.','r10.v.pickS':'רק היחידות שמסמנים','qa.repT':'משהו כאן לא מעודכן?','qa.repH':'מדווחים לעורכים, והם מתקנים או מחזירים לכותב.','qa.repBtn':'דיווח על שלב לא מעודכן',
 'qa.repTitle':'דיווח: לא מעודכן','qa.repStep':'איזה שלב','qa.repAll':'כל המדריך','qa.repNote':'מה השתנה','qa.repPh':'למשל: הכפתור נקרא עכשיו "שחרור"',
 'qa.repNeed':'צריך לכתוב מה השתנה.','qa.repSent':'נשלח לעורכים. תודה.','ev.report':'דיווח שלא מעודכן: {x}',
 'mailerr.refused':'השרת לא מקבל חיבורים בפורט הזה. בודקים את הכתובת ואת הפורט.','mailerr.dns':'לא נמצא שרת בשם הזה. בודקים את כתובת השרת.',
 'mailerr.timeout':'השרת לא ענה. ייתכן שחומת אש חוסמת את הפורט.','mailerr.auth':'שם המשתמש או הסיסמה של המייל לא נכונים.',
 'mailerr.tls':'ההצפנה לא הצליחה. בדרך כלל STARTTLS עובד בפורט 587 ו-TLS בפורט 465.','mailerr.addr':'השרת סירב לכתובת השולח או לכתובת הנמען.',
 'mailerr.plain':'לא שולחים סיסמה בלי הצפנה. בוחרים STARTTLS או TLS.','mailerr.nohost':'עוד לא הוגדר שרת מייל.'});
Object.assign(I18N.en,{'common.required':'A name is needed, in Hebrew or in English (one language is enough).',
 'qa.icon':'Icon {n}','mail.by':'by','qa.nameT':'Why Kohai','qa.nameP':'Kōhai (後輩) is Japanese for the junior: the one who joined later and learns from the senpai (先輩) who came before. Kohai is built for that moment. Someone new to a team or a task finds what the people before them already wrote, and does not have to call anyone. And whoever learned writes it for the next one, which is the line under the logo.','qa.pubOff':'The public network is not connected to this server yet, so posting there is not possible from here. Posting to the organization works as usual.','r10.v.pickS':'Only the units you tick','qa.repT':'Something here out of date?','qa.repH':'Tell the editors. They fix it or send it back to the writer.','qa.repBtn':'Report an outdated step',
 'qa.repTitle':'Report: out of date','qa.repStep':'Which step','qa.repAll':'The whole guide','qa.repNote':'What changed','qa.repPh':'For example: the button is now called "Release"',
 'qa.repNeed':'Write what changed.','qa.repSent':'Sent to the editors. Thank you.','ev.report':'Reported as out of date: {x}',
 'mailerr.refused':'The server does not accept connections on this port. Check the address and the port.','mailerr.dns':'No server was found with this name. Check the server address.',
 'mailerr.timeout':'The server did not answer. A firewall may block the port.','mailerr.auth':'The mail username or password is wrong.',
 'mailerr.tls':'Encryption failed. STARTTLS usually works on port 587 and TLS on port 465.','mailerr.addr':'The server refused the sender or the recipient address.',
 'mailerr.plain':'A password is not sent without encryption. Choose STARTTLS or TLS.','mailerr.nohost':'No mail server is set yet.'});

/* units, regions and categories: a name in one language is enough, like the organization name.
   The page shows the other language's name when one is missing (nm()). */
readNames=function(){const en=$('nEn').value.trim(),he=$('nHe').value.trim();if(!en&&!he){$('mErr').innerHTML=t('common.required');return null}return{en,he}};

/* adding a person: the role picked in the list was lost unless "+" was pressed, and the job of a new person was lost
   (the job wrapper read the username before the form was read). Also: no "edited" line when nothing about the person
   changed (only the mentor or the roles), and a line for a new mentor */
saveUser=(function(prev){return function(){
 if(typeof syncDraft==='function')syncDraft();
 const d=draft;if(d&&!d.assigns.length&&$('aRole')&&$('aScope')&&rolesEditable(d)){const role=$('aRole').value,scope=$('aScope').value;if(role&&scope&&canGrant(role,scope))d.assigns.push({role,scope})}
 const old=d&&d.id?userById(d.id):null;const snap=old?JSON.stringify([old.display,old.email,old.phone,old.region,old.units]):null;
 const mOld=d&&d.id?(D.mentor||{})[d.id]||'':'';const n=D.audit.length;
 const ok=prev.apply(this,arguments);if(ok===false)return ok;
 if(old&&snap===JSON.stringify([old.display,old.email,old.phone,old.region,old.units])){const i=D.audit.findIndex((e,k)=>k>=n&&e.key==='ev.userEdit');if(i>=0)D.audit.splice(i,1)}
 const u=d.id?userById(d.id):D.users.find(x=>x.username===d.username);
 if(u){const mNew=(D.mentor||{})[u.id]||'';if(mNew!==mOld&&mNew)log('ev.mentorSet',{user:u.display,x:(userById(mNew)||{}).display||''})}
 return ok}})(saveUser);

/* the log: the page writes what it did in words, and the server adds a general line for the same change
   ("added people", "added roles"). Only the line in words is shown when both exist. */
siteLog=(function(prev){return function(){const all=D.audit;
 const ui=all.filter(e=>e.vars&&e.vars.ui);
 D.audit=all.filter(e=>!(e.key==='ev.change'&&ui.some(x=>x.actor===e.actor&&Math.abs(x.ts-e.ts)<4000)));
 try{return prev()}finally{D.audit=all}}})(siteLog);

/* the icon choices for a category had no names for screen readers (they read "desktop_windows") */
renderModal=(function(prev){return function(){const r=prev.apply(this,arguments);
 try{document.querySelectorAll('#modal button[onclick^="CM.icon="]').forEach((b,i)=>{b.setAttribute('aria-label',t('qa.icon',{n:i+1}));b.setAttribute('aria-pressed',b.classList.contains('on')?'true':'false');const s=b.querySelector('.ms');if(s)s.setAttribute('aria-hidden','true')})}catch(e){}
 return r}})(renderModal);

/* a reader reports a step that is out of date. The review queue, the note back to the writer and the server rule
   ("report" from anyone) were there, but no page let anyone send a report. */
let RP={pid:null};
function reportModal(pid){const p=postById(pid);if(!p)return;RP={pid};const steps=p.steps||[];
 openModal(`${ms('flag')} ${t('qa.repTitle')}`,()=>`<p class="small muted" dir="auto" style="margin-top:0">${esc(p.title)}</p>
  ${steps.length?`<label for="rpS">${t('qa.repStep')}</label><select id="rpS"><option value="0">${t('qa.repAll')}</option>${steps.map((s,i)=>`<option value="${i+1}">${i+1}. ${esc(String(s[1]||'').slice(0,60))}</option>`).join('')}</select>`:''}
  <label for="rpN">${t('qa.repNote')}</label><textarea id="rpN" dir="auto" rows="3" placeholder="${esc(t('qa.repPh'))}"></textarea><div class="err" id="rpN-err"></div>`,
  ()=>{const note=($('rpN').value||'').trim();if(!note){$('rpN-err').textContent=t('qa.repNeed');$('rpN').focus();return false}
   const st=$('rpS')?+$('rpS').value:0;const now=new Date();
   D.reviews=D.reviews||[];D.reviews.unshift({id:newId('rv'),kind:'report',post:pid,step:st,note:note.slice(0,600),from:me().display,at:`${now.getDate()}.${now.getMonth()+1}.${now.getFullYear()}`,st:'open'});
   log('ev.report',{x:p.title});setTimeout(()=>toast(t('qa.repSent')),50);return true})}
if(typeof postRail==='function'){postRail=(function(prev){return function(p){const h=prev.apply(this,arguments);
 if(!p||p.public||p.type!=='guide'||!me()||!(me().units||[]).length)return h;
 return h+`<div class="panel glass qa-rep"><h4>${ms('flag')}${t('qa.repT')}</h4><p class="small muted" style="margin:4px 0 10px">${t('qa.repH')}</p><button class="btn sm line" onclick="reportModal('${p.id}')">${ms('flag')}${t('qa.repBtn')}</button></div>`}})(postRail)}
/* a report about the whole guide (step 0) says so, not "step 0" */
if(typeof revModal==='function'){revModal=(function(prev){return function(id){const out=prev(id);
 /* the button that closes the report as fine said "Save": its own words were set after the window was drawn */
 const sb=document.querySelector('#modal button[onclick="modalSave()"]');if(sb&&M&&M.yes)sb.textContent=M.yes;const r=(D.reviews||[]).find(x=>x.id===id);
 if(r&&r.kind==='report'&&!r.step){const z=t('rev.stepN',{n:0});document.querySelectorAll('#mBody dd').forEach(dd=>{const n=dd.firstChild;if(n&&n.nodeType===3&&n.textContent.startsWith(z))n.textContent=t('qa.repAll')+n.textContent.slice(z.length)})}return out}})(revModal)}

/* writing on the public side: the organization server never keeps a public post (by design), so "Publish" sent
   it, the server refused it, and the page opened a post that did not exist and switched accounts with no word.
   Now the form says so before anything is written, and nothing is sent. */
if(typeof publish==='function'){publish=(function(prev){return function(){if(typeof NP!=='undefined'&&NP.vis==='public'&&(window.__SRV||{}).kind!=='public'){toast(t('qa.pubOff'));return}return prev.apply(this,arguments)}})(publish)}
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{if(S.site==='new'&&typeof NP!=='undefined'&&NP.vis==='public'&&(window.__SRV||{}).kind!=='public'){
 const b=document.querySelector('#root button[onclick="publish()"]');if(b&&!document.querySelector('.qa-puboff')){b.disabled=true;b.insertAdjacentHTML('beforebegin',`<div class="warnbox qa-puboff">${ms('public_off',1)}<span>${t('qa.pubOff')}</span></div>`)}}}catch(e){}return r}})(render);

/* About: what the name means and why it was chosen */
if(typeof siteAbout==='function'&&window.__SRV&&window.__SRV.lockup){siteAbout=(function(prev){return function(){const h=prev();const i=h.indexOf('</header>');if(i<0)return h;
 return h.slice(0,i+9)+`<section class="panel glass qa-name"><h3>${t('qa.nameT')}</h3><p dir="auto">${t('qa.nameP')}</p></section>`+h.slice(i+9)}})(siteAbout)}

/* the mail test in the settings said the exception ("ConnectionRefusedError: [Errno 111]") */
if(typeof testMail==='function'){testMail=async function(){const b=$('srvTest');if(b)b.disabled=true;let j={};
 try{const r=await SRV.api('/api/admin/mail/test',{method:'POST',body:'{}'});j=await r.json()}catch(e){j={ok:false,error:t('srv.offline')}}
 if(b)b.disabled=false;const why=j.why&&j.why!=='other'?t('mailerr.'+j.why):(j.error&&t(j.error)!==j.error?t(j.error):String(j.error||'?').slice(0,140));
 toast(j.ok?t('srv.testOk',{to:j.to,s:j.server}):t('srv.testFail',{e:why}))}}

/* the practice builder kept what was typed only when an item was added or moved. Any redraw in between (the page
   asks the server every 15 seconds and redraws when someone else changed something, or a save error came back)
   wiped the typed questions. Now every redraw keeps them first. */
/* only what was typed since the last keep is kept here, so a change the page itself just made (a refused answer
   accepted, a step added) is not overwritten by the older text still on the screen */
let QA_DIRTY=0;document.addEventListener('input',e=>{if(e.target&&e.target.closest&&e.target.closest('.r10db,.r10dbi')||(e.target&&/^db/.test(e.target.id||'')))QA_DIRTY=1},true);
if(typeof dbKeep==='function'){dbKeep=(function(prev){return function(){QA_DIRTY=0;return prev.apply(this,arguments)}})(dbKeep)}
render=(function(prev){return function(){try{if(QA_DIRTY&&typeof R10!=='undefined'&&R10.db&&typeof dbKeep==='function'&&document.getElementById('dbT'))dbKeep()}catch(e){}
 QA_DIRTY=0;
 const a=document.activeElement,fid=a&&/^db/.test(a.id||'')&&/^(INPUT|TEXTAREA)$/.test(a.tagName)?a.id:'';/* only the practice builder: elsewhere a kept focus would hold off the updates from the server */let s0=null,s1=null;try{s0=a.selectionStart;s1=a.selectionEnd}catch(e){}
 const r=prev.apply(this,arguments);
 /* the builder field the person is typing in stays focused after the redraw */
 if(fid){const b=document.getElementById(fid);if(b&&b!==document.activeElement){try{b.focus({preventScroll:true});if(s0!=null)b.setSelectionRange(s0,s1)}catch(e){}}}
 /* the answers box redrew the item when it lost focus, and the field just clicked was replaced, so the first
    letters typed there went nowhere. The redraw now waits until the focus has moved. */
 try{document.querySelectorAll('.r10dbi textarea[onchange],.r10dbi input[onchange]').forEach(e=>{if(e.dataset.qa)return;e.dataset.qa=1;const h=e.getAttribute('onchange');e.removeAttribute('onchange');e.addEventListener('change',ev=>{setTimeout(()=>window.__runCode(e,h,ev),0)})})}catch(e){}
 return r}})(render);

/* the top bar of the management pages: on a small laptop (1024) in English the last tabs were cut off.
   Tighter tabs, a fade at the end when they still do not fit, and the open tab scrolled into view. */
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{const n=document.querySelector('nav.pagetabs');
 if(n){const over=n.scrollWidth>n.clientWidth+2;n.classList.toggle('qa-over',over);const on=n.querySelector('.on,[aria-current]');if(over&&on)on.scrollIntoView({block:'nearest',inline:'nearest'})}}catch(e){}return r}})(render);

(function(){const s=document.createElement('style');s.textContent=`
/* a phone: the categories are one row that scrolls sideways (a rule for small screens drew them as a tall grid) */
@media (max-width:760px){html body .catrow.catrow.catrow:not(.qw .catrow):not(.appmode .catrow),html body .app:not(.appmode .app) .feedbar.fb10 .chips.catrow.catrow{display:flex!important;flex-wrap:nowrap!important;overflow-x:auto!important;grid-template-columns:none!important}
 html body .catrow.catrow.catrow:not(.qw .catrow) .chip.chip{flex:0 0 auto!important;width:auto!important;white-space:nowrap!important;min-height:0}}
@media (max-width:1280px){nav.pagetabs a{padding-inline:9px!important;gap:5px!important}}
nav.pagetabs.qa-over{-webkit-mask-image:linear-gradient(to right,#000 92%,transparent);mask-image:linear-gradient(to right,#000 92%,transparent)}
[dir=rtl] nav.pagetabs.qa-over{-webkit-mask-image:linear-gradient(to left,#000 92%,transparent);mask-image:linear-gradient(to left,#000 92%,transparent)}
.qa-rep h4{display:flex;align-items:center;gap:6px;margin:0}
/* less empty space everywhere (again): tighter rows, panels and page edges */
html body .setrow{padding-top:9px!important;padding-bottom:9px!important}
html body .panel,html body .setsec{padding:12px!important;margin-bottom:10px}
html body main.pageonly{margin-inline:auto!important;padding:14px 16px!important}
html body .rail{padding-bottom:12px!important}
html body .pagehead{margin-bottom:6px!important}
html body .setcath{margin-bottom:6px!important}
html body .setsec h4{margin-bottom:6px!important;padding-bottom:6px!important}
html body .aboutdoc{max-width:1120px!important}
html body .abhead.abhead-c{padding-top:10px!important;padding-bottom:10px!important}
html body .aboutdoc>section,html body .aboutdoc>header{margin-bottom:10px!important}
html body .setgrid{align-items:start!important}
html body .catrowi{padding:5px 0!important}
html body .catrowi .btn.sm{padding-block:4px!important}
html body .setnav{margin-bottom:8px!important}
@media (max-width:760px){html body .setnav{flex-wrap:nowrap!important;overflow-x:auto;scrollbar-width:none}html body .setnav button{flex:0 0 auto;white-space:nowrap}}
.qa-name{margin:14px 0}.qa-name h3{display:flex;align-items:center;gap:8px;margin:0 0 8px;font-size:17px}.qa-name p{margin:0;line-height:1.7;max-width:70ch}.qa-name .qa-line{margin-top:8px;font-weight:600;color:var(--primary);text-align:start}`;document.head.appendChild(s)})();

(function(){const st=document.createElement('style');st.textContent=`
/* sticky columns start where they already sit, so the first bit of scrolling does not move them 6px */
.side,.rail{top:82px!important;max-height:calc(100vh - 98px)!important}
`;document.head.appendChild(st)})();

/* the logo needs no name field: nothing prints it, and the list of saved logos takes the file name */
if(typeof qwUpload==='function'){const _qu2=qwUpload;qwUpload=function(inp){const f=inp.files&&inp.files[0];
 if(f&&!String(QW.name||'').trim())QW.name=(typeof fixNameFromFile==='function'&&fixNameFromFile(f))||'Logo';return _qu2.apply(this,arguments)}}
/* the page no longer waits for the open-pages check before drawing itself: opening always takes a place (the
   newest page wins), so the wait only showed "loading" for a moment on every page and on every move between the
   organization and the public network. A page pushed out later still stops, as before. */
if(typeof R10!=='undefined'&&S.me&&R10.tab==null)R10.tab='ok';
/* settings: when one column comes out much longer than the other, the empty part beside it stays empty. Then the sections stand one under the other, and a long section lays its own rows in two columns. */
function qaBalance(){if(innerWidth<1000)return;document.querySelectorAll('.setgrid').forEach(g=>{
 g.classList.remove('qa-one');g.querySelectorAll('.qa-split').forEach(x=>x.classList.remove('qa-split'));
 const cols={};[...g.children].forEach(c=>{const k=Math.round(c.offsetLeft/50);cols[k]=(cols[k]||0)+c.offsetHeight+14});
 const h=Object.values(cols);if(h.length<2){if(g.children.length>1)g.classList.add('qa-one');return}  /* WebKit left the second column empty */if(Math.max(...h)-Math.min(...h)<220)return;
 g.classList.add('qa-one');[...g.children].forEach(c=>{if(c.offsetHeight>380&&c.querySelectorAll('.setrow').length>3)c.classList.add('qa-split')})})}
(function(){const prev=render;render=function(){const r=prev.apply(this,arguments);try{qaBalance()}catch(e){}return r}})();
addEventListener('resize',()=>{clearTimeout(qaBalance.t);qaBalance.t=setTimeout(()=>{try{qaBalance()}catch(e){}},150)});
(function(){const st=document.createElement('style');st.textContent=`
html body .setgrid.qa-one{columns:1!important}
html body .setsec.qa-split{columns:2;column-gap:32px}
html body .setsec.qa-split>*{break-inside:avoid}
html body .setsec.qa-split>h4,html body .setsec.qa-split>h3,html body .setsec.qa-split>p,html body .setsec.qa-split>.setcath{column-span:all}
/* the sticker preview stays below the top bar while the steps scroll */
html body .qw-prev{top:92px!important;max-height:calc(100vh - 108px);overflow-y:auto;overscroll-behavior:contain;scrollbar-width:thin}
/* the side columns fit the window: they stay in place, and only scroll inside themselves when taller than it */
html body .side,html body .rail{overscroll-behavior:contain;scrollbar-width:thin}
@media (min-width:901px){html body:not(.appmode) .prail{top:78px;max-height:calc(100vh - 94px);overflow-y:auto;overscroll-behavior:contain;scrollbar-width:thin}}`;document.head.appendChild(st)})();
/* bands that show for half a second on every page (every card, post and chip blurred the page
   behind it, over a background fixed to the window, so the browser drew the blur again in tiles on every paint and
   scroll. The background behind them is a smooth gradient, so the blur changed nothing that can be seen. Now the
   background is one fixed layer, and only what floats over moving content (top bar, bottom bar, windows) blurs. */
(function(){const st=document.createElement('style');st.textContent=`
html body .app,html body .appstage{background:none!important}
html body .app::before,html body .appstage::before{content:"";position:fixed;inset:0;z-index:-1;background:var(--bgfx);pointer-events:none}
html body .app,html body .appstage{position:relative;isolation:isolate}
/* an icon keeps its square while its font loads, so the line around it does not move when it appears */
html body .ms{width:1em;height:1em;overflow:hidden;flex:none;text-align:center}
html body :is(.glass,.panel,.post,.waitbox,.hero,.search,.side,.rail,.chip,.prail,.lbopt,.setsec,.qw-prev):not(.topbar):not(.bnav):not(.sheet):not(.modal *){-webkit-backdrop-filter:none!important;backdrop-filter:none!important}`;document.head.appendChild(st)})();
/* windows and columns that scroll for nothing. At the Windows display scale
   of 125% the page is 1525 by 780 points: a window held 92% of the height, 26 points less than its content, and
   fractional pixels left columns 1 or 2 points taller than their box. A window now takes the height of the screen
   minus its margins, and a box that is taller than its content by 3 points or less does not scroll. */
(function(){const st=document.createElement('style');st.textContent=`html body .sheet{max-height:calc(100vh - 32px)}`;document.head.appendChild(st)})();
function qaTinyScroll(){try{
 document.querySelectorAll('.side,.rail,.prail,.sheet,.qw-prev,.main').forEach(e=>{e.style.overflowY='';const d=e.scrollHeight-e.clientHeight;
  if(d>0&&d<=3&&/(auto|scroll)/.test(getComputedStyle(e).overflowY))e.style.overflowY='hidden'});
 const h=document.documentElement;h.style.overflowY='';const d=h.scrollHeight-innerHeight;if(d>0&&d<=3)h.style.overflowY='hidden'}catch(e){}}
(function(){const r=render;render=function(){const x=r.apply(this,arguments);qaTinyScroll();return x};
 if(typeof renderModal==='function'){const m=renderModal;renderModal=function(){const x=m.apply(this,arguments);qaTinyScroll();return x}}
 addEventListener('resize',()=>{clearTimeout(qaTinyScroll.t);qaTinyScroll.t=setTimeout(qaTinyScroll,120)})})();
/* fields that disappear into a dark page (the field color was almost the color of the
   page, with a 9% line around it. In every theme, light and dark, a field is now a step lighter than the panel it sits
   on, with a line that can be seen, a stronger one on hover and the theme's color on focus. Selects look the same. */
(function(){const st=document.createElement('style');st.textContent=`
html body .dark{--field:color-mix(in srgb,#ffffff 7%,transparent)}
html body .nothing.dark{--field:color-mix(in srgb,#ffffff 8%,#0b0b0b)}
html body .light{--field:#ffffff}
html body :is(input:not([type=checkbox]):not([type=radio]):not([type=range]):not([type=color]):not([type=file]),select,textarea){
 background-color:var(--field)!important;border:1px solid color-mix(in srgb,var(--text) 22%,transparent)!important;color:var(--text)}
html body :is(input:not([type=checkbox]):not([type=radio]):not([type=range]):not([type=file]),select,textarea):hover{border-color:color-mix(in srgb,var(--text) 34%,transparent)!important}
html body :is(input:not([type=checkbox]):not([type=radio]):not([type=range]):not([type=file]),select,textarea):focus{border-color:var(--primary)!important;outline:none;box-shadow:0 0 0 3px color-mix(in srgb,var(--primary) 25%,transparent)!important}
html body select option{background:var(--bg);color:var(--text)}
html body :is(input,textarea)::placeholder{color:var(--muted);opacity:.8}
html body :is(input,select,textarea).bad{border-color:#e5484d!important}
/* the organization's name, bigger and in the text color (small and off to the side, the sign-in page too) */
html body .topbar .brand>div>small{font-size:13.5px!important;font-weight:600;color:var(--text)!important;opacity:.82}
html body .lg-org{display:flex;align-items:center;gap:10px;margin:14px 0 4px;padding:10px 14px;border-radius:12px;background:color-mix(in srgb,var(--primary) 10%,transparent);border:1px solid color-mix(in srgb,var(--primary) 24%,transparent);width:100%}
html body .lg-org .ms{color:var(--primary);font-size:22px}
html body .lg-org b{font-size:17px;font-weight:700;color:var(--text)}
html body .lg-org small{display:block;font-size:12px;color:var(--muted);font-weight:400}
/* "from Vesta Core Labs": the label over a bigger logo, centered, apart from the menu by a line (ugly, small) */
html body .r10by{flex-direction:column;align-items:center;gap:6px;font-size:12px;letter-spacing:.3px}
html body .r10by .plate{max-width:150px!important;flex:none!important;width:150px}
html body .side .r10by{margin:12px 10px 4px;padding-top:14px;border-top:1px solid var(--line);opacity:1}
html body .login .r10by{margin-top:22px}
html body .login .r10by .plate{width:170px;max-width:170px!important}
`;document.head.appendChild(st)})();
if(typeof loginView==='function'){loginView=(function(prev){return function(){const h=prev();const org=nm((D.org||{}).name)||'';if(!org)return h;
 return h.replace(/<div class="muted small">([^<]*)<\/div><\/div><\/div>/,(m,x)=>x.trim()?`</div></div><div class="lg-org">${ms('corporate_fare',1)}<span><small>${t('lg.orgT')}</small><b dir="auto">${esc(org)}</b></span></div>`:m)}})(loginView)}
Object.assign(I18N.he,{'lg.orgT':'נכנסים אל'});Object.assign(I18N.en,{'lg.orgT':'Signing in to'});
/* a click that does not arrive (in Chrome on Windows every click works only the second time;
   it did not happen here in any test). When the button is pressed and released in the same place and the browser
   sends no click, the page now gives that click itself, once, and writes a line in the console
   with what was under the pointer, so the cause can still be found. */
(function(){let PD=null;const SEL='button,a[href],[onclick],[role=button],[role=tab],summary,label,input[type=checkbox],input[type=radio],select';
 document.addEventListener('pointerdown',e=>{if(e.button!==0||!e.isPrimary){PD=null;return}PD={x:e.clientX,y:e.clientY,t:Date.now(),el:e.target}},true);
 document.addEventListener('click',()=>{PD=null},true);
 document.addEventListener('pointerup',e=>{const p=PD;if(!p||e.button!==0)return;
  if(Math.hypot(e.clientX-p.x,e.clientY-p.y)>8||Date.now()-p.t>900){PD=null;return}
  setTimeout(()=>{if(PD!==p)return;PD=null;const el=document.elementFromPoint(e.clientX,e.clientY);const tg=el&&el.closest&&el.closest(SEL);
   if(!tg||tg.disabled||(tg.matches('input,select')&&tg===document.activeElement))return;
   try{console.warn('kohai: lost click',{down:p.el&&p.el.outerHTML.slice(0,120),downConnected:p.el&&p.el.isConnected,up:el.outerHTML.slice(0,120)})}catch(_){}
   tg.click()},60)},true)})();
