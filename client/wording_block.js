/* ================= Wording =================
   A scan of every text on both servers, Hebrew and English, for the usual marks (a question answered by its own
   writer, "actually" and "really" as filler, a closing line for effect). What it found is rewritten here as plain
   statements. Confirmation questions ("Remove the logo? Printed stickers do not change.") stay: they are questions. */
Object.assign(I18N.he,{
 'tour.1':'המדריכים, התקלות שנפתרו, הקבצים והשאלות של {org} נמצאים כאן. מי שפתר משהו כותב איך, ומי שנתקע מחפש כאן קודם.',
 'mail.why.reset':'אם לא ביקשת איפוס, כדאי לפנות למנהל המערכת.',
 'nf.vendorPdf':'מדריך של יצרן מוסיפים כקישור, למטה.',
 'ct.mine':'לעזרה עם החשבון או עם המערכת פונים למנהל המערכת בארגון.',
 'r10.fixOther':'אם מצאת פתרון, כותבים אותו בתגובה, ו{n} יוכל לסמן שהתקלה נפתרה.',
 'nf.fixPh':'מה עשית, כדי שמי שייתקל בזה יוכל לעשות אותו דבר',
 'dr.kH.task':'רשימת פעולות לביצוע, עם סימון לכל אחת.',
 'pp.s2h':'מסמנים מה נשמר אצלכם. בלי סימון: כל הרשימה.',
 'chk.exposed':'כתובת או שם של שרת, יחד עם פורט או שירות לגישה מרחוק (RDP, SSH וכו\'). מהפרטים האלה תוקף יודע מה לנסות.'});
Object.assign(I18N.en,{
 'tour.1':'Guides, solved issues, files and questions from {org}, in one place. Whoever solves something writes down how, and whoever is stuck searches here first.',
 'mail.why.reset':'If you did not ask for a reset, tell your system admin.',
 'nf.vendorPdf':'Add a manufacturer guide under the links below.',
 'ct.mine':'For help with your account or the system, ask your system admin.',
 'r10.fixOther':'If you found a fix, write it in a comment, and {n} can mark the issue as fixed.',
 'nf.fixPh':'What you did, so the next person can repeat it',
 'dr.kH.task':'Things to do, with a check for each.',
 'pp.s2h':'Tick what you keep. Nothing ticked: the whole list.'});
/* ================= (names on a public network are enforced by the server) =================
   Until now the page received every full name and hid what a person chose not to show. Now a member's page receives
   only what is shown (app/pubnames.py):
   - a person who does not show the full name arrives under a key, "@" + the record id, with "shown" next to it
     ("Dana L.", or "" for no name). Posts, answers, comments and follows carry the same key, so two people shown as
     "Dana L." stay two people.
   - a post or an answer without a name arrives as written by "~" + its own id, with nothing of its writer.
   The page keeps the keys in its data (the server puts the names back when a save comes in) and writes the shown
   name: shownName() for the places that already asked, and ESCN for everything that reaches the page through esc(). */
if((window.__SRV||{}).kind==='public'){
 /* the network's own wording of the help line, without the question (the general one above speaks of an organization) */
 Object.assign(I18N.he,{'ct.mine':'סיסמה שנשכחה מאפסים מעמוד הכניסה. לכל דבר אחר בחשבון, מנהלי המערכת של הרשת מופיעים כאן.'});
 Object.assign(I18N.en,{'ct.mine':'A forgotten password is reset from the sign-in page. For anything else about your account, the system admins of the network are listed here.'});
 /* the example under "what was done" in a security event spoke of "the employee" (pubwords.py found it once the events came with the page) */
 Object.assign(I18N.he,{'sec.donePh':'למשל: דיברנו עם בעל החשבון, החלפנו סיסמה, חסמנו את הכתובת'});
 /* in a sentence the bare word reads badly in Hebrew, so notifications have their own */
 Object.assign(I18N.he,{'pv.anonWho':'משתמש אנונימי'});Object.assign(I18N.en,{'pv.anonWho':'Anonymous'});
 const r33Anon=()=>t('pv.anonName');
 const r33Key=s=>typeof s==='string'&&s.length>1&&s.length<80&&(s[0]==='@'||s[0]==='~');
 const r33Of=s=>{if(s[0]==='~')return /^~[\w.-]+$/.test(s)?r33Anon():s;
  const u=typeof D!=='undefined'&&D&&D.users?D.users.find(x=>x.display===s):null;return u&&('shown' in u)?(u.shown||r33Anon()):s};
 ESCN=s=>r33Key(s)?r33Of(s):s;
 shownName=(function(prev){return function(name,anon){if(anon||(typeof name==='string'&&name[0]==='~'))return r33Anon();
  const u=userByName(name);if(u&&('shown' in u))return u.shown||r33Anon();return prev(name,anon)}})(shownName);
 /* a notification from someone who shows no name, or about an answer without a name, comes with an empty name */
 noteText=(function(prev){return function(n){const v=n&&n.v;if(v&&v.n===''&&['comment','answer','accepted'].includes(n.k))return prev(Object.assign({},n,{v:Object.assign({},v,{n:t('pv.anonWho')})}));return prev(n)}})(noteText);
 /* a post without a name has no profile behind it, also when the page is asked by the key alone */
 profileModal=(function(prev){return function(name,anon,isPub){return prev(name,anon||(typeof name==='string'&&name[0]==='~')?1:0,isPub)}})(profileModal);
}

