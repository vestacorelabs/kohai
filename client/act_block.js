/* ================= interactive practice =================
   Four item types beside the questions: match pairs (drag, or tap then tap), a spot on a picture,
   a branching scene (a choice leads to the next step or to its result), and flash cards.
   The answers of "match" and "spot" stay on the server; a scene is checked on the server from the path taken. */
Object.assign(I18N.he,{'db.t.match':'גרירה והתאמה','db.t.hot':'נקודה על תמונה','db.t.scene':'תרחיש מסתעף','db.t.card':'כרטיסייה',
 'db.qMatch':'מה מתאימים','db.qHot':'מה מחפשים בתמונה','db.qScene':'שם התרחיש','db.qCard':'הצד הקדמי (שאלה או מושג)',
 'db.pairs':'הזוגות: בכל שורה פריט ומה שמתאים לו. בתרגול הצד השני מעורבב.','db.pairL':'פריט','db.pairR':'מה שמתאים לו','db.pairAdd':'עוד זוג',
 'db.img':'התמונה','db.imgPick':'לבחור תמונה','db.imgChange':'להחליף תמונה','db.spotsH':'לוחצים על התמונה כדי לסמן את המקום הנכון. אפשר עד 5 מקומות.','db.spotSize':'גודל האזור','db.spotS':'קטן','db.spotM':'בינוני','db.spotL':'גדול','db.spotUndo':'להסיר את האחרון','db.spotNone':'עוד לא סומן מקום.',
 'db.steps':'השלבים של התרחיש','db.step':'שלב {n}','db.stepText':'מה קורה בשלב הזה','db.choice':'בחירה','db.fb':'מה קורה אחרי הבחירה','db.go':'לאן הבחירה מובילה','db.goEnd':'סוף טוב, התרחיש הצליח','db.goBad':'טעות, חוזרים לבחור','db.goStep':'לשלב {n}','db.choiceAdd':'עוד בחירה','db.stepAdd':'עוד שלב','db.stepRm':'להסיר את השלב',
 'db.back':'הצד האחורי (התשובה)',
 'dr.matchH':'גוררים כל פריט מלמטה למקום שלו, או לוחצים על פריט ואז על המקום.','dr.matchPool':'הפריטים','dr.matchDrop':'לשים כאן','dr.hotH':'לוחצים על המקום הנכון בתמונה.','dr.hotSet':'סימנת מקום. אפשר ללחוץ שוב כדי לשנות.','dr.hotKey':'המקום הנכון מסומן בירוק.',
 'dr.sceneEnd':'הגעת לסוף התרחיש.','dr.sceneWrong':'לא כדאי. בוחרים שוב.','dr.sceneAgain':'להתחיל את התרחיש מההתחלה','dr.cardFlip':'להפוך את הכרטיס','dr.cardKnew':'ידעתי','dr.cardNot':'עוד לא','dr.cardH':'חושבים על התשובה, ואז הופכים את הכרטיס.',
 'drill:pairs':'בכל זוג צריך פריט ומה שמתאים לו, בין 2 ל-8 זוגות.','drill:img':'צריך תמונה (JPEG או PNG).','drill:spots':'צריך לסמן לפחות מקום אחד בתמונה.','drill:scene':'בכל שלב צריך טקסט ולפחות 2 בחירות, ולפחות בחירה אחת שממשיכה.','drill:sceneEnd':'לפחות בחירה אחת צריכה להוביל לסוף טוב.','drill:card':'צריך לכתוב את הצד האחורי של הכרטיס.'});
