"""Fixes after the audit."""
import json
import sqlite3

from test_api import H, add_user, admin, first_login, jpeg_with_gps, post
from test_api import env  # noqa: F401


def _units(a):
    a.change(lambda D: D["units"].extend([{"id": "u2", "name": {"en": "A", "he": "א"}, "parent": "u1"},
                                         {"id": "u3", "name": {"en": "B", "he": "ב"}, "parent": "u1"}]))
    add_user(a, "p2", "dana", ["u2"])
    add_user(a, "p3", "yossi", ["u3"])


def _restricted_image(env):
    a = admin(env)
    _units(a)
    d = first_login(env, "dana")
    st, j = d.change(lambda D: post(D, "d1", "Dana", unit="u2", vis="unit") and None
                     or D.setdefault("stepimg", {}).update({"d1": {"0": [jpeg_with_gps()]}}))
    assert st == 200, j
    return a, d, d.D["stepimg"]["d1"]["0"][0]


def test_k01_a_link_in_your_own_post_does_not_open_someone_elses_file(env):
    a, d, url = _restricted_image(env)
    y = first_login(env, "yossi")
    assert y.c.get(url).status_code == 404
    st, _ = y.change(lambda D: post(D, "y1", "Yossi", unit="u3", vis="org", body="see " + url))
    assert y.c.get(url).status_code == 404
    st, _ = y.change(lambda D: next(u for u in D["users"] if u["id"] == "p3").update(avatar=url))
    assert y.c.get(url).status_code == 404
    # the uploader and the people who may read the post still open it
    assert d.c.get(url).status_code == 200
    assert a.c.get(url).status_code == 200


def test_k01_the_uploader_may_share_their_own_file_in_another_post(env):
    a, d, url = _restricted_image(env)
    st, _ = d.change(lambda D: post(D, "d2", "Dana", unit="u2", vis="org", body="for everyone " + url))
    assert st == 200
    y = first_login(env, "yossi")
    assert y.c.get(url).status_code == 200


def test_k02_who_knows_best_shows_only_what_the_reader_may_read(env):
    a = admin(env)
    _units(a)
    d = first_login(env, "dana")
    d.change(lambda D: post(D, "d9", "Dana", unit="u2", vis="unit", tags=["project-orion-secret"]))
    y = first_login(env, "yossi")
    assert "project-orion-secret" not in y.c.get("/api/knows").json().get("topics", {})
    assert "project-orion-secret" in d.c.get("/api/knows").json().get("topics", {})


def test_k07_the_log_chain_has_a_key_and_a_start(env):
    from app import db
    a = admin(env)
    _units(a)
    assert db.verify_log()[1] is None
    # lines taken from the start by hand are found
    with db.tx() as c:
        c.execute("DELETE FROM audit_log WHERE id IN (SELECT id FROM audit_log ORDER BY id LIMIT 2)")
    assert db.verify_log()[1] is not None


def test_k07_a_chain_written_without_the_key_does_not_pass(env):
    import hashlib
    from app import db
    a = admin(env)
    rows = db.q("SELECT id,ts,actor,key,vars,ip,actor_id FROM audit_log ORDER BY id")
    prev = ""
    with db.tx() as c:
        for i, (rid, ts, actor, key, vj, ip, aid) in enumerate(rows):
            if i == 0:
                vj = '{"forged": 1}'
                c.execute("UPDATE audit_log SET vars=? WHERE id=?", (vj, rid))
            h = hashlib.sha256(json.dumps([prev, ts, actor, key, vj, ip, aid], ensure_ascii=False).encode()).hexdigest()
            c.execute("UPDATE audit_log SET hash=? WHERE id=?", (h, rid))
            prev = h
    assert db.verify_log()[1] is not None


