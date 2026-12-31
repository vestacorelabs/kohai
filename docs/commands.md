# Terminal commands

Every command Kohai has on its machine. The settings people change in the browser are in [settings.md](settings.md).

## The `kohai` command

Installed as `/usr/local/bin/kohai`. `kohai help` shows the logo and every command. A public network has its own command, `kohai-public`, with the same commands.

Each command runs once and returns. Commands that change something ask for `sudo` by themselves.

### Every day

| Command | What it does |
|---|---|
| `kohai status` | Is it running, the address, the version, the last backup |
| `kohai check` | A short health check: the server, the certificate, the disk, the data folder, the language model, the backups |
| `kohai address` | The address to open, and the certificate's fingerprint |
| `kohai logs [N]` | The last N lines of the server's log, 100 by default |
| `kohai logs proxy [N]` | The same for the proxy of the public certificate |
| `kohai start`, `kohai stop`, `kohai restart` | Start the server, stop it, or both |

### Backups

| Command | What it does |
|---|---|
| `kohai backup` | A backup now |
| `kohai backups` | The backups that exist |
| `kohai restore FILE` | Puts a backup back. `FILE` is a name from `kohai backups`, or the full path of a file in another folder. The data that is there is backed up first |
| `kohai verify` | Checks that the signed activity log was not changed |
| `kohai backup-dir [FOLDER]` | Where backups go: shows it, or changes it. System folders are refused, and inside a shared folder Kohai makes a folder of its own |

When automatic backups run, how many are kept, and whether the photos, files and videos go in, are set in the browser: Settings, Backup and restore. The same commands are in `backup.sh` in `~/kohai`, for cron:

```bash
sudo ./backup.sh                 # a backup now
sudo ./backup.sh list            # the backups that exist
sudo ./backup.sh restore FILE    # put one back
sudo ./backup.sh verify          # check the activity log
```

### Name, port and certificate

| Command | What it does |
|---|---|
| `kohai domain [NAME]` | The name people open: shows it, or changes it in links, emails and the certificate |
| `kohai port [N]` | The server's port: shows it, or changes it |
| `kohai cert` | The certificate: for which names, until when, and its fingerprint |
| `kohai cert root` | Copies the local root certificate to the home folder as `kohai-root.crt` (`kohai-public-root.crt` with kohai-public), to install on computers |
| `kohai cert request [NAME]` | A certificate request for the organization's authority (for example AD CS). It prints the request and keeps the key on the machine |
| `kohai cert FILE` | Puts in the certificate that came back for that request, `.cer` or `.crt`, Base64 or DER |
| `kohai cert FILE KEY` | The organization's own certificate and its key, made elsewhere |
| `kohai cert public [EMAIL]` | A free public certificate from Let's Encrypt, renewed by itself. Needs the name's DNS record to this machine, and ports 80 and 443 open from the internet. The email is a contact for Let's Encrypt and can be left out |
| `kohai cert local` | Back to the local certificate, from the organization's or the public one. Its root is kept, so devices that trust it still do |

Details in [proxy-and-certificates.md](proxy-and-certificates.md).

### A proxy in front

| Command | What it does |
|---|---|
| `kohai proxy` | Is there one, and where |
| `kohai proxy ADDRESS [PORT]` | Puts nginx or Nginx Proxy Manager in front: port 443 by default, several addresses with commas. It also makes the proxy's files |
| `kohai proxy files` | The proxy's files again, in `~/kohai-proxy.zip` |
| `kohai proxy off` | No proxy: back to the server's own port |

### Maintenance

| Command | What it does |
|---|---|
| `kohai update` | Downloads the newest GitHub release, checks it against `SHA256SUMS` and installs it, also when the version number is the same. A backup comes first |
| `kohai repair` | Runs the install again with the same settings: renews a local certificate, fixes the data folder, adds a missing language model |
| `kohai version` | The installed version |
| `kohai reset-admin` | A new temporary password for the first administrator |
| `kohai setup-code` | The code of the setup wizard, before the setup is done |
| `kohai app FILE` | Puts the Android app's file on the server. The `/app` page and the app button on the site then offer it |
| `kohai reinstall [-y|--yes]` | A backup, empty data, and the setup wizard again. The certificate and the settings stay |
| `kohai purge [-y|--yes] [--keep-backups]` | Removes everything: the containers, the data, the backups, the settings, the folder and the command |

`-y` (or `--yes`) makes `reinstall` and `purge` go on without typing the confirming word, for scripts.

`purge` removes the installation it is run from. An organization and a public network on the same machine are two installations: after removing one, the other keeps running and its port still answers, and `purge` says so. `sudo docker compose ls` lists what runs (`kohai`, `kohai-public`).

## The installer

