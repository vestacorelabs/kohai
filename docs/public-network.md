# The public network

A public network is a Kohai server of its own, where people from different organizations share guides, questions and fixes by field, with nothing confidential in them. It is optional: an organization works the same without one.

A public server is not run by Vesta Core Labs or by any organization. Anyone can set one up with this same install. There can be several, each about its own subjects, or one shared by many, and nobody enforces either way: each organization chooses which public server, if any, its people can reach.

## How it differs from an organization

| | Organization | Public network |
|---|---|---|
| Accounts | Opened by an administrator, with a temporary password | Anyone signs up with a personal email, and confirms it with a 6-digit code before the first post. An administrator can also add an account |
| Content | Guides, issues, questions, files, by category, for the organization, a unit or chosen units | The same kinds of posts, by field, for everyone in the network |
| Onboarding, practice, units, QR stickers | Yes | No |
| Roles | System admin, unit manager, editor, employee | System admin, editor, member. No unit manager, since there are no units |
| Who sees your email | The organization's administrators | The network's administrators, and no other member |

A new public network starts with seven fields (IT and networks, electrical, HVAC, cameras and security, solar, plumbing, general). The administrator changes them in Settings, up to 40.

## Setting one up

### On its own machine

From GitHub:

```bash
git clone https://github.com/vestacorelabs/kohai.git ~/kohai
cd ~/kohai
sudo ./install.sh --public
```

Or, on a machine without git, copy the release ZIP (`kohai-v1.0.zip` from the GitHub release) to your home folder, then:

```bash
cd ~
rm -rf ~/kohai
unzip -q ~/kohai-v1.0.zip -d ~
cd ~/kohai
sudo ./install.sh --public
```

Then:

```bash
kohai-public version
kohai-public status
kohai-public check
```

With a name and a free certificate from Let's Encrypt, so browsers and phones trust the site with nothing installed:

```bash
sudo ./install.sh --public --domain net.example.org --cert-public
```

