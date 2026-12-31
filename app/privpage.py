"""The organization's full privacy policy as a page of the system: GET /privacy-policy (The administrator fills it with a wizard in Settings (org.privacyPolicy); the page is built from a template that
follows the Israeli Privacy Protection Law, 1981, as amended in amendment 13 (in force 14.8.2025):
  section 11  what the notice must say when data is collected: whether giving it is required or by consent and what
              happens without it, the purpose, who controls the data and how to reach them, to whom it is passed and
              why, and the rights to see and to correct it (the Privacy Protection Authority's page on the duties of a
              database controller, gov.il "InfoDuties");
  section 13  the right to see one's data, in Hebrew, Arabic or English, free of charge; the answer within 30 days
              (regulation 2 of the regulations on the conditions for access);
  section 14  the right to ask to correct or delete data that is not right, complete, clear or up to date;
  section 16  confidentiality; section 17 and the Data Security Regulations, 2017: security.
A template, not legal advice: the wizard says so to the administrator. Public on purpose, like the notice before
sign-in, so anyone asked for data can read it first.
"""
import html
import time

from fastapi import APIRouter, Request
from fastapi.responses import HTMLResponse

from . import db, store

router = APIRouter()

# what Kohai keeps, as the wizard offers it (keys stored in org.privacyPolicy.data)
DATA = {
    "account": ("שם, שם משתמש ומייל של העבודה", "Name, username and work email"),
    "phone": ("טלפון, אם נמסר", "Phone, if given"),
    "job": ("תפקיד, יחידה ואזור", "Job, unit and area"),
    "photo": ("תמונת פרופיל ותמונת רקע, אם הועלו", "Profile and cover picture, if uploaded"),
    "posts": ("פרסומים, תגובות, תשובות, הצבעות ושמירות", "Posts, comments, answers, votes and saved items"),
    "files": ("תמונות, סרטונים וקבצים שהועלו לפרסומים", "Pictures, videos and files added to posts"),
    "learn": ("התקדמות בחפיפה, תרגולים ותשובות בהם, וסימונים של החונך", "Onboarding progress, practice answers and the mentor's marks"),
    "activity": ("פעילות במערכת: מה נקרא ומתי, וחיפושים", "Activity: what was read and when, and searches"),
    "log": ("יומן כניסות ופעולות, כולל כתובת IP ושעה", "A log of sign-ins and actions, with IP address and time"),
    "device": ("סוג הדפדפן או המכשיר בכניסה", "The browser or device used to sign in"),
    "phone_id": ("באפליקציה: מזהה קבוע של הטלפון וכתובת ה-IP שלו ברשת שבה הוא מחובר (ווייפיי, סלולר או VPN), ליד כל פעולה ביומן",
                 "In the app: a fixed id of the phone and its IP address on the network it uses (Wi-Fi, mobile data or VPN), next to every action in the log"),
}
PURPOSES = {
    "knowledge": ("לרכז את הידע של הצוות ולהציג אותו למי שמורשה", "To keep the team's knowledge and show it to those allowed"),
    "onboarding": ("לנהל חפיפה, תרגול והדרכה של עובדים", "To run onboarding, practice and training"),
    "mail": ("לשלוח מיילים של המערכת: חשבון חדש, קודי כניסה, התראות וסיכומים", "To send the system's emails: new account, sign-in codes, alerts and digests"),
    "security": ("לאבטח את המערכת ולבדוק תקלות ושימוש לרעה", "To keep the system secure and look into faults and misuse"),
    "insight": ("להציג למנהלים מה חסר בידע ומי מכיר כל תחום", "To show managers what knowledge is missing and who knows each field"),
}
SHARE = {
    "host": ("ספק האחסון או השרתים שהמערכת רצה עליהם", "The hosting or server provider the system runs on"),
    "mail": ("ספק שרת המייל שדרכו נשלחים המיילים", "The mail provider the emails are sent through"),
    "backup": ("המקום שבו נשמרים הגיבויים", "Where the backups are kept"),
    "it": ("צוות ה-IT או ספק התמיכה של הארגון", "The organization's IT team or support provider"),
}
FIELDS = ("on", "addr", "dpoName", "dpoMail", "data", "dataOther", "purposes", "purposeOther", "share", "shareOther",
          "abroad", "keep", "updated", "terms", "ack")


