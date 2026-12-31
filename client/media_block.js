/* ================= media: videos, YouTube, manufacturer links, the PDF viewer =================
   A video is uploaded on its own (/api/upload/video), with a progress bar, and the server converts it.
   A post keeps its videos in p.vids: {k:'f',u:'/api/media/..',n:name,step} or {k:'y',id:youtubeId,step}.
   Manufacturer guides are never uploaded: a post keeps links to them in p.links: {t:title,u:url}.
   A PDF opens in a viewer inside the page (PDF.js, served by this server). */
Object.assign(I18N.he,{'vid.title':'סרטונים','vid.cam':'צילום סרטון','vid.gal':'סרטון מהגלריה','vid.yt':'קישור מ-YouTube',
 'vid.ytPh':'הדבקת קישור לסרטון ב-YouTube','vid.add':'הוספה','vid.ytBad':'זה לא נראה כמו קישור לסרטון ב-YouTube.',
 'vid.hint':'עד {mb}MB ו-{min} דקות. השרת ממיר את הסרטון כדי שיתנגן גם בטלפונים ישנים, ומוחק ממנו מיקום ופרטי מכשיר.',
 'vid.max':'אפשר עד {n} סרטונים בפרסום.','vid.big':'הסרטון גדול מ-{mb}MB.','vid.up':'עולה {p}%','vid.wait':'סרטון עוד עולה. מחכים שיסתיים ואז מפרסמים.',
 'vid.all':'לכל המדריך','vid.forStep':'לשלב {n}','vid.stepT':'לשלב {n}: {t}','vid.remove':'הסרה',
 'vid.processing':'הסרטון בעיבוד בשרת. זה לוקח בערך כמה דקות, והוא יופיע כאן לבד.','vid.failed':'לא הצלחנו להמיר את הסרטון. אפשר להעלות אותו שוב בעריכה.',
 'vid.ytPlay':'ניגון מ-YouTube','vid.ytNote':'נפתח במצב פרטיות של YouTube','vid.inStep':'סרטון לשלב הזה',
 'vid.e.not-video':'הקובץ הזה לא סרטון.','vid.e.too-long':'הסרטון ארוך מ-{min} דקות.','vid.e.too-large':'גודל התמונה בסרטון חריג מדי.',
 'vid.e.queue':'יש כבר כמה סרטונים בהמרה. אפשר לנסות שוב בעוד כמה דקות.','vid.e.busy':'סרטון אחר שלך עוד עולה.','vid.e.no-ffmpeg':'השרת לא מוגדר להמרת סרטונים.',
 'vid.e.net':'ההעלאה נקטעה. אפשר לנסות שוב.','vid.e.too-big':'הסרטון גדול מ-{mb}MB.','vid.e.other':'ההעלאה נכשלה.',
 'lnk.title':'קישורים ומקורות','lnk.hint':'מדריך של יצרן, תיעוד או מקור מוסיפים כקישור לאתר שלו, ולא מעלים אותו כקובץ.','lnk.tPh':'שם (לא חובה)','lnk.uPh':'https://...',
 'lnk.bad':'צריך קישור מלא שמתחיל ב-https:// או http://','lnk.max':'אפשר עד {n} קישורים.','nf.vendorPdf':'מדריך של יצרן? מוסיפים אותו בקישורים למטה.',
 'pdf.open':'פתיחה','pdf.close':'סגירה','pdf.zin':'הגדלה','pdf.zout':'הקטנה','pdf.pages':'{n} עמודים','pdf.fail':'לא הצלחנו לפתוח את הקובץ.','pdf.loading':'טוען...',
 'ev.video':'הועלה סרטון: {x}','vid.hintLocal':'בגרסה בלי שרת הסרטון נשמר בדפדפן הזה כמו שהוא, בלי המרה. עד {mb}MB.','vid.ytOpen':'פתיחה ב-YouTube','pdf.saveFail':'לא הצלחנו לשמור את הקובץ בדפדפן.'});
