#!/usr/bin/env bash
# Kohai: a free public certificate from Let's Encrypt, fetched and renewed by a small proxy (Caddy) that is installed
# with Kohai. This file is read by install.sh and by kohai.sh; it does nothing when run by itself.
#
#   sudo ./install.sh --cert-public [--acme-email you@example.com]     or:  sudo kohai cert public [EMAIL]
#   sudo kohai cert local                                               back to the certificate made here
#
# What it needs, and what install.sh checks before it starts:
#   - a name for the server (--domain) with a DNS record that points to this machine
#   - ports 80 and 443 of this machine free, and open from the internet (Let's Encrypt checks the name on port 80)
# The proxy answers on 443 with the public certificate and passes every request to Kohai over HTTPS, checked against
# Kohai's own local root. Kohai reads the person's address from the proxy only (the proxy's network is the one
# address range listed in KOHAI_PROXY_IPS).

# The network the proxy and Kohai share. One small private range; another one goes in .env as KOHAI_EDGE_NET.
# shellcheck disable=SC2034  # read by install.sh
ACME_EDGE_DEFAULT="10.253.77.0/29"

# acme_caddyfile DOMAIN [EMAIL] [CLASSIC] [CA_URL] [CA_ROOT] [HTTP_PORT] [HTTPS_PORT] [UPSTREAM] [UPSTREAM_CA]
# Prints the proxy's settings. The last five are for tests (a test authority on other ports).
acme_caddyfile() {
  local domain="$1" email="${2:-}" classic="${3:-0}" ca="${4:-}" caroot="${5:-}" hp="${6:-}" sp="${7:-}"
  local up="${8:-app:8080}" upca="${9:-/kohai-ca.pem}" curves="x25519mlkem768"
  # the same choice as Kohai's own port (app/serve.py): a post-quantum key exchange only, unless KOHAI_TLS_CLASSIC=1
  [ "$classic" = 1 ] && curves="$curves x25519 secp256r1 secp384r1"
  printf '# Made by install.sh for %s. Changed with: kohai cert public | kohai cert local\n' "$domain"
  if [ -n "$hp$sp" ]; then
    printf '{\n'
    [ -n "$hp" ] && printf '\thttp_port %s\n' "$hp"
    [ -n "$sp" ] && printf '\thttps_port %s\n' "$sp"
    printf '}\n'
  fi
  printf '%s {\n' "$domain"
  printf '\ttls {\n\t\tcurves %s\n\t\tissuer acme {\n' "$curves"
  [ -n "$email" ] && printf '\t\t\temail %s\n' "$email"
  [ -n "$ca" ] && printf '\t\t\tdir %s\n' "$ca"
  [ -n "$caroot" ] && printf '\t\t\ttrusted_roots %s\n' "$caroot"
  # the name is checked over plain HTTP on port 80 only: one way, the same on every run
  printf '\t\t\tdisable_tlsalpn_challenge\n\t\t}\n\t}\n'
  # videos up to the size set in Kohai
  printf '\trequest_body {\n\t\tmax_size 2100MB\n\t}\n'
  printf '\treverse_proxy https://%s {\n' "$up"
  # the address of the person as this proxy saw it, never what the request claims
  printf '\t\theader_up X-Real-IP {remote_host}\n\t\theader_up X-Forwarded-For {remote_host}\n\t\theader_up X-Forwarded-Proto https\n'
  printf '\t\ttransport http {\n\t\t\ttls_server_name %s\n\t\t\ttls_trust_pool file %s\n\t\t\tresponse_header_timeout 600s\n\t\t}\n\t}\n}\n' "$domain" "$upca"
}

# A valid contact address, or empty.
acme_valid_email() { [ -z "$1" ] || printf '%s' "$1" | grep -Eq '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$'; }

# The IPv4 addresses the name resolves to, one per line (empty when there is no record).
acme_resolve() { getent ahostsv4 "$1" 2>/dev/null | awk '{print $1}' | sort -u; }

# This machine's address as the internet sees it (a machine in a cloud often has only a private one). Empty when
# nobody answered within a few seconds: the check then goes by the machine's own addresses.
acme_public_ip() {
  local u a
  for u in https://api.ipify.org https://ipv4.icanhazip.com https://checkip.amazonaws.com; do
    a="$(curl -fsS --max-time 4 "$u" 2>/dev/null | tr -d ' \r\n')" || a=""
    if printf '%s' "$a" | grep -Eq '^([0-9]{1,3}\.){3}[0-9]{1,3}$'; then printf '%s' "$a"; return 0; fi
  done
  return 0
}

# acme_dns_state DOMAIN "LOCAL IPS" [PUBLIC_IP]
# Prints one word and the addresses found: ok | none | other. "ok": the name points to this machine.
acme_dns_state() {
  local domain="$1" mine="$2" pub="${3:-}" got a
  got="$(acme_resolve "$domain" | tr '\n' ' ')"
  [ -n "${got// /}" ] || { echo "none"; return 0; }
  for a in $got; do
    case " $mine $pub " in *" $a "*) echo "ok $got"; return 0 ;; esac
  done
  echo "other $got"
}

# Who listens on a TCP port of this machine: empty when it is free.
acme_port_owner() {
  ss -ltnpH "sport = :$1" 2>/dev/null | sed -n 's/.*users:(("\([^"]*\)".*/\1/p' | sort -u | tr '\n' ' ' \
    || true
}
acme_port_busy() { [ -n "$(ss -ltnH "sport = :$1" 2>/dev/null)" ]; }

# acme_seen DOMAIN: the end date of the certificate the proxy shows for the name, checked against the public
# authorities. Empty when there is none yet. Asked from inside Kohai's container: its Python offers the post-quantum
# key exchange, which the machine's own curl may not (Ubuntu 24.04 has OpenSSL 3.0).
ACME_PY='import socket, ssl, sys
s = ssl.create_default_context().wrap_socket(socket.create_connection(("caddy", 443), 5), server_hostname=sys.argv[1])
print(s.getpeercert()["notAfter"])'
acme_seen() {
  # shellcheck disable=SC2016  # the inner shell expands these, inside the container
  timeout 12 docker compose exec -T -e ACME_PY="$ACME_PY" app sh -c '[ -s /srv/kohai/host-ca.crt ] && export SSL_CERT_FILE=/srv/kohai/host-ca.crt; exec python -c "$ACME_PY" "$0"' "$1" </dev/null 2>/dev/null | tr -d '\r'
}

# The proxy's last lines that say why a certificate did not arrive, short enough to read.
acme_why() {
  docker compose logs --no-color --tail 200 caddy 2>/dev/null | grep -E '"level":"(error|warn)"' | tail -3 \
    | sed -E 's/.*"msg":"([^"]*)".*"(error|problem)":"?([^"]{0,220}).*/    \1: \3/; s/\\"/"/g' || true
}
