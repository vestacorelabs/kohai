/* ================= the onboarding path editor (B5) =================
   The path belongs to the organization. Admins and editors of the whole organization build it:
   items in 3 stages (first day, first week, first month), each one a guide to read, a tool, a note or
   a hands-on task. A reading item or a tool can have short questions, written here and checked only on
   the server. The mentor still adds tasks for one person on that person's path. */
Object.assign(I18N.he,{'pe.title':'מסלול החפיפה של הארגון','pe.n':'{n} פריטים במסלול','pe.empty':'עוד אין מסלול. בונים אותו מכאן: מדריכים לקריאה, כלים, הערות ומשימות בשטח.',
 'pe.edit':'עריכת המסלול','pe.lead':'כל עובד חדש מקבל את המסלול הזה. החונך יכול להוסיף לו משימות משלו.',
 'pe.stage':'מתי','pe.kind':'סוג','pe.post':'המדריך','pe.pickPost':'לבחור פרסום','pe.textHe':'הטקסט בעברית','pe.textEn':'הטקסט באנגלית',
 'pe.photo':'צריך לצרף תמונה','pe.add':'הוספה למסלול','pe.update':'עדכון הפריט','pe.cancel':'ביטול',
 'pe.up':'למעלה','pe.down':'למטה','pe.del':'להסיר','pe.editItem':'עריכה','pe.quiz':'שאלות','pe.quizN':'{n} שאלות','pe.quiz1':'שאלה אחת',
 'pe.needPost':'צריך לבחור פרסום.','pe.needText':'צריך לכתוב מה עושים, לפחות בשפה אחת.','pe.saved':'המסלול נשמר',
 'pe.none':'אין פריטים בשלב הזה.','pe.noPosts':'אין עדיין מדריכים או תקלות שכל הארגון רואה.',
 'pe.usedBy':'{n} בחפיפה עכשיו. פריט שמוסר יורד גם מהמסלול שלהם.',
 'pq.title':'שאלות: {x}','pq.lead':'העובד סוגר את הפריט רק כשהוא עונה נכון על כל השאלות. התשובה הנכונה היא הראשונה ברשימה, והמערכת מערבבת את הסדר. שפה שנשארת ריקה מקבלת את הטקסט של השנייה.',
 'pq.q':'שאלה {n}','pq.qHe':'השאלה בעברית','pq.qEn':'השאלה באנגלית','pq.oHe':'תשובות בעברית, אחת בכל שורה','pq.oEn':'תשובות באנגלית, אחת בכל שורה',
 'pq.right':'השורה הראשונה היא התשובה הנכונה. 2 עד 5 תשובות.','pq.add':'עוד שאלה','pq.remove':'להסיר את השאלה','pq.saved':'השאלות נשמרו',
 'pq.bad':'בכל שאלה צריך טקסט ו-2 עד 5 תשובות, ובאותו מספר בשתי השפות.','pq.none':'בלי שאלות: העובד סוגר את הפריט כשהוא פותח אותו.',
 'srv.pathRef':'פריט קריאה חייב להצביע על פרסום שכל הארגון רואה.','srv.pathPerm':'רק מנהל מערכת או עורך של כל הארגון בונים את המסלול.',
 'ev.pathEdit':'המסלול נערך: {n} פריטים'});