Object.assign(I18N.en,{'db.t.match':'Drag and match','db.t.hot':'Spot on a picture','db.t.scene':'Branching scene','db.t.card':'Flash card',
 'db.qMatch':'What to match','db.qHot':'What to find in the picture','db.qScene':'Name of the scene','db.qCard':'The front (a question or a term)',
 'db.pairs':'The pairs: on each row an item and what goes with it. In practice the other side is shuffled.','db.pairL':'Item','db.pairR':'Goes with','db.pairAdd':'Another pair',
 'db.img':'The picture','db.imgPick':'Choose a picture','db.imgChange':'Replace the picture','db.spotsH':'Click the picture to mark the right place. Up to 5 places.','db.spotSize':'Area size','db.spotS':'Small','db.spotM':'Medium','db.spotL':'Large','db.spotUndo':'Remove the last one','db.spotNone':'No place marked yet.',
 'db.steps':'The steps of the scene','db.step':'Step {n}','db.stepText':'What happens at this step','db.choice':'Choice','db.fb':'What happens after the choice','db.go':'Where the choice leads','db.goEnd':'Good end, the scene succeeded','db.goBad':'A mistake, choose again','db.goStep':'To step {n}','db.choiceAdd':'Another choice','db.stepAdd':'Another step','db.stepRm':'Remove the step',
 'db.back':'The back (the answer)',
 'dr.matchH':'Drag each item from below to its place, or tap an item and then the place.','dr.matchPool':'The items','dr.matchDrop':'Put here','dr.hotH':'Click the right place in the picture.','dr.hotSet':'You marked a place. Click again to change it.','dr.hotKey':'The right place is marked in green.',
 'dr.sceneEnd':'You reached the end of the scene.','dr.sceneWrong':'Not a good idea. Choose again.','dr.sceneAgain':'Start the scene over','dr.cardFlip':'Flip the card','dr.cardKnew':'I knew it','dr.cardNot':'Not yet','dr.cardH':'Think of the answer, then flip the card.',
 'drill:pairs':'Each pair needs an item and what goes with it, 2 to 8 pairs.','drill:img':'A picture is needed (JPEG or PNG).','drill:spots':'Mark at least one place on the picture.','drill:scene':'Each step needs text and at least 2 choices, and at least one choice that goes on.','drill:sceneEnd':'At least one choice must lead to a good end.','drill:card':'Write the back of the card.'});
DB_TYPES.splice(DB_TYPES.indexOf('info'),0,'match','hot','scene','card');
Object.assign(DB_IC,{match:'drag_indicator',hot:'ads_click',scene:'alt_route',card:'style'});
const ACT={sel:null,card:{},scene:{}};

/* ---------------- playing ---------------- */
drillAns=(function(prev){return function(it){const a=R10.dr.a[it.id];
 if(it.t==='match')return Array.isArray(a)&&a.length===it.left.length&&a.every(x=>Number.isInteger(x));
 if(it.t==='hot')return !!(a&&typeof a.x==='number');
 if(it.t==='scene')return !!(ACT.scene[it.id]&&ACT.scene[it.id].end);
 if(it.t==='card')return typeof a==='boolean';
 return prev(it)}})(drillAns);
function actMatchPut(id,slot,ri){const it=drillById(R10.dr.id).items.find(x=>x.id===id);const a=(R10.dr.a[id]||it.left.map(()=>null)).slice();
 for(let k=0;k<a.length;k++)if(a[k]===ri)a[k]=null;if(slot>=0)a[slot]=ri;R10.dr.a[id]=a;ACT.sel=null;render()}
function actMatchSlot(id,slot){if(ACT.sel&&ACT.sel.id===id){actMatchPut(id,slot,ACT.sel.ri);return}
 const a=R10.dr.a[id];if(a&&a[slot]!=null){actMatchPut(id,-1,a[slot])}}
function actPick(id,ri){ACT.sel=ACT.sel&&ACT.sel.id===id&&ACT.sel.ri===ri?null:{id,ri};render()}
function actDrag(e,id,ri){e.dataTransfer.setData('text/plain',id+'|'+ri);e.dataTransfer.effectAllowed='move'}
function actDrop(e,id,slot){e.preventDefault();const [i,ri]=String(e.dataTransfer.getData('text/plain')).split('|');if(i===id&&ri!==undefined)actMatchPut(id,slot,+ri)}
function actHot(e,id){if(R10.dr.res)return;const r=e.currentTarget.getBoundingClientRect();R10.dr.a[id]={x:Math.min(1,Math.max(0,(e.clientX-r.left)/r.width)),y:Math.min(1,Math.max(0,(e.clientY-r.top)/r.height))};render()}
function actScene(id,ci){const it=drillById(R10.dr.id).items.find(x=>x.id===id);const s=ACT.scene[id]||(ACT.scene[id]={cur:0,path:[],fb:'',bad:false,end:false});if(s.end)return;
 const c=it.steps[s.cur].choices[ci];s.path.push(ci);s.fb=c.fb||'';s.bad=c.go==='bad';if(c.go==='end')s.end=true;else if(c.go!=='bad')s.cur=c.go;
 R10.dr.a[id]=s.path.slice();render()}
