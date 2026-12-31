/* ================= Learning that stays =================
   For the new person: an active guide (a guess before, the next step guessed, questions after with "how sure"),
   a short daily review mixed across topics, the skills ladder with a fourth step, and "teach the next one".
   For the mentor: what to check today (confident mistakes, ready for the next stage, what the group misses) and a
   checklist before someone's first day. The server checks every answer and keeps the schedule (app/learn.py). */
Object.assign(I18N.he,{
 'lv.next':'הדבר הבא','lv.start':'להתחיל','lv.review':'חזרה של היום','lv.reviewN':'{n} שאלות על מה שלמדת, מעורבבות מכמה נושאים. בערך {m} דקות.',
 'lv.reviewNone':'אין היום שאלות לחזרה. מה שתסיים בחפיפה יחזור לכאן מחר.','lv.reviewGo':'לחזרה','lv.skills':'המיומנויות שלי','lv.skillsAll':'כל המיומנויות',
 'lv.flags':'כדאי לחזק','lv.flagMine':'ענית בביטחון מלא, והתשובה לא הייתה נכונה. השאלה תחזור מחר, והחונך שלך יעבור עליה איתך.',
 'lv.why':'למה ככה','lv.whyReview':'שליפה מהזיכרון במרווחי זמן נשמרת טוב יותר מקריאה חוזרת.',
 'lv.whyPre':'ניחוש לפני הקריאה, גם כשהוא שגוי, עוזר לזכור את התשובה כשמגיעים אליה.','lv.whyPred':'לנחש את השלב הבא לפני שרואים אותו מכריח לחשוב, במקום לגלול.',
 'lv.whyConf':'"כמה אתה בטוח" מפריד בין ניחוש מוצלח לבין ידע, ומסמן טעויות שעונים עליהן בביטחון.',
 'lv.whyMix':'ערבוב נושאים מלמד לזהות איזה פתרון מתאים לאיזו תקלה, ולא רק לזכור את הפתרון.',
 'lv.whySkill':'קודם רואים איך עושים, אחר כך עושים עם עזרה, והעזרה יורדת עד שעושים לבד.','lv.whyTeach':'מי שלומד כדי ללמד מארגן את הידע טוב יותר.',
 'lv.ph0':'לפני שקוראים','lv.ph1':'המדריך','lv.ph2':'אחרי','lv.preLead':'שאלה לפני הקריאה. לא בודקים אותך כאן, זה רק ניחוש.','lv.toRead':'לקריאה',
 'lv.predQ':'מה לדעתך השלב הבא?','lv.predOk':'נכון.','lv.predNo':'השלב הבא הוא:','lv.readDone':'סיימתי לקרוא','lv.postLead':'שאלה {a} מתוך {b} אחרי הקריאה',
 'lv.again':'חזרנו לשאלה מההתחלה. ','lv.conf':'כמה אתה בטוח?','lv.c.guess':'ניחוש','lv.c.sure':'די בטוח','lv.c.certain':'בטוח לגמרי','lv.c.certainH':'טעות כאן תסומן לחונך',
 'lv.ok':'נכון.','lv.okGuess':'נכון. ניחשת, אז השאלה תחזור מחר כדי לוודא.','lv.okSure':'נכון. השאלה תחזור לחזרה קצרה בעוד כמה ימים.',
 'lv.bad':'לא נכון, וזה בסדר. השאלה תחזור מחר.','lv.badSure':'טעות בביטחון מלא. היא נשלחה לחונך שלך, והשאלה תחזור מחר.',
 'lv.nextQ':'לשאלה הבאה','lv.finish':'סיום','lv.passed':'הפריט נסגר. השאלות שלו יחזרו אליך בחזרות הקרובות.',
 'lv.notPassed':'הפריט עוד פתוח. השאלות שלא הצלחת חוזרות מחר, ואפשר לנסות שוב אחרי קריאה נוספת.','lv.back':'החפיפה שלי',
 'lv.revTitle':'חזרה יומית','lv.revLead':'שאלות מכמה נושאים, מעורבבות.','lv.revDone':'סיימת להיום.','lv.sum':'סיכום','lv.guide':'המדריך: {x}',
 'lv.in':'חוזר {x}','lv.tomorrow':'מחר','lv.inDays':'בעוד {n} ימים',
 'lv.l.saw':'צפיתי','lv.l.assist':'עשיתי בליווי','lv.l.done':'עושה לבד','lv.l.teach':'מלמד אחרים','lv.skillLead':'כל מיומנות עוברת 4 שלבים. החונך או מנהל מסמנים שלב.',
 'lv.skillNext':'הבא בתור: {x}, "{l}".','lv.noSkills':'בחפיפה שלך אין עדיין מיומנויות שהחונך מאשר.',
 'lv.teach':'ללמד את מי שבא אחריך','lv.teachLead':'מה שתכתוב כאן נשאר לעובד הבא, וזה גם הדרך הטובה לבדוק שהבנת.',
 'lv.t.new':'מדריך חדש','lv.t.newH':'על משהו שלמדת ועוד אין עליו מדריך','lv.t.fix':'שיפור מדריך קיים','lv.t.fixH':'שלב שהיה לא ברור כשקראת',
 'lv.t.video':'סרטון קצר','lv.t.videoH':'עד 2 דקות, מצולם בטלפון',
 'lv.m.title':'מה לבדוק היום','lv.m.flags':'טעויות בביטחון מלא','lv.m.flagsNone':'אין טעויות בביטחון מלא.','lv.m.picked':'בחר: "{x}"','lv.m.seen':'עברנו על זה',
 'lv.m.ready':'מוכנים לשלב הבא','lv.m.readyRow':'{n} סיים את "{s}"','lv.m.miss':'מה הקבוצה מפספסת','lv.m.missRow':'{n} טעויות',
 'lv.m.teach':'מלמד אחרים','lv.m.prep':'לפני היום הראשון של {n}',
 'lv.p.access':'משתמש, סיסמה והרשאות מוכנים','lv.p.equipment':'ציוד ועמדה מוכנים','lv.p.first':'יודע מה עושים ביום הראשון, שעה אחרי שעה',
 'lv.p.buddy':'ותיק שיושב לידו בשבוע הראשון','lv.p.welcome':'הודעת ברוכים הבאים לצוות',
 'lv.dom':'איפה אני עומד','lv.domLead':'לפי התשובות בחזרות ובשאלות אחרי הקריאה.','lv.domRight':'{p}% נכון · {n} תשובות','lv.other':'כללי',
 'nts.sureWrong':'{n} ענה בביטחון מלא תשובה לא נכונה ב-"{x}"'});
