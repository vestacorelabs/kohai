# Android

The Kohai app is a native Android app for the organization's own server, and for a public network server. It has what a person needs day to day (search, posts, writing with the camera, onboarding, practice, saved posts, notifications) and the management pages (people, units, onboarding paths, practice sets, QR stickers). The rare organization settings open inside the app in a window of the site, with the app's own connection.

How it is built is in [android/README.md](../android/README.md), in this repository.

## What it needs

| Item | Details |
|---|---|
| Phone | Android 8 or newer |
| Server | A Kohai server over HTTPS. The local certificate works: the app trusts it by its fingerprint |
| Network | The server's address from the phone. Phones on the same network as the server find it by themselves |

There is no Google Play listing and no iPhone app. On an iPhone, the site in the browser works, and "Add to Home Screen" gives it an icon.

## The app on the server

The install takes the newest signed app of its version from the GitHub release and checks its SHA-256, so `sudo ./install.sh` or `sudo kohai update` is enough to get it. The `/app` page of the site then offers the download and the welcome email links to it, with nothing to upload. For a machine with no internet, the package that `make-offline.sh` builds already holds the app. To serve a different build, for example one signed by the organization:

```bash
sudo kohai app ~/kohai.apk
```

That file is kept in `/var/lib/kohai/app/kohai.apk` and is served in place of the one from the release, also after updates. To go back to the app from the release, delete it:

```bash
sudo rm /var/lib/kohai/app/kohai.apk
```

Each GitHub release also carries the app signed with the project's key, as `kohai-android-X.Y.apk`, with its SHA-256 beside it. GitHub builds it and replaces it there by itself when the app's code changes.

An app signed with a different key does not install over the one on the phone. Android refuses the update, so the old app has to be removed first, and its saved data goes with it.

## Installing and connecting

1. On the phone, open the site's `/app` page (or the link in the welcome email) and download the app. Android asks once to allow installing from the browser.
2. Open the app. It looks for Kohai servers on the network and lists the ones it finds. Otherwise:
   - on the `/app` page, press "Open in the app", or
   - on a computer, open My settings, "Connect the app on a phone", and scan the code with the app.
   A code that arrived as a picture on the same phone is read with "Scan from a gallery picture".
   Either way the address and the certificate's fingerprint come together, with nothing to type.
   An address typed without a port is tried on 8443 (an organization), then on 8453 (a public network on the same machine), then on 443.
3. Sign in with the user name or email and the password. With two-step sign-in, the code comes by email or from an authenticator app.
4. A temporary password is replaced in the app, on the first sign-in.

The app is not counted in the limit of open pages per person.

## What it has

| Area | What the app does |
|---|---|
| Home | Search, categories (fields on a public network), the list of posts, pull to refresh. A tag on a post opens the list filtered by it |
| Posts | Guides with photos for each step, questions with answers and the answer that worked, issues with the fix, files, links, comments, votes, "This solved it", edit and delete |
| Writing | A guide, a question or an issue, the category, who reads it, photos from the camera or the gallery, tags |
| Onboarding | The person's path by the organization's stages, every way to close an item, the mentor's approvals, and the manager's view. The next guide opens as an active one: a guess before reading, the next step guessed on the way, and questions after it with how sure the person is. My skills in 4 steps, and mistakes worth another look |
| For the mentor | What to check today: mistakes made as certain, who is ready for the next stage, what the group misses, and the checklist before a new person's first day |
| Trash | On the overview, for whoever edits everything: what was deleted, by whom, how many days it stays, and Restore |
| Practice | The daily review, practice sets by category, results, and building practice sets |
| QR stickers | The sticker as on the site, printed through Android's print window, straight to a Bluetooth label printer, or shared as a picture |
| Notifications | From the organization's server only, with no Google service: every 15 seconds while the app is open, and in the background at most every 15 minutes |
| Offline | The last data and the photos of what was opened (up to 60 MB) stay on the phone. A post written offline goes out when there is a connection |
| The connection | TLS 1.3 with a post-quantum key exchange only (X25519MLKEM768), through the Conscrypt library inside the app, so it does not depend on the phone's Android version. A server or proxy without it is refused |
| On the phone's storage | The last data, posts waiting for a connection, the photos and the sign-in are encrypted (AES-256-GCM) with a key the phone keeps in its security chip (Android Keystore, StrongBox where the phone has one). The key cannot be copied off the phone. A phone where the Keystore does not work keeps all of it in memory only: nothing is written, and the person signs in again after the app closes. A file opened in another app or a video for the player has to stay readable, so it sits in the cache and is deleted at sign-out, and after a day otherwise |
| Two accounts | Moving between the organization account and the linked public account, from the profile or the side menu, with no sign-in each time. See [The public account](#the-public-account) |
| Accessibility | Text size, contrast, spacing, a plain font and reduced motion, kept in the account like on the site. The phone's own "remove animations" counts too |
| Language and look | The account's language (Hebrew right to left, English left to right) and look, the same as on the site. Before signing in, a button at the top of the connect, sign-in and sign-up screens switches the language |
| On a public network | The side menu lists the network's fields, and each opens the home list filtered by it. System admins also see People, Activity log and Network settings. A post can go out without a name, and the profile sets whether that is the default for posts and answers |

## The public account

When the organization's settings hold the address of a public network ([public-network.md](public-network.md)), the profile and the side menu offer it in the app too:

1. In the profile, press "Link a public account", then "Continue to the public network".
2. Sign in to the public network, or sign up, with a personal email.
3. Confirm the link. The app goes back to the organization.

After that, "Switch to the public account" and "Back to the organization" move between the two. The phone keeps both sign-ins, and the content of each account in a place of its own. The two servers never talk to each other.

- The app shows notifications of the account that is open.
- The public sign-in belongs to the organization account it was linked from. Someone else who signs in on the same phone does not get it.
- Signing out of the organization signs the phone out of the public account too.
- A scanned sticker or a link of the other account opens in that account.
- With `lock_server` (below) the app stays on the organization's server, and the public account is not offered.

## Saved passwords

The sign-in fields are marked for Android's autofill, so the phone's password manager (for example Google Password Manager) offers to save the user name and password after signing in, and fills them in next time. The same goes for the field of a new password, on the first sign-in and in My settings. When the sign-in screen opens, the phone offers the passwords already saved for the app, and picking one signs in at once.

This works for passwords saved from the app. A password saved in the browser for the site is not offered in the app. Sharing passwords between a site and an app needs a Digital Asset Links file (`/.well-known/assetlinks.json`) on the site's domain, over HTTPS, and the app has to point to that domain. A Kohai server on an internal name has no such domain, so the app and the browser keep their passwords apart.

## For organizations with MDM

An organization that installs apps through MDM sets three values in the app's managed configuration:

| Key | Value |
|---|---|
| `server_url` | The server's address, for example `https://kb.example.com` |
| `cert_sha256` | The certificate's SHA-256 fingerprint, from `kohai address` |
| `lock_server` | `true`, so people cannot point the app at another server |

The same values, ready to copy, are in Settings, "The app on the organization's phones".

## Troubleshooting

| What happens | What to do |
|---|---|
| The app does not find the server | The phone and the server are on different networks, or mDNS is blocked. Use "Open in the app" on the `/app` page, or scan the code from My settings |
| The app asks about the certificate | The server got a new certificate. Compare the fingerprint the app shows with `kohai address`, then accept it |
| No notifications in the background | Android's battery saving stops background work for some apps. Allow the app to run in the background in the phone's settings |
| "The Kohai server at this address is an older version" | The server needs `sudo kohai update` |