function actSceneReset(id){delete ACT.scene[id];delete R10.dr.a[id];render()}
function actCard(id,v){R10.dr.a[id]=v;render()}
function actFlip(id){ACT.card[id]=!ACT.card[id];render()}
drillItem=(function(prev){return function(it){if(!['match','hot','scene','card'].includes(it.t))return prev(it);
 const a=R10.dr.a[it.id];const res=R10.dr.res;const done=!!res;const ok=done&&res.res?res.res[it.id]:undefined;const key=done&&res.key?res.key[it.id]:undefined;let body='';
 if(it.t==='match'){const cur=a||it.left.map(()=>null);const used=new Set(cur.filter(x=>x!=null));
  body=`<p class="small muted">${t('dr.matchH')}</p><div class="actmatch">${it.left.map((l,k)=>{const ri=cur[k];const good=key?key[k]:null;
   return `<div class="actrow"><span class="actl" dir="auto">${esc(l)}</span><button type="button" class="actslot ${ri!=null?'full':''} ${done&&key?(ri===good?'ok':'no'):''}" ${done?'disabled':''} ondragover="event.preventDefault()" ondrop="actDrop(event,'${it.id}',${k})" onclick="actMatchSlot('${it.id}',${k})">${ri!=null?`<span dir="auto">${esc(it.right[ri])}</span>`:`<small>${t('dr.matchDrop')}</small>`}${done&&key&&ri!==good?`<small class="actfix" dir="auto">${esc(it.right[good])}</small>`:''}</button></div>`}).join('')}</div>
   ${done?'':`<div class="actpool" aria-label="${t('dr.matchPool')}">${it.right.map((r,ri)=>used.has(ri)?'':`<button type="button" class="actchip ${ACT.sel&&ACT.sel.id===it.id&&ACT.sel.ri===ri?'on':''}" draggable="true" ondragstart="actDrag(event,'${it.id}',${ri})" onclick="actPick('${it.id}',${ri})" dir="auto">${ms('drag_indicator')}${esc(r)}</button>`).join('')}</div>`}`}
 else if(it.t==='hot'){const mark=a?`<i class="acthit" style="left:${a.x*100}%;top:${a.y*100}%"></i>`:'';
  const spots=key&&Array.isArray(key)?key.map(s=>`<i class="actspot" style="left:${s.x*100}%;top:${s.y*100}%;width:${s.r*200}%;padding-top:${s.r*200}%"></i>`).join(''):'';
  body=`<p class="small muted">${t('dr.hotH')}</p><div class="acthot ${done?'done':''}" onclick="actHot(event,'${it.id}')"><img src="${esc(it.img)}" alt="${esc(it.q)}" draggable="false">${spots}${mark}</div>${a&&!done?`<p class="small muted">${t('dr.hotSet')}</p>`:''}${spots?`<p class="small muted">${t('dr.hotKey')}</p>`:''}`}
 else if(it.t==='scene'){const s=ACT.scene[it.id]||{cur:0,path:[],fb:'',bad:false,end:false};const st=it.steps[s.cur];
  const trail=[];{let c=0;for(const ci of s.path){const ch=it.steps[c]&&it.steps[c].choices[ci];if(!ch)break;trail.push(`<li class="${ch.go==='bad'?'bad':''}"><span dir="auto">${esc(ch.c)}</span>${ch.fb?`<small dir="auto">${esc(ch.fb)}</small>`:''}</li>`);if(ch.go!=='bad'&&ch.go!=='end')c=ch.go}}
  body=`${trail.length?`<ol class="acttrail">${trail.join('')}</ol>`:''}
   ${s.end?`<div class="okbox">${ms('flag',1)}<span>${t('dr.sceneEnd')}</span></div>`:`<div class="actstep"><p dir="auto">${esc(st.text)}</p>${s.bad?`<div class="warnbox">${ms('undo',1)}<span>${t('dr.sceneWrong')}</span></div>`:''}
    <div class="r10opts">${st.choices.map((c,ci)=>`<button type="button" class="r10opt" ${done?'disabled':''} onclick="actScene('${it.id}',${ci})"><span dir="auto">${esc(c.c)}</span></button>`).join('')}</div></div>`}
   ${!done&&s.path.length?`<button type="button" class="btn sm ghost" onclick="actSceneReset('${it.id}')">${ms('restart_alt')}${t('dr.sceneAgain')}</button>`:''}`}
 else if(it.t==='card'){const f=ACT.card[it.id]||done;
  body=`<p class="small muted">${t('dr.cardH')}</p><button type="button" class="actcard ${f?'flip':''}" onclick="actFlip('${it.id}')" aria-label="${t('dr.cardFlip')}"><span class="front" dir="auto">${esc(it.q)}</span><span class="back" dir="auto">${esc(it.back)}</span></button>
   ${f&&!done?`<div class="r10tf"><button type="button" class="btn ${a===true?'':'line'}" onclick="actCard('${it.id}',true)">${ms('check')}${t('dr.cardKnew')}</button><button type="button" class="btn ${a===false?'':'line'}" onclick="actCard('${it.id}',false)">${ms('replay')}${t('dr.cardNot')}</button></div>`:''}`}
 if(it.body)body=`<div class="r10dtext" dir="auto">${esc(it.body)}</div>`+body;
 const after=done&&ok!==undefined?`<div class="${ok?'okbox':'warnbox'}">${ms(ok?'check_circle':'cancel',1)}<span>${t(ok?'dr.right':'dr.wrong')}</span></div>`:'';
 return `<div class="r10ditem t-${it.t}"><h2 dir="auto">${esc(it.t==='card'?t('db.t.card'):it.q)}</h2>${body}${after}</div>`}})(drillItem);
