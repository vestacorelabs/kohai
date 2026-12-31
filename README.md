<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/logo-dark.svg">
    <img src="docs/images/logo-light.svg" alt="Kohai, Fixed it? Forward it." width="520">
  </picture>
</p>

<p align="center">Still in development, and close to a stable version. As in any project there may be bugs: please <a href="https://github.com/vestacorelabs/kohai/issues">report</a> the ones you find.</p>

---

# Kohai

**One person solves it. Everyone gets the guide.**

Kohai is a knowledge system for teams in any field. The people who solved something write it down once: a guide with a photo for each step, an issue with the fix that worked, a question with its answers, a file. The next person finds it by searching, by scanning a QR sticker on the equipment, or by following an onboarding path that walks a new hire through the first day, week and month, with practice along the way.

It runs on the organization's own server, in English and Hebrew, and comes in three forms:

| Form | What it is | How to get it |
|---|---|---|
| Organization server | The team's knowledge, onboarding and practice, on a Linux machine with Docker. The site works in any browser, on a phone too | `sudo ./install.sh`, see [Quick start](#quick-start) |
| Public network server | A separate server where people from different organizations share guides and fixes with nothing confidential in them. Optional | `sudo ./install.sh --public`, see [The public network](docs/public-network.md) |
| Android app | Everything a person needs day to day, and the management pages, in a native app | From the organization's own server, at `/app`, see [Android](docs/android.md) |

<p align="center">
  <img src="docs/images/home-desktop.png" alt="The home page on a computer" width="85%">
</p>

<p align="center">
  <img src="docs/images/home-phone-dark.png" alt="The home page on a phone, dark theme" width="35%">
</p>

## What it does

**Guides, issues, questions and files.** A guide is written as plain text with key words (`Step 1:`, `Caution:`, `Tip:`, `Result:`), and shows a live preview while it is written. Each step can carry up to 4 photos. A question gets answers, votes and the answer that worked. Word files turn into a draft guide, and PDFs open in a viewer inside the page.

**Search by words and by meaning.** The search box finds posts by their words, and, with the language model the installer downloads, by what they mean. While someone writes, posts that may already say the same thing are shown. Searches that found nothing are listed for the editors and managers, so they know which guide is missing.

**Onboarding.** A path for the organization, and paths by job or by unit: reading, notes, tools, tasks a mentor approves, and practice sets as items. The manager starts it, picks a mentor, and sees who is stuck.

**Practice.** Tests, walk-throughs and hands-on checklists in every category, with eleven kinds of items. The right answers stay on the server. A daily review brings back what is close to being forgotten.

**QR stickers.** A sticker for any piece of equipment, with the organization's logo. Scanning it opens the guide, in the app or in the browser. It prints from the site or straight to a Bluetooth label printer from the app (not tried with a real label printer so far).

**Content packs.** Ready guides, practice and onboarding by job (field technician, Linux administration, network technician, SOC tier 1, support tier 1). Once loaded, they are ordinary posts the organization edits.

**Units, roles and visibility.** A tree of units, four permission roles with a scope, and posts for the whole organization, one unit or chosen units. Every save is checked on the server against the person's roles.

**Privacy and accessibility.** Each person chooses what others see about them. The content check warns before a password, a key, an ID number, a card number or a public address goes out in a post. The site follows Israeli Standard 5568 (WCAG 2.0 AA), with its own accessibility menu.

## How it works

```
  Browsers and phones (the site, the Android app, QR stickers)
                │  HTTPS, port 8443 (or 443 through a proxy)
                ▼
┌───────────────────── Linux machine with Docker ─────────────────────┐
│  server     FastAPI · SQLite · files, photos and videos in /data    │
│             language model for search by meaning, on the CPU        │
│  kohai      the command on the machine: status, backups, updates    │
└─────────────────────────────────┬───────────────────────────────────┘
                                  │ SMTP or Microsoft Graph (optional)
                                  ▼
                       The organization's mail server
```

A public network server is the same install with `--public`. The organization's server and the public one never talk to each other: a person links the two accounts in the browser, and moves between them with one button.

## Quick start

First time? The [Setup Guide](docs/setup-guide.pdf) (PDF, 24 pages) goes through all of it in 9 steps, with pictures: from an empty server to the first guides, the stickers, the people and the phones.

On Ubuntu 22.04 or 24.04, as a user with `sudo`:

```bash
git clone https://github.com/vestacorelabs/kohai.git ~/kohai
cd ~/kohai
sudo ./install.sh
```

The installer adds Docker from Docker's own repository when it is missing, builds the image, makes a local HTTPS certificate and downloads the language model. At the end it prints the address (port 8443) and a setup code.

