package org.vestacorelabs.kohai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * The texts of the app, in Hebrew and English. The language is the one the person chose in Kohai
 * (lang: he, en, or device), as on the site, so the app and the site always speak the same language.
 */
object T {
    /** A state, so a new language turns the whole app around at once: right to left in Hebrew, left to right in English. */
    /** Before signing in (or for an account with no language yet): the phone's language. */
    private fun phone() = if (java.util.Locale.getDefault().language in setOf("he", "iw")) "he" else "en"
    /** The last account's language when one signed in on this phone before (kept in Prefs), otherwise the phone's. */
    private fun kept(): String = try { Prefs(KohaiApp.ctx).lang.takeIf { it == "he" || it == "en" } } catch (e: Exception) { null } ?: phone()
    var lang by mutableStateOf(kept())

    /** English until the person chooses Hebrew in the profile. The organization does not set a language (a project rule. */
    fun follow(userLang: String?) {
        val was = lang
        lang = when (userLang) { "he" -> "he"; "en" -> "en"; else -> kept() }
        if (userLang == "he" || userLang == "en") try { Prefs(KohaiApp.ctx).lang = userLang } catch (e: Exception) {}
        // the notification channels' names in the phone's settings follow the language too: creating a channel again
        // with the same id renames it and keeps what the person set for it
        if (lang != was) try { Notes.channels(KohaiApp.ctx) } catch (e: Exception) {}
    }

    /** The language picked on the sign-in screen, saved to the account once it signs in.
     *  */
    var picked: String? = null

    val rtl get() = lang == "he"

    /** A deleted account's posts keep the name in the language of whoever deleted it; shown in the reader's language. */
    fun who(n: String): String = if (n == "Deleted user" || n == "משתמש שנמחק") (if (lang == "he") "משתמש שנמחק" else "Deleted user") else n

    /** A server code in words: the code itself, then shorter forms of it ("users:pwlen:short" → "users:pwlen"),
     *  as the app's or the site's text; a code with no text says the action did not go through, without the code. */
    fun words(code: String): String {
        val c = code.trim()
        if (c.isEmpty() || c == "http0") return this["srv.off"]
        val tries = buildList {
            add(c); add(c.substringBefore("|"))
            val p = c.substringBefore("|").split(":"); for (n in p.size - 1 downTo 1) add(p.take(n).joinToString(":"))
            if (c.startsWith("org:")) add("srv.orgBad")
        }.distinct()
        for (t in tries) for (k in listOf(t, "s.$t")) { val w = this[k]; if (w != k) return w }
        return this[if (c.startsWith("http5")) "err.server" else "err.generic"]
    }

    operator fun get(k: String, vararg v: Pair<String, Any?>): String {
        // one answer, one post: said as the site says it (text_block.js wraps t() the same way), not "1 answers"
        if (v.size == 1 && v[0].first == "n" && v[0].second?.toString() == "1") when (k) {
            "s.p.answers" -> return if (lang == "he") "תשובה אחת" else "1 answer"
            "s.p.moreBy", "s.u.posts", "s.cat.posts", "s.tags.uses" -> return if (lang == "he") "פרסום אחד" else "1 post"
        }
        // a public network has no units, onboarding or employees: its own words first, as on the site
        val pk = k.removePrefix("s.")
        var s = (if (Repo.isPublic) (if (lang == "he") PUB_HE[pk] ?: PubText.HE[pk] else PUB_EN[pk] ?: PubText.EN[pk]) else null) ?: (if (lang == "he") HE[k] ?: More.HE[k] ?: SiteText.HE[k] else EN[k] ?: More.EN[k] ?: SiteText.EN[k]) ?: EN[k] ?: More.EN[k] ?: SiteText.EN[k] ?: k
        v.forEach { (a, b) -> s = s.replace("{$a}", b?.toString() ?: "") }
        if (lang == "he" && v.isNotEmpty()) s = dual(s)
        return if ((s.contains("1 ") || s.endsWith("1")) && v.any { it.second?.toString() == "1" }) one(s, lang == "he") else s
    }

    // One of a thing is said in the singular, as on the site (public_block.js, r39One): "1 step found", not "1 steps found"
    private val ONE_EN = mapOf("steps" to "step", "calls" to "call", "posts" to "post", "answers" to "answer", "comments" to "comment",
        "guides" to "guide", "issues" to "issue", "items" to "item", "questions" to "question", "photos" to "photo",
        "videos" to "video", "pages" to "page", "times" to "time", "days" to "day", "hours" to "hour",
        "minutes" to "minute", "weeks" to "week", "months" to "month", "tries" to "try", "updates" to "update",
        "notifications" to "notification", "searches" to "search", "mistakes" to "mistake", "links" to "link", "emails" to "email",
        "paths" to "path", "tabs" to "tab", "tasks" to "task",
        "people" to "person", "attempts" to "attempt", "jobs" to "job", "seconds" to "second", "characters" to "character")
    private val ONE_HE = mapOf("שלבים" to "שלב אחד", "שיחות" to "שיחה אחת", "פרסומים" to "פרסום אחד", "תשובות" to "תשובה אחת", "תגובות" to "תגובה אחת",
        "מדריכים" to "מדריך אחד", "שאלות" to "שאלה אחת", "תמונות" to "תמונה אחת", "סרטונים" to "סרטון אחד", "עמודים" to "עמוד אחד",
        "פעמים" to "פעם אחת", "פריטים" to "פריט אחד", "מסלולים" to "מסלול אחד", "עדכונים" to "עדכון אחד", "התראות" to "התראה אחת",
        "טעויות" to "טעות אחת",
        "שניות" to "שנייה אחת", "עובדים" to "עובד אחד",
        "אנשים" to "אדם אחד", "משימות" to "משימה אחת", "תקלות" to "תקלה אחת", "קישורים" to "קישור אחד", "חיפושים" to "חיפוש אחד", "מיילים" to "מייל אחד",
        "תפקידים" to "תפקיד אחד", "לשוניות" to "לשונית אחת", "תרגולים" to "תרגול אחד", "ניסיונות" to "ניסיון אחד", "תווים" to "תו אחד")
    private val ONE_ENX = Regex("(^|[^\\d.,:/\\w])1 (new |more )?(" + ONE_EN.keys.joinToString("|") + ")\\b")
    private val ONE_HEX = Regex("(^|[^\\d.,:/\u05d0-\u05ea-])1 (" + ONE_HE.keys.joinToString("|") + ")(?=$|[.,)<·])")
    // where the verb or the adjective changes with the number
    private val ONE_HEP = listOf("מוצגים 1 הימים האחרונים" to "מוצג היום האחרון", "ב-1 הימים האחרונים" to "ביום האחרון", "נשארו 1 ניסיונות" to "נשאר ניסיון אחד", "1 תשובות שעבדו" to "תשובה אחת שעבדה",
        "נשארו 1" to "נשאר 1", "1 פרסומים שנכתבו בארגון יישארו" to "פרסום אחד שנכתב בארגון יישאר", "1 חיפושים השבוע לא מצאו" to "חיפוש אחד השבוע לא מצא", "1 חיפושים לא מצאו" to "חיפוש אחד לא מצא",
        "1 משימות מחכות" to "משימה אחת מחכה", "1 משימות חפיפה מחכות" to "משימת חפיפה אחת מחכה", "1 שאלות שעוד אין להן" to "שאלה אחת שעוד אין לה", "1 תקלות פתוחות" to "תקלה פתוחה אחת",
        "1 תמונות שמורות" to "תמונה אחת שמורה", "1 תמונות לשלב הזה. הן יישמרו" to "תמונה אחת לשלב הזה. היא תישמר", "1 התראות חדשות" to "התראה חדשה אחת", "1 פרסומים מחכים" to "פרסום אחד מחכה",
        "1 מדריכים לא עודכנו" to "מדריך אחד לא עודכן", "1 מחכות" to "אחת מחכה", "1 חוסמים" to "אחד חוסם", "נשלחו 1 מיילים" to "נשלח מייל אחד",
        "נוספו 1 שאלות" to "נוספה שאלה אחת", "נמחקו 1 שאלות" to "נמחקה שאלה אחת", "שונו 1 שאלות" to "שונתה שאלה אחת", "שונו 1 תשובות" to "שונתה תשובה אחת",
        "1 שאלות" to "שאלה אחת", "1 פרסומים" to "פרסום אחד", "1 תקלות" to "תקלה אחת", "1 תמונות" to "תמונה אחת",
        "1 סרטונים" to "סרטון אחד", "1 פריטים" to "פריט אחד", "1 עובדים" to "עובד אחד", "1 עדכונים" to "עדכון אחד",
        "1 לשוניות" to "לשונית אחת", "ל-1 אנשים" to "לאדם אחד")
    private val ONE_ENP = listOf("1 people have" to "1 person has", "1 posts are" to "1 post is", "1 tasks wait" to "1 task waits", "1 posts wait" to "1 post waits",
        "1 items have no" to "1 item has no", "1 posts written in the organization stay" to "1 post written in the organization stays", "1 practice sets" to "1 practice set", "the last 1 days" to "the last day",
        "every 1 days" to "every day")
    fun one(s: String, he: Boolean): String {
        var o = s
        for ((x, y) in if (he) ONE_HEP else ONE_ENP) {
            val i = o.indexOf(x); if (i < 0) continue
            val b = o.getOrNull(i - 1); val e = o.getOrNull(i + x.length)
            if (x[0] == '1' && b != null && (b.isDigit() || b in ".,:/")) continue
            if (e != null && (e.isDigit() || e in 'א'..'ת' || e in 'a'..'z')) continue
            o = o.substring(0, i) + y + o.substring(i + x.length)
        }
        return if (he) ONE_HEX.replace(o) { m -> m.groupValues[1] + ONE_HE[m.groupValues[2]] }
            else ONE_ENX.replace(o) { m -> m.groupValues[1] + "1 " + m.groupValues[2] + ONE_EN[m.groupValues[3]] }
    }