`sudo ./install.sh` installs, and run again in the same folder, updates and keeps the data. The name, the port, the backup folder, the proxy and the certificate are kept for later runs. `--public` and `--http` are not, so give them every time.

| Option | What it does |
|---|---|
| `--org "Name"` | Sets the organization up without the browser |
| `--lang he` / `--lang en` | The default language of a headless setup |
| `--email ADDRESS` | The first administrator's email, in a headless setup |
| `--port N` | The server's port, 8443 by default |
| `--domain NAME` | The name people open |
| `--cert FILE --key FILE` | The organization's own certificate |
| `--cert-local` | Back to the local certificate |
| `--cert-public` | A free public certificate from Let's Encrypt, renewed by itself. Needs `--domain`, and ports 80 and 443 open from the internet |
| `--acme-email ADDRESS` | A contact address for Let's Encrypt. Not needed |
| `--backup-dir FOLDER` | Where backups go |
| `--proxy ADDRESS` | A proxy in front: its address. People open the name without a port |
| `--proxy-port N` | The proxy's port, 443 by default |
| `--no-proxy` | No proxy any more |
| `--restore FILE` | Puts a backup back |
| `--reset-admin` | Prints a new temporary password for the administrator |
| `--demo` | The sample organization, in English or in Hebrew with `--lang he`, and the Mailpit test inbox |
| `--replace-data` | With `--demo`, replaces data that is already there, after a backup |
| `--public` | A public network: data in `/var/lib/kohai-public`, port 8453, the command `kohai-public`. Next to an organization, from a folder of its own (see [public-network.md](public-network.md#next-to-an-organization-on-the-same-machine)). Needed on the first install; later runs and updates read it from `.env` |
| `--help` | The options, with a line on each |
| `--http` | Plain HTTP. For tests only |

## Settings in `.env`

The installer writes `.env` in the folder and keeps a copy in `/etc/kohai/kohai.env`. Most of it is managed by the commands above. These can be added or changed by hand, followed by `sudo kohai restart`. The installer keeps them when it runs again (`kohai update`, `kohai domain`, `kohai repair` and the others):

| Setting | Default | What it does |
|---|---|---|
| `KOHAI_MODEL` | by memory | `bge-m3`, `minilm`, or `off` for no language model (read by the installer: after a change, `sudo kohai repair`) |
| `KOHAI_CPUS` | `3`, or all the processors of a smaller machine | The processors the server's container may use |
| `KOHAI_TLS_CLASSIC` | empty | `1` lets browsers without a post-quantum key exchange connect, with the classical exchange after the post-quantum ones (see [proxy-and-certificates.md](proxy-and-certificates.md#post-quantum-key-exchange)) |
| `KOHAI_MEM_LIMIT` | `4g` | The memory the server's container may use. Enough for the site, the language model and one video conversion at a time |
| `KOHAI_STATUS_CHECK` | | `1` or `0` turns the automatic update check on or off, in place of the switch in Settings, Updates and license |
| `KOHAI_SYSLOG` | | `host:port`: a copy of every activity log line to the organization's syslog (see `KOHAI_SYSLOG_PROTO`) |
| `KOHAI_SYSLOG_PROTO` | `udp` | `udp`, `tcp`, or `tls` (RFC 5425, the log server's certificate is checked) |
| `KOHAI_SYSLOG_CA` | | a PEM file of the authority that signed the log server's certificate, for `tls` with an internal authority |
| `KOHAI_MAX_TABS` | `2` | Open pages of one account at once, across devices. `0` turns the limit off. The Android app is not counted |
| `KOHAI_IDLE_HOURS` | from Settings | Sign-out after no activity, in place of the setting in the browser |
| `KOHAI_MAX_VIDEO_MB` | `2000` | The ceiling for video uploads, in MB. The organization picks a size below it in Settings |
| `KOHAI_SAVES_PER_MIN` | `120` | Saves a minute per session |
| `TZ` | the machine's | The time zone, which sets the hour backups run |

## Settings for one run of the installer

These go before `./install.sh` on the command line, and count for that run only:

| Setting | What it does |
|---|---|
| `KOHAI_MODEL=off` | No language model. `bge-m3` or `minilm` picks one. To keep the choice for later runs, put the same line in `.env` and run `sudo kohai repair` once |
| `KOHAI_NO_MDNS=1` | No network announcement (avahi). Phones then connect with the address or the QR code |

For example: `sudo KOHAI_MODEL=off ./install.sh`.

## Tools

| Command | What it does |
|---|---|
| `cd ~/kohai && sudo docker compose exec app python -m app.cli verify-log` | The same check as `kohai verify` |
| `python3 client/build_server.py` | Builds `web/index.html` from `client/`, after a change to the site |
| `./make-release.sh` | Builds `release/kohai-vX.Y.zip` and `SHA256SUMS` for a GitHub release |
