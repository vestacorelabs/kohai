"""Real email over SMTP.

Messages go into the mail_outbox table first and a background thread sends
them, so a slow or broken mail server never blocks the page. The server
settings come from the organization settings page. Until they are set, mail
goes to SMTP_HOST from the environment (the Mailpit test inbox in docker compose),
and without it, waits in the outbox.
The SMTP password is stored encrypted and never sent back to the browser.
"""
import base64
import json
import os
import re
import secrets
from html import escape as html_escape
import queue
import smtplib
import ssl
import threading
import time
from email.message import EmailMessage
from email.utils import formataddr, make_msgid


from . import config, db

_I18N = None
_q: "queue.Queue[int]" = queue.Queue()
_thread = None


def i18n():
    global _I18N
    if _I18N is None:
        p = config.WEB_DIR / "i18n.json"
        _I18N = json.loads(p.read_text(encoding="utf-8")) if p.exists() else {"he": {}, "en": {}}
    return _I18N


# a public network has no onboarding: its summaries speak of posts only
PUBLIC_WORDS = {
    "en": {"mail.digest": "What happened in your posts since your last summary:",
           "mail.digestDay": "What happened in your posts in the last day:", "pv.anonWho": "Anonymous"},
    "he": {"mail.digest": "מה קרה בפרסומים שלך מאז הסיכום הקודם:",
           "mail.digestDay": "מה קרה בפרסומים שלך ביממה האחרונה:", "pv.anonWho": "משתמש אנונימי"},
}


def t(lang, key, **v):
    pub = None
    if key in PUBLIC_WORDS["en"]:
        try:
            from . import pubnet
            if pubnet.kind() == "public":
                pub = PUBLIC_WORDS.get(lang, PUBLIC_WORDS["en"]).get(key)
        except Exception:
            pass
    s = pub or i18n().get(lang, {}).get(key) or i18n().get("en", {}).get(key) or key
    for k, val in v.items():
        s = s.replace("{" + k + "}", str(val))
    return s


# Stored secrets (mail server password, Microsoft 365 client secret) are encrypted with AES-256-GCM.
# A 256-bit key keeps a large margin even against a quantum computer (Grover's search only halves the key
# strength).
_GCM = "g1:"


# the label bound to every stored secret
AAD = b"kohai-secret"


def _gcm():
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM
    kp = config.DATA_DIR / "secret256.key"
    if not kp.exists():
        kp.write_bytes(base64.b64encode(AESGCM.generate_key(bit_length=256)))
        kp.chmod(0o600)
    return AESGCM(base64.b64decode(kp.read_bytes().strip()))


def encrypt_secret(s: str) -> str:
    nonce = os.urandom(12)
    return _GCM + base64.b64encode(nonce + _gcm().encrypt(nonce, s.encode(), AAD)).decode()


def decrypt_secret(s: str) -> str:
    try:
        if s.startswith(_GCM):
            raw = base64.b64decode(s[len(_GCM):])
            return _gcm().decrypt(raw[:12], raw[12:], AAD).decode()
        return ""
    except Exception:
        return ""


def org_name(master, lang):
    n = master.get("org", {}).get("name", {})
    return n.get(lang) or n.get("en") or n.get("he") or ""


def user_lang(master, user):
    # the person's own language; English until they choose Hebrew (the organization sets no language)
    return "he" if user.get("lang") == "he" else "en"


BUTTONS = {"invite": "mail.b.invite", "welcome": "mail.b.signin", "reset": "mail.b.signin", "onbStart": "mail.b.path",
           "taskWait": "mail.b.approve", "taskBack": "mail.b.path", "answer": "mail.b.answer", "accepted": "mail.b.post",
           "gaps": "mail.b.gaps", "offboard": "mail.b.signin", "pwChanged": "mail.b.signin",
           "comment": "mail.b.post", "taskOk": "mail.b.path", "digest": "mail.b.signin", "digestDay": "mail.b.signin",
           "drillSet": "mail.b.drill"}
# the marks of the system and of Vesta Core Labs, at the bottom of every email.
# PNG, because many mail programs do not show SVG. Inside the email (cid:).
MARKS = {"kohaimark": "mail-kohai.png", "vclmark": "mail-vcl.png", "kohailockup": "mail-kohai-lockup.png"}


def marks():
    """[(cid, bytes)] of the marks that exist in brand/."""
    from . import config
    out = []
    for cid, name in MARKS.items():
        try:
            out.append((cid, (config.BRAND_DIR / name).read_bytes()))
        except OSError:
            pass
    return out


