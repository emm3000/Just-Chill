---
status: accepted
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

1. **Two sources, one restore.** "Traer una copia" offers the account and a file, and
   both end in ADR 009 Decision 3: one transaction that replaces what the format carries
   and reports what landed. What is not in the ledger stays as it is: the theme and what
   was already answered.
2. **The reader picks the copy.** The account lists every one the Retention keeps, newest
   first, by its day and time. The newest is not always the good one: a mistake is copied
   too, and the older ones are kept for that.
3. **Nothing is touched before the copy is known to be good.** It is downloaded into
   memory, its digest is compared with its manifest and it is decoded. Only then does the
   app ask. That is the check ADR 009 Decision 4 wants inside the app, so the button that
   only ran the check leaves (ADR 028 Decision 12).
4. **It asks with both sides in figures.** The sheet names the day of the copy, the
   movements and debts of each side, and how many are only on the phone, which are the
   ones that will be lost: "13 movimientos y 1 deuda solo están aquí. Se borran y no se
   pueden recuperar." They are counted by id and not by subtracting, because a copy can
   hold rows the phone no longer has. It offers to keep a file first. A phone with
   nothing noted, no movement and no debt, has nothing to lose, and it does not ask. A file
   goes through the same sheet.
5. **What can go wrong leaves the phone as it was:**

   | Case | What the reader gets |
   |---|---|
   | No session | Entrar, and then the list |
   | No copies in that account | It says so, and asks whether it was another email |
   | No connection, or the download breaks | "Lo de este teléfono no cambió", and Reintentar |
   | The copy is damaged | It says so and points at the one before |
   | The copy was made by a newer app | "Actualiza JustChill y vuelve a traerla". A copy's name carries its version, so it is known before the download |
   | The replacement fails, or the process ends half way | The transaction undoes itself, and it says that nothing changed |
   | It worked | What landed, in figures |

6. **Uploading and bringing back never cross.** Bringing one back holds the lock an
   upload takes. What was brought back counts as backed up, so it does not push out the
   copy that day already has. And a phone with nothing noted uploads nothing: otherwise,
   signing in on a new phone would put an empty copy above the good one and take its
   place in the day.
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
- It sits behind the same switch as the cloud copy, which is off in the prod flavor. It
  is the half that was missing for ADR 009 Decision 4 to be met by a reader and not only
  by a test.
- It is reviewed as the owner's data: its ticket owes the restore drill of
  `.claude/rules/sqldelight.md` from the account as well as from a file.
