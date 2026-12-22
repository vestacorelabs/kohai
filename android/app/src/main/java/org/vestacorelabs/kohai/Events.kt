package org.vestacorelabs.kohai

/** The activity log in words, the same texts as the site (generated from the site's I18N, ev.* and set.k.*). */
object Events {
    val HE: Map<String, String> = mapOf(
        "ev.accept" to "סימון תשובה שעבדה ב\"{x}\"",
        "ev.addTask" to "הוספת משימה ל{user}: {x}",
        "ev.approve" to "אישור ל{user}: \"{x}\"",
        "ev.assign" to "{user}: {role} ב{scope}",
        "ev.backup" to "נשמר גיבוי של המערכת בקובץ {x}",
        "ev.backupFail" to "הגיבוי נכשל: {x}",
        "ev.backupNow" to "הופעל גיבוי ידני מעמוד ההגדרות",
        "ev.backupDel" to "נמחק הגיבוי {x}",
        "ev.mailPassShown" to "הצגת הסיסמה של שרת המייל",
        "ev.signOutAll" to "חשבון נותק מכל המכשירים: {x}",
        "ev.sysReset" to "המערכת אופסה",
        "ev.sysResetStart" to "התחיל איפוס של המערכת",
        "ev.totpOff" to "כובתה אפליקציית האימות בחשבון",
        "ev.totpOn" to "הופעלה אפליקציית אימות בחשבון",
        "ev.block" to "חסימת הכניסה של {x}",
        "ev.catAdd" to "הוספת קטגוריה: {x}",
        "ev.catDel" to "מחיקת קטגוריה: {x}",
        "ev.catEdit" to "שינוי קטגוריה: {x}",
        "ev.catSet" to "העברה של {x} לקטגוריה {c}",
        "ev.change" to "עדכון: {k}",
        "ev.declined" to "סירוב להזמנה: {x}",
        "ev.del" to "מחיקה: \"{x}\"",
        "ev.denied" to "השרת לא אישר שינוי: {x}",
        "ev.drill" to "שמירת תרגול: {x}", "ev.drillSet" to "שיוך התרגול {x}", "ev.packLoad" to "טעינת חבילת התוכן {x}", "ev.packRemove" to "הסרת חבילת התוכן {x}", "ev.proxyZip" to "הורדו קובצי ההגדרה לפרוקסי", "ev.certOrg" to "השרת עבר לתעודה של הארגון ({x})", "ev.sample" to "נוסף או עודכן התוכן לדוגמה (מדריכים, תקלות ומסלול חפיפה)", "ev.sampleRm" to "התוכן לדוגמה הוסר",
        "ev.drillDel" to "מחיקת תרגול: {x}",
        "ev.drillTry" to "ניסיון בתרגול {x}: {n}",
        "ev.edit" to "עריכה: \"{x}\"",
        "ev.export" to "הורדת עותק של הנתונים: {x}",
        "ev.fixed" to "סימון שהתקלה נפתרה: {x}",
        "ev.incident" to "אירוע אבטחה נרשם",
        "ev.incidentDone" to "נרשם טיפול באירוע אבטחה",
        "ev.install" to "המערכת הותקנה בשרת",
        "ev.invite" to "נשלחה הזמנה ל{x}",
        "ev.join" to "הרשמה לרשת הציבורית: {x}",
        "ev.linked" to "הצטרפות לארגון: {x}",
        "ev.lock" to "החשבון \"{user}\" ננעל ל-15 דקות אחרי ניסיונות כניסה שנכשלו",
        "ev.login" to "כניסה לחשבון עם שם משתמש וסיסמה",
        "ev.loginFail" to "ניסיון כניסה שנכשל לחשבון \"{user}\"",
        "ev.logoAdd" to "הוספת לוגו למדבקות: {x}",
        "ev.logoRm" to "הסרת לוגו מהמדבקות: {x}",
        "ev.logout" to "יציאה מהחשבון",
        "ev.mailTest" to "נשלח מייל בדיקה לכתובת {x}",
        "ev.mentorSet" to "קביעת חונך ל{user}: {x}",
        "ev.mfaFail" to "הוזן קוד שגוי באימות הדו-שלבי",
        "ev.mfaSent" to "נשלח במייל קוד לאימות הדו-שלבי",
        "ev.offPub" to "עזיבת הארגון, עם החשבון הציבורי: {x}",
        "ev.org" to "שינוי הגדרות",
        "ev.orgSet" to "שינוי הגדרה: {x}",
        "ev.pathEdit" to "עריכת מסלול החפיפה ({n} פריטים)",
        "ev.permOff" to "{role}: הוסרה ההרשאה {perm}",
        "ev.permOn" to "{role}: נוספה ההרשאה {perm}",
        "ev.post" to "פרסום: \"{x}\"",
        "ev.postWait" to "שליחה לאישור: \"{x}\"",
        "ev.pubLink" to "קישור החשבון הציבורי {x}",
        "ev.pubUnlink" to "ניתוק החשבון הציבורי {x}",
        "ev.pw" to "הסיסמה של החשבון הוחלפה",
        "ev.quiz" to "תשובות נכונות של {user} בשאלות של \"{x}\" (ניסיון {n})",
        "ev.quizFail" to "טעויות בשאלות של {x}",
        "ev.read" to "קריאה: {p}{f}",
        "ev.region" to "שמירת האזור {x}",
        "ev.regionDel" to "מחיקת האזור {x}",
        "ev.reopen" to "פתיחה מחדש של התקלה: {x}",
        "ev.report" to "דיווח שלא מעודכן: {x}",
        "ev.reset" to "הסיסמה של {x} אופסה, ונשלחה לו סיסמה זמנית",
        "ev.restore" to "החזרה מסל המחזור: \"{x}\"",
        "ev.restoreStart" to "התחלת שחזור מגיבוי",
        "ev.restored" to "המערכת שוחזרה מגיבוי",
        "ev.return" to "החזרת משימה ל{user}: {x}",
        "ev.revOk" to "סימון שהפרסום תקין: {x}",
        "ev.revSent" to "החזרה לכותב לתיקון: {x} ({n})",
        "ev.review" to "אישור הפרסום \"{x}\"",
        "ev.role" to "שמירת ההרשאה {x}",
        "ev.roleDel" to "מחיקת ההרשאה {x}",
        "ev.selfDel" to "מחיקת חשבון על ידי בעל החשבון",
        "ev.startPath" to "התחלת חפיפה ל{user}",
        "ev.sticker" to "יצירת מדבקת QR: {x}",
        "ev.stopPath" to "עצירת החפיפה של {user}",
        "ev.task" to "משימה שהסתיימה: {user}, \"{x}\"",
        "ev.toOrg" to "מעבר לחשבון בארגון: {x}",
        "ev.toPub" to "מעבר לחשבון הציבורי: {x}",
        "ev.unassign" to "{user}: הוסרה ההרשאה {role} ב{scope}",
        "ev.unblock" to "החזרת הכניסה של {x}",
        "ev.unit" to "שמירת היחידה {x}",
        "ev.unitDel" to "מחיקת היחידה {x}",
        "ev.userAdd" to "הוספת {x}",
        "ev.userEdit" to "עריכת הפרטים של {x}",
        "ev.verified" to "אישור המייל",
        "ev.video" to "העלאת סרטון: {x}",
        "set.k.answering" to "תשובות",
        "set.k.backupHour" to "שעת הגיבוי",
        "set.k.backupKeep" to "מספר עותקי הגיבוי",
        "set.k.backupMedia" to "גיבוי הקבצים",
        "set.k.backupWhen" to "תדירות הגיבוי",
        "set.k.chkIp" to "בדיקת IP",
        "set.k.chkPhone" to "בדיקת טלפונים",
        "set.k.chkPw" to "בדיקת סיסמאות",
        "set.k.comments" to "תגובות",
        "set.k.delContent" to "פרסומים של חשבון שנמחק",
        "set.k.digestDay" to "יום הסיכום השבועי",
        "set.k.digestHour" to "שעת הסיכום",
        "set.k.drillShow" to "הצגת התשובות בתרגול",
        "set.k.experts" to "מי מכיר הכי טוב",
        "set.k.gapsTo" to "מי מקבל את רשימת החיפושים",
        "set.k.idleH" to "ניתוק אחרי חוסר פעילות",
        "set.k.lang" to "שפת ברירת מחדל",
        "set.k.lockMin" to "משך נעילה",
        "set.k.lockN" to "נעילת כניסה",
        "set.k.logDays" to "שמירת יומן",
        "set.k.mailCap" to "מיילים מיידיים ביום",
        "set.k.mailDef" to "ברירת המחדל למיילים",
        "set.k.mailOn" to "אילו מיילים לשלוח",
        "set.k.mentorApprove" to "אישור חונך",
        "set.k.mfa" to "אימות דו-שלבי",
        "set.k.orgShow" to "שם הארגון בציבורי",
        "set.k.pubBrowse" to "גלישה ברשת הציבורית",
        "set.k.pubPost" to "פרסום ברשת הציבורית",
        "set.k.pubUrl" to "כתובת השרת הציבורי",
        "set.k.pwMin" to "אורך סיסמה",
        "set.k.rateLevel" to "הגבלת בקשות",
        "set.k.rememberD" to "משך \"להישאר מחובר\"",
        "set.k.review" to "אישור פרסומים",
        "set.k.selfDelete" to "מחיקת חשבון לבד",
        "set.k.theme" to "ערכת ברירת מחדל",
        "set.k.vidMaxMb" to "גודל מרבי לסרטון",
        "set.k.vidMaxMin" to "אורך מרבי לסרטון",
        "set.k.vidQ" to "איכות הסרטונים",
        "set.k.vis" to "מי קורא פרסום חדש",
        "set.k.votes" to "הצבעות",
        "set.k.ytOn" to "סרטונים מ-YouTube"
    )
    val EN: Map<String, String> = mapOf(
        "ev.accept" to "Answer accepted on “{x}”",
        "ev.addTask" to "Added task for {user}: {x}",
        "ev.approve" to "Approved “{x}” for {user}",
        "ev.assign" to "{user}: {role} in {scope}",
        "ev.backup" to "A backup of the system was saved as {x}",
        "ev.backupFail" to "The backup failed: {x}",
        "ev.backupNow" to "A backup was started by hand from the settings",
        "ev.backupDel" to "The backup {x} was deleted",
        "ev.mailPassShown" to "The mail server password was shown",
        "ev.signOutAll" to "An account was signed out of every device: {x}",
        "ev.sysReset" to "The system was reset",
        "ev.sysResetStart" to "A reset of the system started",
        "ev.totpOff" to "The authenticator app was turned off for the account",
        "ev.totpOn" to "An authenticator app was turned on for the account",
        "ev.block" to "Blocked {x}",
        "ev.catAdd" to "Added a category: {x}",
        "ev.catDel" to "Deleted a category: {x}",
        "ev.catEdit" to "Changed a category: {x}",
        "ev.catSet" to "Moved {x} to {c}",
        "ev.change" to "Updated: {k}",
        "ev.declined" to "{x} declined the invitation",
        "ev.del" to "Deleted “{x}”",
        "ev.denied" to "The server refused a change: {x}",
        "ev.drill" to "Saved a practice set: {x}", "ev.drillSet" to "Assigned the practice set {x}", "ev.packLoad" to "Loaded the content pack {x}", "ev.packRemove" to "Removed the content pack {x}", "ev.proxyZip" to "The proxy setup files were downloaded", "ev.certOrg" to "The server moved to the organization's certificate ({x})", "ev.sample" to "The sample content was added or updated (guides, issues and an onboarding path)", "ev.sampleRm" to "The sample content was removed",
        "ev.drillDel" to "Deleted a practice set: {x}",
        "ev.drillTry" to "Tried the practice set {x}: {n}",
        "ev.edit" to "Edited “{x}”",
        "ev.export" to "{x} downloaded a copy of their data",
        "ev.fixed" to "Marked an issue as fixed: {x}",
        "ev.incident" to "A security event was recorded",
        "ev.incidentDone" to "Handling of a security event was recorded",
        "ev.install" to "The system was installed on the server",
        "ev.invite" to "Invited {x} to join",
        "ev.join" to "{x} joined the public network",
        "ev.linked" to "{x} joined the organization",
        "ev.lock" to "The account \"{user}\" was locked for 15 minutes after failed sign-ins",
        "ev.login" to "Signed in with username and password",
        "ev.loginFail" to "A failed sign-in to the account \"{user}\"",
        "ev.logoAdd" to "Added a sticker logo: {x}",
        "ev.logoRm" to "Removed a sticker logo: {x}",
        "ev.logout" to "Signed out of the account",
        "ev.mailTest" to "A test email was sent to {x}",
        "ev.mentorSet" to "Mentor for {user}: {x}",
        "ev.mfaFail" to "A wrong code was entered in the two-step sign-in",
        "ev.mfaSent" to "A two-step sign-in code was sent by email",
        "ev.offPub" to "{x} left the organization and kept a public account",
        "ev.org" to "Changed settings",
        "ev.orgSet" to "Changed setting: {x}",
        "ev.pathEdit" to "The path was edited: {n} items",
        "ev.permOff" to "{role}: removed {perm}",
        "ev.permOn" to "{role}: added {perm}",
        "ev.post" to "Published “{x}”",
        "ev.postWait" to "Sent “{x}” for review",
        "ev.pubLink" to "Linked the public account {x}",
        "ev.pubUnlink" to "Unlinked the public account {x}",
        "ev.pw" to "The account password was changed",
        "ev.quiz" to "{user} passed the questions on “{x}” on try {n}",
        "ev.quizFail" to "Quiz not passed: {x}",
        "ev.read" to "Read: {p}{f}",
        "ev.region" to "Saved region {x}",
        "ev.regionDel" to "Deleted region {x}",
        "ev.reopen" to "Reopened an issue: {x}",
        "ev.report" to "Reported as out of date: {x}",
        "ev.reset" to "The password of {x} was reset, and a temporary one was sent",
        "ev.restore" to "Restored “{x}” from the trash",
        "ev.restoreStart" to "A restore from a backup started",
        "ev.restored" to "The system was restored from a backup",
        "ev.return" to "Returned task to {user}: {x}",
        "ev.revOk" to "Closed a check as fine: {x}",
        "ev.revSent" to "Sent back to the writer: {x} ({n})",
        "ev.review" to "Approved post “{x}”",
        "ev.role" to "Saved role {x}",
        "ev.roleDel" to "Deleted role {x}",
        "ev.selfDel" to "An account was deleted by its owner",
        "ev.startPath" to "Started onboarding for {user}",
        "ev.sticker" to "Made a QR sticker: {x}",
        "ev.stopPath" to "Stopped onboarding for {user}",
        "ev.task" to "{user} finished “{x}”",
        "ev.toOrg" to "Moved to the organization account {x}",
        "ev.toPub" to "Moved to the public account {x}",
        "ev.unassign" to "{user}: removed {role} in {scope}",
        "ev.unblock" to "Unblocked {x}",
        "ev.unit" to "Saved unit {x}",
        "ev.unitDel" to "Deleted unit {x}",
        "ev.userAdd" to "Added {x}",
        "ev.userEdit" to "Edited {x}",
        "ev.verified" to "Confirmed the email",
        "ev.video" to "Video uploaded: {x}",
        "set.k.answering" to "answers",
        "set.k.backupHour" to "backup hour",
        "set.k.backupKeep" to "backup copies",
        "set.k.backupMedia" to "backing up files",
        "set.k.backupWhen" to "backup frequency",
        "set.k.chkIp" to "IP check",
        "set.k.chkPhone" to "phone check",
        "set.k.chkPw" to "password check",
        "set.k.comments" to "comments",
        "set.k.delContent" to "posts of a deleted account",
        "set.k.digestDay" to "weekly summary day",
        "set.k.digestHour" to "summary hour",
        "set.k.drillShow" to "showing answers in practice",
        "set.k.experts" to "who knows best",
        "set.k.gapsTo" to "who gets the list of searches",
        "set.k.idleH" to "sign out after no activity",
        "set.k.lang" to "default language",
        "set.k.lockMin" to "lock length",
        "set.k.lockN" to "sign-in lock",
        "set.k.logDays" to "log retention",
        "set.k.mailCap" to "instant emails per day",
        "set.k.mailDef" to "default for emails",
        "set.k.mailOn" to "which emails to send",
        "set.k.mentorApprove" to "mentor approval",
        "set.k.mfa" to "two-step sign-in",
        "set.k.orgShow" to "organization name in public",
        "set.k.pubBrowse" to "public browsing",
        "set.k.pubPost" to "public posting",
        "set.k.pubUrl" to "public server address",
        "set.k.pwMin" to "password length",
        "set.k.rateLevel" to "request limits",
        "set.k.rememberD" to "\"stay signed in\" length",
        "set.k.review" to "post review",
        "set.k.selfDelete" to "deleting one's own account",
        "set.k.theme" to "default theme",
        "set.k.vidMaxMb" to "largest video",
        "set.k.vidMaxMin" to "longest video",
        "set.k.vidQ" to "video quality",
        "set.k.vis" to "post visibility",
        "set.k.votes" to "votes",
        "set.k.ytOn" to "YouTube videos"
    )

