/* steady_block: the page stays where it is when it is drawn again.
   
   Why: a change draws the whole page again, and then the later parts of the page put their cards in place over the next
   few moments (the settings groups, the sections that move into other cards, the two columns). Each of those steps has a
   different height above the place the person is looking at, so what is on the screen moved, and moved back.
   Now: before the page is drawn, the card the person is working in (or the first card on the screen) is noted with its
   place on the screen; while the page settles (1.5 s at most), that card is kept at the same place. A scroll, a wheel or
   a touch by the person stops it at once, so it never fights them. A move to another page or post is not held. */
const STEADY={raf:0,until:0,stop:0};
function steadyOwn(h){return [...h.childNodes].filter(n=>n.nodeType===3).map(n=>n.textContent).join(' ').replace(/\s+/g,' ').trim()}
function steadyCard(el){return el&&el.closest?el.closest('#root main .panel,#root main section'):null}
function steadyKey(card){const h=card&&card.querySelector('h4,h3,h2');return h?steadyOwn(h)||h.textContent.replace(/\s+/g,' ').trim():''}
function steadyFind(key){if(!key)return null;const h=[...document.querySelectorAll('#root main h4,#root main h3,#root main h2')].find(x=>(steadyOwn(x)||x.textContent.replace(/\s+/g,' ').trim())===key);return h?steadyCard(h)||h:null}
function steadyNote(){if(scrollY<40)return null;const a=document.activeElement;
 if(a&&a.id==='q')return null;  /* the search field draws the feed again on purpose */
 let card=a&&a!==document.body?steadyCard(a):null;
 if(!card){const bar=document.querySelector('header.topbar');const top=bar?bar.getBoundingClientRect().bottom:0;
  card=[...document.querySelectorAll('#root main .panel,#root main section')].find(c=>{const r=c.getBoundingClientRect();return r.bottom>top+20&&r.height>0})}
 const key=steadyKey(card);if(!key)return null;return {key,y:card.getBoundingClientRect().top,site:S.site,post:S.post,href:location.href}}
['wheel','touchstart','keydown','mousedown'].forEach(ev=>addEventListener(ev,e=>{
 if(ev==='keydown'&&!/^(PageUp|PageDown|Home|End|ArrowUp|ArrowDown| )$/.test(e.key))return;
 if(ev==='mousedown'&&e.clientX<document.documentElement.clientWidth)return;  /* only the scroll bar */
 STEADY.stop=1},{passive:true,capture:true}));
render=(function(prev){return function(){const n=steadyNote();const r=prev.apply(this,arguments);
 if(n&&n.site===S.site&&n.post===S.post&&n.href===location.href){cancelAnimationFrame(STEADY.raf);STEADY.stop=0;STEADY.until=performance.now()+1500;
  const fix=()=>{const c=steadyFind(n.key);if(c){const d=c.getBoundingClientRect().top-n.y;if(Math.abs(d)>1)scrollTo({top:scrollY+d,behavior:'instant'})}};
  const done=()=>STEADY.stop||performance.now()>STEADY.until;
  /* after every change to the page (before it is painted) and on every frame, until it settles */
  if(STEADY.mo)STEADY.mo.disconnect();
  STEADY.mo=new MutationObserver(()=>{if(done()){STEADY.mo.disconnect();return}fix()});
  STEADY.mo.observe(document.getElementById('root')||document.body,{subtree:true,childList:true,attributes:true,attributeFilter:['class','style']});
  const hold=()=>{if(done()){if(STEADY.mo)STEADY.mo.disconnect();return}fix();STEADY.raf=requestAnimationFrame(hold)};fix();hold()}
 return r}})(render);
/* "The changes were not saved" with nothing written:
   a filter, a sort, a search, or a setting that is saved at once is not writing. Such a control leaves the
   "unsaved" mark as it was before it (polish_block.js keeps the mark; this runs around its listener). */
const STEADY_FILTER=/^\s*(S\.|setOrg\(|setType\(|dbKeep\(\)|QW\.)/;
function steadyNotWriting(x){if(!x||!x.closest)return false;if(x.closest('.feedtools,.sortsel,.gsfield,.search'))return true;
 const a=x.getAttribute('onchange')||x.getAttribute('oninput')||'';return STEADY_FILTER.test(a)}
addEventListener('input',e=>{if(typeof DIRTY!=='undefined')STEADY.dirty=[DIRTY.page,DIRTY.modal]},true);
document.addEventListener('input',e=>{if(typeof DIRTY!=='undefined'&&STEADY.dirty&&steadyNotWriting(e.target)){DIRTY.page=STEADY.dirty[0];DIRTY.modal=STEADY.dirty[1]}});

