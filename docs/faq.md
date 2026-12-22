# Questions and pitfalls

Common questions, and the mistakes that break a setup.

## Before installing

**Where do I start?**
With the [Setup Guide](setup-guide.pdf) (PDF). It goes from an empty server to people using Kohai in 9 steps, with pictures and a check after each one.

**Does it need the internet?**
During the install, for Docker, the Python packages and the language model. After that, no: search by meaning runs on the server, and the fonts and icons come from the server. Two things go out only when someone uses them: a YouTube video in a post asks YouTube for its title, and the update check, which is off until an administrator turns it on. A network with no internet at all installs from an offline package, see [installation.md](installation.md#a-network-with-no-internet).

**Can it run on Windows?**
Not directly. A Linux virtual machine with Ubuntu 22.04 or 24.04, on Hyper-V, VMware or Proxmox, works.

**How many people can it serve?**
A load test with 200 people working at once kept work requests under a second. The machine in [installation.md](installation.md#requirements) is enough for an organization of that size.

**Is there sign-in with Active Directory or Entra ID?**
Not yet. People are added one by one, by an administrator, from the site or the app.

**Can an organization and a public network share one machine?**
Yes. The public network goes in its own folder, `~/kohai-public`, with its own port, data and command. See [public-network.md](public-network.md#next-to-an-organization-on-the-same-machine).

**I removed Kohai and its port still answers. Why?**
Another Kohai still runs on the machine. An organization and a public network are two installations, and `purge` removes the one it is run from. `sudo docker compose ls` lists what runs: `kohai` is the organization, `kohai-public` is the public network. To remove one by its name, also when its folder is gone: `sudo docker compose -p kohai-public down -v --remove-orphans`.

**On a public network, who sees my full name?**
You, the system administrators and the people who manage accounts. Everyone else gets what you chose in your profile: the full name, the first name with a letter, or no name. The server sends other members that and nothing more. See [public-network.md](public-network.md#names).

**The install stops with "Docker Hub did not give the Python base image".**
Docker Hub allows 100 downloads in 6 hours from one address without an account, so an office behind one address can run out. Try again later, or sign in once with `sudo docker login`. After the first install the image stays on the machine, and the installer uses that copy when Docker Hub refuses.

## Certificates and names

**The browser says the connection is not private.**
The local certificate is signed by Kohai's own root, which computers do not know yet. `sudo kohai cert root` gives the root to install once on each computer, or the organization's own certificate replaces the local one. See [proxy-and-certificates.md](proxy-and-certificates.md).

**QR stickers point to an address that changed.**
Stickers carry the site address. Give the server a name (`sudo kohai domain NAME`) before printing stickers, and keep the name when the address changes.

**Everyone got locked out at the same time.**
A proxy stands in front of the server and is not listed in Settings, Certificate and proxy, "Proxy in front of the server". The server then sees all sign-ins from one address, and 30 failures in 15 minutes, from everyone together, lock that address. `sudo kohai proxy ADDRESS` lists it.

## Mail

**Email does not go out.**
Until a mail server is set in Settings, email waits in a queue on the server, and goes out once one is set. "Send a test email" in the same section says what the server answered.

**With Gmail the email is refused.**
The sender has to be the account's own address, or an address verified in it.

**Two-step sign-in cannot be turned on.**
The organization's setting needs a mail server first, since the codes go by email. A person can still set up an authenticator app in My settings.

## People and content

**A person cannot see a post.**
Posts are for the whole organization, one unit (with the units under it), or chosen units. The post's side column shows who can read it, with the names.

**A new hire sees the wrong onboarding path.**
A person gets the path of their job, else of their unit or the nearest unit above it, else the organization's. Check the job and the unit in the person's details.

**An 8-character password is refused.**
8 characters are allowed only while two-step sign-in is on for everyone. Below that, the minimum is 10.

**The app does not offer the password saved in the browser.**
The app and the browser keep their passwords apart, because sharing them needs the site on a public domain. A password saved from the app is offered in the app. See [android.md](android.md#saved-passwords).

**Only two tabs open.**
Each account may have two pages of Kohai open at once, across all devices. The Android app is not counted. A third page shows a notice and loads after one is closed.

## Backups

**Where are the backups, and are they complete?**
`kohai backups` lists them, and `sudo kohai restore NAME` puts one of them back. Whether the photos, files and videos go in is a choice in Settings, Backup and restore. The encryption keys stay on the machine, so after a restore on a new machine, type the mail server password again.

**A backup cannot be restored on another machine.**
When Settings, Backup and restore has a passphrase for encrypted backups, every backup is encrypted with it, and without it nobody can restore them. Keep the passphrase outside the server.
