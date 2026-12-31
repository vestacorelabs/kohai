"""Shape checks for fields the interface puts into HTML without escaping.

Text that people type (titles, bodies, comments, names) is escaped by the
interface. Some fields are not, because the interface fills them itself: ids
inside onclick handlers, icon names, dates, enum values used as class names,
and picture addresses. Someone who sends data straight to the server could put
code in those, and it would run for everyone who opens the page. So the server
accepts them only in their expected shape.
"""
import re

ID = re.compile(r"^[A-Za-z0-9_.:-]{1,64}$")
WORD = re.compile(r"^[A-Za-z0-9_-]{0,40}$")
ICON = re.compile(r"^[a-z0-9_]{0,48}$")
DATE = re.compile(r"^[0-9./ :,-]{0,30}$")
MEDIA = re.compile(r"^(/api/media/[\w-]{10,40})?$")
USERNAME = re.compile(r"^[a-z0-9._-]{1,40}$")
QUIZ_SCORE = re.compile(r"^\d{1,2}/\d{1,2}$")
YT_ID = re.compile(r"^[A-Za-z0-9_-]{11}$")
# a link to a manufacturer's guide: http or https only, no spaces or characters that end an HTML attribute
LINK = re.compile(r"^https?://[^\s<>\"'`\\]{3,500}$")
MAX_VIDS, MAX_LINKS = 6, 10
EMAIL = re.compile(r"^([^@\s<>\"'`]{1,64}@[^@\s<>\"'`]{1,190})?$")

# field name -> rule; applied wherever the field appears
FIELD = {
    "id": ID, "unit": re.compile(r"^([A-Za-z0-9_.:-]{1,64})?$"), "region": re.compile(r"^([A-Za-z0-9_.:-]{1,64})?$"),
    "parent": ID, "user": ID, "post": ID, "ref": ID, "scope": ID, "byId": ID, "link": ID,
    "icon": ICON, "type": WORD, "vis": WORD, "lang": WORD, "stage": WORD, "kind": WORD, "st": WORD,
    "rule": WORD, "theme": WORD, "mode": WORD, "fs": WORD, "dens": WORD, "origin": WORD, "field": WORD,
    "d": DATE, "username": USERNAME, "email": EMAIL, "banner": MEDIA,
}
# Free text never carries code. The page escapes text anyway; this is the second lock, on the server:
# an HTML tag or comment, a script address, a control character, or a direction override that can make
# text read differently than it is ("Trojan Source", CVE-2021-42574). "a < b" and "<5" stay allowed.
CODE = re.compile(r"<[/!?]?[A-Za-z]|<!--|(?:java|vb)script\s*:|data\s*:\s*text/html|"
                  r"[\x00-\x08\x0b\x0c\x0e-\x1f\x7f\u202a-\u202e\u2066-\u2069]", re.I)
SECRET_KEYS = {"pw", "smtpPass", "graphSecret"}  # passwords may hold any character; they are never shown
MAX_TEXT = 60000
NUMBER_OK = {"at", "ts", "step", "votes", "saved", "size", "photo", "toured", "seq"}
TOP_ID_KEYS = {"answers", "comments", "accept", "trash", "pcat", "over", "stepimg", "onboard", "mentor",
               "pextra", "pnotes", "steps", "opened", "nread", "votes", "avotes", "solved", "marks"}


def strings(v, out=None):
    """Every string inside a value (to tell new text from text that was already there)."""
    out = set() if out is None else out
    if isinstance(v, str):
        out.add(v)
    elif isinstance(v, list):
        for x in v:
            strings(x, out)
    elif isinstance(v, dict):
        for x in v.values():
            strings(x, out)
    return out


