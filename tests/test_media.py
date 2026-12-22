"""Videos, YouTube, manufacturer links and the PDF viewer files.

Run:  python3 -m pytest -q tests
The conversion tests need ffmpeg and ffprobe on the machine (they are in the Docker image).
"""
import json
import shutil
import subprocess
import time

import pytest

from test_api import H, add_user, admin, env, first_login, post  # noqa: F401

FF = shutil.which("ffmpeg") and shutil.which("ffprobe")


def make_video(path, size="640x360", secs=2, gps=True):
    cmd = ["ffmpeg", "-v", "error", "-y", "-f", "lavfi", "-i", f"testsrc=size={size}:rate=25", "-f", "lavfi",
           "-i", "sine=frequency=440", "-t", str(secs), "-c:v", "libx264", "-c:a", "aac"]
    if gps:
        cmd += ["-metadata", "location=+31.7683+035.2137/"]
    subprocess.run(cmd + [str(path)], check=True)
    return path.read_bytes()


@pytest.fixture(autouse=True)
def _video_worker(request):
    """These tests convert videos: the converter is the one background thread they need (tests/conftest.py)."""
    if "env" in request.fixturenames:
        request.getfixturevalue("env")["app"].video.start()
    yield


def upload(u, data, name="clip.mp4", headers=None):
    h = dict(H, **{"X-File-Name": name, "Content-Type": "application/octet-stream"})
    h.update(headers or {})
    return u.c.post("/api/upload/video", content=data, headers=h)


def wait_ready(u, url, secs=60):
    end = time.time() + secs
    while time.time() < end:
        st = u.c.get(url + "/info").json().get("state")
        if st != "processing":
            return st
        time.sleep(0.3)
    return "processing"


@pytest.mark.skipif(not FF, reason="needs ffmpeg")
def test_video_is_converted_without_location_and_plays_by_range(env, tmp_path):
    a = admin(env)
    r = upload(a, make_video(tmp_path / "in.mp4", size="1920x1080"))
    assert r.status_code == 200, r.text
    url = r.json()["url"]
    assert wait_ready(a, url) == "ready"
    mid = url.rsplit("/", 1)[1]
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format_tags:stream=codec_name,width", "-of", "json",
                          f"{env['dir']}/media/{mid}"], capture_output=True, text=True).stdout
    assert "location" not in out and '"h264"' in out and '"width": 1280' in out
    part = a.c.get(url, headers={"Range": "bytes=0-99"})
    assert part.status_code == 206 and len(part.content) == 100 and part.headers["content-type"] == "video/mp4"
    assert a.c.get(url + "/poster").status_code == 200
    assert not list((env["app"].video.INCOMING).glob("*")), "nothing is left in the incoming folder"


def test_only_videos_are_taken(env):
    a = admin(env)
    r = upload(a, b"%PDF-1.4 not a video" + b"x" * 5000, name="doc.pdf")
    assert r.status_code in (415, 503)  # 503 only where ffmpeg is missing
    assert not list(env["app"].video.INCOMING.glob("up-*"))


def test_upload_needs_the_header_and_a_sign_in(env):
    a = admin(env)
    assert a.c.post("/api/upload/video", content=b"x").status_code == 403
    from fastapi.testclient import TestClient
    assert TestClient(env["app"].main.app).post("/api/upload/video", content=b"x", headers=H).status_code == 401


def test_upload_size_limit(env, monkeypatch):
    a = admin(env)
    monkeypatch.setattr(env["app"].video, "MAX_MB", 1)
    r = upload(a, b"\x00\x00\x00\x18ftypmp42" + b"x" * (2 * 1048576))
    assert r.status_code == 413
    assert not list(env["app"].video.INCOMING.glob("up-*"))


@pytest.mark.skipif(not FF, reason="needs ffmpeg")
def test_video_follows_the_post_it_is_in(env, tmp_path):
    """Before a post uses it, only the person who uploaded it can open it; then whoever sees the post."""
    a = admin(env)

    def units(D):
        D["units"] += [{"id": "u2", "name": {"en": "A", "he": "א"}, "parent": "u1"},
                       {"id": "u4", "name": {"en": "B", "he": "ב"}, "parent": "u1"}]
    a.change(units)
    add_user(a, "p2", "dana", ["u2"])
    add_user(a, "p4", "noa", ["u4"])
    d, n = first_login(env, "dana"), first_login(env, "noa")
    url = upload(d, make_video(tmp_path / "v.mp4", gps=False)).json()["url"]
    assert d.c.get(url + "/info").status_code == 200
    assert n.c.get(url + "/info").status_code == 404
    assert d.change(lambda D: post(D, "g5", "x", unit="u2", vis="unit", vids=[{"k": "f", "u": url, "n": "v.mp4"}]))[0] == 200
    assert n.c.get(url + "/info").status_code == 404  # a unit post stays in the unit
    assert d.change(lambda D: next(p for p in D["extra"] if p["id"] == "g5").update(vis="org"))[0] == 200
    assert n.c.get(url + "/info").status_code == 200