/* a new try starts the scenes and cards over */
drillOpen=(function(prev){return function(){ACT.scene={};ACT.card={};ACT.sel=null;return prev.apply(this,arguments)}})(drillOpen);

/* ---------------- building ---------------- */
const SPOT_R={s:.05,m:.08,l:.12};
dbAdd=(function(prev){return function(ty){if(!['match','hot','scene','card'].includes(ty))return prev(ty);dbKeep();
 const it={t:ty,q:'',body:''};if(ty==='match')it.pairs=[['',''],['','']];if(ty==='hot'){it.img='';it.ar=1;it.key=[];it.size='m'}
 if(ty==='scene')it.steps=[{text:'',choices:[{c:'',fb:'',go:'end'},{c:'',fb:'',go:'bad'}]}];if(ty==='card')it.back='';
 R10.db.items.push(it);render();setTimeout(()=>{const e=$('dbq'+(R10.db.items.length-1));if(e){e.focus();e.scrollIntoView({block:'center'})}},30)}})(dbAdd);
dbKeep=(function(prev){return function(){prev();const b=R10.db;if(!b)return;b.items.forEach((it,i)=>{
 if(it.t==='match')it.pairs=it.pairs.map((p,k)=>[($('dbpl'+i+'_'+k)||{}).value??p[0],($('dbpr'+i+'_'+k)||{}).value??p[1]]);
 if(it.t==='card'&&$('dbbk'+i))it.back=$('dbbk'+i).value;
 if(it.t==='scene')it.steps.forEach((st,k)=>{const x=$('dbst'+i+'_'+k);if(x)st.text=x.value;st.choices.forEach((c,m)=>{const id=i+'_'+k+'_'+m;
  if($('dbsc'+id))c.c=$('dbsc'+id).value;if($('dbsf'+id))c.fb=$('dbsf'+id).value;const g=$('dbsg'+id);if(g)c.go=g.value==='end'||g.value==='bad'?g.value:+g.value})})})}})(dbKeep);
function dbPairAdd(i){dbKeep();const it=R10.db.items[i];if(it.pairs.length<8)it.pairs.push(['','']);render()}
function dbPairRm(i,k){dbKeep();const it=R10.db.items[i];if(it.pairs.length>2)it.pairs.splice(k,1);render()}
function dbImg(i){const inp=document.createElement('input');inp.type='file';inp.accept='image/jpeg,image/png';inp.onchange=async()=>{const f=inp.files[0];if(!f)return;
 try{const url=await picShrink(f);const im=new Image();im.onload=()=>{dbKeep();const it=R10.db.items[i];it.img=url;it.ar=im.height/im.width;it.key=[];render()};im.src=url}catch(e){toast(t('drill:img'))}};inp.click()}
function dbSpot(e,i){dbKeep();const it=R10.db.items[i];if((it.key||[]).length>=5)return;const r=e.currentTarget.getBoundingClientRect();
 it.key=[...(it.key||[]),{x:+((e.clientX-r.left)/r.width).toFixed(4),y:+((e.clientY-r.top)/r.height).toFixed(4),r:SPOT_R[it.size||'m']}];render()}
function dbSpotUndo(i){dbKeep();R10.db.items[i].key.pop();render()}
function dbStepAdd(i){dbKeep();const it=R10.db.items[i];if(it.steps.length<10)it.steps.push({text:'',choices:[{c:'',fb:'',go:'end'},{c:'',fb:'',go:'bad'}]});render()}
function dbStepRm(i,k){dbKeep();const it=R10.db.items[i];if(it.steps.length<2)return;it.steps.splice(k,1);
 it.steps.forEach(st=>st.choices.forEach(c=>{if(Number.isInteger(c.go)){if(c.go===k)c.go='bad';else if(c.go>k)c.go--}}));render()}
