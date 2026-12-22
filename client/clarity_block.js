/* ================= clarity: who reads a post, empty screens, the profile =================
   Works with and without the server. */
Object.assign(I18N.he,{
 'vis2.label':'מי יוכל לקרוא את זה','vis2.only':'רק {u}','vis2.all':'כל {org}','vis2.n':'{n} אנשים','vis2.n1':'אדם אחד','vis2.sub':'{n}, כולל היחידות שמתחת',
 'vis2.why':'"רק {u}" מתאים למה שרלוונטי רק לכם: ציוד שיש רק אצלכם, נוהל פנימי, כתובות של אתר מסוים.',
 'vis2.single':'כל מי שב-{org} יוכל לקרוא את זה ({n}).',
 'st.title':'מתחילים לעבוד עם {org}','st.lead':'כמה דברים שכדאי לסדר לפני שמזמינים את הצוות. כל אחד לוקח כמה דקות.',
 'st.units':'לבנות את היחידות','st.unitsS':'צוותים ומחלקות. לפיהן קובעים מי רואה מה ומי מנהל את מי.',
 'st.people':'להוסיף אנשים','st.peopleS':'כל אחד מקבל מייל עם סיסמה זמנית.',
 'st.mail':'לחבר שרת מייל','st.mailS':'בלי שרת מייל, הסיסמאות וההתראות לא יוצאות החוצה.',
 'st.post':'לכתוב את המדריך הראשון','st.postS':'משהו שנשאלים עליו הרבה. ככה רואים איך מדריך נראה.',
 'st.path':'לבנות מסלול חפיפה','st.pathS':'מה עובד חדש קורא ועושה ביום הראשון, בשבוע הראשון ובחודש הראשון.',
 'st.done':'בוצע','st.go':'לעשות את זה',
 'em.title':'עוד אין כאן פרסומים','em.lead':'מה שכתבת פעם אחת חוסך את השיחה הבאה. אפשר להתחיל מאחד מאלה:',
 'em.guide':'מדריך','em.guideS':'שלבים למשהו שעושים הרבה, כמו חיבור מדפסת.',
 'em.issue':'תקלה שפתרת','em.issueS':'מה היה, מה ניסית ומה עבד בסוף.',
 'em.question':'שאלה','em.questionS':'משהו שנתקעת עליו. מי שיודע יענה.',
 'pf.details':'הפרטים שלי','pf.user':'שם משתמש','pf.mail':'מייל','pf.unit':'יחידה','pf.region':'אזור','pf.phone':'טלפון','pf.none':'לא הוגדר',
 'pf.change':'מייל ויחידה משנה מנהל. לשאלות: {who}.','pf.activity':'הפעילות שלי','pf.posts':'פרסומים','pf.answers':'תשובות','pf.comments':'תגובות','pf.saved':'שמורים',
 'pf.helped':'הפרסומים שלך חסכו {n} שיחות.','pf.helped0':'כשמישהו מסמן שפרסום שלך פתר לו את הבעיה, זה יופיע כאן.',
 'home.sub':'{n} פרסומים','home.sub1':'פרסום אחד','soonShort':'','pf.noPosts':'עוד לא פרסמת כלום.'});
