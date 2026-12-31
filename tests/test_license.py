"""Updates and license status (app/licensing.py): only a signed status file can lock, and a lock keeps the data."""
import base64
import json
import time

from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey

from test_api import H, admin, env  # noqa: F401


def keys(tmp_path, lic):
    k = Ed25519PrivateKey.generate()
    pub = k.public_key().public_bytes(serialization.Encoding.Raw, serialization.PublicFormat.Raw)
    f = tmp_path / "release_key.pub"
    f.write_text(base64.b64encode(pub).decode())
    lic.PUBKEY_FILE = f
    return k


def signed(k, payload):
    p = json.dumps(payload)
    return {"payload": p, "sig": base64.b64encode(k.sign(p.encode())).decode()}


def answer(doc):
    return lambda url: doc


def test_unsigned_never_locks_but_tells_about_updates(env, tmp_path):
    lic = env["app"].licensing if hasattr(env["app"], "licensing") else __import__("app.licensing", fromlist=["x"])
    lic.PUBKEY_FILE = tmp_path / "missing.pub"
    st = lic.check(fetch=answer({"payload": json.dumps({"latest": "2099.1.1", "lock_all": True})}))
    assert not st["signed"] and lic.locked() is None
    info = lic.public_info(True)
    assert info["newer"] and info["latest"] == "2099.1.1" and "install_id" not in info


def test_signed_lock_all_and_revocation(env, tmp_path):
    import app.licensing as lic
    k = keys(tmp_path, lic)
    # an installation with no license key is never locked from outside
    lic.check(fetch=answer(signed(k, {"latest": "2026.12.04", "lock_all": True, "message": {"he": "הושבת"}})))
    assert lic.locked() is None
    lic.set_license("KEY-1")
    lic.check(fetch=answer(signed(k, {"latest": "2026.12.04", "lock_all": True, "message": {"he": "הושבת"}})))
    assert lic.locked()["why"] == "all"
    # a forged file (wrong key) does not replace the signed answer, and does not open the lock
    other = Ed25519PrivateKey.generate()
    lic.check(fetch=answer(signed(other, {"latest": "2026.12.04"})))
    assert lic.locked()["why"] == "all"
    # revoking a license key
    lic.set_license("KEY-9")
    lic.check(fetch=answer(signed(k, {"revoked": [lic.key_hash("KEY-9")]})))
    assert lic.locked()["why"] == "revoked"
    lic.check(fetch=answer(signed(k, {"revoked": []})))
    assert lic.locked() is None
    lic.set_license("")


def test_locked_server_answers_503_but_keeps_sign_in_license_and_backup(env, tmp_path):
    import app.licensing as lic
    k = keys(tmp_path, lic)
    a = admin(env)
    lic.set_license("KEY-2")
    lic.check(fetch=answer(signed(k, {"lock_all": True})))
    lic.forget_cache()
    assert a.c.get("/api/state").status_code == 503
    assert a.c.get("/api/admin/license").status_code == 200
    assert a.c.get("/api/health").status_code == 200
    # opening again
    lic.check(fetch=answer(signed(k, {"lock_all": False})))
    lic.forget_cache()
    assert a.c.get("/api/state").status_code == 200
    lic.set_license("")


def test_licensed_mode_needs_a_key_and_a_recent_check(env, tmp_path):
    import app.licensing as lic
    k = keys(tmp_path, lic)
    good = lic.key_hash("ABCD-1234")
    doc = signed(k, {"mode": "licensed", "grace_days": 3, "licenses": [{"hash": good, "until": "2099-12-31"}]})
    lic.check(fetch=answer(doc))
    assert lic.locked() is None  # no key: never locked from outside
    lic.set_license("WRONG-0000")
    lic.check(fetch=answer(doc))
    assert lic.locked()["why"] == "license"  # a key that is not on the list
    lic.set_license("ABCD-1234")
    lic.check(fetch=answer(doc))
    assert lic.locked() is None
    # no network for longer than the grace period
    st = lic.state()
    assert lic.evaluate(st, now=time.time() + 4 * 86400)["why"] == "offline"
    assert lic.evaluate(st, now=time.time() + 2 * 86400) is None
    # an expired license
    lic.check(fetch=answer(signed(k, {"mode": "licensed", "licenses": [{"hash": good, "until": "2020-01-01"}]})))
    assert lic.locked()["why"] == "license"


