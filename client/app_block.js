/* ================= The back arrow, the menu, the app and written answers ================= */
/* ---------- the back arrow goes back to the screen that opened the page ----------
   What broke before, so it is not done again:
   - One target kept for the whole session and never updated, so back opened old screens;
     history.back() walked into whatever was in the browser's history.
   - fix: back always went home, which is safe but not what was asked for.
   Now: each page load in this tab writes where it was opened from (sessionStorage, by address), fresh every time.
   - The admin pages are one group (the tabs in the bar): moving between tabs keeps the screen that opened the group,
     so back is one press from any tab, not a walk through the tabs.
   - Going back by this button does not rewrite the opener of the page we return to, and a forward link to a page
     that is already up the chain keeps that page's own opener: no A -> B -> A loops.
   - The main screen is kept with its section (#saved, #path), as the hist list has it.
   - Opened with no page of this site before it (a typed address, a bookmark, a link from mail): home of the account. */
const R22_SOLO = ['me', 'about', 'new'];
function r22KeyOf(url) {
  try {
    const u = new URL(url, location.href); const p = u.searchParams.get('page');
    if (!p) return null;
    return (typeof UNPAGE !== 'undefined' && UNPAGE[p]) || p;
  } catch (e) { return null }
}
function r22InGroup(url) { const k = r22KeyOf(url); return !!(k && PAGES[k] && R22_SOLO.indexOf(k) < 0 && k !== 'new-post' && k !== 'post') }
const r22Plain = u => String(u || '').split('#')[0];
(function () {
  try {
    const nav = performance.getEntriesByType('navigation')[0]; const type = nav ? nav.type : 'navigate';
    if (type !== 'navigate') return;                 /* reload and the browser's own back keep what was written */
    const o = navRead(); o.from = o.from || {}; const here = r22Plain(location.href);
    const ret = o.ret; delete o.ret;
    if (ret && ret === here) { navWrite(o); return } /* we came back by the back arrow: keep this page's opener */
    const ref = r22Plain(document.referrer); const same = ref && ref.indexOf(location.origin + '/') === 0 && ref !== here;
    if (!same) { delete o.from[here]; navWrite(o); return }
    let f;
    const rk = r22KeyOf(ref);
    let tab = false; try { tab = sessionStorage.getItem('inf.tabnav') === '1'; sessionStorage.removeItem('inf.tabnav') } catch (e) { }
    /* only a press on the tabs themselves moves along the group; a button inside a page ("Set it up" in the
       readiness list) opens the next page from this one, so back returns here */
    if (tab && r22InGroup(ref) && r22InGroup(here)) f = o.from[ref] || null;      /* a tab of the same bar */
    else if (rk === 'new' || rk === 'new-post') f = o.from[ref] || null;          /* after publishing: not back into the empty form */
    else {
      /* a page already up the chain (its opener leads back here): keep this page's own opener */
      let x = ref, n = 0, up = false;
      while (x && n++ < 20) { if (x === here) { up = true; break } const g = o.from[x]; x = g ? r22Plain(g.url) : null }
      if (up) f = o.from[here] || null;
      else f = (o.hist || []).find(h => r22Plain(h.url) === ref) || { url: ref, name: '' };
    }
    if (f && r22Plain(f.url) !== here) o.from[here] = f; else delete o.from[here];
    const ks = Object.keys(o.from); if (ks.length > 40) ks.slice(0, ks.length - 40).forEach(k => delete o.from[k]);
    navWrite(o);
  } catch (e) { }
})();
backTarget = function () {
  const f = (navRead().from || {})[r22Plain(location.href)];
  if (f && f.url) return { url: f.url, name: r22NameOf(f.url) };  /* named now, in the language of now */
  return { url: homeUrl(), name: t(space() === 'public' ? 'side.public' : 'side.home') };
};
/* the name of a screen by its address, for the button's title */
function r22NameOf(url) {
  const k = r22KeyOf(url);
  if (k === 'post' || k === 'post-page') return t('pg.post');
  if (k === 'new' || k === 'new-post') return t('pg.new');
  if (k) { const s = 'side.' + k; return I18N[S.L][s] ? t(s) : t('side.home') }
  const h = (String(url).split('#')[1] || 'home').split('/')[0];
  const s = 'side.' + (({ public: 'public' })[h] || h); return I18N[S.L][s] ? t(s) : t('side.home');
}
pageBack = function () {
  const f = backTarget(); const o = navRead(); o.ret = r22Plain(f.url); navWrite(o);
  try { sessionStorage.setItem('inf.scrollRet', '1') } catch (e) {}
  navTo(f.url);
};
if (typeof guardPage === 'function') pageBack = guardPage(pageBack);
fixBackButtons = function () {
  document.querySelectorAll('a.backbtn').forEach(a => {
    const f = backTarget(); a.href = f.url;
    a.onclick = e => { if (e.button === 0 && !e.ctrlKey && !e.metaKey && !e.shiftKey) { e.preventDefault(); pageBack() } };
    const n = f.name || t('side.home'); const lbl = /^[A-Za-z0-9]/.test(n) ? t('pg.backToL', { x: n }) : t('pg.backTo', { x: n });
    a.title = lbl; a.setAttribute('aria-label', lbl);
    /* the words on the button say where it goes; home keeps "Back to Kohai" */
    const home = r22Plain(f.url) === r22Plain(homeUrl()) && (String(f.url).split('#')[1] || 'home') === (String(homeUrl()).split('#')[1] || 'home');
    const ic = a.querySelector('.ms'); a.innerHTML = (ic ? ic.outerHTML : '') + (home ? t('pg.back') : esc(lbl));
  })
};

/* ---------- onboarding: what about the rest of the time, and where stages are added ----------
   Each stage shows when it runs (from the days the organization set), a line across the top shows the whole way
   with where the person is now and how it ends, and whoever builds the path sees the stages and a button to them. */
Object.assign(I18N.he, {
  'r22.win.pre': 'לפני היום הראשון', 'r22.win.one': 'יום {a}', 'r22.win.range': 'ימים {a} עד {b}', 'r22.win.from': 'מיום {a} והלאה',
  'r22.tl.t': 'כל החפיפה', 'r22.tl.now': 'כאן עכשיו', 'r22.tl.end': 'סיום', 'r22.tl.endH': 'כשכל הפריטים סגורים',
  'r22.tl.after': 'אחרי השלב האחרון לא נפתחים שלבים חדשים. מה שעוד פתוח נשאר כאן עד שנסגר, גם אחרי הימים שכתובים, והתרגול נשאר פתוח גם אחרי הסיום.',
  'r22.tl.set': 'הארגון קובע את השלבים ואת הימים שלהם.',
  'r22.b.t': 'השלבים והזמנים', 'r22.b.lead': 'כל מי שבחפיפה עובר את השלבים האלה, לפי הסדר:',
  'r22.b.more': 'אפשר עד 12 שלבים. לכל שלב שם, היום שבו הוא מתחיל ומטרה. מוסיפים שלב, משנים ימים ומסדרים מחדש כאן, ואת הפריטים של כל שלב בעריכת המסלול.',
  'r22.stg.dayH': 'יום 1 הוא יום העבודה הראשון, ו-0 הוא לפני היום הראשון. השלב נמשך עד היום שבו מתחיל השלב הבא, והאחרון נמשך עד שהכל סגור.'
});
Object.assign(I18N.en, {
  'r22.win.pre': 'Before the first day', 'r22.win.one': 'Day {a}', 'r22.win.range': 'Days {a} to {b}', 'r22.win.from': 'Day {a} on',
  'r22.tl.t': 'The whole onboarding', 'r22.tl.now': 'You are here', 'r22.tl.end': 'Done', 'r22.tl.endH': 'When every item is closed',
  'r22.tl.after': 'No new stages open after the last one. Whatever is still open stays here until it is closed, even past the days written, and Practice stays open after onboarding ends.',
  'r22.tl.set': 'The organization sets the stages and their days.',
  'r22.b.t': 'Stages and timing', 'r22.b.lead': 'Everyone in onboarding goes through these stages, in this order:',
  'r22.b.more': 'Up to 12 stages, each with a name, the day it starts and a goal. Add a stage, change the days and the order here, and the items of each stage in Edit the path.',
  'r22.stg.dayH': 'Day 1 is the first workday, and 0 is before the first day. A stage runs until the next one starts, and the last one runs until everything is closed.'
});
/* when a stage runs, in words */
function r22Win(i, list) {
  list = list || stageList(); const s = list[i]; if (!s || !Number.isInteger(s.day)) return '';
  const d = s.day, nx = list[i + 1], e = nx && Number.isInteger(nx.day) && nx.day > d ? nx.day - 1 : null;
  if (d === 0) return t('r22.win.pre');
  if (!nx || e === null) return t('r22.win.from', { a: d });
  return e === d ? t('r22.win.one', { a: d }) : t('r22.win.range', { a: d, b: e });
}
function r22Stages() { if (typeof pathEditor !== 'function') return; pathEditor(); if (PE) { PE.stgOpen = 1; renderModal(); setTimeout(() => { const b = document.querySelector('#modal details.stgbox'); if (b) b.scrollIntoView({ block: 'start' }) }, 50) } }
(function () {
  const s = document.createElement('style'); s.textContent = `
.stagecol .stwhen{display:flex;align-items:center;gap:5px;margin:-4px 0 8px;font-size:12.5px;color:var(--muted)}
.stagecol .stwhen .ms{font-size:15px}
.r22tl{padding:12px 14px;margin-bottom:14px}
.r22tl h4{display:flex;align-items:center;gap:8px;font-size:14.5px;margin:0 0 10px}
.r22tl ol{list-style:none;margin:0;padding:0;display:flex;flex-wrap:wrap;gap:6px;align-items:stretch}
.r22tl li{display:flex;align-items:center;gap:6px}
.r22tl li+li::before{content:'';width:14px;height:2px;background:var(--line);flex:none}
.r22tl .st{display:flex;flex-direction:column;padding:6px 10px;border-radius:var(--rs);border:1px solid var(--line);min-width:0}
.r22tl .st b{font-size:13px;font-weight:600}.r22tl .st small{font-size:11.5px;color:var(--muted)}
.r22tl .st.done{opacity:.72}.r22tl .st.done b::after{content:' ✓';color:var(--ok)}
.r22tl .st.now{background:var(--tonal);color:var(--on-tonal);border-color:transparent}.r22tl .st.now small{color:inherit;opacity:.85}
.r22tl .st.end{border-style:dashed}
.r22tl p{margin:10px 0 0;font-size:12.5px;color:var(--muted)}
.r22b{margin-bottom:14px;padding:12px 14px}
.r22b .hd{display:flex;align-items:center;gap:10px;flex-wrap:wrap}.r22b .hd b{flex:1;min-width:160px}
.r22b ol{margin:8px 0 0;padding-inline-start:20px;font-size:13.5px}.r22b ol li{margin:2px 0}.r22b ol small{color:var(--muted)}
.r22b p{margin:8px 0 0;font-size:12.5px;color:var(--muted)}
.stgbox .r22dayH{margin:4px 0 0}
@media (max-width:560px){.r22tl li+li::before{display:none}.r22tl ol{flex-direction:column}.r22tl .st{width:100%}}
`; document.head.appendChild(s)
})();
pathPage = (function (prev) {
  return function () {
    let h = prev(); const u = me(); if (!u) return h;
    const list = stageList(); const ids = list.map(x => x.id);
    /* the time of each stage, under its name */
    let k = 0;
    h = h.replace(/<div class="stagecol glass[^"]*"><h4>[\s\S]*?<\/h4>/g, m => { const w = r22Win(k++, list); return w ? m + `<p class="stwhen">${ms('schedule')}<span>${w}</span></p>` : m });
    /* the whole way, for whoever is in onboarding */
    const i3 = h.indexOf('<div class="stages3">');
    if (i3 >= 0 && typeof pathItems === 'function') {
      const items = pathItems(u.id); let nowSet = false;
      const chips = ids.map((sid, i) => {
        const its = items.filter(it => it.stage === sid); const done = its.every(it => pathState(u.id, it) === 'done');
        let c = done ? 'done' : ''; if (!done && !nowSet) { c = 'now'; nowSet = true }
        return `<li><span class="st ${c}" ${c === 'now' ? 'aria-current="step"' : ''}><b dir="auto">${esc(stageName(sid))}</b><small>${c === 'now' ? t('r22.tl.now') + ' · ' : ''}${r22Win(i, list) || '&nbsp;'}</small></span></li>`
      }).join('') + `<li><span class="st end ${nowSet ? '' : 'now'}"><b>${ms('flag', 1)} ${t('r22.tl.end')}</b><small>${t('r22.tl.endH')}</small></span></li>`;
      const box = `<section class="panel glass r22tl" aria-label="${t('r22.tl.t')}"><h4>${ms('timeline')}${t('r22.tl.t')}</h4><ol>${chips}</ol><p>${t('r22.tl.after')} ${t('r22.tl.set')}</p></section>`;
      h = h.slice(0, i3) + box + h.slice(i3);
    }
    /* whoever builds the path: the stages as they are now, and the way to them */
    if (typeof canBuildPath === 'function' && canBuildPath()) {
      const box = `<section class="panel glass r22b"><div class="hd">${ms('timeline')}<b>${t('r22.b.t')}</b>${can('admin') ? `<button class="btn sm line" onclick="r22Stages()">${ms('edit_calendar')}${t('r22.b.edit')}</button>` : ''}</div>
        <p style="margin-top:6px">${t('r22.b.lead')}</p><ol>${ids.map((sid, i) => `<li><b dir="auto">${esc(stageName(sid))}</b> <small>${r22Win(i, list)}</small></li>`).join('')}</ol><p>${t('r22.b.more')}</p></section>`;
      const j = h.indexOf('onclick="pathEditor()"');
      const end = j >= 0 ? h.indexOf('</button></div>', j) : -1;   /* right after the path card */
      if (end >= 0) h = h.slice(0, end + 15) + box + h.slice(end + 15);
    }
    return h;
  }
})(pathPage);
/* the stages editor: what a day number means, and the time of each stage as it is typed */
if (typeof stgHtml === 'function') stgHtml = (function (prev) {
  return function () {
    let h = prev(); const hint = `<p class="small muted r22dayH">${t('r22.stg.dayH')}</p>`;
    h = h.replace(/(<p class="small muted">[\s\S]*?<\/p>)/, '$1' + hint);
    /* under each day: when that stage runs, as the person in onboarding will see it */
    const rows = (STG || []).map(x => ({ id: x.id, day: x.day || 0 }));
    return h.replace(/(<input id="stD(\d+)"[^>]*>)/g, (m, inp, i) => inp + `<small class="small muted r22win" id="stW${i}">${r22Win(+i, rows)}</small>`);
  }
})(stgHtml);

/* ---------- the side columns stay in place while the page scrolls ----------
   The room kept under the content for the phone's bottom bar (156px) was there on computers too, where the
   bar is hidden. On a short window it made the page scroll by that much, and the side menu, which is the tallest thing in
   its row, went up with the page; on long pages it was pushed up at the end. Now that room is only where the bar shows,
   and the side menu ends above the accessibility button, scrolling inside itself when the window is too short for it. */
(function () {
  const s = document.createElement('style'); s.textContent = `
@media (min-width:861px){body:not(.r20axbar) .layout>aside.side{max-height:calc(100dvh - 166px);scrollbar-width:thin}}
`; document.head.appendChild(s)
})();

/* ---------- found in the sweep (phone width, Hebrew) ----------
   - "For you" on the home page: on a phone the title and its line under it ran on one line, so a long title broke
     with its last word next to the small line ("...כתובת" / "IP חדש בצוות שטח"). On phones they are two lines, as in app mode.
   - The profile line (job · units · organization): a part could break in its middle ("מחלקת" / "IT"), which in Hebrew
     reads as if IT belonged to the organization's name. Each part now stays whole on its line.
   - Dates with a time (", 4:52"): in Hebrew the comma after the date jumped to the start of the line.
     The date and the time are now joined by a space, with no comma, in every place that shows them. */
(function () {
  const s = document.createElement('style'); s.textContent = `
@media (max-width:860px){.waitrow b,.waitrow small{display:block}.waitrow small{margin:2px 0 0}}
.profile-head .who bdi{white-space:nowrap}
`; document.head.appendChild(s)
})();
/* (the date format itself is changed in template.html: fmt is a const there) */

/* ---------- the temporary password: a tap copies it, and a button sends it from your own mail app ----------
   Kohai also sends the person a welcome mail with these details by itself, once a mail server is set. */
Object.assign(I18N.he, {
  'r22.pw.tap': 'לחיצה על הסיסמה מעתיקה אותה.', 'r22.pw.copied': 'הסיסמה הועתקה', 'r22.pw.mail': 'שליחה במייל',
  'r22.pw.auto': 'כשמוגדר שרת דואר, Kohai שולח לעובד את הפרטים האלה גם בעצמו.', 'r22.pw.sent': 'הפרטים נשלחו במייל אל {x}.', 'r22.pw.noMail': 'לא הוגדר שרת דואר, ולכן הפרטים לא נשלחו במייל.',
  'r22.pw.subj': 'החשבון שלך ב-{org}',
  'r22.pw.body': 'שלום {n},\n\nנפתח לך חשבון ב-{org}.\n\nכתובת: {url}\nשם משתמש: {u}\nסיסמה זמנית: {pw}\n\nבכניסה הראשונה בוחרים סיסמה חדשה.'
});
Object.assign(I18N.en, {
  'r22.pw.tap': 'Tap the password to copy it.', 'r22.pw.copied': 'Password copied', 'r22.pw.mail': 'Send by email',
  'r22.pw.auto': 'Once a mail server is set, Kohai also sends these details to the person by itself.', 'r22.pw.sent': 'The details were emailed to {x}.', 'r22.pw.noMail': 'No mail server is set, so the details were not emailed.',
  'r22.pw.subj': 'Your account at {org}',
  'r22.pw.body': 'Hi {n},\n\nAn account was opened for you at {org}.\n\nAddress: {url}\nUsername: {u}\nTemporary password: {pw}\n\nAt your first sign-in you choose a new password.'
});
function r22CopyPw(el) {
  const pw = el.textContent;
  const ok = () => { if (typeof toast === 'function') toast(t('r22.pw.copied')); el.classList.add('r22copied'); setTimeout(() => el.classList.remove('r22copied'), 1200) };
  try { navigator.clipboard.writeText(pw).then(ok, () => { r22SelectCopy(el); ok() }) } catch (e) { r22SelectCopy(el); ok() }
}
function r22SelectCopy(el) { try { const r = document.createRange(); r.selectNodeContents(el); const s = getSelection(); s.removeAllRanges(); s.addRange(r); document.execCommand('copy') } catch (e) { } }
/* the server emails the details itself when the account is made or the password is reset; the window says whether it
   did, instead of a button that opened the phone's mail app */
function r22MailOn() { const o = D.org || {}; return !!((o.smtpHost || '').trim() || o.smtpSec === 'graph') }
showTemp = function (u, pw) {
  openModal(t('users.tempTitle'), () => `<p>${t('users.temp', { user: esc(u.display) })}</p>
    <button type="button" class="r22pw" dir="ltr" onclick="r22CopyPw(this)" title="${t('r22.pw.tap')}">${esc(pw)}</button>
    <p class="muted small">${t('r22.pw.tap')} ${t('users.tempNote')}</p>${u.email ? `<p class="muted small">${r22MailOn() ? t('r22.pw.sent', { x: u.email }) : t('r22.pw.noMail')}</p>` : ''}`, null);
};
(function () {
  const s = document.createElement('style'); s.textContent = `
.r22pw{font:600 20px/1.3 ui-monospace,Consolas,monospace;padding:8px 16px;margin:8px 0;border-radius:var(--rs);border:1px dashed var(--line);background:var(--soft);color:var(--primary);cursor:copy;display:inline-block}
.r22pw.r22copied{border-style:solid;border-color:var(--ok)}
`; document.head.appendChild(s)
})();

/* ---------- add / edit a person: "job" and "roles" were both "תפקיד" in Hebrew ----------
   The permission roles (member, editor, unit manager, system admin) are now "הרשאות" in Hebrew everywhere; "תפקיד" is the job.
   The add button and the dialog's button say what they do (the app borrowed "add to the path"). */
Object.assign(I18N.he, { 'r22.addPerm': 'הוספת הרשאה', 'r22.addPermOk': 'הוספה', 'r22.permWhere': 'איפה ההרשאה חלה', 'r22.permWhich': 'איזו הרשאה' });
Object.assign(I18N.en, { 'r22.addPerm': 'Add a role', 'r22.addPermOk': 'Add', 'r22.permWhere': 'Where it applies', 'r22.permWhich': 'Which role' });

/* ---------- why "Member" is not in the list of roles ----------
   Everyone gets Member for the whole organization by themselves, so the list holds only what is given on top of it. */
Object.assign(I18N.he, { 'r22.memberAll': 'כל עובד מקבל אוטומטית "חבר" בכל הארגון, ולכן זה לא ברשימה. כאן נותנים רק מה שמעבר לזה.' });
Object.assign(I18N.en, { 'r22.memberAll': 'Everyone is a Member of the whole organization automatically, so it is not in the list. Here you give only what goes beyond it.' });
if (typeof userForm === 'function') userForm = (function (prev) {
  return function () {
    const h = prev.apply(this, arguments); const lab = '<label>' + t('users.roles') + '</label>'; const i = h.indexOf(lab);
    return i < 0 ? h : h.slice(0, i + lab.length) + `<p class="small muted" style="margin:0 0 6px">${t('r22.memberAll')}</p>` + h.slice(i + lab.length);
  }
})(userForm);

/* ---------- the public network, explained in the organization's settings ---------- */
Object.assign(I18N.he, {
  'r22.pn.t': 'מה זו הרשת הציבורית',
  'r22.pn.what': 'מקום משותף לאנשים מארגונים שונים, לפי תחומים, כמו קהילה מקצועית: מדריכים, שאלות ופתרונות שאין בהם שום דבר סודי.',
  'r22.pn.where': 'זה שרת Kohai נפרד מהשרת של הארגון. אפשר להקים אחד בעצמכם, או להתחבר לשרת ציבורי שמישהו אחר מפעיל.',
  'r22.pn.safe': 'מה שנכתב בארגון נשאר בארגון. ברשת הציבורית מופיע רק מה שעובד מפרסם שם בעצמו, מהחשבון הציבורי שלו, והשרתים לא מעבירים מידע ביניהם.',
  'r22.pn.why': 'למה לחבר: עובדים מוצאים פתרונות שאנשים בחברות אחרות כבר כתבו, ומי שיודע משהו מקבל הכרה גם מחוץ לארגון.',
  'r22.pn.how': 'איך: כותבים כאן את כתובת השרת הציבורי. בפרופיל של כל עובד יופיע כפתור לקישור חשבון ציבורי, ואחרי הקישור עוברים בין שני החשבונות בלחיצה. כתובת ריקה: אין מעבר לרשת הציבורית.'
});
Object.assign(I18N.en, {
  'r22.pn.t': 'What the public network is',
  'r22.pn.what': 'A shared place for people from different organizations, by field, like a professional community: guides, questions and fixes with nothing confidential in them.',
  'r22.pn.where': 'It is a Kohai server of its own, apart from the organization’s server. You can set one up yourselves, or connect to a public server someone else runs.',
  'r22.pn.safe': 'What is written in the organization stays in the organization. The public network shows only what a person posts there themselves, from their public account, and the two servers pass nothing between them.',
  'r22.pn.why': 'Why connect: people find fixes that others in other companies already wrote, and whoever knows something gets recognized outside the organization too.',
  'r22.pn.how': 'How: write the public server’s address here. Each person’s profile then shows a button to link a public account, and after linking they switch between the two accounts with a tap. An empty address: no way to the public network.'
});
if (typeof siteSettings === 'function') siteSettings = (function (prev) {
  return function () {
    const h = prev.apply(this, arguments); const i = h.indexOf('<div class="setrow stack"><div><b>' + t('pn.urlT') + '</b>');
    if (i < 0) return h;
    const box = `<div class="r22pn"><b>${t('r22.pn.t')}</b><p>${t('r22.pn.what')}</p><p>${t('r22.pn.where')}</p><p>${t('r22.pn.safe')}</p><p>${t('r22.pn.why')}</p><p>${t('r22.pn.how')}</p></div>`;
    return h.slice(0, i) + box + h.slice(i);
  }
})(siteSettings);
(function () {
  const s = document.createElement('style'); s.textContent = `
.r22pn{padding:10px 12px;margin:4px 0 10px;border-radius:var(--rs);background:var(--soft);font-size:13.5px;line-height:1.6}
.r22pn b{display:block;margin-bottom:4px}.r22pn p{margin:0 0 6px}.r22pn p:last-child{margin:0}
`; document.head.appendChild(s)
})();

/* ====== Written answers checked by key points or by a person, and practice given
   straight to people without a path or a mentor ====== */
Object.assign(I18N.he,{
 'r22.tm.h':'איך בודקים את התשובה','r22.tm.exact':'תשובות קבועות','r22.tm.points':'נקודות מפתח','r22.tm.review':'בדיקה של אדם',
 'r22.tm.exactH':'התשובה צריכה להתאים לאחת מהתשובות שכתבת. סדר מילים אחר, אותיות שימוש ושגיאת כתיב קטנה לא פוסלים.',
 'r22.tm.pointsH':'כותבים את הרעיונות שתשובה טובה צריכה לכלול, אחד בכל שורה. התשובה נבדקת לפי המילים, ואם המודל הקטן מותקן בשרת, גם לפי המשמעות.',
 'r22.tm.reviewH':'העובד כותב בחופשיות, והתשובה מחכה לחונך שלו. אם אין לו חונך, היא מחכה למי שבונה תרגולים ולמנהלים שלו.',
 'r22.pts':'נקודות מפתח, אחת בכל שורה (עד 8)','r22.need':'כמה נקודות צריך כדי לעבור','r22.needAll':'כולן','r22.sample':'תשובה לדוגמה בשביל הבודק (לא חובה)',
 'dbk.points':'כותבים בין 1 ל-8 נקודות מפתח, אחת בכל שורה.','dbk.review':'עד 3 תשובות לדוגמה, כל אחת עד 1000 תווים.',
 'r22.wPoints':'כותבים במילים שלך. התשובה נבדקת לפי הרעיונות שבה.',
 'r22.wReview':'כותבים בחופשיות. מישהו מהצוות יקרא את התשובה, ויאשר אותה או יחזיר אותה עם הערה.',
 'r22.waitItem':'מחכה לבדיקה','r22.waitT':'התשובות הכתובות מחכות לבדיקה','r22.waitP':'כל השאר נכון. כשהבודק יאשר, התרגול יסומן כעבר ותקבל התראה.',
 'r22.keyPts':'נקודות המפתח: {x}','r22.keySample':'תשובה לדוגמה: {x}',
 'r22.mineT':'שובצו לך','r22.by':'נשלח על ידי {n}','r22.myWait':'מחכה לבדיקה','r22.backT':'הוחזר אליך','r22.backBy':'{n} החזיר עם הערה','r22.again':'לנסות שוב',
 'r22.qT':'תשובות לבדוק','r22.qH':'תשובות כתובות של אנשים שאתה חונך או מנהל. מאשרים, או מחזירים עם הערה.',
 'r22.ok':'אישור','r22.back':'החזרה עם הערה','r22.noteL':'מה לתקן','r22.okDone':'התשובה אושרה','r22.backDone':'התשובה הוחזרה','r22.ans':'התשובה',
 'r22.as':'שיוך','r22.asT':'שיוך התרגול','r22.asH':'התרגול יופיע אצלם בראש עמוד התרגול ובדף הבית, עם התראה. לא צריך בשביל זה מסלול חפיפה או חונך.',
 'r22.k.user':'עובד','r22.k.unit':'יחידה','r22.k.job':'תפקיד','r22.k.unitH':'כולל היחידות שמתחתיה.','r22.k.jobH':'כל מי שזה התפקיד שלו, גם מי שיצטרף אחר כך.',
 'r22.asAdd':'שיוך','r22.asNow':'משויך עכשיו','r22.asNone':'עוד לא שויך לאף אחד.','r22.asDone1':'שויך לאדם אחד','r22.asDone':'שויך ל-{n} אנשים','r22.reach':'{a} מתוך {b} עברו','r22.self':'{n} מהם בבדיקה עצמית','r22.rm':'הסרה','r22.pick':'בחירה',
 'drill:assigned':'התרגול כבר משויך להם.','drill:assign':'בוחרים למי לשייך.','drill:assignMany':'הגעת למספר המרבי של שיוכים.',
 'drill:assignPerm':'אפשר לשייך רק לאנשים ויחידות שאתה מנהל.','drill:reviewPerm':'את התשובה הזו בודקים החונך או המנהלים של העובד.','drill:decided':'מישהו אחר כבר בדק את התשובה הזו.',
 'nts.drillSet':'{n} שלח לך תרגול: "{x}"','nts.reviewWait':'{n} ענה ב-"{x}" והתשובה מחכה לבדיקה שלך','nts.reviewOk':'{n} אישר את התשובה שלך ב-"{x}"','nts.reviewBack':'{n} החזיר את התשובה שלך ב-"{x}" עם הערה',
 'ev.drillSet':'שייך את התרגול {x}'});
