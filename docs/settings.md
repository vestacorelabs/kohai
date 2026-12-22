# Organization settings

The settings page is for system administrators: the organization menu, Organization settings. A choice on a button takes effect at once for everyone. A text field is saved with the button at the end of its section.

The page has five groups. Each section opens with one line that says what it decides.

## Organization

| Section | What it decides |
|---|---|
| Organization | The name in English and in Hebrew, the logo (in the top bar and in emails), the default look, and who manages the organization |
| About the organization | A few lines at the top of the About page: what the organization does, where, and who to ask |
| Jobs in the organization | The built-in list has 156 jobs in Hebrew and English, from intern to management. Jobs the organization has and the list lacks are added here |
| The primary admin | One person, the only one who manages the other system administrators. The role is handed over here |
| Categories | The fields the knowledge splits into. The home filter and the QR stickers use them |
| Search by meaning | Whether the language model is on. It runs on the server, and search text goes nowhere else |
| The accessibility coordinator | Name, phone, email and the date of the last check, shown in the accessibility statement |
| The annual check | Three things to go over once a year and mark, as the data security regulations ask |

## Content and learning

| Section | What it decides |
|---|---|
| Posts | Which kinds of posts exist (guide, issue, file, question), comments, answers, votes, "Who knows best", who reads a new post by default, whether an editor approves posts before they show, and the content check while writing |
| Onboarding | Whether the mentor approves hands-on tasks, or a task closes when the new hire marks it |
| Practice | Whether the right answers show after a try |
| Files and videos | The largest video, its length and quality, and whether YouTube links are allowed |
| Public network | The address of a public Kohai server. Empty: no public network. See [public-network.md](public-network.md) |
| Content packs | A link to the content packs page: ready guides, practice and onboarding by job |

The onboarding stages (their names, the day each starts, and a goal) are set on the Onboarding page, Edit the stages. A new organization starts with three: the first day, the first week and the first month.

## Security and privacy

| Section | What it decides |
|---|---|
| Sign-in and security | The lockout after failed sign-ins, the minimum password length, two-step sign-in (off, managers, everyone, or each person's choice), the sign-out after no activity, how long "Stay signed in" lasts, the request limits, how long the activity log is kept, and the QR code for signing in to the app |
| Privacy and deleted accounts | Whether people may delete their own account, and what happens to the posts of a deleted account |
| Privacy and requests | Who is responsible for the data, who handles privacy requests and how to reach them, and a wizard that publishes a privacy policy at `/privacy-policy` |
| Certificate and proxy | The address people open, the certificate in use and until when, the local root for computers, the organization's own certificate, the proxy's files, and "Proxy in front of the server": the addresses of a proxy or load balancer, so the server reads each person's real address |
| Security events | A record of each security event and what was done about it. Some are recorded by themselves |

An 8-character password is allowed only while two-step sign-in is on for everyone, as NIST recommends. Choosing 8 while it is not offers to turn two-step on for everyone in the same step, and lowering two-step while the length is 8 offers to raise the length to 10. Turning two-step sign-in on for the organization needs a mail server, since the codes go by email. Once the mail server has delivered an email, administrators and people who manage accounts always sign in with two steps, also when the setting is off. A person who set up an authenticator app gets the code there instead.

## Email

| Section | What it decides |
|---|---|
| Outgoing mail server (SMTP) | The server and port, the encryption (STARTTLS, TLS, or none on an internal network), or Microsoft 365 through Graph (an app with `Mail.Send`). "Send a test email" checks it. The password is stored encrypted, and it is never sent without encryption to a server outside the machine |
| Emails the system sends | Which emails go out and how often, the default for new accounts, the hour of the summaries, and a daily limit per person. Account and security emails always go. The Emails page shows each one as it looks, in both languages |

### Pictures in emails

Every email carries its pictures inside it: the organization's logo at the top, and at the bottom the Kohai logo and the Vesta Core Labs mark. Nothing loads from the server when the email is opened, so the pictures show on a phone outside the organization's network too.

The pictures travel as inline parts of the email (`multipart/related`, `Content-Disposition: inline`), each with a Content-ID of its own, so mail programs show them in the body and not as attachments. The logos sit on a white background inside the picture, so they stay readable in dark mode.

The organization's logo is the one uploaded in Settings, Organization. Without one, the email has no logo at the top.

## Server and maintenance

| Section | What it decides |
|---|---|
| The app on the organization's phones | The values for MDM's managed configuration, ready to copy (see [android.md](android.md#for-organizations-with-mdm)) |
| Site address | The address in links, emails and QR stickers. Empty: the address of the page itself |
| Backup and restore | When (not automatic, daily, weekly or monthly, and the hour), how many copies to keep (4, 8, 14 or 30), whether the photos, files and videos go in, the passphrase for encrypted backups, and the list of backups with Restore and Delete. A backup can also be uploaded from the computer. A restore takes a backup of the current data first, and the server starts again in about half a minute |
| Updates and license | Whether to check for updates automatically, "Check now", the installed and the newest version, and a license key |
| Reset the system | Deletes all users, posts, onboarding, files and settings and opens the setup wizard again, after a backup of everything. The certificate stays. Like `sudo kohai reinstall` on the server |

A new organization backs up weekly at 03:00 and keeps 8 copies, with the files. When a passphrase is set, every backup is encrypted with it, and without it nobody can restore them. Keep it outside the server.

## My settings

Each person has their own settings in the profile, My settings: notifications and email, what others see about them, the look and the language, the accessibility menu, their data (a copy as JSON, deletion), the password, and two-step sign-in (a code by email when the organization leaves it to each person, and an authenticator app). The look and the language are kept in the account, so they are the same on the site and in the app.
