/* The site on a phone. Loaded last.
   - The last post hid under the bottom bar and the new-post button, and the page did not scroll further.
   - The accessibility button sat on top of the content; on a page with the bottom bar it now sits above the bar,
     smaller, and the page leaves room for it.
   - On the admin pages the top row ran out of room on a narrow phone, and the avatar dropped to a second row:
     "back" shows its arrow only there.
   - Every redraw added another "skip to content" link (the button is redrawn with the page, the link stayed). */
(function () {
  const prev = axMount;
  axMount = function () {
    if (!document.getElementById('axBtn')) document.querySelectorAll('.axskip').forEach(x => x.remove());
    return prev();
  };
})();
(function () {
  const s = document.createElement('style');
  s.textContent = `
@media (max-width:860px){body:has(.bnav) .layout{padding-bottom:calc(156px + env(safe-area-inset-bottom,0px))}}
.appmode .layout{padding-bottom:calc(156px + env(safe-area-inset-bottom,0px))}
@media (max-width:560px){
 .pagebar{flex-wrap:wrap}
 .pagebar .backbtn{font-size:0;gap:0;padding-inline:10px;min-width:40px;justify-content:center}
 .pagebar .backbtn .ms{font-size:20px}
 .pagebar{column-gap:4px}
 .pagebar .brand{min-width:0;flex:1 1 auto}
 .pagebar .brand small{max-width:110px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;display:block}
 .pagebar .pagetabs{order:9;flex:1 1 100%}
}
@media (max-width:420px){.pagebar .brand small{display:none!important}.pagebar .backbtn{padding-inline:6px;min-width:36px}}
`;
  document.head.appendChild(s);
})();
/* The menu on a phone (a drawer) had no way out but a full-width sheet: a close button at its top, a tap beside it
   closes it, the back button of the phone closes it, and "sign out" at the end like in the app's profile. */
(function () {
  const prev = openDrawer;
  openDrawer = function () {
    prev();
    if (!M || !M.bodyFn) return;
    M.r20menu = 1;
    const f = M.bodyFn;
    M.bodyFn = () => f().replace('</nav>', `<hr class="r20hr"><button class="navb" onclick="closeModal();logout()">${ms('logout')}<span>${t('me.out')}</span></button></nav>`);
    renderModal();
    const sh = document.querySelector('#modal .sheet'); if (sh) sh.classList.add('drawer-sheet');
    const tt = document.getElementById('mTitle');
    if (tt && !tt.querySelector('.r20x')) tt.insertAdjacentHTML('beforeend', `<button type="button" class="r20x" aria-label="${t('common.close')}" onclick="r20closeMenu()">${ms('close')}</button>`);
    try { history.pushState({ r20menu: 1 }, ''); } catch (e) {}
  };
  /* the page redraws the window on its own (a news check, the back button), which dropped the drawer's look */
  const prevRM = renderModal;
  renderModal = function () { prevRM.apply(this, arguments); const sh = document.querySelector('#modal .sheet'); if (sh) sh.classList.toggle('drawer-sheet', !!(M && M.r20menu)); };
  /* the back button: the app's own handler may run first and redraw, so the open menu is known from M, not from the page */
  addEventListener('popstate', () => { if (M && M.r20menu) closeModal(); }, true);
  /* closing with X or a tap beside it also takes back the step the menu added, so the next back leaves the page as expected */
  const closeMenu = () => { closeModal(); if (history.state && history.state.r20menu) history.back(); };
  window.r20closeMenu = closeMenu;
  document.addEventListener('click', e => {
    const m = document.getElementById('modal');
    if (m && !m.hidden && e.target === m && M && M.r20menu) closeMenu();
  });
  const s = document.createElement('style');
  s.textContent = `.drawer-sheet{width:min(320px,84vw)!important}
.drawer-sheet #mTitle{display:flex;align-items:center;gap:10px}
.r20x{margin-inline-start:auto;width:40px;height:40px;border-radius:50%;display:grid;place-items:center;color:inherit;background:none;border:0;cursor:pointer}
.r20x:hover{background:var(--soft)}
.r20hr{border:0;border-top:1px solid var(--line);margin:8px 6px;width:auto}`;
  document.head.appendChild(s);
})();
(function () {
  const s = document.createElement('style');
  s.textContent = `.drawer-sheet ~ #mAct,.drawer-sheet #mAct{display:none}
body:has(#modal:not([hidden]) .drawer-sheet) .axbtn{display:none}`;
  document.head.appendChild(s);
})();
/* The accessibility menu was white with light text in the dark looks (it read --surface, which no look defines). */
(function () {
  const s = document.createElement('style');
  s.textContent = `#axPanel.axpanel{background:#fff;color:#0E2A47;border-color:rgba(11,76,176,.18)}
.dark #axPanel.axpanel{background:#0f1a2c;color:#e8edf2;border-color:rgba(168,212,240,.22)}
.nothing.dark #axPanel.axpanel{background:#0a0a0a;border-color:#2c2c2c}
.liquid.dark #axPanel.axpanel{background:#141c28}`;
  document.head.appendChild(s);
})();
/* Phones: the top bar, the bottom bar and the menu were see-through (no blur there since), so text under them
   showed through. Solid on touch screens, in the look's own color. */
