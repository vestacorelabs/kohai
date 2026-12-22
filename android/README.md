# Kohai for Android

How to install and use the app is in [docs/android.md](../docs/android.md). This page is how it works and how it is built.

A native Kotlin app (Jetpack Compose) for an organization's Kohai server, and for a public network server. It talks to the server over the same routes as the site ([API.md](API.md)), and says what the site says: its texts come from the site's own (`SiteText.kt`, made by `tools/gen_site_text.py`).

## What it does

| Area | What it does | Where |
|---|---|---|
| Connecting | The server found on the network (mDNS, `_kohai._tcp`), a QR code from the site, or a `kohai://` link from "Open in the app". HTTPS only. A certificate the phone does not know is accepted once its fingerprint matches, and from then on only that one | `Connect.kt`, `Net.kt` |
| Sign-in | User name or email and password, the code of two-step sign-in (by email or from an authenticator app, which is also turned on here), and a new password after a temporary one | `App.kt`, `Account.kt` |
| Home and posts | Search, categories or fields, posts of every kind, answers, comments, votes, the answer that worked, edit, delete and the recycle bin. A tag opens the list filtered by it | `Screens.kt`, `PostEdit.kt` |
| Writing | A guide (each line a step), a question or an issue, photos for steps from the camera or the gallery, tags | `Screens.kt`, `Media.kt`, `Tags.kt` |
| Onboarding | The person's path by the organization's stages, every way to close an item, the mentor's approvals and the manager's view; paths by job and unit for editors | `Onboard.kt`, `Paths.kt` |
| Practice | The daily review, practice sets by category, results, and building practice sets with all eleven kinds of items | `Learn.kt`, `DrillEdit.kt` |
| People and units | Adding and editing people, roles and their scope, mentors, blocking and temporary passwords; the tree of units and areas | `People.kt` |
| QR stickers | The site's sticker, printed through Android's print window, to a Bluetooth label printer, or shared as a picture | `Sticker.kt`, `BtPrint.kt` |
| The rest of the settings | Organization settings the app has no screen for open in a window of the site, with the app's connection and certificate | `SiteWindow.kt` |
| Notifications | From the organization's server only (`/api/notes`), with no Google service: every 15 seconds while the app is open, and through WorkManager in the background, at most every 15 minutes. Two channels: activity on my posts, and onboarding | `Notes.kt` |
| Offline | The last data and the photos of what was opened (up to 60 MB) stay on the phone. A post written offline waits and goes out with the connection; one the server refused shows on the home screen with the reason | `Repo.kt` |
| Language and look | The account's language: Hebrew right to left, English left to right, switched at once. The site's four looks, light and dark, and its fonts (IBM Plex Sans Hebrew, Heebo, Doto, under the OFL) | `Strings.kt`, `Theme.kt` |

## The navigation

The bottom bar holds Home, Onboarding, Saved and Profile. The side menu holds only what the bar does not: Practice, the management pages, My settings, About and Sign out. Every page from the menu opens in the same frame, with the same bars. The back button closes the menu first, then goes back through the pages, and asks before it closes the app.

## For MDM

The app reads three managed configuration values: `server_url`, `cert_sha256` and `lock_server`. With `lock_server` set, the server cannot be changed in the app.

## Building

| Item | Details |
|---|---|
| Android | 8 or newer (minSdk 26), target 36 |
| Application id | `org.vestacorelabs.kohai` |
| Libraries | Compose, WorkManager, and ZXing for QR codes. The server is reached with `HttpURLConnection` and `org.json`, with no other library |
| Tools | Gradle 8.14.3 (the version GitHub Actions uses), JDK 17 or newer, `sdk.dir` in `local.properties` |

```bash
cd android               # from the top of the repository
gradle assembleDebug     # the test build: not shrunk, signed with the debug key (about 28 MB)
```

The app is built for ARM phones and tablets (`arm64-v8a`, `armeabi-v7a`).

GitHub Actions (`.github/workflows/android.yml`) builds the app and signs it with the four `ANDROID_*` secrets, as in Armonico: on every push that changes `android/` or `app/version.py`, by hand (Actions, android, Run workflow), and when a release is published. Each signed run attaches the APK and its SHA-256 to the release of this version as `kohai-android-X.Y.apk`, in place of the one there. A push before the release exists leaves it to the run that starts when the release is published. The APK also stays in the run for 30 days. The signing key is never in the repository. `tools/set-github-secrets.sh` (WSL) does it all: makes the key with a random password, sets the four secrets with gh, and keeps the key and its password in Windows, under Documents.

`tools/` has the script that makes `SiteText.kt` from a running server's texts, and Robolectric screenshots of the screens (`tools/shots/`).

## Not in this version

The "wide" and "top band" sticker layouts (on the site), and a Google Play listing. Printing over Bluetooth and through the print window has not been tried with a real printer yet.
