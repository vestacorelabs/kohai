/* ================= photos in every post =================
   A post is a guide, a fault, a file or a question, and any of them can carry photos (p.pics, up to 10).
   "Photo" is no longer a kind of post: old photo posts still show, but new ones are not made.
   Photos are made smaller in the browser (1600 px on the long side) and the server encodes them again,
   which removes location and camera details. */
Object.assign(I18N.he,{'pic.title':'תמונות','pic.cam':'לצלם','pic.gal':'מהגלריה','pic.hint':'עד {n} תמונות. המיקום ופרטי המצלמה נמחקים מהן.',
 'pic.max':'אפשר עד {n} תמונות בפרסום.','pic.bad':'הקובץ הזה לא תמונה.','pic.remove':'להסיר את התמונה','pic.open':'תמונה {i} מתוך {n}','pic.prev':'הקודמת','pic.next':'הבאה','pic.close':'סגירה','pic.wait':'מכינים את התמונה…'});
Object.assign(I18N.en,{'pic.title':'Photos','pic.cam':'Take a photo','pic.gal':'From gallery','pic.hint':'Up to {n} photos. Location and camera details are removed.',
 'pic.max':'A post can have up to {n} photos.','pic.bad':'This file is not a picture.','pic.remove':'Remove photo','pic.open':'Photo {i} of {n}','pic.prev':'Previous','pic.next':'Next','pic.close':'Close','pic.wait':'Preparing the photo…'});
delete TYPES.photo;
if(D&&D.org&&D.org.types)delete D.org.types.photo;
const PMAX=10;let PICS={np:[],ed:[]};let PICBUSY={np:0,ed:0};
const picOk=u=>/^(data:image\/(jpeg|png);base64,|\/api\/media\/[\w-]{10,40}$)/.test(u||'');
function picsBox(w){const list=PICS[w]||[];
 return `<label>${t('pic.title')}</label><div class="vbox picbox">${list.length?`<div class="picgrid">${list.map((u,i)=>`<div class="picthumb"><img src="${esc(u)}" alt="${t('pic.open',{i:i+1,n:list.length})}"><button type="button" class="picrm" onclick="picRm('${w}',${i})" title="${t('pic.remove')}" aria-label="${t('pic.remove')}">${ms('close')}</button></div>`).join('')}</div>`:''}
  ${PICBUSY[w]?`<small class="fhint">${t('pic.wait')}</small>`:''}
  ${list.length<PMAX?`<div class="vbtns"><button type="button" class="btn sm tonal" onclick="picPick('${w}',1)">${ms('photo_camera')}${t('pic.cam')}</button><button type="button" class="btn sm line" onclick="picPick('${w}',0)">${ms('photo_library')}${t('pic.gal')}</button></div>`:''}
  <div class="err" id="${w}-pic-err"></div><small class="fhint">${t('pic.hint',{n:PMAX})}</small></div>`}
