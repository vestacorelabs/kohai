"""The maintainer's tool for the status file that every installation checks.

  python3 tools/release.py keygen
      Makes the signing keys once (Ed25519 and post-quantum ML-DSA-65), in ~/.kohai-release/ (keep it private, never in the repository),
      and writes the public half to app/release_key.pub (this one goes into the repository).
  python3 tools/release.py sign status.example.json status.json
      Signs a status file you edited. Upload the result where KOHAI_STATUS_URL points
      (by default status.json at the root of the main branch of vestacorelabs/kohai).
  python3 tools/release.py hash kohai-v1.0.zip
      Prints the sha256 to put in "sha256" next to "zip".
  python3 tools/release.py id-hash LICENSE-KEY
      Prints the hash of a license key, for "licenses" or "revoked".
"""
import base64, hashlib, json, os, sys, pathlib

HOME = pathlib.Path(os.environ.get("KOHAI_RELEASE_DIR", pathlib.Path.home() / ".kohai-release"))
ROOT = pathlib.Path(__file__).resolve().parent.parent


def keygen():
    """Two keys: Ed25519 (classical) and ML-DSA-65 (post-quantum, FIPS 204). Every status file is signed with
    both, and installations accept it only when both signatures are valid."""
    from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey
    from cryptography.hazmat.primitives.asymmetric.mldsa import MLDSA65PrivateKey
    from cryptography.hazmat.primitives import serialization
    HOME.mkdir(parents=True, exist_ok=True)
    kf, qf = HOME / "signing.key", HOME / "signing-mldsa65.key"
    if kf.exists() and qf.exists():
        sys.exit(f"{kf} and {qf} already exist. Delete them yourself if you really want new keys "
                 "(old installations will stop trusting you).")
    if kf.exists():
        k = Ed25519PrivateKey.from_private_bytes(kf.read_bytes())
        print("keeping the existing Ed25519 key, adding the post-quantum key next to it")
    else:
        k = Ed25519PrivateKey.generate()
        kf.write_bytes(k.private_bytes(serialization.Encoding.Raw, serialization.PrivateFormat.Raw, serialization.NoEncryption()))
        os.chmod(kf, 0o600)
    q = MLDSA65PrivateKey.generate()
    qf.write_bytes(q.private_bytes_raw())  # the 32-byte seed
    os.chmod(qf, 0o600)
    pub = {"ed25519": base64.b64encode(k.public_key().public_bytes(serialization.Encoding.Raw, serialization.PublicFormat.Raw)).decode(),
           "mldsa65": base64.b64encode(q.public_key().public_bytes_raw()).decode()}
    (ROOT / "app" / "release_key.pub").write_text(json.dumps(pub, indent=1) + "\n")
    print(f"private keys: {kf}\n              {qf}\npublic keys:  {ROOT / 'app' / 'release_key.pub'}")


def sign(src, dst):
    from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey
    from cryptography.hazmat.primitives.asymmetric.mldsa import MLDSA65PrivateKey
    k = Ed25519PrivateKey.from_private_bytes((HOME / "signing.key").read_bytes())
    qf = HOME / "signing-mldsa65.key"
    if not qf.exists():
        sys.exit(f"{qf} is missing. Run: python3 tools/release.py keygen (it keeps your Ed25519 key) "
                 "and publish the new app/release_key.pub with the next version.")
    q = MLDSA65PrivateKey.from_seed_bytes(qf.read_bytes())
    payload = json.dumps(json.loads(pathlib.Path(src).read_text(encoding="utf-8")), ensure_ascii=False, separators=(",", ":"))
    env = {"payload": payload, "sig": base64.b64encode(k.sign(payload.encode())).decode(),
           "sig_mldsa65": base64.b64encode(q.sign(payload.encode())).decode()}
    pathlib.Path(dst).write_text(json.dumps(env, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"signed (Ed25519 + ML-DSA-65): {dst}")


def file_hash(p):
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for b in iter(lambda: f.read(1 << 20), b""):
            h.update(b)
    print(h.hexdigest())


if __name__ == "__main__":
    a = sys.argv[1:]
    if a[:1] == ["keygen"]:
        keygen()
    elif a[:1] == ["sign"] and len(a) == 3:
        sign(a[1], a[2])
    elif a[:1] == ["hash"] and len(a) == 2:
        file_hash(a[1])
    elif a[:1] == ["id-hash"] and len(a) == 2:
        print(hashlib.sha256(a[1].strip().encode()).hexdigest())
    else:
        print(__doc__)
