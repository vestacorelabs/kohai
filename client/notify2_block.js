/* notify2_block: the bell.
   - The panel groups notifications by day, shows relative times, and filters to unread.
   - A notification that arrives while the page is open shows a short message with an "open" button.
   - The tab title and the installed-app badge show how many are unread.
   - Optional, per device: a system notification when the site is in the background (asked once, in Settings). */
Object.assign(I18N.he,{
 'nt2.all':'הכל','nt2.unread':'לא נקראו ({n})','nt2.today':'היום','nt2.yday':'אתמול',
 'nt2.now':'עכשיו','nt2.min':'לפני {n} דקות','nt2.min1':'לפני דקה','nt2.hr':'לפני {n} שעות','nt2.hr1':'לפני שעה',
 'nt2.noneUnread':'קראת הכל.','nt2.settings':'מה מופיע כאן',
 'nt2.new':'התראה חדשה','nt2.newN':'{n} התראות חדשות','nt2.open':'פתיחה',
 'nt2.push':'התראות במכשיר הזה גם כשהאתר ברקע','nt2.pushH':'הדפדפן יציג התראה גם כשאתה בלשונית אחרת. ההגדרה נשמרת רק במכשיר הזה.',
 'nt2.pushDenied':'הדפדפן חוסם התראות מהאתר הזה. אפשר לאפשר אותן בהגדרות האתר בדפדפן.',
 'nt2.pushNo':'הדפדפן הזה לא תומך בהתראות.'});
Object.assign(I18N.en,{
 'nt2.all':'All','nt2.unread':'Unread ({n})','nt2.today':'Today','nt2.yday':'Yesterday',
 'nt2.now':'Just now','nt2.min':'{n} minutes ago','nt2.min1':'A minute ago','nt2.hr':'{n} hours ago','nt2.hr1':'An hour ago',
 'nt2.noneUnread':'You have read everything.','nt2.settings':'What shows here',
 'nt2.new':'New notification','nt2.newN':'{n} new notifications','nt2.open':'Open',
 'nt2.push':'Notify me on this device when the site is in the background','nt2.pushH':'The browser shows a notification even when you are in another tab. This setting is saved on this device only.',
 'nt2.pushDenied':'The browser blocks notifications from this site. You can allow them in the browser’s site settings.',
 'nt2.pushNo':'This browser does not support notifications.'});

const NT2={filter:'all',seen:null,baseTitle:document.title};
const NOTE_TONE={comment:'blue',answer:'blue',accepted:'green',taskWait:'amber',taskOk:'green',taskBack:'red'};
function nt2Ago(ts){const s=Math.max(0,Date.now()/1000-ts);
 if(s<60)return t('nt2.now');if(s<3600){const m=Math.floor(s/60);return m===1?t('nt2.min1'):t('nt2.min',{n:m})}
 if(s<6*3600){const h=Math.floor(s/3600);return h===1?t('nt2.hr1'):t('nt2.hr',{n:h})}
 return new Date(ts*1000).toTimeString().slice(0,5)}
function nt2Day(ts){const d=new Date(ts*1000),n=new Date(),y=new Date(Date.now()-864e5);
 if(d.toDateString()===n.toDateString())return t('nt2.today');if(d.toDateString()===y.toDateString())return t('nt2.yday');
 return d.toLocaleDateString(S.L==='he'?'he-IL':'en-US',{weekday:'long',day:'numeric',month:'numeric'})}
function nt2Read(){return ((D.nread||{})[me().id])||[]}
function nt2Go(id){markRead(0,id);render()}

