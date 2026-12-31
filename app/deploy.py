"""Getting an organization started (project decisions).

  Readiness   GET /api/admin/ready: one list of what a first deployment needs (mail, backup, certificate, address,
              a second administrator, privacy and accessibility contacts, units, people, a path, a first post, the app
              file), each marked done or not. The words are in the page and in the app.
  Usage       GET /api/admin/usage: who signed in and when, who never did, what was read, onboarding that did not
              move, and searches that found nothing, for the last 30 days. From the log the server already keeps.
  Sample      POST /api/admin/sample {"op": "load" | "remove"}: a few guides and issues and, when the organization has
              no path yet, a path, written under the administrator's name. Remembered in meta "sample_ids", so one
              press takes exactly them away again.
  Import      POST /api/import/doc (the raw bytes of a .docx): the title and the text as the new-post form takes them
              (numbered paragraphs and headings become steps). Nothing is saved: the person reads it over and posts.
  The app     GET /kohai.apk: the app's file, when the administrator put one in <data>/app/kohai.apk.
"""
import os
import copy
import io
import json
import re
import time
import zipfile
from xml.etree import ElementTree

from fastapi import APIRouter, Body, HTTPException, Request
from fastapi.responses import FileResponse, JSONResponse

from .version import VERSION

from . import config, db, store
from . import sample as samplemod

router = APIRouter()
DAY = 86400
TEMP_DOMAIN = "test.kohai.example"   # install.sh's temporary name: never a real organization's
W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"
MAX_DOC = 15 * 1024 * 1024


def _admin(req):
    from .main import require_user
    uid = require_user(req)
    m = db.master_ro()
    if not store.has(m, uid, "admin"):
        raise HTTPException(403, "admin")
    return uid, m


def apk_path():
    """The app's file: one the administrator put in <data>/app (kohai app FILE.apk), else the newest one of this
    version that the install took from the GitHub release (get-app.sh), else one placed by hand in
    web/app/kohai.apk. None when there is no app, and then the site offers none."""
    p = config.DATA_DIR / "app" / "kohai.apk"
    if p.is_file():
        return p
    for name in (f"kohai-{VERSION}.apk", "kohai.apk"):
        b = config.ROOT / "web" / "app" / name
        if b.is_file():
            return b
    return None