@pytest.mark.parametrize("vids", [
    [{"k": "y", "id": "x\"><svg/onload=alert(1)>"}],
    [{"k": "y", "id": "abc"}],
    [{"k": "f", "u": "javascript:alert(1)"}],
    [{"k": "f", "u": "/api/media/abcdefghijkl", "x": "extra"}],
    [{"k": "z", "id": "dQw4w9WgXcQ"}],
    [{"k": "y", "id": "dQw4w9WgXcQ", "step": "1\" onx=\""}],
    [{"k": "y", "id": "dQw4w9WgXcQ"}] * 7,
])
def test_video_fields_are_checked(env, vids):
    a = admin(env)
    st, j = a.change(lambda D: post(D, "g7", "x", vids=vids))
    assert st in (400, 403) and any("vids" in e for e in j.get("errors", [])), j


@pytest.mark.parametrize("links", [
    [{"u": "javascript:alert(1)"}],
    [{"u": "https://a.example/\" onmouseover=\"alert(1)"}],
    [{"u": "ftp://a.example/x.pdf"}],
    [{"u": "https://a.example/x.pdf", "evil": 1}],
])
def test_link_fields_are_checked(env, links):
    a = admin(env)
    st, j = a.change(lambda D: post(D, "g8", "x", links=links))
    assert st in (400, 403) and any("links" in e for e in j.get("errors", [])), j


def test_good_links_and_youtube_are_kept(env):
    a = admin(env)
    st, j = a.change(lambda D: post(D, "g9", "x", vids=[{"k": "y", "id": "dQw4w9WgXcQ", "step": 0}],
                                    links=[{"t": "Manual", "u": "https://support.brother.com/g/b/manuallist.aspx?c=il"}]))
    assert st == 200, j
    p = next(p for p in a.D["extra"] if p["id"] == "g9")
    assert p["vids"][0]["id"] == "dQw4w9WgXcQ" and p["links"][0]["t"] == "Manual"


def test_file_address_cannot_break_out_of_the_link(env):
    """fileData goes into href="..." on the page: only a stored file address is accepted (found)."""
    a = admin(env)
    st, j = a.change(lambda D: post(D, "f1", "x", type="file", file="a.pdf", fileData='x" onclick="alert(1)'))
    assert st in (400, 403) and any("fileData" in e for e in j.get("errors", [])), j


def test_page_allows_only_youtube_privacy_frames_and_own_workers(env):
    a = admin(env)
    csp = a.c.get("/").headers["content-security-policy"]
    assert "frame-src https://www.youtube-nocookie.com;" in csp
    assert "worker-src 'self'" in csp and "media-src 'self'" in csp


def test_pdf_viewer_files_are_served_and_nothing_else(env):
    a = admin(env)
    r = a.c.get("/pdfjs/pdf.min.mjs")
    assert r.status_code == 200 and r.headers["content-type"].startswith("text/javascript")
    assert a.c.get("/pdfjs/pdf.worker.min.mjs").status_code == 200
    assert a.c.get("/pdfjs/wasm/openjpeg.wasm").headers["content-type"] == "application/wasm"
    for bad in ("/pdfjs/../app/config.py", "/pdfjs/%2e%2e/app/config.py", "/pdfjs/LICENSE", "/pdfjs/VERSION"):
        assert a.c.get(bad).status_code == 404, bad


