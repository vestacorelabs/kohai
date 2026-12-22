/* The global search: a magnifier right next to the bell; it opens a window in the
   bell's style with one field that finds everything the person can open: posts, pages, settings and people.
   - Posts: /api/sem/search, the same search as the home page (words, the other language's words, and meaning when the
     model is there), and the titles on the page at once while it answers.
   - Pages and settings: read from what this person's own pages show (the side menu, the settings and the profile),
     so the list is always the one they see and nothing is listed twice. /api/sem/places finds them by meaning too.
   - People: for whoever sees the People page.
   The app has the same search (Find.kt), with the same words. */
Object.assign(I18N.he,{'gs.open':'חיפוש בכל המערכת','gs.title':'חיפוש','gs.ph':'מה לחפש? פרסום, עמוד, הגדרה או אדם',
 'gs.posts':'פרסומים','gs.pages':'עמודים','gs.set':'הגדרות','gs.people':'אנשים','gs.none':'לא נמצא כלום. אפשר לנסות מילה אחרת.',
 'gs.hint':'מחפשים כאן פרסומים, עמודים, הגדרות ואנשים, גם לפי המשמעות.','gs.inMe':'ההגדרות שלי','gs.inProfile':'הפרופיל שלי','gs.clear':'ניקוי'});
Object.assign(I18N.en,{'gs.open':'Search everything','gs.title':'Search','gs.ph':'What are you looking for? A post, page, setting or person',
 'gs.posts':'Posts','gs.pages':'Pages','gs.set':'Settings','gs.people':'People','gs.none':'Nothing found. Try another word.',
 'gs.hint':'Search posts, pages, settings and people here, by meaning too.','gs.inMe':'My settings','gs.inProfile':'My profile','gs.clear':'Clear'});

const GS={q:'',post:{},place:{},timer:0,ix:null,ixKey:''};
/* what was searched stays after moving to another page (every page is a fresh load) or opening a result: kept for this tab only. On a computer the top
   field shows it again (and the home list is filtered by it, as while typing); on a narrow screen the card does. */
function gsKeepQ(v){try{v?sessionStorage.setItem('inf.gsq',v):sessionStorage.removeItem('inf.gsq')}catch(e){}}
(function(){let v='';try{v=sessionStorage.getItem('inf.gsq')||''}catch(e){}if(!v)return;GS.q=v;if(matchMedia('(min-width:861px)').matches&&typeof S!=='undefined'&&!S.q){S.q=v;GS.dropOff=1}})();
function gsNorm(s){return String(s||'').replace(/[֑-ׇ]/g,'').toLowerCase().replace(/[ךםןףץ]/g,c=>({'ך':'כ','ם':'מ','ן':'נ','ף':'פ','ץ':'צ'})[c]).replace(/\s+/g,' ').trim()}
/* every word of the search at the start of a word (in Hebrew after up to two prefix letters, as the server's search),
   so "log" finds "Activity log" and not "logo" */
function gsHas(text,nq){const t2=gsNorm(text);return nq.split(' ').filter(Boolean).every(w=>{const e=w.replace(/[.*+?^${}()|[\]\\]/g,'\\$&');
 return new RegExp(/^[א-ת]/.test(w)?'(?:^|[^א-ת])[ובהלמשכ]{0,2}'+e:'(?:^|[^a-z0-9])'+e).test(t2)})}
/* a heading's own words: the text nodes, not the icon or the explanation inside it */
function gsOwn(h){return [...h.childNodes].filter(n=>n.nodeType===3).map(n=>n.textContent).join(' ').replace(/\s+/g,' ').trim()}
function gsParse(html){return new DOMParser().parseFromString(html,'text/html').body}
/* the settings sections, by the site's own title keys and their explanation (the same lists as the app's Find.kt).
   A section is found on its page by its heading's own words, as the app's site window does. */