Object.assign(I18N.en,{
 'lv.next':'Next up','lv.start':'Start','lv.review':'Today\'s review','lv.reviewN':'{n} questions on what you learned, mixed across topics. About {m} minutes.',
 'lv.reviewNone':'No review questions today. What you finish in onboarding comes back here tomorrow.','lv.reviewGo':'Review','lv.skills':'My skills','lv.skillsAll':'All skills',
 'lv.flags':'Worth another look','lv.flagMine':'You answered as certain, and the answer was wrong. The question comes back tomorrow, and your mentor will go over it with you.',
 'lv.why':'Why','lv.whyReview':'Recalling from memory at spaced times stays longer than reading again.',
 'lv.whyPre':'A guess before reading, even a wrong one, helps you remember the answer when you reach it.','lv.whyPred':'Guessing the next step before you see it makes you think instead of scrolling.',
 'lv.whyConf':'"How sure are you" tells a lucky guess from knowing, and marks mistakes made with confidence.',
 'lv.whyMix':'Mixing topics teaches which fix fits which problem, not only the fix itself.',
 'lv.whySkill':'First you watch, then you do it with help, and the help goes away until you do it alone.','lv.whyTeach':'Learning in order to teach organizes what you know.',
 'lv.ph0':'Before reading','lv.ph1':'The guide','lv.ph2':'After','lv.preLead':'A question before reading. It is not graded, only a guess.','lv.toRead':'Read',
 'lv.predQ':'What do you think the next step is?','lv.predOk':'Right.','lv.predNo':'The next step is:','lv.readDone':'Done reading','lv.postLead':'Question {a} of {b} after reading',
 'lv.again':'Back to the first question. ','lv.conf':'How sure are you?','lv.c.guess':'A guess','lv.c.sure':'Fairly sure','lv.c.certain':'Certain','lv.c.certainH':'A mistake here goes to your mentor',
 'lv.ok':'Right.','lv.okGuess':'Right. It was a guess, so it comes back tomorrow to make sure.','lv.okSure':'Right. It comes back for a short review in a few days.',
 'lv.bad':'Not right, and that is fine. It comes back tomorrow.','lv.badSure':'A mistake made as certain. It went to your mentor, and the question comes back tomorrow.',
 'lv.nextQ':'Next question','lv.finish':'Finish','lv.passed':'The item is closed. Its questions come back in your next reviews.',
 'lv.notPassed':'The item is still open. The questions you missed come back tomorrow, and you can try again after another read.','lv.back':'My onboarding',
 'lv.revTitle':'Daily review','lv.revLead':'Questions from a few topics, mixed.','lv.revDone':'Done for today.','lv.sum':'Summary','lv.guide':'The guide: {x}',
 'lv.in':'Back {x}','lv.tomorrow':'tomorrow','lv.inDays':'in {n} days',
 'lv.l.saw':'Watched','lv.l.assist':'Did it with help','lv.l.done':'Does it alone','lv.l.teach':'Teaches others','lv.skillLead':'Each skill goes through 4 steps. The mentor or a manager marks a step.',
 'lv.skillNext':'Next: {x}, "{l}".','lv.noSkills':'Your onboarding has no skills for the mentor to sign off yet.',
 'lv.teach':'Teach the one who comes after you','lv.teachLead':'What you write here stays for the next new person, and it is also a good check that you understood.',
 'lv.t.new':'A new guide','lv.t.newH':'On something you learned that has no guide yet','lv.t.fix':'Improve a guide','lv.t.fixH':'A step that was unclear when you read it',
 'lv.t.video':'A short video','lv.t.videoH':'Up to 2 minutes, shot on a phone',
 'lv.m.title':'What to check today','lv.m.flags':'Mistakes made as certain','lv.m.flagsNone':'No mistakes made as certain.','lv.m.picked':'Picked: "{x}"','lv.m.seen':'We went over it',
 'lv.m.ready':'Ready for the next stage','lv.m.readyRow':'{n} finished "{s}"','lv.m.miss':'What the group misses','lv.m.missRow':'{n} mistakes',
 'lv.m.teach':'Teaches others','lv.m.prep':'Before {n}\'s first day',
 'lv.p.access':'User, password and permissions are ready','lv.p.equipment':'Equipment and desk are ready','lv.p.first':'Knows what happens on day one, hour by hour',
 'lv.p.buddy':'A senior colleague sits nearby in the first week','lv.p.welcome':'A welcome message to the team',
 'lv.dom':'Where I stand','lv.domLead':'From the answers in reviews and in the questions after reading.','lv.domRight':'{p}% right · {n} answers','lv.other':'General',
 'nts.sureWrong':'{n} answered "{x}" as certain, and it was wrong'});
