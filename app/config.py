"""Paths, environment settings and branding.

Everything that names the product (its name and logo files) is read from one
place: data/branding.json, falling back to the files shipped in brand/.
"""
import base64
import json
import os
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA_DIR = Path(os.environ.get("KOHAI_DATA", ROOT / "data"))
MEDIA_DIR = DATA_DIR / "media"
DB_PATH = DATA_DIR / "kohai.db"
WEB_DIR = ROOT / "web"
BRAND_DIR = ROOT / "brand"

# Host names the server answers to, besides any private IP address. "*" accepts any (used only in tests).
ALLOWED_HOSTS = [h.strip() for h in os.environ.get("KOHAI_HOSTS", "*").split(",") if h.strip()]
# Set to 1 when the site is served over HTTPS, so the session cookie gets the Secure flag.
COOKIE_SECURE = os.environ.get("KOHAI_HTTPS", "0") == "1"
MAX_UPLOAD_MB = int(os.environ.get("KOHAI_MAX_UPLOAD_MB", "25"))
# One save may carry a file as base64 (a third bigger) and the rest of the data.
MAX_BODY_MB = int(os.environ.get("KOHAI_MAX_BODY_MB", str(MAX_UPLOAD_MB * 2 + 5)))

# Default mail server, used until an administrator sets one on the email page.
SMTP_DEFAULT_HOST = os.environ.get("SMTP_HOST", "")  # docker compose sets it to the Mailpit test inbox
SMTP_DEFAULT_PORT = int(os.environ.get("SMTP_PORT", "1025"))
PUBLIC_URL = os.environ.get("KOHAI_URL", "")

DEFAULT_BRAND = {
    "name": "Kohai",
    "logo_dark": "dark.svg",
    "logo_light": "onlight.svg",
    "icon": "icon.svg",
    "app_icon": "appicon.svg",
    "slogan": "Fixed it? Forward it.",
    "about_line": "Kohai today. Senpai tomorrow.",
}


def _b64(path: Path) -> str:
    return base64.b64encode(path.read_bytes()).decode()


def load_branding() -> dict:
    """Name and logos (as base64 SVG) from data/branding.json, or the defaults."""
    cfg = dict(DEFAULT_BRAND)
    custom = DATA_DIR / "branding.json"
    if custom.exists():
        try:
            cfg.update({k: v for k, v in json.loads(custom.read_text(encoding="utf-8")).items() if k in DEFAULT_BRAND})
        except (ValueError, OSError):
            pass

    def logo(key):
        name = cfg[key]
        for base in (DATA_DIR, BRAND_DIR):
            p = (base / name).resolve()
            if p.is_file() and base.resolve() in p.parents:
                return _b64(p)
        return _b64(BRAND_DIR / DEFAULT_BRAND[key])

    return {
        "name": str(cfg["name"])[:60],
        "LOGO_DARK": logo("logo_dark"),
        "LOGO_LIGHT": logo("logo_light"),
        "ICON": logo("icon"),
        "APPICON": logo("app_icon"),
        "slogan": str(cfg["slogan"])[:80],
        "about": str(cfg["about_line"])[:120],
    }


def url_fix(u):
    """A site address as typed, with its scheme in small letters ("Https://x" becomes "https://x")."""
    import re as _re
    return _re.sub(r"^\s*(https?)://", lambda m: m.group(1).lower() + "://", u or "", flags=_re.I).strip()
