# Tools for developing the app

- `site_i18n.py` and `gen_site_text.py` make `SiteText.kt` from the site's own texts, so the app says exactly what the site says.
  Run a local server, then:
  `python3 site_i18n.py "<prefixes>" /tmp/i18n.json && python3 gen_site_text.py /tmp/i18n.json ../app/src/main/java/org/vestacorelabs/kohai/SiteText.kt`
  The prefixes in use are listed in `prefixes.txt`, which can be given as `@prefixes.txt`. A third argument is the server's address.
- `mk_prefixes.py` builds `prefixes.txt` again from the keys that are already in `SiteText.kt`. Run it when the list and the file do not match:
  `python3 site_i18n.py "*" /tmp/all.json http://127.0.0.1:8611/ && python3 mk_prefixes.py /tmp/all.json ../app/src/main/java/org/vestacorelabs/kohai/SiteText.kt prefixes.txt`
- `gen_pub_text.py` makes `PubText.kt`: the words of a public network where they differ from an organization's. It takes all the texts of an organization's site and of a public site (`site_i18n.py "*"` against each).
- `shots/` draws the screens with Robolectric (`Shots.kt`) and checks saving against a real server (`Flow.kt`). They run from a copy of the project, not from inside this folder.
  - The paths are set in `shots/env.sh` and can be changed in the environment: `KOHAI_APP`, `KOHAI_WORK` (`/tmp/kohai-shots` by default), `ANDROID_SDK`.
  - First save the state of a running server: `python3 shots/state.py http://localhost:8612 USER PASSWORD /tmp/kohai-shots pubdana`
  - Then draw: `shots/shots.sh "pubdana:Main:home,pubdana:Main:me" he material:light`. The pictures are in `/tmp/kohai-shots/shots`, and next to each picture a `.txt` file holds every text the screen shows.
  - With `SHOT_TAP="@s.rev.old|@s.bn.change"` the texts (or `@` keys of texts) are pressed in that order before each picture, so a part that opens on a press can be drawn. A text that is not on the screen is skipped.
  - With `SHOT_SERVER=https://127.0.0.1:8613` the app signs in to a live server as the spec's person (password `Demo-Pass-2026`, or `-PshotsPass`), so pages that load from the server (the log, content packs, practice, emails) are drawn with real answers. The server must answer over HTTPS, and its certificate's SHA-256 fingerprint (`AA:BB:...`) goes in `fp.txt` next to the state files.
  - `shots/check_table.py SERVER` runs the app's content check (`Check.kt`, through `CheckTable.kt`) and the site's `scan()` on the texts of `check_texts.json`, each as an organization post and as a public one, and prints where they differ. Add a text to the list whenever a rule changes on either side.
  - With `SHOT_END=1` each screen is drawn again scrolled to its end (`NAME-end.png`). The scroll is the screen's own scroll action, and every picture starts from a fresh screen, so one look does not start where the look before it stopped.
  - `shots/measure.py /tmp/kohai-shots/shots` reads the pictures: a line right under another line, and empty room after the last thing on a screen.
  - `shots/site_texts.py BASE USER OUT he,en material:light home,me,...` saves the same for the site (Playwright), and `shots/compare.py APP_SHOTS SITE_TEXTS USER LANG LOOK [detail]` puts the texts of each app screen next to the same page of the site and prints what only one of them says.
  - `shots/flow.sh https://127.0.0.1:8614` runs the app's own saves against a live server (`Flow.kt`: taps on the real screens, then what the server kept). The tests write, so the server gets fresh demo data of its own (`tests/e2e/prep.py Demo-Pass-2026`), over HTTPS, with its fingerprint in `fp.txt` next to the state files.
  - One state file per run (an organization's server and a public one in separate runs).
- `assets/jobs.json` in the app is a copy of the server's `web/jobs.json`. When the list changes on the server, copy it again.