def test_license_endpoints_are_for_system_admins(env):
    from test_api import add_user, first_login
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    assert d.c.get("/api/admin/license").status_code == 403
    assert d.c.post("/api/admin/license/key", json={"key": "x"}, headers=H).status_code == 403
    r = a.c.post("/api/admin/license/key", json={"key": "KEY-1"}, headers=H)
    assert r.status_code == 200 and r.json()["has_license"]


def test_announcements_and_features(env, tmp_path):
    import app.licensing as lic
    k = keys(tmp_path, lic)
    good = lic.key_hash("K-1")
    lic.set_license("K-1")
    lic.check(fetch=answer(signed(k, {
        "announce": [{"id": "a1", "he": "לכולם"}, {"id": "a2", "he": "גם לכולם", "level": "warn"},
                     {"id": "a3", "he": "בפורמט הישן, למזהה", "to": ["inst-old"]}, {"id": "a4", "he": "ישן", "until": "2020-01-01"}],
        "licenses": [{"hash": good, "features": ["export"]}]})))
    assert [a["id"] for a in lic.announcements()] == ["a1", "a2"]
    assert lic.features() == {"export"} and lic.locked() is None
    # an unsigned file carries no messages
    lic.PUBKEY_FILE = tmp_path / "none.pub"
    lic.check(fetch=answer({"payload": json.dumps({"announce": [{"id": "x", "he": "זיוף"}]})}))
    assert [a["id"] for a in lic.announcements()] == ["a1", "a2"]  # the signed answer stays


def _release(tmp_path):
    import importlib.util
    spec = importlib.util.spec_from_file_location("release_tool", __file__.rsplit("/tests/", 1)[0] + "/tools/release.py")
    rel = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(rel)
    rel.HOME = tmp_path / "keys"
    rel.ROOT = tmp_path / "repo"
    (rel.ROOT / "app").mkdir(parents=True)
    return rel


def test_hybrid_post_quantum_signature(env, tmp_path):
    """keygen makes Ed25519 + ML-DSA-65, sign uses both, and a status file passes only when both are valid."""
    import app.licensing as lic
    rel = _release(tmp_path)
    rel.keygen()
    pubf = rel.ROOT / "app" / "release_key.pub"
    assert set(json.loads(pubf.read_text())) == {"ed25519", "mldsa65"}
    lic.PUBKEY_FILE = pubf
    src = tmp_path / "status.src.json"
    src.write_text(json.dumps({"latest": "2099.1.1", "lock_all": True}))
    out = tmp_path / "status.json"
    rel.sign(str(src), str(out))
    env_ok = json.loads(out.read_text())
    data, ok = lic.verify(env_ok)
    assert ok and data["lock_all"] is True
    # the classical signature alone is not enough once the key is hybrid
    _, ok = lic.verify({"payload": env_ok["payload"], "sig": env_ok["sig"]})
    assert not ok
    # a broken post-quantum signature fails too
    bad = dict(env_ok)
    raw = bytearray(base64.b64decode(bad["sig_mldsa65"]))
    raw[10] ^= 1
    bad["sig_mldsa65"] = base64.b64encode(bytes(raw)).decode()
    assert not lic.verify(bad)[1]
    # and a changed payload fails both
    assert not lic.verify({**env_ok, "payload": env_ok["payload"].replace("2099", "2098")})[1]
    lic.PUBKEY_FILE = tmp_path / "missing.pub"


def test_keygen_upgrades_an_existing_classical_key(env, tmp_path):
    from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey as K
    rel = _release(tmp_path)
    rel.HOME.mkdir(parents=True)
    k = K.generate()
    (rel.HOME / "signing.key").write_bytes(k.private_bytes(serialization.Encoding.Raw, serialization.PrivateFormat.Raw,
                                                           serialization.NoEncryption()))
    rel.keygen()
    pub = json.loads((rel.ROOT / "app" / "release_key.pub").read_text())
    same = k.public_key().public_bytes(serialization.Encoding.Raw, serialization.PublicFormat.Raw)
    assert base64.b64decode(pub["ed25519"]) == same and pub["mldsa65"]


def test_no_installation_id_left(env):
    """The random id of older versions is removed on the next check, and nothing in the state or the request names it."""
    import app.licensing as lic
    from app import db
    with db.tx() as c:
        db.set_meta(c, "install_id", "inst-0123456789abcdef")
    seen = []
    st = lic.check(fetch=lambda url: seen.append(url) or {"payload": json.dumps({"latest": "2026.12.04"})})
    assert db.get_meta("install_id") is None and "install_id" not in st
    assert seen == [lic.STATUS_URL] and "inst-" not in json.dumps(lic.public_info(True))
    assert not hasattr(lic, "install_id")
