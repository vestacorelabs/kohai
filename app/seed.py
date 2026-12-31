"""First run: an empty organization with one unit and one system administrator."""
import secrets
import string
import time

from . import auth, db

ROLES = [
    {"id": "member", "name": {"en": "Employee", "he": "עובד"}, "perms": ["read", "post"], "locked": True},
    {"id": "editor", "name": {"en": "Editor", "he": "עורך"}, "perms": ["read", "post", "edit_all", "curate"], "locked": True},
    {"id": "unit_admin", "name": {"en": "Unit manager", "he": "מנהל יחידה"},
     "perms": ["read", "post", "edit_all", "curate", "manage_users"], "locked": True},
    {"id": "sys_admin", "name": {"en": "System admin", "he": "מנהל מערכת"},
     "perms": ["read", "post", "edit_all", "curate", "manage_users", "admin"], "locked": True},
]

# the categories a new organization starts with: a few general ones and a few common technical ones.
# The organization edits them freely.
CATS = [
    {"id": "pc", "icon": "desktop_windows", "name": {"he": "מחשבים ותוכנה", "en": "Computers and software"}},
    {"id": "net", "icon": "router", "name": {"he": "רשת ואלחוט", "en": "Network and Wi-Fi"}},
    {"id": "print", "icon": "print", "name": {"he": "מדפסות", "en": "Printers"}},
    {"id": "phone", "icon": "call", "name": {"he": "טלפוניה", "en": "Phones"}},
    {"id": "proc", "icon": "description", "name": {"he": "נהלים", "en": "Procedures"}},
    {"id": "equip", "icon": "handyman", "name": {"he": "ציוד וכלים", "en": "Equipment and tools"}},
    {"id": "safety", "icon": "security", "name": {"he": "בטיחות", "en": "Safety"}},
    {"id": "general", "icon": "category", "name": {"he": "כללי", "en": "General"}},
]


# the first administrator's name, in the language of the organization (changed in the profile)
ADMIN_NAME = {"he": "מנהל המערכת", "en": "System Admin"}


def temp_password() -> str:
    alphabet = string.ascii_letters + string.digits
    return "-".join("".join(secrets.choice(alphabet) for _ in range(5)) for _ in range(4))


def initial_master(org_name: str, lang: str, admin_email: str) -> dict:
    return {
        "org": {"name": {"en": org_name, "he": org_name}, "lang": lang, "theme": "material", "vis": "org",
                "pwMin": 10, "lockN": 10, "lockMin": 15, "logDays": 730, "mentorApprove": 1, "pubBrowse": 0, "pubPost": 0},
        "units": [{"id": "u1", "name": {"en": org_name, "he": org_name}, "parent": None}],
        "regions": [],
        "roles": ROLES,
        "users": [{"id": "p1", "username": "admin", "display": ADMIN_NAME.get(lang, ADMIN_NAME["en"]), "email": admin_email, "phone": "",
                   "units": ["u1"], "region": "", "mustChange": True, "blocked": False, "lang": "device",
                   "theme": "material", "mode": "device", "role": ""}],
        "assign": [{"user": "p1", "role": "sys_admin", "scope": "org"}],
        "onboard": {}, "mentor": {}, "misses": [], "extra": [], "answers": {}, "comments": {},
        "reviews": [], "cats": CATS, "pcat": {}, "seq": 100,
        "v8": 1, "v9": 1, "v10": 1, "v11": 1,
    }


def ensure_initialized(org_name="My organization", lang="en", admin_email="admin@example.com"):
    """Create the database on first run. Returns the admin's temporary password, or None if it already existed."""
    db.connect()
    if db.get_meta("initialized") == "1":
        return None
    from . import pubnet
    kind = pubnet.kind()  # KOHAI_KIND=public makes a public network
    master = (pubnet.initial_master if kind == "public" else initial_master)(org_name, lang, admin_email)
    pw = temp_password()
    with db.tx() as c:
        db.save_master(c, master, master.keys())
        c.execute("INSERT INTO credentials(user_id,pw_hash,temp_set) VALUES(?,?,?)",
                  ("p1", auth.hash_password(pw), int(time.time())))
        db.set_meta(c, "version", db.version() + 1)  # above anything a start may have read, so no one keeps the empty data
        pubnet.set_kind(c, kind)
        db.set_meta(c, "initialized", 1)
        db.audit(c, None, "ev.install", {"x": org_name})
    return pw


def reset_admin_password() -> str:
    """Give the first system administrator a new temporary password (used by the install script)."""
    master = db.load_master()
    admins = [a["user"] for a in master.get("assign", []) if a.get("role") == "sys_admin"]
    uid = admins[0] if admins else "p1"
    pw = temp_password()
    with db.tx() as c:
        c.execute("INSERT INTO credentials(user_id,pw_hash,temp_set) VALUES(?,?,?) ON CONFLICT(user_id) DO UPDATE SET "
                  "pw_hash=excluded.pw_hash, fails=0, lock_until=0, temp_set=excluded.temp_set",
                  (uid, auth.hash_password(pw), int(time.time())))
        c.execute("DELETE FROM mfa_totp WHERE user_id=?", (uid,))  # reset-admin is also the way back from a lost phone
        for u in master["users"]:
            if u["id"] == uid:
                u["mustChange"] = True
                u["blocked"] = False
        db.save_master(c, master, ["users"])
        db.set_meta(c, "version", db.version() + 1)
        db.audit(c, None, "ev.reset", {"x": "admin"})
    username = next((u["username"] for u in master["users"] if u["id"] == uid), "admin")
    return f"{username} {pw}"