openNotifs=function(){openModal(`${ms('notifications')} ${t('h.notif')}`,()=>{
 const r=nt2Read(),all=(D.notes||[]).slice().sort((a,b)=>b.ts-a.ts),un=all.filter(n=>!r.includes(n.id));
 const list=NT2.filter==='unread'?un:all;
 let html=`<div class="nt2tabs" role="tablist">
  <button role="tab" aria-selected="${NT2.filter==='all'}" class="${NT2.filter==='all'?'on':''}" onclick="NT2.filter='all';renderModal()">${t('nt2.all')}</button>
  <button role="tab" aria-selected="${NT2.filter==='unread'}" class="${NT2.filter==='unread'?'on':''}" onclick="NT2.filter='unread';renderModal()">${t('nt2.unread',{n:un.length})}</button>
  ${un.length?`<button class="btn sm ghost nt2all" onclick="markRead(1);renderModal();render()">${ms('done_all')}${t('nt.allRead')}</button>`:''}</div>`;
 if(!list.length){html+=`<div class="nt2empty">${ms(NT2.filter==='unread'?'done_all':'notifications_off')}<p>${NT2.filter==='unread'&&all.length?t('nt2.noneUnread'):t('nt.empty')}</p></div>`}
 else{let day='';list.forEach(n=>{const d=nt2Day(n.ts);if(d!==day){day=d;html+=`<h5 class="nt2day">${esc(d)}</h5>`}
  const isUn=!r.includes(n.id);
  html+=`<button class="nt2item ${isUn?'un':''}" onclick="nt2Go('${n.id}')"><span class="nt2ic ${NOTE_TONE[n.k]||'blue'}">${ms(NOTE_ICON[n.k]||'notifications')}</span>
   <span class="nt2tx">${esc(noteText(n))}<small>${nt2Ago(n.ts)}</small></span>${isUn?'<span class="udot" aria-label="'+t('nt2.unread',{n:''}).replace(/\s*\(\)/,'')+'"></span>':''}</button>`})}
 html+=`<div class="nt2foot"><button class="btn sm line" onclick="closeModal();S.metab='settings';go('me')">${ms('tune')}${t('nt2.settings')}</button></div>`;
 return html},null)};

/* unread count in the tab title and on the installed app's icon */
function nt2Count(){if(!S.me||!D.notes||!me())return 0;const r=nt2Read();return D.notes.filter(n=>!r.includes(n.id)).length}
function nt2Badge(){const n=nt2Count();
 if(!/^\(\d+\) /.test(document.title))NT2.baseTitle=document.title;else NT2.baseTitle=document.title.replace(/^\(\d+\) /,'');
 document.title=(n?`(${n}) `:'')+NT2.baseTitle;
 try{if(navigator.setAppBadge){n?navigator.setAppBadge(n):navigator.clearAppBadge()}}catch(e){}}

/* new ones that arrive while the page is open */
function nt2Push(){try{return localStorage.getItem('inf-push')==='1'}catch(e){return false}}
function nt2Arrived(){if(!S.me||!me()||!D.notes)return;const ids=D.notes.map(n=>n.id);
 if(NT2.seen===null){NT2.seen=new Set(ids);return}
 const r=nt2Read(),fresh=D.notes.filter(n=>!NT2.seen.has(n.id)&&!r.includes(n.id));ids.forEach(i=>NT2.seen.add(i));
 if(!fresh.length)return;
 if(document.hidden&&nt2Push()&&window.Notification&&Notification.permission==='granted'){
  fresh.slice(0,3).forEach(n=>{try{const x=new Notification((D.org&&D.org.name&&(D.org.name[S.L]||D.org.name.he))||'Kohai',{body:noteText(n),tag:n.id,icon:(D.org&&D.org.logo)||undefined,lang:S.L,dir:S.L==='he'?'rtl':'ltr'});
   x.onclick=()=>{window.focus();nt2Go(n.id);x.close()}}catch(e){}})}
 else{const one=fresh[0];const msg=fresh.length===1?esc(noteText(one)):t('nt2.newN',{n:fresh.length});
  const el=$('toast');if(!el)return;el.innerHTML=`<span class="nt2toast">${ms('notifications_active')}<span>${msg}</span><button class="nt2tbtn" onclick="${fresh.length===1?`nt2Go('${one.id}')`:'openNotifs()'};this.closest('#toast').classList.remove('show')">${t('nt2.open')}</button></span>`;
  el.classList.add('show');clearTimeout(toast.t);toast.t=setTimeout(()=>el.classList.remove('show'),6000)}}

function nt2SetPush(on){const box=$('nt2push');
 if(!on){try{localStorage.removeItem('inf-push')}catch(e){}render();return}
 if(!window.Notification){toast(t('nt2.pushNo'));if(box)box.checked=false;return}
 Notification.requestPermission().then(p=>{if(p==='granted'){try{localStorage.setItem('inf-push','1')}catch(e){}}else{toast(t('nt2.pushDenied'))}render()})}

