#!/usr/bin/env bash
# The public certificate, checked for real on one machine, without Docker and without the internet:
#   Pebble (Let's Encrypt's own small test authority)  ->  Caddy with the settings acme.sh writes  ->  Kohai over HTTPS
#
#   tests/e2e/acme.sh            needs caddy, pebble and pebble-challtestsrv on the PATH, and Kohai's Python packages:
#     go install github.com/caddyserver/caddy/v2/cmd/caddy@v2.11.9
#     go install github.com/letsencrypt/pebble/v2/cmd/pebble@v2.10.3 github.com/letsencrypt/pebble/v2/cmd/pebble-challtestsrv@v2.10.3
#     PEBBLE_SRC=<the pebble source folder> when it is not in Go's module cache (its test/certs are used)
#
# What it proves: the settings are valid; the authority checks the name over plain HTTP and gives a certificate; the
# proxy reaches Kohai, whose port takes a post-quantum key exchange only, and trusts it by Kohai's local root; the
# site answers through the proxy with the new certificate; Kohai records the address of the person and not the
# proxy's; a request that claims another address in X-Forwarded-For is not believed; the proxy's own port takes a
# post-quantum key exchange only.
# What it cannot prove here: Let's Encrypt itself, a real DNS record, and ports 80 and 443 from the internet.
set -uo pipefail
HERE="$(cd "$(dirname "$(readlink -f "$0")")/../.." && pwd)"
W="${KOHAI_ACME_WORK:-/tmp/kohai-acme-test}"
DOMAIN=kohai-acme.test
PASS=Demo-Pass-2026
bad=0
ok() { printf '  ok   %s\n' "$1"; }
no() { printf '  FAIL %s\n' "$1"; bad=$((bad + 1)); }
for b in caddy pebble pebble-challtestsrv openssl python3; do command -v "$b" >/dev/null || { echo "missing: $b"; exit 2; }; done
PSRC="${PEBBLE_SRC:-$(ls -d "$(go env GOMODCACHE 2>/dev/null)"/github.com/letsencrypt/pebble/v2@* 2>/dev/null | tail -1)}"
[ -f "$PSRC/test/certs/localhost/cert.pem" ] || { echo "pebble's test certificates were not found (PEBBLE_SRC)"; exit 2; }

PIDS=()
stop() { for p in "${PIDS[@]:-}"; do [ -n "$p" ] && kill "$p" 2>/dev/null; done; wait 2>/dev/null; }
trap stop EXIT
rm -rf "$W"; mkdir -p "$W/data/tls" "$W/caddy"
export NO_PROXY=127.0.0.1,localhost no_proxy=127.0.0.1,localhost
unset HTTPS_PROXY https_proxy HTTP_PROXY http_proxy ALL_PROXY all_proxy

# 1. Kohai's local root and its certificate, made the way install.sh makes them
T="$W/data/tls"
openssl req -x509 -newkey rsa:3072 -sha256 -days 30 -nodes -keyout "$T/ca.key" -out "$T/ca.pem" -subj "/CN=Kohai local root ($DOMAIN)/O=Kohai" \
  -addext "basicConstraints=critical,CA:TRUE,pathlen:0" -addext "keyUsage=critical,keyCertSign,cRLSign" >/dev/null 2>&1
printf 'basicConstraints=critical,CA:FALSE\nkeyUsage=critical,digitalSignature,keyEncipherment\nextendedKeyUsage=serverAuth\nsubjectAltName=DNS:%s,DNS:localhost,IP:127.0.0.1\n' "$DOMAIN" > "$T/leaf.ext"
openssl req -new -newkey rsa:3072 -sha256 -nodes -keyout "$T/key.pem" -out "$T/leaf.csr" -subj "/CN=$DOMAIN/O=Kohai" >/dev/null 2>&1
openssl x509 -req -in "$T/leaf.csr" -CA "$T/ca.pem" -CAkey "$T/ca.key" -CAcreateserial -days 20 -sha256 -extfile "$T/leaf.ext" -out "$T/cert.pem" >/dev/null 2>&1
touch "$T/.local"