    val HE2: Map<String, String> = mapOf(
        "part.answers" to "תשובות",
        "part.accept" to "תשובה שעבדה",
        "part.paths" to "מסלולי חפיפה",
        "part.reviews" to "בדיקת תשובות",
        "part.pextra" to "פריטים אישיים בחפיפה",
        "r9.trashOut" to "החזרה מסל המחזור",
        "part.assign" to "תפקידים",
        "part.cats" to "קטגוריות",
        "part.comments" to "תגובות",
        "part.extra" to "פרסומים",
        "part.logos" to "לוגואים למדבקות",
        "part.mentor" to "חונכים",
        "part.onboard" to "חפיפה",
        "part.org" to "הגדרות הארגון",
        "part.over" to "עריכת פרסום",
        "part.path" to "מסלול החפיפה",
        "part.pcat" to "קטגוריה של פרסום",
        "part.pnotes" to "משימות חפיפה",
        "part.regions" to "אזורים",
        "part.roles" to "הגדרות תפקידים",
        "part.trash" to "סל המחזור",
        "part.units" to "יחידות",
        "part.users" to "אנשים",
        "r9.op.add" to "הוספת",
        "r9.op.change" to "עדכון",
        "r9.op.del" to "מחיקת",
        "r9.op.edit" to "עריכת",
        "r9.op.quiz" to "בוחן:",
        "r9.op.remove" to "מחיקת",
        "r9.steps" to "סימן שלבים במדריכים"
    )
    val EN2: Map<String, String> = mapOf(
        "part.answers" to "answers",
        "part.accept" to "the answer that worked",
        "part.paths" to "onboarding paths",
        "part.reviews" to "answer checks",
        "part.pextra" to "personal onboarding items",
        "r9.trashOut" to "Restored from the recycle bin",
        "part.assign" to "roles",
        "part.cats" to "categories",
        "part.comments" to "comments",
        "part.extra" to "posts",
        "part.logos" to "sticker logos",
        "part.mentor" to "mentors",
        "part.onboard" to "onboarding",
        "part.org" to "organization settings",
        "part.over" to "post edit",
        "part.path" to "onboarding path",
        "part.pcat" to "post category",
        "part.pnotes" to "onboarding tasks",
        "part.regions" to "regions",
        "part.roles" to "role definitions",
        "part.trash" to "trash",
        "part.units" to "units",
        "part.users" to "people",
        "r9.op.add" to "Added",
        "r9.op.change" to "Updated",
        "r9.op.del" to "Deleted",
        "r9.op.edit" to "Edited",
        "r9.op.quiz" to "Took a quiz in",
        "r9.op.remove" to "Removed",
        "r9.steps" to "Marked steps in guides"
    )

