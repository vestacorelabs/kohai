/* ================= Stickers, overview, "who knows best" by category, accessibility,
   the activity log, emails and their settings, about, wording. Loaded after text_block, so its texts win. ================= */
const R9={ld:{},ff:0,cur:null};
const r9HE=/[\u0590-\u05FF]/;
function r9Dir(s){const m=String(s||'').match(/[A-Za-z\u0590-\u05FF]/);return m&&r9HE.test(m[0])?'rtl':'ltr'}
function r9Wrap(s,max){const w=String(s||'').split(/\s+/).filter(Boolean);const L=[];let c='';for(const x of w){if(c&&(c+' '+x).length>max){L.push(c);c=x}else c=c?c+' '+x:x}if(c)L.push(c);return L}
/* two lines of about the same length, so a short word is not left alone on the second ("IP", "למוצר") */
function r9Bal(s,max){const L=r9Wrap(s,max);if(L.length!==2)return L;const w=(L[0]+' '+L[1]).split(' ');let best=L,d=Math.abs(L[0].length-L[1].length);
 for(let k=1;k<w.length;k++){const a=w.slice(0,k).join(' '),b=w.slice(k).join(' ');if(a.length<=max&&b.length<=max&&Math.abs(a.length-b.length)<d){d=Math.abs(a.length-b.length);best=[a,b]}}return best}
function r9Date(d){const m=String(d||'').match(/^(\d{1,2})\.(\d{1,2})\.(\d{4})/);return m?new Date(+m[3],m[2]-1,+m[1]).getTime():0}

