# Contributing

## Before writing code

Open an issue first for anything beyond a fix. Kohai has a narrow shape, and a pull request that does not fit it is a waste of the work that went
into it. An issue costs a paragraph and settles that question early.

A bug report is welcome as it is. A security problem does not go in an issue: see
[SECURITY.md](SECURITY.md).

Contributions are licensed under AGPL-3.0, the same as the project.

## Running it from a checkout

The server's tests need the Python packages and nothing else. They make a temporary
data folder of their own:

    pip install -r requirements.txt
    pip install pytest httpx fonttools brotli
    python3 -m pytest -q tests

The whole run takes about two minutes.

The browser tests in `tests/e2e/` need a running server, Playwright and Chromium. A server
for them runs from the checkout, without Docker:

    KOHAI_DATA=/tmp/kohai-test python3 -m uvicorn app.main:app --port 8851
    python3 tests/e2e/crawl.py http://localhost:8851 USER PASSWORD

Everything else needs the real thing: Ubuntu with Docker, `sudo ./install.sh`, and a phone
for the app.

The Android app's source is in `android/` (Kotlin and Jetpack Compose). It builds with the
Android SDK and Gradle, from that folder:

    gradle assembleDebug

[android/README.md](android/README.md) has the rest. Its texts come from the site's own: after
a text changes on the site, `android/tools/` makes `SiteText.kt` again.

## What the code expects

**Every line a person reads has a Hebrew and an English version.** The texts live in the
`I18N` dictionaries in `client/`; the last assignment of a key wins. A translation reads as
the language people speak, not as the other language's word order.

**The site is built, not edited.** `web/index.html` comes from `client/template.html` and
the blocks in `client/build_server.py`. Change the source, then run
`python3 client/build_server.py`. Write handlers as usual (`onclick="go('home')"`): the build turns
them into `data-onclick=`, which `client/handlers.js` reads, since the page's policy refuses inline handlers.
A handler is a short call or assignment; it reaches the page's own functions and state only.

**Comments say why, not what.** The code is read by whoever has to change it a year later.

**The server decides.** Every save is checked on the server against the person's roles and
units. A check in the page is for the person's sake, never the only one.

**Free text stays text.** HTML, script addresses and direction overrides are refused when
text is saved, not cleaned when it is shown.

## Pull requests

One subject per pull request. Say what breaks and what it was tested against: a fresh
install, an update of an existing one, a phone, a proxy, or none of them, which is also an
answer.

Run the tests before pushing. `bash -n` on any shell script that changed.

## Releases

    ./make-release.sh

That writes `release/kohai-vX.Y.zip` (without `android/`: servers take the built app
from the release, with `get-app.sh`) and the `SHA256SUMS` beside it. Both go on a GitHub
release tagged `v` and the version in `app/version.py`. A zip of the whole repository works
as a release too, since the installer does not use `android/`. Without the checksum file,
installations refuse to update, by design.
