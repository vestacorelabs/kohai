"""A public account the person opens himself, switching accounts, and the email settings."""
import sqlite3, os

from test_api import H, User, add_user, admin, env, first_login  # noqa: F401


# linking accounts moved to two servers: tests/test_pubnet.py


def test_org_turns_an_email_off_and_account_emails_still_go(env):
    import app.mail as mail
    m = {"org": {"mailOn": {"comment": 0, "welcome": 0}}}
    assert not mail.allowed(m, "comment") and mail.allowed(m, "answer")
    assert mail.allowed(m, "welcome") and mail.allowed(m, "mfa")  # account and security emails always go out


def test_email_preview_and_samples_for_admins_only(env):
    a = admin(env)
    r = a.c.get("/api/admin/mail/preview?kind=comment&lang=he")
    assert r.status_code == 200 and "<html" in r.json()["html"] and r.json()["sub"]
    for k in ("welcome", "mfa", "digestDay", "gaps", "taskBack"):
        assert a.c.get(f"/api/admin/mail/preview?kind={k}&lang=en").status_code == 200
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    assert d.c.get("/api/admin/mail/preview?kind=comment").status_code == 403
    assert d.c.post("/api/admin/mail/sample", json={"all": 1}, headers=H).status_code == 403
