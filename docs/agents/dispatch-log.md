# Dispatch log

This log records the outcome of every PR per row of the model table, which lives only in `.claude/skills/wave/SKILL.md`; the loop it serves is `docs/agents/multi-session.md`. When a row shows two or more first-review FIX FIRST verdicts for reasons the checklist did not cover, raise it one step and note why under Changes. Five consecutive MERGE on a row allow one pilot ticket one step down, logged as what actually ran. A pilot that returns MERGE moves the row, a FIX FIRST keeps it. The five MERGE must span at least two kinds of ticket, and a follow-up bug ticket or a revert traced to a merged PR turns that PR's MERGE into a FIX FIRST for this count, which the orchestrator records when it finds one. Rows fold by row plus model:effort, so a pilot or a moved row gets its own Summary line.

The log has a fixed size. The Summary keeps the totals per row forever; Nudges and Review are folded per Summary line from #516 on (cells start at 0 there, `-` means unmeasured); Minutes is read over Recent alone. Recent keeps only the last 20 PRs. The Changes section keeps one dated line per rule change, newest first, at most 10 lines. At cycle close the orchestrator appends the new PR to Recent. When Recent passes 20 rows, it adds the oldest rows to the Summary counts and deletes them.

Cause values: `checklist` (a recurring item from the reviewer checklist, the model was fine), `judgment` (a wrong decision the model made), `spec` (the issue was wrong or thin).

## Summary

Totals of rows already folded out of Recent.

| Row | Model:effort | PRs | MERGE | FIX FIRST checklist | FIX FIRST judgment | FIX FIRST spec | Review overturned | Nudges |
|---|---|---|---|---|---|---|---|---|
| 1 | sonnet:low | 17 | 13 | 2 | 2 | 0 | 0 | 0 |
| 2 | sonnet:medium | 47 | 22 | 12 | 10 | 3 | - | - |
| 2 | sonnet:high | 10 | 3 | 4 | 2 | 1 | 0 | 0 |
| 2 | opus:medium | 196 | 87 | 47 | 54 | 8 | 2 | 10 |
| 2 | opus:high | 19 | 15 | 1 | 3 | 0 | 0 | 0 |
| 2 | opus:max | 1 | 0 | 0 | 1 | 0 | 0 | 0 |
| 3 | opus:medium | 102 | 69 | 8 | 15 | 10 | 0 | 0 |
| 3 | opus:high | 22 | 10 | 5 | 6 | 1 | 0 | 0 |
| 4 | opus:high | 68 | 38 | 16 | 10 | 4 | 1 | 0 |

## Recent

Last 20 PRs, oldest first. Model:effort is what actually ran, which may differ from the table row. Nudges counts the `@orch` messages the peer needed before the PR URL, 0 when none. Minutes is wall clock from the dispatch to the PR URL. Review is `ok`, or `overturned` when the orchestrator rejected the first-review FIX FIRST as false. Rows up to #515 carry `-` in Review, Nudges and Minutes: not measured.

| PR | Issue | Row | Model:effort | First review | Cause | Review | Nudges | Minutes |
|---|---|---|---|---|---|---|---|---|
| #1178 | #1148 | 2 | opus:medium | MERGE | - | ok | 0 | 5 |
| #1179 | #1149 | 2 | opus:medium | MERGE | - | ok | 0 | 13 |
| #1181 | #1158 | 2 | opus:medium | MERGE | - | ok | 0 | 15 |
| #1183 | #1159 | 2 | opus:medium | MERGE | - | ok | 0 | 21 |
| #1182 | #1146 | 2 | opus:medium | FIX FIRST | checklist | ok | 1 | 37 |
| #1185 | #1161 | 2 | opus:medium | FIX FIRST | judgment | ok | 1 | 5 |
| #1187 | #1160 | 2 | opus:medium | MERGE | - | ok | 1 | 17 |
| #1189 | #1151 | 2 | opus:medium | MERGE | - | ok | 1 | 21 |
| #1191 | #1162 | 2 | opus:medium | MERGE | - | ok | 1 | 14 |
| #1192 | #1153 | 2 | opus:medium | MERGE | - | ok | 0 | 15 |
| #1194 | #1163 | 2 | opus:medium | MERGE | - | ok | 1 | 16 |
| #1196 | #1154 | 2 | opus:medium | MERGE | - | ok | 0 | 18 |
| #1197 | #1165 | 2 | opus:medium | FIX FIRST | judgment | ok | 1 | 8 |
| #1200 | #1155 | 2 | opus:medium | FIX FIRST | checklist | ok | 1 | 17 |
| #1202 | #1156 | 2 | opus:medium | FIX FIRST | checklist | ok | 1 | 28 |
| #1204 | #1157 | 2 | opus:medium | MERGE | - | ok | 0 | 14 |
| #1206 | #1164 | 2 | opus:medium | MERGE | - | ok | 0 | 14 |
| #1210 | #1208 | 2 | opus:high | FIX FIRST | checklist | ok | 1 | 25 |
| #1212 | #1166 | 2 | opus:high | MERGE | - | ok | 0 | 13 |
| #1216 | #88 | 2 | opus:medium | FIX FIRST | judgment | ok | 2 | 13 |
| #1217 | #1214 | 2 | opus:medium | MERGE | - | ok | 1 | 14 |