# 2. Kohai: a public network with the sample people, on HTTPS with the post-quantum key exchange only, behind "a proxy at 127.0.0.1"
export KOHAI_DATA="$W/data" KOHAI_KIND=public KOHAI_HTTPS=1 KOHAI_DOMAIN="$DOMAIN" KOHAI_HOSTS="$DOMAIN,localhost,127.0.0.1" \
       KOHAI_URL="https://$DOMAIN:5001" KOHAI_PROXY_IPS=127.0.0.1 KOHAI_PUBLIC_PORT=5001 KOHAI_ACME=1
(cd "$HERE" && python3 tests/e2e/prep_pub.py "$PASS" >"$W/prep.log" 2>&1) || { echo "the sample data was not made (see $W/prep.log)"; exit 2; }
(cd "$HERE" && exec python3 -c "
import sys
from uvicorn.server import Server
from app import serve
Server(serve.PQConfig('app.main:app', host='127.0.0.1', port=18080, server_header=False, proxy_headers=False, ssl_certfile=sys.argv[1], ssl_keyfile=sys.argv[2])).run()" "$T/cert.pem" "$T/key.pem") >"$W/kohai.log" 2>&1 &
PIDS+=($!)

# 3. the test authority, with a DNS of its own that sends every name to this machine
(cd "$PSRC" && exec pebble-challtestsrv -defaultIPv4 127.0.0.1 -defaultIPv6 "" -dnsserver ":8053" -http01 "" -https01 "" -tlsalpn01 "" -doh "" -management ":8055") >"$W/dns.log" 2>&1 &
PIDS+=($!)
(cd "$PSRC" && PEBBLE_VA_NOSLEEP=1 PEBBLE_WFE_NONCEREJECT=0 exec pebble -config test/config/pebble-config.json -dnsserver 127.0.0.1:8053) >"$W/pebble.log" 2>&1 &
PIDS+=($!)

# 4. the proxy, with the settings acme.sh writes (the test authority, and ports 5002 and 5001 in place of 80 and 443)
# shellcheck source=../../acme.sh
. "$HERE/acme.sh"
acme_caddyfile "$DOMAIN" "admin@$DOMAIN" 0 "https://localhost:14000/dir" "$PSRC/test/certs/pebble.minica.pem" 5002 5001 "127.0.0.1:18080" "$T/ca.pem" > "$W/caddy/Caddyfile"
if XDG_DATA_HOME="$W/caddy/data" XDG_CONFIG_HOME="$W/caddy/config" caddy validate --config "$W/caddy/Caddyfile" --adapter caddyfile >"$W/validate.log" 2>&1; then ok "the proxy accepts the settings"; else no "the proxy refuses the settings (see $W/validate.log)"; fi
sleep 3
(XDG_DATA_HOME="$W/caddy/data" XDG_CONFIG_HOME="$W/caddy/config" exec caddy run --config "$W/caddy/Caddyfile" --adapter caddyfile) >"$W/caddy.log" 2>&1 &
PIDS+=($!)

# 4b. a stand-in for Kohai's port as it is in the installed image: the post-quantum key exchange only, with Kohai's
#     certificate; and the proxy's transport settings in front of it
cat > "$W/caddy/pq.Caddyfile" <<PQ
{
	auto_https off
	admin off
}
https://$DOMAIN:18081 {
	bind 127.0.0.1
	tls $T/cert.pem $T/key.pem {
		curves x25519mlkem768
	}
	respond "pq-only"
}
http://127.0.0.1:18082 {
	reverse_proxy https://127.0.0.1:18081 {
		header_up Host $DOMAIN:18081
		transport http {
			tls_server_name $DOMAIN
			tls_trust_pool file $T/ca.pem
		}
	}
}
PQ
(XDG_DATA_HOME="$W/caddy/data-pq" XDG_CONFIG_HOME="$W/caddy/config-pq" exec caddy run --config "$W/caddy/pq.Caddyfile" --adapter caddyfile) >"$W/caddy-pq.log" 2>&1 &
PQPID=$!

