/* ================= Onboarding by job and by unit, practice sets in every category,
   posts for chosen units, the open-pages limit, linked accounts that really switch, issues marked as fixed,
   clearer writing, the organization's about text and its job list, the system name and logo, the back button,
   and less empty space. Loaded last, so its texts and functions win. ================= */
const R10={tab:null,tid:null,learn:0,dr:null,db:null,revPost:null};
const JOBS=/*__JOBS__*/[];

/* ---------------- texts ---------------- */
Object.assign(I18N.he,{
 'own.badge':'מנהל ראשי','own.t':'המנהל הראשי','own.h':'אדם אחד, והוא היחיד שמנהל את מנהלי המערכת האחרים: חוסם, מאפס, מוריד הרשאה ומוחק. מנהל מערכת אחר לא נוגע בו ולא באחרים.','own.is':'המנהל הראשי עכשיו: {n}','own.you':'אתה המנהל הראשי.','own.to':'להעביר את התפקיד ל','own.go':'העברה','own.q':'להעביר את התפקיד של המנהל הראשי ל{n}? אחרי זה הוא יוכל לנהל אותך, ואתה לא תוכל לנהל אותו.','own.none':'אין עוד מנהלי מערכת להעביר להם.','own.lock':'רק המנהל הראשי ({n}) משנה מנהלי מערכת אחרים.','own.done':'התפקיד עבר ל{n}','srv.owner':'רק המנהל הראשי מעביר את התפקיד, ורק למנהל מערכת פעיל אחר.',
 'r10.menu':'תפריט','r10.by':'מבית','r10.toOrgPost':'הפרסום הזה שייך לארגון. עוברים לחשבון הארגוני…',
 /* onboarding on the home screen */
 'w.title':'חפיפה','px.t':'פרוקסי לפני השרת','px.h':'אם השרת יושב מאחורי פרוקסי או מאזן עומסים, כל הבקשות מגיעות מהכתובת שלו. כותבים כאן את הכתובות שלו, והשרת יקרא את כתובת המשתמש שהפרוקסי מעביר. הנעילה אחרי ניסיונות כושלים והיומן יעבדו לפי כל משתמש. מכתובת שלא כתובה כאן, השרת מתעלם ממה שהבקשה טוענת. הפקודה sudo kohai proxy כתובת בשרת כותבת כאן את הכתובת לבד.','px.l':'כתובות הפרוקסי (כתובת או טווח, מופרדים בפסיק)','px.bad':'אחת הכתובות לא תקינה. כותבים כתובת או טווח, למשל 10.0.0.5 או 172.18.0.0/16, עד 20.','r10.fy':'בשבילך','r10.fyPost':'חדש ב{x}','r10.fyDrill':'תרגול שעוד לא עברת','w.path':'החפיפה שלך: {a} מתוך {b}','r10.wNext':'הבא בתור: {x}','r10.wBack':'משימה חזרה אליך עם הערה','r10.wBackS':'{x}',
 'r10.wMine':'{n} משימות שלך מחכות לאישור של {m}','r10.wMine1':'משימה אחת שלך מחכה לאישור של {m}','r10.wMineS':'החונך שלך מאשר או מחזיר עם הערה',
 'r10.wMentee':'{n} שלח {k} משימות לאישור שלך','r10.wMentee1':'{n} שלח משימה לאישור שלך','r10.wMenteeS':'אתה החונך שלו בחפיפה',
 /* issues */
 'r10.isOpen':'התקלה עוד פתוחה','r10.isOpenS':'עוד לא נכתב איך פותרים אותה.','r10.isFixed':'התקלה נפתרה','r10.isFixedBy':'סימן: {n}, {d}',
 'r10.fixHow':'איך פותרים','r10.markFixed':'סימון שהתקלה נפתרה','r10.editFix':'עריכת הפתרון','r10.reopen':'פתיחה מחדש',
 'r10.fixT':'איך פתרת את התקלה?','r10.fixH':'כותבים מה עשית, שלב אחרי שלב, כל שלב בשורה. מי שייתקל בזה אחריך יעבוד לפי זה.',
 'r10.fixNeed':'צריך לכתוב לפחות כמה מילים על הפתרון.','r10.fixSaved':'התקלה סומנה כפתורה','r10.reopened':'התקלה נפתחה מחדש',
 'r10.fixOther':'מצאת פתרון? כותבים אותו בתגובה, ו{n} יוכל לסמן שהתקלה נפתרה.','r10.fixSave':'שמירה וסימון שנפתרה',
 'ev.fixed':'סימן שהתקלה נפתרה: {x}','ev.reopen':'פתח מחדש את התקלה: {x}',
 /* writing */
 'r10.new.guide':'מדריך חדש','r10.new.issue':'תקלה חדשה','r10.new.question':'שאלה חדשה','r10.new.file':'קובץ חדש',
 'r10.s.type':'מה כותבים','r10.s.details':'פרטים','r10.s.body.guide':'השלבים','r10.s.body.issue':'התקלה','r10.s.body.question':'פרטים על השאלה','r10.s.body.file':'תיאור הקובץ',
 'r10.s.who':'מי יקרא','r10.s.media':'תמונות, סרטונים וקישורים','r10.s.check':'בדיקה ופרסום',
 'r10.t.guide':'שם המדריך','r10.t.issue':'מה התקלה, במשפט','r10.t.question':'השאלה','r10.t.file':'שם הקובץ',
 'r10.pub.guide':'פרסום המדריך','r10.pub.issue':'פרסום התקלה','r10.pub.question':'פרסום השאלה','r10.pub.file':'פרסום הקובץ',
 /* who reads */
 'r10.v.org':'כל {org}','r10.v.unit':'רק {u}','r10.v.pick':'יחידות שאבחר','r10.v.pickS':'למשל סיסטם ורשתות, בלי IT',
 'r10.v.whyOrg':'מתאים לרוב המדריכים והתקלות.','r10.v.whyUnit':'מתאים למה שרלוונטי רק ל{u}: ציוד שיש רק אצלכם, נוהל פנימי, כתובות של אתר אחד.',
 'r10.v.whyPick':'מתאים למשהו שרק צוותים מסוימים צריכים, או שלא כדאי שכולם יקראו. יחידה כוללת גם את היחידות שמתחתיה.',
 'r10.v.none':'צריך לבחור לפחות יחידה אחת.','r10.v.sum':'יוכלו לקרוא: {n}','r10.v.units':'{a} ועוד {n}',
 /* accounts */
 'acc.myPubT':'החשבון הציבורי המקושר','acc.myOrgT':'החשבון הארגוני המקושר',
 'r10.nowOrg':'עכשיו אתה בחשבון הארגוני של {org}. ברשת הציבורית אתה מופיע בחשבון הזה:','r10.nowPub':'עכשיו אתה בחשבון הציבורי. החשבון שלך בארגון:',
 'r10.badgeOrg':'חשבון ארגוני','r10.badgePub':'חשבון ציבורי','r10.pubDet':'זה החשבון הציבורי שלך. אין לו יחידה או תפקיד בארגון, ואת הפרטים בו משנים כאן.',
 /* jobs */
 'r10.job':'תפקיד','r10.jobNone':'בלי תפקיד','r10.jobH':'התפקיד קובע איזו חפיפה העובד יקבל, כי לכל תפקיד אפשר לבנות חפיפה משלו.','r10.jobOwn':'תפקידים שהארגון הוסיף',
 'r10.jobsT':'תפקידים בארגון','r10.jobsH':'במערכת יש רשימה של {n} תפקידים בעברית ובאנגלית, מזוטר ומתמחה ועד הנהלה. כאן מוסיפים תפקיד שחסר בה.',
 'r10.jobAdd':'הוספת תפקיד','r10.jobHe':'השם בעברית','r10.jobEn':'השם באנגלית','r10.jobNeed':'צריך שם בעברית או באנגלית.','r10.jobDup':'כבר יש תפקיד בשם הזה.',
 'r10.jobDel':'הסרה','r10.jobList':'הרשימה המלאה','r10.jobOwnNone':'הארגון עוד לא הוסיף תפקידים משלו.','r10.jobPh':'למשל: טכנאי שטח',
 /* about */
 'r10.aboutT':'אודות הארגון','r10.aboutH':'כמה שורות על הארגון: מה עושים, איפה, ולמי פונים. מופיע בראש עמוד "אודות" לכל מי שבארגון.',
 'r10.aboutHe':'בעברית','r10.aboutEn':'באנגלית','r10.aboutSave':'שמירה','r10.saved':'נשמר','r10.aboutLong':'עד 1500 תווים בכל שפה.','r10.aboutHead':'אודות {org}',
 /* tabs */
 'r10.tabsT':'המערכת כבר פתוחה ב-{n} לשוניות','r10.tabs1T':'המערכת כבר פתוחה בלשונית אחרת',
 'r10.tabsP':'אפשר לעבוד בעד {n} לשוניות בבת אחת, בכל המכשירים יחד. סוגרים אחת מהן ולוחצים "לנסות שוב".','r10.tabs1P':'אפשר לעבוד בלשונית אחת בכל פעם, בכל המכשירים יחד. סוגרים את הלשונית השנייה ולוחצים "לנסות שוב".',
 'r10.tabsRetry':'לנסות שוב','r10.tabsOut':'יציאה מהחשבון','r10.tabsWait':'טוען…',
 'r10.maxTabs':'כמה לשוניות פתוחות לאדם','r10.maxTabsH':'בכל המכשירים יחד. לשונית מעבר לזה לא נטענת, ומי שפותח אותה רואה הסבר.','r10.maxTabs0':'בלי הגבלה',
 'r10.secT':'תרגול','r10.drillShow':'להראות את התשובות הנכונות אחרי ניסיון','r10.drillShowH':'כשזה כבוי, רואים רק מה נכון ומה לא, וצריך לחזור לחומר.',
 /* practice */
 'side.learn':'תרגול','dr.title':'תרגול ומבחנים','dr.lead':'מבחנים, הדרכות ומשימות מעשיות לפי תחום. כל אחד בארגון מתרגל, והעורכים בונים.',
 'dr.k.quiz':'מבחן','dr.k.walk':'הדרכה','dr.k.task':'משימה מעשית',
 'dr.kH.quiz':'שאלות עם תשובה נכונה. עוברים כשכל התשובות נכונות.','dr.kH.walk':'הסבר שלב אחרי שלב, עם שאלות בדרך.','dr.kH.task':'רשימת פעולות לעשות בפועל, עם סימון לכל אחת.',
 'dr.new':'בניית תרגול','dr.empty':'עוד אין תרגולים כאן.','dr.emptyB':'אפשר לבנות את הראשון: מבחן, הדרכה או משימה מעשית.','dr.emptyM':'כשהעורכים יבנו תרגולים, הם יופיעו כאן.',
 'dr.items':'{n} פריטים','dr.items1':'פריט אחד','dr.best':'הכי טוב: {x}','dr.passed':'עברת','dr.notYet':'עוד לא ניסית','dr.tries':'{n} ניסיונות',
 'dr.start':'להתחיל','dr.again':'לנסות שוב','dr.edit':'עריכה','dr.del':'מחיקה','dr.delQ':'למחוק את "{x}"? גם התוצאות שלו נמחקות, והוא יורד ממסלולי החפיפה.',
 'dr.of':'{a} מתוך {b}','dr.next':'הבא','dr.prev':'הקודם','dr.finish':'סיום ובדיקה','dr.true':'נכון','dr.false':'לא נכון',
 'dr.pickOne':'בוחרים תשובה אחת','dr.pickMany':'בוחרים את כל התשובות הנכונות','dr.orderH':'מסדרים בחיצים, מהראשון לאחרון','dr.textH':'כותבים את התשובה',
 'dr.did':'עשיתי את זה','dr.doH':'מסמנים רק אחרי שעשית את זה בפועל','dr.left':'יש {n} פריטים בלי תשובה. אפשר לסיים בכל זאת, והם ייחשבו שגויים.','dr.left1':'יש פריט אחד בלי תשובה. אפשר לסיים בכל זאת, והוא ייחשב שגוי.',
 'dr.res':'{a} מתוך {b} נכונות','dr.pass':'עברת את התרגול','dr.self':'בדיקה עצמית: מי שתרגל השווה בעצמו את התשובות הכתובות לתשובה לדוגמה','dr.fail':'עוד לא. עוברים על מה שלא היה נכון ומנסים שוב.','dr.right':'נכון','dr.wrong':'לא נכון',
 'dr.answer':'התשובה הנכונה: {x}','dr.closedPath':'הפריט בחפיפה נסגר','dr.back':'חזרה לתרגולים','dr.check':'בודק…','dr.up':'למעלה','dr.down':'למטה',
 'dr.team':'התוצאות של האנשים שלך','dr.teamH':'מי שאתה החונך שלו או המנהל שלו.','dr.inCat':'תרגול ב{c}','dr.all':'לכל התרגולים','dr.catAll':'כל התחומים',
 'db.new':'תרגול חדש','db.edit':'עריכת תרגול','db.kind':'סוג','db.cat':'תחום','db.name':'שם התרגול','db.desc':'הסבר קצר (לא חובה)','db.items':'הפריטים','db.add':'הוספה:',
 'db.t.info':'הסבר','db.t.one':'תשובה אחת נכונה','db.t.many':'כמה תשובות נכונות','db.t.tf':'נכון או לא נכון','db.t.order':'סידור לפי הסדר','db.t.text':'תשובה כתובה','db.t.do':'פעולה לביצוע',
 'db.q':'השאלה','db.qInfo':'כותרת','db.qDo':'מה צריך לעשות','db.body':'הטקסט','db.bodyQ':'הסבר לשאלה (לא חובה)','db.opts':'התשובות, אחת בכל שורה','db.optsOrder':'השלבים בסדר הנכון, אחד בכל שורה. המערכת מערבבת אותם.',
 'db.right':'מסמנים את התשובות הנכונות','db.right1':'מסמנים את התשובה הנכונה','db.tfKey':'התשובה הנכונה','db.textKey':'תשובות שמתקבלות, אחת בכל שורה','db.textKeyH':'בלי הבדל בין אותיות גדולות וקטנות, רווחים, פיסוק וניקוד.',
 'db.save':'שמירת התרגול','db.cancel':'ביטול','db.rm':'הסרה','db.n':'פריט {n}','db.saved':'התרגול נשמר','db.deleted':'התרגול נמחק','db.optsFirst':'קודם כותבים את התשובות, ואז מסמנים.',
 'drill:perm':'רק עורכים ומנהלים בונים תרגולים.','drill:cat':'צריך לבחור תחום.','drill:title':'צריך שם לתרגול, עד 120 תווים.','drill:items':'צריך לפחות פריט אחד שעונים עליו או עושים אותו.',
 'drill:opts':'בכל שאלה עם תשובות צריך 2 עד 8 תשובות.','drill:key':'צריך לסמן תשובה נכונה בכל שאלה.','drill:text':'בכל פריט צריך טקסט.','drill:code':'יש בטקסט משהו שנראה כמו קוד, והשרת לא שומר אותו.',
 'drill:gone':'התרגול כבר לא קיים.','drill:many':'הגעתם למספר המרבי של תרגולים.','drill:org':'תרגולים יש רק בחשבון הארגוני.',
 'ev.drill':'שמר תרגול: {x}','ev.drillDel':'מחק תרגול: {x}','ev.drillTry':'ניסה את התרגול {x}: {n}',
 /* paths by job and unit */
 'path.drill':'תרגול','pe.drill':'התרגול','pe.pickDrill':'לבחור תרגול','pe.needDrill':'צריך לבחור תרגול.','pe.noDrills':'עוד אין תרגולים. בונים אותם בעמוד התרגול.',
 'pt.which':'איזה מסלול','pt.org':'המסלול של הארגון','pt.job':'לתפקיד: {x}','pt.unit':'ליחידה: {x}','pt.addJob':'מסלול לתפקיד','pt.addUnit':'מסלול ליחידה','pt.pick':'בחירה…',
 'pt.rule':'כל עובד מקבל את המסלול של התפקיד שלו. אם אין כזה, את המסלול של היחידה שלו או של יחידה מעליה. ואם גם זה אין, את המסלול של הארגון.',
 'pt.uses':'מקבלים אותו עכשיו: {n}','pt.yours':'המסלול שלך: {x}','pt.yoursOrg':'המסלול של הארגון','pt.title':'מסלולי החפיפה','pt.n':'{n} מסלולים',
 'pt.open':'פתיחה','pt.unitNote':'אתה בונה את המסלולים של היחידות שאתה עורך או מנהל.','srv.pathKey':'אין תפקיד או יחידה כאלה.','srv.unitsPerm':'בחירת יחידות מסוימות שמורה לעורכים, למנהלי יחידות ולמנהלי מערכת.','srv.pathDrill':'התרגול שבמסלול כבר לא קיים.'});
