#!/usr/bin/env bash
# Kohai: install or update on Ubuntu with Docker. Run from the unzipped folder:
#   sudo ./install.sh                 install (or update, if already installed)
#   sudo ./install.sh --demo          install with the sample organization from the demo
#   sudo ./install.sh --reset-admin   print a new temporary password for the administrator
# Other options: --org "Name"  --lang en|he (English unless he is chosen)  --email admin@example.com  --port 8443
#                --backup-dir /mnt/nas/kohai   where backups go (default /var/backups/kohai; when and how many: Settings, Backup)
#                --domain kb.example.com   the name people open (DNS); used in links, emails and the certificate
#                --cert file.pem --key file.pem   the organization's own certificate instead of the local one
#                --restore backup.zip   put a backup back (the current data is backed up first)
#                --http              plain HTTP instead of HTTPS with a local certificate (tests only)
#                --replace-data      with --demo on a system that already has data: replace it (a backup is taken first)
#                --proxy 192.168.1.51  a reverse proxy (nginx or Nginx Proxy Manager) in front of Kohai: its address. People open the name
#                                    without a port, links and the network announcement point to the proxy, and
#                                    "sudo kohai proxy" makes the files for it. --proxy-port 443 by default.
#                --no-proxy          no proxy any more: back to the server's own port
#                --cert-local        back to the local certificate after the organization's one, or the public one
#                --cert-public       a free public certificate from Let's Encrypt, renewed by itself. A small proxy
#                                    (Caddy) is installed with Kohai on ports 80 and 443. Needs --domain with a DNS
#                                    record to this machine, and both ports open from the internet.
#                --acme-email you@example.com   a contact address for Let's Encrypt (not needed)
#                --public            a public network instead of an organization. Can sit next to an organization on
#                                    the same machine, from its own folder: data in /var/lib/kohai-public, port 8453
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"

ARGS="$*"
KIND=org PORT_SET=0 BACKUP_DIR_OPT="" ORG="" ORG_SET=0 LANG_="en" EMAIL="" PORT="8443" DEMO=0 RESET=0 HTTPS=1 REPLACE=0 DOMAIN="" CERT="" KEY="" RESTORE="" PROXY="" PROXY_PORT="" NO_PROXY=0 CERT_LOCAL=0 ACME="" ACME_EMAIL="" ACME_EMAIL_SET=0
while [ $# -gt 0 ]; do
  case "$1" in
    --org) ORG="$2"; ORG_SET=1; shift 2 ;;
    --lang) LANG_="$2"; shift 2 ;;
    --email) EMAIL="$2"; shift 2 ;;
    --port) PORT="$2"; PORT_SET=1; shift 2 ;;
    --demo) DEMO=1; shift ;;
    --backup-dir) BACKUP_DIR_OPT="$2"; shift 2 ;;
    --reset-admin) RESET=1; shift ;;
    --http) HTTPS=0; shift ;;
    --replace-data) REPLACE=1; shift ;;
    --public) KIND=public; shift ;;
    --domain) DOMAIN="$2"; shift 2 ;;
    --proxy) PROXY="$2"; shift 2 ;;
    --proxy-port) PROXY_PORT="$2"; shift 2 ;;
    --no-proxy) NO_PROXY=1; shift ;;
    --cert-local) CERT_LOCAL=1; ACME=0; shift ;;
    --cert-public) ACME=1; shift ;;
    --acme-email) ACME_EMAIL="$2"; ACME_EMAIL_SET=1; shift 2 ;;
    --cert) CERT="$2"; shift 2 ;;
    --key) KEY="$2"; shift 2 ;;
    --restore) RESTORE="$(readlink -f "$2")"; shift 2 ;;
    -h|--help) sed -n '2,/^set -euo/p' "$0" | sed '$d' | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "Unknown option: $1 (sudo ./install.sh --help)"; exit 1 ;;
  esac
done

# shellcheck source=ui.sh
. ./ui.sh
# shellcheck source=acme.sh
. ./acme.sh
[ "$(id -u)" -eq 0 ] || die "Run it with sudo: sudo ./install.sh"
UI_LOG=/var/log/kohai-install.log
# .env lives in this folder, and an update by hand (rm -rf ~/kohai, unzip the new version) removes it: the name, the
# port, the proxy and the backup folder were lost, and the server came up as a new install. A copy is kept
# in /etc and comes back when the folder has none.
# The kind of server belongs to its folder: the public network's folder, unzipped again and run without
# --public, became a new organization; --public in the organization's folder turned it into a public network.
if [ "$KIND" = org ] && [ ! -f .env ] && [ "$(dirname "$(readlink -f /usr/local/bin/kohai-public 2>/dev/null || echo /)")" = "$(pwd -P)" ]; then
  die "This folder is the public network's (kohai-public), so nothing was changed. Run: sudo ./install.sh --public"
fi
if [ "$KIND" = public ] && [ -f .env ] && grep -q '^KOHAI_KIND=org' .env; then
  die "This folder is the organization's (kohai), so nothing was changed. A public network goes in a folder of its own, like ~/kohai-public."
fi
# the kind of this folder is known before the kept copy is chosen: "sudo ./install.sh" or "kohai-public repair" in the
# public network's folder (no --public) wrote the public network's settings over the organization's kept copy in
# /etc/kohai
if [ -f .env ] && grep -q '^KOHAI_KIND=public' .env; then KIND=public; fi
ENV_KEEP=/etc/kohai/kohai.env; [ "$KIND" = public ] && ENV_KEEP=/etc/kohai-public/kohai.env || true
if [ ! -f .env ] && [ -f "$ENV_KEEP" ]; then cp "$ENV_KEEP" .env; chmod 600 .env; ENV_BACK=1; fi
# A second copy next to a running Kohai (a public network in ~/kohai-public, updated without --public) took the settings
# of the organization from /etc and replaced it. The kept settings come back
# only into the folder the command runs from; another folder stops here, with nothing changed.
if [ "${ENV_BACK:-0}" = 1 ]; then
  LINKED="$(readlink -f "/usr/local/bin/kohai$([ "$KIND" = public ] && echo -public)" 2>/dev/null || true)"
  if [ -n "$LINKED" ] && [ -f "$LINKED" ] && [ "$(dirname "$LINKED")" != "$(pwd -P)" ]; then
    rm -f .env
    if [ "$KIND" = public ]; then
      die "The public network on this machine runs from $(dirname "$LINKED"). This folder is another copy, so nothing was changed. To update it, unzip the new version into $(dirname "$LINKED") and run the install there."
    else
      die "Kohai on this machine runs from $(dirname "$LINKED"). This folder is another copy, so nothing was changed. For a public network next to it: sudo ./install.sh --public. To update the organization, unzip the new version into $(dirname "$LINKED") and run the install there."
    fi
  fi
fi
printf '\n==== %s  install.sh %s\n' "$(date '+%d.%m.%Y %H:%M')" "$ARGS" >>"$UI_LOG"
trap 'die "Stopped at line $LINENO. The output of the steps: $UI_LOG"' ERR
VER="$(sed -n 's/^VERSION = "\(.*\)".*/\1/p' app/version.py)"

valid_domain() { printf '%s' "$1" | grep -Eq '^[A-Za-z0-9]([A-Za-z0-9.-]{0,251}[A-Za-z0-9])?$'; }
# a first install of this kind: an organization already on the machine does not make a public network an update
DB0=/var/lib/kohai/kohai.db; [ "$KIND" = public ] && DB0=/var/lib/kohai-public/kohai.db || true
FRESH=0; [ ! -f .env ] && [ ! -f "$DB0" ] && FRESH=1
if [ "$FRESH" = 1 ] && [ -z "$ARGS" ]; then show_logo "$VER" "Installing on $(hostname)"; else show_logo "$VER"; fi

