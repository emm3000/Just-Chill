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

1. **A Loan is lent or borrowed.** `loans` gains `direction`, last in the table and
   with "lent" as its default, so every Loan already saved keeps its meaning.
2. **Nothing is netted.** The same Person can be under "Te deben" and under "Debes",
   and the two figures are never subtracted. People settle each debt on its own, and a
   net would hide one of them.
3. **Borrowed money stays out of the ledger too.** It posts no Income, and paying it
   back posts no Spend. ADR 010 Decision 1 gives the reason: a return of capital is
   neither.
4. **The page is the Person's.** It joins the list of their Loans and the page of one
   Loan: what is left, the two actions, and everything that happened in one list.
5. **A payment is typed for the Person and covers the oldest Loan first.** It is stored
   as one Payment for each Loan it reaches, all in one database transaction, and never
   for more than the Person balance in that direction. When it reaches more than one,
   each row names the Loan it paid.
6. **Deleting a Loan deletes its Payments with it.** The message says both, and Deshacer
   brings both back.

## Considered options

| Option | Why not |
|---|---|
| One net per Person | Decision 2 |
| A table of its own for what the reader owes | The same columns, rules and screens, written twice |
| A Payment that belongs to the Person and to no Loan | `loan_payments.loanId` is NOT NULL: it would mean rebuilding a table that holds real data, for a grouping only the page needs |
| Asking which Loan a payment is for | One more step on every payment. Informal debts are settled from the oldest or all at once |
| Leaving out what the reader owes | The figure "Te deben S/ 365" is half of an answer |

## Consequences

- It is additive: `7.sqm` and `databases/8.db`, after ADR 029's migration and in a wave
  of its own.
- It needs a new version of the backup file. A build that ignored the direction would
  restore a debt as money lent, so it has to refuse the file.
- ADR 027 does not change: a split writes Loans that were lent.
- "Préstamo" becomes "Deuda" and "Abono" becomes "Pago" on screen. The code keeps Loan
  and Payment.