    /** "ev.login" with its vars -> "Signed in"; a key without a text shows nothing rather than the code. */
    fun text(key: String, vars: org.json.JSONObject?, he: Boolean): String {
        val m = if (he) HE else EN
        if (key == "ev.change") return change(vars, he)
        var s = m[key] ?: (if (he) EN[key] else null) ?: return ""
        vars?.keys()?.forEach { n ->
            var v = vars.optString(n)
            if (n == "x" && key == "ev.denied") v = denied(v, he)
            // the setting's name in the reader's language (scan: it stayed in the language of whoever changed it)
            if (n == "x" && key == "ev.orgSet") { val xk = vars.optString("xk"); if (xk.isNotEmpty()) T.get("s.$xk").takeIf { !it.startsWith("s.") }?.let { v = it } }
            // a task's name in the reader's language: the site keeps it in both (xl) on approve, finish, return, quiz
            if (n == "x") vars.optJSONObject("xl")?.optString(if (he) "he" else "en")?.takeIf { it.isNotEmpty() }?.let { v = it }
            if (n == "xk" || n == "xl") return@forEach
            if (n == "x" && key == "ev.set") v = v.split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ") { c -> m["set.k.$c"] ?: c }
            s = s.replace("{$n}", v)
        }
        s = s.replace(Regex("\\{[a-z]+\\}"), "").replace(Regex("\\s+"), " ").trim()
        if (key == "ev.drill") s += drillDiff(vars, he)
        return s
    }