NOTE_ICON.sureWrong='priority_high';

let LV={v:null};
const lvQ=id=>(D.quiz||{})[id]||[];
const lvL=()=>S.L==='he'?'he':'en';
const lvMine=uid=>((D.learn||{})[uid])||{};
const lvWhy=k=>`<div class="lvwhy">${ms('science')}<span>${t(k)}</span></div>`;
const lvItem=(uid,id)=>pathItems(uid).find(x=>x.id===id);
const lvCat=c=>!c?'':typeof c.name==='object'?(c.name[S.L]||c.name.en||c.name.he||''):(c.name||'');
function lvDue(uid){const q=lvMine(uid).q||{};const now=Date.now()/1000;
 let ids=Object.keys(q).filter(k=>(q[k].due||0)<=now&&lvQ(k.split(':')[0])[+k.split(':')[1]]&&lvItem(uid,k.split(':')[0]));
 ids.sort(()=>Math.random()-.5).sort((a,b)=>(q[a].box||0)-(q[b].box||0));
 const out=[];let last=null;while(ids.length&&out.length<5){const k=ids.find(x=>x.split(':')[0]!==last)||ids[0];ids.splice(ids.indexOf(k),1);out.push(k);last=k.split(':')[0]}return out}
function lvGo(v,extra){LV=Object.assign({v},extra||{});S.site='path';S.post=null;render();scrollTo(0,0)}
function lvAnswer(item,i,pick,conf){return SRV.api('/api/learn/answer',{method:'POST',body:JSON.stringify({item,i,pick,conf})}).then(r=>r.json()).then(j=>{if(j.D)SRV.apply(j.D,j.v);return j})}
function lvPost(path,body){return SRV.api(path,{method:'POST',body:JSON.stringify(body)}).then(r=>r.json()).then(j=>{if(j.D)SRV.apply(j.D,j.v);render();return j}).catch(()=>toast(t('srv.offline')))}
function lvOpts(opts,st,cb){return `<div class="lvopts">${opts.map((o,i)=>`<button type="button" class="lvopt ${st.right!=null?(i===st.right?'right':i===st.pick?'wrong':''):st.pick===i?'pick':''}" ${st.lock?'disabled':''} onclick="${cb}(${i})"><span class="k">${'אבגדה'[i]&&S.L==='he'?'אבגדה'[i]:'ABCDE'[i]}</span><span dir="auto">${esc(o)}</span></button>`).join('')}</div>`}
function lvConf(cb){return `<div class="small muted" style="margin-top:12px">${t('lv.conf')}</div><div class="lvconf">${['guess','sure','certain'].map(k=>`<button type="button" onclick="${cb}('${k}')">${t('lv.c.'+k)}${k==='certain'?`<small>${t('lv.c.certainH')}</small>`:''}</button>`).join('')}</div>`}
function lvFb(j,conf){const ok=j.ok;const k=ok?(conf==='guess'?'lv.okGuess':conf==='sure'?'lv.okSure':'lv.ok'):(conf==='certain'?'lv.badSure':'lv.bad');
 return `<div class="lvfb ${ok?'ok':'bad'}">${ms(ok?'check_circle':'error')}<span>${t(k)}</span></div>`}
function lvBack(){return `<button class="btn line" onclick="LV={v:null};render()">${ms(S.L==='he'?'arrow_forward':'arrow_back')}${t('lv.back')}</button>`}

/* ---------- the active guide ---------- */
function lvRead(id){const u=me();const it=lvItem(u.id,id);if(!it)return;const p=it.ref&&postById(it.ref);
 const steps=(p&&p.type==='guide'&&Array.isArray(p.steps))?p.steps.map(s=>s[1]):[];
 let pred=null;if(steps.length>=3){const k=Math.floor(steps.length/2);const others=allPosts().filter(x=>x.type==='guide'&&x.id!==p.id&&Array.isArray(x.steps)).flatMap(x=>x.steps.map(s=>s[1])).filter(s=>s&&s.length>=6&&!steps.includes(s)&&/[\u0590-\u05FF]/.test(s)===/[\u0590-\u05FF]/.test(steps[0]||''));
  const pick=[...new Set(others)].sort(()=>Math.random()-.5).slice(0,2);if(pick.length===2){const opts=[steps[k],...pick].sort(()=>Math.random()-.5);pred={k,opts,right:opts.indexOf(steps[k]),pick:null}}}
 lvGo('read',{id,ph:lvQ(id).length?0:1,pre:null,pred,qi:0,picks:[],cur:{pick:null},res:[]})}
