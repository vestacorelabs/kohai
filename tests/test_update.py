"""kohai update: the newest release is installed every time, also under the same version number, from the ZIP and from a
git clone. The network, the root check and the installer are stand-ins; the script itself is the real one."""
import hashlib
import os
import subprocess
import zipfile
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parent.parent


def _exe(path, text):
    path.write_text(text)
    path.chmod(0o755)


def _setup(tmp_path, installed="1.0", released="1.0", bad_sum=False, install_ok=True, star=False):
    home, bin_, rel = tmp_path / "home", tmp_path / "bin", tmp_path / "rel"
    here = home / "kohai"
    for d in (here / "app", bin_, rel):
        d.mkdir(parents=True)
    for f in ("update.sh", "ui.sh"):
        _exe(here / f, (ROOT / f).read_text())
    (here / "app" / "version.py").write_text(f'VERSION = "{installed}"\n')
    (here / ".env").write_text("KOHAI_KIND=org\n")
    (here / "which").write_text("old")
    z = rel / f"kohai-v{released}.zip"
    with zipfile.ZipFile(z, "w") as f:
        f.writestr("kohai/install.sh", '#!/bin/bash\necho "INSTALLED $(cat which) $(cat .env)"\n' + ("" if install_ok else "exit 3\n"))
        f.writestr("kohai/update.sh", "")
        f.writestr("kohai/which", "new")
    digest = "0" * 64 if bad_sum else hashlib.sha256(z.read_bytes()).hexdigest()
    (rel / "SHA256SUMS").write_text(f"{digest} *{z.name}\n" if star else f"{digest}  {z.name}\n")
    _exe(bin_ / "id", "#!/bin/bash\necho 0\n")
    _exe(bin_ / "sudo", '#!/bin/bash\nshift 2\nexec "$@"\n')
    _exe(bin_ / "curl", f'''#!/bin/bash
out=""; url=""
while [ $# -gt 0 ]; do case "$1" in -o) out="$2"; shift 2 ;; --proto|--max-time) shift 2 ;; -*) shift ;; *) url="$1"; shift ;; esac; done
case "$url" in */latest) echo '{{"tag_name": "v{released}"}}'; exit 0 ;; esac
f="{rel}/$(basename "$url")"; [ -f "$f" ] || exit 22
cp "$f" "$out"
''')
    return home, here, dict(os.environ, PATH=f"{bin_}:{os.environ['PATH']}")


def _run(here, env):
    return subprocess.run(["bash", str(here / "update.sh")], env=env, capture_output=True, text=True, timeout=60)


def _git(here, *args):
    subprocess.run(["git", "-c", "user.name=t", "-c", "user.email=t@t", *args], cwd=here, check=True, capture_output=True)


@pytest.mark.parametrize("released", ["1.0", "1.1"])
def test_the_release_is_installed_also_under_the_same_version(tmp_path, released):
    home, here, env = _setup(tmp_path, released=released)
    r = _run(here, env)
    assert r.returncode == 0, r.stdout + r.stderr
    assert "INSTALLED new KOHAI_KIND=org" in r.stdout
    assert (home / "kohai.old" / "which").read_text() == "old"


def test_an_older_release_and_a_wrong_hash_change_nothing(tmp_path):
    for i, kw in enumerate(({"installed": "1.10", "released": "1.9"}, {"bad_sum": True})):
        home, here, env = _setup(tmp_path / str(i), **kw)
        r = _run(here, env)
        assert r.returncode == 1 and "INSTALLED" not in r.stdout
        assert (here / "which").read_text() == "old" and not (home / "kohai.old").exists()


def test_a_git_clone_takes_the_release_and_uncommitted_work_stops_it(tmp_path):
    home, here, env = _setup(tmp_path)
    _git(here, "init", "-q")
    _git(here, "add", "-A")
    _git(here, "commit", "-qm", "x")
    (here / "which").write_text("mine")
    r = _run(here, env)
    assert r.returncode == 1 and "local changes" in r.stderr and (here / "which").read_text() == "mine"
    _git(here, "commit", "-qam", "y")
    r = _run(here, env)
    assert r.returncode == 0 and "INSTALLED new" in r.stdout, r.stdout + r.stderr
    assert (home / "kohai.git-copy.old" / "which").read_text() == "mine"


def test_a_release_without_make_release_and_a_binary_mode_sum_still_install(tmp_path):
    home, here, env = _setup(tmp_path, star=True)
    r = _run(here, env)
    assert r.returncode == 0 and "INSTALLED new" in r.stdout, r.stdout + r.stderr


def test_a_failed_install_keeps_the_folder_that_worked_for_the_next_try(tmp_path):
    home, here, env = _setup(tmp_path, install_ok=False)
    r = _run(here, env)
    assert r.returncode == 1 and (home / "kohai.old" / "which").read_text() == "old"
    assert (here / ".install-failed").exists()
    for f in ("update.sh", "ui.sh"):  # the stand-in release has no real update.sh
        _exe(here / f, (ROOT / f).read_text())
    (here / "app").mkdir(exist_ok=True)
    (here / "app" / "version.py").write_text('VERSION = "1.0"\n')
    r = _run(here, env)
    assert r.returncode == 1
    assert (home / "kohai.old" / "which").read_text() == "old", "the last working folder must survive a second try"
    assert (home / "kohai.failed" / "which").read_text() == "new"


def test_files_git_does_not_know_stop_the_update(tmp_path):
    home, here, env = _setup(tmp_path)
    _git(here, "init", "-q")
    _git(here, "add", "-A")
    _git(here, "commit", "-qm", "x")
    (here / "docker-compose.override.yml").write_text("mine")
    r = _run(here, env)
    assert r.returncode == 1 and "local changes" in r.stderr and (here / "docker-compose.override.yml").exists()
