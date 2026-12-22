"""Values of the wrong type and shape are refused, and the data stays."""
from test_api import env, admin, H  # noqa: F401


def test_a_key_of_the_wrong_type_is_refused_and_keeps_the_data(env):
    a = admin(env)
    org_before = dict(a.D["org"])
    st, j = a.change(lambda D: D.update(org=[]))
    assert st >= 400, j
    a.refresh()
    assert a.D["org"] == org_before
    st, j = a.change(lambda D: D.update(extra=[1, 2, 3]))
    assert st >= 400, j


def test_a_post_leaves_only_from_the_recycle_bin(env):
    a = admin(env)
    post = {"id": "p_test1", "title": "x", "by": a.D["users"][0]["display"], "unit": "", "body": "b", "tags": []}
    st, j = a.change(lambda D: D.setdefault("extra", []).append(post))
    assert st == 200, j
    st, j = a.change(lambda D: D.update(extra=[p for p in D["extra"] if p["id"] != "p_test1"]))
    assert st >= 400, j
    a.refresh()
    assert any(p["id"] == "p_test1" for p in a.D["extra"])
    st, j = a.change(lambda D: D.setdefault("trash", {}).update(p_test1={"by": "admin", "at": 1}))
    assert st == 200, j
    st, j = a.change(lambda D: D.update(extra=[p for p in D["extra"] if p["id"] != "p_test1"]))
    assert st == 200, j


def test_an_empty_try_does_not_pass_and_does_not_show_the_answers(env):
    from test_api import add_user
    from test_practice import quiz_drill, first_login
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    did = a.c.post("/api/drill", json={"drill": quiz_drill()}, headers=H).json()["id"]
    j = d.c.post(f"/api/drill/{did}/check", json={"answers": {}}, headers=H).json()
    assert not j["pass"] and j["right"] == 0, j
    assert "key" not in j


def test_a_person_does_not_remove_her_own_onboarding(env):
    from test_api import add_user
    from test_practice import first_login
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    st, j = a.change(lambda D: D.setdefault("onboard", {}).update(p2={}))
    assert st == 200, j
    d = first_login(env, "dana")
    d.refresh()
    st, j = d.change(lambda D: D["onboard"].pop("p2", None))
    assert st >= 400 or "p2" in (j.get("D") or {}).get("onboard", {}), j
    d.refresh()
    assert "p2" in d.D["onboard"]


def test_a_base_that_is_not_a_number_is_a_400(env):
    a = admin(env)
    r = a.c.post("/api/state", json={"base": "x", "D": {}}, headers=H)
    assert r.status_code == 400


def test_a_name_that_does_not_exist_locks_like_a_real_one(env):
    c = env["client"]
    c.cookies.clear()
    keys = []
    for _ in range(11):
        r = c.post("/api/auth/login", json={"username": "nobody-here", "password": "wrong-1"}, headers=H)
        keys.append((r.json().get("error") or {}).get("key"))
    assert "login.locked" in keys, keys


def test_a_search_pick_counts_people_not_clicks(env):
    import json
    a = admin(env)
    post = {"id": "p_pick1", "title": "printer jam", "by": a.D["users"][0]["display"], "unit": "", "body": "b", "tags": [], "vis": "org"}
    st, j = a.change(lambda D: D.setdefault("extra", []).append(post))
    assert st == 200, j
    for _ in range(5):
        assert a.c.post("/api/sem/picked", json={"q": "printer", "pid": "p_pick1"}, headers=H).status_code == 200
    row = json.loads(env["app"].db.get_meta("sem_picks", "{}")).get("printer") or {}
    assert row.get("p_pick1") in (None, ["p1"]) and (row == {} or len(row["p_pick1"]) == 1), row


def test_the_install_proxy_is_set_at_start(env, monkeypatch):
    st = env["app"].store
    m = {"org": {}}
    monkeypatch.setenv("KOHAI_PROXY_IPS", "192.168.1.51")
    assert st.migrate(m)
    assert m["org"]["proxyIps"] == "192.168.1.51"
    m["org"]["proxyIps"] = ""  # cleared in the settings: it stays cleared
    st.migrate(m)
    assert m["org"]["proxyIps"] == ""
    monkeypatch.setenv("KOHAI_PROXY_IPS", "cafe")  # not an address: not copied
    st.migrate(m)
    assert m["org"]["proxyIps"] == ""
    monkeypatch.setenv("KOHAI_PROXY_IPS", "10.0.0.7")
    st.migrate(m)
    assert m["org"]["proxyIps"] == "10.0.0.7"
    monkeypatch.setenv("KOHAI_PROXY_IPS", "")  # kohai proxy off
    st.migrate(m)
    assert m["org"]["proxyIps"] == ""


def _mk_cert(d, name, days=30):
    import subprocess, os
    k, c = os.path.join(d, name + ".key"), os.path.join(d, name + ".pem")
    subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-keyout", k, "-out", c, "-days", str(days),
                    "-subj", "/CN=" + name, "-addext", "subjectAltName=DNS:" + name, "-addext", "basicConstraints=critical,CA:FALSE"], check=True, capture_output=True)
    return open(c).read(), open(k).read()