function lvPrePick(i){LV.pre=i;render()}
function lvPredPick(i){if(LV.pred.pick!=null)return;LV.pred.pick=i;render()}
function lvPostPick(i){if(LV.cur.right!=null)return;LV.cur.pick=i;render()}
function lvPostConf(c){const L=LV;L.cur.lock=1;lvAnswer(L.id,L.qi,L.cur.pick,c).then(j=>{if(j.ok==null&&j.error){toast(t('srv.offline'));L.cur.lock=0;return}
 L.cur.right=j.right;L.cur.j=j;L.cur.conf=c;L.picks[L.qi]=L.cur.pick;L.res.push(j.ok);render()}).catch(()=>{L.cur.lock=0;toast(t('srv.offline'))})}
function lvPostNext(){const L=LV;const n=lvQ(L.id).length;if(L.qi<n-1){L.qi++;L.cur={pick:null};render();return}
 if(L.res.every(Boolean)){SRV.api('/api/onboard/quiz',{method:'POST',body:JSON.stringify({item:L.id,picks:L.picks})}).then(r=>r.json()).then(j=>{if(j.D)SRV.apply(j.D,j.v);L.done=j.ok?'ok':'no';render()}).catch(()=>toast(t('srv.offline')))}
 else{L.done='no';render()}}
function lvReadView(){const L=LV,u=me(),it=lvItem(u.id,L.id);if(!it){LV={v:null};return pathPage()}const p=it.ref&&postById(it.ref);const qs=lvQ(L.id),lg=lvL();
 let h=`<div class="pagehead"><div><h1 dir="auto">${esc(pathTitle(it))}</h1><span class="muted small">${p?esc(t('type.'+p.type)||'')+(p.by?' · '+esc(gone(p.by)):''):''}</span></div>${lvBack()}</div>
 <div class="lvphase">${[0,1,2].map(i=>`<span class="${i===L.ph?'on':i<L.ph?'done':''}">${t('lv.ph'+i)}</span>`).join('')}</div>`;
 if(L.ph===0){const q=qs[0];h+=`<div class="panel glass"><span class="small muted">${t('lv.preLead')}</span><div class="lvq" dir="auto">${esc(q[lg])}</div>
  ${lvOpts(q.o[lg],{pick:L.pre},'lvPrePick')}<div style="margin-top:12px"><button class="btn" ${L.pre==null?'disabled':''} onclick="LV.ph=1;render()">${t('lv.toRead')}</button></div>${lvWhy('lv.whyPre')}</div>`}
 if(L.ph===1){h+=`<div class="panel glass">`;
  if(p&&p.type==='guide'&&Array.isArray(p.steps)){const pr=L.pred;
   h+=`<div class="lvsteps">`;p.steps.forEach((s,i)=>{if(pr&&pr.pick==null&&i>=pr.k){if(i===pr.k)h+=`<div class="lvstep hid"><span class="n">${i+1}</span><div style="flex:1"><b>${t('lv.predQ')}</b>${lvOpts(pr.opts,{pick:pr.pick},'lvPredPick')}</div></div>`;return}
    h+=`<div class="lvstep"><span class="n">${i+1}</span><div style="flex:1"><b dir="auto">${esc(s[1]||'')}</b>${s[2]?`<div class="small" dir="auto">${esc(s[2])}</div>`:''}${s[3]?`<div class="lvfb warn">${ms('warning')}<span dir="auto">${esc(s[3])}</span></div>`:''}
    ${pr&&i===pr.k?`<div class="lvfb ${pr.pick===pr.right?'ok':'info'}">${ms(pr.pick===pr.right?'check':'lightbulb')}<span>${pr.pick===pr.right?t('lv.predOk'):t('lv.predNo')+' '+esc(s[1]||'')}</span></div>`:''}</div></div>`});
   h+=`</div>`}
  else if(p){h+=`<div dir="auto" class="lvbody">${esc(p.body||p.when||'')}</div><button class="btn sm line" onclick="openPost('${p.id}')">${ms('open_in_new')}${esc(p.title)}</button>`}
  h+=`<div style="margin-top:12px;display:flex;gap:8px;flex-wrap:wrap">${qs.length?`<button class="btn" ${L.pred&&L.pred.pick==null?'disabled':''} onclick="LV.ph=2;render();scrollTo(0,0)">${t('lv.readDone')}</button>`:`<button class="btn" onclick="markItem('${it.id}');LV={v:null};render()">${ms('check')}${t('path.mark')}</button>`}</div>
  ${L.pred?lvWhy('lv.whyPred'):''}</div>`}
 if(L.ph===2&&!L.done){const q=qs[L.qi];const c=L.cur;h+=`<div class="panel glass"><span class="small muted">${t('lv.postLead',{a:L.qi+1,b:qs.length})}</span>
  <div class="lvq" dir="auto">${L.qi===0&&L.pre!=null?t('lv.again'):''}${esc(q[lg])}</div>${lvOpts(q.o[lg],c,'lvPostPick')}
  ${c.pick!=null&&c.right==null?lvConf('lvPostConf'):''}${c.j?lvFb(c.j,c.conf)+`<div style="margin-top:12px"><button class="btn" onclick="lvPostNext()">${L.qi<qs.length-1?t('lv.nextQ'):t('lv.finish')}</button></div>`:''}${lvWhy('lv.whyConf')}</div>`}
 if(L.done){h+=`<div class="panel glass"><div class="lvfb ${L.done==='ok'?'ok':'info'}">${ms(L.done==='ok'?'task_alt':'replay')}<span>${t(L.done==='ok'?'lv.passed':'lv.notPassed')}</span></div><div style="margin-top:12px">${lvBack()}</div></div>`}
 return h}