## Changes

- 2026-12-27: row 2 held at opus:medium despite three first-review FIX FIRST judgment in Recent (#777, #811, #812). The owner chose this tier on 2026-12-24, and #811 and #812 were order-of-events defects that a held order, 1000 repeats or a hidden screen showed, so the evidence rises, not the effort: a dispatch that touches the session or a hidden screen now names the held order and the repeat count.
- 2026-12-24: row 4 joins row 2 at opus:medium after wave 12.12, by the owner's decision: their myGame repo writes migrations and auth at medium since Opus 5.6. PR #765 keeps the review of the owner's data at opus:high and drops every other review to medium. Both row 4 PRs of this wave, #764 and #773, were FIX FIRST judgment at opus:high, and the high review of #773 caught a false sign-in prompt before it merged.
- 2026-12-24: the pilot passed: #726, #727 and #728 got MERGE on the first review at opus:medium. PR #751 folds row 3 into row 2 at opus:medium and keeps row 4, the owner's data, at opus:high. The standing dispatch rules this section held for rows 3 and 4 moved to the skill's evidence list.
- 2026-12-24: row 2 pilot at opus:medium for wave 12.5 (#726, #727, #728), approved by the owner: the three are pure moves the compiler and the module tests check, and myGame runs Opus 5.6 there at medium. If all three get MERGE on the first review, the table takes the two rows of myGame, with backup and database work kept at opus:high.
- 2026-10-01: row 4 held at opus:high despite two first-review FIX FIRST judgment in Recent (#660; #692 moved a submit-path fix into `launchSubmitting`, the helper the Google path shares, and changed that path untested). High is the top effort and Fable stays reserved for design, so the raise goes into the dispatch: every row-4 dispatch now names it, a fix scoped to one path never moves into a helper another caller shares unless the ticket names that caller.
- 2026-10-01: the row 2 pilot at opus:medium (#674, PR #694) came back FIX FIRST judgment: the PR body cited shots the assets branch did not hold, and a copied beside-or-under rule dropped its source's height guard. Row 2 stays at opus:high.
- 2026-10-01: row 2 at opus:high reached five consecutive MERGE across three kinds of ticket (#667 iOS chrome, #687 and #689 iOS screens, #690 an Android layout rule with tests, #691 an atom move), so one pilot one step down runs on #674 at opus:medium. Its outcome moves the row or keeps it.
- 2026-10-01: row 3 held at opus:high on #688's first-review FIX FIRST judgment, the only one in Recent after the fold (the reviewer said MERGE, the orchestrator promoted its follow-up: the new search atom carried the hand-built field's 16dp glyph against `ui-components.md`'s 20dp inline rule, a default every taking screen inherits). No rule moves; the existing reference-debt line in the skill covers it.
- 2026-10-01: row 3 held at opus:high on #652's first-review FIX FIRST spec: the ticket's Done-when item 1 asked for a 25 ms double tap `axe` cannot send, and the peer tuned a 1 s window to `axe`'s latency. The orchestrator rescoped the item on the issue (a state guard proven by a red unit test). A criterion that names a measurement tool gets its feasibility checked before dispatch.
- 2026-10-01: row 2 opus:medium -> opus:high: two first-review FIX FIRST judgment in Recent (#645 asserted a 1.0 row unchanged against trunk while its own shots moved the amount 1px; #648 added a duplicate TalkBack label neither neighbour field carries, promoted from a reviewer minor). The raise goes one effort step on the same model.