def clean(pp):
    """Only the known fields, with lengths kept small; used by the page and by the settings save."""
    pp = pp if isinstance(pp, dict) else {}
    out = {"on": bool(pp.get("on")), "ack": bool(pp.get("ack"))}
    out["terms"] = str(pp.get("terms") or "")[:3000]
    for k in ("addr", "dpoName", "dpoMail", "dataOther", "purposeOther", "shareOther", "abroad", "keep", "updated"):
        out[k] = str(pp.get(k) or "")[:600]
    for k, allowed in (("data", DATA), ("purposes", PURPOSES), ("share", SHARE)):
        v = pp.get(k)
        out[k] = [x for x in (v if isinstance(v, list) else []) if isinstance(x, str) and x in allowed]  # a nested list gave 500
    return out


T = {
    "he": {
        "title": "מדיניות הפרטיות", "of": "של {org}", "lead": "מה נשמר עליך במערכת Kohai של {org}, למה, מי רואה אותו, ומה הזכויות שלך.",
        "who": "מי אחראי על המידע", "whoP": "בעל השליטה במאגר הוא {owner}.", "addr": "כתובת: {x}",
        "dpo": "הממונה על הגנת הפרטיות: {x}", "contactH": "פניות בנושא פרטיות: {x}",
        "what": "איזה מידע נשמר", "why": "למה המידע נאסף", "must": "האם חובה למסור את המידע",
        "share": "למי המידע מועבר", "shareNone": "המידע לא מועבר לאף גורם מחוץ לארגון, מלבד מה שהחוק מחייב.",
        "shareLead": "המידע נשמר בשרת של הארגון. גורמים שמטפלים בו בשם הארגון:",
        "shareEnd": "הם מקבלים רק את מה שנדרש לשירות שלהם, ומחויבים לשמור עליו בסוד.",
        "abroad": "העברה אל מחוץ לישראל", "keep": "כמה זמן המידע נשמר",
        "keepDef": "המידע נשמר כל עוד החשבון פעיל. כשחשבון נמחק, נמחקים השם, המייל, הסיסמה והפרטים האישיים. יומן הפעולות נשמר {m} חודשים, כפי שתקנות אבטחת המידע דורשות, והגיבויים נמחקים לפי מה שנקבע בהגדרות.",
        "sec": "אבטחת המידע",
        "secP": "הגישה למידע היא לפי הרשאות: כל אחד רואה רק את מה שמותר לו. הסיסמאות לא נשמרות כמו שהן, החיבור לאתר מוצפן, ויש יומן פעולות. מי שעובד עם המידע מחויב לשמור עליו בסוד (סעיף 16 לחוק). האבטחה נעשית לפי תקנות הגנת הפרטיות (אבטחת מידע), התשע\"ז-2017.",
        "rights": "הזכויות שלך",
        "r1": "לעיין במידע שנשמר עליך, בעברית, בערבית או באנגלית, בלי תשלום (סעיף 13 לחוק). התשובה תגיע תוך 30 ימים.",
        "r2": "לבקש לתקן או למחוק מידע שאינו נכון, שלם, ברור או מעודכן (סעיף 14 לחוק).",
        "r3": "רוב הפרטים אפשר לראות ולתקן לבד, ב\"הגדרות\" במערכת. שם אפשר גם להוריד עותק של המידע שלך.",
        "r4": "אם בקשה נדחתה או לא נענתה בזמן, אפשר לפנות לבית משפט השלום, או להגיש תלונה לרשות להגנת הפרטיות.",
        "how": "איך פונים", "howP": "פונים בכתב אל {x}. כדאי לכתוב בפנייה מה מבקשים ואת שם המשתמש במערכת.",
        "howAdmin": "פונים בכתב למנהל המערכת בארגון.",
        "upd": "עודכן לאחרונה: {x}", "notSet": "הארגון עוד לא פרסם מדיניות פרטיות מלאה.",
        "law": "המדיניות נכתבה לפי חוק הגנת הפרטיות, התשמ\"א-1981, כפי שתוקן בתיקון 13.",
        "other": "ועוד: {x}", "lang": "English",
    },
    "en": {
        "title": "Privacy policy", "of": "of {org}", "lead": "What the Kohai system of {org} keeps about you, why, who sees it, and your rights.",
        "who": "Who is responsible for the data", "whoP": "The controller of the database is {owner}.", "addr": "Address: {x}",
        "dpo": "Privacy protection officer: {x}", "contactH": "Privacy requests: {x}",
        "what": "What data is kept", "why": "Why the data is collected", "must": "Is giving the data required",
        "share": "Who the data is passed to", "shareNone": "The data is not passed to anyone outside the organization, except where the law requires it.",
        "shareLead": "The data is kept on the organization's server. Those who handle it on the organization's behalf:",
        "shareEnd": "They get only what their service needs, and must keep it confidential.",
        "abroad": "Transfer outside Israel", "keep": "How long the data is kept",
        "keepDef": "The data is kept while the account is active. When an account is deleted, its name, email, password and personal details are deleted. The activity log is kept for {m} months, as the data security regulations require, and backups are removed as set in Settings.",
        "sec": "Data security",
        "secP": "Access to the data goes by permissions: each person sees only what they are allowed to. Passwords are not stored as typed, the connection to the site is encrypted, and actions are logged. Everyone who works with the data must keep it confidential (section 16 of the law). Security follows the Privacy Protection (Data Security) Regulations, 2017.",
        "rights": "Your rights",
        "r1": "To see the data kept about you, in Hebrew, Arabic or English, free of charge (section 13 of the law). The answer comes within 30 days.",
        "r2": "To ask to correct or delete data that is not right, complete, clear or up to date (section 14 of the law).",
        "r3": "Most details can be seen and corrected by yourself, in \"Settings\" in the system, where you can also download a copy of your data.",
        "r4": "If a request is refused or not answered in time, you can go to the magistrates' court or complain to the Privacy Protection Authority.",
        "how": "How to make a request", "howP": "Write to {x}. Say what you ask for and your username in the system.",
        "howAdmin": "Write to the organization's system administrator.",
        "upd": "Last updated: {x}", "notSet": "The organization has not published a full privacy policy yet.",
        "law": "Written according to the Privacy Protection Law, 1981, as amended in amendment 13.",
        "other": "Also: {x}", "lang": "עברית",
    },
}


