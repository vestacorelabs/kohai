/* ================= onboarding by the organization's own timeline =================
   Not a fixed template: each organization sets its stages (a week of day 1, day 2, day 3, or a month with a stop
   in the middle), each with a name, a day and a goal. Two new kinds of item: a ride-along with a senior,
   and a sign-off for a kind of work that the mentor marks "saw", "did it with help" or "cleared alone".
   A ready template fills the editor, and everything in it can be changed. */
Object.assign(I18N.he,{'stg.title':'השלבים והזמנים','stg.lead':'כל ארגון קובע את הזמנים שלו: שבוע עם יום ראשון, שני ושלישי, או חודש עם תחנה באמצע. לכל שלב שם, היום שבו הוא מתחיל, ומטרה.',
 'stg.nameHe':'שם בעברית','stg.nameEn':'שם באנגלית','stg.day':'מתחיל ביום','stg.goal':'המטרה של השלב (לא חובה)','stg.add':'עוד שלב','stg.rm':'הסרת השלב','stg.save':'שמירת השלבים','stg.saved':'השלבים נשמרו.',
 'stg.need':'לכל שלב צריך שם, בעברית או באנגלית.','stg.moved':'פריטים מהשלב שהוסר עברו לשלב "{x}".','stg.max':'עד 12 שלבים.',
 'stg.tpl':'תבנית מוכנה','stg.tplH':'ממלאת שלבים ופריטים לדוגמה לטכנאים, ואפשר לשנות הכל. מחליפה את מה שכבר כתוב כאן.','stg.tplQ':'להחליף את השלבים והפריטים בתבנית? מה שכבר כתוב כאן יוחלף.','stg.tplDone':'התבנית נכנסה. בודקים, משנים ושומרים.',
 'path.ride':'יציאה עם ותיק','path.sign':'אישור לסוג עבודה','pe.with':'עם מי (לא חובה)','pe.signH':'החונך מסמן לכל סוג עבודה: צפה, עשה בליווי, או מאושר לבד. רק "מאושר לבד" סוגר את הפריט.',
 'sg.saw':'צפה','sg.assist':'עשה בליווי','sg.done':'מאושר לבד','sg.title':'אישור לסוגי עבודה','sg.mine':'החונך מסמן את זה','sg.now':'עכשיו: {x}','sg.none':'עוד לא','rd.with':'עם {x}'});
Object.assign(I18N.en,{'stg.title':'Stages and timing','stg.lead':'Each organization sets its own timing: a week with day 1, 2 and 3, or a month with a stop in the middle. Each stage has a name, the day it starts, and a goal.',
 'stg.nameHe':'Name in Hebrew','stg.nameEn':'Name in English','stg.day':'Starts on day','stg.goal':'Goal of the stage (optional)','stg.add':'Another stage','stg.rm':'Remove the stage','stg.save':'Save the stages','stg.saved':'Stages saved.',
 'stg.need':'Each stage needs a name, in Hebrew or in English.','stg.moved':'Items of the removed stage moved to "{x}".','stg.max':'Up to 12 stages.',
 'stg.tpl':'Ready template','stg.tplH':'Fills sample stages and items for technicians, and everything can be changed. It replaces what is written here.','stg.tplQ':'Replace the stages and items with the template? What is written here will be replaced.','stg.tplDone':'The template is in. Check, change and save.',
 'path.ride':'Ride-along with a senior','path.sign':'Sign-off for a kind of work','pe.with':'With whom (optional)','pe.signH':'The mentor marks each kind of work: saw it, did it with help, or cleared alone. Only "cleared alone" closes the item.',
 'sg.saw':'Saw it','sg.assist':'Did it with help','sg.done':'Cleared alone','sg.title':'Sign-offs for kinds of work','sg.mine':'Your mentor marks this','sg.now':'Now: {x}','sg.none':'Not yet','rd.with':'With {x}'});
/* a function declaration, so the first drawing of the page (before this block runs) can use it: no constants of this block inside */
function stageList(){const st=D.org&&Array.isArray(D.org.stages)&&D.org.stages.length?D.org.stages:[{id:'day',day:1},{id:'week',day:2},{id:'month',day:8}];
 /* Day 1 is the first workday and 0 is before it (as in the ready template). The old default (0, 1, 7) reads as 1, 2, 8 */
 if(st.length===3&&st[0].id==='day'&&st[1].id==='week'&&st[2].id==='month'&&st[0].day===0&&st[1].day===1&&st[2].day===7)return st.map((x,i)=>Object.assign({},x,{day:[1,2,8][i]}));
 return st}
