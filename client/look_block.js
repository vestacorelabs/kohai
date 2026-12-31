/* look_block:
   - The tab title follows what is open (a post, a page), and the tab icon is the organization logo when there is one.
   - One way to vote everywhere: the up/down arrows. The post header showed a thumb with a number that could not be pressed.
   - The step counter explains itself before the first tick, and the step numbers look pressable.
   - Manufacturer guide links: title and site on two lines, each in its own direction. */
Object.assign(I18N.he,{'lk.gaps0':'עוד אין חיפושים שלא מצאו כלום. חיפוש כזה יופיע כאן, ואפשר יהיה לכתוב עליו מדריך.','lk.stepsHint':'אפשר לסמן כל שלב שסיימת, כדי לדעת איפה עצרת','lk.stepTick':'סימון השלב','lk.newPost':'פרסום חדש','lk.openSite':'נפתח באתר היצרן'});
Object.assign(I18N.en,{'lk.gaps0':'No searches came back empty yet. When one does, it shows here and you can write a guide for it.','lk.stepsHint':'Tick each step you finish, so you know where you stopped','lk.stepTick':'Mark the step','lk.newPost':'New post','lk.openSite':'Opens on the manufacturer site'});

/* ---- tab title and icon ---- */
const LOOK={icon:null,defIcon:null};
function lkPageName(){
 if(!S.me)return '';
 if(S.post){const p=postById(S.post);return p?p.title:''}
 if(typeof PAGE!=='undefined'&&PAGE&&PAGE!=='home'&&!S.post){const s=SITE.find(x=>x[0]===PAGE);if(s)return t('side.'+PAGE)}
 if(S.site==='new')return t('lk.newPost');
 if(S.site==='me')return S.metab==='settings'?t('me.tab.settings'):t('side.me');
 if(S.site&&S.site!=='home'){const k='side.'+S.site;const v=t(k);if(v!==k)return v}
 return '';
}
/* short: a post shows its own title, a page shows its name, and only the home page names the organization */
function lkTitle(){let org='';try{org=D&&D.org&&D.org.name?nm(D.org.name):''}catch(e){}
 if(S.me&&S.post){const p=postById(S.post);if(p)return p.title}
 const page=lkPageName();if(page)return `${page} · Kohai`;return org?`${org} · Kohai`:'Kohai'}
function lkIcon(){const link=document.querySelector('link[rel="icon"]');if(!link)return;if(!LOOK.defIcon)LOOK.defIcon=link.href;
 const want=(typeof orgLogoOn==='function'&&orgLogoOn())?D.org.logo:LOOK.defIcon;if(LOOK.icon!==want){link.href=want;LOOK.icon=want}}
(function(){const prev=render;render=function(){prev();try{
 const base=lkTitle();if(typeof NT2!=='undefined')NT2.baseTitle=base;
 const n=typeof nt2Count==='function'?nt2Count():0;document.title=(n?`(${n}) `:'')+base;lkIcon()}catch(e){}}})();
/* the badge code read the base title from document.title; it now keeps the one set above */
if(typeof nt2Badge==='function')nt2Badge=function(){const n=nt2Count();document.title=(n?`(${n}) `:'')+(NT2.baseTitle||lkTitle());
 try{if(navigator.setAppBadge){n?navigator.setAppBadge(n):navigator.clearAppBadge()}}catch(e){}};

/* ---- votes in the post header: the same arrows as on the cards ---- */
(function(){const prev=postPage;postPage=function(p){let h=prev(p);
 const old=`<span>${ms('thumb_up')}<span class="num">${votesN(p)}</span></span>`;
 if(h.indexOf(old)>=0)h=h.replace(old,O('votes')?voteBox(p):'');
 return h}})();

