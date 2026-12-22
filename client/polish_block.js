/* ================= polish: keyboard, spacing, the tour, unsaved changes =================
   Works with and without the server (the app reference file uses it too). */

/* the show-password eye is a mouse helper: Tab goes from one field to the next */
addEyes=(function(prev){return function(){prev();document.querySelectorAll('.pwwrap .eye').forEach(b=>{b.tabIndex=-1})}})(addEyes);

/* the welcome tour: the card keeps its size and the slides move sideways, instead of the window jumping */
let TOURDIR=0;
function tourGo(d){const box=document.querySelector('#modal .tour');const reduce=matchMedia('(prefers-reduced-motion: reduce)').matches;
 const go=()=>{TOUR+=d;TOURDIR=d;renderModal()};
 if(!box||reduce)return go();
 box.classList.add(d>0?'tour-out-next':'tour-out-prev');setTimeout(go,140)}
tourBody=(function(prev){return function(){let h=prev();
 h=h.replace(/onclick="TOUR--;renderModal\(\)"/,'onclick="tourGo(-1)"').replace(/onclick="TOUR\+\+;renderModal\(\)"/,'onclick="tourGo(1)"');
 const cls=TOURDIR>0?' tour-in-next':TOURDIR<0?' tour-in-prev':'';TOURDIR=0;
 return h.replace('<div class="tour">',`<div class="tour${cls}">`)}})(tourBody);
document.addEventListener('keydown',e=>{if(!M||!document.querySelector('#modal .tour'))return;
 const n=tourSlides().length,back=document.dir==='rtl'?'ArrowRight':'ArrowLeft',fwd=document.dir==='rtl'?'ArrowLeft':'ArrowRight';
 if(e.key===fwd&&TOUR<n-1){e.preventDefault();tourGo(1)}else if(e.key===back&&TOUR>0){e.preventDefault();tourGo(-1)}});

/* ---- leaving with changes that were not saved ----
   Typing in a field marks the page (or the open window) as changed. Saving clears it. Going back,
   moving to another screen, closing the window or the tab asks first. */
Object.assign(I18N.he,{'lv.title':'השינויים לא נשמרו','lv.body':'מה שכתבת כאן יימחק אם תצא עכשיו.','lv.stay':'להישאר ולשמור','lv.go':'לצאת בלי לשמור'});
Object.assign(I18N.en,{'lv.title':'Your changes are not saved','lv.body':'What you wrote here will be lost if you leave now.','lv.stay':'Stay and save','lv.go':'Leave without saving'});
const DIRTY={page:false,modal:false};
const DIRTY_SKIP='#q,#lu,#lp,#mfaC,#vfC,[id^=rg],[data-nodirty],.langsw *,input[type=checkbox],input[type=radio],input[type=file],input[type=range]';
document.addEventListener('input',e=>{const x=e.target;if(!x||!x.matches||!x.matches('input,textarea,select')||x.matches(DIRTY_SKIP))return;
 if(x.closest('#modal'))DIRTY.modal=true;else DIRTY.page=true},true);
save=(function(prev){return function(){DIRTY.page=false;if(!M)DIRTY.modal=false;return prev.apply(this,arguments)}})(save);
modalSave=(function(prev){return function(){const r=prev.apply(this,arguments);if(!M)DIRTY.modal=false;return r}})(modalSave);
closeModal=(function(prev){return function(){DIRTY.modal=false;return prev.apply(this,arguments)}})(closeModal);
function askLeave(then){let box=document.getElementById('leaveBox');if(box)box.remove();
 box=document.createElement('div');box.id='leaveBox';box.className='leavebox';box.setAttribute('role','alertdialog');box.setAttribute('aria-modal','true');box.setAttribute('aria-labelledby','lvT');
 box.innerHTML=`<div class="leavecard"><h3 id="lvT">${ms('edit_off')}${t('lv.title')}</h3><p>${t('lv.body')}</p><div class="leaveacts"><button class="btn" id="lvStay">${t('lv.stay')}</button><button class="btn line" id="lvGo">${t('lv.go')}</button></div></div>`;
 (document.querySelector('#root>.th')||document.querySelector('#root>div')||document.body).appendChild(box);const stay=box.querySelector('#lvStay');stay.focus();
 stay.onclick=()=>box.remove();box.querySelector('#lvGo').onclick=()=>{box.remove();then()};
 box.addEventListener('keydown',e=>{if(e.key==='Escape'){e.stopPropagation();box.remove()}});
 box.addEventListener('click',e=>{if(e.target===box)box.remove()})}
