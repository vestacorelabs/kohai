/* Installing the server's certificate on a phone.
   Loaded last. */

/* ---------- the server's certificate on a phone
   A certificate install.sh made is signed by nobody, so a phone's browser warns until it is installed as a CA
   certificate. Since Android 11 that is only possible from Settings, not from the browser or an app. The sign-in page
   offers it on phones only, and only when the certificate was made here (an organization's own certificate comes
   from its own authority). The Kohai app does not need this: it asks once and keeps the fingerprint. */
Object.assign(I18N.he,{'crt.link':'התקנת התעודה של השרת בטלפון','crt.t':'התעודה של השרת',
 'crt.why':'התעודה של השרת חתומה בתעודת שורש שנוצרה בהתקנה, ולכן הדפדפן מזהיר. אחרי שמתקינים את תעודת השורש בטלפון, החיבור מסומן כמאובטח.',
 'crt.dl':'הורדת התעודה',
 'crt.s1':'מורידים את התעודה. היא נשמרת בתיקיית ההורדות.',
 'crt.s2':'פותחים את ההגדרות, אבטחה ופרטיות, הגדרות אבטחה נוספות, הצפנה ופרטי כניסה.',
 'crt.s2s':'בסמסונג: ביומטריה ואבטחה, הגדרות אבטחה נוספות.',
 'crt.s3':'בוחרים "התקנת אישור", ואז "אישור CA", ומאשרים את האזהרה.',
 'crt.s4':'בוחרים את הקובץ kohai-root.crt מתיקיית ההורדות.',
 'crt.app':'באפליקציה של Kohai לא צריך את זה: בחיבור הראשון היא מציגה את טביעת האצבע של התעודה ושומרת אותה.'});
Object.assign(I18N.en,{'crt.link':'Install the server\'s certificate on a phone','crt.t':'The server\'s certificate',
 'crt.why':'The server\'s certificate is signed by a root certificate made at install, so the browser warns. Once the root is installed on the phone, the connection shows as secure.',
 'crt.dl':'Download the certificate',
 'crt.s1':'Download the certificate. It goes to the Downloads folder.',
 'crt.s2':'Open Settings, Security and privacy, More security settings, Encryption and credentials.',
 'crt.s2s':'On Samsung: Biometrics and security, Other security settings.',
 'crt.s3':'Choose "Install a certificate", then "CA certificate", and accept the warning.',
 'crt.s4':'Choose kohai-root.crt from the Downloads folder.',
 'crt.app':'The Kohai app does not need this: on the first connection it shows the certificate\'s fingerprint and keeps it.'});
const R15_PHONE=/Android|iPhone|iPad/i.test(navigator.userAgent)||(navigator.platform==='MacIntel'&&navigator.maxTouchPoints>1);
function certHelp(){openModal(`${ms('verified_user')} ${t('crt.t')}`,()=>`<p class="small">${t('crt.why')}</p>
 <p><a class="btn" href="/kohai.crt" download="kohai-root.crt">${ms('download')}${t('crt.dl')}</a></p>
 <ol class="r15steps"><li>${t('crt.s1')}</li><li>${t('crt.s2')}<div class="small muted">${t('crt.s2s')}</div></li><li>${t('crt.s3')}</li><li>${t('crt.s4')}</li></ol>
 <p class="small muted">${t('crt.app')}</p>`,null)}
loginView=(function(prev){return function(){const h=prev();
 if(!(window.__SRV&&__SRV.cert&&location.protocol==='https:'&&R15_PHONE))return h;
 const link=`<p class="small r15crt"><a class="whoa" onclick="certHelp()">${ms('verified_user')} ${t('crt.link')}</a></p>`;
 const i=h.lastIndexOf('</div>');return i>0?h.slice(0,i)+link+h.slice(i):h+link}})(loginView);
(function(){const s=document.createElement('style');s.textContent=`
.r15steps{margin:10px 0;padding-inline-start:20px;display:grid;gap:8px}
.r15crt a{display:inline-flex;align-items:center;gap:6px}
`;document.head.appendChild(s)})();

/* ---------- the logo in the middle on the sign-in and password pages
   A logo is never mirrored, and the sign-in card is not part of a reading line, so the mark goes above the name and
   both sit in the middle: the same picture in Hebrew and in English. The top bar keeps the mark at the start of the
   line, where people look for it. */