/* ---------------- texts ---------------- */
Object.assign(I18N.he,{
 /* stickers */
 'qrw.lay':'פריסת המדבקה','qrw.lay.center':'במרכז','qrw.lay.side':'לרוחב','qrw.lay.band':'עם פס עליון',
 'qrw.layH':'לרוחב מתאים לציוד נמוך, כמו מדפסת או ארון תקשורת. פס עליון בולט יותר מרחוק.',
 'qrw.logoHint':'קובץ PNG, JPG, WEBP או SVG, עד 2MB. שוליים שקופים מסביב ללוגו נחתכים לבד.',
 'qr.make':'מדבקה','qr.dl2':'הורדת QR','qr.copy':'העתקת קישור','qr.linkT':'הקישור שבקוד',
 'p.qr':'מדפיסים, מדביקים על הציוד, וכל מי שסורק מגיע לעמוד הזה.',
 /* steps */
 'lk.stepsHint':'סיימת שלב? לוחצים על המספר שלו או על "סימון כבוצע", וכך יודעים איפה עצרת.',
 'r9.tick':'סימון כבוצע','r9.ticked':'בוצע','lk.stepTick':'סימון השלב כבוצע',
 /* manufacturer links */
 'lk.openSite':'פתיחה באתר היצרן','r9.lkGo':'פתיחה',
 /* experts */
 'h.expertsS':'לפי תחום','p.knows':'הכי מכיר את התחום {tag}','ov.experts':'מי מכיר הכי טוב',
 'r9.expH':'נבנה לבד מהפרסומים והתשובות בכל תחום. תשובה שסומנה שעבדה שווה יותר.','r9.expNone':'עוד אין מספיק פרסומים בתחומים כדי לדעת.',
 'pv.experts':'להופיע ב"מי מכיר הכי טוב"','pv.expertsH':'כשזה פועל, השם שלך מופיע ברשימה לפי התחומים שבהם כתבת וענית. כשזה כבוי, הוא לא מופיע.',
 'pv.orgExpertsH':'כשזה פועל, השם שלך מופיע ב"מי מכיר הכי טוב" בארגון, לפי התחומים שבהם כתבת וענית. כשזה כבוי, הוא לא מופיע.',
 's2.suggest':'להופיע ב"מי מכיר הכי טוב"','s2.suggestH':'כשזה פועל, אפשר למצוא אותך ברשימה ובהמלצות על מי לעקוב.',
 'pv.pubWhere':'הופעה ברשת הציבורית','pv.pubWhereN':'החשבון שלך בארגון לא מוצג ברשת הציבורית אף פעם. כדי לפרסם שם צריך חשבון ציבורי נפרד.',
 'pv.pubWhereL':'ברשת הציבורית מוצג רק החשבון הציבורי שמקושר אליך. ההגדרות שלו נמצאות בו.',
 /* overview */
 'r9.ovLead':'מה קורה בידע של הארגון, ומה מחכה לטיפול.',
 'r9.att':'מחכה לטיפול','r9.attNone':'אין כרגע שום דבר שמחכה לטיפול.',
 'r9.attRev':'{n} פרסומים מחכים לבדיקה','r9.attRev1':'פרסום אחד מחכה לבדיקה','r9.attRevS':'בדיקת התוכן סימנה אותם, או שמישהו דיווח שהם לא מעודכנים.',
 'r9.attGap':'{n} חיפושים לא מצאו כלום','r9.attGap1':'חיפוש אחד לא מצא כלום','r9.attGapS':'כנראה שחסר מדריך. הנפוץ: "{q}".',
 'r9.attOld':'{n} מדריכים לא עודכנו יותר משנה','r9.attOld1':'מדריך אחד לא עודכן יותר משנה','r9.attOldS':'כדאי לבדוק שהם עדיין נכונים. הוותיק: "{q}".',
 'r9.attTask':'{n} משימות חפיפה מחכות לאישור','r9.attTask1':'משימת חפיפה אחת מחכה לאישור','r9.attTaskS':'החונכים צריכים לאשר אותן, או להחזיר עם הערה.',
 'r9.attTrash':'{n} פרסומים בסל המחזור','r9.attTrash1':'פרסום אחד בסל המחזור','r9.attTrashS':'נמחקים לגמרי אחרי 30 יום.',
 'r9.see':'לרשימה','r9.write':'כתיבת מדריך','r9.open':'פתיחה',
 'ov.top':'מה חסך הכי הרבה שיחות','r9.topH':'כל לחיצה על "זה פתר לי" נספרת כשיחה שלא היה צריך לעשות. סך הכל: {n}.','r9.topNone':'עוד אף אחד לא לחץ "זה פתר לי".',
 'ov.gapsT':'חיפושים שלא מצאו כלום','r9.gapsH':'מה אנשים חיפשו ולא מצאו. כל שורה היא מדריך שכדאי לכתוב.',
 'ov.path':'חפיפה','r9.pathH':'עובדים בחפיפה, כמה מהמסלול עברו, ומה הצעד הבא שלהם.','r9.pathNone':'אין עכשיו עובדים בחפיפה.','r9.next':'הבא: {x}','r9.wait':'{n} מחכות לאישור',
 'r9.catT':'הידע לפי תחום','r9.catH':'כמה פרסומים יש בכל תחום. תחום עם מעט פרסומים הוא מקום טוב להתחיל לכתוב.','r9.noCat':'בלי תחום',
 'r9.unitT':'לפי יחידה','r9.posts':'{n} פרסומים','r9.posts1':'פרסום אחד',
 /* activity log */
 'r9.logLead':'כל פעולה נשמרת בשרת ביומן חתום. כאן פעולות רצופות של אותו אדם מאוחדות לשורה אחת.',
 'r9.times':'{n} פעמים','r9.op.add':'הוסיף','r9.op.change':'עדכן','r9.op.remove':'מחק','r9.op.edit':'ערך','r9.op.del':'מחק','r9.op.quiz':'ענה על בוחן ב',
 'r9.steps':'סימן שלבים במדריכים','r9.notif':'קרא התראות',
 /* accessibility */
 'r9.a11y':'נגישות וטקסט','r9.a11yH':'נשמר בחשבון שלך, ועובד בכל מכשיר שתיכנס ממנו.',
 'r9.fs':'גודל טקסט','r9.fs.m':'רגיל','r9.fs.l':'גדול','r9.fs.xl':'גדול מאוד','r9.fs.xxl':'ענק',
 'r9.sp':'ריווח בין שורות ואותיות','r9.spH':'ריווח רחב מקל על קריאה של טקסט ארוך.','r9.sp.n':'רגיל','r9.sp.w':'רחב',
 'r9.hc':'ניגודיות','r9.hcH':'צבעים חזקים יותר וגבולות ברורים, בלי שקיפות.','r9.hc.n':'רגילה','r9.hc.on':'גבוהה',
 'r9.rm':'תנועה ואנימציות','r9.rmH':'כשמבטלים, מעברים והחלקות קורים מיד.','r9.rm.n':'רגילות','r9.rm.on':'בלי תנועה',
 'r9.ul':'קישורים','r9.ulH':'קו תחתון מבדיל קישור מטקסט רגיל גם בלי צבע.','r9.ul.n':'רגילים','r9.ul.on':'עם קו תחתון',
 'r9.fr':'סימון במקלדת','r9.frH':'מסגרת עבה וצהובה סביב מה שנבחר ב-Tab.','r9.fr.n':'רגיל','r9.fr.on':'בולט',
 'r9.ff':'גופן','r9.ffH':'גופן פשוט נראה כמו Arial, ויש מי שקורא אותו בקלות.','r9.ff.n':'רגיל','r9.ff.on':'פשוט',
 'r9.a11yReset':'חזרה לברירת המחדל','r9.sample':'כך ייראה טקסט רגיל במערכת, עם קישור לדוגמה.',
 /* data export */
 'gd.exportH':'החשבון, ההרשאות, הפרסומים, התשובות, התגובות, החפיפה והפעולות שלך.',
 'r9.exZip':'ZIP','r9.exHtml':'דף לקריאה','r9.exJson':'JSON','r9.exZipT':'קובץ ZIP עם דף לקריאה ועם קובץ JSON',
 'r9.exHtmlT':'דף HTML שנפתח בכל דפדפן','r9.exJsonT':'קובץ JSON, למחשב או למערכת אחרת','r9.exTitle':'הנתונים שלי ב-{org}','r9.exAt':'הופק ב-{d}',
 'r9.exAcc':'החשבון','r9.exRoles':'הרשאות','r9.exPosts':'פרסומים','r9.exAns':'תשובות','r9.exCom':'תגובות','r9.exOnb':'חפיפה','r9.exAct':'פעולות ביומן','r9.exNone':'אין',
 /* contact */
 'ct.title':'עזרה ויצירת קשר',
 'ct.body':'מערכת Kohai היא קוד פתוח מבית Vesta Core Labs. אין לה מוקד תמיכה, ולכן אין מענה בטלפון או במייל.',
 'ct.gh':'מצאת תקלה או שיש לך רעיון? אפשר לפתוח דיווח ב-GitHub. כל אחד יכול לקרוא שם, להגיב ולהציע תיקון.',
 'ct.org':'בשאלות על החשבונות בארגון, כמו סיסמה, יחידה או תפקיד, הכתובת היא מנהל המערכת בארגון.',
 'ct.issue':'דיווח על תקלה','ct.code':'הקוד ב-GitHub',
 'ct.mine':'צריך עזרה עם החשבון או עם המערכת? מנהל המערכת בארגון יכול לעזור.','r9.admins':'מנהלי המערכת: {n}',
 /* notifications in Settings */
 's2.nMine':'פעילות על הפרסומים שלי','s2.nMineH':'כשמגיבים על פרסום שלך, עונים על שאלה שלך, או מסמנים שתשובה שלך עבדה.',
 's2.nTask':'משימות בחפיפה','s2.nTaskH':'כשעובד שולח לך משימה לאישור, או כשמשימה שלך אושרה או חזרה עם הערה.',
 's2.mail':'התראות במייל','s2.mailH':'כל התראה מופיעה בפעמון באתר. כאן בוחרים אם לקבל אותן גם במייל, ומתי.',
 's2.mail.off':'לא לשלוח','s2.mail.now':'מייל על כל התראה','s2.mail.day':'סיכום יומי','s2.mail.week':'סיכום שבועי',
 'nt.k.newtag':'פרסומים חדשים בתחומים ששמרתי',
 /* emails page and settings */
 'r9.mailSet':'מיילים שהמערכת שולחת','r9.mailSetH':'מה נשלח, למי, ובאיזה קצב. החשבונות עצמם בוחרים אם לקבל התראות במייל, בתוך מה שמותר כאן.',
 'r9.mailMust':'מיילים של חשבון ואבטחה תמיד נשלחים: חשבון חדש, איפוס סיסמה, הודעה על החלפת סיסמה וקוד כניסה.',
 'r9.mailKinds':'אילו מיילים לשלוח','r9.mailDef':'ברירת המחדל לחשבון חדש','r9.mailDefH':'מה מקבל מי שעוד לא בחר בעצמו.',
 'r9.hour':'שעת הסיכומים','r9.hourH':'הסיכום היומי והשבועי יוצאים בשעה הזו, לפי השעון של השרת.','r9.day':'יום הסיכום השבועי',
 'r9.cap':'כמה מיילים מיידיים לאדם ביום','r9.capH':'מעבר לזה ההתראות מחכות לסיכום היומי הבא, כדי שאף אחד לא יקבל עשרות מיילים.','r9.cap.0':'בלי הגבלה',
 'r9.gapsTo':'למי נשלחת רשימת החיפושים','r9.gapsTo.cur':'עורכים ומנהלים','r9.gapsTo.admin':'מנהלי מערכת',
 'r9.days':'ראשון,שני,שלישי,רביעי,חמישי,שישי,שבת',
 'r9.prevReal':'כך המייל נראה בתיבת הדואר. זה אותו קוד שהשרת שולח.','r9.sendMe':'שליחה אליי לבדיקה','r9.sendAll':'שליחת כל המיילים אליי',
 'r9.sent':'נשלח אל {to}','r9.sentAll':'נשלחו {n} מיילים אל {to}','r9.sendFail':'השליחה נכשלה: {e}','r9.noMail':'בחשבון שלך אין כתובת מייל. מוסיפים אותה בפרופיל, ואז שולחים.','r9.off':'כבוי בהגדרות הארגון','r9.must':'תמיד נשלח',
 'r9.howT':'איך המיילים יוצאים','r9.how':'כל מייל נכנס קודם לתור בשרת, ונשלח ברקע תוך שניות. אם השרת של המייל לא עונה, יש עוד 4 ניסיונות, בערך פעם בדקה. עד שמגדירים שרת מייל בהגדרות הארגון, המיילים מחכים בתור, ויוצאים ברגע שיש שרת.',
 'r9.k.account':'חשבון','r9.k.onb':'חפיפה','r9.k.posts':'פעילות','r9.k.reports':'סיכומים',
 /* about */
 'about.lead':'מערכת בקוד פתוח שמרכזת את הידע של צוות טכנאים: מדריכים, תקלות שנפתרו, שאלות, וחפיפה לעובדים חדשים. בעברית ובאנגלית.',
 'about.h1':'איך זה התחיל',
 'about.p1':'טכנאי חדש בשטח מקבל ציוד, רשימת משימות ומספר טלפון של מישהו ותיק. כל פעם שהוא נתקע, הוא מתקשר.',
 'about.p2':'הוותיקים עוזרים כשיש להם זמן, אבל לרוב הם באמצע עבודה משלהם. אז מחכים, מנחשים, או מחפשים ביוטיוב סרטון שדומה למה שיש מולך.',
 'about.p3':'ככה נולד Kohai. מי שפתר תקלה כותב פעם אחת איך פתר אותה, עם שלבים ותמונות. בפעם הבאה שמישהו שואל, שולחים לו קישור, ומאותם מדריכים בונים גם את החפיפה לעובד הבא.',
 'about.dayT':'יום בשטח עם Kohai',
 'about.d1t':'סורקים את המדבקה','about.d1':'על המדפסת יש מדבקת QR. סריקה בטלפון פותחת את המדריך שלה, בלי לחפש.',
 'about.d2t':'עוברים שלב אחרי שלב','about.d2':'כל שלב עם תמונה. מסמנים מה כבר עשית, וגם אם הטלפון ננעל יודעים איפה עצרת.',
 'about.d3t':'"זה פתר לי"','about.d3':'לחיצה אחת בסוף. ככה הארגון יודע אילו מדריכים חוסכים הכי הרבה שיחות.',
 'about.d4t':'לא נמצא? כותבים','about.d4':'חיפוש שלא מצא כלום נשמר. העורכים רואים מה חסר, ומי שפתר את התקלה כותב את המדריך הבא.',
 'about.one1':'את Kohai בונה Vesta Core Labs, מעבדה שמפתחת פרויקטים בקוד פתוח. הרעיון בא מהעבודה בשטח: הידע נשאר אצל הוותיקים, וכל עובד חדש לומד הכל מההתחלה.',
 'about.one2':'הקוד, האפיון והתיעוד פתוחים. כל ארגון יכול להתקין את המערכת על שרת משלו ולהתאים אותה לעצמו, וכל אחד יכול לדווח על תקלה, להציע שינוי או לעזור בתרגום.',
 'ab.licenseV':'קוד פתוח ברישיון AGPL-3.0: מותר להשתמש, לשנות ולהפיץ, ומי שמריץ גרסה משלו חייב לפרסם את קוד המקור שלה, כולל השינויים.','ab.by':'נבנה ב-',
 /* emails: one footer, clearer bodies */
 'mail.foot':'המייל נשלח אוטומטית מ-{org}. אין צורך להשיב עליו.','mail.mfa.s':'קוד הכניסה שלך ל-{org}','mail.mfa':'זה הקוד לכניסה. הוא תקף ל-{m} דקות.\nאם לא ניסית להיכנס, אפשר להתעלם מהמייל הזה.','mail.digestDay':'מה קרה בפרסומים שלך ובחפיפה:','mail.manage':'בחירת המיילים שמגיעים אליך',
 'mail.welcome.s':'החשבון שלך ב-{org} מוכן','mail.welcome':'נפתח לך חשבון ב-Kohai של {org}.\nשם המשתמש: {user}\nהסיסמה הזמנית לכניסה הראשונה:',
 'mail.codeNote':'בכניסה הראשונה בוחרים סיסמה חדשה, של {n} תווים לפחות. הסיסמה הזמנית תקפה ל-72 שעות.',
 'mail.reset':'מנהל המערכת ב-{org} איפס את הסיסמה שלך. זו הסיסמה הזמנית:','mail.reset.s':'איפוס הסיסמה שלך ב-{org}',
 'mail.onbStart':'מסלול החפיפה שלך מוכן: {n} פריטים, מדריכים לקריאה ומשימות בשטח. החונך שלך הוא {m}, והוא זה שמאשר כל משימה שסיימת.',
 'mail.comment.s':'תגובה חדשה על "{x}"','mail.comment':'{n} הגיב על הפרסום שלך:',
 'mail.answer.s':'תשובה חדשה לשאלה שלך','mail.answer':'{n} ענה על השאלה שלך:',
 'mail.accepted.s':'התשובה שלך עזרה','mail.accepted':'{n} סימן שהתשובה שלך היא זו שעבדה. תודה שעזרת.',
 'mail.taskWait.s':'{n} שלח משימה לאישור שלך','mail.taskWait':'{n} סיים משימה בחפיפה ושלח אותה לאישור שלך. זה מה שכתב:',
 'mail.taskOk.s':'המשימה "{x}" אושרה','mail.taskOk':'{m} אישר את המשימה. אפשר להמשיך לפריט הבא במסלול.',
 'mail.taskBack.s':'משימה חזרה אליך עם הערה','mail.taskBack':'{m} החזיר את המשימה עם הערה. אחרי שמתקנים, שולחים אותה שוב:',
 'mail.digest.s':'{n} התראות מאז הסיכום הקודם','mail.digest':'מה קרה בפרסומים שלך ובחפיפה:','mail.digestDay.s':'הסיכום היומי שלך: {n} התראות',
 'mail.gaps.s':'{n} חיפושים השבוע לא מצאו כלום','mail.gaps':'מה אנשים חיפשו השבוע ולא מצאו. כל שורה היא מדריך שכדאי לכתוב:',
 'mail.pwChanged.s':'הסיסמה שלך ב-{org} הוחלפה','mail.pwChanged':'הסיסמה של החשבון שלך הוחלפה עכשיו, וכל שאר המכשירים נותקו. אם זה לא היית אתה, פונים מיד למנהל המערכת.',
 'mail.box.post':'הפרסום','mail.box.task':'המשימה',
 'mail.n.pwChanged':'הסיסמה הוחלפה','mail.n.mfa':'קוד כניסה','mail.w.pwChanged':'למי שהחליף סיסמה','mail.w.mfa':'בכניסה עם אימות דו-שלבי','mail.n.digestDay':'סיכום יומי','mail.w.digestDay':'למי שבחר "סיכום יומי"'
});
Object.assign(I18N.en,{
 'qrw.lay':'Sticker layout','qrw.lay.center':'Centered','qrw.lay.side':'Wide','qrw.lay.band':'Top band',
 'qrw.layH':'Wide fits low equipment, such as a printer or a network cabinet. The top band stands out from a distance.',
 'qrw.logoHint':'PNG, JPG, WEBP or SVG, up to 2MB. Transparent margins around the logo are cut off.',
 'qr.make':'Sticker','qr.dl2':'Download QR','qr.copy':'Copy link','qr.linkT':'The link in the code',
 'p.qr':'Print it, stick it on the equipment, and anyone who scans it lands on this page.',
 'lk.stepsHint':'Done with a step? Select its number or "Mark as done", so you know where you stopped.',
 'r9.tick':'Mark as done','r9.ticked':'Done','lk.stepTick':'Mark this step as done','lk.openSite':'Open on the manufacturer site','r9.lkGo':'Open',
 'h.expertsS':'by category','p.knows':'Knows {tag} best','r9.expH':'Built from the posts and answers in each category. An answer marked as the one that worked counts more.','r9.expNone':'Not enough posts in categories yet.',
 'pv.expertsH':'When on, your name appears in the list under the categories you wrote and answered in. When off, it does not.',
 'pv.orgExpertsH':'When on, your name appears in "who knows best" in the organization, under the categories you wrote and answered in. When off, it does not.',
 's2.suggestH':'When on, people can find you in the list and in suggestions of whom to follow.',
 'pv.pubWhere':'Showing in the public network','pv.pubWhereN':'Your organization account never shows in the public network. Posting there takes a separate public account.',
 'pv.pubWhereL':'Only the public account linked to you shows in the public network. Its settings are in it.',
 'r9.ovLead':'What is happening with the organization\'s knowledge, and what needs attention.',
 'r9.att':'Needs attention','r9.attNone':'Nothing needs attention right now.',
 'r9.attRev':'{n} posts to review','r9.attRev1':'One post to review','r9.attRevS':'The content check flagged them, or someone reported them as outdated.',
 'r9.attGap':'{n} searches found nothing','r9.attGap1':'One search found nothing','r9.attGapS':'A guide is probably missing. Most common: "{q}".',
 'r9.attOld':'{n} guides not updated in over a year','r9.attOld1':'One guide not updated in over a year','r9.attOldS':'Worth checking that they are still right. Oldest: "{q}".',
 'r9.attTask':'{n} onboarding tasks wait for approval','r9.attTask1':'One onboarding task waits for approval','r9.attTaskS':'Mentors need to approve them or send them back with a note.',
 'r9.attTrash':'{n} posts in the trash','r9.attTrash1':'One post in the trash','r9.attTrashS':'Deleted for good after 30 days.',
 'r9.see':'See list','r9.write':'Write a guide','r9.open':'Open',
 'ov.top':'Saved the most calls','r9.topH':'Each "this solved it" counts as a call nobody had to make. Total: {n}.','r9.topNone':'Nobody has selected "this solved it" yet.',
 'ov.gapsT':'Searches that found nothing','r9.gapsH':'What people searched for and did not find. Each line is a guide worth writing.',
 'ov.path':'Onboarding','r9.pathH':'People in onboarding, how far they are, and their next step.','r9.pathNone':'Nobody is in onboarding now.','r9.next':'Next: {x}','r9.wait':'{n} waiting for approval',
 'r9.catT':'Knowledge by category','r9.catH':'How many posts each category has. A category with few posts is a good place to start writing.','r9.noCat':'No category',
 'r9.unitT':'By unit','r9.posts':'{n} posts','r9.posts1':'One post',
 'r9.logLead':'Every action is kept on the server in a signed log. Here, back-to-back actions of the same person are shown as one line.',
 'r9.times':'{n} times','r9.op.add':'Added','r9.op.change':'Updated','r9.op.remove':'Removed','r9.op.edit':'Edited','r9.op.del':'Deleted','r9.op.quiz':'Took a quiz in',
 'r9.steps':'Marked steps in guides','r9.notif':'Read notifications',
 'r9.a11y':'Accessibility and text','r9.a11yH':'Saved to your account, on every device you sign in from.',
 'r9.fs':'Text size','r9.fs.m':'Normal','r9.fs.l':'Large','r9.fs.xl':'Larger','r9.fs.xxl':'Largest',
 'r9.sp':'Line and letter spacing','r9.spH':'Wide spacing makes long text easier to read.','r9.sp.n':'Normal','r9.sp.w':'Wide',
 'r9.hc':'Contrast','r9.hcH':'Stronger colors and clear borders, no transparency.','r9.hc.n':'Normal','r9.hc.on':'High',
 'r9.rm':'Motion','r9.rmH':'When reduced, transitions happen at once.','r9.rm.n':'Normal','r9.rm.on':'Reduced',
 'r9.ul':'Links','r9.ulH':'An underline tells a link from text, even without color.','r9.ul.n':'Normal','r9.ul.on':'Underlined',
 'r9.fr':'Keyboard focus','r9.frH':'A thick yellow frame around what Tab selected.','r9.fr.n':'Normal','r9.fr.on':'Strong',
 'r9.ff':'Font','r9.ffH':'The plain font looks like Arial, which some people read more easily.','r9.ff.n':'Normal','r9.ff.on':'Plain',
 'r9.a11yReset':'Back to default','r9.sample':'This is how normal text looks, with a sample link.',
 'gd.exportH':'Your account, roles, posts, answers, comments, onboarding and actions.',
 'r9.exZip':'ZIP','r9.exHtml':'Readable page','r9.exJson':'JSON','r9.exZipT':'A ZIP file with a readable page and a JSON file',
 'r9.exHtmlT':'An HTML page that opens in any browser','r9.exJsonT':'A JSON file, for a computer or another system','r9.exTitle':'My data in {org}','r9.exAt':'Made on {d}',
 'r9.exAcc':'Account','r9.exRoles':'Roles','r9.exPosts':'Posts','r9.exAns':'Answers','r9.exCom':'Comments','r9.exOnb':'Onboarding','r9.exAct':'Actions in the log','r9.exNone':'None',
 'ct.title':'Help and contact','ct.body':'Kohai is open source by Vesta Core Labs. It has no support desk, so there is no answer by phone or email.',
 'ct.gh':'Found a problem or have an idea? Open a report on GitHub. Anyone can read it there, reply and suggest a fix.',
 'ct.org':'For questions about accounts in your organization, such as a password, unit or role, ask your system admin.',
 'ct.mine':'Need help with your account or the system? Your system admin can help.','r9.admins':'System admins: {n}',
 's2.nMine':'Activity on my posts','s2.nMineH':'When someone comments on your post, answers your question, or marks your answer as the one that worked.',
 's2.nTask':'Onboarding tasks','s2.nTaskH':'When someone sends you a task to approve, or your task is approved or sent back with a note.',
 's2.mail':'Notifications by email','s2.mailH':'Every notification shows in the bell on the site. Choose whether to get them by email too, and when.',
 's2.mail.off':'Do not send','s2.mail.now':'An email for each one','s2.mail.day':'Daily summary','s2.mail.week':'Weekly summary','nt.k.newtag':'New posts in categories I saved',
 'r9.mailSet':'Emails the system sends','r9.mailSetH':'What goes out, to whom, and how often. People choose for themselves whether to get notifications by email, within what is allowed here.',
 'r9.mailMust':'Account and security emails always go out: a new account, a password reset, a password change and a sign-in code.',
 'r9.mailKinds':'Which emails to send','r9.mailDef':'Default for a new account','r9.mailDefH':'What people get until they choose for themselves.',
 'r9.hour':'Summary time','r9.hourH':'Daily and weekly summaries go out at this hour, by the server clock.','r9.day':'Weekly summary day',
 'r9.cap':'Instant emails per person per day','r9.capH':'Past this, notifications wait for the next daily summary, so nobody gets dozens of emails.','r9.cap.0':'No limit',
 'r9.gapsTo':'Who gets the list of searches','r9.gapsTo.cur':'Editors and managers','r9.gapsTo.admin':'System admins',
 'r9.days':'Sunday,Monday,Tuesday,Wednesday,Thursday,Friday,Saturday',
 'r9.prevReal':'This is how the email looks in the inbox. It is the same code the server sends.','r9.sendMe':'Send to me as a test','r9.sendAll':'Send me every email',
 'r9.sent':'Sent to {to}','r9.sentAll':'{n} emails sent to {to}','r9.sendFail':'Sending failed: {e}','r9.noMail':'Your account has no email address. Add it in your profile, then send.','r9.off':'Off in the organization settings','r9.must':'Always sent',
 'r9.howT':'How emails go out','r9.how':'Every email goes into a queue on the server first and is sent in the background within seconds. If the mail server does not answer, there are 4 more tries, about once a minute. Until a mail server is set in the organization settings, emails wait in the queue and go out once there is one.',
 'r9.k.account':'Account','r9.k.onb':'Onboarding','r9.k.posts':'Activity','r9.k.reports':'Summaries',
 'about.dayT':'A day in the field with Kohai',
 'about.d1t':'Scan the sticker','about.d1':'The printer has a QR sticker. Scanning it with a phone opens its guide, no searching.',
 'about.d2t':'Step by step','about.d2':'Each step has a picture. Mark what you did, and even if the phone locks you know where you stopped.',
 'about.d3t':'"This solved it"','about.d3':'One tap at the end. That is how the organization knows which guides save the most calls.',
 'about.d4t':'Not found? Write it','about.d4':'A search that found nothing is kept. Editors see what is missing, and whoever solved it writes the next guide.',
 'ab.licenseV':'Open source under AGPL-3.0: use, change and share it; anyone who runs a modified version must publish its source, including the changes.','ab.by':'Built at',
 'mail.foot':'{org} sent this email automatically. No need to reply.','mail.mfa.s':'Your sign-in code for {org}','mail.mfa':'This is your sign-in code. It is valid for {m} minutes.\nIf you did not try to sign in, you can ignore this email.','mail.digestDay':'What happened on your posts and onboarding:','mail.manage':'Choose which emails you get',
 'mail.box.post':'Post','mail.box.task':'Task','mail.n.pwChanged':'Password changed','mail.n.mfa':'Sign-in code','mail.w.pwChanged':'To whoever changed a password','mail.w.mfa':'At sign-in with two-step verification',
 'mail.digestDay.s':'Your daily summary: {n} notifications','mail.n.digestDay':'Daily summary','mail.w.digestDay':'To whoever chose "daily summary"'
});

