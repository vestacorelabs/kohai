"""Writes SiteText.kt: the site's own words (I18N) for the app screens, keyed "s.<site key>". gen_site_text.py in.json out.kt
Filled in chunks of 120, so no method passes the JVM's 64 KB limit."""
import json, sys
d = json.load(open(sys.argv[1]))
def lit(v): return '"' + v.replace('\\', '\\\\').replace('"', '\\"').replace('$', '\\$').replace('\n', '\\n') + '"'
out = ["package org.vestacorelabs.kohai", "", "/** Generated from the site's texts (tools: gen_site_text.py), so the app says what the site says. Keys: \"s.<site key>\". */", "object SiteText {"]
fills = []
for L in ("he", "en"):
    keys = sorted(d[L]); names = []
    for c in range(0, len(keys), 120):
        n = f"{L}{c // 120}"; names.append(n)
        fills.append(f"    private fun {n}(m: HashMap<String, String>) {{")
        fills += [f'        m[{lit("s." + k)}] = {lit(d[L][k])}' for k in keys[c:c + 120]]
        fills.append("    }")
    out.append(f"    val {L.upper()}: Map<String, String> by lazy {{ HashMap<String, String>().also {{ m -> " + "; ".join(f"{n}(m)" for n in names) + " } }")
out += fills + ["}"]
open(sys.argv[2], "w").write("\n".join(out) + "\n")
