/* ================= An accessibility menu on every page, and the accessibility statement =================
   Israeli regulation 35 (accessibility of services) points to IS 5568, which is WCAG 2.0 AA, and asks for a statement
   with the coordinator's details. Overlay plugins load a script from another site (it breaks the CSP and sends what
   people read elsewhere), so the menu is ours. It uses the same marks as "Accessibility and text" in Settings
   (overview_block.js): signed in they are kept in the account, before signing in in this browser only. */
Object.assign(I18N.he,{'ax.open':'נגישות','ax.title':'נגישות','ax.lead':'השינויים חלים מיד. אחרי כניסה הם נשמרים בחשבון שלך.',
 'ax.stmt':'הצהרת נגישות','ax.skip':'דילוג לתוכן','ax.close':'סגירה','ax.short':'קיצור מקלדת: <bdi dir="ltr">Alt+A</bdi>',
 'ax.s.t':'הצהרת נגישות','ax.s.p1':'אנחנו רוצים שכל מי שעובד בארגון יוכל להשתמש ב-Kohai, גם רק עם מקלדת, קורא מסך, הגדלה או צבעים אחרים.',
 'ax.s.h1':'רמת הנגישות','ax.s.p2':'הממשק נבנה לפי תקן ישראלי 5568, המבוסס על WCAG 2.0, ברמה AA. הוא נבדק בכלי בדיקה אוטומטי (axe), בקורא מסך ובניווט רק במקלדת.',
 'ax.s.h2':'מה יש באתר','ax.s.l1':'תפריט נגישות בכל עמוד, גם לפני הכניסה: גודל טקסט, ריווח, ניגודיות, עצירת תנועה, קו תחתון לקישורים, סימון בולט במקלדת וגופן פשוט.',
 'ax.s.l2':'ניווט מלא במקלדת, קישור "דילוג לתוכן" בתחילת העמוד, וכותרות לכל אזור.','ax.s.l3':'תוויות לשדות, לכפתורים ולתמונות, והודעות שגיאה ליד השדה.',
 'ax.s.l4':'עברית ואנגלית, מימין לשמאל ומשמאל לימין לפי השפה, ומראה כהה או בהיר.',
 'ax.s.h3':'מה עוד לא נגיש','ax.s.p3':'סרטונים שאנשים מעלים לא תמיד כוללים כתוביות, וקבצי PDF ישנים לא תמיד מתויגים. אפשר לבקש גרסה נגישה מהרכז.',
 'ax.s.h4':'רכז הנגישות','ax.s.none':'מנהל המערכת עוד לא כתב את פרטי רכז הנגישות. אפשר לפנות אליו ישירות.','ax.s.date':'הבדיקה האחרונה: {d}',
 'ax.s.p4':'נתקלת בבעיה? כותבים לרכז מה ניסית לעשות, באיזה עמוד ובאיזה דפדפן או קורא מסך. נחזור אליך תוך 14 ימים.',
 'ax.set':'פרטי רכז הנגישות','ax.setH':'מופיעים בהצהרת הנגישות, שפתוחה לכל אחד, גם לפני כניסה.','ax.f.name':'שם','ax.f.phone':'טלפון','ax.f.email':'מייל','ax.f.date':'תאריך הבדיקה האחרונה',
 'ax.inSet':'את ההגדרות האלה פותחים מכל עמוד בכפתור הנגישות, למטה בפינה.','ax.openMenu':'פתיחת תפריט הנגישות'});
