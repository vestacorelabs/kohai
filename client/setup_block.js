/* ================= Setup, the app page and help ================= */
/* lines broken better: balanced titles, and paragraphs without a single word left alone on the last line */
(function(){const s=document.createElement('style');s.textContent=`
h1,h2,h3,h4,.pagehead h1,.panel h4,.ptop b,.card h3{text-wrap:balance}
p,small,.small,.muted,li,.pnote span,.notice p,.fhint,.what,.stgoal,label{text-wrap:pretty}
`;document.head.appendChild(s)})();

/* ---------- getting an organization started (project decisions): readiness, usage, the sample pack ---------- */
Object.assign(I18N.he, {
 'rd.t': 'מוכנות להטמעה', 'rd.lead': 'מה כבר מסודר ומה עוד חסר לפני שמזמינים את כל הארגון.', 'rd.n': '{a} מתוך {b} מסודרים', 'rd.all': 'הכל מסודר. אפשר להזמין את הארגון.',
 'rd.mail': 'שרת מייל שולח', 'rd.mailH': 'בלי מייל, סיסמאות זמניות והתראות לא יוצאות. מגדירים שרת ושולחים מייל בדיקה.', 'rd.mailSet': 'השרת הוגדר, אבל עוד לא יצא ממנו מייל. שולחים מייל בדיקה.',
 'rd.backup': 'גיבוי מהשבוע האחרון', 'rd.backupH': 'הגיבוי האוטומטי עוד לא רץ, או שהאחרון נכשל.',
 'rd.backupPass': 'גיבוי מוצפן', 'rd.backupPassH': 'ביטוי סיסמה לגיבויים, כדי שקובץ גיבוי שיצא מהשרת לא ייקרא.',
 'rd.cert': 'תעודת אבטחה בתוקף', 'rd.certH': 'אין תעודה, או שהיא פוקעת בקרוב.', 'rd.certLocal': 'התעודה נוצרה בהתקנה. דפדפנים יזהירו עד שמתקינים את תעודת הארגון.',
 'rd.address': 'כתובת עם שם', 'rd.addressH': 'האתר נפתח לפי כתובת IP או שם זמני. שם קבוע (למשל kohai.company.co.il) נכנס לקישורים, למדבקות ולאפליקציה.',
 'rd.admin2': 'מנהל מערכת שני', 'rd.admin2H': 'עם מנהל אחד, חופשה או סיסמה שנשכחה משאירות את המערכת בלי מי שינהל אותה.',
 'rd.privacy': 'איש קשר לפניות פרטיות', 'rd.privacyH': 'מופיע בהודעת הפרטיות. בלעדיו הפניות מגיעות למנהל המערכת.',
 'rd.a11y': 'רכז נגישות', 'rd.a11yH': 'מופיע בהצהרת הנגישות.',
 'rd.pq': 'הצפנה עמידה לקוונטים', 'rd.pqH': 'השרת לא הצליח להגדיר את החלפת המפתחות הפוסט-קוונטית, ועובד עם הרשימה של OpenSSL שמתירה גם חיבור רגיל. כדאי לבדוק את גרסת OpenSSL במכונה.',
 'rd.units': 'יחידות', 'rd.unitsH': 'היחידות קובעות מי רואה מה ומי מנהל את מי.', 'rd.people': 'אנשים', 'rd.peopleH': 'עוד לא נוספו עובדים.',
 'rd.path': 'מסלול חפיפה', 'rd.pathH': 'מה עובד חדש קורא ועושה ביום הראשון, בשבוע הראשון ובחודש הראשון.',
 'rd.post': 'פרסום ראשון של הארגון', 'rd.postH': 'מדריך אחד אמיתי מראה לכולם איך נראה מדריך טוב.',
 'rd.app': 'קובץ האפליקציה בשרת', 'rd.appH': 'כשהקובץ kohai.apk נמצא בתיקיית הנתונים (app/kohai.apk), העובדים מורידים את האפליקציה מהעמוד /app.',
 'rd.go': 'לסדר', 'rd.smp': 'תוכן לדוגמה', 'rd.smpH': 'כמה מדריכים ותקלות, ומסלול חפיפה אם עוד אין, כדי לראות איך המערכת נראית עם תוכן. נכתבים על שמך.',
 'rd.smpLoad': 'להוסיף תוכן לדוגמה', 'rd.smpOn': 'התוכן לדוגמה נמצא במערכת.', 'rd.smpRm': 'להסיר את התוכן לדוגמה', 'rd.smpRmQ': 'להסיר את כל התוכן לדוגמה? מה שכתבתם בעצמכם נשאר.',
 'rd.smpDone': 'התוכן לדוגמה נוסף', 'rd.smpGone': 'התוכן לדוגמה הוסר',
 'us.t': 'שימוש ב-{n} הימים האחרונים', 'us.active': 'נכנסו', 'us.never': 'עוד לא נכנסו', 'us.unread': 'פרסומים שלא נפתחו', 'us.waiting': 'משימות מחכות לחונך',
 'us.people': 'אנשים', 'us.last': 'כניסה אחרונה', 'us.ins': 'כניסות', 'us.reads': 'קריאות', 'us.neverIn': 'עוד לא נכנס', 'us.temp': 'סיסמה זמנית',
 'us.top': 'הפרסומים שנקראו הכי הרבה', 'us.topNone': 'עוד לא נקראו פרסומים בתקופה הזו.', 'us.stuck': 'בחפיפה, בלי אף פריט שהושלם', 'us.misses': 'חיפושים שלא מצאו כלום',
 'us.missesH': 'כל אחד מהם הוא מדריך שמישהו חיפש ולא מצא.', 'us.all': 'כל האנשים',
 'imp.btn': 'ייבוא ממסמך', 'imp.h': 'קובץ Word הופך לטיוטה של מדריך. קובץ PDF מצורף כקובץ. קוראים, מתקנים ומפרסמים.', 'imp.bad': 'אי אפשר לקרוא את הקובץ. מתאימים קובצי docx ו-PDF.',
 'imp.big': 'הקובץ גדול מדי (עד 15MB).', 'imp.done': 'המסמך נכנס לטופס. כדאי לעבור עליו לפני הפרסום.', 'ev.sample': 'עדכן את התוכן לדוגמה'});
