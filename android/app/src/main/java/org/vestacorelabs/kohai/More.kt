package org.vestacorelabs.kohai

/** Texts of the screens added, in Hebrew and English (the first ones are in Strings.kt). */
object More {
    val HE = mapOf(
        "log.pathOf" to "מסלול החפיפה של {x}",
        "bt.big" to "טקסט גדול ושחור", "bt.bigH" to "למדפסת מדבקות תרמית שמדפיסים אליה מחלון ההדפסה. בהדפסה ישר בבלוטות' זה תמיד כך.",
        "bt.t" to "ישר למדפסת תרמית, בבלוטות'", "bt.go" to "בחירת מדפסת והדפסה", "bt.pick" to "המכשירים המוצמדים לטלפון",
        "bt.h" to "מדפסת קבלות או מדבקות קטנה שכבר מוצמדת לטלפון. רוב המדפסות התרמיות מבינות את הפקודה. מדפסות עם שפה משלהן, כמו Niimbot, Brother ו-Zebra, מדפיסים מחלון ההדפסה או מהאפליקציה שלהן.",
        "bt.none" to "אין מכשיר מוצמד. מצמידים את המדפסת בהגדרות הבלוטות' של הטלפון, וחוזרים לכאן.", "bt.settings" to "הגדרות הבלוטות'",
        "bt.off" to "הבלוטות' בטלפון כבוי. מדליקים אותו ומנסים שוב.", "bt.no" to "בטלפון הזה אין בלוטות'.",
        "bt.denied" to "בלי ההרשאה \"מכשירים בקרבת מקום\" האפליקציה לא רואה את המדפסות המוצמדות.",
        "bt.connect" to "המדפסת לא ענתה. בודקים שהיא דלוקה וקרובה, ומנסים שוב.", "bt.window" to "חלון ההדפסה של הטלפון",
        "bt.windowH" to "לכל מדפסת שמותקנת בטלפון, ברשת או בבלוטות'. המדבקה מודפסת ברוחב שנבחר.",
        "refused.t" to "הפרסום לא נשלח", "refused.fix" to "תיקון ושליחה", "refused.drop" to "ויתור על הפרסום",
        "new.tags" to "תגיות", "x.search" to "חיפוש", "path.left1" to "נשאר פריט אחד",
        "must.new" to "בוחרים עכשיו סיסמה חדשה.", "post.noViewer" to "אין בטלפון אפליקציה שפותחת קובץ כזה.",
        "post.acceptGo" to "זו התשובה שעבדה", "post.unaccept" to "ביטול הסימון",
        "set.more" to "עוד הגדרות", "set.moreH" to "הגדרות שמשנים לעתים רחוקות. כל אחת נפתחת כאן, בעמוד של האתר, בלי לצאת מהאפליקציה ובלי להיכנס שוב.",
        "x.gallery" to "מהגלריה", "x.save" to "שמירה", "x.saved" to "נשמר", "x.remove" to "הסרה", "x.pick" to "בחירה",
        "con.t" to "חיבור האפליקציה", "con.server" to "הטלפון הזה מחובר לשרת", "con.other" to "חיבור טלפון נוסף",
        "pv.t" to "הודעת פרטיות", "pv.who" to "מי אחראי", "pv.contact" to "פניות על המידע שלך", "pv.must" to "האם חובה למסור",
        "pv.dutyDef" to "החוק לא מחייב למסור את המידע. בלי שם, שם משתמש ומייל אי אפשר לפתוח חשבון במערכת.",
        "pv.fallback" to "אם לא נקבע איש קשר, הפניות מגיעות למנהל המערכת.", "pv.full" to "מדיניות הפרטיות המלאה",
        "pv.loading" to "טוען את הודעת הפרטיות…", "pv.off" to "אין חיבור לשרת. הפרטים של מי שאחראי על המידע יופיעו כשיהיה חיבור.",
        "con.otherH" to "בטלפון השני פותחים את Kohai, בוחרים \"סריקת קוד QR\" וסורקים את הקוד הזה. השרת והתעודה עוברים בבת אחת.",
    )
    val EN = mapOf(
        "log.pathOf" to "the onboarding path of {x}",
        "bt.big" to "Big black text", "bt.bigH" to "For a thermal label printer you print to from the print window. Printing straight over Bluetooth always uses it.",
        "bt.t" to "Straight to a thermal printer, over Bluetooth", "bt.go" to "Choose a printer and print", "bt.pick" to "Devices paired with this phone",
        "bt.h" to "A small receipt or label printer that is already paired with the phone. Most thermal printers understand the command. Brands with their own language, such as Niimbot, Brother and Zebra, print through the print window or their own app.",
        "bt.none" to "No paired device. Pair the printer in the phone's Bluetooth settings, then come back here.", "bt.settings" to "Bluetooth settings",
        "bt.off" to "Bluetooth is off on this phone. Turn it on and try again.", "bt.no" to "This phone has no Bluetooth.",
        "bt.denied" to "Without the \"Nearby devices\" permission the app cannot see the paired printers.",
        "bt.connect" to "The printer did not answer. Check that it is on and close by, then try again.", "bt.window" to "The phone's print window",
        "bt.windowH" to "For any printer set up on the phone, on the network or over Bluetooth. The sticker prints at the chosen width.",
        "refused.t" to "This post was not sent", "refused.fix" to "Fix and send", "refused.drop" to "Discard the post",
        "new.tags" to "Tags", "x.search" to "Search", "path.left1" to "1 item left",
        "must.new" to "Choose a new password now.", "post.noViewer" to "No app on this phone opens this kind of file.",
        "post.acceptGo" to "This is the answer that worked", "post.unaccept" to "Remove the mark",
        "set.more" to "More settings", "set.moreH" to "Settings changed rarely. Each opens here, on the site's page, without leaving the app or signing in again.",
        "x.gallery" to "From the gallery", "x.save" to "Save", "x.saved" to "Saved", "x.remove" to "Remove", "x.pick" to "Choose",
        "con.t" to "Connecting the app", "con.server" to "This phone is connected to the server", "con.other" to "Connect another phone",
        "pv.t" to "Privacy notice", "pv.who" to "Who is responsible", "pv.contact" to "Requests about your data", "pv.must" to "Is giving the data required",
        "pv.dutyDef" to "No law requires you to give this data. Without a name, a username and an email, an account cannot be opened.",
        "pv.fallback" to "Until a contact is set, requests go to the system administrator.", "pv.full" to "Full privacy policy",
        "pv.loading" to "Loading the privacy notice…", "pv.off" to "No connection to the server. Who is responsible for the data shows once there is a connection.",
        "con.otherH" to "On the other phone, open Kohai, choose \"Scan a QR code\" and scan this code. The server and its certificate come over in one step.",
    )
}