    // Hebrew dual forms, as the site (public_block.js "שעתיים, not 2 שעות", everywhere)
    private val DUAL = mapOf("שעות" to ("שעה" to "שעתיים"), "ימים" to ("יום" to "יומיים"), "שבועות" to ("שבוע" to "שבועיים"),
        "חודשים" to ("חודש" to "חודשיים"), "שנים" to ("שנה" to "שנתיים"), "דקות" to ("דקה" to null))
    private val DUAL1 = Regex("(^|[^\\d.,:/\u05d0-\u05ea-])([12]) (שעות|ימים|שבועות|חודשים|שנים|דקות)(?![\u05d0-\u05ea])")
    private val DUAL2 = Regex("(^|[^\u05d0-\u05ea])([בלמו])-([12]) (שעות|ימים|שבועות|חודשים|שנים|דקות)(?![\u05d0-\u05ea])")
    fun dual(s: String): String {
        if (!s.contains("1 ") && !s.contains("2 ")) return s
        fun form(n: String, w: String): String? = DUAL[w]?.let { if (n == "1") it.first else it.second }
        val a = DUAL1.replace(s) { m -> form(m.groupValues[2], m.groupValues[3])?.let { m.groupValues[1] + it } ?: m.value }
        return DUAL2.replace(a) { m -> form(m.groupValues[3], m.groupValues[4])?.let { m.groupValues[1] + m.groupValues[2] + it } ?: m.value }
    }

    /** A text in one language, whatever the app shows now: the global search finds a place by its words in both (Find.kt). */
    fun inLang(k: String, L: String): String =
        (if (L == "he") HE[k] ?: More.HE[k] ?: SiteText.HE[k] else EN[k] ?: More.EN[k] ?: SiteText.EN[k]) ?: ""

    /** The same, with the values in a map. */
    fun fill(k: String, v: Map<String, String>): String = get(k, *v.map { it.key to it.value }.toTypedArray())

