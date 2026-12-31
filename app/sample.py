"""The sample content, in the language it is asked for.

web/demo.json (made by client/build_server.py) is partly in Hebrew. English is the default everywhere in the system, so the
sample organization of `install.sh --demo` and the sample posts of the management page come in English, and in Hebrew when
the one who asks works in Hebrew.
"""
import json

from . import config

NAMES = {"דנה לוי": "Dana Levi", "נועה ברק": "Noa Barak", "רון אדלר": "Ron Adler", "מאיה לוין": "Maya Levin", "דנה ל.": "Dana L.",
         "שירן אבוטבול": "Shiran Abutbul", "אלכס פרידמן": "Alex Fridman"}
WORDS = {"מנהל מערכת": "System administrator", "מנהלת צוות שטח": "Field team lead", "מוקדנית": "Service desk",
         "טכנאי שטח": "Field technician", "עצמאית": "Self-employed", "טכנאית מיזוג": "HVAC technician",
         "טכנאית רשתות": "Network technician", "אבוטבול חשמל": "Abutbul Electric", "חשמלאית מוסמכת": "Licensed electrician",
         "עין שמורה": "Safe Eye", "מתקין מערכות אבטחה": "Security systems installer", "סניף או אתר": "a branch or a site"}
POSTS = {
    "g1": {"title": "Connect a network printer by its IP address",
           "when": "When a new printer does not show up by itself on the computer.",
           "tags": ["Printers", "Windows"],
           "need": ["The printer's IP address, from its settings page", "Admin rights on the computer"],
           "steps": [
               ["description", "Print the settings page", "Hold the info button for 3 seconds. Look for the IPv4 line on the page that comes out."],
               ["settings", "Open Add a printer", "Settings, Printers & scanners, Add device, then \"The printer I want isn't listed\"."],
               ["lan", "Enter the address", "Choose \"Add using a TCP/IP address\" and type it, for example 10.0.0.25.",
                "An address that starts with 169.254 means the printer got none from the network. Check the cable first."],
               ["task_alt", "Print a test page", "Accept the driver Windows suggests and print a test page."]]},
    "q1": {"title": "Card reader not recognized after a Windows update. Anyone seen this?", "tags": ["Card readers", "Updates"]},
    "i1": {"title": "Blue screen after a network card driver update", "tags": ["Windows", "Drivers"],
           "fix": "Start in Safe Mode (interrupt the startup 3 times), and roll the driver back in Device Manager."},
    "f1": {"title": "Checklist before opening a new site"},
    "i2": {"title": "Shared printer disappears from the list every morning", "tags": ["Printers"],
           "body": "Every morning the shared printer is gone from the list on the branch computers. The server of branch 214 at 10.21.4.17 "
                   "stops sharing it after the computers wake from sleep. Restarting the print service brings it back until the next morning."},
}
ANSWERS = {"q1": [
    "It happened to us at three branches. The update replaced the driver with Microsoft's generic one. In Device Manager: Update driver, "
    "pick from the list, and put the vendor's driver back. Then block this update in WSUS so it does not return.",
    "With no admin rights at the desk, you can open a ticket with the update's KB number and ask for a remote rollback.",
    "Another USB port helped me too, but it came back after a restart."]}
COMMENTS = {"g1": ["For me it was step 3: the printer got a 169.254 address because the cable was in the wrong port.",
                   "Could you add a photo of the settings page? I could not find the IPv4 line."]}
REVIEWS = {"rv1": {"ctx": "The server of branch 214 at 10.21.4.17 stops sharing it"},
           "rv2": {"note": "Step 2 changed after the last update: in Windows 11 the button is now called \"Add device\"."}}


def source(lang: str = "en") -> dict:
    src = json.loads((config.WEB_DIR / "demo.json").read_text(encoding="utf-8"))
    if lang == "he":
        return src
    name = lambda n: NAMES.get(n, n)  # noqa: E731
    word = lambda w: WORDS.get(w, w)  # noqa: E731
    d = src["D"]
    for u in d["users"]:
        u["display"] = name(u.get("display"))
        for k in ("role", "company"):
            if u.get(k):
                u[k] = word(u[k])
    for r in d.get("reviews", []):
        r.update(REVIEWS.get(r.get("id"), {}))
        for k in ("x", "from"):
            if r.get(k):
                r[k] = name(word(r[k]))
    for p in src["POSTS"]:
        if p.get("by"):
            p["by"] = name(p["by"])
        if p.get("id") in POSTS:
            p.update(POSTS[p["id"]], lang="en")
    for pid, lst in src["ANS"].items():
        for i, a in enumerate(lst):
            a["by"] = name(a.get("by"))
            for k in ("role", "company"):
                if a.get(k):
                    a[k] = word(a[k])
            if i < len(ANSWERS.get(pid, [])):
                a.update(text=ANSWERS[pid][i], lang="en")
    for pid, lst in src["COMMENTS"].items():
        for i, c in enumerate(lst):
            c[0] = name(c[0])
            if i < len(COMMENTS.get(pid, [])):
                c[1] = COMMENTS[pid][i]
    return src