mBox=(function(prev){return function(w){return picsBox(w)+prev(w)}})(mBox);
function picRm(w,i){PICS[w].splice(i,1);mRefresh(w,'pic')}
function picShrink(f){return new Promise((ok,no)=>{if(!/^image\//.test(f.type||''))return no('bad');const r=new FileReader();
 r.onload=()=>{const im=new Image();im.onload=()=>{const k=Math.min(1,1600/Math.max(im.width,im.height));const c=document.createElement('canvas');
   c.width=Math.round(im.width*k);c.height=Math.round(im.height*k);c.getContext('2d').drawImage(im,0,0,c.width,c.height);ok(c.toDataURL('image/jpeg',.85))};
  im.onerror=()=>no('bad');im.src=r.result};r.onerror=()=>no('bad');r.readAsDataURL(f)})}
function picPick(w,cam){const inp=document.createElement('input');inp.type='file';inp.accept='image/*';if(cam)inp.setAttribute('capture','environment');else inp.multiple=true;
 inp.onchange=async()=>{const files=[...inp.files];mErr(w,'pic','');
  for(const f of files){if(PICS[w].length>=PMAX){mErr(w,'pic',t('pic.max',{n:PMAX}));break}
   PICBUSY[w]++;mRefresh(w);try{PICS[w].push(await picShrink(f))}catch(e){mErr(w,'pic',t('pic.bad'))}PICBUSY[w]--;const e=$(w+'-pic-err');if(e&&e.textContent===t('pic.wait'))e.textContent='';mRefresh(w)}};inp.click()}
function picsOf(p){return (p.pics||[]).filter(picOk)}

/* new post: the photos go into the post when it is published */
publish=(function(prev){return function(){if(PICBUSY.np){mErr('np','pic',t('pic.wait'));return}
 const pics=PICS.np.slice();const ids=(D.extra||[]).map(x=>x.id);const go=window.openPost;let opened=null;window.openPost=id=>{opened=id};
 try{prev()}finally{window.openPost=go}
 const p=(D.extra||[]).find(x=>!ids.includes(x.id));if(p&&pics.length){p.pics=pics;save()}if(p)PICS.np=[];
 if(opened)openPost(opened)}})(publish);
/* edit dialog: the same, nothing changes until Save */
editPost=(function(prev){return function(id){const p=postById(id);PICS.ed=p?JSON.parse(JSON.stringify(p.pics||[])):[];prev(id)}})(editPost);
saveEdit=(function(prev){return function(p){if(PICBUSY.ed){mErr('ed','pic',t('pic.wait'));return false}const r=prev(p);if(r!==true)return r;
 const pics=PICS.ed.slice();if((D.extra||[]).includes(p)){if(pics.length)p.pics=pics;else delete p.pics}
 else{D.over=D.over||{};D.over[p.id]=Object.assign({},D.over[p.id]||{},{pics});p.pics=pics}save();return r}})(saveEdit);

/* showing them: the first photo on the card, all of them in the post, large in a viewer */
card=(function(prev){return function(p){let h=prev(p);const pics=picsOf(p);if(!pics.length)return h;
 return h.replace(/(<article[^>]*>)/,`$1<div class="cardpic"><img src="${esc(pics[0])}" alt="" loading="lazy">${pics.length>1?`<span class="picn">${ms('photo_library')}${pics.length}</span>`:''}</div>`)}})(card);
postPage=(function(prev){return function(p){let h=prev(p);const pics=picsOf(p);if(!pics.length)return h;
 const add=`<div class="picgrid big postpics">${pics.map((u,i)=>`<button type="button" class="picthumb" onclick="picView('${p.id}',${i})" aria-label="${t('pic.open',{i:i+1,n:pics.length})}"><img src="${esc(u)}" alt="" loading="lazy"></button>`).join('')}</div>`;
 const mark=`<div class="sec-h">${ms('movie')}`;let at=h.indexOf(mark);if(at<0)at=h.indexOf(`<div class="sec-h">${ms('chat')}`);
 return at>=0?h.slice(0,at)+add+h.slice(at):h+add}})(postPage);
let PV2={pid:null,i:0};
function picView(pid,i){PV2={pid,i};picDraw()}
function picDraw(){const p=postById(PV2.pid);const pics=p?picsOf(p):[];if(!pics.length)return picClose();const n=pics.length;PV2.i=(PV2.i+n)%n;
 let o=$('picv');if(!o){o=document.createElement('div');o.id='picv';o.setAttribute('role','dialog');o.setAttribute('aria-modal','true');
  (document.querySelector('#root>.th')||document.body).appendChild(o);document.addEventListener('keydown',picKey)}
 const rtl=getComputedStyle(o).direction==='rtl';const prevI=rtl?'chevron_right':'chevron_left',nextI=rtl?'chevron_left':'chevron_right';
 o.innerHTML=`<div class="pvtop"><b>${t('pic.open',{i:PV2.i+1,n})}</b><button type="button" class="icon-btn" onclick="picClose()" aria-label="${t('pic.close')}" title="${t('pic.close')}">${ms('close')}</button></div>
  <div class="pvimg">${n>1?`<button type="button" class="pvnav" onclick="PV2.i--;picDraw()" aria-label="${t('pic.prev')}">${ms(prevI)}</button>`:''}<img src="${esc(pics[PV2.i])}" alt="">${n>1?`<button type="button" class="pvnav" onclick="PV2.i++;picDraw()" aria-label="${t('pic.next')}">${ms(nextI)}</button>`:''}</div>`;
 o.addEventListener('click',e=>{if(e.target===o)picClose()});const c=o.querySelector('.pvtop .icon-btn');if(c)c.focus()}
function picKey(e){if(!$('picv'))return;if(e.key==='Escape')picClose();
 const rtl=document.dir==='rtl'||document.documentElement.dir==='rtl';
 if(e.key==='ArrowLeft'){PV2.i+=rtl?1:-1;picDraw()}if(e.key==='ArrowRight'){PV2.i+=rtl?-1:1;picDraw()}}
function picClose(){const o=$('picv');if(o)o.remove();document.removeEventListener('keydown',picKey)}

(function(){const s=document.createElement('style');s.textContent=`
.types6{grid-template-columns:repeat(4,1fr)}
.picgrid{display:grid;grid-template-columns:repeat(auto-fill,minmax(84px,1fr));gap:8px}
.picgrid.big{grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:10px;margin-top:6px}
.picthumb{position:relative;aspect-ratio:1;border-radius:12px;overflow:hidden;border:1px solid var(--line);background:var(--soft);padding:0;cursor:pointer}
.picthumb img{width:100%;height:100%;object-fit:cover;display:block}
.picrm{position:absolute;top:4px;inset-inline-end:4px;width:28px;height:28px;border-radius:50%;border:0;background:rgba(0,0,0,.6);color:#fff;display:grid;place-items:center;cursor:pointer}
.picrm .ms{font-size:18px}
.cardpic{position:relative;margin:-2px -2px 10px;border-radius:12px;overflow:hidden;aspect-ratio:16/9;background:var(--soft)}
.cardpic img{width:100%;height:100%;object-fit:cover;display:block}
.picn{position:absolute;bottom:8px;inset-inline-start:8px;display:inline-flex;gap:4px;align-items:center;padding:3px 9px;border-radius:999px;background:rgba(0,0,0,.6);color:#fff;font-size:12px}
.picn .ms{font-size:16px}
#picv{position:fixed;inset:0;z-index:9998;background:rgba(5,10,18,.94);display:flex;flex-direction:column}
#picv .pvtop{display:flex;align-items:center;justify-content:space-between;padding:10px 14px;color:#fff}
#picv .pvtop .icon-btn{color:#fff}
#picv .pvimg{flex:1;display:flex;align-items:center;justify-content:center;gap:8px;padding:0 8px 16px;min-height:0}
#picv .pvimg img{max-width:100%;max-height:100%;object-fit:contain;border-radius:8px;min-width:0}
#picv .pvnav{flex:none;width:44px;height:44px;border-radius:50%;border:0;background:rgba(255,255,255,.14);color:#fff;display:grid;place-items:center;cursor:pointer}`;document.head.appendChild(s)})();