Object.assign(I18N.en, {
 'rd.t': 'Ready to roll out', 'rd.lead': 'What is already in place and what is still missing before you invite the whole organization.', 'rd.n': '{a} of {b} in place', 'rd.all': 'Everything is in place. You can invite the organization.',
 'rd.mail': 'A mail server that sends', 'rd.mailH': 'Without email, temporary passwords and notifications do not go out. Set a server and send a test email.', 'rd.mailSet': 'The server is set, but no email has gone out yet. Send a test email.',
 'rd.backup': 'A backup from the last week', 'rd.backupH': 'The automatic backup has not run yet, or the last one failed.',
 'rd.backupPass': 'Encrypted backups', 'rd.backupPassH': 'A passphrase for backups, so a backup file that leaves the server cannot be read.',
 'rd.cert': 'A valid certificate', 'rd.certH': 'There is no certificate, or it expires soon.', 'rd.certLocal': 'The certificate was made at install. Browsers warn until the organization’s own certificate is installed.',
 'rd.address': 'An address with a name', 'rd.addressH': 'The site opens by an IP address or a temporary name. A fixed name (like kohai.company.com) goes into links, stickers and the app.',
 'rd.admin2': 'A second system administrator', 'rd.admin2H': 'With one administrator, a vacation or a forgotten password leaves nobody to manage the system.',
 'rd.privacy': 'A contact for privacy requests', 'rd.privacyH': 'Shown in the privacy notice. Without one, requests go to the system administrator.',
 'rd.a11y': 'An accessibility coordinator', 'rd.a11yH': 'Shown in the accessibility statement.',
 'rd.pq': 'Post-quantum encryption', 'rd.pqH': 'The server could not set the post-quantum key exchange and uses OpenSSL\'s own list, which also allows a classical connection. Check the OpenSSL version on the machine.',
 'rd.units': 'Units', 'rd.unitsH': 'Units decide who sees what and who manages whom.', 'rd.people': 'People', 'rd.peopleH': 'No people were added yet.',
 'rd.path': 'An onboarding path', 'rd.pathH': 'What a new hire reads and does on the first day, in the first week and in the first month.',
 'rd.post': 'The organization’s first post', 'rd.postH': 'One real guide shows everyone what a good guide looks like.',
 'rd.app': 'The app file on the server', 'rd.appH': 'When kohai.apk is in the data folder (app/kohai.apk), people download the app from the /app page.',
 'rd.go': 'Set it up', 'rd.smp': 'Sample content', 'rd.smpH': 'A few guides and issues, and an onboarding path if there is none yet, to see the system with content. Written under your name.',
 'rd.smpLoad': 'Add sample content', 'rd.smpOn': 'The sample content is in the system.', 'rd.smpRm': 'Remove the sample content', 'rd.smpRmQ': 'Remove all the sample content? What you wrote yourselves stays.',
 'rd.smpDone': 'Sample content added', 'rd.smpGone': 'Sample content removed',
 'us.t': 'Usage in the last {n} days', 'us.active': 'Signed in', 'us.never': 'Never signed in', 'us.unread': 'Posts nobody opened', 'us.waiting': 'Tasks waiting for a mentor',
 'us.people': 'People', 'us.last': 'Last sign-in', 'us.ins': 'Sign-ins', 'us.reads': 'Reads', 'us.neverIn': 'Never signed in', 'us.temp': 'Temporary password',
 'us.top': 'Most read posts', 'us.topNone': 'No posts were read in this period.', 'us.stuck': 'In onboarding, with nothing done yet', 'us.misses': 'Searches that found nothing',
 'us.missesH': 'Each one is a guide someone looked for and did not find.', 'us.all': 'Everyone',
 'imp.btn': 'Import a document', 'imp.h': 'A Word file becomes a draft of a guide. A PDF is attached as a file. Read it over, fix it and post.', 'imp.bad': 'The file cannot be read. docx and PDF files fit.',
 'imp.big': 'The file is too big (up to 15MB).', 'imp.done': 'The document is in the form. Go over it before posting.', 'ev.sample': 'Updated the sample content'});
