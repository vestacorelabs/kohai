"""Onboarding quizzes, checked on the server.

In the demo the questions lived in the page with the right answer always first,
so anyone could pass by sending "done". Here the page receives the options in
an order of its own for each person, and only the server knows which one is
right. Passing a quiz is the only way to close a quiz item (spec: no "I'm done"
without proof).
"""
import hashlib
import hmac
import json
import os
import random
import threading

from . import config, db

_lock = threading.Lock()
_bank = None


def _builtin() -> dict:
    """The sample questions of the demo path (web/quiz.json, made by the build)."""
    global _bank
    if _bank is None:
        p = config.WEB_DIR / "quiz.json"
        _bank = json.loads(p.read_text(encoding="utf-8")) if p.exists() else {}
    return _bank


def custom() -> dict:
    """Questions written by editors in the path editor (meta quiz_custom). An empty list hides a sample quiz."""
    raw = db.get_meta("quiz_custom")
    return json.loads(raw) if raw else {}


def bank() -> dict:
    """item -> questions, right answer first. What editors wrote wins over the samples."""
    out = dict(_builtin())
    for k, v in custom().items():
        if v:
            out[k] = v
        else:
            out.pop(k, None)
    return out


MAX_Q, MAX_OPT, MAX_LEN = 8, 5, 300


def clean(qs):
    """The questions an editor sent, in the stored shape, or None when the shape is wrong.
    Each question: he/en text, 2 to 5 options per language, the right one first. A language left
    empty takes the other one, so a question written only in Hebrew still works for everyone."""
    from .validate import CODE
    if not isinstance(qs, list) or len(qs) > MAX_Q:
        return None
    out = []
    for q in qs:
        if not isinstance(q, dict):
            return None
        he, en = str(q.get("he") or "").strip(), str(q.get("en") or "").strip()
        o = q.get("o") if isinstance(q.get("o"), dict) else {}
        ohe = [str(x).strip() for x in (o.get("he") or []) if str(x).strip()]
        oen = [str(x).strip() for x in (o.get("en") or []) if str(x).strip()]
        he, en = he or en, en or he
        ohe, oen = ohe or oen, oen or ohe
        if not he or len(ohe) < 2 or len(ohe) > MAX_OPT or len(ohe) != len(oen):
            return None
        for x in [he, en] + ohe + oen:
            if len(x) > MAX_LEN or CODE.search(x):
                return None
        out.append({"he": he, "en": en, "o": {"he": ohe, "en": oen}})
    return out


def set_custom(c, item_id: str, qs):
    """Store the questions of one item, inside the caller's transaction."""
    cur = custom()
    cur[item_id] = qs
    db.set_meta(c, "quiz_custom", json.dumps(cur, ensure_ascii=False))


def has(item_id: str) -> bool:
    return item_id in bank()


def _orders_now():
    raw = db.get_meta("quiz_order")
    orders = json.loads(raw) if raw else {}
    changed = False
    for item, qs in bank().items():
        have = orders.get(item)
        if not have or len(have) != len(qs) or any(len(o) != len(q["o"]["en"]) for o, q in zip(have, qs)):
            rnd = random.SystemRandom()
            orders[item] = []
            for q in qs:
                order = list(range(len(q["o"]["en"])))
                rnd.shuffle(order)
                orders[item].append(order)
            changed = True
    return orders, changed


def _orders() -> dict:
    """item -> one shuffled order of the options per question, chosen once and kept."""
    with _lock:
        orders, changed = _orders_now()
        if not changed:
            return orders
    # a write: the write lock first and then this one, the order every save takes them in (a save holds the write lock
    # and may ask for the orders), so the two can never wait for each other
    with db._wlock, _lock:
        orders, changed = _orders_now()
        if changed:
            with db.tx() as c:
                db.set_meta(c, "quiz_order", json.dumps(orders))
        return orders


def _salt() -> bytes:
    """A secret kept in the database, so the order of each person cannot be worked out from outside."""
    raw = db.get_meta("quiz_salt")
    if not raw:
        with db._wlock, _lock:  # the same order as in _orders
            raw = db.get_meta("quiz_salt")
            if not raw:
                raw = os.urandom(16).hex()
                with db.tx() as c:
                    db.set_meta(c, "quiz_salt", raw)
    return bytes.fromhex(raw)


def user_order(uid, item: str, i: int):
    """The order one person sees the options of question i in. It starts from the order kept for the
    installation and is shuffled again per person, so "the third answer" does not pass from one
    employee to another. The same person always sees the same order."""
    base = (_orders().get(item) or [])[i]
    if not uid:
        return list(base)
    seed = hmac.new(_salt(), f"{uid}|{item}|{i}".encode(), hashlib.sha256).digest()
    perm = list(range(len(base)))
    random.Random(int.from_bytes(seed[:8], "big")).shuffle(perm)
    return [base[k] for k in perm]


_client = {"raw": None, "out": {}}


def for_client(uid=None) -> dict:
    """The questions as this person's page shows them: options in their own order, nothing that tells which is
    right. Kept per person until the questions change."""
    raw = (db.get_meta("quiz_order") or "") + "|" + (db.get_meta("quiz_custom") or "")
    if raw != "|" and _client["raw"] == raw and uid in _client["out"]:
        return _client["out"][uid]
    _orders()
    out = {}
    for item, qs in bank().items():
        out[item] = []
        for i, q in enumerate(qs):
            order = user_order(uid, item, i)
            out[item].append({"he": q["he"], "en": q["en"],
                              "o": {lang: [q["o"][lang][k] for k in order] for lang in ("he", "en")}})
    raw = (db.get_meta("quiz_order") or "") + "|" + (db.get_meta("quiz_custom") or "")
    if _client["raw"] != raw:
        _client["raw"], _client["out"] = raw, {}
    if len(_client["out"]) < 5000:
        _client["out"][uid] = out
    return out


def check(item_id: str, picks, uid=None) -> list:
    """Indexes of the questions answered wrong (empty when all are right). Picks are positions as this person saw them."""
    qs = bank().get(item_id) or []
    if not isinstance(picks, list) or len(picks) != len(qs):
        return list(range(len(qs)))
    wrong = []
    for i, pick in enumerate(picks):
        o = user_order(uid, item_id, i) if i < len(_orders().get(item_id) or []) else []
        if not isinstance(pick, int) or isinstance(pick, bool) or not 0 <= pick < len(o) or o[pick] != 0:
            wrong.append(i)
    return wrong