Object.assign(I18N.en,{
 'r22.tm.h':'How the answer is checked','r22.tm.exact':'Set answers','r22.tm.points':'Key points','r22.tm.review':'Checked by a person',
 'r22.tm.exactH':'The answer has to match one of the answers you wrote. Another word order and a small typo still pass.',
 'r22.tm.pointsH':'Write the ideas a good answer should include, one per line. The answer is checked by its words, and when the small model is installed on the server, also by meaning.',
 'r22.tm.reviewH':'The person writes freely, and the answer waits for their mentor. No mentor? It waits for whoever builds practice sets and for their managers.',
 'r22.pts':'Key points, one per line (up to 8)','r22.need':'Points needed to pass','r22.needAll':'All of them','r22.sample':'A sample answer for the checker (optional)',
 'dbk.points':'Write 1 to 8 key points, one per line.','dbk.review':'Up to 3 sample answers, each up to 1000 characters.',
 'r22.wPoints':'Write it in your own words. The answer is checked by its ideas, not its wording.',
 'r22.wReview':'Write freely. Someone on the team will read the answer, and approve it or send it back with a note.',
 'r22.waitItem':'Waiting for a check','r22.waitT':'The written answers are waiting for a check','r22.waitP':'Everything else is right. When the checker approves, the set is marked passed and you get a notification.',
 'r22.keyPts':'The key points: {x}','r22.keySample':'A sample answer: {x}',
 'r22.mineT':'Given to you','r22.by':'Sent by {n}','r22.myWait':'Waiting for a check','r22.backT':'Sent back to you','r22.backBy':'{n} sent it back with a note','r22.again':'Try again',
 'r22.qT':'Answers to check','r22.qH':'Written answers of people you mentor or manage. Approve, or send back with a note.',
 'r22.ok':'Approve','r22.back':'Send back with a note','r22.noteL':'What to fix','r22.okDone':'Approved','r22.backDone':'Sent back','r22.ans':'The answer',
 'r22.as':'Assign','r22.asT':'Assign the practice set','r22.asH':'It shows at the top of their Practice page and on the home page, with a notification. No onboarding path or mentor is needed for it.',
 'r22.k.user':'Person','r22.k.unit':'Unit','r22.k.job':'Job','r22.k.unitH':'Including the units under it.','r22.k.jobH':'Everyone with this job, also people who join later.',
 'r22.asAdd':'Assign','r22.asNow':'Given now to','r22.asNone':'Not given to anyone yet.','r22.asDone1':'Given to one person','r22.asDone':'Given to {n} people','r22.reach':'{a} of {b} passed','r22.self':'{n} of them self-checked','r22.rm':'Remove','r22.pick':'Choose',
 'drill:assigned':'It is already given to them.','drill:assign':'Choose who gets it.','drill:assignMany':'You reached the most assignments there can be.',
 'drill:assignPerm':'You can give it only to people and units you manage.','drill:reviewPerm':'The mentor or the managers of this person check this answer.','drill:decided':'Someone else already checked this answer.',
 'nts.drillSet':'{n} gave you practice: “{x}”','nts.reviewWait':'{n} answered in “{x}” and the answer waits for your check','nts.reviewOk':'{n} approved your answer in “{x}”','nts.reviewBack':'{n} sent back your answer in “{x}” with a note',
 'ev.drillSet':'Assigned the practice set {x}'});
Object.assign(NOTE_ICON,{drillSet:'assignment',reviewWait:'rate_review',reviewOk:'task_alt',reviewBack:'undo'});
markRead=(function(prev){return function(all,id){prev(all,id);if(all||!id)return;const n=(D.notes||[]).find(x=>x.id===id);if(!n)return;
 if(['drillSet','reviewWait','reviewOk','reviewBack'].includes(n.k))setTimeout(()=>{if(M)closeModal();const v=n.v||{};if(n.k==='drillSet'&&v.drill&&drillById(v.drill))drillOpen(v.drill);else{R10.dr=null;R10.db=null;go('learn')}},0)}})(markRead);

/* who an assignment reaches (the same rule as the server, app/assign.py reach) */
function r22Reach(a){const us=(D.users||[]).filter(u=>!u.blocked&&!u.del&&(u.units||[]).length);
 if(a.kind==='user')return us.filter(u=>u.id===a.target);
 if(a.kind==='unit'){const s=new Set(subtree(a.target));return us.filter(u=>u.units.some(x=>s.has(x)))}
 if(a.kind==='job')return us.filter(u=>u.job===a.target);return []}
function r22Mine(){const out=[];(D.dassign||[]).slice().sort((x,y)=>(y.at||0)-(x.at||0)).forEach(a=>{if(r22Reach(a).some(u=>u.id===S.me)&&!out.some(o=>o.drill===a.drill))out.push(a)});return out}
function r22Passed(uid,did){const r=((D.drillres||{})[uid]||{})[did];return !!(r&&r.pass)}
/* where I may give practice: the units of my own scope (the same rule as the server, app/assign.py can_assign) */
function r22Scope(){let s=new Set();for(const p of ['admin','curate','edit_all','manage_users']){const x=scopeUnits(S.me,p);if(x==='all')return 'all';x.forEach(u=>s.add(u))}return s}
function r22CanAssign(){if(!me()||isPublicOnly())return false;const s=r22Scope();return s==='all'||s.size>0}
function r22InScope(u){const s=r22Scope();return s==='all'||(u.units||[]).some(x=>s.has(x))||canSeeUser(u)}
function r22Target(a){if(a.kind==='user'){const u=userById(a.target);return u?u.display:''}if(a.kind==='unit'){const u=unitById(a.target);return u?unitPath(u.id):''}return jobName(a.target)||a.target}

/* the builder: three ways to check a written answer */
const R22_TM=['exact','points','review'];
dbItem=(function(prev){return function(it,i){let h=prev(it,i);if(it.t!=='text')return h;const m=it.mode||'exact';
 const chips=`<label>${t('r22.tm.h')}</label><div class="r10kinds r22tm">${R22_TM.map(k=>`<button type="button" class="btn sm ${m===k?'':'line'}" onclick="dbKeep();R10.db.items[${i}].mode='${k}';render()">${ms(k==='exact'?'spellcheck':k==='points'?'format_list_bulleted':'person_check')}${t('r22.tm.'+k)}</button>`).join('')}</div><small class="muted">${t('r22.tm.'+m+'H')}</small>`;
 let box='';
 if(m==='points'){const n=r10Lines(it.points||'').length;const need=Math.min(it.need||n||1,Math.max(n,1));
  box=`<label for="dbp${i}">${t('r22.pts')}</label><textarea id="dbp${i}" rows="4" dir="auto" onchange="dbKeep();render()">${esc(it.points||'')}</textarea>
   <label for="dbn${i}">${t('r22.need')}</label><select id="dbn${i}" onchange="dbKeep()">${Array.from({length:Math.max(n,1)},(_,k)=>opt(k+1,k+1===n?`${k+1} (${t('r22.needAll')})`:String(k+1),k+1===need)).join('')}</select>`}
 else if(m==='review')box=`<label for="dbk${i}">${t('r22.sample')}</label><textarea id="dbk${i}" rows="3" dir="auto" maxlength="1000">${esc(typeof it.key==='string'?it.key:'')}</textarea>`;
 const a=h.indexOf(`<label for="dbk${i}">`);const b=h.indexOf('</small>',a);
 if(a<0||b<0)return h;
 return h.slice(0,a)+chips+(m==='exact'?h.slice(a,b+8):box)+h.slice(b+8)}})(dbItem);
dbKeep=(function(prev){return function(){prev();const b=R10.db;if(!b)return;b.items.forEach((it,i)=>{const p=$('dbp'+i),n=$('dbn'+i);if(p)it.points=p.value;if(n)it.need=+n.value})}})(dbKeep);
dbErrText=(function(prev){return function(code,i){const it=i!=null&&R10.db&&R10.db.items[i];if(it&&it.t==='text'&&code==='drill:key'&&(it.mode==='points'||it.mode==='review'))return t('db.errAt',{n:i+1,x:t('dbk.'+it.mode)});return prev(code,i)}})(dbErrText);
/* the set goes out with each written item's way of checking; the edit page brings it back */
function r22WithApi(fn,hook){const orig=SRV.api;SRV.api=async function(u,o){const r=await orig.call(SRV,u,o&&hook.req?hook.req(u,o):o);if(hook.res)hook.res(u,r);return r};
 return Promise.resolve().then(fn).finally(()=>{SRV.api=orig})}
drillSave=(function(prev){return function(){const b=R10.db;return r22WithApi(prev,{req:(u,o)=>{if(u!=='/api/drill'||!o||!o.body||!b)return o;
 try{const j=JSON.parse(o.body);(j.drill.items||[]).forEach((x,k)=>{const it=b.items[k];if(!it||it.t!=='text')return;const m=it.mode||'exact';
  if(m!=='exact')x.mode=m;if(m==='points'){x.points=r10Lines(it.points||'');x.need=Math.min(it.need||x.points.length,x.points.length)||1;delete x.key}});
  return Object.assign({},o,{body:JSON.stringify(j)})}catch(e){return o}}})}})(drillSave);
drillEdit=(function(prev){return function(id){let got=null;return r22WithApi(()=>prev(id),{res:(u,r)=>{if(u.indexOf('/edit')>0)got=r.clone()}}).then(async()=>{
 if(!got||!R10.db)return;let j={};try{j=await got.json()}catch(e){return}if(!j.ok)return;
 (j.drill.items||[]).forEach((x,k)=>{const it=R10.db.items[k];if(!it||x.t!=='text')return;it.mode=x.mode||'exact';if(x.points){it.points=x.points.join('\n');it.need=x.need}});render()})}})(drillEdit);