(function () {
  const s = document.createElement('style');
  s.textContent = `@media (pointer:coarse),(max-width:760px){
 .th .topbar,.th .bnav,.th .sheet,.th .drawer-sheet{background:linear-gradient(var(--glass-strong,var(--glass)),var(--glass-strong,var(--glass))),var(--bg,#0a0f18)!important}
 .liquid.light .topbar,.liquid.light .bnav{background:linear-gradient(rgba(255,255,255,.92),rgba(255,255,255,.92)),var(--bg)!important}
 .liquid.dark .topbar,.liquid.dark .bnav{background:linear-gradient(rgba(20,28,40,.96),rgba(20,28,40,.96)),var(--bg)!important}
}`;
  document.head.appendChild(s);
})();
/* Phones: rows of an item with its buttons (path editor and other lists) squeezed the text to one word a line. The
   text takes the row and the buttons go under it. And the accessibility button: on a page with a top bar it moves
   into the bar on phones, so it never sits on the content or on an open window; the login page keeps the round one. */
(function () {
  const s = document.createElement('style');
  s.textContent = `@media (max-width:560px){
 .item-row{flex-wrap:wrap;row-gap:4px}
 .item-row>div[style*="flex:1"]{flex:1 1 calc(100% - 40px)!important}
 .item-row>div[style*="flex:1"]~button:first-of-type{margin-inline-start:auto}
}
body:has(#modal:not([hidden])) .axbtn{display:none}
/* the accessibility button sits in the top bar on every screen: floating at the bottom on a computer, it covered the
   last items of the side menu and the text under it */
body.r20axbar .axbtn{display:none}
.r20ax{width:40px;height:40px;border-radius:50%;display:grid;place-items:center;background:none;border:0;color:inherit;cursor:pointer;flex:none}
.r20ax:hover{background:var(--soft)}
body.r20axbar #axPanel.axpanel{top:70px;bottom:auto;max-height:calc(100vh - 160px)}
@media (min-width:761px){body.r20axbar #axPanel.axpanel{inset-inline-start:auto;inset-inline-end:16px}}`;
  document.head.appendChild(s);
  const prev = render;
  render = function () {
    prev();
    try {
      const bar = document.querySelector('.topbar');
      document.body.classList.toggle('r20axbar', !!bar);
      if (bar && !bar.querySelector('.r20ax')) {
        const b = document.createElement('button');
        b.type = 'button'; b.className = 'r20ax'; b.setAttribute('aria-label', t('ax.openMenu'));
        b.innerHTML = '<span class="ms" aria-hidden="true">accessibility_new</span>';
        b.onclick = () => axToggle();
        const ref = [...bar.children].find(x => x.matches('a.aotop')) || [...bar.children].find(x => x.matches('button.icon-btn') && !x.matches('.menubtn'));
        if (ref) bar.insertBefore(b, ref); else bar.appendChild(b);
      }
    } catch (e) {}
  };
})();
/* English first: a person who has not chosen a language follows the organization's default, which is English unless
   the administrator chose Hebrew. Not the browser's language (a project rule: public, so English from the start). */