    /** What a practice save changed, in short, as the site words it (r9DrillDiff
     *  "changed answers: what changed in which practice"). */
    private fun drillDiff(v: org.json.JSONObject?, he: Boolean): String {
        v ?: return ""
        val o = ArrayList<String>()
        if (v.optInt("new") == 1) o.add(if (he) "חדש" else "new")
        listOf("na" to (if (he) "נוספו {n} שאלות" else "{n} questions added"), "nd" to (if (he) "נמחקו {n} שאלות" else "{n} questions removed"),
            "ne" to (if (he) "שונו {n} שאלות" else "{n} questions changed"), "nk" to (if (he) "שונו {n} תשובות" else "{n} answers changed"))
            .forEach { (k, w) -> v.optInt(k).takeIf { it > 0 }?.let { o.add(w.replace("{n}", "$it")) } }
        v.optString("was").takeIf { it.isNotBlank() }?.let { o.add((if (he) "השם הקודם: " else "before: ") + it) }
        return if (o.isEmpty()) "" else " \u00b7 " + o.joinToString(", ")
    }

    private val W_HE = mapOf("answers" to "תשובה", "comments" to "תגובה", "extra" to "פרסום", "users" to "פרטי עובד", "org" to "הגדרות הארגון",
        "units" to "יחידה", "paths" to "מסלול חפיפה", "drills" to "תרגול", "onboard" to "חפיפה", "reviews" to "בדיקת תשובות", "dreview" to "בדיקת תשובות",
        "trash" to "סל המחזור", "path" to "מסלול החפיפה", "assign" to "הרשאות", "mentor" to "חונכות", "drillres" to "תוצאות תרגול", "cats" to "קטגוריות",
        "roles" to "הגדרות תפקידים", "regions" to "אזורים")
    private val W_EN = mapOf("answers" to "an answer", "comments" to "a comment", "extra" to "a post", "users" to "the details of a person",
        "org" to "the organization settings", "units" to "a unit", "paths" to "an onboarding path", "drills" to "practice", "onboard" to "onboarding",
        "reviews" to "answer checks", "dreview" to "answer checks", "trash" to "the recycle bin", "path" to "the onboarding path", "assign" to "permissions",
        "mentor" to "mentoring", "drillres" to "practice results", "cats" to "categories", "roles" to "role settings", "regions" to "regions")

