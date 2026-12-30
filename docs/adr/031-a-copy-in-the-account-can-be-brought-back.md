---
status: superseded by 034, except for the restore itself (Decisions 1 to 5 and 7, as 034 lists them)
date: 2026-12-27
---
# A copy in the account can be brought back

Amends ADR 009: Decision 1, when a Snapshot is uploaded; Decision 3, where a restore
reads from; Decision 4, where the check happens; Decision 5, "nothing is downloaded"; and
Decision 7, which the app now says.

The app uploads a Snapshot a day and can read one back only to check it. A ledger comes
back from a file the reader remembered to keep. Whoever loses the phone has the copies in
the account and no button that brings them, which is the one case they exist for.

## Decision

1. **Two sources, one restore.** "Traer una copia" offers the account and a file, or only
   the file where the cloud copy is off, and both end in ADR 009 Decision 3: one
   transaction that replaces what the format carries and reports what landed. What is not
   in the ledger stays as it is: the theme and what was already answered.
2. **The reader picks the copy.** The account lists every one the Retention keeps, newest
   first, by its day and time. The newest is not always the good one: a mistake is copied
   too, and the older ones are kept for that. Signing in on a phone that has neither made
   nor brought back a copy of that account opens this list first, when it has any, and the
   consent comes after. Under the list, "Seguir con lo de este teléfono" says its cost: the
   copy this phone makes takes the place of the one made today.
3. **Nothing is touched before the copy is known to be good.** It is downloaded into
   memory, its digest is compared with its manifest and it is decoded. Only then does the
   app ask. That is the check ADR 009 Decision 4 wants inside the app, so the button that
   only ran the check leaves (ADR 028 Decision 12).
4. **It asks with both sides in figures.** The sheet names the day of the copy, the
   movements and debts of each side, and what is only on the phone, which is what will be
   lost: "13 movimientos y 1 deuda solo están aquí. Se borran y no se pueden recuperar."
   The Accounts and Categories made by hand and the limit are named too when the copy does
   not have them. It is counted by id and not by subtracting, because a copy can hold rows
   the phone no longer has. It offers to keep a file first. An Untouched ledger has nothing
   to lose, and it does not ask. A file goes through the same sheet.
5. **What can go wrong leaves the phone as it was:**

   | Case | What the reader gets |
   |---|---|
   | No session | Entrar, and then the list |
   | No copies in that account | It says so, and asks whether it was another email |
   | No connection, or the download breaks | "Lo de este teléfono no cambió", and Reintentar |
   | The copy is damaged | It says so and points at the one before |
   | The copy was made by a newer app | "Actualiza JustChill y vuelve a traerla". Its manifest says the version before the copy is downloaded, and the decoder checks it again: a copy is what its own `schemaVersion` says |
   | The replacement fails | The transaction undoes itself, and the app says that nothing changed |
   | The process ends half way | The transaction undoes itself too. The app opens with the ledger as it was, and says nothing |
   | It worked | What landed, in figures |

6. **Uploading and bringing back never cross.** Bringing one back holds the lock an
   upload takes. Whether what came back still has to be uploaded depends on what it was:

   | What came back | Afterwards |
   |---|---|
   | A copy of the account that replaced everything on the phone | It is backed up. The page gives that copy's day and not today's. Nothing uploads by itself until the next day, so a copy already made today keeps its place |
   | A copy of the account from a version that leaves something of the phone's alone, the limit or the debts the reader owes | If the phone had any, a Local change, because that copy does not hold it. If it had none, as above |
   | A file | A Local change: nothing says that the account has it |

   An Untouched ledger uploads nothing. Otherwise signing in on a new phone would put an
   empty copy above the good one and take its place in the day. `BackupOrchestrator`
   refuses it for every request, and not where it asks whether a Backup is due: a request
   made by hand skips that question, and accepting the consent makes one.
7. **The fork rule is said, and still not enforced.** ADR 009 Decision 7 stands: the phone
   that brought the copy back is the one from then on. The page says it in the reader's
   words, "Anota en un solo teléfono: lo que anotes en otro no llega a este". Nothing
   detects the other one.

Bringing a copy back uploads nothing, so it does not wait for the consent of ADR 009
Decision 5. That consent is still asked before this phone's first upload.

## Considered options

