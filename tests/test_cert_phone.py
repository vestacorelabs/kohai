"""The server's certificate for phones."""
import os
import ssl
import subprocess

from test_api import env, H  # noqa: F401  (the fixture)


def _make_cert(d):
    tls = os.path.join(d, "tls")
    os.makedirs(tls, exist_ok=True)
    subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-days", "2", "-keyout", os.path.join(tls, "key.pem"),
                    "-out", os.path.join(tls, "cert.pem"), "-subj", "/CN=test.example", "-addext", "basicConstraints=critical,CA:TRUE,pathlen:0"],
                   check=True, capture_output=True)
    return tls


def test_local_certificate_is_offered_only_when_made_here(env):
    c = env["client"]
    assert c.get("/kohai.crt").status_code == 404  # no HTTPS here
    tls = _make_cert(env["dir"])
    assert c.get("/kohai.crt").status_code == 404  # a certificate, but not one install.sh made (no .local)
    open(os.path.join(tls, ".local"), "w").close()
    r = c.get("/kohai.crt")
    assert r.status_code == 200 and r.headers["content-type"].startswith("application/x-x509-ca-cert")
    assert r.content == ssl.PEM_cert_to_DER_cert(open(os.path.join(tls, "cert.pem")).read())
    assert "BEGIN" not in r.text and b"PRIVATE" not in r.content  # the certificate only, never the key
    assert '"cert":true' in c.get("/").text.replace(" ", "")


def test_the_local_root_is_offered_when_there_is_one(env):
    c = env["client"]
    tls = _make_cert(env["dir"])
    open(os.path.join(tls, ".local"), "w").close()
    import shutil
    shutil.copy(os.path.join(tls, "cert.pem"), os.path.join(tls, "ca.pem"))
    with open(os.path.join(tls, "cert.pem"), "w") as f:
        f.write("not a certificate")  # the server's own is not what a phone installs when a root exists
    r = c.get("/kohai.crt")
    assert r.status_code == 200
    assert r.content == ssl.PEM_cert_to_DER_cert(open(os.path.join(tls, "ca.pem")).read())
    assert "kohai-root.crt" in r.headers["content-disposition"]