/* "like the organization" did not say what it means; the choice names the language it gives */
(function () {
  const orgLang = () => { const l = (typeof D !== 'undefined' && D && D.org && D.org.lang) || 'en'; return (typeof LANG_NAMES !== 'undefined' && LANG_NAMES[l]) || l; };
  Object.defineProperty(I18N.he, 'me.langOrg', {get: () => 'שפת הארגון (' + orgLang() + ')', configurable: true, enumerable: true});
  Object.defineProperty(I18N.en, 'me.langOrg', {get: () => 'Organization language (' + orgLang() + ')', configurable: true, enumerable: true});
})();
/* ---------- the privacy notice: who is responsible, and whom to contact
   Section 11 of the Privacy Protection Law, as widened by amendment 13 (in force 14.8.2025): the notice names who
   controls the data and how to reach them, whether giving the data is required, and what happens without it. The
   administrator writes who answers privacy requests (a privacy officer, HR, legal), so they do not reach the system
   administrator by default. Empty fields fall back to the organization and its system administrator. */
Object.assign(I18N.he, {
 'pv.owner': 'מי אחראי על המידע', 'pv.ownerH': 'השם הרשמי של הארגון שהמידע שלו (בעל השליטה במאגר). ריק: שם הארגון.',
 'pv.crole': 'למי פונים בנושאי פרטיות', 'pv.roleH': 'תפקיד, למשל ממונה הגנת הפרטיות, משאבי אנוש או הלשכה המשפטית.',
 'pv.cname': 'שם איש הקשר', 'pv.mail': 'מייל לפניות פרטיות', 'pv.phone': 'טלפון', 'pv.url': 'קישור למדיניות הפרטיות המלאה',
 'pv.duty': 'האם חובה למסור את המידע', 'pv.dutyH': 'מופיע בהודעת הפרטיות. ריק: הנוסח הרגיל שמתחת.',
 'pv.dutyDef': 'החוק לא מחייב למסור את המידע. בלי שם, שם משתמש ומייל אי אפשר לפתוח חשבון במערכת.',
 'pv.t': 'הודעת פרטיות', 'pv.who': 'מי אחראי', 'pv.contact': 'פניות על המידע שלך', 'pv.must': 'האם חובה למסור',
 'pv.fallback': 'אם לא נקבע איש קשר, הפניות מגיעות למנהל המערכת.', 'pv.sec': 'פרטיות ופניות'});
Object.assign(I18N.en, {
 'pv.owner': 'Who is responsible for the data', 'pv.ownerH': 'The legal name of the organization the data belongs to (the controller). Empty: the organization’s name.',
 'pv.crole': 'Who handles privacy requests', 'pv.roleH': 'A role, for example the privacy officer, HR or the legal department.',
 'pv.cname': 'Contact name', 'pv.mail': 'Email for privacy requests', 'pv.phone': 'Phone', 'pv.url': 'Link to the full privacy policy',
 'pv.duty': 'Is giving the data required', 'pv.dutyH': 'Shown in the privacy notice. Empty: the usual wording below.',
 'pv.dutyDef': 'No law requires you to give this data. Without a name, a username and an email, an account cannot be opened.',
 'pv.t': 'Privacy notice', 'pv.who': 'Who is responsible', 'pv.contact': 'Requests about your data', 'pv.must': 'Is giving the data required',
 'pv.fallback': 'Until a contact is set, requests go to the system administrator.', 'pv.sec': 'Privacy and requests'});
