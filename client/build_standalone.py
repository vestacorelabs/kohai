"""Builds one HTML file that works with no server: the demo interface, the data in the browser
(localStorage, and videos and PDFs in IndexedDB), the logos, the fonts and icons, and PDF.js, all inside.

  python3 client/build_standalone.py            -> dist/kohai-standalone.html
"""
import base64
import re
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
FONTS = ROOT / "web" / "fonts"
PDFJS = ROOT / "web" / "pdfjs"
LOGOS = ROOT / "brand"
OUT = ROOT / "dist" / "kohai-standalone.html"


def b64(p):
    return base64.b64encode(p.read_bytes()).decode()


def build():
    s = (HERE / "template.html").read_text(encoding="utf-8")
    for key, name in (("LOGO_DARK", "dark.svg"), ("LOGO_LIGHT", "onlight.svg"), ("ICON", "icon.svg"), ("APPICON", "appicon.svg")):
        s = s.replace("{{" + key + "}}", b64(LOGOS / name))
    # fonts and icons inside the file: no Google Fonts, works with no internet
    css = (FONTS / "fonts.css").read_text(encoding="utf-8")
    css = re.sub(r"url\(/fonts/([\w.-]+\.woff2)\)", lambda m: f"url(data:font/woff2;base64,{b64(FONTS / m.group(1))})", css)
    s = re.sub(r'<link rel="stylesheet" href="https://fonts\.googleapis\.com/[^"]*">\n?', "", s)
    s = re.sub(r'<link rel="preconnect"[^>]*fonts\.(googleapis|gstatic)\.com[^>]*>\n?', "", s)
    first = s.index("<style>")
    s = s[:first] + "<style>" + css + "</style>\n" + s[first:]
    # the media block (videos, YouTube, manufacturer links, the PDF viewer), before the first draw
    block = "\n".join((HERE / f).read_text(encoding="utf-8") for f in ("media_block.js", "pics_block.js", "clarity_block.js", "polish_block.js", "look_block.js", "text_block.js"))
    end = s.rindex("\nrender();\n</script>")
    s = s[:end] + "\n" + block + s[end:]
    # PDF.js as text, turned into a module only when a PDF is opened
    tail = (f'<script type="text/plain" id="pdfjs-main">{b64(PDFJS / "pdf.min.mjs")}</script>\n'
            f'<script type="text/plain" id="pdfjs-worker">{b64(PDFJS / "pdf.worker.min.mjs")}</script>\n')
    at = s.rindex("</body>")  # the last one: the code itself has "</body>" inside strings (printing, QR stickers)
    s = s[:at] + tail + s[at:]
    OUT.parent.mkdir(exist_ok=True)
    OUT.write_text(s, encoding="utf-8")
    print("built", OUT, round(len(s) / 1048576, 1), "MB")


if __name__ == "__main__":
    build()