    /** What the server refused, in words, like the site's log (client/phone_block.js fixDenied). */
    private fun denied(x: String, he: Boolean): String {
        val w = if (he) W_HE else W_EN
        val m = if (he) HE else EN
        return x.split(Regex("[,\\s]+")).filter { it.isNotEmpty() }.map { c ->
            when {
                c == "path:ref" -> if (he) "פריט קריאה צריך להפנות לפרסום שכל הארגון יכול לקרוא." else "A reading item must point to a post the whole organization sees."
                c == "path:perm" -> if (he) "רק מנהל מערכת או עורך של כל הארגון יכולים לבנות את המסלול." else "Only a system admin or an editor of the whole organization builds the path."
                c.startsWith("code:") -> { val a = Regex("^code:([A-Za-z]+)").find(c)?.groupValues?.get(1) ?: ""; (if (he) "קוד בתוך " else "code in ") + (w[a] ?: if (he) "שדה טקסט" else "a text field") }
                // never a raw code in the log
                c.endsWith(":type") -> { val p = w[c.substringBefore(":")] ?: if (he) "הנתונים" else "the data"; if (he) "נתונים בצורה לא נכונה ב$p" else "data in the wrong form in $p" }
                // the reasons the site writes in words (fix_block.js fixDenied), never the code
                c == "org:mfaNoMail" -> T["s.srv.mfaNoMail"]
                c == "org:pwMin" -> T["s.srv.pwMin8"]
                c == "yt:off" -> T["s.fix.ytOff"]
                c.startsWith("org:") -> m["set.k." + c.removePrefix("org:")] ?: c.removePrefix("org:").let { r -> if (Regex("^[A-Za-z0-9]+$").matches(r)) (if (he) "שינוי בהגדרות הארגון" else "a change to the organization settings") else r }
                else -> { val p = w[c.substringBefore(":")] ?: if (he) "הנתונים" else "the data"; if (he) "שינוי ב$p בלי הרשאה" else "a change to $p without permission" }
            }
        }.distinct().joinToString(", ")
    }