Object.assign(I18N.en,{'ax.open':'Accessibility','ax.title':'Accessibility','ax.lead':'Changes apply at once. Signed in, they are kept in your account.',
 'ax.stmt':'Accessibility statement','ax.skip':'Skip to content','ax.close':'Close','ax.short':'Keyboard shortcut: <bdi>Alt+A</bdi>',
 'ax.s.t':'Accessibility statement','ax.s.p1':'We want everyone in the organization to be able to use Kohai, with a keyboard alone, a screen reader, zoom or other colors.',
 'ax.s.h1':'The level','ax.s.p2':'The interface is built to Israeli standard 5568, based on WCAG 2.0, at level AA. It was checked with an automatic tool (axe), a screen reader and the keyboard alone.',
 'ax.s.h2':'What the site has','ax.s.l1':'An accessibility menu on every page, before signing in too: text size, spacing, contrast, no motion, underlined links, a strong keyboard focus and a plain font.',
 'ax.s.l2':'Full keyboard navigation, a "skip to content" link at the top, and headings for every area.','ax.s.l3':'Labels for fields, buttons and pictures, and error messages beside the field.',
 'ax.s.l4':'Hebrew and English, right to left and left to right by language, and a dark or light look.',
 'ax.s.h3':'What is not accessible yet','ax.s.p3':'Videos people upload do not always have captions, and older PDF files are not always tagged. You can ask the coordinator for an accessible version.',
 'ax.s.h4':'The accessibility coordinator','ax.s.none':'The system administrator has not added the coordinator\'s details yet. You can contact the administrator directly.','ax.s.date':'Last checked: {d}',
 'ax.s.p4':'Ran into a problem? Write to the coordinator what you tried to do, on which page and with which browser or screen reader. We reply within 14 days.',
 'ax.set':'The accessibility coordinator','ax.setH':'Shown in the accessibility statement, which anyone can open, before signing in too.','ax.f.name':'Name','ax.f.phone':'Phone','ax.f.email':'Email','ax.f.date':'Date of the last check',
 'ax.inSet':'These settings open from every page with the accessibility button in the bottom corner.','ax.openMenu':'Open the accessibility menu'});

/* before signing in: the marks live in this browser */
(function(){try{const g=JSON.parse(localStorage.getItem('kohai-a11y')||'{}');S.guest=Object.assign(S.guest||{},g)}catch(e){}})();
r9SetA=(function(prev){return function(k,v){if(!me()){S.guest=S.guest||{};S.guest['a_'+k]=v;try{const g={};R9A.forEach(([x])=>{if(S.guest['a_'+x])g['a_'+x]=S.guest['a_'+x]});localStorage.setItem('kohai-a11y',JSON.stringify(g))}catch(e){}r9Apply();axDraw();return}
 prev(k,v);axDraw()}})(r9SetA);
r9ResetA=(function(prev){return function(){try{localStorage.removeItem('kohai-a11y')}catch(e){}if(!me()){R9A.forEach(([k])=>{if(S.guest)delete S.guest['a_'+k]});r9Apply();axDraw();return}prev();axDraw()}})(r9ResetA);

let AX=false,AXback=null;
function axPanel(){return `<div class="axhead"><h2 id="axT">${ms('accessibility_new')}${t('ax.title')}</h2><button class="iconbtn" onclick="axToggle(false)" aria-label="${t('ax.close')}">${ms('close')}</button></div>
 <p class="small muted">${t('ax.lead')}</p>
 ${R9A.map(([k,vals])=>`<div class="axrow"><span id="axl-${k}">${t('r9.'+k)}</span><div class="axseg" role="group" aria-labelledby="axl-${k}">${vals.map(v=>`<button type="button" aria-pressed="${r9AVal(k)===v}" class="${r9AVal(k)===v?'on':''}" onclick="r9SetA('${k}','${v}')">${t('r9.'+k+'.'+v)}</button>`).join('')}</div></div>`).join('')}
 <div class="axfoot"><button class="btn sm ghost" onclick="r9ResetA()">${ms('restart_alt')}${t('r9.a11yReset')}</button><button class="btn sm line" onclick="axToggle(false);axStatement()">${ms('description')}${t('ax.stmt')}</button></div>
 <p class="small muted axkeys" style="margin:8px 0 0">${t('ax.short')}</p>`}
