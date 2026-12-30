---
status: accepted
date: 2026-12-30
---
# Android keeps an encrypted copy of the ledger

Commit `36db7cb02` turned Android's own backup off in 2.5.0. The session was then in clear
text in a preference file, `allowBackup` was on with no rules, and so the refresh token left
the phone with everything else. Whoever restored it had the account. The reason was good and
the cost was high: the ledger stopped leaving too, `prod` has no other automatic copy, and
who loses the phone loses all that came after their last file.

The switch was never the only answer. A rules file with an `include` leaves out every file
that it does not name, so the ledger can travel and the session cannot.

## Decision

1. **Android's backup is on, and four files may leave.** The database `com.emm.data.db`,
   the two files that can sit beside it with a write that is not in it yet (`-wal` and
   `-journal`: Android picks which one it uses), and `justchill_prefs.xml`. The list is the
   same in `data_extraction_rules.xml`, for the cloud and for the transfer to another phone,
   and in `full_backup_content.xml`, for Android 9 to 11. `WhatAndroidCopiesTest` pins it.
2. **The rules only include.** An `exclude` protects the names somebody remembered. An
   `include` protects the ones nobody did: `justchill_auth.xml`, the default preference file
   that 2.4.0 and earlier wrote the session to, what Firebase writes, and any file a later
   version adds. A new file that must travel is a decision and a line in both files.
3. **No cloud copy without encryption.** Android 12 and later make none
   (`disableIfNoEncryptionCapabilities`), and Android 9 to 11 skip every file
   (`requireFlags="clientSideEncryption"`). A phone with no screen lock therefore gets no
   cloud copy.
4. **What this phone knows about the account's copies stays here.** The marks, the consent
   and the decision of ADR 031 live in `justchill_cloud_copy.xml`, which no rule names. A
   restored mark would count the new phone as decided, and it would send its older ledger
   over the account's copy of that day without asking.
5. **A copy of a newer version is not restored under an older one.** `restoreAnyVersion`
   stays unset, because an older app cannot open a newer schema.
6. **It is a net, not the promise.** The file that a person saves is still the sure way to
   another phone, and every text says so.

## Accepted losses

- Android keeps only the latest copy. It makes one when the phone is idle, on Wi-Fi and a day
  after the last, so the last day can be missing, and it may make none.
- It is offered when a phone is set up, or when the app is installed. The app cannot ask for
  it, see it or say how old it is.
- `last_local_export_at` travels, so a new phone says when the last file was saved although
  that file may have stayed on the old one.
- The transfer from phone to phone is not asked to be encrypted: it goes from one to the
  other and is not stored in the account.

## Considered options

| Option | Why not |
|---|---|
| Leave the backup off | Losing the phone loses the ledger, which is the one thing the app keeps |
| Everything but the session, with `exclude` | A file with a secret that somebody adds later would leave in silence |
| Restore the session too, encrypted | Its Keystore key does not leave the phone, so it would never open, and a token has no reason to travel |
| A cloud copy without encryption where there is no screen lock | It would be the whole ledger, readable, for the phones that are least protected |
| A `BackupAgent` of our own | Code to maintain for what two XML files say |

## Consequences

- The first start after a restore shows the ledger, signed out and with no welcome:
  `first_launch_seen` travels with it, and the seeds are written only when the database is
  created.
- The privacy policy, the store listing, the Privacidad page and the Data Safety form describe
  this copy.
- It was proven on an Android 16 emulator with the local test transport. Not tried: Android 9
  to 11, Google's real transport and a transfer between two real phones.
- ADR 009 stands: the Snapshot is still the copy the app makes, checks and brings back.
