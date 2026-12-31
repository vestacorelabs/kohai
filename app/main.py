"""The web server: the site, the sign-in, the data API and uploaded files."""
import base64
import ipaddress
import json
import os
import secrets
import ssl
import threading
import time
import urllib.parse

import asyncio

from starlette.concurrency import run_in_threadpool

from fastapi import Body, FastAPI, HTTPException, Request, Response
from fastapi.responses import FileResponse, HTMLResponse, JSONResponse, PlainTextResponse
from starlette.middleware.gzip import GZipMiddleware

from . import auth, backup, config, db, knows, deploy, learn, privpage, restore, sysreset, secure, licensing, mail, media, mfa, notify, pubnet, quiz, practice, assign, semidx, person, packs, seed, setup as setupmod, store, video, orgset

from contextlib import asynccontextmanager


@asynccontextmanager
async def lifespan(_app):
    startup()
    semidx.start()  # the index of posts by meaning follows the data in the background
    yield


app = FastAPI(title="Kohai", docs_url=None, redoc_url=None, openapi_url=None, lifespan=lifespan)
app.include_router(learn.router)
app.include_router(deploy.router)  # readiness, usage, the sample pack, importing a document, the app file
app.include_router(semidx.router)  # search and suggestions by meaning
app.include_router(person.router)  # a person's activity as a picture
app.include_router(packs.router)  # content packs by job, loaded like templates
app.include_router(privpage.router)  # the full privacy policy page and its wizard's choices
app.include_router(sysreset.router)  # resetting the whole system from Settings
app.include_router(restore.router)  # restoring a backup from Settings, server  # the daily review, confidence and the mentor's marks


_rate_mult = [1.0]


class Bucket:
    """Token buckets per key (an address, a session): `rate` requests a second on average, `burst` at once.
    Kept in memory, at most `cap` keys (the oldest are dropped first)."""

    def __init__(self, rate, burst, cap=20000):
        self.rate, self.burst, self.cap, self.b = rate, burst, cap, {}

    def take(self, key):
        if self.rate <= 0 or not key:
            return True
        now = time.monotonic()
        burst, rate = self.burst * _rate_mult[0], self.rate * _rate_mult[0]
        tokens, last = self.b.pop(key, (burst, now))
        tokens = min(burst, tokens + (now - last) * rate)
        ok = tokens >= 1
        self.b[key] = (tokens - 1 if ok else tokens, now)  # re-inserted: the dict stays in order of use
        if len(self.b) > self.cap:
            for k in list(self.b)[:len(self.b) - self.cap]:
                del self.b[k]
        return ok


# Rate limits for every request (a flood from one address or one session gets 429, the rest keep working).
# The address limit is high on purpose: a whole team behind one mobile carrier address (CGNAT) or one office
# router shares it. KOHAI_RATE_IP=0 turns it off (load tests).
RATE_IP = Bucket(float(os.environ.get("KOHAI_RATE_IP", "40")), float(os.environ.get("KOHAI_BURST_IP", "400")))
RATE_SESSION = Bucket(float(os.environ.get("KOHAI_RATE_SESSION", "12")), float(os.environ.get("KOHAI_BURST_SESSION", "120")))
_COOKIE_RX = None
_RATE_MULT = {"normal": 1.0, "strict": 0.5, "relaxed": 2.0}


def _apply_rate_level():
    """The administrator chooses how strict the limits are (Settings); the numbers above are "normal"."""
    _rate_mult[0] = _RATE_MULT[orgset.get("rateLevel")]


def _session_of(headers):
    global _COOKIE_RX
    if _COOKIE_RX is None:
        import re
        _COOKIE_RX = re.compile(r"(?:^|;\s*)" + re.escape(auth.COOKIE) + r"=([^;]{8,})")
    m = _COOKIE_RX.search(headers.get(b"cookie", b"").decode("latin-1"))
    return m.group(1)[:24] if m else None


MAX_HEADERS, MAX_HEADER_BYTES = 200, 64 * 1024


class Guard:
    """Three checks before anything else runs: how many header lines there are and their size,
    the host name (the names set at install, or any private IP address, so a new DHCP address keeps working),
    and the size of a request body, counted as it arrives (a missing Content-Length does not skip it)."""

    def __init__(self, app_):
        self.app = app_

    @staticmethod
    def host_ok(host: str) -> bool:
        if not config.ALLOWED_HOSTS or config.ALLOWED_HOSTS == ["*"]:
            return True
        name = host.rsplit(":", 1)[0].strip("[]").lower() if host.count(":") <= 1 or host.startswith("[") else host
        if name in config.ALLOWED_HOSTS:
            return True
        try:
            ip = ipaddress.ip_address(name)
            return ip.is_private or ip.is_loopback
        except ValueError:
            return False

    async def __call__(self, scope, receive, send):
        if scope["type"] != "http":
            return await self.app(scope, receive, send)
        raw = scope.get("headers") or []
        # a browser or the app sends about 20 lines; a proxy adds a few. h11 stops a long header only when it comes in
        # pieces, so 10,000 short lines that came at once were answered as any request
        if len(raw) > MAX_HEADERS or sum(len(k) + len(v) for k, v in raw) > MAX_HEADER_BYTES:
            return await PlainTextResponse("Request headers too large", status_code=431,
                                           headers={"Connection": "close"})(scope, receive, send)
        headers = dict(raw)
        host = headers.get(b"host", b"").decode("latin-1")
        if not self.host_ok(host):
            return await PlainTextResponse("Invalid host header", status_code=400)(scope, receive, send)
        path = scope.get("path") or ""
        if path.startswith("/api/") and not licensing.open_when_locked(path, scope.get("method") or "GET") and licensing.locked_cached():
            # a locked installation keeps its data; only sign-in, the license page and the backup stay open
            return await JSONResponse({"error": "locked"}, status_code=503)(scope, receive, send)
        # behind a proxy listed in Settings, the address of the person: before, the whole organization shared the
        # proxy's address and its one bucket, so a busy hour got 429 for everyone
        ip = _real_ip((scope.get("client") or ("",))[0], headers.get(b"x-forwarded-for", b"").decode("latin-1"),
                      headers.get(b"x-real-ip", b"").decode("latin-1"))
        sess = _session_of(headers)
        _apply_rate_level()
        if not RATE_IP.take(ip) or (sess and not RATE_SESSION.take(sess)):
            return await JSONResponse({"ok": False, "error": "rate"}, status_code=429,
                                      headers={"Retry-After": "2", "Cache-Control": "no-store"})(scope, receive, send)
        if scope["path"] == "/api/state":
            limit = config.MAX_BODY_MB * 1048576
        elif scope["path"] == "/api/upload/video":
            limit = video.max_mb() * 1048576
        elif scope["path"] == "/api/import/doc":
            # a Word document with its pictures
            # 
            limit = deploy.MAX_DOC + 65536
        elif scope["path"] == "/api/admin/backups/upload":
            # a backup from the computer: whole databases and media. At the 1 MB of every other request, any real
            # backup was refused here before the upload ever reached its own limit (restore.MAX_UPLOAD)
            limit = restore.MAX_UPLOAD
        else:
            limit = 1048576
        try:
            declared = int(headers.get(b"content-length", b"0") or 0)
        except ValueError:
            declared = 0
        if declared > limit:
            return await JSONResponse({"ok": False, "error": "too-big"}, status_code=413)(scope, receive, send)
        seen = 0
        over = False
        is_api = scope["path"].startswith("/api/")

        async def send_h(msg):
            if over:
                return  # the framework's own answer to a cut body is replaced by 413 below
            if msg["type"] == "http.response.start":
                h = list(msg.get("headers") or [])
                names = {k.lower() for k, _ in h}
                add = [(b"x-content-type-options", b"nosniff"), (b"referrer-policy", b"same-origin"),
                       (b"x-frame-options", b"SAMEORIGIN"), (b"cross-origin-opener-policy", b"same-origin"),
                       (b"cross-origin-resource-policy", b"same-origin"), (b"x-permitted-cross-domain-policies", b"none"),
                       (b"permissions-policy", PERMS)]
                if is_api:
                    add.append((b"cache-control", b"no-store"))  # data and files are never kept by proxies
                if config.COOKIE_SECURE:
                    add.append((b"strict-transport-security", b"max-age=31536000"))
                h += [(k, v) for k, v in add if k not in names]
                msg = dict(msg, headers=h)
            await send(msg)

        async def counted():
            nonlocal seen, over
            msg = await receive()
            if msg["type"] == "http.request":
                seen += len(msg.get("body", b""))
                if seen > limit:
                    over = True
                    raise _TooBig()
            return msg
        t0 = time.perf_counter()
        try:
            await self.app(scope, counted, send_h)
        except _TooBig:
            pass
        if over:
            over = False
            await JSONResponse({"ok": False, "error": "too-big"}, status_code=413)(scope, receive, send_h)
        if TIMING is not None:
            TIMING.append((scope["method"] + " " + scope["path"], time.perf_counter() - t0))


class _TooBig(Exception):
    pass


# KOHAI_TIMING=1 keeps how long each request took inside the server (for load tests: /api/timing, admin only)
TIMING = [] if os.environ.get("KOHAI_TIMING") == "1" else None


app.add_middleware(GZipMiddleware, minimum_size=1024)
app.add_middleware(Guard)

_page = None
_brand = None
_ip_fails = {}  # address -> recent failed sign-in times
_ip_trying = {}  # address -> sign-ins still being checked
_ip_lock = threading.Lock()
IP_LIMIT, IP_WINDOW = 30, 15 * 60

# Browser features the page never uses are turned off, so injected code could not use them either.
# serial and bluetooth for this page itself: printing a sticker straight to a label printer. With "=()" Chrome turned
# both off for the page, and every attempt ended as "no printer was found"
PERMS = (b"camera=(), microphone=(), geolocation=(), payment=(), usb=(), serial=(self), hid=(), bluetooth=(self), "
         b"midi=(), display-capture=(), screen-wake-lock=(), publickey-credentials-get=(), xr-spatial-tracking=()")
CSP = ("default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
       "font-src 'self' data:; img-src 'self' data: blob:; connect-src 'self'; media-src 'self'; worker-src 'self'; "
       "frame-src https://www.youtube-nocookie.com; "
       "frame-ancestors 'self'; base-uri 'none'; form-action 'self'; object-src 'none'")


def csp_page(nonce: str) -> str:
    """The policy of the signed-in page, the sign-in page and the setup page: a script element runs only from this
    server's own files, or when it carries this answer's one-time stamp (the scripts written into the page). No inline
    handler runs at all: the page's buttons carry data-onclick="..." and client/handlers.js reads them. A script
    element or an onclick that someone manages to slip into the page does not run."""
    return CSP.replace("script-src 'self';", "script-src 'self' 'nonce-%s'; script-src-attr 'none';" % nonce, 1)

GUEST_KEYS = {"units": [], "regions": [], "roles": [], "users": [], "assign": [], "onboard": {}, "mentor": {},
              "votes": {}, "avotes": {}, "solved": {}, "marks": {}, "follows": {}, "recent": [], "misses": [],
              "audit": [], "reviews": [], "cats": [], "pcat": {}, "extra": [], "answers": {}, "comments": {},
              "seq": 100, "v8": 1, "v9": 1, "v10": 1, "v11": 1}


def startup():
    restore.apply_pending()  # a restore chosen on the website, before the database opens
    sysreset.apply_pending()  # a reset chosen on the website: the data goes and the wizard waits again
    db.connect()
    try:
        packs.rename_products()  # Linux, not לינוקס, in content loaded before the packs were fixed
    except Exception:
        pass
    if setupmod.web_mode() and db.get_meta("initialized") != "1":
        print(f"Setup is waiting in the browser. Setup code: {setupmod.code()}", flush=True)
    else:
        pw = seed.ensure_initialized(os.environ.get("KOHAI_ORG", "My organization"),
                                     os.environ.get("KOHAI_LANG", "en"),
                                     os.environ.get("KOHAI_ADMIN_EMAIL", "admin@example.com"))
        if pw:
            print(f"First run. Administrator: admin  temporary password: {pw}", flush=True)
    if setupmod.needed():
        return  # nothing else to load until setup is done in the browser
    _load_services()


_services_up = False


def _load_services():
    global _services_up
    if _services_up:
        return
    _services_up = True
    master = db.load_master()
    if store.migrate(master):
        with db.tx() as c:
            db.save_master(c, master, ["extra", "answers", "comments", "trash", "org", "roles"])
            db.set_meta(c, "version", db.version() + 1)
    db.prune_audit(store.log_days(master.get("org", {})))
    quiz.for_client()
    if os.environ.get("KOHAI_BACKGROUND", "1") == "0":
        # the tests (tests/conftest.py): no background threads. Each test loads the modules again, and threads left
        # from earlier tests kept their own database connections open while later tests swapped the files (a Bus
        # error in SQLite on Python 3.14) and took emails from the queue of the running test
        return
    mail.start_worker()
    backup.start()
    video.start()
    threading.Thread(target=_sweep_loop, daemon=True, name="sweep").start()
    threading.Thread(target=_weekly_loop, daemon=True, name="weekly").start()
    if os.environ.get("KOHAI_STATUS_CHECK", "") != "0":  # the loop checks only while the setting is on
        threading.Thread(target=licensing.loop, daemon=True, name="status").start()


def _weekly_loop():
    """Every hour: the weekly emails (summary of notifications, knowledge gaps) when a week has passed."""
    while True:
        try:
            notify.weekly(brand()["name"])
            notify.daily(brand()["name"])
        except Exception as e:
            print(f"weekly: {e}", flush=True)
        time.sleep(900)


def _sweep_loop():
    """Every 6 hours: videos that no post uses, a day after they were uploaded, are removed."""
    while True:
        try:
            video.sweep(set(store._index_media(db.master_ro())))
        except Exception as e:
            print(f"sweep: {e}", flush=True)
        time.sleep(6 * 3600)


def brand():
    global _brand
    if _brand is None:
        _brand = config.load_branding()
    return _brand


def rebrand(html, name):
    """Replace the visible brand name, but never inside identifiers like the X-Kohai / X-Kohai-Poll
    request headers (which carry the word), or the lowercase localStorage keys. Case-sensitive, and X- protected."""
    if not name or name == "Kohai":
        return html
    guard = "\x00INF\x00"
    html = html.replace("X-Kohai", guard)
    html = html.replace("Kohai", name)
    return html.replace(guard, "X-Kohai")


def page_template():
    global _page
    if _page is None:
        html = (config.WEB_DIR / "index.html").read_text(encoding="utf-8")
        b = brand()
        for k in ("LOGO_DARK", "LOGO_LIGHT", "ICON", "APPICON"):
            html = html.replace("{{" + k + "}}", b[k])
        html = rebrand(html, b["name"])
        _page = _split_assets(html)
    return _page