const GS_SECS={me:[['pwc.title'],['app.t'],['mfa.set'],['pv.orgT'],['nt.title'],['me.look'],['r9.a11y','r9.a11yH'],['gd.title','gd.sub'],['ct.title']],
 profile:[['me.account'],['me.mine'],['pf.details'],['pf.activity']],
 settings:[['set.s.org','lead.org'],['r10.aboutT'],['r10.jobsT'],['own.t'],['cat.title','cat.sub'],['set.s.posts','lead.posts'],['side.path','lead.path'],
  ['r10.secT','lead.drill'],['set.s.media','lead.media'],['sem.setT'],['pk.t','pk.h'],['set.s.sec','lead.sec'],['sx.privT','lead.priv'],['pv.sec'],['tls.t'],['px.t'],
  ['sec.t'],['ax.s.h4'],['an.t'],['srv.mailT'],['r9.mailSet','r9.mailSetH'],['mdm.t'],['set.addrT','set.addrH'],['r22.g.bk','lead.backup'],['rs.t'],['lic.title','lead.lic'],['sr.t']]};
function gsTx(k,L){const v=(I18N[L||S.L]||{})[k];return v?String(v).replace(/<[^>]+>/g,'').replace(/\s+/g,' ').trim():''}
/* what one place is searched by: its words in both languages, so a Hebrew word finds an English screen too */
function gsWords(keys){return keys.map(k=>[gsTx(k,'he'),gsTx(k,'en')].filter(Boolean).join(' / ')).join('\n')}
/* the places of this person: the side menu as it is drawn for them, the profile, their settings, and the organization
   settings for an admin (not on a public network, whose settings page is another one) */
function gsIndex(){const key=(S.L||'')+'|'+(typeof SRV!=='undefined'&&SRV.v||0)+'|'+(me()&&me().id);if(GS.ix&&GS.ixKey===key)return GS.ix;
 const out=[];const add=(id,ic,title,sub,words,go,grp)=>{if(title&&!out.some(x=>x.id===id))out.push({id,ic,title,sub:sub||'',words:(words||title).slice(0,300),go,grp})};
 try{gsParse(sideNav()).querySelectorAll('[onclick]').forEach(b=>{const m=/go\('([\w-]+)'\)/.exec(b.getAttribute('onclick')||'');if(!m)return;
  const ic=(b.querySelector('.ms')||{}).textContent||'arrow_forward';const c=b.cloneNode(true);c.querySelectorAll('.ms').forEach(x=>x.remove());const name=c.textContent.replace(/\s+/g,' ').trim();
  add('page:'+m[1],ic,name,'',[name,gsWords(['side.'+m[1]])].join('\n'),()=>go(m[1]),'pages')})}catch(e){}
 add('page:me','person',t('side.me'),'',gsWords(['side.me']),()=>{S.metab='profile';go('me')},'pages');
 if(typeof canNew==='function'&&canNew())add('page:new','edit',t('fab.new'),'',gsWords(['fab.new']),()=>go('new'),'pages');
 const secs=(pg,where,open)=>(GS_SECS[pg]||[]).forEach(([k,h])=>{const title=gsTx(k);if(!title)return;
  add('set:'+pg+':'+k,'tune',title,[h?gsTx(h):'',where].filter(Boolean).join(' · '),gsWords(h?[k,h]:[k]),()=>{try{sessionStorage.setItem('inf.gsjump',title)}catch(e){}open()},'set')});
 secs('me',t('gs.inMe'),()=>{S.metab='settings';go('me')});
 secs('profile',t('gs.inProfile'),()=>{S.metab='profile';go('me')});
 if(out.some(x=>x.id==='page:settings')&&!(typeof isPublicOnly==='function'&&isPublicOnly()))secs('settings',t('side.settings'),()=>go('settings'));
 GS.ix=out;GS.ixKey=key;return out}
/* after the page is drawn (every page is a fresh load): the section brought into view and marked, as the readiness
   jump does (rdJump, the same mark) */
