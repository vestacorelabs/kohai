"""The public network as a server of its own, end to end, with two real servers:

  KOHAI_DATA=/tmp/korg python3 tests/e2e/prep_empty.py PW
  KOHAI_DATA=/tmp/kpub KOHAI_KIND=public python3 tests/e2e/prep_empty.py PW
  KOHAI_DATA=/tmp/korg uvicorn app.main:app --port 8611 &
  KOHAI_DATA=/tmp/kpub uvicorn app.main:app --port 8612 &
  python3 tests/e2e/pubnet.py PW /tmp/kpub

The organization is at 127.0.0.1 and the public network at localhost: two sites, so the cookies are separate and
the trip between them is cross-site, as in a real install.
"""
import os
import re
import sqlite3
import sys

from playwright.sync_api import sync_playwright

PW, PUBDIR = sys.argv[1], sys.argv[2]
ORG, PUB = "http://127.0.0.1:8611", "http://localhost:8612"
SHOTS = os.environ.get("SHOTS", "/tmp/pn_shots")
os.makedirs(SHOTS, exist_ok=True)
ok, bad = [], []


def check(name, cond, extra=""):
    (ok if cond else bad).append(name)
    print(("PASS " if cond else "FAIL ") + name + (" " + str(extra) if extra and not cond else ""))


def code_for(email):
    db = sqlite3.connect(os.path.join(PUBDIR, "kohai.db"))
    body = db.execute("SELECT body FROM mail_outbox WHERE to_addr=? ORDER BY id DESC", (email,)).fetchall()[0][0]
    return re.findall(r"\b\d{6}\b", body)[-1]


def login(page, base, user, pw):
    page.goto(base + "/")
    page.fill("#lu", user)
    page.fill("#lp", pw)
    page.click("button[data-onclick='doLogin()']")
    page.wait_for_function("window.__SRV && window.__SRV.me", timeout=8000)
    skip_tour(page)
    # the account in Hebrew: an account is in English until Hebrew is chosen (a project rule, and this test reads
    # the Hebrew texts
    page.evaluate("setLook('lang','he')"); page.wait_for_timeout(600)


def skip_tour(page):
    page.wait_for_timeout(1200)
    for word in ("דילוג", "Skip"):  # the welcome tour of a new account, in the account's language
        if page.locator(f"#modal button:has-text('{word}')").count():
            page.click(f"#modal button:has-text('{word}')")
            break
        page.wait_for_timeout(300)


