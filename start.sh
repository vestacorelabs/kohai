#!/bin/sh
# Starts the server. With KOHAI_HTTPS=1 and a certificate in /data/tls (made by install.sh),
# it serves HTTPS on the same port; otherwise plain HTTP (tests only).
set -e
# the machine's trusted certificates, so a mail server or syslog with the organization's own certificate is trusted
# (install.sh copies them into the image as host-ca.crt)
if [ -s /srv/kohai/host-ca.crt ]; then export SSL_CERT_FILE=/srv/kohai/host-ca.crt REQUESTS_CA_BUNDLE=/srv/kohai/host-ca.crt; fi
# no --limit-concurrency: in the slowloris test (1,500 half-open connections) it made the server answer 503 to everyone;
# without it those connections cost about 1 MB per 20 and the rest of the site kept working
# a certificate the server cannot load would stop it from starting, again and again:
# then the previous pair comes back from /data/tls/prev, and the server starts with it
tls_ok() { python -c "import ssl,sys; ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER).load_cert_chain('/data/tls/cert.pem','/data/tls/key.pem')" 2>/dev/null; }
if [ "${KOHAI_HTTPS:-0}" = "1" ] && [ -f /data/tls/cert.pem ] && ! tls_ok && [ -f /data/tls/prev/cert.pem ] && [ -f /data/tls/prev/key.pem ]; then
  echo "The certificate in /data/tls does not load. Going back to the previous one (kept in /data/tls/bad)." >&2
  mkdir -p /data/tls/bad && cp /data/tls/cert.pem /data/tls/key.pem /data/tls/bad/ 2>/dev/null || true
  cp /data/tls/prev/cert.pem /data/tls/cert.pem && cp /data/tls/prev/key.pem /data/tls/key.pem && chmod 600 /data/tls/key.pem
  if [ -f /data/tls/prev/.local ]; then
    for n in .local ca.pem ca.key; do [ -f "/data/tls/prev/$n" ] && cp "/data/tls/prev/$n" "/data/tls/$n"; done
    rm -f /data/tls/.org
  fi
fi
if [ "${KOHAI_HTTPS:-0}" = "1" ] && [ -f /data/tls/cert.pem ] && [ -f /data/tls/key.pem ]; then
  # the same uvicorn settings, with the HTTPS key exchange post-quantum only (app/serve.py)
  exec python -m app.serve /data/tls/cert.pem /data/tls/key.pem
fi
exec uvicorn app.main:app --host 0.0.0.0 --port 8080 --no-server-header --no-proxy-headers --backlog 2048 --timeout-keep-alive 5