let R21 = { ready: null, usage: null, at: 0, all: 0 };
const RD_GO = { mail: 'settings', backup: 'settings', backupPass: 'settings', cert: 'settings', address: 'settings', admin2: 'people', privacy: 'settings', a11y: 'settings',
  units: 'structure', people: 'people', path: 'path', post: 'new', app: 'settings', pq: 'settings' };
function r21Load(force) {
  if (!hasOrg(S.me, 'admin') || (!force && Date.now() - R21.at < 30000)) return;
  R21.at = Date.now();
  Promise.all([SRV.api('/api/admin/ready').then(r => r.json()), SRV.api('/api/admin/usage').then(r => r.json())]).then(([a, b]) => {
    const was = JSON.stringify([R21.ready, R21.usage]); if (a && a.ok) R21.ready = a; if (b && b.ok) R21.usage = b;
    if (JSON.stringify([R21.ready, R21.usage]) !== was && S.site === 'overview') render();
  }).catch(() => {});
}
function r21Sample(op) {
  const go = () => SRV.api('/api/admin/sample', { method: 'POST', body: JSON.stringify({ op, lang: S.L }) }).then(r => r.json()).then(j => {
    if (j.D) SRV.apply(j.D, j.v); toast(t(j.ok ? (op === 'load' ? 'rd.smpDone' : 'rd.smpGone') : 'srv.saveFail')); r21Load(1); render(); });
  if (op === 'remove') confirmModal(t('rd.smpRmQ'), () => { go(); }); else go();
}
function r21Ready() {
  const r = R21.ready; if (!r) return '';
  const left = r.items.filter(i => !i.done), n = r.items.length - left.length;
  const row = i => { const local = i.id === 'cert' && String(i.x).startsWith('local'); const k = i.id === 'mail' && i.x === 'set' ? 'rd.mailSet' : local && i.done ? 'rd.certLocal' : 'rd.' + i.id + 'H';
    return `<div class="rdrow ${i.done ? 'ok' : ''}">${ms(i.done ? 'check_circle' : 'radio_button_unchecked', 1)}<div><b>${t('rd.' + i.id)}</b>${!i.done || local ? `<small>${t(k)}</small>` : ''}</div>
     ${i.done ? '' : `<a class="btn sm line" data-rd="${esc(i.id)}" href="${pageUrl(RD_GO[i.id] || 'settings')}">${t('rd.go')}</a>`}</div>`; };
  return `<section class="panel glass r21rd"><h4>${ms('rocket_launch')}${t('rd.t')}<small>${left.length ? t('rd.n', { a: n, b: r.items.length }) : t('rd.all')}</small></h4>
   <p class="small muted">${t('rd.lead')}</p><div class="sbar"><i style="width:${n / r.items.length * 100}%"></i></div>
   ${left.map(row).join('')}${r.items.filter(i => i.done).map(row).join('')}
   <div class="rdrow smp"><span class="ms">auto_stories</span><div><b>${t('rd.smp')}</b><small>${t(r.sample ? 'rd.smpOn' : 'rd.smpH')}</small></div>
    <button class="btn sm ${r.sample ? 'line' : 'tonal'}" onclick="r21Sample('${r.sample ? 'remove' : 'load'}')">${t(r.sample ? 'rd.smpRm' : 'rd.smpLoad')}</button></div></section>`;
}
function r21Usage() {
  const u = R21.usage; if (!u) return '';
  const when = ts => ts ? new Date(ts).toLocaleDateString(S.L === 'he' ? 'he-IL' : 'en-US', { day: 'numeric', month: 'numeric', year: 'numeric' }) : t('us.neverIn');
  const stat = (n, l) => `<div class="usst"><b class="num">${n}</b><small>${l}</small></div>`;
  const ppl = R21.all ? u.people : u.people.slice(0, 8);
  return `<section class="panel glass r21us"><h4>${ms('monitoring')}${t('us.t', { n: u.days })}</h4>
   <div class="usgrid">${stat(u.active + '/' + u.people.length, t('us.active'))}${stat(u.never, t('us.never'))}${stat(u.unread, t('us.unread'))}${stat(u.waiting, t('us.waiting'))}</div>
   <div class="tablewrap"><table class="ustab"><thead><tr><th>${t('us.people')}</th><th>${t('us.last')}</th><th>${t('us.ins')}</th><th>${t('us.reads')}</th></tr></thead><tbody>
   ${ppl.map(p => `<tr><td dir="auto">${esc(p.name)}${p.temp ? ` <span class="pill warn">${t('us.temp')}</span>` : ''}</td><td>${when(p.last)}</td><td class="num">${p.in}</td><td class="num">${p.read}</td></tr>`).join('')}</tbody></table></div>
   ${u.people.length > 8 && !R21.all ? `<button class="btn sm ghost" onclick="R21.all=1;render()">${t('us.all')} (${u.people.length})</button>` : ''}
   <div class="lbl2" style="margin-top:12px">${t('us.top')}</div>${u.top.length ? u.top.map(p => `<div class="line" style="cursor:pointer" onclick="openPost('${p.id}')"><span dir="auto">${esc(p.title)}</span><em class="num">${p.n}</em></div>`).join('') : `<p class="small muted">${t('us.topNone')}</p>`}
   ${u.stuck.length ? `<div class="lbl2" style="margin-top:12px">${t('us.stuck')}</div><p dir="auto">${u.stuck.map(id => esc((userById(id) || {}).display || '')).filter(Boolean).join(', ')}</p>` : ''}
   ${u.misses.length ? `<div class="lbl2" style="margin-top:12px">${t('us.misses')}</div><p class="small muted">${t('us.missesH')}</p><p dir="auto">${u.misses.map(x => `<span class="pill">${esc(x)}</span>`).join(' ')}</p>` : ''}</section>`;
}
siteOverview = (function (prev) { return function () { let h = prev(); if (!hasOrg(S.me, 'admin')) return h; r21Load();
  const box = r21Ready() + r21Usage(); if (!box) return h;
  const grid = `<div class="r21grid">${box}</div>`; let done = 0;
  h = h.replace(/(<div class="pagehead">[\s\S]*?<\/div><\/div>)/, m => { done = 1; return m + grid; }); return done ? h : grid + h; }; })(siteOverview);
