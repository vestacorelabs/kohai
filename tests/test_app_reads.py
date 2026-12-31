"""What the app reads for its own screens."""
from test_api import env, admin, H  # noqa: F401  (env is the fixture)


def test_privacy_notice_is_open_before_sign_in_and_has_only_the_notice(env):
    st, j = admin(env).change(lambda D: D["org"].update(privacyOwner="Acme Ltd", privacyRole="Privacy officer",
                                                    privacyContact="privacy@acme.example", privacyPhone="03-5551234"))
    assert st == 200, j
    c = env["client"]
    c.cookies.clear()
    r = c.get("/api/privacy")
    assert r.status_code == 200
    j = r.json()
    assert j["privacyOwner"] == "Acme Ltd" and j["privacyContact"] == "privacy@acme.example" and j["privacyPhone"] == "03-5551234"
    assert set(j) == {"ok", "org", "privacyOwner", "privacyRole", "privacyName", "privacyContact", "privacyPhone", "privacyUrl", "privacyDuty"}


def test_kind_names_the_organization_before_sign_in(env):
    j = env["client"].get("/api/kind").json()
    assert j["kind"] == "org" and j["org"]["en"] == "Test Org"


def _docx(paragraphs):
    import io, zipfile
    W = 'xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"'
    body = "".join(f'<w:p><w:pPr>{"<w:pStyle w:val=%r/>" % st if st else ""}{"<w:numPr/>" if num else ""}</w:pPr><w:r><w:t>{t}</w:t></w:r></w:p>'.replace("'", '"')
                   for st, num, t in paragraphs)
    b = io.BytesIO()
    with zipfile.ZipFile(b, "w") as z:
        z.writestr("word/document.xml", f'<?xml version="1.0"?><w:document {W}><w:body>{body}</w:body></w:document>')
    return b.getvalue()


def test_readiness_usage_and_the_sample_pack(env):
    a = admin(env)
    c = a.c
    r = c.get("/api/admin/ready").json()
    got = {i["id"]: i["done"] for i in r["items"]}
    assert got["mail"] is False and got["admin2"] is False and got["post"] is False and got["app"] is (__import__("app.deploy", fromlist=["x"]).apk_path() is not None) and got["units"] is True  # the app comes from the GitHub release
    assert c.post("/api/admin/sample", json={"op": "load"}, headers=H).status_code == 200
    a.refresh()
    assert any(p["id"].startswith("smp-") for p in a.D["extra"]) and a.D["path"], "posts and a path came in"
    assert all(p["byId"] == "p1" for p in a.D["extra"] if p["id"].startswith("smp-"))
    assert c.post("/api/admin/sample", json={"op": "load"}, headers=H).status_code == 400  # not twice
    r = c.get("/api/admin/ready").json()
    assert r["sample"] is True and {i["id"]: i["done"] for i in r["items"]}["post"] is False  # samples are not "a first post"
    # a real post stays when the samples go
    st, j = a.change(lambda D: D["extra"].insert(0, {"id": "real1", "type": "issue", "title": "Real one", "body": "x", "vis": "org", "unit": "u1",
                                                      "by": "x", "d": "1.1.2026", "votes": 0, "saved": 0, "lang": "en", "tags": [], "fixed": False}))
    assert st == 200, j
    assert c.post("/api/admin/sample", json={"op": "remove"}, headers=H).status_code == 200
    a.refresh()
    assert [p["id"] for p in a.D["extra"]] == ["real1"] and a.D["path"] == []
    u = c.get("/api/admin/usage").json()
    assert u["people"][0]["in"] >= 1 and u["never"] == 0 and u["days"] == 30
    # the install puts the app's file in web/app (get-app.sh); one put in <data>/app replaces it
    import app.config as _cfg
    assert c.get("/kohai.apk").status_code == (200 if __import__("app.deploy", fromlist=["x"]).apk_path() else 404)
    import os
    os.makedirs(os.path.join(env["dir"], "app"), exist_ok=True)
    open(os.path.join(env["dir"], "app", "kohai.apk"), "wb").write(b"PK\x03\x04apk")
    r = c.get("/app", headers={"User-Agent": "Mozilla/5.0 (Linux; Android 14)", "Accept-Language": "he-IL"})
    assert c.get("/kohai.apk").status_code == 200 and "intent://setup?s=" in r.text and "package=labs.vestacore.kohai;" in r.text
    assert "browser_fallback_url=" in r.text and "kohai.apk" in r.text and "פתיחה באפליקציה" in r.text
    assert "kohai://setup?s=" in c.get("/app", headers={"User-Agent": "Mozilla/5.0 (Windows NT 10.0)"}).text