/* ---------------- layout: pages without a sidebar are centered; text direction keeps the page alignment ---------------- */
(function(){const s=document.createElement('style');s.textContent=`
.pageonly>*{margin-inline:auto}.aboutdoc{margin-inline:auto}
html[dir=rtl] :is(h1,h2,h3,h4,h5,p,b,small,label,dd,dt,em,td,th,li,div)[data-sd][dir=ltr]:not(:is(.steps,.hero,.need,.anstext,.cbody,.pbody,.body,.post .txt,pre) *){text-align:right}
html[dir=ltr] :is(h1,h2,h3,h4,h5,p,b,small,label,dd,dt,em,td,th,li,div)[data-sd][dir=rtl]:not(:is(.steps,.hero,.need,.anstext,.cbody,.pbody,.body,.post .txt,pre) *){text-align:left}
.abhead-t h1{text-align:start}
/* sticker panel on the post page */
.r9qr .r9qr-top{display:flex;gap:14px;align-items:center}
.r9qr .r9acts{display:grid;grid-template-columns:repeat(3,1fr);gap:6px;margin-top:12px}
.r9qr .r9acts>*{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;padding:9px 4px;border-radius:12px;font-size:12.5px;font-weight:600;line-height:1.2;text-align:center;text-decoration:none;min-height:58px;border:1px solid var(--line);background:var(--soft);color:inherit;cursor:pointer;font-family:inherit}
.r9qr .r9acts>*:hover{border-color:var(--primary)}.r9qr .r9acts>.pri{background:var(--primary);color:var(--on-primary,#fff);border-color:transparent}
.r9qr .r9acts .ms{font-size:22px}
.r9link{display:flex;align-items:center;gap:10px;margin-top:10px;padding:10px 12px;border-radius:12px;border:1px dashed var(--line);background:var(--field);cursor:pointer;text-align:start;width:100%;color:inherit;font-family:inherit}
.r9link:hover{border-style:solid;border-color:var(--primary)}
.r9link .ms{flex:none;color:var(--primary)}
.r9link .lt{display:flex;flex-direction:column;min-width:0;flex:1}
.r9link .lt small{font-size:11.5px;opacity:.7}
.r9link .lt b{font-size:13px;font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;direction:ltr;text-align:start;unicode-bidi:isolate}
html[dir=rtl] .r9link .lt b{text-align:right}
.r9link .lt code{font-size:11.5px;opacity:.75;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;direction:ltr;unicode-bidi:isolate;background:none;padding:0}
html[dir=rtl] .r9link .lt code{text-align:right}
/* manufacturer links */
.vlinks{padding:6px}
.vlinks a{border:1px solid transparent}.vlinks a:hover{border-color:var(--line)}
.vlinks .lktx{align-items:flex-start}
.vlinks .lktx span{font-weight:700;font-size:15px}
.vlinks .lktx small{align-self:flex-start;font-size:12.5px;opacity:.75;unicode-bidi:isolate}
.vlinks .lkgo{flex:none;display:inline-flex;align-items:center;gap:4px;font-size:12.5px;font-weight:600;padding:6px 10px;border-radius:999px;background:var(--soft);white-space:nowrap}
.vlinks .lkgo .ms{font-size:16px}
/* steps */
.step .r9tick{margin-top:10px;display:inline-flex;align-items:center;gap:6px;font-size:13px;font-weight:600;padding:6px 12px;border-radius:999px;border:1px solid var(--line);background:transparent;color:inherit;cursor:pointer;font-family:inherit}
.step .r9tick .ms{font-size:18px}
.step .r9tick:hover{border-color:var(--primary)}
.step.ticked .r9tick{background:var(--ok,#146f45);color:#fff;border-color:transparent}
.step button.numb{cursor:pointer;box-shadow:0 0 0 2px transparent;transition:box-shadow .15s}
.step button.numb:hover{box-shadow:0 0 0 3px var(--primary)}
/* overview */
.r9ov .ovlead{margin:-6px 0 16px;color:var(--muted)}
.r9ov .ovsub{margin:-2px 0 10px;font-size:13px;color:var(--muted);line-height:1.55}
.r9att{display:flex;flex-direction:column;gap:2px}
.r9att .ar{display:flex;align-items:center;gap:12px;padding:12px 4px;border-top:1px solid var(--line)}
.r9att .ar:first-child{border-top:0}
.r9att .ai{flex:none;width:38px;height:38px;border-radius:12px;display:grid;place-items:center;background:var(--soft)}
.r9att .ai.warn{background:rgba(214,140,0,.16);color:#b26b00}.r9att .ai.bad{background:rgba(200,40,40,.13);color:#b3261e}
.r9att .at{flex:1;min-width:0}.r9att .at b{display:block;font-size:15px}.r9att .at small{display:block;color:var(--muted);font-size:13px;margin-top:2px}
.r9att .none{display:flex;align-items:center;gap:10px;color:var(--muted);padding:6px 2px}
.r9ov .ovgrid{display:grid;grid-template-columns:1fr 1fr;gap:14px;margin-top:14px}
@media(max-width:900px){.r9ov .ovgrid{grid-template-columns:1fr}}
.r9ov .ovgrid .panel{margin:0}.ovgrid>#r9rev>.panel{height:100%}.ovgrid>:last-child:nth-child(odd){grid-column:1/-1}
.r9cat{display:flex;align-items:center;gap:10px;padding:9px 0;border-top:1px solid var(--line)}
.r9cat:first-of-type{border-top:0}
.r9cat .ci{flex:none;width:32px;height:32px;border-radius:10px;display:grid;place-items:center;background:var(--soft)}
.r9cat .cn{flex:1;min-width:0}.r9cat .cn b{display:block;font-size:14.5px}.r9cat .cn small{display:block;color:var(--muted);font-size:12.5px}
.r9cat .ppl{display:flex;gap:4px;align-items:center}
.r9cat .bar{width:90px}
.r9ov .onbrow{display:flex;align-items:center;gap:10px;padding:10px 0;border-top:1px solid var(--line)}
.r9ov .onbrow:first-of-type{border-top:0}
.r9ov .onbrow .on{flex:1;min-width:0}.r9ov .onbrow .on b{display:block}.r9ov .onbrow .on small{display:block;color:var(--muted);font-size:12.5px}
.r9ov .onbrow .bar{width:100px}
.r9ov .subh{margin:16px 0 4px;font-size:13px;font-weight:600;color:var(--muted)}
/* activity log */
.r9log td .cnt{display:inline-block;margin-inline-start:8px;font-size:12px;padding:1px 8px;border-radius:999px;background:var(--soft);color:var(--muted)}
/* accessibility settings */
.r9a11y .sample{margin-top:10px;padding:12px 14px;border-radius:12px;background:var(--soft);font-size:15px;line-height:1.6}
html.a-fs-l body{zoom:1.12}html.a-fs-xl body{zoom:1.25}html.a-fs-xxl body{zoom:1.4}
.fs-l .main,.fs-l .rail,.fs-l .sheet{zoom:1}
html.a-sp :is(p,li,small,td,dd,.line,label,.anstext){line-height:1.9!important;letter-spacing:.02em;word-spacing:.08em}
html.a-hc .th.light{--muted:#26323f;--line:#5b6876;--glass-line:#3f4b58;--glass:#ffffff;--soft:#e4e9ef;--field:#ffffff}
html.a-hc .th.dark{--muted:#eef1f5;--line:#a7b1bc;--glass-line:#c3cbd4;--glass:#0b1119;--soft:#1d2632;--field:#0b1119}
html.a-hc .glass{backdrop-filter:none!important;-webkit-backdrop-filter:none!important}
html.a-hc .panel,html.a-hc .btn.line,html.a-hc input,html.a-hc select,html.a-hc textarea{border-width:2px!important}
html.a-rm *,html.a-rm *::before,html.a-rm *::after{animation-duration:0s!important;animation-iteration-count:1!important;transition:none!important;scroll-behavior:auto!important}
html.a-ul a:not(.btn),html.a-ul .whoa{text-decoration:underline!important;text-underline-offset:3px}
html.a-fr :focus-visible{outline:3px solid #ffbf47!important;outline-offset:2px!important;box-shadow:0 0 0 6px #0b0c0c!important}
html.a-ff body,html.a-ff body *:not(.ms):not(code):not(pre){font-family:Arial,'Segoe UI',sans-serif!important}
/* email settings and preview */
.r9mk{display:grid;grid-template-columns:1fr 1fr;gap:4px 18px}
@media(max-width:700px){.r9mk{grid-template-columns:1fr}}
.r9mk .sw{padding:8px 0}
.r9must{display:flex;gap:10px;align-items:flex-start;padding:10px 12px;border-radius:12px;background:var(--soft);font-size:13.5px;margin:4px 0 10px}
.r9prev{width:100%;height:640px;border:1px solid var(--line);border-radius:14px;background:#fff}
.r9mailbar{display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin:10px 0}
.r9how{font-size:13.5px;line-height:1.65;color:var(--muted)}
/* data export */
.r9ex{display:flex;gap:6px;flex-wrap:wrap}
/* contact */
.ctp{line-height:1.7}
/* about */
.r9day{display:grid;grid-template-columns:repeat(4,1fr);gap:12px}
@media(max-width:900px){.r9day{grid-template-columns:1fr 1fr}}
.r9day>div{padding:14px;border-radius:14px;background:var(--soft)}
.r9day .n{display:inline-grid;place-items:center;width:28px;height:28px;border-radius:50%;background:var(--primary);color:var(--on-primary,#fff);font-weight:700;font-size:14px;margin-bottom:8px}
.r9day b{display:block;margin-bottom:4px}.r9day p{margin:0;font-size:14px;line-height:1.6;color:var(--muted)}
`;document.head.appendChild(s)})();