/* ---------- the daily review ---------- */
function lvReview(){const ids=lvDue(me().id);if(!ids.length){toast(t('lv.reviewNone'));return}lvGo('review',{ids,i:0,cur:{pick:null},res:[]})}
function lvRevPick(i){if(LV.cur.right!=null)return;LV.cur.pick=i;render()}
function lvRevConf(c){const L=LV;const [item,qi]=L.ids[L.i].split(':');L.cur.lock=1;lvAnswer(item,+qi,L.cur.pick,c).then(j=>{L.cur.right=j.right;L.cur.j=j;L.cur.conf=c;L.res.push(j);render()}).catch(()=>{L.cur.lock=0;toast(t('srv.offline'))})}
function lvWhen(due){const d=Math.round((due-Date.now()/1000)/86400);return t('lv.in',{x:d<=1?t('lv.tomorrow'):t('lv.inDays',{n:d})})}
function lvReviewView(){const L=LV,u=me(),lg=lvL();
 let h=`<div class="pagehead"><div><h1>${t('lv.revTitle')}</h1><span class="muted small">${L.i>=L.ids.length?t('lv.revDone'):t('lv.revLead')}</span></div>${lvBack()}</div>`;
 if(L.i>=L.ids.length){return h+`<div class="panel glass"><h3>${ms('task_alt')} ${t('lv.sum')}</h3>${L.ids.map((k,n)=>{const [item,qi]=k.split(':');const q=lvQ(item)[+qi];const j=L.res[n]||{};const it=lvItem(u.id,item);
  return `<div class="lvrow">${ms(j.ok?'check_circle':'cancel')}<span class="grow" dir="auto">${esc(q?q[lg]:'')}<small dir="auto">${esc(it?pathTitle(it):'')}</small></span><span class="lvchip ${j.ok?'ok':'bad'}">${lvWhen(j.due||0)}</span></div>`}).join('')}${lvWhy('lv.whyReview')}</div>`}
 const [item,qi]=L.ids[L.i].split(':');const q=lvQ(item)[+qi];const it=lvItem(u.id,item);const c=L.cur;
 return h+`<div class="panel glass"><div class="lvdots">${L.ids.map((_,n)=>`<i class="${n<=L.i?'on':''}"></i>`).join('')}</div><span class="lvchip">${esc(it?pathTitle(it):'')}</span>
  <div class="lvq" dir="auto">${esc(q[lg])}</div>${lvOpts(q.o[lg],c,'lvRevPick')}${c.pick!=null&&c.right==null?lvConf('lvRevConf'):''}
  ${c.j?lvFb(c.j,c.conf)+(it&&it.ref?`<div class="small" style="margin-top:6px">${t('lv.guide',{x:`<a href="#" onclick="openPost('${it.ref}');return false" dir="auto">${esc(pathTitle(it))}</a>`},1)}</div>`:'')+`<div style="margin-top:12px"><button class="btn" onclick="LV.i++;LV.cur={pick:null};render()">${L.i<L.ids.length-1?t('lv.nextQ'):t('lv.sum')}</button></div>`:''}
  ${lvWhy('lv.whyMix')}</div>`}

/* ---------- skills ---------- */
const LV_LV=['saw','assist','done','teach'];
function lvLevel(uid,it){const s=pathState(uid,it);if(s==='done'&&(lvMine(uid).teach||{})[it.id])return 4;return s==='done'?3:s==='assist'?2:s==='saw'?1:0}
function lvDots(n){return `<span class="lvdots4">${[0,1,2,3].map(i=>`<i class="${i<n?'on':i===n?'nx':''}"></i>`).join('')}</span>`}
function lvSkillsView(){const u=me();const items=pathItems(u.id).filter(it=>it.sign);
 let h=`<div class="pagehead"><div><h1>${t('lv.skills')}</h1><span class="muted small">${t('lv.skillLead')}</span></div>${lvBack()}</div><div class="panel glass">`;
 if(!items.length)return h+`<p class="muted">${t('lv.noSkills')}</p></div>`;
 h+=`<div class="lvtable"><table><thead><tr><th></th>${LV_LV.map(k=>`<th>${t('lv.l.'+k)}</th>`).join('')}</tr></thead><tbody>${items.map(it=>{const n=lvLevel(u.id,it);
  return `<tr><td dir="auto">${esc(pathTitle(it))}</td>${LV_LV.map((k,i)=>`<td><span class="lvdot ${i<n?'on':i===n?'nx':''}">${i<n?ms('check'):''}</span></td>`).join('')}</tr>`}).join('')}</tbody></table></div>`;
 const nx=items.find(it=>lvLevel(u.id,it)<4);if(nx)h+=`<div class="lvfb info">${ms('directions_walk')}<span>${t('lv.skillNext',{x:esc(pathTitle(nx)),l:t('lv.l.'+LV_LV[lvLevel(u.id,nx)])})}</span></div>`;
 return h+lvWhy('lv.whySkill')+'</div>'}

