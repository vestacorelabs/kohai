"""Organization settings that the server itself follows (chosen by the administrator on the settings page).

Each value is read from the shared data and checked against a fixed list, so a bad value falls back to
the default. Read at most once every few seconds: some of these are asked on every request.
"""
import ipaddress
import time

from . import db

_cache = {"t": 0.0, "org": {}}

CHOICES = {
    "rateLevel": (("normal", "strict", "relaxed"), "normal"),
    "idleH": ((1, 2, 4, 8, 24), 2),
    "rememberD": ((1, 7, 14, 30), 14),
    "vidMaxMb": ((100, 250, 500, 1000, 2000), 500),
    "vidMaxMin": ((5, 10, 30, 60), 30),
    "vidQ": (("std", "high"), "std"),
    "ytOn": ((0, 1), 1),
    "backupWhen": (("off", "day", "week", "month"), "week"),
    "backupHour": (tuple(range(24)), 3),
    "backupKeep": ((4, 8, 14, 30), 8),
    "backupMedia": ((0, 1), 1),
    # the log keeps the app's device id and the phone's own address next to the address the server sees
    "logDev": ((0, 1), 1),
    "logDevIp": ((0, 1), 1),
}


def _org():
    now = time.monotonic()
    if now - _cache["t"] > 5:
        try:
            _cache["org"] = db.master_ro().get("org") or {}
        except Exception:
            pass
        _cache["t"] = now
    return _cache["org"]


def get(key):
    allowed, default = CHOICES[key]
    v = _org().get(key)
    return v if v in allowed else default


def forget():
    """After the settings change, read them again at once."""
    _cache["t"] = 0.0


def parse_proxies(text):
    """The addresses of the organization's proxies, as the administrator wrote them (an address or a range per item).
    Returns the list, or None when an item is not an address."""
    out = []
    for item in str(text or "").replace(",", " ").split():
        try:
            out.append(ipaddress.ip_network(item, strict=False))
        except ValueError:
            return None
    return out


_px = {"text": None, "nets": []}


def proxies():
    """Read on every request now (the rate limit too), so the parsed list is kept until the text changes."""
    text = _org().get("proxyIps")
    if text != _px["text"]:
        _px["nets"], _px["text"] = parse_proxies(text) or [], text
    return _px["nets"]
