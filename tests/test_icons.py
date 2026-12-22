"""The served icon font is a subset (tools/subset_icons.py): every icon the client code names must be in it."""
import pathlib
import re

import pytest

ROOT = pathlib.Path(__file__).resolve().parent.parent


def test_every_icon_in_the_code_is_in_the_served_font():
    ttlib = pytest.importorskip("fontTools.ttLib")
    pytest.importorskip("brotli")
    import sys
    sys.path.insert(0, str(ROOT / "tools"))
    import subset_icons
    have = set(subset_icons.ligatures(ttlib.TTFont(ROOT / "web/fonts/ms-rounded.woff2")))
    used = set()
    for f in list((ROOT / "client").glob("*.js")) + [ROOT / "client/template.html"]:
        s = f.read_text(encoding="utf-8")
        used.update(re.findall(r"\bms\('([a-z0-9_]+)'", s))
        for lst in re.findall(r"(?:CAT_ICONS|PN_ICONS)[^\[\n]{0,40}\[([^\]]+)\]", s):
            used.update(re.findall(r"['\"]([a-z0-9_]+)['\"]", lst))
    full = set(subset_icons.ligatures(ttlib.TTFont(ROOT / "tools/fonts/ms-rounded-full.woff2")))
    missing = sorted((used & full) - have)
    assert not missing, f"run tools/subset_icons.py: {missing}"
    assert len(have) > 300