function gsPanel(title){const h=[...document.querySelectorAll('#root main h4')].find(x=>gsOwn(x)===title);return h?(h.closest('.panel,.setrow')||h.closest('section')||h):null}
function gsJump(){let title=null;try{title=sessionStorage.getItem('inf.gsjump')}catch(e){}
 /* the page may be drawn again while the mark is on (the data arrives): it stays on the new drawing */
 if(!title){if(GS.mark&&Date.now()<GS.mark.until){const p=gsPanel(GS.mark.title);if(p)p.classList.add('rdhit')}return}
 let n=0;const smooth=!document.documentElement.classList.contains('a-rm');
 const look=()=>{const p=gsPanel(title);
  if(!p){if(++n<20)setTimeout(look,150);else try{sessionStorage.removeItem('inf.gsjump')}catch(e){}return}
  try{sessionStorage.removeItem('inf.gsjump');sessionStorage.removeItem('inf.scrollRet')}catch(e){}
  GS.mark={title,until:Date.now()+2400};p.scrollIntoView({block:'start',behavior:smooth?'smooth':'auto'});p.classList.add('rdhit');
  /* what loads above it a moment later pushes it down: once more, after the page settled */
  setTimeout(()=>{const q=gsPanel(title);if(q&&Math.abs(q.getBoundingClientRect().top)>90)q.scrollIntoView({block:'start',behavior:'auto'})},900);
  setTimeout(()=>{const q=gsPanel(title);if(q)q.classList.remove('rdhit')},2400)};setTimeout(look,120)}
render=(function(prev){return function(){const r=prev.apply(this,arguments);gsJump();return r}})(render);
function gsPeople(){if(!(GS.ix||[]).some(x=>x.id==='page:people'))return [];return (D.users||[]).filter(u=>!u.deleted)}

function gsRow(ic,title,sub,act,tone){return `<button class="nt2item gsrow" onclick="${act}"><span class="nt2ic ${tone||'blue'}">${ms(ic)}</span><span class="nt2tx"><span dir="auto">${esc(title)}</span>${sub?`<small dir="auto">${esc(sub)}</small>`:''}</span></button>`}
function gsResults(noPosts){const q=GS.q.trim(),nq=gsNorm(q);if(q.length<2)return noPosts?'':`<p class="gshint">${ms('travel_explore')}<span>${t('gs.hint')}</span></p>`;
 const ix=gsIndex();
 /* posts: the server's order, and while it answers, the posts that have the words */
 const srv=GS.post[q];let ids=(srv||[]).map(r=>r[0]).filter(id=>postById(id));
 if(srv===undefined)ids=(D.extra||[]).filter(p=>p&&!p.del&&postHit(p,q)).map(p=>p.id);
 const posts=ids.slice(0,6).map(id=>postById(id)).filter(Boolean);
 /* places: what has the words at once, then what the server found by meaning */
 const byWords=ix.filter(x=>gsHas(x.title+' '+x.sub+' '+x.words,nq)).map(x=>x.id);
 const order=[...byWords,...((GS.place[q]||[]).map(r=>r[0]))];const seen=new Set();
 const places=order.filter(id=>!seen.has(id)&&seen.add(id)).map(id=>ix.find(x=>x.id===id)).filter(Boolean);
 const pages=places.filter(x=>x.grp==='pages').slice(0,5),sets=places.filter(x=>x.grp==='set').slice(0,6);
 const people=gsPeople().filter(u=>gsHas([u.shown||u.display,u.username,u.email,u.role,(typeof r38Staff==='function'&&r38Staff(u))?t('r38.role.'+r38Staff(u)):''].join(' '),nq)).slice(0,5);
 let h='';
 if(posts.length&&!noPosts)h+=`<h5 class="nt2day">${t('gs.posts')}</h5>`+posts.map(p=>gsRow(TYPES[p.type]||'article',p.title,t('type.'+p.type),`gsGo('post','${p.id}')`)).join('');
 if(pages.length)h+=`<h5 class="nt2day">${t('gs.pages')}</h5>`+pages.map(x=>gsRow(x.ic,x.title,'',`gsGo('place',${ix.indexOf(x)})`,'green')).join('');
 if(sets.length)h+=`<h5 class="nt2day">${t('gs.set')}</h5>`+sets.map(x=>gsRow(x.ic,x.title,x.sub,`gsGo('place',${ix.indexOf(x)})`,'amber')).join('');
 if(people.length)h+=`<h5 class="nt2day">${t('gs.people')}</h5>`+people.map(u=>gsRow('person',(typeof shownName==='function'&&u.shown?u.shown:u.display),(GS.ix||[]).some(x=>x.id==='page:people')?u.username:(typeof r38Staff==='function'&&r38Staff(u)?t('r38.role.'+r38Staff(u)):(u.role||'')),`gsGo('person','${esc(u.id)}')`)).join('');
 if(!h&&noPosts)return '';
 if(!h){const busy=srv===undefined||GS.place[q]===undefined;h=busy?'':`<div class="nt2empty">${ms('search_off')}<p>${t('gs.none')}</p></div>`}
 return h}
