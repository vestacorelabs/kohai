"""Fixes from the code review before the first public release."""
import copy
import threading
import time

from test_api import add_user, admin, first_login, post
from test_api import env  # noqa: F401


def test_two_saves_at_the_same_moment_keep_both_posts(env, monkeypatch):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    a.refresh(); d.refresh()
    store = env["app"].store
    real = store.validate.check

    def slow(*args, **kw):  # widen the window between reading the data and writing it
        time.sleep(0.3)
        return real(*args, **kw)
    monkeypatch.setattr(store.validate, "check", slow)
    out = {}
    da, dd = copy.deepcopy(a.D), copy.deepcopy(d.D)
    post(da, "a1", "System Admin")
    post(dd, "d1", "Dana")
    t1 = threading.Thread(target=lambda: out.update(a=a.save(da)[0]))
    t2 = threading.Thread(target=lambda: out.update(d=d.save(dd)[0]))
    t1.start(); t2.start(); t1.join(); t2.join()
    assert out == {"a": 200, "d": 200}
    ids = {p["id"] for p in a.refresh()["extra"]}
    assert {"a1", "d1"} <= ids


def test_the_page_data_never_holds_a_raw_less_than_sign(env):
    # the save already refuses tags; the data written into the page's script escapes "<" as well, so "<!--" and
    # "<script" can never reach the HTML parser from there
    import json
    out = env["app"].main._json_for_script({"x": "<!--<script>a</script>"})
    assert "<" not in out
    assert json.loads(out) == {"x": "<!--<script>a</script>"}


def test_a_privacy_list_holding_a_list_is_dropped_not_a_crash():
    from app import privpage
    out = privpage.clean({"data": [["x"], "name"], "purposes": [{"a": 1}], "share": "no"})
    assert all(isinstance(x, str) for x in out["data"] + out["purposes"]) and out["share"] == []