    private val PUB_HE = mapOf("r32.staff" to "מנהלים ועורכים", "r32.members" to "חברים", "r32.find" to "חיפוש לפי שם, חברה או תפקיד", "r32.none" to "אין חשבון שמתאים לחיפוש.", "r32.acct" to "החשבון", "r32.helpN" to "{n} מחכים לעזרה", "r32.count" to "פרסומים: {a}, תשובות: {b}, תגובות: {c}, שמורים: {d}", "r32.allF" to "כל התחומים", "r32.noPosts" to "עוד לא כתב",
        "home.emptyP" to "כאן יופיעו המדריכים, התקלות והשאלות של הרשת. מתחילים ממשהו שעשית בעבודה ושאחרים יצטרכו: איך מגדירים, איך פותרים תקלה, למה לשים לב.", "lang.device" to "שפת הרשת ({x})", "mine.pwLen" to "הסיסמה קצרה מדי לפי ההגדרות של הרשת.", "notes.why" to "כדי לדעת כשעונים לך או מגיבים לפרסום שלך, צריך לאשר התראות.", "pf.permsH" to "מה מותר לך לעשות ברשת.", "side.settings" to "הגדרות הרשת", "setcat.org" to "הרשת", "set.s.org" to "הרשת", "set.nameEn" to "שם הרשת באנגלית", "set.nameHe" to "שם הרשת בעברית",
        "org.toPeople" to "הוספת חשבונות ושינוי הרשאות", "users.add" to "הוספת חשבון", "lead.people" to "כל מי שיש לו חשבון ברשת, עם ההרשאות והמצב שלו.",
        "pf.what.sys_admin" to "שינוי הגדרות הרשת, התחומים וההרשאות של כולם.", "pf.where.org" to "חל על כל הרשת.", "scope.org" to "כל הרשת", "org.logo" to "לוגו הרשת",
        "pf.member" to "חבר", "r22.k.user" to "חבר", "r22.memberAll" to "כל חשבון מקבל אוטומטית \"חבר\" בכל הרשת, ולכן זה לא ברשימה. כאן נותנים רק מה שמעבר לזה.",
        "new.pubWarn" to "כל מי שברשת יראה את הפרסום. לא כותבים בו כתובות, שמות של אתרים או פרטים של לקוחות.", "s2.featuresH" to "מה שמכבים כאן ייעלם מכל הפרסומים ברשת.",
        "set.reviewH" to "פרסומים חדשים מחכים עד שעורך מאשר אותם.", "an.people" to "לעמוד האנשים", "an.proc" to "עדכנתי את נוהל אבטחת המידע של הרשת",
        "pv.ownerH" to "השם הרשמי של מי שמפעיל את הרשת (בעל השליטה במאגר). ריק: שם הרשת.", "ct.short" to "סיסמה שנשכחה מאפסים מעמוד הכניסה, עם המייל. בהודעת הפרטיות כתוב מי מפעיל את הרשת ואיך פונים אליו.",
        "ct.org" to "סיסמה שנשכחה מאפסים מעמוד הכניסה, עם המייל. בהודעת הפרטיות כתוב מי מפעיל את הרשת ואיך פונים אליו.", "r10.jobH" to "",
        "set.onlyAdmin" to "רק מנהל מערכת משנה את הגדרות הרשת.", "set.org" to "הרשת", "qr.localH" to "משמש רק למדבקה הזאת ולא נשמר. לוגו לכל הרשת מוסיף מנהל המערכת.", "rd.lead" to "מה כבר מסודר ומה עוד חסר לפני שמזמינים אנשים לרשת.", "rd.all" to "הכל מסודר. אפשר להזמין אנשים לרשת.", "rd.certLocal" to "התעודה נוצרה בהתקנה. דפדפנים יזהירו עד שמתקינים לשרת תעודה מוכרת.", "rd.post" to "הפרסום הראשון ברשת", "rd.smpH" to "כמה מדריכים ותקלות לדוגמה, כדי לראות איך הרשת נראית עם תוכן. נכתבים על שמך.")
    private val PUB_EN = mapOf("r32.staff" to "Admins and editors", "r32.members" to "Members", "r32.find" to "Search by name, company or job title", "r32.none" to "No account matches the search.", "r32.acct" to "Account", "r32.helpN" to "{n} waiting for help", "r32.count" to "Posts: {a}, answers: {b}, comments: {c}, saved: {d}", "r32.allF" to "All fields", "r32.noPosts" to "No posts yet",
        "home.emptyP" to "The network's guides, issues and questions show up here. Start with something you did at work that others will need: how to set it up, how a fault was fixed, what to watch for.", "lang.device" to "Network language ({x})", "mine.pwLen" to "The password is shorter than the network's settings allow.", "notes.why" to "To know when someone answers you or comments on your post, allow notifications.", "pf.permsH" to "What you can do on the network.", "side.settings" to "Network settings", "setcat.org" to "Network", "set.s.org" to "Network", "set.nameEn" to "Network name (English)", "set.nameHe" to "Network name (Hebrew)",
        "org.toPeople" to "Add accounts and change permissions", "users.add" to "Add account", "lead.people" to "Everyone with an account on the network, with their roles and status.",
        "pf.what.sys_admin" to "Changing the network settings, the fields and everyone’s permissions.", "pf.where.org" to "Applies to the whole network.", "scope.org" to "Whole network", "org.logo" to "Network logo",
        "pf.member" to "Member", "r22.k.user" to "Member", "r22.memberAll" to "Every account is a Member of the whole network automatically, so it is not in the list. Here you give only what goes beyond it.",
        "new.pubWarn" to "Everyone on the network will see this post. Don’t include addresses, site names or customer details.", "s2.featuresH" to "What you turn off here disappears from every post on the network.",
        "set.reviewH" to "New posts wait until an editor approves them.", "an.people" to "To the people page", "an.proc" to "I updated the network’s information security procedure",
        "pv.ownerH" to "The legal name of whoever runs the network (the controller). Empty: the network’s name.", "ct.short" to "A forgotten password is reset from the sign-in page, with your email. The privacy notice says who runs this network and how to reach them.",
        "ct.org" to "A forgotten password is reset from the sign-in page, with your email. The privacy notice says who runs this network and how to reach them.", "r10.jobH" to "",
        "set.onlyAdmin" to "Only a system admin changes the network settings.", "set.org" to "The network", "qr.localH" to "Used only for this sticker and not saved. A logo for the whole network is added by a system admin.", "rd.lead" to "What is already in place and what is still missing before you invite people to the network.", "rd.all" to "Everything is in place. You can invite people to the network.", "rd.certLocal" to "The certificate was made at install. Browsers warn until the server gets a trusted certificate.", "rd.post" to "The first post on the network", "rd.smpH" to "A few sample guides and issues, to see the network with content. Written under your name.")
    private val HE = mapOf(
        "about.lead" to "מערכת בקוד פתוח שמרכזת את הידע של צוות, בכל תחום: מדריכים עם תמונות וסרטונים, תקלות שנפתרו, שאלות ותשובות, תרגול, וחפיפה לעובד חדש לפי הזמנים של הארגון. היא רצה על השרת של הארגון, באתר ובאפליקציה, בעברית ובאנגלית, ומי שלמד משהו כותב אותו בשביל מי שמגיע אחריו.",
        "about.why" to "למה Kohai",
        "off.t" to "אין חיבור לשרת",
        "off.p" to "אי אפשר לשמור או לטעון עד שהחיבור יחזור.",
        "off.next" to "בדיקה נוספת בעוד {n} שניות", "off.next1" to "בדיקה נוספת בעוד שנייה",
        "off.retry" to "לנסות שוב", "off.trying" to "מתחברים...",
        "switch.t" to "לעבור לשרת אחר?", "switch.newT" to "להתחבר לשרת הזה?", "switch.newP" to "ממשיכים רק אם הקישור הגיע מהארגון שלך.", "switch.p" to "הקישור מעביר את האפליקציה לשרת:", "switch.from" to "עכשיו היא מחוברת ל-{x}. עוברים רק אם הקישור הגיע מהארגון שלך.", "switch.go" to "מעבר",
        "srv.certName" to "התעודה של השרת שייכת ל-{n} ולא ל-{h}. מתחברים עם השם שבתעודה.", "srv.notKohaiPort" to "בכתובת הזו אין שרת Kohai. השרת עונה בדרך כלל בפורט 8443, ורשת ציבורית בפורט 8453, למשל 192.168.1.10:8453.",
        "login.scan" to "סריקת קוד", "login.scanOut" to "כבר מחובר חשבון בטלפון הזה. כדי להיכנס עם הקוד, קודם יוצאים מהחשבון.",
        "vcl.h" to "מי עומד מאחורי Kohai",
        "about.whyP" to "קוהאי (後輩, kōhai) ביפנית הוא הצעיר: מי שהגיע אחרי ולומד ממי שהיה שם לפניו, הסנפאי (先輩, senpai). בשביל הרגע הזה נבנתה המערכת. מי שחדש בצוות או במשימה מוצא את מה שהקודמים כבר כתבו, ולא צריך להתקשר לאף אחד. ומי שלמד כותב בשביל הבא, ומכאן השורה שמתחת ללוגו.",
        "vcl.p1" to "המעבדה Vesta Core Labs נוסדה בפברואר 2026 ופועלת באופן עצמאי. היא עוסקת בתכנון, בהקמה ובתיעוד של מערכות: סביבות וירטואליזציה, רשתות תקשורת, אבטחת מידע, בית חכם, תוכנה ומכשירים שחלקיהם מודפסים בתלת-ממד.\nחלק מהעבודה משמש במעבדה עצמה ללימוד ולניסוי, וחלק ממנה מתפרסם כפרויקטים בקוד פתוח.",
        "vcl.p2" to "פרויקט שמתפרסם עובר קודם שימוש ובדיקה במעבדה, על ציוד אמיתי. הפרסום כולל התקנה בפקודה אחת, תיעוד ובדיקות אוטומטיות שמורצות לפני כל גרסה.",
        "vcl.p3" to "הפרויקטים מתפרסמים ב-GitHub.\nהפרויקט Armonico מופץ ברישיון MIT, המתיר כל שימוש, לרבות שימוש מסחרי.\nהפרויקט Kohai מופץ ברישיון AGPL-3.0, המחייב את מי שמשנה את הקוד ומפעיל אותו עבור אחרים למסור להם את קוד המקור של הגרסה שלו.",
        "vcl.code" to "הקוד ב-GitHub",
        "vcl.issues" to "דיווח על תקלה",
        "up" to "למעלה",
        "down" to "למטה",
        "loading" to "טוען…",
        "dr.lead" to "מבחנים, הדרכות ומשימות מעשיות לפי תחום. כל אחד בארגון מתרגל, והעורכים בונים.",
        "dr.none" to "עוד אין תרגולים.",
        "dr.k.quiz" to "מבחן",
        "dr.k.walk" to "הדרכה",
        "dr.k.task" to "משימה מעשית",
        "dr.items" to "{n} פריטים",
        "dr.best" to "הכי טוב: {s}",
        "dr.true" to "נכון",
        "dr.false" to "לא נכון", "dr.submit" to "הגשה", "dr.checkSelf" to "בדיקת התשובות", "dr.givenT" to "תרגול להגשה",
        "dr.givenH" to "התרגול הזה נשלח אליך על ידי {n}. עונים על {c} השאלות ולוחצים על \"{b}\". התוצאה תופיע אצל {n}.", "dr.sent" to "הוגש. התוצאה תופיע אצל {n}.", "dr.intro" to "{n} שאלות. עונים על כולן ולוחצים על \"{b}\" בסוף.", "dr.answered" to "ענית על {a} מתוך {b}.",
        "dr.h.one" to "בוחרים תשובה אחת", "dr.h.many" to "אפשר לסמן כמה תשובות נכונות", "dr.h.tf" to "נכון או לא נכון?",
        "dr.h.order" to "מסדרים לפי הסדר הנכון עם החצים", "dr.h.match" to "מתאימים לכל שורה את התשובה שלה", "dr.h.hot" to "נוגעים במקום הנכון בתמונה",
        "dr.flip" to "הפיכת הכרטיס",
        "dr.done" to "עשיתי",
        "dr.knew" to "ידעתי",
        "dr.tap" to "נוגעים במקום הנכון בתמונה.",
        "dr.sceneEnd" to "הגעת לסוף התרחיש.",
        "dr.again" to "לנסות שוב",
        "dr.check" to "בדיקה",
        "dr.pass" to "עברת את התרגול",
        "dr.score" to "{a} מתוך {b} נכונות",
        "quiz.t" to "שאלות על הפריט",
        "quiz.ok" to "עברת, והפריט נסגר.",
        "quiz.wrong" to "{n} תשובות לא נכונות. כדאי לחזור למדריך.",
        "quiz.wait" to "אחרי 3 ניסיונות לא מוצלחים מחכים {m} דקות. בינתיים אפשר לעבור שוב על המדריך.",
        "mine.comment" to "תגובה על פרסום שלי",
        "mine.answer" to "תשובה לשאלה שלי",
        "mine.accepted" to "תשובה שלי אושרה",
        "mine.task" to "משימות בחפיפה",
        "mine.taskH" to "כשעובד שולח לך משימה לאישור, או כשמשימה שלך אושרה או חזרה עם הערה.",
        "mine.mineT" to "פעילות על הפרסומים שלי",
        "mine.mineH" to "כשמגיבים על פרסום שלך, עונים על שאלה שלך, או מסמנים שתשובה שלך עבדה.",
        "mine.mail" to "התראות במייל",
        "mine.mailH" to "כל התראה מופיעה בפעמון. כאן בוחרים אם לקבל אותן גם במייל, ומתי.",
        "mine.mail.off" to "לא לשלוח",
        "mine.mail.now" to "מייל על כל התראה",
        "mine.mail.day" to "סיכום יומי",
        "mine.mail.week" to "סיכום שבועי",
        "mine.pw" to "החלפת סיסמה",
        "mine.pwCur" to "הסיסמה הנוכחית",
        "mine.pwNew" to "סיסמה חדשה",
        "mine.pwNew2" to "אימות הסיסמה",
        "mine.pwGo" to "החלפת הסיסמה",
        "mine.pwSame" to "שתי הסיסמאות החדשות לא זהות.",
        "mine.pwDone" to "הסיסמה הוחלפה. שאר המכשירים נותקו.",
        "mine.pwBadCur" to "הסיסמה הנוכחית לא נכונה.",
        "mine.pwLen" to "הסיסמה קצרה מדי לפי ההגדרות של הארגון.",
        "mine.pwCommon" to "הסיסמה הזו נפוצה מדי.",
        "mine.pwSimple" to "הסיסמה פשוטה מדי.",
        "ov.people" to "אנשים",
        "ov.posts" to "פרסומים",
        "ov.onb" to "בחפיפה",
        "ov.issues" to "תקלות פתוחות",
        "ov.noAnswer" to "שאלות בלי תשובה",
        "ov.wait" to "משימות לאישור",
        "ov.byCat" to "לפי קטגוריה",
        "ov.all" to "הכל",
        "ppl.search" to "חיפוש לפי שם, שם משתמש או מייל",
        "ppl.count" to "{n} אנשים",
        "ppl.blocked" to "חסום",
        "ppl.units" to "יחידות",
        "ppl.noUnit" to "בלי יחידה",
        "ppl.roles" to "הרשאות",
        "ppl.job" to "תפקיד",
        "ppl.mentor" to "חונך",
        "ppl.onbDone" to "{n} פריטים הושלמו",
        "ppl.account" to "החשבון",
        "ppl.blockedSw" to "חסימת החשבון",
        "ppl.moreSite" to "את האנשים, היחידות וההרשאות מוסיפים באתר.",
        "un.lead" to "יחידה היא צוות או מחלקה. יחידה שמתחת ליחידה אחרת רואה גם את מה שמתפרסם לזו שמעליה.",
        "un.one" to "איש אחד",
        "un.n" to "{n} אנשים",
        "log.none" to "אין עוד פעולות ביומן.",
        "log.system" to "מערכת", "log.times" to "{n} פעמים", "need.fill" to "צריך למלא את השדה לפני השמירה.",
        "mail.send" to "שליחה אליי",
        "mail.sent" to "נשלח למייל שלך.",
        "mail.welcome" to "ברוכים הבאים",
        "mail.reset" to "איפוס סיסמה",
        "mail.pwChanged" to "הסיסמה הוחלפה",
        "mail.mfa" to "קוד כניסה",
        "mail.onbStart" to "תחילת חפיפה",
        "mail.taskWait" to "משימה לאישור",
        "mail.taskOk" to "משימה אושרה",
        "mail.taskBack" to "משימה הוחזרה",
        "mail.comment" to "תגובה",
        "mail.answer" to "תשובה",
        "mail.accepted" to "תשובה אושרה",
        "mail.digest" to "סיכום שבועי",
        "mail.digestDay" to "סיכום יומי",
        "mail.gaps" to "חיפושים בלי תוצאה",
        "mail.offboard" to "סיום עבודה", "mail.drillSet" to "תרגול שנשלח", "mail.invite" to "הזמנה להצטרף",
        "set.org" to "הארגון",
        "set.nameEn" to "שם הארגון באנגלית",
        "set.nameHe" to "שם הארגון בעברית",
        "set.save" to "שמירה",
        "set.saved" to "נשמר.",
        "set.lang" to "שפת ברירת מחדל",
        "set.theme" to "ערכת ברירת מחדל",
        "set.mfa" to "קוד כניסה במייל",
        "set.mfa.off" to "כבוי",
        "set.mfa.user" to "לבחירת כל אחד",
        "set.mfa.admins" to "למנהלים",
        "set.mfa.all" to "לכולם",
        "set.addr" to "כתובות השרתים",
        "set.site" to "כתובת האתר",
        "set.siteH" to "מופיעה בקישורים שנשלחים ובקודי QR.",
        "set.pub" to "כתובת הרשת הציבורית",
        "set.signin" to "כניסה ואבטחה",
        "log.dev" to "מהמכשיר {d}",
        "log.dip" to "כתובת בטלפון {ip}",
        "set.logDev" to "מזהה המכשיר ביומן",
        "set.logDevH" to "כל פעולה מהאפליקציה נרשמת עם מזהה קבוע של הטלפון שממנו נעשתה.",
        "set.logDevIp" to "כתובת הטלפון ביומן",
        "set.logDevIpH" to "הכתובת של הטלפון ברשת שלו (ווייפיי, סלולר או VPN), בנוסף לכתובת שהשרת רואה.",
        "set.onlyAdmin" to "רק מנהל מערכת משנה את הגדרות הארגון.",
        "set.moreSite" to "שאר ההגדרות (שרת מייל, גיבוי, קטגוריות, פרטיות) באתר.",
        "qr.share" to "שיתוף או שמירה",
        "qr.other" to "פרסום אחר",
        "by" to "מבית", "onb.sign" to "החונך מסמן את זה אחרי שראה אותך עושה.", "onb.drill" to "לתרגול", "onb.quiz" to "לשאלות", "cam.denied" to "בלי הרשאה למצלמה אי אפשר לצלם. אפשר לאשר אותה בהגדרות הטלפון.", "menu" to "תפריט", "side.learn" to "תרגול", "side.about" to "אודות", "side.admin" to "ניהול",
        "side.mine" to "הגדרות", "side.overview" to "סקירה", "side.people" to "עובדים", "side.units" to "יחידות",
        "side.gFields" to "תחומים", "s.pub.warnT" to "זו רשת ציבורית", "s.pub.warnU" to "כל מי שברשת, מכל ארגון, רואה את הפרסומים ואת השם, התפקיד והחברה של מי שכתב אותם. לא מפרסמים שמות של לקוחות, כתובות של אתרים, סיסמאות או כל דבר סודי.", "s.pub.warnA" to "כל מי שיש לו מייל יכול להירשם, וכל מה שמתפרסם גלוי לכל מי שברשת. מה שנקבע כאן חל על כל הרשת.", "s.pn.regOff" to "ההרשמה עוד סגורה: לרשת הזו עוד לא הוגדר שרת מייל, ובלעדיו קוד האישור לא מגיע.", "side.mails" to "מיילים", "side.log" to "יומן פעולות", "side.settings" to "הגדרות הארגון", "side.qr" to "מדבקות QR",
        "onSite" to "נפתח באתר", "me.look" to "ערכה", "me.mode" to "בהיר או כהה", "me.langT" to "שפה",
        "login.privacy" to "הודעת פרטיות", "post.videoN" to "סרטון {n}", "post.videoFail" to "הסרטון לא נטען. אפשר לנסות שוב.", "stage.day" to "היום הראשון", "stage.week" to "השבוע הראשון", "stage.month" to "החודש הראשון",
        "lang.device" to "שפת הארגון ({x})", "lang.he" to "עברית", "lang.en" to "English", "me.keptAcc" to "נשמר בחשבון, גם באתר.",
        "srv.title" to "חיבור לשרת", "srv.lead" to "סורקים את הקוד מהגדרות באתר, בוחרים שרת שנמצא ברשת, או כותבים את מייל העבודה.",
        "srv.addr" to "מייל העבודה או כתובת השרת", "srv.found" to "נמצאו ברשת הזו", "srv.org" to "ארגון", "srv.pub" to "רשת ציבורית",
        "srv.mailNone" to "לא נמצא שרת Kohai לדומיין של המייל. כותבים את כתובת השרת, או סורקים את הקוד.", "srv.or" to "או",
        "nav.onb" to "חפיפה", "nav.notes" to "התראות", "srv.go" to "המשך", "srv.bad" to "כתובת לא תקינה. כותבים למשל kb.example.org או 192.168.1.51:8443",
        "srv.notKohai" to "בכתובת הזו אין שרת Kohai.", "srv.off" to "אין חיבור לשרת. בודקים את הכתובת ואת הרשת.",
        "srv.scan" to "סריקת קוד QR",
        "cert.title" to "תעודה לא מוכרת", "cert.lead" to "הטלפון לא מכיר את התעודה של {h}. אם זה השרת שאליו רצית להתחבר, משווים את טביעת האצבע עם זו שהודפסה בהתקנה או שמופיעה בדפדפן.",
        "cert.leadName" to "התעודה של {h} הונפקה לשם {n} ולא לכתובת הזו. אפשר להתחבר בכל זאת: אם זה השרת שאליו רצית להתחבר, משווים את טביעת האצבע עם זו שמופיעה בהגדרות המערכת באתר, בתעודה ופרוקסי.", "cert.go" to "זה השרת שלנו, להמשיך", "cert.no" to "ביטול",
        "login.title" to "כניסה", "login.user" to "שם משתמש", "login.userPub" to "שם משתמש או מייל", "login.pw" to "סיסמה", "login.go" to "כניסה",
        "login.bad" to "שם משתמש או סיסמה לא נכונים.", "login.slow" to "יותר מדי ניסיונות. מחכים כמה דקות.", "login.other" to "שרת אחר", "login.site" to "הרשמה באתר",
        "mfa.title" to "קוד כניסה", "mfa.card" to "אימות דו-שלבי", "rd.check" to "בדיקת מוכנות", "cr.t" to "קרדיטים ורישיונות", "cr.close" to "סגירה", "cr.lead" to "האפליקציה מופצת ברישיון AGPL-3.0, ומשתמשת בעבודה של אחרים, ברישיונות שלהם:", "cr.marks" to "הסימנים המסחריים: Android שייך ל-Google LLC, Linux ל-Linus Torvalds ו-Windows ל-Microsoft. האפליקציה לא קשורה אליהם ולא מאושרת על ידם. הרובוט של Android משוכפל או מותאם מעבודה ש-Google יצרה ושיתפה, לפי רישיון Creative Commons 3.0 Attribution.", "mfa.byMail" to "קוד במייל", "mfa.lead" to "שלחנו קוד של 6 ספרות למייל שלך. הקוד תקף ל-10 דקות.", "mfa.leadApp" to "מזינים את הקוד בן 6 הספרות מאפליקציית האימות.", "leave.t" to "לצאת בלי לשמור?", "leave.p" to "יש שינויים שעוד לא נשמרו. אם יוצאים עכשיו, הם לא יישמרו.", "leave.go" to "לצאת בלי לשמור", "leave.stay" to "להישאר", "qr.customOn" to "הטקסט מופיע במדבקה למעלה ({n} מתוך 56)", "qr.customDone" to "סיום", "home.emptyT" to "עוד אין כאן פרסומים", "home.emptyP" to "כאן יופיעו המדריכים, התקלות והשאלות של הארגון. מתחילים ממשהו שעשית בעבודה ושאחרים יצטרכו: איך מגדירים, איך פותרים תקלה, למי פונים.", "home.emptyGo" to "כתיבת הפרסום הראשון", "totp.title" to "אפליקציית אימות", "totp.about" to "קוד בן 6 ספרות מאפליקציה בטלפון, כמו Google Authenticator או Microsoft Authenticator. הקוד מתחלף כל 30 שניות ועובד גם בלי אינטרנט. אחרי ההפעלה מזינים אותו בכל כניסה, במקום הקוד במייל.", "totp.lost" to "אם הטלפון אובד, מנהל נותן סיסמה זמנית חדשה, וזה מסיר גם את האפליקציה.", "totp.start" to "הפעלה", "totp.here" to "אם אפליקציית האימות מותקנת בטלפון הזה, הכפתור מוסיף אליה את החשבון.", "totp.open" to "הוספה לאפליקציית האימות", "totp.noApp" to "לא נמצאה בטלפון אפליקציית אימות. מתקינים אחת, או מקלידים את המפתח באפליקציה בטלפון אחר.", "totp.key" to "אם אי אפשר לסרוק, מקלידים באפליקציה את המפתח:", "totp.enter" to "אחר כך מזינים כאן את הקוד שהאפליקציה מציגה.", "totp.code" to "הקוד מהאפליקציה", "totp.confirm" to "אישור", "totp.done" to "אפליקציית האימות הופעלה.", "totp.onNow" to "מופעלת. בכל כניסה מזינים את הקוד מהאפליקציה.", "totp.stop" to "כיבוי", "totp.stopP" to "לכיבוי מזינים קוד נוכחי מהאפליקציה.", "totp.stopped" to "אפליקציית האימות כובתה.", "mfa.go" to "אישור", "mfa.again" to "שליחת קוד חדש",
        "must.change" to "צריך לבחור סיסמה חדשה. עושים את זה באתר, ואחר כך נכנסים כאן.", "open.site" to "פתיחת האתר",
        "home" to "בית", "saved" to "שמורים", "onb" to "חפיפה", "notes" to "התראות", "me" to "פרופיל",
        "search" to "חיפוש תקלה, דגם או קוד שגיאה", "all" to "הכל", "none" to "אין כאן פרסומים.", "noneQ" to "לא נמצא כלום עבור \"{q}\".",
        "type.guide" to "מדריך", "type.question" to "שאלה", "type.issue" to "תקלה", "type.file" to "קובץ", "type.photo" to "תמונה",
        "offline" to "בלי חיבור. מוצג מה שנשמר בטלפון.", "pending" to "{n} פרסומים מחכים לחיבור",
        "post.steps" to "{n} שלבים", "post.answers" to "תשובות", "post.answer" to "תשובה", "post.answerGo" to "שליחת תשובה",
        "post.accepted" to "התשובה שעבדה", "post.fixed" to "נפתר", "post.open" to "פתוח", "post.fix" to "הפתרון",
        "post.file" to "פתיחת הקובץ", "post.site" to "פתיחה באתר", "post.save" to "שמירה", "post.saved" to "נשמר",
        "post.gone" to "הפרסום לא נמצא, או שאין לך גישה אליו.", "post.links" to "קישורים ומקורות", "post.video" to "סרטון: פתיחה באתר",
        "new" to "פרסום חדש", "new.type" to "מה כותבים", "new.title" to "כותרת", "new.body" to "תוכן", "new.steps" to "השלבים", "ct.short" to "בשאלות על החשבון שלך, כמו סיסמה, יחידה או הרשאות, מנהל המערכת בארגון יכול לעזור.", "ct.gh2" to "מצאת תקלה או שיש לך רעיון לשיפור? אפשר לכתוב עליו ב־GitHub. שם רואים גם מה כבר דווח, ואפשר להגיב ולהציע תיקון.", "ab.ver" to "גרסה {v}", "ab.org" to "אודות {org}", "exit.t" to "לסגור את האפליקציה?", "exit.yes" to "סגירה", "ab.report" to "דיווח על תקלה או רעיון", "ab.reportH" to "ב־GitHub. שם רואים גם מה כבר דווח.", "ab.code" to "קוד המקור", "ab.codeH" to "כל הקוד של Kohai ב־GitHub, פתוח לקריאה ולתרומה.", "qr.local" to "מהטלפון", "qr.localRm" to "הסרת הלוגו", "qr.localPick" to "לוגו אחר מהטלפון", "qr.localH" to "משמש רק למדבקה הזאת ולא נשמר. לוגו לכל הארגון מוסיף מנהל המערכת.", "tg.label" to "תגיות", "tg.ph" to "כותבים תגית ולוחצים אנטר או פסיק", "tg.new" to "חדשה", "tg.rm" to "הסרת התגית", "tg.uses" to "{n} פרסומים", "tg.create" to "תגית חדשה: {x}", "tg.help" to "ליד תגית קיימת יש וי. ליד תגית חדשה כתוב \"חדשה\", אז כדאי לבדוק שאין שגיאת כתיב.", "side.gLearn" to "למידה", "side.gMe" to "החשבון", "pf.perms" to "ההרשאות שלי", "pf.permsH" to "מה מותר לך לעשות ב־Kohai, ובאיזה חלק של הארגון.", "pf.member" to "עובד",
        "pf.where.org" to "חל על כל הארגון.", "pf.where.unit" to "חל על היחידה \"{u}\" ועל היחידות שמתחתיה.",
        "pf.what.member" to "קריאה, שמירה וכתיבה של פרסומים, ועריכה של מה שכתבת.", "pf.what.editor" to "עריכה, הסתרה ומחיקה של כל פרסום, ובניית מסלולי חפיפה.",
        "pf.what.unit_admin" to "כל מה שעורך עושה, וגם הוספת עובדים ליחידה ומתן הרשאות להם.", "pf.what.sys_admin" to "שינוי הגדרות הארגון, היחידות וההרשאות של כולם.",
        "pf.jobH" to "מופיע מתחת לשם שלך. אפשר לשנות בכל זמן.", "given.t" to "תרגול שקיבלת", "given.many" to "{n} תרגולים מחכים לך", "given.go" to "להתחלה",
        "tr.1t" to "ברוך הבא", "tr.1" to "כל הידע של {org} במקום אחד: מדריכים, תקלות שנפתרו ושאלות.",
        "tr.2t" to "מחפשים לפני שמתקשרים", "tr.2" to "כותבים מה קרה, דגם או קוד שגיאה. אפשר בעברית ובאנגלית.",
        "tr.3t" to "מדריך, תקלה, שאלה", "tr.3" to "מסננים לפי סוג. במדריך מסמנים כל שלב שסיימת.",
        "tr.4t" to "החפיפה שלך", "tr.4" to "כאן המסלול שלך. {m} החונך שלך, והוא מאשר את המשימות.", "tr.4b" to "כשתתחיל חפיפה, המסלול שלך יופיע כאן.",
        "tr.5t" to "הפרופיל שלך", "tr.5" to "כאן בוחרים מה אנשים אחרים רואים עליך.",
        "tr.6t" to "תמונה", "tr.6" to "עם תמונה קל לזהות מי כתב מה. לוחצים כאן כדי להוסיף.", "gaps.none" to "עוד לא היה חיפוש שלא מצא כלום.", "new.preview" to "תצוגה מקדימה", "new.needSteps" to "צריך לפחות שלב אחד.",
        "new.bodyGuide" to "כל שורה היא שלב. אפשר 1. 2. 3.", "new.bodyQ" to "מה קרה ומה כבר ניסית", "new.cat" to "קטגוריה", "new.field" to "תחום",
        "new.vis" to "מי קורא", "new.vis.unit" to "היחידה שלי", "new.vis.org" to "כל הארגון", "new.photo" to "צילום", "new.photoDel" to "הסרת התמונה",
        "new.go" to "פרסום", "new.needTitle" to "צריך כותרת.", "new.needBody" to "צריך תוכן.", "new.needCat" to "צריך לבחור.",
        "new.done" to "פורסם", "new.later" to "אין חיבור. הפרסום יישלח כשהחיבור יחזור.", "new.denied" to "השרת לא קיבל את הפרסום: {e}",
        "onb.none" to "אין לך כרגע חפיפה.", "onb.done" to "סיימתי", "onb.wait" to "מחכה לחונך", "onb.ok" to "אושר",
        "onb.send" to "שליחה לחונך", "onb.read" to "לקריאה", "onb.site" to "בתרגול או במבחן: באתר", "onb.prog" to "{a} מתוך {b}",
        "notes.none" to "אין התראות כרגע.", "notes.all" to "סימון הכל כנקרא", "notes.why" to "כדי לדעת כשעונים לך או כשמשימה בחפיפה מחכה, צריך לאשר התראות.",
        "notes.allow" to "לאשר התראות", "ch.posts" to "פעילות על הפרסומים שלי", "ch.onb" to "חפיפה",
        "me.server" to "שרת", "me.out" to "יציאה", "me.scan" to "סריקת QR", "me.site" to "האתר המלא", "me.lang" to "השפה לפי ההגדרה שלך באתר",
        "scan.notOurs" to "הקוד מוביל לאתר אחר: {u}", "scan.locked" to "הארגון קבע את השרת של האפליקציה בטלפון הזה.", "scan.open" to "פתיחה בדפדפן",
        "locked" to "המערכת לא זמינה כרגע. מה שנשמר בטלפון נשאר.", "retry" to "לנסות שוב", "err" to "{e}", "login.gallery" to "סריקה מתמונה בגלריה", "login.galleryNone" to "לא נמצא קוד בתמונה.", "err.generic" to "הפעולה לא הצליחה. אפשר לנסות שוב.", "err.server" to "יש תקלה בשרת. אפשר לנסות שוב בעוד רגע.",
        "types.all" to "כל הסוגים", "home.count" to "{n} פרסומים", "home.path" to "החפיפה שלך", "home.pathGo" to "להמשיך",
        "post.share" to "שיתוף", "post.stepsDone" to "{a} מתוך {b} שלבים סימנת", "post.reset" to "לנקות סימונים", "post.mark" to "לסמן שביצעתי",
        "onb.pct" to "{p}% הושלמו", "onb.left" to "נשארו {n}", "notes.today" to "היום", "notes.earlier" to "קודם",
        "me.posts" to "פרסומים", "me.saved" to "שמורים", "me.path" to "חפיפה", "me.theme" to "מראה", "me.conn" to "חיבור",
        "theme.system" to "לפי המכשיר", "theme.light" to "בהיר", "theme.dark" to "כהה", "me.setup" to "חיבור טלפון אחר: סורקים את הקוד בהגדרות שלי באתר.",
        "back" to "חזרה", "refresh" to "רענון", "send" to "שליחה", "cancel" to "ביטול", "ago.now" to "עכשיו", "ago.m" to "לפני {n} דק'",
        "ago.h" to "לפני {n} שע'", "ago.d" to "לפני {n} ימים", "public" to "רשת ציבורית",
    )