LOGO_CID = "orglogo"  # the organization's logo travels inside the email (cid:), not as a link to the server


def _h(x):
    return html_escape(str(x), quote=True)


KIND_GROUP = {"welcome": "account", "reset": "account", "pwChanged": "account", "mfa": "account", "invite": "account",
              "offboard": "account", "onbStart": "onb", "taskWait": "onb", "taskOk": "onb", "taskBack": "onb", "drillSet": "onb",
              "comment": "posts", "answer": "posts", "accepted": "posts", "digest": "reports", "digestDay": "reports",
              "gaps": "reports"}
GROUP_COLOR = {"account": "#0053C5", "onb": "#0f7b5f", "posts": "#6a43b8", "reports": "#a35f00"}
BOX = {"comment": "mail.box.post", "answer": "mail.box.post", "accepted": "mail.box.post", "taskWait": "mail.box.task",
       "taskOk": "mail.box.task", "taskBack": "mail.box.task", "drillSet": "mail.box.drill"}
# account and security emails always go out; the organization chooses about the rest (Settings, Emails the system sends)
MUST = {"welcome", "reset", "pwChanged", "mfa", "verify"}
MANAGE_KINDS = {"comment", "answer", "accepted", "taskWait", "taskOk", "taskBack", "digest", "digestDay", "gaps", "drillSet"}


def allowed(master, kind):
    if kind in MUST:
        return True
    on = (master.get("org") or {}).get("mailOn") or {}
    return not (isinstance(on, dict) and on.get(kind) == 0)


WORD_LINK = re.compile(r"\[\[([^|\]]+)\|(https?://[^\]\s]+)\]\]", re.I)


def plain_links(text):
    """The plain text version of [[words|address]]: the words, then the address."""
    return WORD_LINK.sub(lambda m: f"{m.group(1)} ({m.group(2)})", text)


def _dir_of(text):
    """rtl when the first letter is Hebrew (or Arabic), otherwise ltr: the direction a line of a list takes."""
    for ch in str(text):
        if "\u0590" <= ch <= "\u08ff":
            return "rtl"
        if ch.isalpha():
            return "ltr"
    return "rtl"


def _tint(hex_color, keep):
    """The colour mixed with white (keep = how much of the colour stays). Mail programs do not all read 8-digit hex."""
    h = hex_color.lstrip("#")
    r, g, b = (int(h[i:i + 2], 16) for i in (0, 2, 4))
    return "#%02x%02x%02x" % tuple(round(255 - (255 - x) * keep) for x in (r, g, b))


def _host(u):
    from urllib.parse import urlsplit
    try:
        return (urlsplit(u).netloc or "").lower()
    except ValueError:
        return ""