    // what changed in a person, as the site says it (public_block.js: "עדכון אנשים: דנה: דנה" was not clear)
    private val F_HE = mapOf("display" to "שם", "email" to "מייל", "phone" to "טלפון", "units" to "יחידות", "region" to "אזור",
        "job" to "תפקיד", "role" to "תואר", "blocked" to "השבתה", "mustChange" to "סיסמה זמנית", "username" to "שם משתמש",
        "company" to "חברה", "field" to "תחום", "priv" to "פרטיות", "verified" to "אישור מייל", "mfa" to "אימות דו-שלבי")
    private val F_EN = mapOf("display" to "name", "email" to "email", "phone" to "phone", "units" to "units", "region" to "region",
        "job" to "job", "role" to "title", "blocked" to "disabled", "mustChange" to "temporary password", "username" to "username",
        "company" to "company", "field" to "field", "priv" to "privacy", "verified" to "email confirmed", "mfa" to "two-step sign-in")

    /** A person's own profile: "Profile updated (privacy)"; someone else's: "Details of Dana updated (phone)". */
    private fun person(vars: org.json.JSONObject, he: Boolean): String {
        val fm = if (he) F_HE else F_EN
        val fa = vars.optJSONArray("f")
        val f = (0 until (fa?.length() ?: 0)).map { i -> fa!!.optString(i) }.map { x ->
            if (x == "role" && Repo.isPublic) fm["job"]!! else fm[x] ?: if (he) "פרטים" else "details"
        }.distinct()
        val id = vars.optString("id")
        val n = Repo.list("users").firstOrNull { it.optString("id") == id }?.optString("display")?.takeIf { it.isNotBlank() }
            ?: vars.optString("t")
        val head = if (vars.optInt("me") == 1) (if (he) "עדכון הפרופיל" else "Profile updated")
            else if (he) "עדכון הפרטים של \u2068$n\u2069" else "Details of \u2068$n\u2069 updated"
        return head + if (f.isNotEmpty()) " (${f.joinToString(", ")})" else ""
    }

