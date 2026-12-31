"""The HTTPS key exchange list (app/serve.py): post-quantum only, the classical groups only when asked for."""
import ssl

import pytest

from app import serve


def test_groups_post_quantum_only(monkeypatch):
    monkeypatch.delenv("KOHAI_TLS_CLASSIC", raising=False)
    g = serve.groups().split(":")
    assert g[0] == "X25519MLKEM768"
    assert all("MLKEM" in x for x in g)


def test_groups_classic_after_post_quantum(monkeypatch):
    monkeypatch.setenv("KOHAI_TLS_CLASSIC", "1")
    g = serve.groups().split(":")
    assert g[:3] == serve.PQ_GROUPS.split(":") and "X25519" in g[3:]


def test_set_groups_on_a_real_context():
    ctx = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    if serve._libssl() is None:
        # a Python with OpenSSL built in: no shared libssl to call, and no crash
        assert serve.set_groups(ctx, serve.PQ_GROUPS) is False
        pytest.skip("this Python has no shared libssl; the image's Python has one")
    if ssl.OPENSSL_VERSION_INFO < (3, 5):
        # an older OpenSSL has no ML-KEM: the call must say no instead of crashing
        assert serve.set_groups(ctx, serve.PQ_GROUPS) is False
        pytest.skip("OpenSSL older than 3.5 here; the image has 3.5")
    assert serve.set_groups(ctx, serve.PQ_GROUPS) is True
    assert serve.set_groups(ctx, "NoSuchGroup") is False