Object.assign(I18N.en,{
 'own.badge':'Primary admin','own.t':'The primary admin','own.h':'One person, and the only one who manages the other system admins: blocks, resets, takes the role away and deletes. Another system admin touches neither them nor the others.','own.is':'The primary admin now: {n}','own.you':'You are the primary admin.','own.to':'Hand the role to','own.go':'Hand over','own.q':'Hand the primary admin role to {n}? Then they can manage you, and you cannot manage them.','own.none':'There are no other system admins to hand it to.','own.lock':'Only the primary admin ({n}) changes other system admins.','own.done':'The role went to {n}','srv.owner':'Only the primary admin hands the role over, and only to another active system admin.',
 'r10.menu':'Menu','r10.by':'By','r10.toOrgPost':'This post belongs to the organization. Switching to the organization account…',
 'w.title':'Onboarding','px.t':'Proxy in front of the server','px.h':'If the server sits behind a proxy or a load balancer, every request comes from its address. Write its addresses here, and the server will read the user address the proxy passes on. The lockout after failed sign-ins and the log then work per user. From any address not listed here, the server ignores what the request claims. The command sudo kohai proxy ADDRESS on the server writes the address here by itself.','px.l':'Proxy addresses (an address or a range, separated by commas)','px.bad':'One of the addresses is not valid. Write an address or a range, for example 10.0.0.5 or 172.18.0.0/16, up to 20.','r10.fy':'For you','r10.fyPost':'New in {x}','r10.fyDrill':'Practice you have not passed yet','w.path':'Your onboarding: {a} of {b}','r10.wNext':'Next: {x}','r10.wBack':'A task came back to you with a note','r10.wBackS':'{x}',
 'r10.wMine':'{n} of your tasks wait for {m} to approve','r10.wMine1':'1 of your tasks waits for {m} to approve','r10.wMineS':'Your mentor approves, or returns it with a note',
 'r10.wMentee':'{n} sent {k} tasks for your approval','r10.wMentee1':'{n} sent a task for your approval','r10.wMenteeS':'You are their onboarding mentor',
 'r10.isOpen':'This issue is still open','r10.isOpenS':'Nobody has written how to fix it yet.','r10.isFixed':'This issue is fixed','r10.isFixedBy':'Marked by {n}, {d}',
 'r10.fixHow':'How to fix it','r10.markFixed':'Mark as fixed','r10.editFix':'Edit the fix','r10.reopen':'Reopen',
 'r10.fixT':'How did you fix it?','r10.fixH':'Write what you did, step by step, one step per line. Whoever runs into this next will follow it.',
 'r10.fixNeed':'Write at least a few words about the fix.','r10.fixSaved':'The issue is marked as fixed','r10.reopened':'The issue is open again',
 'r10.fixOther':'Found a fix? Write it in a comment, and {n} can mark the issue as fixed.','r10.fixSave':'Save and mark as fixed',
 'ev.fixed':'Marked an issue as fixed: {x}','ev.reopen':'Reopened an issue: {x}',
 'r10.new.guide':'New guide','r10.new.issue':'New issue','r10.new.question':'New question','r10.new.file':'New file',
 'r10.s.type':'What are you writing','r10.s.details':'Details','r10.s.body.guide':'The steps','r10.s.body.issue':'The issue','r10.s.body.question':'More about the question','r10.s.body.file':'About the file',
 'r10.s.who':'Who reads it','r10.s.media':'Photos, videos and links','r10.s.check':'Check and publish',
 'r10.t.guide':'Guide name','r10.t.issue':'The issue, in one sentence','r10.t.question':'The question','r10.t.file':'File name',
 'r10.pub.guide':'Publish the guide','r10.pub.issue':'Publish the issue','r10.pub.question':'Publish the question','r10.pub.file':'Publish the file',
 'r10.v.org':'All of {org}','r10.v.unit':'Only {u}','r10.v.pick':'Units I choose','r10.v.pickS':'For example Systems and Networks, without IT',
 'r10.v.whyOrg':'Right for most guides and issues.','r10.v.whyUnit':'For what matters only to {u}: equipment only you have, an internal procedure, the addresses of one site.',
 'r10.v.whyPick':'For something only some teams need, or that not everyone should read. A unit includes the units under it.',
 'r10.v.none':'Choose at least one unit.','r10.v.sum':'Who can read it: {n}','r10.v.units':'{a} and {n} more',
 'acc.myPubT':'Linked public account','acc.myOrgT':'Linked organization account',
 'r10.nowOrg':'You are in your {org} account now. In the public network you appear as this account:','r10.nowPub':'You are in your public account now. Your organization account:',
 'r10.badgeOrg':'Organization account','r10.badgePub':'Public account','r10.pubDet':'This is your public account. It has no unit or job in the organization, and you change its details here.',
 'r10.job':'Job','r10.jobNone':'No job','r10.jobH':'The job decides which onboarding the person gets, since each job can have its own.','r10.jobOwn':'Jobs the organization added',
 'r10.jobsT':'Jobs in the organization','r10.jobsH':'The system has a list of {n} jobs in Hebrew and English, from intern and junior to management. Add a job here when it is missing.',
 'r10.jobAdd':'Add a job','r10.jobHe':'Name in Hebrew','r10.jobEn':'Name in English','r10.jobNeed':'Write a name in Hebrew or in English.','r10.jobDup':'A job with this name already exists.',
 'r10.jobDel':'Remove','r10.jobList':'The full list','r10.jobOwnNone':'The organization has not added jobs of its own.','r10.jobPh':'For example: field technician',
 'r10.aboutT':'About the organization','r10.aboutH':'A few lines about the organization: what it does, where, and who to ask. Shown at the top of About to everyone in the organization.',
 'r10.aboutHe':'In Hebrew','r10.aboutEn':'In English','r10.aboutSave':'Save','r10.saved':'Saved','r10.aboutLong':'Up to 1500 characters in each language.','r10.aboutHead':'About {org}',
 'r10.tabsT':'The system is already open in {n} tabs','r10.tabs1T':'The system is already open in another tab',
 'r10.tabsP':'You can work in up to {n} tabs at once, across all your devices. Close one of them and press "Try again".','r10.tabs1P':'You can work in one tab at a time, across all your devices. Close the other tab and press "Try again".',
 'r10.tabsRetry':'Try again','r10.tabsOut':'Sign out','r10.tabsWait':'Loading…',
 'r10.maxTabs':'Open tabs per person','r10.maxTabsH':'Across all devices. A tab beyond this does not load, and whoever opens it sees why.','r10.maxTabs0':'No limit',
 'r10.secT':'Practice','r10.drillShow':'Show the right answers after a try','r10.drillShowH':'When off, people see only what was right and what was not, and go back to the material.',
 'side.learn':'Practice','dr.title':'Practice and tests','dr.lead':'Tests, walk-throughs and hands-on tasks by field. Everyone in the organization practices, and editors build them.',
 'dr.k.quiz':'Test','dr.k.walk':'Walk-through','dr.k.task':'Hands-on task',
 'dr.kH.quiz':'Questions with a right answer. You pass when every answer is right.','dr.kH.walk':'An explanation step by step, with questions along the way.','dr.kH.task':'Things to actually do, with a check for each.',
 'dr.new':'Build a practice set','dr.empty':'No practice sets here yet.','dr.emptyB':'Build the first one: a test, a walk-through or a hands-on task.','dr.emptyM':'When editors build practice sets, they show up here.',
 'dr.items':'{n} items','dr.items1':'1 item','dr.best':'Best: {x}','dr.passed':'Passed','dr.notYet':'Not tried yet','dr.tries':'{n} tries',
 'dr.start':'Start','dr.again':'Try again','dr.edit':'Edit','dr.del':'Delete','dr.delQ':'Delete "{x}"? Its results are deleted too, and it leaves the onboarding paths.',
 'dr.of':'{a} of {b}','dr.next':'Next','dr.prev':'Back','dr.finish':'Finish and check','dr.true':'True','dr.false':'False',
 'dr.pickOne':'Pick one answer','dr.pickMany':'Pick every right answer','dr.orderH':'Use the arrows, first to last','dr.textH':'Write the answer',
 'dr.did':'I did this','dr.doH':'Check it only after you actually did it','dr.left':'{n} items have no answer. You can finish anyway, and they count as wrong.','dr.left1':'1 item has no answer. You can finish anyway, and it counts as wrong.',
 'dr.res':'{a} of {b} right','dr.pass':'You passed','dr.self':'Self-checked: the written answers were compared with the sample by the person who practiced','dr.fail':'Not yet. Go over what was not right and try again.','dr.right':'Right','dr.wrong':'Not right',
 'dr.answer':'The right answer: {x}','dr.closedPath':'The onboarding item is closed','dr.back':'Back to practice','dr.check':'Checking…','dr.up':'Up','dr.down':'Down',
 'dr.team':'Results of your people','dr.teamH':'People you mentor or manage.','dr.inCat':'Practice in {c}','dr.all':'All practice sets','dr.catAll':'All fields',
 'db.new':'New practice set','db.edit':'Edit practice set','db.kind':'Kind','db.cat':'Field','db.name':'Name','db.desc':'Short description (optional)','db.items':'Items','db.add':'Add:',
 'db.t.info':'Explanation','db.t.one':'One right answer','db.t.many':'Several right answers','db.t.tf':'True or false','db.t.order':'Put in order','db.t.text':'Written answer','db.t.do':'Something to do',
 'db.q':'The question','db.qInfo':'Heading','db.qDo':'What to do','db.body':'The text','db.bodyQ':'More about the question (optional)','db.opts':'The answers, one per line','db.optsOrder':'The steps in the right order, one per line. The system shuffles them.',
 'db.right':'Check the right answers','db.right1':'Check the right answer','db.tfKey':'The right answer','db.textKey':'Accepted answers, one per line','db.textKeyH':'Capital letters, spaces, punctuation and Hebrew points do not matter.',
 'db.save':'Save the practice set','db.cancel':'Cancel','db.rm':'Remove','db.n':'Item {n}','db.saved':'Practice set saved','db.deleted':'Practice set deleted','db.optsFirst':'Write the answers first, then check.',
 'drill:perm':'Only editors and managers build practice sets.','drill:cat':'Choose a field.','drill:title':'The practice set needs a name, up to 120 characters.','drill:items':'Add at least one item to answer or do.',
 'drill:opts':'Each question with answers needs 2 to 8 answers.','drill:key':'Mark a right answer in every question.','drill:text':'Every item needs text.','drill:code':'Something in the text looks like code, and the server does not keep it.',
 'drill:gone':'This practice set no longer exists.','drill:many':'You reached the most practice sets the system keeps.','drill:org':'Practice sets are in the organization account only.',
 'ev.drill':'Saved a practice set: {x}','ev.drillDel':'Deleted a practice set: {x}','ev.drillTry':'Tried the practice set {x}: {n}',
 'path.drill':'Practice set','pe.drill':'The practice set','pe.pickDrill':'Choose a practice set','pe.needDrill':'Choose a practice set.','pe.noDrills':'No practice sets yet. Build them on the Practice page.',
 'pt.which':'Which path','pt.org':'The organization path','pt.job':'For a job: {x}','pt.unit':'For a unit: {x}','pt.addJob':'Path for a job','pt.addUnit':'Path for a unit','pt.pick':'Choose…',
 'pt.rule':'Each person gets the path of their job. Without one, the path of their unit or a unit above it. Without that either, the organization path.',
 'pt.uses':'Who gets it now: {n}','pt.yours':'Your path: {x}','pt.yoursOrg':'The organization path','pt.title':'Onboarding paths','pt.n':'{n} paths',
 'pt.open':'Open','pt.unitNote':'You build the paths of the units you edit or manage.','srv.pathKey':'There is no such job or unit.','srv.unitsPerm':'Choosing specific units is for editors, unit managers and admins.','srv.pathDrill':'A practice set on the path no longer exists.'});

