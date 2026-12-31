"""The certificate and the proxy, from the site's settings and from "kohai proxy files".
One place makes the proxy files, so the site and the command give the same ZIP.

The certificate lives in /data/tls, written by install.sh: cert.pem + key.pem, and with a local one also the local root
(ca.pem) and a ".local" mark; the organization's own certificate has an ".org" mark instead. The root's key is not
here at all: install.sh keeps it in /etc/kohai on the machine, outside the data folder."""
import datetime
import io
import ipaddress
import os
import shutil
import ssl
import tempfile
import time
import zipfile

from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec, rsa
from cryptography.x509.oid import ExtendedKeyUsageOID

from . import config

def _dir():
    return os.path.join(str(config.DATA_DIR), "tls")


def _read(name):
    try:
        with open(os.path.join(_dir(), name), "rb") as f:
            return f.read()
    except OSError:
        return None


def fingerprint(cert):
    return ":".join(f"{b:02X}" for b in cert.fingerprint(hashes.SHA256()))


def _names(cert):
    try:
        san = cert.extensions.get_extension_for_class(x509.SubjectAlternativeName).value
    except x509.ExtensionNotFound:
        return []
    return [str(n) for n in san.get_values_for_type(x509.DNSName)] + [str(n) for n in san.get_values_for_type(x509.IPAddress)]


def info():
    """What the settings page shows: for which names, until when, what kind, the fingerprint."""
    raw = _read("cert.pem")
    if not raw:
        return {"https": False}
    cert = x509.load_pem_x509_certificates(raw)[0]
    until = cert.not_valid_after_utc
    org = os.path.exists(os.path.join(_dir(), ".org"))
    if os.environ.get("KOHAI_ACME", "") == "1":
        # the certificate people see comes from Let's Encrypt, through the proxy installed with Kohai (acme.sh); the
        # one in this folder only secures the way between that proxy and Kohai, and nobody installs its root
        return {"https": True, "kind": "public", "names": [os.environ.get("KOHAI_DOMAIN", "").strip()], "root": False}
    return {"https": True, "names": _names(cert), "until": int(until.timestamp()),
            "days": (until - datetime.datetime.now(datetime.timezone.utc)).days,
            "kind": "org" if org else "local", "fp": fingerprint(cert),
            "root": bool(not org and _read("ca.pem"))}


def root_pem():
    """The local root, to install on computers. Not secret: it is the public half."""
    if os.path.exists(os.path.join(_dir(), ".org")):
        return None
    return _read("ca.pem")


class CertError(ValueError):
    pass


def _covers(names, host):
    host = host.lower()
    for n in names:
        n = n.lower()
        if n == host or (n.startswith("*.") and host.count(".") >= 2 and host.split(".", 1)[1] == n[2:]):
            return True
    return False


