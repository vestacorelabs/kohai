"""Posts for chosen units, other system admins out of reach, jobs, onboarding by job
and by unit, practice sets in categories, and the limit of open pages."""
from test_api import H, add_user, admin, env, first_login, post  # noqa: F401


def units3(a):
    """u1 (the organization) with u2 (IT) and u3 (Systems) under it, and u4 (Networks) under u3."""
    st, j = a.change(lambda D: D["units"].extend([
        {"id": "u2", "name": {"he": "IT", "en": "IT"}, "parent": "u1"},
        {"id": "u3", "name": {"he": "סיסטם", "en": "Systems"}, "parent": "u1"},
        {"id": "u4", "name": {"he": "רשתות", "en": "Networks"}, "parent": "u3"}]))
    assert st == 200, j


def ids(u):
    return {p["id"] for p in u.refresh()["extra"]}


def test_a_post_for_chosen_units_reaches_only_them(env):
    a = admin(env)
    units3(a)
    add_user(a, "p2", "it1", ["u2"])
    add_user(a, "p3", "sys1", ["u3"], role="editor", scope="u3")
    add_user(a, "p4", "net1", ["u4"])
    w = first_login(env, "sys1")
    st, j = w.change(lambda D: post(D, "n1", "Sys1", unit="u3", vis="units", units=["u3", "u4"]))
    assert st == 200, j
    it, net = first_login(env, "it1"), first_login(env, "net1")
    assert "n1" in ids(net) and "n1" not in ids(it)  # Networks sits under Systems; IT is not on the list
    # two units side by side, neither the writer's own
    st, j = w.change(lambda D: post(D, "n2", "Sys1", unit="u3", vis="units", units=["u2", "u4"]))
    assert st == 200 and "n2" in ids(it) and "n2" in ids(net)
    # an empty list, a unit that does not exist, or an unknown kind of audience is refused
    for bad in ({"units": []}, {"units": ["u9"]}, {"units": ["u2", "u2"]}):
        st, j = w.change(lambda D: post(D, "n3", "Sys1", unit="u3", vis="units", **bad))
        assert st == 403, bad
    st, j = w.change(lambda D: post(D, "n4", "Sys1", unit="u3", vis="friends"))
    assert st == 403
    # a member writes for the unit or for everyone, not for chosen units
    st, j = it.change(lambda D: post(D, "n5", "It1", unit="u2", vis="units", units=["u2"]))
    assert st == 403 and "extra:unitsPerm" in j.get("errors", [])


def test_only_the_primary_admin_touches_other_system_admins(env):
    a = admin(env)  # p1, the first system admin: the primary admin
    add_user(a, "p2", "boss2", ["u1"], role="sys_admin", scope="org")
    add_user(a, "p3", "boss3", ["u1"], role="sys_admin", scope="org")
    b2 = first_login(env, "boss2")
    # a system admin who is not the primary one cannot touch another admin, or the primary one
    for target in ("p3", "p1"):
        st, j = b2.change(lambda D: next(x for x in D["users"] if x["id"] == target).update(blocked=True))
        assert st == 403, (target, j)
    st, j = b2.change(lambda D: D.update(assign=[x for x in D["assign"] if not (x["user"] == "p3" and x["role"] == "sys_admin")]))
    assert st == 403
    st, j = b2.change(lambda D: D["org"].update(owner="p2"))
    assert st == 403  # nor make himself the primary admin
    # the primary admin manages them: blocks, takes the role away
    a.refresh()
    st, j = a.change(lambda D: next(x for x in D["users"] if x["id"] == "p3").update(blocked=True))
    assert st == 200, j
    st, j = a.change(lambda D: D.update(assign=[x for x in D["assign"] if not (x["user"] == "p3" and x["role"] == "sys_admin")]))
    assert st == 200, j
    # and hands the primary role over; then he is an admin like the others
    st, j = a.change(lambda D: D["org"].update(owner="p2"))
    assert st == 200, j
    st, j = a.change(lambda D: next(x for x in D["users"] if x["id"] == "p2").update(display="Changed"))
    assert st == 403
    b2.refresh()
    st, j = b2.change(lambda D: next(x for x in D["users"] if x["id"] == "p1").update(display="Old Boss"))
    assert st == 200, j