/* ---------------- small helpers ---------------- */
function r10Num(n){return typeof visNum==='function'?visNum(n):String(n)}
function r10Lines(s){return String(s||'').split('\n').map(x=>x.trim()).filter(Boolean)}
function r10Org(){return nm(D.org.name)}
function r10Date(){return new Date().toLocaleDateString('he-IL')}
function r10Err(id,msg){const e=$(id);if(e){e.textContent=msg;e.scrollIntoView&&e.scrollIntoView({block:'center'})}return false}

/* ---------------- jobs: the built-in list and the organization's own ---------------- */
function jobGroups(){const own=((D.org&&D.org.jobs)||[]).filter(j=>j&&j.id);return own.length?[...JOBS,{id:'own',he:t('r10.jobOwn'),en:t('r10.jobOwn'),jobs:own}]:JOBS}
function jobById(id){if(!id)return null;for(const g of jobGroups())for(const j of g.jobs)if(j.id===id)return j;return null}
function jobName(id){const j=jobById(id);return j?(j[S.L]||j.en||j.he):''}
function jobSelect(id,cur,onch,none){return `<select id="${id}" ${onch?`onchange="${onch}"`:''}>${opt('',none||t('r10.jobNone'),!cur)}${jobGroups().map(g=>`<optgroup label="${esc(nm(g))}">${g.jobs.map(j=>opt(j.id,esc(j[S.L]||j.en||j.he),j.id===cur)).join('')}</optgroup>`).join('')}</select>`}

/* ================= open tabs: at most N pages of one account, across devices ================= */
function r10TabId(){let id=null;try{id=sessionStorage.getItem('inf.tab')}catch(e){}
 if(!id){id=Math.random().toString(36).slice(2,12);try{sessionStorage.setItem('inf.tab',id)}catch(e){}}return id}
async function r10TabPost(close){const body=JSON.stringify({id:R10.tid,close:close?1:0});
 const ac=typeof AbortController!=='undefined'?new AbortController():null;const timer=setTimeout(()=>ac&&ac.abort(),4000);
 try{const r=await fetch('/api/tab',{method:'POST',credentials:'same-origin',headers:{'Content-Type':'application/json','x-kohai':'1'},body,signal:ac?ac.signal:undefined});
  const j=await r.json().catch(()=>({}));return {status:r.status,j}}catch(e){return {status:0,j:{}}}finally{clearTimeout(timer)}}
async function r10TabCheck(){const r=await r10TabPost(false);
 if(r.status===409){R10.tab='blocked';R10.tabMax=r.j.max||2}else R10.tab='ok';  /* no answer: open, the limit is not a lock */
 render()}
function r10TabScreen(){const root=$('root');if(!root)return;
 if(R10.tab!=='blocked'){root.innerHTML=`<div class="r10tabs"><p class="muted">${t('r10.tabsWait')}</p></div>`;return}
 const n=R10.tabMax||2;
 root.innerHTML=`<div class="r10tabs"><div class="panel glass">${ms('tab',1)}<h2>${n===1?t('r10.tabs1T'):t('r10.tabsT',{n})}</h2><p>${n===1?t('r10.tabs1P'):t('r10.tabsP',{n})}</p>
  <div class="r10tabs-b"><button class="btn" onclick="R10.tab=null;render();r10TabCheck()">${ms('refresh')}${t('r10.tabsRetry')}</button><button class="btn line" onclick="logout()">${ms('logout')}${t('r10.tabsOut')}</button></div></div></div>`}
(function(){if(!S.me)return;R10.tid=r10TabId();
 const start=()=>{r10TabCheck();
  setInterval(()=>{if(R10.tab==='ok')r10TabPost(false).then(r=>{if(r.status===409){R10.tab='blocked';R10.tabMax=r.j.max||2;render()}})},30000);
  document.addEventListener('visibilitychange',()=>{if(document.visibilityState==='visible'&&R10.tab==='ok')r10TabPost(false).then(r=>{if(r.status===409){R10.tab='blocked';R10.tabMax=r.j.max||2;render()}})});
  window.addEventListener('pagehide',()=>{try{navigator.sendBeacon('/api/tab',new Blob([JSON.stringify({id:R10.tid,close:1})],{type:'application/json'}))}catch(e){}})};
 /* a duplicated tab copies the page's session storage, and with it the id: the tab that answers keeps it */
 if(typeof BroadcastChannel==='undefined'){start();return}
 const me_=Math.random().toString(36).slice(2);let dup=false;const bc=new BroadcastChannel('inf-tabs');
 bc.onmessage=e=>{const m=e.data||{};if(m.from===me_)return;if(m.ask&&m.ask===R10.tid&&R10.tab)bc.postMessage({have:m.ask,from:me_});if(m.have&&m.have===R10.tid&&!R10.tab)dup=true};
 bc.postMessage({ask:R10.tid,from:me_});
 setTimeout(()=>{if(dup){R10.tid=Math.random().toString(36).slice(2,12);try{sessionStorage.setItem('inf.tab',R10.tid)}catch(e){}}start()},200)})();
render=(function(prev){return function(){if(S.me&&R10.tid&&R10.tab!=='ok'){r10TabScreen();return}return prev.apply(this,arguments)}})(render);