function pvVal(k) {
  const o = (typeof D !== 'undefined' && D && D.org) || {}; const b = (window.__SRV && __SRV.privacy) || {};
  return (o[k] != null && o[k] !== '' ? o[k] : b[k]) || '';
}
noticeHtml = function () {
  const L = t('gd.notice').split('|'); const link = pvVal('privacyUrl');
  const orgName = (typeof D !== 'undefined' && D && D.org && D.org.name) ? nm(D.org.name) : '';
  const owner = pvVal('privacyOwner') || orgName;
  const admin = (typeof D !== 'undefined' && D && D.users && D.assign) ? (D.users.find(u => D.assign.some(a => a.user === u.id && a.role === 'sys_admin')) || {}).email : '';
  const role = pvVal('privacyRole'), who = pvVal('privacyName'), mail = pvVal('privacyContact') || admin || '', phone = pvVal('privacyPhone');
  const contact = [role, who].filter(Boolean).map(x => `<bdi>${esc(x)}</bdi>`).join(', ')
    + (mail ? `${role || who ? '<br>' : ''}<a href="mailto:${esc(mail)}" dir="ltr">${esc(mail)}</a>` : '')
    + (phone ? `<br><a href="tel:${esc(phone)}" dir="ltr">${esc(phone)}</a>` : '');
  const sec = (a, b) => `<div><b>${esc(a)}</b><p>${b}</p></div>`;
  return `<div class="notice">${sec(t('pv.who'), `<bdi>${esc(owner)}</bdi>`)}${L.map(x => { const [a, b] = x.split('=>'); return sec(a, esc(b || '')); }).join('')}
   ${sec(t('pv.must'), esc(pvVal('privacyDuty') || t('pv.dutyDef')))}
   ${sec(t('pv.contact'), contact || esc(t('pv.fallback')))}
   ${link ? `<p><a class="whoa" href="${esc(link)}" target="_blank" rel="noopener">${t('gd.fullPolicy')}</a></p>` : ''}</div>`;
};
/* Settings: the privacy group grows from two fields to the whole contact. */
savePriv = function () {
  const v = id => ($(id) ? $(id).value.trim() : '');
  const u = v('pU'), m = v('pM'), ph = v('pvPhone');
  if (u && !/^https?:\/\/\S+$/i.test(u)) return fe('pU', t('set.qrBad'));
  if (m && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(m)) return fe('pM', t('users.needEmail'));
  if (ph && !/^[+0-9()\-\s]{6,24}$/.test(ph)) return fe('pvPhone', t('pv.phone'));
  Object.assign(D.org, { privacyUrl: u, privacyContact: m, privacyOwner: v('pvOwner').slice(0, 160), privacyRole: v('pvRole').slice(0, 120),
    privacyName: v('pvName').slice(0, 120), privacyPhone: ph, privacyDuty: v('pvDuty').slice(0, 300) });
  log('ev.orgSet', { x: t('pv.sec') }); save(); render(); toast(t('common.saved'));
};
(function () {
  const prev = render;
  render = function () {
    prev();
    try {
      const pu = document.getElementById('pU');
      if (!pu || document.getElementById('pvOwner')) return;
      const grid = pu.closest('.grid2'); if (!grid) return;
      const O_ = k => esc(D.org[k] || '');
      grid.insertAdjacentHTML('beforebegin', `<h4 class="pvh">${t('pv.sec')}</h4>
       <div class="grid2"><div><label for="pvOwner">${t('pv.owner')}</label><input id="pvOwner" value="${O_('privacyOwner')}" placeholder="${esc(nm(D.org.name))}"><small class="fhint">${t('pv.ownerH')}</small></div>
       <div><label for="pvRole">${t('pv.crole')}</label><input id="pvRole" value="${O_('privacyRole')}"><small class="fhint">${t('pv.roleH')}</small></div>
       <div><label for="pvName">${t('pv.cname')}</label><input id="pvName" value="${O_('privacyName')}"></div>
       <div><label for="pvPhone">${t('pv.phone')}</label><input id="pvPhone" dir="ltr" type="tel" value="${O_('privacyPhone')}"></div></div>`);
      grid.insertAdjacentHTML('afterend', `<label for="pvDuty">${t('pv.duty')}</label><textarea id="pvDuty" rows="2" placeholder="${esc(t('pv.dutyDef'))}">${O_('privacyDuty')}</textarea><small class="fhint">${t('pv.dutyH')}</small><p class="small muted" style="margin-top:6px">${t('pv.fallback')}</p>`);
      const lab = grid.querySelector('label[for="pM"]') || [...grid.querySelectorAll('label')].find(l => l.nextElementSibling && l.nextElementSibling.id === 'pM');
      if (lab) lab.textContent = t('pv.mail');
      const labU = [...grid.querySelectorAll('label')].find(l => l.nextElementSibling && l.nextElementSibling.id === 'pU');
      if (labU) labU.textContent = t('pv.url');
    } catch (e) {}
  };
  const s = document.createElement('style');
  s.textContent = '.pvh{margin:14px 0 4px;font-size:15px}#pvDuty{width:100%;margin-top:4px}';
  document.head.appendChild(s);
})();

/* Phones at 320-400px: the top bar's first row did not fit (menu, logo with name, accessibility, app, bell, avatar = 366px),
   so the bell and avatar dropped to a row of their own and the whole page became 11px wider than the screen. */
