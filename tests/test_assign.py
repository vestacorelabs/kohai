"""Written answers by key points and by a person, and practice given straight to people."""
import pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from app import practice, sem


def test_points_by_words():
    pts = ["מדפיסים דף הגדרות", "מקלידים את הכתובת"]
    assert practice.points_ok("קודם מדפיסים את דף ההגדרות, ואז מקלידים כתובת", pts, 2)
    assert not practice.points_ok("מחליפים טונר", pts, 1)


def test_points_need():
    pts = ["כבל", "חשמל", "נורית"]
    assert practice.points_ok("בודקים את הכבל ואת החשמל", pts, 2)
    assert not practice.points_ok("בודקים את הכבל", pts, 2)


def test_review_waits(monkeypatch):
    items = [{"id": "a", "t": "text", "q": "למה?"}, {"id": "b", "t": "tf", "q": "x"}]
    monkeypatch.setattr(practice, "keys", lambda: {"dX": {"a": {"m": "review", "s": []}, "b": True}})
    res = practice.check("dX", items, {"a": "כי ככה", "b": True})
    assert res == {"a": practice.WAIT, "b": True}
    assert practice.check("dX", items, {"a": "", "b": True})["a"] is False


def test_clean_modes():
    m = {"cats": [{"id": "c"}]}
    raw = {"cat": "c", "kind": "quiz", "title": "בדיקה", "items": [
        {"t": "text", "q": "שאלה", "mode": "points", "points": ["אחת", "שתיים"], "need": 1},
        {"t": "text", "q": "שאלה", "mode": "review"}]}
    d, key = practice.clean(m, raw)
    assert d and d["items"][0]["mode"] == "points" and d["items"][1]["mode"] == "review"
    k = list(key.values())
    assert k[0] == {"m": "points", "p": ["אחת", "שתיים"], "n": 1} and k[1] == {"m": "review", "s": []}


def test_model_when_there():
    if not sem.enabled():
        return
    assert sem.points_found("בודקים בדף ההגדרות של המדפסת מה הכתובת שלה", ["מדפיסים דף הגדרות כדי לראות את כתובת ה-IP"]) == [True]
    assert sem.points_found("מחליפים טונר", ["מדפיסים דף הגדרות כדי לראות את כתובת ה-IP"]) == [False]