/* ---------------- the tab title: Hebrew is kept in one right-to-left run, so "QR" does not jump to the other end ---------------- */
/* the embedding marks did not help: "QR · Kohai" stayed one left-to-right run and was shown before the Hebrew word.
   A right-to-left mark on both sides of the dot splits it, so the tab reads: מדבקות QR · Kohai */
function r9Bidi(s){s=String(s||'').replace(/[\u202A-\u202E\u200F]/g,'');if(!r9HE.test(s))return s;return s.split(' · ').join('\u200F · \u200F')}
if(typeof lkTitle==='function'){const _lkt=lkTitle;lkTitle=function(){return r9Bidi(_lkt.apply(this,arguments))}}
(function(){const prev=render;render=function(){prev();try{const m=document.title.match(/^(\(\d+\) )?(.*)$/);if(m&&r9HE.test(m[2])&&m[2].indexOf('\u200F')<0)document.title=(m[1]||'')+r9Bidi(m[2])}catch(e){}}})();

/* ---------------- stickers ---------------- */
QW.lay=QW.lay||'center';
const _qwLogo9=qwLogo;
qwLogo=function(){const l=_qwLogo9();if(l&&R9.ff&&R9.ld[l.id])return Object.assign({},l,{src:R9.ld[l.id]});return l};
function r9ToData(src){if(!src||src.startsWith('data:'))return Promise.resolve(src);
 return fetch(src,{credentials:'same-origin'}).then(r=>r.blob()).then(b=>new Promise((ok,no)=>{const fr=new FileReader();fr.onload=()=>ok(fr.result);fr.onerror=no;fr.readAsDataURL(b)}))}
/* the logo travels inside the file (SVG, PNG, print): a link to this server shows nothing outside the browser */
function r9WithLogo(fn){return function(){const l=_qwLogo9();const run=()=>{R9.ff=1;try{fn()}finally{R9.ff=0}};
 if(!l||R9.ld[l.id]||String(l.src).startsWith('data:'))return run();
 r9ToData(l.src).then(d=>{R9.ld[l.id]=d;run()}).catch(()=>{toast(t('qrw.badImg'));run()})}}
qwSvgFile=r9WithLogo(qwSvgFile);qwPng=r9WithLogo(qwPng);qwPrint=r9WithLogo(qwPrint);
function r9Mods(p){let M;try{M=QR.encode(postLink(p.id),'H')}catch(e){return null}return M}
function r9Path(M,x0,y0,size){const n=M.length,c=size/n;let d='';M.forEach((r,y)=>r.forEach((v,x)=>{if(v)d+=`M${(x0+x*c).toFixed(2)} ${(y0+y*c).toFixed(2)}h${c.toFixed(2)}v${c.toFixed(2)}h-${c.toFixed(2)}z`}));return d}
function r9Txt(lines,x,y,lh,size,weight,fill,dir,anchor){return lines.map((l,i)=>`<text x="${x}" y="${y+i*lh}" text-anchor="${anchor}" direction="${dir}" font-family="'IBM Plex Sans Hebrew',Arial,sans-serif" font-size="${size}"${weight?` font-weight="${weight}"`:''} fill="${fill}">${esc(l)}</text>`).join('')}
qwSvg=function(p,forFile){if(!p)return'';const M=r9Mods(p);if(!M)return `<p class="err">${t('qr.long')}</p>`;
 const TH=typeof LB!=='undefined'&&!!LB.th;/* a thermal printer (203 dots an inch, black or nothing): bigger, bold, black text */
 const lg=qwLogo(),cap=qwCaption(p),capDir=r9Dir(cap),tDir=r9Dir(p.title),lay=QW.lay||'center',NAVY=TH?'#000':'#0E2A47',INK=TH?'#000':'#0a0e14',SUB=TH?'#000':'#3d5876',TW=TH?700:0,BW=TH?6:4;
 const xmlns=forFile?'xmlns="http://www.w3.org/2000/svg" ':'';const head=(W,H)=>`<svg ${xmlns}class="qw-svg" viewBox="0 0 ${W} ${H}" role="img" aria-label="${esc(cap||p.title)}">`;
 const midLogo=(qx,qy,qs)=>{if(!lg||!QW.mid)return'';const b=Math.round(qs*.22),x=qx+qs/2-b/2,y=qy+qs/2-b/2;return `<rect x="${x}" y="${y}" width="${b}" height="${b}" rx="14" fill="#fff"/><image href="${lg.src}" x="${x+8}" y="${y+8}" width="${b-16}" height="${b-16}" preserveAspectRatio="xMidYMid meet"/>`};
 if(lay==='side'){const W=1000,H=460,pad=36,qs=H-2*pad;const rtl=capDir==='rtl';const qx=rtl?W-pad-qs:pad,qy=pad;
  const tx0=rtl?pad:qs+2*pad,tw=W-qs-3*pad,ex=rtl?tx0+tw:tx0,anc='start';
  let y=pad,out='';if(lg){out+=`<image href="${lg.src}" x="${tx0}" y="${y}" width="${tw}" height="86" preserveAspectRatio="${rtl?'xMaxYMid':'xMinYMid'} meet"/>`;y+=120}else y+=20;
  const cl=r9Wrap(cap,TH?18:20).slice(0,3),tl=r9Bal(p.title,TH?22:30).slice(0,2);
  out+=r9Txt(cl,ex,y+40,TH?54:50,TH?46:42,700,NAVY,capDir,anc);y+=40+cl.length*(TH?54:50)+10;
  out+=`<line x1="${tx0}" x2="${tx0+tw}" y1="${y}" y2="${y}" stroke="${TH?'#000':'#d6e2ee'}" stroke-width="${TH?3:2}"/>`;y+=TH?50:44;
  out+=r9Txt(tl,rtl?tx0+tw:tx0,y,TH?46:36,TH?38:28,TW,SUB,r9Dir(p.title)==='rtl'?'rtl':'ltr',(r9Dir(p.title)==='rtl')===rtl?'start':'end');
  return head(W,H)+`<rect x="2" y="2" width="${W-4}" height="${H-4}" rx="28" fill="#fff" stroke="${NAVY}" stroke-width="${BW}"/><path d="${r9Path(M,qx,qy,qs)}" fill="${INK}" shape-rendering="crispEdges"/>${midLogo(qx,qy,qs)}${out}</svg>`}
 if(lay==='band'){const W=600,pad=40,qs=W-2*pad;const cl=r9Bal(cap,TH?22:24).slice(0,2);const bandH=56+cl.length*44;const qy=bandH+30;
  const TS=TH?34:26,TL=TH?42:34;const tl=r9Bal(p.title,TH?26:34).slice(0,2);const foot=qy+qs+30;const H=foot+(lg?110:24+tl.length*TL)+20;
  let out=`<path d="M4 30 a26 26 0 0 1 26-26 h${W-60} a26 26 0 0 1 26 26 v${bandH-26} h-${W-8} z" fill="${NAVY}"/>`;
  out+=r9Txt(cl,W/2,48+16,44,TH?40:36,700,'#ffffff',capDir,'middle');
  if(lg){const rtl=tDir==='rtl';out+=`<line x1="${pad}" x2="${W-pad}" y1="${foot}" y2="${foot}" stroke="#d6e2ee" stroke-width="2"/>`;
   out+=`<image href="${lg.src}" x="${rtl?pad:W-pad-170}" y="${foot+18}" width="170" height="74" preserveAspectRatio="${rtl?'xMinYMid':'xMaxYMid'} meet"/>`;
   out+=r9Txt(r9Bal(p.title,TH?17:22).slice(0,2),rtl?W-pad:pad,foot+52,TL,TS,TH?700:600,SUB,tDir,'start')}
  else out+=r9Txt(tl,W/2,foot+34,TL,TS,TH?700:600,SUB,tDir,'middle');
  return head(W,H)+`<rect x="2" y="2" width="${W-4}" height="${H-4}" rx="28" fill="#fff" stroke="${NAVY}" stroke-width="${BW}"/>${out}<path d="${r9Path(M,pad,qy,qs)}" fill="${INK}" shape-rendering="crispEdges"/>${midLogo(pad,qy,qs)}</svg>`}
 /* centered */
 const W=600,pad=36,qs=W-2*pad,qy=lg?150:40;const CS=TH?40:34,CL=TH?50:44,TS=TH?34:25,TL=TH?42:34;const cl=r9Bal(cap,TH?22:26).slice(0,2),tl=r9Bal(p.title,TH?26:36).slice(0,2);
 const ty=qy+qs+(TH?62:58);const H=ty+cl.length*CL+tl.length*TL+24;
 return head(W,H)+`<rect x="2" y="2" width="${W-4}" height="${H-4}" rx="28" fill="#fff" stroke="${NAVY}" stroke-width="${BW}"/>
  ${lg?`<image href="${lg.src}" x="${pad}" y="28" width="${W-2*pad}" height="100" preserveAspectRatio="xMidYMid meet"/>`:''}
  <path d="${r9Path(M,pad,qy,qs)}" fill="${INK}" shape-rendering="crispEdges"/>${midLogo(pad,qy,qs)}
  ${r9Txt(cl,W/2,ty,CL,CS,700,NAVY,capDir,'middle')}${r9Txt(tl,W/2,ty+cl.length*CL+10,TL,TS,TW,SUB,tDir,'middle')}</svg>`};