function gsDraw(){const b=$('gsRes');if(b)b.innerHTML=gsResults();gsDropDraw()}
function gsAsk(){const q=GS.q.trim();if(q.length<2)return;clearTimeout(GS.timer);GS.timer=setTimeout(async()=>{
  const jobs=[];
  if(GS.post[q]===undefined&&!gsWide())jobs.push(semGet('/api/sem/search?q='+encodeURIComponent(q)).then(j=>{GS.post[q]=(j&&j.res)||[]}));
  if(GS.place[q]===undefined){const list=gsIndex().map(x=>[x.id,x.words]);
   jobs.push(fetch('/api/sem/places',{method:'POST',credentials:'same-origin',headers:{'content-type':'application/json','x-kohai':'1'},body:JSON.stringify({q,places:list})})
    .then(r=>r.ok?r.json():null).catch(()=>null).then(j=>{GS.place[q]=(j&&j.res)||[]}))}
  await Promise.all(jobs);if(GS.q.trim()===q)gsDraw();gsMiss(q)},300)}
/* the window replaces the field on a narrow screen: a search there that finds no post is
   kept for the editors as the field's was (searchMiss: 3 letters or more, 2.5 s without typing, not on a public network;
   the server checks it again) */
function gsMiss(q){clearTimeout(GS.missT);if(gsWide()||q.length<3||(typeof space==='function'&&space()==='public')||(GS.post[q]||[]).length)return;
 GS.missT=setTimeout(()=>{if(GS.q.trim()!==q||!GS.open)return;if(typeof SRV!=='undefined'&&SRV.api)SRV.api('/api/miss',{method:'POST',body:JSON.stringify({q})}).catch(()=>{})},2500)}
function gsInput(el){GS.q=el.value;gsKeepQ(el.value);gsXShow(el);gsDraw();gsAsk()}
/* an X at the other end of the field clears it, in the popup card and in the top field */
function gsX(id){return `<button type="button" class="gsx" data-for="${id}" aria-label="${t('gs.clear')}" title="${t('gs.clear')}" onclick="gsClear('${id}')" ${(id==='q'?S.q:GS.q)?'':'hidden'}>${ms('close')}</button>`}
function gsXShow(el){const b=el&&el.parentElement&&el.parentElement.querySelector('.gsx');if(b)b.hidden=!el.value}
function gsClear(id){const i=$(id);if(!i)return;i.value='';gsKeepQ('');
 if(id==='q'){if(S.site==='home'&&!S.post&&typeof onSearch==='function')onSearch(i);else{S.q='';render()}}else gsInput(i);  /* clearing does not move to another page */
 const j=$(id);if(j){j.focus();gsXShow(j)}}
function gsGo(kind,id){const q=GS.q.trim();gsClose();GS.dropOff=1;
 if(kind==='post'){if(q.length>=2){try{fetch('/api/sem/picked',{method:'POST',credentials:'same-origin',headers:{'content-type':'application/json','x-kohai':'1'},body:JSON.stringify({q,pid:id})})}catch(e){}}openPost(id);return}
 if(kind==='person'){userModal(id);return}
 const x=(GS.ix||[])[id];if(x)x.go()}
/* A narrow screen: a card that drops down under the top bar, in the middle, as the app's.
   No dimmed page behind it; a tap outside, Esc or the magnifier again closes it. */