(function () {
  const s = document.createElement('style');
  s.textContent = `html,body{overflow-x:clip}
@media (max-width:400px){
 html body .topbar{gap:6px;padding-inline:8px}
 html body .topbar .brand{flex:1 1 auto;min-width:0}
 html body .topbar .brand>div{min-width:0}
 html body .topbar .brand>div>b{overflow:hidden;text-overflow:ellipsis;white-space:nowrap;max-width:100%;font-size:17px}
 html body .topbar .tb-act{gap:4px}
 html body .topbar :is(.icon-btn,.r20ax,.aotop){width:38px;height:38px;min-width:38px}
 html body .topbar .brand .vlogo-img{width:34px!important;height:34px!important}
}
@media (max-width:350px){html body .topbar .brand>div{display:none}}
.aolink{min-height:28px;padding-block:5px}
#lrm,.tcheck input[type=checkbox]{width:20px;height:20px;flex:none}`;
  document.head.appendChild(s);
  /* a page change that the phone interrupts (the address bar folds away, the screen turns) cancels the animation; that is fine,
     but the browser reported it as an error every time */
  addEventListener('pagereveal', e => { const v = e.viewTransition; if (v) { v.ready.catch(() => {}); v.finished.catch(() => {}); v.updateCallbackDone && v.updateCallbackDone.catch(() => {}); } });
  addEventListener('pageswap', e => { const v = e.viewTransition; if (v) { v.finished.catch(() => {}); } });
})();

/* Fingers, not a mouse: checkboxes, unit names and the search box get at least the size a finger can hit (WCAG 2.5.8). */
(function () {
  const s = document.createElement('style');
  s.textContent = `@media (pointer:coarse){
 input[type=checkbox],input[type=radio]{min-width:20px;min-height:20px}
 .uname{min-height:32px}
 .search input#q{min-height:32px}
}`;
  document.head.appendChild(s);
})();

/* A Hebrew name in the English screens (and the other way round) stood at the far side of its row: the name keeps its own
   direction for its letters, but lines up with the page like the rest of the row. */
(function () {
  const s = document.createElement('style');
  s.textContent = `html[dir=ltr] :is(.onbn,.onbm,.pname,.uname) [dir=auto]{text-align:left}
html[dir=rtl] :is(.onbn,.onbm,.pname,.uname) [dir=auto]{text-align:right}
.onbm span[dir=auto]{white-space:nowrap;overflow:hidden;text-overflow:ellipsis;min-width:0}`;
  document.head.appendChild(s);
})();

/* Tablets on their side (861-1280px): the admin tabs scrolled under "Back" and the open one was cut off at the end.
   They get a row of their own, as on a phone, and the open tab is always scrolled into view. */
(function () {
  const s = document.createElement('style');
  s.textContent = `@media (max-width:1280px){.pagetabs{justify-content:flex-start;border:0;padding:0}.pagebar{flex-wrap:wrap}.pagetabs{order:3;flex-basis:100%}.backbtn{margin-inline-start:auto}}`;
  document.head.appendChild(s);
  const prev = render;
  render = function () {
    prev();
    try { const a = document.querySelector('.pagetabs [aria-current="page"], .pagetabs .on'); if (a) a.scrollIntoView({ block: 'nearest', inline: 'nearest' }); } catch (e) {}
  };
})();

/* 320-400px: the two sort and filter boxes of the feed went past the screen edge, and the mentor's name in onboarding too. */
(function () {
  const s = document.createElement('style');
  s.textContent = `@media (max-width:420px){
 .feedtools{flex:1 1 100%;min-width:0;margin-inline-start:0!important}
 .feedtools>.sortsel{flex:1 1 0;min-width:0}
 .feedtools>.sortsel select{min-width:0;width:100%;text-overflow:ellipsis}
}
.onbm{min-width:0;max-width:100%}
.onbm span[dir=auto]{flex:0 1 auto}
.pagebar .aotop{min-width:38px;min-height:38px;display:grid;place-items:center;flex:none}`;
  document.head.appendChild(s);
})();
/* the "change mentor / stop" buttons took a 195px column on phones and left the name 55px */
(function () {
  const s = document.createElement('style');
  s.textContent = `@media (max-width:560px){.onbrow{grid-template-columns:auto minmax(0,1fr)!important}.onbrow>.onbp,.onbrow>.onbm,.onbrow>.onba{grid-column:2/-1!important}.onbrow>.onba{flex-wrap:wrap}}`;
  document.head.appendChild(s);
})();

/* the log showed what the content check refused as raw paths;
   now it says where, in words, once per place */