if(typeof LOCKUP!=='undefined'&&LOCKUP){
 lockImg=function(kind,cls,alt){if(kind==='lockup'){kind='stacked';cls=(cls||'').replace('lk-wide','')+' lk-stack'}
  else if(S.L==='he'&&kind==='name')kind+='-rtl';
  return `<span class="lk ${cls||''}"><img class="lk-l" src="/brand/${kind}-light.svg" alt="${esc(alt||'Kohai')}"><img class="lk-d" src="/brand/${kind}-dark.svg" alt="${esc(alt||'Kohai')}"></span>`};
}
(function(){const s=document.createElement('style');s.textContent=`
html body .lk-login{align-items:center!important;text-align:center}
.lk-stack{height:140px}
@media(max-width:420px){.lk-stack{height:124px}}
html body .lk-pw{justify-content:center}
`;document.head.appendChild(s)})();

/* ---------- small lines that only filled space or said again what stands next to them */
Object.assign(I18N.he,{'login.keepH':'במחשב משותף לא מסמנים.','steps.none':'','r10.v.whyOrg':'','r10.v.pickS':'',
 'onb.manageS':'','dr.emptyB':'','r9.prevReal':'','r9.ffH':'','tour.again':''});
Object.assign(I18N.en,{'login.keepH':'Leave it unchecked on a shared device.','steps.none':'','r10.v.whyOrg':'','r10.v.pickS':'',
 'onb.manageS':'','dr.emptyB':'','r9.prevReal':'','r9.ffH':'','tour.again':''});
(function(){const s=document.createElement('style');s.textContent=`
#root p.small:empty,#root p.muted:empty,#root small:empty,#modal p.small:empty{display:none}
`;document.head.appendChild(s)})();
/* "who can read it: N" said the number again, next to the choice that already shows it; it stays only for
   "units I choose", where the number depends on what is ticked */
(function(){let q=false;const f=()=>{q=false;try{document.querySelectorAll('.r10sum').forEach(e=>{e.hidden=!(typeof NP!=='undefined'&&NP.vis==='units')})}catch(e){}};
 new MutationObserver(()=>{if(!q){q=true;requestAnimationFrame(f)}}).observe(document.documentElement,{childList:true,subtree:true})})();

/* ---------- connecting the Kohai app without typing an address.
   Four ways, from the easiest:
   1. the organization's device management sets the app for the work profile (managed configuration), nothing to type;
   2. a setup link or QR: kohai://setup?s=<site>&fp=<certificate>, from "Settings" here or from the welcome email;
   3. the app finds the server on the same network (mDNS, _kohai._tcp), advertised by the server's machine;
   4. the person types the work email, and the app tries kohai.<the email's domain>.
   The link carries the certificate's fingerprint, so the app trusts this server without the "unknown certificate" step. */
Object.assign(I18N.he,{'mail.app':'בטלפון אפשר [[לפתוח את אפליקציית Kohai|{u}]] ולחבר אותה לשרת בלחיצה אחת. אם היא עוד לא מותקנת, מורידים אותה באותו עמוד.'});
Object.assign(I18N.en,{'mail.app':'On a phone you can [[open the Kohai app|{u}]] and connect it to the server in one tap. If it is not installed yet, you can download it on the same page.'});
Object.assign(I18N.he,{'app.t':'חיבור האפליקציה בטלפון','app.lead':'סורקים את הקוד באפליקציה של Kohai, והיא מתחברת לשרת הזה.',
 'app.open':'פתיחה באפליקציה','app.addr':'כתובת השרת','app.fp':'טביעת האצבע של התעודה','app.copy':'העתקה','app.copied':'הועתק',
 'app.noBase':'כדי שהקוד יעבוד מכל טלפון, מנהל המערכת צריך לכתוב בהגדרות הארגון את כתובת האתר.',
 'mdm.t':'האפליקציה בטלפונים של הארגון','mdm.lead':'בפרופיל עבודה, מערכת ניהול המכשירים (Intune, Google Endpoint, Workspace ONE ועוד) מגדירה את האפליקציה לבד. אלה הערכים להגדרה המנוהלת שלה:',
 'mdm.dns':'בלי מערכת כזו: רשומת DNS בשם kohai בדומיין של המיילים בארגון, שמצביעה לשרת הזה, מאפשרת לעובד להיכנס רק עם המייל שלו.',
 'mdm.lan':'ברשת המקומית השרת מכריז על עצמו, והאפליקציה מוצאת אותו לבד.'});