def test_k07_the_retention_keeps_the_chain_whole(env):
    import time
    from app import db
    a = admin(env)
    _units(a)
    old = int((time.time() - 1000 * 86400) * 1000)
    with db.tx() as c:
        c.execute("UPDATE audit_log SET ts=? WHERE id IN (SELECT id FROM audit_log ORDER BY id LIMIT 3)", (old,))
    # the changed times break the chain of those lines, which the retention is about to remove anyway
    db.prune_audit(365)
    n, bad = db.verify_log()
    assert bad is None and n > 0
    assert db.q("SELECT 1 FROM audit_log WHERE key=?", (db.PRUNED,))
    # the line about the retention is not in the admin's list
    assert all(x["key"] != db.PRUNED for x in db.recent_audit())


def test_k07_a_restore_keeps_the_running_log(tmp_path):
    from app import restore
    live, back = tmp_path / "live.db", tmp_path / "back.db"
    schema = "CREATE TABLE audit_log(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER, actor TEXT, key TEXT, vars TEXT, ip TEXT, hash TEXT, actor_id TEXT)"
    for p, rows in ((live, [(1, "a"), (2, "b"), (3, "c")]), (back, [(1, "old")])):
        con = sqlite3.connect(p)
        con.execute(schema)
        con.executemany("INSERT INTO audit_log(id,ts,actor,key,vars,ip,hash,actor_id) VALUES(?,0,?,'k','{}','','h',NULL)", rows)
        con.commit()
        con.close()
    restore._keep_log(live, back)
    con = sqlite3.connect(back)
    assert [r[0] for r in con.execute("SELECT actor FROM audit_log ORDER BY id")] == ["a", "b", "c"]
    con.close()


def test_k12_no_youtube_lookup_when_youtube_is_off(env):
    from app import orgset
    a = admin(env)
    a.change(lambda D: D["org"].update(ytOn=0))
    orgset.forget()
    assert a.c.get("/api/yt/title?id=dQw4w9WgXcQ").json() == {"ok": False}


def test_k25_a_locked_installation_keeps_only_the_backup_itself_open():
    from app import licensing
    assert licensing.open_when_locked("/api/admin/backup", "POST")
    assert licensing.open_when_locked("/api/admin/backups", "GET")
    assert not licensing.open_when_locked("/api/admin/backups/upload", "POST")
    assert not licensing.open_when_locked("/api/admin/backups/delete", "POST")
    assert not licensing.open_when_locked("/api/admin/restore", "POST")
    assert licensing.open_when_locked("/api/auth/login", "POST")


def test_k26_a_backup_bigger_than_the_disk_is_refused(env, tmp_path, monkeypatch):
    import shutil
    import zipfile
    from app import restore
    p = tmp_path / "b.zip"
    with zipfile.ZipFile(p, "w") as z:
        z.writestr("kohai.db", b"x" * 1000)
    monkeypatch.setattr(shutil, "disk_usage", lambda _p: shutil._ntuple_diskusage(10, 10, 100))
    try:
        restore._check_zip(p)
        assert False, "should refuse"
    except ValueError as e:
        assert str(e) == "rs:notBackup"


def test_related_posts_of_a_post_you_cannot_read_are_empty(env):
    import numpy as np
    from app import semidx
    a = admin(env)
    _units(a)
    d = first_login(env, "dana")
    d.change(lambda D: post(D, "d5", "Dana", unit="u2", vis="unit") and None or post(D, "d6", "Dana", unit="u2", vis="org"))
    y = first_login(env, "yossi")
    keep = dict(semidx._ix)
    try:
        semidx._ix.update(ids=["d5", "d6"], v=np.array([[1.0, 0.0], [0.99, 0.1]], dtype=np.float32))
        assert y.c.get("/api/sem/related/d5").json()["res"] == []
        assert d.c.get("/api/sem/related/d6").json()["ok"]
    finally:
        semidx._ix.clear()
        semidx._ix.update(keep)


# ---------------------------------------------------------------- K-16, K-11, K-18

