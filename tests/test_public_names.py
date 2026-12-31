"""Names on a public network are enforced by the server (app/pubnames.py): a member receives the name
each person chose to show, a post without a name carries nothing of its writer, and a save that comes back with
the keys keeps the stored names."""
import copy
import json
import re

from test_api import H, User, admin  # noqa: F401
from test_pubnet import _pubpost, _register, pubenv  # noqa: F401

PW = "Plenty-Long-Pass-5521"


def _mail_code(env, email):
    """The code from the queued email, read through the server's own connection: a second SQLite library opening the
    same file in one process (Python's, next to apsw's) does not always see the last commit."""
    body = env["app"].db.q("SELECT body FROM mail_outbox WHERE to_addr=? ORDER BY id DESC", (email,))[0][0]
    return re.findall(r"\b\d{6}\b", body)[-1]


class Member:
    def __init__(self, env, who, email, **priv):
        name = who
        self.c, r = _register(env, name, email, pw=PW)
        assert r.status_code == 200, r.text  # signed in after the code, the email confirmed
        self.name = name
        self.refresh()
        self.id = next(x for x in self.D["users"] if x["display"] == name)["id"]
        if priv:
            st, j = self.change(lambda D: next(x for x in D["users"] if x["id"] == self.id).update(priv=priv))
            assert st == 200, j

    def refresh(self):
        j = self.c.get("/api/state").json()
        self.v, self.D = j["v"], j["D"]
        return self.D

    def save(self, D, partial=None):
        body = {"base": self.v, "D": D if partial is None else {k: D[k] for k in partial}}
        if partial is not None:
            body["partial"] = True
        r = self.c.post("/api/state", json=body, headers=H)
        j = r.json()
        self.refresh()
        return r.status_code, j

    def change(self, fn, partial=None):
        D = copy.deepcopy(self.D)
        fn(D)
        return self.save(D, partial)

    def post(self, pid, **kw):
        st, j = self.change(lambda D: D["extra"].insert(0, _pubpost(pid, self.name, **kw)))
        assert st == 200, j

    def text(self):
        return json.dumps(self.refresh(), ensure_ascii=False)


def _master(env):
    return env["app"].db.load_master()


def _people(env):
    dana = Member(env, "Dana Levi", "dana@mail.example")            # the default: first name and initial
    dana2 = Member(env, "Dana Lavi", "dana2@mail.example")          # the same short name as Dana Levi
    omer = Member(env, "Omer Haddad", "omer@mail.example", name="full")
    noa = Member(env, "Noa Barak", "noa@mail.example", name="hidden", company=0, field=0)
    return dana, dana2, omer, noa


def test_member_gets_shown_names_only(pubenv):
    dana, dana2, omer, noa = _people(pubenv)
    dana.post("q1")
    dana2.post("q2")
    noa.post("q3")
    omer.post("q4")
    txt = omer.text()
    for hidden in ("Dana Levi", "Dana Lavi", "Noa Barak", "dana@", "noa@"):
        assert hidden not in txt, hidden
    us = {x["id"]: x for x in omer.D["users"]}
    assert us[dana.id]["display"] == "@" + dana.id and us[dana.id]["shown"] == "Dana L."
    assert us[dana2.id]["display"] == "@" + dana2.id and us[dana2.id]["shown"] == "Dana L."  # two people, one shown name
    assert us[noa.id]["shown"] == "" and us[noa.id]["company"] == "" and us[noa.id]["priv"]["name"] == "hidden"
    assert us[omer.id]["display"] == "Omer Haddad" and "shown" not in us[omer.id]
    by = {p["id"]: p for p in omer.D["extra"]}
    assert by["q1"]["by"] == "@" + dana.id and by["q2"]["by"] == "@" + dana2.id and by["q3"]["by"] == "@" + noa.id
    assert by["q3"]["company"] == "" and by["q1"]["company"] == "NetFix"
    assert by["q4"]["by"] == "Omer Haddad"
    # someone who shows the full name reaches the others as written
    assert "Omer Haddad" in dana.text()
    # a person's own name and posts are their own
    assert next(p for p in noa.refresh()["extra"] if p["id"] == "q3")["by"] == "Noa Barak"
    # the administrator answers for the network and gets the stored names
    a = admin(pubenv)
    assert {p["by"] for p in a.D["extra"]} >= {"Dana Levi", "Dana Lavi", "Noa Barak", "Omer Haddad"}
    assert next(x for x in a.D["users"] if x["id"] == dana.id)["display"] == "Dana Levi"


