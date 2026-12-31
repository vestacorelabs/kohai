"""The SHA-256 of the certificate an Android app (APK) is signed with, from its v2/v3 signing block.

  python3 tools/apkcert.py kohai.apk            -> prints the fingerprint
  python3 tools/apkcert.py kohai.apk FINGERPRINT -> exit 0 only when the app is signed with that certificate

get-app.sh runs it before the server offers an app on its /app page: an APK signed with any other key is not used.
Android itself checks that the signature covers the whole file when it installs the app, so the two together mean
the app is the one built and signed for Kohai. Only the standard library: it runs on the machine itself.
"""
import hashlib
import struct
import sys

V2, V3, V31 = 0x7109871A, 0xF05368C0, 0x1B93AD61


def _lp(b, i):
    """A length-prefixed piece (uint32 little-endian) at i: (the piece, the position after it)."""
    n = struct.unpack_from("<I", b, i)[0]
    return b[i + 4:i + 4 + n], i + 4 + n


def _pieces(b):
    out, i = [], 0
    while i < len(b):
        p, i = _lp(b, i)
        out.append(p)
    return out


def signing_block(data):
    eocd = data.rfind(b"PK\x05\x06", max(0, len(data) - 65557))
    if eocd < 0:
        raise ValueError("not a zip file")
    cd = struct.unpack_from("<I", data, eocd + 16)[0]
    if data[cd - 16:cd] != b"APK Sig Block 42":
        raise ValueError("no APK signing block (v2 or later)")
    size = struct.unpack_from("<Q", data, cd - 24)[0]
    start = cd - size - 8
    if start < 0 or struct.unpack_from("<Q", data, start)[0] != size:
        raise ValueError("a broken signing block")
    pairs, i, end = {}, start + 8, cd - 24
    while i < end:
        n = struct.unpack_from("<Q", data, i)[0]
        k = struct.unpack_from("<I", data, i + 8)[0]
        pairs[k] = data[i + 12:i + 8 + n]
        i += 8 + n
    return pairs


def certificates(data):
    """The SHA-256 of the first certificate of every signer, from v3 (or v3.1) when there is one, else v2."""
    pairs = signing_block(data)
    for k in (V31, V3, V2):
        if k not in pairs:
            continue
        signers, _ = _lp(pairs[k], 0)
        out = []
        for s in _pieces(signers):
            signed, _ = _lp(s, 0)
            _digests, j = _lp(signed, 0)
            certs, _ = _lp(signed, j)
            first = _pieces(certs)[0]
            out.append(hashlib.sha256(first).hexdigest())
        if out:
            return out
    raise ValueError("no v2 or v3 signature")


def norm(fp):
    return fp.replace(":", "").strip().lower()


if __name__ == "__main__":
    if len(sys.argv) not in (2, 3):
        sys.exit(__doc__)
    try:
        fps = certificates(open(sys.argv[1], "rb").read())
    except (OSError, ValueError, struct.error, IndexError) as e:
        print(f"{sys.argv[1]}: {e}", file=sys.stderr)
        sys.exit(2)
    if len(sys.argv) == 2:
        print("\n".join(fps))
        sys.exit(0)
    sys.exit(0 if norm(sys.argv[2]) in fps else 1)