function axDraw(){const p=document.getElementById('axPanel');if(p&&AX){const f=document.activeElement&&document.activeElement.closest&&document.activeElement.closest('#axPanel')?document.activeElement.textContent:null;
 p.innerHTML=axPanel();if(f){const b=[...p.querySelectorAll('button')].find(x=>x.textContent===f);if(b)b.focus()}}}
function axToggle(on){AX=on===undefined?!AX:on;const p=document.getElementById('axPanel');if(!p)return;p.hidden=!AX;document.getElementById('axBtn').setAttribute('aria-expanded',AX);
 if(AX){AXback=document.activeElement;axDraw();const b=p.querySelector('.axseg button');if(b)b.focus()}else if(AXback&&AXback.focus)AXback.focus()}
function axStatement(){const a=Object.assign({},(window.__SRV&&__SRV.a11y)||{},((typeof D!=='undefined'&&D.org&&D.org.a11y)||{}));const has=a.name||a.phone||a.email;
 const body=()=>`<div class="axstmt"><p>${t('ax.s.p1')}</p><h3>${t('ax.s.h1')}</h3><p>${t('ax.s.p2')}</p><h3>${t('ax.s.h2')}</h3><ul>${[1,2,3,4].map(i=>`<li>${t('ax.s.l'+i)}</li>`).join('')}</ul>
  <h3>${t('ax.s.h3')}</h3><p>${t('ax.s.p3')}</p><h3>${t('ax.s.h4')}</h3>
  ${has?`<p>${a.name?`<b dir="auto">${esc(a.name)}</b><br>`:''}${a.phone?`<a href="tel:${esc(a.phone)}" dir="ltr">${esc(a.phone)}</a><br>`:''}${a.email?`<a href="mailto:${esc(a.email)}" dir="ltr">${esc(a.email)}</a>`:''}</p>`:`<p>${t('ax.s.none')}</p>`}
  <p>${t('ax.s.p4')}</p>${a.date?`<p class="small muted">${t('ax.s.date',{d:esc(axShow(a.date))})}</p>`:''}</div>`;
 if(typeof openModal==='function')openModal(`${ms('accessibility_new')} ${t('ax.s.t')}`,body)}
function axMount(){if(document.getElementById('axBtn'))return;
 const sk=document.createElement('a');sk.className='axskip';sk.href='#';sk.textContent=t('ax.skip');
 sk.onclick=e=>{e.preventDefault();const m=document.querySelector('main')||document.querySelector('.login,.lk-login,form');if(m){if(!m.hasAttribute('tabindex'))m.setAttribute('tabindex','-1');m.focus()}};
 document.body.prepend(sk);
 const b=document.createElement('button');b.id='axBtn';b.type='button';b.className='axbtn';b.setAttribute('aria-controls','axPanel');b.setAttribute('aria-expanded','false');
 b.setAttribute('aria-label',t('ax.openMenu'));b.innerHTML=`<span class="ms" aria-hidden="true">accessibility_new</span>`;b.onclick=()=>axToggle();
 const p=document.createElement('div');p.id='axPanel';p.className='axpanel';p.hidden=true;p.setAttribute('role','dialog');p.setAttribute('aria-labelledby','axT');
 p.addEventListener('keydown',e=>{if(e.key==='Escape'){e.stopPropagation();axToggle(false)}
  if(e.key==='Tab'){const f=[...p.querySelectorAll('button')];if(!f.length)return;if(e.shiftKey&&document.activeElement===f[0]){e.preventDefault();f[f.length-1].focus()}else if(!e.shiftKey&&document.activeElement===f[f.length-1]){e.preventDefault();f[0].focus()}}});
 (document.querySelector('.th')||document.body).append(b,p)}
document.addEventListener('keydown',e=>{if(e.altKey&&(e.key==='a'||e.key==='A'||e.code==='KeyA')){e.preventDefault();axToggle()}});
(function(){const prev=render;render=function(){prev();try{axMount();const sk=document.querySelector('.axskip');if(sk)sk.textContent=t('ax.skip');
 const b=document.getElementById('axBtn');if(b)b.setAttribute('aria-label',t('ax.openMenu'));if(AX)axDraw()}catch(e){}}})();
