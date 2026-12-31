/* ================= The backup settings ================= */

/* ---------- a field with dir="auto" that is still empty is laid out left to right by the browser (the hint is not
   counted), so on a Hebrew page the hint "מה קרה, מתי, ומי גילה" stood on the left
   While the hint shows, the field takes the page's direction; once something is typed, dir="auto" decides as before. */
(function(){const s=document.createElement('style');s.textContent=`
html[dir=rtl] body input[dir=auto]:placeholder-shown,html[dir=rtl] body textarea[dir=auto]:placeholder-shown{direction:rtl;text-align:right}
html[dir=ltr] body input[dir=auto]:placeholder-shown,html[dir=ltr] body textarea[dir=auto]:placeholder-shown{direction:ltr;text-align:left}`;document.head.appendChild(s)})();

/* ---------- a window cut to a strip with its buttons half hidden:
   the window's height limit follows the visible screen, which shrinks to almost nothing while the keyboard
   is up. The window now keeps a floor for its title and buttons, and the dark layer behind it scrolls when the screen
   is shorter than that, so the buttons can always be reached. */
(function(){const s=document.createElement('style');s.textContent=`
html body #modal:not([hidden]){overflow-y:auto;place-items:safe center}
html body #modal .sheet:not(.drawer-sheet){min-height:min(220px,calc(100vh - 32px))}`;document.head.appendChild(s)})();

/* ---------- the direction of each piece of text is set when the page is drawn (fixTextDirs), but parts that load later
   and are drawn on their own (the backup list, the security events, the encrypted backup card) missed it, so the same
   line read in one order before the first redraw and in another after it (two screenshots of the backup list). Whatever is added to the page later gets the same pass, once per frame. */
(function(){let q=false;new MutationObserver(ms=>{if(q||!ms.some(m=>m.addedNodes.length))return;q=true;
 requestAnimationFrame(()=>{q=false;try{if(typeof fixTextDirs==='function')fixTextDirs()}catch(e){}})}).observe(document.documentElement,{childList:true,subtree:true})})();

/* ---------- a YouTube video's name on its play button: kept inside the button, in the middle */
(function(){const s=document.createElement('style');s.textContent=`html body .vyt-ph .ytplay b{padding:0 18px;text-align:center;max-width:100%;overflow-wrap:anywhere}`;document.head.appendChild(s)})();

/* ---------- names with a geresh or "&" read "צ&#39;רלי": t() escapes the values it puts in, and
   75 places gave it a value they had already escaped. A value escaped twice is brought back to once, here at the end
   of every t(). The texts themselves hold no escaped characters, so nothing else changes. */