Open the address in a browser, with the `https://` it starts with. A short setup wizard, locked behind that code, asks for the organization's name, the first administrator, and optionally the mail server and the organization's certificate. Details in [docs/installation.md](docs/installation.md).

Then check that it runs:

```bash
kohai version
kohai status
kohai check
```

To try it with a sample organization, people and posts, install with `sudo ./install.sh --demo`. A public network can run on the same machine, from its own folder `~/kohai-public` on port 8453: see [The public network](docs/public-network.md#next-to-an-organization-on-the-same-machine). With no git on the machine, the release ZIP works the same way: see [Installation](docs/installation.md).

After the install, everything on the machine goes through the one `kohai` command: `kohai help` lists all of it, and [Terminal commands](docs/commands.md) explains each.

## Updating

```bash
sudo kohai update
```

It downloads the newest GitHub release, checks it against its `SHA256SUMS` and installs it, also when the version number is the same. The data and the settings stay, and a backup is taken first. More in [Installation](docs/installation.md#updating).

## Documentation

| Guide | Contents |
|---|---|
| [Setup Guide (PDF)](docs/setup-guide.pdf) | The whole setup step by step, with pictures and a check after each step |
| [Installation](docs/installation.md) | Requirements, the install from git or from the ZIP, the setup wizard, the first steps in the organization, a network with no internet, updating, starting over, removing and what stays after it |
| [Terminal commands](docs/commands.md) | The `kohai` command, the installer's options, backups, settings in `.env` |
| [Proxy and certificates](docs/proxy-and-certificates.md) | The local certificate and its root, the organization's own certificate, nginx and Nginx Proxy Manager |
| [Organization settings](docs/settings.md) | Every section of the settings page, and the pictures in emails |
| [The public network](docs/public-network.md) | What it is, setting one up alone or next to an organization (`~/kohai-public`), updating it, linking accounts |
| [Android](docs/android.md) | The app: install, connecting to the server, saved passwords, what it has, MDM. How it is built: [android/](android/README.md) |
| [Questions and pitfalls](docs/faq.md) | Common questions, and the mistakes that break a setup |
| [Sources](docs/sources.md) | The credits page, and the models, fonts, icons and libraries that come with Kohai, with their licenses |

## Tests

The server's tests need the Python packages in `requirements.txt`, pytest, and no running server. They make a temporary data folder of their own. From the `kohai` folder:

```bash
python3 -m venv ~/kohai-venv
~/kohai-venv/bin/pip install -r requirements.txt
~/kohai-venv/bin/pip install pytest
~/kohai-venv/bin/python -m pytest -q tests
```

The browser tests in `tests/e2e/` run against a running server with the sample organization (`--demo`), with Playwright and Chromium:

```bash
python3 tests/e2e/crawl.py https://HOST:8443 USER PASSWORD     # clicks every button on every screen
python3 tests/e2e/xss.py https://HOST:8443 ADMIN_PASSWORD       # script in every text field
```

## About

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/about-dark.svg">
    <img src="docs/images/about-light.svg" alt="Kohai today. Senpai tomorrow." width="300">
  </picture>
</p>

Kohai is built and maintained at Vesta Core Labs, with some help from AI tools. *Kōhai* (後輩) is Japanese for the junior who joined later and learns from the *senpai* (先輩) who came before: someone new to a team, or new to a task, finds what the people before them wrote down.

A public network server is not run by Vesta Core Labs or by any organization. Anyone can set one up with this same install. There can be several, each about its own subjects, or one shared by many, and nobody enforces either way: each organization chooses which public server, if any, its people can reach.

Bugs and questions are welcome in [Issues](https://github.com/vestacorelabs/kohai/issues). The most useful report includes the output of `kohai check`, the end of `kohai logs` (the logs hold the setup code and the first temporary password: `kohai logs | grep -viE "password|setup code"` leaves them out), and what was on the screen at the time.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/vcl-dark.png">
  <img src="docs/images/vcl-light.png" alt="Vesta Core Labs" height="44">
</picture>

## Security

Security problems go to the private channel described in [SECURITY.md](SECURITY.md), not to a public issue. That file also says what the server defends and what it leaves to the organization.

## License

[GNU Affero General Public License v3.0](LICENSE). You may use, run, study, change and share Kohai. Anyone who runs a changed version and lets other people use it over a network must offer those people the full source of that version, the changes included, under the same license. The running system links to its source from About; keep that link pointing at the source of the version you run.

It ships with work by other people, under their own licenses, and those licenses travel with any copy of this repository. [NOTICE](NOTICE) lists all of it: the fonts, the icons, the PDF viewer, the list of common passwords, and the language models the installer downloads. The same list opens from About, "Credits and licenses", on the site and in the app ([sources.md](docs/sources.md)).