/* Settings: the switches moved to the menu; a line points to it */
r9A11ySec=function(){return `<section class="panel glass setsec r9a11y"><h4>${ms('accessibility_new')}${t('r9.a11y')}<small>${t('r9.a11yH')}</small></h4>
 <p class="small">${t('ax.inSet')}</p><div style="display:flex;gap:8px;flex-wrap:wrap"><button class="btn sm" onclick="axToggle(true)">${ms('accessibility_new')}${t('ax.openMenu')}</button><button class="btn sm line" onclick="axStatement()">${ms('description')}${t('ax.stmt')}</button></div></section>`};
/* Settings, organization: the coordinator's details for the statement */
/* the date of the last check is kept as 2026-12-06 (a real date field) and shown as; an older free-text date is read too */
function axIso(v){v=String(v||'').trim();if(/^\d{4}-\d{2}-\d{2}$/.test(v))return v;const m=v.match(/^(\d{1,2})[./](\d{1,2})[./](\d{4})$/);return m?`${m[3]}-${m[2].padStart(2,'0')}-${m[1].padStart(2,'0')}`:''}
function axShow(v){const m=String(v||'').match(/^(\d{4})-(\d{2})-(\d{2})$/);return m?`${+m[3]}/${+m[2]}/${m[1]}`:String(v||'')}
function axSetSec(){const a=(D.org&&D.org.a11y)||{};const f=(k,type)=>`<label class="field"><span>${t('ax.f.'+k)}</span><input id="axf-${k}" type="${type}" value="${esc(type==='date'?axIso(a[k]):(a[k]||''))}" dir="${type==='text'&&k==='name'?'auto':'ltr'}" ${type==='date'?`max="${new Date().toISOString().slice(0,10)}"`:'maxlength="120"'} ${k==='email'?'aria-describedby="axErr" autocomplete="email" inputmode="email"':''} onchange="axSave()"></label>`;
 return `<section class="panel glass setsec" id="axSet"><h4>${ms('accessibility_new')}${t('ax.set')}</h4><p class="small muted" style="margin:0 0 8px">${t('ax.setH')}</p><div class="axform">${f('name','text')}${f('phone','tel')}${f('email','email')}${f('date','date')}</div>
  <div class="err" id="axErr" role="alert"></div>
  <button class="btn sm line" style="margin-top:8px" onclick="axStatement()">${ms('description')}${t('ax.stmt')}</button></section>`}
/* a half-written email is not sent: the server refuses it, and the page used to answer "no permission" */
function axSave(){const e=$('axf-email'),ev=((e||{}).value||'').trim(),bad=ev&&!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(ev);const box=$('axErr');
 if(e)e.setAttribute('aria-invalid',bad?'true':'false');if(box)box.textContent=bad?t('acc.badMail'):'';if(bad)return;
 D.org.a11y={};['name','phone','email','date'].forEach(k=>{const v=($('axf-'+k)||{}).value||'';if(v.trim())D.org.a11y[k]=v.trim().slice(0,120)});save()}
(function(){let q=false;new MutationObserver(()=>{if(q)return;q=true;requestAnimationFrame(()=>{q=false;try{const g=$('setgrid-org');if(g&&!$('axSet')&&me()&&can('admin'))g.insertAdjacentHTML('beforeend',axSetSec())}catch(e){}})}).observe(document.documentElement,{childList:true,subtree:true})})();