Object.assign(I18N.en,{'vid.title':'Videos','vid.cam':'Record a video','vid.gal':'Video from gallery','vid.yt':'YouTube link',
 'vid.ytPh':'Paste a link to a YouTube video','vid.add':'Add','vid.ytBad':'This does not look like a link to a YouTube video.',
 'vid.hint':'Up to {mb} MB and {min} minutes. The server converts the video so it plays on older phones too, and removes the location and device details.',
 'vid.max':'A post can have up to {n} videos.','vid.big':'The video is bigger than {mb} MB.','vid.up':'Uploading {p}%','vid.wait':'A video is still uploading. Publish when it is done.',
 'vid.all':'For the whole guide','vid.forStep':'For step {n}','vid.stepT':'For step {n}: {t}','vid.remove':'Remove',
 'vid.processing':'The server is converting the video. It takes a few minutes and the video appears here by itself.','vid.failed':'The video could not be converted. Upload it again from the edit dialog.',
 'vid.ytPlay':'Play from YouTube','vid.ytNote':'Opens in YouTube privacy mode','vid.inStep':'Video for this step',
 'vid.e.not-video':'This file is not a video.','vid.e.too-long':'The video is longer than {min} minutes.','vid.e.too-large':'The picture size of this video is too large.',
 'vid.e.queue':'Several videos are being converted. Try again in a few minutes.','vid.e.busy':'Another video of yours is still uploading.','vid.e.no-ffmpeg':'The server is not set up to convert videos.',
 'vid.e.net':'The upload was cut. Try again.','vid.e.too-big':'The video is bigger than {mb} MB.','vid.e.other':'The upload failed.',
 'lnk.title':'Links and sources','lnk.hint':'A manufacturer guide, documentation or source is added as a link to its site, not uploaded as a file.','lnk.tPh':'Name (optional)','lnk.uPh':'https://...',
 'lnk.bad':'Enter a full link that starts with https:// or http://','lnk.max':'Up to {n} links.','nf.vendorPdf':'A manufacturer guide? Add it under the links below.',
 'pdf.open':'Open','pdf.close':'Close','pdf.zin':'Zoom in','pdf.zout':'Zoom out','pdf.pages':'{n} pages','pdf.fail':'The file could not be opened.','pdf.loading':'Loading...',
 'ev.video':'Video uploaded: {x}','vid.hintLocal':'Without a server the video is kept in this browser as it is, without conversion. Up to {mb} MB.','vid.ytOpen':'Open on YouTube','pdf.saveFail':'The file could not be saved in this browser.'});

const VMAX={get mb(){return (typeof O==='function'&&D&&D.org&&O('vidMaxMb'))||500},get min(){return (typeof O==='function'&&D&&D.org&&O('vidMaxMin'))||30},n:6,links:10};
/* without a server (the single-file version) videos and PDFs are kept in this browser, in IndexedDB, and play as they are */
const LOCAL=typeof window.__SRV==='undefined';
const mediaOk=u=>/^\/api\/media\/[\w-]{10,40}$/.test(u||'')||(LOCAL&&/^idb:[\w-]{6,40}$/.test(u||''));
function idb(){return new Promise((ok,no)=>{const r=indexedDB.open('kohai-media',1);r.onupgradeneeded=()=>r.result.createObjectStore('f');r.onsuccess=()=>ok(r.result);r.onerror=()=>no(r.error)})}
async function idbPut(blob){const id='m'+Date.now().toString(36)+Math.random().toString(36).slice(2,8);const db=await idb();
 await new Promise((ok,no)=>{const tx=db.transaction('f','readwrite');tx.objectStore('f').put(blob,id);tx.oncomplete=ok;tx.onerror=()=>no(tx.error)});return 'idb:'+id}