def render(org, lang):
    t = T[lang]
    e = lambda s: html.escape(str(s or ""))
    i = 0 if lang == "he" else 1
    nm = org.get("name") if isinstance(org.get("name"), dict) else {}
    org_name = nm.get(lang) or nm.get("he") or nm.get("en") or "Kohai"
    pp = clean(org.get("privacyPolicy"))
    owner = org.get("privacyOwner") or org_name
    contact = ", ".join(x for x in (org.get("privacyRole"), org.get("privacyName"), org.get("privacyContact"), org.get("privacyPhone")) if x)
    parts = []
    sec = lambda h, body: parts.append(f"<section><h2>{e(h)}</h2>{body}</section>")
    if not pp["on"]:
        body = f"<p>{e(t['notSet'])}</p>"
    else:
        who = f"<p>{e(t['whoP'].format(owner=owner))}</p>"
        if pp["addr"]:
            who += f"<p>{e(t['addr'].format(x=pp['addr']))}</p>"
        if pp["dpoName"] or pp["dpoMail"]:
            who += f"<p>{e(t['dpo'].format(x=', '.join(x for x in (pp['dpoName'], pp['dpoMail']) if x)))}</p>"
        if contact:
            who += f"<p>{e(t['contactH'].format(x=contact))}</p>"
        sec(t["who"], who)
        if _pub():
            sec(P[lang]["netT"], "".join(f"<p>{e(P[lang][k])}</p>" for k in ("net1", "net2", "net3")))
            sec(P[lang]["seeT"], "<ul>" + "".join(f"<li>{e(P[lang][k])}</li>" for k in ("see1", "see2", "see3", "see4")) + "</ul>")
        li = lambda keys, cat, other: "<ul>" + "".join(f"<li>{e(cat[k][i])}</li>" for k in keys) + \
            (f"<li>{e(t['other'].format(x=other))}</li>" if other else "") + "</ul>"
        sec(t["what"], li(pp["data"] or list(DATA), DATA, pp["dataOther"]))
        sec(t["why"], li(pp["purposes"] or list(PURPOSES), PURPOSES, pp["purposeOther"]))
        duty = org.get("privacyDuty") or ("החוק לא מחייב למסור את המידע. בלי שם, שם משתמש ומייל אי אפשר לפתוח חשבון במערכת."
                                          if lang == "he" else "No law requires you to give this data. Without a name, a username and an email, an account cannot be opened.")
        sec(t["must"], f"<p>{e(duty)}</p>")
        if pp["share"] or pp["shareOther"]:
            sec(t["share"], f"<p>{e(t['shareLead'])}</p>" + li(pp["share"], SHARE, pp["shareOther"]) + f"<p>{e(t['shareEnd'])}</p>")
        else:
            sec(t["share"], f"<p>{e(t['shareNone'])}</p>")
        if pp["abroad"]:
            sec(t["abroad"], f"<p>{e(pp['abroad'])}</p>")
        months = round(store.log_days(org) / 30.4)
        sec(t["keep"], f"<p>{e(pp['keep'] or t['keepDef'].format(m=months))}</p>")
        sec(t["sec"], f"<p>{e(t['secP'])}</p>")
        sec(t["rights"], "<ul>" + "".join(f"<li>{e(t[k])}</li>" for k in ("r1", "r2", "r3", "r4")) + "</ul>")
        mail = pp["dpoMail"] or org.get("privacyContact")
        sec(t["how"], f"<p>{e(t['howP'].format(x=mail)) if mail else e(t['howAdmin'])}</p>")
        if _pub():
            parts.append(f"<section><h2>{e(P[lang]['termsT'])}</h2><p><a href=\"/terms-of-use?lang={lang}\">{e(P[lang]['termsL'])}</a></p></section>")
        body = "".join(parts) + f"<p class=\"m\">{e(t['law'])}</p>" + (f"<p class=\"m\">{e(t['upd'].format(x=pp['updated']))}</p>" if pp["updated"] else "")
    other = "en" if lang == "he" else "he"
    d = "rtl" if lang == "he" else "ltr"
    return f"""<!DOCTYPE html><html lang="{lang}" dir="{d}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{e(t['title'])} · {e(org_name)}</title><style>
body{{font-family:system-ui,'Segoe UI',Arial,sans-serif;background:#f4f9fe;color:#0e2a47;margin:0;line-height:1.7}}
main{{max-width:760px;margin:0 auto;padding:28px 20px 60px}}h1{{font-size:26px;margin:0 0 4px}}.lead{{color:#4a5e75;margin:0 0 20px}}
section{{background:#fff;border:1px solid #dbe6f1;border-radius:14px;padding:14px 18px;margin:12px 0}}h2{{font-size:17px;margin:0 0 6px}}
p{{margin:6px 0}}ul{{margin:6px 0;padding-inline-start:20px}}.m{{color:#4a5e75;font-size:13px}}a{{color:#0053C5}}.top{{display:flex;justify-content:space-between;align-items:center;gap:10px}}
@media (prefers-color-scheme:dark){{body{{background:#0b1422;color:#e6eef7}}section{{background:#111d2e;border-color:#22344b}}.lead,.m{{color:#9fb2c8}}a{{color:#8cc4f0}}}}
</style></head><body><main><div class="top"><h1>{e(t['title'])}</h1><a href="?lang={other}" lang="{other}">{e(t['lang'])}</a></div>
<p class="lead">{e(t['lead'].format(org=org_name))}</p>{body}</main></body></html>"""