function stageIds(){return stageList().map(s=>s.id)}
function stageName(id){const s=stageList().find(x=>x.id===id);if(!s)return id;if(!s.he&&!s.en)return t('path.'+id);return (S.L==='he'?s.he||s.en:s.en||s.he)||id}
function stageGoal(id){const s=stageList().find(x=>x.id===id);if(!s)return '';return (S.L==='he'?s.goalHe||s.goalEn:s.goalEn||s.goalHe)||''}
KIND_IC.ride='directions_car';KIND_IC.sign='verified_user';if(typeof PK_ICON!=='undefined'){PK_ICON.ride='directions_car';PK_ICON.sign='verified_user'}
function itKind(it){return it.ride?'ride':it.sign?'sign':it.kind}
/* ---------- the editor: stages ---------- */
let STG=null;
function stgOpen(){STG=JSON.parse(JSON.stringify(stageList().map(s=>Object.assign({he:'',en:''},s,(!s.he&&!s.en)?{he:I18N.he['path.'+s.id]||'',en:I18N.en['path.'+s.id]||''}:{}))))}
function stgKeep(){if(!STG)return;STG.forEach((s,i)=>{const g=id=>$(id+i);if(g('stH'))s.he=g('stH').value.trim();if(g('stE'))s.en=g('stE').value.trim();if(g('stD'))s.day=Math.max(0,Math.min(400,parseInt(g('stD').value,10)||0));if(g('stG')){const v=g('stG').value.trim();if(S.L==='he')s.goalHe=v;else s.goalEn=v}})}
function stgAdd(){stgKeep();if(STG.length>=12){toast(t('stg.max'));return}const last=STG[STG.length-1];STG.push({id:'s'+Date.now().toString(36).slice(-6),he:'',en:'',day:last?(last.day||0)+7:0});renderModal()}
function stgRm(i){stgKeep();if(STG.length<2)return;STG.splice(i,1);renderModal()}
function stgMove(i,d){stgKeep();const j=i+d;if(j<0||j>=STG.length)return;[STG[i],STG[j]]=[STG[j],STG[i]];renderModal()}
function stgSave(){stgKeep();const e=$('stE-err');if(STG.some(s=>!s.he&&!s.en)){if(e)e.textContent=t('stg.need');return}
 const clean=STG.map(s=>{const o={id:s.id};if(s.he)o.he=s.he.slice(0,60);if(s.en)o.en=s.en.slice(0,60);if(Number.isInteger(s.day))o.day=s.day;if(s.goalHe)o.goalHe=s.goalHe.slice(0,300);if(s.goalEn)o.goalEn=s.goalEn.slice(0,300);return o});
 const ids=new Set(clean.map(s=>s.id));const first=clean[0].id;let moved=0;
 const remap=list=>(list||[]).map(it=>{if(it&&!ids.has(it.stage)){moved++;return Object.assign({},it,{stage:first})}return it});
 if(PE&&PE.items)PE.items=remap(PE.items);D.path=remap(D.path);if(D.paths)Object.keys(D.paths).forEach(k=>{D.paths[k]=remap(D.paths[k])});
 Object.keys(D.pextra||{}).forEach(k=>{D.pextra[k]=remap(D.pextra[k])});
 D.org.stages=clean;log('ev.orgSet',{x:t('stg.title')});save();if(moved)toast(t('stg.moved',{x:stageName(first)}));else toast(t('stg.saved'));renderModal()}