/* ---- steps: a hint before the first tick ---- */
t=(function(prev){return function(k,v,r){if(k==='steps.progress'&&v&&+v.a===0)return prev('lk.stepsHint');return prev(k,v,r)}})(t);
(function(){const prev=render;render=function(){prev();try{document.querySelectorAll('.stepbar').forEach(b=>{const i=b.querySelector('.sbar i');b.classList.toggle('zero',!!i&&parseFloat(i.style.width)===0)})}catch(e){}}})();
(function(){const prev=render;render=function(){prev();try{document.querySelectorAll('.step button.numb').forEach(b=>{if(!b.title){b.title=t('lk.stepTick');b.setAttribute('aria-label',t('lk.stepTick')+' '+b.textContent.trim())}})}catch(e){}}})();

/* ---- overview: the knowledge-gaps panel says why it is empty ---- */
(function(){const prev=render;render=function(){prev();try{const h=[...document.querySelectorAll('.panel>h4')].find(x=>x.textContent.indexOf(t('ov.gapsT'))>=0);
 if(h&&!h.parentElement.querySelector('.line,.lkempty'))h.insertAdjacentHTML('afterend',`<p class="small muted lkempty" style="margin:10px 0">${t('lk.gaps0')}</p>`)}catch(e){}}})();

/* ---- manufacturer links ---- */
(function(){const prev=render;render=function(){prev();try{document.querySelectorAll('.vlinks a:not([data-lk])').forEach(a=>{a.dataset.lk='1';
 const sp=a.querySelector('span[dir]'),sm=a.querySelector('small');if(!sp)return;const d=(typeof smartDir==='function'&&smartDir(sp.textContent))||'auto';
 sp.setAttribute('dir',d);const box=document.createElement('span');box.className='lktx';sp.before(box);box.appendChild(sp);if(sm)box.appendChild(sm);
 const ic=document.createElement('span');ic.className='lkic';ic.innerHTML=ms('menu_book');a.prepend(ic);a.title=t('lk.openSite')})}catch(e){}}})();

(function(){const s=document.createElement('style');s.textContent=`
.vote{flex-direction:row!important;align-self:center;border-radius:999px}
.vote b{min-width:24px;text-align:center}
.hero .foot .vote{background:rgba(255,255,255,.16);padding:2px}
.ansrow .vote{align-self:flex-start}
.stepbar.zero .sbar{display:none}
.hero .foot .vote button{color:inherit}
.hero .foot .vote .num{color:inherit;min-width:22px;text-align:center}
.stepbar>span{color:var(--muted)}
.step button.numb{box-shadow:0 0 0 2px transparent;transition:box-shadow .15s}
.step button.numb:hover,.step button.numb:focus-visible{box-shadow:0 0 0 3px color-mix(in srgb,var(--primary) 45%,transparent)}
.vlinks a{gap:12px;padding:12px}
.vlinks .lkic{flex:none;width:36px;height:36px;border-radius:10px;display:grid;place-items:center;background:var(--soft)}
.vlinks .lktx{flex:1;display:flex;flex-direction:column;gap:2px;min-width:0}
.vlinks .lktx span{font-weight:600}
.vlinks .lktx small{opacity:.7;font-size:12.5px;text-align:start}
`;document.head.appendChild(s)})();

/* ---- keyboard and screen readers, checked against every screen ----
   - Cards and rows that open something on click can be reached with Tab and opened with Enter or Space.
   - Icon-only buttons and fields without a visible label get a name.
   - Small inline links get a taller hit area. Dark mode tells the browser, so scrollbars and inputs match. */
