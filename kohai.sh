#!/usr/bin/env bash
# Kohai: one short command for everything on the server. install.sh links it as
#   kohai          (an organization)
#   kohai-public   (a public network installed with --public, from its own folder)
# Run "kohai help" for the list. Each command runs once and returns; nothing waits for long.
set -euo pipefail
SELF="$(readlink -f "$0")"
DIR="$(dirname "$SELF")"
NAME="$(basename "$0")"
if [ "${1:-}" = "--as" ]; then NAME="$2"; shift 2; fi  # the name it was called by, kept across sudo
if [ "$(id -u)" -ne 0 ]; then exec sudo "$SELF" --as "$NAME" "$@"; fi
# -y / --yes anywhere: reinstall and purge go on without typing the word (for scripts)
YES=0; ARGV=()
for a in "$@"; do case "$a" in -y|--yes) YES=1 ;; *) ARGV+=("$a") ;; esac; done
set -- "${ARGV[@]+"${ARGV[@]}"}"
cd "$DIR"
# shellcheck source=ui.sh
. ./ui.sh
# shellcheck source=acme.sh
. ./acme.sh

# .env of this folder, or the copy install.sh keeps in /etc when the folder was replaced by a new version
ENV_KEEP="/etc/$([ "$NAME" = kohai-public ] && echo kohai-public || echo kohai)/kohai.env"
# no settings anywhere: empty, not a silent stop (set -e with pipefail ended the command with exit 2)
env_get() { local f=.env; [ -f "$f" ] || f="$ENV_KEEP"; [ -f "$f" ] || return 0; sed -n "s/^$1=//p" "$f" 2>/dev/null | head -1; }
# a new version unzipped into a fresh folder: docker compose needs .env here, so the kept copy comes back first
if [ ! -f .env ] && [ -f "$ENV_KEEP" ]; then cp "$ENV_KEEP" .env; chmod 600 .env; fi
KIND="$(env_get KOHAI_KIND)"; KIND="${KIND:-org}"
# called as kohai-public with no settings left (purge after the folder was replaced): still the public network
[ "$NAME" = kohai-public ] && KIND=public
SFX=""; [ "$KIND" = public ] && SFX="-public"
[ "$NAME" = "kohai.sh" ] && { NAME=kohai; [ "$KIND" = public ] && NAME=kohai-public; }
DATA="$(env_get DATA_DIR)"; DATA="${DATA:-/var/lib/kohai$SFX}"
BACKUPS="$(env_get BACKUP_DIR)"; BACKUPS="${BACKUPS:-/var/backups/kohai$SFX}"
PORT="$(env_get PORT)"; PORT="${PORT:-8443}"
URL="$(env_get KOHAI_URL)"
HTTPS="$(env_get KOHAI_HTTPS)"; SCHEME=https; [ "$HTTPS" = "0" ] && SCHEME=http
ACME="$(env_get KOHAI_ACME)"   # 1: the certificate people see is the public one (Let's Encrypt), through the built-in proxy
VER="$(sed -n 's/^VERSION = "\(.*\)".*/\1/p' app/version.py 2>/dev/null)"
case "$DATA" in /var/lib/kohai|/var/lib/kohai-public) ;; *) echo "Unexpected data folder in .env: $DATA"; exit 1 ;; esac
case "$DIR" in /|/root|/home) echo "Unexpected folder: $DIR"; exit 1 ;; esac
# a home folder itself (/home/NAME) is never the install folder: purge would delete it
[ "$(dirname "$DIR")" != /home ] || { echo "Unexpected folder: $DIR"; exit 1; }
dc() { docker compose "$@"; }
export KOHAI_FROM_CLI=1  # install.sh run from here: the next step (the proxy files) follows by itself
# asked from inside the container: the server takes only a post-quantum key exchange, which the host's curl may not
# offer (Ubuntu 24.04 has OpenSSL 3.0)
alive() { timeout 10 docker compose exec -T app python -c "import ssl,urllib.request;urllib.request.urlopen('$SCHEME://127.0.0.1:8080/api/health',timeout=4,context=ssl._create_unverified_context())" </dev/null >/dev/null 2>&1; }
confirm() { printf '\n  %s!%s %s\n' "$C_Y" "$C_OFF" "$(wrap 4 "$1")"; [ "$YES" = 1 ] && return 0
            [ "$(ask "Type \"$2\" to go on:" "")" = "$2" ] || { note "Nothing was changed."; exit 1; }; }

help() {
  show_logo "$VER" "$([ "$KIND" = public ] && echo "Public network" || echo "Organization") in $DIR"
  local c; while IFS='|' read -r c d; do
    if [ -z "$c" ]; then echo; elif [ "$c" = "#" ]; then printf '  %s%s%s\n' "$C_W" "$d" "$C_OFF"
    else printf '    %s%-28s%s %s\n' "$C_B" "$NAME $c" "$C_OFF" "$(wrap 33 "$d")"; fi
  done <<EOF

#|Every day
status|is it running, the address, the version, the last backup
check|a short health check: server, certificate, disk, data folder, language model, backups
address|the address to open, and the certificate fingerprint
logs [N]|the last N lines of the server log (100 by default)
logs proxy [N]|the same for the proxy of the public certificate
start|start the server
stop|stop it
restart|stop and start again

#|Backups
backup|a backup now
backups|the backups that exist
restore FILE|put a backup back, by name or path (backs up first)
verify|check that the signed activity log was not changed
backup-dir [FOLDER]|where backups go: show it, or change it

#|Name, port and certificate
domain [NAME]|the name people open: show it, or change it (links, emails, certificate)
port [N]|the server's port: show it, or change it
cert|the certificate: for which names, until when, its fingerprint
cert root|the local root certificate into your home folder, to install on computers
cert request [NAME]|a certificate request for the organization's authority (AD CS): prints it to paste, keeps the key here
cert FILE|the certificate that came back for that request (.cer or .crt, Base64 or DER)
cert FILE KEY|the organization's own certificate and its key, made elsewhere
cert public [EMAIL]|a free public certificate from Let's Encrypt, renewed by itself. Needs the name's DNS record to this machine, and ports 80 and 443 open from the internet
cert local|back to the local certificate, from the organization's or the public one (its root is kept, so devices that trust it still do)

#|A proxy in front (nginx, Nginx Proxy Manager)
proxy|is there one, and where
proxy ADDRESS [PORT]|put one in front (port 443 by default; several addresses with commas), and make its files
proxy files|its files again: ~/kohai-proxy.zip (after a new certificate, this runs by itself)
proxy off|no proxy: back to the server's own port

#|Maintenance
update|download the newest release from GitHub and install it, also when the version is the same
repair|run the install again with the same settings: renews a local certificate, fixes the data folder
version|the installed version
reset-admin|a new temporary password for the first administrator
setup-code|the code for the setup wizard, before setup is done
app FILE|put the Android app file on the server: the /app link and the app button on the site offer it
reinstall [-y|--yes]|backup, empty data, and the setup wizard again (-y: without typing the word)
purge [-y|--yes]|remove everything: containers, data, backups (--keep-backups keeps them), settings, this folder, this command
EOF
  echo
}

last_backup() { ls -1t "$BACKUPS"/kohai-*.zip "$BACKUPS"/kohai-*.kbak 2>/dev/null | head -1 || true; }

proxy_files() {
  # the ZIP is made by the server itself (app/tlsadmin.py), the same one the settings page gives
  local U H OUT
  U="${SUDO_USER:-root}"; H="$(getent passwd "$U" | cut -d: -f6)"; H="${H:-/root}"; OUT="$H/kohai-proxy.zip"
  umask 077
  # in the running server, or in a fresh one when it is down (it failed exactly when needed most)
  local how="exec"; dc ps --status running --services 2>/dev/null | grep -qx app || how="run --rm"
  if ! dc $how -T app python -m app.cli proxy-zip > "$OUT.part" 2>"$OUT.err"; then
    case "$(cat "$OUT.err")" in
      *tls.noDomain*) echo "The proxy files need a name for the server first, for example: $NAME domain kb.example.com" ;;
      *tls.noHttps*) echo "The proxy files need HTTPS on Kohai (it was installed with --http)." ;;
      *) cat "$OUT.err" ;;
    esac
    rm -f "$OUT.part" "$OUT.err"; return 1
  fi
  rm -f "$OUT.err"; mv "$OUT.part" "$OUT"; chown "$U": "$OUT" 2>/dev/null || true; chmod 600 "$OUT"
  ok "The proxy files: $OUT"
  note "It holds the certificate's key. Copy it to the proxy machine and delete it here afterwards. It can also be downloaded in the site's settings."
  note "Plain nginx: on its machine, unzip -q ~/kohai-proxy.zip -d ~ && cd ~/kohai-proxy && sudo ./setup.sh"
  note "Nginx Proxy Manager: no script. The steps and the values are in NPM.txt inside the ZIP."
}