Object.assign(I18N.en,{
 'vis2.label':'Who can read this','vis2.only':'Only {u}','vis2.all':'All of {org}','vis2.n':'{n} people','vis2.n1':'1 person','vis2.sub':'{n}, including the units under it',
 'vis2.why':'"Only {u}" fits things that matter only to you: equipment only you have, an internal procedure, addresses of one site.',
 'vis2.single':'Everyone in {org} can read this ({n}).',
 'st.title':'Getting {org} started','st.lead':'A few things to set up before you invite the team. Each takes a few minutes.',
 'st.units':'Set up the units','st.unitsS':'Teams and departments. They decide who sees what and who manages whom.',
 'st.people':'Add people','st.peopleS':'Each one gets an email with a temporary password.',
 'st.mail':'Connect a mail server','st.mailS':'Without one, passwords and notifications do not go out.',
 'st.post':'Write the first guide','st.postS':'Something people ask about a lot. It shows everyone what a guide looks like.',
 'st.path':'Build an onboarding path','st.pathS':'What a new hire reads and does on day 1, in week 1 and in month 1.',
 'st.done':'Done','st.go':'Do it',
 'em.title':'No posts yet','em.lead':'Write it once and save the next phone call. Start with one of these:',
 'em.guide':'A guide','em.guideS':'Steps for something done often, like adding a printer.',
 'em.issue':'A fault you fixed','em.issueS':'What happened, what you tried and what worked.',
 'em.question':'A question','em.questionS':'Something you are stuck on. Someone who knows will answer.',
 'pf.details':'My details','pf.user':'User name','pf.mail':'Email','pf.unit':'Unit','pf.region':'Region','pf.phone':'Phone','pf.none':'Not set',
 'pf.change':'A manager changes email and unit. Questions: {who}.','pf.activity':'My activity','pf.posts':'Posts','pf.answers':'Answers','pf.comments':'Comments','pf.saved':'Saved',
 'pf.helped':'Your posts saved {n} calls.','pf.helped0':'When someone marks that your post solved their problem, it shows here.',
 'home.sub':'{n} posts','home.sub1':'1 post','soonShort':'','pf.noPosts':'You have not posted yet.'});

/* ---- who can read a post: real names and numbers, and no choice when there is nothing to choose ---- */
function visNum(n){return n===1?t('vis2.n1'):t('vis2.n',{n})}
function visFix(){const u=me();if(!u||typeof audFor!=='function')return;
 const btns=[...document.querySelectorAll('button.scope')].filter(b=>/NP\.vis='(unit|org)'/.test(b.getAttribute('onclick')||''));if(!btns.length)return;
 const unit=unitById(u.units[0]);const org=nm(D.org.name);const au=audFor('unit').length,ao=audFor('org').length;
 const hasSub=unit&&(D.units||[]).some(x=>x.parent===unit.id);const sec=btns[0].parentElement;const lab=sec.querySelector('label');
 if(lab)lab.textContent=t('vis2.label');
 if(!unit||au>=ao){/* everyone in the unit is everyone in the organization: nothing to choose */
  if(NP.vis==='unit')NP.vis='org';btns.forEach(b=>b.remove());sec.querySelectorAll('.aud,details.audlist').forEach(x=>x.remove());
  if(!sec.querySelector('.visone')){const p=document.createElement('p');p.className='visone small';p.innerHTML=`${ms('corporate_fare')}<span>${t('vis2.single',{org:esc(org),n:visNum(ao)})}</span>`;(lab||sec.firstChild).after(p)}return}
 btns.forEach(b=>{const k=(b.getAttribute('onclick').match(/NP\.vis='(\w+)'/)||[])[1];const aud=b.querySelector('.aud');const keep=aud?aud.outerHTML:'';
  const title=k==='unit'?t('vis2.only',{u:esc(nm(unit.name))}):t('vis2.all',{org:esc(org)});
  const sub=k==='unit'?(hasSub?t('vis2.sub',{n:visNum(au)}):visNum(au)):visNum(ao);
  b.innerHTML=`${ms(k==='unit'?'groups':'corporate_fare')}<div>${title}<small>${sub}</small></div>`});
 if(!sec.querySelector('.viswhy')){const p=document.createElement('p');p.className='viswhy small muted';p.textContent=t('vis2.why',{u:nm(unit.name)});btns[btns.length-1].after(p)}}

/* ---- an empty home: what to do first ---- */
function startRows(){const ok={units:(D.units||[]).length>1,people:(D.users||[]).filter(x=>!x.del).length>1,mail:!!(O('smtpHost')||O('smtpSec')==='graph'),
  post:allPosts().some(p=>!p.public),path:(D.path||[]).length>0};
 return [['units','account_tree','structure'],['people','group_add','people'],['mail','outgoing_mail','settings'],['post','edit_note','new'],['path','route','path']]
  .map(([k,i,dest])=>`<div class="strow ${ok[k]?'done':''}"><span class="stic">${ms(ok[k]?'check_circle':i,ok[k])}</span><div><b>${t('st.'+k)}</b><small>${t('st.'+k+'S')}</small></div>${ok[k]?`<span class="stdone">${t('st.done')}</span>`:`<button class="btn sm" onclick="go('${dest}')">${t('st.go')}</button>`}</div>`).join('')}