# A first install with no options, in a terminal: two questions instead of reading the options.
# "--public" alone asks the same questions, without the first one (short commands, the wizard does the rest)
if [ "$FRESH" = 1 ] && { [ -z "$ARGS" ] || [ "$ARGS" = "--public" ]; } && [ -t 0 ] && [ "$UI_TTY" = 1 ]; then
  if [ -z "$ARGS" ]; then
  printf '\n  %sWhat is this server for?%s\n' "$C_W" "$C_OFF"
  printf '    %s1%s  An organization. You set it up in the browser, next.\n' "$C_B" "$C_OFF"
  printf '    %s2%s  An organization with sample people and posts, to try Kohai.\n' "$C_B" "$C_OFF"
  printf '    %s3%s  A public network, where people from many places sign up.\n' "$C_B" "$C_OFF"
  case "$(ask "Choose" 1)" in 2) DEMO=1 ;; 3) KIND=public ;; *) ;; esac
  fi
  printf '\n  %sThe name people will open%s, like kb.example.com. The DNS server needs a record for it.\n' "$C_W" "$C_OFF"
  printf '  %sEmpty: the address of this machine, %s.%s\n' "$C_D" "$(hostname -I 2>/dev/null | awk '{print $1}')" "$C_OFF"
  while :; do
    d="$(ask "Name" "")"; d="${d#https://}"; d="${d%%/*}"; d="${d%%:*}"
    [ -z "$d" ] || valid_domain "$d" && break
    warn "Only a name, like kb.example.com: no https://, no port."
  done
  DOMAIN="$d"
  # a public network is opened from the internet: a certificate every browser already trusts, free, renewed by itself
  if [ "$KIND" = public ] && [ -n "$DOMAIN" ]; then
    printf '\n  %sA free certificate from Let'"'"'s Encrypt%s, renewed by itself. It needs two things:\n' "$C_W" "$C_OFF"
    printf '    %s1%s  A DNS record: %s to the address of this machine.\n' "$C_B" "$C_OFF" "$DOMAIN"
    printf '    %s2%s  Ports 80 and 443 of this machine open from the internet.\n' "$C_B" "$C_OFF"
    printf '  %sWithout it: one certificate like in an organization, for tests on an inner network.%s\n' "$C_D" "$C_OFF"
    case "$(ask "Use it? (y/n)" y)" in n*|N*) ;; *)
      ACME=1
      while :; do
        e="$(ask "A contact address for Let's Encrypt (may stay empty)" "")"
        acme_valid_email "$e" && break
        warn "An email address, like you@example.com, or empty."
      done
      ACME_EMAIL="$e"; ACME_EMAIL_SET=1 ;;
    esac
  fi
  # one certificate for the whole server: made here, or the organization's own
  if [ "${ACME:-0}" != 1 ]; then
    printf '\n  %sThe certificate%s, one for the whole server:\n' "$C_W" "$C_OFF"
    printf '    %s1%s  Made here. Works now; devices trust it once its root is installed (kohai%s cert root).\n' "$C_B" "$C_OFF" "$([ "$KIND" = public ] && echo -public)"
    printf '    %s2%s  The organization'"'"'s own, from AD CS or another authority.\n' "$C_B" "$C_OFF"
    # the files go up where they already do (no second way): the wizard's certificate step, or Settings
    if [ "$(ask "Choose" 1)" = 2 ]; then ORG_CERT=1; fi
  fi
fi

[ -z "$DOMAIN" ] || valid_domain "$DOMAIN" || die "--domain: a name only, like kb.example.com (no https://, no port)"
if { [ -n "$CERT" ] && [ -z "$KEY" ]; } || { [ -z "$CERT" ] && [ -n "$KEY" ]; }; then die "--cert and --key go together"; fi
acme_valid_email "$ACME_EMAIL" || die "--acme-email: an email address, like you@example.com"
[ "$ACME" = 1 ] && [ -n "$CERT" ] && die "--cert-public and --cert do not go together: the public certificate comes from Let's Encrypt by itself."
if [ -n "$RESTORE" ]; then
  [ -f "$RESTORE" ] || die "Backup file not found: $RESTORE"
  command -v unzip >/dev/null 2>&1 || run "Installing unzip" sh -c 'apt-get update -qq && apt-get install -y -qq unzip'
  if [ "$(head -c 8 "$RESTORE")" = "KOHAIBK1" ]; then
    # an encrypted backup (Settings, Backup): the passphrase now, the file is opened after the build
    [ -t 0 ] || die "$RESTORE is encrypted. Run this in a terminal to type its passphrase."
    printf '  %s?%s The passphrase of this backup: ' "$C_B" "$C_OFF"; read -rs KOHAI_BACKUP_PASS </dev/tty; echo
    export KOHAI_BACKUP_PASS
  else
    unzip -Z1 "$RESTORE" 2>/dev/null | grep -x 'kohai.db' >/dev/null || die "$RESTORE is not a Kohai backup (no kohai.db inside)"
  fi
fi
if [ -n "$CERT" ]; then
  [ -f "$CERT" ] && [ -f "$KEY" ] || die "Certificate or key file not found"
  command -v openssl >/dev/null 2>&1 || run "Installing openssl" sh -c 'apt-get update -qq && apt-get install -y -qq openssl'
  openssl x509 -noout -in "$CERT" >/dev/null 2>&1 || die "$CERT is not a PEM certificate"
  # -passin pass: fails on a key with a passphrase instead of asking for it: the server opens the key unattended
  openssl pkey -passin pass: -noout -in "$KEY" >/dev/null 2>&1 </dev/null || die "$KEY is not a PEM private key without a passphrase (the server opens it by itself). Remove the passphrase: openssl pkey -in $KEY -out new.key"
  grep -q "PRIVATE KEY" "$CERT" && die "$CERT holds a private key too. The certificate file has the certificates only."
  if [ "$(openssl x509 -noout -pubkey -in "$CERT" | openssl sha256)" != "$(openssl pkey -pubout -in "$KEY" | openssl sha256)" ]; then
    die "The key does not belong to the certificate"; fi
fi
UI_TOTAL=5

# 1. Docker, from Docker's own apt repository (docs.docker.com/engine/install/ubuntu)
step "Docker"
install_docker() {
  apt-get update -qq
  apt-get install -y -qq ca-certificates curl
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  chmod a+r /etc/apt/keyrings/docker.asc
  cat > /etc/apt/sources.list.d/docker.sources <<SRC
Types: deb
URIs: https://download.docker.com/linux/ubuntu
Suites: ${UBUNTU_CODENAME:-$VERSION_CODENAME}
Components: stable
Architectures: $(dpkg --print-architecture)
Signed-By: /etc/apt/keyrings/docker.asc
SRC
  apt-get update -qq
  apt-get install -y -qq docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
  systemctl enable --now docker
}
if ! command -v docker >/dev/null 2>&1 || ! docker compose version >/dev/null 2>&1; then
  . /etc/os-release
  [ "${ID:-}" = "ubuntu" ] || die "This script installs Docker on Ubuntu only. On another system, install Docker first and run it again."
  run "Installing Docker from docker.com" install_docker
else
  ok "Docker $(docker version --format '{{.Server.Version}}' 2>/dev/null || echo) is installed"
fi
command -v openssl >/dev/null 2>&1 || run "Installing openssl" sh -c 'apt-get update -qq && apt-get install -y -qq openssl'

step "Settings"

