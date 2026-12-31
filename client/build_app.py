"""The app view alone, as one file with no server: the design reference for the Kotlin app.

  python3 client/build_standalone.py && python3 client/build_app.py <output.html>
Made from the standalone file: the view is fixed to "app" and the site/app switch is gone.
"""
import sys
from pathlib import Path
src = Path(__file__).resolve().parents[1] / "dist" / "kohai-standalone.html"
s = src.read_text(encoding="utf-8")
add = """
/* app view only (the reference for the Kotlin app) */
render=(function(prev){return function(){S.view='app';prev();
 document.querySelectorAll('.picker .grp').forEach(g=>{if(g.querySelector('button[onclick*="S.view="]'))g.remove()})}})(render);
"""
mark = "\nrender();\n</script>"
i = s.rindex(mark)
out = Path(sys.argv[1])
out.write_text(s[:i] + add + s[i:], encoding="utf-8")
print("built", out, round(out.stat().st_size / 1048576, 1), "MB")