function dbChoiceAdd(i,k){dbKeep();const st=R10.db.items[i].steps[k];if(st.choices.length<4)st.choices.push({c:'',fb:'',go:'bad'});render()}
function dbChoiceRm(i,k,m){dbKeep();const st=R10.db.items[i].steps[k];if(st.choices.length>2)st.choices.splice(m,1);render()}
dbItem=(function(prev){return function(it,i){if(!['match','hot','scene','card'].includes(it.t))return prev(it,i);const n=R10.db.items.length;
 const qLab=t({match:'db.qMatch',hot:'db.qHot',scene:'db.qScene',card:'db.qCard'}[it.t]);let extra='';
 if(it.t!=='card')extra+=`<label for="dbb${i}">${t('db.bodyQ')}</label><textarea id="dbb${i}" rows="2" dir="auto" maxlength="4000">${esc(it.body||'')}</textarea>`;
 if(it.t==='match')extra+=`<label>${t('db.pairs')}</label><div class="actpairs">${it.pairs.map((p,k)=>`<div class="actpair"><input id="dbpl${i}_${k}" dir="auto" maxlength="200" placeholder="${t('db.pairL')}" value="${esc(p[0])}"><span class="ms">sync_alt</span><input id="dbpr${i}_${k}" dir="auto" maxlength="200" placeholder="${t('db.pairR')}" value="${esc(p[1])}"><button type="button" class="icon-btn" ${it.pairs.length<3?'disabled':''} onclick="dbPairRm(${i},${k})" aria-label="${t('db.rm')}">${ms('close')}</button></div>`).join('')}</div>
  ${it.pairs.length<8?`<button type="button" class="btn sm line" onclick="dbPairAdd(${i})">${ms('add')}${t('db.pairAdd')}</button>`:''}`;
 if(it.t==='hot')extra+=`<label>${t('db.img')}</label>${it.img?`<p class="small muted">${t('db.spotsH')}</p><div class="acthot build" onclick="dbSpot(event,${i})"><img src="${esc(it.img)}" alt="" draggable="false">${(it.key||[]).map(s=>`<i class="actspot" style="left:${s.x*100}%;top:${s.y*100}%;width:${s.r*200}%;padding-top:${s.r*200}%"></i>`).join('')}</div>
   <div class="actbar"><span class="small muted">${t('db.spotSize')}</span><div class="seg">${['s','m','l'].map(z=>`<button type="button" class="${(it.size||'m')===z?'on':''}" onclick="dbKeep();R10.db.items[${i}].size='${z}';render()">${t('db.spot'+z.toUpperCase())}</button>`).join('')}</div>
   ${(it.key||[]).length?`<button type="button" class="btn sm ghost" onclick="dbSpotUndo(${i})">${ms('undo')}${t('db.spotUndo')}</button>`:`<span class="small muted">${t('db.spotNone')}</span>`}</div>`:''}
  <button type="button" class="btn sm line" onclick="dbImg(${i})">${ms('add_photo_alternate')}${t(it.img?'db.imgChange':'db.imgPick')}</button>`;
 if(it.t==='scene')extra+=`<label>${t('db.steps')}</label>${it.steps.map((st,k)=>`<div class="actbstep"><div class="actbsh"><b>${t('db.step',{n:k+1})}</b>${it.steps.length>1?`<button type="button" class="btn sm ghost" onclick="dbStepRm(${i},${k})">${ms('delete')}${t('db.stepRm')}</button>`:''}</div>
   <label for="dbst${i}_${k}">${t('db.stepText')}</label><textarea id="dbst${i}_${k}" rows="2" dir="auto" maxlength="1000">${esc(st.text)}</textarea>
   ${st.choices.map((c,m)=>{const id=i+'_'+k+'_'+m;return `<div class="actbch"><div class="grid2"><div><label for="dbsc${id}">${t('db.choice')} ${m+1}</label><input id="dbsc${id}" dir="auto" maxlength="200" value="${esc(c.c)}"></div>
    <div><label for="dbsg${id}">${t('db.go')}</label><select id="dbsg${id}">${opt('end',t('db.goEnd'),c.go==='end')}${opt('bad',t('db.goBad'),c.go==='bad')}${it.steps.map((_,z)=>z===k?'':opt(String(z),t('db.goStep',{n:z+1}),c.go===z)).join('')}</select></div></div>
    <label for="dbsf${id}">${t('db.fb')}</label><input id="dbsf${id}" dir="auto" maxlength="600" value="${esc(c.fb)}">${st.choices.length>2?`<button type="button" class="btn sm ghost" onclick="dbChoiceRm(${i},${k},${m})">${ms('close')}${t('db.rm')}</button>`:''}</div>`}).join('')}
   ${st.choices.length<4?`<button type="button" class="btn sm line" onclick="dbChoiceAdd(${i},${k})">${ms('add')}${t('db.choiceAdd')}</button>`:''}</div>`).join('')}
  ${it.steps.length<10?`<button type="button" class="btn sm line" onclick="dbStepAdd(${i})">${ms('add')}${t('db.stepAdd')}</button>`:''}`;
 if(it.t==='card')extra+=`<label for="dbbk${i}">${t('db.back')}</label><textarea id="dbbk${i}" rows="3" dir="auto" maxlength="1000">${esc(it.back||'')}</textarea>`;
 return `<fieldset class="panel glass r10dbi"><legend>${ms(DB_IC[it.t])}${t('db.n',{n:i+1})} · ${t('db.t.'+it.t)}</legend>
  <label for="dbq${i}">${qLab}</label><input id="dbq${i}" dir="auto" maxlength="500" value="${esc(it.q||'')}">${extra}
  <div class="r10dbi-b"><button type="button" class="btn sm ghost" ${i===0?'disabled':''} onclick="dbMove(${i},-1)" aria-label="${t('dr.up')}">${ms('arrow_upward')}</button><button type="button" class="btn sm ghost" ${i===n-1?'disabled':''} onclick="dbMove(${i},1)" aria-label="${t('dr.down')}">${ms('arrow_downward')}</button><button type="button" class="btn sm ghost" onclick="dbRm(${i})">${ms('delete')}${t('db.rm')}</button></div></fieldset>`}})(dbItem);
