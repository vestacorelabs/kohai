# Changelog

## 1.0

The first release. Kohai keeps a team's knowledge in one place: guides with
photos and video, solved issues, questions and answers, and onboarding paths.
It runs on the organization's own server, on the web and in the Android app.

### Highlights

**New**
- A knowledge system for teams in any field, on the organization's own server
- Guides with a photo for each step, issues with the fix, questions with answers, files
- Onboarding paths by job and by unit, with a mentor, and practice sets
- Search by words and by meaning, with a language model that runs on the server
- QR stickers for equipment, printed from the site or from the app
- Hebrew and English, right to left and left to right, in every screen and email
- An Android app with everything a person needs day to day, and the management pages

**Fixed**
- The pages run no inline scripts, so the browser blocks injected code
- The server's certificate authority signs only the server's own names
- Updates and the Android app are checked against a signature before install
- Emails link only to the server's own address, and sent codes are deleted

### Downloads

- kohai-v1.0.zip: the server
- kohai-android-1.0.apk: the Android app, with its SHA-256
- SHA256SUMS: checksums for all files

Installation: docs/installation.md