/* the player: a free answer gets a text box; an answer that waits for a person says so */
drillItem=(function(prev){return function(it){let h=prev(it);if(it.t!=='text')return h;const st=R10.dr;const m=it.mode||'exact';const res=st&&st.res;
 if(m!=='exact'){const a=st.a[it.id]||'';const done=!!res;
  const box=`<p class="small muted">${t(m==='points'?'r22.wPoints':'r22.wReview')}</p><textarea id="dt_${it.id}" dir="auto" rows="6" maxlength="2000" ${done?'disabled':''} oninput="R10.dr.a['${it.id}']=this.value">${esc(a)}</textarea>`;
  h=h.replace(/<p class="small muted">[^<]*<\/p><input id="dt_[^>]*>/,box)}
 if(res&&res.res&&res.res[it.id]==='wait')h=h.replace(/<div class="okbox">[\s\S]*?<\/div>(?=<\/div>$)/,`<div class="r22wait">${ms('hourglass_top',1)}<span>${t('r22.waitItem')}</span></div>`);
 return h}})(drillItem);
drillKeyText=(function(prev){return function(it,k){if(it.t==='text'&&k&&!Array.isArray(k)){if(k.m==='points')return t('r22.keyPts',{x:(k.p||[]).join(' · ')});return (k.s||[])[0]?t('r22.keySample',{x:k.s[0]}):''}return prev(it,k)}})(drillKeyText);
drillSubmit=(function(prev){return function(){let wait=false;return r22WithApi(prev,{res:(u,r)=>{if(/\/check$/.test(u))r.clone().json().then(j=>{wait=!!j.wait}).catch(()=>{})}}).then(()=>new Promise(r=>setTimeout(r,0))).then(()=>{if(R10.dr&&R10.dr.res){R10.dr.res.wait=wait;render()}})}})(drillSubmit);
drillPlayer=(function(prev){return function(){let h=prev();const st=R10.dr;if(!st||!st.res||!st.res.wait)return h;
 return h.replace(/<section class="panel glass r10dres fail">[\s\S]*?(?=<div class="r10db">)/,`<section class="panel glass r10dres wait">${ms('hourglass_top',1)}<div><h2>${t('r22.waitT')}</h2><p>${t('r22.waitP')}</p></div>`)}})(drillPlayer);

/* the Practice page: given to you, waiting and sent back, answers to check, and Assign on each card */
function r22Review(rid,ok){const r=(D.dreview||[]).find(x=>x.id===rid);if(!r)return;
 const send=async note=>{let j={};try{await SRV.flush();const q=await SRV.api('/api/drill/review/'+encodeURIComponent(rid),{method:'POST',body:JSON.stringify({ok,note})});j=await q.json()}catch(e){j={error:'srv.offline'}}
  if(!j.ok){toast(t(j.error||'srv.saveFail'));return false}if(j.D)SRV.got(j);toast(t(r.soft?(ok?'r22.seenDone':'r22.replied'):(ok?'r22.okDone':'r22.backDone')));render();return true};
 if(ok){send('');return}
 openModal(`${ms(r.soft?'chat':'undo')} ${t(r.soft?'r22.reply':'r22.back')}`,()=>`<p class="small muted" dir="auto">${esc(r.q||'')}</p><blockquote class="r22ans" dir="auto">${esc(r.a||'')}</blockquote><label for="r22note">${t(r.soft?'r22.replyL':'r22.noteL')}</label><textarea id="r22note" rows="4" dir="auto" maxlength="500"></textarea>`,
  ()=>{const v=($('r22note')||{}).value||'';if(!v.trim()){$('mErr').textContent=t('r22.noteL');return false}send(v.trim()).then(ok=>{if(ok)closeModal()});return false});M.yes=t(r.soft?'r22.reply':'r22.back');renderModal()}
function r22Assign(did){const d=drillById(did);if(!d)return;S.r22k=S.r22k||'user';
 const body=()=>{const k=S.r22k;const lst=(D.dassign||[]).filter(a=>a.drill===did);
  let pick='';
  if(k==='user'){const us=(D.users||[]).filter(u=>!u.blocked&&(u.units||[]).length&&r22InScope(u)).sort((a,b)=>a.display.localeCompare(b.display));pick=`<select id="r22t">${us.map(u=>opt(u.id,esc(u.display),false)).join('')}</select>`}
  else if(k==='unit'){const sc=r22Scope();const ids=(D.units||[]).map(u=>u.id).filter(x=>sc==='all'||sc.has(x));pick=`<select id="r22t">${ids.map(x=>opt(x,esc(unitPath(x)),false)).join('')}</select><small class="muted">${t('r22.k.unitH')}</small>`}
  else if(r22Scope()!=='all')pick=`<p class="small muted">${t('drill:assignPerm')}</p>`;else pick=jobSelect('r22t','',null,t('r22.pick'))+`<small class="muted">${t('r22.k.jobH')}</small>`;
  return `<p class="small muted">${t('r22.asH')}</p><p dir="auto"><b>${esc(d.title)}</b></p>
   <div class="r10kinds">${['user','unit','job'].map(x=>`<button type="button" class="btn sm ${k===x?'':'line'}" onclick="S.r22k='${x}';renderModal()">${ms(x==='user'?'person':x==='unit'?'account_tree':'badge')}${t('r22.k.'+x)}</button>`).join('')}</div>
   <div class="r22pick">${pick}</div>
   <h4 class="r22h">${t('r22.asNow')}</h4>${lst.length?`<div class="r22as">${lst.map(a=>{const ppl=r22Reach(a);const ok=ppl.filter(u=>r22Passed(u.id,did)).length;const self=ppl.filter(u=>r22Passed(u.id,did)&&(((D.drillres||{})[u.id]||{})[did]||{}).self).length;
    return `<div class="line">${ms(a.kind==='user'?'person':a.kind==='unit'?'account_tree':'badge')}<span dir="auto">${esc(r22Target(a))}</span><small class="muted num">${t('r22.reach',{a:ok,b:ppl.length})}${self?' · '+t('r22.self',{n:self}):''}</small><button type="button" class="btn sm ghost" onclick="r22Unassign('${a.id}')">${ms('close')}${t('r22.rm')}</button></div>`}).join('')}</div>`:`<p class="small muted">${t('r22.asNone')}</p>`}`};
 openModal(`${ms('assignment')} ${t('r22.asT')}`,body,()=>{const el=$('r22t');const target=el&&el.value;if(!target){$('mErr').textContent=t('drill:assign');return false}
  r22AssignSend(did,target);return false});M.yes=t('r22.asAdd');renderModal()}
async function r22AssignSend(did,target){let j={};try{await SRV.flush();const q=await SRV.api('/api/drill/'+encodeURIComponent(did)+'/assign',{method:'POST',body:JSON.stringify({kind:S.r22k,target})});j=await q.json()}catch(e){j={error:'srv.offline'}}
  if(!j.ok){$('mErr').textContent=t(j.error||'srv.saveFail');return}if(j.D)SRV.got(j);toast(j.n===1?t('r22.asDone1'):t('r22.asDone',{n:j.n}));if(M)renderModal()}
async function r22Unassign(aid){let j={};try{await SRV.flush();const q=await SRV.api('/api/drill/assign/'+encodeURIComponent(aid)+'/delete',{method:'POST',body:'{}'});j=await q.json()}catch(e){j={error:'srv.offline'}}
 if(!j.ok){toast(t(j.error||'srv.saveFail'));return}if(j.D)SRV.got(j);if(M)renderModal();else render()}
learnPage=(function(prev){return function(){let h=prev();const u=me();if(!u||R10.dr||R10.db)return h;
 const rv=D.dreview||[];const ch=ms(S.L==='he'?'chevron_left':'chevron_right');
 const row=(i,b,sm,go,cls)=>`<button class="waitrow ${cls||''}" onclick="${go}">${ms(i)}<span><b dir="auto">${b}</b>${sm?`<small dir="auto">${sm}</small>`:''}</span>${ch}</button>`;
 const mine=r22Mine().filter(a=>!r22Passed(u.id,a.drill)&&drillById(a.drill));
 const wait=rv.filter(r=>r.uid===u.id&&r.st==='wait');const back=rv.filter(r=>r.uid===u.id&&r.st==='back'&&(r.soft||!r22Passed(u.id,r.drill))&&(Date.now()/1000-(r.done||0))<(r.soft?14:30)*86400);
 const seen=new Set();const rows=[];
 back.forEach(r=>{const d=drillById(r.drill);if(!d||seen.has(d.id))return;seen.add(d.id);rows.push(row(r.soft?'chat':'undo',esc(d.title),esc(t(r.soft?'r22.replyBy':'r22.backBy',{n:r.by||''}))+(r.note?' · '+esc(r.note):''),`drillOpen('${d.id}')`,r.soft?'':'warn'))});
 wait.forEach(r=>{const d=drillById(r.drill);if(!d||seen.has(d.id))return;seen.add(d.id);rows.push(row('hourglass_top',esc(d.title),t('r22.myWait'),`drillOpen('${d.id}')`))});
 mine.forEach(a=>{const d=drillById(a.drill);if(seen.has(d.id))return;seen.add(d.id);rows.push(row(DR_IC[d.kind]||'quiz',esc(d.title),esc(t('r22.by',{n:a.by||''})),`drillOpen('${d.id}')`))});
 const q=rv.filter(r=>r.st==='wait'&&r.uid!==u.id);
 let top='';
 if(rows.length)top+=`<section class="waitbox r22mine"><h2>${t('r22.mineT')}</h2><div class="waitrows">${rows.join('')}</div></section>`;
 if(q.length)top+=`<section class="panel glass r22q"><h4>${ms('rate_review')}${t('r22.qT')}<small>${t('r22.qH')}</small></h4>${q.slice(0,30).map(r=>{const x=userById(r.uid);const d=drillById(r.drill);
  return `<article class="r22qi"><div class="r22qh">${avaOf(x?x.display:'?',26)}<b dir="auto">${esc(x?x.display:'')}</b><span class="muted small" dir="auto">${esc(d?d.title:'')} · ${fmt(r.at)}</span></div>
   <p class="small" dir="auto"><b>${esc(r.q||'')}</b></p><blockquote class="r22ans" dir="auto">${esc(r.a||'')}</blockquote>
   ${r.soft?`<p class="small muted">${ms('check_circle')} ${t('r22.softT')}</p><div class="r22qb"><button class="btn sm" onclick="r22Review('${r.id}',false)">${ms('chat')}${t('r22.reply')}</button><button class="btn sm line" onclick="r22Review('${r.id}',true)">${ms('done')}${t('r22.seen')}</button></div>`
    :`<div class="r22qb"><button class="btn sm" onclick="r22Review('${r.id}',true)">${ms('check')}${t('r22.ok')}</button><button class="btn sm line" onclick="r22Review('${r.id}',false)">${ms('undo')}${t('r22.back')}</button></div>`}</article>`}).join('')}</section>`;
 if(r22CanAssign())h=h.replace(/(<div class="r10db" onclick="event\.stopPropagation\(\)">)([\s\S]*?)(<\/div><\/article>)/g,(all,a,mid,c)=>{const m=mid.match(/drillEdit\('([^']+)'\)/);return m?a+mid+`<button class="btn sm line" onclick="r22Assign('${m[1]}')">${ms('assignment')}${t('r22.as')}</button>`+c:all});
 if(r22CanAssign()&&!canBuildDrill())h=h.replace(/(<article class="panel glass r10dcard[^"]*"[^>]*onclick="drillOpen\('([^']+)'\)"[\s\S]*?)(<\/article>)/g,(all,a,id,c)=>a.includes('r10db')?all:a+`<div class="r10db" onclick="event.stopPropagation()"><button class="btn sm line" onclick="r22Assign('${id}')">${ms('assignment')}${t('r22.as')}</button></div>`+c);
 if(!top)return h;const i=h.indexOf('</div>',h.indexOf('class="pagehead'));return i>0?h.slice(0,i+6)+top+h.slice(i+6):top+h}})(learnPage);
/* home: with onboarding on the home page, what was given and what waits for a check go into the same box */
homePage=(function(prev){return function(){let h=prev();if(space()!=='org'||S.q.trim()||!h.includes('class="waitbox"')||h.includes('r10fy'))return h;
 const add=r22HomeRows();return add?h.replace('<div class="waitrows">','<div class="waitrows">'+add):h}})(homePage);
function r22HomeRows(){const u=me();if(!u)return '';const mine=r22Mine().filter(a=>!r22Passed(u.id,a.drill)&&drillById(a.drill)).slice(0,3);const q=(D.dreview||[]).filter(r=>r.st==='wait'&&r.uid!==u.id);
 const ch=ms(S.L==='he'?'chevron_left':'chevron_right');const row=(i,b,sm,go)=>`<button class="waitrow" onclick="${go}">${ms(i)}<span><b dir="auto">${b}</b>${sm?`<small dir="auto">${sm}</small>`:''}</span>${ch}</button>`;
 return (q.length?row('rate_review',t('r22.qT'),String(q.length),"R10.dr=null;R10.db=null;go('learn')"):'')+mine.map(a=>{const d=drillById(a.drill);return row(DR_IC[d.kind]||'quiz',esc(d.title),esc(t('r22.by',{n:a.by||''})),`drillOpen('${d.id}')`)}).join('')}
/* home "For you": what was given to you comes first, and answers waiting for your check */
r10ForYou=(function(prev){return function(){let h=prev();const u=me();if(!u||!(u.units||[]).length)return h;
 const mine=r22Mine().filter(a=>!r22Passed(u.id,a.drill)&&drillById(a.drill)).slice(0,3);const q=(D.dreview||[]).filter(r=>r.st==='wait'&&r.uid!==u.id);
 if(!mine.length&&!q.length)return h;const ch=ms(S.L==='he'?'chevron_left':'chevron_right');
 const row=(i,b,sm,go)=>`<button class="waitrow" onclick="${go}">${ms(i)}<span><b dir="auto">${b}</b>${sm?`<small dir="auto">${sm}</small>`:''}</span>${ch}</button>`;
 const add=(q.length?row('rate_review',t('r22.qT'),String(q.length),"R10.dr=null;R10.db=null;go('learn')"):'')+mine.map(a=>{const d=drillById(a.drill);return row(DR_IC[d.kind]||'quiz',esc(d.title),esc(t('r22.by',{n:a.by||''})),`drillOpen('${d.id}')`)}).join('');
 if(!h)return `<section class="waitbox r10fy" aria-label="${t('r10.fy')}"><h2>${t('r10.fy')}</h2><div class="waitrows">${add}</div></section>`;
 const ids=new Set(mine.map(a=>a.drill));h=h.replace(/<button class="waitrow" onclick="drillOpen\('([^']+)'\)">[\s\S]*?<\/button>/g,(all,id)=>ids.has(id)?'':all);
 return h.replace('<div class="waitrows">','<div class="waitrows">'+add)}})(r10ForYou);
(function(){const s=document.createElement('style');s.textContent=`
.r22tm{margin-bottom:4px}.r22wait{display:flex;gap:8px;align-items:center;padding:10px 12px;border-radius:12px;background:color-mix(in srgb,var(--primary) 10%,transparent);margin-top:10px}
.r10dres.wait>.ms{color:var(--primary)}.r10ditem textarea{width:100%;min-height:120px}
.r22q{margin:14px 0}.r22q h4{display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin:0 0 10px}.r22q h4 small{flex-basis:100%;font-weight:400;color:var(--muted)}
.r22qi{border-top:1px solid var(--line);padding:12px 0}.r22qi:first-of-type{border-top:0}.r22qh{display:flex;gap:8px;align-items:center;flex-wrap:wrap}
.r22ans{margin:6px 0 10px;padding:10px 12px;border-inline-start:3px solid var(--primary);background:var(--surface2,rgba(127,127,127,.08));border-radius:8px;white-space:pre-wrap;overflow-wrap:anywhere}
.r22qb{display:flex;gap:8px;flex-wrap:wrap}.r22mine{margin:14px 0}.r22pick{margin:10px 0}.r22pick select{width:100%}.r22h{margin:14px 0 6px;font-size:14px}
.r22as .line{display:flex;gap:8px;align-items:center;padding:6px 0;border-top:1px solid var(--line)}.r22as .line span{flex:1;min-width:0}`;document.head.appendChild(s)})();
Object.assign(I18N.he,{'r22.dl.ok':'הקובץ {x} נשמר בתיקיית ההורדות בטלפון.','r22.dl.fail':'הקובץ לא נשמר. אפשר לנסות שוב, או להוריד אותו מהאתר בדפדפן.'});
Object.assign(I18N.en,{'r22.dl.ok':'{x} was saved to the phone\'s Downloads folder.','r22.dl.fail':'The file was not saved. Try again, or download it from the site in a browser.'});

/* ====== By meaning, with the model on the server
   search by meaning next to the search by words, "maybe it was already written" while writing (with the category that
   fits), the posts that may answer a new question, related posts under a post, and the searches that found nothing
   grouped by need. All of it shows only when the server has the model (GET /api/sem/status). ====== */
Object.assign(I18N.he,{'sem.byMeaning':'לפי המשמעות','sem.byMeaningH':'פרסומים שלא כוללים את המילים שחיפשת, אבל עוסקים באותו דבר.',
 'sem.dup':'אולי כבר כתבו את זה','sem.dupH':'פרסומים קרובים למה שאתה כותב. אם אחד מהם עונה על זה, אפשר להוסיף לו תגובה במקום פרסום חדש.',
 'sem.ans':'אולי אחד מאלה עונה על השאלה','sem.dupG':'אולי כבר יש מדריך כזה','sem.dupGH':'מדריכים ופרסומים קרובים למה שנכתב כאן. אם אחד מהם כבר מסביר את זה, אפשר להוסיף לו תגובה במקום מדריך חדש.','sem.dupI':'אולי התקלה הזו כבר טופלה','sem.dupIH':'תקלות ומדריכים קרובים למה שתואר כאן. אם אחד מהם פותר אותה, אפשר להוסיף לו תגובה במקום פרסום חדש.','sem.dupF':'אולי הקובץ כבר עלה','sem.dupFH':'פרסומים קרובים לשם ולתיאור. אם הקובץ כבר נמצא באחד מהם, אין צורך להעלות אותו שוב.','sem.ansH':'פרסומים שעוסקים במה ששאלת. אם אחד מהם פותר את זה, לא צריך לחכות לתשובה.',
 'sem.cat':'הקטגוריה שנראית מתאימה: {x}','sem.catUse':'לבחור אותה','sem.rel':'פרסומים קשורים','sem.groups':'לפי נושא',
 'sem.groupsH':'חיפושים שאומרים את אותו דבר במילים אחרות מקובצים יחד, כדי שיהיה ברור מה חסר הכי הרבה.','sem.also':'גם: {x}','sem.near':'הכי קרוב שיש: {x}'});
Object.assign(I18N.en,{'sem.byMeaning':'By meaning','sem.byMeaningH':'Posts without the words you searched for, about the same thing.',
 'sem.dup':'Maybe it was already written','sem.dupH':'Posts close to what you are writing. If one of them covers it, add a comment there instead of a new post.',
 'sem.ans':'Maybe one of these answers it','sem.dupG':'Maybe there is already a guide like this','sem.dupGH':'Guides and posts close to what is written here. If one of them already explains it, add a comment there instead of a new guide.','sem.dupI':'Maybe this issue was already handled','sem.dupIH':'Issues and guides close to what is described here. If one of them solves it, add a comment there instead of a new post.','sem.dupF':'Maybe the file is already here','sem.dupFH':'Posts close to the name and the description. If the file is already in one of them, there is no need to upload it again.','sem.ansH':'Posts about what you asked. If one of them solves it, there is no need to wait for an answer.',
 'sem.cat':'The category that seems to fit: {x}','sem.catUse':'Choose it','sem.rel':'Related posts','sem.groups':'By topic',
 'sem.groupsH':'Searches that say the same thing in other words are grouped, so it is clear what is missing most.','sem.also':'Also: {x}','sem.near':'The closest there is: {x}'});
const SEM={on:false,asked:false,q:{},rel:{},sim:null,simKey:'',gaps:null,timer:0};
/* a post opened from a search teaches the search (POST /api/sem/picked): the next person who types the same words finds it */
openPost=(function(prev){return function(id){const q=(S.q||'').trim();
 if(q.length>=2&&me()&&!S.post&&S.site==='home'){try{fetch('/api/sem/picked',{method:'POST',credentials:'same-origin',headers:{'content-type':'application/json','x-kohai':'1'},body:JSON.stringify({q,pid:id})})}catch(e){}}
 return prev(id)}})(openPost);
async function semGet(u){try{const r=await fetch(u,{credentials:'same-origin',headers:{'x-kohai':'1'}});return r.ok?await r.json():null}catch(e){return null}}
async function semAsk(){if(SEM.asked||!me()||me().mustChange||document.getElementById('p1'))return;/* not on the new-password page: the server answers 403 there */SEM.asked=true;const j=await semGet('/api/sem/status');SEM.on=!!(j&&j.on);if(SEM.on)render()}
function semRow(id,score){const p=postById(id);if(!p)return '';return `<button class="waitrow" onclick="openPost('${p.id}')">${ms(TYPES[p.type]||'article')}<span><b dir="auto">${esc(p.title)}</b><small>${t('type.'+p.type)}</small></span>${ms(S.L==='he'?'chevron_left':'chevron_right')}</button>`}
function semInject(){if(!SEM.on||!me())return;const main=document.querySelector('main');if(!main)return;
 /* 1. search: by meaning, next to the words */
 const q=(S.q||'').trim();
 if(q.length>=2&&!S.post&&S.site==='home'&&!main.querySelector('.semres')){
  if(SEM.q[q]===undefined){clearTimeout(SEM.timer);SEM.timer=setTimeout(async()=>{if(SEM.q[q]!==undefined)return;SEM.q[q]=null;const j=await semGet('/api/sem/search?q='+encodeURIComponent(q));SEM.q[q]=(j&&j.res)||[];if((S.q||'').trim()===q)render()},350)}
  else if(SEM.q[q]&&SEM.q[q].length){let shown=new Set();try{shown=new Set((typeof filtered==='function'?filtered():[]).map(p=>p.id))}catch(e){}
   const rows=SEM.q[q].filter(([id])=>!shown.has(id)&&postById(id)).map(([id,s])=>semRow(id,s)).join('');
   if(rows){const sec=document.createElement('section');sec.className='waitbox semres';sec.innerHTML=`<h2>${ms('auto_awesome')}${t('sem.byMeaning')}</h2><p class="small muted">${t('sem.byMeaningH')}</p><div class="waitrows">${rows}</div>`;
    const after=main.querySelector('.feed,.panel.empty');if(after)after.insertAdjacentElement(after.classList.contains('empty')?'afterend':'beforebegin',sec);else main.appendChild(sec)}}}
 /* 2. under a post: the posts closest to it */
 if(S.post&&!main.querySelector('.semrel')){const id=S.post;
  if(SEM.rel[id]===undefined){SEM.rel[id]=null;semGet('/api/sem/related/'+encodeURIComponent(id)).then(j=>{SEM.rel[id]=(j&&j.res)||[];if(S.post===id)render()})}
  else if(SEM.rel[id]&&SEM.rel[id].length){const rows=SEM.rel[id].map(([x,s])=>semRow(x,s)).join('');const col=main.querySelector('.pmain');
   if(rows&&col){const sec=document.createElement('section');sec.className='waitbox semrel';sec.innerHTML=`<h2>${ms('hub')}${t('sem.rel')}</h2><div class="waitrows">${rows}</div>`;col.appendChild(sec)}}}
 /* 3 and 4. while writing: what may already say it, the posts that may answer a question, and the category */
 const tIn=$('npT');if(tIn&&!$('semSim')){const box=document.createElement('div');box.id='semSim';tIn.insertAdjacentElement('afterend',box);semSimDraw()}
 /* 5. the searches that found nothing, grouped by need */
 const gh=[...main.querySelectorAll('.panel>h4')].find(x=>x.textContent.indexOf(t('ov.gapsT'))>=0);
 if(gh&&!main.querySelector('.semgaps')){if(SEM.gaps===null){SEM.gaps=[];semGet('/api/sem/gaps').then(j=>{SEM.gaps=(j&&j.groups)||[];render()})}
  else if(SEM.gaps.length){const panel=gh.parentElement;const rows=SEM.gaps.slice(0,10).map(g=>{const near=g.near&&postById(g.near[0]);const other=g.all.filter(x=>x!==g.q);
   return `<div class="line semg"><span style="flex:1"><b dir="auto">${esc(g.q)}</b>${other.length?`<small dir="auto">${esc(t('sem.also',{x:other.slice(0,4).join(' · ')}))}</small>`:''}${near?`<small><a href="#" onclick="openPost('${near.id}');return false" dir="auto">${esc(t('sem.near',{x:near.title}))}</a></small>`:''}</span><em class="num">${g.n}</em></div>`}).join('');
   panel.querySelectorAll(':scope>.line').forEach(e=>e.remove());const d=document.createElement('div');d.className='semgaps';d.innerHTML=`<p class="small muted">${ms('auto_awesome')} ${t('sem.groupsH')}</p>${rows}`;gh.insertAdjacentElement('afterend',d)}}}
function semSimDraw(){const box=$('semSim');if(!box)return;const s=SEM.sim;if(!s||(!s.res.length&&!(s.cat&&!NP.cat))){box.innerHTML='';return}
 const q=NP.type==='question';const c=s.cat&&!NP.cat?catById(s.cat):null;
 /* each kind says it in its own words */
 const kk=q?'sem.ans':({guide:'sem.dupG',issue:'sem.dupI',file:'sem.dupF'})[NP.type]||'sem.dup';
 box.innerHTML=`${s.res.length?`<div class="waitbox semsim"><h2>${ms(q?'live_help':'content_copy')}${t(kk)}</h2><p class="small muted">${t(kk+'H')}</p><div class="waitrows">${s.res.map(([id,sc])=>semRow(id,sc)).join('')}</div></div>`:''}
  ${c?`<div class="semcat">${ms(c.icon)}<span>${esc(t('sem.cat',{x:nm(c.name)}))}</span><button type="button" class="btn sm line" onclick="NP.cat='${c.id}';render()">${t('sem.catUse')}</button></div>`:''}`}
document.addEventListener('input',e=>{if(!SEM.on||!e.target||(e.target.id!=='npT'&&e.target.id!=='npB'))return;clearTimeout(SEM.st);
 /* the title cleared or too short: the suggestions go at once, and start again with the next words */
 if((($('npT')||{}).value||'').trim().length<4){SEM.sim=null;SEM.simKey='';semSimDraw();return}
 SEM.st=setTimeout(async()=>{const title=($('npT')||{}).value||'',body=($('npB')||{}).value||'';const key=title.trim()+'|'+body.trim().slice(0,400);if(key===SEM.simKey||title.trim().length<4)return;SEM.simKey=key;
  let j=null;try{const r=await SRV.api('/api/sem/similar',{method:'POST',body:JSON.stringify({title,body,id:NP.id||''})});j=await r.json()}catch(x){}
  if(SEM.simKey!==key)return;  /* an answer for words that are no longer there */
  SEM.sim=j&&j.ok?{res:j.res||[],cat:j.cat}:null;semSimDraw()},700)});
(function(){const prev=render;render=function(){prev();try{if(!SEM.asked)semAsk();semInject()}catch(e){}}})();
(function(){const s=document.createElement('style');s.textContent=`.semres,.semrel,.semsim{margin:14px 0}.semres h2,.semrel h2,.semsim h2{display:flex;gap:8px;align-items:center}
.semcat{display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin:8px 0;padding:8px 12px;border-radius:12px;background:var(--soft,rgba(127,127,127,.08))}.semcat span{flex:1;min-width:0}
.semg small{display:block;color:var(--muted);margin-top:2px}`;document.head.appendChild(s)})();

/* ====== A person's activity as a picture. From the person's card in People and from their profile. ====== */
Object.assign(I18N.he,{'act.t':'כל הפעילות','act.open':'כל הפעילות','act.posts':'פרסומים','act.comments':'תגובות','act.reads':'קריאות','act.drills':'תרגולים שעבר',
 'act.onb':'חפיפה','act.days':'ימים פעילים','act.grid':'חצי השנה האחרונה','act.gridH':'כל ריבוע הוא יום. ריבוע כהה יותר אומר שהיו באותו יום יותר פעולות.','act.less':'פחות','act.more':'יותר',
 'act.kinds':'מה עשה','act.mine':'מה כתב','act.practice':'תרגול','act.latest':'לאחרונה','act.none':'אין עדיין פעילות בחצי השנה האחרונה.',
 'act.k.ev.read':'קריאת פרסומים','act.k.ev.post':'פרסומים','act.k.ev.edit':'עריכות','act.k.ev.comment':'תגובות','act.k.ev.accept':'תשובות שאושרו','act.k.ev.drillTry':'ניסיונות תרגול',
 'act.k.ev.fixed':'תקלות שנסגרו','act.k.ev.approve':'משימות שאישר','act.k.ev.sticker':'מדבקות','act.k.other':'אחר','act.passed':'עבר','act.self':'בדיקה עצמית','act.best':'הכי טוב: {x}','act.notYet':'עוד לא ניסה'});
Object.assign(I18N.en,{'act.t':'All activity','act.open':'All activity','act.posts':'Posts','act.comments':'Comments','act.reads':'Reads','act.drills':'Practice passed',
 'act.onb':'Onboarding','act.days':'Active days','act.grid':'The last half year','act.gridH':'Each square is a day. The darker, the more was done.','act.less':'Less','act.more':'More',
 'act.kinds':'What they did','act.mine':'What they wrote','act.practice':'Practice','act.latest':'Lately','act.none':'No activity in the last half year yet.',
 'act.k.ev.read':'Reading posts','act.k.ev.post':'Posts','act.k.ev.edit':'Edits','act.k.ev.comment':'Comments','act.k.ev.accept':'Accepted answers','act.k.ev.drillTry':'Practice tries',
 'act.k.ev.fixed':'Issues closed','act.k.ev.approve':'Tasks approved','act.k.ev.sticker':'Stickers','act.k.other':'Other','act.passed':'Passed','act.self':'Self-checked','act.best':'Best: {x}','act.notYet':'Not tried yet'});
async function personActivity(uid){const u=userById(uid);if(!u)return;let j=null;
 openModal(`${ms('monitoring')} ${t('act.t')}`,()=>`<p class="muted">…</p>`,null);
 try{const r=await fetch('/api/person/'+encodeURIComponent(uid)+'/activity',{credentials:'same-origin'});j=r.ok?await r.json():null}catch(e){}
 if(!M)return;M.bodyFn=()=>actBody(u,j||{days:{},kinds:{},latest:[]});renderModal();const box=document.querySelector('#modal .mbox,#modal>div');if(box)box.classList.add('actwide');const g=document.querySelector('.actgrid');if(g)g.scrollLeft=g.scrollWidth}
function actBody(u,j){const posts=(D.extra||[]).filter(p=>(p.byId===u.id||p.by===u.display)&&!p.del);
 let comments=0;Object.values(D.comments||{}).forEach(a=>(a||[]).forEach(c=>{if(c&&c[0]===u.display)comments++}));
 const res=(D.drillres||{})[u.id]||{};const passed=Object.values(res).filter(r=>r&&r.pass).length;const tried=Object.keys(res).length;
 const pp=typeof pathProgress==='function'?pathProgress(u.id):null;const days=j.days||{};const active=Object.keys(days).length;
 const tile=(i,n,l)=>`<div class="acttile">${ms(i)}<b class="num">${n}</b><span>${l}</span></div>`;
 /* the grid of days: 26 weeks, a column a week, like the contribution grid people know */
 const today=new Date();today.setHours(0,0,0,0);const start=new Date(today);start.setDate(start.getDate()-7*26+1-((today.getDay()+1)%7));
 const vals=Object.values(days);const mx=Math.max(1,...vals);const lvl=n=>!n?0:n<=mx*.25?1:n<=mx*.5?2:n<=mx*.75?3:4;
 let cols='';for(let w=0;w<27;w++){let c='';for(let d=0;d<7;d++){const x=new Date(start);x.setDate(start.getDate()+w*7+d);if(x>today){c+='<i class="e"></i>';continue}
   const k=x.getFullYear()+'-'+String(x.getMonth()+1).padStart(2,'0')+'-'+String(x.getDate()).padStart(2,'0');const n=days[k]||0;c+=`<i class="l${lvl(n)}" title="${x.getDate()}.${x.getMonth()+1} · ${n}"></i>`}cols+=`<span>${c}</span>`}
 const kinds=Object.entries(j.kinds||{}).sort((a,b)=>b[1]-a[1]);const top=kinds.slice(0,6);const kmax=Math.max(1,...top.map(x=>x[1]));
 const kl=k=>I18N.en['act.k.'+k]?t('act.k.'+k):(t(k,{x:'',n:'',user:'',p:'',f:''}).replace(/[:"“”]/g,'').trim()||t('act.k.other'));
 const drills=Object.entries(res).map(([did,r])=>[drillById(did),r]).filter(x=>x[0]).sort((a,b)=>(b[1].at||0)-(a[1].at||0)).slice(0,8);
 return `<div class="act">
  <div class="acthead">${avaOf(u.display,48)}<div><b dir="auto">${esc(u.display)}</b><small dir="auto">${esc([typeof jobName==='function'?jobName(u.job):'',...(u.units||[]).map(x=>nm((unitById(x)||{}).name||{}))].filter(Boolean).join(' · '))}</small></div></div>
  <div class="acttiles">${tile('edit_note',posts.length,t('act.posts'))}${tile('chat',comments,t('act.comments'))}${tile('visibility',(j.kinds||{})['ev.read']||0,t('act.reads'))}${tile('quiz',tried?passed+'/'+tried:'0',t('act.drills'))}${pp?tile('school',Math.round(pp.done/Math.max(pp.total,1)*100)+'%',t('act.onb')):''}${tile('calendar_month',active,t('act.days'))}</div>
  <h4>${t('act.grid')}</h4><p class="small muted">${t('act.gridH')}</p><div class="actgrid" dir="ltr">${cols}</div>
  <div class="actkey small muted" dir="ltr"><span>${t('act.less')}</span><i class="l0"></i><i class="l1"></i><i class="l2"></i><i class="l3"></i><i class="l4"></i><span>${t('act.more')}</span></div>
  ${top.length?`<h4>${t('act.kinds')}</h4><div class="actbars">${top.map(([k,n])=>`<div><span>${esc(kl(k))}</span><b><i style="width:${n/kmax*100}%"></i></b><em class="num">${n}</em></div>`).join('')}</div>`:`<p class="small muted">${t('act.none')}</p>`}
  <div class="actcols"><section><h4>${t('act.mine')}</h4>${posts.slice(0,8).map(p=>`<div class="line" style="cursor:pointer" onclick="closeModal();openPost('${p.id}')">${ms(TYPES[p.type]||'article')}<span dir="auto">${esc(p.title)}</span></div>`).join('')||`<p class="small muted">${t('common.none')}</p>`}</section>
   <section><h4>${t('act.practice')}</h4>${drills.map(([d,r])=>`<div class="line">${ms(r.pass?(r.self?'rule':'check_circle'):'replay')}<span dir="auto">${esc(d.title)}</span><em class="num">${r.pass?t(r.self?'act.self':'act.passed'):esc(t('act.best',{x:r.best||r.last||''}))}</em></div>`).join('')||`<p class="small muted">${t('act.notYet')}</p>`}</section></div>
  ${(j.latest||[]).length?`<h4>${t('act.latest')}</h4><div class="actlatest">${j.latest.slice(0,15).map(e=>`<div class="line"><span dir="auto" style="flex:1">${esc(t(e.key,e.vars||{}))}</span><small class="muted num">${fmt(e.ts)}</small></div>`).join('')}</div>`:''}
 </div>`}
function actCan(uid){const u=userById(uid);if(!u||!me())return false;return uid===S.me||can('admin')||canSeeUser(u)||(D.mentor||{})[uid]===S.me}
userModal=(function(prev){return function(id){prev(id);if(!id||!M||!actCan(id))return;const bf=M.bodyFn;M.bodyFn=()=>`<button type="button" class="btn sm tonal actbtn" onclick="personActivity('${id}')">${ms('monitoring')}${t('act.open')}</button>`+bf();renderModal()}})(userModal);
profileModal=(function(prev){return function(name,anon,isPub){prev(name,anon,isPub);const u=!isPub&&!anon&&typeof userByName==='function'?userByName(name):null;if(!u||!M||!actCan(u.id))return;
 const bf=M.bodyFn;M.bodyFn=()=>bf()+`<button type="button" class="btn sm tonal actbtn" style="margin-top:14px" onclick="personActivity('${u.id}')">${ms('monitoring')}${t('act.open')}</button>`;renderModal()}})(profileModal);
(function(){const s=document.createElement('style');s.textContent=`
.actwide{max-width:min(860px,96vw)!important;width:min(860px,96vw)!important}.act h4{margin:16px 0 6px}
.acthead{display:flex;gap:12px;align-items:center}.acthead b{font-size:17px;display:block}.acthead small{color:var(--muted)}
.acttiles{display:grid;grid-template-columns:repeat(auto-fit,minmax(118px,1fr));gap:8px;margin-top:14px}
.acttile{display:flex;flex-direction:column;gap:2px;padding:12px;border-radius:14px;background:var(--soft,rgba(127,127,127,.08));border:1px solid var(--line)}
.acttile .ms{color:var(--primary)}.acttile b{font-size:22px;line-height:1.1}.acttile span{font-size:12.5px;color:var(--muted)}
.actgrid{display:flex;gap:3px;overflow-x:auto;padding-bottom:4px}.actgrid span{display:flex;flex-direction:column;gap:3px}
.actgrid i,.actkey i{display:block;width:12px;height:12px;border-radius:3px;background:color-mix(in srgb,var(--line) 70%,transparent)}
.actgrid i.e{background:transparent}.actgrid i.l1,.actkey i.l1{background:color-mix(in srgb,var(--primary) 30%,transparent)}.actgrid i.l2,.actkey i.l2{background:color-mix(in srgb,var(--primary) 55%,transparent)}
.actgrid i.l3,.actkey i.l3{background:color-mix(in srgb,var(--primary) 78%,transparent)}.actgrid i.l4,.actkey i.l4{background:var(--primary)}
.actkey{display:flex;gap:4px;align-items:center;justify-content:flex-end;margin-top:6px}
.actbars>div{display:grid;grid-template-columns:minmax(90px,160px) 1fr 44px;gap:8px;align-items:center;margin:4px 0}.actbars b{height:10px;border-radius:99px;background:color-mix(in srgb,var(--line) 60%,transparent);overflow:hidden}
.actbars b i{display:block;height:100%;background:var(--primary);border-radius:99px}.actbars em{text-align:end;font-style:normal}
.actcols{display:grid;grid-template-columns:1fr 1fr;gap:16px}@media (max-width:700px){.actcols{grid-template-columns:1fr}}.actbtn{margin-bottom:10px}`;document.head.appendChild(s)})();

/* Outside onboarding a written
   answer that a person checks passes at once, with the sample answer to compare; whoever gave the set (or the mentor)
   gets it to read and may write back, as on a post. */
Object.assign(I18N.he,{'nts.reviewSoft':'{n} ענה ב-"{x}". אפשר להגיב על התשובה','nts.reviewReply':'{n} הגיב על התשובה שלך ב-"{x}"',
 'r22.softT':'עבר. אפשר להגיב','r22.seen':'קראתי','r22.reply':'תגובה','r22.replyL':'מה לכתוב','r22.replied':'התגובה נשלחה','r22.seenDone':'סומן שקראת',
 'r22.replyBy':'{n} הגיב על התשובה שלך','r22.selfH':'נשמר. אפשר להשוות לתשובה לדוגמה:','r22.selfNone':'נשמר. מי ששלח את התרגול יכול להגיב על התשובה.'});
Object.assign(I18N.en,{'nts.reviewSoft':'{n} answered in “{x}”. You can respond to the answer','nts.reviewReply':'{n} responded to your answer in “{x}”',
 'r22.softT':'Passed. You can respond','r22.seen':'Read it','r22.reply':'Respond','r22.replyL':'What to write','r22.replied':'Your response was sent','r22.seenDone':'Marked as read',
 'r22.replyBy':'{n} responded to your answer','r22.selfH':'Saved. Compare with the sample answer:','r22.selfNone':'Saved. Whoever gave you the set can respond to the answer.'});
Object.assign(NOTE_ICON,{reviewSoft:'rate_review',reviewReply:'chat'});
markRead=(function(prev){return function(all,id){prev(all,id);if(all||!id)return;const n=(D.notes||[]).find(x=>x.id===id);if(!n)return;
 if(['reviewSoft','reviewReply'].includes(n.k))setTimeout(()=>{if(M)closeModal();R10.dr=null;R10.db=null;go('learn')},0)}})(markRead);
drillSubmit=(function(prev){return function(){let self=[];return r22WithApi(prev,{res:(u,r)=>{if(/\/check$/.test(u))r.clone().json().then(j=>{self=j.self||[]}).catch(()=>{})}}).then(()=>new Promise(r=>setTimeout(r,0))).then(()=>{if(R10.dr&&R10.dr.res){R10.dr.res.self=self;render()}})}})(drillSubmit);
drillItem=(function(prev){return function(it){let h=prev(it);const st=R10.dr;const res=st&&st.res;if(!res||!(res.self||[]).includes(it.id))return h;
 const k=res.key&&res.key[it.id];const smp=k&&!Array.isArray(k)?(k.s||[])[0]:'';
 return h.replace(/<div class="okbox">[\s\S]*?<\/div>(?=<\/div>$)/,`<div class="okbox">${ms('check_circle',1)}<span>${smp?t('r22.selfH'):t('r22.selfNone')}</span></div>${smp?`<blockquote class="r22ans" dir="auto">${esc(smp)}</blockquote>`:''}`)}})(drillItem);
Object.assign(I18N.he,{'r22.g.org':'הארגון והתוכן','r22.g.priv':'רשת ציבורית ופרטיות','r22.g.sec':'כניסה ואבטחה','r22.g.srv':'מייל, אתר ועדכונים','r22.g.bk':'גיבוי ושחזור'});
Object.assign(I18N.en,{'r22.g.org':'The organization and content','r22.g.priv':'Public network and privacy','r22.g.sec':'Sign-in and security','r22.g.srv':'Mail, site and updates','r22.g.bk':'Backup and restore'});
/* the menu on a phone: only what the bottom bar does not have, no button twice */
openDrawer=(function(prev){return function(){prev();if(!M||!M.bodyFn)return;const b=document.querySelector('.bnav');if(!b||getComputedStyle(b).display==='none')return;
 const f=M.bodyFn;M.bodyFn=()=>f().replace(/<button class="navb[^"]*"[^>]*go\('(home|path|saved|me)'\)[^>]*>[\s\S]*?<\/button>/g,'');renderModal()}})(openDrawer);
/* the app button in the top bar:
   one window with both, opening this screen in the app, and downloading the app when
   the administrator put its file on the server (sudo kohai app FILE.apk). /app stays for the link in the welcome email. */
Object.assign(I18N.he,{'ap.t':'האפליקציה','ap.open':'פתיחת המסך הזה באפליקציה','ap.openH':'אם האפליקציה מותקנת, היא נפתחת מחוברת לשרת הזה, באותו מסך.',
 'ap.dl':'הורדת האפליקציה (Android)','ap.dlH':'אם היא עוד לא מותקנת: מורידים את הקובץ, פותחים אותו ומאשרים התקנה. בהתקנה הראשונה הטלפון מבקש לאשר התקנה מהדפדפן.',
 'ap.none':'קובץ האפליקציה עוד לא נמצא בשרת.','ap.noneAdmin':'כדי שאפשר יהיה להוריד אותה מכאן, מעתיקים את קובץ ה-APK לשרת ומריצים:'});
Object.assign(I18N.en,{'ap.t':'The app','ap.open':'Open this screen in the app','ap.openH':'If the app is installed, it opens connected to this server, on the same screen.',
 'ap.dl':'Download the app (Android)','ap.dlH':'If it is not installed yet: download the file, open it and allow the install. The first time, the phone asks to allow installs from the browser.',
 'ap.none':'The app file is not on the server yet.','ap.noneAdmin':'To offer the download here, copy the APK file to the server and run:'});
async function apWindow(href){let j=null;try{const r=await fetch('/api/app/file',{credentials:'same-origin'});j=r.ok?await r.json():null}catch(e){}
 const apk=!!(j&&j.apk);
 openModal(`${ms('install_mobile')} ${t('ap.t')}`,()=>`<a class="btn" style="width:100%;justify-content:center" href="${esc(href)}" onclick="appOpenTry(this.href)">${ms('open_in_new')}${t('ap.open')}</a>
  <p class="small muted" style="margin:6px 0 14px">${t('ap.openH')}</p><div id="aoErr" class="warnbox" hidden></div>
  ${apk?`<a class="btn line" style="width:100%;justify-content:center" href="/kohai.apk" download>${ms('download')}${t('ap.dl')}</a><p class="small muted" style="margin:6px 0 0">${t('ap.dlH')}</p>`
   :`<p class="small muted">${t('ap.none')}</p>${can('admin')?`<p class="small">${t('ap.noneAdmin')}</p><code dir="ltr" style="display:block;padding:8px;border-radius:8px;background:var(--soft,rgba(127,127,127,.1))">sudo kohai app ~/kohai-app.apk</code>`:''}`}`,null)}
(function(){const prev=render;render=function(){prev();document.querySelectorAll('.topbar .aotop').forEach(a=>{if(a.dataset.ap)return;a.dataset.ap='1';a.title=t('ap.t');a.setAttribute('aria-label',t('ap.t'));
 a.onclick=e=>{e.preventDefault();apWindow(a.href)}})}})();
/* a QR to sign in to the app quickly, made when an account is created (off by default and
   turned on only in the organization settings, under sign-in and security, since the code holds the server, the user
   name and the first password. That password must be changed at the first sign-in, so the code works once. */
Object.assign(I18N.he,{'lq.set':'קוד QR לכניסה באפליקציה','lq.setH':'כשיוצרים חשבון, מוצג גם קוד שהאפליקציה סורקת ומתחברת איתו: השרת, שם המשתמש והסיסמה הזמנית. כל מי שרואה את הקוד יכול להיכנס בשמו עד שהסיסמה מוחלפת, לכן מראים אותו רק לאדם עצמו.',
 'lq.t':'או לסרוק באפליקציה','lq.h':'במסך הכניסה של האפליקציה לוחצים "סריקת קוד" ומכוונים לכאן. האפליקציה מתחברת לשרת, נכנסת, ומבקשת לבחור סיסמה חדשה.'});
Object.assign(I18N.en,{'lq.set':'A QR code to sign in to the app','lq.setH':'When an account is made, a code the app scans to sign in is shown too: the server, the user name and the temporary password. Anyone who sees it can sign in as that person until the password is changed, so show it only to them.',
 'lq.t':'Or scan it in the app','lq.h':'On the app\'s sign-in screen tap "Scan a code" and point it here. The app connects, signs in, and asks for a new password.'});
showTemp=(function(prev){return function(u,pw){prev(u,pw);if(!M||!(D.org&&D.org.loginQr)||typeof r15Qr!=='function'||typeof r15Setup!=='function')return;
 const link=r15Setup()+'&u='+encodeURIComponent(u.username||'')+'&p='+encodeURIComponent(pw);const svg=r15Qr(link);if(!svg)return;
 const bf=M.bodyFn;M.bodyFn=()=>bf()+`<div class="lqbox"><h4>${ms('qr_code_2')}${t('lq.t')}</h4><div class="lqqr">${svg}</div><p class="small muted">${t('lq.h')}</p></div>`;renderModal()}})(showTemp);
(function(){const prev=render;render=function(){prev();try{if(!me()||!can('admin')||$('lqSet'))return;
 const h=[...document.querySelectorAll('section.setsec>h4')].find(x=>x.textContent.indexOf(t('sx.secT'))>=0);if(!h)return;
 const d=document.createElement('div');d.id='lqSet';d.innerHTML=sw(!!(D.org&&D.org.loginQr),"setOrg('loginQr',this.checked?1:0)",t('lq.set'),t('lq.setH'));h.parentElement.appendChild(d)}catch(e){}}})();
Object.assign(I18N.he,{'set.k.loginQr':'קוד QR לכניסה באפליקציה'});Object.assign(I18N.en,{'set.k.loginQr':'A QR code to sign in to the app'});
(function(){const s=document.createElement('style');s.textContent=`.lqbox{margin-top:16px;padding-top:12px;border-top:1px solid var(--line)}.lqbox h4{display:flex;gap:6px;align-items:center;margin:0 0 8px}.lqqr{width:200px;max-width:70%;margin:0 auto;background:#fff;padding:6px;border-radius:10px}.lqqr svg{width:100%;height:auto;display:block}`;document.head.appendChild(s)})();
/* the profile header on a phone: name, account, job and organization had a narrow column between the picture and
   "sign out". On a phone: the picture, then the details across the full width, and
   sign out as its own row under them. */
(function(){const s=document.createElement('style');s.textContent=`@media (max-width:600px){
.profile-head .who{display:grid!important;grid-template-columns:auto 1fr;gap:10px 14px;align-items:end}
.profile-head .who>.avawrap{grid-row:1}
.profile-head .who>div:not(.avawrap){grid-column:1/-1;min-width:0}
.profile-head .who>div:not(.avawrap) h1,.profile-head .who>div:not(.avawrap) h2,.profile-head .who>div:not(.avawrap) b{white-space:normal;word-break:normal}
.profile-head .who>button.btn{grid-column:1/-1;justify-self:start;width:auto}
.profile-head .who small,.profile-head .who .muted{display:block}.profile-head .who [data-r10]>span:not(.r10badge),.profile-head .who [data-r10]>code{display:block;width:max-content;max-width:100%;margin-top:6px}}`;document.head.appendChild(s)})();
/* "Connect the app on this phone" in Settings (the button that opens the app now signs it in
   too, with a one-time token (2 minutes, one use, no password in the link). The server address and the certificate
   fingerprint are technical: shown to system admins only. */
Object.assign(I18N.he,{'srv.handoffOld':'הקישור כבר שומש או שפג תוקפו. לוחצים שוב על "פתיחה באפליקציה" באתר.'});
Object.assign(I18N.en,{'srv.handoffOld':'The link was already used or has expired. Tap "Open in the app" on the site again.'});
async function r22Handoff(){let j={};try{const r=await SRV.api('/api/app/handoff',{method:'POST',body:'{}'});j=await r.json()}catch(e){}
 location.href=r15Setup()+(j&&j.t?'&t='+encodeURIComponent(j.t):'')}
appSection=(function(prev){return function(){let h=prev();
 if(R15_PHONE)h=h.replace(/<a class="btn" href="kohai:\/\/setup[^"]*">/,'<a class="btn" href="#" onclick="event.preventDefault();r22Handoff()">');
 if(!can('admin'))h=h.replace(/<div class="r15kv">[\s\S]*?<\/div>/g,'').replace(/<p class="small muted">[^<]*<\/p>(?=<\/div><\/div><\/section>)/,'');
 return h}})(appSection);
/* the certificate link left Settings (it showed with the organization's own certificate too,
   where there is no local root to download; the steps open from System settings, Certificate and proxy, next to the file */
/* the sign-in page: installing the server's certificate is a technical step for the administrator, not for everyone
   signing in (it stays in Settings for system admins */
(function(){const s=document.createElement('style');s.textContent='.r15crt{display:none!important}';document.head.appendChild(s)})();
/* content packs. A pack is a set of guides, practice sets and an onboarding path kept on the server (web/packs). Loading
   it copies them into the organization: from then on they are ordinary guides that anyone allowed can edit, and the
   path goes to the job, unit or whole organization picked. Removing takes out what the pack added. */
Object.assign(I18N.he,{'pk.t':'חבילות תוכן','side.packs':'חבילות תוכן','pk.open':'לחבילות התוכן','r22.loading':'טוען...','pk.h':'מדריכים, תרגולים וחפיפה מוכנים לפי תפקיד. אחרי הטעינה הם מדריכים רגילים בארגון ואפשר לערוך אותם.',
 'pk.none':'אין חבילות בשרת.','pk.n':'{a} מדריכים · {b} תרגולים · {c} שלבים בחפיפה','pk.view':'תצוגה','pk.load':'טעינה','pk.rm':'הסרה',
 'pk.loaded':'נטענה ב-{d} ל{x}','pk.guides':'מדריכים','pk.drills':'תרגולים','pk.path':'חפיפה','pk.day':'יום ראשון','pk.week':'שבוע ראשון','pk.month':'חודש ראשון',
 'pk.to':'לאן החפיפה נכנסת','pk.org':'כל הארגון','pk.unit':'יחידה','pk.job':'תפקיד','pk.toH':'המדריכים והתרגולים נכנסים לכל הארגון. החפיפה נכנסת רק למי שבוחרים כאן.',
 'pk.done':'החבילה נטענה: {a} מדריכים, {b} תרגולים, {c} שלבים','pk.rmQ':'להסיר את מה שהחבילה הוסיפה?','pk.rmH':'יוסרו המדריכים, התרגולים ושלבי החפיפה שנכנסו מהחבילה, כולל שינויים שנעשו בהם אחרי הטעינה. קטגוריות שנוצרו נשארות.',
 'pk.rmDone':'החבילה הוסרה','pk.qs':'{n} שאלות','pk:perm':'אין לך הרשאה לטעון חבילות','pack:perm':'אין לך הרשאה לטעון חבילות','pack:gone':'החבילה לא נמצאה בשרת','pack:loaded':'החבילה כבר טעונה. מסירים אותה קודם כדי לטעון שוב.',
 'pack:target':'לא נבחר לאן לטעון','pack:drill':'תרגול בחבילה לא תקין','pack:notLoaded':'החבילה לא טעונה','ev.packLoad':'טען את חבילת התוכן {x}','ev.packRemove':'הסיר את חבילת התוכן {x}'});
Object.assign(I18N.en,{'pk.t':'Content packs','side.packs':'Content packs','pk.open':'Go to content packs','r22.loading':'Loading...','pk.h':'Ready guides, practice and onboarding by job. Once loaded they are ordinary guides in the organization, and can be edited.',
 'pk.none':'No packs on the server.','pk.n':'{a} guides · {b} practice sets · {c} onboarding steps','pk.view':'Preview','pk.load':'Load','pk.rm':'Remove',
 'pk.loaded':'Loaded on {d} for {x}','pk.guides':'Guides','pk.drills':'Practice','pk.path':'Onboarding','pk.day':'First day','pk.week':'First week','pk.month':'First month',
 'pk.to':'Where the onboarding goes','pk.org':'The whole organization','pk.unit':'A unit','pk.job':'A job','pk.toH':'Guides and practice go to the whole organization. The onboarding goes only to who you pick.',
 'pk.done':'Pack loaded: {a} guides, {b} practice sets, {c} steps','pk.rmQ':'Remove what the pack added?','pk.rmH':'The guides, practice sets and onboarding steps from the pack are removed, including changes made to them after loading. New categories stay.',
 'pk.rmDone':'Pack removed','pk.qs':'{n} questions','pk:perm':'You are not allowed to load packs','pack:perm':'You are not allowed to load packs','pack:gone':'The pack is not on the server','pack:loaded':'The pack is already loaded. Remove it first to load it again.',
 'pack:target':'Pick where to load it','pack:drill':'A practice set in the pack is not valid','pack:notLoaded':'The pack is not loaded','ev.packLoad':'Loaded the content pack {x}','ev.packRemove':'Removed the content pack {x}'});
var PK=PK||{list:null,busy:false};
function pkCan(){return can('admin')||can('curate')||can('edit_all')}
async function pkFetch(){if(!pkCan()){PK.list=[];return}/* an employee's page asked and got 403 */if(PK.busy)return;PK.busy=true;try{const r=await fetch('/api/packs',{credentials:'same-origin'});const j=r.ok?await r.json():null;PK.list=j&&j.packs||[]}catch(e){PK.list=[]}PK.busy=false;render()}
function pkWhen(a){if(!a)return '';const n=Number(a);if(!isNaN(n))return fmt(n<1e12?n*1000:n);return String(a)}
function pkL(x){return x?(x[S.L]||x.he||x.en||''):''}
function pkWhere(tg){if(!tg||tg==='org')return t('pk.org');const [k,id]=tg.split(':');if(k==='unit')return unitPath(id);
 const j=(typeof jobGroups==='function'?jobGroups():[]).flatMap(g=>g.jobs).find(x=>x.id===id);return j?(j[S.L]||j.en||j.he):id}
function pkSec(){if(PK.list===null){pkFetch();return ''}
 return `<section class="panel glass setsec" id="pkSec"><h4>${ms('inventory_2')}${t('pk.t')}<small>${t('pk.h')}</small></h4>${pkRows()}</section>`}
/* content packs have their own page in the admin menu */
SITE.splice(SITE.findIndex(x=>x[0]==='settings'),0,['packs','inventory_2',()=>pkCan()&&!isPublicOnly()]);
function sitePacks(){PK=PK||{list:null,busy:false};if(PK.list===null)pkFetch();
 return dtop(t('side.packs'))+`<p class="small muted" style="margin-bottom:10px">${t('pk.h')}</p><div class="panel glass">${PK.list===null?`<p class="small muted">${t('r22.loading')}</p>`:pkRows()}</div>`}
function pkRows(){return `${PK.list.length?PK.list.map(p=>`<div class="pkrow"><div><b dir="auto">${esc(pkL(p.title))}</b>${pkL(p.desc)?`<span class="pkdesc" dir="auto">${esc(pkL(p.desc))}</span>`:''}<small class="muted num">${t('pk.n',{a:p.posts,b:p.drills,c:p.path})}</small>
  ${p.loaded?`<small class="pkon">${ms('check_circle')}${t('pk.loaded',{d:esc(pkWhen(p.loaded.at)),x:esc(pkWhere(p.loaded.target))})}</small>`:''}</div>
  <div class="pkbtn"><button class="btn sm line" onclick="pkView('${esc(p.id)}')">${ms('visibility')}${t('pk.view')}</button>
  ${p.loaded?`<button class="btn sm ghost" onclick="pkRemove('${esc(p.id)}')">${ms('delete')}${t('pk.rm')}</button>`:`<button class="btn sm" onclick="pkLoad('${esc(p.id)}')">${ms('download')}${t('pk.load')}</button>`}</div></div>`).join(''):`<p class="small muted">${t('pk.none')}</p>`}`}
siteSettings=(function(prev){return function(){const h=prev();if(!pkCan())return h;const tp=document.createElement('template');tp.innerHTML=h;
 const g=tp.content.getElementById('setgrid-org')||tp.content.querySelector('.setgrid');if(!g)return h;g.insertAdjacentHTML('beforeend',`<section class="panel glass setsec" id="pkSec"><h4>${ms('inventory_2')}${t('pk.t')}<small>${t('pk.h')}</small></h4><a class="btn sm line" href="${typeof hrefOf==='function'?hrefOf('packs'):'#'}" onclick="if(window.__inline){go('packs');return false}">${ms('arrow_back',0)}${t('pk.open')}</a></section>`);return tp.innerHTML}})(siteSettings);
async function pkView(id){let j=null;try{const r=await fetch('/api/packs/'+encodeURIComponent(id),{credentials:'same-origin'});j=r.ok?await r.json():null}catch(e){}
 if(!j||!j.pack){toast(t('pack:gone'));return}const p=j.pack;const byKey={};(p.posts||[]).forEach(x=>byKey[x.key]=x);const dk={};(p.drills||[]).forEach(x=>dk[x.key]=x);
 const stage=s=>{const it=(p.path||[]).filter(x=>x.stage===s);if(!it.length)return '';return `<b class="pkst">${t('pk.'+s)}</b><ol class="pkol">${it.map(x=>{
   if(x.post&&byKey[x.post])return `<li>${ms('menu_book')}<span dir="auto">${esc(byKey[x.post].title)}</span></li>`;if(x.drill&&dk[x.drill])return `<li>${ms('quiz')}<span dir="auto">${esc(dk[x.drill].title)}</span></li>`;
   return `<li>${ms(x.kind==='task'?'task_alt':'sticky_note_2')}<span dir="auto">${esc(x[S.L]||x.he||x.en||'')}</span></li>`}).join('')}</ol>`};
 openModal(`${ms('inventory_2')} ${esc(pkL(p.title))}`,()=>`<p class="small muted" dir="auto">${esc(pkL(p.desc))}</p>
  <h4 class="r22h">${t('pk.guides')}</h4><ul class="pkol">${(p.posts||[]).map(x=>`<li>${ms(x.icon||'menu_book')}<span dir="auto"><b>${esc(x.title)}</b><small class="muted">${esc(x.when||'')}</small></span></li>`).join('')}</ul>
  <h4 class="r22h">${t('pk.drills')}</h4><ul class="pkol">${(p.drills||[]).map(x=>`<li>${ms('quiz')}<span dir="auto"><b>${esc(x.title)}</b><small class="muted">${t('pk.qs',{n:(x.items||[]).length})}</small></span></li>`).join('')}</ul>
  <h4 class="r22h">${t('pk.path')}</h4>${['day','week','month'].map(stage).join('')}`,
  j.loaded||!pkCan()?null:()=>{closeModal();pkLoad(id);return false});if(!j.loaded&&pkCan())M.yes=t('pk.load');renderModal()}
function pkLoad(id){S.pkk=S.pkk||'org';const p=(PK.list||[]).find(x=>x.id===id)||{};
 const body=()=>{const k=S.pkk;let pick='';
  if(k==='unit')pick=`<select id="pkt">${(D.units||[]).map(u=>opt(u.id,esc(unitPath(u.id)),false)).join('')}</select>`;
  else if(k==='job')pick=jobSelect('pkt','',null,t('r22.pick'));
  return `<p dir="auto"><b>${esc(pkL(p.title))}</b></p><p class="small muted">${t('pk.toH')}</p><label>${t('pk.to')}</label>
  <div class="r10kinds">${['org','unit','job'].map(x=>`<button type="button" class="btn sm ${k===x?'':'line'}" onclick="S.pkk='${x}';renderModal()">${ms(x==='org'?'apartment':x==='unit'?'account_tree':'badge')}${t('pk.'+x)}</button>`).join('')}</div><div class="r22pick">${pick}</div>`};
 openModal(`${ms('download')} ${t('pk.load')}`,body,()=>{let target='org';if(S.pkk!=='org'){const v=($('pkt')||{}).value;if(!v){$('mErr').textContent=t('pack:target');return false}target=S.pkk+':'+v}
  pkSend(id,target);return false});M.yes=t('pk.load');renderModal()}
async function pkSend(id,target){let j={};try{await SRV.flush();const q=await SRV.api('/api/packs/'+encodeURIComponent(id)+'/load',{method:'POST',body:JSON.stringify({target})});j=await q.json()}catch(e){j={error:'srv.offline'}}
 if(!j.ok){if(M&&$('mErr'))$('mErr').textContent=t(j.error||'srv.saveFail');else toast(t(j.error||'srv.saveFail'));return}
 if(j.D)SRV.got(j);closeModal();toast(t('pk.done',{a:j.posts,b:j.drills,c:j.path}));PK.list=null;render()}
function pkRemove(id){openModal(`${ms('delete')} ${t('pk.rmQ')}`,()=>`<p class="small">${t('pk.rmH')}</p>`,()=>{(async()=>{let j={};try{await SRV.flush();const q=await SRV.api('/api/packs/'+encodeURIComponent(id)+'/remove',{method:'POST',body:'{}'});j=await q.json()}catch(e){j={error:'srv.offline'}}
  if(!j.ok){$('mErr').textContent=t(j.error||'srv.saveFail');return}if(j.D)SRV.got(j);closeModal();toast(t('pk.rmDone'));PK.list=null;render()})();return false});M.yes=t('pk.rm');renderModal()}
(function(){const s=document.createElement('style');s.textContent=`.pkrow{display:flex;gap:10px;align-items:center;justify-content:space-between;flex-wrap:wrap;padding:10px 0;border-top:1px solid var(--line)}
.pkrow:first-child{border-top:0;padding-top:0}.pkdesc{font-size:13px;margin:2px 0}.pkrow>div:first-child{display:flex;flex-direction:column;gap:2px;min-width:0}.pkbtn{display:flex;gap:6px;flex-wrap:wrap}.pkon{display:flex;gap:4px;align-items:center;color:var(--ok,#2e7d32);font-size:12.5px}.pkon .ms{font-size:16px}
.pkol{list-style:none;margin:4px 0 10px;padding:0;display:flex;flex-direction:column;gap:6px}.pkol li{display:flex;gap:8px;align-items:flex-start;font-size:13.5px}.pkol li .ms{font-size:18px;opacity:.75;flex:none}
.pkol li span{display:flex;flex-direction:column}.pkol li small{font-size:12px}.pkst{display:block;font-size:13px;margin-top:8px}`;document.head.appendChild(s)})();
/* the log: a run of the same action within 2 minutes comes from the server as one line with a count */
Object.assign(I18N.he,{'log.times':'({n} פעמים)'});Object.assign(I18N.en,{'log.times':'({n} times)'});
/* the count is shown once, as the badge in siteLog */
/* a step's text with line breaks: a line in Latin letters only is a command, shown as its own left-to-right code line,
   and the other lines keep their breaks (found in the pack guides: "net stop spooler" ran into one line) */
(function(){const prev=render;render=function(){prev();try{document.querySelectorAll('.step p:not([data-cd])').forEach(p=>{p.dataset.cd='1';const tx=p.textContent;if(tx.indexOf('\n')<0)return;
 p.innerHTML=tx.split('\n').map(l=>/^[\x20-\x7E]+$/.test(l)&&/[A-Za-z]/.test(l)?`<code class="stcode" dir="ltr">${esc(l)}</code>`:`<span>${esc(l)}</span><br>`).join('').replace(/<br>$/,'')})}catch(e){}}})();
(function(){const s=document.createElement('style');s.textContent=`.step code.stcode{display:block;margin:6px 0;padding:6px 10px;border-radius:8px;background:var(--soft,rgba(127,127,127,.12));font-size:13px;text-align:left;overflow-x:auto;white-space:pre}`;document.head.appendChild(s)})();
/* the organization's logo: a wide logo was squeezed into the square
   of the Kohai mark with empty edges. It is now cut to its own edges (old uploads too, on the page) and shown at the
   mark's height with its own width, on a white tile. New uploads keep their shape instead of a padded square. */
var OLOGO={src:'',out:''};
function logoTrim(src,done){const im=new Image();im.onload=()=>{try{const c=document.createElement('canvas');c.width=im.width;c.height=im.height;const x=c.getContext('2d');x.drawImage(im,0,0);
 const d=x.getImageData(0,0,c.width,c.height).data;let l=c.width,r=-1,t0=c.height,b=-1;
 for(let y=0;y<c.height;y++)for(let i=0;i<c.width;i++){if(d[(y*c.width+i)*4+3]>8){if(i<l)l=i;if(i>r)r=i;if(y<t0)t0=y;if(y>b)b=y}}
 if(r<0){done(src);return}const w=r-l+1,h=b-t0+1,o=document.createElement('canvas');o.width=w;o.height=h;o.getContext('2d').drawImage(c,l,t0,w,h,0,0,w,h);done(o.toDataURL('image/png'))}catch(e){done(src)}};im.onerror=()=>done(src);im.src=src}
applyOrgLogo=function(){if(!orgLogoOn())return;const src=D.org.logo;
 const put=out=>document.querySelectorAll('.brand img.vlogo-img').forEach(im=>{if(im.dataset.org===out.length+'')return;im.dataset.org=out.length+'';im.src=out;im.alt=nm(D.org.name);im.classList.add('orglogo')});
 if(OLOGO.src===src&&OLOGO.out){put(OLOGO.out);return}if(OLOGO.src===src)return;OLOGO.src=src;OLOGO.out='';logoTrim(src,o=>{OLOGO.out=o;put(o)})};
pickOrgLogo=function(){const i=document.createElement('input');i.type='file';i.accept='image/png,image/jpeg,image/webp';
 i.onchange=()=>{const f=i.files[0];if(!f||!/^image\//.test(f.type)){toast(t('img.bad'));return}if(f.size>15e6){toast(t('img.big'));return}
  const r=new FileReader();r.onload=()=>logoTrim(r.result,src=>{const img=new Image();img.onload=()=>{const s=Math.min(1,384/img.width,192/img.height);const c=document.createElement('canvas');
   c.width=Math.max(1,Math.round(img.width*s));c.height=Math.max(1,Math.round(img.height*s));c.getContext('2d').drawImage(img,0,0,c.width,c.height);
   D.org.logo=c.toDataURL('image/png');log('ev.orgSet',{x:t('org.logo')});try{save();toast(t('org.logoSaved'))}catch(e){delete D.org.logo;toast(t('img.full'))}render()};img.onerror=()=>toast(t('img.bad'));img.src=src});r.readAsDataURL(f)};i.click()};
(function(){const s=document.createElement('style');s.textContent=`html body .brand img.vlogo-img.orglogo,html body .topbar .brand img.vlogo-img.orglogo{width:auto!important;min-width:0;max-width:120px;object-fit:contain;background:#fff;padding:3px;box-sizing:border-box;border-radius:8px!important}`;document.head.appendChild(s)})();
/* no connection to the server (a screen over everything, so nothing is changed that cannot be
   saved; what was on the page and the changes waiting to be sent stay, and are sent when the connection is back.
   Every request to the server already tells whether it got through; with no request for 30 seconds, one small check
   (/api/kind) is made. While offline, a check every 30 seconds and the button. */
Object.assign(I18N.he,{'off.t':'אין חיבור לשרת','off.next':'בדיקה נוספת בעוד {n} שניות','off.next1':'בדיקה נוספת בעוד שנייה','off.p':'אי אפשר לשמור או לטעון עד שהחיבור יחזור.','off.retry':'לנסות שוב','off.trying':'מתחברים...'});
Object.assign(I18N.en,{'off.t':'No connection to the server','off.next':'Next check in {n} seconds','off.next1':'Next check in 1 second','off.p':'Nothing can be saved or loaded until the connection is back.','off.retry':'Try again','off.trying':'Connecting...'});
var OFF={on:false,last:Date.now(),busy:false,since:0,left:30,tick:null};
function offSet(down){if(OFF.on===down)return;OFF.on=down;clearInterval(OFF.tick);OFF.tick=null;
 if(down){OFF.since=Date.now();OFF.left=30;OFF.tick=setInterval(()=>{if(OFF.busy)return;OFF.left--;if(OFF.left<=0){OFF.left=30;offCheck()}},1000)}
 offShow();if(!down&&S.me){try{SRV.push()}catch(e){}}}
function offShow(){let el=$('offScreen');if(!OFF.on||!S.me){if(el)el.remove();return}
 if(!el){el=document.createElement('div');el.id='offScreen';el.setAttribute('role','alertdialog');el.setAttribute('aria-modal','true');document.body.appendChild(el)}
 el.innerHTML=`<div class="offbox">${ms('cloud_off')}<h2>${t('off.t')}</h2><p class="offmeta"><span>${t('off.p')}</span></p><button class="btn" onclick="offCheck()" ${OFF.busy?'disabled':''}>${ms('refresh')}${t(OFF.busy?'off.trying':'off.retry')}</button></div>`;
 const b=el.querySelector('button');if(b&&!OFF.busy)b.focus()}
function offNext(){return OFF.left===1?t('off.next1'):t('off.next',{n:OFF.left})}
async function offCheck(){OFF.left=30;if(OFF.busy)return;OFF.busy=true;offShow();try{await SRV.api('/api/kind',{signal:AbortSignal.timeout(3000)})}catch(e){}OFF.busy=false;offShow()}
SRV.api=(function(prev){return function(path,opt){OFF.last=Date.now();return prev.call(this,path,opt).then(r=>{offSet(r.status>=502&&r.status<=504);return r},e=>{offSet(true);throw e})}})(SRV.api);
setInterval(()=>{if(!S.me||document.hidden||OFF.on)return;if(Date.now()-OFF.last>=30000)SRV.api('/api/kind',{signal:AbortSignal.timeout(3000)}).catch(()=>{})},30000);
addEventListener('offline',()=>offSet(true));addEventListener('online',()=>offCheck());
document.addEventListener('visibilitychange',()=>{if(!document.hidden&&S.me)offCheck()});
(function(){const s=document.createElement('style');s.textContent=`#offScreen{position:fixed;inset:0;z-index:9999;display:flex;align-items:center;justify-content:center;padding:24px;background:var(--bg,#fff)}
#offScreen .offbox{max-width:420px;text-align:center;display:flex;flex-direction:column;align-items:center;gap:10px}#offScreen .offbox>.ms{font-size:56px;opacity:.6}#offScreen h2{margin:0}#offScreen .offmeta{display:flex;flex-direction:column;gap:2px;margin:0 0 6px;color:var(--muted);font-size:14px}#offScreen p{margin:0;color:var(--muted)}`;document.head.appendChild(s)})();
/* the language model, for admins: which model, that it runs on
   this server, and that no text leaves it. Checked: embedding with all network connections blocked works and tries none;
   ONNX Runtime collects telemetry only in Windows builds (its Privacy.md), and the model files are downloaded once by
   install.sh with SHA-256 checks. */
Object.assign(I18N.he,{'sem.setT':'חיפוש לפי משמעות','sem.local':'המודל רץ על השרת הזה. טקסטים של חיפושים ופרסומים לא נשלחים לשום שירות בחוץ, וגם בלי אינטרנט הוא עובד.',
 'sem.model':'המודל: {x}','sem.off':'כבוי בשרת הזה. אפשר להפעיל בהתקנה (KOHAI_MODEL).','sem.n':'{n} פרסומים באינדקס'});
Object.assign(I18N.en,{'sem.setT':'Search by meaning','sem.local':'The model runs on this server only. Search and post text is not sent to any outside service, and it works without internet.',
 'sem.model':'Model: {x}','sem.off':'Off on this server. It can be turned on at install (KOHAI_MODEL).','sem.n':'{n} posts in the index'});
var SEMST=null;
siteSettings=(function(prev){return function(){const h=prev();if(!can('admin'))return h;
 if(SEMST===null&&!document.getElementById('p1')&&!(me()&&me().mustChange)){SEMST=false;fetch('/api/sem/status',{credentials:'same-origin'}).then(r=>r.json()).then(j=>{SEMST=j;render()}).catch(()=>{})}
 const tp=document.createElement('template');tp.innerHTML=h;const g=tp.content.getElementById('setgrid-org')||tp.content.querySelector('.setgrid');if(!g)return h;
 const j=SEMST||{};g.insertAdjacentHTML('beforeend',`<section class="panel glass setsec" id="semSec"><h4>${ms('lock')}${t('sem.setT')}</h4>
  <p class="small"><b>${t('sem.local')}</b></p>${j.on?`<p class="small muted">${t('sem.model',{x:esc(j.model||'')})} · ${t('sem.n',{n:j.n||0})}</p>`:`<p class="small muted">${t('sem.off')}</p>`}</section>`);return tp.innerHTML}})(siteSettings);

/* ================= Back returns to the same place on the page (the app already does it).
   Every address in the tab keeps where it was scrolled to (sessionStorage inf.scroll). Coming back to it, by the back
   arrow on the page or by the browser's back, puts the page there again once it is drawn. A page opened by a link starts
   at the top, as before. ================= */
(function () {
  try { if ('scrollRestoration' in history) history.scrollRestoration = 'manual' } catch (e) {}
  let SCR = {};
  try { SCR = JSON.parse(sessionStorage.getItem('inf.scroll') || '{}') || {} } catch (e) { SCR = {} }
  const key = () => location.pathname + location.search + location.hash;
  const keep = () => { try { const ks = Object.keys(SCR); if (ks.length > 60) ks.slice(0, ks.length - 60).forEach(k => delete SCR[k]); sessionStorage.setItem('inf.scroll', JSON.stringify(SCR)) } catch (e) {} };
  let tm = 0, lastKey = key();
  addEventListener('scroll', () => {
    const k = key(); if (k !== lastKey) { lastKey = k; return }   /* the first scroll after the address changed is the jump to the top */
    clearTimeout(tm); const y = Math.round(scrollY); SCR[k] = y; tm = setTimeout(keep, 120);
  }, { passive: true });
  addEventListener('pagehide', keep);
  function restore(k) {
    const y = SCR[k]; if (!y) return;
    let tries = 0;
    const go = () => { scrollTo(0, y); if (Math.abs(scrollY - y) > 2 && ++tries < 30) setTimeout(go, 50) };
    requestAnimationFrame(go);
  }
  let back = false;
  try { back = (performance.getEntriesByType('navigation')[0] || {}).type === 'back_forward' || sessionStorage.getItem('inf.scrollRet') === '1'; sessionStorage.removeItem('inf.scrollRet') } catch (e) {}
  if (back) { const k = key(); lastKey = k; setTimeout(() => restore(k), 0) }
  /* back inside the main screen (a post opened in place, then the browser's back) */
  addEventListener('popstate', () => { const k = key(); lastKey = k; setTimeout(() => restore(k), 0) });
})();

/* The welcome tour in plainer words */
Object.assign(I18N.he,{'tour.1':'המדריכים, התקלות שנפתרו, הקבצים והשאלות של {org} נמצאים כאן. פתרת משהו? כותבים איך. נתקעת? מחפשים כאן קודם.',
 'tour.2':'כותבים מה קרה, דגם או קוד שגיאה, בעברית או באנגלית. חיפוש שלא מצא כלום נשמר, והעורכים רואים איזה מדריך חסר.',
 'tour.3':'במדריך מסמנים כל שלב שסיימת. בתקלה כתוב מה פתר אותה. בשאלה, מי ששאל מסמן את התשובה שעבדה.',
 'tour.4':'{m} הוא החונך שלך. מדריך בחפיפה נסגר אחרי כמה שאלות קצרות, ומשימה בשטח נסגרת כש{m} מאשר אותה.',
 'tour.4b':'כשתתחיל חפיפה, מנהל היחידה יבחר לך מסלול וחונך, והמסלול יופיע כאן.',
 'tour.5':'אנשי הארגון רואים את השם, התפקיד והיחידה שלך. ברשת הציבורית מופיע רק חשבון ציבורי, ורק אם קישרת אחד.',
 'tour.6':'עם תמונה קל לזהות מי כתב מדריך או אישר משימה. מוסיפים אותה בפרופיל.','tour.done':'מתחילים'});
Object.assign(I18N.en,{'tour.1t':'Welcome','tour.1':'Guides, solved issues, files and questions from {org}, in one place. Solved something? Write down how. Stuck? Search here first.',
 'tour.2t':'Search before you call','tour.2':'Type what happened, a model or an error code, in Hebrew or English. A search that finds nothing is saved, so editors see which guide is missing.',
 'tour.3t':'Guide, issue, question','tour.3':'In a guide you tick each step as you finish it. An issue says what fixed it. In a question, the person who asked marks the answer that worked.',
 'tour.4t':'Your onboarding','tour.4':'{m} is your mentor. A guide in onboarding closes after a few short questions, and a hands-on task closes when {m} approves it.',
 'tour.4b':'When your onboarding starts, the unit manager picks a path and a mentor for you, and the path shows up here.',
 'tour.5t':'Who sees what','tour.5':'People in the organization see your name, job title and unit. The public network shows only a public account, and only if you linked one.',
 'tour.6':'A photo makes it easy to see who wrote a guide or approved a task. Add one in your profile.','tour.title':'Quick tour','tour.done':'Get started'});

Object.assign(I18N.he,{'ct.short':'בשאלות על החשבון שלך, כמו סיסמה, יחידה או הרשאות, מנהל המערכת בארגון יכול לעזור.','ct.gh2':'מצאת תקלה או שיש לך רעיון לשיפור? אפשר לכתוב עליו ב־GitHub. שם רואים גם מה כבר דווח, ואפשר להגיב ולהציע תיקון.'});
Object.assign(I18N.en,{'ct.short':'For questions about your account, such as a password, unit or permissions, your system admin can help.','ct.gh2':'Found a problem or have an idea? You can write about it on GitHub. You can also see what was already reported there, comment and suggest a fix.'});
(function(){const s=document.createElement('style');s.textContent=`html body .vclsec #ctAbout p{margin:0 0 12px;line-height:1.8}html body .vclsec #ctAbout .vclph{display:flex;align-items:center;gap:6px}`;document.head.appendChild(s)})();
/* The permission lines in the profile, in full sentences.
   The built-in "member" shows as "employee" unless the organization renamed it. */
Object.assign(I18N.he,{'pf.member':'עובד','pf.where.org':'חל על כל הארגון.','pf.where.unit':'חל על היחידה "{u}" ועל היחידות שמתחתיה.',
 'pf.what.member':'קריאה, שמירה וכתיבה של פרסומים, ועריכה של מה שכתבת.','pf.what.editor':'עריכה, הסתרה ומחיקה של כל פרסום, ובניית מסלולי חפיפה.',
 'pf.what.unit_admin':'כל מה שעורך עושה, וגם הוספת עובדים ליחידה ומתן הרשאות להם.','pf.what.sys_admin':'שינוי הגדרות הארגון, היחידות וההרשאות של כולם.'});
Object.assign(I18N.en,{'pf.member':'Employee','pf.where.org':'Holds in the whole organization.','pf.where.unit':'Holds in the unit "{u}" and the units under it.',
 'pf.what.member':'Read, save and write posts, and edit what you wrote.','pf.what.editor':'Edit, hide and delete any post, and build onboarding paths.',
 'pf.what.unit_admin':'Everything an editor does, plus adding people to the unit and giving them permissions.','pf.what.sys_admin':"Change the organization settings, the units and everyone's permissions."});
function roleNm(r,id){const n=nm(r&&r.name);return id==='member'&&(!n||n==='חבר'||n==='Member')?t('pf.member'):n}
if(typeof roleLine==='function')roleLine=function(a){const r=roleById(a.role);const where=a.scope==='org'?t('pf.where.org'):t('pf.where.unit',{u:nm(unitById(a.scope)?.name)});
 const what=['member','editor','unit_admin','sys_admin'].includes(a.role)?`<small>${t('pf.what.'+a.role)}</small>`:'';
 return `<div class="roleline">${ms(a.role==='sys_admin'?'admin_panel_settings':a.role==='unit_admin'?'manage_accounts':a.role==='editor'?'edit_note':'person',1)}<div><b>${esc(roleNm(r,a.role))}</b><small>${esc(where)}</small>${what}</div></div>`};
/* The emails, written again. The organization's name keeps the
   earlier wording ("ב-{org}", "ל-{org}" "לארגון" read badly), the wording does not assume the reader is a man, and practice sent to someone has
   an email of its own. Invitation and offboarding are about a public account, so they are listed only when this
   organization works with the public network. */
Object.assign(I18N.he,{
 'mail.foot':'המייל נשלח אוטומטית מ-{org}. אין צורך להשיב עליו.',
 'mail.alt':'אם הכפתור לא נפתח, אפשר להעתיק את הכתובת:',
 'mail.manage':'לבחור אילו מיילים יגיעו אליך',
 'mail.welcome.s':'החשבון שלך ב-{org} מוכן',
 'mail.welcome':'נפתח לך חשבון ב-Kohai של {org}.\nשם המשתמש: {user}\nהסיסמה הזמנית לכניסה הראשונה:',
 'mail.codeNote':'בכניסה הראשונה בוחרים סיסמה חדשה, באורך {n} תווים לפחות. הסיסמה הזמנית בתוקף 72 שעות.',
 'mail.app':'בטלפון אפשר [[לפתוח את אפליקציית Kohai|{u}]] ולחבר אותה לשרת בלחיצה אחת. אם היא עוד לא מותקנת, מורידים אותה מאותו עמוד.',
 'mail.reset.s':'איפוס הסיסמה שלך ב-{org}',
 'mail.reset':'הסיסמה שלך אופסה בידי מנהל המערכת. זו הסיסמה הזמנית:',
 'mail.pwChanged.s':'הסיסמה שלך ב-{org} הוחלפה',
 'mail.pwChanged':'הסיסמה של החשבון שלך הוחלפה, וכל שאר המכשירים נותקו. אם לא החלפת אותה, צריך לפנות מיד למנהל המערכת.',
 'mail.mfa.s':'קוד הכניסה שלך ל-{org}',
 'mail.mfa':'זה הקוד לכניסה, בתוקף {m} דקות.\nאם לא ניסית להיכנס, אפשר להתעלם מהמייל.',
 'mail.verify.s':'קוד לאישור כתובת המייל',
 'mail.verify':'זה הקוד לאישור כתובת המייל, בתוקף {m} דקות. אם לא נרשמת, אפשר להתעלם מהמייל.',
 'mail.onbStart.s':'החפיפה שלך ב-{org} מתחילה',
 'mail.onbStart':'מסלול החפיפה שלך מוכן: {n} פריטים, מדריכים לקריאה ומשימות בשטח. ליווי ואישור משימות: {m}.',
 'mail.taskWait.s':'משימה של {n} מחכה לאישור שלך',
 'mail.taskWait':'משימה בחפיפה של {n} מחכה לאישור שלך. זה מה שנכתב בה:',
 'mail.taskOk.s':'המשימה "{x}" אושרה',
 'mail.taskOk':'המשימה אושרה בידי {m}. אפשר להמשיך לפריט הבא במסלול.',
 'mail.taskBack.s':'משימה חזרה אליך לתיקון',
 'mail.taskBack':'המשימה חזרה אליך לתיקון. אחרי שמתקנים, שולחים אותה שוב. זו ההערה של {m}:',
 'mail.comment.s':'תגובה חדשה על "{x}"',
 'mail.comment':'יש תגובה חדשה על הפרסום שלך, מאת {n}:',
 'mail.answer.s':'תשובה חדשה לשאלה שלך',
 'mail.answer':'יש תשובה חדשה לשאלה שלך, מאת {n}:',
 'mail.accepted.s':'התשובה שלך עזרה',
 'mail.accepted':'התשובה שלך סומנה בידי {n} כתשובה שפתרה את הבעיה. תודה שעזרת.',
 'mail.digest.s':'{n} עדכונים מאז הסיכום הקודם',
 'mail.digest':'מה קרה בפרסומים שלך ובחפיפה מאז הסיכום הקודם:',
 'mail.digestDay.s':'הסיכום היומי שלך: {n} עדכונים',
 'mail.digestDay':'מה קרה ביממה האחרונה בפרסומים שלך ובחפיפה:',
 'mail.gaps.s':'{n} חיפושים השבוע לא מצאו כלום',
 'mail.gaps':'את אלה חיפשו השבוע ולא נמצא מדריך. כל שורה היא מדריך שכדאי לכתוב:',
 'mail.invite.s':'הזמנה להצטרף ל-{org}',
 'mail.invite':'קיבלת הזמנה להצטרף ל-{org} ב-Kohai, ליחידה {unit}. ההזמנה נשלחה מאת {by}. החשבון הציבורי שלך נשאר כמו שהוא. אחרי הכניסה ההזמנה תופיע, ואפשר לאשר אותה.',
 'mail.offboard.s':'הגישה שלך ל-{org} הסתיימה',
 'mail.offboard':'הגישה שלך ל-{org} ב-Kohai הסתיימה. החשבון הציבורי שלך נשאר, עם הפרסומים הציבוריים שלך.',
 'mail.drillSet.s':'תרגול חדש מחכה לך: {x}',
 'mail.drillSet':'נשלח אליך תרגול מאת {n}. בסוף לוחצים "הגשה", והתוצאה מגיעה אל {n}.',
 'mail.n.drillSet':'תרגול שנשלח','mail.w.drillSet':'למי שקיבל תרגול','mail.b.drill':'לתרגול','mail.box.drill':'התרגול',
 'mail.why.comment':'אפשר לבחור אילו מיילים יגיעו אליך ב"הגדרות".','mail.why.answer':'אפשר לבחור אילו מיילים יגיעו אליך ב"הגדרות".',
 'mail.why.accepted':'אפשר לבחור אילו מיילים יגיעו אליך ב"הגדרות".','mail.why.digest':'ביקשת לקבל סיכום שבועי. אפשר לשנות את זה ב"הגדרות".',
 'mail.why.gaps':'המייל נשלח לעורכים ולמנהלים. אפשר להפסיק אותו ב"הגדרות".','mail.why.invite':'קיבלת את המייל כי נשלחה אליך הזמנה מ-{org}.',
 'mail.why.offboard':'קיבלת את המייל כי הארגון סגר את הגישה שלך.','mail.why.onbStart':'קיבלת את המייל כי התחילה לך חפיפה.',
 'mail.why.reset':'לא ביקשת איפוס? כדאי לפנות למנהל המערכת.','mail.why.taskBack':'קיבלת את המייל כי יש לך מסלול חפיפה פתוח.',
 'mail.why.taskOk':'קיבלת את המייל כי יש לך מסלול חפיפה פתוח.','mail.why.taskWait':'קיבלת את המייל כי אישור המשימות בחפיפה הזו באחריותך.',
 'mail.why.welcome':'קיבלת את המייל כי נפתח לך חשבון.','mail.why.drillSet':'קיבלת את המייל כי נשלח אליך תרגול.'});
Object.assign(I18N.en,{
 'mail.foot':'This email was sent automatically by Kohai for {org}. There is no need to reply.',
 'mail.alt':'If the button does not open, copy this address:',
 'mail.manage':'Choose which emails you get',
 'mail.welcome.s':'Your {org} account is ready',
 'mail.welcome':'An account was opened for you in Kohai for {org}.\nUser name: {user}\nTemporary password for the first sign-in:',
 'mail.codeNote':'At the first sign-in you choose a new password of at least {n} characters. The temporary password works for 72 hours.',
 'mail.app':'On your phone you can [[open the Kohai app|{u}]] and connect it to the server in one tap. If it is not installed yet, you can download it from the same page.',
 'mail.reset.s':'A temporary password for your {org} account',
 'mail.reset':'Your password was reset by the system admin. This is the temporary password:',
 'mail.pwChanged.s':'Your {org} password was changed',
 'mail.pwChanged':'The password of your account was changed, and every other device was signed out. If you did not change it, contact your system admin right away.',
 'mail.mfa.s':'Your sign-in code for {org}',
 'mail.mfa':'This is your sign-in code. It works for {m} minutes.\nIf you did not try to sign in, you can ignore this email.',
 'mail.verify.s':'A code to confirm your email address',
 'mail.verify':'This is the code to confirm your email address. It works for {m} minutes. If you did not sign up, you can ignore this email.',
 'mail.onbStart.s':'Your onboarding at {org} begins',
 'mail.onbStart':'Your onboarding path is ready: {n} items, guides to read and tasks in the field. Your mentor, who approves the tasks you finish: {m}.',
 'mail.taskWait.s':'A task from {n} is waiting for your approval',
 'mail.taskWait':'A task in the onboarding of {n} is waiting for your approval. This is what was written:',
 'mail.taskOk.s':'The task "{x}" was approved',
 'mail.taskOk':'{m} approved the task. You can go on to the next item on your path.',
 'mail.taskBack.s':'A task came back to you to fix',
 'mail.taskBack':'The task came back to you to fix. After fixing it, send it again. This is the note from {m}:',
 'mail.comment.s':'New comment on "{x}"',
 'mail.comment':'There is a new comment on your post, from {n}:',
 'mail.answer.s':'New answer to your question',
 'mail.answer':'There is a new answer to your question, from {n}:',
 'mail.accepted.s':'Your answer helped',
 'mail.accepted':'{n} marked your answer as the one that solved the problem. Thank you for helping.',
 'mail.digest.s':'{n} updates since your last summary',
 'mail.digest':'What happened in your posts and onboarding since your last summary:',
 'mail.digestDay.s':'Your daily summary: {n} updates',
 'mail.digestDay':'What happened in your posts and onboarding in the last day:',
 'mail.gaps.s':'{n} searches this week found nothing',
 'mail.gaps':'People searched for these this week and found no guide. Each line is a guide worth writing:',
 'mail.invite.s':'An invitation to join {org}',
 'mail.invite':'You were invited to join {org} in Kohai, in the unit {unit}. The invitation is from {by}. Your public account stays as it is. After you sign in, the invitation is there for you to accept.',
 'mail.offboard.s':'Your access to {org} has ended',
 'mail.offboard':'Your access to {org} in Kohai has ended. Your public account stays, with your public posts.',
 'mail.drillSet.s':'New practice for you: {x}',
 'mail.drillSet':'{n} sent you practice. When you finish, press "Submit", and the result goes to {n}.',
 'mail.n.drillSet':'Practice sent','mail.w.drillSet':'To the person who got practice','mail.b.drill':'Open the practice','mail.box.drill':'The practice',
 'mail.why.invite':'You got this email because {org} sent you an invitation.','mail.why.drillSet':'You got this email because someone sent you practice.'});
/* the list of emails: practice sent is added; invitation and offboarding only with the public network */
function r23HasPublic(){return !!((D.org||{}).pubUrl)||(D.users||[]).some(u=>u&&u.pub)}
if(typeof R9_OPT!=='undefined'&&!R9_OPT.some(x=>x[0]==='drillSet'))R9_OPT.splice(R9_OPT.findIndex(x=>x[0]==='taskBack')+1,0,['drillSet','onb']);
if(typeof siteEmails==='function')siteEmails=(function(prev){return function(){
 const want=R9_ALL.filter(k=>(k!=='invite'&&k!=='offboard')||r23HasPublic());const i=want.indexOf('taskBack');if(!want.includes('drillSet'))want.splice(i+1,0,'drillSet');
 MAILS.length=0;MAILS.push(...want);return prev()}})(siteEmails);
if(typeof r9MailSec==='function')r9MailSec=(function(prev){return function(){const keep=R9_OPT.slice();
 if(!r23HasPublic())for(let j=R9_OPT.length-1;j>=0;j--)if(R9_OPT[j][0]==='invite'||R9_OPT[j][0]==='offboard')R9_OPT.splice(j,1);
 const h=prev();R9_OPT.length=0;R9_OPT.push(...keep);return h}})(r9MailSec);
/* the proxy card comes after the settings grid, so the grid's gap does not reach it */
(function(){const s=document.createElement('style');s.textContent=`html body #pxSec{margin-top:14px}`;document.head.appendChild(s)})();
/* the log never shows a raw code of a refused change */
Object.assign(I18N.he,{'fix.w.reviews':'בדיקת תשובות','fix.w.dreview':'בדיקת תשובות','fix.w.trash':'סל המחזור','fix.w.path':'מסלול החפיפה',
 'fix.w.assign':'הרשאות','fix.w.mentor':'חונכות','fix.w.drillres':'תוצאות תרגול','fix.w.cats':'קטגוריות','fix.w.roles':'הגדרות תפקידים','fix.w.regions':'אזורים',
 'fix.w.any':'הנתונים','fix.type':'נתונים בצורה לא נכונה ב{w}'});
Object.assign(I18N.en,{'fix.w.reviews':'answer checks','fix.w.dreview':'answer checks','fix.w.trash':'the recycle bin','fix.w.path':'the onboarding path',
 'fix.w.assign':'permissions','fix.w.mentor':'mentoring','fix.w.drillres':'practice results','fix.w.cats':'categories','fix.w.roles':'role settings','fix.w.regions':'regions',
 'fix.w.any':'the data','fix.type':'data in the wrong form in {w}'});
if(typeof fixDenied==='function'){const _fd3=fixDenied;fixDenied=function(x){const out=[];String(x||'').split(/[,\s]+/).filter(Boolean).forEach(c=>{
 const a=/^([a-zA-Z]+):(.*)$/.exec(c);const k=a&&'fix.w.'+a[1];const w=a&&t(k)!==k?t(k):t('fix.w.any');let r;
 if(a&&a[2]==='type')r=t('fix.type',{w});else{r=_fd3(c);if(!r||r===c||/^[a-zA-Z]+:[A-Za-z0-9]+$/.test(r))r=t('fix.in',{w})}
 if(!out.includes(r))out.push(r)});return out.join(', ')}}
/* neutral Hebrew: the log in action nouns, and no "you" in one gender */
Object.assign(I18N.he,{"acc.strip": "ברשת הציבורית, בחשבון {n}. כל מי שברשת רואה את מה שמתפרסם כאן.", "lv.conf": "מה רמת הביטחון בתשובה?", "lv.m.picked": "הבחירה: \"{x}\"", "lv.p.first": "היום הראשון, שעה אחרי שעה", "lv.whyConf": "רמת הביטחון מפרידה בין ניחוש מוצלח לבין ידע, ומסמנת טעויות שעונים עליהן בביטחון.", "me.scope": "ההגדרות שלך: מה מוצג לך, ומה אחרים רואים עליך.", "own.q": "להעביר את התפקיד של המנהל הראשי ל{n}? אחרי ההעברה, ההרשאה לנהל את החשבון שלך עוברת ל{n}, ולא להפך.", "own.you": "המנהל הראשי: החשבון שלך.", "path.mentees": "חונכות שלך", "pt.unitNote": "כאן נבנים המסלולים של היחידות שבעריכה או בניהול שלך.", "pv.noActivity": "רשימת הפרסומים לא מוצגת לפי בחירת בעל החשבון.", "r10.nowOrg": "החשבון הפעיל: הארגוני ב-{org}. החשבון שמופיע ברשת הציבורית:", "r10.nowPub": "החשבון הפעיל: הציבורי. החשבון בארגון:", "r10.wMenteeS": "בחונכות שלך", "set.bkWhenH": "הגיבוי שומר את מסד הנתונים, ולפי הבחירה גם את הקבצים.", "set.langH": "כשלא נבחרה שפה בחשבון.", "r9.mailDefH": "ברירת המחדל, כשלא נבחר משהו אחר בחשבון.", "tour.4b": "כשהחפיפה מתחילה, מנהל היחידה בוחר מסלול וחונך, והמסלול מופיע כאן.", "w.approveS": "בחונכות שלך", "w.qS": "אולי יש לך תשובה", "us.neverIn": "עוד לא הייתה כניסה", "del.isTrashed": "הפרסום הזה בסל המחזור. מחיקה: {n}.", "del.notif": "\"{x}\" נמחק על ידי {n}. הסיבה: {r}.", "del.row": "נמחק על ידי {n}. יימחק לגמרי בעוד {d} ימים", "nt.1": "משימת המדפסת שלך אושרה (יוסי כהן)", "nt.4": "תשובה חדשה מיוסי כהן לשאלה שלך על קורא הכרטיסים", "nt.p1": "תשובה חדשה מדניאל שור לשאלה שלך", "nts.answer": "תשובה חדשה מ{n} לשאלה שלך \"{x}\"", "nts.drillSet": "תרגול חדש מ{n}: \"{x}\"", "nts.reviewBack": "התשובה שלך ב-\"{x}\" חזרה עם הערה ({n})", "nts.reviewOk": "התשובה שלך ב-\"{x}\" אושרה ({n})", "nts.reviewSoft": "תשובה של {n} ב-\"{x}\". אפשר להגיב עליה", "nts.reviewWait": "תשובה של {n} ב-\"{x}\" מחכה לבדיקה שלך", "nts.sureWrong": "{n}: תשובה לא נכונה בביטחון מלא ב-\"{x}\"", "nts.taskBack": "\"{x}\" חזר עם הערה ({m})", "nts.taskOk": "\"{x}\" אושר ({m})", "nts.taskWait": "\"{x}\" מחכה לאישור שלך ({n})", "r10.wMentee": "{k} משימות של {n} מחכות לאישור שלך", "r10.wMentee1": "משימה של {n} מחכה לאישור שלך", "r22.backBy": "חזר עם הערה ({n})", "ev.addTask": "הוספת משימה ל{user}: {x}", "ev.approve": "אישור ל{user}: \"{x}\"", "ev.block": "חסימת הכניסה של {x}", "ev.catAdd": "הוספת קטגוריה: {x}", "ev.catDel": "מחיקת קטגוריה: {x}", "ev.catEdit": "שינוי קטגוריה: {x}", "ev.change": "עדכון: {k}", "ev.del": "מחיקה: \"{x}\"", "ev.drill": "שמירת תרגול: {x}", "ev.drillDel": "מחיקת תרגול: {x}", "ev.edit": "עריכה: \"{x}\"", "ev.export": "הורדת עותק של הנתונים: {x}", "ev.join": "הרשמה לרשת הציבורית: {x}", "ev.login": "כניסה למערכת", "ev.logoAdd": "הוספת לוגו למדבקות: {x}", "ev.logoRm": "הסרת לוגו מהמדבקות: {x}", "ev.logout": "יציאה מהמערכת", "ev.mailTest": "מייל בדיקה אל {x}", "ev.org": "שינוי הגדרות", "ev.orgSet": "שינוי הגדרה: {x}", "ev.packRemove": "הסרת חבילת התוכן {x}", "ev.pathEdit": "עריכת מסלול החפיפה ({n} פריטים)", "ev.post": "פרסום: \"{x}\"", "ev.postWait": "שליחה לאישור: \"{x}\"", "ev.pw": "החלפת סיסמה", "ev.quiz": "תשובות נכונות של {user} בשאלות של \"{x}\" (ניסיון {n})", "ev.read": "קריאה: {p}{f}", "ev.region": "שמירת האזור {x}", "ev.regionDel": "מחיקת האזור {x}", "ev.reopen": "פתיחה מחדש של התקלה: {x}", "ev.reset": "איפוס הסיסמה של {x}", "ev.restore": "החזרה מסל המחזור: \"{x}\"", "ev.return": "החזרת משימה ל{user}: {x}", "ev.revSent": "החזרה לכותב לתיקון: {x} ({n})", "ev.review": "אישור הפרסום \"{x}\"", "ev.role": "שמירת ההרשאה {x}", "ev.roleDel": "מחיקת ההרשאה {x}", "ev.sample": "עדכון התוכן לדוגמה", "ev.selfDel": "מחיקת חשבון על ידי בעל החשבון", "ev.sticker": "יצירת מדבקת QR: {x}", "ev.unblock": "החזרת הכניסה של {x}", "ev.unit": "שמירת היחידה {x}", "ev.unitDel": "מחיקת היחידה {x}", "ev.userAdd": "הוספת {x}", "ev.userEdit": "עריכת הפרטים של {x}", "ev.verified": "אישור המייל", "ev.video": "העלאת סרטון: {x}", "r9.notif": "קריאת התראות", "r9.op.add": "הוספת", "r9.op.change": "עדכון", "r9.op.del": "מחיקת", "r9.op.edit": "עריכת", "r9.op.quiz": "בוחן ב", "r9.op.remove": "מחיקת"});
Object.assign(I18N.he,{"join.sub": "השם, החברה והתפקיד שלך יופיעו ליד מה שמתפרסם מהחשבון.", "npimg.will": "{n} תמונות לשלב הזה. הן יישמרו עם הפרסום.", "npimg.will1": "תמונה אחת לשלב הזה. היא תישמר עם הפרסום.", "nf.photoWill": "התמונה תישמר עם הפרסום.", "nt2.pushH": "הדפדפן יציג התראה גם בלשונית אחרת. ההגדרה נשמרת רק במכשיר הזה.", "dr.teamH": "מי שבחונכות או בניהול שלך.", "r22.qH": "תשובות כתובות של אנשים בחונכות או בניהול שלך. מאשרים, או מחזירים עם הערה.", "drill:assignPerm": "אפשר לשייך רק לאנשים וליחידות בניהול שלך.", "sem.dupH": "פרסומים קרובים למה שנכתב כאן. אם אחד מהם עונה על זה, אפשר להוסיף לו תגובה במקום פרסום חדש."});
/* names inside a log line keep their own direction */
if(typeof r9LogText==='function'){const _lt5=r9LogText;r9LogText=function(e){if(!e||e.key==='ev.change'||e.key==='ev.denied')return _lt5(e);
 const v=e.vars||{},w={};Object.keys(v).forEach(k=>{w[k]='<bdi>'+esc(rv(v[k]))+'</bdi>'});return t(e.key,w,true)}}
Object.assign(I18N.he,{'r22.b.edit':'עריכת השלבים'});Object.assign(I18N.en,{'r22.b.edit':'Edit the stages'});
/* ================= the certificate and the proxy in the settings.
   Only a system administrator; the steps that hand out
   or replace the key ask for the password again. ================= */
Object.assign(I18N.he,{'tls.k.public':'ציבורית, מ-Let\'s Encrypt','tls.pubH':'התעודה מגיעה מ-Let\'s Encrypt ומתחדשת לבד, בערך חודש לפני שהיא נגמרת. דפדפנים וטלפונים כבר סומכים עליה, ואין מה להתקין.','tls.pubCli':'מחליפים סוג תעודה בשורת הפקודה של השרת: cert local או cert public.','tls.t':'תעודה ופרוקסי','tls.h':'התעודה שהאתר והאפליקציה מציגים, וכל מה שפרוקסי לפני השרת צריך.',
 'tls.names':'השמות בתעודה','tls.until':'בתוקף עד','tls.days':'עוד {n} ימים','tls.day1':'עוד יום אחד','tls.gone':'פג לפני {n} ימים','tls.kind':'סוג','tls.k.local':'מקומית, חתומה על ידי תעודת השורש של Kohai','tls.k.org':'של הארגון',
 'tls.fp':'טביעת אצבע','tls.url':'הכתובת שנפתחת','tls.none':'השרת עובד בלי HTTPS.',
 'tls.root':'תעודת השורש','tls.rootH':'מתקינים אותה במחשבים ובטלפונים שנכנסים לאתר בדפדפן, ואז הדפדפן לא מזהיר. האפליקציה לא צריכה אותה.',
 'tls.zip':'קבצים לפרוקסי','tls.zipH':'קובץ ZIP עם התעודה, המפתח שלה, הגדרות וסקריפט ל-nginx, והשלבים ל-<bdi dir="ltr">Nginx Proxy Manager</bdi> בקובץ <bdi dir="ltr">NPM.txt</bdi>. את הכתובת והפורט של הפרוקסי קובעים בשרת, בפקודה <code dir="ltr">sudo kohai proxy ADDRESS</code>.',
 'tls.org':'תעודה של הארגון','tls.orgH':'קובץ תעודה וקובץ מפתח בפורמט PEM, לשם של האתר. אחרי השמירה השרת עולה מחדש עם התעודה החדשה. התעודה המקומית נשמרת בצד, והפקודה <code dir="ltr">sudo kohai cert local</code> בשרת מחזירה אותה.','tls.proxyWarn':'יש פרוקסי לפני השרת. אחרי ההחלפה הוא צריך את התעודה החדשה: מורידים שוב את הקבצים לפרוקסי ומתקינים אותם, אחרת הוא יחזיר שגיאה לכולם.','tls.savedProxy':'התעודה הוחלפה. עכשיו מורידים את הקבצים לפרוקסי ומתקינים אותם בו.',
 'tls.cert':'קובץ התעודה','tls.key':'קובץ המפתח','tls.pw':'הסיסמה שלך','tls.pwH':'הצעד הזה מוסר או מחליף את המפתח של התעודה, ולכן צריך את הסיסמה שוב.',
 'tls.go':'הורדה','tls.save':'החלפת התעודה','tls.saved':'התעודה הוחלפה. השרת עולה מחדש, והדף ייטען מחדש בעוד כמה שניות.','tls.savedDev':'התעודה נשמרה. היא תיכנס לשימוש כשהשרת יעלה מחדש.',
 'tls.password':'הסיסמה לא נכונה.','tls.badCert':'קובץ התעודה לא נקרא. צריך קובץ PEM שמתחיל ב-BEGIN CERTIFICATE.','tls.badKey':'קובץ המפתח לא נקרא. צריך מפתח PEM.',
 'tls.keyPass':'המפתח מוגן בסיסמה. השרת צריך מפתח בלי סיסמה, כדי לעלות לבד.','tls.mismatch':'המפתח לא שייך לתעודה הזו.','tls.expired':'התעודה לא בתוקף היום.',
 'tls.noName':'השם של האתר לא מופיע בתעודה.','tls.noDomain':'לשרת עוד אין שם. בשרת: sudo kohai domain השם','tls.noHttps':'השרת עובד בלי HTTPS, אז אין תעודה למסור.',
 'tls.mdns':'ההכרזה ברשת, שבה טלפונים מוצאים את השרת לבד, מתעדכנת בפקודה <code dir="ltr">sudo kohai repair</code> בשרת.','tls.keyInCert':'בקובץ התעודה יש גם מפתח פרטי. בוחרים קובץ שיש בו רק תעודות, ואת המפתח בשדה שלו.','tls.weak':'המפתח קצר מדי (פחות מ-2048 סיביות), והשרת לא יעלה איתו.','tls.notServer':'זו לא תעודה לאתר: היא של רשות אישורים או מיועדת ללקוח.','tls.chain':'השרשרת בקובץ לא מחוברת: כל תעודה צריכה להיות חתומה על ידי זו שאחריה.','tls.load':'השרת לא הצליח לטעון את התעודה והמפתח האלה.','tls.locked':'יותר מדי ניסיונות. מנסים שוב בעוד כמה דקות.','ev.proxyZip':'הורדת הקבצים לפרוקסי','ev.certOrg':'החלפה לתעודה של הארגון ({x})'});
Object.assign(I18N.en,{'tls.k.public':'Public, from Let\'s Encrypt','tls.pubH':'The certificate comes from Let\'s Encrypt and renews by itself, about a month before it ends. Browsers and phones already trust it, and there is nothing to install.','tls.pubCli':'The kind of certificate is changed in the server\'s command line: cert local or cert public.','tls.t':'Certificate and proxy','tls.h':'The certificate the site and the app show, and what a proxy in front of the server needs.',
 'tls.names':'Names in the certificate','tls.until':'Valid until','tls.days':'{n} more days','tls.day1':'1 more day','tls.gone':'expired {n} days ago','tls.kind':'Kind','tls.k.local':"Local, signed by Kohai's root certificate",'tls.k.org':"The organization's",
 'tls.fp':'Fingerprint','tls.url':'The address people open','tls.none':'The server works without HTTPS.',
 'tls.root':'Root certificate','tls.rootH':'Install it on computers and phones that open the site in a browser, and the browser stops warning. The app does not need it.',
 'tls.zip':'Files for the proxy','tls.zipH':"A ZIP with the certificate, its key, settings and a script for nginx, and the steps for Nginx Proxy Manager in NPM.txt. The proxy's address and port are set on the server: <code dir=\"ltr\">sudo kohai proxy ADDRESS</code>.",
 'tls.org':"The organization's certificate",'tls.orgH':"A certificate file and a key file in PEM format, for the site's name. After saving, the server starts again with the new certificate. The local certificate is kept aside, and <code dir=\"ltr\">sudo kohai cert local</code> on the server brings it back.",'tls.proxyWarn':'There is a proxy in front of the server. After the change it needs the new certificate: download the proxy files again and install them, or it will return an error to everyone.','tls.savedProxy':'The certificate was replaced. Now download the proxy files and install them on the proxy.',
 'tls.cert':'Certificate file','tls.key':'Key file','tls.pw':'Your password','tls.pwH':"This step hands out or replaces the certificate's key, so it needs your password again.",
 'tls.go':'Download','tls.save':'Replace the certificate','tls.saved':'The certificate was replaced. The server is starting again, and the page reloads in a few seconds.','tls.savedDev':'The certificate was saved. It is used when the server starts again.',
 'tls.password':'The password is wrong.','tls.badCert':'The certificate file could not be read. It needs a PEM file that starts with BEGIN CERTIFICATE.','tls.badKey':'The key file could not be read. It needs a PEM key.',
 'tls.keyPass':'The key has a passphrase. The server needs a key without one, to start by itself.','tls.mismatch':'The key does not belong to this certificate.','tls.expired':'The certificate is not valid today.',
 'tls.noName':"The site's name is not in the certificate.",'tls.noDomain':'The server has no name yet. On the server: sudo kohai domain NAME','tls.noHttps':'The server works without HTTPS, so there is no certificate to hand out.',
 'tls.mdns':'The network announcement, how phones find the server by themselves, is updated with <code dir="ltr">sudo kohai repair</code> on the server.','tls.keyInCert':'The certificate file holds a private key too. Choose a file with certificates only, and the key in its own field.','tls.weak':'The key is too short (under 2048 bits), and the server would not start with it.','tls.notServer':'This is not a website certificate: it belongs to a certificate authority or is meant for clients.','tls.chain':'The chain in the file is not connected: each certificate must be signed by the next one.','tls.load':'The server could not load this certificate and key.','tls.locked':'Too many tries. Try again in a few minutes.','ev.proxyZip':'Downloaded the proxy files','ev.certOrg':"Switched to the organization's certificate ({x})"});
let TLSI=null;
function tlsLoad(){SRV.api('/api/admin/tls').then(r=>r.json()).then(j=>{TLSI=j;const s=$('tlsSec');if(s)s.outerHTML=tlsSec()}).catch(()=>{})}
function tlsSec(){const j=TLSI;const row=(k,v,ltr)=>`<div class="setrow"><b>${t(k)}</b><span ${ltr?'dir="ltr"':''}>${v}</span></div>`;
 if(!j)return `<section class="panel glass setsec" id="tlsSec"><h4>${ms('verified_user')}${t('tls.t')}</h4><p class="small muted">…</p></section>`;
 if(!j.https)return `<section class="panel glass setsec" id="tlsSec"><h4>${ms('verified_user')}${t('tls.t')}</h4><p class="small muted">${t('tls.none')}</p></section>`;
 /* a public certificate (Let's Encrypt), fetched and renewed by the proxy installed with Kohai: nothing to download or upload here */
 if(j.kind==='public')return `<section class="panel glass setsec" id="tlsSec"><h4>${ms('verified_user')}${t('tls.t')}</h4><p class="small muted" style="margin-top:0">${t('tls.pubH')}</p>
 ${j.url?row('tls.url',esc(j.url),1):''}${row('tls.names',esc((j.names||[]).join(', ')),1)}${row('tls.kind',t('tls.k.public'))}<small class="fhint">${t('tls.pubCli')}</small></section>`;
 return `<section class="panel glass setsec" id="tlsSec"><h4>${ms('verified_user')}${t('tls.t')}</h4><p class="small muted" style="margin-top:0">${t('tls.h')}</p>
 ${j.url?row('tls.url',esc(j.url),1):''}${row('tls.names',esc((j.names||[]).join(', ')),1)}
 ${row('tls.until',`<bdi>${fmt(j.until*1000)}</bdi> · ${j.days<0?t('tls.gone',{n:-j.days}):j.days===1?t('tls.day1'):t('tls.days',{n:j.days})}`)}${row('tls.kind',t('tls.k.'+j.kind))}
 ${row('tls.fp',`<code style="font-size:11.5px;word-break:break-all">${esc(j.fp)}</code>`,1)}
 <div style="display:flex;flex-wrap:wrap;gap:8px;margin-top:12px">
  ${j.root?`<a class="btn sm line" href="/api/admin/tls/root" download="kohai-root.crt">${ms('download')}${t('tls.root')}</a><button class="btn sm line" onclick="certHelp()">${ms('smartphone')}${t('crt.link')}</button>`:''}
  <button class="btn sm line" onclick="tlsZip()">${ms('folder_zip')}${t('tls.zip')}</button>
  <button class="btn sm line" onclick="tlsOrg()">${ms('upload_file')}${t('tls.org')}</button></div>
 ${j.root?`<small class="fhint">${t('tls.rootH')}</small>`:''}<small class="fhint">${t('tls.mdns')}</small></section>`}
siteSettings=(function(prev){return function(){let h=prev();if(typeof SRVON==='function'&&!SRVON())return h;if(!can('admin'))return h;
 if(!TLSI)setTimeout(tlsLoad,0);const i=h.indexOf('<section class="panel glass setsec" id="pxSec">');const sec=tlsSec();
 return i<0?h+sec:h.slice(0,i)+sec+h.slice(i)}})(siteSettings);
const tlsPwField=()=>`<p class="small muted">${t('tls.pwH')}</p><label for="tlsPw">${t('tls.pw')}</label><input id="tlsPw" type="password" autocomplete="current-password" dir="ltr">`;
function tlsErr(k){return t(k)!==k?t(k):t('srv.saveFail')}
function tlsZip(){openModal(`${ms('folder_zip')} ${t('tls.zip')}`,()=>`<p>${t('tls.zipH')}</p>${tlsPwField()}`,()=>{
 const pw=$('tlsPw').value;if(!pw)return fe('tlsPw',t('tls.password'));
 SRV.api('/api/admin/tls/proxy',{method:'POST',body:JSON.stringify({password:pw})}).then(async r=>{
  if(r.ok){const b=await r.blob();const a=document.createElement('a');a.href=URL.createObjectURL(b);a.download='kohai-proxy.zip';document.body.appendChild(a);a.click();a.remove();M=null;renderModal();return}
  let k='srv.saveFail';try{const j=await r.json();k=r.status===403?'tls.password':r.status===429?'tls.locked':(j.error||k)}catch(e){}fe('tlsPw',tlsErr(k))}).catch(()=>fe('tlsPw',t('srv.offline')));
 return false});M.yes=t('tls.go');renderModal()}
function tlsOrg(){openModal(`${ms('upload_file')} ${t('tls.org')}`,()=>`<p>${t('tls.orgH')}</p>
 <label for="tlsC">${t('tls.cert')}</label><input id="tlsC" type="file" accept=".pem,.crt,.cer">
 <label for="tlsK">${t('tls.key')}</label><input id="tlsK" type="file" accept=".pem,.key">${tlsPwField()}${(D.org.proxyIps||'').trim()?`<div class="warnbox" style="margin-top:10px">${ms('warning',1)}<span>${t('tls.proxyWarn')}</span></div>`:''}`,()=>{
 const fc=$('tlsC').files[0],fk=$('tlsK').files[0],pw=$('tlsPw').value;
 if(!fc)return fe('tlsC',t('tls.badCert'));if(!fk)return fe('tlsK',t('tls.badKey'));if(!pw)return fe('tlsPw',t('tls.password'));
 Promise.all([fc.text(),fk.text()]).then(([cert,key])=>SRV.api('/api/admin/tls/cert',{method:'POST',body:JSON.stringify({cert,key,password:pw})})).then(async r=>{
  let j={};try{j=await r.json()}catch(e){}
  if(r.ok&&j.ok){M=null;renderModal();toast(t(j.proxy?'tls.savedProxy':j.restart?'tls.saved':'tls.savedDev'));if(j.restart&&!j.proxy)setTimeout(()=>location.reload(),8000);else if(j.proxy)setTimeout(()=>{TLSI=null;tlsLoad();tlsZip()},j.restart?9000:300);else{TLSI=null;tlsLoad()}return}
  const k=r.status===403?'tls.password':r.status===429?'tls.locked':(j.error||'srv.saveFail');const f={'tls.keyInCert':'tlsC','tls.notServer':'tlsC','tls.chain':'tlsC','tls.weak':'tlsK','tls.load':'tlsC','tls.badCert':'tlsC','tls.expired':'tlsC','tls.noName':'tlsC','tls.badKey':'tlsK','tls.keyPass':'tlsK','tls.mismatch':'tlsK'}[k]||'tlsPw';fe(f,tlsErr(k))
 }).catch(()=>fe('tlsPw',t('srv.offline')));return false});M.yes=t('tls.save');renderModal()}
/* neutral Hebrew, the rest */
Object.assign(I18N.he,{"ev.accept": "סימון תשובה שעבדה ב\"{x}\"", "ev.backupNow": "גיבוי ידני", "ev.catSet": "העברה של {x} לקטגוריה {c}", "ev.declined": "סירוב להזמנה: {x}", "ev.drillSet": "שיוך התרגול {x}", "ev.drillTry": "ניסיון בתרגול {x}: {n}", "ev.fixed": "סימון שהתקלה נפתרה: {x}", "ev.linked": "הצטרפות לארגון: {x}", "ev.mentorSet": "קביעת חונך ל{user}: {x}", "ev.offPub": "עזיבת הארגון, עם החשבון הציבורי: {x}", "ev.packLoad": "טעינת חבילת התוכן {x}", "ev.pubLink": "קישור החשבון הציבורי {x}", "ev.pubUnlink": "ניתוק החשבון הציבורי {x}", "ev.restoreStart": "התחלת שחזור מגיבוי", "ev.revOk": "סימון שהפרסום תקין: {x}", "ev.startPath": "התחלת חפיפה ל{user}", "ev.stopPath": "עצירת החפיפה של {user}", "ev.task": "משימה שהסתיימה: {user}, \"{x}\"", "ev.toOrg": "מעבר לחשבון בארגון: {x}", "ev.toPub": "מעבר לחשבון הציבורי: {x}", "nts.accepted": "התשובה שלך ב\"{x}\" סומנה כזו שעבדה ({n})", "nts.comment": "תגובה חדשה מ{n} על \"{x}\"", "nts.reviewReply": "תגובה מ{n} על התשובה שלך ב-\"{x}\"", "r9.op.quiz": "בוחן:", "acc.linkLead": "לחשבון הציבורי יש שם, מייל וסיסמה משלו, והוא נשאר שלך גם אחרי עזיבת הארגון. אחרי הקישור, הכפתור \"ציבורי\" בפס העליון מעביר אליו, והכפתור \"ארגון\" מחזיר לכאן.", "acc.mailH": "מייל פרטי, לא של העבודה. כך החשבון נשאר שלך גם אחרי עזיבת הארגון.", "link.keep": "אחרי עזיבת הארגון, החשבון חוזר להיות ציבורי.", "lv.body": "מה שנכתב כאן יימחק ביציאה מהעמוד עכשיו.", "lv.reviewNone": "אין היום שאלות לחזרה. מה שמסתיים בחפיפה יחזור לכאן מחר.", "lv.teachLead": "מה שנכתב כאן נשאר לעובד הבא, וזו גם דרך טובה לבדוק את ההבנה.", "pe.usedBy": "{n} עובדים בחפיפה עכשיו. פריט שיוסר ייעלם גם מהמסלול שלהם.", "pv.activityH": "כשזה כבוי, הפרסומים שלך עדיין גלויים, אבל הפרופיל לא מציג רשימה שלהם.", "pv.photoH": "כשזה כבוי, ברשת הציבורית מופיעה האות הראשונה של השם שלך במקום התמונה.", "r9.a11yH": "נשמר בחשבון שלך, ועובד בכל מכשיר שנכנסים ממנו.", "srv.signedOut": "החיבור נותק. השינוי שמור בדפדפן, ויישלח אחרי הכניסה הבאה.", "saved.emptyRecent": "פרסומים שנפתחו יופיעו כאן.", "set.qrBaseH": "כשהשדה ריק, המערכת משתמשת בכתובת של העמוד הזה. עדיף לכתוב את הכתובת של השרת, כדי שטלפון שסורק את הקוד יגיע אליו.", "smtp.passSet": "יש סיסמה שמורה. כשהשדה ריק, היא לא משתנה.", "srv.siteH": "משמשת לקישורים ולקודי QR. כשהשדה ריק, המערכת משתמשת בכתובת של העמוד הזה, וייתכן שטלפון לא יצליח לפתוח אותה."});
/* the log: a few more parts by name, and a post taken out of the recycle bin reads as a restore */
Object.assign(PARTN.he,{accept:'תשובה שעבדה',paths:'מסלולי חפיפה',reviews:'בדיקת תשובות',pextra:'פריטים אישיים בחפיפה'});
Object.assign(PARTN.en,{accept:'the answer that worked',paths:'onboarding paths',reviews:'answer checks',pextra:'personal onboarding items'});
Object.assign(I18N.he,{'r9.trashOut':'החזרה מסל המחזור'});Object.assign(I18N.en,{'r9.trashOut':'Restored from the recycle bin'});
if(typeof r9LogText==='function'){const _lt6=r9LogText;r9LogText=function(e){const v=(e&&e.vars)||{};
 if(e&&e.key==='ev.change'&&v.k==='trash'&&(v.op==='remove'||v.op==='del'))return t('r9.trashOut');return _lt6(e)}}
/* ================= an empty text place and "save": not saved, and the place says so
   One rule for every save on the site: a field marked required, or a form whose text fields are all empty.
   Fields that may stay empty (a phone, a note) keep working when something else in the form is filled. ========= */
Object.assign(I18N.he,{'need.fill':'צריך למלא את השדה לפני השמירה.'});Object.assign(I18N.en,{'need.fill':'Fill in the field before saving.'});
/* places whose empty value means something (no proxy, the page's own address, no public network) */
const NEED_OPT=new Set(['pxIps','oQr','pnUrl','pU','np-lT','np-lU','tagIn']);
(function(){
 const isSave=b=>{if(!b||b.disabled)return false;const oc=b.getAttribute('onclick')||'';if(/^\s*(publish|approve|approvePost|markItem|r22Review|actCard|dbAcceptWrong|addAssign|r9SendSample|tlsOrg|pickFile|r21Import|lvPost|ppPub)\(/.test(oc))return false;/* publishing checks its own fields; the empty optional link fields beside it stopped every post */if(/closeModal\(\)|cancel|Cancel/.test(oc)&&!/modalSave/.test(oc))return false;
  if(/modalSave\(\)/.test(oc))return true;const ic=b.querySelector('.ms');return !!(ic&&/^(save|send|publish|check|done|add|upload_file)$/.test(ic.textContent.trim()))};
 const textFields=box=>[...box.querySelectorAll('input:not([type]),input[type=text],input[type=email],input[type=url],input[type=password],input[type=search],input[type=tel],textarea')]
  .filter(i=>!i.readOnly&&!i.disabled&&i.offsetParent!==null&&!i.closest('[data-optional]')&&i.type!=='hidden'&&!NEED_OPT.has(i.id)&&!/optional|לא חובה/i.test(i.placeholder||''));
 document.addEventListener('click',e=>{const b=e.target.closest&&e.target.closest('button');if(!isSave(b))return;
  /* only what belongs to this button: the nearest group around the
     button that holds text fields, climbing no further than the modal or the section it sits in */
  const stop=b.closest('#modal .sheet, .setsec, .panel, form, .card');if(!stop)return;let box=b.parentElement,f=[];
  while(box){f=textFields(box);if(f.length||box===stop)break;box=box.parentElement}if(!f.length)return;
  const req=f.filter(i=>i.required&&!i.value.trim());const empty=f.filter(i=>!i.value.trim());
  /* a settings section's "save" may clear its texts on purpose (about, privacy contact, mail server): there only a
     field marked required stops it. Adding, sending, publishing and dialogs need something written. */
  const ic=(b.querySelector('.ms')||{}).textContent||'';const clearOk=!!b.closest('.setsec')&&ic.trim()==='save'&&!b.closest('#modal');
  /* a choice made in a list that starts empty is something written: deleting someone's post with a
     reason and no note was stopped as an empty form */
  const picked=[...(box||stop).querySelectorAll('select')].some(x=>x.offsetParent!==null&&x.value!==''&&x.options.length&&x.options[0].value==='');
  const bad=req.length?req:(!clearOk&&!picked&&empty.length===f.length?empty:[]);if(!bad.length)return;
  e.preventDefault();e.stopImmediatePropagation();
  needFill(bad[0])},true)})();
function needFill(i){if(!i)return;i.setAttribute('aria-invalid','true');i.focus();
 let h=i.parentElement.querySelector('.needfill');if(!h){h=document.createElement('small');h.className='fhint needfill';h.style.color='var(--danger,#c0392b)';h.setAttribute('role','alert');i.insertAdjacentElement('afterend',h)}
 h.textContent=t('need.fill');i.addEventListener('input',()=>{i.removeAttribute('aria-invalid');h.remove()},{once:true});
 if(typeof toast==='function')toast(t('need.fill'))}
/* the comment and the answer boxes ignored an empty send without a word */
if(typeof addComment==='function'){const _ac=addComment;addComment=function(id,el){if(el&&!String(el.value||'').trim())return needFill(el);return _ac.apply(this,arguments)}}
if(typeof addAnswer==='function'){const _aa=addAnswer;addAnswer=function(pid){const el=$('ansT');if(el&&!el.value.trim())return needFill(el);return _aa.apply(this,arguments)}}
/* the top bar.
   On an inner page the back button opens the row, where the menu button stands on the main page, then
   the mark with the name and the organization, then the icons at the far end. The organization line stays on a phone
   too, cut with "…" when it is long. */
(function(){const s=document.createElement('style');s.textContent=`
html body .pagebar .backbtn{order:-1;margin-inline-start:0!important;margin-inline-end:4px}
html body .pagebar .brand{min-width:0;flex:1 1 auto}
html body .pagebar .brand+.backbtn+span{display:none}
html body .pagebar .pgme{order:2}
html body .topbar .brand>div{min-width:0}
html body .topbar .brand small{display:block!important;max-width:min(160px,40vw);overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
html body .topbar .brand b{display:block;white-space:nowrap}
@media (max-width:560px){html body .pagebar{flex-wrap:nowrap}html body .pagebar:has(.pagetabs){flex-wrap:wrap}
 html body .topbar .brand{gap:8px}html body .topbar .brand .vlogo-img{width:34px!important;height:34px!important}}
@media (max-width:380px){html body .topbar .brand small{max-width:28vw}}
`;document.head.appendChild(s)})();
/* the side menu's title: the mark, Kohai and the organization under it, as in the top bar */
openDrawer=(function(prev){return function(){const r=prev.apply(this,arguments);try{if(M&&me()&&D&&D.org&&M.title.indexOf('drorg')<0){
 M.title=`<span class="drt">${M.title}<small class="drorg">${esc(isOrgAcc(me())?nm(D.org.name):t('pub.title'))}</small></span>`;renderModal()}}catch(e){}return r}})(openDrawer);
(function(){const s=document.createElement('style');s.textContent='.drt{display:inline-grid;grid-template-columns:auto 1fr;column-gap:10px;align-items:center;line-height:1.2}.drt img{grid-row:1/3}.drt .drorg{grid-column:2;font-size:12px;font-weight:500;color:var(--muted)}';document.head.appendChild(s)})();
/* ---------- the readiness list ("Set it up" opened the top of the settings page, and the word
   was odd. The button is now "Go to the setting", and the page it opens scrolls to that part, marks it for a moment
   and puts the cursor in its first field. */
document.addEventListener('click',e=>{const a=e.target.closest&&e.target.closest('a');if(!a)return;
 try{if(a.closest('.pagetabs'))sessionStorage.setItem('inf.tabnav','1');const k=a.getAttribute('data-rd');if(k)sessionStorage.setItem('inf.goto',k)}catch(x){}},true);
const RD_AT={mail:'ms:mail',backup:'ms:backup',backupPass:'#bkEnc',cert:'#tlsSec',address:'ms:language',privacy:'ms:privacy_tip',
 a11y:'#axSet',app:'#r15mdm',admin2:'.addbtn,.r9add,button.btn',people:'.addbtn,.r9add,button.btn',units:'section',path:'section'};
function rdFind(k){const w=RD_AT[k];if(!w)return null;
 if(w.startsWith('ms:'))return [...document.querySelectorAll('#root section h4 .ms, #root section h4 .material-symbols-rounded')].map(x=>x.textContent.trim()===w.slice(3)?x.closest('section'):null).find(Boolean)||null;
 return document.querySelector('#root main '+w.split(',').join(', #root main '))||document.querySelector(w)}
function rdJump(){let k=null;try{k=sessionStorage.getItem('inf.goto')}catch(e){}if(!k)return;let n=0;
 const tryIt=()=>{const el=rdFind(k);if(!el){if(++n<20)setTimeout(tryIt,150);else try{sessionStorage.removeItem('inf.goto')}catch(e){}return}
  try{sessionStorage.removeItem('inf.goto');sessionStorage.removeItem('inf.scrollRet')}catch(e){}
  const sec=el.closest('section')||el;sec.scrollIntoView({block:'start',behavior:'smooth'});sec.classList.add('rdhit');setTimeout(()=>sec.classList.remove('rdhit'),2400);
  const f=sec.querySelector('input:not([type=hidden]):not([disabled]),textarea,select');if(f&&!matchMedia('(pointer:coarse)').matches)setTimeout(()=>{try{f.focus({preventScroll:true})}catch(e){}},500)};
 setTimeout(tryIt,120)}
render=(function(prev){return function(){const r=prev.apply(this,arguments);rdJump();return r}})(render);
(function(){const s=document.createElement('style');s.textContent='@keyframes rdhit{0%,60%{box-shadow:0 0 0 3px var(--primary)}100%{box-shadow:0 0 0 0 transparent}}#root .rdhit{animation:rdhit 2.4s ease-out;scroll-margin-top:90px}#root section{scroll-margin-top:90px}';document.head.appendChild(s)})();
Object.assign(I18N.he,{'rd.go':'להגדרה'});Object.assign(I18N.en,{'rd.go':'Go to the setting'});
/* the overview had empty space (readiness is long and stood in a row beside the short usage card,
   and each later row was as tall as its tallest card. Now every card of the page flows in two columns, one under the
   other, each as tall as its own content. */
(function(){const s=document.createElement('style');s.textContent=`
@media (min-width:900px){
 #root main:has(>.r21grid){columns:2 440px;column-gap:14px}
 #root main:has(>.r21grid)>*:not(.r21grid):not(.r9ov){column-span:all}
 #root main:has(>.r21grid) :is(.r21grid,.r9ov,.ovgrid,#r9rev){display:contents!important}
 #root main:has(>.r21grid) :is(.r21grid,.r9ov,.ovgrid)>section,#root main:has(>.r21grid) #r9rev>.panel{break-inside:avoid;display:block;width:100%;margin:0 0 14px!important;height:auto!important}
}`;document.head.appendChild(s)})();
/* the page title first, then the cards (readiness used to come above the title "Overview") */
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{const m=document.querySelector('#root main'),g=m&&m.querySelector(':scope>.r21grid'),d=m&&m.querySelector(':scope>.dtop');
 if(g&&d&&g.compareDocumentPosition(d)&Node.DOCUMENT_POSITION_FOLLOWING)m.insertBefore(d,g);
 if(g&&d)m.querySelectorAll(':scope>.r9ov>p').forEach(x=>m.insertBefore(x,g))/* the page's lead line under the title */}catch(e){}return r}})(render);
/* cards side by side keep their own height: no card stretched to its neighbour with empty space inside
   */
(function(){const s=document.createElement('style');s.textContent='#root main :is(.grid2,.ovgrid,.ab-cols,.r21grid,.setgrid){align-items:start!important}#root main :is(.grid2,.ovgrid,.ab-cols)>.panel{align-self:start;height:auto!important}';document.head.appendChild(s)})();
Object.assign(I18N.he,{'rd.appH':'מעלים את קובץ האפליקציה לשרת בפקודה sudo kohai app FILE.apk. משם העובדים מורידים אותה בעמוד ‎/app ובקישור שבמייל הברוכים הבאים.'});
Object.assign(I18N.en,{'rd.appH':'Put the app file on the server with sudo kohai app FILE.apk. People then download it from the /app page and the link in the welcome email.'});
(function(){const s=document.createElement('style');s.textContent='a[data-rd="app"]{display:none}';document.head.appendChild(s)})();/* the app file has no page to set it: the line says the command */
/* ---------- the activity log (no counts and no numbers in the lead, each action on its own line
   said in a few more words, and "System" lined up in the "Who" column like the names (a name in English was set
   left to right in its cell, so the column looked crooked). */
Object.assign(I18N.he,{'r27.logLead':'כל פעולה נשמרת בשרת ביומן חתום, בשורה משלה.','r27.from':'מהכתובת {ip}',
 'ev.login':'כניסה לחשבון עם שם משתמש וסיסמה','ev.logout':'יציאה מהחשבון','ev.loginFail':'ניסיון כניסה שנכשל לחשבון "{user}"',
 'ev.mfaSent':'נשלח במייל קוד לאימות הדו-שלבי','ev.mfaFail':'הוזן קוד שגוי באימות הדו-שלבי','ev.mailTest':'נשלח מייל בדיקה לכתובת {x}',
 'ev.backup':'נשמר גיבוי של המערכת בקובץ {x}','ev.backupNow':'הופעל גיבוי ידני מעמוד ההגדרות','ev.backupFail':'הגיבוי נכשל: {x}',
 'ev.install':'המערכת הותקנה בשרת','ev.sample':'נוסף או עודכן התוכן לדוגמה (מדריכים, תקלות ומסלול חפיפה)','ev.pw':'הסיסמה של החשבון הוחלפה',
 'ev.lock':'החשבון "{user}" ננעל ל-15 דקות אחרי ניסיונות כניסה שנכשלו','ev.reset':'הסיסמה של {x} אופסה, ונשלחה לו סיסמה זמנית',
 'ev.proxyZip':'הורדו קובצי ההגדרה לפרוקסי','ev.certOrg':'השרת עבר לתעודה של הארגון ({x})'});
Object.assign(I18N.en,{'r27.logLead':'Every action is kept on the server in a signed log, on a line of its own.','r27.from':'from {ip}',
 'ev.login':'Signed in with username and password','ev.logout':'Signed out of the account','ev.loginFail':'A failed sign-in to the account "{user}"',
 'ev.mfaSent':'A two-step sign-in code was sent by email','ev.mfaFail':'A wrong code was entered in the two-step sign-in','ev.mailTest':'A test email was sent to {x}',
 'ev.backup':'A backup of the system was saved as {x}','ev.backupNow':'A backup was started by hand from the settings','ev.backupFail':'The backup failed: {x}',
 'ev.install':'The system was installed on the server','ev.sample':'The sample content was added or updated (guides, issues and an onboarding path)','ev.pw':'The account password was changed',
 'ev.lock':'The account "{user}" was locked for 15 minutes after failed sign-ins','ev.reset':'The password of {x} was reset, and a temporary one was sent',
 'ev.proxyZip':'The proxy setup files were downloaded','ev.certOrg':'The server moved to the organization\'s certificate ({x})'});
const R27_IP=new Set(['ev.login','ev.loginFail','ev.mfaFail','ev.mfaSent','ev.lock','ev.logout']);
siteLog=function(){const lim=Date.now()-O('logDays')*864e5;const all=D.audit||[];
 const ui=all.filter(e=>e.vars&&e.vars.ui);
 const src=all.filter(e=>e.ts>=lim&&!(e.key==='ev.change'&&typeof R9_HIDE!=='undefined'&&R9_HIDE.has((e.vars||{}).k))&&!(e.key==='ev.change'&&ui.some(x=>x.actor===e.actor&&Math.abs(x.ts-e.ts)<4000))).slice().reverse();
 const row=e=>`<tr><td class="small muted num" style="white-space:nowrap">${fmt(e.ts)}</td><td>${e.actor?`<bdi>${esc(e.actor)}</bdi>`:`<span class="muted">${t('log.system')}</span>`}</td><td>${r9LogText(e)}${e.ip&&R27_IP.has(e.key)?` <span class="small muted">${t('r27.from',{ip:'\u0001'}).replace('\u0001',`<bdi dir="ltr">${esc(e.ip)}</bdi>`)}</span>`:''}${r27Dev(e)}</td></tr>`;
 return dtop(t('side.log'))+`<p class="small muted" style="margin-bottom:8px">${t('r27.logLead')}</p><div class="panel r9log">${src.length?`<table><tr><th>${t('log.when')}</th><th>${t('log.who')}</th><th>${t('log.what')}</th></tr>${src.map(row).join('')}</table>`:`<p class="muted">${t('log.empty')}</p>`}</div>`};
/* ================= UI audit (one pass over every page, width, look and language) ================= */
/* a column of a grid kept the width of its longest line, so on a phone the question page was 30-50 points wider than
   the screen and slid sideways (found at 320-430 wide): a grid's items may shrink below their content */
(function(){const s=document.createElement('style');s.textContent=`#root :is(.pagegrid,.layout,.grid,.grid2,.ab-cols,.abgrid,.ab-list,.pathtop,.mailgrid,.featured,.stages3,.qw,.actcols,.r9mk,.ovgrid,.setgrid)>*{min-width:0}`;document.head.appendChild(s)})();
/* About, "who is behind Kohai": the paragraphs stopped at 74 characters, half the card on a wide screen, from when the
   logo stood beside them. They now take the card's width. */
(function(){const s=document.createElement('style');s.textContent=`html body .vclmain>p,html body .vclfacts dl,html body .vclpr{max-width:none}`;document.head.appendChild(s)})();
/* the side column that stays in view (QR sticker preview, the post's side column). It was a box of its own that
   scrolled inside itself and held the wheel (overscroll contain), and it stuck 92 points from the top under a bar that
   is 107 tall with its tabs, so its end was cut and the page did not move while the pointer was over it.
   Now it is part of the page: it stays under the bar while it fits the
   window, and when it is taller it moves with the page until its end shows, then stays. */
(function(){const s=document.createElement('style');s.textContent=`html body .qw-prev,html body:not(.appmode) .prail{max-height:none!important;overflow:visible!important;overscroll-behavior:auto!important}`;document.head.appendChild(s)})();
function stickFit(){document.querySelectorAll('#root .qw-prev,#root .prail').forEach(el=>{
 if(getComputedStyle(el).position!=='sticky'){el.style.removeProperty('top');return}
 const bar=document.querySelector('#root .pagebar,#root .topbar');const bc=bar&&getComputedStyle(bar);
 const bh=bar&&/(sticky|fixed)/.test(bc.position)?bar.getBoundingClientRect().height:0;const want=Math.round(bh+14);const h=el.offsetHeight;
 el.style.setProperty('top',(h+want+14>innerHeight?Math.min(want,innerHeight-h-14):want)+'px','important')})}
(function(){let ro=null;const watch=()=>{try{stickFit();if(!window.ResizeObserver)return;if(ro)ro.disconnect();ro=new ResizeObserver(()=>stickFit());
 document.querySelectorAll('#root .qw-prev,#root .prail,#root .pagebar,#root .topbar').forEach(e=>ro.observe(e))}catch(e){}};
 const pr=render;render=function(){const r=pr.apply(this,arguments);watch();return r};addEventListener('resize',()=>stickFit())})();
/* ---------- menus and windows.
   Windows and the side menu appeared and vanished in one frame. They now open with a short fade and rise (the menu
   slides in from its own side: the right in Hebrew, the left in English) and close with a shorter fade: a copy of the
   closing window fades out over the page, so the real one is already closed and a new window can open at once.
   With "reduce motion" in the system or the accessibility menu nothing moves. While a window is open the page behind
   does not scroll, and the space of the scroll bar stays, so nothing jumps sideways. */
(function(){const s=document.createElement('style');s.textContent=`
html{scrollbar-gutter:stable}
html:has(#modal:not([hidden])){overflow:hidden}
#modal,#modal .sheet{overscroll-behavior:contain}
@keyframes kmBack{from{background-color:rgba(0,0,0,0)}}
@keyframes kmPop{from{opacity:0;transform:translateY(10px) scale(.97)}}
@keyframes kmDrawL{from{transform:translateX(-100%)}}
@keyframes kmDrawR{from{transform:translateX(100%)}}
@keyframes kmOut{to{opacity:0}}
@keyframes kmPopOut{to{opacity:0;transform:translateY(6px) scale(.98)}}
@keyframes kmAx{from{opacity:0;transform:translateY(8px) scale(.97)}}
@media (prefers-reduced-motion:no-preference){
 html:not(.a-rm) #modal:not([hidden]){animation:kmBack .2s cubic-bezier(.23,1,.32,1)}
 html:not(.a-rm) #modal:not([hidden])>.sheet{animation:kmPop .22s cubic-bezier(.23,1,.32,1)}
 html:not(.a-rm) #modal:not([hidden])>.sheet.drawer-sheet{animation:kmDrawL .26s cubic-bezier(.32,.72,0,1)}
 html:not(.a-rm) #modal:not([hidden])>.sheet.drawer-sheet:dir(rtl){animation-name:kmDrawR}
 html:not(.a-rm) .mghost{animation:kmOut .16s ease-out forwards}
 html:not(.a-rm) .mghost>.sheet{animation:kmPopOut .16s ease-out forwards}
 html:not(.a-rm) .mghost>.sheet.drawer-sheet{animation:kmDrawL .2s cubic-bezier(.4,0,1,1) reverse forwards}
 html:not(.a-rm) .mghost>.sheet.drawer-sheet:dir(rtl){animation-name:kmDrawR}
 html:not(.a-rm) #axPanel:not([hidden]){animation:kmAx .2s cubic-bezier(.23,1,.32,1);transform-origin:bottom var(--ax-side,left)}
}
.mghost{pointer-events:none!important;z-index:61!important}
.navb,.drawer .navb{min-height:44px}
.r20x{width:44px;height:44px}`;document.head.appendChild(s)})();
function kmMotion(){return matchMedia('(prefers-reduced-motion:no-preference)').matches&&!document.documentElement.classList.contains('a-rm')}
function kmGhost(src){try{if(!src||src.hidden||!kmMotion())return;const g=src.cloneNode(true);g.removeAttribute('id');g.querySelectorAll('[id]').forEach(e=>e.removeAttribute('id'));
 g.classList.add('mghost');g.setAttribute('aria-hidden','true');g.inert=true;const sh=g.querySelector('.sheet'),os=src.querySelector('.sheet');if(sh&&os)sh.scrollTop=os.scrollTop;
 (src.parentElement||document.body).appendChild(g);setTimeout(()=>g.remove(),260)}catch(e){}}
/* focus: the window takes the focus when it opens (screen readers say its title), Tab stays inside it, and closing
   returns the focus to the button that opened it */
let KM_BACK=null;
openModal=(function(prev){return function(){const m=$('modal');const was=m&&!m.hidden;if(!was)KM_BACK=document.activeElement;const r=prev.apply(this,arguments);
 try{const sh=document.querySelector('#modal .sheet');if(sh){sh.setAttribute('role','dialog');sh.setAttribute('aria-modal','true');sh.setAttribute('aria-labelledby','mTitle');sh.tabIndex=-1;
  if(!was&&!sh.contains(document.activeElement))setTimeout(()=>{if(!sh.isConnected||sh.contains(document.activeElement))return;const f=matchMedia('(pointer:coarse)').matches?null:sh.querySelector('#mBody input:not([type=hidden]):not([disabled]),#mBody textarea,#mBody select');(f||sh).focus({preventScroll:true})},30)}}catch(e){}return r}})(openModal);
closeModal=(function(prev){return function(){const m=$('modal');kmGhost(m);const r=prev.apply(this,arguments);
 try{if(m&&m.hidden&&KM_BACK&&KM_BACK.isConnected&&KM_BACK.focus&&!M){KM_BACK.focus({preventScroll:true});KM_BACK=null}}catch(e){}return r}})(closeModal);
/* a save redraws the whole page, which removed the window without the closing fade */
render=(function(prev){return function(){const m=$('modal');const open=m&&!m.hidden;const g=open&&kmMotion()?m.cloneNode(true):null;const r=prev.apply(this,arguments);
 try{const n=$('modal');if(g&&(!n||n.hidden)){g.hidden=false;const tmp=document.createElement('div');(n&&n.parentElement||document.body).appendChild(tmp);tmp.replaceWith(g);g.id='';g.querySelectorAll('[id]').forEach(e=>e.removeAttribute('id'));g.classList.add('mghost');g.setAttribute('aria-hidden','true');g.inert=true;setTimeout(()=>g.remove(),260)}}catch(e){}return r}})(render);
document.addEventListener('keydown',e=>{if(e.key!=='Tab'||!M)return;const sh=document.querySelector('#modal:not([hidden]) .sheet');if(!sh)return;
 const f=[...sh.querySelectorAll('a[href],button:not([disabled]),input:not([disabled]):not([type=hidden]),select:not([disabled]),textarea:not([disabled]),[tabindex]:not([tabindex="-1"])')].filter(x=>x.offsetParent!==null);if(!f.length)return;
 const a=document.activeElement;if(e.shiftKey&&(a===f[0]||a===sh)){e.preventDefault();f[f.length-1].focus()}else if(!e.shiftKey&&a===f[f.length-1]){e.preventDefault();f[0].focus()}
 else if(!sh.contains(a)){e.preventDefault();f[0].focus()}});
/* the accessibility menu closes on a tap outside it, like the other menus */
document.addEventListener('pointerdown',e=>{try{if(typeof AX!=='undefined'&&AX&&!e.target.closest('#axPanel,#axBtn,.r20ax'))axToggle(false)}catch(x){}});
/* the side menu: it stopped 32 points above the bottom with the bottom bar showing under it, its round corners were on
   the screen's edge in Hebrew, and its close button was lost when the menu's title was redrawn with the organization */
(function(){const s=document.createElement('style');s.textContent=`html body #modal .sheet.drawer-sheet{height:100dvh;max-height:100dvh!important;border-radius:0;border-start-end-radius:var(--r);border-end-end-radius:var(--r)}`;document.head.appendChild(s)})();
renderModal=(function(prev){return function(){const r=prev.apply(this,arguments);try{const tt=$('mTitle');if(M&&M.r20menu&&tt&&!tt.querySelector('.r20x'))tt.insertAdjacentHTML('beforeend',`<button type="button" class="r20x" aria-label="${t('common.close')}" onclick="r20closeMenu()">${ms('close')}</button>`)}catch(e){}return r}})(renderModal);
(function(){const s=document.createElement('style');s.textContent=`#modal .sheet:focus{outline:none}`;document.head.appendChild(s)})();/* the window holds the focus only for screen readers; no ring around the whole window */
/* ---------- sign-in: an 8-character password and two-step sign-in. He set two-step to "each
   person chooses", pressed "8" and got a refusal that spoke about turning two-step off. The rule stays (NIST: 8 is
   enough only with a second factor for everyone). The 8 now says it needs two-step for everyone, looks unavailable
   until then, and pressing it offers the one step that makes it possible: two-step for everyone and 8 together.
   The other way, two-step lowered below "everyone" while the length is 8, offers raising the length to 10. */
Object.assign(I18N.he,{'set.pw8':'8, כשהאימות חובה לכולם','srv.pwMin8':'סיסמה של 8 תווים מותרת רק כשהאימות הדו-שלבי חובה לכולם.',
 'pw8.t':'סיסמה של 8 תווים','pw8.p':'סיסמה של 8 תווים מספיקה רק כשכולם נכנסים גם עם קוד במייל. אפשר להפעיל את זה לכולם ולקבוע 8 בפעם אחת.','pw8.yes':'להפעיל אימות לכולם ולקבוע 8',
 'pw10.t':'אימות דו-שלבי','pw10.p':'כשהאימות לא חובה לכולם, הסיסמה צריכה להיות באורך 10 תווים לפחות. אפשר להעלות את האורך ל-10 ולשנות את האימות בפעם אחת.','pw10.yes':'להעלות ל-10 ולשנות',
 'mfa.pwNote':'סיסמה קצרה מ-10 תווים מותרת רק כשהאימות הדו-שלבי חובה לכולם.'});
Object.assign(I18N.en,{'set.pw8':'8, when two-step is required for everyone','srv.pwMin8':'An 8-character password is allowed only while two-step sign-in is required for everyone.',
 'pw8.t':'An 8-character password','pw8.p':'8 characters are enough only when everyone also signs in with a code by email. You can turn that on for everyone and set 8 in one step.','pw8.yes':'Require two-step for everyone and set 8',
 'pw10.t':'Two-step sign-in','pw10.p':'When two-step is not required for everyone, passwords need at least 10 characters. You can raise the length to 10 and change two-step in one step.','pw10.yes':'Raise to 10 and change',
 'mfa.pwNote':'Passwords shorter than 10 characters are allowed only while two-step sign-in is required for everyone.'});
setOrg=(function(prev){return function(k,v){
 if(k==='pwMin'&&+v<10&&O('mfa')!=='all'){openModal(`${ms('lock')} ${t('pw8.t')}`,()=>`<p>${t('pw8.p')}</p>`,()=>{D.org.mfa='all';D.org.pwMin=+v;log('ev.orgSet',{x:t('set.k.pwMin')});return true});M.yes=t('pw8.yes');renderModal();return}
 if(k==='mfa'&&v!=='all'&&(+O('pwMin')||10)<10){openModal(`${ms('lock')} ${t('pw10.t')}`,()=>`<p>${t('pw10.p')}</p>`,()=>{D.org.pwMin=10;D.org.mfa=v;log('ev.orgSet',{x:t('set.k.mfa')});return true});M.yes=t('pw10.yes');renderModal();return}
 return prev.apply(this,arguments)}})(setOrg);
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{if(S.site==='settings'){document.querySelectorAll('#root .seg button[onclick="setOrg(\'pwMin\',8)"]').forEach(b=>{const off=O('mfa')!=='all'&&!b.classList.contains('on');b.classList.toggle('needmfa',off);if(off)b.setAttribute('aria-disabled','true');else b.removeAttribute('aria-disabled')})}}catch(e){}return r}})(render);
(function(){const s=document.createElement('style');s.textContent=`#root .seg button.needmfa{opacity:.55;border-style:dashed}`;document.head.appendChild(s)})();
/* ---------- texts that start from nowhere (the public network section opened with a box of
   definitions ("what is", "why", "how") before saying what the setting does. Now one line says it, and one more says
   what stays private; the field keeps its short hint. */
Object.assign(I18N.he,{'pn.lead':'רשות: חיבור הארגון לשרת Kohai ציבורי, שבו אנשים מארגונים שונים משתפים מדריכים ופתרונות שאין בהם שום דבר סודי.',
 'pn.lead2':'שום דבר מהארגון לא עובר לשם. כל עובד מקשר בפרופיל חשבון ציבורי משלו, ומפרסם שם רק מה שהוא בוחר.','pn.urlH':'כשהשדה ריק, אין מעבר לרשת הציבורית.'});
Object.assign(I18N.en,{'pn.lead':'Optional: connect the organization to a public Kohai server, where people from different organizations share guides and fixes with nothing confidential in them.',
 'pn.lead2':'Nothing from the organization goes there. Each person links a public account of their own in the profile, and posts there only what they choose.','pn.urlH':'When the field is empty, there is no way to the public network.'});
siteSettings=(function(prev){return function(){const h=prev.apply(this,arguments);return h.replace(/<div class="r22pn">[\s\S]*?<\/div>/,`<div class="r22pn"><p>${t('pn.lead')}</p><p>${t('pn.lead2')}</p></div>`)}})(siteSettings);
(function(){const s=document.createElement('style');s.textContent=`html body .r22pn{background:none;padding:0;margin:0 0 12px;font-size:14px}html body #pnUrl-err:empty{display:none}`;document.head.appendChild(s)})();
/* the note under two-step sign-in repeated the password rule and, in the two columns of the section, stood over the
   password length as if it belonged there; the "8" choice now says it. The warning stays when the two disagree. */
siteSettings=(function(prev){return function(){const h=prev.apply(this,arguments);return h.replace(`<p class="small muted" style="margin:4px 0 0">${t('mfa.pwNote')}</p>`,'')}})(siteSettings);
/* people: the role and where it applies ran together ("מנהל מערכת כל הארגון") */
(function(){const s=document.createElement('style');s.textContent=`#root td.small>div>span.muted:not(:first-child)::before{content:", "}`;document.head.appendChild(s)})();
/* every settings section opens with one line that says what it decides;
   the sections that had none get one */
Object.assign(I18N.he,{'lead.org':'השם, הלוגו והמראה של הארגון, ומי מנהל אותו.','lead.posts':'מה מותר בפרסומים ומה מסומן מראש כשכותבים פרסום חדש.','lead.path':'איך עובדת החפיפה של עובד חדש.',
 'lead.drill':'מה העובד רואה אחרי ניסיון בתרגול.','lead.media':'כמה גדולים יכולים להיות קבצים וסרטונים, ומאיפה מותר להוסיף אותם.','lead.sec':'נעילה, סיסמאות, אימות דו-שלבי וכמה זמן נשארים מחוברים.',
 'lead.priv':'מי יכול למחוק חשבון, ומה נשאר אחריו.','lead.site':'הכתובת שמופיעה בקישורים, במיילים ובמדבקות QR.','lead.backup':'מתי המערכת שומרת גיבוי, ומה נכנס אליו.','lead.lic':'הגרסה שמותקנת, ומה חדש.'});
Object.assign(I18N.en,{'lead.org':'The organization\'s name, logo and look, and who manages it.','lead.posts':'What posts may include, and what is preset when someone writes a new one.','lead.path':'How a new hire\'s onboarding works.',
 'lead.drill':'What people see after a practice attempt.','lead.media':'How large files and videos can be, and where they may come from.','lead.sec':'Lockout, passwords, two-step sign-in and how long people stay signed in.',
 'lead.priv':'Who can delete an account, and what stays after it.','lead.site':'The address used in links, emails and QR stickers.','lead.backup':'When the system saves a backup, and what goes into it.','lead.lic':'The installed version, and what is new.'});
const LEAD_AT={corporate_fare:'org',edit_note:'posts',school:'path',quiz:'drill',perm_media:'media',privacy_tip:'priv',language:'site',backup:'backup',system_update:'lic'};
siteSettings=(function(prev){return function(){const h=prev.apply(this,arguments);const tp=document.createElement('template');tp.innerHTML=h;let ch=0;
 tp.content.querySelectorAll('section.setsec').forEach(s=>{const h4=s.querySelector('h4');if(!h4||h4.querySelector('small'))return;const ic=setIcon(s);
  let k=LEAD_AT[ic];if(ic==='lock'&&!s.id)k='sec';if(!k)return;h4.insertAdjacentHTML('beforeend',`<small>${t('lead.'+k)}</small>`);ch=1});return ch?tp.innerHTML:h}})(siteSettings);
/* plain words, no "only" and no notes about older versions */
Object.assign(I18N.he,{'bar.note':'גרסת הדגמה. הנתונים נשמרים בדפדפן הזה.','ax.s.p1':'אנחנו רוצים שכל מי שעובד בארגון יוכל להשתמש ב-Kohai, גם עם מקלדת בלי עכבר, קורא מסך, הגדלה או צבעים אחרים.',
 'ax.s.p2':'הממשק נבנה לפי תקן ישראלי 5568, המבוסס על WCAG 2.0, ברמה AA. הוא נבדק בכלי בדיקה אוטומטי (axe), בקורא מסך ובניווט במקלדת בלי עכבר.',
 'sem.local':'המודל רץ על השרת הזה. טקסטים של חיפושים ופרסומים לא נשלחים לשום שירות בחוץ, והוא עובד גם בלי אינטרנט.',
 'qrw.reup':'ייתכן שהלוגו הזה חתוך. אם כן, מעלים אותו שוב.','lv.whyMix':'ערבוב נושאים מלמד לזהות איזה פתרון מתאים לאיזו תקלה.'});
Object.assign(I18N.en,{'qrw.reup':'This logo may be cut off. If it is, upload it again.','lv.whyMix':'Mixing topics teaches which fix fits which problem.'});
/* ---------- the end of a practice set with questions left empty ("there is one item without
   an answer, you can finish anyway and it will count as wrong" confused a tester ("what?"), and its button was cut at the
   edge. Now it names the questions, offers to go to the first one, and says plainly what finishing anyway means. */
Object.assign(I18N.he,{'dr.left1q':'שאלה {x} עוד בלי תשובה.','dr.leftNq':'שאלות {x} עוד בלי תשובה.','dr.goQ':'לשאלה {n}','dr.anyway':'לסיים בכל זאת',
 'dr.anyway1':'שאלה בלי תשובה נספרת כטעות.','dr.anywayN':'שאלות בלי תשובה נספרות כטעויות.','dr.and':' ו-'});
Object.assign(I18N.en,{'dr.left1q':'Question {x} has no answer yet.','dr.leftNq':'Questions {x} have no answers yet.','dr.goQ':'Go to question {n}','dr.anyway':'Finish anyway',
 'dr.anyway1':'A question with no answer counts as a mistake.','dr.anywayN':'Questions with no answer count as mistakes.','dr.and':' and '});
drillPlayer=(function(prev){return function(){const h=prev.apply(this,arguments);try{const st=R10.dr;const d=st&&drillById(st.id);if(!d||st.res)return h;
 const items=d.items;if(Math.min(st.i,items.length-1)!==items.length-1)return h;
 const miss=items.map((x,i)=>drillAns(x)?-1:i).filter(i=>i>=0);if(!miss.length)return h;
 const nums=miss.map(i=>i+1);const list=nums.length===1?String(nums[0]):nums.slice(0,-1).join(', ')+t('dr.and')+nums[nums.length-1];
 const one=nums.length===1;const box=`<div class="r10left" role="status"><p>${ms('help',1)}<span>${t(one?'dr.left1q':'dr.leftNq',{x:list})}</span></p>
  <div class="r10leftb"><button class="btn line" onclick="R10.dr.i=${miss[0]};render();scrollTo(0,0)">${ms(S.L==='he'?'arrow_forward':'arrow_back')}${t('dr.goQ',{n:nums[0]})}</button>
  <button class="btn" ${st.busy?'disabled':''} onclick="drillSubmit()">${ms('fact_check')}${st.busy?t('dr.check'):t('dr.anyway')}</button></div>
  <small class="muted">${t(one?'dr.anyway1':'dr.anywayN')}</small></div>`;
 return h.replace(/<div class="r10dfin">[\s\S]*?<\/button><\/div>/,box)}catch(e){return h}}})(drillPlayer);
(function(){const s=document.createElement('style');s.textContent=`#root .r10dnav:has(.r10left){flex-wrap:wrap;gap:10px}#root .r10left{flex:1 1 100%;display:grid;gap:8px;padding:12px 14px;border-radius:var(--rs,12px);background:var(--soft);min-width:0}
#root .r10left p{display:flex;gap:8px;align-items:flex-start;margin:0;font-weight:600}#root .r10left p .ms{color:var(--primary)}#root .r10leftb{display:flex;flex-wrap:wrap;gap:8px}#root .r10leftb .btn{white-space:normal}`;document.head.appendChild(s)})();
/* ---------- no system drop-down lists.
   Every <select> on the site gets the site's own
   picker: up to 4 short choices become a row of buttons, longer lists open a list in the site's colors, on the right
   side in Hebrew, with the keyboard (arrows, Enter, Escape, the first letter) and a screen reader. The <select> stays
   in the page, hidden, with its id and value, so every save that reads it and every onchange works as before. */
const KP={open:null};
function kpLabel(sel){const o=sel.options[sel.selectedIndex];return o?o.textContent.trim():''}
function kpOpts(sel){return [...sel.querySelectorAll('option,optgroup')].map(x=>x.tagName==='OPTGROUP'?{g:x.label}:{v:x.value,l:x.textContent.trim(),d:x.disabled,p:x.parentElement.tagName==='OPTGROUP'})}
function kpSet(sel,v){if(sel.value===v)return;sel.value=v;sel.dispatchEvent(new Event('input',{bubbles:true}));sel.dispatchEvent(new Event('change',{bubbles:true}));kpSync()}
function kpSeg(sel){const o=kpOpts(sel);if(o.some(x=>x.g!==undefined)||o.length<2||o.length>4||o.some(x=>x.l.length>18))return false;
 const r=sel.closest('label,.field,div');return !sel.closest('.sortsel,.r22pick,.qw-list,.asgrp')}
function kpBuild(sel){if(sel.dataset.kp||sel.multiple||sel.closest('[data-native]'))return;sel.dataset.kp='1';sel.classList.add('kp-native');sel.tabIndex=-1;sel.setAttribute('aria-hidden','true');
 const lab=(sel.id&&document.querySelector(`label[for="${sel.id}"]`))||null;const name=sel.getAttribute('aria-label')||(lab&&lab.textContent.trim())||'';
 if(kpSeg(sel)){const g=document.createElement('div');g.className='seg kpseg';g.setAttribute('role','radiogroup');if(name)g.setAttribute('aria-label',name);
  kpOpts(sel).forEach(x=>{const b=document.createElement('button');b.type='button';b.textContent=x.l;b.dataset.v=x.v;b.setAttribute('role','radio');b.disabled=sel.disabled||x.d;
   b.onclick=()=>kpSet(sel,x.v);g.appendChild(b)});
  /* a radio group: one stop for Tab, the arrows move to the next choice and choose it */
  g.onkeydown=e=>{const all=[...g.querySelectorAll('button:not(:disabled)')];const i=all.indexOf(document.activeElement);if(i<0)return;
   const rtl=getComputedStyle(g).direction==='rtl';let n=null;
   if(e.key==='ArrowDown'||e.key===(rtl?'ArrowLeft':'ArrowRight'))n=all[(i+1)%all.length];else if(e.key==='ArrowUp'||e.key===(rtl?'ArrowRight':'ArrowLeft'))n=all[(i-1+all.length)%all.length];
   else if(e.key==='Home')n=all[0];else if(e.key==='End')n=all[all.length-1];
   if(n){e.preventDefault();n.focus();n.click()}};
  sel.after(g);sel._kp=g;if(lab)lab.onclick=e=>{e.preventDefault();(g.querySelector('.on')||g.querySelector('button')).focus()};kpSync();return}
 const b=document.createElement('button');b.type='button';b.className='kpick';b.setAttribute('aria-haspopup','listbox');b.setAttribute('aria-expanded','false');if(name)b.setAttribute('aria-label',name);
 b.innerHTML=`<span class="kpv" dir="auto"></span>${ms('expand_more')}`;b.disabled=sel.disabled;b.onclick=()=>KP.open&&KP.open.sel===sel?kpClose():kpOpen(sel,b);
 b.onkeydown=e=>{if(['ArrowDown','ArrowUp'].includes(e.key)){e.preventDefault();kpOpen(sel,b)}};
 sel.after(b);sel._kp=b;if(lab)lab.onclick=e=>{e.preventDefault();b.focus()};kpSync()}
function kpSync(){document.querySelectorAll('select[data-kp]').forEach(sel=>{const k=sel._kp;if(!k||!k.isConnected)return;
 if(k.classList.contains('kpseg')){const bs=[...k.querySelectorAll('button')];bs.forEach(b=>{const on=b.dataset.v===sel.value;b.classList.toggle('on',on);b.setAttribute('aria-checked',on);b.disabled=sel.disabled});
  const cur=bs.find(b=>b.classList.contains('on'))||bs[0];bs.forEach(b=>b.tabIndex=b===cur?0:-1)}
 else{const t2=kpLabel(sel);const v=k.querySelector('.kpv');if(v&&v.textContent!==t2)v.textContent=t2;k.disabled=sel.disabled}})}
function kpOpen(sel,btn){kpClose();const host=btn.closest('.th')||document.body;const pop=document.createElement('div');pop.className='kpop';pop.setAttribute('role','listbox');
 if(btn.getAttribute('aria-label'))pop.setAttribute('aria-label',btn.getAttribute('aria-label'));pop.id='kpop';
 kpOpts(sel).forEach((x,i)=>{if(x.g!==undefined){const h=document.createElement('div');h.className='kpg';h.textContent=x.g;pop.appendChild(h);return}
  const o=document.createElement('div');o.className='kpo'+(x.p?' kpin':'');o.setAttribute('role','option');o.id='kpo'+i;o.dataset.v=x.v;o.setAttribute('dir','auto');o.textContent=x.l;
  o.setAttribute('aria-selected',x.v===sel.value);if(x.d)o.setAttribute('aria-disabled','true');
  o.onclick=()=>{if(x.d)return;kpSet(sel,x.v);kpClose(true)};pop.appendChild(o)});
 host.appendChild(pop);KP.open={sel,btn,pop};btn.setAttribute('aria-expanded','true');btn.setAttribute('aria-controls','kpop');kpPlace();
 const cur=pop.querySelector('[aria-selected="true"]')||pop.querySelector('.kpo:not([aria-disabled])');kpActive(cur);
 pop.tabIndex=-1;pop.focus({preventScroll:true});
 pop.onkeydown=e=>{const all=[...pop.querySelectorAll('.kpo:not([aria-disabled])')];const a=pop.querySelector('.kpo.act');let i=all.indexOf(a);
  if(e.key==='ArrowDown'){e.preventDefault();kpActive(all[Math.min(all.length-1,i+1)])}else if(e.key==='ArrowUp'){e.preventDefault();kpActive(all[Math.max(0,i-1)])}
  else if(e.key==='Home'){e.preventDefault();kpActive(all[0])}else if(e.key==='End'){e.preventDefault();kpActive(all[all.length-1])}
  else if(e.key==='Enter'||e.key===' '){e.preventDefault();if(a)a.click()}else if(e.key==='Escape'){e.preventDefault();e.stopPropagation();kpClose(true)}
  else if(e.key==='Tab'){kpClose(true)}else if(e.key.length===1){const k=e.key.toLowerCase();const f=all.find((x,j)=>j>i&&x.textContent.trim().toLowerCase().startsWith(k))||all.find(x=>x.textContent.trim().toLowerCase().startsWith(k));if(f)kpActive(f)}}}
function kpActive(o){const p=KP.open&&KP.open.pop;if(!p||!o)return;p.querySelectorAll('.act').forEach(x=>x.classList.remove('act'));o.classList.add('act');p.setAttribute('aria-activedescendant',o.id);o.scrollIntoView({block:'nearest'})}
function kpPlace(){const o=KP.open;if(!o)return;if(!o.btn.isConnected)return kpClose();const r=o.btn.getBoundingClientRect(),p=o.pop;
 p.style.minWidth=Math.max(r.width,180)+'px';p.style.maxWidth=Math.min(innerWidth-16,Math.max(r.width,360))+'px';
 const below=innerHeight-r.bottom-12,above=r.top-12;const up=below<220&&above>below;p.style.maxHeight=Math.min(320,up?above:below)+'px';
 const w=p.offsetWidth;let x=document.documentElement.dir==='rtl'||getComputedStyle(o.btn).direction==='rtl'?r.right-w:r.left;x=Math.max(8,Math.min(innerWidth-w-8,x));
 p.style.left=x+'px';p.style.top=(up?r.top-p.offsetHeight-4:r.bottom+4)+'px';p.classList.toggle('up',up)}
function kpClose(focus){const o=KP.open;if(!o)return;KP.open=null;o.btn.setAttribute('aria-expanded','false');o.btn.removeAttribute('aria-controls');o.pop.remove();if(focus&&o.btn.isConnected)o.btn.focus({preventScroll:true})}
document.addEventListener('pointerdown',e=>{if(KP.open&&!e.target.closest('.kpop,.kpick'))kpClose()},true);
addEventListener('resize',()=>kpPlace());addEventListener('scroll',e=>{if(KP.open&&!(e.target&&e.target.closest&&e.target.closest('.kpop')))kpPlace()},true);
document.addEventListener('change',e=>{if(e.target&&e.target.matches&&e.target.matches('select[data-kp]'))kpSync()},true);
(function(){let q=0;const run=()=>{q=0;try{document.querySelectorAll('#root select:not([data-kp]),#modal select:not([data-kp])').forEach(kpBuild);kpSync();if(KP.open&&!KP.open.btn.isConnected)kpClose()}catch(e){}};
 new MutationObserver(()=>{if(!q)q=requestAnimationFrame(run)}).observe(document.documentElement,{childList:true,subtree:true});run()})();
(function(){const s=document.createElement('style');s.textContent=`
select.kp-native{position:absolute!important;width:1px!important;height:1px!important;padding:0!important;margin:0!important;opacity:0!important;pointer-events:none!important;overflow:hidden;clip-path:inset(50%);border:0!important}
.kpick{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:42px;padding:8px 12px;border-radius:var(--rs,10px);background:var(--field,#fff);border:1px solid color-mix(in srgb,var(--text) 22%,transparent);color:var(--text);font:inherit;font-size:14px;text-align:start;cursor:pointer}
.kpick:hover{border-color:color-mix(in srgb,var(--text) 34%,transparent)}.kpick:focus-visible,.kpick[aria-expanded=true]{border-color:var(--primary);box-shadow:0 0 0 3px color-mix(in srgb,var(--primary) 25%,transparent);outline:none}
.kpick:disabled{opacity:.55;cursor:default}.kpick .kpv{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.kpick>.ms{color:var(--muted);transition:transform .16s ease-out}.kpick[aria-expanded=true]>.ms{transform:rotate(180deg)}
.sortsel .kpick{border:0;background:transparent;min-height:34px;padding:6px 4px;width:auto;font-size:13px;box-shadow:none}
.kpseg{display:flex;width:fit-content;max-width:100%}.kpseg button{min-height:34px}
.kpop{position:fixed;z-index:9500;overflow:auto;overscroll-behavior:contain;padding:4px;border-radius:var(--rs,12px);background:var(--bg,#fff);color:var(--text);border:1px solid var(--line);box-shadow:0 10px 30px rgba(10,30,60,.18),0 2px 6px rgba(10,30,60,.08);transform-origin:top center;outline:none}
.dark .kpop{box-shadow:0 10px 30px rgba(0,0,0,.5)}.kpop.up{transform-origin:bottom center}
.kpo{padding:10px 12px;min-height:40px;border-radius:calc(var(--rs,12px) - 4px);cursor:pointer;font-size:14px;text-align:start;display:flex;align-items:center}
.kpo.kpin{padding-inline-start:22px}.kpo.act{background:var(--soft)}.kpo[aria-selected=true]{background:var(--tonal,var(--soft));color:var(--on-tonal,var(--text));font-weight:600}.kpo[aria-disabled]{opacity:.45;cursor:default}
.kpg{padding:8px 12px 4px;font-size:12px;font-weight:700;color:var(--muted)}
@keyframes kpIn{from{opacity:0;transform:translateY(-4px) scale(.98)}}
@media (prefers-reduced-motion:no-preference){html:not(.a-rm) .kpop{animation:kpIn .16s cubic-bezier(.23,1,.32,1)}}`;document.head.appendChild(s)})();
/* the stage of an onboarding item: each stage with its days, and a way to the stages themselves
   */
function kpStages(){try{['peS','tS'].forEach(id=>{const sel=$(id);if(!sel||sel.dataset.stg)return;sel.dataset.stg='1';const L=stageList();
  [...sel.options].forEach(o=>{const i=L.findIndex(x=>x.id===o.value);if(i<0)return;const w=r22Win(i,L);o.textContent=stageName(o.value)+(w?' · '+w:'')});
  /* the stages are an organization setting: the server takes them from a system admin only */if(!can('admin'))return;const pv=sel.previousElementSibling;const lab=document.querySelector(`label[for="${id}"]`)||(pv&&pv.tagName==='LABEL'?pv:null);
  const b=document.createElement('button');b.type='button';b.className='kpstg';b.innerHTML=`${ms('edit_calendar')}${t('r22.b.edit')}`;
  b.onclick=()=>{if(id==='peS'&&PE){peKeep();PE.stgOpen=1;renderModal();setTimeout(()=>{const x=document.querySelector('#modal details.stgbox');if(x)x.scrollIntoView({block:'start',behavior:'smooth'})},60)}else{closeModal();r22Stages()}};
  if(lab){lab.classList.add('kplab');lab.appendChild(b)}else sel.before(b)})}catch(e){}}
renderModal=(function(prev){return function(){const r=prev.apply(this,arguments);kpStages();return r}})(renderModal);
(function(){const s=document.createElement('style');s.textContent=`label.kplab{display:flex!important;align-items:center;justify-content:space-between;gap:8px}.kpstg{display:inline-flex;align-items:center;gap:4px;font-size:12.5px;font-weight:500;color:var(--primary);background:none;border:0;padding:4px 2px;cursor:pointer;min-height:32px}.kpstg .ms{font-size:16px}`;document.head.appendChild(s)})();
/* ---------- a post's category and tags open the home list filtered by them.
   On the post's own page the category did nothing and the tags were plain text. Both are buttons now, everywhere,
   and from a page of its own they go home with the filter. */
function kOnPage(){try{return !!new URLSearchParams(location.search).get('page')}catch(e){return false}}
function kFilter(f){if(kOnPage()){try{sessionStorage.setItem('inf.filter',JSON.stringify(f))}catch(e){}location.href=hrefOf('home');return}
 if(f.cat!==undefined){S.cat=f.cat;S.tag=null}if(f.tag!==undefined){S.tag=f.tag;S.cat='all'}S.post=null;S.site='home';render();scrollTo(0,0)}
setTag=(function(prev){return function(tg){if(kOnPage())return kFilter({tag:tg});return prev.apply(this,arguments)}})(setTag);
render=(function(prev){return function(){let f=null;try{f=JSON.parse(sessionStorage.getItem('inf.filter')||'null')}catch(e){}
 if(f&&!kOnPage()){try{sessionStorage.removeItem('inf.filter')}catch(e){}if(f.cat!==undefined){S.cat=f.cat;S.tag=null}if(f.tag!==undefined){S.tag=f.tag;S.cat='all'}S.post=null;S.site='home'}
 const r=prev.apply(this,arguments);
 try{document.querySelectorAll('#root .hero .tags').forEach(box=>{box.querySelectorAll('button.cattag').forEach(b=>{const m=(b.getAttribute('onclick')||'').match(/S\.cat='([^']*)'/);if(m)b.setAttribute('onclick',`kFilter({cat:'${m[1]}'})`)});
  box.querySelectorAll('span.tag').forEach(sp=>{const tg=sp.textContent.trim().replace(/^#/,'');const b=document.createElement('button');b.type='button';b.className='tag';b.dir='auto';b.textContent=sp.textContent;b.dataset.t=tg;b.onclick=e=>{e.stopPropagation();kFilter({tag:tg})};sp.replaceWith(b)})})}catch(e){}
 return r}})(render);
(function(){const s=document.createElement('style');s.textContent=`#root button.tag{cursor:pointer;transition:background-color .15s ease,box-shadow .15s ease}
@media (hover:hover){#root button.tag:hover{background:color-mix(in srgb,var(--primary) 16%,var(--soft));box-shadow:0 0 0 1px color-mix(in srgb,var(--primary) 30%,transparent)}}
#root button.tag:focus-visible{outline:2px solid var(--primary);outline-offset:2px}#root button.tag:active{transform:scale(.97)}`;document.head.appendChild(s)})();
/* a name in the other script inside a sentence (an organization called in Hebrew inside English text, or "Eli
   Mizrahi" inside Hebrew) pulled the comma or the full stop to its other side ("from חברת בדיקה, in one place" read
   ",חברת בדיקה"). Every such value is set apart with the invisible Unicode isolate marks (FSI ... PDI). */
t=(function(prev){return function(k,vars,raw){if(vars&&typeof vars==='object'){const he=S.L==='he';let c=null;
 for(const n in vars){const v=vars[n];if(typeof v!=='string'||v.indexOf('⁨')>=0||/[<>@\/:=&?#]/.test(v))continue;const other=he?/[A-Za-z]/.test(v):/[֐-׿]/.test(v);
  if(other){c=c||Object.assign({},vars);c[n]='⁨'+v+'⁩'}}if(c)vars=c}return prev.call(this,k,vars,raw)}})(t);
/* some settings sections are drawn after the page (sign-in and security, privacy, updates): their line is added there */
function leadLate(){if(S.site==='settings')document.querySelectorAll('#root section.setsec').forEach(s=>{const h4=s.querySelector('h4');if(!h4||h4.querySelector('small'))return;
 const ic=setIcon(s);let k=LEAD_AT[ic];if(ic==='lock'&&s.id!=='semSec')k='sec';if(!k)return;const sm=document.createElement('small');sm.textContent=t('lead.'+k);h4.appendChild(sm)})}
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{leadLate();setTimeout(leadLate,0)}catch(e){}return r}})(render);
/* an answer on a 320-point phone: the "this is the answer that worked" button went 18 points past the screen's edge */
(function(){const s=document.createElement('style');s.textContent=`#root .ans .meta{flex-wrap:wrap;row-gap:6px}#root .ans .meta .btn{white-space:normal;max-width:100%}`;document.head.appendChild(s)})();
/* tablets (761-860 wide): the round accessibility button sat on the bottom bar's first item; it stands above the bar,
   as on phones */
(function(){const s=document.createElement('style');s.textContent=`@media (min-width:761px) and (max-width:860px){body:has(#root .bnav) .axbtn{bottom:84px}}`;document.head.appendChild(s)})();
/* the overview on a tablet: the short usage card stood beside the long readiness list with empty space under it; from
   700 wide the cards flow in two columns, as on a wide screen */
(function(){const s=document.createElement('style');s.textContent=`
@media (min-width:700px) and (max-width:899px){
 #root main:has(>.r21grid){columns:2 320px;column-gap:14px}
 #root main:has(>.r21grid)>*:not(.r21grid):not(.r9ov){column-span:all}
 #root main:has(>.r21grid) :is(.r21grid,.r9ov,.ovgrid,#r9rev){display:contents!important}
 #root main:has(>.r21grid) :is(.r21grid,.r9ov,.ovgrid)>section,#root main:has(>.r21grid) #r9rev>.panel{break-inside:avoid;display:block;width:100%;margin:0 0 14px!important;height:auto!important}
}`;document.head.appendChild(s)})();
/* every admin page has the same head: the title and one line under it (people and units had no line) */
Object.assign(I18N.he,{'lead.people':'כל מי שיש לו חשבון בארגון, עם היחידה, ההרשאות והמצב שלו.','lead.structure':'היחידות והאזורים של הארגון. לפיהם נקבע מי רואה כל פרסום ומי מנהל את מי.'});
Object.assign(I18N.en,{'lead.people':'Everyone with an account in the organization, with their unit, roles and status.','lead.structure':'The organization\'s units and areas. They decide who sees each post and who manages whom.'});
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{if((S.site==='people'||S.site==='structure')&&!S.post){const d=document.querySelector('#root main .dtop');
 if(d&&!d.parentElement.querySelector(':scope>.pglead')){const n=d.nextElementSibling;if(!(n&&n.tagName==='P')){const p=document.createElement('p');p.className='small muted pglead';p.style.marginBottom='10px';p.textContent=t('lead.'+S.site);d.after(p)}}}}catch(e){}return r}})(render);
(function(){const s=document.createElement('style');s.textContent='#modal #mErr:empty{display:none}';document.head.appendChild(s)})();/* an empty error line left a gap above the window's buttons */
/* a browser without backdrop blur (seen in WebKit) showed the page through the top and bottom bars; there they are solid */
(function(){const s=document.createElement('style');s.textContent='@supports not ((backdrop-filter:blur(1px)) or (-webkit-backdrop-filter:blur(1px))){html body .th :is(.topbar,.pagebar,.bnav){background:var(--bg)!important}}';document.head.appendChild(s)})();
/* a long window (the content pack preview): its title scrolled away with the content, so the window read as
   cut at the top, and its buttons were only at the very end. The title stays at the top of the window and the buttons
   at its bottom while the middle scrolls. */
(function(){const s=document.createElement('style');s.textContent=`
#modal .sheet:not(.drawer-sheet)>#mTitle{position:sticky;top:-18px;z-index:3;background:inherit;margin:-18px -20px 0;padding:18px 20px 10px}
#modal .sheet:not(.drawer-sheet)>#mAct{position:sticky;bottom:-18px;z-index:3;background:inherit;margin:0 -20px -18px;padding:12px 20px 18px}
#modal .sheet:not(.drawer-sheet)>#mAct:empty{display:none}`;document.head.appendChild(s)})();
/* a closing bracket right after English or a number in a Hebrew sentence jumped to the wrong side
   ("(kohai.company.co.il" at the start of a line on the overview): a right-to-left mark keeps it in place */
(function(){for(const k in I18N.he){const v=I18N.he[k];if(typeof v==='string'&&/[֐-׿]/.test(v)&&/[A-Za-z0-9.\/_%-]\)/.test(v))I18N.he[k]=v.replace(/([A-Za-z0-9.\/_%-])\)/g,'$1‏)')}})();
/* page end above the round accessibility button: from 761 wide it sits in the bottom corner and covered the last line
   or the comment box of a page without the bottom bar */
(function(){const s=document.createElement('style');s.textContent=`@media (min-width:761px){body:has(.axbtn){padding-bottom:76px}}`;document.head.appendChild(s)})();
/* the icons are a font that draws a word ("edit", "print"): screen readers read that word before every button's name
   ("print Printers"). Every icon is hidden from them; ms() does it, and this covers icons written straight into the
   markup */
(function(){let q=0;const run=()=>{q=0;document.querySelectorAll('.ms:not([aria-hidden])').forEach(e=>e.setAttribute('aria-hidden','true'))};
 new MutationObserver(()=>{if(!q)q=requestAnimationFrame(run)}).observe(document.documentElement,{childList:true,subtree:true});run()})();
/* the permission row in a person's window (permission, scope, "+") on a phone: the "+" went past the window's edge;
   the row wraps when it does not fit */
(function(){const s=document.createElement('style');s.textContent=`#modal div:has(> #aRole){flex-wrap:wrap;row-gap:8px}#modal div:has(> #aRole)>.kpseg{max-width:100%}`;document.head.appendChild(s)})();
/* settings columns: decided again when a section grows after it loads (backups, events), not only after render; single column is no multicol at all (WebKit painted placeholders in the wrong column) */
(function(){if(typeof ResizeObserver!=='function'||typeof qaBalance!=='function')return;let t=null;const ro=new ResizeObserver(()=>{clearTimeout(t);t=setTimeout(()=>{try{qaBalance()}catch(e){}},120)});
 const watch=()=>{ro.disconnect();document.querySelectorAll('.setgrid>*').forEach(c=>ro.observe(c))};const prev=render;render=function(){const r=prev.apply(this,arguments);try{watch()}catch(e){}return r};
 const s=document.createElement('style');s.textContent='html body .setgrid.qa-one{columns:auto!important}';document.head.appendChild(s)})();

/* the phone an action came from, when the organization keeps it (the app sends its id and its own address; a note from
   testing: behind a proxy every address in the log is the proxy's) */
Object.assign(I18N.he,{'log.dev':'מהמכשיר {d}','log.dip':'כתובת בטלפון {ip}','set.signin':'כניסה ואבטחה','set.logDev':'מזהה המכשיר ביומן','set.logDevH':'כל פעולה מהאפליקציה נרשמת עם מזהה קבוע של הטלפון שממנו נעשתה.','set.logDevIp':'כתובת הטלפון ביומן','set.logDevIpH':'הכתובת של הטלפון ברשת שלו (ווייפיי, סלולר או VPN), בנוסף לכתובת שהשרת רואה.'});
Object.assign(I18N.en,{'log.dev':'From device {d}','log.dip':'phone address {ip}','set.signin':'Sign-in and security','set.logDev':'Device id in the log','set.logDevH':'Every action from the app is logged with a fixed id of the phone it came from.','set.logDevIp':'Phone address in the log','set.logDevIpH':"The phone's address on its own network (Wi-Fi, mobile data or VPN), next to the address the server sees."});
function r27Dev(e){const v=e.vars||{};const o=[];const B='\u0001';
 if(v.dev)o.push(t('log.dev',{d:B}).replace(B,`<bdi dir="ltr">${esc(String(v.dev).slice(0,8))}</bdi>`));
 if(v.dip)o.push(t('log.dip',{ip:B}).replace(B,`<bdi dir="ltr">${esc(v.dip)}</bdi>`));
 return o.length?` <span class="small muted">${o.join(' · ')}</span>`:''}