(function(){const prevRender=render;render=function(){prevRender();
 try{nt2Badge();nt2Arrived()}catch(e){}
 if(!me()||$('nt2pushRow'))return;
 /* a switch of this device: only in the person's own notifications card in the profile. Matching the title anywhere put
    it in the organization's mails card in Settings ("do what fits") */
 if(S.site!=='me')return;
 const h=[...document.querySelectorAll('#root main section.setsec>h4')].find(x=>x.textContent.replace((x.querySelector('.ms')||{}).textContent||'','').trim().startsWith(t('nt.title')));if(!h)return;
 const d=document.createElement('div');d.id='nt2pushRow';
 const denied=window.Notification&&Notification.permission==='denied';
 const on=nt2Push()&&window.Notification&&Notification.permission==='granted';
 d.innerHTML=sw(on,"nt2SetPush(this.checked)",t('nt2.push'),denied?t('nt2.pushDenied'):t('nt2.pushH'));
 const inp=d.querySelector('input');if(inp){inp.id='nt2push';if(denied||!window.Notification)inp.disabled=true}
 h.parentElement.appendChild(d)}})();
document.addEventListener('visibilitychange',()=>{if(!document.hidden)try{nt2Badge()}catch(e){}});
setInterval(()=>{if(M&&$('mBody')&&$('mBody').querySelector('.nt2item'))renderModal()},60000);

(function(){const s=document.createElement('style');s.textContent=`
.nt2tabs{display:flex;gap:6px;align-items:center;flex-wrap:wrap;margin:0 0 10px}
.nt2tabs>button[role=tab]{border:1px solid var(--line);background:transparent;color:inherit;border-radius:999px;padding:6px 14px;font:inherit;font-size:13px;cursor:pointer;min-height:32px}
.nt2tabs>button[role=tab].on{background:var(--primary);border-color:var(--primary);color:var(--on-primary,#fff)}
.nt2tabs .nt2all{margin-inline-start:auto}
.nt2day{margin:14px 2px 4px;font-size:12.5px;font-weight:600;color:var(--muted)}
.nt2item{width:100%;display:flex;gap:12px;align-items:flex-start;text-align:start;padding:10px 8px;border:0;border-radius:10px;background:transparent;color:inherit;font:inherit;font-size:14px;cursor:pointer;position:relative}
.nt2item:hover,.nt2item:focus-visible{background:color-mix(in srgb,var(--primary) 8%,transparent)}
.nt2item.un .nt2tx{font-weight:600}
.nt2tx{flex:1;line-height:1.45}
.nt2tx small{display:block;font-weight:400;color:var(--muted);font-size:12px;margin-top:2px}
.nt2ic{flex:none;width:34px;height:34px;border-radius:50%;display:grid;place-items:center}
.nt2ic .ms{font-size:19px}
.nt2ic.blue{background:color-mix(in srgb,#3b82c4 18%,transparent);color:#3b82c4}
.nt2ic.green{background:color-mix(in srgb,#2f9a5d 18%,transparent);color:#2f9a5d}
.nt2ic.amber{background:color-mix(in srgb,#c98a12 20%,transparent);color:#c98a12}
.nt2ic.red{background:color-mix(in srgb,#c94b4b 18%,transparent);color:#c94b4b}
.nt2item .udot{margin-top:8px}
.nt2empty{text-align:center;padding:28px 10px;color:var(--muted)}
.nt2empty .ms{font-size:40px;opacity:.6}
.nt2foot{margin-top:12px;padding-top:12px;border-top:1px solid var(--line);display:flex;justify-content:flex-start}
.nt2toast{display:flex;align-items:center;gap:10px}
.nt2toast>span{flex:1}
.toast.show:has(.nt2toast){pointer-events:auto;border-radius:14px;padding:10px 12px 10px 16px}
.nt2tbtn{border:0;border-radius:999px;background:#e8edf2;color:#12161d;font:inherit;font-size:13px;font-weight:600;padding:6px 14px;cursor:pointer;min-height:32px}
#nt2pushRow{margin-top:4px}
`;document.head.appendChild(s)})();
