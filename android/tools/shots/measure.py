"""Measures what the eye was asked to judge in the app's screens:
  LINE-LINE   a separating line right under another line, or under the edge of its card, with nothing between them
  ROOM-END    how much empty room is left after the last thing on a screen scrolled to its end, above the bottom bar

  SHOT_END=1 shots.sh "admin:Main:home,..." he material:light     draws NAME.png and NAME-end.png
  python3 measure.py /tmp/kohai-shots/shots [limit_dp]            prints one line per screen, and what is over the limit

The pictures are 2 px to a dp (xhdpi). A part that is the same in both pictures of a screen does not scroll (the bars,
the "new post" button): it is left out of the page's content.
"""
import glob, os, sys
import numpy as np
from PIL import Image

PX = 2
folder = sys.argv[1]; limit = int(sys.argv[2]) if len(sys.argv) > 2 else 96; bad = 0


def gray(path):
    return np.asarray(Image.open(path).convert("L"), dtype=np.int16)


def lines(g):
    """Thin horizontal lines: (y, x0, x1, boxed). boxed: the line turns down or up at an end (the edge of a card)."""
    h, w = g.shape; out = []
    for y in range(2, h - 4):
        for t in (1, 2, 3):
            up = np.abs(g[y] - g[y - 1]) > 7; dn = np.abs(g[y + t - 1] - g[y + t]) > 7
            same = np.abs(g[y - 1] - g[y + t]) < 6  # the same surface above and below: a line, not a step between surfaces
            m = up & dn & same; x = 0
            while x < w:
                if not m[x]: x += 1; continue
                x0 = x
                while x < w and m[x]: x += 1
                if x - x0 >= 160 and np.ptp(g[y, x0 + 4:x - 4]) < 14:
                    c = int(np.median(g[y, x0:x])); boxed = False
                    for ex in (x0, x):
                        # wide enough for a corner of 16dp: the side of a rounded box starts that far from the line's end
                        win = g[max(0, y - 76):y + 78, max(0, ex - 44):ex + 44]
                        col = (np.abs(win - c) < 8).sum(axis=0)
                        if col.max() >= 20: boxed = True  # a vertical run of the line's color next to its end
                    out.append((y, x0, x, boxed))
            if out and out[-1][0] == y: break
    # one line may be found on two rows
    keep = []
    for L in out:
        if keep and L[0] - keep[-1][0] <= 3 and abs(L[1] - keep[-1][1]) < 12: continue
        keep.append(L)
    # an outlined field with its label in the top edge: the edge comes in two pieces, and both belong to the box
    out2 = []
    for (y, x0, x1, boxed) in keep:
        out2.append((y, x0, x1, boxed or any(b and abs(y2 - y) <= 2 for (y2, _, _, b) in keep)))
    return out2


def ink(g, y0, y1, x0, x1):
    """Is anything drawn between two rows (text, an icon)? Soft background streaks do not count."""
    if y1 - y0 < 3: return False
    part = g[y0 + 2:y1 - 1, x0 + 6:x1 - 6]
    return bool((np.abs(np.diff(part, axis=1)) > 40).sum() >= 6)


for end in sorted(glob.glob(os.path.join(folder, "*-end.png"))):
    top = end.replace("-end.png", ".png"); name = os.path.basename(top)[:-4]
    a, b = gray(top), gray(end); h, w = b.shape; notes = []
    fixed = (np.abs(a - b) <= 2).mean(axis=1) > 0.995
    head = 0
    while head < h and fixed[head]: head += 1
    for label, g in (("top", a), ("end", b)):
        # a box cut by the top bar shows one edge only, so what starts right under the bar is not judged
        ls = [L for L in lines(g) if label == "top" or head >= h or L[0] > head + 60 * PX]
        for i, (y, x0, x1, boxed) in enumerate(ls):
            for (y2, u0, u1, boxed2) in ls[i + 1:]:
                if y2 - y > 44 * PX: break
                if boxed and boxed2: continue  # the edges of two cards
                ov0, ov1 = max(x0, u0), min(x1, u1)
                if ov1 - ov0 < 160 or y2 - y < 3: continue
                if not ink(g, y, y2, ov0, ov1):
                    notes.append(f"LINE-LINE {label} y={y // PX}dp gap={(y2 - y) // PX}dp {'line+card edge' if boxed or boxed2 else 'two lines'}")
    same_rows = (np.abs(a - b) <= 2).mean(axis=1) > 0.995
    scrolled = not same_rows.all()
    bar = h
    while bar > 0 and same_rows[bar - 1]: bar -= 1
    if not scrolled:
        room = None
    else:
        moved = np.abs(a - b) > 2
        edges = np.zeros_like(b, dtype=bool); edges[:, 1:] = np.abs(np.diff(b, axis=1)) > 40
        rows = (edges & moved).sum(axis=1) >= 4
        ys = np.nonzero(rows[:bar])[0]
        room = (bar - int(ys[-1])) // PX if len(ys) else None
    if room is not None and room > limit: notes.append(f"ROOM-END {room}dp (limit {limit})")
    if notes: bad += 1
    print(f"{name}: {'fits' if not scrolled else f'room {room}dp'}, bar {(h - bar) // PX}dp" + ("".join("\n    " + n for n in dict.fromkeys(notes))))
print("screens measured", len(glob.glob(os.path.join(folder, '*-end.png'))), "with findings", bad)