def test_unused_videos_are_swept_after_a_day(env):
    a = admin(env)
    app = env["app"]
    old = int(time.time()) - 30 * 3600
    with app.db.tx() as c:
        c.execute("INSERT INTO media(id,mime,size,owner,created,name,state) VALUES('aaaaaaaaaaaaaaaaaaaaaa','video/mp4',1,'p1',?,'x','ready')", (old,))
        c.execute("INSERT INTO media(id,mime,size,owner,created,name,state) VALUES('bbbbbbbbbbbbbbbbbbbbbb','video/mp4',1,'p1',?,'y','ready')", (old,))
    for mid in ("aaaaaaaaaaaaaaaaaaaaaa", "bbbbbbbbbbbbbbbbbbbbbb"):
        (app.config.MEDIA_DIR / mid).write_bytes(b"x")
    a.change(lambda D: post(D, "g3", "x", vids=[{"k": "f", "u": "/api/media/bbbbbbbbbbbbbbbbbbbbbb"}]))
    used = set(app.store._index_media(app.db.master_ro()))
    assert app.video.sweep(used) == 1
    assert not (app.config.MEDIA_DIR / "aaaaaaaaaaaaaaaaaaaaaa").exists()
    assert (app.config.MEDIA_DIR / "bbbbbbbbbbbbbbbbbbbbbb").exists()


def test_youtube_link_forms(env):
    """The page reads the id from every common form of a YouTube address (checked by the same regex in Python)."""
    import re
    src = (env["app"].config.ROOT / "client" / "media_block.js").read_text(encoding="utf-8")
    rx = re.search(r"const m=s\.match\(/(.+?)/i\);return m\?m\[1\]", src).group(1).replace("\\/", "/")
    pat = re.compile(rx, re.I)
    for u in ("https://www.youtube.com/watch?v=dQw4w9WgXcQ", "https://youtu.be/dQw4w9WgXcQ?si=x",
              "https://m.youtube.com/watch?feature=share&v=dQw4w9WgXcQ", "https://www.youtube.com/shorts/dQw4w9WgXcQ",
              "youtube.com/embed/dQw4w9WgXcQ", "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ"):
        assert pat.match(u) and pat.match(u).group(1) == "dQw4w9WgXcQ", u
    for u in ("https://evil.example/watch?v=dQw4w9WgXcQ", "https://youtube.com.evil.example/watch?v=dQw4w9WgXcQ"):
        assert not pat.match(u), u


# ---------------------------------------------------------------- rate limits

def test_flood_from_one_address_gets_429(env, monkeypatch):
    m = env["app"].main
    monkeypatch.setattr(m, "RATE_IP", m.Bucket(5, 20))
    codes = [env["client"].get("/api/health").status_code for _ in range(40)]
    assert codes[:20] == [200] * 20 and 429 in codes
    r = env["client"].get("/api/health")
    assert r.status_code == 429 and r.headers["retry-after"]


def test_flood_from_one_session_gets_429_others_work(env, monkeypatch):
    a = admin(env)
    m = env["app"].main
    monkeypatch.setattr(m, "RATE_SESSION", m.Bucket(5, 20))
    codes = [a.c.get("/api/state").status_code for _ in range(40)]
    assert 429 in codes
    from fastapi.testclient import TestClient
    assert TestClient(m.app).get("/api/health").status_code == 200  # no session: only the address limit


def test_bucket_refills_and_forgets_old_keys():
    import app.main as m
    b = m.Bucket(1000, 2, cap=3)
    assert b.take("a") and b.take("a") and not b.take("a")
    time.sleep(0.01)
    assert b.take("a")
    for k in "bcde":
        b.take(k)
    assert len(b.b) == 3 and "a" not in b.b


def test_login_queue_is_limited(env, monkeypatch):
    m = env["app"].main
    monkeypatch.setattr(m, "_login_waiting", m.LOGIN_QUEUE)
    r = env["client"].post("/api/auth/login", json={"username": "x", "password": "y"}, headers=H)
    assert r.status_code == 503 and r.headers["retry-after"]


@pytest.mark.skipif(not FF, reason="needs ffmpeg")
def test_rare_decoders_are_never_opened(tmp_path):
    """A video in a codec phones do not use (MagicYUV, where PixelSmash CVE-2026-8461 was) is refused by the probe
    itself, before ffmpeg converts anything; a phone's MP4 passes."""
    from app import video
    good = tmp_path / "phone.mp4"
    make_video(good, gps=False)
    assert video.probe(good)[1:] == (640, 360)
    rare = tmp_path / "rare.avi"
    r = subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "lavfi", "-i", "testsrc=size=320x240:rate=25", "-t", "1",
                        "-c:v", "magicyuv", str(rare)], capture_output=True)
    if r.returncode != 0:
        pytest.skip("this ffmpeg has no MagicYUV encoder")
    with pytest.raises(video.VideoError):
        video.probe(rare)