# 5. everything else is asked in Python: its OpenSSL offers the post-quantum key exchange, like the browsers do
(cd "$HERE" && python3 - "$W" "$DOMAIN" "$PASS") <<'PY'
import http.client, json, os, socket, sqlite3, ssl, sys, time, urllib.request
sys.path.insert(0, os.getcwd())
W, DOMAIN, PASS = sys.argv[1:4]
bad = 0
def ok(m): print("  ok  ", m)
def no(m):
    global bad; bad += 1; print("  FAIL", m)

# the root the test authority signs with (a new one on every start)
roots = None
for _ in range(40):
    try:
        roots = urllib.request.urlopen(urllib.request.Request("https://localhost:15000/roots/0"), timeout=3, context=ssl._create_unverified_context()).read().decode()
        break
    except Exception:
        time.sleep(0.5)
if not roots:
    print("  FAIL the test authority did not start"); sys.exit(1)
ctx = ssl.create_default_context(cadata=roots)

def conn(src="127.0.0.2"):
    c = http.client.HTTPSConnection(DOMAIN, 5001, context=ctx, timeout=10, source_address=(src, 0))
    c._create_connection = lambda addr, timeout=None, source_address=None: socket.create_connection(("127.0.0.1", 5001), timeout, source_address)
    return c

# the certificate arrives by itself
cert = None; err = ""
for _ in range(60):
    try:
        c = conn(); c.connect(); cert = c.sock.getpeercert(); c.close(); break
    except Exception as e:
        err = repr(e)[:160]; time.sleep(1)
if cert:
    names = [v for k, v in cert.get("subjectAltName", ())]
    issuer = dict(x[0] for x in cert["issuer"]).get("commonName", "")
    ok(f"the authority gave a certificate for {names} (issuer: {issuer}), good until {cert['notAfter']}") if DOMAIN in names else no(f"the certificate is for {names}")
else:
    no("no certificate after a minute: " + err); print(open(W + "/caddy.log").read()[-1500:]); sys.exit(1)
log = open(W + "/caddy.log").read()
ok("the name was checked over plain HTTP (http-01)") if '"challenge_type":"http-01"' in log or "http-01" in log else no("the proxy's log shows no http-01 check")

def call(path, body=None, headers=None, src="127.0.0.2"):
    c = conn(src); h = {"X-Kohai": "1", "Content-Type": "application/json"}; h.update(headers or {})
    c.request("POST" if body is not None else "GET", path, json.dumps(body) if body is not None else None, h)
    r = c.getresponse(); data = r.read(); out = (r.status, dict((k.lower(), v) for k, v in r.getheaders()), data); c.close(); return out

st, hd, data = call("/api/health")
ok("the site answers through the proxy") if st == 200 else no(f"/api/health through the proxy: {st} {data[:120]}")
st, hd, data = call("/api/kind")
ok("it is the public network") if st == 200 and json.loads(data).get("kind") == "public" else no(f"/api/kind: {st} {data[:80]}")
st, hd, data = call("/")
ok("the page comes with its security headers") if st == 200 and "content-security-policy" in hd and "strict-transport-security" in hd else no(f"the page: {st}, headers {sorted(hd)[:12]}")

# a sign-in from 127.0.0.2: Kohai must record that address, and not the proxy's 127.0.0.1
st, hd, data = call("/api/auth/login", {"username": "yossi", "password": PASS, "remember": False})
ok("sign-in works through the proxy") if st == 200 and json.loads(data).get("ok") else no(f"sign-in: {st} {data[:120]}")
db = sqlite3.connect(W + "/data/kohai.db")
def last_ip():
    for table, col in (("sessions", "ip"), ("audit", "ip")):
        try:
            r = db.execute(f"SELECT {col} FROM {table} ORDER BY rowid DESC LIMIT 1").fetchone()
            if r: return r[0]
        except sqlite3.Error:
            pass
    return None