Object.assign(I18N.he, {'fix.code': 'קוד בתוך {w}', 'fix.w.answers': 'תשובה', 'fix.w.comments': 'תגובה', 'fix.w.extra': 'פרסום', 'fix.w.users': 'פרטי עובד',
  'fix.w.org': 'הגדרות הארגון', 'fix.w.units': 'יחידה', 'fix.w.paths': 'מסלול חפיפה', 'fix.w.drills': 'תרגול', 'fix.w.onboard': 'חפיפה', 'fix.w.other': 'שדה טקסט', 'fix.in': 'שינוי ב{w} בלי הרשאה'});
Object.assign(I18N.en, {'fix.code': 'code in {w}', 'fix.w.answers': 'an answer', 'fix.w.comments': 'a comment', 'fix.w.extra': 'a post', 'fix.w.users': 'the details of a person',
  'fix.w.org': 'the organization settings', 'fix.w.units': 'a unit', 'fix.w.paths': 'an onboarding path', 'fix.w.drills': 'practice', 'fix.w.onboard': 'onboarding', 'fix.w.other': 'a text field', 'fix.in': 'a change to {w} without permission'});
if (typeof fixDenied === 'function') {
  const _fd = fixDenied;
  fixDenied = function (x) {
    const codes = [], rest = [];
    String(x || '').split(/[,\s]+/).filter(Boolean).forEach(c => {
      const m = /^code:([A-Za-z]+)/.exec(c);
      if (m) { const k = 'fix.w.' + m[1], w = t(k) !== k ? t(k) : t('fix.w.other'); if (!codes.includes(w)) codes.push(w); }
      else if (c === 'path:ref') rest.push('§' + t('srv.pathRef'));
      else if (c === 'path:perm') rest.push('§' + t('srv.pathPerm'));
      else if (c === 'path:text') rest.push('§' + t('pe.needText'));
      else {
        const a = /^([a-z]+):/.exec(c), k = a && 'fix.w.' + a[1];
        if (a && a[1] !== 'org' && a[1] !== 'yt' && t(k) !== k) rest.push('§' + t('fix.in', {w: t(k)})); else rest.push(c);
      }
    });
    const said = rest.filter(c => c[0] === '§').map(c => c.slice(1)), raw = rest.filter(c => c[0] !== '§');
    const a = [raw.length ? _fd(raw.join(', ')) : '', ...said.filter((c, i) => said.indexOf(c) === i)].filter(Boolean).join(', ');
    return [a, ...codes.map(w => t('fix.code', {w}))].filter(Boolean).join(', ');
  };
}

/* The "by" line with the logo under the sign-in card and at the bottom of the menu goes; the
   Vesta Core Labs logo stays in About, centered */
(function () {
  const s = document.createElement('style');
  s.textContent = `html body .r10by{display:none!important}
html body .vclside,html body .vcllogo{display:flex;justify-content:center;align-items:center}
html body .vcllogo .ab-plate{display:flex;justify-content:center}
html body .vcllogo .ab-plate img{margin-inline:auto}`;
  document.head.appendChild(s);
})();

/* email choice: the same words as the app, and two rows of two instead of three and one leftover */
Object.assign(I18N.he, {'s2.mailH': 'כל התראה מופיעה בפעמון. כאן בוחרים אם לקבל אותן גם במייל, ומתי.'});
Object.assign(I18N.en, {'s2.mailH': 'Every notification shows in the bell. Choose whether to get them by email too, and when.'});
(function () {
  const s = document.createElement('style');
  /* two rows of two only where four do not fit in a row (a phone); on a wide page it is a seg like every other one
 */
  s.textContent = `@media (max-width:700px){html body .seg:has(button[onclick*="'notif','mail'"]),html body .seg:has(button[onclick*="setOrg('mailDef'"]){display:grid!important;grid-template-columns:1fr 1fr;gap:4px;width:100%}
html body .seg:has(button[onclick*="'notif','mail'"]) button,html body .seg:has(button[onclick*="setOrg('mailDef'"]) button{width:100%;justify-content:center;text-align:center}}`;
  document.head.appendChild(s);
})();
/* light or dark "by the device", the same words in the app */
Object.assign(I18N.he, {'me.device': 'לפי המכשיר'});
Object.assign(I18N.en, {'me.device': 'Device setting'});

/* /?privacy opens the privacy notice at once, for the app's sign-in screen (the same notice as under the site's sign-in) */
(function () {
  try { if (new URLSearchParams(location.search).has('privacy')) setTimeout(() => { try { privacyNotice(); } catch (e) {} }, 400); } catch (e) {}
})();
