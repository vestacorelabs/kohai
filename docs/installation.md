# Installation

This page is the full reference. For a first setup, step by step and with pictures, there is the [Setup Guide](setup-guide.pdf) (PDF).

## Requirements

| Item | Details |
|---|---|
| System | Ubuntu 22.04 or 24.04, on a virtual machine (Proxmox, VMware, Hyper-V) or a physical server. The installer adds Docker from Docker's own repository when it is missing |
| CPU | 4 cores for an organization. amd64 and arm64 both work |
| Memory | 8 GB for an organization. With 3 GB or more the installer picks the stronger language model (bge-m3, about 570 MB), with less the small one (MiniLM, about 120 MB). The server's container may use up to 4 GB and 3 processors; `KOHAI_MEM_LIMIT` and `KOHAI_CPUS` in `.env` change that (see [commands.md](commands.md#settings-in-env)) |
| Storage | Room for Docker and the image, plus the photos, files and videos the organization uploads, and the backups |
| Name | A DNS name people open, for example `kb.example.com`, pointing to the machine. Without one the site opens by its address |
| Mail | An SMTP server, or Microsoft 365 through Graph, for new accounts, password resets, two-step sign-in codes and notifications. Until one is set, email waits in a queue on the server |
| Network | Internet access during the install, for Docker, the Python packages and the language model. To install without the model, see [Without the language model](#without-the-language-model). Behind a proxy, or a network that inspects HTTPS: the installer passes the machine's proxy settings (from the environment or `/etc/environment`) and its trusted certificates (`/etc/ssl/certs`) to the server, so install the organization's root certificate on the machine first (`update-ca-certificates`) |

### Ports

| Port | What | Open on the network |
|---|---|---|
| 8443 | The site, the app and the API, over HTTPS. `kohai port N` changes it | Yes |
| 443 | The same, when a proxy stands in front (see [proxy-and-certificates.md](proxy-and-certificates.md)) | On the proxy |
| 8453 | A public network installed next to an organization on the same machine | Yes |
| 8025 | The Mailpit test inbox, with `--demo` only, behind a password | Yes |
| 5353/UDP | mDNS: phones on the same network find the server by themselves | On the local network |

Outgoing, only when set: 587 or 465 to the mail server, 443 to Microsoft Graph, 514/UDP to the organization's syslog, and 443 to GitHub for the update check.

## Installing

From GitHub:

```bash
git clone https://github.com/vestacorelabs/kohai.git ~/kohai
cd ~/kohai
sudo ./install.sh
```

Or, on a machine without git, copy the release ZIP (`kohai-v1.0.zip` from the GitHub release) to your home folder, then:

```bash
cd ~
rm -rf ~/kohai
unzip -q ~/kohai-v1.0.zip -d ~
cd ~/kohai
sudo ./install.sh
```

The number in the name is the version, so for a newer release change it in the `unzip` line too. The ZIP holds one folder, `kohai`, so it always unzips to `~/kohai`.

Then check that it runs:

```bash
kohai version
kohai status
kohai check
```

Right after a new install, `kohai check` shows one red line, "no backup in the last 8 days", until the first backup exists. `sudo kohai backup` makes one now.

A public network goes in a folder of its own, also next to an organization on the same machine. `--public` alone asks the same short questions (the name, Let's Encrypt, the certificate); the rest is in the browser:

```bash
git clone https://github.com/vestacorelabs/kohai.git ~/kohai-public
cd ~/kohai-public && sudo ./install.sh --public
```

To update either one: `sudo kohai update` (or `sudo kohai-public update`), see [Updating](#updating).

A new installation starts with an empty organization. The installer:

1. installs Docker when it is missing, and `avahi-daemon` for the network announcement,
2. writes `.env` with the port, the data folder and the time zone, and keeps a copy in `/etc/kohai/kohai.env`,
3. asks for the certificate, one for the whole server: made here (a local root and a server certificate signed by it), or the organization's own from AD CS or another authority, uploaded in the setup wizard or in Settings (`kohai cert request` makes the request). A public network gets a free one from Let's Encrypt; without it, the same choice is there for tests on an inner network (see [proxy-and-certificates.md](proxy-and-certificates.md)),
4. downloads the language model for search by meaning, checked against a fixed SHA-256,
5. builds the image and starts the server,
6. links the `kohai` command into `/usr/local/bin`,
7. prints the address and a setup code.

The data lives in `/var/lib/kohai`, and backups go to `/var/backups/kohai` unless `--backup-dir` says otherwise. The folder `~/kohai` holds only the program, so it can be deleted and unzipped again at any time.

The installer writes what each step did to `/var/log/kohai-install.log`.

### For an organization, in one line

```bash
sudo ./install.sh --org "Field Team" --domain kb.example.com --cert kb.pem --key kb.key --backup-dir /mnt/nas/kohai
```

| Option | What it does |
|---|---|
| `--org "Name"` | Sets the organization up without the browser wizard, and prints the first administrator's temporary password |
| `--lang he` | The default language of a headless setup. English unless Hebrew is chosen |
| `--email ADDRESS` | The first administrator's email, in a headless setup |
| `--domain NAME` | The name people open. It goes into links, emails and the local certificate, and the server answers to it |
| `--cert FILE --key FILE` | The organization's own certificate (PEM), in place of the local one. The key is checked against the certificate |
| `--backup-dir FOLDER` | Where backups go, for example a NAS share mounted on the machine |
| `--port N` | The server's port, 8443 by default |
| `--demo` | The sample organization, with people, posts and a Mailpit inbox that catches every email. The content is in English, and in Hebrew with `--lang he`. It refuses to replace a system that already has people or posts, unless `--replace-data` is given |
| `--public` | A public network server instead of an organization (see [public-network.md](public-network.md)) |
| `--restore FILE` | Puts a backup back. The data that is there is backed up first |
| `--http` | Plain HTTP. For tests only |

The name, the port, the backup folder, the proxy and the certificate are kept for the next runs of the installer. The full list, with the proxy options, is in [commands.md](commands.md#the-installer).

### Without the language model

```bash
sudo KOHAI_MODEL=off ./install.sh
```

Search and written answers then work by words. The setting on the command line counts for that run only, so add it to `.env` too, or `kohai repair` and later updates download the model:

```bash
echo "KOHAI_MODEL=off" | sudo tee -a ~/kohai/.env
```

### A network with no internet

A machine with no way out to the internet cannot pull the Python image or download the language model, so the package is made on another machine that does have internet, and carried over.

On a machine with internet and Docker, in the unzipped folder:

```bash
cd ~/kohai
sudo ./make-offline.sh
```

It builds the server image, downloads both language models with the same SHA-256 checks as `install.sh`, and writes `~/kohai-server-offline.zip` (about 1.1 GB). The small model depends on the processor. If the isolated machine is ARM and the one making the package is not, run `sudo KOHAI_OFFLINE_ARCH=arm64 ./make-offline.sh`.

The isolated machine needs Docker before anything else. Docker's own guide has a section for this, "Install from a package": download the five `.deb` files for your Ubuntu release from `https://download.docker.com/linux/ubuntu/dists/` on the machine with internet, carry them over, and install them:

```bash
sudo dpkg -i ./containerd.io_*.deb ./docker-ce_*.deb ./docker-ce-cli_*.deb ./docker-buildx-plugin_*.deb ./docker-compose-plugin_*.deb
```

Then copy `kohai-server-offline.zip` to the home folder there and install as usual:

```bash
cd ~
rm -rf ~/kohai
unzip -q ~/kohai-server-offline.zip -d ~
cd ~/kohai
sudo ./install.sh
```

The installer loads the image from the package instead of building it, and copies the model from it. Two things differ from a normal install:

| What | Why | What to do |
|---|---|---|
| `! The network announcement (avahi) did not start` | `avahi-daemon` is installed from the internet | Give phones the address, or the QR code from "My settings" on the site |
| YouTube videos in posts do not play, and show their id instead of a title | They come from YouTube | Upload the video itself to the post |

To update, make a new offline package from the new ZIP and install it the same way. The data stays.

## The setup wizard

Open the address the installer printed. The first page is the setup wizard, locked behind the setup code. `kohai setup-code` prints the code again.

1. The setup code.
2. The organization's name, and the first administrator: user name, email and password. This person is the primary administrator, the only one who manages other system administrators. Whether this is an organization or a public network is already set by the install (`--public`), and the wizard says which.
3. The outgoing mail server, with a test button. Optional.
4. The organization's certificate. Optional, and it takes effect after the next restart.

The button at the top switches the wizard between English and Hebrew. There is no organization language: Kohai starts in English, and each person picks English or Hebrew in their own profile.

Until the wizard is done, nothing else answers. A visitor who reaches the address first cannot get in without the code. `--org`, `--demo` and `--reset-admin` set the system up without the browser, and then the wizard is off.

## The first steps in the organization

The overview page shows a readiness list to the system administrator: what is in place and what is still missing. In order:

1. **Mail.** Settings, Outgoing mail server: fill it in and send a test email.
2. **Security.** Settings, Sign-in and security: two-step sign-in, the minimum password length, the lockout and the sign-out after no activity.
3. **Backup.** Settings, Backup and restore: when, how many copies, and whether the files go in. Then "Back up now" once, and check that the file appeared. In the same card, a password for encrypted backups.
4. **Name.** `sudo kohai domain kb.example.com`, so links and QR stickers carry the name and not an address.
5. **Units, categories and jobs.** The tree of units, the fields the knowledge splits into, and the jobs the organization has.
6. **People.** Each person with a unit, a job and roles. The temporary password goes out by email.
7. **Content.** Five to ten guides for the things people ask about most, one onboarding path, and stickers for equipment that keeps breaking. A content pack or the sample content gives a start.
8. **The app.** The install takes the signed app from the GitHub release: the `/app` page and the welcome email offer it with nothing to upload.

## Updating

```bash
sudo kohai update
```

It downloads the newest GitHub release and installs it, whether the first install was from git or from the ZIP. It does so also when the version number is the same, because a release can be published again with fixes. The data and the settings stay, and the install takes a backup first.

A copy of the repository (git clone) is replaced by the release and set aside as `~/kohai.git-copy.old`. When it has changes that were not committed, the update stops and names them. To install a copy with your own changes, run `sudo ./install.sh` in it.

### From a ZIP, by hand

Copy the new ZIP to your home folder and run the same commands as the install, without options:

```bash
cd ~
rm -rf ~/kohai
unzip -q ~/kohai-v1.0.zip -d ~
cd ~/kohai
sudo ./install.sh
```

Then:

```bash
kohai version
kohai status
kohai check
```

Nothing is lost:

- The data in `/var/lib/kohai` and the backups are outside `~/kohai`, so `rm -rf ~/kohai` does not touch them.
- The settings come back from `/etc/kohai/kohai.env`. The installer says so: "The settings of the last install came back".
- The name, the port, the proxy, the backup folder and the certificate stay as they were. Do not add options to repeat them.
- Before the new version starts, the installer takes a backup ("A backup before the update").

At the end it prints "Updated to" and the new version, or, when the version did not change, "The settings were applied". A new install that finds the data of an earlier one keeps it and says so; to start empty, run purge first (`kohai purge` or `kohai-public purge`). The install also fetches the newest Android app from the release, so the app on the server stays current.

### The update check

Checking for updates is off until a system administrator turns it on: Settings, Updates and license, "Check for updates automatically". When it is on, the server reads a status file published on GitHub at startup and every 6 hours: one plain request, the same for everyone, with nothing about the organization in it. "Check now" in the same place checks once, by hand. When there is a newer version, system administrators see it on the home page and in that section.

```bash
sudo kohai update
```

It takes the newest GitHub release, checks its ZIP against the `SHA256SUMS` file beside it, keeps `.env`, replaces the folder (the previous one stays as `~/kohai.old`), and runs the install again, which takes a backup first. A release without `SHA256SUMS`, or with a hash that does not match, is refused.

`KOHAI_STATUS_CHECK=1` or `0` in `.env` turns the automatic check on or off regardless of the switch.

## Moving to another machine

```bash
sudo kohai backup                       # on the old machine
sudo ./install.sh --restore FILE.zip    # on the new one, in ~/kohai, after copying the file
```

The encryption keys stay on the machine that made them, so after a restore on a new machine, type the mail server password again in Settings.

## Starting over

### Empty the data, keep the setup

```bash
sudo kohai reinstall
```

It takes a backup, empties the data and opens the setup wizard again. The certificate, the name, the port, the proxy and the backup folder stay, so phones and computers keep trusting the server. If the backup fails, nothing is emptied. It asks you to type `reinstall` to go on; `-y` skips that question.

### Install again from scratch

Remove everything, then install as new:

```bash
sudo kohai purge
cd ~
rm -rf ~/kohai
git clone https://github.com/vestacorelabs/kohai.git ~/kohai
cd ~/kohai
sudo ./install.sh
```

From the ZIP, the `git clone` line becomes `unzip -q ~/kohai-v1.0.zip -d ~`.

Then `kohai version`, `kohai status` and `kohai check`.

This makes a new local root certificate. Computers that trusted the old root need the new one (`sudo kohai cert root`), and the app asks once to accept the new certificate. QR stickers printed before point to posts that no longer exist.

To start from scratch but keep the backups, use `sudo kohai purge --keep-backups`.

## Removing

```bash
sudo kohai purge
```

It asks you to type `purge` to go on. `-y` skips that question, and `--keep-backups` keeps the backups.

It removes:

- the containers and the Mailpit volume,
- the server image, `kohai:local`,
- the data folder, `/var/lib/kohai`,
- Kohai's backup files in the backup folder, and the folder itself when nothing else is left in it,
- the settings in `/etc/kohai`,
- the network announcement in `/etc/avahi/services`,
- the folder `~/kohai` and the `kohai` command.

What stays on the machine:

| What | Where | To remove it too |
|---|---|---|
| Docker | The system | Docker's own guide for uninstalling |
| The base images | `docker images`: `kohai-base:3.13-slim`, `python:3.13-slim`, and `axllent/mailpit:v1.34` after `--demo` | `sudo docker image rm kohai-base:3.13-slim python:3.13-slim`, if no other Kohai runs on the machine |
| Docker's build cache | Docker | `sudo docker builder prune` |
| avahi-daemon | The system | `sudo apt remove avahi-daemon`, if nothing else uses it |
| The install log | `/var/log/kohai-install.log` | `sudo rm /var/log/kohai-install.log` |
| Files the commands put in your home folder | `~/kohai-root.crt` or `~/kohai-public-root.crt`, `~/kohai.csr` (`~/kohai-public.csr`), `~/kohai-proxy.zip`, and the ZIP you installed from | Delete them. `kohai-proxy.zip` holds the certificate's key |
| The previous folder from `kohai update` | `~/kohai.old`, and `~/kohai.git-copy.old` after a git clone | `rm -rf ~/kohai.old ~/kohai.git-copy.old` |
| The backups, with `--keep-backups` | `/var/backups/kohai`, or the folder from `--backup-dir` | Delete the folder |
| A public network on the same machine | `~/kohai-public`, `/var/lib/kohai-public` | `sudo kohai-public purge` |

Outside the machine nothing changes: the DNS record, the proxy machine, the root certificate installed on computers and the app on phones.

## Troubleshooting

| What happens | What to do |
|---|---|
| The browser says the connection failed, and `kohai check` is green | An old browser with no post-quantum key exchange (Chrome or Edge before 131, Firefox before 132, Safari before 26). Update it, or let the classical exchange in with `KOHAI_TLS_CLASSIC=1` (see [proxy-and-certificates.md](proxy-and-certificates.md#post-quantum-key-exchange)) |
| The browser warns about the certificate | The local certificate is signed by Kohai's own root. `sudo kohai cert root` puts the root in the home folder, to install on computers. Phones with the app trust it by its fingerprint |
| `ERR_EMPTY_RESPONSE`, or an empty page | The address was opened without `https://`. The server answers only HTTPS: type `https://` and the address, with the port, for example `https://192.168.1.40:8443` |
| The site does not open | `kohai check` checks the server, the certificate, the disk, the data folder, the language model and the backups, and says what is wrong |
| `kohai check` says "no backup in the last 8 days" | Normal right after a new install. `sudo kohai backup` makes one. Automatic backups are set in Settings, Backup and restore |
| Email does not go out | Settings, Outgoing mail server, "Send a test email". Until a server is set, email waits in the queue |
| Everyone is locked out at once | A proxy stands in front and is not listed in Settings, Certificate and proxy, "Proxy in front of the server", so all sign-ins seem to come from one address. See [proxy-and-certificates.md](proxy-and-certificates.md) |
| The administrator forgot the password | `sudo kohai reset-admin` prints a new temporary password |
| Search by meaning is missing | The model did not download. Run `sudo kohai repair` when the machine has internet |
| "Docker Hub did not give the Python base image" | Docker Hub limits downloads per address. Try again in an hour, or sign in once with `sudo docker login`. Once the image is on the machine, the installer uses that copy when Docker Hub refuses |
| "Kohai on this machine runs from ... This folder is another copy" | The installer ran from a second folder, for example `~/kohai-public` without `--public`. Nothing was changed. Run it from the folder it names, or add `--public` for a public network (see [public-network.md](public-network.md#next-to-an-organization-on-the-same-machine)) |