_assets = {}


def _split_assets(html):
    """The big script and styles leave the page and become files the browser keeps.
    The page itself is small and never cached; each file is named by its contents, so a
    new version gets a new name and the browser keeps the old one for exactly as long as it is right. Every move
    between pages then downloads about 10KB instead of 440KB, and the phone reuses the compiled script."""
    import hashlib
    import re as re_
    out, pos = [], 0
    for m in re_.finditer(r"<(script|style)>(.*?)</\1>", html, re_.S):
        kind, body = m.group(1), m.group(2)
        if len(body) < (100_000 if kind == "script" else 20_000):
            continue
        h = hashlib.sha256(body.encode("utf-8")).hexdigest()[:20]
        name = f"{h}.{'js' if kind == 'script' else 'css'}"
        _assets[name] = body.encode("utf-8")
        tag = f'<script src="/assets/{name}"></script>' if kind == "script" else f'<link rel="stylesheet" href="/assets/{name}">'
        out.append(html[pos:m.start()]); out.append(tag); pos = m.end()
    out.append(html[pos:])
    return "".join(out)


_assets_gz = {}


@app.get("/assets/{name}")
def page_asset(name: str, req: Request):
    if name not in _assets:
        page_template()
    data = _assets.get(name)
    if data is None:
        raise HTTPException(404, "not-found")
    headers = {"Cache-Control": "public, max-age=31536000, immutable", "X-Content-Type-Options": "nosniff", "Vary": "Accept-Encoding"}
    if "gzip" in (req.headers.get("accept-encoding") or "").lower():
        # compressed once and kept: the same 1.6 MB script was compressed again for every first visit (about 60 ms of
        # the server's processor each time, measured), and nothing else was answered meanwhile
        gz = _assets_gz.get(name)
        if gz is None:
            import gzip
            gz = _assets_gz[name] = gzip.compress(data, 9, mtime=0)
        data = gz
        headers["Content-Encoding"] = "gzip"
    return Response(data, media_type="text/javascript; charset=utf-8" if name.endswith(".js") else "text/css; charset=utf-8",
                    headers=headers)


_DEV_RE = __import__("re").compile(r"^[A-Za-z0-9-]{4,64}$")


def device_of(req: Request):
    """The app's device id (Android's id for this app on this phone) and the phone's own address (Wi-Fi, mobile data, or
    the VPN when one is on), as the app sends them. Only well-formed values; they are for the log, never for access."""
    out = {}
    d = (req.headers.get("x-kohai-device") or "").strip()
    if _DEV_RE.match(d):
        out["dev"] = d
    ip = (req.headers.get("x-kohai-device-ip") or "").strip().split("%")[0]
    try:
        if ip:
            out["dip"] = str(ipaddress.ip_address(ip))
    except ValueError:
        pass
    return out or None


def client_ip(req: Request):
    """The address of whoever sent the request. Behind a proxy that the administrator listed in the settings,
    the address the proxy passes on (X-Forwarded-For, read from the right, skipping the listed proxies).
    From anyone else the header is ignored, so nobody can pick an address to get around the lockout."""
    db.request_dev.set(device_of(req))
    return _real_ip(req.client.host if req.client else "", req.headers.get("x-forwarded-for") or "",
                    req.headers.get("x-real-ip") or "")


def _real_ip(peer, xff, xri):
    try:
        nets = orgset.proxies()
    except Exception:
        return peer
    if not nets or not _in_nets(peer, nets):
        return peer
    chain = [x.strip() for x in (xff or "").split(",") if x.strip()]
    if not chain and (xri or "").strip():
        chain = [xri.strip()]
    for ip in reversed(chain):
        if not _valid_ip(ip):
            break
        if not _in_nets(ip, nets):
            return ip
    return peer


def _valid_ip(ip):
    try:
        ipaddress.ip_address(ip)
        return True
    except ValueError:
        return False


def _in_nets(ip, nets):
    try:
        a = ipaddress.ip_address(ip)
    except ValueError:
        return False
    return any(a in n for n in nets)


def current_user(req: Request):
    # a background poll does not count as activity for the 2-hour sign-out
    uid = auth.session_user(req.cookies.get(auth.COOKIE), active=req.headers.get("x-kohai-poll") != "1")
    db.request_uid.set(uid)  # log lines of this request carry the person's id
    db.request_dev.set(device_of(req))
    return uid


def max_tabs() -> int:
    """Fixed by the server, not an organization setting. KOHAI_MAX_TABS exists for the
    browser tests, which open many pages of one account; 0 turns the limit off."""
    try:
        limit = int(os.environ.get("KOHAI_MAX_TABS", "2"))
    except ValueError:
        limit = 2
    return max(0, min(limit, 20))


# the page-limit check skips these: the limit page itself, and leaving
_TAB_FREE = ("/api/tab", "/api/logout", "/api/auth/logout")


def _from_app(req: Request) -> bool:
    """A request of the Android app. The pages inside the app say KohaiApp/ in the user agent; the app's own
    connections said only Dalvik/ before the build, so every save from the app was refused (409) while two browser pages
    of the same account were open. They always carry the app's device id, which the site never sends."""
    return "KohaiApp/" in (req.headers.get("user-agent") or "") or bool(_DEV_RE.match((req.headers.get("x-kohai-device") or "").strip()))


def _tab_gate(req: Request, uid):
    """Every request of a signed-in browser page keeps to the limit of open pages.
    The Android app is a screen of its own and is not counted."""
    if req.url.path in _TAB_FREE or _from_app(req):
        return
    tid = (req.headers.get("x-kohai-tab") or "")[:40]
    if not practice.tab_may_act(uid, tid, max_tabs(), write=req.method not in ("GET", "HEAD")):
        raise HTTPException(409, "tabs")


def require_user(req: Request, allow_waiting=False):
    uid = current_user(req)
    if not uid:
        raise HTTPException(401, "signin")
    _tab_gate(req, uid)
    if not allow_waiting:
        u = store.users(db.master_ro()).get(uid)
        if u and u.get("mustChange"):
            raise HTTPException(403, "mustChange")  # a temporary password opens only the password page
    return uid


def check_csrf(req: Request):
    # A cross-site form cannot set custom headers, and the cookie is SameSite=Strict as well.
    if req.headers.get("x-kohai") != "1":
        raise HTTPException(403, "csrf")


_store = {"id": None}


def store_id():
    """A random id of this database, made the first time it is asked for. It never leaves the server except to the
    page itself: a browser that kept data from an earlier installation on the same address sees a different id and
    clears what it kept (unsent changes, settings), so nothing from the old data reaches the new one.
    A restore keeps the id, because it is the same data."""
    if _store["id"] is None:
        v = db.get_meta("store_id")
        if not v:
            v = secrets.token_hex(8)
            with db.tx() as c:
                db.set_meta(c, "store_id", v)
        _store["id"] = v
    return _store["id"]


# Arriving from the other site (organization <-> public network): the SameSite=Strict cookie is not sent on a link
# from another site, so a signed-in person would see the sign-in page. The page then comes once more from itself
# (same site, the cookie goes). Only for the link pages and ?from=, once per tab within 15 seconds.
XS_JS = ("window.__HASH0=location.hash;(function(){try{var S=window.__SRV;if(S&&S.me){sessionStorage.removeItem('kohai-xs');return}"
         "if(!/[?&](page=link|page=linked|from=)/.test(location.search))return;"
         "var l=+sessionStorage.getItem('kohai-xs')||0;if(Date.now()-l<15000)return;"
         "sessionStorage.setItem('kohai-xs',String(Date.now()));"
         # a different query, or a same-address replace with a #fragment only scrolls and loads nothing
         "var u=new URL(location.href);u.searchParams.set('xs','1');location.replace(u.href)}catch(e){}})();")

# runs before any other script on the page (see index)
WIPE_JS = ("(function(){try{var s=window.__SRV&&window.__SRV.inst;if(!s||localStorage.getItem('inf-inst')===s)return;"
           "var ok=function(k){return k.indexOf('kohai')===0||k.indexOf('inf-')===0||k.indexOf('inf.')===0};"
           "Object.keys(localStorage).filter(ok).forEach(function(k){localStorage.removeItem(k)});"
           "Object.keys(sessionStorage).filter(ok).forEach(function(k){sessionStorage.removeItem(k)});"
           "localStorage.setItem('inf-inst',s)}catch(e){}})();")


def boot_for(req: Request):
    token = req.cookies.get(auth.COOKIE)
    uid = auth.session_user(token)
    master = db.master_ro()
    if uid and uid in store.users(master):
        ver = db.ro_version()
        v = store.view(master, uid)
        store.remember_view(auth.session_key(token), ver, v)
        lic = licensing.public_info(store.is_admin(master, uid))
        return {"v": ver, "me": uid, "D": v, "lic": lic, "inst": store_id(), "kind": pubnet.kind()}
    org = master.get("org", {})
    d = dict(GUEST_KEYS)
    d["org"] = {k: org.get(k) for k in ("name", "lang", "theme", "vis", "pwMin", "fields")}
    return {"v": 0, "me": None, "D": d, "lic": {"lock": licensing.locked_cached()}, "inst": store_id(), "kind": pubnet.kind()}


def _json_for_script(obj):
    # every "<" escaped, not only "</": "<!--" followed by "<script" in a title would otherwise keep the inline script
    # open past its own end tag (the HTML parser's double-escaped state) and break the page for everyone who sees it
    return json.dumps(obj, ensure_ascii=False).replace("<", "\\u003c").replace("\u2028", "\\u2028").replace("\u2029", "\\u2029")


SETUP_PAGE = None


def setup_page():
    global SETUP_PAGE
    if SETUP_PAGE is None:
        html = (config.WEB_DIR / "setup.html").read_text(encoding="utf-8")
        name = brand()["name"]
        html = rebrand(html, name)
        SETUP_PAGE = html
    return SETUP_PAGE


@app.get("/api/setup/state")
def setup_state(req: Request):
    if not setupmod.needed():
        return {"needed": False}
    return {"needed": True, "https": config.COOKIE_SECURE, "kind": pubnet.kind()}


@app.post("/api/setup")
def setup_run(req: Request, body: dict = Body(...)):
    if not setupmod.needed():
        raise HTTPException(409, "done")
    if not setupmod.code_ok(body.get("code")):
        raise HTTPException(403, "code")
    ok, err = setupmod.run(body)
    if not ok:
        return JSONResponse({"ok": False, "error": err}, status_code=400 if err != "done" else 409)
    _load_services()  # the workers can start now that the database exists
    return {"ok": True}


@app.post("/api/setup/mail-test")
def setup_mail_test(req: Request, body: dict = Body(...)):
    if not setupmod.needed():
        raise HTTPException(409, "done")
    if not setupmod.code_ok(body.get("code")):
        raise HTTPException(403, "code")
    m = body.get("mail") or {}
    to = str(body.get("to") or m.get("user") or m.get("from") or "").strip()
    if "@" not in to:
        return JSONResponse({"ok": False, "error": "to"}, status_code=400)
    try:
        port = int(m.get("port") or 587)
    except (TypeError, ValueError):
        return JSONResponse({"ok": False, "error": "port"}, status_code=400)
    s = {"host": str(m.get("host") or "").strip(), "port": port, "sec": m.get("sec") or "starttls",
         "user": str(m.get("user") or "").strip(), "password": str(m.get("password") or ""),
         "from": str(m.get("from") or m.get("user") or "").strip(), "tenant": "", "client": "", "secret": ""}
    if not s["host"]:
        return JSONResponse({"ok": False, "error": "host"}, status_code=400)
    if str(m.get("from") or "").strip() and not setupmod._valid_email(s["from"]):
        return JSONResponse({"ok": False, "error": "mailFrom"}, status_code=400)
    ok, err = mail.try_send(s, to, "Kohai setup test", "Setup test message.")
    return {"ok": ok, "error": err, "why": mail.why(err) if not ok else ""}


@app.post("/api/setup/cert")
async def setup_cert(req: Request):
    if not setupmod.needed():
        raise HTTPException(409, "done")
    form = await req.form()
    if not setupmod.code_ok(form.get("code")):
        raise HTTPException(403, "code")
    cert = form.get("cert")
    key = form.get("key")
    if cert is None or key is None:
        return JSONResponse({"ok": False, "error": "files"}, status_code=400)
    cb = await cert.read()
    kb = await key.read()
    if len(cb) > 200_000 or len(kb) > 200_000:
        return JSONResponse({"ok": False, "error": "big"}, status_code=400)
    ok, err = setupmod.save_cert(cb, kb)
    return {"ok": ok, "error": err}


@app.get("/", response_class=HTMLResponse)
@app.get("/index.html", response_class=HTMLResponse)
def index(req: Request):
    if setupmod.needed():
        nonce = secrets.token_urlsafe(16)
        return HTMLResponse(setup_page().replace("<script", '<script nonce="%s"' % nonce),
                            headers={"Cache-Control": "no-store", "X-Content-Type-Options": "nosniff",
                                     "Referrer-Policy": "same-origin", "X-Frame-Options": "SAMEORIGIN",
                                     "Content-Security-Policy": csp_page(nonce), "Permissions-Policy": PERMS.decode()})
    boot = boot_for(req)
    b = brand()
    boot["brand"] = b["name"]
    boot["slogan"] = b["slogan"]
    boot["about"] = b["about"]
    boot["lockup"] = b["name"] == "Kohai"  # the name and slogan as pictures, only while the product keeps its name
    boot["cert"] = _local_cert() is not None  # a certificate made here: the sign-in page offers it for phones
    boot["fp"] = _cert_fp()  # for the app's setup link and QR (the app pins this certificate)
    boot["signup"] = _signup_open()  # a public network with no mail server takes no sign-ups
    if pubnet.kind() == "public":
        boot["signupPolicy"] = _signup_policy()
    # the accessibility statement is public by law (regulation 35): the coordinator's details from Settings
    a = ((db.master_ro().get("org") or {}).get("a11y")) or {}
    boot["a11y"] = {k: str(a.get(k) or "")[:120] for k in ("name", "phone", "email", "date")} if isinstance(a, dict) else {}
    # the privacy notice is shown before signing in too (section 11 of the Privacy Protection Law, as amended in 13):
    # who controls the data and whom to contact about it, as the administrator set them in Settings
    o_ = db.master_ro().get("org") or {}
    boot["privacy"] = {k: str(o_.get(k) or "")[:300] for k in ("privacyOwner", "privacyRole", "privacyName", "privacyContact",
                                                                  "privacyPhone", "privacyUrl", "privacyDuty")}
    if not boot["privacy"]["privacyUrl"] and privpage.clean(o_.get("privacyPolicy"))["on"]:
        boot["privacy"]["privacyUrl"] = "/privacy-policy"  # the policy page of the system, when the wizard published it
    # Settings opened by its address (the app opens it this way): what three of its sections ask the server for comes
    # with the page, so an administrator does not watch them fill in. Administrators only.
    if req.query_params.get("page") == "settings" and boot.get("me") and store.has(db.master_ro(), boot["me"], "admin"):
        try:
            from . import restore as _restore
            t_ = tlsadmin.info()
            t_.update(ok=True, domain=os.environ.get("KOHAI_DOMAIN", ""), proxyPort=os.environ.get("KOHAI_PUBLIC_PORT", ""), url=config.PUBLIC_URL)
            boot["adm"] = {"tls": t_, "rs": _restore._list(), "sec": list(reversed(secure.incidents()))}
        except Exception:
            pass  # the sections ask for themselves, as before
    nonce = secrets.token_urlsafe(16)
    # the stamp goes on the page's own script elements first, and only then the data is written in
    html = page_template().replace("<script", '<script nonce="%s"' % nonce)
    html = html.replace("/*__SRV_BOOT__*/", "window.__SRV=" + _json_for_script(boot) + ";" + WIPE_JS + XS_JS, 1)
    resp = HTMLResponse(html, headers={"Cache-Control": "no-store", "X-Content-Type-Options": "nosniff",
                                       "Referrer-Policy": "same-origin", "X-Frame-Options": "SAMEORIGIN",
                                       "Content-Security-Policy": csp_page(nonce),
                                       "Permissions-Policy": PERMS.decode()})
    if req.cookies.get(auth.COOKIE) and not boot.get("me"):
        # a cookie of a session this database does not know (old installation, or expired): drop it
        resp.delete_cookie(auth.COOKIE, path="/", secure=config.COOKIE_SECURE, httponly=True, samesite="strict")
    return resp