ip = last_ip()
ok("Kohai recorded the address of the person (127.0.0.2), not the proxy's") if ip == "127.0.0.2" else no(f"the recorded address is {ip}")
# an address claimed in the request is not believed: the proxy writes its own
st, hd, data = call("/api/auth/login", {"username": "noa", "password": PASS, "remember": False}, {"X-Forwarded-For": "203.0.113.9", "X-Real-IP": "203.0.113.9"}, src="127.0.0.3")
ip = last_ip()
ok("a claimed address (X-Forwarded-For) is not believed") if st == 200 and ip == "127.0.0.3" else no(f"sign-in {st}, recorded {ip}")

# the proxy's own port: a post-quantum key exchange only, like Kohai's
def classic_only(port):
    """True when a handshake that offers only the classical groups is refused (the system's openssl knows these on
    every version)."""
    import subprocess
    r = subprocess.run(["openssl", "s_client", "-connect", f"127.0.0.1:{port}", "-servername", DOMAIN, "-groups", "X25519:secp256r1:secp384r1", "-brief"], input=b"", capture_output=True, timeout=15)
    return r.returncode != 0
# this Python's own handshake above offered the post-quantum group and was accepted (OpenSSL 3.5 offers it first)
ok(f"the proxy takes the post-quantum key exchange ({ssl.OPENSSL_VERSION})") if ssl.OPENSSL_VERSION_INFO >= (3, 5) else print("  --   this Python's OpenSSL is older than 3.5: the post-quantum handshake was not tried")
ok("the proxy refuses the classical key exchange alone") if classic_only(5001) else no("the classical key exchange alone was accepted by the proxy")
# Kohai's own port takes the post-quantum exchange only (app/serve.py). A stand-in that does exactly that, with
# Kohai's certificate, and the proxy in front of it with the same transport settings: the proxy must get through.
ok("the stand-in for Kohai's port refuses the classical key exchange alone") if classic_only(18081) else no("the stand-in accepted the classical key exchange")
try:
    body = urllib.request.urlopen("http://127.0.0.1:18082/", timeout=8).read().decode()
    ok("the proxy reaches a server that takes the post-quantum key exchange only, and trusts it by the local root") if body.strip() == "pq-only" else no("through the proxy to the stand-in: " + body[:80])
except Exception as e:
    no("through the proxy to the post-quantum-only stand-in: " + repr(e)[:160])
# plain HTTP is sent on to HTTPS
try:
    c = http.client.HTTPConnection("127.0.0.1", 5002, timeout=5); c.request("GET", "/", headers={"Host": DOMAIN}); r = c.getresponse()
    ok("plain HTTP is sent on to HTTPS") if r.status in (301, 302, 308) and r.getheader("location", "").startswith("https://") else no(f"plain HTTP answered {r.status} {r.getheader('location')}")
except Exception as e:
    no("plain HTTP: " + repr(e)[:100])
sys.exit(1 if bad else 0)
PY
bad=$((bad + $?))
kill "$PQPID" 2>/dev/null

# 6. a restart keeps the certificate: nothing new is asked from the authority
before="$(grep -c 'certificate obtained successfully' "$W/caddy.log" || true)"
kill "${PIDS[-1]}" 2>/dev/null; wait "${PIDS[-1]}" 2>/dev/null
(XDG_DATA_HOME="$W/caddy/data" XDG_CONFIG_HOME="$W/caddy/config" exec caddy run --config "$W/caddy/Caddyfile" --adapter caddyfile) >"$W/caddy2.log" 2>&1 &
PIDS[${#PIDS[@]}-1]=$!
sleep 5
if [ "${before:-0}" -ge 1 ] && ! grep -q 'obtaining certificate\|certificate obtained successfully' "$W/caddy2.log"; then ok "after a restart the kept certificate is used, nothing new is asked"; else no "after a restart a new certificate was asked (see $W/caddy2.log)"; fi

echo; echo "bad $bad"
[ "$bad" = 0 ]