/* ================= addresses: a link with a section survives the sign-in, and the back button goes where you came from ================= */
syncHash=(function(prev){return function(){if(!me())return;return prev.apply(this,arguments)}})(syncHash);
/* signed out, the address keeps what it asked for, so it opens after the sign-in (some callers hold the older syncHash) */
stateHash=(function(prev){return function(){if(!me())return location.hash.replace(/^#\/?/,'');return prev.apply(this,arguments)}})(stateHash);
/* where each page was opened from. the first drawing of a page already wrote "here" as the current page,
   so the pages seen before are kept in a short list of their own (hist), with the section of the main screen */
/* (where a page was opened from is written in app_block.js) */
navNote=function(){if(!D||!me())return;const o=navRead();const inPage=(typeof PAGE!=='undefined'&&PAGE)||(typeof PAGE7!=='undefined'&&PAGE7);
 o.cur={url:inPage?location.href.split('#')[0]:location.href,name:curName()};
 o.hist=[o.cur,...(o.hist||[]).filter(x=>x.url.split('#')[0]!==o.cur.url.split('#')[0])].slice(0,12);navWrite(o)};
/* back always goes to the home of the current account (org or public), never a chain of earlier screens */
pageBack=function(){navTo(homeUrl())};
if(typeof guardPage==='function')pageBack=guardPage(pageBack);
if(typeof fixBackButtons==='function')fixBackButtons=function(){document.querySelectorAll('a.backbtn').forEach(a=>{a.href=homeUrl();a.onclick=e=>{if(e.button===0&&!e.ctrlKey&&!e.metaKey){e.preventDefault();pageBack()}}})};

/* ================= the name and logo of the system first; Vesta Core Labs small, at the side ================= */
const R10_PLATE=/<div class="plate"[^>]*>\s*<img class="lg-d"[^>]*><img class="lg-l"[^>]*>\s*<\/div>/;
function r10ByLine(){return `<div class="r10by"><span>${t('r10.by')}</span><div class="plate">${logoImg()}</div></div>`}
loginView=(function(prev){return function(){let h=prev();if(!R10_PLATE.test(h))return h;h=h.replace(R10_PLATE,'');const i=h.lastIndexOf('</div>');return i>0?h.slice(0,i)+r10ByLine()+h.slice(i):h}})(loginView);
if(typeof pwView==='function')pwView=(function(prev){return function(){let h=prev();if(!R10_PLATE.test(h))return h;h=h.replace(R10_PLATE,'');const i=h.lastIndexOf('</div>');return i>0?h.slice(0,i)+r10ByLine()+h.slice(i):h}})(pwView);
sideNav=(function(prev){return function(){return prev().replace(R10_PLATE,r10ByLine())}})(sideNav);
openDrawer=(function(prev){return function(){prev();if(M&&M.bodyFn){const f=M.bodyFn;M.bodyFn=()=>f().replace(/<div class="plate"[^>]*>\s*<img class="lg-d"[\s\S]*?<\/div>/,r10ByLine());renderModal();const sh=document.querySelector('#modal .sheet');if(sh)sh.classList.add('drawer-sheet')}}})(openDrawer);

/* ================= linked accounts: a switch is a new session, so the page loads again as the other account ================= */
r9Switch=function(id){const to=userById(id);toast(t('acc.switching'),-1000);
 return SRV.flush().then(()=>SRV.api('/api/account/switch',{method:'POST',body:JSON.stringify({to:id})})).then(r=>r.json()).then(j=>{
  if(!j.ok){toast(t(j.error));return}
  const onPost=new URLSearchParams(location.search).get('page')==='post';
  const url=onPost?location.href:BASE+'#'+(to&&!(to.units||[]).length?'public':'home');
  try{history.replaceState(null,'',url)}catch(e){}location.reload()}).catch(()=>toast(t('srv.offline')))};
/* the page of an organization post, opened while in the public account: move to the organization account */
siteView=(function(prev){return function(){const u=me();
 if(u&&typeof PAGE7!=='undefined'&&PAGE7==='post'&&!isOrgAcc(u)&&canGoOrg(u)){const id=new URLSearchParams(location.search).get('id');let tried=null;
  try{tried=sessionStorage.getItem('inf.sw')}catch(e){}
  if(id&&!postById(id)&&tried!==id){try{sessionStorage.setItem('inf.sw',id)}catch(e){}setTimeout(()=>r9Switch(linkOf(u).id),0);
   return `<div class="app pagemode">${pageBar()}<main class="pageonly"><div class="panel glass empty">${ms('swap_horiz')}<p>${t('r10.toOrgPost')}</p></div></main></div>`}}
 if(S.site==='learn'&&!S.post&&!(typeof PAGE!=='undefined'&&PAGE)&&!(typeof PAGE7!=='undefined'&&PAGE7)){R10.learn=1;S.site='saved';let h;try{h=prev()}finally{S.site='learn';R10.learn=0}
  return h.replace(/<nav class="bnav glass">[\s\S]*?<\/nav>/,m=>m.replace(/class="on"/g,'class=""'))}
 return prev()}})(siteView);
savedPage=(function(prev){return function(){return R10.learn?learnPage():prev()}})(savedPage);
sideNav=(function(prev){return function(){if(!R10.learn)return prev();S.site='learn';try{return prev()}finally{S.site='saved'}}})(sideNav);

/* the linked account box says where you are now */
myDetails=(function(prev){return function(){const u=me();if(!u||isOrgAcc(u))return prev();
 const row=(l,v,ltr)=>`<div class="pfrow"><span>${l}</span><b ${ltr?'dir="ltr"':'dir="auto"'}>${v||`<i class="muted">${t('pf.none')}</i>`}</b></div>`;
 return `<section class="panel glass"><h4>${ms('badge')}${t('pf.details')}</h4>${row(t('pf.user'),esc(u.username),1)}${row(t('pf.mail'),esc(u.email||''),1)}<p class="small muted" style="margin-top:10px">${t('r10.pubDet')}</p></section>`}})(myDetails);

/* the public home: the fields are the row on top; the side keeps people and open questions */
publicRail=(function(prev){return function(){const h=prev();const parts=h.split('<div class="panel glass">');if(parts.length<4)return h;
 const keep=[parts[1]];if(!/<p class="small muted">/.test(parts[2].split('</h4>')[1]||''))keep.push(parts[2]);return keep.map(x=>'<div class="panel glass">'+x).join('')}})(publicRail);

/* ================= posts for chosen units ================= */
canSeePost=(function(prev){return function(u,p){if(p&&p.vis==='units'&&!p.public&&u){if(!(u.units||[]).length)return false;if(p.by===u.display||(p.byId&&p.byId===u.id))return true;
  if(D.assign.some(a=>a.user===u.id&&a.scope==='org'&&((roleById(a.role)||{}).perms||[]).includes('edit_all')))return true;
  return (u.units||[]).some(x=>(p.units||[]).some(t2=>isUnder(x,t2)))}return prev(u,p)}})(canSeePost);
visLabel=(function(prev){return function(p){if(p&&p.vis==='units'&&!p.public){const ns=(p.units||[]).map(x=>nm(unitById(x)?.name)).filter(Boolean);
  return ['groups',ns.length>2?t('r10.v.units',{a:ns.slice(0,2).join(', '),n:ns.length-2}):ns.join(', ')||'?']}return prev(p)}})(visLabel);
revModal=(function(prev){return function(id){const r=(D.reviews||[]).find(x=>x.id===id);R10.revPost=r?postById(r.post):null;return prev(id)}})(revModal);
closeModal=(function(prev){return function(){R10.revPost=null;return prev.apply(this,arguments)}})(closeModal);
t=(function(prev){return function(k,v,r){if(k==='rev.wOrg'&&R10.revPost&&R10.revPost.vis==='units')return visLabel(R10.revPost)[1];return prev(k,v,r)}})(t);
function r10Aud(vis,units){const u=me();return audience({vis,units:units||[],unit:u.units[0]||'',by:u.display})}
function r10PickUnit(id,on){NP.units=(NP.units||[]).filter(x=>x!==id);if(on)NP.units.push(id);NP.vis='units';render()}
visFix=function(){const u=me();if(!u||!isOrgAcc(u))return;
 const btns=[...document.querySelectorAll('button.scope')].filter(b=>/NP\.vis='(unit|org)'/.test(b.getAttribute('onclick')||''));if(!btns.length)return;
 const sec=btns[0].parentElement;const unit=unitById(u.units[0]);const org=r10Org();const units=flat();
 sec.querySelectorAll('label,button.scope,.aud,details.audlist,.viswhy,.visone').forEach(x=>{if(x.closest('.sw'))return;x.remove()});
 if(units.length<2){if(NP.vis!=='org')NP.vis='org';sec.insertAdjacentHTML('afterbegin',`<h3 class="npsec">${t('r10.s.who')}</h3><p class="visone small">${ms('corporate_fare')}<span>${t('vis2.single',{org:esc(org),n:r10Num(r10Aud('org').length)})}</span></p>`);return}
 const canPick=can('edit_all')||can('curate')||can('manage_users')||can('admin');
 if(!['org','unit','units'].includes(NP.vis)||(NP.vis==='units'&&!canPick))NP.vis='org';
 const au=unit?r10Aud('unit').length:0,ao=r10Aud('org').length;const sameUnit=!unit||au>=ao;if(sameUnit&&NP.vis==='unit')NP.vis='org';
 const opt3=(k,i,title,sub)=>`<button type="button" class="scope ${NP.vis===k?'on':''}" onclick="NP.vis='${k}';render()" aria-pressed="${NP.vis===k}">${ms(i)}<div>${title}<small>${sub}</small></div></button>`;
 const pick=NP.vis==='units'?`<div class="r10units" role="group" aria-label="${t('r10.v.pick')}">${units.map(({u:x,depth})=>{const n=D.users.filter(y=>!y.blocked&&(y.units||[]).some(z=>isUnder(z,x.id))).length;const on=(NP.units||[]).includes(x.id);
   return `<label class="r10unit" style="padding-inline-start:${10+depth*18}px!important"><input type="checkbox" ${on?'checked':''} onchange="r10PickUnit('${x.id}',this.checked)"><span dir="auto">${esc(nm(x.name))}</span><small class="num">${r10Num(n)}</small></label>`}).join('')}</div>`:'';
 const aud=NP.vis==='units'?r10Aud('units',NP.units).length:NP.vis==='unit'?au:ao;
 const why=NP.vis==='units'?t('r10.v.whyPick'):NP.vis==='unit'?t('r10.v.whyUnit',{u:esc(nm(unit.name))}):t('r10.v.whyOrg');
 sec.insertAdjacentHTML('afterbegin',`<h3 class="npsec">${t('r10.s.who')}</h3>${opt3('org','corporate_fare',t('r10.v.org',{org:esc(org)}),r10Num(ao))}${sameUnit?'':opt3('unit','groups',t('r10.v.unit',{u:esc(nm(unit.name))}),r10Num(au))}${canPick?opt3('units','account_tree',t('r10.v.pick'),t('r10.v.pickS')):''}
  ${pick}<p class="viswhy small muted">${why}</p><p class="r10sum small">${ms('visibility')}<span>${t('r10.v.sum',{n:r10Num(aud)})}</span></p><div class="err" id="npUnits-err"></div>`)};
publish=(function(prev){return function(){const vis=NP.vis,units=(NP.units||[]).slice();
 if(vis==='units'&&!isPublicOnly()&&!units.length)return r10Err('npUnits-err',t('r10.v.none'));
 /* the post gets its readers before anything is sent: the page opens only after that */
 const real=openPost;let opened=null;openPost=function(id){opened=id};const before=(D.extra||[]).length;
 try{prev.apply(this,arguments)}finally{openPost=real}
 const p=(D.extra||[])[0];
 if((D.extra||[]).length>before&&p&&!p.public){if(vis==='units'){p.vis='units';p.units=units}else{p.vis=vis==='org'?'org':'unit';delete p.units}NP.units=[];save()}
 if(opened)openPost(opened)}})(publish);

/* ================= writing: a title for the kind, subheadings, and a button that says what it does ================= */
function r10NewPage(){if(!document.querySelector('.r10np-done')&&(S.site==='new'||(typeof PAGE7!=='undefined'&&PAGE7==='new'))){
 const ty=NP.type||'guide';const main=document.querySelector('main');if(!main)return;
 const h1=main.querySelector('.pagehead h1');if(h1&&I18N[S.L]['r10.new.'+ty])h1.textContent=t('r10.new.'+ty);
 const lab=txt=>[...main.querySelectorAll('label')].find(l=>l.textContent.trim()===txt&&!l.closest('.r10units'));
 const head=(el,key)=>{if(el&&!(el.previousElementSibling&&el.previousElementSibling.classList.contains('npsec')))el.insertAdjacentHTML('beforebegin',`<h3 class="npsec">${t(key)}</h3>`)};
 const lt=lab(t('new.what'));if(lt){head(lt,'r10.s.type');lt.classList.add('r10hide')}
 const lc=lab(t('cat.label'));const ln=lab(t('new.t'));head(lc||ln,'r10.s.details');
 if(ln&&I18N[S.L]['r10.t.'+ty])ln.textContent=t('r10.t.'+ty);
 const lb=lab(t('new.body.'+ty));if(lb&&I18N[S.L]['r10.s.body.'+ty]){head(lb,'r10.s.body.'+ty);lb.classList.add('r10hide')}
 /* the side: who reads, then photos and links, then the check right above the button */
 const chk=[...main.querySelectorAll('section.panel h4')].find(h=>h.querySelector('.ms')&&h.querySelector('.ms').textContent==='shield');
 if(chk){const sec=chk.parentElement;const cr=sec.querySelector('#chkres'),md=sec.querySelector('#np-media'),err=sec.querySelector('#npErr');const btn=sec.querySelector('button.btn.gold, button[onclick="publish()"]');
  if(cr&&md&&err){md.insertAdjacentHTML('beforebegin',`<h3 class="npsec">${t('r10.s.media')}</h3>`);
   const wrap=document.createElement('div');wrap.className='r10check';wrap.innerHTML=`<h3 class="npsec">${t('r10.s.check')}</h3>`;wrap.appendChild(cr);chk.remove();err.before(wrap)}
  if(btn&&I18N[S.L]['r10.pub.'+ty]){const ic=btn.querySelector('.ms');btn.innerHTML=(ic?ic.outerHTML:'')+t('r10.pub.'+ty)}}
 main.insertAdjacentHTML('afterbegin','<i class="r10np-done" hidden></i>')}}

/* ================= issues: open or fixed, with the fix in full ================= */
function r10IssuePanel(p){const can=canEditPost(p);const fix=String(p.fix||'').trim();
 if(p.fixed)return `<section class="panel glass r10issue fixed"><div class="r10is-h">${ms('task_alt',1)}<div><b>${t('r10.isFixed')}</b>${p.fixedBy?`<small dir="auto">${esc(t('r10.isFixedBy',{n:p.fixedBy,d:p.fixedAt||''}))}</small>`:''}</div></div>
  ${fix?`<h4>${ms('build')}${t('r10.fixHow')}</h4><div class="r10fix" dir="auto">${esc(fix)}</div>`:''}
  ${can?`<div class="r10is-b"><button class="btn sm line" onclick="r10FixModal('${p.id}')">${ms('edit')}${t('r10.editFix')}</button><button class="btn sm ghost" onclick="r10Reopen('${p.id}')">${ms('restart_alt')}${t('r10.reopen')}</button></div>`:''}</section>`;
 return `<section class="panel glass r10issue open"><div class="r10is-h">${ms('error',1)}<div><b>${t('r10.isOpen')}</b><small>${t('r10.isOpenS')}</small></div></div>
  ${can?`<button class="btn" onclick="r10FixModal('${p.id}')">${ms('task_alt')}${t('r10.markFixed')}</button>`:`<p class="small muted">${t('r10.fixOther',{n:esc(gone(p.by))})}</p>`}</section>`}
function r10FixModal(id){const p=postById(id);if(!p)return;
 openModal(`${ms('task_alt')} ${t('r10.fixT')}`,()=>`<p class="small muted">${t('r10.fixH')}</p><textarea id="r10Fix" rows="7" dir="auto">${esc(p.fix||'')}</textarea><div class="err" id="r10Fix-err"></div>`,
  ()=>{const v=($('r10Fix').value||'').trim();if(v.length<5){$('r10Fix-err').textContent=t('r10.fixNeed');return false}
   p.fixed=true;p.fix=v;p.fixedBy=me().display;p.fixedAt=r10Date();log('ev.fixed',{x:p.title});toast(t('r10.fixSaved'));return true});M.yes=t('r10.fixSave');renderModal()}
function r10Reopen(id){const p=postById(id);if(!p)return;p.fixed=false;log('ev.reopen',{x:p.title});save();render();toast(t('r10.reopened'))}
function r10Issue(){const id=S.post||(typeof PAGE7!=='undefined'&&PAGE7==='post'?new URLSearchParams(location.search).get('id'):null);const p=id&&postById(id);
 if(!p||p.type!=='issue'||p.public)return;const hero=document.querySelector('.hero.t-issue');if(!hero||document.querySelector('.r10issue'))return;
 /* the old status panel (it has a heading) gives way; the description stays first, and the status comes right after it */
 let nx=hero.nextElementSibling;if(nx&&nx.classList.contains('panel')&&nx.querySelector(':scope>h4')){const old=nx;nx=nx.nextElementSibling;old.remove()}
 const desc=nx&&nx.classList.contains('panel')&&!nx.querySelector(':scope>h4')?nx:null;(desc||hero).insertAdjacentHTML('afterend',r10IssuePanel(p))}

/* ================= the home screen: onboarding only, in plain words ================= */
waitRows=function(){const u=me();const rows=[];const pr=pathProgress(u.id);const mentor=D.mentor[u.id]&&userById(D.mentor[u.id]);
 if(pr&&pr.done<pr.total){const nx=pr.next;rows.push({i:'school',t:t('w.path',{a:pr.done,b:pr.total}),s:nx?t('r10.wNext',{x:pathTitle(nx)}):'',go:"go('path')"});
  const back=pathItems(u.id).filter(it=>pathState(u.id,it)===''&&pnote(u.id,it.id).fb);
  back.forEach(it=>rows.push({i:'undo',t:t('r10.wBack'),s:pathTitle(it),go:"go('path')",warn:1}));
  const mine=pathItems(u.id).filter(it=>pathState(u.id,it)==='wait').length;
  if(mine&&mentor)rows.push({i:'hourglass_top',t:t(mine===1?'r10.wMine1':'r10.wMine',{n:mine,m:mentor.display}),s:t('r10.wMineS'),go:"go('path')"})}
 Object.entries(D.mentor||{}).filter(([m,mt])=>mt===u.id).forEach(([m])=>{const x=userById(m);if(!x)return;const k=pathItems(m).filter(it=>pathState(m,it)==='wait').length;
  if(k)rows.push({i:'task_alt',t:t(k===1?'r10.wMentee1':'r10.wMentee',{n:x.display,k}),s:t('r10.wMenteeS'),go:"go('path')"})});
 return rows};
homePage=(function(prev){return function(){let h=prev();if(space()!=='org')return h;
 const c=S.cat&&S.cat!=='all'?catById(S.cat):null;const ds=c?(D.drills||[]).filter(d=>d.cat===c.id):[];
 if(ds.length&&!S.q.trim()){const strip=`<section class="r10drills"><div class="r10dh">${ms('quiz')}<b>${t('dr.inCat',{c:esc(nm(c.name))})}</b><a class="whoa" onclick="S.lcat='${c.id}';go('learn')">${t('dr.all')}</a></div><div class="r10dl">${ds.slice(0,4).map(d=>drillChip(d)).join('')}</div></section>`;
  const i=h.indexOf('<div class="feedbar');if(i>=0)h=h.slice(0,i)+strip+h.slice(i)}
 /* no onboarding left: new posts from his unit and practice sets he did not pass yet */
 if(!S.q.trim()&&!c&&!h.includes('class="waitbox"')){const fy=r10ForYou();if(fy){const i=h.indexOf('<div class="feedbar');if(i>=0)h=h.slice(0,i)+fy+h.slice(i)}}
 return h}})(homePage);
function r10ForYou(){const u=me();if(!u||!(u.units||[]).length)return '';
 const ps=orgPosts().filter(p=>p.by!==u.display&&canSeePost(u,p)&&u.units.some(x=>isUnder(p.unit,x))).slice(0,3);
 const res=(D.drillres||{})[u.id]||{};const ds=(D.drills||[]).filter(d=>!(res[d.id]&&res[d.id].pass)).slice(0,3);
 if(!ps.length&&!ds.length)return '';const ch=ms(S.L==='he'?'chevron_left':'chevron_right');
 const row=(i,b,sm,go)=>`<button class="waitrow" onclick="${go}">${ms(i)}<span><b dir="auto">${b}</b>${sm?`<small dir="auto">${sm}</small>`:''}</span>${ch}</button>`;
 return `<section class="waitbox r10fy" aria-label="${t('r10.fy')}"><h2>${t('r10.fy')}</h2><div class="waitrows">`
  +ps.map(p=>row(TYPES[p.type]||'article',esc(p.title),t('r10.fyPost',{x:esc(nm(unitById(p.unit)?.name||''))}),`openPost('${p.id}')`)).join('')
  +ds.map(d=>row(DR_IC[d.kind]||'quiz',esc(d.title),t('r10.fyDrill'),`drillOpen('${d.id}')`)).join('')
  +`</div></section>`}
function drillChip(d){const r=((D.drillres||{})[S.me]||{})[d.id];return `<button class="r10dchip" onclick="drillOpen('${d.id}')">${ms(DR_IC[d.kind]||'quiz')}<span dir="auto">${esc(d.title)}</span>${r&&r.pass?ms('check_circle',1):''}</button>`}

/* ================= practice sets ================= */
const DR_IC={quiz:'quiz',walk:'school',task:'handyman'};
const DB_TYPES=['one','many','tf','order','text','do','info'];
const DB_IC={info:'notes',one:'radio_button_checked',many:'check_box',tf:'rule',order:'format_list_numbered',text:'edit_note',do:'handyman'};
SITE.forEach(x=>{if((x[0]==='lbl'||x[0]==='sep')&&typeof x[2]!=='function')x[2]=()=>false});  /* the side menu counts entries by place */
SITE.splice(SITE.findIndex(x=>x[0]==='path')+1,0,['learn','quiz',()=>!!me()&&!isPublicOnly()]);
SLUG.learn='practice';UNSLUG.practice='learn';
function canBuildDrill(){return !!me()&&!isPublicOnly()&&(can('admin')||can('curate')||can('edit_all'))}
function drillById(id){return (D.drills||[]).find(d=>d.id===id)||null}
function drillCount(d){const n=(d.items||[]).length;return n===1?t('dr.items1'):t('dr.items',{n})}
function learnPage(){if(R10.dr)return drillPlayer();if(R10.db)return drillBuilder();
 const all=D.drills||[];const cats=(D.cats||[]).filter(c=>all.some(d=>d.cat===c.id));const lc=S.lcat&&cats.some(c=>c.id===S.lcat)?S.lcat:'all';
 const list=all.filter(d=>lc==='all'||d.cat===lc).sort((a,b)=>(b.upd||b.at||0)-(a.upd||a.at||0));const mine=(D.drillres||{})[S.me]||{};
 const card=d=>{const r=mine[d.id];const c=catById(d.cat);
  return `<article class="panel glass r10dcard k-${d.kind}" tabindex="0" role="button" onclick="drillOpen('${d.id}')" onkeydown="if(event.key==='Enter')drillOpen('${d.id}')">
   <div class="r10dk">${ms(DR_IC[d.kind]||'quiz',1)}<span>${t('dr.k.'+d.kind)}</span>${c?`<span class="catm">${ms(c.icon)}${esc(nm(c.name))}</span>`:''}</div>
   <h3 dir="auto">${esc(d.title)}</h3>${d.desc?`<p class="small muted" dir="auto">${esc(d.desc.length>140?d.desc.slice(0,140)+'…':d.desc)}</p>`:''}
   <div class="r10dm"><span>${drillCount(d)}</span>${r?(r.pass?`<span class="ok">${ms('check_circle',1)}${t('dr.passed')}</span>`:`<span>${t('dr.best',{x:r.best})}</span>`):`<span class="muted">${t('dr.notYet')}</span>`}</div>
   ${canBuildDrill()?`<div class="r10db" onclick="event.stopPropagation()"><button class="btn sm line" onclick="drillEdit('${d.id}')">${ms('edit')}${t('dr.edit')}</button></div>`:''}</article>`};
 const team=r10TeamResults();
 return `<div class="pagehead"><div><h1>${t('dr.title')}</h1><span class="muted small">${t('dr.lead')}</span></div>${canBuildDrill()?`<button class="btn" onclick="drillNew()">${ms('add')}${t('dr.new')}</button>`:''}</div>
 ${cats.length>1?`<div class="chips catrow">${[{id:'all',icon:'apps',name:{he:t('dr.catAll'),en:t('dr.catAll')}},...cats].map(c=>`<button class="chip ${lc===c.id?'on':''}" onclick="S.lcat='${c.id}';render()">${ms(c.icon)}<span>${esc(nm(c.name))}</span></button>`).join('')}</div>`:''}
 ${list.length?`<div class="r10dgrid">${list.map(card).join('')}</div>`:`<div class="panel glass empty">${ms('quiz')}<p>${t('dr.empty')}</p><p class="small muted">${t(canBuildDrill()?'dr.emptyB':'dr.emptyM')}</p>${canBuildDrill()?`<button class="btn" onclick="drillNew()">${ms('add')}${t('dr.new')}</button>`:''}</div>`}
 ${team}`}
function r10TeamResults(){const res=D.drillres||{};const rows=[];Object.entries(res).forEach(([uid,m])=>{if(uid===S.me)return;const x=userById(uid);if(!x)return;
  Object.entries(m||{}).forEach(([did,r])=>{const d=drillById(did);if(d)rows.push([x,d,r])})});
 if(!rows.length)return'';
 return `<section class="panel glass r10team"><h4>${ms('groups')}${t('dr.team')}<small>${t('dr.teamH')}</small></h4>${rows.sort((a,b)=>(b[2].at||0)-(a[2].at||0)).slice(0,40).map(([x,d,r])=>`<div class="line">${avaOf(x.display,26)}<span dir="auto">${esc(x.display)}</span><span dir="auto" class="muted">${esc(d.title)}</span><em class="num">${r.pass?(r.self?`<span role="img" title="${t('dr.self')}" aria-label="${t('dr.self')}">${ms('rule',1)}</span>`:ms('check_circle',1)):''}${esc(r.best||r.last||'')}</em></div>`).join('')}</section>`}
function drillOpen(id){const d=drillById(id);if(!d)return;R10.db=null;R10.dr={id,i:0,a:{},res:null,busy:0};if(S.site!=='learn')go('learn');else render();scrollTo(0,0)}
function drillClose(){R10.dr=null;R10.db=null;render();scrollTo(0,0)}
/* the player: one item per screen */
function drillAns(it){const a=R10.dr.a[it.id];if(it.t==='info')return true;if(it.t==='many')return Array.isArray(a)&&a.length>0;if(it.t==='order')return Array.isArray(a);if(it.t==='text')return typeof a==='string'&&a.trim().length>0;return a!==undefined&&a!==null}
function drillSet(id,v){R10.dr.a[id]=v;render()}
function drillMany(id,i,on){const a=new Set(R10.dr.a[id]||[]);if(on)a.add(i);else a.delete(i);R10.dr.a[id]=[...a].sort((x,y)=>x-y);render()}
function drillMove(id,k,d){const it=drillById(R10.dr.id).items.find(x=>x.id===id);const a=(R10.dr.a[id]||it.opts.map((_,i)=>i)).slice();const j=k+d;if(j<0||j>=a.length)return;[a[k],a[j]]=[a[j],a[k]];R10.dr.a[id]=a;render()}
function drillItem(it){const a=R10.dr.a[it.id];const res=R10.dr.res;const done=!!res;const ok=done&&res.res?res.res[it.id]:undefined;
 let body='';
 if(it.t==='info')body=it.body?`<div class="r10dtext" dir="auto">${esc(it.body)}</div>`:'';
 else if(it.t==='one')body=`<p class="small muted">${t('dr.pickOne')}</p><div class="r10opts">${it.opts.map((o,i)=>`<label class="r10opt ${a===i?'on':''}"><input type="radio" name="o_${it.id}" ${a===i?'checked':''} ${done?'disabled':''} onchange="drillSet('${it.id}',${i})"><span dir="auto">${esc(o)}</span></label>`).join('')}</div>`;
 else if(it.t==='many')body=`<p class="small muted">${t('dr.pickMany')}</p><div class="r10opts">${it.opts.map((o,i)=>{const on=(a||[]).includes(i);return `<label class="r10opt ${on?'on':''}"><input type="checkbox" ${on?'checked':''} ${done?'disabled':''} onchange="drillMany('${it.id}',${i},this.checked)"><span dir="auto">${esc(o)}</span></label>`}).join('')}</div>`;
 else if(it.t==='tf')body=`<div class="r10tf">${[true,false].map(v=>`<button type="button" class="btn ${a===v?'':'line'}" ${done?'disabled':''} onclick="drillSet('${it.id}',${v})">${ms(v?'check':'close')}${t(v?'dr.true':'dr.false')}</button>`).join('')}</div>`;
 else if(it.t==='order'){const ord=a||it.opts.map((_,i)=>i);body=`<p class="small muted">${t('dr.orderH')}</p><ol class="r10order">${ord.map((oi,k)=>`<li><span class="num">${k+1}</span><span dir="auto">${esc(it.opts[oi])}</span>${done?'':`<button type="button" class="icon-btn" aria-label="${t('dr.up')}" onclick="drillMove('${it.id}',${k},-1)">${ms('arrow_upward')}</button><button type="button" class="icon-btn" aria-label="${t('dr.down')}" onclick="drillMove('${it.id}',${k},1)">${ms('arrow_downward')}</button>`}</li>`).join('')}</ol>`}
 else if(it.t==='text')body=`<p class="small muted">${t('dr.textH')}</p><input id="dt_${it.id}" dir="auto" maxlength="150" value="${esc(a||'')}" ${done?'disabled':''} oninput="R10.dr.a['${it.id}']=this.value">`;
 else if(it.t==='do')body=`<label class="r10opt r10do ${a===true?'on':''}"><input type="checkbox" ${a===true?'checked':''} ${done?'disabled':''} onchange="drillSet('${it.id}',this.checked)"><span>${t('dr.did')}</span></label><p class="small muted">${t('dr.doH')}</p>`;
 if(it.t!=='info'&&it.body)body=`<div class="r10dtext" dir="auto">${esc(it.body)}</div>`+body;
 let after='';
 if(done&&ok!==undefined){after=`<div class="${ok?'okbox':'warnbox'}">${ms(ok?'check_circle':'cancel',1)}<span>${t(ok?'dr.right':'dr.wrong')}${!ok&&res.key&&res.key[it.id]!==undefined?' · '+esc(drillKeyText(it,res.key[it.id])):''}</span></div>`}
 return `<div class="r10ditem t-${it.t}"><h2 dir="auto">${esc(it.q)}</h2>${body}${after}</div>`}
function drillKeyText(it,k){if(it.t==='one')return t('dr.answer',{x:it.opts[k]});if(it.t==='many')return t('dr.answer',{x:k.map(i=>it.opts[i]).join(', ')});
 if(it.t==='tf')return t('dr.answer',{x:t(k?'dr.true':'dr.false')});if(it.t==='order')return t('dr.answer',{x:k.map(i=>it.opts[i]).join(' ← ')});if(it.t==='text')return t('dr.answer',{x:k[0]});return ''}
function drillPlayer(){const st=R10.dr;const d=drillById(st.id);if(!d){R10.dr=null;return learnPage()}
 const items=d.items;const res=st.res;
 if(res&&st.i>=items.length){const pass=res.pass;
  return `<div class="pagehead"><div><h1 dir="auto">${esc(d.title)}</h1><span class="muted small">${t('dr.k.'+d.kind)}</span></div><button class="btn line" onclick="drillClose()">${ms(S.L==='he'?'arrow_forward':'arrow_back')}${t('dr.back')}</button></div>
  <section class="panel glass r10dres ${pass?'pass':'fail'}">${ms(pass?'verified':'replay',1)}<div><h2>${pass?t('dr.pass'):t('dr.res',{a:res.right,b:res.n})}</h2><p>${pass?t('dr.res',{a:res.right,b:res.n}):t('dr.fail')}</p>${res.closed&&res.closed.length?`<p class="okbox">${ms('school',1)}<span>${t('dr.closedPath')}</span></p>`:''}</div>
   <div class="r10db"><button class="btn" onclick="drillOpen('${d.id}')">${ms('replay')}${t('dr.again')}</button></div></section>
  <div class="r10dreview">${items.filter(it=>it.t!=='info').map(it=>`<section class="panel glass">${drillItem(it)}</section>`).join('')}</div>`}
 const it=items[Math.min(st.i,items.length-1)];const k=Math.min(st.i,items.length-1);const last=k===items.length-1;
 const left=items.filter(x=>!drillAns(x)).length;
 return `<div class="pagehead"><div><h1 dir="auto">${esc(d.title)}</h1><span class="muted small">${t('dr.k.'+d.kind)} · ${t('dr.of',{a:k+1,b:items.length})}</span></div><button class="btn line" onclick="drillClose()">${ms('close')}${t('dr.back')}</button></div>
 ${k===0&&d.desc?`<p class="r10ddesc" dir="auto">${esc(d.desc)}</p>`:''}
 <div class="sbar r10dbar"><i style="width:${(k+1)/items.length*100}%"></i></div>
 <section class="panel glass">${drillItem(it)}</section>
 <div class="r10dnav">${k>0?`<button class="btn line" onclick="R10.dr.i=${k-1};render()">${ms(S.L==='he'?'arrow_forward':'arrow_back')}${t('dr.prev')}</button>`:'<span></span>'}
  ${last?`<div class="r10dfin">${left?`<small class="muted">${left===1?t('dr.left1'):t('dr.left',{n:left})}</small>`:''}<button class="btn" ${st.busy?'disabled':''} onclick="drillSubmit()">${ms('fact_check')}${st.busy?t('dr.check'):t('dr.finish')}</button></div>`
   :`<button class="btn" onclick="R10.dr.i=${k+1};render();scrollTo(0,0)">${t('dr.next')}${ms(S.L==='he'?'arrow_back':'arrow_forward')}</button>`}</div>`}
async function drillSubmit(){const st=R10.dr;if(!st||st.busy)return;st.busy=1;render();const d=drillById(st.id);
 const answers={};d.items.forEach(it=>{const a=st.a[it.id];if(it.t==='order'&&a===undefined)answers[it.id]=it.opts.map((_,i)=>i);else if(a!==undefined)answers[it.id]=it.t==='text'?String(a):a});
 let j={};try{await SRV.flush();const r=await SRV.api('/api/drill/'+encodeURIComponent(st.id)+'/check',{method:'POST',body:JSON.stringify({answers})});j=await r.json()}catch(e){j={error:'srv.offline'}}
 st.busy=0;if(!j.ok&&!j.res){toast(t(j.error||'srv.saveFail'));render();return}
 if(j.D)SRV.got(j);st.res={res:j.res,right:j.right,n:j.n,pass:j.pass,key:j.key,closed:j.closed};st.i=d.items.length;if(j.closed&&j.closed.length)toast(t('dr.closedPath'));render();scrollTo(0,0)}
/* the builder */
function drillNew(){R10.dr=null;R10.db={kind:'quiz',cat:(S.lcat&&S.lcat!=='all'?S.lcat:((D.cats||[])[0]||{}).id)||'',title:'',desc:'',items:[{t:'one',q:'',opts:'',key:null}],err:''};if(S.site!=='learn')go('learn');else render();scrollTo(0,0)}
async function drillEdit(id){let j={};try{const r=await SRV.api('/api/drill/'+encodeURIComponent(id)+'/edit');j=await r.json()}catch(e){toast(t('srv.offline'));return}
 if(!j.ok){toast(t('drill:perm'));return}const d=j.drill;R10.dr=null;
 R10.db={id:d.id,kind:d.kind,cat:d.cat,title:d.title,desc:d.desc||'',items:d.items.map(it=>({id:it.id,t:it.t,q:it.q,body:it.body||'',opts:(it.opts||[]).join('\n'),key:it.t==='text'?(it.key||[]).join('\n'):it.key})),err:''};
 if(S.site!=='learn')go('learn');else render();scrollTo(0,0)}
function dbKeep(){const b=R10.db;if(!b)return;const g=id=>$(id);if(g('dbT'))b.title=g('dbT').value;if(g('dbD'))b.desc=g('dbD').value;
 b.items.forEach((it,i)=>{if(g('dbq'+i))it.q=g('dbq'+i).value;if(g('dbb'+i))it.body=g('dbb'+i).value;if(g('dbo'+i))it.opts=g('dbo'+i).value;if(g('dbk'+i))it.key=g('dbk'+i).value})}
function dbAdd(ty){dbKeep();R10.db.items.push({t:ty,q:'',body:'',opts:'',key:ty==='tf'?true:ty==='many'?[]:null});render();setTimeout(()=>{const e=$('dbq'+(R10.db.items.length-1));if(e){e.focus();e.scrollIntoView({block:'center'})}},30)}
function dbRm(i){dbKeep();R10.db.items.splice(i,1);render()}
function dbMove(i,d){dbKeep();const a=R10.db.items;const j=i+d;if(j<0||j>=a.length)return;[a[i],a[j]]=[a[j],a[i]];render()}
function dbSet(i,f,v){dbKeep();R10.db.items[i][f]=v;render()}
function dbMany(i,k,on){dbKeep();const it=R10.db.items[i];const s=new Set(Array.isArray(it.key)?it.key:[]);if(on)s.add(k);else s.delete(k);it.key=[...s].sort((a,b)=>a-b);render()}
function dbItem(it,i){const n=R10.db.items.length;const opts=r10Lines(it.opts);
 const qLab=it.t==='info'?t('db.qInfo'):it.t==='do'?t('db.qDo'):t('db.q');
 let extra='';
 if(it.t==='info')extra=`<label for="dbb${i}">${t('db.body')}</label><textarea id="dbb${i}" rows="5" dir="auto" maxlength="4000">${esc(it.body||'')}</textarea>`;
 else{extra=`<label for="dbb${i}">${t('db.bodyQ')}</label><textarea id="dbb${i}" rows="2" dir="auto" maxlength="4000">${esc(it.body||'')}</textarea>`;
  if(it.t==='one'||it.t==='many'||it.t==='order')extra+=`<label for="dbo${i}">${t(it.t==='order'?'db.optsOrder':'db.opts')}</label><textarea id="dbo${i}" rows="4" dir="auto" onchange="dbKeep();render()">${esc(it.opts||'')}</textarea>`;
  if(it.t==='one'||it.t==='many')extra+=`<label>${t(it.t==='one'?'db.right1':'db.right')}</label>${opts.length?`<div class="r10opts">${opts.map((o,k)=>{const on=it.t==='one'?it.key===k:(Array.isArray(it.key)&&it.key.includes(k));
   return `<label class="r10opt ${on?'on':''}"><input type="${it.t==='one'?'radio':'checkbox'}" name="dbr${i}" ${on?'checked':''} onchange="${it.t==='one'?`dbSet(${i},'key',${k})`:`dbMany(${i},${k},this.checked)`}"><span dir="auto">${esc(o)}</span></label>`}).join('')}</div>`:`<p class="small muted">${t('db.optsFirst')}</p>`}`;
  if(it.t==='tf')extra+=`<label>${t('db.tfKey')}</label><div class="r10tf">${[true,false].map(v=>`<button type="button" class="btn sm ${it.key===v?'':'line'}" onclick="dbSet(${i},'key',${v})">${t(v?'dr.true':'dr.false')}</button>`).join('')}</div>`;
  if(it.t==='text')extra+=`<label for="dbk${i}">${t('db.textKey')}</label><textarea id="dbk${i}" rows="3" dir="auto">${esc(typeof it.key==='string'?it.key:'')}</textarea><small class="muted">${t('db.textKeyH')}</small>`}
 return `<fieldset class="panel glass r10dbi"><legend>${ms(DB_IC[it.t])}${t('db.n',{n:i+1})} · ${t('db.t.'+it.t)}</legend>
  <label for="dbq${i}">${qLab}</label><input id="dbq${i}" dir="auto" maxlength="500" value="${esc(it.q||'')}">${extra}
  <div class="r10dbi-b"><button type="button" class="btn sm ghost" ${i===0?'disabled':''} onclick="dbMove(${i},-1)" aria-label="${t('dr.up')}">${ms('arrow_upward')}</button><button type="button" class="btn sm ghost" ${i===n-1?'disabled':''} onclick="dbMove(${i},1)" aria-label="${t('dr.down')}">${ms('arrow_downward')}</button><button type="button" class="btn sm ghost" onclick="dbRm(${i})">${ms('delete')}${t('db.rm')}</button></div></fieldset>`}
function drillBuilder(){const b=R10.db;
 return `<div class="pagehead"><div><h1>${b.id?t('db.edit'):t('db.new')}</h1><span class="muted small">${t('dr.kH.'+b.kind)}</span></div><button class="btn line" onclick="drillClose()">${ms('close')}${t('db.cancel')}</button></div>
 <section class="panel glass r10dbhead"><div class="grid2">
  <div><label>${t('db.kind')}</label><div class="r10kinds">${['quiz','walk','task'].map(k=>`<button type="button" class="btn sm ${b.kind===k?'':'line'}" onclick="dbKeep();R10.db.kind='${k}';render()">${ms(DR_IC[k])}${t('dr.k.'+k)}</button>`).join('')}</div></div>
  <div><label for="dbC">${t('db.cat')}</label><select id="dbC" onchange="R10.db.cat=this.value">${(D.cats||[]).map(c=>opt(c.id,esc(nm(c.name)),c.id===b.cat)).join('')}</select></div></div>
  <label for="dbT">${t('db.name')}</label><input id="dbT" dir="auto" maxlength="120" value="${esc(b.title)}">
  <label for="dbD">${t('db.desc')}</label><textarea id="dbD" rows="2" dir="auto" maxlength="2000">${esc(b.desc)}</textarea></section>
 <h3 class="npsec">${t('db.items')}</h3>${b.items.map(dbItem).join('')}
 <div class="r10dbadd"><span>${t('db.add')}</span>${DB_TYPES.map(ty=>`<button type="button" class="btn sm line" onclick="dbAdd('${ty}')">${ms(DB_IC[ty])}${t('db.t.'+ty)}</button>`).join('')}</div>
 <div class="err" id="dbErr">${esc(b.err||'')}</div>
 <div class="r10dnav">${b.id?`<button class="btn danger line" onclick="drillDel('${b.id}')">${ms('delete')}${t('dr.del')}</button>`:'<span></span>'}<button class="btn" onclick="drillSave()">${ms('save')}${t('db.save')}</button></div>`}
async function drillSave(){dbKeep();const b=R10.db;const c=$('dbC');if(c)b.cat=c.value;
 const items=b.items.map(it=>{const x={t:it.t,q:String(it.q||'').trim()};if(it.id)x.id=it.id;if(String(it.body||'').trim())x.body=String(it.body).trim();
  if(['one','many','order'].includes(it.t))x.opts=r10Lines(it.opts);
  if(it.t==='one')x.key=typeof it.key==='number'?it.key:null;if(it.t==='many')x.key=Array.isArray(it.key)?it.key.filter(k=>k<x.opts.length):[];
  if(it.t==='tf')x.key=it.key!==false;if(it.t==='text')x.key=r10Lines(it.key);return x});
 const drill={kind:b.kind,cat:b.cat,title:String(b.title||'').trim(),desc:String(b.desc||'').trim(),items};if(b.id)drill.id=b.id;
 let j={};try{await SRV.flush();const r=await SRV.api('/api/drill',{method:'POST',body:JSON.stringify({drill})});j=await r.json()}catch(e){j={error:'srv.offline'}}
 if(!j.ok){b.err=t(j.error||'srv.saveFail');render();const e=$('dbErr');if(e)e.scrollIntoView({block:'center'});return}
 if(j.D)SRV.got(j);R10.db=null;toast(t('db.saved'));render();scrollTo(0,0)}
function drillDel(id){const d=drillById(id);if(!d)return;openModal(`${ms('delete')} ${t('dr.del')}`,()=>`<p>${esc(t('dr.delQ',{x:d.title}))}</p>`,()=>{
 SRV.flush().then(()=>SRV.api('/api/drill/'+encodeURIComponent(id)+'/delete',{method:'POST',body:'{}'})).then(r=>r.json()).then(j=>{if(!j.ok){toast(t(j.error||'srv.saveFail'));return}
  if(j.D)SRV.got(j);R10.db=null;toast(t('db.deleted'));render()});return true});M.yes=t('dr.del');renderModal()}

/* ================= onboarding paths: by job, by unit, and the organization's ================= */
function r10PathKey(uid){const u=userById(uid)||{};const P=D.paths||{};if(u.job&&(P['job:'+u.job]||[]).length)return 'job:'+u.job;
 for(const x of (u.units||[])){let y=unitById(x);const seen=new Set();while(y&&!seen.has(y.id)){seen.add(y.id);if((P['unit:'+y.id]||[]).length)return 'unit:'+y.id;y=unitById(y.parent)}}return ''}
function r10PathName(key){if(!key)return t('pt.yoursOrg');const [k,ref]=[key.slice(0,key.indexOf(':')),key.slice(key.indexOf(':')+1)];
 return k==='job'?t('pt.job',{x:jobName(ref)||ref}):t('pt.unit',{x:nm(unitById(ref)?.name)||ref})}
pathBase=function(uid){const k=r10PathKey(uid);return k?((D.paths||{})[k]||[]):PATH};
KIND_IC.drill='quiz';if(typeof PK_ICON!=='undefined')PK_ICON.drill='quiz';
markItem=(function(prev){return function(id){const u=me();const it=pathItems(u.id).find(x=>x.id===id);if(it&&it.kind==='drill'){drillOpen(it.drill);return}return prev(id)}})(markItem);
pathRow=(function(prev){return function(uid,it,mine){if(it.kind!=='drill')return prev(uid,it,mine);const s=pathState(uid,it);const d=drillById(it.drill);const r=((D.drillres||{})[uid]||{})[it.drill];
 const st=s==='done'?`<span class="st done">${ms('check_circle',1)}${t('path.done')}</span>`:'';
 return `<div class="pitem k-drill s-${s||'todo'}"><span class="kic">${ms('quiz',1)}</span><div class="pbody"><div class="ptop"><b dir="auto" class="lnk" onclick="drillOpen('${it.drill}')">${esc(d?d.title:pathTitle(it))}</b>${st}</div>
  <small>${t('path.drill')}${d?' · '+t('dr.k.'+d.kind):''}${r&&!r.pass?' · '+t('dr.best',{x:r.best}):''}</small></div>
  ${mine&&s!=='done'&&d?`<button class="btn sm" onclick="drillOpen('${it.drill}')">${ms('play_arrow')}${t('dr.start')}</button>`:''}</div>`}})(pathRow);
/* who builds which path */
function r10BuildKeys(){const out=[];const full=canBuildPath();if(full)out.push('');
 const P=D.paths||{};Object.keys(P).forEach(k=>{if(k.startsWith('job:')&&full)out.push(k);if(k.startsWith('unit:')&&r10CanUnit(k.slice(5)))out.push(k)});return [...new Set(out)]}
function r10CanUnit(id){return canBuildPath()||(typeof canIn==='function'&&(canIn('edit_all',id)||canIn('manage_users',id)))}
function r10Users(key){return D.users.filter(x=>isOrgAcc(x)&&!x.blocked&&!x.del&&r10PathKey(x.id)===key).length}
/* the editor works on one path at a time */
pathEditor=(function(prev){return function(key){if(key!==undefined){PE=null;R10.pk=key}
 if(R10.pk===undefined)R10.pk=canBuildPath()?'':(r10BuildKeys()[0]||'');
 const k=R10.pk;const items=k?((D.paths||{})[k]||[]):(D.path||[]);
 PE=PE&&PE.open?PE:{items:JSON.parse(JSON.stringify(items)),f:{stage:'day',kind:'read'},edit:null,saved:new Set(items.map(x=>x.id))};PE.open=1;
 openModal(`${ms('route')} ${k?esc(r10PathName(k)):t('pe.title')}`,()=>r10PathPick()+peBody(),()=>{if(R10.pk){D.paths=Object.assign({},D.paths||{});if(PE.items.length)D.paths[R10.pk]=PE.items;else delete D.paths[R10.pk]}else{D.path=PE.items;SRV.path()}
  log('ev.pathEdit',{n:PE.items.length});PE=null;toast(t('pe.saved'))});M.onClose=()=>{PE=null}}})(pathEditor);
function r10PathSwitch(key){if(PE&&PE.items)peKeep();PE=null;closeModal();pathEditor(key)}
function r10PathPick(){const keys=r10BuildKeys();if(!keys.includes(R10.pk))keys.push(R10.pk);const full=canBuildPath();
 const jobsUsed=new Set(Object.keys(D.paths||{}).filter(k=>k.startsWith('job:')).map(k=>k.slice(4)));
 const units=flat().filter(({u})=>r10CanUnit(u.id)&&!(D.paths||{})['unit:'+u.id]);
 return `<div class="r10pt"><label>${t('pt.which')}</label><select onchange="r10PathSwitch(this.value)">${keys.map(k=>opt(k,esc(r10PathName(k)),k===R10.pk)).join('')}</select>
  <div class="r10pt-add">${full?`<select onchange="if(this.value)r10PathSwitch('job:'+this.value)" aria-label="${t('pt.addJob')}"><option value="">${t('pt.addJob')}</option>${jobGroups().map(g=>`<optgroup label="${esc(nm(g))}">${g.jobs.filter(j=>!jobsUsed.has(j.id)).map(j=>opt(j.id,esc(j[S.L]||j.en||j.he))).join('')}</optgroup>`).join('')}</select>`:''}
  ${units.length?`<select onchange="if(this.value)r10PathSwitch('unit:'+this.value)" aria-label="${t('pt.addUnit')}"><option value="">${t('pt.addUnit')}</option>${units.map(({u,depth})=>opt(u.id,pad(depth)+esc(nm(u.name)))).join('')}</select>`:''}</div>
  <p class="small muted">${t('pt.rule')} ${t('pt.uses',{n:r10Num(r10Users(R10.pk))})}</p>${PE&&!PE.items.length&&R10.pk?`<p class="small muted">${t('pe.empty')}</p>`:''}</div>`}
/* the item form: a practice set is one more kind */
peForm=(function(prev){return function(){const f=PE.f;let h=prev();
 h=h.replace(/(<select id="peK"[^>]*>)([\s\S]*?)(<\/select>)/,(m,a,b,c)=>a+b+`<option value="drill" ${f.kind==='drill'?'selected':''}>${t('path.drill')}</option>`+c);
 if(f.kind==='drill'){const ds=D.drills||[];const pick=ds.length?`<label for="peDr">${t('pe.drill')}</label><select id="peDr"><option value="">${t('pe.pickDrill')}</option>${ds.map(d=>`<option value="${d.id}" ${f.drill===d.id?'selected':''} dir="auto">${esc(d.title)}</option>`).join('')}</select>`:`<p class="small muted">${t('pe.noDrills')}</p>`;
  h=h.replace(/<label for="peHe">[\s\S]*?<input id="peEn"[^>]*>/,pick)}
 return h}})(peForm);
peKeep=(function(prev){return function(){prev();const e=$('peDr');if(e)PE.f.drill=e.value}})(peKeep);
peAdd=(function(prev){return function(){peKeep();const f=PE.f;if(f.kind!=='drill')return prev();const e=$('peE');const d=drillById(f.drill);if(!d){e.textContent=t('pe.needDrill');return}
 const it={id:PE.edit||('pi'+Date.now().toString(36)+Math.random().toString(36).slice(2,5)),stage:f.stage||'day',kind:'drill',drill:d.id,he:d.title.slice(0,300),en:d.title.slice(0,300)};
 if(PE.edit){const k=PE.items.findIndex(x=>x.id===PE.edit);if(k>=0)PE.items[k]=it}else PE.items.push(it);PE.edit=null;PE.f={stage:it.stage,kind:'drill'};renderModal()}})(peAdd);
/* the onboarding page: which path you are on, and the editor for whoever builds any path */
pathPage=(function(prev){return function(){let h=prev();const u=me();
 if(pathProgress(u.id)){const k=r10PathKey(u.id);const line=`<p class="r10yours small">${ms('route')}<span>${t('pt.yours',{x:esc(r10PathName(k))})}</span></p>`;const i=h.indexOf('</div></div>');if(i>=0)h=h.slice(0,i+12)+line+h.slice(i+12)}
 if(!canBuildPath()&&flat().some(({u:x})=>r10CanUnit(x.id))){const box=`<div class="panel glass" style="display:flex;gap:12px;align-items:center;flex-wrap:wrap;margin-bottom:14px">${ms('route')}<div style="flex:1;min-width:200px"><b>${t('pt.title')}</b><p class="small muted" style="margin:2px 0 0">${t('pt.unitNote')}</p></div><button class="btn sm" onclick="R10.pk=undefined;pathEditor()">${ms('edit')}${t('pe.edit')}</button></div>`;
  const i=h.indexOf('</div></div>');h=i>=0?h.slice(0,i+12)+box+h.slice(i+12):box+h}
 return h}})(pathPage);
srvDenied=(function(prev){return function(errs){errs=errs||[];if(errs.includes('path:key'))return t('srv.pathKey');if(errs.includes('path:drill'))return t('srv.pathDrill');if(errs.includes('extra:unitsPerm'))return t('srv.unitsPerm');return prev(errs)}})(srvDenied);

/* ================= people: the job of each person ================= */
userForm=(function(prev){return function(){const d=draft;if(d.job===undefined)d.job=d.id?((userById(d.id)||{}).job||''):'';let h=prev();
 const box=`<div class="r10job"><label for="fJob">${t('r10.job')}</label>${jobSelect('fJob',d.job,"draft.job=this.value")}<small class="muted">${t('r10.jobH')}</small></div>`;
 const i=h.indexOf('<label>'+t('users.roles')+'</label>');return i>=0?h.slice(0,i)+box+h.slice(i):h+box}})(userForm);
saveUser=(function(prev){return function(){const job=draft&&draft.job;const name=draft&&(draft.username||'');const id=draft&&draft.id;const ok=prev.apply(this,arguments);
 if(ok!==false){const u=id?userById(id):D.users.find(x=>x.username===name);if(u){if(job)u.job=job;else delete u.job}}return ok}})(saveUser);

/* ================= settings: about the organization, its jobs, tabs and practice ================= */
function r10SaveAbout(){const he=($('r10AbHe').value||'').trim(),en=($('r10AbEn').value||'').trim();const e=$('r10Ab-err');
 if(he.length>1500||en.length>1500){e.textContent=t('r10.aboutLong');return}D.org.about={he,en};log('ev.orgSet',{x:t('r10.aboutT')});save();toast(t('r10.saved'));render()}
function r10AddJob(){const he=($('r10JHe').value||'').trim(),en=($('r10JEn').value||'').trim();const e=$('r10J-err');e.textContent='';
 if(!he&&!en){e.textContent=t('r10.jobNeed');return}const all=jobGroups().flatMap(g=>g.jobs);
 if(all.some(j=>(he&&norm(j.he||'')===norm(he))||(en&&norm(j.en||'')===norm(en)))){e.textContent=t('r10.jobDup');return}
 const id='x-'+Date.now().toString(36)+Math.random().toString(36).slice(2,5);D.org.jobs=[...(D.org.jobs||[]),{id,he:he||en,en:en||he}];log('ev.orgSet',{x:t('r10.jobsT')});save();render()}
function r10RmJob(id){D.org.jobs=(D.org.jobs||[]).filter(j=>j.id!==id);log('ev.orgSet',{x:t('r10.jobsT')});save();render()}
siteSettings=(function(prev){return function(){let h=prev();const o=D.org;const ab=o.about||{};const own=o.jobs||[];const nBuilt=JOBS.reduce((s,g)=>s+g.jobs.length,0);
 const sec=(icon,title,sub,body)=>`<section class="panel glass setsec"><h4>${ms(icon)}${title}${sub?`<small>${sub}</small>`:''}</h4>${body}</section>`;
 const about=sec('apartment',t('r10.aboutT'),'',`<p class="small muted">${t('r10.aboutH')}</p><label for="r10AbHe">${t('r10.aboutHe')}</label><textarea id="r10AbHe" dir="rtl" rows="4" maxlength="1500">${esc(ab.he||'')}</textarea>
  <label for="r10AbEn">${t('r10.aboutEn')}</label><textarea id="r10AbEn" dir="ltr" rows="4" maxlength="1500">${esc(ab.en||'')}</textarea><div class="err" id="r10Ab-err"></div><button class="btn" onclick="r10SaveAbout()">${ms('save')}${t('r10.aboutSave')}</button>`);
 const jobs=sec('badge',t('r10.jobsT'),'',`<p class="small muted">${t('r10.jobsH',{n:nBuilt})}</p>
  ${own.length?own.map(j=>`<div class="line r10jrow"><span dir="auto">${esc(j[S.L]||j.en||j.he)}</span><button class="btn sm ghost" onclick="r10RmJob('${j.id}')">${ms('delete')}${t('r10.jobDel')}</button></div>`).join(''):`<p class="small muted">${t('r10.jobOwnNone')}</p>`}
  <div class="grid2"><div><label for="r10JHe">${t('r10.jobHe')}</label><input id="r10JHe" dir="rtl" maxlength="80" placeholder="${t('r10.jobPh')}"></div><div><label for="r10JEn">${t('r10.jobEn')}</label><input id="r10JEn" dir="ltr" maxlength="80"></div></div>
  <div class="err" id="r10J-err"></div><button class="btn line" onclick="r10AddJob()">${ms('add')}${t('r10.jobAdd')}</button>
  <details class="r10jall"><summary>${t('r10.jobList')}</summary><div class="r10jdrop">${JOBS.map(g=>`<div class="r10jg"><b>${esc(nm(g))}</b><span>${g.jobs.map(j=>esc(j[S.L]||j.en||j.he)).join(' · ')}</span></div>`).join('')}</div></details>`);

 const tabs=sec('quiz',t('r10.secT'),'',sw(o.drillShow!==0,"setOrg('drillShow',this.checked?1:0)",t('r10.drillShow'),t('r10.drillShowH')));
 const add=about+jobs+tabs;const i=h.lastIndexOf('</section>');return i<0?h+add:h.slice(0,i+10)+add+h.slice(i+10)}})(siteSettings);
siteAbout=(function(prev){return function(){let h=prev();const u=me();const ab=(D.org&&D.org.about)||{};const txt=(ab[S.L]||ab.he||ab.en||'').trim();
 if(!u||!isOrgAcc(u)||!txt)return h;const box=`<section class="panel glass r10about"><h2>${ms('apartment')}${t('r10.aboutHead',{org:esc(r10Org())})}</h2><div class="r10fix" dir="auto">${esc(txt)}</div></section>`;
 return h.replace('<div class="aboutdoc">','<div class="aboutdoc">'+box)}})(siteAbout);

/* ================= after every drawing ================= */
function r10After(){const u=me();
 document.querySelectorAll('.menubtn').forEach(b=>b.setAttribute('aria-label',t('r10.menu')));
 if(u&&!isOrgAcc(u))document.querySelectorAll('header .brand small').forEach(s=>{if(s.textContent!==t('pub.title'))s.textContent=t('pub.title')});
 /* the profile says which account this is */
 const who=document.querySelector('.profile-head .who .small.muted');
 if(u&&who&&!who.dataset.r10){who.dataset.r10=1;const code=who.querySelector('code');const parts=isOrgAcc(u)?[jobName(u.job)||u.role||'',u.units.map(x=>nm(unitById(x)?.name)).filter(Boolean).join(', '),r10Org()]:[u.role||'',u.company||''];
  who.innerHTML=`<span class="r10badge ${isOrgAcc(u)?'org':'pub'}">${ms(isOrgAcc(u)?'corporate_fare':'public')}${t(isOrgAcc(u)?'r10.badgeOrg':'r10.badgePub')}</span> <span>${parts.filter(Boolean).map(x=>`<bdi>${esc(x)}</bdi>`).join(' · ')}</span> ${code?code.outerHTML:''}`}
 const lk=document.querySelector('section.linkedacc');if(u&&lk&&!lk.querySelector('.r10now')){const h4=lk.querySelector('h4');if(h4)h4.insertAdjacentHTML('afterend',`<p class="r10now small">${isOrgAcc(u)?t('r10.nowOrg',{org:esc(r10Org())}):t('r10.nowPub')}</p>`)}
 /* the job title in the public profile: free text, with the list as suggestions */
 const jt=[...document.querySelectorAll('section.panel input')].find(i=>/role/i.test(i.getAttribute('oninput')||i.getAttribute('onchange')||i.id||''));
 if(jt&&!jt.getAttribute('list')){if(!$('r10jobs')){const dl=document.createElement('datalist');dl.id='r10jobs';dl.innerHTML=JOBS.flatMap(g=>g.jobs).map(j=>`<option value="${esc(j[S.L]||j.en)}">`).join('');document.body.appendChild(dl)}jt.setAttribute('list','r10jobs')}
 r10NewPage();r10Issue()}
render=(function(prev){return function(){const r=prev.apply(this,arguments);try{if(R10.tab==='ok'||!S.me)r10After()}catch(e){console.error(e)}return r}})(render);


/* ================= one primary admin: the only one who manages the other system admins ================= */
function r10Admins(){return D.users.filter(u=>!u.blocked&&!u.del&&D.assign.some(a=>a.user===u.id&&a.role==='sys_admin'))}
function r10Owner(){const ad=r10Admins();const o=D.org&&D.org.owner;if(ad.some(u=>u.id===o))return o;const a=D.assign.find(a=>a.role==='sys_admin'&&ad.some(u=>u.id===a.user));return a?a.user:null}
userModal=(function(prev){return function(id){const u=id&&userById(id);const own=r10Owner();
 if(u&&id!==S.me&&D.assign.some(a=>a.user===id&&a.role==='sys_admin')&&own!==S.me){const o=userById(own);
  openModal(`${ms('shield_person')} ${esc(u.display)}`,()=>`<p>${t('own.lock',{n:esc(o?o.display:'')})}</p>`,null);return}
 return prev(id)}})(userModal);
function r10GiveOwner(){const id=$('ownTo')&&$('ownTo').value;const u=id&&userById(id);if(!u)return;
 openModal(`${ms('shield_person')} ${t('own.t')}`,()=>`<p>${esc(t('own.q',{n:u.display}))}</p>`,()=>{D.org.owner=id;log('ev.orgSet',{x:t('own.t')});toast(t('own.done',{n:u.display}));return true});M.yes=t('own.go');renderModal()}
siteSettings=(function(prev){return function(){let h=prev();const own=r10Owner();const o=userById(own);const others=r10Admins().filter(u=>u.id!==own);
 const body=`<p class="small muted">${t('own.h')}</p><p><b>${own===S.me?t('own.you'):esc(t('own.is',{n:o?o.display:''}))}</b></p>
  ${own===S.me?(others.length?`<label for="ownTo">${t('own.to')}</label><div style="display:flex;gap:8px;flex-wrap:wrap"><select id="ownTo" style="flex:1;min-width:180px">${others.map(u=>opt(u.id,esc(u.display))).join('')}</select><button class="btn line" onclick="r10GiveOwner()">${ms('swap_horiz')}${t('own.go')}</button></div>`:`<p class="small muted">${t('own.none')}</p>`):''}`;
 const sec=`<section class="panel glass setsec"><h4>${ms('shield_person')}${t('own.t')}</h4>${body}</section>`;const i=h.lastIndexOf('</section>');return i<0?h+sec:h.slice(0,i+10)+sec+h.slice(i+10)}})(siteSettings);
(function(){const prev=render;render=function(){const r=prev.apply(this,arguments);try{const own=r10Owner();const o=own&&userById(own);if(!o||S.site!=='people')return r;
 document.querySelectorAll('main .person b, main td b, main .uname').forEach(b=>{if(b.textContent.trim()===o.display&&!b.querySelector('.r10badge'))b.insertAdjacentHTML('beforeend',` <span class="r10badge org">${ms('shield_person')}${t('own.badge')}</span>`)})}catch(e){}return r}})();
/* proxy: a project decision to trust the address a proxy passes on, only from the proxies listed here */
siteSettings=(function(prev){return function(){let h=prev();if(typeof SRVON==='function'&&!SRVON())return h;
 const sec=`<section class="panel glass setsec" id="pxSec"><h4>${ms('lan')}${t('px.t')}</h4><p class="small muted" style="margin-top:0">${t('px.h')}</p>
  <label for="pxIps">${t('px.l')}</label><input id="pxIps" dir="ltr" autocomplete="off" placeholder="10.0.0.5, 172.18.0.0/16" value="${esc(D.org.proxyIps||'')}">
  <small class="fhint" id="pxErr"></small><button class="btn sm" style="margin-top:10px" onclick="r10SaveProxy()">${ms('save')}${t('common.save')}</button></section>`;
 const i=h.lastIndexOf('</section>');return i<0?h+sec:h.slice(0,i+10)+sec+h.slice(i+10)}})(siteSettings);
function r10ProxyOk(v){const ip4=/^(25[0-5]|2[0-4]\d|1?\d?\d)(\.(25[0-5]|2[0-4]\d|1?\d?\d)){3}(\/([0-9]|[12]\d|3[0-2]))?$/,ip6=/^[0-9a-f:]+(\/\d{1,3})?$/i;
 const items=v.replace(/,/g,' ').split(/\s+/).filter(Boolean);return items.length<=20&&v.length<=400&&items.every(x=>ip4.test(x)||(x.includes(':')&&ip6.test(x)))}
function r10SaveProxy(){const v=$('pxIps').value.trim();const e=$('pxErr');
 if(v&&!r10ProxyOk(v)){if(e){e.textContent=t('px.bad');e.classList.add('err')}return}
 D.org.proxyIps=v;log('ev.orgSet',{x:t('px.t')});save();render();toast(t('common.saved'))}
srvDenied=(function(prev){return function(errs){errs=errs||[];if(errs.includes('org:owner'))return t('srv.owner');if(errs.includes('org:proxy'))return t('px.bad');
 if(errs.some(e=>/^assign:\w+:(sysadmin|owner)$/.test(e))||errs.includes('users:change')&&r10Owner()!==S.me){const o=userById(r10Owner());return t('own.lock',{n:o?o.display:''})}return prev(errs)}})(srvDenied);

/* ================= the look ================= */
(function(){const s=document.createElement('style');s.textContent=`
/* rounded glass: the background stops at the inside of the border, so no corner of another color shows */
.glass,.panel,.post,.waitbox,.sheet,.hero,.chip,.search,.topbar,.bnav,.side{background-clip:padding-box}
/* phones and tablets: no blur behind panels. some phone browsers draw it square past the rounded corners,
   and old phones are faster without it. the panel keeps its color, made solid over the page */
@media (pointer:coarse){
 .glass,.panel,.post,.waitbox,.sheet,.hero,.search,.topbar,.bnav,.side,.chip{-webkit-backdrop-filter:none!important;backdrop-filter:none!important}
 .glass,.panel,.post,.waitbox,.sheet,.hero,.search,.side{background-image:linear-gradient(var(--glass),var(--glass)),linear-gradient(var(--bg),var(--bg))!important;background-color:var(--bg)}
}
/* the square behind the corners: the side column scrolls (overflow:auto), so it cut the soft shadow of
   each panel at its own straight edges, and a square showed around every rounded corner. room for the shadow inside it */
aside.rail{padding:0 10px 46px;margin:0 -10px -46px}
/* cards with the old blue guide style: tags and grey text readable on the light card */
.feed .post.t-guide .tag,.hero.t-guide .tag{background:rgba(127,127,127,.14);color:inherit}
.feed .post.t-guide .muted,.hero.t-guide .muted{color:var(--muted)!important}
/* less empty space */
.pagehead{margin:0 2px 10px}
.pagehead h1{margin:0}
.layout{gap:clamp(10px,1.1vw,18px);padding:clamp(10px,1.1vw,18px)}
.pageonly{padding:clamp(10px,1.6vw,22px)}
.panel{padding:14px}
.panel h4{margin-bottom:8px}
.setgrid{gap:12px}
.waitbox{margin:0 0 12px;padding:12px 14px}
.waitrow{padding-block:8px}
.waitrow.warn b{color:var(--warn,#a35f00)}
.feedbar{margin-bottom:8px}
.feed .post{padding:12px}
.feed .post .tags{margin-top:6px}
.feed .post .foot{margin-top:8px}
.sec-h{margin-top:14px}
.empty{padding:18px}
@media (max-width:760px){
 .catrow,.catrow:not(.qw .catrow){display:flex!important;flex-wrap:nowrap!important;overflow-x:auto;grid-template-columns:none!important;scrollbar-width:none;padding-bottom:2px}
 .catrow::-webkit-scrollbar{display:none}
 .catrow .chip{flex:0 0 auto;width:auto!important}
 .pagehead{margin-bottom:8px}
 .panel{padding:12px}
}
/* Vesta Core Labs: small, at the side */
.r10by{display:flex;align-items:center;gap:8px;margin:12px 8px 4px;font-size:12px;color:var(--muted)}
.r10by .plate{margin:0;padding:0;max-width:96px;flex:0 0 96px}
.login .r10by{justify-content:center;margin-top:16px}
.side .r10by{margin-top:14px;opacity:.85}
/* open tabs */
.r10tabs{min-height:100vh;display:grid;place-items:center;padding:20px}
.r10tabs .panel{max-width:480px;text-align:center;padding:28px}
.r10tabs .panel>.ms{font-size:40px;color:var(--primary,#0053C5)}
.r10tabs h2{font-size:20px;margin:10px 0 8px}
.r10tabs-b{display:flex;gap:8px;justify-content:center;flex-wrap:wrap;margin-top:16px}
/* writing */
.npsec{font-size:14px;font-weight:700;margin:16px 0 4px;padding-top:12px;border-top:1px solid var(--line);color:var(--text)}
section.panel>.npsec:first-child,section.panel>div>.npsec:first-child{margin-top:0;padding-top:0;border-top:0}
.r10hide{display:none!important}
.r10units{display:flex;flex-direction:column;gap:2px;margin:8px 0;max-height:280px;overflow:auto;border:1px solid var(--line);border-radius:12px;padding:6px}
label.r10unit{display:flex!important;align-items:center;gap:8px;padding:7px 10px;border-radius:8px;cursor:pointer;margin:0!important;font-weight:500;font-size:14px;color:var(--text)}
label.r10unit input{width:18px;height:18px;margin:0;flex:0 0 auto}
.r10unit:hover{background:rgba(127,127,127,.08)}
.r10unit span{flex:1}
.r10unit small{opacity:.7}
.r10sum{display:flex;align-items:center;gap:6px;font-weight:600;margin-top:6px}
.r10check{margin-top:12px}
/* issues */
.r10issue{margin-top:12px}
.r10issue .r10is-h{display:flex;gap:10px;align-items:center;margin-bottom:10px}
.r10issue .r10is-h>.ms{font-size:28px}
.r10issue.open .r10is-h>.ms{color:#b3261e}
.r10issue.fixed .r10is-h>.ms{color:var(--ok,#146f45)}
.r10issue .r10is-h b{display:block;font-size:16px}
.r10issue .r10is-h small{display:block;color:var(--muted)}
.r10fix{white-space:pre-wrap;line-height:1.7;font-size:15px;padding:12px 14px;border-radius:12px;background:rgba(127,127,127,.08);border-inline-start:4px solid var(--ok,#146f45)}
.r10about .r10fix{border-inline-start-color:var(--primary,#0053C5)}
.r10is-b{display:flex;gap:8px;flex-wrap:wrap;margin-top:10px}
/* practice */
.r10kinds{display:flex;gap:8px;flex-wrap:wrap;margin-top:2px}
.r10kinds .btn{flex:0 0 auto}
.r10drills{margin:0 0 10px;padding:10px 12px;border-radius:14px;border:1px solid var(--glass-line,var(--line));background:var(--glass)}
.r10dh{display:flex;align-items:center;gap:8px;margin-bottom:8px}
.r10dh b{flex:1}
.r10dl{display:flex;gap:8px;flex-wrap:wrap}
.r10dchip{display:inline-flex;align-items:center;gap:6px;padding:7px 12px;border-radius:10px;border:1px solid var(--line);background:transparent;color:inherit;font:inherit;cursor:pointer}
.r10dchip .ms.fill{color:var(--ok,#146f45)}
.r10dgrid{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(100%,280px),1fr));gap:12px;margin-top:8px}
.r10dcard{cursor:pointer;display:flex;flex-direction:column;gap:6px}
.r10dcard h3{font-size:16px;margin:0}
.r10dk{display:flex;align-items:center;gap:6px;font-size:12.5px;font-weight:600;flex-wrap:wrap}
.r10dk .catm{font-weight:400;color:var(--muted);display:inline-flex;align-items:center;gap:4px;margin-inline-start:auto}
.r10dm{display:flex;gap:10px;font-size:13px;color:var(--muted);flex-wrap:wrap;margin-top:auto}
.r10dm .ok{color:var(--ok,#146f45);display:inline-flex;align-items:center;gap:4px;font-weight:600}
.r10db{display:flex;gap:8px;flex-wrap:wrap}
.r10team{margin-top:14px}
.r10team .line{display:flex;align-items:center;gap:8px;padding:6px 0;border-bottom:1px solid var(--line)}
.r10team .line .muted{flex:1}
.r10team .line em{font-style:normal;display:inline-flex;gap:4px;align-items:center}
.r10ditem h2{font-size:18px;margin:0 0 10px;line-height:1.4}
.r10dtext{white-space:pre-wrap;line-height:1.7;margin-bottom:12px}
.r10opts{display:flex;flex-direction:column;gap:8px;margin:8px 0}
.r10opt,label.r10opt{display:flex!important;align-items:center;gap:10px;padding:11px 14px;border:1px solid var(--line);border-radius:12px;cursor:pointer;margin:0!important;font-weight:500;font-size:15px;color:var(--text);background:transparent}
.r10opt.on{border-color:var(--primary,#0053C5);background:rgba(0,83,197,.08)}
.r10opt input{width:18px;height:18px;flex:0 0 auto}
.r10tf{display:flex;gap:8px;flex-wrap:wrap;margin:8px 0}
.r10order{list-style:none;padding:0;margin:8px 0;display:flex;flex-direction:column;gap:6px}
.r10order li{display:flex;align-items:center;gap:8px;padding:8px 10px;border:1px solid var(--line);border-radius:12px}
.r10order li>span:nth-child(2){flex:1}
.r10order .num{width:24px;height:24px;border-radius:50%;display:grid;place-items:center;background:rgba(127,127,127,.14);font-size:12px;font-weight:700;flex:0 0 auto}
.r10dbar{margin:0 0 12px}
.r10ddesc{white-space:pre-wrap;margin:0 0 10px}
.r10dnav{display:flex;justify-content:space-between;align-items:center;gap:10px;margin-top:12px;flex-wrap:wrap}
.r10dfin{display:flex;align-items:center;gap:10px;flex-wrap:wrap;justify-content:flex-end}
.r10dres{display:flex;gap:14px;align-items:center;flex-wrap:wrap}
.r10dres>.ms{font-size:44px}
.r10dres.pass>.ms{color:var(--ok,#146f45)}
.r10dres.fail>.ms{color:var(--muted)}
.r10dres h2{margin:0 0 4px;font-size:20px}
.r10dres>div:not(.r10db){flex:1;min-width:220px}
.r10dreview{display:flex;flex-direction:column;gap:10px;margin-top:12px}
.r10dbhead .seg{flex-wrap:wrap}
.r10dbi{margin:10px 0 0;border:1px solid var(--glass-line,var(--line))}
.r10dbi legend{display:flex;align-items:center;gap:6px;font-weight:700;padding:0 6px}
.r10dbi-b{display:flex;gap:6px;justify-content:flex-end;margin-top:10px}
.r10dbadd{display:flex;gap:6px;flex-wrap:wrap;align-items:center;margin-top:12px}
.r10dbadd>span{font-weight:600;margin-inline-end:4px}
/* paths */
.r10pt{padding:10px 12px;border-radius:12px;background:rgba(127,127,127,.07);margin-bottom:10px}
.r10pt label{margin-top:0}
.r10pt-add{display:flex;gap:8px;flex-wrap:wrap;margin-top:8px}
.r10pt-add select{flex:1;min-width:180px}
.r10yours{display:flex;align-items:center;gap:6px;margin:0 0 10px;color:var(--muted)}
.pitem.k-drill .kic{color:var(--primary,#0053C5)}
/* people, settings, profile */
.r10job{margin-top:10px}
.r10job small{display:block;margin-top:4px}
.r10jrow{display:flex;align-items:center;gap:8px;padding:6px 0;border-bottom:1px solid var(--line)}
.r10jrow span{flex:1}
.r10jall{margin-top:12px;position:relative}
.r10jall summary{cursor:pointer;font-weight:600}
/* the full list drops down over the cards under it, in its place: opened inside the card it made the card tall and moved
   every card around it */
.r10jdrop{position:absolute;inset-inline:0;top:calc(100% + 6px);z-index:31;max-height:min(50vh,360px);overflow:auto;overscroll-behavior:contain;
 background:var(--bg);color:var(--text);border:1px solid var(--line);border-radius:12px;box-shadow:0 12px 32px rgba(10,20,40,.18);padding:2px 12px}
.setsec:has(.r10jall[open]){position:relative;z-index:30}
.r10jg{padding:8px 0;border-bottom:1px solid var(--line);font-size:13px;line-height:1.7}
.r10jg b{display:block}
.r10jg span{color:var(--muted)}
.r10about{margin-bottom:14px}
.r10about h2{display:flex;align-items:center;gap:8px;font-size:18px;margin:0 0 10px}
.r10badge{display:inline-flex;align-items:center;gap:4px;font-size:12px;font-weight:700;padding:2px 8px;border-radius:999px;vertical-align:middle}
.r10badge .ms{font-size:15px}
.r10badge.org{background:rgba(0,83,197,.12);color:var(--primary,#0053C5)}
.r10badge.pub{background:rgba(20,111,69,.12);color:var(--ok,#146f45)}
.r10now{margin:0 0 8px;color:var(--muted)}
`;document.head.appendChild(s)})();
/* the list closes with a tap outside it or Esc, as a dropdown does */
document.addEventListener('pointerdown',e=>{document.querySelectorAll('details.r10jall[open]').forEach(d=>{if(!d.contains(e.target))d.removeAttribute('open')})},true);
document.addEventListener('keydown',e=>{if(e.key==='Escape')document.querySelectorAll('details.r10jall[open]').forEach(d=>d.removeAttribute('open'))});
