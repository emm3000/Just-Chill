---
status: accepted
date: 2026-12-27
---
# Debts go both ways, and a payment is taken from the person

Amends ADR 010: the parallel ledger, the flat interest and the rounding stand; a Loan
gains a direction, and the screens are about the Person instead of each Loan.

The app says who owes the reader and nothing about whom the reader owes, which is the
half that worries them. In Peru it is the common case: asked where urgent money would
come from, 15 % named their savings and 7 % a loan, and most would turn to family or
friends (Findex 2024, in Gestión, 8 September 2025).

## Decision

1. **A Loan is lent or borrowed.** `loans` gains `direction`, last in the table,
   `TEXT NOT NULL DEFAULT 'Lent'`, so every Loan already saved keeps its meaning. What is
   stored, in the table and in the file, is the name in the enum, `Lent` or `Borrowed`,
   letter by letter: a row whose value matches no name is dropped when it is read, so a
   default of `'lent'` would hide every debt. It is chosen on the pad and never edited: a
   Loan's Payments would turn from "te pagó" into "le pagaste". A debt noted the wrong way
   round is taken back with Deshacer, or deleted and typed again.
2. **Nothing is netted.** The same Person can be under "Te deben" and under "Debes",
   and the two figures are never subtracted. People settle each debt on its own, and a
   net would hide one of them.
3. **Borrowed money stays out of the ledger too.** It posts no Income, and paying it
   back posts no Spend. ADR 010 Decision 1 gives the reason: a return of capital is
   neither.
4. **The page is the Person's, one direction at a time.** It joins the list of their
   Loans and the page of one Loan: what is left, the two actions, and everything that
   happened in one list. It shows the direction of the row that opened it. When there is
   something the other way too, one row says so and leads there: "También le debes
   S/ 40.00".
5. **A payment is typed for the Person and covers the oldest Loan first.** It is stored
   as one Payment for each Loan it reaches, all in one database transaction, and never
   for more than the Person balance in that direction. The pad says where it goes before
   it is saved. Afterwards nothing links those Payments, so nothing on screen pretends
   that they are one:

   | Case | Rule |
   |---|---|
   | Which Loan is the oldest | The earliest `lentAt`, and the lower `loanId` when two share it. Only Loans with something left count |
   | Payments already stored | They never move, not even when a date, an Amount or an Interest changes which Loan is the oldest |
   | Which Loan a Payment is for | While the Person has more than one Loan in that direction, settled ones included, every Payment names its own, in the list and on its page: by the Loan's note, or by its date when there is none. A payment that reached two Loans is two rows |
   | Editing a Payment | Its Amount, method, date and note. It stays with its Loan |
   | Raising it above what its Loan can take | Refused, and it says how much fits: "En Entradas al concierto caben S/ 180.00. Lo demás, anótalo como otro pago" |
   | Deleting a Payment | That one alone, and the notice names its Loan. The others that the same payment wrote stay, unless it is Deshacer right after saving, which takes them all (ADR 028 Decision 4) |
   | A Loan with Interest | A payment covers the Total due and does not tell Interest from Principal. An Amount or an Interest that leaves the Total due under what was already paid is refused |
   | Changing a Loan's Person | Its Payments go with it |

6. **Deleting a Loan deletes its Payments with it.** The notice says both, and Deshacer
   brings both back, but no Payment that was deleted before.
7. **A copy that knew nothing of borrowed money removes none.** A file of version 4 or 5
   can only hold Loans that were lent. Restoring one replaces those and leaves the
   borrowed ones and their Payments as they are, which is what ADR 009 does with a whole
   table an older file does not carry. The sheet that asks says it before anything
   changes: "Esa copia es de antes de que pudieras anotar lo que debes. Tus 2 deudas por
   pagar se quedan como están". It is safe because a direction is never edited, so no row
   of that file can be one of those. From version 6 on the file holds both directions and
   replaces both.

## Considered options

| Option | Why not |
|---|---|
| One net per Person | Decision 2 |
| A table of its own for what the reader owes | The same columns, rules and screens, written twice |
| A Payment that belongs to the Person and to no Loan | `loan_payments.loanId` is NOT NULL: it would mean rebuilding a table that holds real data, for a grouping only the page needs |
| A column that ties the Payments one payment wrote | The page could show one row, but editing or deleting it would have to share the money again among Loans that may have changed since. Naming the Loan is true without storing anything |
| Asking which Loan a payment is for | One more step on every payment. Informal debts are settled from the oldest or all at once |
| Removing the borrowed Loans with an old file, after a warning | They are nowhere in that file, so nothing could bring them back |
| Leaving out what the reader owes | The figure "Te deben S/ 365" is half of an answer |

## Consequences

- It is additive: `7.sqm` and `databases/8.db`, after ADR 029's migration.
- It needs a new version of the backup file. A build that ignored the direction would
  restore a debt as money lent, so it has to refuse the file.
- ADR 027 does not change: a split writes Loans that were lent.
- "Préstamo" becomes "Deuda" and "Abono" becomes "Pago" on screen. The code keeps Loan
  and Payment.
