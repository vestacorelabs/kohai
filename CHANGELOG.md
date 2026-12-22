# Changelog

## 1.0

The first release: the server, the site, the setup wizard, the public network and the
Android app.

### Highlights

**New**
- A knowledge system for teams in any field, on the organization's own server
- Guides with a photo for each step, issues with the fix, questions with answers, files
- Onboarding paths by job and by unit, with a mentor, and practice sets
- Search by words and by meaning, with a language model that runs on the server
- QR stickers for equipment, printed from the site or from the app
- Hebrew and English, right to left and left to right, in every screen and email
- An Android app with everything a person needs day to day, and the management pages

### Knowledge

- Guides written as plain text with key words, with a live preview while writing
- Up to 4 photos for each step, videos converted on the server, YouTube links
- A Word file turns into a draft guide; PDFs open in a viewer inside the page
- Questions with votes, comments and the answer that worked
- Posts for the whole organization, one unit or chosen units
- Tags and categories; a tag or a category on a post opens the list filtered by it
- A content check that warns before a password, a key, an ID or a card number goes out
- Searches that found nothing are listed for the editors and managers
- Content packs by job: field technician, Linux administration, network technician,
  SOC tier 1 and support tier 1

### Onboarding and practice

- Stages the organization sets, each with its days and a goal
- Reading, notes, tools and hands-on tasks the mentor approves, with a photo
- A path for the organization, by job and by unit, chosen in that order
- Practice sets with eleven kinds of items; the right answers stay on the server
- A daily review, and where each person stands by field

### The organization

- Units, areas, 156 built-in jobs and the organization's own
- Four permission roles with a scope; one primary admin manages the other admins
- A readiness list for the rollout, and the use of the last 30 days
- Emails for every event, in both languages, with a preview page
- Each person chooses what others see about them, and can download or delete their data
- An accessibility menu, following Israeli Standard 5568 (WCAG 2.0 AA)

### Security

- Argon2id passwords, two-step sign-in by email or an authenticator app, lockout per account and per address
- Every save checked on the server against the person's roles and units
- A signed activity log with the person's id on each line, and a copy to syslog
- HTTPS with a hybrid post-quantum key exchange, and the organization's own certificate
- A container that runs read-only, without root and without capabilities, with limits on memory and processors

### The public network

- A Kohai server of its own, where people from different organizations share by field
- Linking the two accounts through the browser only; the servers never talk
- A member's name choice (full, first name and a letter, or none) and posts without a
  name are applied by the server: other members never receive the name behind them

### Install and the terminal

- A setup guide with pictures, in 9 steps, from an empty server to the first coworker who finds an answer
- One installer for Ubuntu with Docker, and a setup wizard in the browser
- The `kohai` command: status, backups, name, port, certificate, proxy, updates
- Files for nginx and Nginx Proxy Manager, with the same certificate
- A free public certificate from Let's Encrypt, renewed by itself, for a server opened from the internet:
  `--cert-public` at install, or `kohai cert public`. The install checks the DNS record and the two ports
- Backups by schedule, encrypted with the organization's password, and restore
- Updates from GitHub releases, checked against `SHA256SUMS`; checking for them is off until a system administrator turns it on

### Speed and size

- The page's script and styles are files named by their contents: the browser keeps them,
  and moving between pages downloads a few kilobytes
- The server compresses those files once and keeps the result, not again for every visitor
- The Android app is about 9 MB, for ARM phones and tablets
