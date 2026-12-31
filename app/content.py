"""The content check on the server.

The interface checks every post while it is written and refuses to publish
when it finds something that must not be there. Someone who sends
data straight to the server skips the interface, so the server runs the same
blocking rules again. Only the rules that block in the organization are here:
the warnings stay in the interface, where the writer can decide.

The rules follow `scan()` in client/template.html. Keep the two in step.
"""
import re

ORG_DEFAULTS = {"chkPw": 1, "chkIp": 1, "chkPhone": 1}

PW_VALUE = re.compile(r"(password|passwd|pwd|pass|סיסמ[הא]|סיסמת\s+\S+|קוד\s+גישה|passcode|pin)\s*(?:[:=]|היא|זה|-)\s*(\S+)", re.I)
PW_HARMLESS = re.compile(r"^(של|לא|את|שלך|שלו|חדשה|ישנה|זמנית)$")
# the values are capped at 64 characters: unbounded, a long "admin=admin=..." took seconds to rule out
CREDS = [re.compile(r"\b(admin|root|user(name)?|שם\s*משתמש)\s*[:/=]\s*[^\s/,]{1,64}\s*[/,]\s*\S{1,64}", re.I),
         re.compile(r"\b(admin/admin|root/root|admin:admin)\b", re.I)]
KEYS = [re.compile(r"AKIA[0-9A-Z]{16}"), re.compile(r"gh[pousr]_[A-Za-z0-9]{30,}"), re.compile(r"xox[abprs]-[A-Za-z0-9-]{10,}"),
        re.compile(r"\bsk-[A-Za-z0-9_-]{20,}"), re.compile(r"(?<![A-Za-z0-9_-])eyJ[A-Za-z0-9_-]{8,}\.eyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}"),
        re.compile(r"-----BEGIN [A-Z ]*PRIVATE KEY-----")]
URL_CREDS = re.compile(r"\b[a-z]+://[^\s/:@]+:[^\s/@]+@", re.I)
URL_TOKEN = re.compile(r"[?&](token|key|apikey|api_key|secret|sig|signature|auth)=[^\s&]{6,}", re.I)
WIFI = re.compile(r"(wpa|psk|wifi|wi-fi|וויפיי|ויפיי|רשת\s+אלחוטית)[^\n]{0,30}(key|password|סיסמ[הא]|מפתח)\s*[:=]?\s*\S{6,}", re.I)
NINE = re.compile(r"\b\d{9}\b")
CARD = re.compile(r"\b(?:\d[ -]?){13,19}\b")


def id_ok(n: str) -> bool:
    """An Israeli ID number with a valid check digit."""
    if not re.fullmatch(r"\d{9}", n):
        return False
    s = 0
    for i, ch in enumerate(n):
        v = int(ch) * ((i % 2) + 1)
        s += v - 9 if v > 9 else v
    return s % 10 == 0


def luhn(n: str) -> bool:
    s, d = 0, False
    for ch in reversed(n):
        v = int(ch)
        if d:
            v *= 2
            if v > 9:
                v -= 9
        s += v
        d = not d
    return s % 10 == 0


def scan(text: str, org: dict):
    """The first blocking finding in the text, as the interface names it, or None."""
    o = lambda k: org.get(k, ORG_DEFAULTS[k])  # noqa: E731
    s = str(text or "")
    if o("chkPw"):
        m = PW_VALUE.search(s)
        if m and not PW_HARMLESS.match(m.group(2)):
            return "chk.pwVal"
        if any(r.search(s) for r in CREDS):
            return "chk.creds"
        if any(r.search(s) for r in KEYS):
            return "chk.key"
        if URL_CREDS.search(s):
            return "chk.urlCreds"
        if URL_TOKEN.search(s):
            return "chk.urlToken"
        if WIFI.search(s):
            return "chk.wifi"
    if o("chkPhone"):
        if any(id_ok(x) for x in NINE.findall(s)):
            return "chk.id"
        for x in CARD.findall(s):
            digits = re.sub(r"\D", "", x)
            if len(digits) >= 13 and luhn(digits):
                return "chk.card"
    return None


def _texts(v):
    if isinstance(v, str):
        yield v
    elif isinstance(v, list):
        for x in v:
            yield from _texts(x)
    elif isinstance(v, dict):
        for k, x in v.items():
            if k in ("id", "by", "byId", "unit", "region", "d", "type", "lang", "icon", "vis", "photo", "src", "data"):
                continue
            yield from _texts(x)


def check_record(org: dict, rec: dict):
    """Run the blocking rules over every text a post, an answer or a comment holds."""
    return scan("\n".join(_texts(rec)), org)