    private val EN = mapOf(
        "about.lead" to "Open source software that keeps a team's knowledge in one place, in any field: guides with photos and videos, solved issues, questions and answers, practice, and onboarding on the organization's own schedule. It runs on the organization's own server, on the web and in the app, in Hebrew and English, and whoever learned something writes it for whoever comes next.",
        "about.why" to "Why Kohai",
        "off.t" to "No connection to the server",
        "off.p" to "Nothing can be saved or loaded until the connection is back.",
        "off.next" to "Next check in {n} seconds", "off.next1" to "Next check in 1 second",
        "off.retry" to "Try again", "off.trying" to "Connecting...",
        "switch.t" to "Move to another server?", "switch.newT" to "Connect to this server?", "switch.newP" to "Go on only if the link came from your organization.", "switch.p" to "The link moves the app to the server:", "switch.from" to "It is connected to {x} now. Move only if the link came from your organization.", "switch.go" to "Move",
        "srv.certName" to "The server's certificate is for {n}, not for {h}. Connect with the name in the certificate.", "srv.notKohaiPort" to "There is no Kohai server at this address. The server usually answers on port 8443, and a public network on 8453, for example 192.168.1.10:8453.",
        "login.scan" to "Scan a code", "login.scanOut" to "An account is signed in on this phone. To sign in with the code, sign out first.",
        "vcl.h" to "Who's behind Kohai",
        "about.whyP" to "Kōhai (後輩) is Japanese for the junior: the one who joined later and learns from the senpai (先輩) who came before. Kohai is built for that moment. Someone new to a team or a task finds what the people before them already wrote, and does not have to call anyone. And whoever learned writes it for the next one, which is the line under the logo.",
        "vcl.p1" to "Vesta Core Labs was founded in February 2026 and operates independently. The lab designs, deploys and documents systems: virtualization environments, networks, information security, the smart home, software, and devices with 3D-printed parts.\nSome of this work stays in the lab for learning and experimentation, and some of it is published as open source projects.",
        "vcl.p2" to "A project is used and tested in the lab, on real equipment, before it is published. Each release includes a one-command install, documentation, and automated tests that run before every version.",
        "vcl.p3" to "The projects are published on GitHub.\nArmonico is distributed under the MIT license, which permits any use, including commercial use.\nKohai is distributed under AGPL-3.0, which requires anyone who modifies the code and runs it for others to provide them with the source of their version.",
        "vcl.code" to "The code on GitHub",
        "vcl.issues" to "Report a problem",
        "up" to "Up",
        "down" to "Down",
        "loading" to "Loading…",
        "dr.lead" to "Tests, walk-throughs and hands-on tasks by field. Everyone in the organization practices, and editors build them.",
        "dr.none" to "No practice sets yet.",
        "dr.k.quiz" to "Test",
        "dr.k.walk" to "Walk-through",
        "dr.k.task" to "Hands-on task",
        "dr.items" to "{n} items",
        "dr.best" to "Best: {s}",
        "dr.true" to "True",
        "dr.false" to "False", "dr.submit" to "Submit", "dr.checkSelf" to "Check my answers", "dr.givenT" to "To hand in",
        "dr.givenH" to "{n} sent you this set. Answer the {c} questions and tap “{b}”. {n} will see whether you passed.", "dr.sent" to "Handed in. {n} will see the result.", "dr.intro" to "{n} questions. Answer them all, then tap “{b}” at the end.", "dr.answered" to "You answered {a} of {b}.",
        "dr.h.one" to "Pick one answer", "dr.h.many" to "You can tick more than one", "dr.h.tf" to "True or false?",
        "dr.h.order" to "Put them in the right order with the arrows", "dr.h.match" to "Match each line with its answer", "dr.h.hot" to "Tap the right place in the picture",
        "dr.flip" to "Flip the card",
        "dr.done" to "Done",
        "dr.knew" to "I knew it",
        "dr.tap" to "Tap the right place in the picture.",
        "dr.sceneEnd" to "You reached the end of the scene.",
        "dr.again" to "Try again",
        "dr.check" to "Check",
        "dr.pass" to "You passed",
        "dr.score" to "{a} of {b} right",
        "quiz.t" to "Questions on this item",
        "quiz.ok" to "You passed, and the item is closed.",
        "quiz.wrong" to "{n} answers are wrong. The guide can help.",
        "quiz.wait" to "After 3 tries that did not pass, wait {m} minutes. Meanwhile, go over the guide again.",
        "mine.comment" to "A comment on my post",
        "mine.answer" to "An answer to my question",
        "mine.accepted" to "My answer was accepted",
        "mine.task" to "Onboarding tasks",
        "mine.taskH" to "When someone sends you a task to approve, or your task is approved or sent back with a note.",
        "mine.mineT" to "Activity on my posts",
        "mine.mineH" to "When someone comments on your post, answers your question, or marks your answer as the one that worked.",
        "mine.mail" to "Notifications by email",
        "mine.mailH" to "Every notification shows in the bell. Choose whether to get them by email too, and when.",
        "mine.mail.off" to "Do not send",
        "mine.mail.now" to "An email for each one",
        "mine.mail.day" to "Daily summary",
        "mine.mail.week" to "Weekly summary",
        "mine.pw" to "Change password",
        "mine.pwCur" to "Current password",
        "mine.pwNew" to "New password",
        "mine.pwNew2" to "Confirm the password",
        "mine.pwGo" to "Change the password",
        "mine.pwSame" to "The two new passwords are not the same.",
        "mine.pwDone" to "The password changed. Your other devices were signed out.",
        "mine.pwBadCur" to "The current password is wrong.",
        "mine.pwLen" to "The password is shorter than the organization's settings allow.",
        "mine.pwCommon" to "This password is too common.",
        "mine.pwSimple" to "This password is too simple.",
        "ov.people" to "People",
        "ov.posts" to "Posts",
        "ov.onb" to "In onboarding",
        "ov.issues" to "Open issues",
        "ov.noAnswer" to "Questions with no answer",
        "ov.wait" to "Tasks to approve",
        "ov.byCat" to "By category",
        "ov.all" to "All",
        "ppl.search" to "Search by name, username or email",
        "ppl.count" to "{n} people",
        "ppl.blocked" to "Blocked",
        "ppl.units" to "Units",
        "ppl.noUnit" to "No unit",
        "ppl.roles" to "Permissions",
        "ppl.job" to "Job",
        "ppl.mentor" to "Mentor",
        "ppl.onbDone" to "{n} items done",
        "ppl.account" to "Account",
        "ppl.blockedSw" to "Block the account",
        "ppl.moreSite" to "People, units and permissions are added on the site.",
        "un.lead" to "A unit is a team or a department. A unit under another one also sees what is posted to the one above it.",
        "un.one" to "One person",
        "un.n" to "{n} people",
        "log.none" to "Nothing in the log yet.",
        "log.system" to "System", "log.times" to "{n} times", "need.fill" to "Fill in the field before saving.",
        "mail.send" to "Send to me",
        "mail.sent" to "Sent to your email.",
        "mail.welcome" to "Welcome",
        "mail.reset" to "Password reset",
        "mail.pwChanged" to "Password changed",
        "mail.mfa" to "Sign-in code",
        "mail.onbStart" to "Onboarding starts",
        "mail.taskWait" to "Task to approve",
        "mail.taskOk" to "Task approved",
        "mail.taskBack" to "Task returned",
        "mail.comment" to "Comment",
        "mail.answer" to "Answer",
        "mail.accepted" to "Answer accepted",
        "mail.digest" to "Weekly summary",
        "mail.digestDay" to "Daily summary",
        "mail.gaps" to "Searches with no result",
        "mail.offboard" to "End of work", "mail.drillSet" to "Practice sent", "mail.invite" to "Invitation to join",
        "set.org" to "Organization",
        "set.nameEn" to "Organization name (English)",
        "set.nameHe" to "Organization name (Hebrew)",
        "set.save" to "Save",
        "set.saved" to "Saved.",
        "set.lang" to "Default language",
        "set.theme" to "Default theme",
        "set.mfa" to "Sign-in code by email",
        "set.mfa.off" to "Off",
        "set.mfa.user" to "Each person chooses",
        "set.mfa.admins" to "Administrators",
        "set.mfa.all" to "Everyone",
        "set.addr" to "Server addresses",
        "set.site" to "Site address",
        "set.siteH" to "Used in the links that are sent and in QR codes.",
        "set.pub" to "Public network address",
        "set.signin" to "Sign-in and security",
        "log.dev" to "From device {d}",
        "log.dip" to "phone address {ip}",
        "set.logDev" to "Device id in the log",
        "set.logDevH" to "Every action from the app is logged with a fixed id of the phone it came from.",
        "set.logDevIp" to "Phone address in the log",
        "set.logDevIpH" to "The phone's address on its own network (Wi-Fi, mobile data or VPN), next to the address the server sees.",
        "set.onlyAdmin" to "Only a system administrator changes the organization settings.",
        "set.moreSite" to "The other settings (mail server, backups, categories, privacy) are on the site.",
        "qr.share" to "Share or save",
        "qr.other" to "Another post",
        "by" to "By", "onb.sign" to "Your mentor marks this after seeing you do it.", "onb.drill" to "Practice", "onb.quiz" to "Questions", "cam.denied" to "Without the camera permission there is no photo. You can allow it in the phone's settings.", "menu" to "Menu", "side.learn" to "Practice", "side.about" to "About", "side.admin" to "Admin",
        "side.mine" to "Settings", "side.overview" to "Overview", "side.people" to "People", "side.units" to "Units",
        "side.gFields" to "Fields", "s.pub.warnT" to "This is a public network", "s.pub.warnU" to "Everyone on it, from any organization, sees the posts, and the name, job title and company of whoever wrote them. Do not post customer names, site addresses, passwords or anything confidential.", "s.pub.warnA" to "Anyone with an email can sign up, and everything posted is visible to everyone on the network. What you set here applies to the whole network.", "s.pn.regOff" to "Signing up is not open yet: this network has no mail server, and without one the confirmation code cannot arrive.", "side.mails" to "Emails", "side.log" to "Activity log", "side.settings" to "Organization settings", "side.qr" to "QR stickers",
        "onSite" to "Opens on the site", "me.look" to "Theme", "me.mode" to "Appearance", "me.langT" to "Language",
        "login.privacy" to "Privacy notice", "post.videoN" to "Video {n}", "post.videoFail" to "The video did not load. Try again.", "stage.day" to "First day", "stage.week" to "First week", "stage.month" to "First month",
        "lang.device" to "Organization language ({x})", "lang.he" to "עברית", "lang.en" to "English", "me.keptAcc" to "Kept in your account, on the site too.",
        "srv.title" to "Connect to a server", "srv.lead" to "Scan the code from Settings on the site, pick a server found on this network, or type your work email.",
        "srv.addr" to "Work email or server address", "srv.found" to "Found on this network", "srv.org" to "Organization", "srv.pub" to "Public network",
        "srv.mailNone" to "No Kohai server was found for the email's domain. Type the server address, or scan the code.", "srv.or" to "or",
        "nav.onb" to "Onboarding", "nav.notes" to "Notifications", "srv.go" to "Continue", "srv.bad" to "Not a valid address. Write for example kb.example.org or 192.168.1.51:8443",
        "srv.notKohai" to "There is no Kohai server at this address.", "srv.off" to "No connection to the server. Check the address and the network.",
        "srv.scan" to "Scan a QR code",
        "cert.title" to "Unknown certificate", "cert.lead" to "The phone does not know the certificate of {h}. If this is your organization's server, compare the fingerprint with the one printed at install or shown in the browser.",
        "cert.leadName" to "The certificate of {h} was issued for {n}, not for this address. You can still connect: if this is your organization's server, compare the fingerprint with the one in System settings on the site, Certificate and proxy.", "cert.go" to "This is our server, continue", "cert.no" to "Cancel",
        "login.title" to "Sign in", "login.user" to "Username", "login.userPub" to "Username or email", "login.pw" to "Password", "login.go" to "Sign in",
        "login.bad" to "Wrong username or password.", "login.slow" to "Too many tries. Wait a few minutes.", "login.other" to "Another server", "login.site" to "Sign up on the site",
        "mfa.title" to "Sign-in code", "mfa.card" to "Two-step sign-in", "rd.check" to "Readiness check", "cr.t" to "Credits and licenses", "cr.close" to "Close", "cr.lead" to "The app is released under AGPL-3.0 and uses work by others, under their own licenses:", "cr.marks" to "Android is a trademark of Google LLC, Linux the registered trademark of Linus Torvalds, and Windows a trademark of the Microsoft group of companies. The app is not affiliated with or endorsed by them. The Android robot is reproduced or modified from work created and shared by Google and used according to terms described in the Creative Commons 3.0 Attribution License.", "mfa.byMail" to "Code by email", "mfa.lead" to "We sent a 6-digit code to your email. It is valid for 10 minutes.", "mfa.leadApp" to "Enter the 6-digit code from your authenticator app.", "leave.t" to "Leave without saving?", "leave.p" to "There are changes that are not saved yet. If you leave now, they are not kept.", "leave.go" to "Leave without saving", "leave.stay" to "Stay", "qr.customOn" to "The text shows on the sticker above ({n} of 56)", "qr.customDone" to "Done", "home.emptyT" to "No posts here yet", "home.emptyP" to "The organization's guides, issues and questions show up here. Start with something you did at work that others will need: how to set it up, how a fault was fixed, whom to ask.", "home.emptyGo" to "Write the first post", "totp.title" to "Authenticator app", "totp.about" to "A 6-digit code from an app on your phone, such as Google Authenticator or Microsoft Authenticator. It changes every 30 seconds and works without internet. Once it is on, you enter it at every sign-in instead of the email code.", "totp.lost" to "If the phone is lost, a manager gives a new temporary password, which also removes the app.", "totp.start" to "Turn on", "totp.here" to "If an authenticator app is installed on this phone, the button adds the account to it.", "totp.open" to "Add to the authenticator app", "totp.noApp" to "No authenticator app was found on this phone. Install one, or type the key in the app on another phone.", "totp.key" to "If you cannot scan it, type this key in the app:", "totp.enter" to "Then enter the code the app shows.", "totp.code" to "The code from the app", "totp.confirm" to "Confirm", "totp.done" to "The authenticator app is on.", "totp.onNow" to "On. At every sign-in, enter the code from the app.", "totp.stop" to "Turn off", "totp.stopP" to "To turn it off, enter a current code from the app.", "totp.stopped" to "The authenticator app is off.", "mfa.go" to "Confirm", "mfa.again" to "Send a new code",
        "must.change" to "You need to choose a new password. Do it on the site, then sign in here.", "open.site" to "Open the site",
        "home" to "Home", "saved" to "Saved", "onb" to "Onboarding", "notes" to "Notifications", "me" to "Profile",
        "search" to "Search a fault, model or error code", "all" to "Everything", "none" to "No posts here.", "noneQ" to "Nothing found for \"{q}\".",
        "type.guide" to "Guide", "type.question" to "Question", "type.issue" to "Issue", "type.file" to "File", "type.photo" to "Photo",
        "offline" to "No connection. Showing what is saved on the phone.", "pending" to "{n} posts wait for a connection",
        "post.steps" to "{n} steps", "post.answers" to "Answers", "post.answer" to "Answer", "post.answerGo" to "Send the answer",
        "post.accepted" to "The answer that worked", "post.fixed" to "Solved", "post.open" to "Open", "post.fix" to "The fix",
        "post.file" to "Open the file", "post.site" to "Open on the site", "post.save" to "Save", "post.saved" to "Saved",
        "post.gone" to "The post was not found, or you have no access to it.", "post.links" to "Links and sources", "post.video" to "Video: open on the site",
        "new" to "New post", "new.type" to "What you write", "new.title" to "Title", "new.body" to "Content", "new.steps" to "The steps", "ct.short" to "For questions about your account, such as a password, unit or permissions, your system admin can help.", "ct.gh2" to "Found a problem or have an idea? You can write about it on GitHub. You can also see what was already reported there, comment and suggest a fix.", "ab.ver" to "Version {v}", "ab.org" to "About {org}", "exit.t" to "Close the app?", "exit.yes" to "Close", "ab.report" to "Report a problem or an idea", "ab.reportH" to "On GitHub, where you can also see what was already reported.", "ab.code" to "Source code", "ab.codeH" to "All of Kohai's code on GitHub, open to read and contribute to.", "qr.local" to "From the phone", "qr.localRm" to "Remove the logo", "qr.localPick" to "Another logo from the phone", "qr.localH" to "Used for this sticker only and not kept. A logo for the whole organization is added by the system admin.", "tg.label" to "Tags", "tg.ph" to "Type a tag and press Enter or a comma", "tg.new" to "new", "tg.rm" to "Remove the tag", "tg.uses" to "{n} posts", "tg.create" to "New tag: {x}", "tg.help" to "Existing tags have a check mark. A new tag is marked \"new\", so check the spelling.", "side.gLearn" to "Learning", "side.gMe" to "Account", "pf.perms" to "My permissions", "pf.permsH" to "What you can do in Kohai, and in which part of the organization.", "pf.member" to "Employee",
        "pf.where.org" to "Holds in the whole organization.", "pf.where.unit" to "Holds in the unit \"{u}\" and the units under it.",
        "pf.what.member" to "Read, save and write posts, and edit what you wrote.", "pf.what.editor" to "Edit, hide and delete any post, and build onboarding paths.",
        "pf.what.unit_admin" to "Everything an editor does, plus adding people to the unit and giving them permissions.", "pf.what.sys_admin" to "Change the organization settings, the units and everyone's permissions.",
        "pf.jobH" to "Shown under your name. You can change it any time.", "given.t" to "Practice for you", "given.many" to "{n} practice sets for you", "given.go" to "Start",
        "tr.1t" to "Welcome", "tr.1" to "Everything {org} knows, in one place: guides, solved issues and questions.",
        "tr.2t" to "Search before you call", "tr.2" to "Type what happened, a model or an error code, in Hebrew or English.",
        "tr.3t" to "Guide, issue, question", "tr.3" to "Filter by kind. In a guide, tick each step as you finish it.",
        "tr.4t" to "Your onboarding", "tr.4" to "Your path is here. {m} is your mentor and approves your tasks.", "tr.4b" to "When your onboarding starts, your path shows up here.",
        "tr.5t" to "Your profile", "tr.5" to "Choose here what other people see about you.",
        "tr.6t" to "Photo", "tr.6" to "A photo shows who wrote what. Tap here to add one.", "gaps.none" to "No search has come up empty yet.", "new.preview" to "Preview", "new.needSteps" to "Add at least one step.",
        "new.bodyGuide" to "Each line is a step. 1. 2. 3. works too.", "new.bodyQ" to "What happened and what you already tried", "new.cat" to "Category", "new.field" to "Field",
        "new.vis" to "Who reads it", "new.vis.unit" to "My unit", "new.vis.org" to "The whole organization", "new.photo" to "Photo", "new.photoDel" to "Remove the photo",
        "new.go" to "Post", "new.needTitle" to "A title is needed.", "new.needBody" to "Content is needed.", "new.needCat" to "Choose one.",
        "new.done" to "Published.", "new.later" to "No connection. The post will go out when the connection is back.", "new.denied" to "The server did not take the post: {e}",
        "onb.none" to "You have no onboarding right now.", "onb.done" to "Done", "onb.wait" to "Waiting for the mentor", "onb.ok" to "Approved",
        "onb.send" to "Send to the mentor", "onb.read" to "To read", "onb.site" to "Practice or quiz: on the site", "onb.prog" to "{a} of {b}",
        "notes.none" to "No notifications right now.", "notes.all" to "Mark all as read", "notes.why" to "To know when someone answers you or an onboarding task waits, allow notifications.",
        "notes.allow" to "Allow notifications", "ch.posts" to "Activity on my posts", "ch.onb" to "Onboarding",
        "me.server" to "Server", "me.out" to "Sign out", "me.scan" to "Scan QR", "me.site" to "The full site", "me.lang" to "The language follows your setting on the site",
        "scan.notOurs" to "The code leads to another site: {u}", "scan.locked" to "Your organization set the app's server on this phone.", "scan.open" to "Open in the browser",
        "locked" to "The system is not available right now. What is saved on the phone stays.", "retry" to "Try again", "err" to "{e}", "login.gallery" to "Scan from a gallery picture", "login.galleryNone" to "No code found in the picture.", "err.generic" to "That did not go through. Try again.", "err.server" to "The server has a problem. Try again in a moment.",
        "types.all" to "All types", "home.count" to "{n} posts", "home.path" to "Your onboarding", "home.pathGo" to "Continue",
        "post.share" to "Share", "post.stepsDone" to "{a} of {b} steps ticked", "post.reset" to "Clear the ticks", "post.mark" to "Tick as done",
        "onb.pct" to "{p}% done", "onb.left" to "{n} left", "notes.today" to "Today", "notes.earlier" to "Earlier",
        "me.posts" to "Posts", "me.saved" to "Saved", "me.path" to "Onboarding", "me.theme" to "Display", "me.conn" to "Connection",
        "theme.system" to "Device setting", "theme.light" to "Light", "theme.dark" to "Dark", "me.setup" to "Another phone: scan the code in Settings on the site.",
        "back" to "Back", "refresh" to "Refresh", "send" to "Send", "cancel" to "Cancel", "ago.now" to "now", "ago.m" to "{n} min ago",
        "ago.h" to "{n} h ago", "ago.d" to "{n} days ago", "public" to "Public network",
    )
}