function gsClose(){GS.open=0;GS.pop=null;const p=$('gsPop');if(p)p.remove();document.querySelectorAll('.gsbtn').forEach(b=>b.setAttribute('aria-expanded','false'))}
function gsPlace(){const p=$('gsPop'),bar=document.querySelector('header.topbar');if(p&&bar)p.style.top=Math.round(bar.getBoundingClientRect().bottom+6)+'px'}
function openSearch(){if(GS.open){gsClose();return}GS.ix=null;GS.post={};GS.place={};GS.open=1;
 const p=document.createElement('div');p.id='gsPop';p.className='gspop';p.setAttribute('role','dialog');p.setAttribute('aria-label',t('gs.title'));
 p.innerHTML=`<div class="gsfield">${ms('search')}<input id="gsQ" data-nodirty type="search" dir="auto" autocomplete="off" enterkeyhint="search" aria-label="${t('gs.title')}" placeholder="${t('gs.ph')}" value="${esc(GS.q)}" oninput="gsInput(this)" onkeydown="if(event.key==='Enter'&&!event.isComposing){event.preventDefault();const r=document.querySelector('#gsRes .gsrow');if(r)r.click()}">${gsX('gsQ')}</div><div id="gsRes" aria-live="polite">${gsResults()}</div>`;
 /* inside the theme's box, where the look's colors are set (on the body they are not); the page draws that box again
    on every refresh, so the card is put back into the new one (gsKeep) */
 GS.pop=p;(document.querySelector('.th')||document.body).appendChild(p);gsPlace();document.querySelectorAll('.gsbtn').forEach(b=>b.setAttribute('aria-expanded','true'));
 gsAsk();setTimeout(()=>{const i=$('gsQ');if(i){i.focus();i.select()}},40)}
function gsKeep(){if(!GS.open||!GS.pop||document.body.contains(GS.pop))return;const a=GS.pop.querySelector('#gsQ'),sel=a?[a.selectionStart,a.selectionEnd]:null;
 (document.querySelector('.th')||document.body).appendChild(GS.pop);gsPlace();if(a&&sel){try{a.focus({preventScroll:true});a.setSelectionRange(sel[0],sel[1])}catch(e){}}}
document.addEventListener('pointerdown',e=>{if(!GS.open)return;const t2=e.target;if(t2.closest&&(t2.closest('#gsPop')||t2.closest('.gsbtn')))return;gsClose()},true);
document.addEventListener('keydown',e=>{if(e.key==='Escape'&&GS.open)gsClose()});
addEventListener('resize',()=>{if(GS.open){if(gsWide())gsClose();else gsPlace()}});
/* On a computer the top bar already has the search field:
   no magnifier there. While typing in it, the pages, settings and people that match open in a list right under the
   field; the posts are the feed itself under it, as before. On a phone and a narrow window (860 px and less, where the
   field is a row of its own) the magnifier opens the window, and the field's row is hidden;
   it shows again only while something is searched in it, for example a tag
   opened from a post, so it can be cleared. */
function gsWide(){return matchMedia('(min-width:861px)').matches}
function gsDropDraw(){const i=$('q');if(!i||!gsWide())return;const box=i.closest('.search');if(!box)return;let d=box.querySelector('.gsdrop');
 const q=(S.q||'').trim();const html=(q.length>=2&&!GS.dropOff&&document.activeElement===i)?(GS.q=S.q,gsResults(true)):'';
 if(!html){if(d)d.remove();return}
 if(!d){d=document.createElement('div');d.className='gsdrop glass';d.setAttribute('role','listbox');d.addEventListener('mousedown',e=>e.preventDefault());box.appendChild(d)}
 d.innerHTML=html}
document.addEventListener('input',e=>{if(e.target&&e.target.id==='q'){gsXShow(e.target);gsKeepQ(e.target.value)}if(e.target&&e.target.id==='q'&&gsWide()){GS.dropOff=0;GS.q=e.target.value;setTimeout(()=>{gsDropDraw();gsAsk()},0)}},true);
document.addEventListener('focusin',e=>{if(e.target&&e.target.id==='q'&&gsWide()){GS.dropOff=0;gsDropDraw()}});
document.addEventListener('focusout',e=>{if(e.target&&e.target.id==='q')setTimeout(()=>{const d=document.querySelector('.gsdrop');if(d&&document.activeElement!==$('q'))d.remove()},0)});
document.addEventListener('keydown',e=>{if(e.key==='Escape'&&document.querySelector('.gsdrop')){GS.dropOff=1;gsDropDraw()}});
/* Enter in the top field: the first page, setting or person in the list
   under it; with no list, the first post of the results, as the card on a phone. The search is also kept for the
   editors as before (searchMiss, its own listener). */
