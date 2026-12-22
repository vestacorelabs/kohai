"""A copy of every log line to the organization's log server (syslog), when one is set.

KOHAI_SYSLOG=host:port, for example 10.0.0.5:514. Each line is one JSON object,
so a SIEM can read it without a special parser (bank directive 364, sections 61.7 and 142).

KOHAI_SYSLOG_PROTO chooses how the lines travel:
  udp  plain datagrams, the default and what was there before
  tcp  plain TCP, one line per frame (RFC 6587 octet counting)
  tls  TCP inside TLS (RFC 5425), so names and addresses in the log do not cross the network in the clear.
       The server's certificate is checked against the system's authorities, or against
       KOHAI_SYSLOG_CA (a PEM file) when the organization runs its own.
Lines are sent by a background thread, so a slow or missing log server never holds up a request.
A line that cannot be sent is dropped: the log in the database is the record, syslog is a copy.
"""
import json
import os
import queue
import socket
import ssl
import threading
import time

_target = None
_sock = None
_proto = "udp"
_q = queue.Queue(maxsize=5000)
_worker = None
_lock = threading.Lock()


def _setup():
    global _target, _sock, _proto
    if _target is None:
        raw = os.environ.get("KOHAI_SYSLOG", "").strip()
        _proto = (os.environ.get("KOHAI_SYSLOG_PROTO", "udp").strip().lower() or "udp")
        if _proto not in ("udp", "tcp", "tls"):
            _proto = "udp"
        if raw and ":" in raw:
            host, port = raw.rsplit(":", 1)
            try:
                _target = (host.strip("[]"), int(port))
                if _proto == "udp":
                    _sock = socket.socket(socket.AF_INET6 if ":" in _target[0] else socket.AF_INET, socket.SOCK_DGRAM)
            except (ValueError, OSError):
                _target = False
        else:
            _target = False
    return _target


def _context():
    ctx = ssl.create_default_context(cafile=os.environ.get("KOHAI_SYSLOG_CA") or None)
    ctx.minimum_version = ssl.TLSVersion.TLSv1_2
    return ctx


def _connect(target):
    s = socket.create_connection(target, timeout=5)
    if _proto == "tls":
        s = _context().wrap_socket(s, server_hostname=target[0])
    s.settimeout(5)
    return s


def _run(target):
    """Keeps one stream to the log server; reconnects after a failure, at most every 10 seconds."""
    conn, last_try = None, 0.0
    while True:
        frame = _q.get()
        for attempt in (1, 2):
            if conn is None:
                if time.time() - last_try < 10 and attempt == 1 and last_try:
                    break
                last_try = time.time()
                try:
                    conn = _connect(target)
                except (OSError, ssl.SSLError, ValueError):
                    conn = None
                    break
            try:
                conn.sendall(frame)
                break
            except (OSError, ssl.SSLError):
                try:
                    conn.close()
                except OSError:
                    pass
                conn = None


def _start(target):
    global _worker
    with _lock:
        if _worker is None:
            _worker = threading.Thread(target=_run, args=(target,), name="kohai-syslog", daemon=True)
            _worker.start()


def _cut(msg: str) -> bytes:
    """At most 8000 bytes, never in the middle of a letter (a long Hebrew line ended in half a letter)."""
    return msg.encode("utf-8")[:8000].decode("utf-8", "ignore").encode("utf-8")


def frame(msg: str) -> bytes:
    """One line as it goes on a stream: its length in bytes, a space, the line (RFC 6587 / RFC 5425)."""
    data = _cut(msg)
    return str(len(data)).encode() + b" " + data


def send(ts, actor, key, vars_, ip, actor_id=None):
    target = _setup()
    if not target:
        return
    body = json.dumps({"ts": ts, "actor": actor, "actor_id": actor_id, "event": key, "vars": vars_, "ip": ip},
                      ensure_ascii=False)
    # RFC 5424: facility local0 (16), severity notice (5)
    stamp = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(ts / 1000))
    msg = f"<133>1 {stamp} {socket.gethostname()} kohai - audit - {body}"
    if _proto == "udp":
        try:
            _sock.sendto(_cut(msg), target)
        except OSError:
            pass  # the log in the database is the record; syslog is a copy
        return
    _start(target)
    try:
        _q.put_nowait(frame(msg))
    except queue.Full:
        pass