Object.assign(I18N.en,{'pe.title':'The organization\'s onboarding path','pe.n':'{n} items on the path','pe.empty':'There is no path yet. Build it here: guides to read, tools, notes and hands-on tasks.',
 'pe.edit':'Edit the path','pe.lead':'Every new hire gets this path. The mentor can add tasks for one person.',
 'pe.stage':'When','pe.kind':'Kind','pe.post':'The guide','pe.pickPost':'Choose a post','pe.textHe':'Text in Hebrew','pe.textEn':'Text in English',
 'pe.photo':'A photo is required','pe.add':'Add to the path','pe.update':'Update the item','pe.cancel':'Cancel',
 'pe.up':'Up','pe.down':'Down','pe.del':'Remove','pe.editItem':'Edit','pe.quiz':'Questions','pe.quizN':'{n} questions','pe.quiz1':'1 question',
 'pe.needPost':'Choose a post.','pe.needText':'Write what to do, in at least one language.','pe.saved':'The path was saved',
 'pe.none':'No items in this stage.','pe.noPosts':'There are no guides or faults the whole organization sees yet.',
 'pe.usedBy':'{n} in onboarding now. A removed item leaves their path too.',
 'pq.title':'Questions: {x}','pq.lead':'The new hire closes the item only after answering every question right. The right answer is the first one in the list, and the system shuffles the order. A language left empty takes the text of the other.',
 'pq.q':'Question {n}','pq.qHe':'Question in Hebrew','pq.qEn':'Question in English','pq.oHe':'Answers in Hebrew, one per line','pq.oEn':'Answers in English, one per line',
 'pq.right':'The first line is the right answer. 2 to 5 answers.','pq.add':'Another question','pq.remove':'Remove the question','pq.saved':'The questions were saved',
 'pq.bad':'Each question needs text and 2 to 5 answers, the same number in both languages.','pq.none':'No questions: the new hire closes the item by opening it.',
 'srv.pathRef':'A reading item must point to a post the whole organization sees.','srv.pathPerm':'Only a system admin or an editor of the whole organization builds the path.',
 'ev.pathEdit':'The path was edited: {n} items'});

function canBuildPath(){return !!me()&&(can('admin')||hasOrg(S.me,'edit_all'))}
const PK_ICON={read:'menu_book',task:'handyman',tool:'construction',note:'sticky_note_2'};
let PE=null;
function pathPosts(){return allPosts().filter(p=>!p.public&&(p.vis||'org')==='org'&&!p.del&&['guide','issue','file'].includes(p.type))}
function peForm(){const f=PE.f;const posts=pathPosts();
 return `<div class="panel glass" style="margin-top:12px"><div class="grid2">
  <div><label for="peS">${t('pe.stage')}</label><select id="peS" onchange="PE.f.stage=this.value">${stageIds().map(s=>`<option value="${s}" ${f.stage===s?'selected':''}>${esc(stageName(s))}</option>`).join('')}</select></div>
  <div><label for="peK">${t('pe.kind')}</label><select id="peK" onchange="peKeep();PE.f.kind=this.value;renderModal()">${['read','tool','note','task'].map(k=>`<option value="${k}" ${f.kind===k?'selected':''}>${t('path.'+k)}</option>`).join('')}</select></div></div>
  ${f.kind==='read'?(posts.length?`<label for="peP">${t('pe.post')}</label><select id="peP"><option value="">${t('pe.pickPost')}</option>${posts.map(p=>`<option value="${p.id}" ${f.ref===p.id?'selected':''} dir="auto">${esc(p.title)}</option>`).join('')}</select>`:`<p class="small muted">${t('pe.noPosts')}</p>`)
   :`<label for="peHe">${t('pe.textHe')}</label><input id="peHe" dir="rtl" maxlength="300" value="${esc(f.he||'')}"><label for="peEn">${t('pe.textEn')}</label><input id="peEn" dir="ltr" maxlength="300" value="${esc(f.en||'')}">`}
  ${f.kind==='task'?`<label class="tcheck" style="margin-top:8px"><input type="checkbox" id="pePh" ${f.photo?'checked':''}>${t('pe.photo')}</label>`:''}
  <div class="err" id="peE"></div>
  <div style="display:flex;gap:8px;margin-top:10px;flex-wrap:wrap"><button class="btn sm" type="button" onclick="peAdd()">${ms(PE.edit?'save':'add')}${t(PE.edit?'pe.update':'pe.add')}</button>${PE.edit?`<button class="btn sm ghost" type="button" onclick="PE.edit=null;PE.f={stage:'day',kind:'read'};renderModal()">${t('pe.cancel')}</button>`:''}</div></div>`}
