---
status: accepted
date: 2026-12-30
---
# The copies live in the person's Google Drive

The cloud copy of ADR 009 needs an account of ours, a password that the app cannot recover, a
server that somebody pays for and a cycle of about 1,900 lines that copies once a day. It never
reached `prod`. The audit of 2026-12-30 found that it leaves the last day out while it says "al
día", that a second phone prunes the copies of the first, and that bringing a copy leaves the new
phone with no copies.

WhatsApp solved the same need on Android with no account of its own: the copy goes, by itself, to
the Google account that the phone already has. A try on the owner's phone (#1209) did it with one
permission: 13 of 13 copies went up, and so did one with the app closed.

## Decision

1. **The copies live in the hidden folder that Drive gives each app** (`drive.appdata`). Google
   asks once, for this app's own data and nothing else. JustChill has no account and no server.
2. **Supabase, the sign-in and "Tu cuenta" are deleted first**, and the copy in Drive is built on
   what is left. The two never live side by side: nobody uses the first one.
3. **A copy goes up when something changed since the last one.** Leaving the app orders it from
   WorkManager, one request at a time, for when there is network. Android sends it even if the app
   is closed. "Guardar ahora" sends it at once. Nothing runs on a schedule, and a ledger nobody has
   touched is not sent.
4. **One compressed file for each copy, named after the phone and the hour.** It is the same JSON
   that a person saves by hand, inside gzip. There is no manifest and nothing is downloaded to be
   checked: gzip tells a file that is cut or damaged. The phone's name is a random code that stays
   on the phone, in the file Android does not copy (ADR 033).
5. **A phone deletes only its own old copies**, with the retention there was: 7 days, 8 weeks, 12
   months.
6. **Connecting Google is the consent**, and so is bringing a copy from Drive: from then on that
   phone makes copies.
7. **The app remembers three things: whether copies are on, when the last one went up, and why the
   last one failed.** "Al día" is said only when nothing is missing.
8. **Inicio says when copies have stopped**, in one line and only then: Google took the access
   away, the Google account is full, or a change has waited for more than a day.
9. **It stays off in `prod` until the last ticket**, which changes the privacy policy, the listing
   and the Data safety form in the same release.

## Accepted losses

- A phone with no Google services has no cloud copy. The file saved by hand stays for everybody.
- The copies use the person's Google space. A full account makes them fail, and the app says so.
- Google can read what is in Drive. We cannot.
- Without network the last changes wait on the phone.
- Whoever has an account from an old version cannot delete it in the app any more. The policy keeps
  the way by email until the server is deleted (#83).

## Considered options

| Option | Why not |
|---|---|
| Supabase with Google as the only way in | A server, and copies that we could read, for the same result |
| Repair the present cycle | Its classes exist for problems that go away with the account and the shared folder |
| Send the copy at the moment of leaving, with no WorkManager | Android cuts the network 5 s after leaving. It was enough in the try, on Wi-Fi, and on a slow network it would not be |
| A copy each night, on a schedule | Work on days with no changes, and a day's movements left out |
| Encrypt with a key the person remembers | One more thing to forget, with no way back |

## Consequences

- ADR 009 stands on what a copy is: the whole ledger, versioned, replaced in one transaction, with
  every old version readable. Its account, manifest and daily cycle go. ADR 031 goes, except that a
  copy is checked before it asks and that it lists every one there is.
- `core:backup` loses the session, and `feature:auth` disappears.
- The requirement "Sin WorkManager periódico" holds: each order runs once.
