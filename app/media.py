"""Uploaded images and files.

The browser sends pictures and files inside the data as data: URLs. Before
anything is stored, each one is taken out, checked by its content (not by the
name or the type the browser claims), saved under data/media, and replaced
with a short /api/media/<id> address. Images are re-encoded with Pillow, which
drops EXIF (location, camera, time) and all other embedded metadata.
"""
import base64
import binascii
import io
import re
import secrets
import time

from PIL import Image, ImageOps, UnidentifiedImageError

from . import config, db

DATA_URL = re.compile(r"^data:([\w.+-]+/[\w.+-]+)?(;[\w=.+-]+)*;base64,(.*)$", re.S)
Image.MAX_IMAGE_PIXELS = 40_000_000

# What a stored file is served as, decided from the first bytes.
SIGNATURES = [
    (b"%PDF-", "application/pdf"),
    (b"PK\x03\x04", "application/zip"),
]
SAFE_INLINE = {"image/jpeg", "image/png", "image/webp", "image/gif", "application/pdf", "video/mp4"}


class MediaError(ValueError):
    pass


def _sniff(raw: bytes):
    for sig, mime in SIGNATURES:
        if raw.startswith(sig):
            return mime
    head = raw[:300].lstrip().lower()
    if head.startswith(b"<svg") or (head.startswith(b"<?xml") and b"<svg" in raw[:2000].lower()):
        return "image/svg+xml"
    return None


def _clean_image(raw: bytes):
    """Re-encode an image without metadata. Returns (bytes, mime) or None if it is not an image."""
    try:
        im = Image.open(io.BytesIO(raw))
        fmt = (im.format or "").upper()
        im.load()
    except (UnidentifiedImageError, OSError, Image.DecompressionBombError, SyntaxError):
        return None
    if fmt not in ("JPEG", "PNG", "WEBP", "GIF", "MPO", "BMP", "TIFF"):
        return None
    im = ImageOps.exif_transpose(im)  # keep the photo upright once the orientation tag is gone
    out = io.BytesIO()
    if fmt == "PNG" or (im.mode in ("RGBA", "LA", "P") and fmt != "JPEG"):
        if im.mode not in ("RGB", "RGBA", "L", "LA", "P"):
            im = im.convert("RGBA")
        im.save(out, "PNG", optimize=True)
        return out.getvalue(), "image/png"
    if im.mode != "RGB":
        im = im.convert("RGB")
    im.save(out, "JPEG", quality=88, optimize=True)
    return out.getvalue(), "image/jpeg"


def store(data_url: str, owner: str, name: str = "", created=None) -> str:
    m = DATA_URL.match(data_url)
    if not m:
        raise MediaError("bad data url")
    try:
        raw = base64.b64decode(m.group(3), validate=False)
    except (binascii.Error, ValueError):
        raise MediaError("bad base64")
    if len(raw) > config.MAX_UPLOAD_MB * 1048576:
        raise MediaError("too big")
    cleaned = _clean_image(raw)
    if cleaned:
        raw, mime = cleaned
    else:
        mime = _sniff(raw) or "application/octet-stream"
    mid = secrets.token_urlsafe(16)
    (config.MEDIA_DIR / mid).write_bytes(raw)
    if created is not None:
        created.append(mid)
    with db.tx() as c:
        c.execute("INSERT INTO media(id,mime,size,owner,created,name) VALUES(?,?,?,?,?,?)",
                  (mid, mime, len(raw), owner, int(time.time()), (name or "")[:200]))
    return f"/api/media/{mid}"


def extract(value, owner: str, created=None):
    """Walk any JSON value and replace every data: URL with a stored media address.

    The ids of new files go into `created`, so a save that is refused can remove them again."""
    if isinstance(value, str):
        if value.startswith("data:") and ";base64," in value[:200]:
            return store(value, owner, created=created)
        return value
    if isinstance(value, list):
        return [extract(v, owner, created) for v in value]
    if isinstance(value, dict):
        return {k: extract(v, owner, created) for k, v in value.items()}
    return value


def discard(ids):
    """Remove files that were stored for a save that did not go through."""
    for mid in ids:
        try:
            (config.MEDIA_DIR / mid).unlink(missing_ok=True)
            (config.MEDIA_DIR / (mid + ".jpg")).unlink(missing_ok=True)  # the still picture of a video
        except OSError:
            pass
    with db.tx() as c:
        for mid in ids:
            c.execute("DELETE FROM media WHERE id=?", (mid,))


def lookup(mid: str):
    if not re.fullmatch(r"[\w-]{10,40}", mid or ""):
        return None
    rows = db.q("SELECT mime,size,name,owner,state,info FROM media WHERE id=?", (mid,))
    if not rows:
        return None
    mime, size, name, owner, state, info = rows[0]
    path = config.MEDIA_DIR / mid
    if state == "ready" and not path.is_file():
        return None
    return {"path": path, "mime": mime, "name": name, "owner": owner, "state": state or "ready", "info": info}