function emptyHome(){const admin=can('admin');const org=esc(nm(D.org.name));
 const kinds=[['guide','menu_book'],['issue','build'],['question','help']].filter(([k])=>O('types')[k]!==0);
 return (admin?`<section class="panel glass starter"><h4>${ms('flag')}${t('st.title',{org})}</h4><p class="small muted">${t('st.lead')}</p>${startRows()}</section>`:'')+
  `<section class="panel glass starter"><h4>${ms('edit_note')}${t('em.title')}</h4><p class="small muted">${t('em.lead')}</p><div class="emgrid">${kinds.map(([k,i])=>`<button class="emk" onclick="NP.type='${k}';NP.touched=0;go('new')">${ms(i)}<b>${t('em.'+k)}</b><small>${t('em.'+k+'S')}</small></button>`).join('')}</div></section>`}
feed=(function(prev){return function(list,q){if(!list.length&&!q&&space()==='org'&&!allPosts().some(p=>!p.public)&&S.site==='home'&&(S.chip||'all')==='all')return emptyHome();return prev(list,q)}})(feed);

/* ---- the profile: details and activity instead of an empty panel ---- */
function myDetails(){const u=me();const units=(u.units||[]).map(x=>unitById(x)).filter(Boolean).map(x=>esc(nm(x.name))).join(', ');
 const reg=u.region&&typeof regionById==='function'&&regionById(u.region);const admins=D.users.filter(x=>D.assign.some(a=>a.user===x.id&&a.role==='sys_admin')&&!x.del&&x.id!==u.id);
 const row=(l,v,ltr)=>`<div class="pfrow"><span>${l}</span><b ${ltr?'dir="ltr"':'dir="auto"'}>${v||`<i class="muted">${t('pf.none')}</i>`}</b></div>`;
 return `<section class="panel glass"><h4>${ms('badge')}${t('pf.details')}</h4>${row(t('pf.user'),esc(u.username),1)}${row(t('pf.mail'),esc(u.email||''),1)}${row(t('pf.unit'),units)}
  ${reg?row(t('pf.region'),esc(nm(reg.name))):''}${u.phone?row(t('pf.phone'),esc(u.phone),1):''}
  ${admins.length?`<p class="small muted" style="margin-top:10px">${t('pf.change',{who:esc(admins.map(x=>x.display).join(', '))})}</p>`:''}</section>`}
function myActivity(){const u=me();const mine=p=>p.byId===u.id||p.by===u.display;const posts=allPosts().filter(p=>!p.public&&mine(p));
 let ans=0,cm=0;Object.values(Object.assign({},typeof ANS!=='undefined'?ANS:{},D.answers||{})).forEach(l=>(l||[]).forEach(a=>{if(a&&(a.byId===u.id||a.by===u.display))ans++}));
 Object.values(D.comments||{}).forEach(l=>(l||[]).forEach(c=>{if(c&&(c[2]===u.id||c[0]===u.display))cm++}));
 const saved=Object.values(D.marks||{}).filter(Boolean).length;const helped=posts.reduce((s,p)=>s+(+p.saved||0),0);
 const box=(n,l)=>`<div class="pfstat"><b class="num">${n}</b><span>${l}</span></div>`;
 return `<section class="panel glass"><h4>${ms('insights')}${t('pf.activity')}</h4><div class="pfstats">${box(posts.length,t('pf.posts'))}${box(ans,t('pf.answers'))}${box(cm,t('pf.comments'))}${box(saved,t('pf.saved'))}</div>
  <p class="small muted" style="margin-top:12px">${helped?t('pf.helped',{n:helped}):t('pf.helped0')}</p></section>`}
function profileFill(){if(S.site!=='me'||S.post||(S.metab||'profile')!=='profile'||!me())return;if(document.querySelector('.pfdone'))return;
 const off=t('acc.offOrg');let host=null;
 document.querySelectorAll('section.panel').forEach(s=>{if(s.textContent.indexOf(off)>=0&&s.textContent.length<off.length+60)host=s});
 const html=`<div class="pfdone pfcol">${myDetails()}${myActivity()}</div>`;
 if(host){host.outerHTML=html;return}
 const secs=document.querySelectorAll('section.panel');const last=secs[secs.length-1];if(last)last.insertAdjacentHTML('afterend',html)}

