# The routes of a Kohai server

Every request goes over HTTPS. Signing in returns a session cookie. Every request that changes something needs the header `X-Kohai: 1`.

| Route | Method | What it does |
|---|---|---|
| `/api/health` | GET | Checks that the server is up |
| `/api/kind` | GET | Before sign-in: `{kind: org or public, brand}`. This is how the app knows it reached a Kohai server, and which kind |
| `/api/sem/places` | POST | The global search: `{q, places: [[id, words], ...]}` (up to 150) -> `{res: [[id, score], ...]}`, the pages and settings the app lists, by words and by meaning |
| `/api/privacy` | GET | The organization's privacy notice, without sign-in too: who is responsible, who to contact, a link to the policy |
| `/api/me` | GET | Who is signed in: `{me, kind, mustChange}`. 401 without a session |
| `/api/auth/login` | POST | Sign-in: `{username, password}` |
| `/api/auth/mfa` | POST | The code of two-step sign-in |
| `/api/auth/mfa/resend` | POST | Sends a new code |
| `/api/auth/mfa/state` | POST | `{ticket}`: whether the email with the code went out: `sent`, `failed` (the mail server refused or did not answer) or `wait` |
| `/api/auth/logout` | POST | Sign-out |
| `/api/state` | GET | Everything the user may see, with a version number `v` |
| `/api/state` | POST | Saves changes: `{base: v, D: {...}, partial: 1}`. Only the parts that changed |
| `/api/me/password` | POST | Changes the password |
| `/api/me/delete` | POST | The account deleted by its owner |
| `/api/media/{id}` | GET | A picture, a file or a video (Range is supported). `Cache-Control: private, no-cache` with an `ETag`: with `If-None-Match` the answer is 304 as long as the file has not changed |
| `/api/media/{id}/info` | GET | The state of a video: processing, ready or failed |
| `/api/media/{id}/poster` | GET | The opening picture of a video |
| `/api/upload/video` | POST | Uploads a video: the body of the request is the file, and the file name is in the header `X-File-Name` |
| `/api/seen` | POST | Records that a post was viewed |
| `/api/miss` | POST | `{q}`: a search that found nothing. The server checks and keeps it, and only those who see the knowledge gaps (editors and managers) get the list in `D.misses`. Saving `misses` through `/api/state` changes nothing |
| `/api/onboard/quiz` | POST | Answers to the questions of an onboarding item |
| `/api/admin/quiz/{item}` | GET, POST | The questions of an item on the onboarding path, with the right answer first (a system administrator, or an editor of the whole organization) |
| `/api/admin/backup` | GET, POST | The state of the backup, and a backup now (system administrator) |
| `/api/admin/mail/test` | POST | A test email (system administrator) |

The organization's onboarding path is saved in `D.path` through `/api/state` (a system administrator, or an editor of the whole organization). Each item: `{id, stage: day|week|month, kind: read|note|tool|task, ref?, he?, en?, photo?}`.

Notifications arrive in `D.notes`: a list of `{id, ts, k, v}`, newest first. `k` is comment, answer, accepted, taskWait, taskOk or taskBack. What was read is kept in `D.nread[<user id>]`. The server writes them itself.

The app has a lighter route for notifications, without fetching all the data:

| Route | Method | What it does |
|---|---|---|
| `/api/notes?after=<n>` | GET | `{items: [{id, n, ts, k, text, link, read}], unread, last}`. Only what is newer than `n` (the number inside `id`: `sn42` is 42). `text` is already written in the user's language, `link` is `?page=post&id=...` or `#onboarding`. Keep `last` and send it the next time |
| `/api/notes/read` | POST | `{ids: ["sn42", ...]}` or `{all: true}`, with the header `X-Kohai: 1`. Returns `{ok, unread}` |

Both need a session (401 without one). Ids that belong to someone else are not counted.

Pictures and small files are sent inside `/api/state` as `data:` addresses, and the server replaces them with a `/api/media/...` address.

Names on a public network (server 33): in `/api/state` a member gets only what each person chose to show. Someone who does not show a full name arrives with a `display` that is a key (`@` followed by the record id) and with `shown` (the name to show, or an empty string for someone who chose no name). Posts, answers, comments, follows and the inbox carry the same key. A post or an answer without a name arrives with a `by` that is `~` followed by its own id, with no `byId`, no job title and no company. The keys are sent back in a save as they are: the server puts the stored names back. System administrators and account managers get the stored names. In `/api/notes` an empty name is already replaced by "Anonymous" ("משתמש אנונימי" in Hebrew).

Answers worth handling: 401 (the session ended: keep the change on the device, ask for sign-in, and send it afterwards), 403 (not allowed), 409 (the server no longer holds the version you started from: fetch the full `/api/state`, apply your change to it record by record, and send again. The page does this in `srvMerge`, in client/server_block.js of the server), 413 (too large), 429 (too many requests: wait as `Retry-After` says).

## A locked server (license)

When the install is locked, every route except sign-in, `/api/admin/license` and downloading a backup answers 503 with `{"error": "locked"}`. The app then shows one screen, "The system is not available", and deletes nothing that is kept on the device.

## A public network (a server of kind public)

| Route | Method | What it does |
|---|---|---|
| `/api/pub/register` | POST | Sign-up: `{name, email, password, company?, role?, field?, lang?}`. Returns a cookie, and a code is sent by email. Limited by address |
| `/api/pub/verify` | POST | `{code}`: confirms the email. Until then the server accepts no post (`extra:verify`) |
| `/api/pub/verify/send` | POST | A new code (up to 5 an hour) |
| `/api/pub/link` | POST | `{org, who}`: returns a link token, and the browser goes back to the organization with it |
| `/api/pub/unlink` | POST | Removes the link |

On an organization's server: `/api/account/link/start` (a one-time value), `/api/account/link` (`{token, state, name}`), `/api/account/unlink`.