It needs a DNS record for the name to this machine, and ports 80 and 443 open from the internet. An install in a terminal with no options asks about it. It can also be turned on later with `sudo kohai-public cert public`. The whole of it: [A public certificate](proxy-and-certificates.md#a-public-certificate-lets-encrypt).

A public network has its own names even when it is alone on the machine: the command `kohai-public`, port 8453, data in `/var/lib/kohai-public`, and settings in `/etc/kohai-public/kohai.env`. The folder is `~/kohai`. To update it: `sudo kohai-public update`.

### Next to an organization on the same machine

The public network gets a folder of its own, `~/kohai-public`. From GitHub:

```bash
git clone https://github.com/vestacorelabs/kohai.git ~/kohai-public
cd ~/kohai-public
sudo ./install.sh --public
```

From the ZIP: it holds one folder named `kohai`, so it is unzipped to a temporary folder and moved. Do not unzip it straight into `~`: that writes over `~/kohai`, the organization's folder.

```bash
cd ~
rm -rf ~/kohai-public ~/kohai-public.unzip
unzip -q ~/kohai-v1.0.zip -d ~/kohai-public.unzip
mv ~/kohai-public.unzip/kohai ~/kohai-public
rmdir ~/kohai-public.unzip
cd ~/kohai-public
sudo ./install.sh --public
```

Then:

```bash
kohai-public version
kohai-public status
kohai-public check
```

The two servers run side by side and share nothing but Docker and the server image:

| | Organization | Public network |
|---|---|---|
| Folder | `~/kohai` | `~/kohai-public` |
| Command | `kohai` | `kohai-public`, with the same commands ([commands.md](commands.md)) |
| Port | 8443 | 8453 |
| Data | `/var/lib/kohai` | `/var/lib/kohai-public` |
| Backups | `/var/backups/kohai` | `/var/backups/kohai-public` |
| Settings kept for updates | `/etc/kohai/kohai.env` | `/etc/kohai-public/kohai.env` |
| Docker containers | `kohai-app-1` | `kohai-public-app-1` |

### Updating it

```bash
sudo kohai-public update
```

In a copy of the repository it pulls the newest code with git; from the ZIP it takes the newest GitHub release. By hand from a ZIP, the same commands as the setup, with `--public` every time:

```bash
cd ~
rm -rf ~/kohai-public ~/kohai-public.unzip
unzip -q ~/kohai-v1.0.zip -d ~/kohai-public.unzip
mv ~/kohai-public.unzip/kohai ~/kohai-public
rmdir ~/kohai-public.unzip
cd ~/kohai-public
sudo ./install.sh --public
```

Then `kohai-public version`, `kohai-public status` and `kohai-public check`. The data, the settings and the certificate stay, and a backup is taken first, as with an organization ([installation.md](installation.md#updating)).

Without `--public`, the installer sees that the folder belongs to the public network, stops, and changes nothing. The same happens the other way: `--public` in the organization's folder stops too.

Update the organization and the public network to the same version. They build the same server image, `kohai:local`, so the one installed last decides which version both start with after their next restart.

### Removing it

```bash
sudo kohai-public purge
```

It removes only the public network: its containers, data, backups, settings, folder and command, and the shared image `kohai:local`. The organization keeps running, and builds the image again by itself at its next start or restart. What stays on the machine is listed in [installation.md](installation.md#removing).

## The setup wizard

Open the address the installer printed, with `https://` at the start, for example `https://192.168.1.40:8453`. The server answers only HTTPS. Typed without `https://`, a browser tries plain HTTP and shows an empty page or an error such as `ERR_EMPTY_RESPONSE` (Chrome).

The browser warns once about the local certificate. Compare its fingerprint with `kohai-public address`, or trust the root from `sudo kohai-public cert root`. The wizard is already set for a public network: it asks for the network's name and its administrator. `kohai-public setup-code` prints the code again.

Signing up needs a mail server, since the 6-digit confirmation code goes by email. Until one is set (in the wizard, or later in Settings, Outgoing mail server), the sign-in page shows that signing up is not open yet, in place of the sign-up button, on the site and in the app, and the server refuses sign-ups.

### Who runs the network

A public network has no organization behind it, so whoever runs it fills in Settings, Privacy and requests: who is responsible for the data and how to reach them. The privacy notice, open before signing in too, shows these details. In the EU (GDPR, article 13) and in Israel (Privacy Protection Law, section 11), a service that collects personal data, such as the email at sign-up, has to name who controls the data and how to contact them. Kohai does not force it; check what applies where the network runs. This is not legal advice.

### Settings and About on a public network

Settings on a public network are not the organization's page. They are six groups, shown one at a time: a list on the side on a computer, a row of tabs on a phone.

| Group | What is in it |
|---|---|
| The network | Name, logo, default look, the fields, and who the admins are |
| Joining and sign-in | The outgoing mail server (sign-up depends on it), lockout, two-step sign-in, password length, session length |
| Posts | Which kinds of posts are on, approval by an editor, the content check, files and videos, search by meaning |
| Emails | What the system sends, to whom and when |
| Privacy and accessibility | Account deletion, who answers privacy requests, the accessibility coordinator |
| The server | The site address, certificate and proxy, backup and restore, updates, reset |

About is the network's own page: its name, the fields with the number of posts in each, what is written there and what stays out, what other members see about you, and who the admins are. The part about Kohai and Vesta Core Labs comes after that.

Every settings page and the privacy notice of a public network open with a line that says it is a public network, and that everything posted there is visible to everyone on it.

### Names

Each member chooses in the profile how the name appears to others: the full name, the first name with the first letter of the family name, or no name. A new account starts with the first name and the letter. Job title, company and field each have a switch of their own, and any post or answer can go out without a name.

The server applies these choices, not the page. Another member's browser or phone receives the short name, or nothing, and never the full name behind it. A post without a name reaches other members with no writer, job title or company, and two such posts cannot be tied to the same person. Notifications and emails carry the same shown name.

System administrators and people who manage accounts receive the stored names, because they answer for the network. An editor who is not an administrator sees what every member sees, and can still edit a post or leave its writer a note.

## Connecting an organization

In the organization's Settings, "Public network", write the public server's address. Empty means no public network.

From then on each person's profile shows "Link a public account". The person:

1. presses it, and the browser goes to the public site with a one-time value,
2. signs in there, or signs up, with the public account's own email and password,
3. confirms, and the browser comes back to the organization with a link token.

After that, the "Public" button in the top bar moves to the public account, and "Organization" moves back.

In the app the same is done from the profile, and the side menu moves between the two accounts. See [android.md](android.md#the-public-account).

## What crosses between the two

Nothing goes from one server to the other. The two servers never call each other: the link goes through the person's browser or app only. The organization keeps a hash of the link token and the public name, and nothing else. The public password is typed only on the public site.

What a person posts in the organization stays in the organization. The public network shows only what the person posts there, from the public account.

When a person leaves the organization, the link is removed. The public account stays theirs.

## Troubleshooting

| What happens | What to do |
|---|---|
| The app does not find the public network | The app looks for servers on the network by their announcement, and for an address typed without a port it tries 8443, then 8453. On the same machine, the organization and the public network announce themselves under different names ("Kohai on ..." and "Kohai public network on ...") |
| `ERR_EMPTY_RESPONSE`, or an empty page, on port 8453 | The address was opened without `https://`. Type `https://` and the address, for example `https://192.168.1.40:8453` |
| `kohai-public check` says "no backup in the last 8 days" | Normal right after the install. `sudo kohai-public backup` makes one |
| The installer stops with "This folder is the public network's" | `--public` was left out. Run `sudo ./install.sh --public` |
| The installer stops with "This folder is the organization's" | `--public` was given in `~/kohai`. A public network goes in `~/kohai-public` |
| Sign-up codes do not arrive | The public network has no mail server yet. Settings, Outgoing mail server (SMTP), then "Send a test email" |
| Both servers act as the old version after an update of one | They share the image `kohai:local`. Update the other one too (`sudo kohai-public update` or `sudo kohai update`) |

## Settings on a public network

The Settings page of a public network leaves out two things an organization's page has: the yearly check and the
log of security incidents (duties of an organization under the data-security regulations). Nothing is removed from
the system itself.
