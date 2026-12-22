"""Starts the server over HTTPS with a post-quantum key exchange only.

The key exchange of every HTTPS connection is a hybrid of ML-KEM (FIPS 203) with an elliptic curve. A connection
recorded today cannot be opened later with a quantum computer. A browser or app that offers only the classical
exchange is refused. Browsers that offer the hybrid by default: Chrome and Edge 131+, Firefox 132+, Safari on
iOS and macOS 26+. The Kohai app brings its own TLS library (Conscrypt) that offers it on every Android version.

KOHAI_TLS_CLASSIC=1 in .env lets the classical exchange in again, after the post-quantum groups, for an organization
with old browsers. The data at rest is already safe against a quantum computer: AES-256 for backups and the phone,
Argon2id for passwords, random 256-bit tokens (Grover's search only halves a symmetric key).

Python 3.13 has no call to set the TLS groups, so the list is set on uvicorn's own SSL context through OpenSSL's
SSL_CTX_ctrl. That is done only with the libssl Python itself has loaded (same version string), and the pointer is
checked against the context's options as Python reads them before it is used; if
anything does not match, the server starts with OpenSSL's default (the hybrid first, the classical after it) and
says so in the log.
"""
import ctypes
import os
import sys

from uvicorn.config import Config
from uvicorn.server import Server

PQ_GROUPS = "X25519MLKEM768:SecP256r1MLKEM768:SecP384r1MLKEM1024"
CLASSIC_GROUPS = "X25519:secp256r1:secp384r1"
SSL_CTRL_SET_GROUPS_LIST = 92


def groups() -> str:
    return PQ_GROUPS + (":" + CLASSIC_GROUPS if os.environ.get("KOHAI_TLS_CLASSIC", "") == "1" else "")


def _libssl():
    """The libssl this Python's ssl module uses, or None. Only a library already mapped into the process counts: a
    Python built with OpenSSL inside it (static) must not be handed a context from another copy (that crashed the
    process in a test with a standalone Python)."""
    import ssl
    try:
        with open("/proc/self/maps") as f:
            paths = {ln.split()[-1] for ln in f if "/libssl.so" in ln}
    except OSError:
        return None
    if len(paths) != 1:
        return None
    lib = ctypes.CDLL(paths.pop())
    lib.OpenSSL_version.restype = ctypes.c_char_p
    lib.OpenSSL_version.argtypes = [ctypes.c_int]
    return lib if (lib.OpenSSL_version(0) or b"").decode(errors="replace") == ssl.OPENSSL_VERSION else None


def set_groups(sslctx, wanted: str) -> bool:
    """Sets the key exchange groups on a Python ssl.SSLContext. True when OpenSSL took the list."""
    lib = _libssl()
    if lib is None:
        return False
    lib.SSL_CTX_get_options.restype = ctypes.c_uint64
    lib.SSL_CTX_get_options.argtypes = [ctypes.c_void_p]
    lib.SSL_CTX_ctrl.restype = ctypes.c_long
    lib.SSL_CTX_ctrl.argtypes = [ctypes.c_void_p, ctypes.c_int, ctypes.c_long, ctypes.c_char_p]
    # PySSLContext keeps its SSL_CTX* right after the object header
    ptr = ctypes.c_void_p.from_address(id(sslctx) + object.__basicsize__).value
    if not ptr or lib.SSL_CTX_get_options(ptr) != int(sslctx.options):
        return False
    return lib.SSL_CTX_ctrl(ptr, SSL_CTRL_SET_GROUPS_LIST, 0, wanted.encode()) == 1


class PQConfig(Config):
    def load(self):
        super().load()
        if self.ssl is None:
            return
        wanted = groups()
        try:
            ok = set_groups(self.ssl, wanted)
        except Exception as e:  # a library or Python that is not what this was made for
            ok = False
            print(f"post-quantum TLS: {type(e).__name__}: {e}", file=sys.stderr)
        # the readiness check shows it to the admin (deploy.ready): same process, read from the environment
        os.environ["KOHAI_TLS_PQ"] = "ok" if ok else "fallback"
        if ok:
            print(f"HTTPS key exchange: {wanted}", file=sys.stderr)
        else:
            print("HTTPS key exchange: could not set the post-quantum groups; OpenSSL's default is used "
                  "(post-quantum first, classical after it)", file=sys.stderr)


def main():
    cert, key = sys.argv[1], sys.argv[2]
    cfg = PQConfig("app.main:app", host="0.0.0.0", port=8080, server_header=False, proxy_headers=False,
                   backlog=2048, timeout_keep_alive=5, ssl_certfile=cert, ssl_keyfile=key)
    Server(cfg).run()


if __name__ == "__main__":
    main()
