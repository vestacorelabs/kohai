"""Stored secrets in AES-256-GCM, the old AES-128 values upgraded, and post-quantum TLS key exchange."""
import socket
import ssl
import subprocess
import sys
import threading

import pytest

from test_api import env  # noqa: F401


def test_secret_round_trip_is_aes256_gcm(env):
    from app import mail
    enc = mail.encrypt_secret("p@ss wörd")
    assert enc.startswith("g1:") and mail.decrypt_secret(enc) == "p@ss wörd"
    assert mail.encrypt_secret("x") != mail.encrypt_secret("x")  # a fresh nonce every time
    raw = enc[:-4] + ("AAAA" if not enc.endswith("AAAA") else "BBBB")
    assert mail.decrypt_secret(raw) == ""  # tampering is detected, not decrypted to garbage
    key = (mail.config.DATA_DIR / "secret256.key")
    assert key.exists() and oct(key.stat().st_mode)[-3:] == "600"


@pytest.mark.skipif(ssl.OPENSSL_VERSION_INFO < (3, 5), reason="hybrid ML-KEM needs OpenSSL 3.5")
def test_tls_negotiates_hybrid_ml_kem(tmp_path):
    """The server side is set up the way uvicorn sets it; a modern client gets X25519MLKEM768 (0x11ec)."""
    subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-keyout", str(tmp_path / "k.pem"),
                    "-out", str(tmp_path / "c.pem"), "-days", "1", "-subj", "/CN=t"], check=True, capture_output=True)
    sctx = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    sctx.load_cert_chain(tmp_path / "c.pem", tmp_path / "k.pem")
    sctx.set_ciphers("TLSv1")
    srv = socket.socket()
    srv.bind(("127.0.0.1", 0))
    srv.listen(1)
    port = srv.getsockname()[1]
    seen = {}

    def serve():
        a, _ = srv.accept()
        hello = a.recv(65536, socket.MSG_PEEK)
        seen["ch"] = hello
        t = sctx.wrap_socket(a, server_side=True)
        t.recv(4)
        t.close()

    th = threading.Thread(target=serve, daemon=True)
    th.start()
    # a relay in between to read the ServerHello
    rl = socket.socket()
    rl.bind(("127.0.0.1", 0))
    rl.listen(1)
    rport = rl.getsockname()[1]

    def relay():
        a, _ = rl.accept()
        b = socket.create_connection(("127.0.0.1", port))
        b.sendall(a.recv(65536))
        sh = b.recv(65536)
        seen["sh"] = sh
        a.sendall(sh)

        def pump(x, y):
            try:
                while True:
                    d = x.recv(65536)
                    if not d:
                        break
                    y.sendall(d)
            except OSError:
                pass
        threading.Thread(target=pump, args=(a, b), daemon=True).start()
        pump(b, a)
    threading.Thread(target=relay, daemon=True).start()
    cctx = ssl.create_default_context()
    cctx.check_hostname = False
    cctx.verify_mode = ssl.CERT_NONE
    t = cctx.wrap_socket(socket.create_connection(("127.0.0.1", rport)))
    t.send(b"ping")
    th.join(5)
    t.close()
    sh = seen["sh"]
    i = sh.find(b"\x00\x33")  # key_share extension in the ServerHello
    assert i > 0 and sh[i + 4:i + 6] == b"\x11\xec", sh[:120].hex()