def public_ready(org):
    """A public network opens sign-up only with the policy and the terms of use published, and the operator's
    confirmation that he knows what running a public network means."""
    pp = clean(org.get("privacyPolicy"))
    return pp["on"] and pp["ack"]


def _pub():
    from . import pubnet
    return pubnet.kind() == "public"


@router.get("/privacy-policy")
def privacy_policy(req: Request, lang: str = ""):
    org = db.master_ro().get("org") or {}
    if lang not in ("he", "en"):
        lang = "en" if (req.headers.get("accept-language") or "").lower().startswith("en") else "he"
    return HTMLResponse(render(org, lang), headers={"Content-Security-Policy": "default-src 'none'; style-src 'unsafe-inline'",
                                                   "X-Frame-Options": "SAMEORIGIN", "Referrer-Policy": "same-origin",
                                                   "Cache-Control": "no-store", "X-Content-Type-Options": "nosniff"})


@router.get("/api/privacy-policy/catalog")
def catalog():
    """The choices the wizard shows, in both languages, so site and app use the same list."""
    return {"data": DATA, "purposes": PURPOSES, "share": SHARE, "fields": FIELDS, "stamp": time.strftime("%d.%m.%Y")}


# a public network: who runs it, and what everyone sees, in the privacy policy, and the terms of use as a page of their own
P = {
    "he": {
        "netT": "זו רשת ציבורית",
        "net1": "Kohai היא תוכנה בקוד פתוח, וכל אחד יכול להתקין איתה רשת ציבורית. את הרשת הזו מפעיל מי שמופיע בסעיף \"מי אחראי על המידע\", ולא Vesta Core Labs.",
        "net2": "מי שמפעיל את השרת מחזיק את כל המידע שנשמר בו ויכול לראות אותו: את כתובת המייל, את הפרטים שנמסרו בהרשמה ואת יומן הפעולות. לפני ההרשמה כדאי לוודא שאתם סומכים על המפעיל.",
        "net3": "כל מה שמתפרסם כאן גלוי לכל מי שנרשם לרשת, וכל אחד עם מייל יכול להירשם. לא מפרסמים כאן שמות של לקוחות, כתובות, סיסמאות, פרטים של רשת פנימית, פרטים אישיים של אנשים אחרים או כל דבר שלא הייתם מפרסמים בפומבי.",
        "seeT": "מי רואה מה",
        "see1": "כל החברים ברשת: הפרסומים, התשובות והתגובות, וליד כל אחד את השם, התפקיד והחברה, כפי שבחרתם להציג אותם. אפשר להציג שם מלא, שם פרטי ואות, או בלי שם.",
        "see2": "מנהלי הרשת: גם את כתובת המייל, את הפרטים שנמסרו בהרשמה, את מועד אישור התנאים ואת יומן הפעולות (כניסות, פרסומים ושינויים, עם כתובת IP ושעה).",
        "see3": "פרסום שמחקתם נמחק מהרשת, אבל מי שכבר קרא אותו או העתיק אותו יכול לשמור עותק. לכן לא מפרסמים דבר שלא הייתם רוצים שיישאר.",
        "see4": "מחיקת החשבון מוחקת את השם, המייל, הסיסמה והפרטים האישיים. הפרסומים נשארים בשם \"משתמש שנמחק\", אלא אם מנהלי הרשת קבעו אחרת.",
        "termsT": "תנאי השימוש", "termsL": "תנאי השימוש של הרשת",
    },
    "en": {
        "netT": "This is a public network",
        "net1": "Kohai is open source software, and anyone can install a public network with it. This network is run by whoever is named under \"Who is responsible for the data\", not by Vesta Core Labs.",
        "net2": "Whoever runs the server holds all the data kept on it and can see it: the email address, the details given on sign-up and the activity log. Before signing up, make sure you trust the operator.",
        "net3": "Everything posted here is seen by everyone signed up to the network, and anyone with an email can sign up. Do not post customer names, addresses, passwords, internal network details, other people's personal details or anything you would not publish openly.",
        "seeT": "Who sees what",
        "see1": "All members: the posts, answers and comments, each with the name, job title and company as you chose to show them. You can show a full name, a first name and initial, or no name.",
        "see2": "The network admins: also the email address, the details given on sign-up, when the terms were accepted, and the activity log (sign-ins, posts and changes, with IP address and time).",
        "see3": "A post you delete is removed from the network, but whoever already read or copied it may keep a copy. So do not post anything you would not want to stay.",
        "see4": "Deleting the account deletes the name, email, password and personal details. The posts stay under \"Deleted user\", unless the network admins decided otherwise.",
        "termsT": "Terms of use", "termsL": "The network's terms of use",
    },
}

