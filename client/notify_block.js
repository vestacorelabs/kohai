/* ================= notifications and their emails (B8, B7) =================
   The server writes the notifications (app/notify.py) from changes it checked. The page shows them on
   the bell, marks them read (D.nread, as before), and opens the post or the onboarding when one is clicked.
   In Settings: which kinds ring the bell, and whether they also come by email. */
Object.assign(I18N.he,{'nts.comment':'{n} הגיב על "{x}"','nts.answer':'{n} ענה על השאלה שלך "{x}"','nts.accepted':'{n} סימן שהתשובה שלך ב"{x}" היא זו שעבדה',
 'nts.taskWait':'{n} שלח את "{x}" לאישור שלך','nts.taskOk':'{m} אישר את "{x}"','nts.taskBack':'{m} החזיר את "{x}" עם הערה',
 'nt.gaps':'חיפושים שלא מצאו כלום, סיכום שבועי במייל','nt.gapsH':'לעורכים ולמנהלים: כל חיפוש כזה הוא מדריך שמישהו היה צריך.',
 'mail.comment.s':'תגובה חדשה על "{x}"','mail.comment':'{n} הגיב על הפרסום שלך "{x}":',
 'mail.taskOk.s':'המשימה "{x}" אושרה','mail.taskOk':'{m} אישר את המשימה "{x}". אפשר להמשיך לפריט הבא במסלול.',
 'mail.digest.s':'{n} התראות מהשבוע האחרון','mail.digest':'זה מה שקרה בשבוע האחרון בפרסומים ובחפיפה שלך:',
 'mail.n.comment':'תגובה חדשה','mail.w.comment':'למי שכתב את הפרסום','mail.n.taskOk':'משימה אושרה','mail.w.taskOk':'לעובד החדש',
 'mail.n.digest':'סיכום שבועי','mail.w.digest':'למי שבחר "סיכום שבועי"',
 'mail.why.comment':'אפשר לכבות את המיילים האלה בפרופיל, תחת "הגדרות".','mail.why.taskOk':'אתה בחפיפה.','mail.why.digest':'בחרת לקבל סיכום שבועי. משנים את זה בפרופיל, תחת "הגדרות".',
 'mail.why.answer':'אפשר לכבות את המיילים האלה בפרופיל, תחת "הגדרות".','mail.why.accepted':'אפשר לכבות את המיילים האלה בפרופיל, תחת "הגדרות".',
 'mail.why.gaps':'קיבלת את זה כעורך או מנהל. אפשר לכבות בפרופיל, תחת "הגדרות".','mail.gaps':'אלה חיפושים מהשבוע האחרון שלא מצאו אף פרסום:',
 'srv.mailS':'דרכו המערכת שולחת מיילים: חשבון חדש, איפוס סיסמה, חפיפה, תשובות ותגובות, סיכום שבועי וקודי כניסה.'});
Object.assign(I18N.en,{'nts.comment':'{n} commented on “{x}”','nts.answer':'{n} answered your question “{x}”','nts.accepted':'{n} marked your answer on “{x}” as the one that worked',
 'nts.taskWait':'{n} sent “{x}” for your approval','nts.taskOk':'{m} approved “{x}”','nts.taskBack':'{m} sent back “{x}” with a note',
 'nt.gaps':'Searches that found nothing, weekly by email','nt.gapsH':'For editors and managers: each one is a guide someone needed.',
 'mail.comment.s':'New comment on “{x}”','mail.comment':'{n} commented on your post “{x}”:',
 'mail.taskOk.s':'The task “{x}” was approved','mail.taskOk':'{m} approved the task “{x}”. You can go on to the next item on the path.',
 'mail.digest.s':'{n} notifications from the last week','mail.digest':'This is what happened last week on your posts and your onboarding:',
 'mail.n.comment':'New comment','mail.w.comment':'To the writer of the post','mail.n.taskOk':'Task approved','mail.w.taskOk':'To the new hire',
 'mail.n.digest':'Weekly summary','mail.w.digest':'To whoever chose “Weekly summary”',
 'mail.why.comment':'You can turn these emails off in Profile, Settings.','mail.why.taskOk':'You are in onboarding.','mail.why.digest':'You chose a weekly summary. Change it in Profile, Settings.',
 'mail.why.answer':'You can turn these emails off in Profile, Settings.','mail.why.accepted':'You can turn these emails off in Profile, Settings.',
 'mail.why.gaps':'You get this as an editor or manager. You can turn it off in Profile, Settings.','mail.gaps':'These searches from the last week found no post:',
 'srv.mailS':'The system sends email through it: new account, password reset, onboarding, answers and comments, the weekly summary and sign-in codes.'});

const NOTE_ICON={comment:'chat',answer:'forum',accepted:'verified',taskWait:'pending_actions',taskOk:'task_alt',taskBack:'undo'};
function noteDate(ts){const d=new Date(ts*1000),n=new Date();const hm=d.toTimeString().slice(0,5);
 return d.toDateString()===n.toDateString()?hm:`${d.getDate()}.${d.getMonth()+1} ${hm}`}
