"""Builds the Kohai logo kit: the lockups, the mark with and without its tile, light and dark, the app icons
and the link preview (artifact "Kohai Logos"):
the same mark, colors and sizes, with the text turned into outlines (no font needed to show them).
usage: python3 make_lockups.py FONTDIR OUTDIR"""
import sys, os
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen

FD, OUT = sys.argv[1], sys.argv[2]
os.makedirs(OUT, exist_ok=True)
F700 = TTFont(os.path.join(FD, "rubik-latin-700-normal.woff2"))
F600 = TTFont(os.path.join(FD, "rubik-latin-600-normal.woff2"))


def text_path(font, s, size, x, y, anchor="start"):
    """the text as one SVG path, baseline at y; returns (d, width)"""
    gs, cmap, hmtx = font.getGlyphSet(), font.getBestCmap(), font["hmtx"]
    upm = font["head"].unitsPerEm
    sc = size / upm
    width = sum(hmtx[cmap[ord(ch)]][0] for ch in s) * sc
    if anchor == "middle":
        x -= width / 2
    elif anchor == "end":
        x -= width
    pen = SVGPathPen(gs)
    cx = 0
    for ch in s:
        g = cmap[ord(ch)]
        tp = TransformPen(pen, (sc, 0, 0, -sc, x + cx * sc, y))
        gs[g].draw(tp)
        cx += hmtx[g][0]
    return pen.getCommands(), width


def mark_inner(a, b, c):
    return (f'<path fill="{a}" d="M12 6H27V18H18V42H12A6 6 0 0 1 6 36V12A6 6 0 0 1 12 6Z"/>'
            f'<path fill="{b}" d="M36 42H21V30H30V6H36A6 6 0 0 1 42 12V36A6 6 0 0 1 36 42Z"/>'
            f'<rect fill="{c}" x="21" y="21" width="6" height="6" rx="1.6"/>')


MARK = '<rect width="48" height="48" rx="11" fill="#0B4CB0"/>' + mark_inner("#F1FAFF", "#A8D4F0", "#A8D4F0")


def lockup(dark, line, name_only=False):
    """mark beside the name, the line under the name (viewBox 320x96 as in the kit)"""
    fg, sl = ("#FFFFFF", "#A8D4F0") if dark else ("#0E2A47", "#0B4CB0")
    d1, w1 = text_path(F700, "Kohai", 34, 70, 46 if not name_only else 60)
    parts = [f'<g transform="translate(8,24)">{MARK}</g>', f'<path fill="{fg}" d="{d1}"/>']
    w = 70 + w1
    if not name_only:
        d2, w2 = text_path(F600, line, 15, 72, 68)
        parts.append(f'<path fill="{sl}" d="{d2}"/>')
        w = max(w, 72 + w2)
    vw = int(w + 10)
    vb = f"0 22 {vw} 52" if name_only else f"0 20 {vw} 56"
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}" role="img" aria-label="Kohai">{"".join(parts)}</svg>'


def stacked(dark, line):
    """mark above the name and the line (viewBox 240x180 as in the kit), text centered"""
    fg, sl = ("#FFFFFF", "#A8D4F0") if dark else ("#0E2A47", "#0B4CB0")
    d1, _ = text_path(F700, "Kohai", 32, 120, 112, "middle")
    d2, w2 = text_path(F600, line, 14, 120, 136, "middle")
    vw = max(240, int(w2 + 20))
    dx = (vw - 240) / 2
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {vw} 150" role="img" aria-label="Kohai">'
            f'<g transform="translate({dx},0)"><g transform="translate(92,12) scale(1.1667)">{MARK}</g>'
            f'<path fill="{fg}" d="{d1}"/><path fill="{sl}" d="{d2}"/></g></svg>')


def lockup_rtl(dark, line, name_only=False):
    """for Hebrew pages: the mark on the right, the name and the line to its left, lined up with the mark"""
    fg, sl = ("#FFFFFF", "#A8D4F0") if dark else ("#0E2A47", "#0B4CB0")
    _, w1 = text_path(F700, "Kohai", 34, 0, 0)
    w2 = text_path(F600, line, 15, 0, 0)[1] if not name_only else 0
    tw = max(w1, w2)
    right = 10 + tw  # where the text ends, next to the mark
    d1, _ = text_path(F700, "Kohai", 34, right, 46 if not name_only else 60, "end")
    parts = [f'<path fill="{fg}" d="{d1}"/>']
    if not name_only:
        d2, _ = text_path(F600, line, 15, right - 2, 68, "end")
        parts.append(f'<path fill="{sl}" d="{d2}"/>')
    vw = int(right + 14 + 48 + 8)
    parts.append(f'<g transform="translate({right + 14},24)">{MARK}</g>')
    vb = f"0 22 {vw} 52" if name_only else f"0 20 {vw} 56"
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}" role="img" aria-label="Kohai">{"".join(parts)}</svg>'