def _cert():
    """(kind, days left): "own" for the organization's certificate, "local" for the one install.sh made, "" for none.
    A public certificate (Let's Encrypt, renewed by the proxy installed with Kohai) counts as the organization's own."""
    if os.environ.get("KOHAI_ACME", "") == "1":
        return "own", None
    tls = config.DATA_DIR / "tls"
    pem = tls / "cert.pem"
    if not pem.is_file():
        return "", None
    days = None
    try:
        from cryptography import x509
        c = x509.load_pem_x509_certificate(pem.read_bytes())
        days = int((c.not_valid_after_utc.timestamp() - time.time()) // DAY)
    except Exception:
        pass
    return ("local" if (tls / ".local").is_file() else "own"), days


@router.get("/api/admin/ready")
def ready(req: Request):
    _, m = _admin(req)
    o = m.get("org") or {}
    users = [u for u in m.get("users", []) if not u.get("del")]
    by_id = {u["id"]: u for u in users}
    admins = {a["user"] for a in m.get("assign", []) if a.get("role") == "sys_admin"
              and a.get("user") in by_id and not by_id[a["user"]].get("blocked")}
    mail_set = bool((o.get("smtpHost") or "").strip()) or o.get("smtpSec") == "graph"
    mail_ok = mail_set and bool(db.get_meta("mail_ok_host", ""))
    last = int(db.get_meta("last_backup", "0") or 0)
    kind, days = _cert()
    base = config.url_fix(o.get("qrBase") or "")
    host = re.sub(r"^https?://", "", base).split("/")[0].split(":")[0]
    is_ip = bool(re.fullmatch(r"[0-9.]+", host)) or ":" in host
    a11y = o.get("a11y") if isinstance(o.get("a11y"), dict) else {}
    paths = bool(m.get("path")) or any((m.get("paths") or {}).values())
    posts = [p for p in m.get("extra", []) if p.get("id") not in (m.get("trash") or {})]
    sample = _sample_ids()
    items = [
        # id, done, a detail the page may show
        ("mail", mail_ok, "set" if mail_set and not mail_ok else ""),
        ("backup", bool(last) and time.time() - last / (1000 if last > 10 ** 11 else 1) < 8 * DAY and not db.get_meta("backup_error", ""), ""),
        ("backupPass", bool(db.get_meta("backup_pass_enc", "")), ""),
        ("cert", kind == "own" or (kind == "local" and (days is None or days > 30)), kind + ("" if days is None else f":{days}")),
        ("address", bool(host) and not is_ip and host != TEMP_DOMAIN, host),
        ("admin2", len(admins) >= 2, str(len(admins))),
        ("privacy", bool((o.get("privacyContact") or "").strip() or (o.get("privacyName") or "").strip()), ""),
        ("a11y", bool((a11y.get("name") or "").strip()), ""),
        ("units", len(m.get("units", [])) >= 1, str(len(m.get("units", [])))),
        ("people", len(users) >= 2, str(len(users))),
        ("path", paths, ""),
        ("post", any(p.get("id") not in sample["posts"] for p in posts), str(len(posts))),
        ("app", apk_path() is not None, ""),
        # the post-quantum key exchange was set (serve.py); behind a proxy that ends TLS there is nothing to show here
        ("pq", os.environ.get("KOHAI_TLS_PQ", "") != "fallback", os.environ.get("KOHAI_TLS_PQ", "")),
    ]
    return JSONResponse({"ok": True, "items": [{"id": i, "done": bool(d), "x": x} for i, d, x in items],
                         "sample": bool(sample["posts"] or sample["path"]) or any(str(p.get("id", "")).startswith("smp-") for p in m.get("extra", []))}, headers={"Cache-Control": "no-store"})


@router.get("/api/admin/usage")
def usage(req: Request, days: int = 30):
    _, m = _admin(req)
    days = max(1, min(int(days), 365))
    since = int((time.time() - days * DAY) * 1000)
    users = [u for u in m.get("users", []) if not u.get("del")]
    by_name = {u.get("display"): u for u in users}
    last_in, n_in, n_read = {}, {}, {}
    reads = {}
    for ts, actor, key, vj in db.q("SELECT ts,actor,key,vars FROM audit_log WHERE key IN ('ev.login','ev.read') ORDER BY id"):
        u = by_name.get(actor)
        if not u:
            continue
        if key == "ev.login":
            last_in[u["id"]] = ts
            if ts >= since:
                n_in[u["id"]] = n_in.get(u["id"], 0) + 1
        elif ts >= since:
            n_read[u["id"]] = n_read.get(u["id"], 0) + 1
            try:
                pid = json.loads(vj).get("post")
            except ValueError:
                pid = None
            if pid:
                reads[pid] = reads.get(pid, 0) + 1
    titles = {p.get("id"): p.get("title", "") for p in m.get("extra", [])}
    onboard = m.get("onboard") or {}
    stuck = []
    for uid, st in onboard.items():
        u = next((x for x in users if x["id"] == uid), None)
        if u and not any(v == "done" for v in (st or {}).values()):
            stuck.append(uid)
    people = [{"id": u["id"], "name": u.get("display", ""), "last": last_in.get(u["id"], 0), "in": n_in.get(u["id"], 0),
               "read": n_read.get(u["id"], 0), "temp": bool(u.get("mustChange")), "blocked": bool(u.get("blocked"))} for u in users]
    people.sort(key=lambda x: (-x["last"], x["name"]))
    top = sorted(((pid, n) for pid, n in reads.items() if pid in titles), key=lambda x: -x[1])[:10]
    return JSONResponse({"ok": True, "days": days, "people": people,
                         "never": sum(1 for p in people if not p["last"]),
                         "active": sum(1 for p in people if p["in"]),
                         "top": [{"id": pid, "title": titles[pid], "n": n} for pid, n in top],
                         "unread": sum(1 for pid in titles if pid not in reads and pid not in (m.get("trash") or {})),
                         "stuck": stuck, "waiting": sum(1 for st in onboard.values() for v in (st or {}).values() if v == "wait"),
                         "misses": [x for x in (m.get("misses") or []) if isinstance(x, str)][-30:]},
                        headers={"Cache-Control": "no-store"})


# ---------------------------------------------------------------- the sample pack

def _sample_ids():
    try:
        j = json.loads(db.get_meta("sample_ids", "") or "{}")
    except ValueError:
        j = {}
    return {"posts": list(j.get("posts") or []), "path": list(j.get("path") or [])}


@router.post("/api/admin/sample")
def sample(req: Request, body: dict = Body(...)):
    from .main import _fresh, check_csrf, client_ip
    check_csrf(req)
    uid, _ = _admin(req)
    op = body.get("op")
    if op not in ("load", "remove"):
        raise HTTPException(400, "op")
    with db.tx() as c:
        m = db.load_master()
        me = store.users(m).get(uid) or {}
        have = _sample_ids()
        touched = set()
        if op == "load":
            if have["posts"] or have["path"] or any(str(p.get("id", "")).startswith("smp-") for p in m.get("extra", [])):
                return JSONResponse({"ok": False, "error": "sample:loaded"}, status_code=400)
            src = samplemod.source("he" if (body.get("lang") or me.get("lang")) == "he" else "en")
            cats = {x.get("id") for x in m.get("cats", [])}
            pcat = (src.get("D") or {}).get("pcat") or {}
            ids, today = {}, time.strftime("%-d.%-m.%Y")
            for p in src.get("POSTS", []):
                if p.get("public") or p.get("type") not in ("guide", "issue"):
                    continue
                q = copy.deepcopy(p)
                nid = "smp-" + str(p["id"])
                ids[p["id"]] = nid
                q.update(id=nid, by=me.get("display", ""), byId=uid, vis="org", unit="", region="", d=today, votes=0, saved=0)
                for k in ("company", "role", "anon", "uid"):
                    q.pop(k, None)
                m.setdefault("extra", []).insert(0, q)
                if pcat.get(p["id"]) in cats:
                    m.setdefault("pcat", {})[nid] = pcat[p["id"]]
            path_ids = []
            if not m.get("path"):
                # the demo's path; its questions are the built-in ones, kept by the item's id
                for it in src.get("PATH", []):
                    it = copy.deepcopy(it)
                    if it.get("ref"):
                        if it["ref"] not in ids:
                            continue
                        it["ref"] = ids[it["ref"]]
                    if it.get("stage") not in ("day", "week", "month"):
                        continue
                    stages = [s.get("id") for s in ((m.get("org") or {}).get("stages") or [])] or ["day", "week", "month"]
                    if it["stage"] not in stages:
                        it["stage"] = stages[0]
                    m.setdefault("path", []).append(it)
                    path_ids.append(it["id"])
                touched.add("path")
            touched |= {"extra", "pcat"}
            db.set_meta(c, "sample_ids", json.dumps({"posts": list(ids.values()), "path": path_ids}))
            db.audit(c, me.get("display"), "ev.sample", {"x": "load", "n": len(ids)}, client_ip(req))
        else:
            # by the list kept at loading, and by the sample's own id prefix too: a list lost on the way (a restore, an
            # older version) left every sample post in place while the page said it was removed
            posts = set(have["posts"]) | {p.get("id") for p in m.get("extra", []) if str(p.get("id", "")).startswith("smp-")}
            path = set(have["path"]) | {it.get("id") for it in m.get("path", []) if str(it.get("ref", "")).startswith("smp-")}
            if not posts and not path:
                return JSONResponse({"ok": False, "error": "sample:none"}, status_code=400)
            m["extra"] = [p for p in m.get("extra", []) if p.get("id") not in posts]
            for k in ("answers", "comments", "accept", "pcat", "trash", "over", "stepimg"):
                if isinstance(m.get(k), dict):
                    for pid in posts:
                        m[k].pop(pid, None)
                    touched.add(k)
            m["path"] = [it for it in m.get("path", []) if it.get("id") not in path and it.get("ref") not in posts]
            for key, lst in list((m.get("paths") or {}).items()):
                m["paths"][key] = [it for it in lst if it.get("ref") not in posts]
            for uid_, st in (m.get("onboard") or {}).items():
                for i in path:
                    (st or {}).pop(i, None)
            touched |= {"extra", "path", "paths", "onboard"}
            db.set_meta(c, "sample_ids", "{}")
            db.audit(c, me.get("display"), "ev.sampleRm", {"x": "remove", "n": len(posts)}, client_ip(req))
        db.save_master(c, m, [k for k in touched if k in m])
        db.set_meta(c, "version", db.version() + 1)
    return _fresh(req, uid)


# ---------------------------------------------------------------- a Word document into the new-post form

def _doc_paragraphs(raw: bytes):
    """(style, is it numbered, text) of every paragraph of a .docx. No macros, no images: the text only."""
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        info = z.getinfo("word/document.xml")
        if info.file_size > 40 * 1024 * 1024:   # a zip bomb is refused before it is read
            raise ValueError("big")
        xml = z.read("word/document.xml")
    if b"<!DOCTYPE" in xml[:2000] or b"<!ENTITY" in xml[:2000]:
        raise ValueError("dtd")
    root = ElementTree.fromstring(xml)
    out = []
    for p in root.iter(W + "p"):
        text = "".join((t.text or "") if t.tag == W + "t" else ("\t" if t.tag == W + "tab" else "")
                       for t in p.iter() if t.tag in (W + "t", W + "tab")).strip()
        if not text:
            continue
        ppr = p.find(W + "pPr")
        style = ""
        numbered = False
        if ppr is not None:
            s = ppr.find(W + "pStyle")
            style = (s.get(W + "val") or "") if s is not None else ""
            numbered = ppr.find(W + "numPr") is not None
        out.append((style.lower(), numbered, re.sub(r"\s+", " ", text)[:1000]))
    return out


# the guide's head lines, the same words the site reads (KW.when and KW.need in client/template.html)
HEAD_LINE = re.compile(r"^\s*(?:מתי\s*משתמשים|מתי|use\s*when|when|צריך|נדרש|ציוד|כלים|you\s*need|need|tools)\s*:\s*\S", re.I)


def doc_to_post(raw: bytes, name: str = ""):
    ps = _doc_paragraphs(raw)
    if not ps:
        return {"title": re.sub(r"\.docx$", "", name, flags=re.I)[:160], "type": "guide", "text": ""}
    head = next((i for i, (s, _, _) in enumerate(ps) if s in ("title", "heading1", "1") or s.startswith("title")), None)
    title = ps[head][2] if head is not None else (ps[0][2] if len(ps[0][2]) <= 120 else re.sub(r"\.docx$", "", name, flags=re.I))
    rest = [p for i, p in enumerate(ps) if not (p[2] == title and (i == head or (head is None and i == 0)))]
    # "When: ..." and "Need: ..." lines go first, as lines of their own: numbered with the steps, the guide's own
    # "when to use it" and "what you need" became steps of it
    heads = [p[2] for p in rest if HEAD_LINE.match(p[2])]
    rest = [p for p in rest if not HEAD_LINE.match(p[2])]
    top = "\n".join(heads) + ("\n" if heads else "")
    typed = re.compile(r"^(\d{1,2}[.)]|step\s*\d+\s*[:.]?|שלב\s*\d+\s*[:.]?)\s*", re.I)
    is_step = lambda p: p[1] or p[0].startswith("heading") or bool(typed.match(p[2]))  # noqa: E731
    if sum(1 for p in rest if is_step(p)) >= 2:
        lead, steps = [], []
        for p in rest:
            if is_step(p):
                steps.append([typed.sub("", p[2]).rstrip(":"), []])
            elif steps:
                steps[-1][1].append(p[2])
            else:
                lead.append(p[2])
        # the description on the lines under its step: after ": " a dot in the title turned into a colon on the next save
        lines = [f"{n}. {t}" + ("\n" + "\n".join(d) if d else "") for n, (t, d) in enumerate(steps[:40], 1)]
        return {"title": title[:160], "type": "guide", "text": top + "\n".join(lines), "lead": " ".join(lead)[:600]}
    return {"title": title[:160], "type": "guide", "text": top + "\n".join(f"{n}. {p[2]}" for n, p in enumerate(rest[:40], 1))}


@router.post("/api/import/doc")
async def import_doc(req: Request):
    from .main import check_csrf, require_user
    check_csrf(req)
    require_user(req)
    raw = await req.body()
    if not raw or len(raw) > MAX_DOC:
        return JSONResponse({"ok": False, "error": "import:size"}, status_code=400)
    if raw[:2] != b"PK":
        return JSONResponse({"ok": False, "error": "import:kind"}, status_code=400)
    try:
        from urllib.parse import unquote
        out = doc_to_post(raw, unquote(req.headers.get("x-name", ""))[:200])
    except (zipfile.BadZipFile, KeyError, ValueError, ElementTree.ParseError):
        return JSONResponse({"ok": False, "error": "import:kind"}, status_code=400)
    return JSONResponse({"ok": True, **out}, headers={"Cache-Control": "no-store"})


@router.get("/api/app/file")
def apk_info():
    """Is the app's file on this server (the site offers the download next to "open in the app")."""
    p = apk_path()
    return {"ok": True, "apk": p is not None, "size": p.stat().st_size if p else 0}


@router.get("/kohai.apk")
def apk():
    p = apk_path()
    if p is None:
        raise HTTPException(404, "apk")
    return FileResponse(p, media_type="application/vnd.android.package-archive", filename="kohai.apk",
                        headers={"Cache-Control": "no-cache", "X-Content-Type-Options": "nosniff"})
