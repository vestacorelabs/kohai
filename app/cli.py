"""Commands for the install script.

  python -m app.cli init --org "Name" --lang he --email admin@example.com
  python -m app.cli demo [--password X]
  python -m app.cli reset-admin
  python -m app.cli status
"""
import argparse
import sys

from . import backup, db, demo, seed, setup as setupmod


def main(argv=None):
    ap = argparse.ArgumentParser(prog="app.cli")
    sub = ap.add_subparsers(dest="cmd", required=True)
    i = sub.add_parser("init")
    i.add_argument("--org", default="My organization")
    i.add_argument("--lang", default="en", choices=["en", "he"])
    i.add_argument("--email", default="admin@example.com")
    d = sub.add_parser("demo")
    d.add_argument("--password")
    d.add_argument("--lang", default="en", choices=["en", "he"])
    sub.add_parser("reset-admin")
    sub.add_parser("status")
    sub.add_parser("model")
    sub.add_parser("backup")
    sub.add_parser("verify-log")
    sub.add_parser("has-data")
    sub.add_parser("setup-code")
    sub.add_parser("proxy-zip")  # kohai proxy files: the same ZIP the settings page gives, to stdout
    x = sub.add_parser("decrypt-backup")  # install.sh --restore of a .kbak: the passphrase comes in KOHAI_BACKUP_PASS
    x.add_argument("src")
    x.add_argument("dst")
    a = ap.parse_args(argv)
    if a.cmd == "decrypt-backup":
        import os
        from . import secure
        try:
            secure.decrypt_file(a.src, a.dst, os.environ.get("KOHAI_BACKUP_PASS", ""))
        except ValueError as e:
            print(e)
            return 1
        print("ok")
        return 0
    if a.cmd == "proxy-zip":
        import sys
        from . import tlsadmin
        try:
            sys.stdout.buffer.write(tlsadmin.proxy_zip())
        except tlsadmin.CertError as e:
            print(e, file=sys.stderr)
            return 1
        return 0
    if a.cmd == "init":
        pw = seed.ensure_initialized(a.org, a.lang, a.email)
        print(f"admin {pw}" if pw else "exists")
    elif a.cmd == "demo":
        print(demo.load_demo(a.password, a.lang))
    elif a.cmd == "reset-admin":
        db.connect()
        if db.get_meta("initialized") != "1":
            print("pending")  # the wizard is not done: there is no administrator yet
            return 1
        print(seed.reset_admin_password())
    elif a.cmd == "backup":
        print(backup.run_backup())
    elif a.cmd == "setup-code":
        db.connect()
        print(setupmod.code() if db.get_meta("initialized") != "1" else "done")
    elif a.cmd == "verify-log":
        n, bad = db.verify_log()
        print(f"{n} lines checked, " + ("the chain is whole" if bad is None else f"line {bad} was changed or a line before it was removed"))
        return 0 if bad is None else 1
    elif a.cmd == "has-data":
        db.connect()
        users = [u for u in db.load_master().get("users", [])]
        print("yes" if db.get_meta("initialized") == "1" and (len(users) > 1 or db.load_master().get("extra")) else "no")
    elif a.cmd == "model":
        from . import sem
        print(sem.last_state())
    elif a.cmd == "status":
        db.connect()
        print("initialized" if db.get_meta("initialized") == "1" else "empty", db.version())
    return 0


if __name__ == "__main__":
    sys.exit(main())