def test_post_without_a_name_carries_nothing_of_its_writer(pubenv):
    dana, dana2, omer, noa = _people(pubenv)
    omer.post("q1", anon=True)
    omer.post("q2", anon=True)
    p1, p2 = (next(p for p in dana.refresh()["extra"] if p["id"] == i) for i in ("q1", "q2"))
    assert p1["by"] == "~q1" and p2["by"] == "~q2" and "byId" not in p1
    assert p1["company"] == "" and p1["role"] == ""
    assert "Omer Haddad" not in json.dumps([p1, p2])
    # the writer still owns it
    mine = next(p for p in omer.refresh()["extra"] if p["id"] == "q1")
    assert mine["by"] == "Omer Haddad" and mine["byId"] == omer.id
    # an answer without a name
    st, j = omer.change(lambda D: D.setdefault("answers", {}).setdefault("q1", []).append({"id": "a1", "text": "try this", "anon": True}))
    assert st == 200, j
    a = dana.refresh()["answers"]["q1"][0]
    assert a["by"] == "~a1" and "byId" not in a


def _make_editor(env, who):
    a = admin(env)
    st, j = a.change(lambda D: D["assign"].append({"user": who.id, "role": "editor", "scope": "org"}))
    assert st == 200, j
    return a


def test_editor_saves_through_the_keys_and_names_stay(pubenv):
    dana, dana2, omer, noa = _people(pubenv)
    omer.post("q1", anon=True)
    noa.post("q2")
    _make_editor(pubenv, dana)
    dana.refresh()
    assert next(p for p in dana.D["extra"] if p["id"] == "q1")["by"] == "~q1"  # an editor is a member too
    for partial in (None, ["extra"]):
        st, j = dana.change(lambda D: [p.update(title=p["title"] + " edited") for p in D["extra"]], partial)
        assert st == 200, j
    m = _master(pubenv)
    q1, q2 = (next(p for p in m["extra"] if p["id"] == i) for i in ("q1", "q2"))
    assert q1["by"] == "Omer Haddad" and q1["byId"] == omer.id and q1["company"] == "NetFix" and q1["role"] == "Tech"
    assert q2["by"] == "Noa Barak" and q2["company"] == "NetFix" and q1["title"].endswith("edited edited")
    # the editor cannot move a post to another name through a key either
    st, j = dana.change(lambda D: next(p for p in D["extra"] if p["id"] == "q2").update(by="@" + omer.id, byId=omer.id))
    assert st == 200 and next(p for p in _master(pubenv)["extra"] if p["id"] == "q2")["by"] == "Noa Barak"
    # a note to the writer of a post without a name arrives, and the writer does not learn the editor's full name
    st, j = dana.change(lambda D: D.setdefault("inbox", {}).update({"~q1": [{"x": "Title q1", "reason": "dup", "kind": "del", "note": "see q2"}]}))
    assert st == 200, j
    m = _master(pubenv)
    assert m["inbox"]["Omer Haddad"][0]["by"] == "Dana Levi" and "~q1" not in m["inbox"]
    box = omer.refresh()["inbox"]["Omer Haddad"]
    assert box[0]["by"] == "@" + dana.id
    # the writer reads the note and saves: the stored note keeps the editor's name
    st, j = omer.change(lambda D: D["inbox"]["Omer Haddad"][0].update(read=1))
    assert st == 200, j
    assert _master(pubenv)["inbox"]["Omer Haddad"][0]["by"] == "Dana Levi"