function peKeep(){const f=PE.f;const g=id=>$(id);if(g('peS'))f.stage=g('peS').value;if(g('peP'))f.ref=g('peP').value;if(g('peHe'))f.he=g('peHe').value;if(g('peEn'))f.en=g('peEn').value;if(g('pePh'))f.photo=g('pePh').checked?1:0}
function peBody(){const n=Object.keys(D.onboard||{}).length;const qn=id=>(D.quiz&&D.quiz[id]||[]).length;
 return `<p class="small muted">${t('pe.lead')}${n?' '+t('pe.usedBy',{n}):''}</p>`+stageIds().map(st=>{const items=PE.items.filter(i=>i.stage===st);
  return `<div class="sec-h" style="margin-top:12px">${ms('flag')}${esc(stageName(st))}</div>`+(items.length?items.map(it=>{const i=PE.items.indexOf(it);
   return `<div class="item-row k-${it.kind}" style="gap:6px">${ms(PK_ICON[it.kind])}<div style="flex:1;min-width:0"><span dir="auto">${esc(pathTitle(it))}</span><small>${t('path.'+it.kind)}${it.photo?' · '+t('pe.photo'):''}${(it.kind==='read'||it.kind==='tool')&&qn(it.id)?' · '+(qn(it.id)===1?t('pe.quiz1'):t('pe.quizN',{n:qn(it.id)})):''}</small></div>
    <button class="btn sm ghost" type="button" title="${t('pe.up')}" aria-label="${t('pe.up')}" onclick="peMove(${i},-1)">${ms('arrow_upward')}</button><button class="btn sm ghost" type="button" title="${t('pe.down')}" aria-label="${t('pe.down')}" onclick="peMove(${i},1)">${ms('arrow_downward')}</button>
    ${(it.kind==='read'||it.kind==='tool')&&PE.saved.has(it.id)?`<button class="btn sm line" type="button" onclick="pqOpen('${it.id}')">${ms('quiz')}${t('pe.quiz')}</button>`:''}
    <button class="btn sm line" type="button" onclick="peEdit(${i})">${ms('edit')}${t('pe.editItem')}</button><button class="btn sm ghost" type="button" title="${t('pe.del')}" aria-label="${t('pe.del')}" onclick="PE.items.splice(${i},1);renderModal()">${ms('delete')}</button></div>`}).join(''):`<p class="small muted">${t('pe.none')}</p>`)}).join('')+peForm()}
function peMove(i,d){const it=PE.items[i];const same=PE.items.map((x,k)=>k).filter(k=>PE.items[k].stage===it.stage);const at=same.indexOf(i)+d;if(at<0||at>=same.length)return;
 const j=same[at];PE.items[i]=PE.items[j];PE.items[j]=it;renderModal()}
function peEdit(i){PE.edit=PE.items[i].id;PE.f=Object.assign({},PE.items[i]);renderModal()}
function peAdd(){peKeep();const f=PE.f;const e=$('peE');
 if(f.kind==='read'&&!f.ref){e.textContent=t('pe.needPost');return}
 if(f.kind!=='read'&&!(f.he||'').trim()&&!(f.en||'').trim()){e.textContent=t('pe.needText');return}
 const it={id:PE.edit||('pi'+Date.now().toString(36)+Math.random().toString(36).slice(2,5)),stage:f.stage||'day',kind:f.kind};
 if(f.kind==='read')it.ref=f.ref;else{if((f.he||'').trim())it.he=f.he.trim();if((f.en||'').trim())it.en=f.en.trim()}
 if(f.kind==='task'&&f.photo)it.photo=1;
 if(PE.edit){const k=PE.items.findIndex(x=>x.id===PE.edit);if(k>=0)PE.items[k]=it}else PE.items.push(it);
 PE.edit=null;PE.f={stage:it.stage,kind:it.kind};renderModal()}
function pathEditor(){PE=PE&&PE.open?PE:{items:JSON.parse(JSON.stringify(D.path||[])),f:{stage:'day',kind:'read'},edit:null,saved:new Set((D.path||[]).map(x=>x.id))};PE.open=1;
 openModal(`${ms('route')} ${t('pe.title')}`,peBody,()=>{D.path=PE.items;SRV.path();log('ev.pathEdit',{n:PE.items.length});PE=null;toast(t('pe.saved'))});
 M.onClose=()=>{PE=null}}
closeModal=(function(prev){return function(){if(M&&M.onClose&&!(PE&&PE.toQuiz))M.onClose();prev()}})(closeModal);

/* questions of one item: fetched with the right answers only for whoever builds the path */
let PQ=null;
async function pqOpen(id){const it=PE.items.find(x=>x.id===id);let j={};
 try{const r=await SRV.api('/api/admin/quiz/'+encodeURIComponent(id));j=await r.json()}catch(e){toast(t('srv.offline'));return}
 if(!j.ok){toast(t('srv.denied'));return}
 PQ={id,title:pathTitle(it),qs:(j.qs||[]).map(q=>({he:q.he,en:q.en,ohe:q.o.he.join('\n'),oen:q.o.en.join('\n')}))};
 PE.toQuiz=1;closeModal();PE.toQuiz=0;
 openModal(`${ms('quiz')} ${esc(t('pq.title',{x:PQ.title}))}`,pqBody,()=>{pqSave();return false});
 M.onClose=()=>{setTimeout(pathEditor,0)};renderModal()}
