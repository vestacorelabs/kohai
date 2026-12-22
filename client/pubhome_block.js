/* ================= Home, profile and People of a public network =================
   A public network is people from different places, not units of one employer. Its three pages follow that:
   1. Home: the heading is the field, what waits for help comes first, and the posts are one stream with the writer in
      front of each post (not the organization's grid of cards). The fields are listed once: in the side column where
      there is one, as a strip where there is not.
   2. Profile: one column. "What people see about you" holds the details and the preview together, then my posts with
      the counts in one line, then the account. The "Member" line every account has is not shown.
   3. People: the few who manage on top, then the members, found by name or by field. No column that says
      "Member, the whole network" on every row. */
if((window.__SRV||{}).kind==='public'){
 Object.assign(I18N.he,{'r32.staff':'מנהלים ועורכים','r32.members':'חברים','r32.find':'חיפוש לפי שם, חברה או תפקיד',
  'r32.none':'אין חשבון שמתאים לחיפוש.','r32.acct':'החשבון','r32.helpN':'{n} מחכים לעזרה','r32.count':'פרסומים: {a}, תשובות: {b}, תגובות: {c}, שמורים: {d}','r32.allF':'כל התחומים',
  'r32.fieldL':'תחום','r32.noPosts':'עוד לא כתב'});
 Object.assign(I18N.en,{'r32.staff':'Admins and editors','r32.members':'Members','r32.find':'Search by name, company or job title',
  'r32.none':'No account matches the search.','r32.acct':'Account','r32.helpN':'{n} waiting for help','r32.count':'Posts: {a}, answers: {b}, comments: {c}, saved: {d}','r32.allF':'All fields',
  'r32.fieldL':'Field','r32.noPosts':'No posts yet'});
 const r32q=s=>esc(s).replace(/'/g,'&#39;');
 const r32cnt=n=>n===0?t('pab.n0'):n===1?t('pab.n1'):t('pab.n',{n});
 const r32open=p=>(p.type==='question'&&!acceptedId(p))||(p.type==='issue'&&!p.fixed);

 /* ---------- home ---------- */
 const r32Row=p=>{const anon=!!p.anon;const s=shownName(p.by,anon);
  const av=`<button type="button" class="r32who" aria-label="${esc(s)}" onclick="event.stopPropagation();profileModal('${r32q(p.by)}',${anon?1:0},1)">${anon||s===t('pv.anonName')?`<span class="ava r32anon" aria-hidden="true">${ms('person')}</span>`:avaOf(s,38)}</button>`;
  return card(p).replace(/^(\s*<article class="post[^>]*>)/,'$1'+av)};
 publicHome=function(){const q=norm(S.q.trim());if(S.field!=='all'&&!FIELDS[S.field])S.field='all';
  const inField=pubPosts().filter(p=>O('types')[p.type]!==0).filter(p=>S.field==='all'||p.field===S.field);
  const list=inField.filter(tagOk).filter(p=>(S.chip==='all'||p.type===S.chip)&&postHit(p,q));
  const F=S.field!=='all'?FIELDS[S.field]:null;const org=(D.org&&D.org.name)||{};const net=org[S.L]||org.he||org.en||'';
  const open=(S.chip==='all'&&!q&&!S.tag)?sortPosts(inField.filter(r32open)).slice(0,8):[];
  const head=`<div class="pagehead r32head"><div><h1>${F?ms(F.i,1):''}<span dir="auto">${F?esc(nm(F)):(net&&net!=='Kohai'?esc(net):t('pub.title'))}</span></h1><span class="muted small num">${F?r32cnt(inField.length):t('pub.sub')}</span></div></div>`;
  const fields=`<div class="fields r32fields">${[['all','apps'],...Object.entries(FIELDS).map(([k,f])=>[k,f.i])].map(([k,i])=>`<button class="fieldbtn f-${k} ${S.field===k?'on':''}" onclick="S.field='${k}';render()">${ms(i,S.field===k)}<span>${k==='all'?t('r32.allF'):nm(FIELDS[k])}</span></button>`).join('')}</div>`;
  const help=open.length?`<section class="r32help" aria-labelledby="r32hT"><h2 id="r32hT">${ms('help')}<span class="num">${t('r32.helpN',{n:open.length})}</span></h2>
   <div class="r32hl">${open.map(p=>{const n=p.type==='question'?answersOf(p).length:-1;return `<button type="button" onclick="openPost('${p.id}')">${ms(TYPES[p.type],1)}<span><b dir="auto">${esc(p.title)}</b><small><bdi>${esc(shownName(p.by,p.anon))}</bdi><span class="num">${n<0?t('p.open'):n?t('p.answers',{n}):t('p.waiting')}</span></small></span></button>`}).join('')}</div></section>`:'';
  const stream=list.length?`<div class="feed r32stream panel glass">${sortPosts(list).map(r32Row).join('')}</div>`:feed(list,S.q.trim());
  return head+fields+help+feedBar()+stream};
 /* what waits for help is in the page now, at every size; the side rail keeps the people */
 publicRail=(function(prev){return function(){const h=prev.apply(this,arguments);const tp=document.createElement('template');tp.innerHTML=h;
  [...tp.content.querySelectorAll('.panel')].forEach(p=>{const m=p.querySelector('h4 .ms');if(m&&m.textContent==='help')p.remove()});return tp.innerHTML}})(publicRail);

 /* ---------- people ---------- */
 window.r32PF=function(){const box=document.querySelector('#root .r32ppl');if(!box)return;const q=norm((($('r32pq')||{}).value||'').trim());S.r32q=q;const f=S.r32f||'all';let any=0;
  box.querySelectorAll('.r32grp').forEach(g=>{let n=0;g.querySelectorAll('.r32p').forEach(r=>{const ok=(!q||r.dataset.s.includes(q))&&(f==='all'||r.dataset.f===f);r.hidden=!ok;if(ok)n++});g.hidden=!n;any+=n;const c=g.querySelector('h3 .num');if(c)c.textContent=n});
  const e=box.querySelector('.r32pnone');if(e)e.hidden=!!any;box.querySelectorAll('.r32pf button').forEach(b=>{const on=b.dataset.f===f;b.classList.toggle('on',on);b.setAttribute('aria-pressed',on?'true':'false')})};
 sitePeople=(function(prev){return function(){const tp=document.createElement('template');tp.innerHTML=prev.apply(this,arguments);
  try{const tab=tp.content.querySelector('table.ptab');const old=tab&&tab.closest('.panel');if(!old)return tp.innerHTML;
   const r32n=u=>'shown' in u?(u.shown||t('pv.anonName')):u.display;
   /* someone who shows no name is not listed for members: a row that says "a member" with a job title points at a person */
   const list=D.users.filter(canSeeUser).filter(u=>!('shown' in u)||u.shown);const posts=(typeof allPosts==='function'?allPosts():[]).filter(p=>!p.del);
   const extra=u=>D.assign.filter(a=>a.user===u.id&&a.role!=='member');
   const row=u=>{const ex=extra(u);const F=FIELDS[u.field];const n=posts.filter(p=>p.by===u.display||p.byId===u.id).length;
    const st=u.blocked?`<span class="pill warn">${t('users.blocked')}</span>`:u.mustChange?`<span class="pill warn">${t('users.pending')}</span>`:'';
    return `<li class="r32p" data-f="${esc(u.field||'')}" data-s="${esc(norm([r32n(u),u.role,u.company,u.email].filter(Boolean).join(' ')))}">${avaOf(u.display,38)}
     <div class="r32pn"><b dir="auto">${esc(u.display)}</b>${ex.map(a=>`<span class="pill r32role">${esc(nm(roleById(a.role).name))}</span>`).join('')}${st}<small dir="auto">${esc([u.role,u.company].filter(Boolean).join(', '))}</small></div>
     <div class="r32pm">${F?`<span class="r32pfld">${ms(F.i)}<span>${esc(nm(F))}</span></span>`:''}<span class="num muted">${n?r32cnt(n):t('r32.noPosts')}</span></div>
     ${canEditUser(u)?`<button class="btn sm ghost" onclick="userModal('${u.id}')" aria-label="${t('common.edit')}: ${esc(u.display)}">${ms('edit')}<span>${t('common.edit')}</span></button>`:'<span></span>'}</li>`};
   const staff=list.filter(u=>extra(u).length),members=list.filter(u=>!extra(u).length);
   const used=Object.entries(FIELDS).filter(([k])=>list.some(u=>u.field===k));if(S.r32f&&S.r32f!=='all'&&!used.some(([k])=>k===S.r32f))S.r32f='all';
   const grp=(k,l)=>l.length?`<section class="r32grp"><h3>${t(k)} <span class="num">${l.length}</span></h3><ul>${l.map(row).join('')}</ul></section>`:'';
   const box=document.createElement('div');box.className='panel glass r32ppl';
   box.innerHTML=`<div class="r32pbar"><label class="r32pq">${ms('search')}<span class="sr14">${t('r32.find')}</span><input id="r32pq" type="search" dir="auto" placeholder="${t('r32.find')}" value="${esc(S.r32q||'')}" oninput="r32PF()"></label>
    ${used.length>1?`<div class="r32pf" role="group" aria-label="${t('r32.fieldL')}">${[['all',{i:'apps'}],...used].map(([k,f])=>`<button type="button" data-f="${esc(k)}" onclick="S.r32f='${esc(k)}';r32PF()">${ms(f.i||'category')}<span>${k==='all'?t('r32.allF'):esc(nm(f))}</span></button>`).join('')}</div>`:''}</div>
    ${grp('r32.staff',staff)}${grp('r32.members',members)}<p class="muted r32pnone" hidden>${t('r32.none')}</p>`;
   old.replaceWith(box)}catch(e){console.error(e)}
  return tp.innerHTML}})(sitePeople);

 /* ---------- profile: one column, three parts ---------- */
 function r32Me(){if(S.site!=='me'||(S.metab&&S.metab!=='profile'))return;const g=document.querySelector('#root main .setgrid');if(!g)return;g.classList.add('r32me');
  const acc=[...g.querySelectorAll(':scope>section.setsec')].find(s=>s.querySelector(':scope>.grid2')&&s.querySelector('[onclick="saveMe()"]'));
  const pv=[...g.querySelectorAll(':scope>section')].find(s=>s.querySelector('.pvcard'));
  if(acc&&!acc.dataset.r32){acc.dataset.r32='see';acc.classList.add('r32see');
   /* my posts leave the account box and become a part of their own */
   const hs=[...acc.querySelectorAll(':scope>h4')];const mineH=hs[1];
   if(mineH){const sec=document.createElement('section');sec.className='panel glass setsec r32mine';let n=mineH;const mv=[];while(n){mv.push(n);n=n.nextElementSibling}mv.forEach(x=>sec.appendChild(x));acc.after(sec)}
   if(hs[0]){const m=hs[0].querySelector('.ms');hs[0].textContent='';if(m){m.textContent='visibility';hs[0].appendChild(m)}hs[0].appendChild(document.createTextNode(t('pv.title')))}
   /* the lines of what the account may do go to the account part; "Member" is what every account is */
   const mem=((D.roles||[]).find(r=>r.id==='member')||{}).name||{};const mn=mem[S.L]||mem.he;
   const roles=[...acc.querySelectorAll(':scope>.roleline')];roles.forEach(r=>{const b=r.querySelector('b');if(b&&mn&&b.textContent===mn)r.remove();else{const s=r.querySelector('b+span');if(s)s.remove();r.classList.add('r32rl')}});
   acc._r32roles=roles.filter(r=>r.isConnected);acc._r32roles.forEach(r=>r.remove());
   const form=document.createElement('div');form.className='r32form';[...acc.children].forEach(c=>{if(c.tagName!=='H4')form.appendChild(c)});acc.appendChild(form)}
  if(acc&&pv&&pv.parentElement===g){const c=pv.querySelector('.pvcard');if(c){const w=document.createElement('div');w.className='r32prev';const l=document.createElement('span');l.className='muted small';l.textContent=t('pv.preview');w.appendChild(l);w.appendChild(c);acc.appendChild(w)}pv.remove()}
  /* the account: email, what it may do, the link to an organization */
  const done=g.querySelector(':scope>.pfdone');const link=g.querySelector(':scope>.linkedacc');
  if(done){const secs=[...done.querySelectorAll(':scope>section')];const det=secs[0],act=secs[1];
   if(det&&!det.dataset.r32){det.dataset.r32='1';det.classList.add('r32acct');const h=det.querySelector('h4');if(h){const m=h.querySelector('.ms');h.textContent='';if(m){m.textContent='manage_accounts';h.appendChild(m)}h.appendChild(document.createTextNode(t('r32.acct')))}
    if(acc&&acc._r32roles)acc._r32roles.forEach(r=>det.appendChild(r))}
   if(det&&link&&link.parentElement===g){const p=[...link.children].filter(c=>c.tagName!=='H4');const h=link.querySelector('h4');const d=document.createElement('div');d.className='r32link';if(h){const b=document.createElement('b');b.textContent=[...h.childNodes].filter(n=>n.nodeType===3).map(n=>n.textContent).join('').trim();d.appendChild(b)}p.forEach(c=>d.appendChild(c));det.appendChild(d);link.remove()}
   /* the four boxes of numbers become one line over my posts */
   const mine=g.querySelector(':scope>.r32mine');
   if(act&&mine&&!mine.querySelector('.r32cnt')){const v=[...act.querySelectorAll('.pfstats b,.pfstats strong,.pfstats .num')].map(x=>x.textContent.trim());
    if(v.length>=4){const p=document.createElement('p');p.className='r32cnt muted small num';p.textContent=t('r32.count',{a:Math.max(+v[0]||0,mine.querySelectorAll(':scope>.line').length),b:v[1],c:v[2],d:v[3]});const h=mine.querySelector('h4');if(h)h.after(p);
     const note=act.querySelector('p.small.muted');if(note&&!mine.querySelector('.line')){note.classList.add('r32note');mine.appendChild(note)}act.remove()}}}}
 window.r31Pub=(function(prev){return function(){const r=prev.apply(this,arguments);try{r32Me();
   const sd=document.querySelector('#root aside.side');document.body.classList.toggle('r32side',!!(sd&&getComputedStyle(sd).display!=='none'&&sd.offsetWidth>60));
   if(S.site==='people'&&(S.r32q||(S.r32f&&S.r32f!=='all'))&&!r32Me.f){r32Me.f=1;try{r32PF()}finally{r32Me.f=0}}}catch(e){console.error(e)}return r}})(window.r31Pub);

 const s=document.createElement('style');s.textContent=`
/* public home */
.r32head h1{display:flex;align-items:center;gap:8px}
.r32head h1 .ms{color:var(--primary);font-size:26px}
body.r32side .r32fields{display:none}
.r32fields{flex-wrap:nowrap!important;overflow-x:auto;scrollbar-width:none;padding-bottom:2px}
.r32fields::-webkit-scrollbar{display:none}
.r32fields .fieldbtn{flex:none}
.r32help{margin:0 0 14px;padding:12px 14px 14px;border-radius:var(--r,16px);background:var(--soft);border:1px solid var(--line)}
.r32help h2{display:flex;align-items:center;gap:7px;font-size:14px;font-weight:600;margin:0 0 10px;color:var(--text)}
.r32help h2 .ms{font-size:19px;color:var(--primary)}
.r32hl{display:grid;grid-auto-flow:column;grid-auto-columns:minmax(230px,1fr);gap:8px;overflow-x:auto;scrollbar-width:thin;scroll-snap-type:x proximity;padding-bottom:2px}
.r32hl button{display:flex;align-items:flex-start;gap:9px;text-align:start;padding:10px 12px;border-radius:12px;border:1px solid var(--line);background:var(--field,var(--bg));color:var(--text);min-height:58px;scroll-snap-align:start;transition:border-color .16s}
.r32hl button:hover{border-color:var(--primary)}
.r32hl button>.ms{font-size:19px;color:var(--primary);margin-top:1px}
.r32hl button>span{display:flex;flex-direction:column;gap:2px;min-width:0}
.r32hl b{font-weight:600;font-size:14px;line-height:1.35;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}
.r32hl small{font-size:12px;color:var(--muted);display:flex;flex-wrap:wrap;gap:0 10px}
.r32home-x .viewsw{display:none}
.feed.r32stream{display:block!important;padding:2px 16px!important;columns:auto!important}
#root .feed.r32stream article.post{display:grid!important;grid-template-columns:38px minmax(0,1fr) auto;gap:2px 12px;align-items:start;background:none!important;border:0!important;border-bottom:1px solid var(--line)!important;border-radius:0!important;box-shadow:none!important;padding:14px 0!important;margin:0!important;backdrop-filter:none!important;transform:none!important;break-inside:avoid}
#root .feed.r32stream article.post:last-child{border-bottom:0!important}
.r32stream article.post::before,.r32stream article.post::after{display:none!important}
.r32stream .r32who{grid-column:1;grid-row:1;padding:0;border:0;background:none;border-radius:50%;line-height:0;margin-top:2px}
.r32stream .r32who .ava{width:38px;height:38px;font-size:15px}
.r32stream .r32anon{display:inline-flex;align-items:center;justify-content:center;background:var(--soft);color:var(--muted)}
.r32stream .r32anon .ms{font-size:20px}
.r32stream .pb{grid-column:2;grid-row:1;min-width:0}
.r32stream .vote{grid-column:3;grid-row:1;align-self:start;margin:0!important;position:static!important}
.r32stream .fileico{display:none}
.r32stream .prow{grid-column:2/4;display:contents}
.r32stream .pic{grid-column:2/4;grid-row:2}
.r32stream .meta{display:flex;flex-wrap:wrap;align-items:baseline;gap:1px 8px}
.r32stream .meta>.type{order:9}
.r32stream .meta>span[dir]{direction:inherit;unicode-bidi:isolate;display:inline-flex;flex-wrap:wrap;gap:1px 8px;align-items:baseline}
.r32stream .meta>span[dir]>bdi:first-child{font-weight:600;color:var(--text);font-size:14px}
.r32stream h3{margin-top:3px}
body.r32side .viewsw,.r32fields~.feedbar .viewsw{display:none!important}
@media(max-width:600px){.feed.r32stream{padding:0 12px!important}.r32stream article.post{grid-template-columns:34px minmax(0,1fr);gap:2px 10px}.r32stream .r32who .ava{width:34px;height:34px;font-size:14px}
 .r32stream .vote{grid-column:2;grid-row:2;justify-self:start;margin-top:8px!important}.r32stream .pic{grid-column:1/3;grid-row:3}
 .r32hl{grid-auto-columns:82%}.r32help{padding:10px 12px 12px}}
/* public people */
.r32ppl{padding:14px 16px!important}
.r32pbar{display:flex;flex-wrap:wrap;gap:10px;align-items:center;margin-bottom:6px}
.r32ppl label.r32pq{flex:1 1 260px;display:flex!important;flex-direction:row;align-items:center;gap:8px;padding:0 12px;border:1px solid var(--line);border-radius:var(--rsearch,12px);background:var(--field,var(--bg));min-height:44px;margin:0}
.r32pq .ms{color:var(--muted);font-size:20px}
#root .r32ppl .r32pq input{flex:1 1 0;width:auto!important;border:0!important;background:none!important;box-shadow:none!important;outline:0!important;padding:0!important;margin:0!important;min-width:0;min-height:0!important;height:42px;font:inherit;color:var(--text);border-radius:0!important}
.r32pq:focus-within{border-color:var(--primary);box-shadow:0 0 0 3px color-mix(in srgb,var(--primary) 18%,transparent)}
.r32pf{display:flex;gap:6px;overflow-x:auto;scrollbar-width:none;max-width:100%}
.r32pf::-webkit-scrollbar{display:none}
.r32pf button{flex:none;display:inline-flex;align-items:center;gap:6px;padding:0 12px;min-height:36px;border-radius:999px;border:1px solid var(--line);background:var(--soft);color:var(--text);font-size:13px}
.r32pf button .ms{font-size:17px;color:var(--primary)}
.r32pf button.on{background:var(--primary);border-color:var(--primary);color:var(--on-primary,#fff)}
.r32pf button.on .ms{color:inherit}
.r32grp h3{font-size:13px;font-weight:600;color:var(--muted);margin:16px 0 2px;display:flex;gap:6px;align-items:baseline}
.r32grp ul{list-style:none;margin:0;padding:0}
.r32p{display:grid;grid-template-columns:38px minmax(0,1.3fr) minmax(0,1fr) auto;gap:12px;align-items:center;padding:10px 0;border-top:1px solid var(--line)}
.r32grp ul>.r32p:first-child{border-top:0}
.r32p[hidden]{display:none}
.r32p>.ava{width:38px;height:38px;font-size:15px}
.r32pn{display:flex;flex-wrap:wrap;align-items:center;gap:3px 8px;min-width:0}
.r32pn b{font-weight:600}
.r32pn small{flex-basis:100%;color:var(--muted);font-size:12.5px}
.r32pn small:empty{display:none}
.r32role{background:color-mix(in srgb,var(--primary) 12%,transparent)!important;color:var(--primary)!important}
.r32pm{display:flex;flex-direction:column;gap:2px;font-size:13px;min-width:0}
.r32pfld{display:inline-flex;align-items:center;gap:5px}
.r32pfld .ms{font-size:17px;color:var(--primary)}
.r32pnone{padding:22px 0 10px;text-align:center}
@media(max-width:700px){.r32ppl{padding:12px!important}.r32p{grid-template-columns:34px minmax(0,1fr) auto;gap:4px 10px}.r32p>.ava{width:34px;height:34px;font-size:14px;grid-row:1/3;align-self:start;margin-top:2px}
 .r32pm{grid-column:2;grid-row:2;flex-direction:row;flex-wrap:wrap;gap:2px 12px;font-size:12.5px}.r32p>.btn{grid-column:3;grid-row:1/3;min-width:44px;min-height:44px;padding:0 10px}.r32p>.btn>span:not(.ms){display:none}}
/* public profile */
.setgrid.r32me{display:flex!important;flex-direction:column;align-items:stretch!important;gap:14px;max-width:820px;margin-inline:auto;columns:auto!important}
#root .setgrid.r32me>*{width:auto!important;margin:0!important;max-width:none!important;align-self:stretch!important;flex:none}
.r32me>.r32see{order:1}.r32me>.r32mine{order:2}.r32me>.pfdone{order:3;display:block!important}.r32me>*{order:4}
.r32see{display:grid!important;grid-template-columns:minmax(0,1fr) minmax(0,1fr);gap:4px 22px;align-items:start}
.r32see>h4{grid-column:1/-1}
.r32form .grid2{margin-top:0}
.r32prev{display:flex;flex-direction:column;gap:8px;min-width:0}
.r32prev .pvcard{margin:0}
.r32cnt{margin:0 0 6px}
.r32mine .r32note{margin:8px 0 0}
.r32acct .r32rl{border-top:1px solid var(--line);border-bottom:0;margin-top:10px;padding:12px 0 0}
.r32link{border-top:1px solid var(--line);margin-top:12px;padding-top:12px;display:flex;flex-direction:column;gap:4px}
.r32link b{font-weight:600;font-size:14px}
.r32link p{margin:0}
@media(max-width:760px){.r32see{grid-template-columns:minmax(0,1fr)}.r32prev{margin-top:12px}}
@media(prefers-reduced-motion:reduce){.r32hl button{transition:none}}`;document.head.appendChild(s);
}

/* ---------- both kinds: under the last card there is room for the bar and the floating "new post" button, once.
   On a tablet the body already keeps 76px for the bar and the layout added its 86px on top: 127px of nothing. ---------- */
r31Lines=(function(prev){return function(){const pb=parseFloat(getComputedStyle(document.body).paddingBottom)||0;const v=Math.max(20,86-pb)+'px';
 if(r31Lines.v!==v){r31Lines.v=v;document.documentElement.style.setProperty('--r32lp',v)}return prev.apply(this,arguments)}})(r31Lines);
(function(){const s=document.createElement('style');s.textContent='@media(max-width:860px){body .layout{padding-bottom:var(--r32lp,86px)!important}}';document.head.appendChild(s)})();

/* ---------- both kinds: three settings sections waited for the server on the first opening (certificate, restore list,
   security events). Opened by its address (as the app does) the server sends the three with the page (__SRV.adm). Opened from another
   page, what an administrator's page asked for while idle is kept for the tab (sessionStorage, dropped at sign-out); the sections still
   ask the server again when they open, so what is shown is replaced by what is true now. ---------- */
(function(){const K='kohai-adm-warm';let back=0,done=0;
 const keep=()=>{try{if(!S.me||!can('admin'))return;if(!TLSI&&RS.items==null&&SEC.items==null)return;sessionStorage.setItem(K,JSON.stringify({me:S.me,tls:TLSI,rs:RS.items,sec:SEC.items}))}catch(e){}};
 const restore=()=>{if(back)return;back=1;try{const A=(window.__SRV||{}).adm;if(A){if(A.tls&&!TLSI)TLSI=A.tls;if(Array.isArray(A.rs)&&RS.items==null)RS.items=A.rs;if(Array.isArray(A.sec)&&SEC.items==null)SEC.items=A.sec}}catch(e){}try{const x=JSON.parse(sessionStorage.getItem(K)||'null');if(!x||x.me!==S.me||!me()||!can('admin')){sessionStorage.removeItem(K);return}
   if(x.tls&&!TLSI)TLSI=x.tls;if(Array.isArray(x.rs)&&RS.items==null)RS.items=x.rs;if(Array.isArray(x.sec)&&SEC.items==null)SEC.items=x.sec}catch(e){}};
 const warm=()=>{if(done)return;try{if(typeof me!=='function'||!me()||!can('admin'))return;done=1;
   const idle=window.requestIdleCallback||(f=>setTimeout(f,1200));
   idle(()=>{try{if(!TLSI)tlsLoad()}catch(e){}try{if(RS.items==null)rsLoad()}catch(e){}try{if(SEC.items==null)secLoad()}catch(e){}setTimeout(keep,2500)},{timeout:4000})}catch(e){}};
 render=(function(prev){return function(){restore();const r=prev.apply(this,arguments);warm();return r}})(render);
 addEventListener('pagehide',keep);
 if(typeof logout==='function')logout=(function(prev){return function(){try{sessionStorage.removeItem(K)}catch(e){}return prev.apply(this,arguments)}})(logout);
 restore();warm()})();