@app.head("/")
def index_head():
    return Response(status_code=200, headers={"Cache-Control": "no-store"})


@app.get("/api/health")
def health(req: Request):
    """For monitoring: only "ok" to anyone. Versions only for a signed-in system administrator."""
    uid = current_user(req)
    if uid and store.is_admin(db.master_ro(), uid):
        import ssl
        return {"ok": True, "version": db.version(), "sqlite": db.sqlite_version(), "tls": ssl.OPENSSL_VERSION,
                "pq_tls": ssl.OPENSSL_VERSION_INFO >= (3, 5)}
    return {"ok": True}


# Sign-ins wait for a free Argon2 slot here, in the event loop, not inside a worker thread: a crowd signing in
# together must not take every thread and leave the rest of the site waiting.
_login_slots = asyncio.Semaphore(os.cpu_count() or 2)


_login_waiting = 0
LOGIN_QUEUE = int(os.environ.get("KOHAI_LOGIN_QUEUE", "200"))


@app.post("/api/auth/login")
async def login(req: Request, body: dict = Body(...)):
    # a crowd of sign-ins from many addresses waits in a queue of limited length; beyond it, "try again"
    global _login_waiting
    if _login_waiting >= LOGIN_QUEUE:
        return JSONResponse({"ok": False, "error": "busy"}, status_code=503, headers={"Retry-After": "5"})
    _login_waiting += 1
    try:
        async with _login_slots:
            return await run_in_threadpool(_login, req, body)
    finally:
        _login_waiting -= 1


def _not_https(req: Request):
    """Opened over plain HTTP through a proxy (Nginx Proxy Manager without Kohai's certificate yet): the browser drops the
    Secure session cookie, so a right password looked like nothing happened. Said in words instead."""
    if config.COOKIE_SECURE and (req.headers.get("x-forwarded-proto") or "").split(",")[0].strip().lower() == "http":
        url = os.environ.get("KOHAI_URL") or ("https://" + (req.headers.get("host") or "").split(":")[0])
        return JSONResponse({"ok": False, "error": {"key": "login.notHttps", "vars": {"u": url}}}, status_code=400)
    return None


def _login(req: Request, body: dict):
    check_csrf(req)
    bad = _not_https(req)
    if bad:
        return bad
    ip = client_ip(req)
    now = time.time()
    with _ip_lock:  # sign-ins run in two threads at once: count the tries still running too
        recent = [x for x in _ip_fails.get(ip, []) if now - x < IP_WINDOW]
        _ip_fails[ip] = recent
        if len(recent) + _ip_trying.get(ip, 0) >= IP_LIMIT:
            # many failures from one address, across accounts
            secure.login_burst(ip)
            return JSONResponse({"ok": False, "error": {"key": "login.locked", "vars": {"m": 15}}}, status_code=429)
        _ip_trying[ip] = _ip_trying.get(ip, 0) + 1
    try:
        master = db.master_ro()
        user, err = auth.login(master, str(body.get("username", ""))[:120], str(body.get("password", ""))[:200], client_ip(req))
    finally:
        with _ip_lock:
            _ip_trying[ip] -= 1
            if not _ip_trying[ip]:
                del _ip_trying[ip]
    if err:
        with _ip_lock:
            if err.get("key") == "srv.loginBad":
                _ip_fails.setdefault(ip, []).append(now)
            if len(_ip_fails) > 10000:
                for k in [k for k, v in _ip_fails.items() if not v or now - v[-1] > IP_WINDOW]:
                    _ip_fails.pop(k, None)
        return JSONResponse({"ok": False, "error": err}, status_code=401)
    _ip_fails.pop(ip, None)
    app_on = mfa.totp_on(user["id"])
    if (app_on or mfa.required(master, user)) and not mfa.device_ok(user["id"], req.cookies.get(mfa.DEVICE_COOKIE)):
        # the code screen speaks the account's language: the password was right, and before it the page or the app
        # spoke the phone's
        lang = user.get("lang") if user.get("lang") in ("he", "en") else None
        if app_on:  # the authenticator app: no email
            return JSONResponse({"ok": False, "mfa": True, "ticket": mfa.start_app(user, ip), "via": "app", "lang": lang})
        ticket, e = mfa.start(master, user, ip, brand()["name"])
        if e:
            return JSONResponse({"ok": False, "error": {"key": e, "vars": {}}}, status_code=401)
        return JSONResponse({"ok": False, "mfa": True, "ticket": ticket, "lang": lang})
    return _signed_in(req, user, keep=bool(body.get("remember")))


def _signed_in(req, user, remember=False, keep=False):
    """`keep` is "remember me": 14 days. Without it the cookie ends with the browser, and the server
    ends the session after 2 hours without activity. `remember` is the two-step "remember this device"."""
    auth.audit_login(user, client_ip(req))
    token = auth.create_session(user["id"], client_ip(req), req.headers.get("user-agent", ""), remember=keep)
    # mustChange: the site does not offer to save a temporary password; it saves the new one
    resp = JSONResponse({"ok": True, "mustChange": bool(user.get("mustChange"))})
    resp.set_cookie(auth.COOKIE, token, httponly=True, samesite="strict", secure=config.COOKIE_SECURE,
                    max_age=orgset.get("rememberD") * 86400 if keep else None, path="/")
    if remember:
        resp.set_cookie(mfa.DEVICE_COOKIE, mfa.remember_device(user["id"]), httponly=True, samesite="strict",
                        secure=config.COOKIE_SECURE, max_age=mfa.DEVICE_DAYS * 86400, path="/")
    return resp


@app.post("/api/auth/mfa")
def login_code(req: Request, body: dict = Body(...)):
    check_csrf(req)
    bad = _not_https(req)
    if bad:
        return bad
    uid, err = mfa.finish(str(body.get("ticket", ""))[:100], str(body.get("code", ""))[:12])
    if err:
        with db.tx() as c:
            db.audit(c, None, "ev.mfaFail", {}, client_ip(req))
        return JSONResponse({"ok": False, "error": {"key": err, "vars": {}}}, status_code=401)
    user = store.users(db.master_ro()).get(uid)
    if not user or user.get("blocked") or user.get("del"):
        return JSONResponse({"ok": False, "error": {"key": "login.blocked", "vars": {}}}, status_code=401)
    return _signed_in(req, user, remember=bool(body.get("remember")), keep=bool(body.get("keep")))


@app.post("/api/auth/mfa/state")
def login_code_state(req: Request, body: dict = Body(...)):
    """Was the email with the sign-in code sent? Without a working mail server the page says so instead of waiting."""
    check_csrf(req)
    ticket = str(body.get("ticket", ""))[:100]
    if not mfa.user_for_ticket(ticket):
        return JSONResponse({"ok": False, "error": {"key": "srv.mfaExpired", "vars": {}}}, status_code=401)
    if mfa.ticket_kind(ticket) == "app":
        return {"ok": True, "state": "app"}
    return {"ok": True, "state": mfa.send_state(ticket)}


@app.post("/api/auth/mfa/resend")
def login_code_again(req: Request, body: dict = Body(...)):
    check_csrf(req)
    ticket = str(body.get("ticket", ""))[:100]
    uid = mfa.user_for_ticket(ticket)
    master = db.master_ro()
    user = store.users(master).get(uid) if uid else None
    if not user:
        return JSONResponse({"ok": False, "error": {"key": "srv.mfaExpired", "vars": {}}}, status_code=401)
    if mfa.ticket_kind(ticket) == "app":  # the code comes from the app, there is nothing to send
        return JSONResponse({"ok": False, "error": {"key": "srv.mfaApp", "vars": {}}}, status_code=400)
    _, e = mfa.start(master, user, client_ip(req), brand()["name"], ticket=ticket)
    if e:
        return JSONResponse({"ok": False, "error": {"key": e, "vars": {}}}, status_code=429)
    return {"ok": True}


@app.post("/api/auth/logout")
def logout(req: Request):
    check_csrf(req)
    token = req.cookies.get(auth.COOKIE)
    if token:
        uid = auth.session_user(token)
        if uid:
            master = db.master_ro()
            with db.tx() as c:
                db.audit(c, store.users(master).get(uid, {}).get("display"), "ev.logout", {}, client_ip(req))
        store.forget(auth.session_key(token))
        auth.end_session(token)
    # pictures and files of the organization leave the browser's cache with the person (shared computers)
    resp = JSONResponse({"ok": True}, headers={"Clear-Site-Data": '"cache"'})
    resp.delete_cookie(auth.COOKIE, path="/")
    return resp


@app.get("/api/state")
def get_state(req: Request, have: int = -1):
    uid = require_user(req, allow_waiting=True)
    master = db.master_ro()
    ver = db.ro_version()
    if have == ver:
        return JSONResponse({"v": ver, "same": True})
    if uid not in store.users(master):
        raise HTTPException(401, "signin")
    skey = auth.session_key(req.cookies.get(auth.COOKIE))
    v = store.view(master, uid)
    old = store.base_view(skey, have) if have >= 0 else None
    store.remember_view(skey, ver, v)
    if old is not None:
        P, gone = store.delta(old, v)  # only what changed since the version this page has
        return JSONResponse({"v": ver, "P": P, "gone": gone})
    # JSONResponse directly: returning a dict makes FastAPI walk every value first (slow for the whole data)
    return JSONResponse({"v": ver, "D": v})


SAVE_LIMIT = int(os.environ.get("KOHAI_SAVES_PER_MIN", "120"))  # per session; a script cannot flood the log
_saves = {}


def _save_rate(skey):
    """Seconds to wait when this session has saved SAVE_LIMIT times in the last minute, else 0."""
    now = time.time()
    t = [x for x in _saves.get(skey, ()) if now - x < 60]
    if len(t) >= SAVE_LIMIT:
        _saves[skey] = t
        return int(61 - (now - t[0]))
    t.append(now)
    _saves[skey] = t
    if len(_saves) > 5000:
        for k in [k for k, v in _saves.items() if not v or now - v[-1] > 60]:
            _saves.pop(k, None)
    return 0


@app.post("/api/state")
def post_state(req: Request, body: dict = Body(...)):
    check_csrf(req)
    uid = require_user(req, allow_waiting=True)
    token = req.cookies.get(auth.COOKIE)
    skey = auth.session_key(token)
    wait = _save_rate(skey)
    if wait:
        return JSONResponse({"ok": False, "error": "rate"}, status_code=429, headers={"Retry-After": str(wait)})
    try:  # a base that is not a number is a bad request, not a crash
        base_n = int(body.get("base", -1))
    except (TypeError, ValueError):
        return JSONResponse({"ok": False, "error": "base"}, status_code=400)
    base = store.base_view(skey, base_n)
    if base is None:
        return JSONResponse({"ok": False, "reload": True}, status_code=409)
    new = body.get("D")
    if not isinstance(new, dict):
        raise HTTPException(400, "bad")
    sent = None
    if body.get("partial"):
        # the page sent only the parts it changed; everything else is what it had
        sent = set(new)
        new = dict(base, **new)
    try:
        ok, errors = store.apply_save(uid, base, new, client_ip(req), brand()["name"], keep_session=skey, sent=sent)
    except media.MediaError as e:
        return JSONResponse({"ok": False, "errors": [f"media:{e}"]}, status_code=400)
    if errors == ["self-removed"]:
        store.forget(skey)
        auth.end_session(token)
        resp = JSONResponse({"ok": True, "gone": True})
        resp.delete_cookie(auth.COOKIE, path="/")
        return resp
    master = db.master_ro()
    if uid not in store.users(master):
        raise HTTPException(401, "signin")
    ver = db.ro_version()
    v = store.view(master, uid)
    store.remember_view(skey, ver, v)
    if not ok:
        return JSONResponse({"ok": False, "errors": errors, "v": ver, "D": v}, status_code=403)
    if sent is not None:
        P, gone = store.delta(base, v)  # what the page changed comes back too, as the server keeps it
        return JSONResponse({"ok": True, "v": ver, "P": P, "gone": gone})
    return JSONResponse({"ok": True, "v": ver, "D": v})


@app.post("/api/me/delete")
def delete_me(req: Request, body: dict = Body(...)):
    check_csrf(req)
    uid = require_user(req, allow_waiting=True)
    token = req.cookies.get(auth.COOKIE)
    err = store.delete_self(uid, str(body.get("username", ""))[:120], client_ip(req))
    if err:
        return JSONResponse({"ok": False, "error": err}, status_code=400)
    store.forget(auth.session_key(token))
    # pictures and files of the organization leave the browser's cache with the person (shared computers)
    resp = JSONResponse({"ok": True}, headers={"Clear-Site-Data": '"cache"'})
    resp.delete_cookie(auth.COOKIE, path="/")
    return resp


def _media_for(req: Request, mid: str):
    uid = require_user(req)
    found = media.lookup(mid)
    if not found or not store.may_open_media(uid, mid, found["owner"]):
        raise HTTPException(404, "not-found")  # the same answer as a file that does not exist
    return uid, found


# Media is asked again each time it is shown, and the answer is "not modified" while the file is the same: the
# browser keeps its copy, but shows it only after the server checked the person may see it.
MEDIA_CACHE = "private, no-cache"


