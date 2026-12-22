"""Saves what the app gets after sign-in, for Shots.kt: state.py SERVER USER PASSWORD OUT_DIR [NAME]
Writes OUT_DIR/state_NAME.json (NAME defaults to USER) with the server's kind in it.
  python3 state.py http://localhost:8611 dana Demo-Pass-2026 /tmp/kohai-shots
  python3 state.py http://localhost:8612 dana Demo-Pass-2026 /tmp/kohai-shots pubdana
"""
import http.cookiejar, json, os, sys, urllib.request
server, user, pw, out = sys.argv[1].rstrip("/"), sys.argv[2], sys.argv[3], sys.argv[4]
name = sys.argv[5] if len(sys.argv) > 5 else user
op = urllib.request.build_opener(urllib.request.ProxyHandler({}), urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
def call(path, body=None):
    req = urllib.request.Request(server + path, data=json.dumps(body).encode() if body is not None else None,
                                 headers={"Content-Type": "application/json", "X-Kohai": "1"})
    return json.loads(op.open(req, timeout=20).read().decode())
kind = call("/api/kind").get("kind", "org")
r = call("/api/auth/login", {"username": user, "password": pw, "remember": False})
assert r.get("ok", True) is not False, r
st = call("/api/state")
st["kind"] = kind
st["user"] = user
os.makedirs(out, exist_ok=True)
json.dump(st, open(os.path.join(out, f"state_{name}.json"), "w", encoding="utf-8"), ensure_ascii=False)
print(name, kind, "users", len(st["D"]["users"]), "v", st.get("v"))