def test_k16_order_differs_per_person_and_check_follows_it(env, monkeypatch):
    from app import quiz
    bank = {"it": [{"he": "ש", "en": "q", "o": {"he": list("abcde"), "en": list("abcde")}} for _ in range(6)]}
    monkeypatch.setattr(quiz, "bank", lambda: bank)
    a = [quiz.user_order("u1", "it", i) for i in range(6)]
    b = [quiz.user_order("u2", "it", i) for i in range(6)]
    assert a != b
    assert a == [quiz.user_order("u1", "it", i) for i in range(6)]
    picks_a = [o.index(0) for o in a]
    assert quiz.check("it", picks_a, "u1") == []
    assert quiz.check("it", picks_a, "u2") != []
    shown = quiz.for_client("u1")["it"][0]["o"]["en"]
    assert shown[a[0].index(0)] == "a"


def test_k11_pushed_out_page_is_refused_everywhere():
    from app import practice
    practice.forget_tabs()
    assert practice.tab("u", "t1", 2)[0] and practice.tab("u", "t2", 2)[0]
    assert practice.tab("u", "t3", 2, open_=True)[0]  # the newest wins, t1 is pushed out
    assert not practice.tab_may_act("u", "t1", 2)
    assert practice.tab_may_act("u", "t2", 2) and practice.tab_may_act("u", "t3", 2)
    assert not practice.tab_may_act("u", "t9", 2)            # a page that never asked, while the list is full
    assert practice.tab_may_act("u", "t9", 2, write=False)   # but it may read: a new page reads before it registers
    assert not practice.tab_may_act("u", "t1", 2, write=False)  # a page that was pushed out may not even read
    assert not practice.tab_may_act("u", "", 2, write=True)  # a script with no page id
    assert practice.tab_may_act("u", "", 2, write=False)     # a picture the browser opens
    assert practice.tab_may_act("u", "t9", 0)                # the limit turned off
    assert practice.tab("u", "t1", 2, open_=True)[0]         # "Continue here" brings it back
    assert practice.tab_may_act("u", "t1", 2)
    practice.forget_tabs()


def test_k11_server_refuses_a_page_that_was_pushed_out(env):
    from app import practice
    practice.forget_tabs()
    a = admin(env)
    for t in ("t1", "t2"):
        assert a.c.post("/api/tab", json={"id": t}, headers=H).status_code == 200
    assert a.c.post("/api/tab", json={"id": "t3", "open": 1}, headers=H).status_code == 200
    r = a.c.get("/api/state", headers={**H, "x-kohai-tab": "t1"})
    assert r.status_code == 409 and r.json().get("detail") == "tabs"
    assert a.c.get("/api/state", headers={**H, "x-kohai-tab": "t3"}).status_code == 200
    # the Android app is not counted
    assert a.c.get("/api/state", headers={**H, "x-kohai-tab": "t1", "user-agent": "KohaiApp/30"}).status_code == 200
    practice.forget_tabs()


def test_k11_the_apps_own_connections_are_not_counted(env):
    """The app's native connections said only Dalvik/ in the user agent, so with two browser pages open
    every save from the app was refused. They carry the device id, which no browser page sends."""
    from app import practice
    practice.forget_tabs()
    a = admin(env)
    for t in ("t1", "t2"):
        assert a.c.post("/api/tab", json={"id": t}, headers=H).status_code == 200
    dalvik = {**H, "user-agent": "Dalvik/2.1.0 (Linux; U; Android 16)"}
    assert a.c.post("/api/seen", json={"pid": "g1"}, headers=dalvik).status_code == 409
    assert a.c.post("/api/seen", json={"pid": "g1"}, headers={**dalvik, "x-kohai-device": "a1b2c3d4e5f6"}).status_code == 200
    assert a.c.post("/api/seen", json={"pid": "g1"}, headers={**dalvik, "user-agent": "Dalvik/2.1.0 KohaiApp/1"}).status_code == 200
    assert a.c.post("/api/seen", json={"pid": "g1"}, headers={**H, "x-kohai-tab": "t9"}).status_code == 409  # a 3rd page
    practice.forget_tabs()