/* a Word document or a PDF into the new-post form */
function r21Import() {
  const inp = document.createElement('input'); inp.type = 'file'; inp.accept = '.docx,.pdf,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document';
  inp.onchange = async () => { const f = inp.files[0]; if (!f) return;
    if (f.size > 15 * 1048576) { toast(t('imp.big')); return; }
    if (/\.pdf$/i.test(f.name) || f.type === 'application/pdf') {
      NP.type = 'file'; if (!NP.title) NP.title = f.name.replace(/\.pdf$/i, '');
      const put = typeof idbPut === 'function' ? idbPut(f) : new Promise((ok, no) => { const r = new FileReader(); r.onload = () => ok(r.result); r.onerror = no; r.readAsDataURL(f); });
      put.then(u => { NP.file = { name: f.name, size: f.size, data: u }; render(); toast(t('imp.done')); }).catch(() => toast(t('imp.bad'))); return; }
    try { const r = await fetch('/api/import/doc', { method: 'POST', credentials: 'same-origin', headers: { 'X-Kohai': '1', 'Content-Type': 'application/octet-stream', 'X-Name': encodeURIComponent(f.name) }, body: f });
      const j = await r.json(); if (!j.ok) { toast(t(j.error === 'import:size' || j.error === 'too-big' ? 'imp.big' : 'imp.bad')); return; }
      NP.type = 'guide'; NP.title = j.title || NP.title; NP.body = (j.lead ? j.lead + '\n\n' : '') + (j.text || ''); NP.touched = 1; render(); toast(t('imp.done'));
    } catch (e) { toast(t('imp.bad')); } };
  inp.click();
}
newPage = (function (prev) { return function () { const h = prev(); if (typeof isPublicOnly === 'function' && isPublicOnly()) return h;
  const box = `<div class="r21imp"><button type="button" class="btn sm line" onclick="r21Import()">${ms('upload_file')}${t('imp.btn')}</button><small>${t('imp.h')}</small></div>`;
  const i = h.search(/<label[^>]*>[^<]*<\/label>\s*<input id="npT"/); return i > 0 ? h.slice(0, i) + box + h.slice(i) : h; }; })(newPage);