function noteText(n){const v=n.v||{};return t('nts.'+n.k,{n:v.n||'',m:v.m||'',x:v['x_'+S.L]||v.x||v.x_he||v.x_en||''})}
myNotes=function(){return (D.notes||[]).map(n=>[n.id,n.k,NOTE_ICON[n.k]||'notifications',noteText(n),noteDate(n.ts)])};
/* a click opens what the notification is about; the read list keeps only what is still shown */
markRead=(function(prev){return function(all,id){prev(all,id);const u=me();if(D.nread&&D.nread[u.id]){const have=new Set((D.notes||[]).map(n=>n.id));D.nread[u.id]=D.nread[u.id].filter(x=>have.has(x)||!/^sn/.test(x))}
 if(all||!id)return;const n=(D.notes||[]).find(x=>x.id===id);if(!n)return;const v=n.v||{};
 setTimeout(()=>{if(M)closeModal();if(v.post&&postById(v.post))openPost(v.post);else if(n.k.indexOf('task')===0)go('path')},0)}})(markRead);

/* Settings: the notification switches are back (the server sends them now). "New posts in tags"
   is not sent by the server yet, so it is not offered. Editors and managers choose the weekly gaps email. */
Object.assign(NOTIFDEF,{gaps:1});
(function(){const prevRender=render;render=function(){prevRender();
 const nt=me()&&notifOf(me());const lab=t('nt.k.newtag');
 document.querySelectorAll('section.setsec .setrow, section.setsec .swrow, section.setsec label').forEach(r=>{if(r.textContent.trim().indexOf(lab)===0&&r.closest('section.setsec')){const row=r.closest('.setrow,.swrow')||r;row.remove()}});
 /* the personal "searches that found nothing, in the weekly email" switch was removed: it
    repeated the organization's own "Searches with no results" in "Emails the system sends", which decides it. */
 }})();

/* the emails page: every email this server sends, with the organization logo as in the real email */
MAILS.length=0;MAILS.push('welcome','reset','onbStart','taskWait','taskBack','taskOk','answer','accepted','comment','digest','gaps');
mailData=(function(prev){return function(k,L){
 if(!['comment','taskOk','digest'].includes(k))return prev(k,L);
 const T=(x,v)=>{const o=S.L;S.L=L;const r=t(x,v);S.L=o;return r};const org=nm(D.org.name,L);const he=L==='he';
 const link=(O('qrBase')||'https://kohai.example.com/').replace(/#.*$/,'');
 const who=he?'נועה ברק':'Noa Barak',by=he?'יוסי כהן':'Yossi Cohen',x=he?'חיבור מדפסת רשת לפי כתובת IP':'Add a network printer by IP';
 const m={comment:{to:'noa@example.com',who,btn:'mail.b.post',v:{n:by,x},quote:he?'עבד לי, רק שהיה צריך להפעיל מחדש את הספולר.':'Worked for me, I only had to restart the spooler.'},
  taskOk:{to:'noa@example.com',who,btn:'mail.b.path',v:{m:by,x:he?'להתקין מדפסת רשת בעמדה ולצלם את דף הניסיון':'Install a network printer at a desk and photo the test page'}},
  digest:{to:'noa@example.com',who,btn:'mail.b.signin',v:{n:3},list:[[T('nts.answer',{n:by,x:he?'קורא כרטיסים לא מזוהה':'Card reader not detected'}),''],[T('nts.comment',{n:by,x}),''],[T('nts.taskOk',{m:by,x:he?'לחבר קיסטון':'Crimp a keystone'}),'']]}}[k];
 return Object.assign(m,{subject:T('mail.'+k+'.s',m.v),body:T('mail.'+k,m.v),btnT:T(m.btn),hi:T('mail.hi',{n:m.who}),foot:T('mail.foot',{org}),why:T('mail.why.'+k),link,L,T})}})(mailData);

/* YouTube off in the settings: the server refuses a new YouTube video too */
Object.assign(I18N.he,{'srv.ytOff':'סרטונים מ-YouTube כבויים בהגדרות הארגון, ולכן הסרטון לא נשמר.'});
Object.assign(I18N.en,{'srv.ytOff':'YouTube videos are off in the organization settings, so the video was not saved.'});
srvDenied=(function(prev){return function(errs){if((errs||[]).includes('yt:off'))return t('srv.ytOff');return prev(errs)}})(srvDenied);

/* no notifications is not the same as all kinds switched off */
Object.assign(I18N.he,{'nt.empty':'אין התראות כרגע.'});Object.assign(I18N.en,{'nt.empty':'No notifications right now.'});
openNotifs=(function(prev){return function(){prev();const b=$('mBody');if(!b)return;const nt=notifOf(me());const anyOn=['comment','answer','accepted','task'].some(k=>nt[k]);
 if(anyOn&&!myNotes().length)b.querySelectorAll('p.muted').forEach(p=>{if(p.textContent===t('nt.none'))p.textContent=t('nt.empty')})}})(openNotifs);