function pqKeep(){PQ.qs.forEach((q,i)=>{['he','en','ohe','oen'].forEach(f=>{const e=$('pq'+f+i);if(e)q[f]=e.value})})}
function pqBody(){return `<p class="small muted">${t('pq.lead')}</p>`+(PQ.qs.length?PQ.qs.map((q,i)=>`<fieldset class="qz"><legend>${t('pq.q',{n:i+1})}</legend>
  <div class="grid2"><div><label for="pqhe${i}">${t('pq.qHe')}</label><input id="pqhe${i}" dir="rtl" maxlength="300" value="${esc(q.he||'')}"></div><div><label for="pqen${i}">${t('pq.qEn')}</label><input id="pqen${i}" dir="ltr" maxlength="300" value="${esc(q.en||'')}"></div>
  <div><label for="pqohe${i}">${t('pq.oHe')}</label><textarea id="pqohe${i}" dir="rtl" rows="4">${esc(q.ohe||'')}</textarea></div><div><label for="pqoen${i}">${t('pq.oEn')}</label><textarea id="pqoen${i}" dir="ltr" rows="4">${esc(q.oen||'')}</textarea></div></div>
  <p class="small muted" style="margin:4px 0">${t('pq.right')}</p><button class="btn sm ghost" type="button" onclick="pqKeep();PQ.qs.splice(${i},1);renderModal()">${ms('delete')}${t('pq.remove')}</button></fieldset>`).join(''):`<p class="small muted">${t('pq.none')}</p>`)+
 (PQ.qs.length<8?`<button class="btn sm line" type="button" onclick="pqKeep();PQ.qs.push({he:'',en:'',ohe:'',oen:''});renderModal()">${ms('add')}${t('pq.add')}</button>`:'')}
async function pqSave(){pqKeep();const lines=s=>String(s||'').split('\n').map(x=>x.trim()).filter(Boolean);
 const qs=PQ.qs.filter(q=>(q.he||q.en||q.ohe||q.oen||'').trim()).map(q=>({he:q.he.trim(),en:q.en.trim(),o:{he:lines(q.ohe),en:lines(q.oen)}}));
 for(const q of qs){const a=q.o.he.length||q.o.en.length,b=q.o.en.length||q.o.he.length;if(!(q.he||q.en)||a<2||a>5||a!==b){$('mErr').innerHTML=t('pq.bad');return}}
 let j={};try{const r=await SRV.api('/api/admin/quiz/'+encodeURIComponent(PQ.id),{method:'POST',body:JSON.stringify({qs})});j=await r.json()}catch(e){j={error:'srv.offline'}}
 if(!j.ok){$('mErr').innerHTML=t(j.error==='quiz:shape'?'pq.bad':(j.error||'srv.saveFail'));return}
 M=null;$('modal').hidden=true;toast(t('pq.saved'));await SRV.poll();pathEditor()}

/* the path card at the top of Onboarding, for whoever builds it */
pathPage=(function(prev){return function(){const h=prev();if(!canBuildPath())return h;
 const n=(D.path||[]).length;
 const box=`<div class="panel glass" style="display:flex;gap:12px;align-items:center;flex-wrap:wrap;margin-bottom:14px">${ms('route')}<div style="flex:1;min-width:200px"><b>${t('pe.title')}</b><p class="small muted" style="margin:2px 0 0">${n?t('pe.n',{n}):t('pe.empty')}</p></div><button class="btn sm" onclick="pathEditor()">${ms('edit')}${t('pe.edit')}</button></div>`;
 const i=h.indexOf('</div></div>');return i>=0?h.slice(0,i+12)+box+h.slice(i+12):box+h}})(pathPage);

/* what the server refused, in words */
srvDenied=(function(prev){return function(errs){errs=errs||[];if(errs.includes('path:ref'))return t('srv.pathRef');if(errs.includes('path:perm'))return t('srv.pathPerm');
 if(errs.includes('path:text'))return t('pe.needText');return prev(errs)}})(srvDenied);
