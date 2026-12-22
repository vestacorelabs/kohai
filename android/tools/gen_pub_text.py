"""Writes PubText.kt: the words the site uses on a public network in place of the organization's, so the app says
the same. python3 gen_pub_text.py org.json pub.json out.kt
org.json and pub.json are {"en": I18N.en, "he": I18N.he} from the site of an organization and of a public network
(site_i18n.py, or the page's I18N in a browser). Only the keys whose words differ go in."""
import json, sys
org, pub = json.load(open(sys.argv[1])), json.load(open(sys.argv[2]))
def lit(v): return '"' + v.replace('\\', '\\\\').replace('"', '\\"').replace('$', '\\$').replace('\n', '\\n') + '"'
out = ["package org.vestacorelabs.kohai", "",
       "/** Generated (tools/gen_pub_text.py): the site's words on a public network, where they differ from an organization's. */",
       "object PubText {"]
for L in ("he", "en"):
    d = {k: v for k, v in pub[L].items() if isinstance(v, str) and org[L].get(k) != v}
    out.append(f"    val {L.upper()}: Map<String, String> = hashMapOf(")
    out += [f"        {lit(k)} to {lit(v)}," for k, v in sorted(d.items())]
    out.append("    )")
out.append("}")
open(sys.argv[3], "w").write("\n".join(out) + "\n")
print(len(d), "keys")