/* ---------- teach the next one ---------- */
function lvTeachView(){return `<div class="pagehead"><div><h1>${t('lv.teach')}</h1><span class="muted small">${t('lv.teachLead')}</span></div>${lvBack()}</div>
 <div class="panel glass"><div class="lvteach">${[['new','edit_note'],['fix','build'],['video','videocam']].map(([k,i])=>`<button type="button" onclick="${k==='fix'?"LV={v:null};go('home')":"LV={v:null};go('new')"}">${ms(i)}<b>${t('lv.t.'+k)}</b><span class="small muted">${t('lv.t.'+k+'H')}</span></button>`).join('')}</div>${lvWhy('lv.whyTeach')}</div>`}

/* ---------- the onboarding page: the learner's part and the mentor's part ---------- */
function lvLearner(u){const pr=pathProgress(u.id);if(!pr)return '';const due=lvDue(u.id);const signs=pathItems(u.id).filter(it=>it.sign);const flags=lvMine(u.id).flags||[];const lg=lvL();
 let h=`<div class="lvgrid">`;
 h+=`<div class="panel glass"><h3>${ms('bolt')} ${t('lv.review')}</h3><p class="small">${due.length?t('lv.reviewN',{n:due.length,m:Math.max(1,Math.round(due.length*0.6))}):t('lv.reviewNone')}</p>
  ${due.length?`<button class="btn tonal" onclick="lvReview()">${ms('bolt')}${t('lv.reviewGo')}</button>`:''}${lvWhy('lv.whyReview')}</div>`;
 if(signs.length)h+=`<div class="panel glass"><h3>${ms('signal_cellular_alt')} ${t('lv.skills')}</h3>${signs.slice(0,4).map(it=>`<div class="lvrow"><span class="grow" dir="auto">${esc(pathTitle(it))}</span>${lvDots(lvLevel(u.id,it))}</div>`).join('')}
  <button class="btn line sm" style="margin-top:8px" onclick="lvGo('skills')">${t('lv.skillsAll')}</button></div>`;
 if(pr.done>=Math.ceil(pr.total*0.8))h+=`<div class="panel glass"><h3>${ms('campaign')} ${t('lv.teach')}</h3><p class="small">${t('lv.teachLead')}</p><button class="btn line sm" onclick="lvGo('teach')">${t('lv.start')}</button></div>`;
 h+=`</div>`;
 if(flags.length)h+=`<div class="panel glass lvflag"><h3>${ms('priority_high')} ${t('lv.flags')}</h3>${flags.slice(-3).map(f=>{const [item,qi]=f.q.split(':');const q=lvQ(item)[+qi];return q?`<div class="lvrow"><span class="grow" dir="auto">${esc(q[lg])}</span></div>`:''}).join('')}<p class="small" style="margin:6px 0 0">${t('lv.flagMine')}</p></div>`;
 return h}
function lvMentor(u){const ms_=Object.entries(D.mentor||{}).filter(([m,mt])=>mt===u.id).map(([m])=>userById(m)).filter(Boolean);if(!ms_.length)return '';const lg=lvL();
 const flags=ms_.flatMap(m=>(lvMine(m.id).flags||[]).map(f=>({m,f})));
 const ready=ms_.map(m=>{const items=pathItems(m.id);const done=st=>items.filter(it=>it.stage===st).every(it=>pathState(m.id,it)==='done');
  const ids=stageIds().filter(st=>items.some(it=>it.stage===st));const k=ids.findIndex(st=>!done(st));return k>0&&pathProgress(m.id)?{m,s:ids[k-1]}:null}).filter(Boolean);
 const miss={};ms_.forEach(m=>Object.entries(lvMine(m.id).q||{}).forEach(([k,r])=>{if(r.miss)miss[k]=(miss[k]||0)+r.miss}));
 const top=Object.entries(miss).sort((a,b)=>b[1]-a[1]).slice(0,3);
 let h=`<div class="sec-h">${ms('fact_check')}${t('lv.m.title')}</div><div class="lvgrid">`;
 h+=`<div class="panel glass"><h3>${ms('priority_high')} ${t('lv.m.flags')}</h3>${flags.length?flags.map(({m,f})=>{const [item,qi]=f.q.split(':');const q=lvQ(item)[+qi];if(!q)return '';
  return `<div class="lvrow col"><b dir="auto">${esc(m.display)}</b><span dir="auto">${esc(q[lg])}</span><small dir="auto">${t('lv.m.picked',{x:esc((f.txt&&f.txt[lg])||'')})}</small><button class="btn sm line" onclick="lvPost('/api/learn/seen',{uid:'${m.id}',q:'${f.q}'})">${ms('check')}${t('lv.m.seen')}</button></div>`}).join(''):`<p class="small muted">${t('lv.m.flagsNone')}</p>`}</div>`;
 if(ready.length)h+=`<div class="panel glass"><h3>${ms('flag')} ${t('lv.m.ready')}</h3>${ready.map(r=>`<div class="lvrow"><span class="grow" dir="auto">${t('lv.m.readyRow',{n:esc(r.m.display),s:esc(stageName(r.s))})}</span></div>`).join('')}</div>`;
 if(top.length)h+=`<div class="panel glass"><h3>${ms('insights')} ${t('lv.m.miss')}</h3>${top.map(([k,n])=>{const [item,qi]=k.split(':');const q=lvQ(item)[+qi];return q?`<div class="lvrow"><span class="grow" dir="auto">${esc(q[lg])}</span><span class="lvchip bad">${t('lv.m.missRow',{n})}</span></div>`:''}).join('')}</div>`;
 h+=`</div>`;
 ms_.filter(m=>{const p=pathProgress(m.id);return !p||p.done===0}).forEach(m=>{const pr=lvMine(m.id).prep||{};
  h+=`<div class="panel glass"><h3>${ms('notifications_active')} ${t('lv.m.prep',{n:esc(m.display)})}</h3>${['access','equipment','first','buddy','welcome'].map(k=>`<label class="lvcheck"><input type="checkbox" ${pr[k]?'checked':''} onchange="lvPost('/api/learn/prep',{uid:'${m.id}',k:'${k}',on:this.checked?1:0})"><span>${t('lv.p.'+k)}</span></label>`).join('')}</div>`});
 return h}
