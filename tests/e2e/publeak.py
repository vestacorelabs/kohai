"""As a member of a public network: every GET route of the server is asked, and each answer is searched for what
other people chose not to show (full names, company, email, user name).

  python3 tests/e2e/publeak.py http://localhost:8612 yossi        (data from tests/e2e/prep_pub.py)
"""
import http.cookiejar, json, os, re, sys, urllib.request
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
import tempfile
os.environ.setdefault("KOHAI_DATA", tempfile.mkdtemp()); os.environ.setdefault("KOHAI_KIND", "public")  # only to list the routes
base = sys.argv[1]; user = sys.argv[2]
op = urllib.request.build_opener(urllib.request.ProxyHandler({}), urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
def call(path, body=None):
    req = urllib.request.Request(base + path, data=json.dumps(body).encode() if body is not None else None, headers={"Content-Type": "application/json", "X-Kohai": "1"})
    try:
        r = op.open(req, timeout=15); return r.status, r.read().decode("utf8", "replace")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "replace")
# the truth, as the administrator sees it
call("/api/auth/login", {"username": "admin", "password": "Demo-Pass-2026", "remember": False})
D = json.loads(call("/api/state")[1])["D"]; call("/api/auth/logout", {})
people = D["users"]
print("people:", [(u["username"], u["display"], (u.get("priv") or {})) for u in people])
op = urllib.request.build_opener(urllib.request.ProxyHandler({}), urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
print("login", call("/api/auth/login", {"username": user, "password": "Demo-Pass-2026", "remember": False})[0])
st = json.loads(call("/api/state")[1]); mine = next(u for u in st["D"]["users"] if u.get("username") == user or u.get("id") == st.get("me"))
shown = {u["id"]: u for u in st["D"]["users"]}
secret = []
for u in people:
    if u["id"] == mine["id"]: continue
    s = shown.get(u["id"])
    if s is None or s.get("display") != u["display"]: secret.append(("name", u["display"]))   # not shown in full
    for k in ("email", "username"):
        if u.get(k) and (s is None or s.get(k) != u.get(k)): secret.append((k, u[k]))
    for k in ("company", "title"):
        if u.get(k) and (s is None or not s.get(k)): secret.append((k, u[k]))
print("hidden from", user, ":", secret)
from app import main
paths = sorted({r.path for r in main.app.routes if "GET" in getattr(r, "methods", set())})
ids = {"{name}": "x", "{pid}": st["D"]["extra"][0]["id"] if st["D"].get("extra") else "g1", "{uid}": people[1]["id"], "{id}": people[1]["id"], "{item}": "r1", "{token}": "x", "{mail_id}": "1", "{key}": "x", "{path:path}": "x", "{sid}": "x", "{kind}": "x", "{fname}": "x", "{pack}": "x", "{n}": "1"}
bad = 0; asked = 0; codes = {}
for p in paths:
    q = p
    for k, v in ids.items(): q = q.replace(k, v)
    if "{" in q: q = re.sub(r"\{[^}]+\}", "x", q)
    code, body = call(q); asked += 1; codes[code] = codes.get(code, 0) + 1
    for kind, val in secret:
        hit = __import__("re").search(r'"(username|user|login)"\s*:\s*"' + __import__("re").escape(val) + '"', body) is not None if kind == "username" else val in body  # "admin" is also the name of a permission
        if val and len(val) > 3 and hit:
            bad += 1; i = body.index(val); print("LEAK", p, code, kind, val, "...", body[max(0, i - 60):i + 40].replace("\n", " "))
print("GET routes asked", asked, "codes", codes, "leaks", bad)
