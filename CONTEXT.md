# JustChill

Local-first personal finance app for one person in Peru: manual capture of income and spending in
soles in seconds, a month report, informal loans kept apart from the ledger, and an opt-in snapshot
backup. The device is the source of truth; nothing needs an account or a network.

## Language

### Ledger

**Transaction**:
One recorded movement of money on an Account: an Income or a Spend with an Amount, an optional
Category, a description and the local date and time it occurred.
_Avoid_: entry, record, expense row, item, recurring movement, variable amount, period, pending, paused
_UI term_: "movimiento"

**Income**:
A Transaction type: money that came in. Its Amount is tinted positive on screen.
_Avoid_: credit, earning, deposit
_UI term_: "Ingreso"

**Spend**:
A Transaction type: money that went out. Its Amount stays neutral on screen, never red.
_Avoid_: expense, debit, outflow
_UI term_: "Gasto"

**Amount**:
A quantity of soles held in cents, always a magnitude. The Transaction type carries the sign.
_Avoid_: value, price, sum, total (reserved for Loans)

**Occurred at**:
The local wall-clock date and time the user says a Transaction happened. It carries no time zone, so
"which day" never depends on where the reader is.
_Avoid_: timestamp, created at, date, instant

**Account**:
A named place money sits: bank, cash, credit card, investment or wallet. It has no opening balance,
so it has no lifetime balance; every per-Account figure is a Net for one Month.
_Avoid_: wallet (as the generic), balance, user account (see Identity)
_UI term_: "Con qué pagas" for the list, "Con qué" on a Spend, "Dónde entró" on an Income. "Cuenta" is
the Identity on screen

**Category**:
A named label with an icon and a colour name, typed Income or Spend. A Transaction carries one
Category of its own type, or none.
_Avoid_: tag, label, group, class

**Uncategorized**:
A Transaction carrying no Category. It is a normal state, not an error.
_Avoid_: other, misc, unfiled
_UI term_: "Sin categoría"

**Amount pad**:
Where a Transaction is typed: the Amount first, then the Category, whose tap saves it. The type,
Account and date take defaults the user can change before that tap.
_Avoid_: calculator, add screen, entry form, capture form
_UI term_: "Anotar"

**Frequent combo**:
An Account, a Category and a Transaction type the user records together often, used to preselect
the amount pad's account and category.
_Avoid_: favourite, preset, template, quick add

**Month**:
A calendar year-month, the window every total, report and Account figure is scoped to.
_Avoid_: period, cycle, range

**Filter**:
Free text, a set of Categories and an optional amount range that narrow the Transaction list. Empty means everything.
_Avoid_: search, query, criteria

**View**:
One way to arrange the Transactions of a Month, or the ones a Filter leaves: by day, by Category with
a subtotal, or as a calendar with each day's Spend and Income. Changing the View never changes which Transactions are there or what they add up to.
_Avoid_: tab, mode, layout, grouping
_UI term_: "Lista", "Categorías", "Días"

**Monthly limit**:
The Amount of Spends the user wants a Month to stay under. It is optional, and it informs: it blocks
nothing and sends nothing. A Month keeps the limit it had, whatever is chosen later.
_Avoid_: budget, cap, goal, allowance
_UI term_: "Límite del mes"

**Left to spend**:
The Monthly limit minus the Month's Spends so far. Below zero, the Month is over its limit.
_Avoid_: remaining (reserved for Loans), available, balance
_UI term_: "Te quedan", "Te pasaste"

**Month line**:
The drawing of a Month's Running spend, up to today or to the last day of a closed Month.
_Avoid_: trend, projection, forecast, curve

### Loans

**Loan**:
Money lent to a Person or borrowed from one, kept in a parallel ledger: it never posts a Transaction,
moves no Account and never appears in the Month report. The user records the cash movement separately if
they choose; a Split is the one step that writes both, and it links nothing afterwards.
_Avoid_: debt, credit, transaction, advance
_UI term_: "Deuda", under "Te deben" or "Debes"

**Split**:
Turning one saved Spend, paid for everyone, into the user's own Share and one Loan for each other
Person who took part. The Spend's Amount goes down to that Share. It is a step, not a thing kept:
afterwards the Spend and the Loans know nothing of each other.
_Avoid_: divide, shared expense, group, bill
_UI term_: "¿Pagaste por todos?", "Repartir"

**Share**:
The part of a split Spend that one participant bears, the user included. Shares start equal, any
Person's can be changed, and together they are the original Amount to the cent.
_Avoid_: portion, quota, percentage
_UI term_: "Parte"

**Person**:
The other side of a Loan, who owes it or is owed it, identified by the name the user typed. There is no
contact record.
_Avoid_: contact, borrower, debtor, client, counterparty

**Person key**:
The normalized form of a Person's name (case, accents and spacing folded) that groups every Loan to
the same Person. Two people whose names fold alike share one row; that cost is accepted.
_Avoid_: id, slug, handle

**Principal**:
The Amount lent or borrowed.
_Avoid_: amount (ambiguous here), capital, base