/* saving and editing carry the new fields */
drillSave=async function(){dbKeep();const b=R10.db;const c=$('dbC');if(c)b.cat=c.value;
 const items=b.items.map(it=>{const x={t:it.t,q:String(it.q||'').trim()};if(it.id)x.id=it.id;if(String(it.body||'').trim())x.body=String(it.body).trim();
  if(['one','many','order'].includes(it.t))x.opts=r10Lines(it.opts);
  if(it.t==='one')x.key=typeof it.key==='number'?it.key:null;if(it.t==='many')x.key=Array.isArray(it.key)?it.key.filter(k=>k<x.opts.length):[];
  if(it.t==='tf')x.key=it.key!==false;if(it.t==='text')x.key=r10Lines(it.key);
  if(it.t==='match')x.pairs=it.pairs.map(p=>[String(p[0]).trim(),String(p[1]).trim()]).filter(p=>p[0]||p[1]);
  if(it.t==='hot'){x.img=it.img;x.ar=it.ar;x.key=it.key||[]}
  if(it.t==='scene')x.steps=it.steps.map(st=>({text:String(st.text).trim(),choices:st.choices.map(c=>({c:String(c.c).trim(),fb:String(c.fb).trim(),go:c.go}))}));
  if(it.t==='card')x.back=String(it.back||'').trim();return x});
 const drill={kind:b.kind,cat:b.cat,title:String(b.title||'').trim(),desc:String(b.desc||'').trim(),items};if(b.id)drill.id=b.id;
 let j={};try{await SRV.flush();const r=await SRV.api('/api/drill',{method:'POST',body:JSON.stringify({drill})});j=await r.json()}catch(e){j={error:'srv.offline'}}
 if(!j.ok){b.bad=Number.isInteger(j.item)?j.item:null;b.err=dbErrText(j.error,b.bad);render();const e=b.bad!=null?document.querySelectorAll('.r10dbi')[b.bad]:$('dbErr');if(e)e.scrollIntoView({block:'center'});return}
 b.bad=null;if(j.D)SRV.got(j);R10.db=null;toast(t('db.saved'));render();scrollTo(0,0)};
/* a problem in one item says which item, and what is missing there */
Object.assign(I18N.he,{'db.errAt':'פריט {n}: {x}','dbk.one':'מסמנים את התשובה הנכונה.','dbk.many':'מסמנים לפחות תשובה נכונה אחת.','dbk.tf':'בוחרים נכון או לא נכון.','dbk.text':'כותבים לפחות תשובה אחת שמתקבלת (עד 5, אחת בכל שורה).','dbk.opts':'כותבים בין 2 ל-8 תשובות, אחת בכל שורה.','dbk.textQ':'כותבים את השאלה.'});
Object.assign(I18N.en,{'db.errAt':'Item {n}: {x}','dbk.one':'Mark the right answer.','dbk.many':'Mark at least one right answer.','dbk.tf':'Choose true or false.','dbk.text':'Write at least one accepted answer (up to 5, one per line).','dbk.opts':'Write 2 to 8 answers, one per line.','dbk.textQ':'Write the question.'});
function dbErrText(code,i){const it=i!=null&&R10.db&&R10.db.items[i];if(!it)return t(code||'srv.saveFail');
 const m=code==='drill:key'&&I18N.en['dbk.'+it.t]?t('dbk.'+it.t):code==='drill:opts'?t('dbk.opts'):code==='drill:text'?t('dbk.textQ'):t(code);return t('db.errAt',{n:i+1,x:m})}