def check_pair(cert_pem: bytes, key_pem: bytes, domain: str):
    """The organization's certificate (checks a browser and the server itself would make).
    Only certificates in the certificate file, never a key; the site's own certificate is the one the key opens (put
    first, whatever the order in the file); a server certificate (not a CA, for websites); each one in the chain signed
    by the next; valid now; for the site's name, or without a name, for one of the server's addresses; and the server
    can load it (a 1024-bit key passed the checks and the server then failed to start). Returns (leaf, PEM to write)."""
    if b"PRIVATE KEY" in cert_pem:
        raise CertError("tls.keyInCert")
    try:
        chain = x509.load_pem_x509_certificates(cert_pem)
    except ValueError:
        raise CertError("tls.badCert")
    try:
        key = serialization.load_pem_private_key(key_pem, password=None)
    except TypeError:
        raise CertError("tls.keyPass")  # a key with a passphrase: the server cannot open it unattended
    except ValueError:
        raise CertError("tls.badKey")
    if not isinstance(key, (rsa.RSAPrivateKey, ec.EllipticCurvePrivateKey)):
        raise CertError("tls.badKey")
    if isinstance(key, rsa.RSAPrivateKey) and key.key_size < 2048:
        raise CertError("tls.weak")
    pub = lambda k: k.public_bytes(serialization.Encoding.DER, serialization.PublicFormat.SubjectPublicKeyInfo)
    mine = [c for c in chain if pub(c.public_key()) == pub(key.public_key())]
    if not mine:
        raise CertError("tls.mismatch")
    leaf = mine[0]
    chain = [leaf] + [c for c in chain if c is not leaf]
    try:
        bc = leaf.extensions.get_extension_for_class(x509.BasicConstraints).value
        if bc.ca:
            raise CertError("tls.notServer")
    except x509.ExtensionNotFound:
        pass
    try:
        eku = leaf.extensions.get_extension_for_class(x509.ExtendedKeyUsage).value
        if ExtendedKeyUsageOID.SERVER_AUTH not in eku:
            raise CertError("tls.notServer")
    except x509.ExtensionNotFound:
        pass
    for child, parent in zip(chain, chain[1:]):
        try:
            child.verify_directly_issued_by(parent)
        except Exception:
            raise CertError("tls.chain")
    now = datetime.datetime.now(datetime.timezone.utc)
    if leaf.not_valid_after_utc < now or leaf.not_valid_before_utc > now:
        raise CertError("tls.expired")
    names = _names(leaf)
    if domain:
        if not _covers(names, domain):
            raise CertError("tls.noName")
    elif not any(_covers(names, h) for h in config.ALLOWED_HOSTS if h and h != "*" and h != "localhost"):
        raise CertError("tls.noName")
    out = b"".join(c.public_bytes(serialization.Encoding.PEM) for c in chain)
    d = tempfile.mkdtemp()
    try:
        cp, kp = os.path.join(d, "c.pem"), os.path.join(d, "k.pem")
        with open(cp, "wb") as f:
            f.write(out)
        with open(kp, "wb") as f:
            f.write(key_pem)
        try:
            ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER).load_cert_chain(cp, kp)
        except (ssl.SSLError, OSError):
            raise CertError("tls.load")
    finally:
        shutil.rmtree(d, ignore_errors=True)
    return leaf, out


def install_org(cert_pem: bytes, key_pem: bytes):
    """Writes the organization's certificate in place of the local one, as "kohai cert FILE KEY" does. The server
    reads it when it starts again."""
    d = _dir()
    tmp_c, tmp_k = os.path.join(d, ".cert.new"), os.path.join(d, ".key.new")
    with open(tmp_k, "wb") as f:
        f.write(key_pem)
    os.chmod(tmp_k, 0o600)
    with open(tmp_c, "wb") as f:
        f.write(cert_pem)
    os.chmod(tmp_c, 0o644)
    prev = os.path.join(d, "prev")
    os.makedirs(prev, mode=0o700, exist_ok=True)
    for n in ("cert.pem", "key.pem"):
        if os.path.exists(os.path.join(d, n)):
            shutil.copy2(os.path.join(d, n), os.path.join(prev, n))
    os.replace(tmp_k, os.path.join(d, "key.pem"))
    os.replace(tmp_c, os.path.join(d, "cert.pem"))
    open(os.path.join(d, ".org"), "w").close()
    # the local certificate and its root are kept aside, not deleted: "kohai cert local" goes back to them, and
    # start.sh falls back to the previous pair if the server cannot load the new one
    prev = os.path.join(d, "prev")
    os.makedirs(prev, mode=0o700, exist_ok=True)
    for n in (".local", "ca.pem"):
        if os.path.exists(os.path.join(d, n)):
            os.replace(os.path.join(d, n), os.path.join(prev, n))


def _server_ip():
    for h in config.ALLOWED_HOSTS:
        try:
            ipaddress.ip_address(h)
            return h
        except ValueError:
            continue
    return "127.0.0.1"


NPM_ADVANCED = """client_max_body_size 2100m;
proxy_request_buffering off;
proxy_read_timeout 600s;
proxy_send_timeout 600s;
"""

SETUP_SH = """#!/usr/bin/env bash
# Run on the nginx machine, from this folder: sudo ./setup.sh
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"
[ "$(id -u)" -eq 0 ] || { echo "Run it with sudo: sudo ./setup.sh"; exit 1; }
command -v nginx >/dev/null 2>&1 || { apt-get update -qq && apt-get install -y -qq nginx; }
mkdir -p /etc/nginx/kohai
install -m 644 kohai.crt /etc/nginx/kohai/kohai.crt
install -m 600 kohai.key /etc/nginx/kohai/kohai.key
[ -f kohai-ca.pem ] && install -m 644 kohai-ca.pem /etc/nginx/kohai/kohai-ca.pem
# the new settings are tested before they stay: a broken file does not remain in conf.d
old=""; [ -f /etc/nginx/conf.d/kohai.conf ] && old="$(mktemp)" && cp /etc/nginx/conf.d/kohai.conf "$old"
install -m 644 kohai.conf /etc/nginx/conf.d/kohai.conf
if ! nginx -t; then
  if [ -n "$old" ]; then cp "$old" /etc/nginx/conf.d/kohai.conf; else rm -f /etc/nginx/conf.d/kohai.conf; fi
  echo "nginx did not accept the settings; the earlier ones stay. The lines above say why."; exit 1
fi
[ -n "$old" ] && rm -f "$old"
systemctl reload nginx 2>/dev/null || systemctl restart nginx
echo "nginx serves Kohai. In Kohai's settings, write this machine's address under \\"Proxy in front of the server\\"."
"""


