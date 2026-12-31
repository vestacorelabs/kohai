"""The page's script and styles are compressed once and kept; no code for installs older than 1.0."""
import gzip
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from test_api import H, STRONG, User, add_user, admin, env  # noqa: E402,F401  (the same server fixture)

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")


def test_page_files_are_compressed_once_and_say_so(env):
    a = admin(env)
    page = a.c.get("/").text
    names = re.findall(r"/assets/[a-f0-9]+\.(?:js|css)", page)
    assert names, "the page points to its script and styles as files"
    from app import main
    for n in names:
        plain = a.c.get(n, headers={"Accept-Encoding": "identity"})
        assert plain.status_code == 200 and "content-encoding" not in plain.headers
        r = a.c.get(n, headers={"Accept-Encoding": "gzip"})
        assert r.headers.get("content-encoding") == "gzip" and "accept-encoding" in r.headers.get("vary", "").lower()
        assert r.content == plain.content  # the test client opens it: the same bytes either way
        key = n.rsplit("/", 1)[1]
        kept = main._assets_gz[key]
        assert gzip.decompress(kept) == plain.content
        a.c.get(n, headers={"Accept-Encoding": "gzip"})
        assert main._assets_gz[key] is kept  # not compressed again
        assert "immutable" in r.headers["cache-control"]
    assert a.c.get("/assets/nothing.js").status_code == 404


def test_script_elements_run_only_with_the_answer_stamp(env):
    """The page's policy: a script element needs this server's file or the one-time stamp of this answer."""
    a = admin(env)
    seen = set()
    for client in (a.c, type(a.c)(a.c.app)):          # the signed-in page and the sign-in page
        r = client.get("/")
        csp = r.headers["content-security-policy"]
        m = re.search(r"script-src 'self' 'nonce-([A-Za-z0-9_-]{16,})'", csp)
        assert m and "script-src-attr 'none'" in csp and "unsafe-inline" not in csp.split("style-src")[0]
        assert "object-src 'none'" in csp and "base-uri 'none'" in csp
        tags = re.findall(r"<script\b[^>]*>", r.text)
        assert tags and all('nonce="%s"' % m.group(1) in t for t in tags), tags   # every script element of the page carries it
        # no inline handler is left in the page: the buttons carry data-onclick, read by client/handlers.js
        markup = re.sub(r"<script\b[^>]*>.*?</script>", "", r.text, flags=re.S)
        assert not re.search(r"(?<![\w.$-])on(click|change|input|keydown|submit)=[\"']", markup)
        seen.add(m.group(1))
    assert len(seen) == 2             # a new stamp for every answer
    assert a.c.get("/").headers["content-security-policy"] != a.c.get("/").headers["content-security-policy"]