def html_mail(lang, org, subject, hi, body, code="", code_note="", button="", link="", alt="", why="", foot="", logo="",
              quote="", items=None, kind="", label="", box=None, manage="", manage_link="", brand="Kohai", after="",
              own=()):
    """The designed email. One column. A tinted head with the
    kind of email and its title, the body, one main button, then the footer: why it came, and the Kohai logo with its
    slogan, "by Vesta Core Labs" under it. Tables and inline styles, because mail programs ignore style sheets."""
    rtl = lang == "he"
    d = "rtl" if rtl else "ltr"
    al, far = ("right", "left") if rtl else ("left", "right")
    font = "font-family:'Segoe UI',Arial,'Noto Sans Hebrew',sans-serif"
    color = GROUP_COLOR.get(KIND_GROUP.get(kind, ""), "#0053C5")
    soft, edge = _tint(color, .07), _tint(color, .2)
    ink, sub, line = "#13253a", "#5b6f86", "#e3e9f0"

    def p(x, st=""):
        return f'<p style="margin:0 0 14px;font-size:15.5px;line-height:1.7;color:{ink};{st}">{x}</p>'
    body_html = "<br>".join(_h(line_) for line_ in body.split("\n"))
    # Links go only to this server's own address. The text carries what people wrote (a title, a name), and an
    # address written there became a link in an email that comes from the organization: a ready phishing link.
    # Any other address stays plain text.
    own = {h for h in (own or ()) if h}
    linkable = lambda u: _host(u.replace("&amp;", "&")) in own
    # a link on words, written [[words|address]] in the text
    import re as _re
    words = []

    def _keep(m):
        if not linkable(m.group(2)):
            return m.group(1)
        words.append(f'<a href="{m.group(2)}" style="color:{color};font-weight:600">{m.group(1)}</a>')
        return f"\x00{len(words) - 1}\x00"
    body_html = WORD_LINK.sub(_keep, body_html)
    # an address in the text: a link, left to right, kept whole in a Hebrew line
    body_html = _re.sub(r'(https?://[^\s<"\x00]+)', lambda m: (f'<a href="{m.group(1)}" dir="ltr" style="direction:ltr;unicode-bidi:isolate;'
                        f'color:{color};word-break:normal;overflow-wrap:anywhere">{m.group(1)}</a>') if linkable(m.group(1)) else
                        f'<span dir="ltr" style="direction:ltr;unicode-bidi:isolate">{m.group(1)}</span>', body_html)
    body_html = _re.sub("\x00(\\d+)\x00", lambda m: words[int(m.group(1))], body_html)
    # the organization's name stays on one line: split in a Hebrew sentence, "Vesta Core" and "Labs" landed on two lines
    # in an order that read wrong
    # (with a Hebrew prefix letter before it, "ב-")
    _org_rx = _re.compile("((?:[\u05d1\u05d4\u05d5\u05db\u05dc\u05de\u05e9]-)?" + _re.escape(_h(org)) + ")") if org else None
    nowrap = (lambda x: _org_rx.sub(r'<span style="white-space:nowrap">\1</span>', x)) if org and 3 <= len(org) <= 32 and " " in org else (lambda x: x)
    body_html = nowrap(body_html)
    pre = _h((body.split("\n")[0] if body else subject)[:110])
    out = [f'<!DOCTYPE html><html lang="{lang}" dir="{d}"><head><meta charset="utf-8">'
           '<meta name="viewport" content="width=device-width,initial-scale=1"><meta name="color-scheme" content="light">'
           f'<meta name="supported-color-schemes" content="light"><title>{_h(subject)}</title></head>'
           f'<body style="margin:0;padding:0;background:#eef2f6">'
           f'<div style="display:none;max-height:0;overflow:hidden;opacity:0">{pre}</div>'
           f'<div dir="{d}" style="{font};background:#eef2f6;padding:24px 10px;text-align:{al}">',
           '<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:560px;margin:0 auto">'
           # the organization, above the card: its logo and name
           '<tr><td style="padding:0 6px 12px"><table role="presentation" cellpadding="0" cellspacing="0"><tr>']
    if logo:
        out.append(f'<td style="padding-{far}:10px"><img src="{_h(logo)}" width="36" height="36" alt="" '
                   'style="display:block;border-radius:8px;background:#ffffff"></td>')
    out.append(f'<td style="font-size:15px;font-weight:700;color:{ink}">{_h(org)}</td></tr></table></td></tr>'
               f'<tr><td style="background:#ffffff;border:1px solid #dbe3ec;border-radius:18px;overflow:hidden">')
    # the head: a tinted band with the kind of email and the title, a thicker edge of the same colour on the reading side
    out.append(f'<div style="background:{soft};border-bottom:1px solid {edge};border-{al}:5px solid {color};padding:22px 26px 20px">')
    if label:
        out.append(f'<div style="display:inline-block;margin:0 0 10px;padding:3px 11px;border-radius:999px;background:#ffffff;'
                   f'border:1px solid {edge};color:{color};font-size:12.5px;font-weight:700">{_h(label)}</div>')
    out.append(f'<h1 style="margin:0;font-size:22px;line-height:1.35;font-weight:700;color:{ink}">{nowrap(_h(subject))}</h1></div>'
               '<div style="padding:24px 28px 10px">')
    out.append(p(_h(hi)) + p(body_html))
    if box and box[1]:
        out.append(f'<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="margin:0 0 16px"><tr>'
                   f'<td style="padding:14px 16px;background:#f6f8fb;border-radius:12px;border:1px solid {line}">'
                   f'<div style="font-size:12px;color:{sub};margin-bottom:3px">{_h(box[0])}</div>'
                   f'<div dir="auto" style="font-size:16.5px;font-weight:700;color:{ink};line-height:1.45;text-align:{al}">{_h(box[1])}</div></td></tr></table>')
    if code:
        out.append(f'<div dir="ltr" style="margin:4px 0 10px;padding:16px;background:{soft};border:1px dashed {_tint(color, .45)};border-radius:12px;'
                   f"text-align:center;font-family:Consolas,'Courier New',monospace;font-size:24px;font-weight:700;letter-spacing:3px;color:{ink}\">{_h(code)}</div>")
        if code_note:
            out.append(p(_h(code_note), f"font-size:13.5px;color:{sub}"))
    if after:
        out.append(p(WORD_LINK.sub(lambda m: f'<a href="{m.group(2)}" style="color:{color};font-weight:600">{m.group(1)}</a>'
                                   if linkable(m.group(2)) else m.group(1), _h(after))))
    if quote:
        out.append(f'<div dir="auto" style="margin:0 0 18px;padding:12px 16px;background:#fbfcfe;border:1px solid {line};border-{al}:4px solid {color};'
                   f'border-radius:10px;font-size:15px;line-height:1.65;color:{ink};text-align:{al}">{_h(quote)}</div>')
    if items:
        # each line in its own language's direction (a Hebrew line starts on the right with the dot
        # on the right, an English line starts on the left with the dot on the left
        out.append(f'<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="margin:0 0 18px;border:1px solid {line};border-radius:12px">')
        for i, (a_, b_) in enumerate(items):
            top = f"border-top:1px solid {line};" if i else ""
            ld = _dir_of(a_)
            la = "right" if ld == "rtl" else "left"
            extra = f'<span style="color:{sub};font-size:13px">&nbsp;&nbsp;{_h(b_)}</span>' if b_ else ""
            out.append(f'<tr><td dir="{ld}" style="{top}padding:11px 14px;font-size:15px;line-height:1.5;color:{ink};text-align:{la}">'
                       f'<span style="color:{color};font-weight:700">&#8226;</span>&nbsp;&nbsp;{_h(a_)}{extra}</td></tr>')
        out.append('</table>')
    if button and link:
        out.append('<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="margin:6px 0 10px"><tr>'
                   f'<td align="center" style="background:{color};border-radius:12px">'
                   f'<a href="{_h(link)}" style="display:block;padding:15px 20px;font-size:16px;font-weight:700;color:#ffffff;text-decoration:none;text-align:center">{_h(button)}</a></td></tr></table>'
                   f'<p style="margin:0 0 20px;font-size:12.5px;line-height:1.6;color:{sub}">{_h(alt)}<br>'
                   # the address on a line of its own, left to right, broken only when it is longer than the line
                   f'<a href="{_h(link)}" dir="ltr" style="display:inline-block;direction:ltr;unicode-bidi:isolate;color:{color};'
                   f'word-break:normal;overflow-wrap:anywhere">{_h(link)}</a></p>')
    out.append('</div></td></tr>')
    # the footer: why the email came and the choice of emails, then which system sent it
    out.append(f'<tr><td style="padding:18px 16px 4px;font-size:12.5px;line-height:1.7;color:{sub};text-align:center">{_h(foot)}')
    if manage and manage_link:
        out.append(f'<br><a href="{_h(manage_link)}" style="color:{sub};text-decoration:underline">{_h(manage)}</a>')
    out.append('</td></tr>')
    out.append(f'<tr><td style="padding:18px 10px 4px;text-align:center"><div style="height:1px;background:#d6dee8;max-width:220px;margin:0 auto 18px;font-size:0;line-height:0">&nbsp;</div>')
    if brand == "Kohai":
        # the Kohai logo with its slogan (left to right as the logo is drawn. Both footer logos sit on
        # a white plate inside the PNG (Gmail's dark mode darkens the page but not the pictures.
        out.append('<img src="cid:kohailockup" width="180" height="57" alt="Kohai. Fixed it? Forward it." '
                   'style="display:block;margin:0 auto;width:180px;height:auto;border:0">')
    else:
        out.append(f'<table role="presentation" cellpadding="0" cellspacing="0" align="center"><tr>'
                   f'<td style="padding-{far}:8px;vertical-align:middle"><img src="cid:kohaimark" width="26" height="26" alt="" style="display:block;border-radius:6px"></td>'
                   f'<td style="vertical-align:middle;font-size:15px;font-weight:700;color:{ink}">{_h(brand)}</td></tr></table>')
    out.append('</td></tr>')
    out.append(f'<tr><td style="padding:10px 10px 22px;text-align:center"><table role="presentation" cellpadding="0" cellspacing="0" align="center"><tr>'
               f'<td style="padding-{far}:8px;vertical-align:middle;font-size:12px;color:{sub}">{_h(t(lang, "mail.by"))}</td>'
               f'<td style="vertical-align:middle"><img src="cid:vclmark" width="82" height="32" alt="Vesta Core Labs" style="display:block;height:32px;width:auto"></td>'
               '</tr></table></td></tr>')
    out.append('</table></div></body></html>')
    return "".join(out)