(function () { const s = document.createElement('style'); s.textContent = `
.r21grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,360px),1fr));gap:12px;align-items:start;margin:0 0 12px}.r21grid .panel{margin:0}
.r21rd .sbar{margin:8px 0 6px}.rdrow{display:flex;gap:10px;align-items:center;padding:10px 0;border-top:1px solid var(--line)}
.rdrow>.ms{color:var(--muted);flex:none}.rdrow.ok>.ms{color:var(--ok,#13806b)}.rdrow>div{flex:1;min-width:0}.rdrow b{display:block;font-size:14.5px}
.rdrow small{display:block;color:var(--muted);font-size:12.5px;line-height:1.5}.rdrow.ok b{font-weight:500}.rdrow .btn{flex:none}
.usgrid{display:grid;grid-template-columns:repeat(auto-fit,minmax(120px,1fr));gap:8px;margin:8px 0 12px}.usst{background:var(--soft);border:1px solid var(--line);border-radius:12px;padding:10px;text-align:center}
.usst b{display:block;font-size:20px;color:var(--primary)}.usst small{color:var(--muted);font-size:12.5px}
.tablewrap{overflow-x:auto}.ustab{width:100%;border-collapse:collapse;font-size:13.5px}.ustab th{text-align:start;color:var(--muted);font-weight:500;padding:6px 8px;border-bottom:1px solid var(--line)}
.ustab td{padding:7px 8px;border-bottom:1px solid var(--line)}
.r21imp{display:flex;gap:10px;align-items:center;flex-wrap:wrap;margin:0 0 12px;padding:10px 12px;border:1px dashed var(--line);border-radius:12px}.r21imp small{color:var(--muted);font-size:12.5px;flex:1;min-width:180px}
@media(max-width:600px){.rdrow{flex-wrap:wrap}.rdrow .btn{margin-inline-start:34px}}`; document.head.appendChild(s); })();

/* ---- addresses inside Hebrew sentences ----
   A web address, an email or a host with a port in the middle of a right-to-left sentence is put in an isolate
   (U+2066 ... U+2069), so its own characters stay in order wherever the text is shown: a hint, a title, a placeholder.
   Addresses inside an attribute of a tag (href="...") are left alone. */