def test_only_the_primary_admin_makes_new_admins(env):
    a = admin(env)  # p1, the primary admin
    add_user(a, "p2", "boss2", ["u1"], role="sys_admin", scope="org")
    add_user(a, "p3", "dana", ["u1"])
    b2 = first_login(env, "boss2")
    # another system admin cannot make one: not with the role, and not with a role of his own that gives "admin"
    st, j = b2.change(lambda D: D["assign"].append({"user": "p3", "role": "sys_admin", "scope": "org"}))
    assert st == 403 and "assign:add:sysadmin" in j.get("errors", []), j
    st, j = b2.change(lambda D: D["roles"].append({"id": "r_big", "name": {"en": "Big", "he": "Big"}, "perms": ["read", "admin"]}))
    assert st == 403, j
    # a role with no admin permission is his to make and give
    st, j = b2.change(lambda D: D["roles"].append({"id": "r_ed", "name": {"en": "Ed", "he": "Ed"}, "perms": ["read", "post", "curate"]}))
    assert st == 200, j
    # the primary admin can
    a.refresh()
    st, j = a.change(lambda D: D["assign"].append({"user": "p3", "role": "sys_admin", "scope": "org"}))
    assert st == 200, j


def test_job_comes_from_the_list_and_only_a_manager_sets_it(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    st, j = a.change(lambda D: next(x for x in D["users"] if x["id"] == "p2").update(job="service-desk-dispatcher"))
    assert st == 200, j
    st, j = a.change(lambda D: next(x for x in D["users"] if x["id"] == "p2").update(job="astronaut"))
    assert st == 403
    # an organization adds its own job title
    a.change(lambda D: D["org"].update(jobs=[{"id": "x-night-guard", "he": "שומר לילה", "en": "Night guard"}]))
    st, j = a.change(lambda D: next(x for x in D["users"] if x["id"] == "p2").update(job="x-night-guard"))
    assert st == 200, j
    d = first_login(env, "dana")
    st, j = d.change(lambda D: next(x for x in D["users"] if x["id"] == "p2").update(job="ceo"))
    assert st == 403


def item(i, he):
    return {"id": i, "stage": "day", "kind": "note", "he": he}


def test_onboarding_path_by_job_then_unit_then_organization(env):
    import app.practice as practice
    a = admin(env)
    units3(a)
    add_user(a, "p2", "disp", ["u2"])
    add_user(a, "p3", "tech", ["u4"])
    add_user(a, "p4", "other", ["u2"])
    st, j = a.change(lambda D: (D.update(path=[item("o1", "ארגון")]),
                                D.update(paths={"job:service-desk-dispatcher": [item("j1", "מוקדן")], "unit:u3": [item("s1", "סיסטם")]}),
                                next(x for x in D["users"] if x["id"] == "p2").update(job="service-desk-dispatcher")))
    assert st == 200, j
    m = env["app"].db.load_master()
    assert [x["id"] for x in practice.effective_path(m, "p2")[0]] == ["j1"]  # the job wins
    assert [x["id"] for x in practice.effective_path(m, "p3")[0]] == ["s1"]  # Networks is under Systems
    assert [x["id"] for x in practice.effective_path(m, "p4")[0]] == ["o1"]  # nothing for IT: the organization path
    # a path for a job that is not on the list, or a unit that does not exist, is refused
    st, j = a.change(lambda D: D["paths"].update({"job:astronaut": [item("x1", "x")]}))
    assert st == 403
    # the person closes only items of their own path
    a.change(lambda D: D["onboard"].update(p2={}, p4={}))
    d = first_login(env, "disp")
    st, j = d.change(lambda D: D["onboard"]["p2"].update(j1="done"))
    assert st == 200, j
    st, j = d.change(lambda D: D["onboard"]["p2"].update(o1="done"))
    assert st == 403


def test_a_unit_editor_builds_the_unit_path_and_nothing_else(env):
    a = admin(env)
    units3(a)
    add_user(a, "p2", "ed", ["u3"], role="editor", scope="u3")
    e = first_login(env, "ed")
    st, j = e.change(lambda D: D.setdefault("paths", {}).update({"unit:u4": [item("a1", "רשתות")]}))
    assert st == 200, j  # Networks is under Systems
    st, j = e.change(lambda D: D["paths"].update({"unit:u2": [item("a2", "IT")]}))
    assert st == 403
    st, j = e.change(lambda D: D.update(path=[item("a3", "ארגון")]))
    assert st == 403


def quiz_drill(cat="print"):
    return {"cat": cat, "kind": "quiz", "title": "מדפסות: בסיס", "items": [
        {"t": "info", "q": "לפני שמתחילים", "body": "קוראים את המדריך."},
        {"t": "one", "q": "איזה פורט?", "opts": ["9100", "80", "22"], "key": 0},
        {"t": "many", "q": "מה בודקים?", "opts": ["כבל", "נייר", "צבע הקיר"], "key": [0, 1]},
        {"t": "tf", "q": "מכבים לפני שפותחים", "key": True},
        {"t": "order", "q": "סדר", "opts": ["לכבות", "לפתוח", "להחליף"]},
        {"t": "text", "q": "איך קוראים לדף הניסיון?", "key": ["דף ניסיון", "test page"]},
        {"t": "do", "q": "להדפיס דף ניסיון"}]}


def test_practice_sets_are_built_by_editors_and_checked_on_the_server(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    assert d.c.post("/api/drill", json={"drill": quiz_drill()}, headers=H).status_code == 400  # a member does not build
    r = a.c.post("/api/drill", json={"drill": quiz_drill()}, headers=H)
    assert r.status_code == 200, r.text
    did = r.json()["id"]
    dr = next(x for x in d.refresh()["drills"] if x["id"] == did)
    assert "key" not in str(dr) or all("key" not in it for it in dr["items"])  # the answers stay on the server
    order = next(it for it in dr["items"] if it["t"] == "order")
    assert order["opts"] != ["לכבות", "לפתוח", "להחליף"]  # the steps arrive shuffled
    ids_ = {it["t"]: it["id"] for it in dr["items"]}
    right_order = [order["opts"].index(x) for x in ["לכבות", "לפתוח", "להחליף"]]
    good = {ids_["one"]: 0, ids_["many"]: [1, 0], ids_["tf"]: True, ids_["order"]: right_order,
            ids_["text"]: "  Test Page ", ids_["do"]: True}
    bad = dict(good, **{ids_["one"]: 1, ids_["order"]: [0, 1, 2] if right_order != [0, 1, 2] else [2, 1, 0]})
    j = d.c.post(f"/api/drill/{did}/check", json={"answers": bad}, headers=H).json()
    assert j["right"] == 4 and j["n"] == 6 and not j["pass"]
    j = d.c.post(f"/api/drill/{did}/check", json={"answers": good}, headers=H).json()
    assert j["pass"] and j["right"] == 6, j
    res = j["D"]["drillres"]["p2"][did]
    assert res["tries"] == 2 and res["best"] == "6/6" and res["pass"] == 1
    # the editor gets the answers back, in the order written
    e = a.c.get(f"/api/drill/{did}/edit").json()["drill"]
    assert next(it for it in e["items"] if it["t"] == "order")["opts"] == ["לכבות", "לפתוח", "להחליף"]
    assert d.c.get(f"/api/drill/{did}/edit").status_code == 403
    # a page cannot write results itself
    d.refresh()
    st, _ = d.change(lambda D: D["drillres"]["p2"][did].update(best="9/9"))
    assert a.c.get("/api/state").json()["D"]["drillres"]["p2"][did]["best"] == "6/6"
    # bad shapes
    for bad_d in (dict(quiz_drill(), cat="nope"), dict(quiz_drill(), items=[{"t": "info", "q": "רק מידע"}]),
                  dict(quiz_drill(), items=[{"t": "one", "q": "x", "opts": ["a", "b"], "key": 5}]),
                  dict(quiz_drill(), title="<img src=x onerror=alert(1)>")):
        assert a.c.post("/api/drill", json={"drill": bad_d}, headers=H).status_code == 400


def test_passing_a_practice_set_closes_it_on_the_onboarding_path(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    did = a.c.post("/api/drill", json={"drill": quiz_drill()}, headers=H).json()["id"]
    a.refresh()
    st, j = a.change(lambda D: (D.update(path=[{"id": "d1", "stage": "day", "kind": "drill", "drill": did, "he": "מבחן"}]),
                                D["onboard"].update(p2={})))
    assert st == 200, j
    d = first_login(env, "dana")
    st, _ = d.change(lambda D: D["onboard"]["p2"].update(d1="done"))
    assert st == 403  # not by sending "done"
    dr = next(x for x in d.refresh()["drills"] if x["id"] == did)
    ids_ = {it["t"]: it["id"] for it in dr["items"]}
    order = next(it for it in dr["items"] if it["t"] == "order")
    good = {ids_["one"]: 0, ids_["many"]: [0, 1], ids_["tf"]: True, ids_["text"]: "דף ניסיון", ids_["do"]: True,
            ids_["order"]: [order["opts"].index(x) for x in ["לכבות", "לפתוח", "להחליף"]]}
    j = d.c.post(f"/api/drill/{did}/check", json={"answers": good}, headers=H).json()
    assert j["closed"] == ["d1"] and j["D"]["onboard"]["p2"]["d1"] == "done"
    # deleting the set takes it off the path too
    assert a.c.post(f"/api/drill/{did}/delete", headers=H).status_code == 200
    D = a.refresh()
    assert not D["drills"] and not D["path"]


def test_a_third_open_page_is_refused(env):
    import app.practice as practice
    practice.forget_tabs()
    a = admin(env)
    t = lambda i, **kw: a.c.post("/api/tab", json=dict(id=i, **kw), headers=H)
    assert t("A", open=1).status_code == 200 and t("B", open=1).status_code == 200
    assert t("C").status_code == 409  # a sign of life from a page not on the list pushes no one out
    r = t("C", open=1)
    assert r.status_code == 200 and r.json()["max"] == 2  # the newest page wins
    assert t("A").status_code == 409  # the page seen least recently is the one that gives way
    assert t("B").status_code == 200 and t("C").status_code == 200
    assert t("B", close=1).status_code == 200 and t("A", open=1).status_code == 200  # closing one frees a place
    a.change(lambda D: D["org"].update(maxTabs=0))  # an old setting in the data does not turn the limit off
    assert t("D").status_code == 409
    practice.forget_tabs()


PNG_1PX = ("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==")


def interactive_drill():
    return {"cat": "print", "kind": "quiz", "title": "פעילויות", "items": [
        {"t": "match", "q": "כבל לפורט", "pairs": [["RJ45", "רשת"], ["USB-B", "מדפסת"], ["HDMI", "מסך"]]},
        {"t": "hot", "q": "איפה הפורט?", "img": PNG_1PX, "ar": 0.5, "key": [{"x": 0.8, "y": 0.5, "r": 0.1}]},
        {"t": "scene", "q": "המדפסת לא מדפיסה", "steps": [
            {"text": "המשתמש מתקשר. מה קודם?", "choices": [
                {"c": "לבדוק נייר וכבל", "fb": "נכון, מתחילים מהפשוט", "go": 1},
                {"c": "להתקין דרייבר מחדש", "fb": "מוקדם מדי", "go": "bad"}]},
            {"text": "יש נייר. מה עכשיו?", "choices": [
                {"c": "דף ניסיון", "fb": "יצא דף, הבעיה במחשב", "go": "end"},
                {"c": "להחליף מדפסת", "fb": "יקר ולא צריך", "go": "bad"}]}]},
        {"t": "card", "q": "פורט ההדפסה הישירה", "back": "9100"}]}


def test_interactive_items_are_checked_on_the_server(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    r = a.c.post("/api/drill", json={"drill": interactive_drill()}, headers=H)
    assert r.status_code == 200, r.text
    did = r.json()["id"]
    dr = next(x for x in d.refresh()["drills"] if x["id"] == did)
    it = {x["t"]: x for x in dr["items"]}
    assert it["match"]["right"] != ["רשת", "מדפסת", "מסך"] and "key" not in it["match"]  # shuffled, no answers
    assert it["hot"]["img"].startswith("/api/media/") and "key" not in it["hot"]
    assert d.c.get(it["hot"]["img"]).status_code == 200  # everyone in the organization sees the picture
    good_match = [it["match"]["right"].index(x) for x in ["רשת", "מדפסת", "מסך"]]
    good = {it["match"]["id"]: good_match, it["hot"]["id"]: {"x": 0.82, "y": 0.52},
            it["scene"]["id"]: [0, 0], it["card"]["id"]: True}
    j = d.c.post(f"/api/drill/{did}/check", json={"answers": good}, headers=H).json()
    assert j["pass"] and j["right"] == 4, j
    bad = {it["match"]["id"]: list(reversed(good_match)), it["hot"]["id"]: {"x": 0.1, "y": 0.1},
           it["scene"]["id"]: [1, 0, 0], it["card"]["id"]: False}  # a wrong turn in the scene, then the right way
    j = d.c.post(f"/api/drill/{did}/check", json={"answers": bad}, headers=H).json()
    assert j["right"] == 0, j
    # the editor gets the spots back
    e = a.c.get(f"/api/drill/{did}/edit").json()["drill"]
    assert next(x for x in e["items"] if x["t"] == "hot")["key"][0]["x"] == 0.8
    # a scene with no good end, or a picture from outside, is refused
    no_end = interactive_drill()
    no_end["items"][2]["steps"][1]["choices"][0]["go"] = 0
    assert a.c.post("/api/drill", json={"drill": no_end}, headers=H).status_code == 400
    outside = interactive_drill()
    outside["items"][1]["img"] = "https://example.com/a.png"
    assert a.c.post("/api/drill", json={"drill": outside}, headers=H).status_code == 400


def test_who_knows_best_learns_from_fixes_and_accepted_answers(env):
    import datetime
    import app.knows as knows
    t = datetime.date.today()
    today = f"{t.day}.{t.month}.{t.year}"  # what a person did counts less as it gets old, so not a fixed date
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")

    def pst(D, pid, by, **kw):
        D["extra"].append(dict({"id": pid, "type": "guide", "lang": "he", "title": "T " + pid, "tags": ["מדפסות"],
                                "unit": "u1", "by": by, "d": today, "vis": "org", "steps": []}, **kw))
    st, j = a.change(lambda D: (pst(D, "k1", "Dana Levi"), pst(D, "k2", "Dana Levi"),
                                pst(D, "k3", "Someone", type="issue", fixed=True, fix="x", fixedBy="Dana Levi")))
    assert st == 200, j
    knows._cache["out"] = None
    r = d.c.get("/api/knows").json()
    top = r["topics"]["מדפסות"][0]
    assert top["why"].get("guides", 0) > 1.9, top  # the server writes the author's real name, whatever the page sent
    assert set(r["w"]) == set(knows.KINDS) and all(v >= 0 for v in r["w"].values())
    ev, _ = knows.evidence({"extra": [{"id": "z", "type": "issue", "tags": ["x"], "by": "A", "d": today,
                                       "fixed": True, "fixedBy": "B"}], "comments": {"z": [["C", "hi"]]}})
    assert ev["x"]["B"][1] > 0.9 and ev["x"]["C"][4] == 1  # the fixer gets the fix, a commenter a comment
    w, n = knows.learn(ev, [("x", "B", {"C"})])
    assert n == 2 and w[1] >= w[4]


def test_each_organization_sets_its_own_onboarding_stages_and_signoffs(env):
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    add_user(a, "p3", "ron", ["u1"])
    stages = [{"id": "d1", "he": "יום ראשון", "day": 0, "goalHe": "יודע למי לפנות"},
              {"id": "d2", "he": "יום שני", "day": 1}, {"id": "mid", "en": "Mid month", "day": 15}]
    st, j = a.change(lambda D: D["org"].update(stages=stages))
    assert st == 200, j
    for bad in ([], [{"id": "X!", "he": "a"}], [{"id": "a", "he": ""}], [{"id": "a", "he": "x"}, {"id": "a", "he": "y"}]):
        st, j = a.change(lambda D: D["org"].update(stages=bad))
        assert st == 403, bad
    ok = [{"id": "s1", "stage": "d1", "kind": "task", "he": "יציאה עם ותיק", "ride": 1, "with": "רון"},
          {"id": "s2", "stage": "mid", "kind": "task", "he": "התקנת מדפסת", "sign": 1}]
    st, j = a.change(lambda D: D.update(path=ok))
    assert st == 200, j
    st, j = a.change(lambda D: D.update(path=[dict(ok[0], stage="week")]))
    assert st == 403  # a stage the organization does not have
    st, j = a.change(lambda D: (D["mentor"].update(p2="p3"), D["onboard"].update(p2={})))
    assert st == 200, j
    d = first_login(env, "dana")
    st, j = d.change(lambda D: D["onboard"]["p2"].update(s2="done"))
    assert st == 403  # clearing yourself for a kind of work is the mentor's
    st, j = d.change(lambda D: D["onboard"]["p2"].update(s1="wait"))
    assert st == 200, j  # a ride-along is sent like a task
    r = first_login(env, "ron")
    for lvl in ("saw", "assist", "done"):
        st, j = r.change(lambda D: D["onboard"]["p2"].update(s2=lvl))
        assert st == 200, (lvl, j)


def test_written_answers_are_checked_by_meaning_and_learned_from(env):
    import app.practice as practice
    acc = ["דף ניסיון", "test page"]
    for good in ("דף ניסיון", "ניסיון דף", "הדף ניסיון", "דף נסיון", "Test Page!", "להדפיס דף ניסיון", "test pgae"):
        assert practice.text_ok(good, acc), good
    for bad in ("דף", "מדפסת", "page", "", "דף הגדרות של המדפסת והרשת שלה"):
        assert not practice.text_ok(bad, acc), bad
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    did = a.c.post("/api/drill", json={"drill": quiz_drill()}, headers=H).json()["id"]
    dr = next(x for x in d.refresh()["drills"] if x["id"] == did)
    tid = next(it["id"] for it in dr["items"] if it["t"] == "text")
    for _ in range(2):
        d.c.post(f"/api/drill/{did}/check", json={"answers": {tid: "עמוד בדיקה"}}, headers=H)
    e = a.c.get(f"/api/drill/{did}/edit").json()["drill"]
    it = next(x for x in e["items"] if x["t"] == "text")
    assert it["wrong"] == [["עמוד בדיקה", 2]]  # the builder sees what was marked wrong
    assert "wrong" not in str(next(x for x in d.refresh()["drills"] if x["id"] == did))  # members do not


def test_saving_a_practice_set_again_logs_what_changed(env):
    """A second save of a practice set says in the log what changed in it: questions changed and answers changed. The keys are kept by item id, so the change is counted per question."""
    import json, os, sqlite3
    a = admin(env)
    r = a.c.post("/api/drill", json={"drill": quiz_drill()}, headers=H)
    assert r.status_code == 200, r.text
    did = r.json()["id"]
    full = a.c.get(f"/api/drill/{did}/edit", headers=H)
    d = full.json()["drill"] if full.status_code == 200 else None
    assert d, full.text
    one = next(it for it in d["items"] if it["t"] == "one")
    one["key"] = 1  # a changed answer
    d["title"] = "מדפסות: מתקדם"
    r = a.c.post("/api/drill", json={"drill": d}, headers=H)
    assert r.status_code == 200, r.text
    con = sqlite3.connect(os.path.join(env["dir"], "kohai.db"))
    rows = [json.loads(v) for (v,) in con.execute("SELECT vars FROM audit_log WHERE key='ev.drill' ORDER BY id")]
    assert rows[0].get("new") == 1
    assert rows[-1].get("nk") == 1 and rows[-1].get("was") == "מדפסות: בסיס"