def compose(master, recipient, kind, brand_name, **v):
    """Subject, plain text and the designed HTML for one of the templates in the interface's email page."""
    lang = user_lang(master, recipient)
    org = org_name(master, lang)
    # what people wrote cannot carry the email's own link mark [[words|address]]
    v = {k: (x.replace("[[", "[\u200b[") if isinstance(x, str) else x) for k, x in v.items()}
    sub = t(lang, f"mail.{kind}.s", org=org, **v).replace("Kohai", brand_name)
    hi = t(lang, "mail.hi", n=recipient.get("display", ""))
    body = t(lang, f"mail.{kind}", org=org, **v).replace("Kohai", brand_name)
    _b = config.url_fix((((master.get("org") or {}).get("qrBase") or "").strip() or config.PUBLIC_URL).split("#")[0].rstrip("/"))
    if kind == "welcome" and _b:
        # the phone: one tap opens the Kohai app already connected to this server (/app on the site)
        # after the password, not between "this is the password:" and the password
        app_line = t(lang, "mail.app", u=_b + "/app")
    else:
        app_line = ""
    foot = t(lang, "mail.foot", org=org).replace("Kohai", brand_name)
    base = config.url_fix(((master.get("org") or {}).get("qrBase") or "").strip() or config.PUBLIC_URL)  # Settings, Site address
    base = base.split("#")[0]
    site = base
    path = v.get("path") or ""
    if path and site:
        site = site.rstrip("/") + "/" + path.lstrip("/")
    link = site if kind not in ("mfa", "verify") else ""  # the code mail is short and has no links
    # the "choose your emails" link only where the person can really choose (account and security mails always go out)
    manage_link = (base.rstrip("/") + "/?page=profile") if base and kind in MANAGE_KINDS else ""
    quote = v.get("quote") or ""
    items = v.get("items") or None
    box = (t(lang, BOX[kind]), v.get("x") or "") if kind in BOX else None
    group = KIND_GROUP.get(kind, "")
    label = t(lang, "r9.k." + group) if group else ""
    label = "" if label.startswith("r9.k.") else label
    lines = [hi, "", plain_links(body)]
    if box and box[1]:
        lines += ["", f"{box[0]}: {box[1]}"]
    if quote:
        lines += ["", "> " + quote.replace("\n", "\n> ")]
    if items:
        lines += [""] + [f"- {a}" + (f" ({b})" if b else "") for a, b in items]
    if v.get("code"):
        lines += ["", str(v["code"])]
    if v.get("pw"):
        lines += ["", v["pw"], "", t(lang, "mail.codeNote", n=(master.get("org") or {}).get("pwMin") or 10)]
    if app_line:
        lines += ["", plain_links(app_line)]
    if link:
        lines += ["", link]
    lines += ["", "--", foot] + ([t(lang, "mail.manage") + ": " + manage_link] if manage_link else [])
    pw_min = (master.get("org") or {}).get("pwMin") or 10
    html = html_mail(lang, org, sub, hi, body, code=v.get("pw") or v.get("code") or "",
                     code_note=t(lang, "mail.codeNote", n=pw_min) if v.get("pw") else "",
                     button=t(lang, BUTTONS[kind]) if kind in BUTTONS else "", link=link,
                     alt=t(lang, "mail.alt"), foot=foot, quote=quote, items=items, kind=kind, label=label, box=box,
                     manage=t(lang, "mail.manage"), manage_link=manage_link, after=app_line, own=(_host(base), _host(_b)),
                     logo=("cid:" + LOGO_CID) if org_logo(master) else "", brand=brand_name)
    return sub, "\n".join(lines).replace("Kohai", brand_name), html.replace("Kohai", brand_name)


