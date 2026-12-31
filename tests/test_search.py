"""The global search: the pages and settings a person can open, found by their words (and by meaning when
the model is there) through POST /api/sem/places. Posts still come from /api/sem/search."""
from test_api import H, admin, env  # noqa: F401  (env is a fixture)

PLACES = [["set:pw", "Change password\nA new password for your account"],
          ["set:mail", "Outgoing mail server (SMTP)\nThe server that sends the system's emails"],
          ["page:log", "Activity log"],
          ["set:he", "החלפת סיסמה\nסיסמה חדשה לחשבון"]]


def test_places_by_words(env):
    a = admin(env)
    r = a.c.post("/api/sem/places", json={"q": "password", "places": PLACES}, headers=H)
    assert r.status_code == 200
    ids = [x[0] for x in r.json()["res"]]
    assert ids[0] == "set:pw" and "page:log" not in ids
    # Hebrew, with a prefix letter ("והסיסמה"), as the search of posts finds it
    ids = [x[0] for x in a.c.post("/api/sem/places", json={"q": "סיסמה", "places": PLACES}, headers=H).json()["res"]]
    assert ids == ["set:he"]
    assert a.c.post("/api/sem/places", json={"q": "smtp", "places": PLACES}, headers=H).json()["res"][0][0] == "set:mail"


def test_places_needs_sign_in_and_the_header(env):
    from fastapi.testclient import TestClient
    c = TestClient(env["app"].main.app)
    assert c.post("/api/sem/places", json={"q": "password", "places": PLACES}, headers=H).status_code in (401, 403)
    a = admin(env)
    assert a.c.post("/api/sem/places", json={"q": "password", "places": PLACES}).status_code == 403


def test_places_takes_a_bounded_list(env):
    a = admin(env)
    many = [[f"x{i}", "password " * 100] for i in range(400)] + [["bad"], [1, "password"], ["y", ""]]
    r = a.c.post("/api/sem/places", json={"q": "password", "places": many}, headers=H)
    assert r.status_code == 200 and len(r.json()["res"]) <= 10
    assert a.c.post("/api/sem/places", json={"q": "p", "places": PLACES}, headers=H).json()["res"] == []
    assert a.c.post("/api/sem/places", json={"q": "password", "places": "nope"}, headers=H).json()["res"] == []


def test_a_word_document_of_a_few_mb_is_read(env):
    """A real document with pictures was refused by the 1 MB limit of the other routes."""
    import io, zipfile, os as _os
    a = admin(env)
    b = io.BytesIO()
    with zipfile.ZipFile(b, "w", zipfile.ZIP_STORED) as z:
        z.writestr("word/document.xml", '<?xml version="1.0"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">'
                   '<w:body><w:p><w:r><w:t>מדריך גדול</w:t></w:r></w:p></w:body></w:document>')
        z.writestr("word/media/image1.png", _os.urandom(4 * 1024 * 1024))
    r = a.c.post("/api/import/doc", content=b.getvalue(), headers={**H, "Content-Type": "application/octet-stream"})
    assert r.status_code == 200 and r.json()["title"] == "מדריך גדול"
    r = a.c.post("/api/import/doc", content=b"PK" + b"0" * (16 * 1024 * 1024), headers={**H, "Content-Type": "application/octet-stream"})
    assert r.status_code in (400, 413)


def test_the_category_named_in_the_title_is_offered():
    """"how to change a printer's IP" was offered "Safety" by the nearest posts."""
    from app import semidx
    m = {"cats": [{"id": "print", "name": {"he": "מדפסות", "en": "Printers"}}, {"id": "net", "name": {"he": "רשת ואלחוט", "en": "Network and Wi-Fi"}},
                  {"id": "safe", "name": {"he": "בטיחות", "en": "Safety"}}]}
    assert semidx._cat_by_name(m, "איך לשנות IP למדפסת", "") == "print"
    assert semidx._cat_by_name(m, "Printer offline", "") == "print"
    assert semidx._cat_by_name(m, "הראוטר לא נותן אלחוט", "") == "net"
    assert semidx._cat_by_name(m, "נוהל בטיחות בעבודה", "") == "safe"
    assert semidx._cat_by_name(m, "משהו אחר לגמרי", "") is None


def test_posts_that_may_already_say_it_by_the_title_words():
    """"a printer does not work" offered no post. The title's own words find them now."""
    from app import semidx
    posts = [{"id": "a", "title": "מדפסת משותפת נעלמת מהרשימה"}, {"id": "b", "title": "חיבור מדפסת רשת לפי כתובת IP"},
             {"id": "c", "title": "מסך כחול אחרי עדכון"}]
    assert semidx._title_words("מדפסת לא עובדת", posts) == {"a", "b"}
    assert semidx._title_words("איך לשנות IP למדפסת", posts) == {"b"}
    assert semidx._title_words("משהו אחר", posts) == set()


def test_a_search_of_two_words_apart_is_not_a_missing_guide():
    """"printer ip" found nothing on a server with no language model, and was listed as a guide that is missing, while
    "Connect a network printer by its IP address" was there. The page, the app and this check use one rule."""
    from app import semlex
    p = {"id": "g", "title": "Connect a network printer by its IP address", "tags": ["Printers"],
         "steps": [["lan", "Enter the address", "Choose TCP/IP"]]}
    for q in ("printer ip", "ip printer", "PRINTER  IP", "network printer", "printer tcp"):
        assert semlex.has_all(q, p), q
    for q in ("printer toner", "scanner ip", "", "rinter ddress"):
        assert not semlex.has_all(q, p), q
    h = {"id": "h", "title": "חיבור מדפסת רשת לפי כתובת IP"}
    assert semlex.has_all("מדפסת כתובת", h) and semlex.has_all("כתובת מדפסת", h) and not semlex.has_all("מדפסת סורק", h)