/* hello line on the home screen: the number, without repeating the organization name under it */
t=(function(prev){return function(k,v,r){if(k==='home.sub'&&v&&+v.n===1)return prev('home.sub1',v,r);if(k==='home.sub'&&v&&+v.n===0)return '';return prev(k,v,r)}})(t);

/* nothing to sort or show yet: no tools above an empty home, no empty side panels */
function emptyTidy(){if(document.querySelector('.starter'))document.querySelectorAll('.feedtools').forEach(x=>x.style.display='none');
 document.querySelectorAll('.rail .panel, aside .panel').forEach(p=>{const kids=[...p.children].filter(c=>c.tagName!=='H4');if(!kids.length||kids.every(c=>!c.textContent.trim()&&!c.querySelector('img,button,input')))p.style.display='none'});
 if(S.site==='me'&&(S.metab||'profile')==='profile'){const mine=t('me.mine');document.querySelectorAll('section.panel h4').forEach(h=>{if(h.textContent.trim()!==mine)return;const n=h.nextElementSibling;
  if(n&&n.textContent.trim()===t('common.none')&&!n.dataset.fixed){n.dataset.fixed=1;n.innerHTML=`${t('pf.noPosts')} <button class="btn sm line" style="margin-inline-start:8px" onclick="go('new')">${ms('edit')}${t('fab.new')}</button>`}})}}
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{visFix();profileFill();emptyTidy()}catch(e){console.error(e)}return r}})(render);
renderModal=(function(prev){return function(){const r=prev.apply(this,arguments);try{visFix()}catch(e){}return r}})(renderModal);

(function(){const s=document.createElement('style');s.textContent=`
.visone{display:flex;gap:8px;align-items:center;margin:4px 0 2px;line-height:1.55}
.viswhy{margin-top:8px;line-height:1.55}
.starter{margin-bottom:14px}
.starter>p{margin:2px 0 8px}
.strow{display:flex;align-items:center;gap:12px;padding:12px 0;border-top:1px solid var(--line)}
.strow:first-of-type{border-top:0}
.strow>div{flex:1;min-width:0}.strow b{display:block;font-weight:600}.strow small{display:block;color:var(--muted);margin-top:2px;line-height:1.5}
.stic{width:36px;height:36px;border-radius:10px;display:grid;place-items:center;background:var(--tonal);color:var(--on-tonal);flex:none}
.strow.done .stic{background:var(--ok-bg);color:var(--ok)}.strow.done b{color:var(--muted)}
.stdone{font-size:12.5px;color:var(--ok);font-weight:600}
.emgrid{display:grid;grid-template-columns:repeat(auto-fit,minmax(180px,1fr));gap:10px;margin-top:6px}
.emk{display:flex;flex-direction:column;align-items:flex-start;gap:6px;text-align:start;padding:16px;border-radius:14px;border:1px solid var(--line);background:var(--soft);color:var(--text);cursor:pointer;font:inherit}
.emk:hover{border-color:var(--primary)}.emk .ms{color:var(--primary);font-size:26px}.emk b{font-size:15px}.emk small{color:var(--muted);line-height:1.5}
.pfcol{display:flex;flex-direction:column;gap:14px}
.pfrow{display:flex;justify-content:space-between;gap:12px;padding:10px 0;border-top:1px solid var(--line)}
.panel>h4+.pfrow{border-top-color:transparent}
.pfrow span{color:var(--muted)}.pfrow b{font-weight:500;text-align:end;min-width:0;overflow-wrap:anywhere}
.pfstats{display:grid;grid-template-columns:repeat(4,1fr);gap:8px;margin-top:6px}
.pfstat{padding:12px 8px;border-radius:12px;background:var(--soft);text-align:center}
.pfstat b{display:block;font-size:22px;font-weight:600}.pfstat span{font-size:12.5px;color:var(--muted)}`;document.head.appendChild(s)})();
