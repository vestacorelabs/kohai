/* ================= The pages of a public network =================
   1. A public network has pages of its own: Settings are six groups shown one at a time (network, joining, posts,
      emails, privacy and accessibility, server) and About is the network's page (fields, what is written here, what
      people see about you, who runs it), not the organization's story.
   2. Wording and boxes left from the organization: the public account badge, the user name, the "who can read" box
      with one choice, the unit picker in the account window ("Units"), "leaves the organization", "calls saved".
   3. Both kinds: settings sections that were dropped into the first group land in their own group; the label of the
      name choice in the profile said "Contact name" (had reused the key). */
const R31PUB=(window.__SRV||{}).kind==='public';
Object.assign(I18N.he,{'new.anonH':'הפרסום יופיע בשם "{n}", בלי חברה ותפקיד.'});
Object.assign(I18N.en,{'new.anonH':'Shown as “{n}”, with no company or job title.'});
t=(function(prev){return function(k,v){if(k==='new.anonH'&&!(v&&v.n))return prev(k,Object.assign({},v,{n:prev('pv.anonName')}));return prev.apply(this,arguments)}})(t);

if(R31PUB){
 Object.assign(I18N.he,{'side.public':'בית','pv.anonName':'אנונימי','pv.title':'מה רואים עליך','pv.preview':'כך ייראה פרסום שלך',
  'pv.subPub':'זה מה שמופיע ליד הפרסומים שלך.','pv.photoH':'כשזה כבוי, מופיעה האות הראשונה של השם שלך במקום התמונה.','pv.expertsHPub':'לפי תחום.',
  'pv.anon':'לפרסם בלי שם, כברירת מחדל','s2.workH':'מופיעים ליד השם שלך בפרסומים.','s2.checkH':'בודקת בזמן הכתיבה, לפני שהפרסום עולה.',
  'pn.orgT':'קישור לארגון','pn.orgNone':'החשבון לא מקושר לארגון. מי שעובד בארגון שמשתמש ב-Kohai מקשר אותו מהפרופיל שלו שם.',
  'r10.pubDet':'עם המייל הזה נכנסים. הוא גלוי למנהלי הרשת, ולא לשאר החברים.',
  'new.publicS':'כל מי שרשום לרשת','aud.public':'כל מי שרשום לרשת',
  'pub.warnU':'כל מי שרשום לרשת רואה את הפרסומים ואת השם, התפקיד והחברה של מי שכתב אותם. לא מפרסמים שמות של לקוחות, כתובות של אתרים, סיסמאות או כל דבר סודי.',
  'pub.warnA':'כל מי שיש לו מייל יכול להירשם, וכל מה שמתפרסם גלוי לכל מי שרשום.','p.saved':'פתר ל-{n}','ov.top':'מה פתר להכי הרבה אנשים','set.lead':'מה שנקבע כאן חל על כל מי שברשת.',
  'off.btn':'הסרה מהרשת','off.title':'הסרת {n} מהרשת','off.lead':'מה קורה לחשבון? הפרסומים נשארים ברשת בכל מקרה.','off.posts':'{a} פרסומים יישארו ברשת.','off.noPub':'',
  'off.btnH':'בוחרים מה קורה לחשבון ולפרסומים שלו.','perm.admin':'הגדרות, הרשאות ויומן','perm.curate':'תגיות ואישור פרסומים','rl.can.editor':'{w}. עורך, מסתיר ומוחק כל פרסום.','users.units':'היקף','me.units':'היקף','roles.lead':'',
  'pset.net':'הרשת','pset.netS':'שם, לוגו, תחומים ומנהלים','pset.join':'הרשמה וכניסה','pset.joinS':'שרת המייל, סיסמאות ואימות',
  'pset.posts':'פרסומים','pset.postsS':'סוגים, אישור, קבצים וחיפוש','pset.mails':'מיילים','pset.mailsS':'מה נשלח, למי ומתי',
  'pset.care':'פרטיות ונגישות','pset.careS':'איש קשר, מחיקת חשבונות ובדיקות','pset.server':'השרת','pset.serverS':'כתובת, תעודה, גיבוי ועדכונים','pset.nav':'חלקי ההגדרות',
  'pab.lead':'אנשי מקצוע ממקומות שונים כותבים כאן מדריכים, תקלות שנפתרו ושאלות, לפי תחום.','pab.kind':'רשת ציבורית של Kohai',
  'pab.meta':'{u} חברים · {p} פרסומים','pab.fieldsT':'התחומים','pab.n0':'עוד אין פרסומים','pab.n1':'פרסום אחד','pab.n':'{n} פרסומים',
  'pab.writeT':'מה כותבים כאן','pab.guide':'שלבים למשהו שעושים הרבה, עם תמונות וסרטונים.','pab.issue':'מה היה, מה ניסית ומה עבד בסוף.',
  'pab.question':'מי שיודע עונה, ומי ששאל מסמן איזו תשובה עבדה.','pab.file':'טופס, רשימת בדיקה או מסמך שחוזרים אליו.',
  'pab.solved':'מי שפרסום פתר לו את הבעיה לוחץ "זה פתר לי". המספר ליד הפרסום הוא כמה אנשים לחצו.',
  'pab.notT':'מה נשאר בחוץ','pab.not':'שמות של לקוחות, כתובות של אתרים, סיסמאות ופרטים של רשת פנימית. המערכת בודקת בזמן הכתיבה: סיסמאות נחסמות, ופרטי רשת פנימיים מסומנים לפני הפרסום.',
  'pab.seeT':'מה רואים עליך','pab.see':'ליד כל פרסום מופיעים השם, התפקיד והחברה של מי שכתב. בפרופיל בוחרים בין שם מלא, שם פרטי עם אות ראשונה של המשפחה, ופרסום בלי שם. כתובת המייל גלויה למנהלי הרשת, ולא לשאר החברים.',
  'pab.seeGo':'לפרופיל שלי','pab.runT':'מי מפעיל את הרשת','pab.admins':'מנהלי הרשת','pab.priv':'מה נשמר עליי','pab.kohaiT':'על Kohai'});
 Object.assign(I18N.en,{'side.public':'Home','pv.anonName':'Anonymous','pv.title':'What people see about you','pv.preview':'This is how your post looks',
  'pv.subPub':'This is what appears next to your posts.','pv.photoH':'When off, the first letter of your name shows in place of the photo.','pv.expertsHPub':'By field.',
  'pv.anon':'Post without a name by default','s2.workH':'Shown next to your name on posts.','s2.checkH':'Checks while you write, before the post goes up.',
  'pn.orgT':'Link to an organization','pn.orgNone':'This account is not linked to an organization. If your organization uses Kohai, link it from your profile there.',
  'r10.pubDet':'You sign in with this email. The network admins can see it, other members cannot.',
  'new.publicS':'Everyone signed up to the network','aud.public':'Everyone signed up to the network',
  'pub.warnU':'Everyone signed up to the network sees the posts, and the name, job title and company of whoever wrote them. Do not post customer names, site addresses, passwords or anything confidential.',
  'pub.warnA':'Anyone with an email can sign up, and everything posted is seen by everyone signed up.','p.saved':'Fixed it for {n}','ov.top':'Fixed it for the most people','set.lead':'What is set here applies to everyone on the network.',
  'off.btn':'Remove from the network','off.title':'Remove {n} from the network','off.lead':'What happens to the account? The posts stay on the network either way.','off.posts':'{a} posts stay on the network.','off.noPub':'',
  'off.btnH':'Choose what happens to the account and its posts.','perm.admin':'Settings, permissions, log','perm.curate':'Tags and approving posts','rl.can.editor':'{w}. Edits, hides and deletes any post.','users.units':'Scope','me.units':'Scope','roles.lead':'',
  'pset.net':'The network','pset.netS':'Name, logo, fields and admins','pset.join':'Joining and sign-in','pset.joinS':'Mail server, passwords and two-step',
  'pset.posts':'Posts','pset.postsS':'Kinds, approval, files and search','pset.mails':'Emails','pset.mailsS':'What is sent, to whom and when',
  'pset.care':'Privacy and accessibility','pset.careS':'Contact, account deletion and reviews','pset.server':'The server','pset.serverS':'Address, certificate, backup and updates','pset.nav':'Settings sections',
  'pab.lead':'People from different places write guides, fixed faults and questions here, by field.','pab.kind':'A Kohai public network',
  'pab.meta':'{u} members · {p} posts','pab.fieldsT':'Fields','pab.n0':'No posts yet','pab.n1':'1 post','pab.n':'{n} posts',
  'pab.writeT':'What is written here','pab.guide':'Steps for something done often, with photos and videos.','pab.issue':'What happened, what you tried and what worked in the end.',
  'pab.question':'Whoever knows answers, and the asker marks the answer that worked.','pab.file':'A form, a checklist or a document people come back to.',
  'pab.solved':'When a post fixes your problem, press “Fixed it”. The number next to a post is how many people did.',
  'pab.notT':'What stays out','pab.not':'Customer names, site addresses, passwords and details of an internal network. The system checks while you write: passwords are blocked, and internal network details are flagged before posting.',
  'pab.seeT':'What people see about you','pab.see':'Each post shows the name, job title and company of its writer. In your profile you choose between your full name, your first name with the first letter of your family name, and posting without a name. Your email address is seen by the network admins, not by other members.',
  'pab.seeGo':'To my profile','pab.runT':'Who runs the network','pab.admins':'Network admins','pab.priv':'What is kept about me','pab.kohaiT':'About Kohai'});

 /* ---------- About: the network's own page ---------- */
 siteAbout=(function(prev){return function(){const tp=document.createElement('template');tp.innerHTML=prev.apply(this,arguments);
  try{const doc=tp.content.querySelector('.aboutdoc')||tp.content;const head=doc.querySelector('.abhead');const vcl=doc.querySelector('.vclsec');if(!head||!vcl)return tp.innerHTML;
   const posts=(typeof allPosts==='function'?allPosts():[]).filter(p=>!p.del);const F=Object.entries(typeof FIELDS==='object'?FIELDS:{});
   const cnt=n=>n===0?t('pab.n0'):n===1?t('pab.n1'):t('pab.n',{n});
   const admins=D.assign.filter(a=>a.role==='sys_admin').map(a=>D.users.find(u=>u.id===a.user)).filter(u=>u&&!u.blocked&&!u.del);
   const org=(D.org&&D.org.name)||{};const name=org[S.L]||org.he||org.en||'';
   const lead=head.querySelector('p');if(lead)lead.innerHTML=`${name&&name!=='Kohai'?`<b class="pab-name" dir="auto">${esc(name)}</b> `:''}<span>${t('pab.lead')}</span><small class="pab-meta num">${t('pab.meta',{u:D.users.filter(u=>!u.del).length,p:posts.length})}</small>`;
   const kinds=[['guide','menu_book'],['issue','build'],['question','help'],['file','description']].filter(([k])=>typeof TYPES!=='object'||TYPES[k]);
   const body=`<section class="panel glass pab">
    <div class="pab-s"><h2 class="abh">${t('pab.fieldsT')}</h2><div class="pab-fields">${F.map(([k,f])=>`<button type="button" onclick="S.field='${esc(k)}';S.post=null;go('home')">${ms(f.i||'category')}<span><b dir="auto">${esc(nm(f))}</b><small class="num">${cnt(posts.filter(p=>p.field===k).length)}</small></span></button>`).join('')}</div></div>
    <div class="pab-s"><h2 class="abh">${t('pab.writeT')}</h2><dl class="pab-kinds">${kinds.map(([k,i])=>`<div><dt>${ms(i)}${t('type.'+k)!==('type.'+k)?t('type.'+k):t('new.'+k)}</dt><dd>${t('pab.'+k)}</dd></div>`).join('')}</dl><p>${t('pab.solved')}</p>
     <h3 class="pab-h3">${t('pab.notT')}</h3><p>${t('pab.not')}</p></div>
    <div class="pab-s"><h2 class="abh">${t('pab.seeT')}</h2><p>${t('pab.see')}</p><div class="pab-btns"><button type="button" class="btn line sm" onclick="go('me')">${ms('person')}${t('pab.seeGo')}</button><button type="button" class="btn line sm" onclick="privacyNotice()">${ms('policy')}${t('pab.priv')}</button></div></div>
    <div class="pab-s"><h2 class="abh">${t('pab.runT')}</h2><p>${t('about.b4')}</p>${admins.length?`<div class="pab-adm"><span class="muted small">${t('pab.admins')}</span>${admins.map(u=>`<span class="pab-who"><span class="ava b" aria-hidden="true">${esc((u.display||'?').trim().charAt(0))}</span><bdi>${esc(u.display||'')}</bdi></span>`).join('')}</div>`:''}</div>
    <div class="pab-s"><h2 class="abh">${t('pab.kohaiT')}</h2><p dir="auto">${t('qa.nameP')}</p><p>${t('about.one2')}</p></div></section>`;
   [...doc.querySelectorAll(':scope>section')].forEach(s=>{if(s!==vcl)s.remove()});head.insertAdjacentHTML('afterend',body);head.classList.add('pab-head');vcl.classList.add('pab-vcl')}catch(e){console.error(e)}
  return tp.innerHTML}})(siteAbout);

 /* ---------- Settings: six groups, one shown at a time ---------- */
 const PSET=[['net','hub',['corporate_fare','#pnFields','category']],['join','person_add',['mail','lock']],['posts','edit_note',['edit_note','perm_media','#semSec']],
  ['mails','forward_to_inbox',['#r9mail','forward_to_inbox']],['care','privacy_tip',['privacy_tip','#axSet','#anSec','#secSec']],
  ['server','dns',['language','#tlsSec','#pxSec','verified_user','lan','backup','#bkEnc','#rsSec','#licSec','#ctSec','#srSec']]];
 const psKey=s=>{const id=s.id?'#'+s.id:'',ic=(s.querySelector('h4 .ms')||{}).textContent||'';let c=PSET.find(x=>id&&x[2].includes(id));if(!c)c=PSET.find(x=>x[2].includes(ic));return c?[c[0],c[2].indexOf(id&&c[2].includes(id)?id:ic)]:['server',99]};
 window.psetGo=function(k){S.pset=k;const w=document.querySelector('.pset');if(!w)return;w.dataset.on=k;w.querySelectorAll('.psnav button').forEach(b=>{const on=b.dataset.k===k;b.classList.toggle('on',on);b.setAttribute('aria-selected',on?'true':'false');if(on&&innerWidth<1000)b.scrollIntoView({inline:'center',block:'nearest'})});
  const top=w.getBoundingClientRect().top;if(top<0)scrollTo({top:scrollY+top-76})};
 window.r31Pset=function(){if(S.site!=='settings')return;const cats=document.querySelector('#root .setcats');if(!cats)return;
  let w=document.querySelector('#root .pset');
  if(!w){w=document.createElement('div');w.className='pset';w.innerHTML=`<nav class="psnav" role="tablist" aria-label="${t('pset.nav')}">${PSET.map(([k,i])=>`<button type="button" role="tab" data-k="${k}" onclick="psetGo('${k}')">${ms(i)}<span><b>${t('pset.'+k)}</b><small>${t('pset.'+k+'S')}</small></span></button>`).join('')}</nav><div class="psbody">${PSET.map(([k,i])=>`<div class="pscat" data-k="${k}" role="tabpanel"><h2 class="psh">${t('pset.'+k)}</h2></div>`).join('')}</div>`;
   cats.after(w);cats.classList.add('r31gone');const nav=document.querySelector('#root .setnav');if(nav)nav.classList.add('r31gone')}
  const pend=[...cats.querySelectorAll('.setgrid>section')];
  pend.forEach(s=>{const [k,o]=psKey(s);s.dataset.pso=o;const box=w.querySelector(`.pscat[data-k="${k}"]`);const after=[...box.querySelectorAll(':scope>section')].find(x=>+x.dataset.pso>o);if(after)after.before(s);else box.appendChild(s)});
  w.querySelectorAll('.pscat').forEach(c=>{const empty=!c.querySelector(':scope>section');c.classList.toggle('none',empty);const b=w.querySelector(`.psnav button[data-k="${c.dataset.k}"]`);if(b)b.hidden=empty});
  const on=S.pset&&!w.querySelector(`.pscat[data-k="${S.pset}"]`).classList.contains('none')?S.pset:'net';if(w.dataset.on!==on||!w.querySelector('.psnav .on')){w.dataset.on=on;w.querySelectorAll('.psnav button').forEach(b=>{b.classList.toggle('on',b.dataset.k===on);b.setAttribute('aria-selected',b.dataset.k===on?'true':'false')})}};
 /* something asks to scroll to a section of another group: its group opens first */
 (function(){const prev=Element.prototype.scrollIntoView;Element.prototype.scrollIntoView=function(){try{const c=this.closest&&this.closest('.pscat');if(c&&S.pset!==c.dataset.k)psetGo(c.dataset.k)}catch(e){}return prev.apply(this,arguments)}})();

 /* ---------- what is left of the organization in windows and pages ---------- */
 window.r31Pub=function(){
  /* profile: every account here is a public one, and people sign in with the email */
  document.querySelectorAll('#root .r10badge.pub,#root .linkedacc .r10now').forEach(e=>e.remove());
  const u=typeof me==='function'&&me();
  if(u&&S.site==='me'){document.querySelectorAll('#root [data-r10]>code').forEach(e=>{if(e.textContent===u.username)e.remove()});
   document.querySelectorAll('#root .pfrow').forEach(r=>{const s=r.querySelector('span');if(s&&s.textContent===t('pf.user'))r.remove()})}
  /* a new post: one audience, so no choice to show */
  document.querySelectorAll('#root button.scope.on').forEach(b=>{if(b.parentElement.querySelectorAll(':scope>button.scope').length!==1)return;const l=b.previousElementSibling;if(l&&l.tagName==='LABEL')l.remove();const w=b.nextElementSibling;if(w&&w.classList.contains('warnbox'))w.style.marginTop='0';b.remove()});
  /* "Fixed it" is not a phone call here */
  document.querySelectorAll('.saved>.ms').forEach(m=>{if(m.textContent==='call_end')m.textContent='task_alt'});
  /* the account window: no units to choose from, and "member" is what every account already is */
  const sc=document.getElementById('aScope');if(sc&&sc.options.length<2){const k=sc.nextElementSibling;if(k&&k.classList.contains('kpick'))k.hidden=true}
  const mem=((D.roles||[]).find(r=>r.id==='member')||{}).name||{};const mn=mem[S.L]||mem.he;
  document.querySelectorAll('#modal .rolerow').forEach(r=>{const b=r.querySelector('b'),s=r.querySelector('b+span.muted');if(s)s.remove();if(b&&mn&&b.textContent===mn)r.hidden=true});
  const ar=document.getElementById('aRole');if(ar&&ar.querySelector('option[value="member"]')&&ar.nextElementSibling&&ar.nextElementSibling.classList.contains('kpseg')){
   ar.querySelector('option[value="member"]').remove();const seg=ar.nextElementSibling;const mb=seg.querySelector('[data-v="member"]');if(mb)mb.remove();
   const first=seg.querySelector('button');if(first){ar.value=first.dataset.v;seg.querySelectorAll('button').forEach(x=>{const on=x===first;x.classList.toggle('on',on);x.setAttribute('aria-checked',on?'true':'false');x.tabIndex=on?0:-1});const h=document.getElementById('aHint');if(h&&typeof roleHint==='function')h.innerHTML=roleHint(ar.value)}}
  document.querySelectorAll('#modal p.small.muted').forEach(p=>{if(!p.textContent.trim()&&!p.children.length)p.remove()});
  r31Pset()};
}