def org_logo(master):
    """(bytes, mime type) of the organization logo when it is a PNG, JPEG or GIF stored on this server."""
    from . import media
    u = str((master.get("org") or {}).get("logo") or "")
    m = re.match(r"^/api/media/([\w-]{10,40})$", u)
    if not m:
        return None
    f = media.lookup(m.group(1))
    if not f or f.get("mime") not in ("image/png", "image/jpeg", "image/gif"):
        return None
    try:
        data = open(f["path"], "rb").read()
    except OSError:
        return None
    return (data, f["mime"]) if len(data) < 512 * 1024 else None


def queue_mail(c, to_addr, subject, body, html=None):
    if not to_addr or "@" not in to_addr:
        return None
    cur = c.execute("INSERT INTO mail_outbox(created,to_addr,subject,body,status,html) VALUES(?,?,?,?,?,?)",
                    (int(time.time()), to_addr, subject, body, "queued", html))
    return cur.lastrowid


def kick(mail_id):
    if mail_id:
        _q.put(mail_id)


def smtp_settings():
    org = db.master_ro().get("org", {})
    host = (org.get("smtpHost") or "").strip()
    if host:
        port = int(org.get("smtpPort") or (465 if org.get("smtpSec") == "tls" else 587 if org.get("smtpSec") == "starttls" else 25))
        sec = org.get("smtpSec") or "none"
    else:
        # the test inbox next to the system (Mailpit in docker compose): no password, no encryption
        host, port, sec = config.SMTP_DEFAULT_HOST, config.SMTP_DEFAULT_PORT, "none"
    if org.get("smtpSec") == "graph":
        sec = "graph"
    enc = db.get_meta("smtp_pass_enc")
    genc = db.get_meta("graph_secret_enc")
    return {"host": host if sec != "graph" else "graph.microsoft.com", "port": port if sec != "graph" else 443,
            "sec": sec, "user": (org.get("smtpUser") or "").strip(),
            "password": decrypt_secret(enc) if enc else "", "from": (org.get("mailFrom") or "").strip()
            or f"no-reply@{host if '.' in host else 'localhost'}", "org": org,
            "tenant": (org.get("graphTenant") or "").strip(), "client": (org.get("graphClient") or "").strip(),
            "secret": decrypt_secret(genc) if genc else ""}


