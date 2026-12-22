"""Product names in content loaded before the packs were fixed."""
from test_api import H, admin, env  # noqa: F401


def test_old_hebrew_names_become_product_names(env):
    admin(env)
    db, packs = env["app"].db, env["app"].packs
    with db.tx() as c:
        m = db.load_master()
        m.setdefault("cats", []).append({"id": "cX", "icon": "terminal", "name": {"he": "לינוקס", "en": "Linux"}})
        m.setdefault("cats", []).append({"id": "cY", "icon": "x", "name": {"he": "לינוקס שלנו", "en": "Ours"}})
        m.setdefault("extra", []).insert(0, {"id": "pk-lx-a", "pack": "lx", "title": "עדכונים בלינוקס", "tags": ["לינוקס"]})
        m["extra"].insert(0, {"id": "mine", "title": "מדריך לינוקס שלי"})
        m.setdefault("drills", []).append({"id": "dX", "title": "לינוקס: אבחון ראשון"})
        m.setdefault("packs", {})["lx"] = {"drills": ["dX"], "path": [], "posts": ["pk-lx-a"]}
        db.save_master(c, m, ["cats", "extra", "drills", "packs"])
        db.set_meta(c, "names_v1", "")
    assert packs.rename_products()
    m = db.master_ro()
    cats = {x["id"]: x["name"]["he"] for x in m["cats"]}
    assert cats["cX"] == "Linux" and cats["cY"] == "לינוקס שלנו"
    ex = {p["id"]: p for p in m["extra"]}
    assert ex["pk-lx-a"]["title"] == "עדכונים ב-Linux" and ex["pk-lx-a"]["tags"] == ["Linux"]
    assert ex["mine"]["title"] == "מדריך לינוקס שלי"
    assert next(d for d in m["drills"] if d["id"] == "dX")["title"] == "Linux: אבחון ראשון"
    assert not packs.rename_products()  # once


def test_the_mail_password_can_be_shown_and_is_logged(env):
    a = admin(env)
    assert a.c.post("/api/admin/mail/secret", headers=H).status_code == 404
    db, mail = env["app"].db, env["app"].mail
    with db.tx() as c:
        db.set_meta(c, "smtp_pass_enc", mail.encrypt_secret("S3cret-Mail!"))
    r = a.c.post("/api/admin/mail/secret", headers=H).json()
    assert r == {"ok": True, "password": "S3cret-Mail!"}
    assert db.q("SELECT COUNT(*) FROM audit_log WHERE key='ev.mailPassShown'")[0][0] == 1
