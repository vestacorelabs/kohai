#!/usr/bin/env bash
# install.sh and kohai.sh with the public certificate, run for real with a stand-in for Docker.
#
#   KOHAI_DRY_OK=1 tests/e2e/install_acme.sh       ONLY on a throwaway machine or container, as root:
#
# it installs a public network the way an administrator would (it writes /var/lib/kohai-public, /etc/kohai-public and
# /usr/local/bin/kohai-public, and removes them at the end). A script named "docker" stands in front of the real one:
# it records every call, answers the way Docker would, and lets the test decide whether the certificate "arrived".
# DNS answers, the public address and the busy ports are stand-ins too. The real "docker compose config" still reads
# the two compose files when Docker's command is on the machine, and the real caddy reads the settings when it is.
set -uo pipefail
[ "${KOHAI_DRY_OK:-}" = 1 ] || { echo "This test installs Kohai on this machine. On a throwaway one: KOHAI_DRY_OK=1 $0"; exit 2; }
[ "$(id -u)" = 0 ] || { echo "run it as root"; exit 2; }
if [ -e /var/lib/kohai-public ] || [ -e /etc/kohai-public ] || [ -e /var/lib/kohai ] || [ -e /etc/kohai ]; then echo "Kohai is already installed here: not touching it"; exit 2; fi
HERE="$(cd "$(dirname "$(readlink -f "$0")")/../.." && pwd)"
W="$(mktemp -d /tmp/kohai-dry.XXXXXX)"; F="$W/fake"; S="$W/kohai-public"
mkdir -p "$F/bin" "$S"
REAL_DOCKER="$(command -v docker || true)"
bad=0; n=0
ok() { n=$((n + 1)); printf '  ok   %s\n' "$1"; }
no() { n=$((n + 1)); bad=$((bad + 1)); printf '  FAIL %s\n' "$1"; [ -n "${2:-}" ] && printf '%s\n' "$2" | tail -"${KOHAI_DRY_LINES:-12}" | sed 's/^/         /'; }
has() { case "$1" in *"$2"*) return 0 ;; esac; return 1; }
# the organization's paths too: the last part installs one for a moment (the test refuses to start when one is there)
cleanup() { rm -rf /var/lib/kohai-public /var/backups/kohai-public /etc/kohai-public /usr/local/bin/kohai-public /var/lib/kohai /var/backups/kohai /etc/kohai /usr/local/bin/kohai "$W"; }
trap cleanup EXIT

# the copy the administrator would have unzipped (without the big files the test does not need)
(cd "$HERE" && tar cf - --exclude=web/app --exclude=.git --exclude=__pycache__ --exclude=tests . ) | (cd "$S" && tar xf -)

# ---- the stand-ins
cat > "$F/bin/docker" <<'FAKE'
#!/usr/bin/env bash
F="$(dirname "$(dirname "$(readlink -f "$0")")")"
printf '%s\n' "$*" >> "$F/calls"
if [ "$1" != compose ]; then
  case "$1" in version) echo 27.0.0 ;; ps) ;; *) ;; esac
  exit 0
fi
shift
while [ $# -gt 0 ]; do case "$1" in --profile|-p|-f) shift 2 ;; -*) shift ;; *) break ;; esac; done
cmd="${1:-}"; shift || true
case "$cmd" in
  version) echo "Docker Compose version v2.0-fake" ;;
  up) touch "$F/up"; if grep -q '^COMPOSE_FILE=.*acme' .env 2>/dev/null; then touch "$F/caddy"; else rm -f "$F/caddy"; fi ;;
  down) rm -f "$F/up" "$F/caddy" ;;
  ps) case " $* " in *" --services "*) [ -f "$F/up" ] && echo app; [ -f "$F/caddy" ] && echo caddy ;; esac ;;
  run) case " $* " in *" setup-code "*) echo "4821-7730" ;; *" has-data "*) echo no ;; *" model "*) echo off ;; esac ;;
  exec)
    case " $* " in
      *ACME_PY*) [ -f "$F/caddy" ] && [ -f "$F/cert" ] && { echo "Mar 10 10:00:00 2027 GMT"; exit 0; }; exit 1 ;;
      *" model "*) echo off ;;
    esac ;;
  logs) case " $* " in *caddy*) echo '{"level":"error","ts":1,"logger":"tls.obtain","msg":"will retry","error":"[net.example.org] Obtain: authorization failed: HTTP 400 urn:ietf:params:acme:error:dns - no valid A records found for net.example.org"}' ;; esac ;;