Object.assign(I18N.he,{'lk.up':'הצבעה בעד','lk.down':'הצבעה נגד','lk.add':'הוספה','lk.del':'מחיקה','lk.edit':'עריכה','lk.close':'סגירה','lk.moveUp':'הזזה למעלה','lk.moveDown':'הזזה למטה','lk.remove':'הסרה'});
Object.assign(I18N.en,{'lk.up':'Vote up','lk.down':'Vote down','lk.add':'Add','lk.del':'Delete','lk.edit':'Edit','lk.close':'Close','lk.moveUp':'Move up','lk.moveDown':'Move down','lk.remove':'Remove'});
const LK_ICON={add:'lk.add',delete:'lk.del',edit:'lk.edit',close:'lk.close',arrow_upward:'lk.moveUp',arrow_downward:'lk.moveDown',remove:'lk.remove'};
function lkA11y(scope){const r=scope||document;
 r.querySelectorAll('[onclick]:not(button):not(a):not(input):not(select):not(textarea):not(label):not([role])').forEach(e=>{
  if(e.getAttribute('onclick')==='event.stopPropagation()'||e.querySelector('input,textarea,select'))return;e.setAttribute('role',e.tagName==='ARTICLE'?'link':'button');if(!e.hasAttribute('tabindex'))e.tabIndex=0});
 r.querySelectorAll('.vote button.up:not([aria-label])').forEach(b=>b.setAttribute('aria-label',t('lk.up')));
 r.querySelectorAll('.vote button.down:not([aria-label])').forEach(b=>b.setAttribute('aria-label',t('lk.down')));
 r.querySelectorAll('button:not([aria-label]):not([title])').forEach(b=>{const tx=(b.innerText||'').trim();const ic=b.querySelector('.ms');
  if(!ic||tx!==ic.innerText.trim())return;const k=LK_ICON[tx];if(k)b.setAttribute('aria-label',t(k))});
 r.querySelectorAll('input:not([type=hidden]):not([type=file]):not([aria-label]), select:not([aria-label]), textarea:not([aria-label])').forEach(e=>{
  if((e.id&&document.querySelector(`label[for="${e.id}"]`))||e.closest('label'))return;const p=e.previousElementSibling,pp=e.parentElement&&e.parentElement.previousElementSibling;
  if((p&&p.tagName==='LABEL')||(pp&&pp.tagName==='LABEL'))return;const n=e.getAttribute('placeholder')||(e.tagName==='SELECT'&&e.options[0]?'':'');if(n)e.setAttribute('aria-label',n)});
 r.querySelectorAll('input[type=text]:not([dir]), input:not([type]):not([dir]), input[type=search]:not([dir]), textarea:not([dir])').forEach(e=>e.setAttribute('dir','auto'));
}
document.addEventListener('keydown',ev=>{if(ev.key!=='Enter'&&ev.key!==' ')return;const e=ev.target;if(!e||!e.matches||!e.matches('[role=button][onclick],[role=link][onclick]'))return;
 if(/^(BUTTON|A|INPUT|SELECT|TEXTAREA)$/.test(e.tagName))return;ev.preventDefault();e.click()});
(function(){const pr=render;render=function(){pr();try{lkA11y();lkScheme()}catch(e){}};const pm=renderModal;renderModal=function(){pm();try{lkA11y(document.getElementById('modal')||document)}catch(e){}}})();
/* the role pickers in the person window have no visible label of their own */
(function(){const pm=renderModal;renderModal=function(){pm();try{const r=$('aRole'),s=$('aScope');if(r&&!r.getAttribute('aria-label'))r.setAttribute('aria-label',t('users.roles'));if(s&&!s.getAttribute('aria-label'))s.setAttribute('aria-label',t('roles.where')!=='roles.where'?t('roles.where'):t('users.units'))}catch(e){}}})();
function lkScheme(){const th=document.querySelector('#root>.th');if(!th)return;const dark=th.classList.contains('dark');document.documentElement.style.colorScheme=dark?'dark':'light';
 let m=document.querySelector('meta[name=theme-color]');if(!m){m=document.createElement('meta');m.name='theme-color';document.head.appendChild(m)}
 const bg=getComputedStyle(th).backgroundColor;m.content=bg&&bg!=='rgba(0, 0, 0, 0)'?bg:(dark?'#0b1220':'#ffffff')}
(function(){const s=document.createElement('style');s.textContent=`
a.whoa{display:inline-block;padding:5px 2px;margin:-5px 0}
.profile-head .who{position:relative;z-index:1}
.profile-head .who>div[style*="flex:1"]{padding-top:40px;min-width:0}
.profile-head .who h2{overflow-wrap:anywhere}
[role=link][onclick]:focus-visible,[role=button][onclick]:focus-visible{outline:2px solid var(--primary);outline-offset:3px}
`;document.head.appendChild(s)})();