TERMS = {
    "he": {"title": "תנאי השימוש", "lead": "התנאים לשימוש ברשת הציבורית {org}. ההרשמה לרשת היא הסכמה להם.",
           "s": [("מי מפעיל את הרשת", ["הרשת מופעלת על ידי {owner}. {contact}", "Kohai היא תוכנה בקוד פתוח של Vesta Core Labs. Vesta Core Labs לא מפעילה את הרשת הזו, לא מחזיקה את המידע שבה ולא אחראית לתוכן שלה."]),
                 ("למי הרשת מיועדת", ["לאנשי מקצוע שרוצים לשתף ידע בתחום שלהם: מדריכים, תקלות שנפתרו, שאלות ותשובות. חשבון אחד לכל אדם, עם שם ומייל אמיתיים."]),
                 ("מה אסור לפרסם", ["פרטים של לקוחות, כתובות של אתרים, סיסמאות ופרטים של רשת פנימית.", "פרטים אישיים של אנשים אחרים, תמונות שלהם או מידע עליהם בלי רשות.", "תוכן פוגע, מאיים, מטעה או בלתי חוקי, ופרסום או הצפה.", "תוכן שמישהו אחר הוא בעל הזכויות בו, בלי רשות."]),
                 ("המידע ברשת", ["המדריכים והתשובות נכתבים על ידי החברים, ויכולים להיות שגויים, חסרים או לא מעודכנים. עבודה עם חשמל, גז, גובה או ציוד מסוכן נעשית רק לפי הדין, ובידי מי שמוסמך לה. השימוש במידע הוא על אחריותכם."]),
                 ("מה שאתם מפרסמים", ["הזכויות בתוכן נשארות שלכם. בפרסום אתם מרשים להציג אותו לחברי הרשת, כל עוד הוא מפורסם. אתם אחראים למה שאתם מפרסמים."]),
                 ("הסרה וסגירת חשבון", ["מנהלי הרשת רשאים להסתיר או למחוק פרסום, ולהשבית או להסיר חשבון שמפר את התנאים. כשחשבון מוסר מהרשת, אפשר לשלוח לבעליו מייל עם הסיבה.", "אפשר למחוק את החשבון שלכם בכל זמן, מהפרופיל."]),
                 ("פרטיות", ["מה נשמר עליכם, מי רואה אותו ומה הזכויות שלכם כתוב במדיניות הפרטיות של הרשת."]),
                 ("בלי אחריות", ["הרשת ניתנת כמו שהיא. המפעיל לא מתחייב שהיא תפעל בלי הפסקה או בלי תקלות, ולא יהיה אחראי לנזק שנגרם משימוש במידע שבה, ככל שהדין מתיר."]),
                 ("שינויים", ["המפעיל יכול לעדכן את התנאים. שינוי מהותי יפורסם ברשת לפני שייכנס לתוקף."]),
                 ("הדין", ["על התנאים חל הדין הישראלי."])],
           "more": "תנאים נוספים של המפעיל", "priv": "מדיניות הפרטיות", "upd": "עודכן לאחרונה: {x}", "notSet": "מנהלי הרשת עוד לא פרסמו תנאי שימוש.",
           "tmpl": "התנאים נבנו מתבנית. הם לא ייעוץ משפטי.", "lang": "English", "contact": "פניות: {x}."},
    "en": {"title": "Terms of use", "lead": "The terms for using the public network {org}. Signing up to the network means accepting them.",
           "s": [("Who runs the network", ["The network is run by {owner}. {contact}", "Kohai is open source software by Vesta Core Labs. Vesta Core Labs does not run this network, does not hold its data and is not responsible for its content."]),
                 ("Who the network is for", ["Professionals who want to share knowledge in their field: guides, fixed faults, questions and answers. One account per person, with a real name and email."]),
                 ("What may not be posted", ["Customer details, site addresses, passwords and internal network details.", "Other people's personal details, pictures of them or information about them without permission.", "Offensive, threatening, misleading or unlawful content, and advertising or flooding.", "Content someone else holds the rights to, without permission."]),
                 ("The information on the network", ["Guides and answers are written by the members and can be wrong, incomplete or out of date. Work with electricity, gas, heights or dangerous equipment is done only as the law requires, by someone qualified for it. You use the information at your own risk."]),
                 ("What you post", ["The rights in your content stay yours. By posting you allow it to be shown to the network's members while it is posted. You are responsible for what you post."]),
                 ("Removal and closing accounts", ["The network admins may hide or delete a post, and disable or remove an account that breaks the terms. When an account is removed from the network, its owner may be emailed the reason.", "You can delete your account at any time, from your profile."]),
                 ("Privacy", ["What is kept about you, who sees it and your rights are in the network's privacy policy."]),
                 ("No warranty", ["The network is provided as it is. The operator does not promise it will work without breaks or faults, and is not liable for damage from using its information, as far as the law allows."]),
                 ("Changes", ["The operator may update the terms. A material change is posted on the network before it takes effect."]),
                 ("Law", ["These terms are governed by Israeli law."])],
           "more": "The operator's further terms", "priv": "Privacy policy", "upd": "Last updated: {x}", "notSet": "The network admins have not published terms of use yet.",
           "tmpl": "The terms were built from a template. They are not legal advice.", "lang": "עברית", "contact": "Contact: {x}."},
}