esac
exit 0
FAKE
# DNS: the file names -> addresses decides
cat > "$F/bin/getent" <<'FAKE'
#!/usr/bin/env bash
F="$(dirname "$(dirname "$(readlink -f "$0")")")"
if [ "$1" = ahostsv4 ]; then a="$(sed -n "s/^$2 //p" "$F/dns" 2>/dev/null)"; [ -n "$a" ] || exit 2; for x in $a; do echo "$x STREAM $2"; done; exit 0; fi
exec /usr/bin/getent "$@"
FAKE
# the ports of this machine: the file busy lists the taken ones
cat > "$F/bin/ss" <<'FAKE'
#!/usr/bin/env bash
F="$(dirname "$(dirname "$(readlink -f "$0")")")"
p="$(printf '%s' "$*" | sed -n 's/.*sport = :\([0-9]*\).*/\1/p')"
grep -qx "$p" "$F/busy" 2>/dev/null && echo "LISTEN 0 511 0.0.0.0:$p 0.0.0.0:* users:((\"nginx\",pid=812,fd=6))"
exit 0
FAKE
# the address the internet sees, and nothing else from the network
cat > "$F/bin/curl" <<'FAKE'
#!/usr/bin/env bash
F="$(dirname "$(dirname "$(readlink -f "$0")")")"
case "$*" in *ipify*|*icanhazip*|*checkip*) cat "$F/pubip" 2>/dev/null; exit 0 ;; esac
exit 22
FAKE
for s in systemctl timedatectl apt-get; do printf '#!/usr/bin/env bash\nexit 0\n' > "$F/bin/$s"; done
chmod +x "$F/bin"/*
export PATH="$F/bin:$PATH" KOHAI_NO_MDNS=1 KOHAI_MODEL=off KOHAI_PULL_WAIT=0 TERM=dumb
MYIP="$(hostname -I 2>/dev/null | awk '{print $1}')"; MYIP="${MYIP:-127.0.0.1}"
echo "203.0.113.20" > "$F/pubip"; echo "net.example.org 203.0.113.20" > "$F/dns"; : > "$F/busy"; touch "$F/cert"
envv() { sed -n "s/^$1=//p" "$S/.env" | head -1; }
calls() { cat "$F/calls" 2>/dev/null; }
cd "$S" || exit 2

echo "1. a first install of a public network with the public certificate"
out="$(./install.sh --public --domain net.example.org --cert-public --acme-email admin@example.org 2>&1)"; rc=$?
[ $rc = 0 ] && ok "install.sh finished" || no "install.sh stopped ($rc)" "$out"
[ "$(envv KOHAI_ACME)" = 1 ] && [ "$(envv KOHAI_ACME_EMAIL)" = admin@example.org ] && ok ".env: the public certificate is on, with the contact" || no ".env: KOHAI_ACME=$(envv KOHAI_ACME) email=$(envv KOHAI_ACME_EMAIL)"
[ "$(envv COMPOSE_FILE)" = "docker-compose.yml:docker-compose.acme.yml" ] && ok ".env: both compose files" || no "COMPOSE_FILE=$(envv COMPOSE_FILE)"
[ "$(envv KOHAI_URL)" = "https://net.example.org" ] && ok "the address people open has no port: https://net.example.org" || no "KOHAI_URL=$(envv KOHAI_URL)"
[ "$(envv KOHAI_PROXY_IPS)" = "10.253.77.0/29" ] && [ "$(envv KOHAI_PUBLIC_PORT)" = 443 ] && ok "Kohai takes the person's address from the proxy's network only" || no "KOHAI_PROXY_IPS=$(envv KOHAI_PROXY_IPS) port=$(envv KOHAI_PUBLIC_PORT)"
CF=/var/lib/kohai-public/acme/Caddyfile
[ -f "$CF" ] && grep -q '^net.example.org {' "$CF" && grep -q 'email admin@example.org' "$CF" && grep -q 'curves x25519mlkem768$' "$CF" && ok "the proxy's settings were written for the name" || no "the proxy's settings" "$(cat "$CF" 2>&1)"
[ -f /var/lib/kohai-public/tls/ca.pem ] && [ -f /var/lib/kohai-public/tls/.local ] && ok "Kohai's own certificate is the local one, with its root" || no "the local root is missing"
has "$out" "DNS: net.example.org points to this machine" && ok "it said the DNS record is right" || no "no line about DNS" "$out"
has "$out" "Ports 80 and 443 are free" && ok "it said both ports are free" || no "no line about the ports" "$out"
has "$out" "From Let's Encrypt" && has "$out" "10.03.2027" && ok "the closing note shows the certificate and its end date" || no "the closing note" "$out"
has "$out" "Setup code" && ok "the setup code for the browser is shown" || no "no setup code" "$out"
calls | grep -q 'compose pull -q caddy' && ok "the proxy's image was pulled" || no "the proxy's image was not pulled"
calls | grep -q 'proxy-zip' && no "the files of an outside proxy were made (not needed here)" || ok "no files for an outside proxy were made"
if command -v caddy >/dev/null; then
  sed "s|/kohai-ca.pem|/var/lib/kohai-public/tls/ca.pem|" "$CF" > "$W/Caddyfile"
  v="$(XDG_DATA_HOME="$W/cd" XDG_CONFIG_HOME="$W/cc" caddy validate --config "$W/Caddyfile" --adapter caddyfile 2>&1)" && ok "the real caddy accepts the settings" || no "the real caddy refuses the settings" "$v"
fi
if [ -n "$REAL_DOCKER" ] && "$REAL_DOCKER" compose version >/dev/null 2>&1; then
  cfg="$("$REAL_DOCKER" compose config 2>&1)" && ok "the real docker compose reads both files" || no "docker compose config" "$cfg"
  has "$cfg" "caddy:2.11-alpine" && has "$cfg" "10.253.77.0/29" && has "$cfg" 'published: "443"' && has "$cfg" 'published: "80"' && ok "the merged file has the proxy on 80 and 443 and the shared network" || no "the merged compose file" "$(printf '%s' "$cfg" | grep -n 'caddy\|published\|subnet')"
  printf '%s' "$cfg" | awk '/^  app:/{a=1} /^  caddy:/{a=0} a' | grep -q 'edge:' && ok "Kohai is on the proxy's network too" || no "Kohai is not on the proxy's network"
fi

echo "2. running it again with no options (an update, a repair) keeps it"
: > "$F/calls"
out="$(./install.sh 2>&1)"; rc=$?
[ $rc = 0 ] && [ "$(envv KOHAI_ACME)" = 1 ] && [ "$(envv KOHAI_URL)" = "https://net.example.org" ] && [ "$(envv KOHAI_ACME_EMAIL)" = admin@example.org ] && ok "still the public certificate, the same address and contact" || no "after a second run ($rc): ACME=$(envv KOHAI_ACME) URL=$(envv KOHAI_URL)" "$out"
calls | grep -q 'force-recreate caddy' && no "the proxy was started again although nothing changed" || ok "the proxy was left running (nothing changed)"
[ ! -e /etc/kohai ] && ok "the organization's kept settings in /etc/kohai were not touched (the run had no --public)" || no "/etc/kohai was written by a run in the public network's folder"

echo "3. the commands"
K=/usr/local/bin/kohai-public
out="$($K cert 2>&1)"; has "$out" "Let's Encrypt" && has "$out" "Mar 10" && ok "cert: public, with its end date" || no "kohai-public cert" "$out"
out="$($K proxy 2>&1)"; has "$out" "built in" && ok "proxy: the built-in one" || no "kohai-public proxy" "$out"
out="$($K proxy files 2>&1)"; has "$out" "needs no files" && ok "proxy files: not needed" || no "kohai-public proxy files" "$out"
out="$($K cert root 2>&1)"; has "$out" "already trust it" && ok "cert root: nothing to install" || no "kohai-public cert root" "$out"
out="$($K address 2>&1)"; has "$out" "https://net.example.org" && has "$out" "Let's Encrypt" && ok "address: the name, and the kind of certificate" || no "kohai-public address" "$out"
out="$($K check 2>&1)"; has "$out" "the proxy of the public certificate runs" && has "$out" "good until 10.03.2027" && ok "check: the proxy runs and the certificate is good" || no "kohai-public check" "$out"
out="$($K help 2>&1)"; has "$out" "cert public" && ok "help lists cert public" || no "help" "$out"
out="$($K proxy 10.0.0.5 2>&1)"; rc=$?; [ $rc != 0 ] && has "$out" "Choose one" && [ "$(envv KOHAI_ACME)" = 1 ] && ok "an outside proxy on top of it is refused, and nothing changed" || no "proxy ADDRESS ($rc)" "$out"
out="$($K proxy off 2>&1)"; rc=$?; [ $rc != 0 ] && has "$out" "cert local" && [ "$(envv KOHAI_ACME)" = 1 ] && ok "proxy off points to cert local, and nothing changed" || no "proxy off ($rc)" "$out"
openssl req -x509 -newkey rsa:2048 -nodes -keyout "$W/o.key" -out "$W/o.pem" -subj /CN=net.example.org -days 2 >/dev/null 2>&1
out="$($K cert "$W/o.pem" "$W/o.key" 2>&1)"; rc=$?; [ $rc != 0 ] && has "$out" "cert local" && [ ! -f /var/lib/kohai-public/tls/.org ] && ok "the organization's certificate on top of it is refused, and nothing changed" || no "cert FILE KEY ($rc)" "$out"
out="$($K cert public not-an-email 2>&1)"; rc=$?; [ $rc != 0 ] && has "$out" "Not an email" && ok "a contact that is not an email is refused" || no "cert public not-an-email ($rc)" "$out"

echo "4. another name"
echo "other.example.org 203.0.113.20" >> "$F/dns"; : > "$F/calls"
out="$($K domain other.example.org 2>&1)"; rc=$?
[ $rc = 0 ] && grep -q '^other.example.org {' "$CF" && grep -q 'tls_server_name other.example.org' "$CF" && [ "$(envv KOHAI_URL)" = "https://other.example.org" ] && ok "the proxy's settings and the address follow the new name" || no "domain ($rc)" "$out"
calls | grep -q 'force-recreate caddy' && ok "the proxy was started again to read them" || no "the proxy was not started again"
openssl x509 -noout -ext subjectAltName -in /var/lib/kohai-public/tls/cert.pem 2>/dev/null | grep -q 'DNS:other.example.org' && ok "Kohai's own certificate covers the new name (the proxy checks it)" || no "the inner certificate does not cover the new name"

echo "5. what can go wrong"
rm -f "$F/cert"
out="$(./install.sh 2>&1)"; rc=$?
[ $rc = 0 ] && has "$out" "has not given it yet" && has "$out" "no valid A records" && ok "no certificate after a minute: the install still finishes, and says why" || no "a late certificate ($rc)" "$out"
out="$($K cert 2>&1)"; has "$out" "not given yet" && has "$out" "no valid A records" && ok "cert: not given yet, with the proxy's reason" || no "kohai-public cert" "$out"
out="$($K check 2>&1)"; rc=$?; [ $rc != 0 ] && has "$out" "has not given a certificate" && ok "check fails and says so" || no "check ($rc)" "$out"
touch "$F/cert"
sed -i '/^other.example.org /d' "$F/dns"
out="$(./install.sh 2>&1)"; rc=$?
[ $rc = 0 ] && has "$out" "there is no record for other.example.org" && has "$out" "203.0.113.20" && ok "no DNS record: a warning with the address to point it to, not a stop" || no "no DNS record ($rc)" "$out"
echo "other.example.org 198.51.100.7" >> "$F/dns"
out="$(./install.sh 2>&1)"; rc=$?
[ $rc = 0 ] && has "$out" "points to 198.51.100.7" && ok "a record to another address: a warning that names both" || no "DNS elsewhere ($rc)" "$out"
sed -i 's/^other.example.org .*/other.example.org 203.0.113.20/' "$F/dns"
# ports taken, on a machine where the proxy is not running yet
$K cert local >/dev/null 2>&1
[ "$(envv KOHAI_ACME)" = 0 ] && [ "$(envv COMPOSE_FILE)" = docker-compose.yml ] && [ -z "$(envv KOHAI_PROXY_IPS)" ] && [ "$(envv KOHAI_URL)" = "https://other.example.org:8453" ] && ok "cert local: off, one compose file, no proxy, the address with Kohai's own port" || no "cert local: ACME=$(envv KOHAI_ACME) FILE=$(envv COMPOSE_FILE) PROXY=$(envv KOHAI_PROXY_IPS) URL=$(envv KOHAI_URL)"
calls | grep -q 'up -d --remove-orphans' && [ ! -f "$F/caddy" ] && ok "the proxy's container is gone" || no "the proxy's container is still there"
[ -d /var/lib/kohai-public/acme/data ] && ok "what Let's Encrypt gave is kept on the disk" || no "the kept certificate folder is gone"
echo 80 > "$F/busy"
out="$($K cert public 2>&1)"; rc=$?
[ $rc != 0 ] && has "$out" "Port 80" && has "$out" "nginx" && [ "$(envv KOHAI_ACME)" = 0 ] && ok "port 80 taken: it stops, names who holds it, and nothing changed" || no "a taken port ($rc)" "$out"
: > "$F/busy"
out="$($K cert public 2>&1)"; rc=$?
[ $rc = 0 ] && [ "$(envv KOHAI_ACME)" = 1 ] && [ "$(envv KOHAI_URL)" = "https://other.example.org" ] && ok "cert public: on again" || no "cert public ($rc)" "$out"
# an outside proxy first, then the public certificate: one of the two
$K cert local >/dev/null 2>&1
$K proxy 10.0.0.5 >/dev/null 2>&1
out="$($K cert public 2>&1)"; rc=$?
[ $rc != 0 ] && has "$out" "Choose one" && [ "$(envv KOHAI_PROXY_IPS)" = 10.0.0.5 ] && ok "with an outside proxy in front it is refused, and the outside proxy stays" || no "cert public over an outside proxy ($rc)" "$out"