function stgHtml(){if(!can('admin'))return'';if(!STG)stgOpen();
 return `<details class="stgbox" ${PE&&PE.stgOpen?'open':''} ontoggle="if(PE)PE.stgOpen=this.open"><summary>${ms('timeline')}${t('stg.title')}<small>${STG.map(s=>esc((S.L==='he'?s.he||s.en:s.en||s.he)||'')).join(' · ')}</small></summary>
  <p class="small muted">${t('stg.lead')}</p>
  ${STG.map((s,i)=>`<div class="stgrow"><div class="stgnum">${i+1}</div><div class="stgf"><div class="grid2"><div><label for="stH${i}">${t('stg.nameHe')}</label><input id="stH${i}" dir="rtl" maxlength="60" value="${esc(s.he||'')}"></div><div><label for="stE${i}">${t('stg.nameEn')}</label><input id="stE${i}" dir="ltr" maxlength="60" value="${esc(s.en||'')}"></div></div>
   <div class="stg2"><div><label for="stD${i}">${t('stg.day')}</label><input id="stD${i}" type="number" min="0" max="400" inputmode="numeric" value="${s.day||0}"></div><div style="flex:1"><label for="stG${i}">${t('stg.goal')}</label><input id="stG${i}" dir="auto" maxlength="300" value="${esc((S.L==='he'?s.goalHe:s.goalEn)||'')}"></div></div></div>
   <div class="stgb"><button type="button" class="icon-btn" ${i===0?'disabled':''} onclick="stgMove(${i},-1)" aria-label="${t('pe.up')}">${ms('arrow_upward')}</button><button type="button" class="icon-btn" ${i===STG.length-1?'disabled':''} onclick="stgMove(${i},1)" aria-label="${t('pe.down')}">${ms('arrow_downward')}</button><button type="button" class="icon-btn" ${STG.length<2?'disabled':''} onclick="stgRm(${i})" aria-label="${t('stg.rm')}">${ms('delete')}</button></div></div>`).join('')}
  <div class="err" id="stE-err"></div><div class="stgacts"><button type="button" class="btn sm line" onclick="stgAdd()">${ms('add')}${t('stg.add')}</button><button type="button" class="btn sm" onclick="stgSave()">${ms('save')}${t('stg.save')}</button></div>
  <div class="stgtpl"><div><b>${t('stg.tpl')}</b><p class="small muted">${t('stg.tplH')}</p></div><button type="button" class="btn sm line" onclick="stgTemplate()">${ms('auto_awesome')}${t('stg.tpl')}</button></div></details>`}
/* the ready template: what technicians usually go through, and nothing fixed */
function stgTemplate(){if(!confirm(t('stg.tplQ')))return;const L=(he,en)=>({he,en});
 STG=[Object.assign({id:'pre',day:0},L('לפני היום הראשון','Before day 1'),{goalHe:'מגיע מוכן ויודע למי לפנות',goalEn:'Arrives ready and knows who to ask'}),
  Object.assign({id:'d1',day:1},L('יום ראשון','Day 1'),{goalHe:'יודע איפה הכל ומי זה מי',goalEn:'Knows where things are and who is who'}),
  Object.assign({id:'w1',day:2},L('שבוע ראשון: צופה','Week 1: watching'),{goalHe:'מבין איך נראית עבודה שלמה',goalEn:'Understands what a whole job looks like'}),
  Object.assign({id:'w2',day:8},L('שבועות 2 עד 4: עם ליווי','Weeks 2 to 4: with help'),{goalHe:'עושה עבודות שגרה כשהחונך לידו',goalEn:'Does routine jobs with the mentor nearby'}),
  Object.assign({id:'m2',day:30},L('חודש שני: לבד','Month 2: alone'),{goalHe:'עובד לבד על העבודות הרגילות',goalEn:'Works alone on the usual jobs'}),
  Object.assign({id:'ok',day:60},L('אישור לעבודה עצמאית','Cleared to work alone'),{goalHe:'אישור לכל סוג עבודה',goalEn:'Cleared for each kind of work'})];
 const id=()=>'pi'+Date.now().toString(36)+Math.random().toString(36).slice(2,6);const posts=pathPosts();const it=(stage,kind,he,en,x)=>Object.assign({id:id(),stage,kind,he,en},x||{});
 const items=[it('pre','note','איש הקשר שלך והחונך, ומספרי הטלפון שלהם','Your contact person and mentor, and their phone numbers'),it('pre','note','הרשאות, משתמש ומחשב מוכנים','Access, user and computer ready'),
  it('d1','note','סיור: המחסן, הרכב, ארון הציוד ולמי פונים','A tour: the store room, the car, the equipment and who to ask'),it('d1','tool','ארגז הכלים: מה יש ולמה','The toolbox: what is in it and what for'),
  it('w1','task','יציאה עם טכנאי ותיק לקריאה מלאה','A ride-along with a senior technician on a whole call',{ride:1}),it('w1','task','יציאה שנייה, לסוג עבודה אחר','A second ride-along, on another kind of job',{ride:1}),
  it('w2','task','עבודה שלמה כשהחונך לידו, עם תמונה של התוצאה','A whole job with the mentor nearby, with a photo of the result',{photo:1}),
  it('m2','task','שלוש קריאות שגרה לבד, והחונך בודק אחרי','Three routine calls alone, checked by the mentor after'),
  it('ok','task','התקנת מדפסת רשת','Installing a network printer',{sign:1}),it('ok','task','חיבור נקודת רשת ובדיקה','Connecting and testing a network point',{sign:1})];
 posts.slice(0,2).forEach((p,k)=>items.splice(2+k*3,0,{id:id(),stage:k?'w1':'d1',kind:'read',ref:p.id}));
 if(PE){PE.items=items;PE.stgOpen=1}toast(t('stg.tplDone'));renderModal()}