async function idbGet(u){const db=await idb();return new Promise((ok,no)=>{const r=db.transaction('f').objectStore('f').get(u.slice(4));r.onsuccess=()=>ok(r.result||null);r.onerror=()=>no(r.error)})}
const IDBURL={};async function idbUrl(u){if(!IDBURL[u]){const b=await idbGet(u);if(!b)return '';IDBURL[u]=URL.createObjectURL(b)}return IDBURL[u]}
/* a YouTube address in any of its forms gives the 11-character video id, or nothing */
function ytId(s){s=String(s||'').trim();const m=s.match(/^(?:https?:\/\/)?(?:www\.|m\.|music\.)?(?:youtube\.com\/(?:watch\?(?:.*&)?v=|shorts\/|embed\/|live\/|v\/)|youtu\.be\/|youtube-nocookie\.com\/embed\/)([A-Za-z0-9_-]{11})(?:[?&#/].*)?$/i);return m?m[1]:''}
const linkOk=u=>/^https?:\/\/[^\s<>"'`\\]{3,500}$/i.test(String(u||'').trim());
function linkHost(u){try{return new URL(u).hostname.replace(/^www\./,'')}catch(e){return u}}

/* --- the editor part, the same in a new post and in the edit dialog. st: {vids:[],links:[]} --- */
let NPM={vids:[],links:[]};let MEDIT=null;
function mStore(w){return w==='ed'?MEDIT:NPM}
function mSteps(w){try{const txt=w==='ed'?(typeof ED!=='undefined'&&ED.text)||($('edB')&&$('edB').value)||'':($('npB')&&$('npB').value)||NP.body||'';return parseGuide(txt).steps||[]}catch(e){return[]}}
function mIsGuide(w){if(w==='ed'){const p=MEDIT&&postById(MEDIT.pid);return !!p&&p.type==='guide'}return NP.type==='guide'}
function mBox(w){const st=mStore(w);if(!st)return'';const steps=mIsGuide(w)?mSteps(w):[];
 const row=(v,i)=>{const ic=v.k==='y'?'smart_display':'movie';const name=v.k==='y'?(v.n||'YouTube · '+v.id):(v.n||'video');
  const prog=v.up!=null?`<span class="vprog"><span style="width:${v.up}%"></span></span><small>${t('vid.up',{p:v.up})}</small>`:'';
  const sel=steps.length?`<select onchange="mStep('${w}',${i},this.value)" aria-label="${t('vid.all')}"><option value="">${t('vid.all')}</option>${steps.map((s,k)=>`<option value="${k}" ${v.step===k?'selected':''}>${esc(t('vid.stepT',{n:k+1,t:s.title||''}).slice(0,60))}</option>`).join('')}</select>`:'';
  return `<div class="vrow">${ms(ic,1)}<span class="vname" dir="auto">${esc(name)}</span>${prog}${sel}<button type="button" class="icon-btn" onclick="mRmVid('${w}',${i})" title="${t('vid.remove')}" aria-label="${t('vid.remove')}">${ms('close')}</button></div>`};
 const lrow=(l,i)=>`<div class="vrow">${ms('menu_book',1)}<span class="vname" dir="auto">${esc(l.t||linkHost(l.u))}</span><small dir="ltr" class="vurl">${esc(linkHost(l.u))}</small><button type="button" class="icon-btn" onclick="mRmLink('${w}',${i})" title="${t('vid.remove')}" aria-label="${t('vid.remove')}">${ms('close')}</button></div>`;
 return `<label>${t('vid.title')}</label><div class="vbox">${st.vids.map(row).join('')}
  ${st.vids.length<VMAX.n?`<div class="vbtns"><button type="button" class="btn sm tonal" onclick="mPickVid('${w}',1)">${ms('videocam')}${t('vid.cam')}</button><button type="button" class="btn sm line" onclick="mPickVid('${w}',0)">${ms('video_library')}${t('vid.gal')}</button>${O('ytOn')?`<button type="button" class="btn sm line" onclick="mYtOpen('${w}')">${ms('smart_display')}${t('vid.yt')}</button>`:''}</div>`:''}
  <div class="vyt" id="${w}-yt" ${st.ytOpen?'':'hidden'}><input id="${w}-ytIn" dir="ltr" placeholder="${t('vid.ytPh')}" onkeydown="if(event.key==='Enter'){event.preventDefault();mAddYt('${w}')}"><button type="button" class="btn sm" onclick="mAddYt('${w}')">${t('vid.add')}</button></div>
  <div class="err" id="${w}-vid-err"></div><small class="fhint">${t(LOCAL?'vid.hintLocal':'vid.hint',{mb:VMAX.mb,min:VMAX.min})}</small></div>
  <label>${t('lnk.title')}</label><div class="vbox">${st.links.map(lrow).join('')}
  ${st.links.length<VMAX.links?`<div class="vlink"><input id="${w}-lT" dir="auto" placeholder="${t('lnk.tPh')}"><input id="${w}-lU" dir="ltr" placeholder="${t('lnk.uPh')}" onkeydown="if(event.key==='Enter'){event.preventDefault();mAddLink('${w}')}"><button type="button" class="btn sm" onclick="mAddLink('${w}')">${t('vid.add')}</button></div>`:''}
  <div class="err" id="${w}-lnk-err"></div><small class="fhint">${t('lnk.hint')}</small></div>`}
/* The box is drawn again in the background too (an upload's progress, a video that is ready): what is being typed, the
   caret and an error message stay. drop: the kinds of error that what was just done answers. */
function mRefresh(w,...drop){const el=$(w+'-media');if(!el)return;const keep={},errs={};['ytIn','lT','lU'].forEach(k=>{const x=$(w+'-'+k);if(x)keep[k]=x.value});
 ['pic','vid','lnk'].forEach(k=>{const e=$(w+'-'+k+'-err');if(e&&e.textContent&&!drop.includes(k))errs[k]=e.textContent});
 const a=document.activeElement,f=a&&a.id&&a.tagName==='INPUT'&&el.contains(a)?[a.id,a.selectionStart,a.selectionEnd]:null;
 el.innerHTML=mBox(w);Object.entries(keep).forEach(([k,v])=>{const x=$(w+'-'+k);if(x)x.value=v});Object.entries(errs).forEach(([k,v])=>mErr(w,k,v));
 const x=f&&$(f[0]);if(x){x.focus({preventScroll:true});try{x.setSelectionRange(f[1],f[2])}catch(e){}}}
function mErr(w,kind,msg){const e=$(w+'-'+kind+'-err');if(e)e.textContent=msg}
function mStep(w,i,v){const st=mStore(w);if(!st||!st.vids[i])return;if(v==='')delete st.vids[i].step;else st.vids[i].step=+v}
function mRmVid(w,i){const st=mStore(w);const v=st.vids[i];if(v&&v.xhr)try{v.xhr.abort()}catch(e){}st.vids.splice(i,1);mRefresh(w,'vid')}
function mRmLink(w,i){mStore(w).links.splice(i,1);mRefresh(w,'lnk')}
function mYtOpen(w){const st=mStore(w);st.ytOpen=!st.ytOpen;mRefresh(w,'vid');const x=$(w+'-ytIn');if(x&&st.ytOpen)x.focus()}
function mAddYt(w){const st=mStore(w);const x=$(w+'-ytIn');const id=ytId(x&&x.value);mErr(w,'vid','');
 if(!id)return mErr(w,'vid',t('vid.ytBad'));if(st.vids.length>=VMAX.n)return mErr(w,'vid',t('vid.max',{n:VMAX.n}));
 const v={k:'y',id};st.vids.push(v);st.ytOpen=false;mRefresh(w);ytTitle(id).then(n=>{if(n&&!v.n){v.n=n;mRefresh(w)}})}
/* the video's name from YouTube, so the post shows it instead of the id (none when the server cannot reach YouTube */
const YTT={};function ytTitle(id){if(YTT[id])return YTT[id];if(typeof SRV==='undefined'||!SRV||!SRV.api)return Promise.resolve('');
 return YTT[id]=SRV.api('/api/yt/title?id='+encodeURIComponent(id)).then(r=>r.json()).then(j=>j&&j.ok?String(j.title||''):'').catch(()=>'')}
function mAddLink(w){const st=mStore(w);const u=($(w+'-lU')&&$(w+'-lU').value||'').trim();const ti=($(w+'-lT')&&$(w+'-lT').value||'').trim().slice(0,120);mErr(w,'lnk','');
 if(!linkOk(u))return mErr(w,'lnk',t('lnk.bad'));if(st.links.length>=VMAX.links)return mErr(w,'lnk',t('lnk.max',{n:VMAX.links}));
 const l={u};if(ti)l.t=ti;st.links.push(l);$(w+'-lU').value='';$(w+'-lT').value='';mRefresh(w)}
function mPickVid(w,cam){const inp=document.createElement('input');inp.type='file';inp.accept='video/*';if(cam)inp.setAttribute('capture','environment');
 inp.onchange=()=>{const f=inp.files[0];if(f)mUpload(w,f)};inp.click()}
function mUpload(w,f){const st=mStore(w);mErr(w,'vid','');
 if(st.vids.length>=VMAX.n)return mErr(w,'vid',t('vid.max',{n:VMAX.n}));
 if(f.size>VMAX.mb*1048576)return mErr(w,'vid',t('vid.big',{mb:VMAX.mb}));
 const v={k:'f',n:String(f.name||'video').slice(0,200),up:0};st.vids.push(v);mRefresh(w);
 if(LOCAL){if(!/^video\//.test(f.type||'')&&!/\.(mp4|mov|m4v|webm|mkv|3gp)$/i.test(f.name||'')){st.vids.splice(st.vids.indexOf(v),1);mRefresh(w);return mErr(w,'vid',t('vid.e.not-video'))}
  idbPut(f).then(u=>{v.u=u;delete v.up;VST[u]='ready';mRefresh(w)}).catch(()=>{const i=st.vids.indexOf(v);if(i>=0)st.vids.splice(i,1);mRefresh(w);mErr(w,'vid',t('vid.e.other'))});return}
 const x=new XMLHttpRequest();v.xhr=x;x.open('POST','/api/upload/video');x.setRequestHeader('X-Kohai','1');
 x.setRequestHeader('X-File-Name',encodeURIComponent(v.n));x.setRequestHeader('Content-Type','application/octet-stream');
 let last=0;x.upload.onprogress=e=>{if(!e.lengthComputable)return;v.up=Math.min(99,Math.round(e.loaded/e.total*100));const now=Date.now();if(now-last>250){last=now;mRefresh(w)}};
 const fail=code=>{const i=st.vids.indexOf(v);if(i>=0)st.vids.splice(i,1);mRefresh(w);const k='vid.e.'+code;mErr(w,'vid',t(I18N[S.L]&&I18N[S.L][k]?k:'vid.e.other',{mb:VMAX.mb,min:VMAX.min}))};
 x.onload=()=>{delete v.xhr;let r={};try{r=JSON.parse(x.responseText)}catch(e){}
  if(x.status===200&&r.ok&&/^\/api\/media\/[\w-]{10,40}$/.test(r.url||'')){v.u=r.url;delete v.up;VST[v.u]='processing';mRefresh(w)}else fail(r.error||(x.status===413?'too-big':'other'))};
 x.onerror=()=>{delete v.xhr;fail('net')};x.send(f)}
/* what is stored in the post: only the fields the server accepts */
function mClean(list){return list.filter(v=>v.k==='y'?v.id:v.u).map(v=>{const o=v.k==='y'?{k:'y',id:v.id}:{k:'f',u:v.u,n:v.n};if(v.k==='y'&&v.n)o.n=String(v.n).slice(0,150);if(Number.isInteger(v.step))o.step=v.step;return o})}

/* new post: the box under the form, and the videos and links go into the post when it is published */
newPage=(function(prev){return function(){const h=prev();if(space()==='public'||!$){return h}
 const box=`<div id="np-media">${mBox('np')}</div>`;
 let out=h.replace(/(<div class="err" id="npErr"><\/div>)/,box+'$1');
 if(NP.type==='file')out=out.replace(/(<div class="err" id="npfile-err"><\/div>)/,`$1<small class="fhint">${t('nf.vendorPdf')}</small>`);
 return out}})(newPage);
document.addEventListener('input',e=>{if(e.target&&e.target.id==='npB'&&NP.type==='guide'&&NPM.vids.length)mRefresh('np')});
publish=(function(prev){return function(){if(NPM.vids.some(v=>v.up!=null)){mErr('np','vid',t('vid.wait'));return}
 const ids=(D.extra||[]).map(x=>x.id);const go=window.openPost;let opened=null;window.openPost=id=>{opened=id};
 try{prev()}finally{window.openPost=go}
 const p=(D.extra||[]).find(x=>!ids.includes(x.id));
 if(p){const vids=mClean(NPM.vids),links=NPM.links.slice();if(vids.length)p.vids=vids;if(links.length)p.links=links;if(vids.length||links.length)save();NPM={vids:[],links:[]}}
 if(opened)openPost(opened)}})(publish);

/* edit dialog: the same box, and nothing changes until Save */
editPost=(function(prev){return function(id){prev(id);const p=postById(id);if(!M||!p||p.public)return;
 MEDIT={pid:id,vids:JSON.parse(JSON.stringify(p.vids||[])),links:JSON.parse(JSON.stringify(p.links||[]))};
 const body=M.bodyFn;M.bodyFn=()=>body()+`<div id="ed-media">${mBox('ed')}</div>`;renderModal()}})(editPost);
document.addEventListener('input',e=>{if(e.target&&e.target.id==='edB'&&MEDIT&&MEDIT.vids.length)mRefresh('ed')});
saveEdit=(function(prev){return function(p){if(MEDIT&&MEDIT.pid===p.id&&MEDIT.vids.some(v=>v.up!=null)){mErr('ed','vid',t('vid.wait'));return false}
 const r=prev(p);if(r!==true||!MEDIT||MEDIT.pid!==p.id)return r;
 const ch={vids:mClean(MEDIT.vids),links:MEDIT.links.slice()};MEDIT=null;
 if((D.extra||[]).includes(p)){['vids','links'].forEach(k=>{if(ch[k].length)p[k]=ch[k];else delete p[k]})}
 else{D.over=D.over||{};D.over[p.id]=Object.assign({},D.over[p.id]||{},ch);Object.assign(p,ch)}
 save();return r}})(saveEdit);

/* --- showing them in a post --- */
const VST={};const VEL={};let VPOLL=null;
function vidCard(p,v,i){const steps=p.type==='guide'?(p.steps||[]):[];const cap=Number.isInteger(v.step)&&steps[v.step]?`<figcaption dir="auto">${esc(t('vid.stepT',{n:v.step+1,t:steps[v.step][1]||''}))}</figcaption>`:'';
 const key=p.id+'|'+i+'|'+(v.k==='y'?v.id:v.u);
 return `<figure class="vid" data-step="${Number.isInteger(v.step)?v.step:''}" data-key="${esc(key)}">${cap}<div class="vplay" data-k="${v.k}" data-u="${v.k==='f'?esc(v.u):''}" data-y="${v.k==='y'?esc(v.id):''}" data-n="${v.k==='y'?esc(v.n||''):''}"></div></figure>`}
postPage=(function(prev){return function(p){let h=prev(p);const vids=(p.vids||[]).filter(v=>v&&(v.k==='y'?/^[\w-]{11}$/.test(v.id||''):mediaOk(v.u)));
 const links=(p.links||[]).filter(l=>l&&linkOk(l.u));let add='';
 const nsteps=p.type==='guide'?(p.steps||[]).length:0;const loose=vids.filter(v=>!(Number.isInteger(v.step)&&v.step<nsteps)).length;
 if(vids.length)add+=(loose?`<div class="sec-h">${ms('movie')}${t('vid.title')}<small class="num">${loose}</small></div>`:'')+`<div class="vids" data-pid="${esc(p.id)}" ${loose?'':'style="display:none"'}>${vids.map((v,i)=>vidCard(p,v,i)).join('')}</div>`;
 if(links.length)add+=`<div class="sec-h">${ms('menu_book')}${t('lnk.title')}</div><div class="panel glass vlinks">${links.map(l=>`<a href="${esc(l.u)}" target="_blank" rel="noopener noreferrer"><span dir="auto">${esc(l.t||linkHost(l.u))}</span><small dir="ltr">${esc(linkHost(l.u))}</small>${ms('open_in_new')}</a>`).join('')}</div>`;
 if(p.type==='file'&&mediaOk(p.fileData)&&/\.pdf\b/i.test(p.file||'pdf'))
  h=h.replace(/(<a class="btn sm" download=)/,`<button class="btn sm" onclick="openPdfPost('${p.id}')">${ms('visibility')}${t('pdf.open')}</button>$1`).replace(/<a class="btn sm" download=/,'<a class="btn sm line" download=');
 if(!add)return h;const mark=`<div class="sec-h">${ms('chat')}`;const at=h.indexOf(mark);
 return at>=0?h.slice(0,at)+add+h.slice(at):h+add}})(postPage);
/* after each render: players are made once and kept, so a refresh of the page does not stop a playing video;
   a video for a step moves into that step */
function vidDecorate(){const box=document.querySelector('.vids[data-pid]');let waiting=false;
 document.querySelectorAll('.vplay').forEach(el=>{const fig=el.closest('.vid');const key=fig&&fig.dataset.key;if(!key)return;
  if(el.dataset.k==='y'){let n=VEL[key];if(!n){n=VEL[key]=document.createElement('div');n.className='vyt-ph';
    n.innerHTML=`<button type="button" class="ytplay">${ms('play_circle',1)}<b dir="auto">${el.dataset.n?esc(el.dataset.n):t('vid.ytPlay')}</b><small>${t('vid.ytNote')}</small></button>`;
    if(!el.dataset.n)ytTitle(el.dataset.y).then(x=>{const b=n.querySelector('.ytplay b');if(x&&b)b.textContent=x});
    if(!/^https?:$/.test(location.protocol)){n.firstChild.onclick=()=>window.open('https://www.youtube.com/watch?v='+encodeURIComponent(el.dataset.y),'_blank','noopener');n.querySelector('small').textContent=t('vid.ytOpen')}
    else n.firstChild.onclick=()=>{const f=document.createElement('iframe');f.src='https://www.youtube-nocookie.com/embed/'+encodeURIComponent(el.dataset.y)+'?autoplay=1&rel=0';
     f.title='YouTube';f.allow='autoplay; encrypted-media; picture-in-picture; fullscreen';f.allowFullscreen=true;
     f.referrerPolicy='strict-origin-when-cross-origin';/* YouTube refuses to play without the origin (error 153) */
     f.setAttribute('sandbox','allow-scripts allow-same-origin allow-presentation allow-popups');n.innerHTML='';n.appendChild(f)}}
   el.replaceWith(n);return}
  const u=el.dataset.u;const st=VST[u];
  if(LOCAL&&u.startsWith('idb:'))VST[u]='ready';
  if(VST[u]==='ready'){let n=VEL[key];if(!n||n.tagName!=='VIDEO'){n=VEL[key]=document.createElement('video');n.controls=true;n.preload='metadata';n.playsInline=true;
    if(u.startsWith('idb:'))idbUrl(u).then(x=>{if(x)n.src=x});else{n.poster=u+'/poster';n.src=u}}el.replaceWith(n);return}
  el.innerHTML=st==='failed'?`<div class="vmsg">${ms('error')}${t('vid.failed')}</div>`:`<div class="vmsg">${ms('hourglass_top')}${t('vid.processing')}</div>`;
  if(st!=='failed')waiting=true;if(st===undefined)vidState(u)});
 if(box){const steps=document.querySelectorAll('.steps .step');box.querySelectorAll('.vid[data-step]').forEach(f=>{const k=f.dataset.step;if(k===''||!steps[+k])return;
  const tgt=steps[+k].lastElementChild;if(tgt&&!tgt.contains(f)){f.classList.add('instep');tgt.appendChild(f)}});
}
 clearTimeout(VPOLL);if(waiting)VPOLL=setTimeout(()=>{Object.keys(VST).forEach(u=>{if(VST[u]==='processing')vidState(u)})},8000)}
function idbLinks(){document.querySelectorAll('a[href^="idb:"]').forEach(a=>{const u=a.getAttribute('href');a.removeAttribute('href');idbUrl(u).then(x=>{if(x)a.href=x})})}
function vidState(u){if(VST[u+'#asking'])return;VST[u+'#asking']=1;
 fetch(u+'/info',{credentials:'same-origin'}).then(r=>r.ok?r.json():{state:'failed'}).then(j=>{const was=VST[u];VST[u]=j.state||'failed';delete VST[u+'#asking'];if(was!==VST[u])vidDecorate();else if(VST[u]==='processing')vidDecorate()})
  .catch(()=>{delete VST[u+'#asking']})}
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{vidDecorate();if(LOCAL)idbLinks()}catch(e){}return r}})(render);

/* --- the PDF viewer: PDF.js from this server, pages drawn as they come into view --- */
let PDFLIB=null;
function openPdfPost(id){const p=postById(id);if(p)openPdf(p.fileData,String(p.file||'').split(' ')[0])}
function inlineUrl(id){const el=document.getElementById(id);const bin=atob(el.textContent.trim());const a=new Uint8Array(bin.length);for(let i=0;i<bin.length;i++)a[i]=bin.charCodeAt(i);
 return URL.createObjectURL(new Blob([a],{type:'text/javascript'}))}
async function pdfLib(){if(!PDFLIB){if(LOCAL){PDFLIB=await import(inlineUrl('pdfjs-main'));PDFLIB.GlobalWorkerOptions.workerSrc=inlineUrl('pdfjs-worker')}
 else{PDFLIB=await import('/pdfjs/pdf.min.mjs');PDFLIB.GlobalWorkerOptions.workerSrc='/pdfjs/pdf.worker.min.mjs'}}return PDFLIB}
const PV={doc:null,zoom:1,obs:null,url:''};
function pdfClose(){const o=$('pdfv');if(o)o.remove();if(PV.obs)PV.obs.disconnect();if(PV.doc)try{PV.doc.destroy()}catch(e){}PV.doc=null;document.removeEventListener('keydown',pdfKey)}
function pdfKey(e){if(e.key==='Escape')pdfClose()}
async function openPdf(url,name){if(!mediaOk(url))return;pdfClose();PV.url=url;PV.zoom=1;
 const o=document.createElement('div');o.id='pdfv';o.setAttribute('role','dialog');o.setAttribute('aria-label',name||'PDF');
 o.innerHTML=`<div class="pvbar"><button type="button" class="icon-btn" onclick="pdfClose()" title="${t('pdf.close')}" aria-label="${t('pdf.close')}">${ms('close')}</button><b dir="auto">${esc(name||'PDF')}</b><small id="pvn"></small>
  <button type="button" class="icon-btn" onclick="pdfZoom(-1)" title="${t('pdf.zout')}" aria-label="${t('pdf.zout')}">${ms('zoom_out')}</button><button type="button" class="icon-btn" onclick="pdfZoom(1)" title="${t('pdf.zin')}" aria-label="${t('pdf.zin')}">${ms('zoom_in')}</button>
  <a class="icon-btn" href="${url.startsWith('idb:')?'':url}" data-u="${url}" download="${esc(name||'file.pdf')}" title="${t('p.download')}" aria-label="${t('p.download')}">${ms('download')}</a></div><div class="pvbody" id="pvbody"><div class="vmsg">${t('pdf.loading')}</div></div>`;
 document.body.appendChild(o);document.addEventListener('keydown',pdfKey);if(url.startsWith('idb:'))idbUrl(url).then(x=>{const a=o.querySelector('a[data-u]');if(a&&x)a.href=x});
 try{const lib=await pdfLib();
  const src=url.startsWith('idb:')?{data:new Uint8Array(await (await idbGet(url)).arrayBuffer()),useWasm:false}
   :{url,withCredentials:true,cMapUrl:'/pdfjs/cmaps/',cMapPacked:true,standardFontDataUrl:'/pdfjs/standard_fonts/',wasmUrl:'/pdfjs/wasm/',iccUrl:'/pdfjs/iccs/'};
  PV.doc=await lib.getDocument(Object.assign({enableXfa:false,isEvalSupported:false},src)).promise;
  if(!$('pdfv'))return;$('pvn').textContent=t('pdf.pages',{n:PV.doc.numPages});pdfLayout()}
 catch(e){const b=$('pvbody');if(b)b.innerHTML=`<div class="vmsg">${ms('error')}${t('pdf.fail')}</div>`}}
async function pdfLayout(){const b=$('pvbody');if(!b||!PV.doc)return;const first=await PV.doc.getPage(1);const vp=first.getViewport({scale:1});
 const w=Math.min(b.clientWidth-24,1100)*PV.zoom;const k=w/vp.width;b.innerHTML='';if(PV.obs)PV.obs.disconnect();
 PV.obs=new IntersectionObserver(es=>es.forEach(en=>{const d=en.target;if(en.isIntersecting){if(!d.dataset.done)pdfDraw(d,k)}else if(d.dataset.done){d.innerHTML='';delete d.dataset.done}}),{root:b,rootMargin:'800px 0px'});
 for(let i=1;i<=PV.doc.numPages;i++){const d=document.createElement('div');d.className='pvpage';d.dataset.n=i;d.style.width=Math.round(vp.width*k)+'px';d.style.height=Math.round(vp.height*k)+'px';b.appendChild(d);PV.obs.observe(d)}}
async function pdfDraw(d,k){d.dataset.done=1;try{const pg=await PV.doc.getPage(+d.dataset.n);const vp=pg.getViewport({scale:k});const dpr=Math.min(2,window.devicePixelRatio||1);
 const c=document.createElement('canvas');c.width=Math.floor(vp.width*dpr);c.height=Math.floor(vp.height*dpr);c.style.width='100%';c.style.height='100%';
 d.style.height=Math.round(vp.height)+'px';d.innerHTML='';d.appendChild(c);await pg.render({canvas:c,canvasContext:c.getContext('2d'),viewport:vp,transform:dpr!==1?[dpr,0,0,dpr,0,0]:null}).promise}catch(e){}}
function pdfZoom(dir){PV.zoom=Math.max(.5,Math.min(3,PV.zoom*(dir>0?1.25:.8)));pdfLayout()}

(function(){const s=document.createElement('style');s.textContent=`
.vbox{display:flex;flex-direction:column;gap:8px;padding:10px;border-radius:14px;background:var(--soft);border:1px solid var(--line);color:var(--text)}
.vbox .btn.line,.vbox .btn.tonal{color:var(--text)}
.vrow{display:flex;align-items:center;gap:8px;min-width:0}.vrow .vname{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.vrow select{max-width:46%;min-height:32px}.vrow .vurl{opacity:.7;max-width:40%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.vprog{width:90px;height:6px;border-radius:3px;background:var(--line);overflow:hidden;flex:none}.vprog span{display:block;height:100%;background:var(--pri,#0053C5)}
.vyt[hidden]{display:none!important}.vbox .err:empty{display:none}
.vbtns,.vyt,.vlink{display:flex;flex-wrap:wrap;gap:6px;align-items:center}.vyt input,.vlink input{flex:1;min-width:140px}
.vids{display:grid;gap:12px;margin-top:6px}.vid{margin:0}.vid figcaption{font-weight:600;margin-bottom:6px}
.vid video,.vid iframe{width:100%;aspect-ratio:16/9;border:0;border-radius:14px;background:#000;display:block}
.vid.instep{margin-top:10px}.vid.instep figcaption{display:none}.vmsg{display:flex;gap:8px;align-items:center;padding:14px;border-radius:14px;background:var(--soft);border:1px dashed var(--line);color:var(--text)}
.vyt-ph .ytplay{width:100%;aspect-ratio:16/9;border:0;border-radius:14px;background:#111;color:#fff;display:flex;flex-direction:column;gap:6px;align-items:center;justify-content:center;cursor:pointer;font:inherit}
.vyt-ph .ytplay .ms{font-size:56px}.vyt-ph .ytplay small{opacity:.75}
.vlinks{display:flex;flex-direction:column;gap:4px;padding:8px}.vlinks a{display:flex;gap:10px;align-items:center;padding:10px;border-radius:10px;text-decoration:none;color:inherit}
.vlinks a:hover{background:var(--soft)}.vlinks a span{flex:1}.vlinks a small{opacity:.7}
#pdfv{position:fixed;inset:0;z-index:9999;background:rgba(10,14,20,.92);display:flex;flex-direction:column}
#pdfv .pvbar{display:flex;align-items:center;gap:6px;padding:8px 10px;background:#0e2a47;color:#fff}#pdfv .pvbar b{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
#pdfv .pvbar .icon-btn{color:#fff}#pdfv .pvbar small{opacity:.8}
#pdfv .pvbody{flex:1;overflow:auto;padding:12px;display:flex;flex-direction:column;align-items:center;gap:12px}
#pdfv .pvpage{background:#fff;box-shadow:0 2px 12px rgba(0,0,0,.4);flex:none;max-width:none}#pdfv .vmsg{color:#fff}`;document.head.appendChild(s)})();

if(LOCAL)pickFile=(function(prev){return function(kind){if(kind!=='file')return prev(kind);const i=document.createElement('input');i.type='file';i.accept='application/pdf,.pdf';
 i.onchange=()=>{const f=i.files[0];const err=$('npfile-err');if(!f)return;if(err)err.textContent='';
  if(!/pdf$/i.test(f.type)&&!/\.pdf$/i.test(f.name))return err&&(err.textContent=t('nf.onlyPdf'));
  if(f.size>FMAX.file*1048576)return err&&(err.textContent=t('nf.tooBig',{n:FMAX.file}));
  idbPut(f).then(u=>{NP.file={name:f.name,size:f.size,data:u};render()}).catch(()=>{if(err)err.textContent=t('pdf.saveFail')})};i.click()}})(pickFile);
