"""A free public certificate from Let's Encrypt, through a proxy installed with Kohai.

The proxy itself, a test authority and the install are run for real by tests/e2e/acme.sh and
tests/e2e/install_acme.sh; here: what the server says about it, the settings the proxy gets, and the files."""
import os
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from test_api import H, STRONG, User, add_user, admin, env  # noqa: E402,F401  (the same server fixture)

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")


def sh(script):
    r = subprocess.run(["bash", "-c", ". ./acme.sh; " + script], cwd=ROOT, capture_output=True, text=True)
    assert r.returncode == 0, r.stderr
    return r.stdout


def test_the_scripts_parse_and_ship():
    for f in ("install.sh", "kohai.sh", "acme.sh", "tests/e2e/acme.sh", "tests/e2e/install_acme.sh"):
        assert subprocess.run(["bash", "-n", os.path.join(ROOT, f)]).returncode == 0, f
    compose = open(os.path.join(ROOT, "docker-compose.acme.yml"), encoding="utf-8").read()
    # a fixed release line, both ports, least privilege, and Kohai on the proxy's network
    assert "image: caddy:2.11-alpine" in compose and '"80:80"' in compose and '"443:443"' in compose
    assert "cap_drop: [ALL]" in compose and "cap_add: [NET_BIND_SERVICE]" in compose and "no-new-privileges:true" in compose
    assert "networks: [default, edge]" in compose and "${KOHAI_EDGE_NET:-10.253.77.0/29}" in compose
    # the plain compose file knows nothing of it: an install without the option is what it was
    assert "caddy" not in open(os.path.join(ROOT, "docker-compose.yml"), encoding="utf-8").read()
    # the release package carries the new files (make-release.sh leaves out only what it names)
    assert "acme" not in open(os.path.join(ROOT, "make-release.sh"), encoding="utf-8").read()


def test_the_proxy_settings():
    c = sh('acme_caddyfile kb.example.com admin@example.com')
    assert c.splitlines()[1] == "kb.example.com {"
    # a post-quantum key exchange only, like Kohai's own port; the name is checked over plain HTTP only
    assert "\t\tcurves x25519mlkem768\n" in c and "disable_tlsalpn_challenge" in c and "\t\t\temail admin@example.com\n" in c
    # to Kohai over HTTPS, by its name, trusted by its own local root
    assert "reverse_proxy https://app:8080 {" in c and "tls_server_name kb.example.com" in c and "tls_trust_pool file /kohai-ca.pem" in c
    # the person's address as the proxy saw it: set, never added to what the request claims
    assert "header_up X-Forwarded-For {remote_host}" in c and "header_up X-Real-IP {remote_host}" in c
    assert "max_size 2100MB" in c
    # no contact: no email line; KOHAI_TLS_CLASSIC=1: the classical groups after the post-quantum one
    c = sh('acme_caddyfile kb.example.com "" 1')
    assert "email" not in c and "curves x25519mlkem768 x25519 secp256r1 secp384r1\n" in c
    # another authority (a test one) and other ports, for tests
    c = sh('acme_caddyfile kb.example.com "" 0 https://localhost:14000/dir /r.pem 5002 5001 127.0.0.1:18080 /ca.pem')
    assert "dir https://localhost:14000/dir" in c and "trusted_roots /r.pem" in c and "http_port 5002" in c and "https_port 5001" in c
    assert "reverse_proxy https://127.0.0.1:18080 {" in c and "tls_trust_pool file /ca.pem" in c


def test_the_checks_before_install():
    assert sh('acme_valid_email "" && echo y').strip() == "y"
    assert sh('acme_valid_email a@b.org && echo y').strip() == "y"
    assert sh('acme_valid_email "a b@c" || echo n').strip() == "n"
    assert sh('acme_valid_email "a@b" || echo n').strip() == "n"
    # the name points here when one of its addresses is this machine's own or the one the internet sees
    fake = 'acme_resolve() { echo 203.0.113.5; }; '
    assert sh(fake + 'acme_dns_state x.example "10.0.0.4 " 203.0.113.5').split()[0] == "ok"
    assert sh(fake + 'acme_dns_state x.example "203.0.113.5 10.0.0.4" ""').split()[0] == "ok"
    assert sh(fake + 'acme_dns_state x.example "10.0.0.4" 198.51.100.1').split() == ["other", "203.0.113.5"]
    assert sh('acme_resolve() { :; }; acme_dns_state x.example "10.0.0.4" ""').strip() == "none"


def test_install_keeps_one_certificate_kind_at_a_time():
    s = open(os.path.join(ROOT, "install.sh"), encoding="utf-8").read()
    for words in ("--cert-public and --cert do not go together", "--cert-public and --http do not go together",
                  "A proxy is already in front of Kohai", "The public certificate needs a name for the server",
                  "The certificate is the public one now", "The public certificate needs the internet"):
        assert words in s, words
    # the files of an outside proxy are not made for the built-in one, and the local announcement carries no fingerprint
    assert '[ -n "$PROXY" ] && [ -n "$FP" ] && [ "$ACME" != 1 ]' in s
    assert '$([ "$ACME" = 1 ] || echo "${FP:+<txt-record>fp=$FP</txt-record>}")' in s
    # the kept copy of the settings goes by the kind of this folder (two finds of the install test)
    assert s.index("if [ -f .env ] && grep -q '^KOHAI_KIND=public' .env; then KIND=public; fi") < s.index("ENV_KEEP=/etc/kohai/kohai.env")
    assert 'ENV_KEEP="/etc/kohai$SFX/kohai.env"\nmkdir -p "$(dirname "$ENV_KEEP")"' in s
    k = open(os.path.join(ROOT, "kohai.sh"), encoding="utf-8").read()
    assert "cert public [EMAIL]|" in k and "./install.sh --cert-public" in k and "! -name tls ! -name acme" in k


def test_the_server_says_the_certificate_is_public(env, monkeypatch):
    from app import config, deploy, tlsadmin
    tls = config.DATA_DIR / "tls"
    tls.mkdir(exist_ok=True)
    made = subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-keyout", str(tls / "key.pem"), "-out", str(tls / "cert.pem"),
                           "-subj", "/CN=kb.example.com", "-days", "5", "-addext", "subjectAltName=DNS:kb.example.com"], capture_output=True)
    assert made.returncode == 0
    (tls / ".local").write_text("")
    try:
        assert tlsadmin.info()["kind"] == "local" and deploy._cert()[0] == "local"
        monkeypatch.setenv("KOHAI_ACME", "1")
        monkeypatch.setenv("KOHAI_DOMAIN", "kb.example.com")
        i = tlsadmin.info()
        assert i == {"https": True, "kind": "public", "names": ["kb.example.com"], "root": False}
        # the readiness list counts it as a real certificate, with no "expires soon" of the inner one
        assert deploy._cert() == ("own", None)
        a = admin(env)
        j = a.c.get("/api/admin/tls").json()
        assert j["kind"] == "public" and "fp" not in j and j["root"] is False
    finally:
        for f in ("cert.pem", "key.pem", ".local"):
            (tls / f).unlink(missing_ok=True)