def mark_only(dark, size=48):
    """the mark without its tile, for a page or a picture that already has a background"""
    a, b = ("#F1FAFF", "#A8D4F0") if dark else ("#0E2A47", "#0B4CB0")
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="5 5 38 38" role="img" aria-label="Kohai">'
            f'{mark_inner(a, b, b)}</svg>')


def tile(bg, a, b, c, size=48, rx=11):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 48 48" role="img" aria-label="Kohai">'
            f'<rect width="48" height="48" rx="{rx}" fill="{bg}"/>{mark_inner(a, b, c)}</svg>')


def maskable(bg="#0B4CB0"):
    """full-bleed square for launchers that cut their own shape: the mark inside the 80% safe circle"""
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 48 48"><rect width="48" height="48" fill="{bg}"/>'
            f'<g transform="translate(24 24) scale(0.62) translate(-24 -24)">{mark_inner("#F1FAFF", "#A8D4F0", "#A8D4F0")}</g></svg>')


def stacked_name(dark):
    """mark above the name, no line: for the app's sign-in and splash"""
    fg = "#FFFFFF" if dark else "#0E2A47"
    d1, _ = text_path(F700, "Kohai", 32, 120, 112, "middle")
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 124" role="img" aria-label="Kohai">'
            f'<g transform="translate(92,12) scale(1.1667)">{MARK}</g><path fill="{fg}" d="{d1}"/></svg>')


def social(line):
    """1200x630 for a link preview (GitHub, a message): dark, the stacked logo and the line, centered"""
    d1, _ = text_path(F700, "Kohai", 120, 600, 400, "middle")
    d2, _ = text_path(F600, line, 44, 600, 470, "middle")
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="1200" height="630" viewBox="0 0 1200 630">'
            f'<rect width="1200" height="630" fill="#0a0e14"/>'
            f'<g transform="translate(528,110) scale(3)">{MARK}</g>'
            f'<path fill="#FFFFFF" d="{d1}"/><path fill="#A8D4F0" d="{d2}"/></svg>')


# the slogan beside the logo, and the About line (back to his first choice)
SLOGAN = "Fixed it? Forward it."
ABOUT = "Kohai today. Senpai tomorrow."
files = {
    "lockup-light.svg": lockup(False, SLOGAN), "lockup-dark.svg": lockup(True, SLOGAN),
    "name-light.svg": lockup(False, "", True), "name-dark.svg": lockup(True, "", True),
    "stacked-light.svg": stacked(False, SLOGAN), "stacked-dark.svg": stacked(True, SLOGAN),
    "lockup-rtl-light.svg": lockup_rtl(False, SLOGAN), "lockup-rtl-dark.svg": lockup_rtl(True, SLOGAN),
    "name-rtl-light.svg": lockup_rtl(False, "", True), "name-rtl-dark.svg": lockup_rtl(True, "", True),
    "about-light.svg": stacked(False, ABOUT), "about-dark.svg": stacked(True, ABOUT),
    "stacked-name-light.svg": stacked_name(False), "stacked-name-dark.svg": stacked_name(True),
    "mark-onlight.svg": mark_only(False), "mark-ondark.svg": mark_only(True),
    "icon.svg": tile("#0B4CB0", "#F1FAFF", "#A8D4F0", "#A8D4F0", 1024),
    "appicon.svg": tile("#0E2A47", "#A8D4F0", "#F1FAFF", "#F1FAFF", 1024),
    "icon-light.svg": tile("#F1FAFF", "#0E2A47", "#0B4CB0", "#0B4CB0", 1024),
    "maskable.svg": maskable(), "social.svg": social(SLOGAN),
}
for n, svg in files.items():
    open(os.path.join(OUT, n), "w").write(svg)
    print(n, len(svg))