**Interest**:
A flat percentage of the Principal, in basis points, frozen when the Loan is created. It never accrues
and produces no schedule.
_Avoid_: rate, APR, yield

**Total due**:
Principal plus Interest, computed once at creation and stored.
_Avoid_: total, balance, amount owed

**Payment**:
A partial or full repayment of one Loan, in cash or by transfer. It is a return of capital, never an
Income or a Spend. What the user types for a Person covers the oldest Loan first, and is kept as one
Payment for each Loan it reaches.
_Avoid_: transaction, income, instalment, refund, abono (in code)
_UI term_: "Pago"

**Remaining**:
Total due minus the Payments so far, for one Loan.
_Avoid_: balance, outstanding, debt, left

**Person balance**:
The sum of Remaining across every Loan with one Person in one direction. What they owe and what they are
owed are two balances, never netted.
_Avoid_: debt, total owed, exposure
_UI term_: "Te debe", "Le debes"

**Payment request**:
A ready message that asks a Person, as tú, for their Person balance, and names the Loans it comes from.
The user sends it from another app through the phone's share sheet; the app sends nothing and keeps
nothing. A Person with nothing left to pay has none, and neither does money the user borrowed.
_Avoid_: reminder, invoice, charge, notification, share (a Share is a part of a Split)
_UI term_: "Pedirle la plata"

### Report

**Monthly totals**:
Income, Spend and Net for one Month.
_Avoid_: summary, stats, figures

**Running spend**:
The Spend of a Month added up day by day: each day holds its own Spend plus that of every day before
it, and a day with none keeps the total of the day before. An Income never changes it.
_Avoid_: balance, cumulative, trend

**Net**:
Income minus Spend for one Month, signed. Positive is tinted; zero or negative stays neutral.
_Avoid_: balance, savings, profit, result

**Savings rate**:
Net as a percentage of Income over the last six Months, the current one included, rounded down to a
whole percent, with its change in points against the six Months before. A period with no Income has
none.
_Avoid_: ratio, margin, saving percentage

**Monthly comparison**:
A Month's total against the previous Month's, as a percentage and an absolute Amount.
_Avoid_: trend, delta, variation

### Backup

**Backup**:
The opt-in copy of all local data to the signed-in Identity's cloud storage, taken as Snapshots. It
is one device at a time: no row replication, no merge between devices.
_Avoid_: sync, replication, cloud save
_UI term_: "Copia en la nube"

**Snapshot**:
One complete, versioned export of every table at a point in time, uploaded as a single file.
_Avoid_: backup (the feature), dump, diff, delta
_UI term_: "Copia"

**Export**:
Producing a Snapshot's content from the local database.
_Avoid_: sync, upload (the transport), dump
_UI term_: "Guardar en un archivo"

**Restore**:
Loading a Snapshot, from a file or from the Identity's cloud storage, into the local database and
reporting how many rows of each kind landed.
_Avoid_: sync, import (in prose), merge, download
_UI term_: "Traer una copia"

**Local change**:
Any write to the local database after the last successful Backup. It is the single predicate for
"is there anything to back up"; the cycle and the warning on screen read the same one. An Untouched
ledger has none, and neither has one that a Snapshot of the Identity's has just replaced whole.
_Avoid_: dirty flag, pending changes, unsynced

**Untouched ledger**:
What a new install holds until the user writes something of their own: the seeded Account and
Categories as they came, and no Transaction, Loan or Monthly limit. What was written and is already
deleted does not count. It has nothing to lose, so a Restore over it asks nothing and it is never
uploaded.
_Avoid_: empty database, fresh install, first run

**Stale**:
A Backup whose last Snapshot is more than three days old while a Local change exists.
_Avoid_: outdated, expired, behind

**Retention**:
Which Snapshots survive pruning: the newest per day for seven days, per week for eight weeks, per
month for twelve months.
_Avoid_: rotation, cleanup, expiry, TTL

**Verification**:
Reading an uploaded Snapshot back and matching it with its row counts, before it counts as a Backup or
is Restored.
_Avoid_: validation, checksum, integrity check

**Backup destination**:
The Identity whose storage receives the Snapshots. One phone keeps one database across Identities,
so a changed destination is disclosed on screen before its first upload.
_Avoid_: tenant, target, remote, bucket

**Erase**:
Deleting every uploaded Snapshot an Identity owns, as part of deleting that Identity.
_Avoid_: purge, clear, wipe (local data is never wiped)

### Identity

**Identity**:
The optional email-and-password or Google login that enables Backup. The app is complete without
one, and the state "no Identity" is permanent and supported.
_Avoid_: account (reserved for the money container), user, user account, profile
_UI term_: "Cuenta"

**Session**:
The signed-in state of an Identity on this device. Signing out ends it; local data survives.
_Avoid_: login, token, auth state

**Confirmation pending**:
A freshly created Identity that cannot sign in until the emailed link is opened.
_Avoid_: unverified, unconfirmed user, waiting