def test_the_certificate_and_the_proxy_files_from_the_settings(env, monkeypatch):
    import os, io, zipfile
    a = admin(env)
    tls = os.path.join(env["dir"], "tls")
    os.makedirs(tls, exist_ok=True)
    c1, k1 = _mk_cert(tls, "kb.example.com")
    open(os.path.join(tls, "cert.pem"), "w").write(c1)
    open(os.path.join(tls, "key.pem"), "w").write(k1)
    open(os.path.join(tls, "ca.pem"), "w").write(c1)
    monkeypatch.setenv("KOHAI_DOMAIN", "kb.example.com")
    j = a.c.get("/api/admin/tls").json()
    assert j["https"] and "kb.example.com" in j["names"] and j["kind"] == "local" and j["root"]
    assert a.c.get("/api/admin/tls/root").status_code == 200
    # the key leaves only with the password typed again
    assert a.c.post("/api/admin/tls/proxy", json={"password": "wrong"}, headers=H).status_code == 403
    r = a.c.post("/api/admin/tls/proxy", json={"password": "Correct-Horse-9-Battery"}, headers=H)
    assert r.status_code == 200, r.text
    z = zipfile.ZipFile(io.BytesIO(r.content))
    names = set(z.namelist())
    assert {"kohai-proxy/kohai.crt", "kohai-proxy/kohai.key", "kohai-proxy/kohai.conf", "kohai-proxy/NPM.txt", "kohai-proxy/setup.sh"} <= names
    assert "server_name kb.example.com;" in z.read("kohai-proxy/kohai.conf").decode()
    # the organization's certificate: a key that does not match, a wrong name, then the right one
    c2, k2 = _mk_cert(tls, "kb.example.com")
    c3, k3 = _mk_cert(tls, "other.example.com")
    pw = "Correct-Horse-9-Battery"
    assert a.c.post("/api/admin/tls/cert", json={"password": pw, "cert": c2, "key": k1}, headers=H).json()["error"] == "tls.mismatch"
    assert a.c.post("/api/admin/tls/cert", json={"password": pw, "cert": c3, "key": k3}, headers=H).json()["error"] == "tls.noName"
    assert a.c.post("/api/admin/tls/cert", json={"password": pw, "cert": c2, "key": k2}, headers=H).json()["ok"]
    j = a.c.get("/api/admin/tls").json()
    assert j["kind"] == "org" and not j["root"] and not os.path.exists(os.path.join(tls, "ca.pem"))


def test_null_or_an_empty_organization_does_not_wipe_anything(env):
    a = admin(env)
    before = dict(a.D["org"])
    for bad in ({"org": None}, {"org": {}}, {"org": {"name": None}}, {"units": None}, {"comments": None}):
        st, j = a.change(lambda D, b=bad: D.update(b))
        assert st >= 400, (bad, j)
    a.refresh()
    assert a.D["org"] == before and a.D["units"]
    st, j = a.change(lambda D: D["org"].update(qrBase="https://kb.example.com"))
    assert st == 200, j
    st, j = a.change(lambda D: D["org"].pop("qrBase"))
    assert st == 200, j  # one setting may still be removed


def test_certificates_a_browser_or_the_server_would_refuse_are_refused(env, monkeypatch):
    import os, subprocess
    t = env["app"].tlsadmin
    d = os.path.join(env["dir"], "c2")
    os.makedirs(d, exist_ok=True)
    c, k = _mk_cert(d, "kb.example.com")
    assert t.check_pair(c.encode(), k.encode(), "kb.example.com")[0]
    for bad, why in ((c + k, "tls.keyInCert"),):
        try:
            t.check_pair(bad.encode(), k.encode(), "kb.example.com"); assert False
        except t.CertError as e:
            assert str(e) == why
    subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:1024", "-nodes", "-keyout", d + "/w.key", "-out", d + "/w.pem", "-days", "5",
                    "-subj", "/CN=kb.example.com", "-addext", "subjectAltName=DNS:kb.example.com", "-addext", "basicConstraints=critical,CA:FALSE"], check=True, capture_output=True)
    try:
        t.check_pair(open(d + "/w.pem", "rb").read(), open(d + "/w.key", "rb").read(), "kb.example.com"); assert False
    except t.CertError as e:
        assert str(e) == "tls.weak"
    # without a name for the server, the certificate has to cover one of its addresses
    try:
        t.check_pair(c.encode(), k.encode(), ""); assert False
    except t.CertError as e:
        assert str(e) == "tls.noName"


def test_a_wrong_try_does_not_give_away_the_key(env):
    from test_api import add_user
    from test_practice import quiz_drill, first_login
    a = admin(env)
    add_user(a, "p2", "dana", ["u1"])
    d = first_login(env, "dana")
    did = a.c.post("/api/drill", json={"drill": quiz_drill()}, headers=H).json()["id"]
    dr = next(x for x in d.refresh()["drills"] if x["id"] == did)
    junk = {it["id"]: ("x" if it["t"] == "text" else 0 if it["t"] == "one" else [0] if it["t"] in ("many", "order") else False)
            for it in dr["items"] if it["t"] != "info"}
    j = d.c.post(f"/api/drill/{did}/check", json={"answers": junk}, headers=H).json()
    assert not j["pass"]
    assert set((j.get("key") or {})) <= {k for k, v in j["res"].items() if v is True}


def test_inputs_that_gave_a_500_are_refused(env):
    a = admin(env)
    for bad in ({"assign": [1]}, {"assign": "x"}, {"comments": {"x": 1}}, {"answers": {"x": 1}}, {"onboard": {"p1": 1}}):
        st, j = a.change(lambda D, b=bad: D.update(b))
        assert 400 <= st < 500, (bad, st, j)
    post = {"id": "p_tip", "title": "x", "by": a.D["users"][0]["display"], "unit": "", "body": "b", "tags": [], "type": "tip"}
    st, j = a.change(lambda D: D.setdefault("extra", []).append(post))
    assert st >= 400, j
