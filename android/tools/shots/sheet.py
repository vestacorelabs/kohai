"""Puts screenshots side by side, smaller, in one picture: sheet.py out.png a.png b.png ..."""
import sys
from PIL import Image
files = sys.argv[2:]; W = 300
ims = [Image.open(f).convert("RGB") for f in files]
ims = [i.resize((W, int(i.height * W / i.width))) for i in ims]
cols = min(len(ims), 4); rows = (len(ims) + cols - 1) // cols; H = max(i.height for i in ims)
out = Image.new("RGB", (cols * (W + 8), rows * (H + 8)), "white")
for n, i in enumerate(ims): out.paste(i, ((n % cols) * (W + 8), (n // cols) * (H + 8)))
out.save(sys.argv[1])
