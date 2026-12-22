/* advanced_block: the organization settings in two parts.
   The site only: the app already keeps the rare ones apart ("More
   settings").
   The advanced sections leave their groups for one closed part at the end of the page, "Advanced settings"; a group
   left with nothing in it goes from the page and from the groups bar. A jump to a section (the global search, the
   readiness list) opens the part first. The part stays open or closed as the person left it while the page is open. */
Object.assign(I18N.he,{'adv.t':'הגדרות מתקדמות','adv.h':'חיפוש לפי משמעות, קבצים גדולים, תעודה ופרוקסי, טלפונים מנוהלים, אירועי אבטחה ואיפוס. בדרך כלל אין צורך לשנות אותן.'});
Object.assign(I18N.en,{'adv.t':'Advanced settings','adv.h':'Search by meaning, large files, certificate and proxy, managed phones, security events and reset. Usually there is no need to change them.'});
/* by the site's own title keys, in this order */
const ADV_KEYS=['sem.setT','set.s.media','tls.t','mdm.t','sec.t','sr.t'];  /* the proxy and the restore are parts of the certificate and backup cards, and go with them */
const SADV={open:false};
function advTitle(k){const v=(I18N[S.L]||{})[k];return v?String(v).replace(/<[^>]+>/g,'').replace(/\s+/g,' ').trim():''}
function advOwn(h){return [...h.childNodes].filter(n=>n.nodeType===3).map(n=>n.textContent).join(' ').replace(/\s+/g,' ').trim()}
function advArrange(){if(S.site!=='settings'||S.post)return;
 /* a public network sorts its settings by its own groups ('s .pset): the two fought over the security card on every
    frame (52,000 changes in 2 s at idle, the page jumped on every switch) */
 if((window.__SRV||{}).kind==='public')return;const cats=document.querySelector('#root main .setcats');if(!cats)return;
 let box=document.getElementById('setadv');
 if(!box){box=document.createElement('details');box.id='setadv';box.className='setadv panel glass';box.open=SADV.open;
  box.innerHTML=`<summary>${ms('tune')}<span class="advtx"><b>${t('adv.t')}</b><small>${t('adv.h')}</small></span>${ms('expand_more')}</summary><div class="setgrid setadvgrid"></div>`;
  box.addEventListener('toggle',()=>{SADV.open=box.open});cats.appendChild(box)}
 const grid=box.querySelector('.setadvgrid');const titles=ADV_KEYS.map(advTitle).filter(Boolean);
 [...cats.querySelectorAll('.setcat .setgrid>section.panel')].forEach(sec=>{const h=sec.querySelector('h4');if(!h)return;const i=titles.indexOf(advOwn(h));if(i<0)return;
  sec.dataset.adv=i;const after=[...grid.children].find(x=>+x.dataset.adv>i);if(sec.parentElement!==grid||sec.nextElementSibling!==after)grid.insertBefore(sec,after||null)});
 /* a group with nothing left in it goes, with its button in the groups bar */
 cats.querySelectorAll('.setcat').forEach(c=>{const empty=!c.querySelector('section.panel');if(c.hidden!==empty)c.hidden=empty;
  const b=document.querySelector(`#root main .setnav button[onclick="setCatGo('${c.id.replace('setcat-','')}')"]`);if(b&&b.hidden!==empty)b.hidden=empty});
 const none=!grid.children.length;if(box.hidden!==none)box.hidden=none}
render=(function(prev){return function(){
 /* a jump to a section after the page loads: the part is open, so the section can be brought into view */
 try{if(sessionStorage.getItem('inf.gsjump')||sessionStorage.getItem('inf.goto'))SADV.open=true}catch(e){}
 const r=prev.apply(this,arguments);try{advArrange();advWatch()}catch(e){}return r}})(render);
/* sections that the page adds a moment later (search by meaning, the security events) join the part as they arrive */
function advWatch(){if(SADV.mo)SADV.mo.disconnect();const m=document.querySelector('#root main .setcats');if(!m)return;let q=0;
 /* only a section that arrives matters, and the part's own moves are not watched: anything wider made it run with the
    page's other after-drawing passes on every frame (the settings page used the processor without stop) */
 SADV.mo=new MutationObserver(ms=>{if(q)return;if(!ms.some(r=>[...r.addedNodes].some(n=>n.nodeType===1&&n.tagName==='SECTION'&&!n.closest('#setadv'))))return;
  q=1;queueMicrotask(()=>{q=0;SADV.mo.disconnect();try{advArrange()}catch(e){}const c=document.querySelector('#root main .setcats');if(c)SADV.mo.observe(c,{subtree:true,childList:true})})});
 SADV.mo.observe(m,{subtree:true,childList:true})}
(function(){const s=document.createElement('style');s.textContent=`
.setadv{margin-top:18px;padding:0!important}
.setadv>summary{list-style:none;display:flex!important;align-items:center;justify-content:flex-start!important;text-align:start!important;gap:12px;padding:14px 16px;cursor:pointer;border-radius:inherit}
.setadv>summary::-webkit-details-marker{display:none}
.setadv>summary>.advtx{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:flex-start;gap:2px;text-align:start}
.setadv>summary>.advtx small{color:var(--muted);font-size:13px;font-weight:400}
.setadv>summary>.ms:first-child{color:var(--primary)}
.setadv>summary>.ms:last-child{transition:transform .2s}
.setadv[open]>summary>.ms:last-child{transform:rotate(180deg)}
.setadv>summary:focus-visible{outline:2px solid var(--primary);outline-offset:2px}
.setadv>.setadvgrid{padding:0 12px 12px}
`;document.head.appendChild(s)})();
/* A way to a section that is in the closed part opens the part first:
   every bringing into view of an element inside it (the global search, the readiness list, the groups bar,
   a link of another page, the app's site window) opens it, then scrolls. */
function advReveal(el){const d=el&&el.closest&&el.closest('details#setadv');if(d&&!d.open){d.open=true;SADV.open=true}}
(function(){const siv=Element.prototype.scrollIntoView;Element.prototype.scrollIntoView=function(){try{advReveal(this)}catch(e){}return siv.apply(this,arguments)}})();