Object.assign(I18N.en,{'app.t':'Connect the app on a phone','app.lead':'Scan the code in the Kohai app and it connects to this server.',
 'app.open':'Open in the app','app.addr':'Server address','app.fp':'Certificate fingerprint','app.copy':'Copy','app.copied':'Copied',
 'app.noBase':'For the code to work from any phone, the system administrator needs to set the site address in the organization settings.',
 'mdm.t':'The app on the organization\'s phones','mdm.lead':'In a work profile, the device management system (Intune, Google Endpoint, Workspace ONE and others) sets up the app by itself. These are the values for its managed configuration:',
 'mdm.dns':'Without one: a DNS record named kohai in the domain of the organization\'s email, pointing to this server, lets people sign in with just their email.',
 'mdm.lan':'On the local network the server announces itself, and the app finds it.'});
function r15Base(){const b=((D.org||{}).qrBase||'').trim().split('#')[0].replace(/\/+$/,'');return b||location.origin}
function r15Setup(){const fp=(window.__SRV&&__SRV.fp)||'';return 'kohai://setup?s='+encodeURIComponent(r15Base())+(fp?'&fp='+encodeURIComponent(fp):'')}
function r15Qr(text){let M;try{M=QR.encode(text,'M')}catch(e){return ''}const n=M.length,c=6,q=4*c,W=n*c+2*q;let d='';
 M.forEach((r,y)=>r.forEach((on,x)=>{if(on)d+=`M${q+x*c} ${q+y*c}h${c}v${c}h-${c}z`}));
 return `<svg class="r15qr" viewBox="0 0 ${W} ${W}" role="img" aria-label="${esc(t('app.t'))}"><rect width="${W}" height="${W}" fill="#fff"/><path d="${d}" fill="#0E2A47"/></svg>`}
function r15Copy(v,btn){const done=()=>{if(btn)btn.textContent=t('app.copied')};try{navigator.clipboard.writeText(v).then(done,done)}catch(e){done()}}
function r15Row(label,val){return `<div class="r15kv"><span class="small muted">${label}</span><code dir="ltr">${esc(val)}</code><button class="btn sm line" onclick="r15Copy(${esc(JSON.stringify(val))},this)">${t('app.copy')}</button></div>`}
function appSection(){const fp=(window.__SRV&&__SRV.fp)||'';const noBase=!((D.org||{}).qrBase||'').trim();
 return `<section class="panel glass setsec" id="r15app"><h4>${ms('phone_android')}${t('app.t')}</h4>
  <div class="r15app"><div>${r15Qr(r15Setup())}</div><div class="r15app-t"><p class="small">${t('app.lead')}</p>
  ${R15_PHONE?`<a class="btn" href="${esc(r15Setup())}">${ms('open_in_new')}${t('app.open')}</a>`:''}
  ${r15Row(t('app.addr'),r15Base())}${fp?r15Row(t('app.fp'),fp):''}${noBase?`<p class="small muted">${t('app.noBase')}</p>`:''}</div></div></section>`}
function mdmSection(){const fp=(window.__SRV&&__SRV.fp)||'';
 return `<section class="panel glass" id="r15mdm"><h4>${ms('phonelink_setup')}${t('mdm.t')}</h4><p class="small">${t('mdm.lead')}</p>
  ${r15Row('server_url',r15Base())}${fp?r15Row('cert_sha256',fp):''}${r15Row('lock_server','true')}
  <p class="small muted">${t('mdm.dns')}</p><p class="small muted">${t('mdm.lan')}</p></section>`}
(function(){let q=false;const f=()=>{q=false;try{
  if(typeof S==='undefined'||!me())return;
  if(S.site==='me'&&S.metab==='settings'&&!$('r15app')){const after=$('pwMine')||document.querySelector('.setsec');if(after)after.insertAdjacentHTML('afterend',appSection())}
  const g=$('setgrid-server');if(g&&!$('r15mdm'))g.insertAdjacentHTML('afterbegin',mdmSection());
 }catch(e){}};
 new MutationObserver(()=>{if(!q){q=true;requestAnimationFrame(f)}}).observe(document.documentElement,{childList:true,subtree:true})})();
(function(){const s=document.createElement('style');s.textContent=`
.r15app{display:flex;gap:16px;align-items:flex-start;flex-wrap:wrap}
.r15app>div:first-child{flex:0 0 168px}.r15app-t{flex:1 1 240px;min-width:0;display:grid;gap:8px}
.r15qr{width:168px;height:168px;border-radius:12px;border:1px solid var(--line);display:block}
.r15kv{display:grid;grid-template-columns:1fr auto;gap:2px 8px;align-items:center}
.r15kv .small{grid-column:1/-1}
.r15kv code{font-size:12px;overflow-wrap:anywhere;background:var(--soft);padding:6px 8px;border-radius:8px}
`;document.head.appendChild(s)})();