document.addEventListener('keydown',e=>{if(e.key!=='Enter'||e.isComposing||!e.target||e.target.id!=='q'||!gsWide())return;
 const r=document.querySelector('.gsdrop .gsrow');if(r){e.preventDefault();r.click();return}
 const card=document.querySelector('#root main .feed [onclick*="openPost("]');if(card&&(S.q||'').trim().length>=2){const m=/openPost\('([^']+)'\)/.exec(card.getAttribute('onclick')||'');if(m){e.preventDefault();openPost(m[1])}}});
/* the magnifier right before the bell, in every top bar the page draws (a narrow screen; hidden on a computer by CSS) */
(function(){const prevRender=render;render=function(){prevRender();try{if(!me())return;
 document.querySelectorAll('header.topbar').forEach(tb=>{if(tb.querySelector('.gsbtn'))return;const bell=tb.querySelector('button[onclick="openNotifs()"]');if(!bell)return;
  const b=document.createElement('button');b.type='button';b.className=bell.className+' gsbtn';b.setAttribute('onclick','openSearch()');b.title=t('gs.open');b.setAttribute('aria-label',t('gs.open'));b.innerHTML=ms('search');bell.before(b)});
 document.querySelectorAll('header.topbar').forEach(tb=>{tb.classList.toggle('gsnoq',!(S.q||'').trim());const qi=tb.querySelector('#q');if(qi&&!tb.querySelector('.search .gsx'))qi.insertAdjacentHTML('afterend',gsX('q'))});gsKeep();gsDropDraw()}catch(e){}}})();
(function(){const s=document.createElement('style');s.textContent=`
.gsfield{display:flex;align-items:center;gap:10px;border:1px solid var(--line);border-radius:12px;padding:0 12px;background:var(--card,var(--bg));margin-bottom:6px}
.gsfield .ms{color:var(--muted);font-size:20px}
#gsQ{flex:1;border:0!important;border-radius:0!important;background:transparent!important;box-shadow:none!important;outline:0!important;padding:12px 0!important;margin:0!important;height:auto!important;width:auto!important;font:inherit;color:var(--text);min-width:0}
.gsfield:focus-within{border-color:var(--primary);box-shadow:0 0 0 3px color-mix(in srgb,var(--primary) 18%,transparent)}
.gsfield input::-webkit-search-cancel-button,#q::-webkit-search-cancel-button{-webkit-appearance:none;display:none}
.gsx{flex:none;width:32px;height:32px;border-radius:50%;display:grid;place-items:center;border:0;background:transparent;color:var(--muted);cursor:pointer;padding:0;margin-inline-start:4px}
.gsx[hidden]{display:none!important}
.gsx:hover,.gsx:focus-visible{background:color-mix(in srgb,var(--primary) 10%,transparent);color:var(--text)}
.gsx .ms{font-size:20px}
.topbar .search{display:flex;align-items:center}
.topbar .search #q{flex:1;min-width:0}
.gsbtn{display:none!important}
@media(max-width:860px){.gsbtn{display:grid!important}.topbar.gsnoq .search{display:none!important}}
.topbar .search{position:relative}
.gsdrop{position:absolute;top:calc(100% + 6px);inset-inline:0;z-index:40;background:var(--bg);border:1px solid var(--line);border-radius:14px;padding:6px 10px 8px;
 box-shadow:0 12px 32px rgba(10,20,40,.16);color:var(--text);font-size:14px;max-height:min(60vh,520px);overflow:auto;text-align:start}
.gsdrop .nt2day:first-child{margin-top:4px}
.gspop{position:fixed;left:50%;transform:translateX(-50%);width:min(440px,calc(100vw - 16px));z-index:60;background:var(--bg);color:var(--text);
 border:1px solid var(--line);border-radius:var(--r,16px);box-shadow:0 12px 32px rgba(10,20,40,.18);padding:12px;max-height:min(70vh,560px);overflow:auto;overscroll-behavior:contain}
html:not(.a-rm) .gspop{animation:gsDrop .18s cubic-bezier(.23,1,.32,1)}
@keyframes gsDrop{from{opacity:0;transform:translate(-50%,-6px)}to{opacity:1;transform:translate(-50%,0)}}
.gshint{display:flex;gap:10px;align-items:center;color:var(--muted);font-size:14px;margin:14px 4px}
.gshint .ms{font-size:22px;opacity:.7}
#gsRes .nt2day:first-child{margin-top:8px}
.gsrow .nt2tx small{display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}
`;document.head.appendChild(s)})();