/* the layout picker, as its own step between the logo and the text */
const _qrWizard9=qrWizard;
qrWizard=function(){let h=_qrWizard9();const i=h.indexOf('<section class="panel glass"><h4><span class="qw-n">3</span>');if(i<0)return h;
 const ic={center:'crop_portrait',side:'crop_landscape',band:'view_agenda'};
 const sec=`<section class="panel glass"><h4><span class="qw-n">3</span>${t('qrw.lay')}</h4><div class="seg2 qw-lay">${['center','side','band'].map(k=>`<button class="${(QW.lay||'center')===k?'on':''}" onclick="QW.lay='${k}';qwRender()">${ms(ic[k])} ${t('qrw.lay.'+k)}</button>`).join('')}</div><p class="small muted" style="margin-top:8px">${t('qrw.layH')}</p></section>`;
 h=h.slice(0,i)+sec+h.slice(i).replace('<span class="qw-n">3</span>','<span class="qw-n">4</span>');
/* the note about logos saved by an older version is gone: Kohai has no earlier public version */
 return h};
/* logo upload: SVG keeps its real size (an SVG without width and height was drawn at 300x150, cut off),
   bigger raster for print, and transparent margins are trimmed */
function r9Trim(c){const g=c.getContext('2d');const {width:w,height:h}=c;const d=g.getImageData(0,0,w,h).data;let x0=w,y0=h,x1=-1,y1=-1;
 for(let y=0;y<h;y++)for(let x=0;x<w;x++){if(d[(y*w+x)*4+3]>8){if(x<x0)x0=x;if(x>x1)x1=x;if(y<y0)y0=y;if(y>y1)y1=y}}
 if(x1<0)return c;const p=2;x0=Math.max(0,x0-p);y0=Math.max(0,y0-p);x1=Math.min(w-1,x1+p);y1=Math.min(h-1,y1+p);
 const o=document.createElement('canvas');o.width=x1-x0+1;o.height=y1-y0+1;o.getContext('2d').drawImage(c,x0,y0,o.width,o.height,0,0,o.width,o.height);return o}
qwUpload=function(inp){const f=inp.files&&inp.files[0];const ne=$('qwN-err'),fe=$('qwF-err');ne.innerHTML='';fe.innerHTML='';
 if(!QW.name.trim()){ne.innerHTML=t('qrw.nameEmpty');inp.value='';$('qwN').focus();return}
 if(!f)return;if(!/^image\/(png|jpeg|svg\+xml|webp)$/.test(f.type)){fe.innerHTML=t('qrw.badType');inp.value='';return}
 if(f.size>2*1024*1024){fe.innerHTML=t('qrw.tooBig');inp.value='';return}
 const MAX=960;
 const draw=(src,w0,h0)=>{const img=new Image();img.onload=()=>{const iw=w0||img.naturalWidth||img.width,ih=h0||img.naturalHeight||img.height;const k=Math.min(1,MAX/Math.max(iw,ih))||1;
   const c=document.createElement('canvas');c.width=Math.max(1,Math.round(iw*k));c.height=Math.max(1,Math.round(ih*k));c.getContext('2d').drawImage(img,0,0,c.width,c.height);
   const out=r9Trim(c);const id='lg'+Date.now().toString(36);D.logos=D.logos||[];D.logos.unshift({id,name:QW.name.trim(),src:out.toDataURL('image/png'),r9:1});
   QW.logo=id;QW.name='';log('ev.logoAdd',{x:D.logos[0].name});save();qwRender();toast(t('qrw.added'))};
  img.onerror=()=>{fe.innerHTML=t('qrw.badImg')};img.src=src};
 const rd=new FileReader();
 if(f.type==='image/svg+xml'){rd.onload=()=>{try{const doc=new DOMParser().parseFromString(rd.result,'image/svg+xml');const sv=doc.documentElement;if(sv.nodeName!=='svg')throw 0;
   doc.querySelectorAll('script,foreignObject').forEach(x=>x.remove());
   let w=parseFloat(sv.getAttribute('width')),h=parseFloat(sv.getAttribute('height'));const vb=(sv.getAttribute('viewBox')||'').split(/[\s,]+/).map(Number);
   if(!(w>0&&h>0)&&vb.length===4&&vb[2]>0&&vb[3]>0){w=vb[2];h=vb[3]}if(!(w>0&&h>0)){w=600;h=300}
   const k=MAX/Math.max(w,h);w=Math.round(w*k);h=Math.round(h*k);sv.setAttribute('width',w);sv.setAttribute('height',h);
   draw('data:image/svg+xml;charset=utf-8,'+encodeURIComponent(new XMLSerializer().serializeToString(sv)),w,h)}catch(e){fe.innerHTML=t('qrw.badImg')}};rd.readAsText(f)}
 else{rd.onload=()=>draw(rd.result);rd.readAsDataURL(f)}};
(function(){const s=document.createElement('style');s.textContent='.qw-logo img{object-fit:contain!important;background:#fff}.qw-lay button{display:inline-flex;align-items:center;gap:6px}';document.head.appendChild(s)})();

/* ---------------- the sticker panel on a post: three actions in one row, and a clear link ---------------- */
function r9LinkParts(u){try{const x=new URL(u);return {host:x.host,rest:(x.pathname+x.search+x.hash).replace(/^\/$/,'/')}}catch(e){return {host:u,rest:''}}}
function r9QrPanel(p){const link=postLink(p.id),lp=r9LinkParts(link);const org=!p.public&&!isPublicOnly();
 return `<div class="panel glass r9qr"><h4>${ms('qr_code_2')}${t('qr.title')}</h4><div class="r9qr-top">${qr(p.id)}<p class="small muted">${t('p.qr')}</p></div>
  <div class="r9acts">${org?`<a class="pri" href="${qrwUrl(p.id)}" onclick="if(window.__inline){event.preventDefault();QW.post='${p.id}';go('qr')}">${ms('qr_code_2')}<span>${t('qr.make')}</span></a>`:''}<button type="button" onclick="downloadQr('${p.id}')">${ms('download')}<span>${t('qr.dl2')}</span></button><button type="button" onclick="copyLink('${p.id}')">${ms('content_copy')}<span>${t('qr.copy')}</span></button></div>
  <button type="button" class="r9link" onclick="copyLink('${p.id}')" title="${esc(link)}" aria-label="${t('qr.copy')}">${ms('link')}<span class="lt"><small>${t('qr.linkT')}</small><b>${esc(lp.host)}</b><code>${esc(lp.rest)}</code></span></button></div>`}
const _postRail9=postRail;
postRail=function(p){R9.cur=p;let h=_postRail9(p);const head=`<div class="panel glass"><h4><span class="ms">qr_code_2</span>${t('qr.title')}</h4>`;const i=h.indexOf(head);if(i<0)return h;
 const k=h.indexOf('word-break:break-all',i);const e=k<0?-1:h.indexOf('</p></div>',k);if(e<0)return h;return h.slice(0,i)+r9QrPanel(p)+h.slice(e+10)};

/* ---------------- manufacturer links: name first and bold, the site under it, a clear "open" at the end ---------------- */
(function(){const prev=render;render=function(){prev();try{document.querySelectorAll('.vlinks a[data-lk]:not([data-r9])').forEach(a=>{a.dataset.r9='1';
 const go=[...a.children].find(x=>x.classList&&x.classList.contains('ms')&&x.textContent==='open_in_new');if(go){const s=document.createElement('span');s.className='lkgo';s.innerHTML=t('r9.lkGo')+ms('open_in_new');go.replaceWith(s)}
 const sm=a.querySelector('.lktx small');if(sm){sm.dir='ltr';sm.removeAttribute('data-sd')}})}catch(e){}}})();

/* ---------------- steps: a button on each step, besides the number ---------------- */
(function(){const prev=render;render=function(){prev();try{document.querySelectorAll('.step button.numb').forEach(b=>{const st=b.closest('.step');if(!st||st.querySelector('.r9tick'))return;
 const m=(b.getAttribute('onclick')||'').match(/tickStep\('([^']+)',(\d+)\)/);if(!m)return;const on=st.classList.contains('ticked');const box=b.nextElementSibling||st;
 box.insertAdjacentHTML('beforeend',`<button type="button" class="r9tick" aria-pressed="${on}" onclick="tickStep('${m[1]}',${m[2]})">${on?ms('check_circle',1)+t('r9.ticked'):ms('radio_button_unchecked')+t('r9.tick')}</button>`)})}catch(e){}}})();

/* ---------------- "who knows best": built by itself from categories, posts and answers ---------------- */
function r9CatName(id){const c=catById(id);return c?nm(c.name):t('r9.noCat')}
function r9ExpertMap(){const m={};const add=(cat,who,s)=>{if(!cat||!who||GONE_NAMES.includes(who))return;const pv=privOf(who);if(pv&&!pv.experts)return;(m[cat]=m[cat]||{})[who]=(m[cat][who]||0)+s};
 orgPosts().forEach(p=>{if(p.anon)return;add(catOf(p),p.by,1+savedN(p)/5+Math.max(0,+p.votes||0)/20)});
 Object.entries(D.answers||{}).forEach(([qid,l])=>{const q=postById(qid);const c=q&&!q.public?catOf(q):null;(l||[]).forEach(a=>{if(a&&a.by&&!a.anon)add(c,a.by,(D.accept||{})[qid]===a.id?2:.5)})});
 return m}
function r9ExpertCats(){const m=r9ExpertMap();return Object.entries(m).map(([c,ppl])=>({c,ppl:Object.entries(ppl).sort((a,b)=>b[1]-a[1])})).filter(x=>x.ppl.length).sort((a,b)=>b.ppl[0][1]-a.ppl[0][1])}
expertPeople=function(){const by={};r9ExpertCats().forEach(({c,ppl})=>ppl.forEach(([who,s])=>{const x=by[who]=by[who]||{who,tags:[],score:0,cs:[]};x.cs.push([c,s]);x.score+=s}));
 return Object.values(by).map(x=>{x.tags=x.cs.sort((a,b)=>b[1]-a[1]).map(([c])=>r9CatName(c));return x}).sort((a,b)=>b.score-a.score)};