def _media_file(req, path, mime, headers):
    resp = FileResponse(path, media_type=mime, headers=headers, stat_result=os.stat(path))
    tags = [t.strip() for t in (req.headers.get("if-none-match") or "").split(",")]
    if resp.headers.get("etag") in tags:
        return Response(status_code=304, headers={k: resp.headers[k] for k in ("etag", "cache-control", "last-modified")})
    return resp


@app.get("/api/media/{mid}")
def get_media(mid: str, req: Request):
    uid, f = _media_for(req, mid)
    if f["state"] != "ready":
        return JSONResponse({"ok": False, "state": f["state"]}, status_code=409)
    _read_log(req, uid, "f", mid)
    mime = f["mime"]
    headers = {"X-Content-Type-Options": "nosniff", "Cache-Control": MEDIA_CACHE,
               "Content-Security-Policy": "default-src 'none'; style-src 'unsafe-inline'; sandbox"}
    if mime not in media.SAFE_INLINE:
        headers["Content-Disposition"] = "attachment"  # SVG too: it can hold script
    # FileResponse answers Range requests (206), so a video can be played from any point
    return _media_file(req, f["path"], mime, headers)


@app.get("/api/media/{mid}/info")
def media_info(mid: str, req: Request):
    """Where a video stands (processing, ready, failed) and its length, for the player."""
    _, f = _media_for(req, mid)
    try:
        info = json.loads(f["info"] or "{}")
    except ValueError:
        info = {}
    return {"ok": True, "state": f["state"], "dur": info.get("dur")}


@app.get("/api/media/{mid}/poster")
def media_poster(mid: str, req: Request):
    _, f = _media_for(req, mid)
    p = video.poster_path(mid)
    if f["state"] != "ready" or not p.is_file():
        raise HTTPException(404, "not-found")
    return _media_file(req, p, "image/jpeg", {"Cache-Control": MEDIA_CACHE})


_uploading = set()


@app.post("/api/upload/video")
async def upload_video(req: Request):
    """The video is the body of the request, written to disk as it arrives. The answer comes before the
    conversion ends: the address of the video, which plays once its state is "ready"."""
    check_csrf(req)
    uid = require_user(req)
    if not video.available():
        return JSONResponse({"ok": False, "error": "no-ffmpeg"}, status_code=503)
    if uid in _uploading:
        return JSONResponse({"ok": False, "error": "busy"}, status_code=429)
    if video.pending(uid) >= video.PENDING_PER_USER or video.pending() >= video.PENDING_ALL:
        return JSONResponse({"ok": False, "error": "queue"}, status_code=429)
    name = urllib.parse.unquote(req.headers.get("x-file-name", ""))[:200]
    name = "".join(ch for ch in name if ch.isprintable() and ch not in '<>"`\\')
    video.INCOMING.mkdir(parents=True, exist_ok=True)
    tmp = video.INCOMING / f"up-{secrets.token_hex(8)}"
    _uploading.add(uid)
    try:
        with open(tmp, "wb") as fh:
            async for chunk in req.stream():
                await run_in_threadpool(fh.write, chunk)  # a slow disk does not stop other requests
        if tmp.stat().st_size == 0:
            raise video.VideoError("empty")
        mid = await run_in_threadpool(video.accept, tmp, uid, name)
    except video.VideoError as e:
        tmp.unlink(missing_ok=True)
        return JSONResponse({"ok": False, "error": str(e)}, status_code=415 if str(e) == "not-video" else 400)
    except BaseException:
        tmp.unlink(missing_ok=True)  # the body was cut (over the limit, or the connection closed)
        raise
    finally:
        _uploading.discard(uid)
    master = db.master_ro()
    with db.tx() as c:
        db.audit(c, store.users(master).get(uid, {}).get("display"), "ev.video", {"x": name or mid}, client_ip(req))
    return {"ok": True, "url": f"/api/media/{mid}", "state": "processing"}


@app.get("/api/admin/backup")
def backup_status(req: Request):
    uid = require_user(req)
    if not store.is_admin(db.master_ro(), uid):
        raise HTTPException(403, "denied")
    return {"ok": True, **backup.status()}


@app.post("/api/admin/backup")
def backup_now(req: Request):
    check_csrf(req)
    uid = require_user(req)
    master = db.master_ro()
    if not store.is_admin(master, uid):
        raise HTTPException(403, "denied")
    started = backup.start_now()
    with db.tx() as c:
        db.audit(c, store.users(master).get(uid, {}).get("display"), "ev.backupNow", {}, client_ip(req))
    return {"ok": True, "started": started}


@app.post("/api/admin/mail/test")
def mail_test(req: Request, body: dict = Body(...)):
    check_csrf(req)
    uid = require_user(req)
    master = db.master_ro()
    if not store.is_admin(master, uid):
        raise HTTPException(403, "denied")
    me = store.users(master)[uid]
    to = (body.get("to") or me.get("email") or "").strip()
    lang = mail.user_lang(master, me)
    org = mail.org_name(master, lang)
    with db.tx() as c:
        mid = mail.queue_mail(c, to, mail.t(lang, "srv.testMail.s", org=org),
                              mail.t(lang, "srv.testMail", org=org) + "\n\n" + time.strftime("%Y-%m-%d %H:%M:%S"))
        db.audit(c, me.get("display"), "ev.mailTest", {"x": to}, client_ip(req))
    if not mid:
        return JSONResponse({"ok": False, "error": "srv.noMail"}, status_code=400)
    ok, err = mail.send_now(mid)
    s = mail.smtp_settings()
    return {"ok": ok, "error": err, "why": mail.why(err) if not ok else "", "to": to, "server": f'{s["host"]}:{s["port"]}'}


_reads = {}  # (session, what) -> last time it was logged


def _read_log(req, uid, kind, ref):
    """Reading is logged too (privacy regulation 10: who opened what, and when), once an hour per thing."""
    key = (req.cookies.get(auth.COOKIE, "")[:16], kind, ref)
    now = time.time()
    if now - _reads.get(key, 0) < 3600:
        return
    if len(_reads) > 50000:
        _reads.clear()
    _reads[key] = now
    master = db.master_ro()
    with db.tx() as c:
        db.audit(c, store.users(master).get(uid, {}).get("display"), "ev.read", {kind: ref}, client_ip(req))
    if kind == "p":
        secure.opened(uid)  # very many posts in a few minutes: a security event


@app.post("/api/seen")
def seen(req: Request, body: dict = Body(...)):
    check_csrf(req)
    uid = require_user(req)
    pid = str(body.get("post", ""))[:64]
    master = db.master_ro()
    u = store.users(master).get(uid)
    if store.can_see(master, u, store.post_by_id(master, pid)):
        _read_log(req, uid, "p", pid)
    return {"ok": True}


_miss_rate = {}


@app.post("/api/miss")
def search_miss(req: Request, body: dict = Body(...)):
    """A search that found nothing. The server checks it and keeps it for the gaps screen."""
    check_csrf(req)
    uid = require_user(req)
    now = time.time()
    recent = [t for t in _miss_rate.get(uid, []) if now - t < 3600]
    if len(recent) >= 60:  # a person types many searches in an hour, not hundreds
        _miss_rate[uid] = recent
        return {"ok": True, "logged": 0}
    _miss_rate[uid] = recent + [now]
    q = body.get("q") if isinstance(body.get("q"), str) else ""
    if pubnet.is_public() or not store.record_miss(db.master_ro().copy(), uid, q):
        return {"ok": True, "logged": 0}
    with db.tx() as c:
        master = db.load_master()
        if not store.record_miss(master, uid, q):
            return {"ok": True, "logged": 0}
        db.save_master(c, master, ["misses"])
        db.set_meta(c, "version", db.version() + 1)
    return {"ok": True, "logged": 1}


@app.post("/api/onboard/quiz")
def onboard_quiz(req: Request, body: dict = Body(...)):
    """A quiz item is closed only here, after the server checks the answers."""
    with store.SAVE_LOCK:  # from reading the data to writing it (see store.SAVE_LOCK)
        return _onboard_quiz(req, body)


def _onboard_quiz(req: Request, body: dict):
    check_csrf(req)
    uid = require_user(req)
    item = str(body.get("item", ""))[:64]
    master = db.load_master()
    u = store.users(master).get(uid)
    ch = store.Change(master, uid, client_ip(req))
    if not quiz.has(item) or ch._path_item(uid, item) is None or uid not in (master.get("onboard") or {}):
        return JSONResponse({"ok": False, "error": "quiz:item"}, status_code=400)
    notes = master.setdefault("pnotes", {}).setdefault(uid, {})
    rec = dict(notes.get(item) or {})
    # after 3 wrong tries, 10 minutes before the next one: answers are learned from the guide, not guessed
    fails = int(rec.get("fails") or 0)
    if fails >= 3 and time.time() - float(rec.get("lastFail") or 0) < 600:
        wait = int(600 - (time.time() - float(rec.get("lastFail") or 0))) // 60 + 1
        return JSONResponse({"ok": False, "error": "quiz:wait", "m": wait}, status_code=429)
    wrong = quiz.check(item, body.get("picks"), uid)
    rec["tries"] = int(rec.get("tries") or 0) + 1
    if wrong:
        rec["fails"] = 1 if fails >= 3 else fails + 1
        rec["lastFail"] = int(time.time())
    else:
        rec.pop("fails", None)
        rec.pop("lastFail", None)
    n = len(quiz.bank()[item])
    if not wrong:
        rec["quiz"] = f"{n}/{n}"
        master.setdefault("onboard", {}).setdefault(uid, {})[item] = "done"
        learn.seed(master, uid, item)  # its questions come back in the daily review, the first one tomorrow
    notes[item] = rec
    with db.tx() as c:
        db.save_master(c, master, ["pnotes", "onboard", "learn"])
        db.audit(c, u.get("display"), "ev.quiz" if not wrong else "ev.quizFail", {"x": item, "n": rec["tries"]},
                 client_ip(req))
        db.set_meta(c, "version", db.version() + 1)
    m_ = db.master_ro()
    ver = db.ro_version()
    v = store.view(m_, uid)
    store.remember_view(auth.session_key(req.cookies.get(auth.COOKIE)), ver, v)
    return JSONResponse({"ok": not wrong, "wrong": wrong, "right": n - len(wrong), "n": n, "v": ver, "D": v})


def _quiz_editor(req, item):
    """The person may write questions for this item of the organization's path."""
    uid = require_user(req)
    master = db.load_master()
    key = next((k for k, v in (master.get("paths") or {}).items()
                if any(isinstance(x, dict) and x.get("id") == item for x in v or [])), None)
    if not (practice.can_build_key(master, uid, key) if key else store.can_build_path(master, uid)):
        raise HTTPException(403, "path:perm")
    it = next((x for x in practice.all_path_items(master) if x.get("id") == item), None)
    if it is None or it.get("kind") not in ("read", "tool"):
        raise HTTPException(404, "quiz:item")
    return uid, master


def _sys_admin(req):
    uid = require_user(req, allow_waiting=True)
    if not store.is_admin(db.master_ro(), uid):
        raise HTTPException(403, "admin")
    return uid


@app.get("/api/admin/license")
def license_info(req: Request):
    _sys_admin(req)
    return JSONResponse(licensing.public_info(True), headers={"Cache-Control": "no-store"})


@app.post("/api/admin/license/check")
def license_check(req: Request):
    check_csrf(req)
    _sys_admin(req)
    licensing.check()
    licensing.forget_cache()
    return JSONResponse(licensing.public_info(True))


@app.post("/api/admin/license/auto")
def license_auto(req: Request, body: dict = Body(...)):
    """Turns the automatic update and status check on or off (off by default)."""
    check_csrf(req)
    uid = _sys_admin(req)
    licensing.set_auto(bool(body.get("on")))
    with db.tx() as c:
        db.audit(c, store.users(db.master_ro()).get(uid, {}).get("display"), "ev.orgSet", {"x": "status check", "xk": "r27.auto"}, client_ip(req))
    return JSONResponse(licensing.public_info(True))


@app.post("/api/admin/license/key")
def license_key(req: Request, body: dict = Body(...)):
    check_csrf(req)
    uid = _sys_admin(req)
    key = str(body.get("key") or "").strip()[:200]
    licensing.set_license(key)
    with db.tx() as c:
        u = store.users(db.master_ro()).get(uid) or {}
        db.audit(c, u.get("display"), "ev.change", {"k": "license"}, client_ip(req))
    licensing.check()
    licensing.forget_cache()
    return JSONResponse(licensing.public_info(True))


@app.get("/api/notes")
def get_notes(req: Request, after: int = 0):
    """New notifications since `after`, as text in the reader's language, and the unread count."""
    uid = require_user(req)
    master = db.master_ro()
    if uid not in store.users(master):
        raise HTTPException(401, "signin")
    return JSONResponse(notify.feed(uid, master, max(0, after)), headers={"Cache-Control": "no-store"})


@app.post("/api/admin/removal-mail")
def removal_mail(req: Request, body: dict = Body(...)):
    """An email to a person who is being removed.
    Sent before the removal is saved, while the address is still known.
    {id, text}: the text is the admin's, from a template he can change."""
    check_csrf(req)
    uid = require_user(req)
    master = db.master_ro()
    target = store.users(master).get(str(body.get("id") or ""))
    if not target or target.get("id") == uid or not store.manages(master, uid, target):
        raise HTTPException(403, "perm")
    text = body.get("text") if isinstance(body.get("text"), str) else ""
    text = "\n".join(" ".join(x.split()) for x in text.strip().splitlines())[:2000].strip()
    if len(text) < 3 or not target.get("email"):
        return JSONResponse({"ok": False, "error": "srv.saveFail"}, status_code=400)
    with db.tx() as c:
        kind = "blocked" if body.get("kind") == "blocked" else "removed"
        sub, plain, html_ = mail.compose(master, target, kind, brand()["name"], quote=text)
        mid = mail.queue_mail(c, target["email"], sub, plain, html_)
        db.audit(c, (store.users(master).get(uid) or {}).get("display"), "ev.removalMail", {"x": target.get("display", "")}, client_ip(req))
    mail.kick(mid)
    return {"ok": True}


_contact_rate: dict = {}


