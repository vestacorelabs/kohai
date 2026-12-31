"""The texts of each app screen next to the same page of the site: what only one of them says.

  shots.sh writes NAME.txt for every screen; the site's texts are saved the same way (one text per line).
  python3 compare.py APP_SHOTS_DIR SITE_DIR USER LANG LOOK [detail]

Texts that sit on most screens (the bars, the menu) are left out, and so are dates, numbers and people's names.
"""
import os, re, sys, collections
app, site, user, lang, look = sys.argv[1:6]; detail = len(sys.argv) > 6
PAIRS = [("home", "Main_home"), ("path", "Main_onb"), ("saved", "Main_saved"), ("me", "Main_me"), ("new", "New"),
         ("overview", "Page_overview"), ("people", "Page_people"), ("structure", "Page_units"), ("emails", "Page_mails"),
         ("log", "Page_log"), ("settings", "Page_settings"), ("packs", "Page_packs"), ("about", "Page_about"),
         ("learn", "Page_learn"), ("post.g1", "Post_g1"), ("post.q1", "Post_q1")]


def norm(s):
    s = re.sub(r"[‎‏‪-‮⁦-⁩]", "", s)
    s = re.sub(r"\s+", " ", s).strip(" :·•-–.,")
    return s


def read(path):
    if not os.path.exists(path): return None
    out = []
    for line in open(path, encoding="utf8").read().split("\n"):
        for part in re.split(r" · | • ", line):
            n = norm(part)
            if len(n) >= 3 and not re.fullmatch(r"[\d\s.:/%#+()-]+", n): out.append(n)
    return out


S = {}; A = {}
for sp, ap in PAIRS:
    S[sp] = read(os.path.join(site, f"{user}_{sp}-{lang}-{look.replace(':', '-')}.txt"))
    A[sp] = read(os.path.join(app, f"{user}_{ap}-{lang}-{look.replace(':', '-')}.txt"))


def common(d):
    c = collections.Counter(t for v in d.values() if v for t in set(v))
    n = sum(1 for v in d.values() if v)
    return {t for t, k in c.items() if k >= max(5, n * 0.6)}


cs, ca = common(S), common(A); tot_s = tot_a = 0
for sp, ap in PAIRS:
    if S[sp] is None or A[sp] is None:
        print(f"{sp:10} missing:", "site" if S[sp] is None else "", "app" if A[sp] is None else ""); continue
    s = [t for t in dict.fromkeys(S[sp]) if t not in cs]; a = [t for t in dict.fromkeys(A[sp]) if t not in ca]
    sj = " ".join(S[sp]); aj = " ".join(A[sp])
    only_s = [t for t in s if t not in aj]; only_a = [t for t in a if t not in sj]
    tot_s += len(only_s); tot_a += len(only_a)
    print(f"{sp:10} site {len(s):3} app {len(a):3}   only on the site {len(only_s):3}   only in the app {len(only_a):3}")
    if detail:
        for t in only_s: print("    SITE:", t[:110])
        for t in only_a: print("    APP :", t[:110])
print("total: only on the site", tot_s, "only in the app", tot_a)