echo "6. without a name, and with --http"
rm -rf /var/lib/kohai-public /etc/kohai-public "$S/.env"
out="$(./install.sh --public --cert-public 2>&1)"; rc=$?
[ $rc != 0 ] && has "$out" "needs a name" && [ ! -f "$S/.env" ] && ok "no name: it stops before anything is written" || no "no name ($rc)" "$out"
out="$(./install.sh --public --domain net.example.org --cert-public --http 2>&1)"; rc=$?
[ $rc != 0 ] && has "$out" "do not go together" && ok "--http with it is refused" || no "--http ($rc)" "$out"
out="$(./install.sh --public --domain net.example.org --cert-public --acme-email nope 2>&1)"; rc=$?
[ $rc != 0 ] && has "$out" "acme-email" && ok "a bad contact address is refused" || no "bad --acme-email ($rc)" "$out"

echo "7. the questions of a first install in a terminal"
if command -v script >/dev/null; then
  rm -rf /var/lib/kohai-public /etc/kohai-public /usr/local/bin/kohai-public "$S/.env"; echo "net.example.org 203.0.113.20" > "$F/dns"; : > "$F/busy"; touch "$F/cert"
  # 3: a public network; the name; y: the public certificate; the contact
  out="$(printf '3\nnet.example.org\ny\nadmin@example.org\n' | TERM=xterm script -qec "./install.sh" /dev/null 2>&1 | tr -d '\r')"; rc=$?
  has "$out" "A free certificate from Let's Encrypt" && has "$out" "Ports 80 and 443 of this machine open from the internet" && ok "it asks about the public certificate and says what it needs" || no "the question is missing ($rc)" "$out"
  [ "$(envv KOHAI_KIND)" = public ] && [ "$(envv KOHAI_ACME)" = 1 ] && [ "$(envv KOHAI_DOMAIN)" = net.example.org ] && [ "$(envv KOHAI_ACME_EMAIL)" = admin@example.org ] && ok "the answers were taken: a public network, the name, the certificate, the contact" || no "after the questions: KIND=$(envv KOHAI_KIND) ACME=$(envv KOHAI_ACME) DOMAIN=$(envv KOHAI_DOMAIN) EMAIL=$(envv KOHAI_ACME_EMAIL)" "$out"
  rm -rf /var/lib/kohai-public /etc/kohai-public /usr/local/bin/kohai-public "$S/.env"
  out="$(printf '3\nnet.example.org\nn\n' | TERM=xterm script -qec "./install.sh" /dev/null 2>&1 | tr -d '\r')"
  [ "$(envv KOHAI_ACME)" = 0 ] && [ "$(envv KOHAI_URL)" = "https://net.example.org:8453" ] && ok "answering no: the certificate made here, on Kohai's own port" || no "after answering no: ACME=$(envv KOHAI_ACME) URL=$(envv KOHAI_URL)" "$out"
  rm -rf /var/lib/kohai-public /etc/kohai-public /usr/local/bin/kohai-public "$S/.env"
  if [ ! -e /var/lib/kohai ] && [ ! -e /etc/kohai ]; then
    out="$(printf '1\nkb.example.org\n' | TERM=xterm script -qec "./install.sh" /dev/null 2>&1 | tr -d '\r')"
    has "$out" "Kohai is running" && ! has "$out" "Let's Encrypt" && ok "an organization is not asked (the option is still there: --cert-public)" || no "an organization's first install" "$out"
    rm -rf /var/lib/kohai /etc/kohai /usr/local/bin/kohai /var/backups/kohai
  fi
else
  echo "  --   no 'script' command here: the questions were not tried"
fi

echo; echo "checks $n, bad $bad"
[ "$bad" = 0 ]