function guardPage(fn){return function(){const a=arguments,self=this;if(DIRTY.page&&!M){askLeave(()=>{DIRTY.page=false;fn.apply(self,a)});return}return fn.apply(self,a)}}
go=guardPage(go);pageBack=guardPage(pageBack);navTo=guardPage(navTo);openPost=guardPage(openPost);
/* closing the window by the user (Cancel, the background, Esc) asks when something was typed in it */
document.addEventListener('click',e=>{if(!M||!DIRTY.modal||document.getElementById('leaveBox'))return;const x=e.target;
 const closer=x.id==='modal'||(x.closest&&x.closest('#mAct [onclick="closeModal()"]'));if(!closer)return;
 e.stopImmediatePropagation();e.preventDefault();askLeave(()=>{DIRTY.modal=false;closeModal()})},true);
document.addEventListener('keydown',e=>{if(e.key!=='Escape'||!M||!DIRTY.modal||document.getElementById('leaveBox'))return;
 e.stopImmediatePropagation();e.preventDefault();askLeave(()=>{DIRTY.modal=false;closeModal()})},true);
addEventListener('beforeunload',e=>{if(DIRTY.page||DIRTY.modal){e.preventDefault();e.returnValue=''}});

/* ---- spacing and lines ----
   .line is also the name of a list row (padding 8px 0), so every outlined button lost its side padding.
   Buttons, chips and panels get room around their text; a panel title has one line under it, not two. */
(function(){const st=document.createElement('style');st.textContent=`
.btn{padding:9px 18px;min-height:38px;line-height:1.25;border-bottom-width:0}
.btn.line{padding:9px 18px;border:1px solid var(--line)}
.btn.sm,.btn.sm.line{padding:7px 14px;min-height:34px}
.btn.ghost{padding:8px 14px}
.btn.sm.ghost{padding:6px 12px}
.mAct .btn,.mAct .btn.line{padding:10px 20px;min-height:42px}
.pill{padding:3px 10px;line-height:1.45}
.tag{padding-inline:10px}
.tagIn,#tagIn{padding-inline:12px!important}
.panel{padding:18px 20px}
.appmode .panel{padding:14px 16px}
.panel>h4{padding-bottom:10px;margin-bottom:4px;border-bottom:1px solid var(--line)}
.panel>h4+*:not(p):not(.small){border-top-color:transparent!important}
.panel>h4>small,.panel>h4>.muted,.panel>h4>.small{display:none!important}
.setrow,.gdrow{padding:13px 0}
select,input:not([type=checkbox]):not([type=radio]),textarea{padding-inline:12px}
.toolbar select,.tools select{padding-inline:10px 28px}
.tour{transition:opacity .14s ease}
.tour-out-next,.tour-out-prev{opacity:0}
.tour-in-next,.tour-in-prev{animation:tourIn .22s ease both}
@keyframes tourIn{from{opacity:0}to{opacity:1}}
.toursheet .tour h3{min-height:1.4em}
.toursheet .tour p{min-height:6.4em}
.leavebox{position:fixed;inset:0;z-index:200;display:grid;place-items:center;background:rgba(5,12,24,.55);padding:16px}
.leavecard{background:var(--glass-strong,#fff);color:var(--text);border:1px solid var(--glass-line);border-radius:16px;padding:22px 24px;max-width:400px;width:100%;box-shadow:0 20px 50px rgba(0,0,0,.35)}
.leavecard h3{display:flex;align-items:center;gap:8px;margin:0 0 8px;font-size:17px}
.leavecard p{margin:0 0 18px;color:var(--muted);line-height:1.6}
.leaveacts{display:flex;gap:10px;flex-wrap:wrap}
@media (prefers-reduced-motion: reduce){.tour,.tour-in-next,.tour-in-prev{transition:none;animation:none}}`;document.head.appendChild(st)})();

/* Organization settings: "Security and privacy" was one tall panel, so the two columns never balanced.
   It is split in two after render: sign-in and security, then privacy and deleted accounts. */
Object.assign(I18N.he,{'sx.secT':'כניסה ואבטחה','sx.privT':'פרטיות ומחיקת חשבונות'});
Object.assign(I18N.en,{'sx.secT':'Sign-in and security','sx.privT':'Privacy and deleted accounts'});
(function(){const prev=render;render=function(){prev();try{
 const h=[...document.querySelectorAll('section.setsec>h4')].find(x=>x.textContent.indexOf(t('s2.sec'))>=0);if(!h||h.dataset.split)return;
 const secEl=h.parentElement;const lab=[...secEl.querySelectorAll('label.sw b, .setrow b, .gdrow b')].find(b=>b.textContent.trim()===t('s2.selfDel').trim());
 if(!lab)return;let start=lab.closest('label.sw,.setrow,.gdrow');while(start&&start.parentElement!==secEl)start=start.parentElement;if(!start)return;
 const ns=document.createElement('section');ns.className=secEl.className;ns.innerHTML=`<h4>${ms('privacy_tip')}${t('sx.privT')}</h4>`;
 let n=start;while(n){const nx=n.nextSibling;ns.appendChild(n);n=nx}
 secEl.after(ns);h.dataset.split='1';const ic=h.querySelector('.ms');h.textContent='';if(ic)h.appendChild(ic);h.append(t('sx.secT'))}catch(e){}}})();