experts=function(){return r9ExpertCats().map(({c,ppl})=>({tg:r9CatName(c),who:ppl[0][0],score:ppl[0][1],cat:c}))};
expertFor=function(){const p=R9.cur;if(!p||p.public)return null;const c=catOf(p);if(!c)return null;const x=r9ExpertCats().find(e=>e.c===c);return x?{tg:r9CatName(c),who:x.ppl[0][0]}:null};
const _homeRail9=homeRail;
homeRail=function(){const h=_homeRail9();return h.replace(/(<div class="person">[\s\S]*?<small dir="auto">)([^<]*)(<\/small>)/g,(m,a,b,c)=>a+b.split('#').map(x=>x.trim()).filter(Boolean).join(' · ')+c)};

/* ---------------- overview ---------------- */
function r9Gaps(){const c={};[...GAPS,...(D.misses||[]).map(q=>[q,1])].forEach(([q,n])=>{const k=String(q).trim();if(k)c[k]=(c[k]||0)+n});return Object.entries(c).sort((a,b)=>b[1]-a[1])}
function r9Old(){const yr=365*864e5,now=Date.now();return orgPosts().filter(p=>p.type==='guide'||p.type==='issue').map(p=>[p,p.editedAt||r9Date(p.d)]).filter(([,d])=>d&&now-d>yr).sort((a,b)=>a[1]-b[1]).map(x=>x[0])}
function r9Waiting(){let n=0;Object.entries(D.onboard||{}).forEach(([uid,st])=>Object.values(st||{}).forEach(v=>{if(v==='wait')n++}));return n}
function r9Ava(name,s){return typeof avaOf==='function'?avaOf(name,s||30):`<span class="ava">${first(name)}</span>`}
siteOverview=(function(prev){return function(){
 const trashHtml=(()=>{const h=prev();const i=h.indexOf('<section class="panel glass trash">');return i<0?'':h.slice(i)})();
 const N=(k,n,v)=>t(n===1?k+'1':k,Object.assign({n},v||{}));
 const rows=[];
 const ro=can('edit_all')&&typeof revOpen==='function'?revOpen().length:0;
 if(ro)rows.push({i:'fact_check',c:'warn',t:N('r9.attRev',ro),s:t('r9.attRevS'),b:`<button class="btn sm line" onclick="document.getElementById('r9rev')&&document.getElementById('r9rev').scrollIntoView({behavior:'smooth'})">${ms('arrow_downward')}${t('r9.see')}</button>`});
 const gaps=r9Gaps();if(gaps.length&&(typeof canSeeGaps!=='function'||canSeeGaps()))rows.push({i:'travel_explore',c:'',t:N('r9.attGap',gaps.length),s:t('r9.attGapS',{q:esc(gaps[0][0])}),b:can('post')?`<button class="btn sm line" onclick="go('new')">${ms('edit')}${t('r9.write')}</button>`:''});
 const old=r9Old();if(old.length)rows.push({i:'update',c:'warn',t:N('r9.attOld',old.length),s:t('r9.attOldS',{q:esc(old[0].title)}),b:`<button class="btn sm line" onclick="openPost('${old[0].id}')">${ms('open_in_new')}${t('r9.open')}</button>`});
 const wt=r9Waiting();if(wt)rows.push({i:'pending_actions',c:'',t:N('r9.attTask',wt),s:t('r9.attTaskS'),b:`<button class="btn sm line" onclick="go('path')">${ms('school')}${t('side.path')}</button>`});
 const tr=Object.keys(D.trash||{}).filter(id=>postById(id)).length;if(tr&&can('edit_all'))rows.push({i:'delete',c:'bad',t:N('r9.attTrash',tr),s:t('r9.attTrashS'),b:''});
 const att=`<section class="panel glass"><h4>${ms('notifications_active')}${t('r9.att')}</h4><div class="r9att">${rows.length?rows.map(r=>`<div class="ar"><span class="ai ${r.c}">${ms(r.i)}</span><div class="at"><b>${r.t}</b><small dir="auto">${r.s}</small></div>${r.b}</div>`).join(''):`<div class="none">${ms('check_circle',1)}${t('r9.attNone')}</div>`}</div></section>`;
 const top=[...orgPosts()].filter(p=>savedN(p)).sort((a,b)=>savedN(b)-savedN(a)).slice(0,5);const total=orgPosts().reduce((s,p)=>s+savedN(p),0);
 const pTop=`<section class="panel glass"><h4>${ms('volunteer_activism')}${t('ov.top')}</h4><p class="ovsub">${t('r9.topH',{n:total})}</p>${top.length?top.map(p=>`<div class="line" style="cursor:pointer" onclick="openPost('${p.id}')">${ms(TYPES[p.type])}<span dir="auto" style="flex:1">${esc(p.title)}</span><em class="num">${t('p.saved',{n:savedN(p)})}</em></div>`).join(''):`<p class="small muted">${t('r9.topNone')}</p>`}</section>`;
 const ec=r9ExpertCats().slice(0,6);
 const pExp=`<section class="panel glass"><h4>${ms('support_agent')}${t('ov.experts')}</h4><p class="ovsub">${t('r9.expH')}</p>${ec.length?ec.map(({c,ppl})=>{const cat=catById(c);return `<div class="r9cat"><span class="ci">${ms(cat&&cat.icon||'category')}</span><div class="cn"><b dir="auto">${esc(r9CatName(c))}</b><small dir="auto">${ppl.slice(0,3).map(([w])=>esc(w)).join(' · ')}</small></div><div class="ppl">${ppl.slice(0,3).map(([w])=>r9Ava(w,26)).join('')}</div></div>`}).join(''):`<p class="small muted">${t('r9.expNone')}</p>`}</section>`;
 const onb=Object.keys(D.onboard||{}).map(id=>[userById(id),pathProgress(id),id]).filter(x=>x[0]&&x[1]);
 const pOnb=`<section class="panel glass"><h4>${ms('school')}${t('ov.path')}</h4><p class="ovsub">${t('r9.pathH')}</p>${onb.length?onb.map(([u,p,id])=>{const w=Object.values(D.onboard[id]||{}).filter(v=>v==='wait').length;const nx=p.next?(p.next[S.L]||p.next.he||p.next.en||(p.next.ref&&postById(p.next.ref)&&postById(p.next.ref).title)||''):'';
   return `<div class="onbrow">${r9Ava(u.display,30)}<div class="on"><b dir="auto">${esc(u.display)}</b><small dir="auto">${w?t('r9.wait',{n:w}):nx?t('r9.next',{x:esc(nx)}):''}</small></div><span class="bar"><i style="width:${p.total?p.done/p.total*100:0}%"></i></span><em class="num">${p.done}/${p.total}</em></div>`}).join(''):`<p class="small muted">${t('r9.pathNone')}</p>`}</section>`;
 const byCat={};orgPosts().forEach(p=>{const c=catOf(p)||'';byCat[c]=(byCat[c]||0)+1});const cats=[...(D.cats||[]).map(c=>[c.id,byCat[c.id]||0]),...(byCat['']?[['',byCat['']]]:[])].sort((a,b)=>b[1]-a[1]);const cmx=Math.max(1,...cats.map(x=>x[1]));
 const units=flat().map(x=>[x.u,orgPosts().filter(p=>p.unit===x.u.id).length]);const umx=Math.max(1,...units.map(x=>x[1]));
 const pCat=`<section class="panel glass"><h4>${ms('category')}${t('r9.catT')}</h4><p class="ovsub">${t('r9.catH')}</p>${cats.map(([c,n])=>{const cat=c&&catById(c);return `<div class="line"><span class="ms" style="opacity:.75">${cat?cat.icon:'help'}</span><span dir="auto" style="flex:1">${esc(c?r9CatName(c):t('r9.noCat'))}</span><span class="bar"><i style="width:${n/cmx*100}%"></i></span><em class="num">${n}</em></div>`}).join('')}
  <div class="subh">${t('r9.unitT')}</div>${units.map(([un,n])=>`<div class="line"><span dir="auto" style="flex:1">${esc(nm(un.name))}</span><span class="bar"><i style="width:${n/umx*100}%"></i></span><em class="num">${n}</em></div>`).join('')}</section>`;
 const pGaps=gaps.length&&(typeof canSeeGaps!=='function'||canSeeGaps())?`<section class="panel glass"><h4>${ms('travel_explore')}${t('ov.gapsT')}</h4><p class="ovsub">${t('r9.gapsH')}</p>${gaps.slice(0,8).map(([q,n])=>`<div class="line"><span dir="auto" style="flex:1">${esc(q)}</span><em class="num">${n}</em></div>`).join('')}${can('post')?`<button class="btn sm tonal" style="margin-top:10px" onclick="go('new')">${ms('edit')}${t('r9.write')}</button>`:''}</section>`:'';
 const rev=can('edit_all')&&typeof revPanel==='function'?`<div id="r9rev">${revPanel()}</div>`:'';
 return dtop(t('side.overview'))+`<div class="r9ov"><p class="ovlead">${t('r9.ovLead')}</p>${att}<div class="ovgrid">${pTop}${pExp}${pOnb}${pCat}${pGaps}${rev}</div>${trashHtml?`<div style="margin-top:14px">${trashHtml}</div>`:''}</div>`}})(siteOverview);

/* ---------------- the activity log: clear wording, back-to-back actions as one line ---------------- */
const R9_HIDE=new Set(['opened','nread']);
Object.assign(I18N.he,{'lgd.new':'חדש','lgd.na':'נוספו {n} שאלות','lgd.nd':'נמחקו {n} שאלות','lgd.ne':'שונו {n} שאלות','lgd.nk':'שונו {n} תשובות','lgd.was':'השם הקודם: {x}'});
Object.assign(I18N.en,{'lgd.new':'new','lgd.na':'{n} questions added','lgd.nd':'{n} questions removed','lgd.ne':'{n} questions changed','lgd.nk':'{n} answers changed','lgd.was':'before: {x}'});
/* what a practice save changed, in short */
function r9DrillDiff(v){const o=[];if(v.new)o.push(t('lgd.new'));['na','nd','ne','nk'].forEach(k=>{if(v[k])o.push(t('lgd.'+k,{n:v[k]}))});if(v.was)o.push(t('lgd.was',{x:esc(v.was)}));return o.length?' · '+o.join(', '):''}
function r9LogText(e){const v=e.vars||{};if(e.key==='ev.drill')return t(e.key,v)+r9DrillDiff(v);if(e.key!=='ev.change')return t(e.key,v);
 if(v.k==='steps')return t('r9.steps');
 const part=(PARTN[S.L]||PARTN.en)[v.k]||(S.L==='he'?'נתונים':'data');const op=t('r9.op.'+v.op)!=='r9.op.'+v.op?t('r9.op.'+v.op):'';
 const p=v.id&&typeof postById==='function'?postById(v.id):null;
 const tt=(p&&p.title)||v.t;return (op?op+' ':'')+(op?'':t('r9.op.change')+' ')+esc(part)+(tt?`: <bdi>${esc(tt)}</bdi>`:'')+(v.x?` · “<bdi>${esc(v.x)}</bdi>”`:'')}
siteLog=function(){const lim=Date.now()-O('logDays')*864e5;const src=[...D.audit].filter(e=>e.ts>=lim&&!(e.key==='ev.change'&&R9_HIDE.has((e.vars||{}).k)));
 const g=[];src.forEach(e=>{const txt=r9LogText(e);const last=g[g.length-1];const sg=e.key+'|'+Object.keys(e.vars||{}).filter(k=>k!=='id'&&k!=='f').sort().map(k=>k+'='+JSON.stringify((e.vars||{})[k])).join(',');if(last&&last.actor===e.actor&&last.sg===sg&&e.ts-last.to<30*60*1000){last.n+=(e.n||1);last.to=e.ts}else g.push({actor:e.actor,txt,sg,from:e.ts,to:e.ts,n:e.n||1})});
 g.reverse();
 return dtop(t('side.log'))+`<p class="small muted" style="margin-bottom:8px">${t('log.keep',{n:O('logDays')})} ${t('r9.logLead')}</p><div class="panel r9log">${g.length?`<table><tr><th>${t('log.when')}</th><th>${t('log.who')}</th><th>${t('log.what')}</th></tr>${g.map(x=>`<tr><td class="small muted num" style="white-space:nowrap">${fmt(x.to)}</td><td dir="auto">${x.actor?esc(x.actor):`<span class="muted">${t('log.system')}</span>`}</td><td>${x.txt}${x.n>1?`<span class="cnt">${t('r9.times',{n:x.n})}</span>`:''}</td></tr>`).join('')}</table>`:`<p class="muted">${t('log.empty')}</p>`}</div>`};