/* ---------- both kinds: a settings section goes to its own group, wherever the code that adds it dropped it ---------- */
/* a long settings section runs in two columns: the row that starts the second column sits right under the title's
   line, so its own top line is not drawn. And the room the phone's bottom bar needs is not kept where there is no bar. */
function r31Lines(){const bn=document.querySelector('.bnav');const bar=bn&&getComputedStyle(bn).display!=='none'&&bn.offsetHeight>1;document.body.classList.toggle('r31nobar',!bar);
 if(S.site!=='settings')return;document.querySelectorAll('#root .setsec').forEach(sec=>{const h=sec.querySelector(':scope>h4');if(!h||sec.offsetHeight<2)return;const hb=h.getBoundingClientRect().bottom;
  sec.querySelectorAll('.setrow,label.sw').forEach(r=>{const near=r.getBoundingClientRect().top-hb<14;if(near!==(r.dataset.r31t==='1')){r.dataset.r31t=near?'1':'0';r.style.setProperty('border-top-color',near?'transparent':'')}})})}
const R31HOME={semSec:'content',axSet:'security',anSec:'security',secSec:'security'};
function r31Org(){if(S.site!=='settings')return;Object.entries(R31HOME).forEach(([id,k])=>{const s=document.getElementById(id),g=document.getElementById('setgrid-'+k);if(s&&g&&s.parentElement!==g&&s.parentElement&&s.parentElement.classList.contains('setgrid')&&!s.parentElement.classList.contains('setadvgrid'))g.appendChild(s)  /* a section in the advanced part stays there: moving it back made the two fight on every frame */})}
/* ---------- a redraw that does not flicker ----------
   Every redraw builds the whole page again. Two things made that visible:
   1. Some twenty parts (settings sections, the app section, lines, the side column) are added by code that waits for
      the next frame after it sees the page change, each one waking the next: seven settings sections were gone for
      eight frames after every switch, and the page jumped by 1,300px and back. While a redraw settles, a callback
      asked for "the next frame" runs before the browser paints, so the first picture the person sees is complete.
   2. A picture already on screen was thrown away and asked from the server again (media is "no-cache": each time it
      is shown the server confirms the person may see it), so it blinked on every redraw. The same element goes back
      into the new page; a picture is asked from the server when a page is opened, not on every redraw of it. */
