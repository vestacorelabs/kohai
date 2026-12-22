"""The text of a post for the index, and by-meaning search when the model is there."""
import pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from app import sem, semidx


def test_post_text():
    p = {"title": "חיבור מדפסת", "when": "כשמדפסת לא מופיעה", "tags": ["מדפסות"], "need": ["כתובת IP"],
         "steps": [["description", "מדפיסים דף הגדרות", "לוחצים 3 שניות"]]}
    t = semidx.post_text(p)
    for x in ("חיבור מדפסת", "כשמדפסת", "מדפסות", "כתובת IP", "מדפיסים דף הגדרות", "לוחצים 3 שניות"):
        assert x in t


def test_rank_filters_what_one_may_not_see():
    import numpy as np
    semidx._ix.update(ids=["a", "b", "c"], v=np.eye(3, dtype="float32"))
    assert sorted(x[0] for x in semidx._rank(np.array([1, 0, 0], dtype="float32"), {"b", "c"})) == ["b", "c"]
    assert semidx._rank(np.array([0, 1, 0], dtype="float32"), {"a", "b"}, floor=0.5) == [["b", 1.0]]


def test_embed_when_there():
    if not sem.enabled():
        return
    v = sem.embed(["המדפסת לא מדפיסה", "printer does not print", "מתכון לעוגה"])
    assert float(v[0] @ v[1]) > float(v[0] @ v[2])