LOCAL_HOSTS = {"mailpit", "localhost", "127.0.0.1", "::1"}


def _graph_send(s, to_addr, subject, body, kind="Text", logo=None):
    """Microsoft 365 without a mailbox password: an app registration with Mail.Send (application),
    client credentials, and Graph sendMail. For tenants where SMTP AUTH with a password is off."""
    import urllib.parse
    import urllib.request
    if not (s["tenant"] and s["client"] and s["secret"] and "@" in s["from"]):
        raise OSError("graph settings are incomplete")
    data = urllib.parse.urlencode({"client_id": s["client"], "client_secret": s["secret"], "grant_type": "client_credentials",
                                   "scope": "https://graph.microsoft.com/.default"}).encode()
    tenant = urllib.parse.quote(s["tenant"], safe="")
    req = urllib.request.Request(f"https://login.microsoftonline.com/{tenant}/oauth2/v2.0/token", data=data)
    with urllib.request.urlopen(req, timeout=20) as r:
        token = json.loads(r.read().decode())["access_token"]
    msg = {"message": {"subject": subject, "body": {"contentType": kind, "content": body},
                       "toRecipients": [{"emailAddress": {"address": to_addr}}]}, "saveToSentItems": False}
    import base64
    att = [{"@odata.type": "#microsoft.graph.fileAttachment", "name": "logo", "contentType": logo[1],
            "contentBytes": base64.b64encode(logo[0]).decode(), "isInline": True, "contentId": LOGO_CID}] if logo else []
    if kind == "HTML":
        att += [{"@odata.type": "#microsoft.graph.fileAttachment", "name": cid + ".png", "contentType": "image/png",
                 "contentBytes": base64.b64encode(data).decode(), "isInline": True, "contentId": cid}
                for cid, data in marks() if "cid:" + cid in body]
    if att:
        msg["message"]["attachments"] = att
    sender = urllib.parse.quote(s["from"], safe="@")
    req = urllib.request.Request(f"https://graph.microsoft.com/v1.0/users/{sender}/sendMail",
                                 data=json.dumps(msg).encode(), method="POST",
                                 headers={"Authorization": "Bearer " + token, "Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=20) as r:
        if r.status not in (200, 202):
            raise OSError(f"graph answered {r.status}")


class _Sent(Exception):
    pass


def why(err) -> str:
    """A short reason for a failed send, so the page can say it in words instead of showing the exception."""
    e = str(err or "")
    for key, marks in (("nohost", ("no mail server",)), ("plain", ("without encryption",)),
                       ("auth", ("SMTPAuthenticationError", "535", "534")), ("refused", ("ConnectionRefusedError", "Connection refused")),
                       ("dns", ("gaierror", "Name or service not known", "nodename", "No address associated")),
                       ("timeout", ("timed out", "TimeoutError", "timeout")), ("tls", ("SSL", "CERTIFICATE", "STARTTLS", "starttls")),
                       ("addr", ("SMTPRecipientsRefused", "SMTPSenderRefused"))):
        if any(m in e for m in marks):
            return key
    return "other"


def try_send(s, to_addr, subject, body):
    """Send one message with an explicit settings dict (used by the setup wizard, before the settings are saved).
    s: host, port, sec (starttls|tls|none), user, password, from. Returns (ok, error_or_none)."""
    msg = EmailMessage()
    msg["Subject"] = subject
    msg["From"] = s.get("from") or s.get("user") or "no-reply@localhost"
    msg["To"] = to_addr
    msg["Message-ID"] = make_msgid()
    msg.set_content(body)
    try:
        if not s.get("host"):
            raise OSError("no mail server")
        if s.get("user") and s.get("password") and s.get("sec") == "none" and s["host"] not in LOCAL_HOSTS:
            raise OSError("refusing to send the password without encryption: choose STARTTLS or TLS")
        if s.get("sec") == "tls":
            srv = smtplib.SMTP_SSL(s["host"], int(s["port"]), timeout=20, context=ssl.create_default_context())
        else:
            srv = smtplib.SMTP(s["host"], int(s["port"]), timeout=20)
            if s.get("sec") == "starttls":
                srv.starttls(context=ssl.create_default_context())
        with srv:
            if s.get("user") and s.get("password"):
                srv.login(s["user"], s["password"])
            srv.send_message(msg)
        return True, None
    except (OSError, smtplib.SMTPException, ValueError, KeyError) as e:
        return False, f"{type(e).__name__}: {e}"[:300]


def send_now(mail_id):
    # take the email before sending it ("Send me every email" sent each one twice). A request sends right
    # away while the background sender also goes over everything still queued; whoever marks it "sending" first sends,
    # the other leaves it.
    with db.tx() as c:
        took = c.execute("UPDATE mail_outbox SET status='sending' WHERE id=? AND status IN ('queued','retry') RETURNING id",
                         (mail_id,)).fetchall()
    if not took:
        # the other sender has it: wait for its answer (a page waiting on a test email gets the real result)
        for _ in range(150):
            st = db.q("SELECT status, last_error FROM mail_outbox WHERE id=?", (mail_id,))
            if not st:
                return False, "missing"
            if st[0][0] != "sending":
                return st[0][0] == "sent", (None if st[0][0] == "sent" else (st[0][1] or st[0][0]))
            time.sleep(0.2)
        return False, "still sending"
    rows = db.q("SELECT to_addr,subject,body,tries,html FROM mail_outbox WHERE id=?", (mail_id,))
    to_addr, subject, body, tries, html = rows[0]
    if not body and not html:
        # its text was wiped (purge_old): an empty email is never sent
        with db.tx() as c:
            c.execute("UPDATE mail_outbox SET status='failed', last_error='expired' WHERE id=?", (mail_id,))
        return False, "expired"
    s = smtp_settings()
    if not s["host"]:
        # no mail server yet: the email waits in the queue without using up its tries,
        # and goes out once a server is set (README, "Outgoing mail server")
        with db.tx() as c:
            c.execute("UPDATE mail_outbox SET status='queued' WHERE id=? AND status='sending'", (mail_id,))
        return False, "no mail server is set: Settings, Outgoing mail server"
    msg = EmailMessage()
    msg["Subject"] = subject
    nm_ = s["org"].get("name") or {}
    name = nm_.get("en") or nm_.get("he") or ""  # one name is enough
    msg["From"] = formataddr((name, s["from"])) if name else s["from"]
    msg["To"] = to_addr
    msg["Message-ID"] = make_msgid()
    msg.set_content(body)
    logo = org_logo(db.master_ro()) if html and ("cid:" + LOGO_CID) in html else None
    if html and ("cid:" + LOGO_CID) in html and not logo:
        html = re.sub(r'<td[^>]*><img src="cid:' + LOGO_CID + r'"[^>]*></td>', "", html)  # the logo was removed since
    if html:
        # each picture gets a Content-ID of its own in every email (RFC 2045: world-unique). With the same "kohailockup"
        # in every code email, Gmail showed the logo in the first email of the conversation and a broken picture in the
        # next one
        tag = secrets.token_hex(6)
        ids = {c: f"{c}.{tag}@kohai" for c in [LOGO_CID] + [c for c, _ in marks()]}
        mime_html = re.sub(r'cid:([A-Za-z0-9]+)"', lambda m: f'cid:{ids.get(m.group(1), m.group(1))}"', html)
        msg.add_alternative(mime_html, subtype="html")
        # all the pictures in ONE multipart/related next to the html.
        # msg.get_body() each time returned the html inside the previous related part, so every picture wrapped the
        # one before in a related part of its own (three levels for three pictures), and mail programs showed only
        # the innermost one. The html part, kept once, becomes the related part and takes the rest beside it.
        # each picture "inline": with a filename and no disposition, Python marks it "attachment", and Gmail then
        # showed a broken picture in the email
        rel = msg.get_body(("html",))
        if logo:
            maintype, subtype = logo[1].split("/")
            rel.add_related(logo[0], maintype=maintype, subtype=subtype, cid=f"<{ids[LOGO_CID]}>", disposition="inline",
                            filename="logo." + ("jpg" if subtype == "jpeg" else subtype))
        for cid, data in marks():
            if "cid:" + cid + '"' in html:
                rel.add_related(data, maintype="image", subtype="png", cid=f"<{ids[cid]}>", disposition="inline",
                                filename=cid + ".png")
    err = None
    try:
        if "\n" in subject or "\r" in subject:
            raise OSError("bad subject")
        if s["sec"] == "graph":
            _graph_send(s, to_addr, subject, html or body, "HTML" if html else "Text", logo=logo)
            raise _Sent()
        if s["user"] and s["password"] and s["sec"] == "none" and s["host"] not in LOCAL_HOSTS:
            raise OSError("refusing to send the mail password without encryption: choose STARTTLS or TLS")
        if s["sec"] == "tls":
            srv = smtplib.SMTP_SSL(s["host"], s["port"], timeout=20, context=ssl.create_default_context())
        else:
            srv = smtplib.SMTP(s["host"], s["port"], timeout=20)
            if s["sec"] == "starttls":
                srv.starttls(context=ssl.create_default_context())
        with srv:
            if s["user"] and s["password"]:
                srv.login(s["user"], s["password"])
            srv.send_message(msg)
    except _Sent:
        pass
    except (OSError, smtplib.SMTPException, ValueError, KeyError) as e:
        err = f"{type(e).__name__}: {e}"[:300]
    with db.tx() as c:
        if err:
            c.execute("UPDATE mail_outbox SET status=?, tries=?, last_error=? WHERE id=?",
                      ("failed" if tries + 1 >= 5 else "retry", tries + 1, err, mail_id))
        else:
            c.execute("UPDATE mail_outbox SET status='sent', tries=?, last_error=NULL WHERE id=?", (tries + 1, mail_id))
            # the mail server that really delivered: only then do administrators need a code by email (mfa.required)
            o = db.master_ro().get("org") or {}
            db.set_meta(c, "mail_ok_host", "graph" if o.get("smtpSec") == "graph" else (o.get("smtpHost") or "").strip())
    return err is None, err


KEEP_SENT = 3600            # the text of a sent email, in seconds: long enough to look at a problem, no longer
KEEP_ANY = 2 * 86400        # the text of an email that could not go out
KEEP_ROW = 30 * 86400       # the line itself (who, when, the subject, the result)


def purge_old(c, now=None):
    """Emails carry codes, first passwords and sign-in links. Their text was kept in the queue for good, and so in
    every backup. Now the text of a sent email goes after an hour and of any other after two days (by then every code
    in it has expired), and the line itself after 30 days. A wiped email is never sent (send_now)."""
    now = int(now or time.time())
    c.execute("UPDATE mail_outbox SET body='', html=NULL WHERE (body<>'' OR html IS NOT NULL) AND "
              "((status='sent' AND created<?) OR (status<>'sending' AND created<?))", (now - KEEP_SENT, now - KEEP_ANY))
    c.execute("DELETE FROM mail_outbox WHERE created<? AND status<>'sending'", (now - KEEP_ROW,))


def _worker():
    me = threading.current_thread()
    while True:
        # one sender per process: a sender left from before the module was loaded again (the tests do that for every
        # test) stops, so two senders never race over the same queue
        if _thread is not me:
            return
        try:
            mid = _q.get(timeout=60)
            if _thread is not me:
                _q.put(mid)
                return
        except queue.Empty:
            if _thread is not me:
                return
            # retry what failed earlier, a few times. An email left "sending" for 10 minutes (the server stopped in
            # the middle) goes back to the queue. An error here (a busy database, for one) must not end the thread:
            # it did, and from then on no email left until the server was started again.
            try:
                with db.tx() as c:
                    c.execute("UPDATE mail_outbox SET status='retry' WHERE status='sending' AND created<?", (int(time.time()) - 600,))
                    purge_old(c)
                for (mid,) in db.q("SELECT id FROM mail_outbox WHERE status IN ('queued','retry') ORDER BY id LIMIT 20"):
                    send_now(mid)
            except Exception:
                pass
            continue
        try:
            send_now(mid)
        except Exception:  # never let the sender thread die
            pass


def start_worker():
    global _thread
    if _thread is None:
        _thread = threading.Thread(target=_worker, name="mail", daemon=True)
        _thread.start()