(function(){const L='⁦',P='⁩';
 const re=/(=["']?)?((?:https?:\/\/|www\.)[^\s"'<>⁦⁩,;)\]]*[^\s"'<>⁦⁩,;)\].:!?]|[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)+|(?:\d{1,3}\.){3}\d{1,3}(?::\d+)?(?:\/[^\s"'<>,;)]*)?)/g;
 const fix=v=>typeof v!=='string'||v.indexOf(L)>=0||!/[֐-׿]/.test(v)?v:v.replace(re,(m,attr,x)=>attr?m:L+x+P);
 const run=()=>{const H=I18N.he;for(const k in H)H[k]=fix(H[k])};run();
 /* texts that a later script adds */
 const _t=t;t=function(k,vars){const H=I18N.he;if(S.L==='he'&&typeof H[k]==='string'&&H[k].indexOf(L)<0)H[k]=fix(H[k]);return _t.apply(this,arguments)}})();

/* ---- one left over takes the whole width (a project rule for the whole system) ----
   The settings grid is two columns: an odd last part used to sit in half the page beside nothing. The same for a form of
   two columns whose last field is alone on its row, and for the two-column grids of the overview, the about page and the mail kinds. */
(function(){const s=document.createElement('style');s.textContent=`
.setgrid:not(.qa-one)>:last-child:nth-child(odd){column-span:all}
:is(.grid2,.axform,.ovgrid,.ab-cols,.ab-list,.bnpick,.r9mk,.r21grid)>:last-child:nth-child(odd){grid-column:1/-1}`;document.head.appendChild(s)})();

/* ---- help and contact: on the About page, not among the server settings  ---- */
if(typeof siteAbout==='function'){siteAbout=(function(prev){return function(){const h=prev();if(h.indexOf('id="ctAbout"')>=0)return h;
 /* Inside the Vesta Core Labs card, not a card of its own, since it is all Vesta Core Labs */
 const vb=h.indexOf('<div class="ab-btns">',h.indexOf('vclsec'));
 if(h.indexOf('vclsec')>=0&&vb>=0)return h.slice(0,vb)+`<div id="ctAbout"><h3 class="vclph">${ms('support_agent')} ${t('ct.title')}</h3><p>${t('ct.short')}</p></div>`+h.slice(vb);
 return h+`<section class="panel glass" id="ctAbout" style="margin-top:14px"><h2 class="abh">${ms('support_agent')} ${t('ct.title')}</h2><p>${t('ct.body')}</p><p>${t('ct.gh')}</p><p>${t('ct.org')}</p>
  <div class="ab-btns"><a class="btn line" href="https://github.com/vestacorelabs/kohai/issues" target="_blank" rel="noopener noreferrer">${ms('bug_report')}${t('ct.issue')}</a></div></section>`}})(siteAbout)}

/* ---- printing a sticker without a hidden frame (on the computer nothing opened) ----
   The page printed through a frame of size zero; some browsers print nothing from such a frame, or block it. Now the
   sticker goes into the page itself, everything else is hidden while printing, and the browser's own print window opens. */
function r21Print(svg,title,pageCss,bodyCss){document.getElementById('r21print')?.remove();document.getElementById('r21printCss')?.remove();
 const box=document.createElement('div');box.id='r21print';box.innerHTML=svg;document.body.appendChild(box);
 const st=document.createElement('style');st.id='r21printCss';st.textContent=`#r21print{display:none}
 @media print{body>*:not(#r21print){display:none!important}html,body{background:#fff!important;margin:0!important;padding:0!important}#r21print{display:flex!important;${bodyCss}}@page{${pageCss}}}`;document.head.appendChild(st);
 const old=document.title;document.title=title;const done=()=>{document.title=old;setTimeout(()=>{box.remove();st.remove()},300);window.removeEventListener('afterprint',done)};
 window.addEventListener('afterprint',done);setTimeout(()=>{try{window.print()}catch(e){toast(t('lb.fail',{x:esc(String(e&&e.message||e))}))}},60)}
if(typeof qwPrint==='function'){qwPrint=r9WithLogo(function(){const p=postById(QW.post);if(!p)return;
 r21Print(qwSvg(p,1).replace('<svg ',`<svg style="width:${QW.size}mm;height:auto" `),p.title,'margin:10mm','justify-content:center;align-items:flex-start');log('ev.sticker',{x:p.title});save()})}
if(typeof lbSysPrint==='function'){lbSysPrint=function(){const p=postById(QW.post);if(!p)return;const svg=lbThSvg(p);const s=lbSvgSize(svg);const w=QW.size;const h=LB.labelH||Math.round(w*s.h/s.w);
 r21Print(svg.replace('<svg ',`<svg style="width:${w}mm;max-height:${h}mm;height:auto" `),p.title,`size:${w}mm ${h}mm;margin:0`,`width:${w}mm;height:${h}mm;align-items:center;justify-content:center;overflow:hidden`);
 log('ev.sticker',{x:p.title});save();closeModal()}}

/* the text under the code breaks into 2 lines anyway, so up to 56 characters */
Object.assign(I18N.he,{'qrw.customP':'עד 56 תווים, בשתי שורות','qrw.capLong':'עד 56 תווים, כדי שייכנס בשתי שורות.'});
Object.assign(I18N.en,{'qrw.customP':'Up to 56 characters, on two lines','qrw.capLong':'Up to 56 characters, so it fits on two lines.'});