def test_comments_answers_and_follows_through_the_keys(pubenv):
    dana, dana2, omer, noa = _people(pubenv)
    omer.post("q1")
    st, j = dana.change(lambda D: D.setdefault("comments", {}).setdefault("q1", []).append(["x", "first"]))
    assert st == 200, j
    st, j = noa.change(lambda D: D.setdefault("comments", {}).setdefault("q1", []).append(["x", "second"]))
    assert st == 200, j
    st, j = dana2.change(lambda D: D.setdefault("answers", {}).setdefault("q1", []).append({"id": "a1", "text": "an answer"}))
    assert st == 200, j
    m = _master(pubenv)
    assert [c[0] for c in m["comments"]["q1"]] == ["Dana Levi", "Noa Barak"] and m["answers"]["q1"][0]["by"] == "Dana Lavi"
    seen = omer.refresh()
    assert [c[0] for c in seen["comments"]["q1"]] == ["@" + dana.id, "@" + noa.id]
    assert seen["answers"]["q1"][0]["by"] == "@" + dana2.id
    assert [c[0] for c in dana.refresh()["comments"]["q1"]] == ["Dana Levi", "@" + noa.id]
    # a third comment on a page that holds keys: the two before it stay as stored
    st, j = omer.change(lambda D: D["comments"]["q1"].append(["x", "third"]), ["comments"])
    assert st == 200, j
    assert [c[0] for c in _master(pubenv)["comments"]["q1"]] == ["Dana Levi", "Noa Barak", "Omer Haddad"]
    # removing one's own comment, among the others'
    st, j = dana.change(lambda D: D["comments"]["q1"].pop(0))
    assert st == 200, j
    assert [c[0] for c in _master(pubenv)["comments"]["q1"]] == ["Noa Barak", "Omer Haddad"]
    # the writer of the question accepts an answer and edits nothing else
    st, j = omer.change(lambda D: D.setdefault("accept", {}).update(q1="a1"))
    assert st == 200, j
    assert _master(pubenv)["answers"]["q1"][0]["by"] == "Dana Lavi"
    # following by the key: kept under the stored name, sent back under the key
    st, j = omer.change(lambda D: D["follows"].update({"@" + noa.id: 1}))
    assert st == 200, j
    assert pubenv["app"].db.load_personal(omer.id)["follows"] == {"Noa Barak": 1}
    assert omer.refresh()["follows"] == {"@" + noa.id: 1}
    # no key reached the stored data
    raw = json.dumps(_master(pubenv), ensure_ascii=False)
    assert '"@p' not in raw and '"~' not in raw


def test_notifications_and_emails_carry_the_shown_name(pubenv):
    dana, dana2, omer, noa = _people(pubenv)
    omer.post("q1")
    dana.change(lambda D: D.setdefault("comments", {}).setdefault("q1", []).append(["x", "first"]))
    noa.change(lambda D: D.setdefault("comments", {}).setdefault("q1", []).append(["x", "second"]))
    dana2.change(lambda D: D.setdefault("answers", {}).setdefault("q1", []).append({"id": "a1", "text": "t", "anon": True}))
    notes = omer.refresh()["notes"]
    assert sorted(n["v"]["n"] for n in notes) == ["", "", "Dana L."]
    assert "Dana Levi" not in json.dumps(notes) and "Noa Barak" not in json.dumps(notes)
    # the app's list is written by the server: "a member" where the name is empty
    texts = [i["text"] for i in omer.c.get("/api/notes").json()["items"]]
    assert len(texts) == 3 and sum("משתמש אנונימי" in x or "Anonymous" in x for x in texts) == 2 and any("Dana L." in x for x in texts)
    rows = pubenv["app"].db.q("SELECT subject, body, html FROM mail_outbox WHERE to_addr='omer@mail.example'")
    bodies = " ".join(r[0] + r[1] + (r[2] or "") for r in rows)
    assert len(rows) >= 1
    assert "Dana Levi" not in bodies and "Noa Barak" not in bodies and "Dana Lavi" not in bodies


def test_a_name_cannot_look_like_a_key(pubenv):
    assert _register(pubenv, "@p1", "x@mail.example", pw=PW)[1].json()["error"] == "acc.needName"
    dana = Member(pubenv, "Dana Levi", "dana@mail.example")
    st, j = dana.change(lambda D: next(x for x in D["users"] if x["id"] == dana.id).update(display="~q1"))
    assert st == 403 and "users:display" in str(j)
