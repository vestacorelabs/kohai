"""The sample content comes in English, the default of the system, and in Hebrew to those who ask for it."""
import re

from test_api import H, admin, env  # noqa: F401

HE = re.compile("[\u0590-\u05ff]")


def _hebrew(x):
    """Hebrew anywhere in the sample, apart from the pairs that carry both languages."""
    if isinstance(x, dict):
        return [h for k, v in x.items() if not (k == "he" and "en" in x) for h in _hebrew(v)]
    if isinstance(x, (list, tuple)):
        return [h for v in x for h in _hebrew(v)]
    return [x] if isinstance(x, str) and HE.search(x) else []


def test_the_sample_is_all_english(env):
    from app import sample
    assert _hebrew(sample.source()) == []
    assert _hebrew(sample.source("he"))


def test_the_text_a_review_points_at_is_in_the_post(env):
    from app import sample
    for lang in ("en", "he"):
        s = sample.source(lang)
        posts = {p["id"]: p for p in s["POSTS"]}
        for r in s["D"]["reviews"]:
            if r.get("ctx"):
                assert r["ctx"] in posts[r["post"]]["body"]


def test_the_sample_button_follows_the_language(env):
    a = admin(env)
    for lang, hebrew in (("en", False), ("he", True)):
        assert a.c.post("/api/admin/sample", json={"op": "load", "lang": lang}, headers=H).status_code == 200
        a.refresh()
        got = [p["title"] for p in a.D["extra"] if p["id"] == "smp-g1"]
        assert len(got) == 1 and bool(HE.search(got[0])) == hebrew
        assert a.c.post("/api/admin/sample", json={"op": "remove"}, headers=H).status_code == 200
