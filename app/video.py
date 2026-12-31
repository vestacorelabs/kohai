"""Videos: uploaded as a file of their own (not inside a save), converted on the server, played inside the page.

A video arrives at /api/upload/video as the request body, written to disk as it comes (never held in memory).
Only video files are taken, decided by their first bytes. ffprobe checks it before anything else runs:
a video stream, a length limit and a picture size limit. Then one background worker converts it with ffmpeg
to MP4 (H.264 and AAC, at most 1280 pixels on the long side, the index at the start so playback starts at once),
drops every piece of metadata (location, phone model, time), and makes a still picture for the player.
The original is deleted. Until the conversion ends the file is "processing"; if it fails it is "failed".

Old phones play this format, and the server sends parts of the file on request (Range), so the player can jump.
"""
import json
import os
import queue
import secrets
import shutil
import subprocess
import threading
import time

from . import config, db

MAX_MB = int(os.environ.get("KOHAI_MAX_VIDEO_MB", "2000"))  # the ceiling; the organization picks below it
MAX_MIN = int(os.environ.get("KOHAI_MAX_VIDEO_MIN", "60"))


def max_mb():
    """The size the organization chose in the settings. KOHAI_MAX_VIDEO_MB, when set, is the ceiling."""
    from . import orgset
    return min(orgset.get("vidMaxMb"), MAX_MB)


def max_min():
    from . import orgset
    return min(orgset.get("vidMaxMin"), MAX_MIN)


def crf():
    from . import orgset
    return "22" if orgset.get("vidQ") == "high" else "26"


def rate():
    """(maxrate, bufsize): a ceiling for busy scenes. "High" gets a higher one, or CRF 22 would be cut
    back to the same 2.5 Mb/s as "normal" and the setting would change nothing."""
    from . import orgset
    return ("5000k", "10000k") if orgset.get("vidQ") == "high" else ("2500k", "5000k")
PENDING_PER_USER = 3      # videos of one person waiting for conversion at once
PENDING_ALL = 12          # all waiting conversions
KEEP_UNUSED_H = 24        # an uploaded video that no post uses is removed after this
INCOMING = config.DATA_DIR / "incoming"

_jobs = queue.Queue()
_started = False
_lock = threading.Lock()


class VideoError(ValueError):
    pass


def sniff(head: bytes):
    """True for the containers phones and cameras write: MP4/MOV/3GP, Matroska/WebM, AVI."""
    if len(head) >= 12 and head[4:8] == b"ftyp":
        return True
    if head.startswith(b"\x1a\x45\xdf\xa3"):
        return True
    if head[:4] == b"RIFF" and head[8:12] == b"AVI ":
        return True
    return False


def available():
    return bool(shutil.which("ffmpeg") and shutil.which("ffprobe"))


# Only the containers and decoders phones and cameras use are opened, by ffprobe and ffmpeg alike. A rare decoder
# with a known hole (PixelSmash in MagicYUV, CVE-2026-8461; the DVD subtitle parser, CVE-2026-6385) is then never
# reached by an uploaded file, whatever the next one turns out to be (check recent CVEs).
FORMATS = "mov,mp4,m4a,3gp,3g2,mj2,matroska,webm,avi"
CODECS = ("h264,hevc,vp8,vp9,av1,libdav1d,mpeg4,mjpeg,h263,"
          "aac,mp3,mp3float,opus,vorbis,pcm_s16le,pcm_s16be,pcm_u8,amrnb,amrwb,ac3,eac3,alac,flac")
ALLOW = ["-format_whitelist", FORMATS, "-codec_whitelist", CODECS]


def probe(path):
    """(duration seconds, width, height) or a VideoError."""
    try:
        out = subprocess.run(["ffprobe", "-v", "error", *ALLOW, "-show_entries", "format=duration:stream=codec_type,width,height",
                              "-of", "json", str(path)], capture_output=True, timeout=30, check=False)
    except subprocess.TimeoutExpired:
        raise VideoError("probe")
    if out.returncode != 0:
        raise VideoError("not-video")
    try:
        info = json.loads(out.stdout or b"{}")
    except ValueError:
        raise VideoError("not-video")
    vs = [s for s in info.get("streams", []) if s.get("codec_type") == "video" and s.get("width")]
    if not vs:
        raise VideoError("not-video")
    w, h = int(vs[0]["width"]), int(vs[0]["height"])
    try:
        dur = float((info.get("format") or {}).get("duration") or 0)
    except ValueError:
        dur = 0
    if dur <= 0:
        raise VideoError("not-video")
    if dur > max_min() * 60:
        raise VideoError("too-long")
    if w * h > 8192 * 4320:
        raise VideoError("too-large")
    return dur, w, h


def pending(owner=None):
    if owner is None:
        return db.q("SELECT COUNT(*) FROM media WHERE state='processing'")[0][0]
    return db.q("SELECT COUNT(*) FROM media WHERE state='processing' AND owner=?", (owner,))[0][0]