/* ---------------- accessibility and text ---------------- */
const R9A=[['fs',['m','l','xl','xxl']],['sp',['n','w']],['hc',['n','on']],['rm',['n','on']],['ul',['n','on']],['fr',['n','on']],['ff',['n','on']]];
function r9AVal(k){const u=me()||{};const v=u['a_'+k]||(k==='fs'?u.fs:'')||(S.guest&&S.guest['a_'+k]);const vals=R9A.find(x=>x[0]===k)[1];return vals.includes(v)?v:vals[0]}
function r9Apply(){const h=document.documentElement;R9A.forEach(([k,vals])=>{vals.forEach(v=>h.classList.remove('a-'+k+'-'+v));h.classList.remove('a-'+k);const v=r9AVal(k);
 if(k==='fs'){if(v!=='m')h.classList.add('a-fs-'+v)}else if(v!==vals[0])h.classList.add('a-'+k)})}
function r9SetA(k,v){const u=me();if(u){u['a_'+k]=v;if(k==='fs')u.fs=v==='m'?'m':'l'}S.guest=S.guest||{};S.guest['a_'+k]=v;save();render()}
function r9ResetA(){const u=me();R9A.forEach(([k,vals])=>{if(u){u['a_'+k]=vals[0]}if(S.guest)delete S.guest['a_'+k]});if(u)u.fs='m';save();render()}
(function(){const prev=render;render=function(){prev();try{r9Apply()}catch(e){}}})();
function r9A11ySec(){const row2=(k,hint)=>row(t('r9.'+k),hint?t('r9.'+k+'H'):'',pick(r9AVal(k),R9A.find(x=>x[0]===k)[1],`r9SetA('${k}','$')`,v=>t('r9.'+k+'.'+v)));
 return `<section class="panel glass setsec r9a11y"><h4>${ms('accessibility_new')}${t('r9.a11y')}<small>${t('r9.a11yH')}</small></h4>
  ${row2('fs')}${row2('sp',1)}${row2('hc',1)}${row2('rm',1)}${row2('ul',1)}${row2('fr',1)}${row2('ff',1)}
  <div class="sample">${t('r9.sample').replace(/(קישור|link)/,'<a href="#" onclick="event.preventDefault()">$1</a>')}</div>
  <button class="btn sm ghost" style="margin-top:10px" onclick="r9ResetA()">${ms('restart_alt')}${t('r9.a11yReset')}</button></section>`}
