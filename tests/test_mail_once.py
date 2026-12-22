"""An email is sent once, even when a request and the background sender reach it together."""
import importlib
import threading


def test_send_once(tmp_path, monkeypatch):
    monkeypatch.setenv("KOHAI_DATA", str(tmp_path))
    monkeypatch.setenv("KOHAI_STATUS_CHECK", "0")
    import app.config, app.db, app.mail
    for m in (app.config, app.db, app.mail):
        importlib.reload(m)
    app.db.reset_for_tests()
    db, mail = app.db, app.mail
    with db.tx() as c:
        pass
    sent = []
    monkeypatch.setattr(mail, "smtp_settings", lambda: {"host": "x", "port": 25, "sec": "none", "user": "", "password": "",
                                                        "from": "a@b.c", "org": {}})

    class S:
        def __init__(self, *a, **k): pass
        def __enter__(self): return self
        def __exit__(self, *a): return False
        def send_message(self, m):
            sent.append(m["Subject"])
    monkeypatch.setattr(mail.smtplib, "SMTP", S)
    # a background sender left running by earlier tests scans the queue too; keep it out of this test
    q0 = db.q
    monkeypatch.setattr(db, "q", lambda sql, *a, **k: [] if "status IN ('queued','retry') ORDER BY id" in sql else q0(sql, *a, **k))
    with db.tx() as c:
        mid = mail.queue_mail(c, "x@y.z", "hello", "body")
    ts = [threading.Thread(target=mail.send_now, args=(mid,)) for _ in range(4)]
    [t.start() for t in ts]
    [t.join() for t in ts]
    assert sent == ["hello"]
    assert db.q("SELECT status FROM mail_outbox WHERE id=?", (mid,))[0][0] == "sent"
    assert mail.send_now(mid) == (True, None)


def test_status_check_is_off_until_turned_on(tmp_path, monkeypatch):
    """A new install makes no outbound connection by itself."""
    monkeypatch.setenv("KOHAI_DATA", str(tmp_path))
    monkeypatch.delenv("KOHAI_STATUS_CHECK", raising=False)
    import app.config, app.db, app.licensing
    for m in (app.config, app.db, app.licensing):
        importlib.reload(m)
    app.db.reset_for_tests()
    with app.db.tx() as c:
        pass
    assert app.licensing.auto_on() is False
    app.licensing.set_auto(True)
    assert app.licensing.auto_on() is True
    monkeypatch.setenv("KOHAI_STATUS_CHECK", "0")
    assert app.licensing.auto_on() is False