def test_k18_stream_frame_and_settings(monkeypatch):
    from app import syslog
    assert syslog.frame("abc") == b"3 abc"
    assert syslog.frame("שלום").startswith(b"8 ")
    long = syslog.frame("א" * 5000)  # 10000 bytes: cut to whole letters
    long.split(b" ", 1)[1].decode("utf-8")
    assert int(long.split(b" ", 1)[0]) == 8000
    monkeypatch.setattr(syslog, "_target", None)
    monkeypatch.setenv("KOHAI_SYSLOG", "10.0.0.5:6514")
    monkeypatch.setenv("KOHAI_SYSLOG_PROTO", "tls")
    assert syslog._setup() == ("10.0.0.5", 6514) and syslog._proto == "tls"
    monkeypatch.setattr(syslog, "_target", None)
    monkeypatch.setenv("KOHAI_SYSLOG_PROTO", "rot13")
    syslog._setup()
    assert syslog._proto == "udp"
    monkeypatch.setattr(syslog, "_target", None)


def test_k18_tls_lines_reach_a_log_server(monkeypatch, tmp_path):
    import socket as so
    import ssl
    import subprocess
    import threading
    import time
    from app import syslog
    key, crt = tmp_path / "k.pem", tmp_path / "c.pem"
    subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-keyout", str(key), "-out", str(crt),
                    "-days", "1", "-subj", "/CN=localhost", "-addext", "subjectAltName=DNS:localhost"],
                   check=True, capture_output=True)
    ctx = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    ctx.load_cert_chain(crt, key)
    srv = so.socket()
    srv.bind(("127.0.0.1", 0))
    srv.listen(1)
    port = srv.getsockname()[1]
    got = []

    def serve():
        c, _ = srv.accept()
        with ctx.wrap_socket(c, server_side=True) as t:
            t.settimeout(3)
            buf = b""
            while b"audit" not in buf:
                part = t.recv(4096)
                if not part:
                    break
                buf += part
            got.append(buf)
    th = threading.Thread(target=serve, daemon=True)
    th.start()
    for k, v in (("_target", None), ("_worker", None), ("_sock", None)):
        monkeypatch.setattr(syslog, k, v)
    monkeypatch.setenv("KOHAI_SYSLOG", f"localhost:{port}")
    monkeypatch.setenv("KOHAI_SYSLOG_PROTO", "tls")
    monkeypatch.setenv("KOHAI_SYSLOG_CA", str(crt))
    syslog.send(int(time.time() * 1000), "admin", "ev.test", {}, "10.0.0.1", "p1")
    th.join(5)
    srv.close()
    assert got and b"ev.test" in got[0] and got[0].split(b" ", 1)[0].isdigit()
    monkeypatch.setattr(syslog, "_target", None)


def test_full_dns_name_is_in_the_hosts_and_the_certificate(tmp_path):
    """Install.sh put `hostname -f` on the list of names but not in the local certificate, so the browser
    passed the name check and stopped at the certificate. Runs install.sh's own lines with a made-up hostname."""
    import os, re, subprocess
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
    s = open(os.path.join(root, "install.sh"), encoding="utf-8").read()
    fq = re.search(r'^FQDN=.*$', s, re.M).group(0)
    san = re.search(r'^  SAN="DNS:\$HOST.*?\n(?=  # Two certificates)', s, re.M | re.S).group(0)
    fake = tmp_path / "hostname"
    fake.write_text('#!/bin/sh\n[ "$1" = -f ] && echo kohai.lab.example || echo kohai\n')
    fake.chmod(0o755)
    script = f'HOST=kohai; IPS="10.0.0.5"; DOMAIN=""\n{fq}\n{san}\necho "$SAN"'
    out = subprocess.run(["bash", "-c", script], env={**os.environ, "PATH": f"{tmp_path}:{os.environ['PATH']}"},
                         capture_output=True, text=True).stdout.strip()
    assert "DNS:kohai.lab.example" in out.split(","), out
    assert "${FQDN:+$FQDN,}" in s  # and on the list of names