/* ---------- the settings of a public network: two sections less ----------
   The yearly check and the log of security incidents are an organization's duties under the data-security
   regulations. Nothing is removed from the system, and an organization's settings are as they were. Hidden by a
   rule and not taken out of the page, so the code that fills them is untouched. */
(function(){try{if(!(window.__SRV&&window.__SRV.kind==='public'))return;
 const st=document.createElement('style');st.id='r35pubset';st.textContent='#anSec,#secSec,#anDue{display:none!important}';document.head.appendChild(st)}catch(e){}})();

/* the log keeps the phone an action came from (the app sends its id and its own address): two switches in the security
   card, on unless turned off here; nobody can turn them off in their own settings */
Object.assign(ORGDEF,{logDev:1,logDevIp:1});
Object.assign(I18N.he,{'set.addrH':'הכתובת שבה פותחים את Kohai, וכתובת הרשת הציבורית.','set.addrT':'כתובות השרתים','set.k.logDev':'מזהה המכשיר ביומן','set.k.logDevIp':'כתובת הטלפון ביומן'});
Object.assign(I18N.en,{'set.addrH':'The address where Kohai opens, and the public network address.','set.addrT':'Server addresses','set.k.logDev':'Device id in the log','set.k.logDevIp':'Phone address in the log'});
siteSettings=(function(prev){return function(){const h=prev();const tp=document.createElement('template');tp.innerHTML=h;
 const all=[...tp.content.querySelectorAll('section.setsec')];
 /* both addresses in one card:
    the public network's address joins the site address card, titled for both, and its own card goes */
 const site=all.find(x=>setIcon(x)==='language'),pub=all.find(x=>setIcon(x)==='public');
 if(site&&pub&&pub.querySelector('#pnUrl')){const rows=[...pub.children].filter(x=>x.tagName!=='H4');rows.forEach(x=>site.appendChild(x));
  /* room between the site address's save button and the line over the public address
     */
  if(rows[0])rows[0].classList.add('r33pubstart');
  const h4=site.querySelector('h4');if(h4){const ic=h4.querySelector('.ms');h4.textContent='';if(ic)h4.appendChild(ic);h4.append(t('set.addrT'));const sm=document.createElement('small');sm.textContent=t('set.addrH');h4.appendChild(sm)}pub.remove()}
 const s=all.find(x=>setIcon(x)==='lock'&&x.textContent.indexOf(t('set.pwMin'))>=0)||all.find(x=>setIcon(x)==='lock'&&x.textContent.indexOf(t('set.lockN'))>=0);if(!s)return tp.innerHTML;
 const html=sw(O('logDev'),"setOrg('logDev',this.checked?1:0)",t('set.logDev'),t('set.logDevH'))+
  sw(O('logDevIp'),"setOrg('logDevIp',this.checked?1:0)",t('set.logDevIp'),t('set.logDevIpH'));
 // next to how long the log is kept, wherever that row is shown
 const ld=[...s.querySelectorAll('.setrow')].find(r=>r.textContent.indexOf(t('set.logDays'))>=0);
 if(ld)ld.insertAdjacentHTML('afterend',html);else s.insertAdjacentHTML('beforeend',html);
 return tp.innerHTML}})(siteSettings);
Object.assign(I18N.he,{'set.s.sec':'כניסה ואבטחה'});Object.assign(I18N.en,{'set.s.sec':'Sign-in and security'});
/* the privacy notice says what the log keeps about the phone, as the organization set it (logDev, logDevIp) */
Object.assign(I18N.he,{'gd.devBoth':' באפליקציה, ליד כל פעולה ביומן נשמרים גם מזהה קבוע של הטלפון וכתובת ה-IP שלו ברשת שבה הוא מחובר (ווייפיי, סלולר או VPN).','gd.devId':' באפליקציה, ליד כל פעולה ביומן נשמר גם מזהה קבוע של הטלפון.','gd.devIp':' באפליקציה, ליד כל פעולה ביומן נשמרת גם כתובת ה-IP של הטלפון ברשת שבה הוא מחובר (ווייפיי, סלולר או VPN).'});
Object.assign(I18N.en,{'gd.devBoth':' In the app, every action in the log also keeps a fixed id of the phone and its IP address on the network it uses (Wi-Fi, mobile data or VPN).','gd.devId':' In the app, every action in the log also keeps a fixed id of the phone.','gd.devIp':" In the app, every action in the log also keeps the phone's IP address on the network it uses (Wi-Fi, mobile data or VPN)."});
noticeHtml=(function(prev){return function(){const L=S.L==='he'?I18N.he:I18N.en;const was=L['gd.notice'];
 const a=O('logDev'),b=O('logDevIp');const add=a&&b?t('gd.devBoth'):a?t('gd.devId'):b?t('gd.devIp'):'';
 if(add&&was&&was.indexOf('|')>0){const i=was.indexOf('|');L['gd.notice']=was.slice(0,i).replace(/\.?$/,'.')+add+was.slice(i)}
 try{return prev()}finally{L['gd.notice']=was}}})(noticeHtml);
(function(){const st=document.createElement('style');st.textContent='.r33pubstart,.setsec>.btn+.setrow{margin-top:16px!important}';document.head.appendChild(st)})();
