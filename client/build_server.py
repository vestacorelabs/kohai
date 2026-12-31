"""Builds web/index.html (server mode) from the demo template, and web/i18n.json for the mail texts.

Run from anywhere:  python3 client/build_server.py
"""
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
WEB = ROOT / "web"


# added at the end of the page script, in this order (each one wraps functions of the ones before it)
BLOCKS = ("server_block.js", "media_block.js", "pics_block.js", "path_block.js", "notify_block.js", "clarity_block.js", "polish_block.js", "notify2_block.js", "look_block.js", "license_block.js", "text_block.js", "overview_block.js", "practice_block.js", "onb_block.js", "act_block.js", "label_block.js", "fix_block.js", "qa_block.js", "pubnet_block.js", "themes_block.js", "certphone_block.js", "learning_block.js", "accessibility_block.js", "security_block.js", "phone_block.js", "setup_block.js", "app_block.js", "privacy_block.js", "backup_block.js", "pubpages_block.js", "pubhome_block.js", "wording_block.js", "search_block.js", "steady_block.js", "advanced_block.js", "zoom_block.js", "public_block.js")


def must_replace(s, old, new, count=1):
    if s.count(old) < 1:
        sys.exit(f"build: not found: {old[:80]}")
    return s.replace(old, new, count)