(function(){const prev=t;t=function(){const s=prev.apply(this,arguments);return typeof s==='string'&&s.indexOf('&amp;')>=0?s.replace(/&amp;(amp|lt|gt|quot|#39);/g,'&$1;'):s}})();

/* ---------- a card's title is its link (role=link) and was 22px tall: WCAG 2.2 asks 24px for a target (axe target-size). The line keeps its look; the clickable box is 24px at least. */
(function(){const s=document.createElement('style');s.textContent=`html body article .pb>h3[role=link]{min-height:24px;display:flex;align-items:center}`;document.head.appendChild(s)})();

/* ---------- the side menu on a short screen: the menu scrolls inside
   itself, but nothing showed there was more below, and its bottom ran under the accessibility button in the corner.
   It now ends above that button, the end fades while there is more to scroll, and the chosen page is scrolled into view. */
(function(){const s=document.createElement('style');s.textContent=`
@media (min-width:861px){html body .layout>aside.side{max-height:calc(100dvh - 160px)!important;overscroll-behavior:contain;scrollbar-width:thin}
}
@media (min-width:861px) and (max-height:860px){html body .layout>aside.side{gap:0;padding-block:8px}html body .layout>aside.side .navb{padding-block:6px;min-height:36px}html body .layout>aside.side .sep{margin:4px 10px}html body .layout>aside.side .lbl{padding-top:4px}}
@media (min-width:861px){html body .layout>aside.side.more{-webkit-mask-image:linear-gradient(to bottom,#000 calc(100% - 36px),transparent);mask-image:linear-gradient(to bottom,#000 calc(100% - 36px),transparent)}}`;
document.head.appendChild(s);
 const mark=()=>{const a=document.querySelector('.layout>aside.side');if(!a)return;
  const more=a.scrollHeight-a.scrollTop-a.clientHeight>4;a.classList.toggle('more',more);
  if(!a.dataset.r28){a.dataset.r28=1;a.addEventListener('scroll',mark,{passive:true});const on=a.querySelector('.navb.on');
   if(on){const r=on.getBoundingClientRect(),q=a.getBoundingClientRect();if(r.bottom>q.bottom-36)a.scrollTop+=r.bottom-q.bottom+48}}};
 let q=false;new MutationObserver(()=>{if(q)return;q=true;requestAnimationFrame(()=>{q=false;try{mark()}catch(e){}})}).observe(document.documentElement,{childList:true,subtree:true});
 addEventListener('resize',()=>{try{mark()}catch(e){}})})();

/* ---------- two-step sign-in in one card: the code by email and the
   authenticator app sat in two cards, both titled two-step. Now one card, "Two-step sign-in", with the email code as
   a switch (when the organization leaves it to each person) and the authenticator app under it. The app, once on,
   is asked instead of the email (main.py, login). */
Object.assign(I18N.he,{'mfa.card':'אימות דו-שלבי','mfa.byMail':'קוד במייל'});
Object.assign(I18N.en,{'mfa.card':'Two-step sign-in','mfa.byMail':'Code by email'});
(function(){const s=document.createElement('style');s.textContent=`
html body #mfaMine #totpSec{margin-top:12px;padding-top:12px;border-top:1px solid var(--line)}
html body #totpSec h5{margin:0 0 6px;font-size:14px;font-weight:600;display:flex;align-items:center;gap:6px}`;document.head.appendChild(s)})();
mfaMine=function(){if(O('mfa')!=='user'||!me()||S.site!=='me'||S.post||S.metab!=='settings'||$('mfaMine'))return;const first=document.querySelector('.setsec');if(!first)return;
 const sec=document.createElement('section');sec.className='panel glass setsec';sec.id='mfaMine';
 sec.innerHTML=`<h4>${ms('verified_user')}${t('mfa.card')}</h4>${sw(me().mfa,"me().mfa=this.checked?1:0;save()",t('mfa.byMail'),t('mfa.mineH'))}`;first.before(sec)};
(function(){const prevSec=totpSection;totpSection=function(){let h=prevSec();const inside=!!$('mfaMine');
  const head=`<h4>${ms('verified_user')}${t('totp.title')}</h4>`;
  if(inside)h=h.replace('<section class="panel glass setsec" id="totpSec">','<div id="totpSec">').replace(/<\/section>$/,'</div>').replace(head,`<h5>${t('totp.title')}</h5>`);
  else h=h.replace(head,`<h4>${ms('verified_user')}${t('mfa.card')}</h4><h5>${t('totp.title')}</h5>`);
  return h};
 const prev=render;render=function(){prev();try{const m=$('mfaMine'),s=$('totpSec');if(m&&s&&s.parentElement!==m){s.outerHTML='';m.insertAdjacentHTML('beforeend',totpSection())}}catch(e){console.error(e)}}})();

/* ---------- the list of a field such as "Type" in the stages window opened away from its field, lower and to the side,
   and ran off the window. With a larger text size the page is zoomed (body zoom), and the
   list's position, taken from the screen, was zoomed once more. The position and sizes are divided by the zoom. */
kpPlace=function(){const o=KP.open;if(!o)return;if(!o.btn.isConnected)return kpClose();const r=o.btn.getBoundingClientRect(),p=o.pop;
 const z=p.currentCSSZoom||1;
 p.style.minWidth=Math.max(r.width,180)/z+'px';p.style.maxWidth=Math.min(innerWidth-16,Math.max(r.width,360))/z+'px';
 const below=innerHeight-r.bottom-12,above=r.top-12;const up=below<220&&above>below;p.style.maxHeight=Math.min(320,up?above:below)/z+'px';
 const w=p.offsetWidth*z,h=p.offsetHeight*z;let x=document.documentElement.dir==='rtl'||getComputedStyle(o.btn).direction==='rtl'?r.right-w:r.left;x=Math.max(8,Math.min(innerWidth-w-8,x));
 p.style.left=x/z+'px';p.style.top=(up?r.top-h-4:r.bottom+4)/z+'px';p.classList.toggle('up',up)};

/* ---------- the side menu with a larger text size: its height limit is divided back by the zoom, as the windows are */
(function(){const s=document.createElement('style');s.textContent=[['l',1.12],['xl',1.25],['xxl',1.4]].map(([k,z])=>
 `@media (min-width:861px){html.a-fs-${k} body .layout>aside.side{max-height:calc((100dvh - 160px) / ${z})!important}}`).join('\n');document.head.appendChild(s)})();

/* ---------- the site address with "Https://" from a phone keyboard: links and codes use it in small letters (the server
   also saves it so) */
r15Base=function(){const b=((D.org||{}).qrBase||'').trim().split('#')[0].replace(/\/+$/,'').replace(/^(https?):\/\//i,(m,s)=>s.toLowerCase()+'://');return b||location.origin};

/* ---------- a double line: a block that ends with a line
   (the organization's managers, a card's title) followed by a row that starts with its own line. The row's line goes. */
(function(){const s=document.createElement('style');s.textContent=`html body :is(.orgadmins,h4)+:is(.setrow,label.sw,.sw){border-top:0}`;document.head.appendChild(s)})();
/* the same where the row sits inside a column or a wrapper under the title (the emails and updates cards): a row whose
   top line falls right under the title's line loses its own */
(function(){const s=document.createElement('style');s.textContent=`html body .r28nt{border-top-color:transparent!important}`;document.head.appendChild(s);
 const fix=()=>{document.querySelectorAll('#root section h4, #modal section h4').forEach(h=>{const cs=getComputedStyle(h);if(cs.borderBottomStyle==='none'||!parseFloat(cs.borderBottomWidth))return;
  const hb=h.getBoundingClientRect().bottom;if(!hb)return;const sec=h.closest('section');
  sec.querySelectorAll('.setrow,label.sw,.sw,div,fieldset').forEach(e=>{if(e===h||e.contains(h)||e.classList.contains('r28nt'))return;const c=getComputedStyle(e);
   if(c.borderTopStyle==='none'||!parseFloat(c.borderTopWidth)||parseFloat(c.borderLeftWidth)>0)return;const d=e.getBoundingClientRect().top-hb;if(d>=0&&d<=14)e.classList.add('r28nt')})})};
 let tm=0;const later=()=>{clearTimeout(tm);tm=setTimeout(()=>{try{fix()}catch(e){}},250)};new MutationObserver(later).observe(document.documentElement,{childList:true,subtree:true});addEventListener('resize',later)})();

/* ---------- screen sizes. A scan of every screen
   and window at 16 screen sizes, both languages and the text sizes (tests/e2e/resp.py) found these: */
/* the management tabs (Overview, People ... QR stickers) took their full width whatever the screen: on a phone they ran
   off the side out of reach (412px: 790px of tabs, the last ones could not be reached), and at 1366px they ran under
   the profile picture. They now take the room there is and scroll sideways, with the fade at the end. */
(function(){const s=document.createElement('style');s.textContent=`
html body .topbar>nav.pagetabs{flex:0 1 auto;min-width:0;max-width:100%}
@media (max-width:1280px){html body .topbar>nav.pagetabs{flex:1 1 100%}}`;document.head.appendChild(s)})();
/* a unit row on a narrow phone: a long one-word name ("Infrastructure") ran under "Add sub-unit". The name may break,
   and up to 520px the row's buttons go under the name. */
(function(){const s=document.createElement('style');s.textContent=`
html body .urow .uname{overflow-wrap:anywhere}
@media (max-width:520px){html body .urow{grid-template-columns:minmax(0,1fr)}html body .urow .uacts{grid-row:2;padding-inline-start:28px;flex-wrap:wrap}}`;document.head.appendChild(s)})();
/* at 1366-1500px (the common laptop) the tabs did not all fit next to the name and picture: a bit tighter there */
(function(){const s=document.createElement('style');s.textContent=`@media (min-width:1281px) and (max-width:1500px){html body nav.pagetabs a{padding-inline:8px;gap:5px;font-size:13px}html body .topbar{gap:10px}}`;document.head.appendChild(s)})();
/* the larger text sizes enlarge the page (body zoom 1.12 / 1.25 / 1.4). On a phone that left too little room: at the
   largest size a 320px phone had 228px of page and a 390px one 279px, so switches, the bottom bar, the sort list, the
   profile numbers and the category rows ran off the side. The page is never narrower than 320px now: on a narrow
   phone the enlargement is what fits (390px: 1.22 instead of 1.4); on anything wider nothing changes. */
(function(){const Z={l:1.12,xl:1.25,xxl:1.4};const fit=()=>{const c=[...document.documentElement.classList].find(x=>/^a-fs-(l|xl|xxl)$/.test(x));
  const want=c?Z[c.slice(5)]:1,cap=Math.max(1,innerWidth/320),z=Math.min(want,cap);
  if(document.body)document.body.style.zoom=(c&&z<want)?String(Math.floor(z*100)/100):''};
 new MutationObserver(fit).observe(document.documentElement,{attributes:true,attributeFilter:['class']});addEventListener('resize',fit);
 document.readyState==='loading'?addEventListener('DOMContentLoaded',fit):fit()})();
/* the onboarding rows (person, progress, mentor, buttons in five columns) need about 760px; with a larger text size a
   1024px screen had less, and the buttons ran off the side. The row now follows the room its card has. */
(function(){const s=document.createElement('style');s.textContent=`
html body :is(section,.panel):has(>.onbrow){container-type:inline-size}
@container (max-width:760px){html body .onbrow{grid-template-columns:auto 1fr auto}html body .onbp,html body .onbm{grid-column:2/-1}}`;document.head.appendChild(s)})();

/* ---------- category icons (the list of about 120 icons was too long, and an icon should fit its
   subject (Linux, Android, Windows ...). A short list of 24, the same as in the app; an icon a category already has
   stays offered; and while the name is typed the icon follows it (Linux: terminal, Android: the Android icon,
   Windows: a window ...) until one is picked by hand. The icons are Material Symbols (Apache 2.0, see the credits). */
CAT_ICONS.length=0;CAT_ICONS.push('category','print','router','wifi','lan','dns','cloud','security','key','desktop_windows','laptop','phone_android','call','terminal','android','window','mail','videocam','cable','bolt','credit_card','description','construction','school');
const CAT_GUESS=[[/linux|לינוקס|ubuntu|debian|centos|red ?hat|alma|rocky|bash|shell|terminal|טרמינל/i,'terminal'],[/android|אנדרואיד/i,'android'],
 [/windows|ווינדוס|וינדוס|חלונות|microsoft|מיקרוסופט|office|אופיס/i,'window'],[/print|מדפס|scan|סורק/i,'print'],[/router|נתב|switch|מתג|firewall|חומת/i,'router'],
 [/wi-?fi|wireless|אלחוט|ווייפיי|וויפיי/i,'wifi'],[/network|רשת|lan|vlan|ethernet/i,'lan'],[/server|שרת|dns|dhcp|active directory|\bad\b/i,'dns'],
 [/cloud|ענן|azure|aws|365/i,'cloud'],[/secur|אבטח|antivirus|אנטי|vpn/i,'security'],[/password|סיסמ|login|כניסה|הרשא|permission|access/i,'key'],
 [/laptop|נייד|מחשב נייד/i,'laptop'],[/computer|pc|desktop|מחשב|עמדה|עמדות/i,'desktop_windows'],[/mobile|smartphone|טלפון חכם|סלולר|iphone|אייפון/i,'phone_android'],
 [/phone|טלפון|telephony|טלפוני|call|שיחה/i,'call'],[/mail|מייל|דואר|outlook|exchange/i,'mail'],[/camera|מצלמ|cctv|video|וידאו/i,'videocam'],
 [/cabl|כבל|כביל|fiber|סיב/i,'cable'],[/power|electric|חשמל|ups|battery|סוללה/i,'bolt'],[/card|כרטיס|pos|קופה|payment|תשלום/i,'credit_card'],
 [/procedure|נוהל|נהלים|policy|form|טופס|document|מסמך/i,'description'],[/install|התקנ|repair|תיקון|maintenance|תחזוק|tools|כלים/i,'construction'],[/training|הדרכ|course|קורס|learn|לימוד/i,'school']];
function catGuess(s){s=String(s||'');for(const [re,ic] of CAT_GUESS)if(re.test(s))return ic;return null}
(function(){const prev=catModal;catModal=function(id){prev(id);const c=id?catById(id):null;CM.picked=!!(c&&c.icon&&c.icon!=='category');
  if(c&&c.icon&&!CAT_ICONS.includes(c.icon)){/* an icon from the long list stays offered for this category */
   const pick=document.querySelector('#modal .iconpick');if(pick)pick.insertAdjacentHTML('afterbegin',`<button type="button" class="on" aria-label="${esc(c.icon)}" onclick="CM.icon='${esc(c.icon)}';CM.picked=1;renderModal()">${ms(c.icon)}</button>`)}};
 document.addEventListener('click',e=>{if(e.target.closest('#modal .iconpick button'))CM.picked=1},true);
 document.addEventListener('input',e=>{const f=e.target;if(!f.closest||!f.closest('#modal')||!document.querySelector('#modal .iconpick')||CM.picked)return;if(f.tagName!=='INPUT')return;
  const vals=[...document.querySelectorAll('#modal input[type=text],#modal input:not([type])')].map(x=>x.value).join(' ');const g=catGuess(vals)||'category';if(g===CM.icon)return;CM.icon=g;
  document.querySelectorAll('#modal .iconpick button').forEach(b=>{const on=(b.getAttribute('onclick')||'').includes("CM.icon='"+g+"'");b.classList.toggle('on',on);b.setAttribute('aria-pressed',on?'true':'false')})})})();

/* ---------- "What is the public network":
   the same five lines as the app, what, where, safe, why and how, under the same closed title */
siteSettings=(function(prev){return function(){const h=prev.apply(this,arguments);
 return h.replace(/<div class="r22pn">[\s\S]*?<\/div>/,`<div class="r22pn"><b>${t('r22.pn.t')}</b>${['what','where','safe','why','how'].map(k=>`<p>${t('r22.pn.'+k)}</p>`).join('')}</div>`)}})(siteSettings);
/* text stuck to a button:
   the accessibility card's line above its buttons, and the label
   above an address with its "Copy" button */
(function(){const s=document.createElement('style');s.textContent=`html body .r9a11y p.small{margin:0 0 12px}html body .r15kv{row-gap:8px}`;document.head.appendChild(s)})();

/* ---------- a text field lets go when the page is scrolled by finger (so the phone's keyboard
   closes; scrolling inside the field itself (a long text) keeps it. Buttons already take the focus when pressed. */
(function(){let y0=null,x0=null,from=null;
 addEventListener('touchstart',e=>{const t=e.touches[0];y0=t.clientY;x0=t.clientX;from=e.target},{passive:true});
 addEventListener('touchmove',e=>{if(y0===null)return;const t=e.touches[0];if(Math.abs(t.clientY-y0)<14&&Math.abs(t.clientX-x0)<14)return;
  const a=document.activeElement;if(a&&a.matches&&a.matches('input:not([type=checkbox]):not([type=radio]),textarea,[contenteditable=true]')&&!(from&&a.contains(from)))a.blur();y0=null},{passive:true});
 addEventListener('touchend',()=>{y0=null},{passive:true})})();

/* ---------- the accessibility statement by the law. The
   14 days were not from the law. Regulation 35ה of the Equal Rights for Persons with Disabilities (Service
   Accessibility Adjustments) Regulations, 2013: a statement on the site and in any app the body runs, by the
   standard's guidelines, with the adjustments made, the coordinator's details and how to reach them, and details for
   reporting a missing adjustment or asking for one. Regulation 35א(ד)(1): a reported fault is fixed in reasonable
   time and no later than 60 days from the report. The standard: IS 5568 part 1 (WCAG 2.0), level AA. */
Object.assign(I18N.he,{
 'ax.s.p1':'אנחנו רוצים שכל מי שעובד בארגון יוכל להשתמש ב-Kohai, גם רק עם מקלדת, קורא מסך, הגדלה או צבעים אחרים. ההצהרה חלה על האתר ועל האפליקציה לאנדרואיד.',
 'ax.s.p2':'הממשק נבנה לפי תקן ישראלי 5568 חלק 1, המבוסס על WCAG 2.0, ברמה AA, כפי שנדרש בתקנה 35 לתקנות שוויון זכויות לאנשים עם מוגבלות (התאמות נגישות לשירות), התשע"ג-2013. הוא נבדק בכלי בדיקה אוטומטי (axe), בקורא מסך ובניווט רק במקלדת.',
 'ax.s.p4':'נתקלת בבעיה, או צריך את המידע בדרך אחרת? כותבים לרכז מה ניסית לעשות, באיזה עמוד ובאיזה דפדפן או קורא מסך. בעיה שדווחה מטופלת בהקדם, ולא יאוחר מ-60 ימים מיום הדיווח, כנדרש בתקנה 35א(ד).'});
Object.assign(I18N.en,{
 'ax.s.p1':'We want everyone in the organization to be able to use Kohai, with a keyboard alone, a screen reader, zoom or other colors. This statement covers the site and the Android app.',
 'ax.s.p2':'The interface is built to Israeli Standard 5568 part 1, based on WCAG 2.0, at level AA, as regulation 35 of the Equal Rights for Persons with Disabilities (Service Accessibility Adjustments) Regulations, 2013 requires. It was checked with an automatic tool (axe), a screen reader and the keyboard alone.',
 'ax.s.p4':'Ran into a problem, or need the information another way? Write to the coordinator what you tried to do, on which page, and with which browser or screen reader. A reported problem is handled as soon as possible and no later than 60 days from the report, as regulation 35A(d) requires.'});

/* ---------- the kind of practice means something.
   Each kind now has its own building blocks and starts with its own first item:
   a test is questions with a right answer; a walk-through is explanations with questions between them; a hands-on
   task is things to do (with an explanation where needed, and a written report). Switching the kind while nothing is
   written yet swaps the first item; written items stay as they are. */
const DR_KIND_TYPES={quiz:['one','many','tf','order','match','hot','text'],walk:['info','card','scene','one','tf','many','order','match','hot','text'],task:['do','info','text']};
const DR_KIND_START={quiz:()=>[{t:'one',q:'',opts:'',key:null}],walk:()=>[{t:'info',q:'',body:'',opts:'',key:null},{t:'one',q:'',opts:'',key:null}],task:()=>[{t:'do',q:'',body:'',opts:'',key:null}]};
(function(){const prev=drillBuilder;drillBuilder=function(){const b=R10.db;if(b){
  const blank=b.items.every(it=>!String(it.q||'').trim()&&!String(it.body||'').trim()&&!String(it.opts||'').trim());
  if(b._k&&b._k!==b.kind&&blank)b.items=DR_KIND_START[b.kind]();
  if(!b.id&&!b._k&&blank&&b.kind!=='quiz')b.items=DR_KIND_START[b.kind]();
  b._k=b.kind;DB_TYPES.length=0;DB_TYPES.push(...(DR_KIND_TYPES[b.kind]||DR_KIND_TYPES.quiz))}
 return prev.apply(this,arguments)}})();

/* ---------- settings: related cards in one.
   The parts keep their own
   code and ids; they are only placed together:
   - Backup: the backup itself, encrypted backups and restoring, one card ("Backup and restore")
   - Certificate and proxy: the two cards about the certificate and the proxy in front of the server, one card
   - Roles: the primary administrator inside the roles card
   - Security events go to the security group, content packs to the content group */
Object.assign(I18N.he,{'r28.bk':'גיבוי ושחזור'});Object.assign(I18N.en,{'r28.bk':'Backup and restore'});
(function(){const s=document.createElement('style');s.textContent=`
html body section.setsec .r28sub{margin-top:16px;padding-top:14px;border-top:1px solid var(--line)}
html body section.setsec .r28sub>section,html body section.setsec section.setsec.r28sub{background:none!important;border:0;border-top:1px solid var(--line);border-radius:0;box-shadow:none!important;padding:14px 0 0;margin:16px 0 0;-webkit-backdrop-filter:none;backdrop-filter:none}
html body section.setsec section.setsec.r28sub>h4{font-size:15px;border-bottom:0;padding-bottom:0;margin-bottom:6px}
html body section.setsec section.setsec.r28sub>h4 .ms{font-size:18px}`;document.head.appendChild(s)})();
function r28Card(icon){return [...document.querySelectorAll('section.setsec')].find(s=>{const m=s.querySelector(':scope>h4>.ms');return m&&m.textContent.trim()===icon&&!s.classList.contains('r28sub')})}
function r28Merge(){const into=(src,dst,before)=>{if(!src||!dst||src===dst||dst.contains(src))return;src.classList.add('r28sub');before&&before.parentElement===dst?dst.insertBefore(src,before):dst.appendChild(src)};
 const bk=r28Card('backup');
 if(bk){into($('bkEnc'),bk);into($('rsSec'),bk);
  const h=bk.querySelector(':scope>h4');if(h&&!h.dataset.r28){h.dataset.r28=1;const ic=h.querySelector('.ms');const sm=h.querySelector('small');h.innerHTML='';if(ic)h.append(ic);h.append(t('r28.bk'));if(sm)h.append(sm)}}
 const tls=$('tlsSec');if(tls)into($('pxSec'),tls);
 const roles=r28Card('badge');if(roles)into(r28Card('shield_person'),roles);
 const sec=$('secSec'),sg=$('setgrid-security');if(sec&&sg&&sec.parentElement!==sg&&!sec.classList.contains('r28sub')&&!sec.closest('#setadv')&&!sec.closest('.pset')){  /* not out of the advanced part */const lock=r28Card('lock');lock&&lock.parentElement===sg?lock.after(sec):sg.appendChild(sec)}
 const pk=$('pkSec'),cg=$('setgrid-content');if(pk&&cg&&pk.parentElement!==cg)cg.appendChild(pk)}
(function(){let q=false;new MutationObserver(()=>{if(q)return;q=true;requestAnimationFrame(()=>{q=false;try{if($('setgrid-server')||$('setgrid-org'))r28Merge()}catch(e){console.error(e)}})}).observe(document.documentElement,{childList:true,subtree:true})})();
/* the encrypted backup: saving it draws the page again, and the card used to be put back at the end of the page, so
   it jumped away out of sight. The place on the page is kept while the answer comes. */
(function(){const keep=fn=>function(){const y=scrollY;const r=fn.apply(this,arguments);[50,400,1600,1700].forEach(ms=>setTimeout(()=>{if(Math.abs(scrollY-y)>40)scrollTo(0,y)},ms));return r};
 bkSet=keep(bkSet);bkStop=keep(bkStop)})();

/* ---------- updates: the check is
   every 6 hours against Kohai's status page on GitHub, only when the switch is on; a new version is never installed by
   itself: "sudo kohai update" on the server, which takes a backup first (install.sh). The card now says so. */
Object.assign(I18N.he,{'lic.mode.open':'גם בלי חיבור לאינטרנט המערכת ממשיכה לעבוד כרגיל. הבדיקה רק מודיעה כשיש גרסה חדשה, ולא מתקינה כלום לבד. כדי לעדכן מריצים בשרת <bdi dir="ltr">sudo kohai update</bdi>, והוא לוקח גיבוי לפני העדכון.'});
Object.assign(I18N.en,{'lic.mode.open':'Without internet the system keeps working as usual. The check only tells when there is a new version and installs nothing by itself. To update, run <bdi>sudo kohai update</bdi> on the server; it takes a backup before updating.'});

/* ---------- deleting a backup, picked from the list */
Object.assign(I18N.he,{'r28.bkDel':'מחיקה','r28.bkDelQ':'למחוק את הגיבוי {n}? הקובץ נמחק מהשרת, ואי אפשר להחזיר אותו.','r28.bkDeleted':'הגיבוי נמחק.','ev.backupDel':'נמחק הגיבוי {x}','rs:none':'הקובץ לא נמצא.'});
Object.assign(I18N.en,{'r28.bkDel':'Delete','r28.bkDelQ':'Delete the backup {n}? The file is removed from the server and cannot be brought back.','r28.bkDeleted':'The backup was deleted.','ev.backupDel':'The backup {x} was deleted','rs:none':'The file was not found.'});
rsHtml=(function(prev){return function(){return prev.apply(this,arguments).replace(/(<button class="btn sm line" onclick="rsAsk\('([^']+)',[01]\)">[\s\S]*?<\/button>)/g,
 (m,btn,name)=>`<div style="display:flex;gap:6px;flex-wrap:wrap;justify-content:flex-end">${btn}<button class="btn sm ghost danger" onclick="rsDel(${jsq(name)})" aria-label="${esc(t('r28.bkDel'))} ${name}">${ms('delete')}${t('r28.bkDel')}</button></div>`)}})(rsHtml);
async function rsDel(name){if(!confirm(t('r28.bkDelQ',{n:name})))return;
 try{const r=await fetch('/api/admin/backups/delete',{method:'POST',headers:{'Content-Type':'application/json','X-Kohai':'1'},credentials:'same-origin',body:JSON.stringify({name})});
  const j=await r.json().catch(()=>({}));if(j.ok){RS.items=j.items;rsDraw();toast(t('r28.bkDeleted'))}else toast(t(j.error||'rs:none'))}catch(e){toast(t('rs:none'))}}

/* ---------- readiness on the overview:
   with everything in place, one short line and a button that opens
   the list; with something missing, the list as before */
Object.assign(I18N.he,{'rd.check':'בדיקת מוכנות'});Object.assign(I18N.en,{'rd.check':'Readiness check'});
let R28RD=false;
r21Ready=(function(prev){return function(){const r=R21.ready;if(!r||R28RD)return prev.apply(this,arguments);
 if(!r.items.length||r.items.some(i=>!i.done))return prev.apply(this,arguments);
 return `<section class="panel glass r21rd r28rdmin" style="display:flex;align-items:center;gap:10px;padding-block:10px">${ms('check_circle',1)}<span style="flex:1;color:var(--ok,#1f8f4e);font-weight:600">${t('rd.all')}</span><button class="btn sm line" onclick="R28RD=true;render()">${ms('rocket_launch')}${t('rd.check')}</button></section>`}})(r21Ready);

/* ---------- windows with their buttons cut off.
   The window's height limits were in viewport units (vh, dvh),
   divided by the text zoom; inside the app's web view those units do not always follow the real height. The limit is
   now a share of the window layer itself, which always covers exactly the screen, zoom included; the window scrolls
   inside when it is taller. */
(function(){const s=document.createElement('style');s.textContent=`
html body #modal:not([hidden]) .sheet:not(.drawer-sheet){max-height:calc(100% - 24px)!important;min-height:0!important;overflow-y:auto!important}
html body #modal:not([hidden]){height:100%;}`;document.head.appendChild(s)})();

/* ---------- credits: a button on the About page
   opens them; the full texts stay in NOTICE */
Object.assign(I18N.he,{'r28.cr':'קרדיטים ורישיונות','r28.crLead':'המערכת Kohai עצמה מופצת ברישיון AGPL-3.0, ומשתמשת בעבודה של אחרים, ברישיונות שלהם:','r28.crMarks':'הסימנים המסחריים: Android שייך ל-Google LLC, Linux ל-Linus Torvalds ו-Windows ל-Microsoft. המערכת לא קשורה אליהם ולא מאושרת על ידם. הרובוט של Android משוכפל או מותאם מעבודה ש-Google יצרה ושיתפה, לפי רישיון Creative Commons 3.0 Attribution.','r28.crFull':'הנוסח המלא נמצא בקובץ NOTICE שבחבילת ההתקנה.'});
Object.assign(I18N.en,{'r28.cr':'Credits and licenses','r28.crLead':'Kohai itself is released under AGPL-3.0. It uses work by others, under their own licenses:','r28.crMarks':'Android is a trademark of Google LLC. Linux is the registered trademark of Linus Torvalds. Windows is a trademark of the Microsoft group of companies. Kohai is not affiliated with or endorsed by them. The Android robot is reproduced or modified from work created and shared by Google and used according to terms described in the Creative Commons 3.0 Attribution License.','r28.crFull':'The full texts are in the NOTICE file in the install package.'});
const R28CR=[['IBM Plex Sans Hebrew, IBM Plex Mono','IBM Corp.','SIL OFL 1.1'],['Heebo','The Heebo Project Authors','SIL OFL 1.1'],['Doto','The Doto Project Authors','SIL OFL 1.1'],
 ['Material Symbols Rounded','Google LLC','Apache 2.0'],['PDF.js','Mozilla and the PDF.js contributors','Apache 2.0'],['@r28.crPw','Daniel Miessler (SecLists)','MIT'],['@r28.crModels','bge-m3 (BAAI, Xenova) · MIT','paraphrase-multilingual-MiniLM-L12-v2 (sentence-transformers) · Apache 2.0']];
Object.assign(I18N.he,{'r28.crPw':'רשימת הסיסמאות הנפוצות','r28.crModels':'מודלי השפה (יורדים בהתקנה)'});Object.assign(I18N.en,{'r28.crPw':'Common passwords list','r28.crModels':'Language models (downloaded at install)'});
function r28Credits(){openModal(`${ms('license')} ${t('r28.cr')}`,()=>`<p>${t('r28.crLead')}</p><div class="r28cr">${R28CR.map(([n,a,l])=>`<div>${n[0]==='@'?`<b>${t(n.slice(1))}</b>`:`<b dir="ltr">${n}</b>`}<small dir="ltr">${a?a+' · ':''}${l}</small></div>`).join('')}</div><p class="small muted">${t('r28.crMarks')}</p><p class="small muted">${t('r28.crFull')}</p>`,null)}
(function(){const s=document.createElement('style');s.textContent=`.r28cr{display:grid;gap:8px;margin:10px 0}.r28cr>div{display:flex;flex-direction:column;padding:8px 0;border-bottom:1px solid var(--line)}.r28cr small{color:var(--muted);text-align:start}`;document.head.appendChild(s)})();
siteAbout=(function(prev){return function(){return prev.apply(this,arguments).replace(/(<div class="ab-btns">[\s\S]*?)(<\/div>)/,(m,a,b)=>a+`<button class="btn line" onclick="r28Credits()">${ms('license')}${t('r28.cr')}</button>`+b)}})(siteAbout);

/* ---------- the public network: it has no units,
   onboarding or employees, so the organization's words and controls go */
if(typeof KIND!=='undefined'&&KIND==='public'){
 Object.assign(I18N.he,{'setcat.org':'הרשת','set.s.org':'הרשת','set.nameEn':'שם הרשת באנגלית','set.nameHe':'שם הרשת בעברית','org.toPeople':'הוספת חשבונות ושינוי הרשאות','st.people':'הוספת חשבונות',
  'users.add':'הוספת חשבון','lead.people':'כל מי שיש לו חשבון ברשת, עם ההרשאות והמצב שלו.','pf.what.sys_admin':'שינוי הגדרות הרשת, התחומים וההרשאות של כולם.',
  'scope.org':'כל הרשת','roles.lead':'ברשת אין יחידות, ולכן כל תפקיד ניתן לכל הרשת.','new.pubWarn':'כל מי שברשת יראה את הפרסום. לא כותבים בו כתובות, שמות של אתרים או פרטים של לקוחות.',
  's2.featuresH':'מה שמכבים כאן ייעלם מכל הפרסומים ברשת.','set.reviewH':'פרסומים חדשים מחכים עד שעורך מאשר אותם.','an.people':'לעמוד האנשים','an.proc':'עדכנתי את נוהל אבטחת המידע של הרשת',
  'pv.ownerH':'השם הרשמי של מי שמפעיל את הרשת (בעל השליטה במאגר). ריק: שם הרשת.','ct.short':'בשאלות על החשבון שלך, כמו סיסמה או הרשאות, מנהל הרשת יכול לעזור.',
  'ct.org':'בשאלות על החשבונות ברשת, כמו סיסמה או הרשאות, הכתובת היא מנהל הרשת.','login.note':'את החשבון פותחים בהרשמה, בכפתור שלמטה.','pf.where.org':'חל על כל הרשת.','org.logo':'לוגו הרשת'});
 Object.assign(I18N.en,{'setcat.org':'Network','set.s.org':'Network','set.nameEn':'Network name (English)','set.nameHe':'Network name (Hebrew)','org.toPeople':'Add accounts and change permissions','st.people':'Add accounts',
  'users.add':'Add account','lead.people':'Everyone with an account on the network, with their roles and status.','pf.what.sys_admin':'Changing the network settings, the fields and everyone’s permissions.',
  'scope.org':'Whole network','roles.lead':'The network has no units, so every role is given for the whole network.','new.pubWarn':'Everyone on the network will see this post. Don’t include addresses, site names or customer details.',
  's2.featuresH':'What you turn off here disappears from every post on the network.','set.reviewH':'New posts wait until an editor approves them.','an.people':'To the people page','an.proc':'I updated the network’s information security procedure',
  'pv.ownerH':'The legal name of whoever runs the network (the controller). Empty: the network’s name.','ct.short':'For questions about your account, such as a password or permissions, the network admin can help.',
  'ct.org':'For questions about accounts on the network, such as a password or permissions, ask the network admin.','login.note':'You open an account by signing up, with the button below.','pf.where.org':'Applies to the whole network.','org.logo':'Network logo'});
 /* managed phones (MDM) and the DNS record are for an organization's own devices and mail domain */
 if(typeof mdmSection==='function')mdmSection=()=>'';
 sitePeople=(function(prev){return function(){const tp=document.createElement('template');tp.innerHTML=prev.apply(this,arguments);
  tp.content.querySelectorAll('[onclick^="onbModal("],.pfilter').forEach(e=>e.remove());
  tp.content.querySelectorAll('table.ptab tr').forEach(r=>{const c=r.children[1];if(c)c.remove()});
  return tp.innerHTML}})(sitePeople);
 siteSettings=(function(prev){return function(){const tp=document.createElement('template');tp.innerHTML=prev.apply(this,arguments);
  tp.content.querySelectorAll('section.setsec').forEach(s=>{if(setIcon(s)==='phonelink_setup')s.remove()});
  return tp.innerHTML}})(siteSettings);
}
/* the account window of a public network: no units, home region, mentor or unit manager */
if(typeof KIND!=='undefined'&&KIND==='public'){
 Object.assign(I18N.he,{'r10.jobH':'','pf.member':'חבר','r22.k.user':'חבר','r22.memberAll':'כל חשבון מקבל אוטומטית "חבר" בכל הרשת, ולכן זה לא ברשימה. כאן נותנים רק מה שמעבר לזה.'});
 Object.assign(I18N.en,{'r10.jobH':'','pf.member':'Member','r22.k.user':'Member','r22.memberAll':'Every account is a Member of the whole network automatically, so it is not in the list. Here you give only what goes beyond it.'});
 const tidy=()=>{const m=document.getElementById('modal');if(!m||m.hidden)return;
  const hide=e=>{if(e&&e.style.display!=='none')e.style.display='none'};
  ['fReg','fMentor'].forEach(id=>{const e=document.getElementById(id);if(!e)return;hide(e.previousElementSibling);hide(e);const b=e.nextElementSibling;if(b&&b.classList.contains('kpick')){hide(b);const p=b.nextElementSibling;if(id==='fMentor'&&p&&p.matches('p.small'))hide(p)}});
  m.querySelectorAll('.checks').forEach(c=>{const l=c.previousElementSibling;if(l&&l.tagName==='LABEL'&&l.textContent.trim()===t('users.units'))hide(c.parentElement)});
  const r=document.getElementById('aRole');if(r)[...r.options].forEach(o=>{if(o.value==='unit_admin')o.remove()});
  m.querySelectorAll('p.small,.small').forEach(p=>{if(!p.textContent.trim()&&p.style.display!=='none'&&!p.children.length)hide(p)})};
 /* a unit manager needs units; the member role reads "Member" */
 if(typeof canGrant==='function')canGrant=(function(prev){return function(r){return r==='unit_admin'?false:prev.apply(this,arguments)}})(canGrant);
 if(typeof userModal==='function')userModal=(function(prev){return function(){try{(D.roles||[]).forEach(r=>{if(r.id==='member')r.name={he:'חבר',en:'Member'}})}catch(e){}return prev.apply(this,arguments)}})(userModal);
 new MutationObserver(()=>{clearTimeout(tidy.t);tidy.t=setTimeout(tidy,30)}).observe(document.body,{childList:true,subtree:true});
}
/* the public network's field rows on a phone: the icon picker stayed beside a hidden select and pushed the row apart
   (resp scan); on a phone the picker is the icon, so it keeps the first column */
(function(){const s=document.createElement('style');s.textContent=`@media (max-width:620px){.pnfrow{grid-template-columns:44px minmax(0,1fr) minmax(0,1fr) 36px!important}.pnfrow>.pnfi{display:none!important}.pnfrow>.kpick{min-width:0;padding-inline:4px}}`;document.head.appendChild(s)})();

/* ---------- a public network, all of it: the words
   that still spoke of an organization, units, onboarding or practice, on the screens a public network has. The app
   takes the same words (tools/gen_site_text.py, public part). */
if(typeof KIND!=='undefined'&&KIND==='public'){
 Object.assign(I18N.en,{
  'setcat.content':'Content',
  'lead.org':'The network’s name, logo and look, and who manages it.',
  'lead.site':'The address used in links and emails.',
  'cat.sub':'Every post has a field. The home filter uses it.',
  'gd.exportH':'Your account, roles, posts, answers, comments and actions.',
  'gd.fixH':'Name, job and field are edited in the profile. The email is changed by a system admin.',
  'gd.notice':'What is kept=>Name, user name, email, job title, company and field, photos you uploaded, posts, answers, comments, votes, and a log of sign-ins and changes.|Why=>To show posts and who wrote them, and to protect the accounts.|Who sees it=>Everyone on the network sees your posts, your name, job title and company. Your email: only the system admins.|For how long=>As long as the account exists. The action log is kept for the period the network set. After an account is deleted, its posts stay without a name or are deleted, by the network settings.|Where=>On this network’s server. An organization account, if you linked one, stays on its own server, and the servers do not pass data between them.|Your rights=>Get a copy of your data, correct it and delete the account, from your profile under “Settings”.',
  'me.toOrg':'Network settings',
  'mfa.noSend':'We could not send the code: the network’s mail server did not take it. Try again later.',
  'org.whoS':'To change a role or an email, or when something does not work.',
  'pf.change':'A system admin changes the email. Questions: {who}.',
  'pf.what.editor':'Edit, hide and delete any post.',
  'pv.orgT':'What people on the network see',
  'pv.orgS':'Everyone on {org} sees your name, job title and company.',
  'pv.orgExpertsH':'When on, your name appears in "who knows best" on the network, under the fields you wrote and answered in. When off, it does not.',
  'pv.sub':'On the network people see your name, job title and company.',
  'pv.companyOrg':'Your company is shown as you wrote it.',
  'pv.profile.org':'My company',
  'rev.pendingLong':'An editor needs to approve this post before the network sees it.',
  'rev.wOrg':'visible to the whole network',
  'role.editor':'Edits all content.',
  'role.sys_admin':'Settings, fields and roles.',
  'smtp.lead':'The system sends email through the network’s SMTP server.',
  'sr.h':'Brings the system back to a new install: all the accounts, posts, files and settings are deleted, and the setup wizard opens again. A backup of everything is taken first, so you can go back to it with a restore. The certificate stays.',
  'srv.mailS':'The system sends email through it: the sign-up code, password reset, answers and comments, the weekly summary and sign-in codes. Without it nobody can sign up.',
  'srv.selfDelOff':'The network does not let people delete their own account. Ask a system admin.',
  'srv.ytOff':'YouTube videos are off in the network settings, so the video was not saved.',
  'tls.k.org':'Your own',
  'tls.org':'Your own certificate',
  'ev.certOrg':'The server moved to its own certificate ({x})',
  'app.noBase':'For the code to work from any phone, the system admin needs to set the site address in the network settings.',
  'ax.s.p1':'We want everyone on the network to be able to use Kohai, with a keyboard alone, a screen reader, zoom or other colors. This statement covers the site and the app.',
  's2.noCopy':'Copying from posts',
  'about.lead':'A public Kohai network: people from different organizations share guides, questions and fixes by field, with nothing confidential in them. Kohai is open source, and anyone can run a public network with it.',
  'ct.short':'A forgotten password is reset from the sign-in page, with your email. The privacy notice says who runs this network and how to reach them.','ct.org':'A forgotten password is reset from the sign-in page, with your email. The privacy notice says who runs this network and how to reach them.',
  'users.edit':'Account details',
  'ct.mine':'Need help with your account? A forgotten password is reset from the sign-in page. For anything else, the system admins of the network are listed here.',
  'pv.roleH':'A role, for example the person who runs the network, or its privacy officer.',
  'vcl.koh':'A team’s knowledge in one place, and public networks where people from different places share it by field.'
 });
 Object.assign(I18N.he,{
  'setcat.content':'תוכן',
  'lead.org':'השם, הלוגו והמראה של הרשת, ומי מנהל אותה.',
  'lead.site':'הכתובת שמופיעה בקישורים ובמיילים.',
  'cat.sub':'לכל פרסום יש תחום. הסינון בעמוד הבית משתמש בו.',
  'gd.exportH':'החשבון, ההרשאות, הפרסומים, התשובות, התגובות והפעולות שלך.',
  'gd.fixH':'שם, תפקיד ותחום עורכים בפרופיל. את המייל משנה מנהל מערכת.',
  'gd.notice':'מה נשמר=>שם, שם משתמש, מייל, תפקיד, חברה ותחום, תמונות שהעלית, פרסומים, תשובות, תגובות, הצבעות, ויומן של כניסות ושינויים.|למה=>כדי להציג פרסומים ומי כתב אותם, ולהגן על החשבונות.|מי רואה=>כל מי שברשת רואה את הפרסומים, השם, התפקיד והחברה שלך. את המייל רואים רק מנהלי המערכת.|לכמה זמן=>כל עוד החשבון קיים. יומן הפעולות נשמר לתקופה שהרשת קבעה. אחרי מחיקת חשבון, הפרסומים נשארים בלי שם או נמחקים, לפי הגדרות הרשת.|איפה=>בשרת של הרשת הזו. חשבון ארגוני, אם קישרת, נשאר בשרת שלו, והשרתים לא מעבירים מידע ביניהם.|הזכויות שלך=>לקבל עותק של המידע, לתקן אותו ולמחוק את החשבון, מתוך הפרופיל תחת "הגדרות".',
  'me.toOrg':'הגדרות הרשת',
  'mfa.noSend':'לא הצלחנו לשלוח את הקוד: שרת המייל של הרשת לא קיבל אותו. נסו שוב מאוחר יותר.',
  'org.whoS':'כדי לשנות הרשאה או מייל, או כשמשהו לא עובד.',
  'pf.change':'את המייל משנה מנהל מערכת. שאלות: {who}.',
  'pf.what.editor':'עריכה, הסתרה ומחיקה של כל פרסום.',
  'pv.orgT':'מה אנשים ברשת רואים',
  'pv.orgS':'כל מי שב-{org} רואה את השם, התפקיד והחברה שלך.',
  'pv.orgExpertsH':'כשזה פועל, השם שלך מופיע ב"מי יודע הכי טוב" ברשת, בתחומים שכתבת וענית בהם. כשזה כבוי, לא.',
  'pv.sub':'ברשת רואים את השם, התפקיד והחברה שלך.',
  'pv.companyOrg':'החברה מוצגת כמו שכתבת אותה.',
  'pv.profile.org':'החברה שלי',
  'rev.pendingLong':'עורך צריך לאשר את הפרסום לפני שהרשת תראה אותו.',
  'rev.wOrg':'גלוי לכל הרשת',
  'role.editor':'עורך את כל התוכן.',
  'role.sys_admin':'הגדרות, תחומים והרשאות.',
  'smtp.lead':'המערכת שולחת מיילים דרך שרת ה-SMTP של הרשת.',
  'sr.h':'מחזיר את המערכת להתקנה חדשה: כל החשבונות, הפרסומים, הקבצים וההגדרות נמחקים, ואשף ההקמה נפתח מחדש. קודם נשמר גיבוי של הכל, ואפשר לחזור אליו בשחזור. התעודה נשארת.',
  'srv.mailS':'דרכו המערכת שולחת מיילים: קוד ההרשמה, איפוס סיסמה, תשובות ותגובות, הסיכום השבועי וקודי כניסה. בלעדיו אי אפשר להירשם.',
  'srv.selfDelOff':'הרשת לא מאפשרת למחוק חשבון לבד. פונים למנהל מערכת.',
  'srv.ytOff':'סרטוני YouTube כבויים בהגדרות הרשת, ולכן הסרטון לא נשמר.',
  'tls.k.org':'משלכם',
  'tls.org':'תעודה משלכם',
  'ev.certOrg':'השרת עבר לתעודה משלו ({x})',
  'app.noBase':'כדי שהקוד יעבוד מכל טלפון, מנהל המערכת צריך להגדיר את כתובת האתר בהגדרות הרשת.',
  'ax.s.p1':'אנחנו רוצים שכל מי שברשת יוכל להשתמש ב-Kohai, גם רק במקלדת, עם קורא מסך, בהגדלה או בצבעים אחרים. ההצהרה הזו חלה על האתר ועל האפליקציה.',
  's2.noCopy':'העתקה מפרסומים',
  'about.lead':'רשת ציבורית של Kohai: אנשים מארגונים שונים משתפים מדריכים, שאלות ותיקונים לפי תחומים, בלי שום דבר סודי. Kohai היא תוכנה בקוד פתוח, וכל אחד יכול להפעיל איתה רשת ציבורית.',
  'ct.short':'סיסמה שנשכחה מאפסים מעמוד הכניסה, עם המייל. בהודעת הפרטיות כתוב מי מפעיל את הרשת ואיך פונים אליו.','ct.org':'סיסמה שנשכחה מאפסים מעמוד הכניסה, עם המייל. בהודעת הפרטיות כתוב מי מפעיל את הרשת ואיך פונים אליו.',
  'users.edit':'פרטי החשבון',
  'ct.mine':'צריך עזרה עם החשבון? סיסמה שנשכחה מאפסים מעמוד הכניסה. לכל דבר אחר, מנהלי המערכת של הרשת מופיעים כאן.',
  'pv.roleH':'תפקיד, למשל מי שמפעיל את הרשת, או הממונה על הגנת הפרטיות שלה.',
  'vcl.koh':'הידע של צוות במקום אחד, ורשתות ציבוריות שבהן אנשים ממקומות שונים משתפים אותו לפי תחומים.'
 });
 if(typeof orgLang==='function'){
  Object.defineProperty(I18N.he,'me.langOrg',{get:()=>'שפת הרשת ('+orgLang()+')',configurable:true,enumerable:true});
  Object.defineProperty(I18N.en,'me.langOrg',{get:()=>'Network language ('+orgLang()+')',configurable:true,enumerable:true});
 }
 Object.assign(I18N.en,{'srv.siteH':'Used for links. If empty, the address of this page is used, and another phone may not be able to open it.'});
 Object.assign(I18N.he,{'srv.siteH':'משמשת לקישורים. כשהשדה ריק, המערכת משתמשת בכתובת של העמוד הזה, וייתכן שטלפון לא יצליח לפתוח אותה.'});
 /* About: the "day in the field" with stickers and onboarding is the organization's day, not the network's */
 siteAbout=(function(prev){return function(){const tp=document.createElement('template');tp.innerHTML=prev.apply(this,arguments);
  tp.content.querySelectorAll('.r9day').forEach(d=>{const sec=d.closest('section')||d.parentElement;if(sec)sec.remove()});
  return tp.innerHTML}})(siteAbout);
 /* a public network says so, plainly, in the privacy notice and on every settings page */
 Object.assign(I18N.en,{'pub.warnT':'This is a public network','pub.warnU':'Everyone on it, from any organization, sees the posts, and the name, job title and company of whoever wrote them. Do not post customer names, site addresses, passwords or anything confidential.',
  'pub.warnA':'Anyone with an email can sign up, and everything posted is visible to everyone on the network. What you set here applies to the whole network.'});
 Object.assign(I18N.he,{'pub.warnT':'זו רשת ציבורית','pub.warnU':'כל מי שברשת, מכל ארגון, רואה את הפרסומים ואת השם, התפקיד והחברה של מי שכתב אותם. לא מפרסמים שמות של לקוחות, כתובות של אתרים, סיסמאות או כל דבר סודי.',
  'pub.warnA':'כל מי שיש לו מייל יכול להירשם, וכל מה שמתפרסם גלוי לכל מי שברשת. מה שנקבע כאן חל על כל הרשת.'});
 const pubWarn=k=>`<div class="warnbox pubwarn" role="note">${ms('public',1)}<span><b>${t('pub.warnT')}.</b> ${t(k)}</span></div>`;
 if(typeof noticeHtml==='function')noticeHtml=(function(prev){return function(){return pubWarn('pub.warnU')+prev.apply(this,arguments)}})(noticeHtml);
 const addWarn=(h,k)=>{const m=h.match(/<main[^>]*>/);return m?h.replace(m[0],m[0]+pubWarn(k)):pubWarn(k)+h};
 siteSettings=(function(prev){return function(){return addWarn(prev.apply(this,arguments),'pub.warnA')}})(siteSettings);
 if(typeof mySettings==='function')mySettings=(function(prev){return function(){const h=prev.apply(this,arguments);return typeof h==='string'?pubWarn('pub.warnU')+h:h}})(mySettings);
 /* content packs are onboarding and practice by job, which a public network has none of */
 siteSettings=(function(prev){return function(){const tp=document.createElement('template');tp.innerHTML=prev.apply(this,arguments);
  tp.content.querySelectorAll('section.setsec').forEach(s=>{if(setIcon(s)==='inventory_2')s.remove()});
  return tp.innerHTML}})(siteSettings);
}

/* the side menu sits on the edge it opens from, right in Hebrew and left in English, with no gap.
   The windows' centering rule (html body #modal...) outweighed the
   drawer's own rule, so the menu stood 46px from the edge on a 412px phone and slid in from the wrong place. */
(function(){const s=document.createElement('style');s.textContent=`
html body #modal:not([hidden]):has(> .sheet.drawer-sheet){place-items:stretch start!important;justify-items:start!important;padding:0!important;overflow:hidden}
html body #modal:not([hidden]) > .sheet.drawer-sheet{margin:0!important;justify-self:start!important}`;document.head.appendChild(s)})();

/* an icon list shows the icons, not their names: a select
   marked data-icons draws its button and its options in the icon font, the options as a grid */
(function(){const s=document.createElement('style');s.textContent=`
button.kpick.kpicon .kpv{font-family:'Material Symbols Rounded';font-size:22px;font-feature-settings:'liga';line-height:1}
button.kpick.kpicon{justify-content:center;padding-inline:4px!important;min-width:44px}button.kpick.kpicon>.ms{display:none}button.kpick.kpicon .kpv{overflow:visible;text-overflow:clip;max-width:none}
.kpop.kpicons{display:grid!important;grid-template-columns:repeat(auto-fill,48px);gap:4px;padding:8px;max-width:min(320px,90vw)}
.kpop.kpicons .kpo{font-family:'Material Symbols Rounded';font-size:24px;font-feature-settings:'liga';display:grid;place-items:center;width:48px;height:48px;padding:0;text-align:center}`;document.head.appendChild(s)})();
if(typeof kpOpen==='function')kpOpen=(function(prev){return function(sel,btn){const r=prev.apply(this,arguments);
 if(sel&&sel.dataset&&sel.dataset.icons&&KP.open&&KP.open.pop){KP.open.pop.classList.add('kpicons');KP.open.pop.querySelectorAll('.kpo').forEach(o=>{o.setAttribute('aria-label',o.dataset.v.replace(/_/g,' '));o.title=o.dataset.v.replace(/_/g,' ')})}
 return r}})(kpOpen);
if(typeof kpSync==='function')kpSync=(function(prev){return function(){const r=prev.apply(this,arguments);
 document.querySelectorAll('select[data-icons][data-kp]').forEach(sel=>{if(sel._kp)sel._kp.classList.add('kpicon')});return r}})(kpSync);

/* About: a line under each card's title, as in the app's cards */
(function(){const s=document.createElement('style');s.textContent=`
main h2.abh,main section.panel.qa-name>h3,main h3.vclph{border-bottom:1px solid var(--line);padding-bottom:10px;margin-bottom:12px}`;document.head.appendChild(s)})();

/* the side menu of a public network lists its fields, as the app does:
   a field opens the home list filtered by it */
if(typeof KIND!=='undefined'&&KIND==='public'&&typeof openDrawer==='function'){
 Object.assign(I18N.en,{'side.gFields':'Fields'});Object.assign(I18N.he,{'side.gFields':'תחומים'});
 openDrawer=(function(prev){return function(){const r=prev.apply(this,arguments);try{
  if(M&&M.bodyFn&&!M.pnF&&typeof FIELDS==='object'&&Object.keys(FIELDS).length){const f=M.bodyFn;M.pnF=1;
   const items=Object.entries(FIELDS).map(([k,x])=>`<button class="navb ${S.field===k&&S.view==='home'?'on':''}" onclick="closeModal();S.field='${esc(k)}';S.post=null;go('home')">${ms(x.i||'category')}<span dir="auto">${esc(nm(x))}</span></button>`).join('');
   /* the fields come after Home and Saved, in the same order as the side menu on a computer */
   M.bodyFn=()=>{const h=f(),k=h.indexOf('<hr class="r20hr"><div class="lbl r27lbl">'),blk=`<hr class="r20hr"><div class="lbl r27lbl">${t('side.gFields')}</div>${items}`;
    return k>0?h.slice(0,k)+blk+h.slice(k):h.replace('<nav class="drawer">',`<nav class="drawer"><div class="lbl r27lbl">${t('side.gFields')}</div>${items}<hr class="r20hr">`)};renderModal()}
 }catch(e){}return r}})(openDrawer);
}


/* ================= More of the same =================
   1. A column with nothing in it kept its width (the public home: a third of the screen empty). The side rail is taken
      out of the row while it shows nothing.
   2. A title's line followed at once by the first row's line (About, "Projects"): one line.
   3. Room under the last card on computers: the phone's bottom bar needs it, a computer does not. */
(function(){const s=document.createElement('style');s.textContent=`
.layout.r30norail{grid-template-columns:auto minmax(0,1fr)!important}.layout.r30norail>.rail{display:none!important}
.vclph+.vclproj{border-top:0!important}
@media(min-width:861px){html:not(.appmode) body .layout{padding-bottom:28px!important}}
@media(min-width:861px){html:not(.appmode) body.r20axbar{padding-bottom:20px!important}}
.setsec h4+label.sw,.setsec h4+.setrow,.setsec h4+div>label.sw:first-child,.setsec h4+div>.setrow:first-child{border-top:0!important}
.side .lbl.r30lbl{margin-top:2px}`;document.head.appendChild(s);
 let q=0;const pass=()=>{q=0;document.querySelectorAll('.layout').forEach(L=>{const r=L.querySelector(':scope>.rail');if(!r)return;
   const was=L.classList.contains('r30norail');if(was)L.classList.remove('r30norail');
   const empty=![...r.children].some(c=>c.offsetHeight>4);L.classList.toggle('r30norail',empty)});
  /* a title with a line under it: the first thing shown after it does not draw its own line on top */
  document.querySelectorAll('.setsec h4,.vclph,.abh').forEach(h=>{if(parseFloat(getComputedStyle(h).borderBottomWidth)<=0)return;let n=h.nextElementSibling;while(n&&n.offsetHeight<2)n=n.nextElementSibling;
   if(n&&n.dataset.r30t!=='1'&&parseFloat(getComputedStyle(n).borderTopWidth)>0&&parseFloat(getComputedStyle(n).borderLeftWidth)===0){n.style.setProperty('border-top','0','important');n.dataset.r30t='1'}})};
 new MutationObserver(()=>{if(!q)q=requestAnimationFrame(pass)}).observe(document.documentElement,{childList:true,subtree:true});addEventListener('resize',()=>{if(!q)q=requestAnimationFrame(pass)});pass()})();

/* 4. The side column on computers lists what the phone's menu lists, in the same order and under the same group titles
:
      Home, Saved | Learning: Onboarding, Practice | Admin | Account: About. */
sideNav=(function(prev){return function(){let h=prev.apply(this,arguments);try{
 const tp=document.createElement('template');tp.innerHTML=h;const side=tp.content.querySelector('.side');if(!side)return h;
 const by=n=>[...side.querySelectorAll('.navb')].find(e=>(e.getAttribute('onclick')||'').includes("go('"+n+"')"));
 const lbl=k=>`<div class="sep"></div><div class="lbl r30lbl">${t(k)}</div>`;
 const home=by('home'),saved=by('saved'),path=by('path'),learn=by('learn'),about=by('about');
 if(home&&saved)home.after(saved);
 const firstLearn=path||learn;if(firstLearn)firstLearn.insertAdjacentHTML('beforebegin',lbl('side.gLearn'));
 if(about){const pv=about.previousElementSibling;if(pv&&pv.classList.contains('sep'))pv.remove();about.insertAdjacentHTML('beforebegin',lbl('side.gMe'))}
 h=tp.innerHTML}catch(e){}return h}})(sideNav);

/* the public network
   */
if((window.__SRV||{}).kind==='public'){
 Object.assign(I18N.he,{'side.gFields':'תחומים','pub.sub':'מדריכים, תקלות ושאלות של אנשי מקצוע ממקומות שונים, לפי תחום.',
  'about.w6':'פרסומים לפי תחומים: כל אחד בוחר את התחומים שלו ורואה מה נכתב בהם.','about.w7':'ליד כל פרסום מופיעים השם, התפקיד והחברה של מי שכתב. כתובת המייל גלויה רק למנהלי הרשת.',
  'about.b4t':'השרת של הרשת','about.b4':'הרשת רצה על שרת של מי שמפעיל אותה. המידע, הגיבויים והמיילים נשארים בו, והמפעיל קובע את חוקי הסיסמאות, הנעילה ושמירת היומן.',
  'about.p3':'ב-Kohai מי שפתר תקלה כותב פעם אחת איך פתר אותה, עם שלבים ותמונות. בפעם הבאה שמישהו שואל, שולחים לו קישור, ומאותם מדריכים בונים גם את החפיפה לעובד הבא.',
  'about.one2':'הקוד, האפיון והתיעוד פתוחים. כל אחד יכול להקים רשת ציבורית או להתקין את המערכת בארגון, לדווח על תקלה, להציע שינוי או לעזור בתרגום.'});
 Object.assign(I18N.en,{'side.gFields':'Fields','pub.sub':'Guides, faults and questions from people in different places, by field.',
  'about.w6':'Posts by field: each person picks their fields and sees what was written in them.','about.w7':'Each post shows the name, job title and company of its writer. The email address is seen by the network admins only.',
  'about.b4t':'The network server','about.b4':'The network runs on the server of whoever operates it. The data, the backups and the emails stay there, and the operator sets the password rules, the lockout and how long the log is kept.',
  'about.p3':'In Kohai, whoever fixed a fault writes once how, with steps and photos. The next time someone asks, they get a link, and the same guides make up the onboarding path for the next new hire.',
  'about.one2':'The code, the spec and the docs are open. Anyone can set up a public network or install the system in an organization, report a bug, suggest a change or help translate.'});
 /* About: what a public network does not have is not listed (onboarding, stickers, units, linked organization spaces) */
 siteAbout=(function(prev){return function(){const tp=document.createElement('template');tp.innerHTML=prev.apply(this,arguments);
  const gone=[t('about.w3'),t('about.w4'),t('about.b1'),t('about.b2'),t('about.b3')];
  tp.content.querySelectorAll('.ab-list>div,.ab-cols>.ab-c').forEach(d=>{const x=(d.querySelector('span:not(.ms),p')||{}).innerHTML;if(gone.includes(x))d.remove()});
  return tp.innerHTML}})(siteAbout);
 /* the side column on computers: the fields first, then the admin pages under their own title, as the phone menu and the app */
 sideNav=(function(prev){return function(){let h=prev.apply(this,arguments);try{
  const tp=document.createElement('template');tp.innerHTML=h;const side=tp.content.querySelector('.side');
  const by=n=>[...side.querySelectorAll('.navb')].find(e=>(e.getAttribute('onclick')||'').includes("go('"+n+"')"));
  const F=typeof FIELDS==='object'?Object.entries(FIELDS):[];const saved=by('saved')||by('home'),people=by('people');
  if(F.length&&saved)saved.insertAdjacentHTML('afterend',`<div class="sep"></div><div class="lbl r30lbl">${t('side.gFields')}</div>`+F.map(([k,x])=>`<button class="navb ${S.field===k&&S.site==='home'&&!S.post?'on':''}" onclick="S.field='${esc(k)}';S.post=null;go('home')">${ms(x.i||'category')}<span dir="auto">${esc(nm(x))}</span></button>`).join(''));
  if(people)people.insertAdjacentHTML('beforebegin',`<div class="sep"></div><div class="lbl r30lbl">${t('side.admin')}</div>`);
  h=tp.innerHTML}catch(e){}return h}})(sideNav);
 /* a public network has no units: their page goes home */
 if(typeof siteStructure==='function')siteStructure=function(){setTimeout(()=>{try{go('home')}catch(e){}},0);return ''};
}