def check(D, known=frozenset()):
    """Shape errors in D. `known` holds text that was already stored: only new text is checked for code,
    so an old line never blocks every later save."""
    errors = []

    def bad(path):
        if len(errors) < 10:
            errors.append("invalid:" + path)

    def text_ok(v, path, key):
        if key in SECRET_KEYS:
            return
        if v in known:
            return
        if len(v) > MAX_TEXT:
            bad(path)
        elif CODE.search(v):
            if len(errors) < 10:
                errors.append("code:" + path)

    def vids_ok(v, path):
        """A video of a post: a file uploaded to this server, or a YouTube video by its id only."""
        if len(v) > MAX_VIDS:
            bad(path)
        for i, x in enumerate(v):
            if not isinstance(x, dict) or set(x) - {"k", "u", "id", "n", "step"}:
                bad(f"{path}[{i}]")
                continue
            if x.get("k") == "f":
                if not (isinstance(x.get("u"), str) and x["u"] and MEDIA.match(x["u"])) or "id" in x:
                    bad(f"{path}[{i}].u")
            elif x.get("k") == "y":
                if not (isinstance(x.get("id"), str) and YT_ID.match(x["id"])) or "u" in x:
                    bad(f"{path}[{i}].id")
            else:
                bad(f"{path}[{i}].k")
            # a video's name: a file's name or a YouTube title, shown on one line
            if "n" in x and not (isinstance(x["n"], str) and len(x["n"]) <= 200):
                bad(f"{path}[{i}].n")
            st = x.get("step")
            if st is not None and (isinstance(st, bool) or not isinstance(st, int) or not 0 <= st < 100):
                bad(f"{path}[{i}].step")

    def links_ok(v, path):
        if len(v) > MAX_LINKS:
            bad(path)
        for i, x in enumerate(v):
            if not isinstance(x, dict) or set(x) - {"t", "u"} or not (isinstance(x.get("u"), str) and LINK.match(x["u"])):
                bad(f"{path}[{i}]")

    def walk(v, path, key=None):
        if isinstance(v, str):
            text_ok(v, path, key)
        if isinstance(v, dict):
            for k, x in v.items():
                walk(x, f"{path}.{k}", k)
        elif isinstance(v, list):
            if key == "vids":
                vids_ok(v, path)
            if key == "links":
                links_ok(v, path)
            if key == "pics":
                # photos of a post: files on this server only, at most 10
                if len(v) > 10 or any(not (isinstance(x, str) and x and MEDIA.match(x)) for x in v):
                    bad(path)
            if key == "steps" and path.startswith("extra"):
                for i, st in enumerate(v):
                    if isinstance(st, list) and st and not (isinstance(st[0], str) and ICON.match(st[0])):
                        bad(f"{path}[{i}].icon")
            if key == "units" or key == "perms":
                for x in v:
                    if not (isinstance(x, str) and ID.match(x)):
                        bad(path)
            for i, x in enumerate(v):
                walk(x, f"{path}[{i}]", key if key in ("steps",) else None)
        elif key in FIELD:
            if isinstance(v, (int, float)) and key in NUMBER_OK:
                return
            if v is None and key in ("parent", "unit", "region"):
                return
            if isinstance(v, bool):
                return
            if key == "field" and v in (0, 1) and ".priv." in path:
                return  # "show my field" in a person's privacy choices is a switch, not a field's id
            if not isinstance(v, str) or not FIELD[key].match(v):
                bad(path)
        elif key in ("at",) and isinstance(v, str) and not DATE.match(v):
            bad(path)
        elif key in ("photo", "src", "data", "fileData", "logo") and isinstance(v, str) and not MEDIA.match(v):
            bad(path)

    for top, val in D.items():
        if top == "audit":
            # the server signs the log itself; what the page adds is checked for code like any text
            for i, e in enumerate((val or [])[-50:] if isinstance(val, list) else []):
                if isinstance(e, dict):
                    for k, x in (e.get("vars") or {}).items() if isinstance(e.get("vars"), dict) else []:
                        if isinstance(x, str):
                            text_ok(x, f"audit[{i}].{k}", k)
            continue
        if top == "misses":
            for i, x in enumerate(val or [] if isinstance(val, list) else []):
                if isinstance(x, str):
                    text_ok(x, f"misses[{i}]", None)
            continue
        if top in TOP_ID_KEYS and isinstance(val, dict):
            for k, x in val.items():
                if not ID.match(str(k)):
                    bad(f"{top}.<key>")
                if isinstance(x, dict) and top in ("onboard", "steps", "opened", "pnotes", "stepimg"):
                    for k2 in x:
                        if not ID.match(str(k2)):
                            bad(f"{top}.{k}.<key>")
                if top == "mentor" and x and not (isinstance(x, str) and ID.match(x)):
                    bad(f"mentor.{k}")
        walk(val, top, None)
    # onboarding states and scores go into class names and text without escaping
    for uid, items in (D.get("onboard") or {}).items():
        for k, st in (items or {}).items() if isinstance(items, dict) else []:
            if st not in (None, "done", "wait", "saw", "assist"):
                bad(f"onboard.{uid}.{k}")
    for uid, items in (D.get("pnotes") or {}).items():
        for k, rec in (items or {}).items() if isinstance(items, dict) else []:
            if not isinstance(rec, dict):
                bad(f"pnotes.{uid}.{k}")
                continue
            if rec.get("quiz") not in (None, "") and not (isinstance(rec["quiz"], str) and QUIZ_SCORE.match(rec["quiz"])):
                bad(f"pnotes.{uid}.{k}.quiz")
            if rec.get("tries") is not None and (isinstance(rec["tries"], bool) or not isinstance(rec["tries"], int)):
                bad(f"pnotes.{uid}.{k}.tries")
    # the picture of a step is a list of addresses
    for pid, steps in (D.get("stepimg") or {}).items():
        for i, lst in (steps or {}).items():
            for u in lst or []:
                if not (isinstance(u, str) and MEDIA.match(u)):
                    bad(f"stepimg.{pid}.{i}")
    return errors
