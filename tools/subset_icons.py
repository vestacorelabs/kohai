"""The icon font, cut down to the icons Kohai can show.

The full Material Symbols Rounded file is 545 KB and the page shows icon names as words until it arrives. This keeps
the glyphs whose names appear anywhere in the client code, the server code, the content packs or the demo data (a
name that only looks like an icon is kept too: too many is harmless, a missing one shows as a word).

  python3 tools/subset_icons.py            # tools/fonts/ms-rounded-full.woff2 -> web/fonts/ms-rounded.woff2
  python3 tools/subset_icons.py --names    # print the kept names

tests/test_icons.py fails when the client code names an icon the served file does not hold.
"""
import pathlib, re, sys
from fontTools import subset
from fontTools.ttLib import TTFont

ROOT = pathlib.Path(__file__).resolve().parent.parent
FULL, OUT = ROOT / "tools/fonts/ms-rounded-full.woff2", ROOT / "web/fonts/ms-rounded.woff2"
WHERE = ("client", "app", "web", "tools/packs", "demo", "docs")
KINDS = {".js", ".html", ".py", ".json", ".css", ".md"}


def words():
    out = set()
    for d in WHERE:
        for f in (ROOT / d).rglob("*"):
            if f.is_file() and f.suffix in KINDS and "pdfjs" not in f.parts and f.stat().st_size < 4_000_000:
                out.update(re.findall(r"[a-z][a-z0-9_]{1,40}", f.read_text(encoding="utf-8", errors="ignore")))
    return out


def ligatures(font):
    """icon name -> glyph, read from the font's ligature table"""
    cmap = {g: chr(c) for c, g in font.getBestCmap().items()}
    names = {}
    for lk in font["GSUB"].table.LookupList.Lookup:
        for st in lk.SubTable:
            st = getattr(st, "ExtSubTable", st)
            for first, ligs in getattr(st, "ligatures", {}).items():
                for lg in ligs:
                    try:
                        names["".join(cmap[g] for g in [first] + lg.Component)] = lg.LigGlyph
                    except KeyError:
                        pass
    return names


def main():
    font = TTFont(FULL)
    lig = ligatures(font)
    keep = sorted(set(lig) & words())
    if "--names" in sys.argv:
        print("\n".join(keep)); return
    opt = subset.Options()
    opt.flavor, opt.layout_features, opt.layout_closure, opt.glyph_names, opt.notdef_outline = "woff2", ["*"], False, False, True
    sub = subset.Subsetter(opt)
    sub.populate(glyphs=[lig[n] for n in keep], text="abcdefghijklmnopqrstuvwxyz0123456789_")
    sub.subset(font)
    font.flavor = "woff2"
    font.save(OUT)
    print(f"kept {len(keep)} of {len(lig)} icons, {OUT.stat().st_size // 1024} KB (was {FULL.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