mySettings=(function(prev){return function(){let h=prev();
 h=h.replace(new RegExp(`<div class="setrow"><span><b>${t('me.size').replace(/[.*+?^${}()|[\]\\]/g,'\\$&')}</b></span><div class="seg">[\\s\\S]*?</div></div>`),'');
 const head=`<section class="panel glass setsec"><h4>${ms('tune')}${t('me.look')}`;const i=h.indexOf(head);
 if(i>=0){const e=h.indexOf('</section>',i)+10;h=h.slice(0,e)+r9A11ySec()+h.slice(e)}else h=h.replace(/<\/div>\s*$/,r9A11ySec()+'</div>');
 /* the email choice: a daily summary too, and the organization default for who has not chosen */
 const nt=notifOf(me());const cur=(me().notif&&me().notif.mail)||O('mailDef')||'off';
 h=h.replace(/<div class="seg">(<button class="[^"]*" onclick="setMine\('notif','mail','off'\)">[\s\S]*?)<\/div>/,()=>`<div class="seg">${['off','now','day','week'].map(v=>`<button class="${cur===v?'on':''}" onclick="setMine('notif','mail','${v}')">${t('s2.mail.'+v)}</button>`).join('')}</div>`);
 /* the onboarding switch says what it is about */
 h=h.replace(new RegExp(`(<span><b>${t('s2.nTask')}</b>)(</span>)`),`$1<small>${t('s2.nTaskH')}</small>$2`);
 /* export in three formats */
 h=h.replace(/<button class="btn sm tonal" onclick="exportMyData\(\)">[\s\S]*?<\/button>/,`<div class="r9ex"><button class="btn sm tonal" title="${t('r9.exZipT')}" onclick="exportMyData('zip')">${ms('folder_zip')}${t('r9.exZip')}</button><button class="btn sm line" title="${t('r9.exHtmlT')}" onclick="exportMyData('html')">${ms('article')}${t('r9.exHtml')}</button><button class="btn sm ghost" title="${t('r9.exJsonT')}" onclick="exportMyData('json')">${ms('data_object')}${t('r9.exJson')}</button></div>`);
 return h}})(mySettings);

/* ---------------- data export: ZIP (readable page and JSON), a readable page, or JSON ---------------- */
function r9Crc(b){let c,t2=R9.crcT;if(!t2){t2=R9.crcT=[];for(let n=0;n<256;n++){c=n;for(let k=0;k<8;k++)c=c&1?0xEDB88320^(c>>>1):c>>>1;t2[n]=c>>>0}}let x=0xFFFFFFFF;for(let i=0;i<b.length;i++)x=t2[(x^b[i])&255]^(x>>>8);return (x^0xFFFFFFFF)>>>0}
function r9Zip(files){const enc=new TextEncoder();const parts=[],cent=[];let off=0;const d=new Date();const dt=((d.getHours()<<11)|(d.getMinutes()<<5)|(d.getSeconds()>>1))&0xFFFF,dd=(((d.getFullYear()-1980)<<9)|((d.getMonth()+1)<<5)|d.getDate())&0xFFFF;
 files.forEach(([name,text])=>{const nb=enc.encode(name),db=enc.encode(text),crc=r9Crc(db);const h=new DataView(new ArrayBuffer(30));
  h.setUint32(0,0x04034b50,true);h.setUint16(4,20,true);h.setUint16(6,0x0800,true);h.setUint16(8,0,true);h.setUint16(10,dt,true);h.setUint16(12,dd,true);h.setUint32(14,crc,true);h.setUint32(18,db.length,true);h.setUint32(22,db.length,true);h.setUint16(26,nb.length,true);h.setUint16(28,0,true);
  parts.push(new Uint8Array(h.buffer),nb,db);const c=new DataView(new ArrayBuffer(46));
  c.setUint32(0,0x02014b50,true);c.setUint16(4,20,true);c.setUint16(6,20,true);c.setUint16(8,0x0800,true);c.setUint16(10,0,true);c.setUint16(12,dt,true);c.setUint16(14,dd,true);c.setUint32(16,crc,true);c.setUint32(20,db.length,true);c.setUint32(24,db.length,true);c.setUint16(28,nb.length,true);c.setUint32(42,off,true);
  cent.push(new Uint8Array(c.buffer),nb);off+=30+nb.length+db.length});
 const cs=cent.reduce((s,x)=>s+x.length,0);const e=new DataView(new ArrayBuffer(22));e.setUint32(0,0x06054b50,true);e.setUint16(8,files.length,true);e.setUint16(10,files.length,true);e.setUint32(12,cs,true);e.setUint32(16,off,true);
 return new Blob([...parts,...cent,new Uint8Array(e.buffer)],{type:'application/zip'})}
function r9MyData(){const u=me();const name=u.display;const strip=({pw,fails,lockUntil,...r})=>r;
 return {exported:new Date().toISOString(),system:'Kohai',organization:nm(D.org.name),account:strip(u),roles:D.assign.filter(a=>a.user===u.id),
  posts:[...(D.extra||[]),...POSTS,...(typeof PUB!=='undefined'?PUB:[])].filter(p=>p.by===name),answers:Object.entries(D.answers||{}).flatMap(([pid,l])=>(l||[]).filter(a=>a.by===name).map(a=>({post:pid,...a}))),
  comments:Object.entries(D.comments||{}).flatMap(([pid,l])=>(l||[]).filter(c=>c[0]===name).map(c=>({post:pid,text:c[1]}))),onboarding:D.onboard[u.id]||null,mentor:D.mentor[u.id]||null,
  saved:Object.keys(D.marks||{}).filter(k=>D.marks[k]),solved:Object.keys(D.solved||{}).filter(k=>D.solved[k]),activity:(D.audit||[]).filter(e=>e.actor===name)}}
function r9DataHtml(d){const L=S.L,rtl=L==='he';const h=s=>esc(String(s==null?'':s));const sec=(title,body)=>`<section><h2>${h(title)}</h2>${body||`<p class="none">${h(t('r9.exNone'))}</p>`}</section>`;
 const a=d.account;const acc=`<table>${[['me.lang',a.lang&&LANG_NAMES[a.lang]||a.lang],['users.username',a.username],['users.email',a.email],['me.jobTitle',a.role]].filter(x=>x[1]).map(([k,v])=>`<tr><th>${h(t(k))}</th><td dir="auto">${h(v)}</td></tr>`).join('')}</table>`;
 const posts=d.posts.length?`<ul>${d.posts.map(p=>`<li><b dir="auto">${h(p.title)}</b> <small>${h(t('type.'+p.type))}${p.d?' · '+h(p.d):''}</small>${p.when?`<p dir="auto">${h(p.when)}</p>`:''}</li>`).join('')}</ul>`:'';
 const ans=d.answers.length?`<ul>${d.answers.map(x=>`<li dir="auto">${h(x.text)}</li>`).join('')}</ul>`:'';const com=d.comments.length?`<ul>${d.comments.map(x=>`<li dir="auto">${h(x.text)}</li>`).join('')}</ul>`:'';
 const roles=d.roles.length?`<ul>${d.roles.map(r=>`<li>${h(nm((roleById(r.role)||{}).name||r.role))}</li>`).join('')}</ul>`:'';
 const onb=d.onboarding?`<ul>${Object.entries(d.onboarding).map(([k,v])=>`<li>${h(k)}: ${h(v)}</li>`).join('')}</ul>`:'';
 const act=d.activity.length?`<table>${d.activity.slice(-300).reverse().map(e=>`<tr><td class="n">${h(fmt(e.ts))}</td><td>${r9LogText(e)}</td></tr>`).join('')}</table>`:'';
 return `<!DOCTYPE html><html lang="${L}" dir="${rtl?'rtl':'ltr'}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>${h(t('r9.exTitle',{org:d.organization}))}</title>
<style>body{font-family:'Segoe UI',Arial,sans-serif;max-width:860px;margin:0 auto;padding:28px 18px;color:#14263b;line-height:1.6;background:#f5f8fb}h1{font-size:24px;margin:0 0 4px}.at{color:#5b6f86;margin:0 0 22px}section{background:#fff;border:1px solid #dbe4ee;border-radius:14px;padding:16px 20px;margin:0 0 14px}h2{font-size:17px;margin:0 0 10px}table{width:100%;border-collapse:collapse}th,td{text-align:start;padding:6px 4px;border-bottom:1px solid #edf1f5;vertical-align:top}th{width:30%;color:#5b6f86;font-weight:600}td.n{white-space:nowrap;color:#5b6f86;width:150px}ul{margin:0;padding-inline-start:20px}li{margin:0 0 6px}small{color:#5b6f86}.none{color:#8494a7;margin:0}</style></head>
<body><h1>${h(t('r9.exTitle',{org:d.organization}))}</h1><p class="at">${h(d.account.display)} · ${h(t('r9.exAt',{d:new Date(d.exported).toLocaleString(rtl?'he-IL':'en-GB')}))}</p>
${sec(t('r9.exAcc'),acc)}${sec(t('r9.exRoles'),roles)}${sec(t('r9.exPosts')+' ('+d.posts.length+')',posts)}${sec(t('r9.exAns')+' ('+d.answers.length+')',ans)}${sec(t('r9.exCom')+' ('+d.comments.length+')',com)}${sec(t('r9.exOnb'),onb)}${sec(t('r9.exAct'),act)}</body></html>`}
exportMyData=function(fmt0){const fmtk=fmt0||'zip';const u=me();const d=r9MyData();const base='kohai-'+u.username;let blob,fn;
 const json=JSON.stringify(d,null,2);
 if(fmtk==='json'){blob=new Blob([json],{type:'application/json'});fn=base+'.json'}
 else if(fmtk==='html'){blob=new Blob([r9DataHtml(d)],{type:'text/html'});fn=base+'.html'}
 else{blob=r9Zip([[base+'/'+base+'.html',r9DataHtml(d)],[base+'/'+base+'.json',json]]);fn=base+'.zip'}
 const a=document.createElement('a');a.href=URL.createObjectURL(blob);a.download=fn;document.body.appendChild(a);a.click();a.remove();log('ev.export',{x:u.display});save();toast(t('gd.exported'))};

/* ---------------- contact: who to ask inside the organization ---------------- */
if(typeof contactSection==='function'){const _cs9=contactSection;contactSection=function(full){let h=_cs9(full);if(full)return h;
 const ad=(typeof orgAdmins==='function'?orgAdmins():[]).map(u=>u.display);if(ad.length)h=h.replace(/<\/p><\/section>$/,`</p><p class="ctp small muted">${t('r9.admins',{n:ad.map(esc).join(', ')})}</p></section>`);return h}}

/* ---------------- emails: what the organization sends, a real preview, and sending samples ---------------- */
const R9_MUST=['welcome','reset','pwChanged','mfa'];
const R9_OPT=[['onbStart','onb'],['taskWait','onb'],['taskOk','onb'],['taskBack','onb'],['comment','posts'],['answer','posts'],['accepted','posts'],['digest','reports'],['digestDay','reports'],['gaps','reports'],['invite','account'],['offboard','account']];
const R9_ALL=['welcome','reset','pwChanged','mfa','onbStart','taskWait','taskOk','taskBack','comment','answer','accepted','digestDay','digest','gaps','invite','offboard'];
function r9MailOn(k){return R9_MUST.includes(k)||((D.org.mailOn||{})[k]!==0)}
function r9SetMailOn(k,on){const m=Object.assign({},D.org.mailOn||{});m[k]=on?1:0;setOrg('mailOn',m)}
function r9MailSec(){const o=D.org;const days=t('r9.days').split(',');const hr=O('digestHour')!=null?+O('digestHour'):8;
 return `<section class="panel glass setsec" id="r9mail"><h4>${ms('forward_to_inbox')}${t('r9.mailSet')}<small>${t('r9.mailSetH')}</small></h4>
  <div class="r9must">${ms('lock')}<span>${t('r9.mailMust')}</span></div>
  <b style="display:block;margin:8px 0 2px">${t('r9.mailKinds')}</b>
  <div class="r9mk">${R9_OPT.filter(([k,g])=>!(g==='onb'&&(window.__SRV||{}).kind==='public')).map(([k])=>sw(r9MailOn(k),`r9SetMailOn('${k}',this.checked)`,t('mail.n.'+k),t('mail.w.'+k))).join('')}</div>
  ${row(t('r9.mailDef'),t('r9.mailDefH'),pick(o.mailDef||'off',['off','now','day','week'],"setOrg('mailDef','$')",v=>t('s2.mail.'+v)))}
  ${row(t('r9.hour'),t('r9.hourH'),`<select onchange="setOrg('digestHour',+this.value)">${[6,7,8,9,10,12,14,16,18,20].map(h=>`<option value="${h}" ${hr===h?'selected':''}>${String(h).padStart(2,'0')}:00</option>`).join('')}</select>`)}
  ${row(t('r9.day'),'',`<select onchange="setOrg('digestDay',+this.value)">${days.map((d,i)=>`<option value="${i}" ${(+o.digestDay||0)===i?'selected':''}>${d}</option>`).join('')}</select>`)}
  ${row(t('r9.cap'),t('r9.capH'),pick(String(o.mailCap!=null?o.mailCap:10),['5','10','20','0'],"setOrg('mailCap',+'$')",v=>v==='0'?t('r9.cap.0'):v))}
  ${row(t('r9.gapsTo'),'',pick(o.gapsTo||'cur',['cur','admin'],"setOrg('gapsTo','$')",v=>t('r9.gapsTo.'+v)))}
</section>`}
siteSettings=(function(prev){return function(){let h=prev();if(!can('admin')&&!(typeof hasOrg==='function'&&hasOrg(S.me,'admin')))return h;
 const i=h.indexOf('<section class="panel glass setsec" id="ctSec">');if(i>=0)return h.slice(0,i)+r9MailSec()+h.slice(i);return h+r9MailSec()}})(siteSettings);
/* the emails page: every email the server sends, the real HTML from the server, and a test send */
MAILS.length=0;MAILS.push(...R9_ALL);
const R9M={html:{},busy:0};
function r9MailPrev(k,L){const key=k+'|'+L;if(R9M.html[key]!==undefined)return;R9M.html[key]=null;
 SRV.api('/api/admin/mail/preview?kind='+encodeURIComponent(k)+'&lang='+L).then(r=>r.json()).then(j=>{R9M.html[key]=j;render()}).catch(()=>{R9M.html[key]={err:1};render()})}
function r9SendSample(all){if(R9M.busy)return;R9M.busy=1;render();SRV.api('/api/admin/mail/sample',{method:'POST',body:JSON.stringify(all?{all:1}:{kind:S.mail})})
 .then(r=>r.json()).then(j=>{R9M.busy=0;render();toast(j.ok?(all?t('r9.sentAll',{n:j.n,to:j.to}):t('r9.sent',{to:j.to})):t('r9.sendFail',{e:j.why&&j.why!=='other'?t('mailerr.'+j.why):(j.error&&t(j.error)!==j.error?t(j.error):String(j.error||'').slice(0,140))}))}).catch(e=>{R9M.busy=0;render();toast(t('r9.sendFail',{e:''}))})}
siteEmails=(function(prev){return function(){if(!MAILS.includes(S.mail))S.mail=MAILS[0];const L=S.mailL||S.L;const k=S.mail;r9MailPrev(k,L);const pv=R9M.html[k+'|'+L];
 const list=MAILS.map(m=>`<button class="mailitem ${m===k?'on':''}" onclick="S.mail='${m}';render()"><b>${t('mail.n.'+m)}</b><small>${t('mail.w.'+m)}${!r9MailOn(m)?` · ${t('r9.off')}`:R9_MUST.includes(m)?` · ${t('r9.must')}`:''}</small></button>`).join('');
 return dtop(t('side.emails'))+`<p class="small muted" style="margin-bottom:10px">${t('mail.lead')}</p><div class="r9emails" style="display:grid;grid-template-columns:280px 1fr;gap:14px;align-items:start">
  <div class="panel glass maillist" style="display:flex;flex-direction:column;gap:4px;padding:8px">${list}</div>
  <div class="panel glass"><div class="r9mailbar"><div class="seg">${['he','en'].map(x=>`<button class="${L===x?'on':''}" onclick="S.mailL='${x}';render()">${LANG_NAMES[x]}</button>`).join('')}</div>
   <button class="btn sm" ${R9M.busy?'disabled':''} onclick="r9SendSample(0)">${ms('send')}${t('r9.sendMe')}</button><button class="btn sm line" ${R9M.busy?'disabled':''} onclick="r9SendSample(1)">${ms('all_inbox')}${t('r9.sendAll')}</button></div>
   ${pv&&pv.sub?`<div class="small muted" style="margin:2px 0 8px"><b>${t('mail.subj')}:</b> <bdi>${esc(pv.sub)}</bdi></div>`:''}
   ${pv&&pv.html?`<iframe class="r9prev" sandbox="" title="${esc(t('mail.n.'+k))}" srcdoc="${esc(pv.html)}"></iframe>`:pv&&pv.err?`<p class="err">${t('r9.sendFail',{e:''})}</p>`:`<p class="small muted">…</p>`}
   <p class="small muted" style="margin-top:8px">${t('r9.prevReal')}</p></div></div>
`}})(siteEmails);  /* the "how emails go out" panel is gone */
(function(){const s=document.createElement('style');s.textContent=`.r9emails .mailitem{display:flex;flex-direction:column;align-items:flex-start;gap:2px;text-align:start;padding:10px 12px;border-radius:12px;border:1px solid transparent;background:transparent;color:inherit;cursor:pointer;font-family:inherit}
.r9emails .mailitem:hover{background:var(--soft)}.r9emails .mailitem.on{background:var(--soft);border-color:var(--primary)}.r9emails .mailitem small{color:var(--muted);font-size:12px}
@media(max-width:900px){.r9emails{grid-template-columns:1fr!important}}`;document.head.appendChild(s)})();

/* ---------------- about: the story, a day in the field, and who builds it ---------------- */
siteAbout=(function(prev){return function(){let h=prev();
 const day=`<section class="panel glass" style="margin-top:14px"><h2 class="abh">${t('about.dayT')}</h2><div class="r9day">${[1,2,3,4].map(n=>`<div><span class="n">${n}</span><b>${t('about.d'+n+'t')}</b><p>${t('about.d'+n)}</p></div>`).join('')}</div></section>`;
 const i=h.indexOf(`<section class="panel glass" style="margin-top:14px"><h2 class="abh">${t('about.what')}`);
 if(i>=0)h=h.slice(0,i)+day+h.slice(i);
 return h.replace('<dt>'+t('ab.by')+'</dt>','<dt>'+t('ab.by').replace(/-$/,'')+'</dt>')}})(siteAbout);

/* ---------------- linked public account, on the server: a real account with the password the person chose,
   and a real switch (a new session), not a change inside the page ---------------- */
Object.assign(I18N.he,{'acc.onlyOrg':'חשבון ציבורי מקשרים מתוך חשבון בארגון.','acc.nameUsed':'יש כבר מישהו עם השם הזה. אפשר להוסיף אות או שם משפחה.','acc.noLink':'החשבונות כבר לא מקושרים. צריך להתחבר מחדש.','srv.pwRule':'הסיסמה קצרה מדי או פשוטה מדי.','acc.switching':'עובר חשבון…'});
Object.assign(I18N.en,{'acc.onlyOrg':'A public account is linked from an organization account.','acc.nameUsed':'Someone already has this name. Add a letter or a last name.','acc.noLink':'The accounts are no longer linked. Sign in again.','srv.pwRule':'The password is too short or too simple.','acc.switching':'Switching account…'});
function r9Switch(id){toast(t('acc.switching'),-1000);return SRV.flush().then(()=>SRV.api('/api/account/switch',{method:'POST',body:JSON.stringify({to:id})})).then(r=>r.json()).then(j=>{
 if(!j.ok){toast(t(j.error));return}const onPost=new URLSearchParams(location.search).get('page')==='post';location.href=onPost?location.href:(typeof homeUrl==='function'?homeUrl():'/')})}
useAccount=function(id){if(!id||id===S.me)return;r9Switch(id)};
doLink=function(){document.querySelectorAll('.modal .err').forEach(e=>e.textContent='');document.querySelectorAll('.modal .bad').forEach(e=>e.classList.remove('bad'));
 let body;if(LK.tab==='have'){const w=$('lkU').value.trim(),pw=$('lkP').value;if(!w)return fe8('lkU',t('acc.needWho'));body={mode:'have',login:w,password:pw}}
 else{const n=$('lkN').value.trim(),m=$('lkM').value.trim(),p=$('lkP').value,p2=$('lkP2').value;if(n.length<2)return fe8('lkN',t('acc.needName'));
  if(!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(m))return fe8('lkM',t('acc.badMail'));if(p!==p2)return fe8('lkP2',t('acc.pwDiff'));body={mode:'new',name:n,email:m,password:p}}
 SRV.api('/api/account/link',{method:'POST',body:JSON.stringify(body)}).then(r=>r.json()).then(j=>{if(!j.ok){const msg=t(j.error)!==j.error?t(j.error):String(j.error||'');fe8(j.field&&$(j.field)?j.field:'lkP',msg);return}
  closeModal();r9Switch(j.id)}).catch(()=>fe8('lkP',t('srv.offline')));return false};
