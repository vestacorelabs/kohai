# Security

## Reporting a problem

Report a security problem privately, not as a public issue.

Use GitHub's private reporting on this repository: **Security → Report a vulnerability**.
That opens a channel only the maintainer can see.

A first answer usually comes within a week. A confirmed problem is fixed, released and
credited to whoever reported it, unless they ask to stay unnamed.

Nothing here is a bug bounty. There is no payment, and there is no legal threat either:
a report made in good faith, without reaching into anyone else's installation, is welcome.

## What this project is

Kohai runs on an organization's own server, inside its network, and holds the
organization's internal knowledge. It can face the internet behind a proxy with the
organization's certificate, and its defenses are built for that, but how it is exposed,
who may reach it, and how the machine under it is kept are the organization's decisions.

## Known limits

These are choices of the design, not oversights.

- **The local certificate.** Until the organization installs its own certificate, the
  server's certificate is signed by a root made on the machine. Computers have to trust
  that root once, and phones with the app trust the certificate by its fingerprint.
  Teaching people to click through a browser warning instead defeats it.
- **Administrators see a lot.** A system administrator manages people, roles and settings,
  and can restore a backup over the current data. The activity log records what they do,
  and the primary admin is the only one who manages other system administrators.
- **Email carries temporary passwords and sign-in codes.** Whoever can read a person's
  mailbox can sign in as them until the password is changed. The temporary password
  expires after 72 hours.
- **The update check.** When it is turned on, the server reads a status file from GitHub.
  It sends nothing about the organization, but the request itself shows that a Kohai
  server exists at that address.
- **The Mailpit test inbox** (`--demo` only) holds every email the system sends, behind a
  password. It is for trying Kohai out, not for an organization.

## What it defends

**Sign-in.** Passwords are hashed with Argon2id (19 MiB, 2 passes). Every stored password
follows the minimum length and is checked against a list of common passwords. The user name
inside the password is allowed. The lockout counts per account and per address, and five times
the limit from every address locks the account itself. Error messages do not say whether an
account exists. Two-step sign-in is the organization's choice, and always on for administrators once the mail
server has delivered an email: a 6-digit code by email (10 minutes, 5 tries,
3 codes in 15 minutes) or an authenticator app (TOTP).

**Sessions.** A random token, stored hashed, in an `HttpOnly`, `SameSite=Strict` cookie with
the `__Host-` prefix over HTTPS. Every request that changes something needs a custom header,
so a form on another site cannot send one. A new password ends the person's other sessions.
Without "Stay signed in" the session ends after 2 hours without activity.

**Every save.** The server checks each change against the person's roles and the units they
cover, works out exactly what changed, and refuses the rest. Posts for a unit never leave
it. Author names and log lines are set by the server. Free text is refused when it carries
HTML, script addresses or text-direction overrides, and fields the page puts into HTML are
accepted only in their expected shape.

**Files.** Pictures are re-encoded, which removes their location and camera data. Files are
typed by their content, and open only for people who can see the post they belong to.
Videos are converted with every metadata field removed.
A browser keeps a picture or a file only to show it again after the server confirms the person
may still see it, and signing out clears what it kept.

**The page.** A Content-Security-Policy, `X-Content-Type-Options`, `Referrer-Policy`,
frame protection, cross-origin isolation headers, and a Permissions-Policy that turns off
the camera, microphone, location and payment for the page. HSTS over HTTPS. A script element runs only when it comes from the server's own files or carries the one-time stamp of that answer, and no inline handler (`onclick=` and the rest) runs at all. The page's buttons carry `data-onclick=` instead, read by a small reader in the page that reaches only the page's own functions and state, never the network or code tools of the browser. A script element or a handler slipped into the page does not run.

**Behind a proxy.** The person's address is read from `X-Forwarded-For` only when the request
comes from an address the administrator listed, so the lockout cannot be dodged by sending
the header.

**The activity log.** Every line carries a keyed hash (HMAC-SHA-256) of the line before it, so
a changed or deleted line breaks the chain (`kohai verify`). The key is in `audit.key` next to
the database, never inside it and never in a backup, so editing the database alone cannot
produce lines that pass the check. When the retention removes old lines, it writes into the log
where the chain now starts, so lines removed from the start by hand are found too. A restore
keeps the running log in place of the backup's own. Whoever holds the machine's files also
holds the key: for that case, send a copy of every line to the organization's syslog
(`KOHAI_SYSLOG`, with `KOHAI_SYSLOG_PROTO=tls` so the lines cross the network encrypted). Each line
keeps the person's id next to the name, so a new name does not split their history.

**Secrets at rest.** The mail server password and the Microsoft 365 client secret are
encrypted with AES-256-GCM. The key stays on the machine and is never put in a backup.
Backups can be encrypted with a password of the organization's.

**Transport.** TLS 1.3 with a post-quantum key exchange only (X25519MLKEM768,
SecP256r1MLKEM768 or SecP384r1MLKEM1024); a client that offers only the classical exchange is
refused, unless the organization sets `KOHAI_TLS_CLASSIC=1`. The app brings its own TLS library
(Conscrypt) and offers X25519MLKEM768 alone. The image build stops on an OpenSSL older than 3.5.
If OpenSSL does not take the list of groups, the server writes it to its log and starts with
OpenSSL's own list, which also allows the classical exchange.

**The container.** The server runs as a user that is not root, on a read-only file system,
with every Linux capability dropped and `no-new-privileges`, and with limits on memory,
processors and processes. Python packages are installed
by their hashes, and the installer warns about a package with a known vulnerability.

**Updates.** A release is checked against the `SHA256SUMS` published with it before anything
in it runs, and a release with no checksum file is not installed. Both files come from the same
GitHub release, so by itself the check shows that the file arrived whole, not who made it. An
installation that carries the maintainer's key (`app/update_key.pem`) also checks the Ed25519
signature of `SHA256SUMS` (`SHA256SUMS.sig`) against the key it already has, and refuses a release
that is not signed with it.

**The Android app.** The server takes the app from the release only when it is signed with Kohai's
certificate (its SHA-256 is in `get-app.sh`); an APK signed with any other key is not offered.
Android checks the signature itself when it installs the app.

The code can
check the status file's two signatures (Ed25519 and ML-DSA-65) against `app/release_key.pub`,
but no release carries that key, so no installation checks signatures. Without a signature the
status file (`status.json` in this repository) only tells which version is the newest: it can
never turn a server off or ask for a license. Even a signed file can lock only an installation that
took a license key; one with no key is never locked from outside. The status check is off by default.