def accept(src, owner, name):
    """Called with the uploaded file on disk. Returns the media id; the conversion runs in the background."""
    with open(src, "rb") as f:
        head = f.read(64)
    if not sniff(head):
        raise VideoError("not-video")
    dur, w, h = probe(src)
    mid = secrets.token_urlsafe(16)
    os.replace(src, INCOMING / (mid + ".src"))
    with db.tx() as c:
        c.execute("INSERT INTO media(id,mime,size,owner,created,name,state,info) VALUES(?,?,?,?,?,?,?,?)",
                  (mid, "video/mp4", os.path.getsize(INCOMING / (mid + ".src")), owner, int(time.time()),
                   (name or "")[:200], "processing", json.dumps({"dur": round(dur, 1), "w": w, "h": h})))
    _jobs.put(mid)
    return mid


def poster_path(mid):
    return config.MEDIA_DIR / (mid + ".jpg")


def _convert(mid):
    src = INCOMING / (mid + ".src")
    out = INCOMING / (mid + ".mp4")
    still = INCOMING / (mid + ".jpg")
    if not src.exists():
        _set(mid, "failed")
        return
    rows = db.q("SELECT info FROM media WHERE id=?", (mid,))
    if not rows:
        src.unlink(missing_ok=True)
        return
    dur = (json.loads(rows[0][0] or "{}") or {}).get("dur") or 60
    # the long side at most 1280, either way round (phones film upright)
    scale = "scale='if(gte(iw,ih),min(1280,iw),-2)':'if(gte(iw,ih),-2,min(1280,ih))'"
    cmd = ["nice", "-n", "10", "ffmpeg", "-nostdin", "-hide_banner", "-loglevel", "error", "-y", *ALLOW, "-i", str(src),
           "-map", "0:v:0", "-map", "0:a:0?", "-map_metadata", "-1", "-map_chapters", "-1", "-sn", "-dn",
           "-vf", scale, "-c:v", "libx264", "-preset", "veryfast", "-crf", crf(), "-maxrate", rate()[0],
           "-bufsize", rate()[1], "-profile:v", "main", "-pix_fmt", "yuv420p", "-threads", "2",
           "-c:a", "aac", "-b:a", "96k", "-ac", "2", "-t", str(max_min() * 60),
           "-movflags", "+faststart", "-f", "mp4", str(out)]
    if not shutil.which("nice"):
        cmd = cmd[3:]
    ok = False
    try:
        r = subprocess.run(cmd, capture_output=True, timeout=int(dur * 6) + 300, check=False)
        ok = r.returncode == 0 and out.exists() and out.stat().st_size > 0
        if ok:
            subprocess.run(["ffmpeg", "-nostdin", "-hide_banner", "-loglevel", "error", "-y",
                            "-ss", str(min(1.0, dur / 2)), "-i", str(out), "-frames:v", "1",
                            "-vf", "scale='min(960,iw)':-2", "-q:v", "4", str(still)],
                           capture_output=True, timeout=60, check=False)
    except subprocess.TimeoutExpired:
        ok = False
    src.unlink(missing_ok=True)
    if not ok:
        out.unlink(missing_ok=True)
        still.unlink(missing_ok=True)
        _set(mid, "failed")
        return
    os.replace(out, config.MEDIA_DIR / mid)
    if still.exists():
        os.replace(still, poster_path(mid))
    with db.tx() as c:
        c.execute("UPDATE media SET state='ready', size=? WHERE id=?", ((config.MEDIA_DIR / mid).stat().st_size, mid))


def _set(mid, state):
    with db.tx() as c:
        c.execute("UPDATE media SET state=? WHERE id=?", (state, mid))


def _worker():
    while True:
        mid = _jobs.get()
        try:
            _convert(mid)
        except Exception as e:  # one bad file never stops the worker
            print(f"video {mid}: {e}", flush=True)
            try:
                _set(mid, "failed")
            except Exception:
                pass


def sweep(used_ids):
    """Remove videos that no post uses, a day after upload, and leftovers of uploads that never finished."""
    cut = int(time.time()) - KEEP_UNUSED_H * 3600
    rows = db.q("SELECT id FROM media WHERE mime LIKE 'video/%' AND created<?", (cut,))
    gone = [r[0] for r in rows if r[0] not in used_ids]
    for mid in gone:
        for p in (config.MEDIA_DIR / mid, poster_path(mid), INCOMING / (mid + ".src"), INCOMING / (mid + ".mp4")):
            p.unlink(missing_ok=True)
    if gone:
        with db.tx() as c:
            for mid in gone:
                c.execute("DELETE FROM media WHERE id=?", (mid,))
    for p in INCOMING.glob("up-*"):
        if p.stat().st_mtime < cut:
            p.unlink(missing_ok=True)
    return len(gone)


def start():
    """Start the worker once; conversions cut by a restart start again."""
    global _started
    with _lock:
        if _started:
            return
        _started = True
    INCOMING.mkdir(parents=True, exist_ok=True)
    for (mid,) in db.q("SELECT id FROM media WHERE state='processing'"):
        if (INCOMING / (mid + ".src")).exists():
            _jobs.put(mid)
        else:
            _set(mid, "failed")
    threading.Thread(target=_worker, daemon=True, name="video").start()