pathPage=(function(prev){return function(){
  if(LV.v==='read')return lvReadView();if(LV.v==='review')return lvReviewView();if(LV.v==='skills')return lvSkillsView();if(LV.v==='teach')return lvTeachView();
  const u=me();let h=prev();
  const add=lvLearner(u);
  if(add){const i=h.indexOf('<div class="stages3">');h=i>0?h.slice(0,i)+add+h.slice(i):h+add}
  // the next item: an item with questions opens as an active guide
  const pr=pathProgress(u.id);const nx=pr&&pr.next;
  if(nx&&lvQ(nx.id).length&&nx.ref)h=h.replace(`onclick="openPost('${nx.ref}')">`,`onclick="lvRead('${nx.id}')">`).replace(`${t('path.openIt')}</button>`,`${t('lv.start')}</button>`);
  const mh=lvMentor(u);
  if(mh){const i=h.indexOf('<div class="sec-h">');h=i>0?h.slice(0,i)+mh+h.slice(i):h+mh}
  return h}})(pathPage);
/* the mentor's marks: a fourth button once the person does it alone */
function lvTeachSet(uid,id,on){lvPost('/api/learn/teach',{uid,item:id,on:on?1:0})}
const _lvPathPage=pathPage;
pathPage=function(){let h=_lvPathPage();if(LV.v)return h;
 return h.replace(/<button type="button" class="(on|)" onclick="sgSet\('([^']+)','([^']+)','done'\)">([^<]*)<\/button><\/div>/g,(all,on,uid,id,lbl)=>{
  if(on!=='on')return all;const tch=!!((lvMine(uid).teach||{})[id]);
  return all.replace(/<\/div>$/,`<button type="button" class="${tch?'on':''}" onclick="lvTeachSet('${uid}','${id}',${tch?0:1})">${t('lv.m.teach')}</button></div>`)})};
/* leaving the onboarding page closes the learning view */
go=(function(prev){return function(v){if(v!=='path')LV={v:null};return prev(v)}})(go);

/* ---------- the practice page: today's review and where I stand ---------- */
learnPage=(function(prev){return function(){let h=prev();const u=me();if(!u||R10.dr||R10.db)return h;const q=lvMine(u.id).q||{};
 const by={};Object.entries(q).forEach(([k,r])=>{if(!r.n)return;const it=lvItem(u.id,k.split(':')[0]);const c=it&&it.ref?catById(catOf(postById(it.ref))):null;const key=c?lvCat(c):t('lv.other');
  by[key]=by[key]||{n:0,miss:0};by[key].n+=r.n;by[key].miss+=r.miss||0});
 const due=lvDue(u.id);const rows=Object.entries(by);if(!rows.length&&!due.length)return h;
 const box=`<div class="lvgrid">${due.length?`<div class="panel glass"><h3>${ms('bolt')} ${t('lv.review')}</h3><p class="small">${t('lv.reviewN',{n:due.length,m:Math.max(1,Math.round(due.length*0.6))})}</p><button class="btn tonal" onclick="lvReview()">${ms('bolt')}${t('lv.reviewGo')}</button></div>`:''}
  ${rows.length?`<div class="panel glass"><h3>${ms('insights')} ${t('lv.dom')}</h3><p class="small muted">${t('lv.domLead')}</p>${rows.map(([name,v])=>{const p=Math.round((v.n-v.miss)/v.n*100);return `<div class="lvrow col"><span dir="auto">${esc(name)}</span><div class="sbar"><i style="width:${p}%"></i></div><small>${t('lv.domRight',{p,n:v.n})}</small></div>`}).join('')}</div>`:''}</div>`;
 const i=h.indexOf('</div>',h.indexOf('class="pagehead'));return i>0?h.slice(0,i+6)+box+h.slice(i+6):box+h}})(learnPage);