@app.post("/api/contact/admins")
def contact_admins(req: Request, body: dict = Body(...)):
    """A message to the system admins.
    It goes where notifications already go: the bell, and the device's notification when the site is in the background.
    {text}, at most 1,000 characters; at most 3 an hour per person."""
    check_csrf(req)
    uid = require_user(req)
    text = body.get("text") if isinstance(body.get("text"), str) else ""
    text = " ".join(text.split())[:1000]
    if len(text) < 3:
        return JSONResponse({"ok": False, "error": "ct.short"}, status_code=400)
    now = time.time()
    recent = [t for t in _contact_rate.get(uid, []) if now - t < 3600]
    if len(recent) >= 3:
        _contact_rate[uid] = recent
        return JSONResponse({"ok": False, "error": "ct.rate"}, status_code=429)
    with db.tx() as c:
        master = db.load_master()
        us = store.users(master)
        me = us.get(uid) or {}
        admins = {a.get("user") for a in master.get("assign", []) if a.get("role") == "sys_admin"}
        admins = [a for a in admins if a != uid and a in us and not us[a].get("blocked") and not us[a].get("del")]
        if not admins:
            return JSONResponse({"ok": False, "error": "ct.noAdmin"}, status_code=400)
        who = me.get("display", "")
        if pubnet.is_public():
            from . import pubnames
            who = pubnames.note_name(me)
        notify.store_events(c, master, [(a, "contact", {"n": who, "x": text[:300], "from": uid}) for a in admins], brand()["name"])
        db.audit(c, me.get("display"), "ev.contact", {"n": len(admins)}, client_ip(req))
        db.set_meta(c, "version", db.version() + 1)
    _contact_rate[uid] = recent + [now]
    return {"ok": True, "n": len(admins)}


@app.post("/api/notes/read")
def notes_read(req: Request, body: dict = Body(...)):
    """Mark notifications as read: {"ids": ["sn12", ...]} or {"all": true}. Goes through the normal save."""
    check_csrf(req)
    uid = require_user(req)
    master = db.master_ro()
    if uid not in store.users(master):
        raise HTTPException(401, "signin")
    base = store.view(master, uid)
    have = set(((base.get("nread") or {}).get(uid)) or [])
    mine = [n["id"] for n in (base.get("notes") or [])]
    want = mine if body.get("all") else [i for i in (body.get("ids") or [])[:200] if i in mine]
    if not set(want) - have:
        return JSONResponse({"ok": True, "unread": len([i for i in mine if i not in have])})
    new = dict(base)
    new["nread"] = dict(base.get("nread") or {})
    new["nread"][uid] = sorted(have | set(want))
    ok, errors = store.apply_save(uid, base, new, client_ip(req), brand()["name"], sent={"nread"})
    if not ok:
        return JSONResponse({"ok": False, "errors": errors}, status_code=400)
    return JSONResponse({"ok": True, "unread": len([i for i in mine if i not in have | set(want)])})


@app.get("/api/admin/quiz/{item}")
def quiz_get(req: Request, item: str):
    """The questions of one item with the right answer first: only for whoever builds the path."""
    _quiz_editor(req, item[:64])
    return JSONResponse({"ok": True, "qs": quiz.bank().get(item, [])}, headers={"Cache-Control": "no-store"})


@app.post("/api/admin/quiz/{item}")
def quiz_set(req: Request, item: str, body: dict = Body(...)):
    check_csrf(req)
    item = item[:64]
    uid, master = _quiz_editor(req, item)
    qs = quiz.clean(body.get("qs"))
    if qs is None:
        return JSONResponse({"ok": False, "error": "quiz:shape"}, status_code=400)
    u = store.users(master).get(uid) or {}
    with db.tx() as c:
        quiz.set_custom(c, item, qs)
        db.audit(c, u.get("display"), "ev.change", {"k": "path", "op": "quiz", "id": item}, client_ip(req))
        db.set_meta(c, "version", db.version() + 1)
    return JSONResponse({"ok": True, "n": len(qs)})


PDFJS_DIR = (config.ROOT / "web" / "pdfjs").resolve()
PDFJS_TYPES = {".mjs": "text/javascript", ".js": "text/javascript", ".wasm": "application/wasm", ".bcmap": "application/octet-stream",
               ".pfb": "application/octet-stream", ".ttf": "font/ttf", ".icc": "application/octet-stream"}


@app.get("/pdfjs/{path:path}")
def pdfjs(path: str):
    """PDF.js (Mozilla, Apache-2.0) for the PDF viewer inside the page, served from here like the fonts."""
    p = (PDFJS_DIR / path).resolve()
    if PDFJS_DIR not in p.parents or not p.is_file() or p.suffix not in PDFJS_TYPES:
        raise HTTPException(404, "not-found")
    return FileResponse(p, media_type=PDFJS_TYPES[p.suffix], headers={"Cache-Control": "public, max-age=604800",
                                                                       "X-Content-Type-Options": "nosniff"})


LOCKUPS = {f"{k}-{m}.svg" for k in ("lockup", "name", "stacked", "about", "lockup-rtl", "name-rtl", "stacked-name") for m in ("light", "dark")} \
    | {"mark-onlight.svg", "mark-ondark.svg", "icon.svg", "appicon.svg", "icon-light.svg",
       "icon-192.png", "icon-512.png", "maskable-512.png", "apple-touch-icon.png"} | {"armonico-icon.svg", "armonico-icon-dark.svg"}  # the Armonico project on the About page


@app.get("/brand/{name}")
def brand_picture(name: str):
    """The Kohai logo kit: the name and slogan as pictures with the text in outlines, the
    mark, and the icons for phones. A closed list."""
    if name not in LOCKUPS or not (config.BRAND_DIR / name).is_file():
        raise HTTPException(404, "not-found")
    mime = "image/png" if name.endswith(".png") else "image/svg+xml"
    return FileResponse(config.BRAND_DIR / name, media_type=mime,
                        headers={"Cache-Control": "public, max-age=86400", "X-Content-Type-Options": "nosniff",
                                 "Content-Security-Policy": "default-src 'none'; style-src 'unsafe-inline'"})


@app.get("/favicon.ico")
def favicon():
    return FileResponse(config.BRAND_DIR / "favicon.ico", media_type="image/x-icon",
                        headers={"Cache-Control": "public, max-age=86400"})


@app.get("/manifest.webmanifest")
def web_manifest():
    """So the site can be added to a phone's home screen with the Kohai icon, as its own window."""
    name = brand()["name"]
    m = {"name": name, "short_name": name, "start_url": "/", "scope": "/", "display": "standalone",
         "background_color": "#0a0e14", "theme_color": "#0B4CB0",
         "icons": [{"src": "/brand/icon-192.png", "sizes": "192x192", "type": "image/png"},
                   {"src": "/brand/icon-512.png", "sizes": "512x512", "type": "image/png"},
                   {"src": "/brand/maskable-512.png", "sizes": "512x512", "type": "image/png", "purpose": "maskable"}]}
    return JSONResponse(m, media_type="application/manifest+json", headers={"Cache-Control": "public, max-age=3600"})


@app.get("/fonts/{name}")
def font(name: str):
    """The fonts and icons come from this server, not from Google: networks that block outside
    sites still get icons, and nobody's address goes to a third party."""
    p = (config.ROOT / "web" / "fonts" / name).resolve()
    if p.parent != (config.ROOT / "web" / "fonts").resolve() or not p.is_file():
        raise HTTPException(404, "not-found")
    mime = "text/css" if name.endswith(".css") else "text/plain; charset=utf-8" if name.endswith(".txt") else "font/woff2"
    return FileResponse(p, media_type=mime, headers={"Cache-Control": "public, max-age=31536000, immutable",
                                                     "X-Content-Type-Options": "nosniff"})


@app.post("/api/me/password")
async def change_password(req: Request, body: dict = Body(...)):
    async with _login_slots:
        return await run_in_threadpool(_change_password, req, body)


def _change_password(req: Request, body: dict):
    """Changing your own password, with the current one. Ends your other sessions and tells you by email."""
    check_csrf(req)
    uid = require_user(req)
    master = db.master_ro()
    u = store.users(master).get(uid)
    if not u:  # the account was removed while this session was still open
        raise HTTPException(401, "signin")
    ip = client_ip(req)
    user, err = auth.login(master, u.get("username", ""), str(body.get("current", ""))[:200], ip)
    if err:
        key = err.get("key") if err.get("key") == "login.locked" else "srv.pwCurrent"
        return JSONResponse({"ok": False, "error": {"key": key, "vars": err.get("vars", {})}}, status_code=400)
    new = str(body.get("new", ""))
    if new == str(body.get("current", "")):
        return JSONResponse({"ok": False, "error": {"key": "pw.same", "vars": {}}}, status_code=400)
    why = auth.password_problem(new, int(master.get("org", {}).get("pwMin") or 10), u)
    if why:  # the reason in words, not "it does not fit"
        return JSONResponse({"ok": False, "error": {"key": "pw.why." + why, "vars": {"n": max(8, int(master.get("org", {}).get("pwMin") or 10))}}},
                            status_code=400)
    keep = auth.session_key(req.cookies.get(auth.COOKIE))
    with db.tx() as c:
        c.execute("UPDATE credentials SET pw_hash=?, fails=0, lock_until=0, temp_set=0 WHERE user_id=?",
                  (auth.hash_password(new), uid))
        c.execute("DELETE FROM sessions WHERE user_id=? AND token_hash<>?", (uid, keep))
        mfa.forget_devices(c, uid)
        db.audit(c, u.get("display"), "ev.pw", {}, ip)
        sub, text, html = mail.compose(master, u, "pwChanged", brand()["name"])
        mid = mail.queue_mail(c, u.get("email"), sub, text, html)
    mail.kick(mid)
    return {"ok": True}