def test_the_app_from_the_release_comes_before_the_one_in_the_package(env, tmp_path, monkeypatch):
    from app import config, deploy
    from app.version import VERSION
    d = tmp_path / "web" / "app"
    d.mkdir(parents=True)
    monkeypatch.setattr(config, "ROOT", tmp_path)
    monkeypatch.setattr(config, "DATA_DIR", tmp_path / "data")
    assert deploy.apk_path() is None
    (d / "kohai.apk").write_bytes(b"in the package")
    (d / "kohai-0.1.apk").write_bytes(b"another version")
    assert deploy.apk_path().read_bytes() == b"in the package"
    (d / f"kohai-{VERSION}.apk").write_bytes(b"from the release")
    assert deploy.apk_path().read_bytes() == b"from the release"
    (tmp_path / "data" / "app").mkdir(parents=True)
    (tmp_path / "data" / "app" / "kohai.apk").write_bytes(b"the administrator's")
    assert deploy.apk_path().read_bytes() == b"the administrator's"


def test_only_an_administrator_sees_readiness_and_usage(env):
    from test_api import add_user, first_login
    a = admin(env)
    add_user(a, "p9", "member9", ["u1"])
    m = first_login(env, "member9")
    assert m.c.get("/api/admin/ready").status_code == 403 and m.c.get("/api/admin/usage").status_code == 403
    assert m.c.post("/api/admin/sample", json={"op": "load"}, headers=H).status_code == 403


def test_a_word_document_becomes_a_guide_draft(env):
    a = admin(env)
    doc = _docx([("Title", False, "Replacing a toner"), ("", False, "Do this when the print is faded."), ("", True, "Open the front door"),
                 ("", False, "Pull the green handle."), ("", True, "Shake the new toner"), ("", True, "Slide it in until it clicks")])
    r = a.c.post("/api/import/doc", content=doc, headers={**H, "X-Name": "toner.docx"})
    j = r.json()
    assert r.status_code == 200 and j["title"] == "Replacing a toner" and j["type"] == "guide"
    assert j["text"].splitlines() == ["1. Open the front door", "Pull the green handle.", "2. Shake the new toner", "3. Slide it in until it clicks"]
    assert j["lead"] == "Do this when the print is faded."
    # the guide's own "When:" and "Need:" lines stay lines of their own, not steps
    doc = _docx([("Title", False, "Toner"), ("", False, "When: the print is faded"), ("", False, "Need: a new toner, gloves"),
                 ("", True, "Open the front door"), ("", True, "Slide it in")])
    j = a.c.post("/api/import/doc", content=doc, headers={**H, "X-Name": "t.docx"}).json()
    assert j["text"].splitlines() == ["When: the print is faded", "Need: a new toner, gloves", "1. Open the front door", "2. Slide it in"]
    assert a.c.post("/api/import/doc", content=b"not a document", headers=H).status_code == 400
    assert a.c.post("/api/import/doc", content=doc).status_code in (400, 403)  # the header that marks a real page is needed


def test_the_app_window_is_not_one_of_the_open_pages(env):
    import app.practice as practice
    practice.forget_tabs()
    c = admin(env).c
    t = lambda i, ua=None, **kw: c.post("/api/tab", json=dict(id=i, **kw), headers=dict(H, **({"User-Agent": ua} if ua else {})))
    assert t("A", open=1).status_code == 200 and t("B", open=1).status_code == 200
    r = t("app1", ua="Mozilla/5.0 (Linux; Android 14; wv) KohaiApp/1", open=1)
    assert r.status_code == 200 and r.json()["n"] == 0
    assert t("A").status_code == 200 and t("B").status_code == 200  # the window pushed no browser page out
    practice.forget_tabs()