# 2. Settings: the addresses this server answers to
# every IPv4 address of this machine, without the Docker bridges, so the certificate covers whichever one a phone uses
IPS="$(ip -4 -o addr show scope global 2>/dev/null | grep -vE ' (docker[0-9]*|br-[0-9a-f]+|veth[^ ]*) ' | awk '{split($4,a,"/"); print a[1]}' | tr '\n' ' ' || true)"  # no address but docker's: not a stop
[ -z "${IPS// /}" ] && IPS="$(hostname -I 2>/dev/null)"
IP="$(echo $IPS | awk '{print $1}')"; IP="${IP:-127.0.0.1}"
HOST="$(hostname)"
# the machine's full name in the organization's DNS (kohai.example.lan): a name opened in the browser that was not on the
# list got "Invalid host header"
FQDN="$(hostname -f 2>/dev/null || true)"; case "$FQDN" in *.*) [ "$FQDN" != "$HOST.local" ] || FQDN="" ;; *) FQDN="" ;; esac
# running again (an update, a restore, --reset-admin) keeps the port and the backup folder chosen before
# the kind of this folder's server stays what it was set up as
if [ -f .env ] && grep -q '^KOHAI_KIND=public' .env; then KIND=public; fi
if [ "$KIND" = "public" ] && [ "$PORT_SET" != "1" ] && ! [ -f .env ]; then PORT=8453; fi
if [ "$PORT_SET" != "1" ] && [ -f .env ]; then P0="$(sed -n 's/^PORT=//p' .env | head -1)"; [ -n "$P0" ] && PORT="$P0"; fi
if [ -z "$BACKUP_DIR_OPT" ] && [ -f .env ]; then BACKUP_DIR_OPT="$(sed -n 's/^BACKUP_DIR=//p' .env | head -1)"; fi
[ "$BACKUP_DIR_OPT" = /var/backups/kohai ] && BACKUP_DIR_OPT=""  # the default
if [ -z "$DOMAIN" ] && [ -f .env ]; then DOMAIN="$(sed -n 's/^KOHAI_DOMAIN=//p' .env | head -1)"; fi
# a proxy in front (kept from the last run, like the name
if [ "$NO_PROXY" = 1 ]; then PROXY=""; PROXY_PORT=""
else
  [ -z "$PROXY" ] && [ -f .env ] && PROXY="$(sed -n 's/^KOHAI_PROXY_IPS=//p' .env | head -1)"
  [ -z "$PROXY_PORT" ] && [ -f .env ] && PROXY_PORT="$(sed -n 's/^KOHAI_PUBLIC_PORT=//p' .env | head -1)"
  [ -n "$PROXY" ] && [ -z "$PROXY_PORT" ] && PROXY_PORT=443
fi
# The public certificate (Let's Encrypt): kept from the last run, like the name. Its proxy is installed with Kohai,
# so the "proxy in front" of this run is that one, and no other.
WAS_ACME="$( [ -f .env ] && sed -n 's/^KOHAI_ACME=//p' .env | head -1 || true)"
EDGE_NET="$( [ -f .env ] && sed -n 's/^KOHAI_EDGE_NET=//p' .env | head -1 || true)"; EDGE_NET="${EDGE_NET:-$ACME_EDGE_DEFAULT}"
[ -z "$ACME" ] && ACME="${WAS_ACME:-0}"
[ "$ACME_EMAIL_SET" = 1 ] || ACME_EMAIL="$( [ -f .env ] && sed -n 's/^KOHAI_ACME_EMAIL=//p' .env | head -1 || true)"
# the range of the built-in proxy is not "a proxy the administrator put in front"
if [ "$PROXY" = "$EDGE_NET" ] && { [ "$WAS_ACME" = 1 ] || [ "$ACME" = 1 ]; }; then PROXY=""; PROXY_PORT=""; fi
if [ "$ACME" = 1 ]; then
  [ "$HTTPS" = 1 ] || die "--cert-public and --http do not go together."
  [ -n "$DOMAIN" ] || die "The public certificate needs a name for the server, with a DNS record to this machine: sudo ./install.sh --cert-public --domain kb.example.com"
  [ "$NO_PROXY" = 1 ] && die "The proxy of the public certificate is part of it. To go without it: kohai$([ "$KIND" = public ] && echo -public) cert local"
  [ -n "$PROXY" ] && die "A proxy is already in front of Kohai ($PROXY), and it holds the certificate. Choose one: the public certificate here (first: kohai$([ "$KIND" = public ] && echo -public) proxy off), or a certificate on that proxy."
  [ -n "$CERT" ] && die "The certificate is the public one now (Let's Encrypt). For the organization's own certificate, first: kohai$([ "$KIND" = public ] && echo -public) cert local"
  [ -f offline/kohai-image.tar.gz ] && die "The public certificate needs the internet (Let's Encrypt), and this is an offline package."
  valid_net_() { python3 -c 'import ipaddress,sys; n=ipaddress.ip_network(sys.argv[1]); sys.exit(0 if n.is_private and n.num_addresses>=8 else 1)' "$1" 2>/dev/null; }
  valid_net_ "$EDGE_NET" || die "KOHAI_EDGE_NET in .env: $EDGE_NET is not a private range of 8 addresses or more, like $ACME_EDGE_DEFAULT"
  PROXY="$EDGE_NET"; PROXY_PORT=443
  # 1. the DNS record. Not a stop: the record may be on its way, and the proxy keeps trying by itself.
  PUB_IP="$(acme_public_ip)"
  DNS_STATE="$(acme_dns_state "$DOMAIN" "$IPS" "$PUB_IP")"
  case "$DNS_STATE" in
    ok*) ok "DNS: $DOMAIN points to this machine (${DNS_STATE#ok })" ;;
    none) warn "DNS: there is no record for $DOMAIN yet. Add an A record to ${PUB_IP:-$IP}. The certificate arrives by itself once the record is there." ;;
    *) warn "DNS: $DOMAIN points to ${DNS_STATE#other }, and this machine is ${PUB_IP:-$IP}. If that is not a router or a load balancer that passes ports 80 and 443 here, change the record." ;;
  esac
  # 2. ports 80 and 443: free, or already held by this proxy from the last run
  if ! docker compose ps --status running --services 2>/dev/null | grep -qx caddy; then
    for P_ in 80 443; do
      acme_port_busy "$P_" && die "Port $P_ of this machine is taken ($(acme_port_owner "$P_")). The public certificate needs ports 80 and 443 for its proxy. Stop what holds the port, or go on without the public certificate."
    done
    ok "Ports 80 and 443 are free on this machine"
  fi
  note "From the internet, ports 80 and 443 must reach this machine (the firewall, and the router if there is one): Let's Encrypt checks the name on port 80."
fi
# real addresses or ranges only ("cafe" passed a hex check and then blocked every save of the settings)
valid_net() {
  if command -v python3 >/dev/null 2>&1; then python3 -c 'import ipaddress,sys; ipaddress.ip_network(sys.argv[1], strict=False)' "$1" 2>/dev/null
  else printf '%s' "$1" | grep -Eq '^([0-9]{1,3}\.){3}[0-9]{1,3}(/[0-9]{1,2})?$'; fi
}
for a in $(echo "$PROXY" | tr ',' ' '); do
  valid_net "$a" || die "--proxy: $a is not an address. An address or a range, like 192.168.1.51 or 10.0.0.0/24, separated by commas."