with sync_playwright() as p:
    b = p.chromium.launch()
    ctx = b.new_context(viewport={"width": 1280, "height": 900}, locale="he-IL", bypass_csp=True)
    errs = []
    page = ctx.new_page()
    page.on("pageerror", lambda e: errs.append(str(e)))

    # ---- 1. sign up on the public network
    page.goto(PUB + "/")
    # a guest page is in English until Hebrew is chosen (a project rule; this test reads the Hebrew texts
    page.click("text=עברית"); page.wait_for_timeout(300)
    page.click("text=אין לך חשבון? הרשמה")
    page.screenshot(path=f"{SHOTS}/1_register.png")
    page.click("button[data-onclick='pnRegister()']")
    check("register: empty form shows errors under the fields", page.inner_text("#rgN-err") != "")
    page.fill("#rgN", "דנה לוי")
    page.fill("#rgM", "dana@mail.example")
    page.fill("#rgP", "Plenty-Long-Pass-5521")
    page.fill("#rgP2", "Plenty-Long-Pass-5521")
    page.fill("#rgC", "נטפיקס")
    page.fill("#rgR", "טכנאית רשת")
    page.click("button[data-onclick='pnRegister()']"); page.wait_for_timeout(500)
    check("register: the policy and the terms must be accepted", page.locator("#vfC").count() == 0 and "לקרוא ולאשר" in page.inner_text("body"))
    page.fill("#rgP", "Plenty-Long-Pass-5521"); page.fill("#rgP2", "Plenty-Long-Pass-5521"); page.check("#rgT")
    page.click("button[data-onclick='pnRegister()']")
    # the account opens only after the code from the mail
    page.wait_for_selector("#vfC", timeout=8000)
    check("register: asks for the code", True)
    page.screenshot(path=f"{SHOTS}/2_verify.png")
    page.fill("#vfC", "000000"); page.click("button[data-onclick='r38Code()']"); page.wait_for_timeout(700)
    check("verify: a wrong code does not sign in", page.locator("#vfC").count() == 1 and not page.evaluate("!!(window.__SRV&&window.__SRV.me)"))
    page.fill("#vfC", code_for("dana@mail.example")); page.click("button[data-onclick='r38Code()']")
    page.wait_for_function("window.__SRV && window.__SRV.me", timeout=8000)
    check("register: signed in", True)
    skip_tour(page)

    # ---- 2. a post in a field
    page.goto(PUB + "/?page=new-post")
    page.wait_for_selector("#npF")
    check("new post: field picker", page.locator("#npF option").count() >= 5)
    page.select_option("#npF", "hvac")
    page.fill("#npT", "מזגן מטפטף: בודקים את צינור הניקוז")
    page.fill("#npB", "1. מנתקים חשמל\n2. בודקים שאין כיפוף בצינור")
    page.screenshot(path=f"{SHOTS}/3_newpost.png")
    page.click("#root button[data-onclick='publish()']")
    page.wait_for_timeout(1500)
    db = sqlite3.connect(os.path.join(PUBDIR, "kohai.db"))
    posts = [x for x in __import__("json").loads(db.execute("SELECT data FROM collections WHERE key='extra'").fetchall()[0][0])]
    check("new post: saved on the server in the chosen field", any(x.get("field") == "hvac" and x.get("public") for x in posts), posts)
    page.goto(PUB + "/")
    page.wait_for_timeout(500)
    check("home: the post is listed", "צינור הניקוז" in page.inner_text("#root"))
    page.screenshot(path=f"{SHOTS}/4_home.png")

    # ---- 3. the organization sets the address, and links
    login(page, ORG, "admin", PW)
    page.goto(ORG + "/?page=settings")
    page.wait_for_selector("#pnUrl")
    page.fill("#pnUrl", "nonsense")
    page.click("button[data-onclick='pnSaveUrl()']")
    page.wait_for_timeout(300)
    check("org settings: a bad address is refused", page.inner_text("#pnUrl-err") != "")
    page.fill("#pnUrl", PUB + "/anything")
    page.click("button[data-onclick='pnSaveUrl()']")
    page.wait_for_timeout(800)
    page.screenshot(path=f"{SHOTS}/5_orgsettings.png")
    page.goto(ORG + "/?page=profile")
    page.wait_for_timeout(500)
    page.click("section.linkedacc button[data-onclick='linkModal()']")
    page.screenshot(path=f"{SHOTS}/6_gomodal.png")
    page.click(".modal .btn:has-text('להמשיך לרשת הציבורית')")
    page.wait_for_url(re.compile(r"localhost:8612/\?page=link"), timeout=8000)
    page.wait_for_selector(".pnlink")
    check("public: the link page knows the person (cookie kept across sites)", "דנה לוי" in page.inner_text(".pnlink"))
    check("public: shows the organization address", "127.0.0.1:8611" in page.inner_text(".pnorg"))
    page.screenshot(path=f"{SHOTS}/7_linkpage.png")
    page.click("button[data-onclick='pnLinkGo()']")
    page.wait_for_url(re.compile(r"127\.0\.0\.1:8611/"), timeout=8000)
    page.wait_for_timeout(1500)
    page.goto(ORG + "/?page=profile")
    page.wait_for_timeout(500)
    txt = page.inner_text("section.linkedacc")
    check("org: profile shows the linked public name", "דנה לוי" in txt, txt)
    page.screenshot(path=f"{SHOTS}/8_orgprofile.png")
    page.goto(PUB + "/?page=profile")
    page.wait_for_timeout(500)
    check("public: profile shows the organization", "127.0.0.1:8611" in page.inner_text("#root"))
    page.goto(PUB + "/")
    page.wait_for_timeout(500)
    check("public: the switch to the organization is in the top bar", page.locator("button[data-onclick=\"switchSpace('org')\"]").count() >= 1)
    page.screenshot(path=f"{SHOTS}/8b_pubhome.png")
    page.locator("button[data-onclick=\"switchSpace('org')\"]").first.click()
    page.wait_for_url(re.compile(r"127\.0\.0\.1:8611/"), timeout=8000)
    page.wait_for_timeout(800)
    check("org: back from the public site still signed in", page.locator("#lu").count() == 0)

    # ---- 4. the public administrator edits the fields
    ctx2 = b.new_context(viewport={"width": 1280, "height": 900}, locale="he-IL", bypass_csp=True)
    a = ctx2.new_page()
    a.on("pageerror", lambda e: errs.append(str(e)))
    login(a, PUB, "admin", PW)
    a.goto(PUB + "/?page=settings")
    a.wait_for_selector("#pnFields")
    n0 = a.locator(".pnfrow").count()
    a.click("button[data-onclick='pnFieldAdd()']")
    a.wait_for_timeout(500)
    check("public settings: a field is added", a.locator(".pnfrow").count() == n0 + 1)
    check("public settings: no units or onboarding panels",
          not any(x in a.inner_text("#root") for x in ("יחידות", "מסלולי חפיפה", "תרגול")))
    a.screenshot(path=f"{SHOTS}/9_pubsettings.png", full_page=True)
    rows = a.locator(".pnfrow")
    hv = [i for i in range(rows.count()) if "1" == rows.nth(i).locator(".num").inner_text().strip()]
    if hv:
        rows.nth(hv[0]).locator("button[data-onclick^='pnFieldDel']").click()
        a.wait_for_timeout(300)
        check("public settings: a field with posts is not deleted", "פרסו" in a.inner_text("#pnFields .err") and a.locator(".pnfrow").count() == n0 + 1)
    check("no script errors", not errs, errs)
    b.close()

print(f"\n{len(ok)} passed, {len(bad)} failed")
sys.exit(1 if bad else 0)