def proxy_zip():
    """kohai-proxy.zip: the same certificate as Kohai (so browsers and the app's fingerprint check see no change), the
    settings and a script for plain nginx, and the steps for Nginx Proxy Manager, which writes nginx's files itself."""
    domain = os.environ.get("KOHAI_DOMAIN", "").strip()
    if not domain:
        raise CertError("tls.noDomain")
    cert, key = _read("cert.pem"), _read("key.pem")
    if not cert or not key:
        raise CertError("tls.noHttps")
    local = not os.path.exists(os.path.join(_dir(), ".org"))
    ca = _read("ca.pem") if local else None
    pp = os.environ.get("KOHAI_PUBLIC_PORT", "").strip() or "443"
    port = os.environ.get("PORT", "8443").strip() or "8443"
    sip = _server_ip()
    if ca:
        verify = (f"        proxy_ssl_trusted_certificate /etc/nginx/kohai/kohai-ca.pem;\n        proxy_ssl_verify on;\n"
                  f"        proxy_ssl_name {domain};\n        proxy_ssl_server_name on;")
    else:
        verify = "        proxy_ssl_verify off;   # the organization's certificate: Kohai is reached on the local network"
    conf = f"""# Kohai behind nginx. Made by Kohai, {time.strftime('%d.%m.%Y')}.
server {{
    listen 80;
    server_name {domain};
    return 301 https://$host{"" if pp == "443" else ":" + pp}$request_uri;
}}
server {{
    listen {pp} ssl http2;   # this form works on the nginx of Ubuntu 22.04 and 24.04 too
    server_name {domain};
    ssl_certificate     /etc/nginx/kohai/kohai.crt;
    ssl_certificate_key /etc/nginx/kohai/kohai.key;

    # videos up to the size set in Kohai, sent as they arrive
    client_max_body_size 2100m;
    proxy_request_buffering off;
    proxy_read_timeout 600s;
    proxy_send_timeout 600s;

    location / {{
        proxy_pass https://{sip}:{port};
{verify}
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $remote_addr;
        proxy_set_header X-Forwarded-Proto https;
    }}
}}
"""
    npm = f"""Kohai behind Nginx Proxy Manager (not setup.sh: that one is for plain nginx).

1. Certificates > Add Certificate > Custom
     Name:                     {domain}
     Certificate Key:          kohai.key
     Certificate:              kohai.crt
     Intermediate Certificate: empty (kohai.crt already holds the chain)

2. Hosts > Proxy Hosts > Add Proxy Host
     Domain Names:             {domain}
     Scheme:                   https   (Kohai answers HTTPS only)
     Forward Hostname / IP:    {sip}
     Forward Port:             {port}
     SSL tab:                  this certificate, Force SSL on, HTTP/2 on, HSTS off
     Advanced (gear):          the lines in npm-advanced.txt

3. DNS: one record only, {domain} to the Proxy Manager's address.
4. Afterwards delete this folder and the ZIP: they hold the certificate's key.
"""
    files = [("kohai.crt", cert + (ca or b""), 0o644), ("kohai.key", key, 0o600), ("kohai.conf", conf.encode(), 0o644),
             ("setup.sh", SETUP_SH.encode(), 0o755), ("npm-advanced.txt", NPM_ADVANCED.encode(), 0o644),
             ("NPM.txt", npm.encode(), 0o644)]
    if ca:
        files.append(("kohai-ca.pem", ca, 0o644))
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as z:
        for name, data, mode in files:
            i = zipfile.ZipInfo("kohai-proxy/" + name, time.localtime()[:6])
            i.external_attr = (0o100000 | mode) << 16
            i.compress_type = zipfile.ZIP_DEFLATED
            z.writestr(i, data)
    return buf.getvalue()