dbItem=(function(prev){return function(it,i){const h=prev(it,i);return R10.db&&R10.db.bad===i?h.replace('<fieldset class="panel glass r10dbi"','<fieldset class="panel glass r10dbi dbbad"'):h}})(dbItem);
(function(){const s=document.createElement('style');s.textContent=`.r10dbi.dbbad{border-color:var(--danger,#b42318)!important;box-shadow:0 0 0 3px color-mix(in srgb,var(--danger,#b42318) 18%,transparent)}`;document.head.appendChild(s)})();
drillEdit=async function(id){let j={};try{const r=await SRV.api('/api/drill/'+encodeURIComponent(id)+'/edit');j=await r.json()}catch(e){toast(t('srv.offline'));return}
 if(!j.ok){toast(t('drill:perm'));return}const d=j.drill;R10.dr=null;
 R10.db={id:d.id,kind:d.kind,cat:d.cat,title:d.title,desc:d.desc||'',items:d.items.map(it=>{const x={id:it.id,t:it.t,q:it.q,body:it.body||'',opts:(it.opts||[]).join('\n'),key:it.t==='text'?(it.key||[]).join('\n'):it.key};
  if(it.t==='match')x.pairs=it.left.map((l,k)=>[l,it.right[(it.key||[])[k]]??'']);
  if(it.t==='hot'){x.img=it.img;x.ar=it.ar;x.key=it.key||[];x.size='m'}
  if(it.t==='scene')x.steps=JSON.parse(JSON.stringify(it.steps||[]));if(it.t==='card')x.back=it.back||'';if(it.t==='text'&&it.wrong)x.wrong=it.wrong;return x}),err:''};
 if(S.site!=='learn')go('learn');else render();scrollTo(0,0)};
(function(){const s=document.createElement('style');s.textContent=`
.actmatch{display:flex;flex-direction:column;gap:8px;margin:10px 0}
.actrow{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1.2fr);gap:10px;align-items:stretch}
.actl{display:flex;align-items:center;padding:10px 14px;border-radius:12px;background:var(--soft);border:1px solid var(--line);font-weight:500}
.actslot{display:flex;flex-direction:column;justify-content:center;align-items:flex-start;gap:2px;min-height:46px;padding:8px 14px;border-radius:12px;border:2px dashed var(--line);background:transparent;color:var(--text);text-align:start}
.actslot small{color:var(--muted)}.actslot.full{border-style:solid;border-color:var(--primary);background:color-mix(in srgb,var(--primary) 8%,transparent)}
.actslot.ok{border-color:var(--ok,#146f45)}.actslot.no{border-color:var(--danger,#b42318)}.actslot .actfix{color:var(--ok,#146f45)}
.actpool{display:flex;flex-wrap:wrap;gap:8px;padding:12px;border-radius:14px;background:var(--soft);border:1px solid var(--line)}
.actchip{display:inline-flex;align-items:center;gap:6px;padding:8px 12px;border-radius:999px;border:1px solid var(--line);background:var(--field);color:var(--text);cursor:grab;font-size:14px}
.actchip .ms{font-size:18px;color:var(--muted)}.actchip.on{border-color:var(--primary);box-shadow:0 0 0 3px color-mix(in srgb,var(--primary) 25%,transparent)}
.acthot{position:relative;display:block;max-width:min(100%,720px);margin:10px 0;cursor:crosshair;border-radius:12px;overflow:hidden;border:1px solid var(--line);line-height:0}
.acthot.done{cursor:default}.acthot img{width:100%;height:auto;display:block;user-select:none}
.acthit,.actspot{position:absolute;transform:translate(-50%,-50%);border-radius:50%;pointer-events:none}
.acthit{width:22px;height:22px;border:3px solid #fff;background:var(--primary);box-shadow:0 0 0 2px var(--primary),0 2px 8px rgba(0,0,0,.4)}
.actspot{height:0;border:3px solid #22a06b;background:rgba(34,160,107,.18)}
.actbar{display:flex;flex-wrap:wrap;gap:10px;align-items:center;margin:4px 0 10px}
.actstep p{font-size:15.5px;line-height:1.6;margin:6px 0 10px}
.acttrail{list-style:none;padding:0;margin:0 0 12px;display:flex;flex-direction:column;gap:6px;border-inline-start:3px solid var(--primary);padding-inline-start:12px}
.acttrail li{display:flex;flex-direction:column;font-size:14px}.acttrail li small{color:var(--muted)}.acttrail li.bad{opacity:.75}.acttrail li.bad span{text-decoration:line-through}
.actcard{position:relative;display:grid;width:100%;min-height:170px;margin:10px 0;border-radius:18px;border:1px solid var(--line);background:var(--soft);perspective:900px;cursor:pointer;padding:0}
.actcard span{grid-area:1/1;display:flex;align-items:center;justify-content:center;padding:22px;font-size:19px;font-weight:600;line-height:1.5;backface-visibility:hidden;transition:transform .45s}
.actcard .back{transform:rotateY(180deg);color:var(--primary)}.actcard.flip .front{transform:rotateY(180deg)}.actcard.flip .back{transform:rotateY(0)}
.actpairs{display:flex;flex-direction:column;gap:8px;margin:4px 0 8px}.actpair{display:grid;grid-template-columns:1fr auto 1fr auto;gap:8px;align-items:center}
.actpair .ms{color:var(--muted)}
.actbstep{border:1px solid var(--line);border-radius:14px;padding:12px;margin:8px 0;background:var(--soft)}
.actbsh{display:flex;justify-content:space-between;align-items:center;gap:8px}.actbch{border-top:1px dashed var(--line);margin-top:10px;padding-top:6px}
@media (prefers-reduced-motion:reduce){.actcard span{transition:none}}
`;document.head.appendChild(s)})();