const R31S={on:0,n:0,id:1e9,off:new Set(),raf:window.requestAnimationFrame.bind(window),caf:window.cancelAnimationFrame.bind(window)};
window.requestAnimationFrame=function(cb){if(!R31S.on||R31S.n>400)return R31S.raf(cb);R31S.n++;const id=++R31S.id;
 queueMicrotask(()=>{if(R31S.off.delete(id))return;try{cb(performance.now())}catch(e){console.error(e)}});return id};
window.cancelAnimationFrame=function(id){if(id>1e9)R31S.off.add(id);else R31S.caf(id)};
function r31Settle(){if(!R31S.on)setTimeout(()=>{R31S.on=0;R31S.n=0;R31S.off.clear()},0);R31S.on=1}
const r31ImgKey=i=>(i.getAttribute('src')||'')+'|'+i.className;
function r31Keep(fn,scope){const old=new Map();try{document.querySelectorAll(scope).forEach(i=>{if(i.complete&&i.naturalWidth>0){const k=r31ImgKey(i);(old.get(k)||old.set(k,[]).get(k)).push(i)}})}catch(e){}
 const r=fn();
 try{if(old.size)document.querySelectorAll(scope).forEach(n=>{const l=old.get(r31ImgKey(n));if(!l||!l.length||l.includes(n))return;const o=l.shift();if(o.isConnected)return;
   [...o.attributes].forEach(a=>{if(!n.hasAttribute(a.name))o.removeAttribute(a.name)});[...n.attributes].forEach(a=>{if(o.getAttribute(a.name)!==a.value)o.setAttribute(a.name,a.value)});n.replaceWith(o)})}catch(e){console.error(e)}
 return r}