(function(){const s=document.createElement('style');s.textContent=`
.lvgrid{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:12px;margin:12px 0}
.lvgrid .panel{margin:0}.lvgrid h3,.lvflag h3{display:flex;align-items:center;gap:8px;font-size:15.5px;margin:0 0 8px}.lvgrid h3 .ms{color:var(--primary)}
.lvflag{border-inline-start:4px solid var(--warn,#b45309)}
.lvwhy{display:flex;gap:8px;align-items:flex-start;margin-top:12px;padding-top:10px;border-top:1px dashed var(--line);font-size:12.5px;color:var(--muted)}.lvwhy .ms{font-size:18px;color:var(--primary)}
.lvphase{display:flex;gap:6px;margin:0 0 12px}.lvphase span{flex:1;text-align:center;padding:6px;border-radius:999px;background:var(--soft);border:1px solid var(--line);font-size:13px;color:var(--muted)}
.lvphase span.on{background:var(--primary);color:var(--on-primary);border-color:var(--primary)}.lvphase span.done{color:var(--text)}
.lvq{font-size:17px;font-weight:600;line-height:1.5;margin:10px 0 12px}
.lvopts{display:grid;gap:8px}.lvopt{display:flex;gap:10px;align-items:center;text-align:start;padding:12px 14px;border-radius:12px;border:1px solid var(--line);background:var(--surface,transparent);color:var(--text);font:inherit;cursor:pointer;min-width:0}
.lvopt span[dir]{overflow-wrap:anywhere;min-width:0}
.lvopt .k{flex:0 0 26px;height:26px;border-radius:50%;display:grid;place-items:center;background:var(--soft);font-weight:600;font-size:13px}
.lvopt.pick{border-color:var(--primary);box-shadow:0 0 0 2px color-mix(in srgb,var(--primary) 30%,transparent)}
.lvopt.right{border-color:#1b7f4b;background:color-mix(in srgb,#1b7f4b 12%,transparent)}.lvopt.wrong{border-color:#b3261e;background:color-mix(in srgb,#b3261e 10%,transparent)}
.lvopt:disabled{cursor:default}
.lvconf{display:flex;gap:8px;flex-wrap:wrap;margin-top:6px}.lvconf button{flex:1 1 120px;padding:10px;border-radius:12px;border:1px solid var(--line);background:var(--soft);color:var(--text);font:inherit;cursor:pointer;display:flex;flex-direction:column;align-items:center;gap:2px}
.lvconf small{font-size:11.5px;color:var(--muted)}
.lvfb{display:flex;gap:8px;align-items:flex-start;margin-top:10px;padding:10px 12px;border-radius:12px;font-size:14px;line-height:1.5}
.lvfb.ok{background:color-mix(in srgb,#1b7f4b 12%,transparent)}.lvfb.ok .ms{color:#1b7f4b}.lvfb.bad{background:color-mix(in srgb,#b3261e 10%,transparent)}.lvfb.bad .ms{color:#b3261e}
.lvfb.info{background:color-mix(in srgb,var(--primary) 10%,transparent)}.lvfb.info .ms{color:var(--primary)}.lvfb.warn{background:color-mix(in srgb,#b45309 12%,transparent)}.lvfb.warn .ms{color:#b45309}
.lvsteps{display:grid;gap:12px}.lvstep{display:flex;gap:12px;align-items:flex-start}.lvstep .n{flex:0 0 30px;height:30px;border-radius:50%;display:grid;place-items:center;background:var(--primary);color:var(--on-primary);font-weight:600}
.lvstep.hid .n{background:var(--soft);color:var(--muted);border:1px dashed var(--line)}.lvstep b{display:block;margin-bottom:2px}
.lvbody{white-space:pre-wrap;line-height:1.7;margin-bottom:10px}
.lvrow{display:flex;gap:10px;align-items:center;padding:8px 0;border-top:1px solid var(--line)}.lvrow:first-of-type{border-top:0}.lvrow .grow{flex:1;min-width:0;overflow-wrap:anywhere}
.lvrow .grow small{display:block;color:var(--muted);font-size:12px}.lvrow.col{flex-direction:column;align-items:stretch;gap:4px}.lvrow.col .btn{align-self:flex-start}
.lvchip{display:inline-block;padding:2px 10px;border-radius:999px;background:var(--soft);font-size:12.5px;white-space:nowrap}.lvchip.ok{background:color-mix(in srgb,#1b7f4b 14%,transparent)}.lvchip.bad{background:color-mix(in srgb,#b3261e 12%,transparent)}
.lvdots{display:flex;gap:6px;margin-bottom:10px}.lvdots i{width:24px;height:6px;border-radius:3px;background:var(--line)}.lvdots i.on{background:var(--primary)}
.lvdots4{display:flex;gap:4px}.lvdots4 i{width:14px;height:14px;border-radius:50%;border:2px solid var(--line)}.lvdots4 i.on{background:var(--primary);border-color:var(--primary)}.lvdots4 i.nx{border-color:var(--primary)}
.lvtable{overflow-x:auto}.lvtable table{width:100%;border-collapse:collapse}.lvtable th,.lvtable td{padding:10px 8px;border-bottom:1px solid var(--line);text-align:center;font-size:14px}
.lvtable td:first-child,.lvtable th:first-child{text-align:start}.lvtable th{font-size:12.5px;color:var(--muted);font-weight:600}
.lvdot{display:inline-grid;place-items:center;width:26px;height:26px;border-radius:50%;border:2px solid var(--line)}.lvdot.on{background:var(--primary);border-color:var(--primary);color:var(--on-primary)}.lvdot.on .ms{font-size:16px}.lvdot.nx{border-color:var(--primary)}
.lvteach{display:grid;grid-template-columns:repeat(auto-fit,minmax(180px,1fr));gap:10px}.lvteach button{display:flex;flex-direction:column;gap:4px;align-items:flex-start;text-align:start;padding:14px;border-radius:14px;border:1px solid var(--line);background:var(--soft);color:var(--text);font:inherit;cursor:pointer}
.lvteach .ms{color:var(--primary)}
.lvcheck{display:flex;gap:10px;align-items:flex-start;padding:6px 0;font-size:14px}.lvcheck input{margin:3px 0 0;flex:0 0 auto}
`;document.head.appendChild(s)})();