def render_terms(org, lang):
    t = TERMS[lang]
    e = lambda x: html.escape(str(x or ""))
    nm = org.get("name") if isinstance(org.get("name"), dict) else {}
    org_name = nm.get(lang) or nm.get("he") or nm.get("en") or "Kohai"
    pp = clean(org.get("privacyPolicy"))
    owner = org.get("privacyOwner") or org_name
    contact = ", ".join(x for x in (org.get("privacyName"), org.get("privacyContact") or pp["dpoMail"], org.get("privacyPhone")) if x)
    if not public_ready(org):
        body = f"<section><p>{e(t['notSet'])}</p></section>"
    else:
        parts = []
        for h, ps in t["s"]:
            items = [p.format(owner=owner, contact=t["contact"].format(x=contact) if contact else "").strip() for p in ps]
            inner = f"<p>{e(items[0])}</p>" + ("<ul>" + "".join(f"<li>{e(x)}</li>" for x in items[1:]) + "</ul>" if len(items) > 2 else
                                               "".join(f"<p>{e(x)}</p>" for x in items[1:]))
            parts.append(f"<section><h2>{e(h)}</h2>{inner}</section>")
        if pp["terms"].strip():
            parts.append(f"<section><h2>{e(t['more'])}</h2>" + "".join(f"<p>{e(x)}</p>" for x in pp["terms"].splitlines() if x.strip()) + "</section>")
        parts.append(f"<section><p><a href=\"/privacy-policy?lang={lang}\">{e(t['priv'])}</a></p></section>")
        body = "".join(parts) + f"<p class=\"m\">{e(t['tmpl'])}</p>" + (f"<p class=\"m\">{e(t['upd'].format(x=pp['updated']))}</p>" if pp["updated"] else "")
    other = "en" if lang == "he" else "he"
    d = "rtl" if lang == "he" else "ltr"
    page = render(org, lang)
    style = page[page.index("<style>"):page.index("</style>") + 8]
    return f"""<!DOCTYPE html><html lang="{lang}" dir="{d}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{e(t['title'])} · {e(org_name)}</title>{style}</head><body><main><div class="top"><h1>{e(t['title'])}</h1><a href="?lang={other}" lang="{other}">{e(t['lang'])}</a></div>
<p class="lead">{e(t['lead'].format(org=org_name))}</p>{body}</main></body></html>"""


@router.get("/terms-of-use")
def terms_of_use(req: Request, lang: str = ""):
    org = db.master_ro().get("org") or {}
    if lang not in ("he", "en"):
        lang = "en" if (req.headers.get("accept-language") or "").lower().startswith("en") else "he"
    return HTMLResponse(render_terms(org, lang), headers={"Content-Security-Policy": "default-src 'none'; style-src 'unsafe-inline'",
                                                         "X-Frame-Options": "SAMEORIGIN", "Referrer-Policy": "same-origin",
                                                         "Cache-Control": "no-store", "X-Content-Type-Options": "nosniff"})