(function(){let q=0;const pass=()=>{q=0;try{const pb=getComputedStyle(document.body).paddingBottom;if(pb!==pass.pb){pass.pb=pb;document.documentElement.style.setProperty('--r31pb',pb)}r31Lines();if(R31PUB)r31Pub();else r31Org()}catch(e){console.error(e)}};addEventListener('resize',()=>{if(!q)q=requestAnimationFrame(pass)});
 render=(function(prev){return function(){const a=arguments,me_=this;r31Settle();const r=r31Keep(()=>prev.apply(me_,a),'#root img,header img');pass();return r}})(render);
 if(typeof renderModal==='function')renderModal=(function(prev){return function(){const a=arguments,me_=this;r31Settle();return r31Keep(()=>prev.apply(me_,a),'#modal img')}})(renderModal);
 new MutationObserver(()=>{if(!q)q=requestAnimationFrame(pass)}).observe(document.documentElement,{childList:true,subtree:true});
 const s=document.createElement('style');s.textContent=`
.r31gone{display:none!important}
/* one line between two rows, not the first one's bottom and the next one's top (jobs group, emails, the overview) */
.onbrow+.onbrow,.r10jg+.setrow,.r10jg+label.sw,.r10jg+div>.setrow:first-child,.r10jg+div>label.sw:first-child{border-top:0!important}
/* a page that fits the screen does not scroll: the body's 20px under the accessibility button were added to a full-height page */
body .app{min-height:calc(100vh - var(--r31pb,0px))!important}
.r10jdrop>.r10jg:last-child{border-bottom:0!important}
html:not(.appmode) body.r31nobar{padding-bottom:20px!important}
/* under the last card on phones and tablets: room for the "new post" button above the bar, and no more (it was 164px) */
@media(max-width:860px){body .layout{padding-bottom:86px!important}}
/* public settings */
.pset{display:grid;grid-template-columns:minmax(0,1fr);gap:14px;align-items:start}
.psnav{display:flex;gap:6px;overflow-x:auto;scrollbar-width:none;padding:2px 2px 6px;margin:0 -2px;scroll-snap-type:x proximity}
.psnav::-webkit-scrollbar{display:none}
.psnav button{flex:none;display:flex;align-items:center;gap:8px;padding:8px 14px;border-radius:var(--rsearch);border:1px solid var(--line);background:var(--soft);color:var(--text);font-size:13.5px;text-align:start;scroll-snap-align:start;min-height:44px;transition:background-color .16s,border-color .16s,color .16s}
.psnav button small{display:none}
.psnav button b{font-weight:500}
.psnav button .ms{font-size:19px;color:var(--primary)}
.psnav button:hover{border-color:var(--primary)}
.psnav button.on{background:var(--primary);border-color:var(--primary);color:var(--on-primary,#fff)}
.psnav button.on b{font-weight:600}
.psnav button.on .ms{color:inherit}
.pscat{display:none}
.pset[data-on="net"] .pscat[data-k="net"],.pset[data-on="join"] .pscat[data-k="join"],.pset[data-on="posts"] .pscat[data-k="posts"],.pset[data-on="mails"] .pscat[data-k="mails"],.pset[data-on="care"] .pscat[data-k="care"],.pset[data-on="server"] .pscat[data-k="server"]{display:block}
.pscat>section{margin:0 0 14px!important;width:auto}
.pscat>section:last-child{margin-bottom:0!important}
.psh{position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
@media(min-width:1000px){
 .pset{grid-template-columns:236px minmax(0,780px);gap:22px}
 .psnav{flex-direction:column;overflow:visible;position:sticky;top:84px;padding:0;margin:0;gap:2px}
 .psnav button{border-color:transparent;background:transparent;border-radius:12px;padding:9px 12px;align-items:flex-start;width:100%}
 .psnav button span{display:flex;flex-direction:column;gap:1px;min-width:0}
 .psnav button small{display:block;font-size:12px;color:var(--muted);line-height:1.35}
 .psnav button .ms{margin-top:1px}
 .psnav button:hover{background:var(--soft);border-color:transparent}
 .psnav button.on{background:var(--soft);border-color:var(--line);color:var(--text)}
 .psnav button.on .ms{color:var(--primary)}
 .psnav button.on b{color:var(--primary)}
}
/* public About */
.pab{padding:6px 22px!important}
.pab-s{padding:18px 0;border-top:1px solid var(--line)}
.pab-s:first-child{border-top:0}
.pab-s>.abh{border:0!important;padding:0!important;margin:0 0 10px!important}
.pab-s p{margin:0 0 10px;max-width:68ch;line-height:1.7}
.pab-s p:last-child{margin-bottom:0}
.pab-h3{font-size:15px;margin:16px 0 6px}
.pab-fields{display:grid;grid-template-columns:repeat(auto-fill,minmax(190px,1fr));gap:8px}
.pab-fields button{display:flex;align-items:center;gap:10px;padding:10px 12px;border-radius:12px;border:1px solid var(--line);background:var(--soft);color:var(--text);text-align:start;min-height:52px;transition:border-color .16s,background-color .16s}
.pab-fields button:hover{border-color:var(--primary)}
.pab-fields .ms{color:var(--primary);font-size:22px}
.pab-fields span{display:flex;flex-direction:column;min-width:0}
.pab-fields b{font-weight:600;font-size:14px}
.pab-fields small{color:var(--muted);font-size:12px}
.pab-kinds{display:grid;grid-template-columns:repeat(auto-fit,minmax(230px,1fr));gap:10px 26px;margin:0 0 12px}
.pab-kinds dt{display:flex;align-items:center;gap:7px;font-weight:600}
.pab-kinds dt .ms{font-size:19px;color:var(--primary)}
.pab-kinds dd{margin:2px 0 0;color:var(--muted);font-size:13.5px;line-height:1.55}
.pab-btns{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px}
.pab-adm{display:flex;flex-wrap:wrap;align-items:center;gap:8px 14px;margin-top:12px}
.pab-who{display:inline-flex;align-items:center;gap:7px;font-weight:500}
.pab-who .ava{width:26px;height:26px;font-size:12px}
.pab-head .pab-name{display:block;font-weight:700;font-size:1.15em;margin-bottom:2px}
.pab-head .pab-meta{display:block;margin-top:6px;color:var(--muted);font-size:13px}
@media(max-width:600px){.pab{padding:2px 14px!important}.pab-fields{grid-template-columns:1fr 1fr}.pab-fields button{padding:9px 10px;gap:8px}}
@media(prefers-reduced-motion:reduce){.psnav button,.pab-fields button{transition:none}}`;document.head.appendChild(s);pass()})();