peBody=(function(prev){return function(){return stgHtml()+prev()}})(peBody);
pathEditor=(function(prev){return function(){STG=null;return prev.apply(this,arguments)}})(pathEditor);
/* ---------- the editor: the two new kinds ---------- */
peForm=(function(prev){return function(){const f=PE.f;const k=f.ride?'ride':f.sign?'sign':f.kind;let h=prev();
 h=h.replace(/(<select id="peK"[^>]*>)([\s\S]*?)(<\/select>)/,(m,a,b,c)=>a+b.replace(/ selected/g,'').replace(new RegExp(`(<option value="${k}")`),'$1 selected')+['ride','sign'].map(x=>`<option value="${x}" ${k===x?'selected':''}>${t('path.'+x)}</option>`).join('')+c);
 if(k==='ride')h=h.replace(/(<div class="err" id="peE">)/,`<label for="peW">${t('pe.with')}</label><input id="peW" dir="auto" maxlength="80" value="${esc(f.with||'')}">$1`);
 if(k==='sign')h=h.replace(/(<div class="err" id="peE">)/,`<p class="small muted">${t('pe.signH')}</p>$1`);
 return h}})(peForm);
/* the kind list sets kind "task" with a flag for these two; the rest of the system treats them as tasks */
document.addEventListener('change',e=>{const x=e.target;if(!x||x.id!=='peK'||!PE)return;const v=x.value;delete PE.f.ride;delete PE.f.sign;
 if(v==='ride'||v==='sign'){PE.f.kind='task';PE.f[v]=1;e.stopImmediatePropagation();peKeep();renderModal()}},true);
peKeep=(function(prev){return function(){prev();const w=$('peW');if(w)PE.f.with=w.value}})(peKeep);
peAdd=(function(prev){return function(){const f=PE.f;const flag=f.ride?'ride':f.sign?'sign':null;const w=(f.with||'').trim();const before=PE.items.map(x=>x.id);
 const editing=PE.edit;prev();const it=PE.items.find(x=>x.id===editing)||PE.items.find(x=>!before.includes(x.id));
 if(it&&flag){delete it.ride;delete it.sign;it[flag]=1;if(flag==='ride'&&w)it.with=w.slice(0,80);else delete it.with;delete it.photo}
 if(flag){PE.f[flag]=1;PE.f.kind='task'}}})(peAdd);
peEdit=(function(prev){return function(i){prev(i);const it=PE.items[i];if(it){if(it.ride)PE.f.ride=1;if(it.sign)PE.f.sign=1}renderModal()}})(peEdit);
/* ---------- the onboarding page ---------- */
pathRow=(function(prev){return function(uid,it,mine){if(!it.ride&&!it.sign)return prev(uid,it,mine);
 if(it.ride){let h=prev(uid,it,mine);return h.replace(/<span class="kic">[\s\S]*?<\/span>/,`<span class="kic">${ms('directions_car',1)}</span>`).replace(/<small>[^<]*/,`<small>${t('path.ride')}${it.with?' · '+esc(t('rd.with',{x:it.with})):''}`)}
 const s=pathState(uid,it);const lvl=s==='done'?'done':s==='assist'?'assist':s==='saw'?'saw':'';
 return `<div class="pitem k-sign s-${s==='done'?'done':'todo'}"><span class="kic">${ms('verified_user',1)}</span><div class="pbody"><div class="ptop"><b dir="auto">${esc(pathTitle(it))}</b>${lvl?`<span class="st ${lvl==='done'?'done':'wait'}">${ms(lvl==='done'?'check_circle':'trending_up',1)}${t('sg.'+lvl)}</span>`:''}</div>
  <small>${t('path.sign')}${mine?' · '+t('sg.mine'):''}</small>${sgSteps(lvl)}</div></div>`}})(pathRow);