(function(){const s=document.createElement('style');s.textContent=`
.axskip{position:fixed;top:-60px;inset-inline-start:12px;z-index:10000;background:var(--primary);color:var(--on-primary);padding:10px 16px;border-radius:10px;font-weight:600;text-decoration:none}
.axskip:focus{top:12px;outline:3px solid #ffbf00}
.axbtn{position:fixed;bottom:16px;inset-inline-start:16px;z-index:9000;width:48px;height:48px;border-radius:50%;border:2px solid #fff;background:#0B4CB0;color:#fff;display:grid;place-items:center;cursor:pointer;box-shadow:0 4px 14px rgba(11,40,80,.35)}
.axbtn .ms{font-size:28px}.axbtn:focus-visible{outline:3px solid #ffbf00;outline-offset:2px}
@media (max-width:760px){.axbtn{bottom:84px;width:44px;height:44px;inset-inline-start:10px}}
#axPanel.axpanel{position:fixed;bottom:76px;inset-inline-start:16px;z-index:9001;width:min(380px,calc(100vw - 32px));max-height:calc(100vh - 110px);overflow:auto;background:var(--surface,#fff);color:var(--text,#13253a);border:1px solid var(--line,#c9d8ea);border-radius:18px;padding:16px;box-shadow:0 12px 40px rgba(11,40,80,.25)}
@media (max-width:760px){.axpanel{bottom:136px;inset-inline-start:10px;width:calc(100vw - 20px);max-height:calc(100vh - 160px)}}
.axhead{display:flex;align-items:center;justify-content:space-between}.axhead h2{display:flex;gap:8px;align-items:center;font-size:18px;margin:0}
.axrow{display:grid;gap:6px;padding:8px 0;border-top:1px solid var(--line,#c9d8ea);font-size:14px}.axrow>span{font-weight:600}
#axPanel .axseg{display:flex;flex-wrap:wrap;gap:6px}#axPanel .axseg button{flex:1 1 auto;min-height:40px;padding:6px 10px;border-radius:10px;border:1px solid var(--line,#c9d8ea);background:var(--soft,#eef4fb);color:var(--text,#13253a);font:inherit;font-size:13.5px;cursor:pointer}
#axPanel .axseg button.on{background:var(--primary,#0053C5);color:var(--on-primary,#fff);border-color:var(--primary,#0053C5)}
.axfoot{display:flex;gap:8px;flex-wrap:wrap;margin-top:10px}
.axstmt h3{font-size:16px;margin:16px 0 6px}.axstmt p,.axstmt li{line-height:1.7}.axstmt ul{padding-inline-start:20px;margin:0}
.axform{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:10px}.axform .field{display:grid;gap:4px;font-size:13.5px}
.a-fs-l #axPanel.axpanel{width:min(380px,calc((100vw - 32px)/1.12));max-height:calc((100vh - 110px)/1.12)}@media (max-width:760px){.a-fs-l #axPanel.axpanel{width:calc((100vw - 20px)/1.12);max-height:calc((100vh - 160px)/1.12);bottom:calc(136px/1.12)}.a-fs-l .axbtn{bottom:calc(84px/1.12)}}
.a-fs-xl #axPanel.axpanel{width:min(380px,calc((100vw - 32px)/1.25));max-height:calc((100vh - 110px)/1.25)}@media (max-width:760px){.a-fs-xl #axPanel.axpanel{width:calc((100vw - 20px)/1.25);max-height:calc((100vh - 160px)/1.25);bottom:calc(136px/1.25)}.a-fs-xl .axbtn{bottom:calc(84px/1.25)}}
.a-fs-xxl #axPanel.axpanel{width:min(380px,calc((100vw - 32px)/1.4));max-height:calc((100vh - 110px)/1.4)}@media (max-width:760px){.a-fs-xxl #axPanel.axpanel{width:calc((100vw - 20px)/1.4);max-height:calc((100vh - 160px)/1.4);bottom:calc(136px/1.4)}.a-fs-xxl .axbtn{bottom:calc(84px/1.4)}}
@media (hover:none){.axkeys{display:none}}
@media print{.axbtn,.axpanel,.axskip{display:none!important}}
`;document.head.appendChild(s)})();