case "${1:-help}" in
  help|-h|--help) help ;;
  version) echo "$VER" ;;
  status)
    printf '\n  %sKohai %s%s, %s\n\n' "$C_W" "$VER" "$C_OFF" "$([ "$KIND" = public ] && echo "public network" || echo organization)"
    if alive; then kv "Server" "${C_G}running${C_OFF}"; else kv "Server" "${C_R}not answering${C_OFF}" "$NAME logs shows why"; fi
    kv "Address" "${URL:-$SCHEME://<this machine>:$PORT}"
    b="$(last_backup)"; if [ -n "$b" ]; then kv "Last backup" "$(basename "$b"), $(date -r "$b" '+%d.%m.%Y %H:%M')"; else kv "Last backup" "none yet"; fi
    kv "Folder" "$DIR"; kv "Data" "$DATA"
    dc ps --format '{{.Service}}|{{.Status}}' 2>/dev/null | while IFS='|' read -r a b; do kv "$a" "$b"; done || true
    echo ;;
  check)
    bad=0
    echo; no() { printf '  %s✘%s %s\n' "$C_R" "$C_OFF" "$(wrap 4 "$1")"; bad=1; }
    command -v docker >/dev/null && ok "Docker is installed" || no "Docker is missing"
    dc ps --status running --services 2>/dev/null | grep -qx app && ok "the container runs" || no "the container does not run ($NAME start)"
    alive && ok "the server answers on port $PORT" || no "no answer on port $PORT ($NAME logs)"
    if [ "$ACME" = 1 ]; then
      dc ps --status running --services 2>/dev/null | grep -qx caddy && ok "the proxy of the public certificate runs" || no "the proxy of the public certificate does not run ($NAME start)"
      u="$(acme_seen "$(env_get KOHAI_DOMAIN)" || true)"
      if [ -z "$u" ]; then no "Let's Encrypt has not given a certificate for $(env_get KOHAI_DOMAIN) ($NAME cert shows why)"
      elif [ "$(( ($(date -d "$u" +%s) - $(date +%s)) / 86400 ))" -ge 14 ]; then ok "the public certificate is good until $(date -d "$u" '+%d.%m.%Y') and renews by itself"
      else no "the public certificate ends on $(date -d "$u" '+%d.%m.%Y') and was not renewed ($NAME cert shows why)"; fi
    elif [ "$SCHEME" = https ] && [ -f "$DATA/tls/cert.pem" ]; then
      openssl x509 -checkend 2592000 -noout -in "$DATA/tls/cert.pem" >/dev/null 2>&1 \
        && ok "the certificate is good for 30 days or more" || no "the certificate ends within 30 days ($NAME repair renews a local one, $NAME cert FILE KEY puts in a new one)"
    fi
    free="$(df -Pm "$DATA" | awk 'NR==2{print $4}')"
    [ "${free:-0}" -gt 1024 ] && ok "free disk: ${free} MB" || no "free disk is low: ${free} MB"
    [ "$(stat -c %u "$DATA" 2>/dev/null)" = "10001" ] && ok "the data folder belongs to the server user" || no "the data folder owner changed ($NAME repair fixes it)"
    # the server answers "ready <name>", "error" or "off" ("ready bge-m3" did not match "ready" and was shown as not installed)
    # at most 30 seconds, and nothing read from the keyboard: this line held the whole check on a machine short of memory
    m="$(timeout -k 5 30 docker compose exec -T app python -m app.cli model </dev/null 2>/dev/null | tr -d '\r' || echo slow)"
    case "$m" in
      ready*) ok "the language model works (${m#ready }): search by meaning and written answers" ;;
      *slow) warn "the language model did not answer within 30 seconds. The site works; search by meaning may be slow ($NAME logs)" ;;
      error) no "the language model did not load ($NAME repair downloads it again)" ;;
      *) ok "search and written answers work by words (the language model is not installed)" ;;
    esac
    b="$(last_backup)"
    if [ -n "$b" ] && [ "$(( ($(date +%s) - $(date -r "$b" +%s)) / 86400 ))" -le 8 ]; then ok "a backup from the last 8 days"
    else no "no backup in the last 8 days ($NAME backup)"; fi
    echo; exit $bad ;;
  address)
    echo "${URL:-$SCHEME://<this machine>:$PORT}"
    if [ "$ACME" = 1 ]; then echo "Certificate: public, from Let's Encrypt"
    elif [ -f "$DATA/tls/cert.pem" ]; then echo "Certificate: $(openssl x509 -noout -fingerprint -sha256 -in "$DATA/tls/cert.pem" | cut -d= -f2)"; fi ;;
  logs) if [ "${2:-}" = proxy ]; then dc logs --no-color --tail "${3:-100}" caddy; else dc logs --no-color --tail "${2:-100}" app; fi ;;
  start) dc up -d >/dev/null 2>&1 && ok "Started." || die "Docker did not start it. The reason: $NAME logs" ;;
  stop) dc stop >/dev/null 2>&1 && ok "Stopped." || die "Docker did not stop it." ;;
  # a new container, so a setting changed in .env (limits, syslog...) takes effect
  restart) dc up -d --force-recreate app >/dev/null 2>&1 && ok "Restarted." || die "Docker did not start it again. The reason: $NAME logs" ;;
  backup) ./backup.sh now ;;
  backups) ./backup.sh list ;;
  restore) [ -n "${2:-}" ] || { echo "Which file? $NAME backups"; exit 1; }; ./backup.sh restore "$2" ;;
  verify) ./backup.sh verify ;;
  update) ./update.sh ;;
  reset-admin)
    # straight in the server, without the whole install (it built, backed up and restarted again, and looked
    # like it ran on and on). The new password works at once; nothing restarts.
    how="exec"; dc ps --status running --services 2>/dev/null | grep -qx app || how="run --rm"
    out="$(dc $how -T app python -m app.cli reset-admin 2>/dev/null | tr -d "\r" | tail -1 || true)"
    case "$out" in
      pending) echo "Setup in the browser was not finished yet, so there is no administrator to reset. The setup code: $NAME setup-code"; exit 1 ;;
      *" "*) ok "A new temporary password for the administrator"
             kv "Administrator" "${out%% *}, temporary password ${C_W}${out#* }${C_OFF}" "A new password is chosen at the first sign-in. The temporary one works for 72 hours." ;;
      *) echo "The server did not answer. $NAME logs shows why."; exit 1 ;;
    esac ;;
  repair) ./install.sh ;;
  setup-code)
    SC="$(dc run --rm -T app python -m app.cli setup-code 2>/dev/null | tr -d '\r')"
    [ -n "$SC" ] || { echo "The server did not answer. $NAME logs shows why."; exit 1; }
    if [ "$SC" = "done" ]; then echo "Setup is already done, so there is no setup code anymore. A new password for the administrator: $NAME reset-admin"
    else printf '%s\n' "$SC"; fi ;;
  app)
    # the Android app's file, served at /kohai.apk and offered on the /app page
    f="${2:-}"; [ -n "$f" ] || { echo "Usage: $NAME app FILE.apk"; exit 1; }
    # a path that is not there: say so, and show the APK files that are ("Usage" hid a wrong file name)
    [ -f "$f" ] || { echo "File not found: $f"; H="$(getent passwd "${SUDO_USER:-root}" | cut -d: -f6)"
                     ls -1 "${H:-/root}"/*.apk 2>/dev/null | sed 's/^/  found: /'; exit 1; }
    case "$(head -c 2 "$f")" in PK) ;; *) echo "This is not an APK file: $f"; exit 1 ;; esac
    # an app signed with another key than Kohai's (a fork, or the person's own build): allowed, and said
    if ! python3 tools/apkcert.py "$f" "${KOHAI_APK_CERT:-7dc26c92576fd41e0430aa9552db73bb8a5920aabce206679877c9480ca74a13}" 2>/dev/null; then
      warn "This app is not signed with Kohai's certificate ($(python3 tools/apkcert.py "$f" 2>&1 | head -1)). It is offered as it is."
    fi
    mkdir -p "$DATA/app" && cp "$f" "$DATA/app/kohai.apk" && chmod 644 "$DATA/app/kohai.apk"
    echo "The app file is on the server. The /app link (in the welcome email) and the app button on the site offer the download." ;;
  proxy)
    # one command for the proxy (everything done in the CLI, one fitting command each, automatic)
    case "${2:-}" in
      "") PX="$(env_get KOHAI_PROXY_IPS)"
          if [ "$ACME" = 1 ]; then kv "Proxy" "built in, for the public certificate (Let's Encrypt), ports 80 and 443" "$NAME cert shows the certificate, $NAME cert local goes back to the server's own port"
          elif [ -n "$PX" ]; then kv "Proxy" "$PX, port $(env_get KOHAI_PUBLIC_PORT)" "$NAME proxy files makes its files again, $NAME proxy off goes back"
          else kv "Proxy" "none" "$NAME proxy ADDRESS [PORT] puts one in front, 443 by default"; fi ;;
      files) [ "$ACME" = 1 ] && { echo "The proxy is the built-in one and holds its own certificate: it needs no files."; exit 0; }
             proxy_files ;;
      off) ./install.sh --no-proxy ;;
      *) for a in $(echo "$2" | tr ',' ' '); do
           python3 -c 'import ipaddress,sys; ipaddress.ip_network(sys.argv[1], strict=False)' "$a" 2>/dev/null || { echo "Not an address: $a. Usage: $NAME proxy ADDRESS[,ADDRESS] [PORT] | files | off"; exit 1; }
         done
         [ -n "$(env_get KOHAI_DOMAIN)" ] || { echo "A proxy needs a name for the server first (the name people open), for example: $NAME domain kb.example.com"; exit 1; }
         ./install.sh --proxy "$2" ${3:+--proxy-port "$3"} ;;  # install.sh makes the proxy files in the same run
    esac ;;
  domain)
    [ -n "${2:-}" ] || { kv "Name" "$(env_get KOHAI_DOMAIN)" "$NAME domain NAME changes it (DNS, links, certificate)"; exit 0; }
    ./install.sh --domain "$2" ;;  # a proxy gets the renamed certificate by itself (install.sh)
  port)
    [ -n "${2:-}" ] || { kv "Port" "$PORT" "$NAME port N changes it"; exit 0; }
    { printf '%s' "$2" | grep -Eq '^[0-9]{1,5}$' && [ "$2" -ge 1 ] && [ "$2" -le 65535 ]; } || { echo "A port from 1 to 65535. Usage: $NAME port 8443"; exit 1; }
    ./install.sh --port "$2" ;;
  cert)
    case "${2:-}" in
      "") [ -f "$DATA/tls/cert.pem" ] || { echo "No certificate (installed with --http)."; exit 1; }
          if [ "$ACME" = 1 ]; then
            D="$(env_get KOHAI_DOMAIN)"; u="$(acme_seen "$D" || true)"
            kv "For" "$D"
            kv "Kind" "public, from Let's Encrypt, renewed by itself"
            if [ -n "$u" ]; then kv "Until" "$u"
            else
              kv "Until" "${C_Y}not given yet${C_OFF}" "The proxy goes on trying by itself. Usual reasons: no DNS record for $D to this machine, or port 80 does not reach it from the internet."
              case "$(acme_dns_state "$D" "$(hostname -I 2>/dev/null)" "$(acme_public_ip)")" in
                ok*) kv "DNS" "$D points to this machine" ;;
                none) kv "DNS" "${C_Y}no record for $D${C_OFF}" ;;
                *) kv "DNS" "${C_Y}$D points elsewhere${C_OFF}" "$(acme_resolve "$D" | tr '\n' ' ')" ;;
              esac
              acme_why
            fi
            kv "Inside" "between the proxy and Kohai: the local certificate, until $(openssl x509 -noout -enddate -in "$DATA/tls/cert.pem" | cut -d= -f2)" "$NAME cert local goes back to it for everyone"
            exit 0
          fi
          kv "For" "$(openssl x509 -noout -ext subjectAltName -in "$DATA/tls/cert.pem" 2>/dev/null | tail -1 | sed 's/^ *//')"
          kv "Until" "$(openssl x509 -noout -enddate -in "$DATA/tls/cert.pem" | cut -d= -f2)"
          kv "Kind" "$([ -f "$DATA/tls/.org" ] && echo "the organization's" || echo "local, signed by Kohai's own root")"
          kv "Fingerprint" "$(openssl x509 -noout -fingerprint -sha256 -in "$DATA/tls/cert.pem" | cut -d= -f2)" ;;
      local)
          [ -f "$DATA/tls/.org" ] || [ "$ACME" = 1 ] || { echo "The certificate is already the local one."; exit 0; }
          ./install.sh --cert-local ;;
      public)
          # one certificate at a time, the same place as the other kinds (cert FILE KEY, cert local)
          [ -n "$(env_get KOHAI_DOMAIN)" ] || { echo "The public certificate needs a name for the server first, with a DNS record to this machine: $NAME domain kb.example.com"; exit 1; }
          acme_valid_email "${3:-}" || { echo "Not an email address: $3. Usage: $NAME cert public [you@example.com]"; exit 1; }
          if [ -n "${3:-}" ]; then ./install.sh --cert-public --acme-email "$3"; else ./install.sh --cert-public; fi ;;
      root)
          [ "$ACME" = 1 ] && { echo "The certificate is the public one: browsers and phones already trust it, and no root is installed."; exit 0; }
          [ -f "$DATA/tls/ca.pem" ] && [ ! -f "$DATA/tls/.org" ] || { echo "There is no local root: the certificate is the organization's."; exit 1; }
          U="${SUDO_USER:-root}"; H="$(getent passwd "$U" | cut -d: -f6)"; H="${H:-/root}"
          # its own file name: the organization's and the public network's roots on one machine overwrote each other
          R="$H/$NAME-root.crt"
          cp "$DATA/tls/ca.pem" "$R"; chown "$U": "$R" 2>/dev/null || true; chmod 644 "$R"
          ok "The root certificate: $R ($(openssl x509 -noout -subject -nameopt multiline -in "$R" 2>/dev/null | sed -n 's/^ *commonName *= *//p'))"
          note "Install it on computers and phones that open Kohai without the app (Windows: double click, Trusted Root Certification Authorities)." ;;
      request)
          # the key never leaves this machine: it waits in the data folder until the certificate comes back
          D="$(env_get KOHAI_DOMAIN)"; D="${3:-$D}"
          [ -n "$D" ] || { echo "A certificate request needs a name for the server first, for example: $NAME domain kb.example.com (or: $NAME cert request kb.example.com)"; exit 1; }
          IP4="$(env_get KOHAI_HOSTS | tr ',' '\n' | grep -E '^[0-9]+(\.[0-9]+){3}$' | head -1 || true)"
          REQ="$DATA/tls/request"; mkdir -p "$REQ"; chmod 700 "$REQ"
          printf '[req]\nprompt=no\ndistinguished_name=dn\nreq_extensions=ext\n[dn]\nCN=%s\n[ext]\nsubjectAltName=DNS:%s%s\nextendedKeyUsage=serverAuth\n' \
            "$D" "$D" "${IP4:+,IP:$IP4}" > "$REQ/req.cnf"
          openssl req -new -newkey rsa:3072 -nodes -keyout "$REQ/key.pem" -out "$REQ/req.csr" -config "$REQ/req.cnf" 2>/dev/null
          chmod 600 "$REQ/key.pem"
          U="${SUDO_USER:-root}"; H="$(getent passwd "$U" | cut -d: -f6)"; H="${H:-/root}"
          cp "$REQ/req.csr" "$H/$NAME.csr"; chown "$U": "$H/$NAME.csr" 2>/dev/null || true  # its own name, like the root
          ok "A certificate request for $D${IP4:+ and $IP4} (also in $H/$NAME.csr)"
          echo; cat "$REQ/req.csr"; echo
          note "Paste all of it, the BEGIN and END lines too, in the authority's page (AD CS: Request a certificate, advanced, template Web Server). Download it as Base 64, put the file in your home folder and run: sudo $NAME cert ~/certnew.cer"
          note "The key stays in $REQ until then. Another request replaces it." ;;
      *) F="${2:-}"; K="${3:-}"
         [ -f "$F" ] || { echo "Usage: $NAME cert | cert public [EMAIL] | cert request | cert FILE | cert FILE KEY | cert root | cert local"; exit 1; }
         # the key of "cert request" when no key is given
         [ -n "$K" ] || { K="$DATA/tls/request/key.pem"; [ -f "$K" ] || { echo "No key for this certificate: first $NAME cert request, or give the key: $NAME cert FILE KEY"; exit 1; }; }
         [ -f "$K" ] || { echo "Key file not found: $K"; exit 1; }
         # .cer from AD CS is Base64 (PEM) or DER: DER is turned into PEM here
         T="$(mktemp)"; trap 'rm -f "$T"' EXIT
         if openssl x509 -in "$F" -noout 2>/dev/null; then cp "$F" "$T"
         elif openssl x509 -inform der -in "$F" -out "$T" 2>/dev/null; then ok "The certificate was in DER: turned into PEM"
         else echo "$F is not a certificate (PEM or DER). From AD CS: Base 64 encoded, Download certificate."; exit 1; fi
         ./install.sh --cert "$T" --key "$K"  # a proxy gets it by itself (install.sh)
         [ "$K" = "$DATA/tls/request/key.pem" ] && rm -rf "$DATA/tls/request"
         ;;
    esac ;;
  backup-dir)
    [ -n "${2:-}" ] || { kv "Backups" "$BACKUPS" "$NAME backup-dir FOLDER changes it"; exit 0; }
    ./install.sh --backup-dir "$2" ;;  # install.sh refuses system folders and makes its own folder inside a shared one
  reinstall)
    confirm "This empties all the data of this Kohai ($DATA) and starts the setup wizard again. The certificate and the settings (name, port, proxy) stay. A backup is taken first, into $BACKUPS." "reinstall"
    # no backup, no emptying (the data went even when the backup failed)
    if [ -f "$DATA/kohai.db" ]; then ./backup.sh now || { warn "The backup did not work, so nothing was emptied. $NAME check shows why."; exit 1; }; fi
    dc down --remove-orphans 2>/dev/null || true
    # everything but the certificate: phones, browsers and the proxy keep trusting the same one
    # and what Let's Encrypt gave (acme): asking for the same certificate again and again is limited there
    [ -d "$DATA" ] && find "$DATA" -mindepth 1 -maxdepth 1 ! -name tls ! -name acme -exec rm -rf {} +
    flag=""; [ "$KIND" = public ] && flag="--public"
    ./install.sh $flag ;;
  purge)
    keep=0; case " $* " in *" --keep-backups "*) keep=1 ;; esac
    confirm "This removes Kohai from this machine: the containers, the data in $DATA$([ $keep = 1 ] || echo ", the backups in $BACKUPS"), the folder $DIR and the command $NAME. Docker stays." "purge"
    PROJ="$(env_get COMPOSE_PROJECT_NAME)"; PROJ="${PROJ:-$NAME}"
    dc --profile demo down -v --rmi local --remove-orphans 2>/dev/null || true
    # "down" that failed was silent, and the port went on answering after the removal (whatever
    # of this installation is still there is removed by its project label, with or without the compose file
    left="$(docker ps -aq --filter "label=com.docker.compose.project=$PROJ" 2>/dev/null || true)"
    [ -z "$left" ] || docker rm -f $left >/dev/null 2>&1 || true
    left="$(docker ps -aq --filter "label=com.docker.compose.project=$PROJ" 2>/dev/null || true)"
    rm -rf "$DATA"
    # only Kohai's own backups, and the folder only if nothing else is left in it
    [ $keep = 1 ] || { rm -f "$BACKUPS"/kohai-*.zip "$BACKUPS"/kohai-*.kbak "$BACKUPS"/*.sha256 2>/dev/null; rmdir "$BACKUPS" 2>/dev/null || true; }
    rm -f "/usr/local/bin/$NAME" "/etc/avahi/services/$NAME.service"
    rm -rf "$(dirname "$ENV_KEEP")"
    systemctl reload avahi-daemon >/dev/null 2>&1 || true
    cd /
    rm -rf "$DIR"
    [ -z "$left" ] || warn "Containers of $PROJ are still there. Remove them: sudo docker compose -p $PROJ down -v --remove-orphans"
    # the other kind of Kohai on the same machine is an installation of its own, and it keeps running
    other="$(docker ps --format '{{.Label "com.docker.compose.project"}}' 2>/dev/null | sort -u | grep -E '^kohai(-public)?$' | grep -vx "$PROJ" || true)"
    [ -z "$other" ] || warn "Another Kohai still runs on this machine ($other), so its port still answers. To remove it too: sudo docker compose -p $other down -v --remove-orphans"
    ok "Kohai was removed.$([ $keep = 1 ] && echo " The backups stay in $BACKUPS.")" ;;
  *) warn "Unknown command: $1"; help; exit 1 ;;
esac
