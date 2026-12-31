"""Learning that stays. Daily review, confidence, confident mistakes, the fourth skill step,
and the mentor's checklist before day one. Only the server writes "learn"."""
from test_api import H, env, first_login  # noqa: F401  (env is a fixture)
from test_security import denied, onboarding
from app import learn, quiz


def _pass_a2(y):
    order = [quiz.user_order("p3", "a2", i) for i in range(len(quiz.bank()["a2"]))]  # yossi's own order
    r = y.c.post("/api/onboard/quiz", json={"item": "a2", "picks": [o.index(0) for o in order]}, headers=H).json()
    assert r["ok"] is True
    return order, r


def test_schedule():
    r = learn.schedule({}, True, "certain", 0)
    assert r["box"] == 2 and r["due"] == 7 * learn.DAY
    r = learn.schedule(r, True, "guess", 0)
    assert r["box"] == 2 and r["due"] == learn.DAY      # a right guess comes back tomorrow
    r = learn.schedule(r, False, "sure", 0)
    assert r["box"] == 0 and r["due"] == learn.DAY and r["miss"] == 1


def test_review_and_confident_mistake(env):
    onboarding(env)
    y = first_login(env, "yossi")
    order, r = _pass_a2(y)
    q = r["D"]["learn"]["p3"]["q"]
    assert set(q) == {f"a2:{i}" for i in range(len(order))}          # the questions joined the reviews
    # the page cannot write "learn" itself
    y.refresh()
    st, j = y.change(lambda D: D["learn"]["p3"]["q"]["a2:0"].update(box=4))
    assert y.refresh()["learn"]["p3"]["q"]["a2:0"]["box"] == 0
    right = order[0].index(0)
    a = y.c.post("/api/learn/answer", json={"item": "a2", "i": 0, "pick": right, "conf": "sure"}, headers=H).json()
    assert a["ok"] is True and a["right"] == right and a["box"] == 1
    wrong = order[1].index(1)
    a = y.c.post("/api/learn/answer", json={"item": "a2", "i": 1, "pick": wrong, "conf": "certain"}, headers=H).json()
    assert a["ok"] is False and a["D"]["learn"]["p3"]["flags"][0]["q"] == "a2:1"
    # the flag keeps the text that was picked, since the mentor sees the options in another order
    q1 = quiz.bank()["a2"][1]
    assert a["D"]["learn"]["p3"]["flags"][0]["txt"]["en"] == q1["o"]["en"][order[1][wrong]]
    # the mentor (dana, p2) gets one bell, sees the flag and clears it
    d = first_login(env, "dana")
    assert any(n["k"] == "sureWrong" for n in d.refresh()["notes"])
    assert d.D["learn"]["p3"]["flags"]
    s = d.c.post("/api/learn/seen", json={"uid": "p3", "q": "a2:1"}, headers=H).json()
    assert s["D"]["learn"]["p3"]["flags"] == []
    # yossi cannot clear his own flags or mark his own checklist
    assert y.c.post("/api/learn/seen", json={"uid": "p3", "q": "a2:1"}, headers=H).status_code == 403
    assert y.c.post("/api/learn/prep", json={"uid": "p3", "k": "access", "on": 1}, headers=H).status_code == 403


def test_answer_needs_an_item_on_the_path(env):
    onboarding(env)
    y = first_login(env, "yossi")
    r = y.c.post("/api/learn/answer", json={"item": "nope", "i": 0, "pick": 0}, headers=H)
    assert r.status_code == 400


def test_mentor_marks(env):
    onboarding(env)
    d = first_login(env, "dana")
    assert d.c.post("/api/learn/prep", json={"uid": "p3", "k": "access", "on": 1}, headers=H).json()["D"]["learn"]["p3"]["prep"]["access"]
    assert d.c.post("/api/learn/prep", json={"uid": "p3", "k": "bad"}, headers=H).status_code == 400
    # "teaches others" only after "does it alone"
    assert d.c.post("/api/learn/teach", json={"uid": "p3", "item": "a5", "on": 1}, headers=H).status_code == 400