function sgSteps(lvl){const L=['saw','assist','done'];const k=L.indexOf(lvl);return `<div class="sgsteps">${L.map((x,i)=>`<span class="${i<=k?'on':''}">${t('sg.'+x)}</span>`).join('')}</div>`}
function sgSet(uid,id,lvl){D.onboard[uid]=D.onboard[uid]||{};const cur=D.onboard[uid][id];D.onboard[uid][id]=cur===lvl?(lvl==='done'?'assist':lvl==='assist'?'saw':null):lvl;
 if(D.onboard[uid][id]==null)delete D.onboard[uid][id];const it=pathItems(uid).find(x=>x.id===id);{const lv='sg.'+(D.onboard[uid][id]||'saw'),nm=pathNames(it);log('ev.approve',{user:(userById(uid)||{}).display,x:(it?pathTitle(it):'')+' · '+t(lv),xl:nm?{he:nm.he+' · '+((I18N.he||{})[lv]||t(lv)),en:nm.en+' · '+((I18N.en||{})[lv]||t(lv))}:undefined})}save();render()}
/* the mentor's card: every sign-off of the person, with the three marks */
pathPage=(function(prev){return function(){let h=prev();return h.replace(/<button class="btn sm ghost" style="margin-top:8px" onclick="addTaskModal\('([^']+)'\)">/g,(m,uid)=>{
 const items=pathItems(uid).filter(it=>it.sign);if(!items.length)return m;
 return `<div class="lbl2" style="margin-top:10px">${t('sg.title')}</div>${items.map(it=>{const s=pathState(uid,it);return `<div class="sgrow"><span dir="auto">${esc(pathTitle(it))}</span><div class="seg">${['saw','assist','done'].map(x=>`<button type="button" class="${s===x?'on':''}" onclick="sgSet('${uid}','${it.id}','${x}')">${t('sg.'+x)}</button>`).join('')}</div></div>`}).join('')}`+m})}})(pathPage);
/* a person cannot press "send" on a sign-off */
markItem=(function(prev){return function(id){const u=me();const it=u&&pathItems(u.id).find(x=>x.id===id);if(it&&it.sign){toast(t('sg.mine'));return}return prev(id)}})(markItem);
(function(){const s=document.createElement('style');s.textContent=`
.stgbox{border:1px solid var(--line);border-radius:14px;padding:10px 14px;margin:0 0 12px;background:var(--soft)}
.stgbox>summary{display:flex;align-items:center;gap:8px;cursor:pointer;font-weight:600;font-size:14.5px;flex-wrap:wrap}.stgbox>summary .ms{color:var(--primary)}
.stgbox>summary small{flex-basis:100%;font-weight:400;color:var(--muted);font-size:12.5px;padding-inline-start:28px}
.stgrow{display:grid;grid-template-columns:auto 1fr auto;gap:10px;align-items:start;border-top:1px solid var(--line);padding:10px 0}
.stgnum{width:28px;height:28px;border-radius:50%;display:grid;place-items:center;background:var(--primary);color:var(--on-primary);font-weight:600;font-size:13px;margin-top:22px}
.stg2{display:flex;gap:10px;align-items:flex-end}.stg2>div:first-child{width:110px}.stgb{display:flex;flex-direction:column;gap:2px;margin-top:18px}
.stgacts{display:flex;gap:8px;flex-wrap:wrap;margin:6px 0 10px}.stgtpl{display:flex;gap:10px;align-items:center;justify-content:space-between;border-top:1px dashed var(--line);padding-top:10px}
.stgtpl p{margin:2px 0 0}.stgoal{font-size:12.5px;color:var(--muted);margin:-4px 0 8px;line-height:1.5}
.sgsteps{display:flex;gap:4px;margin-top:6px}.sgsteps span{flex:1;text-align:center;font-size:11.5px;padding:3px 4px;border-radius:999px;background:var(--soft);color:var(--muted);border:1px solid var(--line)}
.sgsteps span.on{background:color-mix(in srgb,var(--primary) 16%,transparent);color:var(--text);border-color:var(--primary)}
.sgrow{display:flex;flex-wrap:wrap;gap:8px;align-items:center;justify-content:space-between;padding:6px 0;border-top:1px solid var(--line)}.sgrow>span{font-size:14px}
`;document.head.appendChild(s)})();
Object.assign(I18N.he,{'path.lead':'החפיפה מחולקת לשלבים לפי הזמנים שהארגון קבע, ולכל שלב מטרה. כל פריט נסגר אחרת:'});
Object.assign(I18N.en,{'path.lead':'Onboarding is split into stages on the timing the organization set, and each stage has a goal. Each item closes in its own way:'});
