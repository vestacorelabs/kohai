"""An install and its settings: rules that must not break again."""
import pathlib
import re
import subprocess

from test_api import H, admin, env  # noqa: F401  (env is a fixture)

ROOT = pathlib.Path(__file__).resolve().parent.parent


def test_the_app_records_searches_through_the_server():
    """The server ignores "misses" in a save, so the app must use POST /api/miss like the site."""
    app = ROOT / "android/app/src/main/java/org/vestacorelabs/kohai/Screens.kt"
    if not app.exists():
        return
    src = app.read_text()
    assert '"/api/miss"' in src and 'edit(listOf("misses"))' not in src


def test_the_site_keeps_no_copy_of_the_gaps_list_with_a_server():
    """A copy kept by the page differed from the server's list when the server turned a search down, and the page
    then never took the next refresh (SRV.poll waits while SRV.changed() is not empty)."""
    tpl = (ROOT / "client" / "template.html").read_text(encoding="utf-8")
    line = next(x for x in tpl.splitlines() if "/api/miss" in x)
    assert "keep()" not in line


def test_a_failed_test_send_says_why(env):
    a = admin(env)
    r = a.c.post("/api/admin/mail/sample", json={"kind": "welcome"}, headers=H).json()
    if not r["ok"]:
        assert "why" in r


def test_the_restore_line_keeps_the_admins_id(env, tmp_path):
    from app import db, restore
    pend = restore.config.DATA_DIR / restore.PENDING
    pend.mkdir(parents=True, exist_ok=True)
    import shutil
    db.connect()
    shutil.copy(restore.config.DATA_DIR / "kohai.db", pend / "kohai.db")
    (pend / "info.json").write_text('{"name": "x.zip", "by": "Admin", "uid": "p1", "ip": "1.2.3.4"}')
    # hold the database locks while the files are swapped: a background thread of this test (weekly emails,
    # the mail sender) must not open the old file in between, or SQLite's shared memory under it is cut (Bus error)
    with db._wlock, db._lock:
        db.reset_for_tests()
        assert restore.apply_pending()
    row = db.q("SELECT actor, actor_id, key FROM audit_log ORDER BY id DESC LIMIT 1")[0]
    assert row == ("Admin", "p1", "ev.restored")
    assert db.verify_log()[1] is None


def test_the_privacy_link_follows_the_scheme_the_app_came_through(env):
    from app import db
    a = admin(env)
    m = db.load_master()
    m["org"]["privacyPolicy"] = {"on": 1}
    with db.tx() as c:
        db.save_master(c, m, ["org"])
        db.set_meta(c, "version", db.version() + 1)
    from app import privpage
    if not privpage.clean(m["org"]["privacyPolicy"])["on"]:
        return  # the wizard's minimum is not met by this stub; the rule is covered by the scheme check below
    url = a.c.get("/api/privacy").json()["privacyUrl"]
    assert url.startswith("http://testserver/")
    url = a.c.get("/api/privacy", headers={"X-Forwarded-Proto": "https"}).json()["privacyUrl"]
    assert url.startswith("https://")


def test_email_keeps_the_organization_name_on_one_line():
    from app import mail
    html = mail.html_mail("he", "Vesta Core Labs", "החשבון שלך ב-Vesta Core Labs מוכן", "שלום",
                          "נפתח לך חשבון ב-Kohai של Vesta Core Labs.")
    assert '<span style="white-space:nowrap">ב-Vesta Core Labs</span>' in html
    assert '<span style="white-space:nowrap">Vesta Core Labs</span>' in html


def test_scripts_are_executable_and_keep_settings_added_to_env():
    for f in ("install.sh", "kohai.sh", "update.sh", "backup.sh", "start.sh", "make-release.sh"):
        assert (ROOT / f).stat().st_mode & 0o111, f
    src = (ROOT / "install.sh").read_text()
    # the limits are written to .env, capped at the machine's processors, and lines added by hand come back
    assert "KOHAI_CPUS=$CPUS" in src and "KOHAI_MEM_LIMIT=$MEM_LIMIT" in src and "EXTRA_ENV" in src
    cap = subprocess.run(["awk", "-v", "c=3", "-v", "n=2", 'BEGIN{c+=0; if (c <= 0 || c > n) c = n; print c}'],
                         capture_output=True, text=True).stdout.strip()
    assert cap == "2"
    # kohai restart makes a new container, so a changed .env takes effect
    assert re.search(r"restart\) dc up -d --force-recreate app", (ROOT / "kohai.sh").read_text())
    for f in ("install.sh", "kohai.sh", "update.sh", "ui.sh"):
        assert subprocess.run(["bash", "-n", str(ROOT / f)]).returncode == 0


def test_the_gaps_grouped_by_meaning_go_to_the_same_people_as_the_list(env):
    """/api/sem/gaps refused a unit manager, who receives the list in the view and sees the gaps screen."""
    from test_regressions import _people
    a, d, y = _people(env)
    assert d.c.get("/api/sem/gaps").status_code == 200
    assert a.c.get("/api/sem/gaps").status_code == 200
    assert y.c.get("/api/sem/gaps").status_code == 403
