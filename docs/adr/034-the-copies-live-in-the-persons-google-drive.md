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
4. **One compressed file for each copy, named after the phone, the date and the time.** It is the
   same JSON that a person saves by hand, inside gzip. There is no manifest and nothing is
   downloaded to be checked: gzip tells a file that is cut or damaged. The phone's name is a random
   code, kept in the file that Android's own copy leaves out (ADR 033), so that two phones never
   share one.
5. **The clean-up of a phone deletes only that phone's old copies**, and never one of the
   last 24 hours, so that a good copy is safe for a day, even if a mistake is sent after it. Later
   the mistake can be the newest of its day, and the good copy goes. Older ones follow the retention
   there was: 7 days, 8 weeks, 12 months. Copies of another phone go only when the person asks for
   all of them to be deleted.
6. **Connecting Google is the consent**, and so is bringing a copy from Drive: from then on that
   phone makes copies.
7. **Besides that code, the app remembers three things: whether copies are on, when the ledger of
   the last copy was read, and why the last one failed.** It is the moment of reading and not of
   arriving, so a change written while a copy goes up is still pending. "Al día" is said only when
   nothing is missing.
8. **Inicio says when copies have stopped**, in one line and only then: Google took the access
   away, the Google account is full, or a change has waited for more than a day.
9. **It stays off in `prod` until the last ticket** (#935), which changes the privacy policy, the
   listing, the Privacidad page and the Data safety form in the same release. That the app has no
   account any more is said when the account goes (#1220).

## Accepted losses

- A phone with no Google services has no cloud copy. The file saved by hand stays for everybody.
- The copies use the person's Google space. A full account makes them fail, and the app says so.
- Google can read what is in Drive. We cannot.
- Google deletes the folder when the person removes the app from their Drive. The page can say "Al
  día" until the next copy goes up.
- An app that is installed again has a new code, so nobody cleans up its old copies until the person
  deletes them all.
- Without network the last changes wait on the phone.
- Whoever has an account from an old version cannot delete it in the app any more. The policy keeps
  the way by email until the server is deleted (#83).

## Considered options

| Option | Why not |
|---|---|
| Supabase with Google as the only way in | A server, and copies that we could read, for the same result |
| Repair the present cycle | Its classes exist for the account, the server and one clean-up shared by two phones, and the three go |
| Send the copy at the moment of leaving, with no WorkManager | Android cuts the network 5 s after leaving. It was enough in the try, on Wi-Fi, and on a slow network it would not be |
| A copy each night, on a schedule | Work on days with no changes, and a day's movements left out |
| Encrypt with a key the person remembers | One more thing to forget, with no way back |

## Consequences

- ADR 009 stands on what a copy is: the whole ledger, versioned, replaced in one transaction, with
  every old version readable. Its account, manifest and daily cycle go.
- Of ADR 031 these stand: two sources with one restore (Decision 1), the person picks from every copy
  there is (2), the copy is checked before the app asks (3), the question gives both sides in figures,
  offers a file first and counts what could not be read (4 and #1157), a failure leaves the phone as
  it was (5, without the cases of an account), and the rule of one phone is said and not enforced (7).
  Its lock, its consent, its undecided copies and what counts as backed up after bringing one (6) go:
  a phone that brings a copy makes its own next.
- Rows W-02 and W-03 of the product requirements change: no server of ours, and Google only to keep
  copies.
- `core:backup` loses the session, and `feature:auth` disappears.
- The requirement "Sin WorkManager periódico" holds: each order runs once.
- Not tried on a device: mobile data, a second phone, the app installed again, the access taken away
  and a full account. Google's documentation answers them, and #935 carries the check of the whole
  way on a real phone.
