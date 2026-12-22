/* zoom_block: the browser's zoom does not break the page.
   
   Zoom makes the window smaller in CSS pixels: 1920 x 1080 at 125% is 1536 x 864. The width rules still decide the
   layout, as they must (a zoomed page is a smaller window), but nothing may be cut or scroll for nothing:
   - The side menu keeps room under it for the accessibility button (it stands in the corner under the menu). When the
     menu does not fit, its rows become tighter; when even that is not enough (a very short window), it no longer
     stays fixed beside the page: it moves with the page, whole, with no scroll bar of its own. Measured, not guessed
     by the window's size, since the menu's length depends on the person's permissions and text size. */
function r37Side(){const a=document.querySelector('.layout>aside.side');if(!a||getComputedStyle(a).display==='none')return;
 a.classList.remove('r37tight','r37flow');if(a.scrollHeight<=a.clientHeight+2)return;
 a.classList.add('r37tight');if(a.scrollHeight<=a.clientHeight+2)return;
 a.classList.add('r37flow')}
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{r37Side()}catch(e){}return r}})(render);
addEventListener('resize',()=>{clearTimeout(r37Side.t);r37Side.t=setTimeout(()=>{try{r37Side()}catch(e){}},120)});
(function(){const s=document.createElement('style');s.textContent=`
.side.r37tight{padding-block:4px!important}
.side.r37tight .navb{min-height:28px!important;padding-block:2px!important}
.side.r37tight .lbl{padding-top:2px!important;padding-bottom:0!important}
.side.r37tight .sep{margin:2px 10px!important}
html body .layout>aside.side.r37flow{position:static!important;max-height:none!important;overflow:visible!important;align-self:start}
`;document.head.appendChild(s)})();

/* the public network's tour: "search before you call" is the organization's (there is no one to
   call), and the choice of what shows next to posts is in the profile, not in Settings */
Object.assign(I18N.he,{'tour.2tp':'מחפשים לפני ששואלים','tour.5p':'בפרופיל בוחרים מה מופיע ליד הפרסומים שלך: שם, חברה, תפקיד ותמונה.'});
Object.assign(I18N.en,{'tour.2tp':'Search before you ask','tour.5p':'In your profile you choose what appears next to your posts: name, company, job title and photo.'});
if(typeof tourSlides==='function'){tourSlides=(function(prev){return function(){const s=prev.apply(this,arguments);
 return isPublicOnly()?s.map(x=>x[1]==='tour.2t'?[x[0],'tour.2tp',x[2],x[3]]:x):s}})(tourSlides)}

/* a public network's own name next to the logo.
   A public account on an organization's server keeps "Public network". */
if(typeof render==='function'&&window.__SRV&&window.__SRV.kind==='public'){render=(function(prev){return function(){const r=prev.apply(this,arguments);
 try{const o=(D.org&&D.org.name)||{};const n=(o[S.L]||o.he||o.en||'').trim();
  if(n&&n!=='Kohai')document.querySelectorAll('header .brand small').forEach(s=>{if(s.textContent!==n){s.textContent=n;s.setAttribute('dir','auto')}})}catch(e){}
 return r}})(render)}