| Option | Why not |
|---|---|
| Only the newest copy, with no list | A mistake that was already copied could not be taken back |
| Bringing the copy back by itself after signing in | Signing in is also how a phone that already holds a ledger starts its copies |
| Merging the copy with what is on the phone | It needs the engine ADR 009 removed, for a second writer that does not exist |
| Uploading the phone's ledger before replacing it | It would take that day's place among the copies, and it needs a consent the reader may not have given. The sheet offers a file instead |
| Leaving the file as the only way back | The reader who lost the phone is the one who did not keep a file |

## Consequences

- No schema change and no new version of the file.
- **None of this shows in `prod` today.** The cloud copy sits behind
  `SNAPSHOT_BACKUP_ENABLED`, which is `false` there, so the copy every user has is the one
  in a file. No screen of `prod` shows the account, its copies or the consent, and no text
  promises them, the store listing's included, until the owner turns the switch on. For
  `docs/release.md` that is a compliance event and not a feature flag.
- It is the half that was missing for ADR 009 Decision 4 to be met by a reader and not
  only by a test.
- It is reviewed as the owner's data: its ticket owes the restore drill of
  `.claude/rules/sqldelight.md` from the account as well as from a file.

## Amendments (2026-12-28)

- **A phone knows its own copies by the names it wrote.** It records each name before the
  upload, so a first copy whose answer was lost is still its own. No clock decides: two
  phones do not share one. The file of the copy carries nothing new.
- **The first upload waits for a decision, and the page says so.** While a phone has no
  record of a copy made or brought back, and the account holds one whose name it did not
  write, neither an automatic Backup nor one asked for by hand uploads. Ajustes and the page
  of the copy say "Tu cuenta ya tiene copias": Ajustes with a button to that page, and the
  page with a button to the list of Decision 2.
- **A decision is remembered.** Bringing a copy back is one. "Seguir con lo de este
  teléfono" is the other, and it holds when it was pressed with no connection. A phone that
  had already made or brought back a copy keeps its decision when a deletion that stopped
  half way takes that record.
- **`prod` shows the account to who is still signed in.** An account made with an older
  version keeps its row in Ajustes while its session lasts, to sign out and to delete it
  (#1035). Its texts speak of the account and never of a copy. Without a session nothing
  shows, and the Consequence above stands for the copies and the consent.

## Amendment (2026-12-29)

- **Decision 7 stands as it was written: the rule is said, and nothing looks for a second
  phone** (#1151). It replaces the amendment "Decision 7 stands, and its cost is told" (#1023),
  under which the app kept a moment and up to a thousand uploads per account, and asked the
  account for its list each time Ajustes or the page of the copy opened, to tell that another
  phone writes there.
  - **What is said, and where.** "Anota en un solo teléfono: lo que anotes en otro no llega a
    este" stays under the list of copies and is now the end of "Tu copia está al día" too, the
    text a reader whose copies work sees. A copy brought back has the same title and does not
    carry the rule: its text says which copy it is.
  - **What the page knows.** How the last copy is comes from the record of this phone, and the
    account is not asked. So a failure names the copy before it by its day, and does not say that
    it is still there.
  - **The loss.** Two phones that write in one account share its days: the copy made last takes
    the day, and the Retention deletes the other. With one phone at 9:00 and another at 22:00,
    after 60 days the account holds only copies of the second, and whoever loses the first finds
    nothing of it. Nothing tells them: the page of the first can say "Tu copia está al día" after
    the other took the place of that copy. In the same way it no longer tells that the copy could
    not be seen in the account.
  - **The reason.** ADR 009 does not support two phones, and the notice never kept, skipped or
    deleted a copy. It was a store, a rule, a list asked for on every visit and three statuses, for
    a case that nobody has seen, and it still missed several cases of its own.
  - **What does not change.** The first upload still waits for a decision when the account holds
    copies that this phone did not make, the Retention keeps and deletes the same copies, and a
    copy brought back still counts as the last one.
- **The question says how much of the copy could not be read** (#1157). It amends Decision 4.
  A row that the app cannot read is still left out, and the sheet counts them: "No pudimos leer
  3 cosas de esta copia. No vas a traerlas." With a count over zero it asks over an Untouched
  ledger too, because a new phone is where a copy is brought most. Recurring movements are not
  counted (ADR 023), nor is a payment whose debt could not be read.