/** The privacy notice, the same sections and words as on the site (gd.notice and pv.*), drawn by the app itself. */
object PrivacyText {
    val HE = listOf(
        "מה נשמר" to "שם, שם משתמש, מייל, תפקיד, חברה ותחום, תמונות שהעלית, פרסומים, תשובות, תגובות, הצבעות, התקדמות בחפיפה, ויומן של כניסות ושינויים.",
        "למה" to "כדי להציג פרסומים ומי כתב אותם, לנהל חפיפה ולהגן על החשבונות.",
        "מי רואה" to "בארגון: מי שבארגון שלך. ברשת הציבורית: רק מה שבחרת בחשבון הציבורי.",
        "לכמה זמן" to "כל עוד החשבון קיים. יומן הפעולות נשמר לתקופה שהארגון קבע. אחרי מחיקת חשבון, הפרסומים נשארים בלי שם או נמחקים, לפי הגדרות הארגון.",
        "איפה" to "החשבון הארגוני בשרת של הארגון. החשבון הציבורי, אם יש, בשרת של הרשת הציבורית. השרתים לא מעבירים מידע ביניהם.",
        "הזכויות שלך" to "לקבל עותק של המידע, לתקן אותו ולמחוק את החשבון, מתוך הפרופיל תחת \"הגדרות\".",
    )
    val EN = listOf(
        "What is kept" to "Name, user name, email, job title, company and field, photos you uploaded, posts, answers, comments, votes, onboarding progress, and a log of sign-ins and changes.",
        "Why" to "To show posts and who wrote them, run onboarding and protect the accounts.",
        "Who sees it" to "In the organization: people in your organization. In the public network: only what you chose in the public account.",
        "For how long" to "As long as the account exists. The action log is kept for the period the organization set. After an account is deleted, its posts stay without a name or are deleted, by the organization settings.",
        "Where" to "The organization account is on the organization server. The public account, if there is one, is on the public network’s own server. The servers do not pass data between them.",
        "Your rights" to "Get a copy of your data, correct it and delete the account, from your profile under “Settings”.",
    )
}
