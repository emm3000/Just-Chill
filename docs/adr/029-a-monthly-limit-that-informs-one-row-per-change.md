---
status: accepted
date: 2026-12-27
---
# A monthly limit that informs, kept as one row per change

Changes row W-05 of `docs/PRODUCT_REQUIREMENTS.md`, which left budgets out because
"la app observa, no vigila". The question a reader opens the app with is how much
is left (ADR 028), and only a limit can answer it. Lukas and Howard (Journal of
Consumer Research, 2023) followed people who set a budget and found that it lowers
their spending even when they miss it. The reason behind W-05 still binds: this
limit blocks nothing, sends nothing and calls nobody irresponsible.

## Decision

1. **One optional Amount for the whole Month.** There is no limit per Category: that
   is the rigid budget W-05 rejects, and it turns every Category into a setup task.
2. **A table with one row per Month in which the limit changed.** `monthly_limits`
   holds the Month, the Amount in cents or null for "removed", and the three times
   every other table keeps. A Month's limit is the row of the latest Month not after
   it. A past Month therefore shows the limit it had, and never today's.
3. **Its rules:**

   | Case | Rule |
   |---|---|
   | A Month before the first limit | It has none: no dotted line, "Gastaste…" |
   | Setting or changing it | From the current Month on; a closed Month never changes |
   | Changing it twice in one Month | The second replaces the first |
   | "Quitar el límite" | Null from the current Month on; a closed Month keeps its own |
   | Range | S/ 1 to S/ 9,999,999 in whole soles. Zero is refused, because removing is its own action |
   | A limit under what is already spent | Accepted, and Inicio says "Te pasaste" |
   | What counts against it | Every Spend of the Month, Uncategorized included. Never an Income, a Loan or a Payment |
   | Per day | What is left divided by the days left, today included, rounded down to the cent. No figure once nothing is left |

   The current Month comes from the injected `Clock` and `TimeZone`.
4. **It travels in the Snapshot**, in a section of its own and a new version of the
   file. A file that predates it leaves the limits on the device alone, and an empty
   section empties them. Changing the limit is a Local change.

## Considered options

| Option | Why not |
|---|---|
| One number in the preferences | It rewrites every past Month, and no Snapshot carries it, so it dies with the phone |
| One row per Month | Something would have to write a row on the first of each Month, and eleven of twelve would say the same |
| A start and an end date per limit | Two dates that can overlap or leave a gap, for what one ordered list already says |
| A limit per Category | Decision 1 |
| A notification near the limit | W-08 stands: the app speaks when it is opened |

## Consequences

- It is additive: `6.sqm`, `databases/7.db`, a migration test per starting version
  and the restore drill of `.claude/rules/sqldelight.md`.
- The table carries `deletedAt`, which the restore needs, and neither `userId` nor
  `syncState`, which only the removed sync engine read (ADR 009).
- An older build refuses a file of the new version, as it does with every version.
