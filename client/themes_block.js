/* A sweep over every screen in all 4 themes, light and dark, Hebrew and English, desktop and phone,
   with axe and a check of each page. What it found and fixes, here so it stays in one place. Loaded last. */
(function(){const s=document.createElement('style');s.textContent=`
/* categories with no posts yet: still buttons, so readable (opacity .55 gave 3.4:1) */
.chip.zero{opacity:.8}
/* the chosen email in the list: the old rule gave it the tonal text color on a pale background, white on white in Nothing */
.r9emails .mailitem.on{color:var(--text)}
/* photo and video buttons in a new post: tonal buttons keep their own text color (Nothing dark had light gray on light gray) */
.vbox .btn.tonal{color:var(--on-tonal)}
/* Liquid Glass light: secondary text 4.3:1 on the glass, now above 4.5:1 */
.liquid.light{--muted:rgba(14,42,71,.75)}
/* page head: the title on one side and its button at the other end, not in the middle */
.pagehead{justify-content:space-between}
.pagehead>div:first-child{flex:1 1 260px;min-width:0}
/* an empty list already has its own button: no second one in the head */
.pagehead:has(~ .panel.empty)>.btn{display:none}
.panel.empty{display:flex;flex-direction:column;align-items:center;text-align:center;gap:4px}
.panel.empty .btn{margin-top:6px}
/* a field inside a box that already has a frame (search, tags, sort) had a second frame of its own */
html body :is(.search,.sortsel,.tagbox) :is(input,select):not([type=checkbox]):not([type=radio]):not([type=range]):not([type=color]):not([type=file]){
 border-color:transparent!important;background-color:transparent!important;box-shadow:none!important}
html body :is(.search,.tagbox):focus-within{border-color:var(--primary);box-shadow:0 0 0 3px color-mix(in srgb,var(--primary) 22%,transparent)}
.meta .catm{color:var(--text)}
.scope small{opacity:.9}
.sr14{position:absolute!important;width:1px;height:1px;overflow:hidden;clip:rect(0 0 0 0);white-space:nowrap}
`;document.head.appendChild(s)})();

Object.assign(I18N.he,{'path.lead':'החפיפה מחולקת לשלבים לפי הזמנים שהארגון קבע, ולכל שלב מטרה.',
 'r14.nav':'תפריט','r14.rail':'מידע נוסף','r14.qwl':'פרסומים למדבקה','r14.act':'פעולות'});
Object.assign(I18N.en,{'path.lead':'Onboarding is split into stages on the timing the organization set, and each stage has a goal.',
 'pdf.loading':'Loading…','r14.nav':'Menu','r14.rail':'More','r14.qwl':'Posts for a sticker','r14.act':'Actions'});

/* small fixes to what the page draws, after every change (the page redraws parts on its own, so a hook on render
   is not enough). Cheap queries only. */
(function(){
 let q=false;
 const fix=()=>{q=false;try{
  const T=k=>(I18N[S.L]||I18N.en)[k]||k;
  // a logo shown as two pictures (light and dark): the one on screen must carry the name, or the heading is empty
  document.querySelectorAll('.lk').forEach(w=>{const im=w.querySelectorAll('img');const a=[...im].map(i=>i.alt).find(x=>x);
   if(a)im.forEach(i=>{if(!i.alt)i.alt=a;i.removeAttribute('aria-hidden')})});
  document.querySelectorAll('aside.side:not([aria-label])').forEach(e=>e.setAttribute('aria-label',T('r14.nav')));
  document.querySelectorAll('aside.rail:not([aria-label])').forEach(e=>e.setAttribute('aria-label',T('r14.rail')));
  document.querySelectorAll('.qw-list:not([aria-label])').forEach(e=>e.setAttribute('aria-label',T('r14.qwl')));
  document.querySelectorAll('#root th:empty').forEach(e=>{e.innerHTML='<span class="sr14">'+T('r14.act')+'</span>'});
  // every page has one main heading (standalone pages use h2 for their title)
  const root=document.getElementById('root');
  if(root&&!root.querySelector('h1,[aria-level="1"]')){const h=root.querySelector('.dtop h2')||root.querySelector('h2');if(h){h.setAttribute('role','heading');h.setAttribute('aria-level','1')}}
  // about: the license now has its own paragraph in the Vesta Core Labs part, so the facts row would say it twice
  document.querySelectorAll('.vclsec dt').forEach(dt=>{const dd=dt.nextElementSibling;if(dd&&/AGPL/.test(dd.textContent)){dd.remove();dt.remove()}});
 }catch(e){}};
 const mo=new MutationObserver(()=>{if(!q){q=true;requestAnimationFrame(fix)}});
 const go=()=>{mo.observe(document.body,{childList:true,subtree:true});fix()};
 if(document.body)go();else addEventListener('DOMContentLoaded',go);
})();

/* reopening your own item in onboarding: the page also cleared the quiz result in your notes, and the server keeps
   that field to itself (a quiz is closed only by passing it on the server), so it refused the whole save and the
   button did nothing. Now only the item reopens. */
undoItem=function(id){const u=me();if(D.onboard&&D.onboard[u.id])delete D.onboard[u.id][id];save();render()};