done
valid_port() { printf '%s' "$1" | grep -Eq '^[0-9]{1,5}$' && [ "$1" -ge 1 ] && [ "$1" -le 65535 ]; }
[ -z "$PROXY_PORT" ] || valid_port "$PROXY_PORT" || die "--proxy-port: a port from 1 to 65535, like 443"
valid_port "$PORT" || die "--port: a port from 1 to 65535, like 8443"
# The data lives outside this folder, so unzipping a new version never touches it.
SFX=""; [ "$KIND" = "public" ] && SFX="-public"
[ "$BACKUP_DIR_OPT" = /var/backups/kohai-public ] && BACKUP_DIR_OPT=""
DATA=/var/lib/kohai$SFX
BACKUPS="${BACKUP_DIR_OPT:-/var/backups/kohai$SFX}"
# a backup folder given by hand gets its owner and mode changed, and purge empties it:
# never a system folder, and in a folder that already holds other things, a folder of its own inside it
if [ -n "$BACKUP_DIR_OPT" ]; then
  BACKUPS="$(readlink -m "$BACKUP_DIR_OPT")"
  case "$BACKUPS" in
    /|/home|/root|/etc|/etc/*|/var|/usr|/usr/*|/bin|/sbin|/lib|/lib64|/boot|/boot/*|/dev|/dev/*|/proc|/proc/*|/sys|/sys/*|/opt|/srv|/mnt|/media|/tmp|/run|/run/*|/var/lib|/var/lib/kohai*)
      die "--backup-dir: $BACKUPS is a system folder. Choose a folder for the backups, like /mnt/nas/kohai." ;;
  esac
  case "$BACKUPS" in /home/*) [ "$(dirname "$BACKUPS")" = /home ] && die "--backup-dir: $BACKUPS is a home folder. Choose a folder inside it, like $BACKUPS/kohai-backups." ;; esac
  if [ -d "$BACKUPS" ] && [ "$(stat -c %u "$BACKUPS")" != 10001 ] && [ -n "$(ls -A "$BACKUPS" 2>/dev/null | grep -Ev '^kohai-' || true)" ]; then
    BACKUPS="$BACKUPS/kohai$SFX"
    ok "The folder holds other files: the backups go into $BACKUPS"
  fi
fi
mkdir -p "$DATA" "$BACKUPS"
chown 10001:10001 "$DATA" "$BACKUPS"
chmod 700 "$DATA" "$BACKUPS"

# The Mailpit test inbox shows temporary passwords and sign-in codes, so it gets a password. Kept between runs.
MAILPIT_PASS=""
if [ -f .env ]; then MAILPIT_PASS="$(sed -n 's/^MAILPIT_UI_PASS=//p' .env)"; fi
if [ -z "$MAILPIT_PASS" ]; then MAILPIT_PASS="$(openssl rand -hex 12)"; fi

# The time zone of this machine, so scheduled backups run at the hour chosen in the settings.
TZ_NAME="$(timedatectl show -p Timezone --value 2>/dev/null || cat /etc/timezone 2>/dev/null || echo UTC)"

# HTTPS with a certificate made here.
# Browsers warn once, because no public authority signed it. Compare the fingerprint below with the one
# the browser shows. An organization replaces cert.pem and key.pem in /var/lib/kohai/tls with its own.
SCHEME=http
if [ "$HTTPS" = "1" ]; then
  SCHEME=https
  TLS="$DATA/tls"
  FP_BEFORE="$(openssl x509 -noout -fingerprint -sha256 -in "$TLS/cert.pem" 2>/dev/null | cut -d= -f2 || true)"
  mkdir -p "$TLS"
  SAN="DNS:$HOST,DNS:$HOST.local,DNS:localhost,IP:127.0.0.1"
  for A in $IPS; do case "$A" in *.*.*.*) SAN="$SAN,IP:$A";; esac; done
  [ -n "$DOMAIN" ] && SAN="DNS:$DOMAIN,$SAN"
  # the machine's full DNS name is on the list of names (KOHAI_HOSTS), so the certificate names it too, or the browser
  # passes the name check and stops at the certificate. A run over an existing install adds it (NEED below).
  [ -n "$FQDN" ] && [ "$FQDN" != "$DOMAIN" ] && SAN="$SAN,DNS:$FQDN"
  # Two certificates, like any authority: a small local root (ca.pem, installed on phones and computers) and the
  # server's certificate signed by it (cert.pem, CA:FALSE). Chrome and Android do not accept a server certificate
  # that is itself the installed root, so the single self-signed one stayed red.
  # The root's key is kept with this machine's settings (/etc/kohai), not in the data folder: the server never reads it,
  # so it stays out of the container and out of every copy of the data. And the root signs only this server's names
  # and the private network addresses (name constraints): with its key, no certificate for any other site is valid.
  CAKEY="/etc/kohai$SFX/ca.key"
  mkdir -p "$(dirname "$CAKEY")"; chmod 700 "$(dirname "$CAKEY")"
  for f in "$TLS/ca.key" "$TLS/prev/ca.key"; do [ -f "$f" ] && [ ! -f "$CAKEY" ] && mv "$f" "$CAKEY"; rm -f "$f"; done
  NC="permitted;DNS:$HOST,permitted;DNS:$HOST.local,permitted;DNS:localhost"
  [ -n "$DOMAIN" ] && NC="$NC,permitted;DNS:$DOMAIN"
  [ -n "$FQDN" ] && [ "$FQDN" != "$DOMAIN" ] && NC="$NC,permitted;DNS:$FQDN"
  NC="$NC,permitted;IP:127.0.0.0/255.0.0.0,permitted;IP:10.0.0.0/255.0.0.0,permitted;IP:172.16.0.0/255.240.0.0"
  NC="$NC,permitted;IP:192.168.0.0/255.255.0.0,permitted;IP:100.64.0.0/255.192.0.0"
  for A in $IPS; do case "$A" in *.*.*.*) NC="$NC,permitted;IP:$A/255.255.255.255";; esac; done
  make_root() {
    ok "A local root certificate for Kohai on ${DOMAIN:-$HOST}"
    openssl req -x509 -newkey rsa:3072 -sha256 -days 3650 -nodes -keyout "$CAKEY" -out "$TLS/ca.pem" \
      -subj "/CN=Kohai local root ($([ "$KIND" = public ] && echo "public network, ")${DOMAIN:-$HOST})/O=Kohai" \
      -addext "basicConstraints=critical,CA:TRUE,pathlen:0" \
      -addext "keyUsage=critical,keyCertSign,cRLSign" \
      -addext "nameConstraints=critical,$NC" >/dev/null 2>&1
    chmod 600 "$CAKEY"
  }
  make_leaf() {
    ok "A new server certificate for ${DOMAIN:-$HOST} ($(echo $IPS | tr ' ' ','))"
    printf 'basicConstraints=critical,CA:FALSE\nkeyUsage=critical,digitalSignature,keyEncipherment\nextendedKeyUsage=serverAuth\nsubjectAltName=%s\nsubjectKeyIdentifier=hash\nauthorityKeyIdentifier=keyid\n' "$SAN" > "$TLS/leaf.ext"
    openssl req -new -newkey rsa:3072 -sha256 -nodes -keyout "$TLS/key.pem" -out "$TLS/leaf.csr" -subj "/CN=${DOMAIN:-$HOST}/O=Kohai" >/dev/null 2>&1
    openssl x509 -req -in "$TLS/leaf.csr" -CA "$TLS/ca.pem" -CAkey "$CAKEY" -CAcreateserial -days 397 -sha256 \
      -extfile "$TLS/leaf.ext" -out "$TLS/cert.pem" >/dev/null 2>&1
    rm -f "$TLS/leaf.csr" "$TLS/leaf.ext" "$TLS/ca.srl"
  }
  NEED=0
  # back to the local certificate (kohai cert local): the root kept aside comes back, so devices that trust it keep
  # trusting the server; the server certificate is made again for the current name
  [ "$ACME" = 1 ] && [ -f "$TLS/.org" ] && CERT_LOCAL=1
  if [ "$CERT_LOCAL" = 1 ] && [ -f "$TLS/.org" ]; then
    [ -f "$TLS/prev/ca.pem" ] && mv "$TLS/prev/ca.pem" "$TLS/ca.pem"
    rm -f "$TLS/.org" "$TLS/cert.pem" "$TLS/key.pem"
    ok "Back to the local certificate"
  fi
  if [ -n "$CERT" ]; then
    ok "The organization's certificate"
    # the local certificate and its root are kept aside: "kohai cert local" goes back to them
    mkdir -p "$TLS/prev"; for f in cert.pem key.pem; do [ -f "$TLS/$f" ] && cp -p "$TLS/$f" "$TLS/prev/$f"; done
    for f in .local ca.pem; do [ -f "$TLS/$f" ] && mv "$TLS/$f" "$TLS/prev/$f"; done
    cp "$CERT" "$TLS/cert.pem"; cp "$KEY" "$TLS/key.pem"; touch "$TLS/.org"
  elif [ -f "$TLS/.org" ]; then
    # the organization's own certificate is never replaced here; it renews it and runs --cert again
    openssl x509 -checkend 2592000 -noout -in "$TLS/cert.pem" >/dev/null 2>&1 || \
      warn "The organization's certificate ends within 30 days. Renew it and run: kohai$SFX cert new.pem new.key"
  else
    # a root made before the name constraints is made again (devices install the new one)
    if [ ! -f "$TLS/ca.pem" ] || [ ! -f "$CAKEY" ] || ! openssl x509 -checkend 31536000 -noout -in "$TLS/ca.pem" >/dev/null 2>&1 \
       || ! openssl x509 -noout -ext nameConstraints -in "$TLS/ca.pem" 2>/dev/null | grep -q "Permitted"; then
      make_root; NEED=1
    fi
    [ -f "$TLS/cert.pem" ] || NEED=1
    openssl x509 -checkend 2592000 -noout -in "$TLS/cert.pem" >/dev/null 2>&1 || NEED=1
    # made by the old way (the certificate is its own root), or not signed by this root
    openssl x509 -noout -ext basicConstraints -in "$TLS/cert.pem" 2>/dev/null | grep -q "CA:TRUE" && NEED=1
    openssl verify -CAfile "$TLS/ca.pem" "$TLS/cert.pem" >/dev/null 2>&1 || NEED=1
    # a name or an address that is not in it yet (the machine got a new address, or --domain)
    HAVE="$(openssl x509 -noout -ext subjectAltName -in "$TLS/cert.pem" 2>/dev/null | tr -d ' ' | tr ',' '\n' | sed 's/^IPAddress:/IP:/' | grep -v '^X509' || true)"
    for E in $(echo "$SAN" | tr ',' ' '); do echo "$HAVE" | grep -qxF "$E" || NEED=1; done
    if [ "$NEED" = "1" ]; then
      make_leaf
      # a new name or public address the root does not cover: a new root, and devices install it again
      if ! openssl verify -CAfile "$TLS/ca.pem" "$TLS/cert.pem" >/dev/null 2>&1; then
        warn "A name or address outside the local root's names: a new root. Install it again where Kohai opens without the app: kohai$SFX cert root"
        make_root; make_leaf
      fi
    fi
    touch "$TLS/.local"
  fi
  [ -f "$TLS/.local" ] && [ "$(stat -c %Y "$TLS/cert.pem")" -lt $(( $(date +%s) - 60 )) ] && ok "The local certificate, good until $(date -d "$(openssl x509 -enddate -noout -in "$TLS/cert.pem" | cut -d= -f2)" '+%d.%m.%Y')"
  chown -R 10001:10001 "$TLS"
  chmod 700 "$TLS"
  chmod 600 "$TLS/key.pem"
  chmod 644 "$TLS/cert.pem"
  [ -f "$TLS/ca.pem" ] && chmod 644 "$TLS/ca.pem"
fi

# Web setup is the default for an organization: a fresh install with no --org, no --demo and no --reset-admin
# leaves the database empty and finishes in the browser. Giving --org (or --demo) sets it up headless instead.
SETUP=""
if [ ! -f "$DATA/kohai.db" ] && [ "$DEMO" != "1" ] && [ "$RESET" != "1" ] && [ "$ORG_SET" != "1" ]; then
  SETUP="web"
fi
# running again before the wizard was finished (kohai proxy, kohai domain, or a new version unzipped over a fresh
# install): the database file exists by then, but nobody finished the wizard; it stays the wizard (it became
# "My organization"). Read from the database itself, not from .env, which a new unzipped folder does not have.
db_initialized() {
  [ -f "$DATA/kohai.db" ] || { echo no; return; }
  python3 - "$DATA/kohai.db" <<'PY' 2>/dev/null || echo unknown
import sqlite3, sys
c = sqlite3.connect("file:" + sys.argv[1] + "?mode=ro", uri=True)
r = c.execute("SELECT value FROM meta WHERE key='initialized'").fetchall()
print("yes" if r and str(r[0][0]) == "1" else "no")
PY
}
DB_INIT="$(db_initialized)"
if [ -z "$SETUP" ] && [ "$DB_INIT" = no ] && [ "$DEMO" != "1" ] && [ "$ORG_SET" != "1" ]; then
  [ "$RESET" = "1" ] && die "Setup in the browser was not finished yet, so there is no administrator to reset. The setup code: kohai$SFX setup-code"
  SETUP="web"
fi

# the version installed before this run, so the closing note says "Updated" only when the version changed
PREV_VER="$( [ -f .env ] && sed -n 's/^KOHAI_VERSION=//p' .env | head -1 || true)"
PREV_PROXY="$( [ -f .env ] && sed -n 's/^KOHAI_PROXY_IPS=//p' .env | head -1 || true)"
PREV_PPORT="$( [ -f .env ] && sed -n 's/^KOHAI_PUBLIC_PORT=//p' .env | head -1 || true)"

# settings added to .env by hand (docs/commands.md, "Settings in .env") stay through every run of the installer
EXTRA_ENV="$( [ -f .env ] && grep -E '^[A-Za-z_][A-Za-z0-9_]*=' .env || true)"
if [ -z "${KOHAI_MODEL:-}" ] && [ -f .env ]; then KOHAI_MODEL="$(sed -n 's/^KOHAI_MODEL=//p' .env | head -1)"; fi

# resource limits of the container (docker-compose.yml): kept from .env when changed there, otherwise 3 processors
# (or all of them on a smaller machine; Docker refuses a limit above what the machine has) and 4 GB of memory
NCPU="$(nproc 2>/dev/null || echo 1)"
CPUS="$( [ -f .env ] && sed -n 's/^KOHAI_CPUS=//p' .env | head -1 || true)"
MEM_LIMIT="$( [ -f .env ] && sed -n 's/^KOHAI_MEM_LIMIT=//p' .env | head -1 || true)"
[ -n "$CPUS" ] || CPUS=3
CPUS="$(awk -v c="$CPUS" -v n="$NCPU" 'BEGIN{c+=0; if (c <= 0 || c > n) c = n; print c}')"
[ -n "$MEM_LIMIT" ] || MEM_LIMIT=4g

# the address people open: through the proxy, without a port when it is 443
PUB_PORT="${PROXY_PORT:-$PORT}"
if [ -n "$PROXY" ] && [ "$PUB_PORT" = 443 ] && [ "$SCHEME" = https ]; then PUB_URL="https://${DOMAIN:-$IP}"
else PUB_URL="$SCHEME://${DOMAIN:-$IP}:$PUB_PORT"; fi

( umask 077; cat > .env ) <<ENV
COMPOSE_PROJECT_NAME=kohai$SFX
KOHAI_KIND=$KIND
DATA_DIR=$DATA
BACKUP_DIR=$BACKUPS
PORT=$PORT
TZ=$TZ_NAME
MAILPIT_PORT=8025
MAILPIT_UI_PASS=$MAILPIT_PASS
KOHAI_HTTPS=$HTTPS
KOHAI_HOSTS=${DOMAIN:+$DOMAIN,}${FQDN:+$FQDN,}$IP,$HOST,$HOST.local,localhost
KOHAI_URL=$PUB_URL
KOHAI_PROXY_IPS=$PROXY
KOHAI_PUBLIC_PORT=$PROXY_PORT
KOHAI_DOMAIN=$DOMAIN
KOHAI_ACME=$ACME
KOHAI_ACME_EMAIL=$ACME_EMAIL
KOHAI_EDGE_NET=$EDGE_NET
COMPOSE_FILE=docker-compose.yml$([ "$ACME" = 1 ] && echo :docker-compose.acme.yml)
KOHAI_SMTP_HOST=$([ "$DEMO" = "1" ] && echo mailpit)
KOHAI_SMTP_PORT=$([ "$DEMO" = "1" ] && echo 1025 || echo 587)
KOHAI_SETUP=$SETUP
KOHAI_VERSION=$VER
KOHAI_CPUS=$CPUS
KOHAI_MEM_LIMIT=$MEM_LIMIT
ENV
while IFS= read -r line; do
  k="${line%%=*}"
  if [ -n "$k" ] && ! grep -q "^$k=" .env; then printf '%s\n' "$line" >> .env; fi
done <<< "$EXTRA_ENV"
chmod 600 .env
# the kept copy goes by the kind as it is now: a first install that chose "a public network" in the questions kept
# its settings in the organization's place, /etc/kohai
ENV_KEEP="/etc/kohai$SFX/kohai.env"
mkdir -p "$(dirname "$ENV_KEEP")"; chmod 700 "$(dirname "$ENV_KEEP")"; cp .env "$ENV_KEEP"; chmod 600 "$ENV_KEEP"
[ "${ENV_BACK:-0}" = 1 ] && ok "The settings of the last install came back from $ENV_KEEP"
ok "$([ "$KIND" = public ] && echo "A public network" || echo "An organization"), port $PORT, data in $DATA"

# The settings of the certificate's proxy (acme.sh). KOHAI_ACME_CA in .env points it to another authority (a test one).
if [ "$ACME" = 1 ]; then
  mkdir -p "$DATA/acme/data" "$DATA/acme/config"
  CADDY_SUM="$(sha256sum "$DATA/acme/Caddyfile" 2>/dev/null | cut -d' ' -f1 || true)"
  acme_caddyfile "$DOMAIN" "$ACME_EMAIL" "$(sed -n 's/^KOHAI_TLS_CLASSIC=//p' .env | head -1)" "$(sed -n 's/^KOHAI_ACME_CA=//p' .env | head -1)" > "$DATA/acme/Caddyfile.new"
  mv "$DATA/acme/Caddyfile.new" "$DATA/acme/Caddyfile"
  CADDY_NEW=0; [ "$CADDY_SUM" = "$(sha256sum "$DATA/acme/Caddyfile" | cut -d' ' -f1)" ] || CADDY_NEW=1
  chmod 644 "$DATA/acme/Caddyfile"; chmod 700 "$DATA/acme/data" "$DATA/acme/config"
  ok "The public certificate: Let's Encrypt, for $DOMAIN${ACME_EMAIL:+, contact $ACME_EMAIL}"
elif [ "$WAS_ACME" = 1 ]; then
  ok "Without the public certificate: back to the certificate made here. What Let's Encrypt gave is kept in $DATA/acme."
fi

# 2b. The language model for search and suggestions by meaning and for written answers, on the CPU.
#     By the machine's memory: 3 GB or more gets bge-m3 (about 570 MB, the stronger one), less gets MiniLM (120 MB).
#     KOHAI_MODEL=bge-m3 or minilm chooses; KOHAI_MODEL=off downloads nothing. Without a model everything works by words.
fetch_checked() {  # url, file, sha256
  # an offline package (make-offline.sh) carries the files: they are copied, and checked against the same hash
  local off; off="offline/models/${2#"$DATA"/models/}"
  if [ ! -f "$2" ] && [ -f "$off" ]; then cp "$off" "$2"; fi
  if echo "$3  $2" | sha256sum -c --status 2>/dev/null; then return 0; fi
  curl -fsSL --connect-timeout 15 --retry 2 "$1" -o "$2.part" || return 1
  echo "$3  $2.part" | sha256sum -c --status || { rm -f "$2.part"; return 1; }
  mv "$2.part" "$2"
}
get_model() {
  local want="${KOHAI_MODEL:-}" mem
  mem="$(awk '/MemTotal/{print int($2/1048576)}' /proc/meminfo 2>/dev/null || echo 0)"
  [ -z "$want" ] || [ "$want" = on ] && { [ "${mem:-0}" -ge 3 ] && want=bge-m3 || want=minilm; }
  if [ "$want" = bge-m3 ]; then
    local d="$DATA/models/bge-m3" u="https://huggingface.co/Xenova/bge-m3/resolve/4de13258303883538bd53b696b452bf8099f0858"
    mkdir -p "$d"
    fetch_checked "$u/onnx/model_quantized.onnx" "$d/model.onnx" 0826f8c1ab9edf1801db86c61919d4d108e8bfc0b809ec823ad366882ff0b77d || return 1
    fetch_checked "$u/tokenizer.json" "$d/tokenizer.json" 6710678b12670bc442b99edc952c4d996ae309a7020c1fa0096dd245c2faf790 || return 1
    rm -rf "$DATA/models/minilm"   # one model at a time: the stronger one replaces the small one
  else
    local d="$DATA/models/minilm" u="https://huggingface.co/sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2/resolve/e8f8c211226b894fcb81acc59f3b34ba3efd5f42" f sum
    case "$(uname -m)" in
      aarch64|arm64) f="onnx/model_qint8_arm64.onnx"; sum="783fea82d71a58179b830a4dbd2d58447e640609e98eedf9ffa12622d375a672" ;;
      *)             f="onnx/model_quint8_avx2.onnx"; sum="98a01d88b7de996cdea58c32ca71208c09968d143798814b2ea09d3439dc334f" ;;
    esac
    mkdir -p "$d"
    fetch_checked "$u/$f" "$d/model.onnx" "$sum" || return 1
    fetch_checked "$u/tokenizer.json" "$d/tokenizer.json" 2c3387be76557bd40970cec13153b3bbf80407865484b209e655e5e4729076b8 || return 1
    rm -rf "$DATA/models/bge-m3"
  fi
  # the posts' vectors belong to one model: the server makes them again only when the model changed
  [ "$(cat "$DATA/models/current" 2>/dev/null)" = "$want" ] || rm -f "$DATA/models/index.npz"
  printf '%s\n' "$want" > "$DATA/models/current"
  chown -R 10001:10001 "$DATA/models"
}
if [ "${KOHAI_MODEL:-on}" != "off" ]; then
  run --soft "The language model for search by meaning" get_model || warn "The language model did not download. Search and written answers work by words; run the install again later to add it."
fi

# 3. Build and start
step "Building"
PROFILE=""
[ "$DEMO" = "1" ] && PROFILE="--profile demo"
[ -f "$DATA/kohai.db" ] || note "The first time takes a few minutes."
# The machine's trusted certificates go into the image (before a large organization): a network that
# inspects HTTPS on the way out, or a mail server with the organization's own certificate, is trusted inside the
# server exactly as on the machine. Without it the build stops on the Python packages and the test email fails.
cp /etc/ssl/certs/ca-certificates.crt host-ca.crt 2>/dev/null || : > host-ca.crt
# a proxy the machine goes out through (in the environment or in /etc/environment) is given to the build as well
BUILD_ARGS=()
for v in HTTP_PROXY HTTPS_PROXY NO_PROXY http_proxy https_proxy no_proxy; do
  val="${!v:-}"
  [ -z "$val" ] && [ -f /etc/environment ] && val="$(sed -n "s/^$v=[\"']\{0,1\}\([^\"']*\)[\"']\{0,1\}$/\1/p" /etc/environment | head -1)"
  [ -n "$val" ] && BUILD_ARGS+=(--build-arg "$v=$val")
done
# The Python base image from Docker Hub, kept on this machine as kohai-base:3.13-slim. Docker Hub limits pulls per
# address (100 in 6 hours without an account) and answers 429 past it, so a whole office behind one address can be
# refused. A fresh copy is tried each time, three times with a short wait; when Docker
# Hub does not answer, the copy already kept here is used.
BASE_STATE=/tmp/kohai-base.state
base_pull() {
  local i
  for i in 1 2 3; do
    if docker pull -q python:3.13-slim && docker tag python:3.13-slim kohai-base:3.13-slim; then echo fresh >"$BASE_STATE"; return 0; fi
    [ "$i" -lt 3 ] && sleep $((i * ${KOHAI_PULL_WAIT:-10}))
  done
  if docker image inspect kohai-base:3.13-slim >/dev/null 2>&1; then echo kept >"$BASE_STATE"; else echo none >"$BASE_STATE"; fi
  return 0
}
# A network with no way out (the install stopped at the first download): an offline package made by
# make-offline.sh on a machine with internet carries the server image, so nothing is pulled or built here.
if [ -f offline/kohai-image.tar.gz ]; then
  run "The server image, from the offline package" docker load -i offline/kohai-image.tar.gz
  docker image inspect kohai:local >/dev/null 2>&1 || die "offline/kohai-image.tar.gz has no kohai:local image. Make the package again with make-offline.sh."
else
run --soft "The newest Android app" ./get-app.sh || note "The Android app was not downloaded. An app that is already here stays; to add one: sudo kohai app FILE.apk"
run "The Python base image" base_pull
case "$(cat "$BASE_STATE" 2>/dev/null)" in
  fresh) ;;
  kept) warn "Docker Hub did not answer, so the copy of the base image already on this machine is used." ;;
  *) die "Docker Hub did not give the Python base image (it limits pulls per address; see $UI_LOG). Try again in an hour, or sign in once with: sudo docker login" ;;
esac
rm -f "$BASE_STATE"
BUILD_ARGS+=(--build-arg BASE=kohai-base:3.13-slim)
run "The server image" docker compose build "${BUILD_ARGS[@]}" app
KNOWN="$(docker run --rm --entrypoint cat kohai:local /srv/kohai/known-issues.txt 2>/dev/null | grep -E '^[a-z0-9._-]+ +[0-9][^ ]* +[A-Z]|did not run' || true)"
[ -z "$KNOWN" ] || warn "The package check reports: $(printf '%s' "$KNOWN" | tr -s ' ' | paste -sd ';' - | sed 's/;/; /g'). The install goes on. A new Kohai version brings the fix when there is one."
fi
[ "$DEMO" = "1" ] && run "The test inbox (Mailpit)" docker compose pull -q mailpit
[ "$ACME" = 1 ] && run "The certificate's proxy (Caddy)" docker compose pull -q caddy

step "Data"

RESTORED=0
if [ -n "$RESTORE" ]; then
  docker compose stop app >/dev/null 2>&1 || true
  if [ -f "$DATA/kohai.db" ]; then
    run "A backup of what is there now" docker compose run --rm -T app python -m app.cli backup
  fi
  RT="$(mktemp -d)"
  if [ -n "${KOHAI_BACKUP_PASS:-}" ]; then
    RD="$(mktemp -d)"; cp "$RESTORE" "$RD/in.kbak"; chmod 755 "$RD"; chmod 644 "$RD/in.kbak"
    docker compose run --rm -T -e KOHAI_BACKUP_PASS -v "$RD:/restore" --user 0 app python -m app.cli decrypt-backup /restore/in.kbak /restore/out.zip >>"$UI_LOG" 2>&1 \
      || { rm -rf "$RD" "$RT"; die "The backup did not open: a wrong passphrase, or the file was changed or cut."; }
    unzip -Z1 "$RD/out.zip" 2>/dev/null | grep -x 'kohai.db' >/dev/null || { rm -rf "$RD" "$RT"; die "The opened backup has no kohai.db inside."; }
    unzip -q "$RD/out.zip" -d "$RT"; rm -rf "$RD"; unset KOHAI_BACKUP_PASS
    ok "The encrypted backup opened"
  else
    unzip -q "$RESTORE" -d "$RT"
  fi
  # nothing in the backup may point outside the data folder
  if [ -n "$(find "$RT" -mindepth 1 \( -type l -o -path '*/../*' \) -print -quit)" ]; then rm -rf "$RT"; echo "The backup has links or odd paths. Not restoring."; exit 1; fi
  rm -f "$DATA/kohai.db" "$DATA/kohai.db-wal" "$DATA/kohai.db-shm"
  mv "$RT/kohai.db" "$DATA/kohai.db"
  [ -f "$RT/branding.json" ] && mv "$RT/branding.json" "$DATA/branding.json"
  if [ -d "$RT/media" ]; then
    rm -rf "${DATA:?}/media"; mv "$RT/media" "$DATA/media"
  else
    warn "This backup was made without the files (pictures, files and videos). The files that are here now stay."
  fi
  rm -rf "$RT"
  chown -R 10001:10001 "$DATA"
  ok "Restored from $(basename "$RESTORE")"
  RESTORED=1
fi

FIRST=0
if [ "$RESTORED" = "1" ]; then
  :
elif [ "$SETUP" = "web" ] && [ -f "$DATA/kohai.db" ]; then
  ok "The setup wizard in the browser still waits. Nothing to back up yet."
elif [ ! -f "$DATA/kohai.db" ]; then
  FIRST=1
  if [ "$SETUP" != "web" ]; then
    EMAIL="${EMAIL:-admin@$HOST.local}"
    LOGIN="$(docker compose run --rm -T app python -m app.cli init --org "$ORG" --lang "$LANG_" --email "$EMAIL")"
    ok "A new organization${ORG:+: $ORG}"
  else
    ok "Empty. The setup wizard in the browser fills it."
  fi
else
  # an update: a backup before the new version touches the database
  run "A backup before the update" docker compose run --rm -T app python -m app.cli backup
fi
if [ "$DEMO" = "1" ]; then
  if [ "$FIRST" = "0" ] && [ "$(docker compose run --rm -T app python -m app.cli has-data | tr -d '\r')" = "yes" ] && [ "$REPLACE" != "1" ]; then
    die "This system already has people or posts, and --demo would replace all of it with the sample organization. Nothing was changed. If that is what you want: sudo ./install.sh --demo --replace-data (a backup goes to $BACKUPS first)"
  fi
  DEMOPW="$(docker compose run --rm -T app python -m app.cli demo --lang "$LANG_")"
  ok "The sample organization: 6 people, posts and an onboarding path"
  LOGIN=""
fi
if [ "$RESET" = "1" ]; then
  LOGIN="$(docker compose run --rm -T app python -m app.cli reset-admin)"
  ok "A new temporary password for the administrator"
fi

step "Starting"
# shellcheck disable=SC2086
run "The containers" docker compose $PROFILE up -d --remove-orphans
# asked from inside the container (post-quantum TLS only, which the host's curl may not offer)
wait_up() { for _ in $(seq 1 30); do timeout 10 docker compose exec -T app python -c "import ssl,urllib.request;urllib.request.urlopen('$SCHEME://127.0.0.1:8080/api/health',timeout=4,context=ssl._create_unverified_context())" >/dev/null 2>&1 && return 0; sleep 1; done
            docker compose logs --no-color --tail 30 app; return 1; }
run "The server answers" wait_up
# new settings for a proxy that was already running (another name, another contact): it starts again to read them.
# The file is mounted as it is, so the container is made again and not only told to reload.
if [ "$ACME" = 1 ] && [ "${CADDY_NEW:-0}" = 1 ] && [ -n "${CADDY_SUM:-}" ]; then
  run "The certificate's proxy, with the new settings" docker compose up -d --force-recreate caddy
fi
# The public certificate: asked from inside the container too (see wait_up), by the name, checked against the public
# authorities. Up to 45 seconds; when it is not there by then the proxy goes on trying by itself, and Kohai's own port
# works meanwhile.
ACME_OK=""
acme_wait() { local u; for _ in $(seq 1 15); do u="$(acme_seen "$DOMAIN" || true)"; [ -n "$u" ] && { echo "$u" > /tmp/kohai-acme.until; return 0; }; sleep 3; done; return 1; }
if [ "$ACME" = 1 ]; then
  rm -f /tmp/kohai-acme.until
  if run --soft "The certificate from Let's Encrypt" acme_wait; then ACME_OK="$(cat /tmp/kohai-acme.until 2>/dev/null || true)"; fi
  rm -f /tmp/kohai-acme.until
fi

# the short command for everything on this server (kohai help)
chmod 755 kohai.sh install.sh update.sh backup.sh 2>/dev/null || true
ln -sf "$(pwd)/kohai.sh" "/usr/local/bin/kohai$SFX"
FP=""; [ "$HTTPS" = "1" ] && FP="$(openssl x509 -noout -fingerprint -sha256 -in "$DATA/tls/cert.pem" | cut -d= -f2)"

# Phones on the same network find the server by itself (mDNS, _kohai._tcp), so nobody types an address.
# The record carries the certificate fingerprint, so the app trusts this server without asking.
announce() {
  command -v avahi-daemon >/dev/null 2>&1 || { apt-get update -qq && apt-get install -y -qq avahi-daemon; }
  mkdir -p /etc/avahi/services
  cat > "/etc/avahi/services/kohai$SFX.service" <<SVC
<?xml version="1.0" standalone='no'?>
<!DOCTYPE service-group SYSTEM "avahi-service.dtd">
<service-group>
  <name replace-wildcards="yes">Kohai$([ "$KIND" = public ] && echo " public network") on %h</name>
  <service>
    <type>_kohai._tcp</type>
    <port>$PUB_PORT</port>
    <txt-record>kind=$KIND</txt-record>
    <txt-record>host=${DOMAIN:-$IP}</txt-record>
    <txt-record>tls=$HTTPS</txt-record>
    $([ "$ACME" = 1 ] || echo "${FP:+<txt-record>fp=$FP</txt-record>}")
  </service>
</service-group>
SVC
  systemctl enable --now avahi-daemon >/dev/null 2>&1 || true
  systemctl reload avahi-daemon >/dev/null 2>&1 || systemctl restart avahi-daemon
}
if [ "${KOHAI_NO_MDNS:-0}" = 1 ]; then :
elif ( announce ) >>"$UI_LOG" 2>&1; then ok "Phones on this network find the server by itself"
else warn "The network announcement (avahi) did not start. Phones connect with the address or a QR code."; fi

URL_SHOW="$PUB_URL"
echo
printf '  %s✔ Kohai is running.%s\n\n' "$C_G" "$C_OFF"
if [ "$ACME" = 1 ]; then
  kv "Open" "${C_W}$URL_SHOW${C_OFF}" "One DNS record: $DOMAIN to this machine. Ports 80 and 443 open from the internet."
elif [ -n "$PROXY" ]; then
  kv "Open" "${C_W}$URL_SHOW${C_OFF}" "Through the proxy. One DNS record only: ${DOMAIN:-the name} to the proxy, ${PROXY%%[ ,]*}."
else
  kv "Open" "${C_W}$URL_SHOW${C_OFF}" "$([ -n "$DOMAIN" ] && echo "The DNS name $DOMAIN needs to point to $IP.")"
fi
if [ "$SETUP" = "web" ]; then
  SCODE="$(docker compose run --rm -T app python -m app.cli setup-code 2>/dev/null | tr -d '\r')"
  kv "Setup code" "${C_W}$SCODE${C_OFF}" "The browser asks for it first. To see it again: kohai$SFX setup-code"
fi
if [ -n "${LOGIN:-}" ] && [ "$LOGIN" != "exists" ]; then
  kv "Administrator" "${LOGIN%% *}, temporary password ${C_W}${LOGIN#* }${C_OFF}" "A new password is chosen at the first sign-in. The temporary one works for 72 hours."
fi
[ -n "${DEMOPW:-}" ] && kv "Sample people" "admin, dana, yossi, noa, eli, ron" "Temporary password for all of them: $DEMOPW"
if [ "$ACME" = 1 ]; then
  if [ -n "$ACME_OK" ]; then kv "Certificate" "${C_G}From Let's Encrypt${C_OFF}, good until $(date -d "$ACME_OK" '+%d.%m.%Y' 2>/dev/null || echo "$ACME_OK")" "Renewed by itself, about a month before it ends."
  else
    kv "Certificate" "${C_Y}Let's Encrypt has not given it yet${C_OFF}" "The proxy goes on trying by itself. Usual reasons: the DNS record is not there yet, or port 80 does not reach this machine from the internet."
    acme_why
    kv "" "kohai$SFX cert" "shows where it stands and the proxy's last lines. Meanwhile: https://$IP:$PORT with the certificate made here. To give up on it: kohai$SFX cert local"
  fi
elif [ -n "$FP" ]; then
  if [ -f "$DATA/tls/.org" ]; then kv "Certificate" "The organization's"
  else kv "Certificate" "${FP:0:47}"; kv "" "${FP:48}" "Made here. The browser warns once: compare this fingerprint with the one it shows."; fi
fi
[ "$DEMO" = "1" ] && kv "Test inbox" "http://$IP:8025" "User admin, password $MAILPIT_PASS. Every email the system sends, until a mail server is set in Settings."
kv "Backups" "$BACKUPS" "Weekly unless Settings, Backup says otherwise."
# the proxy's files, in this same run: when the proxy is new or changed, or
# the certificate changed (renewed, a new name, the organization's)
if [ -n "$PROXY" ] && [ -n "$FP" ] && [ "$ACME" != 1 ]; then
  if [ "$PROXY" != "$PREV_PROXY" ] || [ "${PROXY_PORT:-}" != "$PREV_PPORT" ]; then ./kohai.sh --as "kohai$SFX" proxy files || true
  elif [ "$FP" != "${FP_BEFORE:-}" ]; then
    warn "The certificate changed. The proxy needs the new one:"
    ./kohai.sh --as "kohai$SFX" proxy files || true
  fi
fi
kv "Commands" "kohai$SFX help"
if [ "$RESTORED" = "1" ]; then
  echo; note "Restored from $RESTORE. If it came from another machine, type the mail server password again in Settings."
elif [ "$SETUP" = "web" ]; then
  echo; note "Next: open the address above and finish the setup in the browser, with the setup code."
elif [ "$FIRST" = "0" ] && [ -z "${LOGIN:-}" ] && [ -z "${DEMOPW:-}" ]; then
  # a settings change (proxy, name, port, certificate) is not an update ("kohai proxy" said "Updated to 1.0")
  if [ -n "$PREV_VER" ] && [ "$PREV_VER" = "$VER" ]; then echo; note "The settings were applied. The data stayed in $DATA."
  elif [ -z "$PREV_VER" ]; then echo; note "The data of an earlier installation was found in $DATA and kept, with its administrator. A forgotten password: kohai$SFX reset-admin. To start empty: kohai$SFX purge, then install again."
  else echo; note "Updated to $VER. The data stayed in $DATA. A forgotten administrator password: kohai$SFX reset-admin"; fi
fi
# the organization's certificate chosen in the questions: it goes up in the browser, where it always did; the local one serves until then
if [ "${ORG_CERT:-0}" = 1 ]; then
  echo; note "The organization's certificate: upload it with its key $([ "$SETUP" = web ] && echo "in step 4 of the setup wizard" || echo "in Settings, Certificate"). No files yet: kohai$SFX cert request prints a request for AD CS."
fi
echo