@app.get("/api/timing")
def timing(req: Request):
    uid = require_user(req)
    if TIMING is None or not store.is_admin(db.master_ro(), uid):
        raise HTTPException(404, "not-found")
    out = {}
    for k, t in TIMING:
        out.setdefault(k, []).append(t)
    TIMING.clear()
    res = {}
    for k, xs in out.items():
        xs.sort()
        res[k] = {"n": len(xs), "median_ms": round(xs[len(xs) // 2] * 1000), "p95_ms": round(xs[int(len(xs) * .95)] * 1000)}
    return res


# ---------------------------------------------------------------- emails page: the real email, and test sends

def _sample_vars(master, me, kind, lang):
    he = lang == "he"
    post = "חיבור מדפסת רשת לפי כתובת IP" if he else "Connect a network printer by IP address"
    task = "התקנת מדפסת אצל לקוח" if he else "Install a printer at a customer site"
    other = "דנה לוי" if he else "Dana Levi"
    q = "אצלי זה עבד אחרי שהחלפתי את הכבל." if he else "It worked for me after I changed the cable."
    items = [("טלפון IP לא עולה" if he else "IP phone does not boot", ""), ("VPN מהבית" if he else "VPN from home", "")]
    nts = [(mail.t(lang, "nts.comment", n=other, x=post), ""), (mail.t(lang, "nts.taskOk", m=other, x=task), "")]
    v = {"welcome": {"user": me.get("username", "dana"), "pw": "Xy7-kM2q-Rt9w"}, "reset": {"pw": "Pq4-Lm8z-Vb2n"},
         "pwChanged": {}, "mfa": {"code": "482913", "m": 10}, "onbStart": {"m": other, "n": 8},
         "taskWait": {"n": other, "x": task, "quote": q}, "taskOk": {"m": other, "x": task},
         "taskBack": {"m": other, "x": task, "quote": q}, "comment": {"n": other, "x": post, "quote": q, "path": "?page=post&id=g1"},
         "answer": {"n": other, "x": post, "quote": q}, "accepted": {"n": other, "x": post},
         "digest": {"n": len(nts), "items": nts}, "digestDay": {"n": len(nts), "items": nts}, "gaps": {"n": len(items), "items": items},
         "invite": {"by": other, "unit": "צוות שטח" if he else "Field team"}, "offboard": {},
         "drillSet": {"n": other, "x": "פקודות רשת בסיסיות" if he else "Basic network commands", "path": "?page=learn"}}
    return v.get(kind)


def _admin_me(req):
    uid = require_user(req)
    master = db.master_ro()
    if not store.is_admin(master, uid):
        raise HTTPException(403, "denied")
    return master, store.users(master)[uid]


@app.get("/api/admin/mail/preview")
def mail_preview(req: Request, kind: str = "welcome", lang: str = "en"):
    master, me = _admin_me(req)
    lang = lang if lang in ("he", "en") else "en"
    v = _sample_vars(master, me, kind, lang)
    if v is None:
        raise HTTPException(404, "not-found")
    sub, text, html = mail.compose(master, dict(me, lang=lang), kind, brand()["name"], **v)
    # the preview frame is sandboxed and sends no cookie, so a link to /api/media showed a broken picture:
    # the logo goes in as data, like the real email carries it inside
    lg = mail.org_logo(master)
    html = html.replace("cid:" + mail.LOGO_CID, f"data:{lg[1]};base64,{base64.b64encode(lg[0]).decode()}" if lg else "")
    for cid, data in mail.marks():
        html = html.replace("cid:" + cid, "data:image/png;base64," + base64.b64encode(data).decode())
    return JSONResponse({"sub": sub, "html": html, "text": text, "on": mail.allowed(master, kind)}, headers={"Cache-Control": "no-store"})


@app.post("/api/admin/mail/sample")
def mail_sample(req: Request, body: dict = Body(...)):
    """Test sends to the admin's own address: one email, or every kind. They go through the real queue."""
    check_csrf(req)
    master, me = _admin_me(req)
    to = (me.get("email") or "").strip()
    if "@" not in to:
        return JSONResponse({"ok": False, "error": "r9.noMail"}, status_code=400)
    lang = mail.user_lang(master, me)
    kinds = list(mail.KIND_GROUP) if body.get("all") else [str(body.get("kind") or "")]
    ids = []
    with db.tx() as c:
        for k in kinds:
            v = _sample_vars(master, me, k, lang)
            if v is None:
                continue
            sub, text, html = mail.compose(master, me, k, brand()["name"], **v)
            ids.append(mail.queue_mail(c, to, sub, text, html))
        db.audit(c, me.get("display"), "ev.mailTest", {"x": to}, client_ip(req))
    ok, err = True, None
    for mid in ids:
        r, e = mail.send_now(mid)
        ok, err = ok and r, err or e
    return {"ok": ok, "error": err, "why": mail.why(err) if not ok else "", "to": to, "n": len(ids)}


# ---------------------------------------------------------------- the public network as a server of its own
# A public server: people register by themselves, confirm the email before the first post, and may link their
# account to an organization account. An organization server: it keeps the public server's address, and per person
# only a link token and the public name. The two servers never call each other: the browser carries the link.

RATE_JOIN = Bucket(1 / 600, 5)  # registrations from one address: 5 at once, then one every 10 minutes


def _bad(key, field="", status=400):
    return JSONResponse({"ok": False, "error": key, "field": field}, status_code=status)


def _need_public():
    if not pubnet.is_public():
        raise HTTPException(404, "pub:org")


def _need_org():
    if pubnet.is_public():
        raise HTTPException(404, "pub:public")


_yt_titles = {}


@app.get("/api/yt/title")
def yt_title(req: Request, id: str = ""):
    """The title of a YouTube video, so a post shows its name and not its id or "Video 1"
    YouTube's public oEmbed address, no key; a server with no way out answers ok:false and the id stays."""
    import re
    require_user(req)
    if not re.fullmatch(r"[A-Za-z0-9_-]{11}", id or ""):
        return JSONResponse({"ok": False}, status_code=400)
    if not orgset.get("ytOn"):
        return {"ok": False}  # YouTube is off in the settings: the server does not reach out to it either
    if id in _yt_titles:
        return {"ok": True, "title": _yt_titles[id]}
    import json as _json
    import urllib.parse
    import urllib.request
    u = "https://www.youtube.com/oembed?format=json&url=" + urllib.parse.quote("https://www.youtube.com/watch?v=" + id, safe="")
    try:
        with urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": "Kohai"}), timeout=6) as r:
            t = str((_json.loads(r.read(65536).decode("utf-8", "replace")) or {}).get("title") or "").strip()
    except Exception:
        return {"ok": False}
    t = re.sub(r"[\x00-\x1f<>]", "", t)[:150]
    if not t:
        return {"ok": False}
    if len(_yt_titles) > 2000:
        _yt_titles.clear()
    _yt_titles[id] = t
    return {"ok": True, "title": t}


@app.get("/api/me")
def who_am_i(req: Request):
    """For the app: who is signed in, and what kind of server this is. 401 without a session."""
    uid = require_user(req, allow_waiting=True)
    u = store.users(db.master_ro()).get(uid) or {}
    return {"ok": True, "me": uid, "kind": pubnet.kind(), "brand": brand()["name"], "mustChange": bool(u.get("mustChange")),
            "totp": mfa.totp_on(uid)}


# ---- the authenticator app. Turning it on or off needs the signed-in person and a code from the
# app; the secret is shown once, as a QR code and as text, and kept encrypted like the mail password.

@app.post("/api/me/totp/begin")
def totp_begin(req: Request):
    check_csrf(req)
    uid = require_user(req)
    u = store.users(db.master_ro()).get(uid) or {}
    secret, uri = mfa.totp_begin({**u, "id": uid})
    return {"ok": True, "secret": secret, "uri": uri}


@app.post("/api/me/totp/confirm")
def totp_confirm(req: Request, body: dict = Body(...)):
    check_csrf(req)
    uid = require_user(req)
    if not mfa.totp_confirm(uid, str(body.get("code", ""))[:12]):
        return JSONResponse({"ok": False, "error": {"key": "srv.mfaBad", "vars": {}}}, status_code=400)
    u = store.users(db.master_ro()).get(uid) or {}
    with db.tx() as c:
        mfa.forget_devices(c, uid)  # "do not ask on this device" was for the email code
        db.audit(c, u.get("display"), "ev.totpOn", {}, client_ip(req), uid=uid)
    return {"ok": True}


@app.post("/api/me/totp/off")
def totp_turn_off(req: Request, body: dict = Body(...)):
    check_csrf(req)
    uid = require_user(req)
    # the same per-person count as signing in: a stolen session must not guess the code to turn the second step off
    if mfa.app_locked(uid):
        return JSONResponse({"ok": False, "error": {"key": "login.locked", "vars": {"m": mfa.APP_FAIL_WINDOW // 60}}},
                            status_code=429)
    if not mfa.totp_check(uid, str(body.get("code", ""))[:12]):
        with db.tx() as c:
            mfa.app_failed(c, uid)
        return JSONResponse({"ok": False, "error": {"key": "srv.mfaBad", "vars": {}}}, status_code=400)
    u = store.users(db.master_ro()).get(uid) or {}
    with db.tx() as c:
        mfa.totp_off(c, uid)
        db.audit(c, u.get("display"), "ev.totpOff", {}, client_ip(req), uid=uid)
    return {"ok": True}


def _signup_open():
    """A public network takes sign-ups only once it can send the confirmation code: with no mail server set, nobody could
    finish signing up."""
    if pubnet.kind() != "public":
        return False
    o = db.master_ro().get("org") or {}
    # the server set in Settings, Graph, or the test inbox next to the system (Mailpit with --demo)
    mail_ok = bool((o.get("smtpHost") or "").strip()) or o.get("smtpSec") == "graph" or bool(config.SMTP_DEFAULT_HOST)
    # and the privacy policy with the terms of use published, the operator having confirmed what running a public
    # network means
    return mail_ok and _signup_policy()


def _signup_policy():
    return privpage.public_ready((db.master_ro().get("org") or {}))


@app.get("/api/kind")
def server_kind():
    """For the app, before sign-in: is this a Kohai server, and which kind."""
    fp = _cert_fp()
    # the organization's name, as the sign-in page shows it ("Signing in to"), so the app shows it beside the address
    name = (db.master_ro().get("org") or {}).get("name")
    org = {k: str(name.get(k) or "")[:160] for k in ("he", "en")} if isinstance(name, dict) else {}
    return {"ok": True, "kind": pubnet.kind(), "brand": brand()["name"], "org": org, "signup": _signup_open(),
            **({"signupPolicy": _signup_policy()} if pubnet.kind() == "public" else {}),  # why sign-up is closed, said in the app as on the site
            **({"fp": fp} if fp else {})}


@app.get("/api/privacy")
def privacy_notice(req: Request):
    """The privacy notice for the app, before sign-in too (section 11): who controls the data and whom to ask.
    The same fields the site's notice reads from __SRV.privacy, and the organization's name. The app draws it itself
."""
    o_ = db.master_ro().get("org") or {}
    name = o_.get("name") if isinstance(o_.get("name"), dict) else {}
    out = {"ok": True, "org": {k: str(name.get(k) or "")[:160] for k in ("he", "en")},
           **{k: str(o_.get(k) or "")[:300] for k in ("privacyOwner", "privacyRole", "privacyName", "privacyContact",
                                                       "privacyPhone", "privacyUrl", "privacyDuty")}}
    if not out["privacyUrl"] and privpage.clean(o_.get("privacyPolicy"))["on"]:
        # the address the app came through (an install with --http gives http, which the app does not open)
        scheme = (req.headers.get("x-forwarded-proto") or req.url.scheme or "https").split(",")[0].strip()
        base = config.url_fix((o_.get("qrBase") or "").strip().split("#")[0].rstrip("/")) or f"{scheme}://{req.headers.get('host', '')}"
        out["privacyUrl"] = base + "/privacy-policy"  # the app opens only an https address
    return out


def _cert_fp():
    """SHA-256 of the certificate made here, as the app shows it (AA:BB:...), so a setup link can carry it."""
    der = _local_cert()
    if der is None:
        return ""
    import hashlib
    return ":".join(f"{b:02X}" for b in hashlib.sha256(der).digest())


def _local_cert():
    """The DER bytes of the certificate install.sh made here, or None (no HTTPS, or the organization's own)."""
    tls = config.DATA_DIR / "tls"
    if not (tls / ".local").is_file() or not (tls / "cert.pem").is_file():
        return None
    try:
        return ssl.PEM_cert_to_DER_cert((tls / "cert.pem").read_text())
    except (OSError, ValueError):
        return None


@app.get("/kohai.crt")
def local_certificate():
    """The server's own certificate, to install on a phone as a CA certificate (Settings, Security, Encryption and
    credentials). Public by nature: every browser that connects gets it anyway. Only a certificate made here: an
    organization's certificate from its own authority is installed from that authority."""
    der = None
    ca = config.DATA_DIR / "tls" / "ca.pem"
    if (config.DATA_DIR / "tls" / ".local").is_file() and ca.is_file():
        # the local root that signed the server certificate (install.sh). Chrome and Android
        # trust a server only through an installed root, not when the server certificate is the root itself.
        try:
            der = ssl.PEM_cert_to_DER_cert(ca.read_text())
        except (OSError, ValueError):
            der = None
    if der is None:
        der = _local_cert()
    if der is None:
        raise HTTPException(404, "not-found")
    return Response(der, media_type="application/x-x509-ca-cert",
                    headers={"Content-Disposition": 'attachment; filename="kohai-root.crt"',
                             "Cache-Control": "no-store", "X-Content-Type-Options": "nosniff"})


@app.post("/api/pub/register")
async def pub_register(req: Request, body: dict = Body(...)):
    async with _login_slots:
        return await run_in_threadpool(_pub_register, req, body)


def _pub_register(req: Request, body: dict):
    _need_public()
    check_csrf(req)
    ip = client_ip(req)
    if not RATE_JOIN.take(ip):
        return _bad("pub.slow", "", 429)
    if not _signup_open():
        return _bad("pn.regOff", "", 403)
    name = str(body.get("name") or "").strip()
    email = str(body.get("email") or "").strip()
    pw = str(body.get("password") or "")
    company, role = str(body.get("company") or "").strip()[:80], str(body.get("role") or "").strip()[:80]
    if not 2 <= len(name) <= 60 or name[:1] in "@~":
        return _bad("acc.needName", "rgN")
    if "@" not in email or not store.validate.EMAIL.match(email) or "." not in email.split("@")[-1] or len(email) > 254:
        return _bad("acc.badMail", "rgM")
    if body.get("terms") is not True:
        return _bad("pn.needTerms", "rgT")  # the privacy notice and the terms of use, read and accepted
    low = email.lower()
    master = db.master_ro()
    field = str(body.get("field") or "")
    if field and field not in pubnet.field_ids(master):
        field = ""
    existing = None
    for x in master.get("users", []):
        if (x.get("email") or "").lower() == low or x.get("username", "").lower() == low:
            existing = x
        elif (x.get("display") or "").strip() == name:
            return _bad("acc.nameUsed", "rgN")
    why = pubnet.password_ok(master, pw, {"username": low.split("@")[0], "email": low})
    if why:
        return _bad("pw.why." + why, "rgP")
    lang = body.get("lang") if body.get("lang") in ("he", "en") else "device"
    data = {"name": name, "email": email, "pw": auth.hash_password(pw), "company": company, "role": role,
            "field": field, "lang": lang, "terms": int(time.time())}
    # the same answer for every address: the code, or for an address that has an account, a mail that says so
    token = pubnet.pending_start(master, data, existing, brand()["name"])
    return {"ok": True, "pending": token}


@app.post("/api/pub/register/code")
async def pub_register_code(req: Request, body: dict = Body(...)):
    async with _login_slots:
        return await run_in_threadpool(_pub_register_code, req, body)


def _pub_register_code(req: Request, body: dict):
    """The code of a sign-up that waits: the account is made now, and the person is inside."""
    _need_public()
    check_csrf(req)
    ip = client_ip(req)
    data, err = pubnet.pending_check(body.get("pending"), str(body.get("code") or "")[:12])
    if err:
        return _bad(err, "vfC")
    low = data["email"].lower()
    with db.tx() as c:
        master = db.load_master()
        for x in master.get("users", []):
            if (x.get("email") or "").lower() == low or x.get("username", "").lower() == low:
                return _bad("pub.codeOld", "vfC")
            if (x.get("display") or "").strip() == data["name"]:
                return _bad("acc.nameUsed", "vfC")
        un = "".join(ch for ch in low.split("@")[0] if ch.isalnum() or ch in "._-")[:30] or "user"
        base, i = un, 1
        while any(x.get("username") == un for x in master.get("users", [])):
            i += 1
            un = f"{base}{i}"
        u = {"id": "p" + secrets.token_hex(6), "username": un, "display": data["name"], "email": data["email"], "phone": "",
             "units": [], "region": "", "mustChange": False, "blocked": False, "lang": data.get("lang") or "device", "theme": "",
             "mode": "", "toured": 0, "company": data.get("company", ""), "role": data.get("role", ""), "field": data.get("field", ""),
             "verified": True, "terms": data.get("terms")}
        master.setdefault("users", []).append(u)
        master.setdefault("assign", []).append({"user": u["id"], "role": "member", "scope": "org"})  # reads and writes
        c.execute("INSERT INTO credentials(user_id,pw_hash,temp_set) VALUES(?,?,0)", (u["id"], data["pw"]))
        db.save_master(c, master, ["users", "assign"])
        db.audit(c, u["display"], "ev.join", {"x": u["display"]}, ip)
        db.audit(c, u["display"], "ev.verified", {}, ip)
        db.set_meta(c, "version", db.version() + 1)
    return _signed_in(req, u)


@app.post("/api/pub/register/again")
def pub_register_again(req: Request, body: dict = Body(...)):
    _need_public()
    check_csrf(req)
    if not RATE_JOIN.take(client_ip(req)):
        return _bad("pub.slow", "", 429)
    err = pubnet.pending_resend(db.master_ro(), body.get("pending"), brand()["name"])
    return _bad(err, "", 429 if err == "pub.codeWait" else 400) if err else {"ok": True}


@app.post("/api/pub/link")
def pub_link(req: Request, body: dict = Body(...)):
    """The public side: the person confirmed linking to an organization account. The token goes back with the
    browser. This server keeps only that a link exists: not the organization's address and not the name used there
    (the address stays in the person's browser)."""
    _need_public()
    check_csrf(req)
    uid = require_user(req)
    org = pubnet.origin(body.get("org"))
    if not org:
        return _bad("pub.badOrg")
    tok = pubnet.new_token()
    with db.tx() as c:
        master = db.load_master()
        me = None
        for u in master.get("users", []):
            if u["id"] == uid:
                me = u
                u["orglink"] = {"at": int(time.time())}
        db.save_master(c, master, ["users"])
        db.audit(c, (me or {}).get("display"), "ev.pubLink", {"x": (me or {}).get("display") or ""}, client_ip(req))
        db.set_meta(c, "version", db.version() + 1)
    return {"ok": True, "token": tok, "name": (me or {}).get("display") or "", "org": org}


@app.post("/api/pub/unlink")
def pub_unlink(req: Request):
    _need_public()
    check_csrf(req)
    uid = require_user(req)
    with db.tx() as c:
        master = db.load_master()
        for u in master.get("users", []):
            if u["id"] == uid and u.pop("orglink", None):
                db.audit(c, u.get("display"), "ev.pubUnlink", {"x": u.get("display")}, client_ip(req))
        db.save_master(c, master, ["users"])
        db.set_meta(c, "version", db.version() + 1)
    return _fresh(req, uid)


@app.post("/api/account/link/start")
def account_link_start(req: Request):
    """The organization side: a one-time value for the trip to the public site and back."""
    _need_org()
    check_csrf(req)
    uid = require_user(req)
    master = db.master_ro()
    me = store.users(master).get(uid) or {}
    url = (master.get("org") or {}).get("pubUrl") or ""
    if not me.get("units"):
        return _bad("acc.onlyOrg")
    if not url:
        return _bad("acc.pubOff")
    return {"ok": True, "state": pubnet.start_state(uid), "url": url}


@app.post("/api/account/link")
def account_link(req: Request, body: dict = Body(...)):
    """The browser is back from the public site with a link token. The organization keeps the token (hashed)
    and the public name, nothing else."""
    _need_org()
    check_csrf(req)
    uid = require_user(req)
    tok = str(body.get("token") or "")
    name = str(body.get("name") or "").strip()[:60]
    if not pubnet.take_state(uid, str(body.get("state") or "")[:64]):
        return _bad("acc.linkOld")
    if not (20 <= len(tok) <= 64) or not all(ch.isalnum() or ch in "-_" for ch in tok) or not name:
        return _bad("acc.linkOld")
    with db.tx() as c:
        master = db.load_master()
        me = None
        for u in master.get("users", []):
            if u["id"] == uid:
                me = u
                u["pub"] = {"name": name, "at": int(time.time())}
        db.set_meta(c, "ptok:" + uid, pubnet.token_hash(tok))
        db.save_master(c, master, ["users"])
        db.audit(c, (me or {}).get("display"), "ev.pubLink", {"x": name}, client_ip(req))
        db.set_meta(c, "version", db.version() + 1)
    return _fresh(req, uid)


@app.post("/api/account/unlink")
def account_unlink(req: Request):
    _need_org()
    check_csrf(req)
    uid = require_user(req)
    with db.tx() as c:
        master = db.load_master()
        for u in master.get("users", []):
            if u["id"] == uid and u.pop("pub", None):
                db.audit(c, u.get("display"), "ev.pubUnlink", {"x": u.get("display")}, client_ip(req))
        c.execute("DELETE FROM meta WHERE key=?", ("ptok:" + uid,))
        db.save_master(c, master, ["users"])
        db.set_meta(c, "version", db.version() + 1)
    return _fresh(req, uid)


@app.post("/api/account/switch")
def account_switch(req: Request):
    """Accounts of both kinds in one server: gone. The public network is another site."""
    return JSONResponse({"ok": False, "error": "acc.moved"}, status_code=410)

# ---------------------------------------------------------------- Practice sets and open tabs

def _fresh(req, uid, extra=None):
    """The new version of the data for this page, as a save returns it."""
    m_ = db.master_ro()
    ver = db.ro_version()
    v = store.view(m_, uid)
    store.remember_view(auth.session_key(req.cookies.get(auth.COOKIE)), ver, v)
    out = {"ok": True, "v": ver, "D": v}
    out.update(extra or {})
    return JSONResponse(out)


def _org_member(req):
    uid = require_user(req)
    master = db.load_master()
    u = store.users(master).get(uid)
    if not u or not u.get("units"):
        raise HTTPException(403, "drill:org")
    return uid, master, u


@app.get("/api/drill/{did}/edit")
def drill_edit(req: Request, did: str):
    """A practice set with its right answers, for whoever builds sets."""
    uid, master, u = _org_member(req)
    if not practice.can_build(master, uid):
        raise HTTPException(403, "drill:perm")
    d = next((x for x in master.get("drills") or [] if x.get("id") == did[:64]), None)
    if not d:
        raise HTTPException(404, "drill:gone")
    key = practice.keys().get(d["id"]) or {}
    wrong = practice.wrong_for(d["id"])
    items = []
    for it in d["items"]:
        x = dict(it)
        if it["t"] == "text" and wrong.get(it["id"]):
            acc = key.get(it["id"]) or []
            acc = acc if isinstance(acc, list) else []
            x["wrong"] = sorted(([w, n] for w, n in wrong[it["id"]].items() if not practice.text_ok(w, acc)),
                                key=lambda r: -r[1])[:10]
        if it["id"] in key:
            k = key[it["id"]]
            if it["t"] == "order":  # back to the order the builder wrote
                x["opts"] = [it["opts"][k[i]] for i in range(len(k))] if sorted(k) == list(range(len(k))) else it["opts"]
            elif isinstance(k, dict):  # a written answer by key points or checked by a person
                if k.get("m") == "points":
                    x["points"], x["need"] = k.get("p") or [], k.get("n") or 1
                else:
                    x["key"] = k.get("s") or []
            else:
                x["key"] = k
        items.append(x)
    return JSONResponse({"ok": True, "drill": dict(d, items=items)}, headers={"Cache-Control": "no-store"})


def _drill_diff(old, old_keys, new, new_keys):
    """What a save changed in a practice set, in counts: new (1 when created), na questions added, nd removed, ne
    edited, nk answers changed."""
    if not old:
        return {"new": 1, "na": len(new.get("items") or [])}
    def by_id(items, ks):
        out = {}
        for i, it in enumerate(items or []):
            if isinstance(it, dict):
                iid = str(it.get("id", i))
                key = (ks or {}).get(iid)  # the answer keys are kept by item id
                if it.get("t") == "order" and isinstance(key, list) and isinstance(it.get("opts"), list):
                    # the steps are kept shuffled, a new shuffle on every save: compare the right order itself
                    try:
                        key = [it["opts"][j] for j in key]
                    except (IndexError, TypeError):
                        pass
                    it = dict(it, opts=sorted(map(str, it["opts"])))
                out[iid] = (it, key)
        return out
    a, b = by_id(old.get("items"), old_keys), by_id(new.get("items"), new_keys)
    out = {"na": len([i for i in b if i not in a]), "nd": len([i for i in a if i not in b]),
           "ne": len([i for i in b if i in a and a[i][0] != b[i][0]]),
           "nk": len([i for i in b if i in a and a[i][1] != b[i][1]])}
    if (old.get("title") or "") != (new.get("title") or ""):
        out["was"] = str(old.get("title") or "")[:80]
    return {k: v for k, v in out.items() if v}


@app.post("/api/drill")
def drill_save(req: Request, body: dict = Body(...)):
    check_csrf(req)
    uid, master, u = _org_member(req)
    created = []
    raw = body.get("drill")
    if not practice.can_build(master, uid):
        return JSONResponse({"ok": False, "error": "drill:perm"}, status_code=400)  # before any file is stored
    if isinstance(raw, dict) and isinstance(raw.get("items"), list):
        # a picture for a "spot on the picture" item comes as a data: URL and is stored like a post picture
        for it in raw["items"]:
            if isinstance(it, dict) and it.get("t") == "hot" and isinstance(it.get("img"), str) and it["img"].startswith("data:image/"):
                try:
                    it["img"] = media.store(it["img"], uid, created=created)
                except media.MediaError:
                    media.discard(created)
                    return JSONResponse({"ok": False, "error": "drill:img"}, status_code=400)
    refused = None
    with db.tx() as c:
        master = db.load_master()
        did0 = raw.get("id") if isinstance(raw, dict) else None
        old_d = json.loads(json.dumps(next((x for x in master.get("drills") or [] if x.get("id") == did0), None))) if did0 else None
        old_k = (practice.keys().get(did0) or {}) if did0 else {}
        d, k = practice.save(master, uid, raw)
        if d is None:
            refused = k
        else:
            db.set_meta(c, "drill_keys", json.dumps(k, ensure_ascii=False))
            db.save_master(c, master, ["drills"])
            db.audit(c, u.get("display"), "ev.drill", dict({"x": d["title"]}, **_drill_diff(old_d, old_k, d, k.get(d["id"]) or {})),
                     client_ip(req))
            db.set_meta(c, "version", db.version() + 1)
    if refused:
        media.discard(created)  # outside the transaction: discard opens its own
        err, _, at = str(refused).partition("|")  # "drill:key|6": the item (from 0) the problem is in
        out = {"ok": False, "error": err}
        if at.isdigit():
            out["item"] = int(at)
        return JSONResponse(out, status_code=400)
    return _fresh(req, uid, {"id": d["id"]})


@app.get("/api/knows")
def who_knows(req: Request):
    """Who knows each topic best, with the reasons (app/knows.py). Organization members only."""
    uid, _m, _u = _org_member(req)
    return JSONResponse(knows.ranking_for(uid), headers={"Cache-Control": "no-store"})


@app.post("/api/drill/{did}/delete")
def drill_delete(req: Request, did: str):
    check_csrf(req)
    uid, master, u = _org_member(req)
    with db.tx() as c:
        master = db.load_master()
        d = next((x for x in master.get("drills") or [] if x.get("id") == did[:64]), None)
        err = practice.remove(master, uid, did[:64])
        if err:
            return JSONResponse({"ok": False, "error": err}, status_code=400)
        k = practice.keys()
        k.pop(did[:64], None)
        db.set_meta(c, "drill_keys", json.dumps(k, ensure_ascii=False))
        res = master.get("drillres") or {}
        for v in res.values():
            if isinstance(v, dict):
                v.pop(did[:64], None)
        db.save_master(c, master, ["drills", "drillres", "path", "paths", "dassign", "dreview"])
        db.audit(c, u.get("display"), "ev.drillDel", {"x": (d or {}).get("title", "")}, client_ip(req))
        db.set_meta(c, "version", db.version() + 1)
    return _fresh(req, uid)


def _drill_in_path(master, uid, did):
    """Is this practice set an item of the person's onboarding path (their own items included)?"""
    if uid not in (master.get("onboard") or {}):
        return False
    path, _ = practice.effective_path(master, uid)
    return any(isinstance(it, dict) and it.get("kind") == "drill" and it.get("drill") == did
               for it in list(path) + list((master.get("pextra") or {}).get(uid, []) or []))


def _close_drill_items(master, uid, did):
    """A passed drill closes the matching items on the person's onboarding path. Returns their ids."""
    closed = []
    if uid in (master.get("onboard") or {}):
        path, _ = practice.effective_path(master, uid)
        for it in list(path) + list((master.get("pextra") or {}).get(uid, []) or []):
            if isinstance(it, dict) and it.get("kind") == "drill" and it.get("drill") == did:
                master["onboard"][uid][it["id"]] = "done"
                closed.append(it["id"])
    return closed


@app.post("/api/drill/{did}/assign")
def drill_assign(req: Request, did: str, body: dict = Body(...)):
    """Give a practice set to a person, a unit or a job, without a path or a mentor."""
    check_csrf(req)
    uid, master, u = _org_member(req)
    with db.tx() as c:
        master = db.load_master()
        a, people, err = assign.assign(master, uid, did[:64], str(body.get("kind") or ""), str(body.get("target") or "")[:80])
        if err:
            return JSONResponse({"ok": False, "error": err}, status_code=403 if err.endswith("Perm") else 400)
        d = next(x for x in master["drills"] if x.get("id") == a["drill"])
        db.save_master(c, master, ["dassign"])
        db.audit(c, u.get("display"), "ev.drillSet", {"x": d["title"]}, client_ip(req))
        notify.store_events(c, master, [(p, "drillSet", {"n": u.get("display", ""), "x": d["title"], "drill": d["id"]})
                                        for p in people if p != uid], brand()["name"])
        db.set_meta(c, "version", db.version() + 1)
    return _fresh(req, uid, {"n": len(people)})


@app.post("/api/drill/assign/{aid}/delete")
def drill_unassign(req: Request, aid: str):
    check_csrf(req)
    uid, master, u = _org_member(req)
    with db.tx() as c:
        master = db.load_master()
        err = assign.unassign(master, uid, aid[:40])
        if err:
            return JSONResponse({"ok": False, "error": err}, status_code=403 if err.endswith("Perm") else 404)
        db.save_master(c, master, ["dassign"])
        db.set_meta(c, "version", db.version() + 1)
    return _fresh(req, uid)


@app.post("/api/drill/review/{rid}")
def drill_review(req: Request, rid: str, body: dict = Body(...)):
    """A mentor, a builder or a manager approves a written answer or sends it back with a note."""
    check_csrf(req)
    uid, master, u = _org_member(req)
    with db.tx() as c:
        master = db.load_master()
        r, passed, err = assign.decide(master, uid, rid[:40], bool(body.get("ok")), body.get("note"))
        if err:
            return JSONResponse({"ok": False, "error": err}, status_code=403 if err.endswith("Perm") else 400)
        keys_ = ["dreview", "drillres"]
        if passed and _close_drill_items(master, r["uid"], r["drill"]):
            keys_.append("onboard")
        db.save_master(c, master, keys_)
        d = next((x for x in master.get("drills") or [] if x.get("id") == r["drill"]), {})
        notify.store_events(c, master, [] if (r.get("soft") and body.get("ok")) else [(r["uid"], "reviewOk" if body.get("ok") else ("reviewReply" if r.get("soft") else "reviewBack"),
                                         {"n": u.get("display", ""), "x": d.get("title", ""), "q": r.get("note", "")[:300],
                                          "drill": r["drill"]})], brand()["name"])
        db.set_meta(c, "version", db.version() + 1)
    return _fresh(req, uid, {"passed": passed})


@app.post("/api/drill/{did}/check")
def drill_check(req: Request, did: str, body: dict = Body(...)):
    """Answers are checked here. A pass closes the matching item on the person's onboarding path."""
    check_csrf(req)
    uid, master, u = _org_member(req)
    did = did[:64]
    with db.tx() as c:
        master = db.load_master()
        d = next((x for x in master.get("drills") or [] if x.get("id") == did), None)
        if not d:
            return JSONResponse({"ok": False, "error": "drill:gone"}, status_code=404)
        res = practice.check(did, d["items"], body.get("answers"))
        practice.note_wrong(c, did, d["items"], body.get("answers"), res)
        waits = [k for k, v in res.items() if v == practice.WAIT]
        # a person checks a written answer only inside onboarding, where there is a mentor and a path.
        # 
        # Practice on one's own, or given straight to someone, compares with the sample answer instead.
        selfcheck = []
        if waits and not _drill_in_path(master, uid, did):
            selfcheck, waits = waits, []
            ans_ = body.get("answers") if isinstance(body.get("answers"), dict) else {}
            for k_ in selfcheck:
                # an empty written answer is not right
                res[k_] = bool(str(ans_.get(k_) or "").strip())
        n, right = len(res), sum(1 for v in res.values() if v is True)
        passed = n > 0 and right == n
        # written answers that a person checks: when everything else was right, they wait for the check
        held = n > 0 and bool(waits) and right == n - len(waits)
        rec_all = master.setdefault("drillres", {}).setdefault(uid, {})
        rec = dict(rec_all.get(did) or {})
        rec["tries"] = int(rec.get("tries") or 0) + 1
        rec["last"] = f"{right}/{n}"
        rec["at"] = int(time.time())
        if right >= int(str(rec.get("best") or "0/1").split("/")[0]):
            rec["best"] = f"{right}/{n}"
        if passed:
            rec["pass"] = 1
            # written answers the person compared with the sample himself: managers see "self-checked", apart from a
            # pass the server checked. The person's own screens stay the same.
            if selfcheck:
                rec["self"] = 1
            else:
                rec.pop("self", None)
        rec.pop("wait", None)
        keys_ = ["drillres"]
        evs = []
        if held:
            rec["wait"] = assign.open_reviews(master, uid, did, d["items"], body.get("answers"), res)
            keys_.append("dreview")
            for who in assign.reviewers(master, uid):  # inside onboarding: the mentor first
                evs.append((who, "reviewWait", {"n": u.get("display", ""), "x": d["title"], "owner": uid}))
        elif selfcheck and str((body.get("answers") or {}).get(selfcheck[0]) or "").strip():
            assign.open_reviews(master, uid, did, d["items"], body.get("answers"), res, only=set(selfcheck), soft=True)
            keys_.append("dreview")
            for who in assign.reviewers(master, uid, did):
                evs.append((who, "reviewSoft", {"n": u.get("display", ""), "x": d["title"], "owner": uid}))
        rec_all[did] = rec
        closed = _close_drill_items(master, uid, did) if passed else []
        if closed:
            keys_.append("onboard")
        db.save_master(c, master, keys_)
        if evs:
            notify.store_events(c, master, evs, brand()["name"])
        db.audit(c, u.get("display"), "ev.drillTry", {"x": d["title"], "n": f"{right}/{n}"}, client_ip(req))
        db.set_meta(c, "version", db.version() + 1)
    # the right answers come back only after a full try: every question answered
    # 
    ans_all = body.get("answers") if isinstance(body.get("answers"), dict) else {}
    def _given(v):
        return v is not None and not (isinstance(v, (str, list, dict)) and not (v.strip() if isinstance(v, str) else v))
    full = all(_given(ans_all.get(i.get("id"))) for i in d["items"] if i.get("t") != "info")
    show = bool((master.get("org") or {}).get("drillShow", 1)) and full
    extra = {"res": {k: (v if v != practice.WAIT else "wait") for k, v in res.items()}, "right": right, "n": n, "pass": passed,
             "closed": closed, "wait": held, "self": selfcheck}
    # the whole key only after a pass; before that, only for the questions answered right, and inside onboarding
    # nothing (any filled-in try returned the whole key, and the next try passed with it)
    if show and passed:
        extra["key"] = practice.answers_for(did)
    elif show and not _drill_in_path(master, uid, did):
        k_all = practice.answers_for(did)
        extra["key"] = {k_: k_all.get(k_) for k_, v_ in res.items() if v_ is True and k_ in k_all and k_ not in selfcheck}
        extra["key"].update({k_: k_all.get(k_) for k_ in selfcheck if k_ in k_all})
    elif selfcheck:  # the sample answers to compare with, even where right answers are not shown
        k_all = practice.answers_for(did)
        extra["key"] = {k_: k_all.get(k_) for k_ in selfcheck if k_ in k_all}
    out = _fresh(req, uid, extra)
    return out


@app.post("/api/tab")
def tab_alive(req: Request, body: dict = Body(...)):
    """A page of this account is open (or closing). Refused when the organization's limit of open pages is reached."""
    # the same header check as every other POST; the closing ping goes by sendBeacon, which
    # cannot set a header, and it only frees a place
    if not body.get("close"):
        check_csrf(req)
    uid = require_user(req, allow_waiting=True)
    tid = str(body.get("id") or "")[:40]
    if not tid:
        raise HTTPException(400, "tab")
    limit = max_tabs()
    # the settings window inside the Android app is a screen of the app, which is not counted either
    if _from_app(req):  # the same test as the page limit itself (_tab_gate)
        return {"ok": True, "n": 0, "max": limit}
    ok, n = practice.tab(uid, tid, limit, close=bool(body.get("close")), open_=bool(body.get("open")))
    if not ok:
        return JSONResponse({"ok": False, "error": "tabs", "max": limit, "n": n}, status_code=409)
    return {"ok": True, "n": n, "max": limit}


# ---------------------------------------------------------------- security events (regulation 11)

def _admin_only(req):
    uid = require_user(req)
    if not store.has(db.master_ro(), uid, "admin"):
        raise HTTPException(403, "admin")
    return uid


@app.get("/api/admin/incidents")
def list_incidents(req: Request):
    _admin_only(req)
    return {"ok": True, "items": list(reversed(secure.incidents()))}


@app.post("/api/admin/incidents")
def save_incident(req: Request, body: dict = Body(...)):
    """A new event written by an administrator, or what was done about one."""
    check_csrf(req)
    uid = _admin_only(req)
    name = store.users(db.master_ro()).get(uid, {}).get("display", "")
    iid = str(body.get("id") or "")[:20]
    if not iid:
        text = str(body.get("text") or "").strip()
        if not text:
            return JSONResponse({"ok": False, "error": "inc:text"}, status_code=400)
        secure.record("manual", text, name, auto=False)
    else:
        with db.tx() as c:
            lst = secure.incidents()
            it = next((x for x in lst if x.get("id") == iid), None)
            if not it:
                return JSONResponse({"ok": False, "error": "inc:id"}, status_code=404)
            it["done"] = str(body.get("done") or "")[:2000]
            it["doneBy"], it["doneTs"] = name, int(time.time())
            db.set_meta(c, "incidents", json.dumps(lst, ensure_ascii=False))
            db.audit(c, name, "ev.incidentDone", {"x": it.get("kind")}, client_ip(req))
    return {"ok": True, "items": list(reversed(secure.incidents()))}


# ---------------------------------------------------------------- /app: the phone opens the app already connected

# ---------------------------------------------------------------- the site's "open in the app" signs the app in too

_handoff = {}            # token -> (user id, until)
_handoff_lock = threading.Lock()
HANDOFF_S = 120


@app.post("/api/app/handoff")
def app_handoff(req: Request):
    """A one-time token for the link of "Open in the app" (the button that already opens the
    app also signs it in, so the person does not type anything). It lives 2 minutes, works once, and only for the
    account that asked; no password is in the link."""
    check_csrf(req)
    uid = require_user(req)
    tok = secrets.token_urlsafe(32)
    now = time.time()
    with _handoff_lock:
        for k in [k for k, v in _handoff.items() if v[1] < now]:
            _handoff.pop(k, None)
        if len(_handoff) > 5000:
            raise HTTPException(429, "busy")
        _handoff[tok] = (uid, now + HANDOFF_S)
    return {"ok": True, "t": tok, "s": HANDOFF_S}


@app.post("/api/auth/handoff")
def auth_handoff(req: Request, body: dict = Body(...)):
    check_csrf(req)
    tok = str(body.get("t") or "")[:100]
    with _handoff_lock:
        rec = _handoff.pop(tok, None)
    if not rec or rec[1] < time.time():
        return JSONResponse({"ok": False, "error": {"key": "srv.handoffOld", "vars": {}}}, status_code=401)
    user = store.users(db.load_master()).get(rec[0])
    if not user or user.get("blocked") or user.get("del"):
        return JSONResponse({"ok": False, "error": {"key": "srv.loginBad", "vars": {}}}, status_code=401)
    # the browser that asked was already signed in (with two steps, where they are on), so the app is signed in as it
    return _signed_in(req, user, keep=True)


@app.get("/.well-known/kohai")
def well_known():
    """A probe only Kohai answers (like a captive-portal check): the app asks it before anything
    else, so an address with something else behind it (a router, a printer) never reaches a certificate question.
    It says nothing about the organization: the service, the kind and the protocol version."""
    return JSONResponse({"service": "kohai", "v": 1, "kind": "public" if pubnet.is_public() else "org"},
                        headers={"X-Kohai": "1", "Cache-Control": "no-store"})


# the Android app's id, as in the app's build.gradle.kts
APP_PACKAGE = "labs.vestacore.kohai"


@app.get("/app")
def app_link(req: Request):
    """From the welcome email on a phone: one button that opens the Kohai app itself, already connected to this
    server. On Android the button is an intent link:
    Chrome opens the app, and when it is not installed, it goes to the download (or to the site when the file is not
    on the server). Chrome opens an app only from a tap, so this is a button and not an automatic jump
    (developer.chrome.com/docs/android/intents)."""
    base = config.url_fix(((db.master_ro().get("org") or {}).get("qrBase") or "").strip().split("#")[0].rstrip("/"))
    if not base:
        base = f"{req.url.scheme}://{req.headers.get('host', '')}"
    fp = _cert_fp()
    q = "s=" + urllib.parse.quote(base, safe="") + ("&fp=" + urllib.parse.quote(fp, safe="") if fp else "")
    fallback = base + ("/kohai.apk" if deploy.apk_path() else "/")
    android = "android" in (req.headers.get("user-agent") or "").lower()
    link = ("intent://setup?" + q + "#Intent;scheme=kohai;package=" + APP_PACKAGE + ";S.browser_fallback_url="
            + urllib.parse.quote(fallback, safe="") + ";end") if android else "kohai://setup?" + q
    name = __import__("html").escape(brand()["name"])  # the name from branding.json goes into HTML here
    he = (req.headers.get("accept-language") or "").lower().startswith(("he", "iw"))  # the phone's language
    t_open, t_dl, t_note, d = (("פתיחה באפליקציה", "הורדת האפליקציה (Android)",
                                "האפליקציה נפתחת מחוברת לשרת הזה. אם היא לא מותקנת, מורידים אותה ואז לוחצים שוב.", "rtl") if he else
                               ("Open in the app", "Download the app (Android)",
                                "The app opens connected to this server. If it is not installed, download it and tap again.", "ltr"))
    dl = (f'<a class="b l" href="/kohai.apk" download>{t_dl}</a>') if deploy.apk_path() else ""
    if not dl:
        # no app file on this server yet: say so, and how it gets here, instead of "download it" with nothing to tap
        #
        t_note = ("קובץ האפליקציה עוד לא נמצא בשרת הזה. מנהל המערכת מעלה אותו בפקודה <bdi dir=\"ltr\">sudo kohai app FILE.apk</bdi>, "
                  "ואז מופיע כאן כפתור להורדה. אם האפליקציה כבר מותקנת בטלפון, הכפתור למעלה פותח אותה." if he else
                  "The app file is not on this server yet. The system administrator adds it with <code>sudo kohai app FILE.apk</code>, "
                  "and a download button shows here. If the app is already on the phone, the button above opens it.")
    page = f"""<!DOCTYPE html><html lang="{'he' if he else 'en'}" dir="{d}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{name}</title><style>body{{font-family:system-ui,'Segoe UI',Arial,sans-serif;background:#f4f9fe;color:#0e2a47;display:grid;place-items:center;min-height:100vh;margin:0}}
main{{max-width:340px;padding:24px;text-align:center}}img{{width:72px;height:72px}}a.b{{display:block;margin:14px 0;padding:15px;border-radius:12px;background:#0053C5;color:#fff;text-decoration:none;font-weight:700;font-size:17px}}
a.l{{background:#fff;color:#0053C5;border:1px solid #0053C5}}p{{line-height:1.6;color:#4a5e75;font-size:14px}}
@media (prefers-color-scheme:dark){{body{{background:#0b1626;color:#e8edf2}}a.b{{background:#A8D4F0;color:#0e2a47}}a.l{{background:transparent;color:#A8D4F0;border-color:#A8D4F0}}p{{color:#9fb1c6}}}}</style></head><body><main><img src="/brand/icon.svg" alt="">
<h1>{name}</h1><a class="b" href="{link}">{t_open}</a>{dl}<p>{t_note}</p></main></body></html>"""
    return HTMLResponse(page, headers={"Content-Security-Policy": "default-src 'self'; style-src 'unsafe-inline'; img-src 'self'",
                                       "X-Frame-Options": "DENY", "Referrer-Policy": "same-origin", "Cache-Control": "no-store"})



# ------------------------------------------------------------ the certificate and the proxy, from the settings
#
from . import tlsadmin  # noqa: E402


def _admin_pw(req, body):
    """A system administrator who typed the password again: these steps hand out or replace the certificate's key."""
    check_csrf(req)
    uid = _admin_only(req)
    # through the sign-in check, so wrong passwords count toward the same lockout
    master = db.master_ro()
    u = store.users(master).get(uid) or {}
    _user, err = auth.login(master, u.get("username", ""), str(body.get("password", ""))[:200], client_ip(req))
    if err:
        raise HTTPException(429 if err.get("key") == "login.locked" else 403, "tls:password")
    return uid


@app.get("/api/admin/tls")
def tls_info(req: Request):
    _admin_only(req)
    j = tlsadmin.info()
    j.update(ok=True, domain=os.environ.get("KOHAI_DOMAIN", ""), proxyPort=os.environ.get("KOHAI_PUBLIC_PORT", ""),
             url=config.PUBLIC_URL)
    return j


@app.get("/api/admin/tls/root")
def tls_root(req: Request):
    _admin_only(req)
    pem = tlsadmin.root_pem()
    if not pem:
        raise HTTPException(404, "tls:noRoot")
    return Response(pem, media_type="application/x-x509-ca-cert",
                    headers={"Content-Disposition": 'attachment; filename="kohai-root.crt"', "Cache-Control": "no-store"})


@app.post("/api/admin/tls/proxy")
def tls_proxy_zip(req: Request, body: dict = Body(...)):
    uid = _admin_pw(req, body)
    try:
        data = tlsadmin.proxy_zip()
    except tlsadmin.CertError as e:
        return JSONResponse({"ok": False, "error": str(e)}, status_code=400)
    with db.tx() as c:
        db.audit(c, store.users(db.master_ro()).get(uid, {}).get("display"), "ev.proxyZip", {}, client_ip(req))
    return Response(data, media_type="application/zip",
                    headers={"Content-Disposition": 'attachment; filename="kohai-proxy.zip"', "Cache-Control": "no-store"})


@app.post("/api/admin/tls/cert")
def tls_upload(req: Request, body: dict = Body(...)):
    uid = _admin_pw(req, body)
    cert, key = str(body.get("cert") or "").encode()[:200000], str(body.get("key") or "").encode()[:50000]
    try:
        leaf, pem = tlsadmin.check_pair(cert, key, os.environ.get("KOHAI_DOMAIN", ""))
    except tlsadmin.CertError as e:
        return JSONResponse({"ok": False, "error": str(e)}, status_code=400)
    tlsadmin.install_org(pem, key)
    with db.tx() as c:
        db.audit(c, store.users(db.master_ro()).get(uid, {}).get("display"), "ev.certOrg", {"x": tlsadmin.fingerprint(leaf)[:23]}, client_ip(req))
    # the server reads the certificate when it starts: in the container it starts again by itself (restart policy)
    if os.path.exists("/.dockerenv"):
        threading.Timer(2.0, lambda: os._exit(0)).start()
    return {"ok": True, "restart": os.path.exists("/.dockerenv"),
            "proxy": bool(os.environ.get("KOHAI_PUBLIC_PORT") or (db.master_ro().get("org") or {}).get("proxyIps"))}
