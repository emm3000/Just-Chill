---
status: accepted
date: 2026-12-27
---
# A Spend paid for everyone splits into the reader's share and loans

Amends ADR 010 Decision 1, only where it says that the app "neither prompts for
it nor links the two". The rest of ADR 010 stays: a Loan posts no Transaction,
moves no Account and never reaches the month report.

The reader pays S/ 80.00 for four and is owed S/ 60.00. The Spend says 80, which
is not what the lunch cost them, and the three Loans are typed one by one. What
they spent is S/ 20.00; the rest is lent. The app now does both from the Spend.

## Decision

1. **It starts from a saved Spend, never from the pad.** The edit form of a Spend
   carries a row, "Pagué por todos", that opens a page. The pad, its taps and the
   app's opening gain nothing. An Income has no row. With unsaved changes the row
   asks for them to be saved first: a split works on what is stored.
2. **The Spend keeps the reader's Share, and each Person gets one Loan.** The
   Account, the Category, the note and the date of the Spend do not move. Each
   Loan carries no Interest, the Spend's date and hour, and the Spend's note;
   without a note, the name of its Category; without either, "Gasto compartido".
3. **Shares are whole cents and add up to the original.** They start equal, and
   the spare cents go to the reader. A changed Share stays as typed, and what is
   left is divided again among the reader and everyone unchanged. The reader's
   own Share is never typed: it is what the others leave. A Share of zero, one
   Person twice by Person key, Shares above the Spend, and a Share of zero for
   the reader are refused. The last one is money lent whole, which is a Loan and
   not a Spend.
4. **One database transaction, and the Spend is read again inside it.** The split
   is refused when any field of the Spend differs from what the page showed, or
   when it was deleted. That also refuses the same split written twice. Splitting
   again what is left, on purpose, is allowed.
5. **No link is stored.** There is no column and no table for a split. Editing or
   deleting the Spend leaves its Loans alone, and the reverse.
6. **There is no undo.** To go back, the reader puts the original Amount on the
   Spend and deletes the Loans. The page says so before the split, with the
   original Amount, because afterwards nothing remembers it.
7. **The page is the confirmation.** Every Share and the original Amount stand on
   it. The sentence about the Account, with the Spend it will show and the Amount
   that left it, is fixed above the button and never scrolls away: whenever the
   split can be confirmed, it is on screen. It is plain text and not a callout, because
   a callout's padding leaves no room for the page over a keyboard at the largest
   font. No dialog follows.
8. **A Spend dated after today is refused**, like any Loan dated after today.

## Alternatives considered

| Option | Why rejected |
|---|---|
| A switch on the pad | The pad is the fifteen seconds the app exists for, and most Spends are nobody else's. |
| Keep the Spend at S/ 80.00 and only create the Loans | The month report would say S/ 80.00 was spent, and a Payment is not an Income, so nothing would ever correct it. |
| Store a link from each Loan to its Spend | It buys an undo and costs a migration on the author's real data, plus a rule for every later edit on either side. A Payment already received has no right answer under an undo. |
| Undo from the snackbar | It lasts seconds, while the mistake is noticed later in Préstamos, so the way back by hand has to exist and be explained anyway. |
| A sheet instead of a page | People, Shares and the consequences do not fit above a keyboard at a large font. Only the Share's amount, one value, is typed in a sheet. |

## Consequences

- **An Account shows a Spend of S/ 20.00 although S/ 80.00 left it.** Its Net for
  the month counts S/ 20.00.
  The report stays true about spending and stops being true about cash. The page
  says it in those words before the split.
- When the others pay back, the money that arrives moves no Account either, as
  ADR 010 already decided.
- A Person is suggested while they have a Loan that was not deleted, paid or not.
  Someone whose Loans were all deleted is typed again.
- The snapshot needs nothing new: it carries both tables, and the split stamps
  every row it writes, so the next backup is owed.