/* written answers: the answers that were marked wrong lately, and accepting one with a tap (the checker learns from it) */
Object.assign(I18N.he,{'db.wrongT':'תשובות שנפסלו לאחרונה','db.wrongH':'הבודק כבר מקבל סדר מילים אחר, אותיות שימוש ושגיאת כתיב קטנה. תשובה נכונה שנפסלה: לוחצים עליה, והיא נוספת לתשובות שמתקבלות.','db.wrongN':'{n} פעמים','db.max5':'אפשר עד 5 תשובות שמתקבלות.','db.textKeyH':'הבודק מקבל גם סדר מילים אחר, אותיות שימוש (ה, ו, ב, ל), שגיאת כתיב קטנה ותשובה קצת יותר ארוכה שכוללת את התשובה.'});
Object.assign(I18N.en,{'db.wrongT':'Answers marked wrong lately','db.wrongH':'The checker already accepts another word order, Hebrew prefix letters and a small typo. A right answer that was marked wrong: tap it, and it is added to the accepted answers.','db.wrongN':'{n} times','db.max5':'Up to 5 accepted answers.','db.textKeyH':'The checker also accepts another word order, Hebrew prefix letters, a small typo, and a slightly longer answer that includes the answer.'});
function dbAcceptWrong(i,k){dbKeep();const it=R10.db.items[i];const w=(it.wrong||[])[k];if(!w)return;const lines=r10Lines(it.key);if(lines.length>=5){toast(t('db.max5'));return}
 lines.push(w[0]);it.key=lines.join('\n');it.wrong.splice(k,1);render()}
dbItem=(function(prev){return function(it,i){let h=prev(it,i);if(it.t!=='text'||!(it.wrong||[]).length)return h;
 const box=`<div class="actwrong"><b>${t('db.wrongT')}</b><p class="small muted">${t('db.wrongH')}</p><div class="fixchips">${it.wrong.map((w,k)=>`<button type="button" class="chip" dir="auto" onclick="dbAcceptWrong(${i},${k})">${ms('add')}${esc(w[0])} <small>${t('db.wrongN',{n:w[1]})}</small></button>`).join('')}</div></div>`;
 return h.replace(/(<div class="r10dbi-b">)/,box+'$1')}})(dbItem);
(function(){const s=document.createElement('style');s.textContent=`.actwrong{margin:12px 0 4px;padding:10px 12px;border-radius:12px;border:1px dashed var(--line);background:var(--soft)}.actwrong b{font-size:14px}.actwrong .chip{display:inline-flex;align-items:center;gap:4px}.actwrong .chip .ms{font-size:16px;color:var(--primary)}.actwrong .chip small{color:var(--muted)}`;document.head.appendChild(s)})();