    /** "ev.change" as the site words it (r9LogText): "Updated the onboarding path", not "Updated: path". */
    private fun change(vars: org.json.JSONObject?, he: Boolean): String {
        val m2 = if (he) HE2 else EN2
        val k = vars?.optString("k") ?: ""
        if (k == "steps") return m2["r9.steps"] ?: k
        if (k == "trash" && vars?.optString("op") in setOf("remove", "del")) return m2["r9.trashOut"] ?: k
        if (k == "users" && vars?.optString("op") == "change") return person(vars, he)
        val part = m2["part.$k"] ?: if (he) "נתונים" else "data"
        val op = vars?.optString("op")?.let { m2["r9.op.$it"] } ?: ""
        // on which post, and what was written, in short (the site shows the title too
        // "comments: say what was commented on which post")
        val id = vars?.optString("id").orEmpty()
        val title = vars?.optString("t")?.takeIf { it.isNotBlank() }
            ?: Repo.post(id)?.optString("title")?.takeIf { it.isNotBlank() }
        val said = vars?.optString("x")?.takeIf { it.isNotBlank() }
        return (if (op.isNotEmpty()) "$op " else (m2["r9.op.change"]?.let { "$it " } ?: "")) + part +
            (title?.let { ": \u2068$it\u2069" } ?: "") + (said?.let { " \u00b7 \u201c$it\u201d" } ?: "")
    }
}
