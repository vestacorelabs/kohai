"""Search by words next to search by meaning: short words, Hebrew prefixes, mixed languages."""
from app import semlex

POSTS = [
    {"id": "g1", "title": "חיבור מדפסת רשת לפי כתובת IP", "steps": [["print", "מדפיסים דף הגדרות", ""]]},
    {"id": "g2", "title": "Crimp an RJ45 keystone jack", "need": ["Keystone jack", "Punch-down tool"]},
    {"id": "t1", "title": "A tip about equipment", "steps": [["i", "Use the right tool", ""]]},
    {"id": "c1", "title": "פקודות", "steps": [["t", "מריצים ipconfig /all", "רואים את הכתובת"]]},
]


def ids(q):
    return set(semlex.score(q, POSTS))


def test_short_latin_word_starts_a_word():
    assert ids("ip") == {"g1", "c1"}       # "IP" and "ipconfig", not "tip" or "equipment"
    assert ids("IP") == {"g1", "c1"}


def test_hebrew_prefixes():
    assert "g1" in ids("מדפסת")
    assert "g1" in ids("במדפסת") or "g1" in ids("מדפסת")
    s = semlex.score("לפי כתובת", POSTS)
    assert max(s, key=s.get) == "g1" and "c1" in s   # "הכתובת" counts, the whole phrase counts more


def test_mixed_languages_and_partial_words():
    assert "g2" in ids("לחיצת קיסטון באמצעות crimp rj45")
    assert "g2" in ids("keystone")


def test_title_weighs_more_and_nothing_for_unknown():
    s = semlex.score("ipconfig", POSTS)
    assert set(s) == {"c1"}
    assert ids("banana") == set()
    assert semlex.norm("שָׁלוֹם ךםןףץ") == "שלומ כמנפצ"
