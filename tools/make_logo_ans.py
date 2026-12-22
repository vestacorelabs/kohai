"""brand/logo.ans: the Kohai tile for the terminal, in half blocks (one character = 2 pixels high) and 24-bit color.
Run from the project folder: python3 tools/make_logo_ans.py [size]   (needs rsvg-convert and Pillow)"""
import subprocess, sys, tempfile, os
from PIL import Image
n = int(sys.argv[1]) if len(sys.argv) > 1 else 18
tmp = os.path.join(tempfile.mkdtemp(), "i.png")
subprocess.run(["rsvg-convert", "-w", str(n), "-h", str(n), "brand/icon.svg", "-o", tmp], check=True)
im = Image.open(tmp).convert("RGBA")
def px(x, y):
    r, g, b, a = im.getpixel((x, y))
    return None if a < 110 else (r, g, b)
rows = []
for y in range(0, n, 2):
    s = ""
    for x in range(n):
        t, b = px(x, y), px(x, y + 1) if y + 1 < n else None
        if t and b: s += f"\x1b[38;2;{t[0]};{t[1]};{t[2]}m\x1b[48;2;{b[0]};{b[1]};{b[2]}m▀"
        elif t: s += f"\x1b[49m\x1b[38;2;{t[0]};{t[1]};{t[2]}m▀"
        elif b: s += f"\x1b[49m\x1b[38;2;{b[0]};{b[1]};{b[2]}m▄"
        else: s += "\x1b[0m "
    rows.append(s + "\x1b[0m")
open("brand/logo.ans", "w", encoding="utf-8").write("\n".join(rows) + "\n")
# a picture of what the terminal shows, for checking (not part of the package)
if len(sys.argv) > 2:
    S = 12; out = Image.new("RGB", (n * S, n * S), (12, 14, 20))
    for y in range(n):
        for x in range(n):
            p = px(x, y)
            if p:
                for dy in range(S):
                    for dx in range(S): out.putpixel((x * S + dx, y * S + dy), p)
    out.save(sys.argv[2])
