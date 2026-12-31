"""Search by words next to search by meaning.


Why: the model compared a whole query with a whole post. A query of one short word ("ip", "esd", "ad") is far
from every post, so it fell under the floor and the box stayed empty even when a post says "IP" in its steps. Two
things fix that, with no fixed word list:

  1. Words: a post that has the word of the search anywhere (title, when, tags, what you need, steps, body) is found.
     Hebrew prefixes (ו ה ב ל מ ש כ) before a word count; a short Latin word must start a word ("ip" finds "IP" and
     "ipconfig", not "tip" or "equipment").
  2. Meaning by parts (semidx.py): every post is also kept as its parts (title, when, what you need, tags, each step),
     and a search is compared with the closest part, so a short query meets a short text. The model is multilingual,
     so "virus" and "נוזקה" meet by meaning, not by a list.
"""
import re

_FINAL = str.maketrans("ךםןףץ", "כמנפצ")
_NIQQUD = re.compile(r"[֑-ׇ]")
_HEB = re.compile(r"[א-ת]")


def norm(s):
    s = _NIQQUD.sub("", str(s or "")).lower().translate(_FINAL)
    s = s.replace("׳", "'").replace("״", '"').replace("־", " ").replace("–", " ")
    return re.sub(r"\s+", " ", s).strip()




def _pattern(term):
    t = re.escape(term)
    if _HEB.match(term[:1]):
        return re.compile(r"(?:^|[^א-ת])[ובהלמשכ]{0,2}" + t)
    if term[:1].isalnum():
        return re.compile(r"(?<![a-z0-9])" + t)
    return re.compile(t)


def post_text(p):
    parts = [p.get("title", ""), p.get("when", "")]
    for k in ("tags", "need"):
        v = p.get(k)
        if isinstance(v, list):
            parts.append(" ".join(str(x) for x in v))
    for st in p.get("steps") or []:
        if isinstance(st, (list, tuple)):
            parts += [str(x) for x in st[1:7] if x]
    for k in ("body", "text", "fix", "file"):
        if isinstance(p.get(k), str):
            parts.append(p[k])
    return norm(" ".join(x for x in parts if x))


def has_all(q, p):
    """The page finds this post for this search: the words as typed, or every word of the search in any order. The same
    rule as postHit on the site (client/template.html) and in the app (Find.kt)."""
    qn = norm(q)
    words = qn.split()
    if not words:
        return False
    text = post_text(p)
    return qn in text or all(_pattern(w).search(text) for w in words)


def score(q, posts):
    """{post id: 0..1} for the posts that have the words of the search, the title more than the rest.
    A search of several words: the whole phrase counts most; otherwise enough of its words must be there (a third of
    them, at least one), so "לחיצת קיסטון באמצעות crimp rj45" finds the guide that says "Crimp" and "RJ45"."""
    qn = norm(q)
    if not qn:
        return {}
    words = [w.strip(".") for w in re.split(r"[\s,;:!?()]+", qn) if len(w.strip(".")) >= 2]
    phrase = _pattern(qn)
    wp = [_pattern(w) for w in words]
    need = 1 if len(words) < 3 else max(1, -(-len(words) // 3))
    out = {}
    for p in posts:
        pid = p.get("id")
        if not pid:
            continue
        title = norm(p.get("title", ""))
        body = post_text(p)
        if phrase.search(title):
            out[pid] = 1.0
            continue
        if phrase.search(body):
            out[pid] = 0.8
            continue
        if len(words) < 2:
            continue
        hit = [rx for rx in wp if rx.search(body)]
        if len(hit) >= need:
            t = sum(1 for rx in wp if rx.search(title))
            out[pid] = round(min(0.75, 0.35 + 0.4 * len(hit) / len(words) + 0.1 * t / len(words)), 3)
    return out