def build():
    s = (HERE / "template.html").read_text(encoding="utf-8")
    s = re.sub(r"function load\(\)\{try\{const x=JSON\.parse\(localStorage\.getItem\(KEY\)\);.*?D=SEED\(\)\}",
               "function load(){const B=window.__SRV;D=B.D;S.me=B.me;try{const x=JSON.parse(localStorage.getItem(KEY+'-ui'))||{};"
               "S.view=x.view||'site';if(x.guest)S.guest=x.guest}catch(e){}"
               "D.votes=D.votes||{};D.solved=D.solved||{};D.marks=D.marks||{};D.misses=D.misses||[];D.audit=D.audit||[]}",
               s, count=1, flags=re.S)
    s = must_replace(s, "function save(){try{localStorage.setItem(KEY,JSON.stringify({D,me:S.me,view:S.view,guest:S.guest}))}catch(e){}}",
                     "function save(){try{localStorage.setItem(KEY+'-ui',JSON.stringify({view:S.view,guest:S.guest}))}catch(e){}"
                     "if(typeof SRV!=='undefined'&&SRV)SRV.queue()}")
    # ids must not collide between people working at the same time
    s = must_replace(s, "const newId=p=>p+(++D.seq);",
                     "const newId=p=>p+Date.now().toString(36)+Math.random().toString(36).slice(2,6);")
    # files are stored on the server, so the size limit of the browser storage is gone
    s = must_replace(s, "data:f.size<1.5*1048576?r.result:''", "data:r.result")
    # actions on a post follow the scope of the role, as the server checks them
    s = must_replace(s, "const canEditPost=p=>!!me()&&(p.by===me().display||(!p.public&&can('edit_all')));",
                     "const canEditPost=p=>!!me()&&(p.by===me().display||(!p.public&&[p.unit||''].concat(p.vis==='units'&&Array.isArray(p.units)?p.units.filter(x=>x&&typeof x==='string'):[]).some(u=>u?canIn('edit_all',u):can('edit_all'))));")
    # the server's rule (store.can_edit_post): the writer, or editing rights in the post's unit or one of its chosen
    # units, or anywhere for a post with no unit (it checked the post's own unit only, and refused unit-less posts)
    s = must_replace(s, "function canAccept(p){const u=me();return u.display===p.by||(!p.public&&can('curate'))}",
                     "function canAccept(p){const u=me();return u.display===p.by||(!p.public&&canIn('curate',p.unit))}")
    s = must_replace(s, "${can('curate')?`<button class=\"btn sm\" onclick=\"approvePost(",
                     "${canIn('curate',p.unit)?`<button class=\"btn sm\" onclick=\"approvePost(")
    s = must_replace(s, "${can('edit_all')||tr.mine&&tr.by===me().display?",
                     "${canIn('edit_all',p.unit)||tr.mine&&tr.by===me().display?")
    # fonts and icons from this server, not from Google (blocked in many organizations, and it sends every address to Google)
    s = re.sub(r'<link rel="stylesheet" href="https://fonts\.googleapis\.com/[^"]*">\n?', "", s)
    s = must_replace(s, '<link rel="icon"', '<link rel="preload" href="/fonts/ms-rounded.woff2" as="font" type="font/woff2" crossorigin>\n'
                     '<link rel="preload" href="/fonts/ibm-plex-sans-hebrew-hebrew-400-normal.woff2" as="font" type="font/woff2" crossorigin>\n'
                     '<link rel="preload" href="/fonts/heebo-hebrew-400-normal.woff2" as="font" type="font/woff2" crossorigin>\n'
                     '<link rel="stylesheet" href="/fonts/fonts.css">\n'
                     '<link rel="apple-touch-icon" href="/brand/apple-touch-icon.png">\n<link rel="manifest" href="/manifest.webmanifest">\n<link rel="icon"')
    # moving between pages: the old page stays on screen until the new one is drawn, then a short cross-fade,
    # instead of an empty dark screen in between. Chrome and Edge 126+, Safari 18.2+;
    # other browsers move between pages as before.
    s = must_replace(s, '<link rel="icon"', # the new page replaces the old one at once: the cross-fade blended two different layouts for a moment, which
                     # showed as bands and jumps. The transition stays only to hold the old page until
                     # the new one is ready, with no dark screen in between.
                     '<style>@view-transition{navigation:auto}::view-transition-group(root),::view-transition-old(root),'
                     '::view-transition-new(root){animation:none}</style>\n'
                     # the first paint waits until the page has drawn itself, so moving between pages (and between the
                     # organization and the public network) shows no half-built screen for a moment
                     '<link rel="expect" href="#kohai-ready" blocking="render">\n<link rel="icon"')
    # green text on light green passes 4.5:1 (it was 4.34:1)
    s = must_replace(s, "--ok:#17804f;", "--ok:#146f45;")
    # quizzes: the questions come from the server, in an order only the server can check
    qa = s.index("const QUIZ={")
    depth, i = 0, qa + len("const QUIZ=")
    while True:
        ch = s[i]
        if ch == "{":
            depth += 1
        elif ch == "}":
            depth -= 1
            if depth == 0:
                break
        elif ch in "'\"`":
            q = ch
            i += 1
            while s[i] != q:
                i += 2 if s[i] == "\\" else 1
        i += 1
    s = s[:qa] + "const QUIZ={}" + s[i + 1:]
    first = s.index("<script")
    s = s[:first] + "<script>/*__SRV_BOOT__*/</script>\n" + s[first:]
    block = "\n".join((HERE / f).read_text(encoding="utf-8") for f in BLOCKS)
    # The built-in job list, for the people form, the onboarding paths and the public profile
    jobs = json.loads((WEB / "jobs.json").read_text(encoding="utf-8"))
    block = block.replace("/*__JOBS__*/[]", json.dumps(jobs, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/"), 1)
    end = s.rindex("\nrender();\n</script>")
    s = s[:end] + "\n" + block + s[end:]
    s = must_replace(s, "\nrender();\n</script>\n</body>", '\nrender();\n</script>\n<span id="kohai-ready" hidden></span>\n</body>')
    s = no_inline(s)
    WEB.mkdir(exist_ok=True)
    (WEB / "index.html").write_text(s, encoding="utf-8")
    s = bridge(s)
    (WEB / "index.html").write_text(s, encoding="utf-8")
    print("built web/index.html", len(s))


# Handlers with no inline code: onclick="..." becomes data-onclick="...", read by client/handlers.js, so the
# content policy refuses every inline handler (script-src-attr 'none'). The same change everywhere in the page:
# in the markup the page writes, and in the code that looks for it ([onclick^=...], getAttribute('onclick')).
EVENTS = ("click|dblclick|change|input|keydown|keyup|keypress|mousedown|mouseup|dragover|dragstart|dragend|drop|"
          "submit|focus|blur|toggle|load|error|scroll|contextmenu|paste")


def no_inline(s):
    s = re.sub(r"(?<![\w.$-])on(%s)=(?=\\?[\"'])" % EVENTS, r"data-on\1=", s)
    s = re.sub(r"(?<=\[)on(%s)(?=[*^$~|]?=|\])" % EVENTS, r"data-on\1", s)
    s = re.sub(r"(Attribute\((['\"]))on(%s)(?=\2)" % EVENTS, r"\1data-on\3", s)
    left = re.findall(r"(?<![\w.$-])on(?:%s)=(?=\\?[\"'])" % EVENTS, s)
    if left:
        sys.exit(f"build: inline handlers left: {left[:5]}")
    runner = (HERE / "handlers.js").read_text(encoding="utf-8")
    return must_replace(s, "<script>/*__SRV_BOOT__*/</script>\n", "<script>/*__SRV_BOOT__*/</script>\n<script>" + runner + "</script>\n")


def bridge(s):
    """The page's own names declared with let and const are not properties of window, so the handlers reach them
    through small getters (and setters for the ones the page assigns). The names come from the browser itself."""
    from playwright.sync_api import sync_playwright
    boot = {"v": 0, "me": None, "brand": "Kohai", "D": {"org": {"name": {"en": "x", "he": "x"}, "lang": "en"}}}
    tmp = WEB / "_bridge_tmp.html"
    tmp.write_text(s.replace("/*__SRV_BOOT__*/", "window.__SRV=" + json.dumps(boot) + ";"), encoding="utf-8")
    try:
        with sync_playwright() as p:
            b = p.chromium.launch()
            pg = b.new_page()
            pg.goto(tmp.as_uri())
            names = pg.context.new_cdp_session(pg).send("Runtime.globalLexicalScopeNames")["names"]
            b.close()
    finally:
        tmp.unlink()
    names = sorted(n for n in set(names) if re.fullmatch(r"[A-Za-z_$][\w$]*", n))
    if len(names) < 100:
        sys.exit(f"build: only {len(names)} page names found")
    assigned = set(re.findall(r"(?<![\w.$])([A-Za-z_$][\w$]*)\s*(?:=(?![=>])|\+\+|--|[-+*]=)", s))
    assigned |= set(re.findall(r"(?:\+\+|--)([A-Za-z_$][\w$]*)", s))
    assigned -= set(re.findall(r"^const ([A-Za-z_$][\w$]*)", s, re.M))
    sets = [n for n in names if n in assigned]
    code = ("window.__HG={" + ",".join(f"{n}:()=>{n}" for n in names) + "};"
            "window.__HS={" + ",".join(f"{n}:v=>{n}=v" for n in sets) + "};")
    end = s.rindex("\nrender();\n</script>")
    return s[:end] + "\n" + code + s[end:]


def extract_i18n():
    from playwright.sync_api import sync_playwright
    html = (WEB / "index.html").read_text(encoding="utf-8")
    boot = {"v": 0, "me": None, "brand": "Kohai", "slogan": "Fixed it? Forward it.", "about": "Kohai today. Senpai tomorrow.", "D": {"org": {"name": {"en": "x", "he": "x"}, "lang": "he"},
            "units": [], "regions": [], "roles": [], "users": [], "assign": [], "onboard": {}, "mentor": {},
            "votes": {}, "solved": {}, "marks": {}, "misses": [], "audit": [], "reviews": [], "cats": [], "pcat": {},
            "extra": [], "seq": 1, "v8": 1, "v9": 1, "v10": 1, "v11": 1}}
    html = html.replace("/*__SRV_BOOT__*/", "window.__SRV=" + json.dumps(boot) + ";")
    tmp = WEB / "_i18n_tmp.html"
    tmp.write_text(html, encoding="utf-8")
    try:
        with sync_playwright() as p:
            b = p.chromium.launch()
            pg = b.new_page()
            pg.goto(tmp.as_uri())
            data = pg.evaluate("JSON.stringify({he:I18N.he,en:I18N.en})")
            b.close()
    finally:
        tmp.unlink()
    (WEB / "i18n.json").write_text(data, encoding="utf-8")
    print("built web/i18n.json", len(data))


def extract_demo():
    """The sample organization of the demo (people, units, posts, answers), for an optional demo install."""
    from playwright.sync_api import sync_playwright
    tmp = WEB / "_demo_tmp.html"
    tmp.write_text((HERE / "template.html").read_text(encoding="utf-8"), encoding="utf-8")
    try:
        with sync_playwright() as p:
            b = p.chromium.launch()
            pg = b.new_page()
            pg.goto(tmp.as_uri())
            data = pg.evaluate("JSON.stringify({D,POSTS,ANS,COMMENTS,ACC,PATH})")
            quiz = pg.evaluate("JSON.stringify(QUIZ)")
            b.close()
    finally:
        tmp.unlink()
    (WEB / "demo.json").write_text(data, encoding="utf-8")
    print("built web/demo.json", len(data))
    # the quiz questions, right answer first, for the server only (app/quiz.py)
    (WEB / "quiz.json").write_text(quiz, encoding="utf-8")
    print("built web/quiz.json", len(quiz))


if __name__ == "__main__":
    build()
    if "--no-i18n" not in sys.argv:
        extract_i18n()
        extract_demo()
