---
name: wave
description: "Trigger: /wave, levantar wave, abrir peers, dispatch wave, lanzar sesiones. Boot one herdr pane per ticket and dispatch each ticket to its peer session."
argument-hint: <issue numbers>
allowed-tools: Bash(gh:*) Bash(scripts/justchill-wave:*) Bash(scripts/justchill-merge:*) Bash(scripts/justchill-wave-close:*) Bash(scripts/justchill-orphans:*) Bash(herdr agent list:*) Bash(herdr agent get:*) Bash(herdr agent read:*) Bash(git worktree:*) ListAgents SendMessage Read
license: Apache-2.0
metadata:
  author: "emm3000"
  version: "1.0"
---

## Activation Contract

Run when the owner invokes `/wave` with one or more issue numbers, or when the orchestrator starts the next wave itself after the previous wave is fully merged. Each number becomes one peer session and one dispatch. Stop and report if any number is not an open `ready-for-agent` issue.

## Hard Rules

- Read `docs/agents/multi-session.md` first. Its dispatch checklist, model table and isolation rules bind every dispatch.
- Never queue two tickets on one peer. Never dispatch a ticket while a PR from the same wave is unmerged.
- One explicit model and one explicit effort per ticket, stated to the owner before booting.
- Never touch the owner's main checkout. Peers get their own worktree from `scripts/justchill-wave`.
- No wave carries two tickets touching the same module, and a schema change (`.sq` / `.sqm`) is always a wave of one.

## Decision Gates

Rows are ordered by blast radius: how much a mistake breaks and whether a gate catches it. A ticket that matches several rows takes the highest-numbered row that matches. The table lives only here; `docs/agents/dispatch-log.md` records the outcomes per row.

| Row | Work | Model:effort |
|---|---|---|
| 1 | `.md` edits, strings, renames, applying a diff already designed; every criterion is a command with empty output | sonnet:low |
| 2 | Everything else, the owner's data included: screens, ViewModels, use cases, routes, Koin, the schema and its migrations, backup, auth, module and Gradle structure, `.github/`, `scripts/` | opus:medium |

Rows 3 and 4 of the old table were folded into row 2; the log keeps their older counts.

The writer's model does not rise with the risk; the evidence does. What a dispatch adds, by the kind of work:

- Every ticket: the PR body quotes output, never a claim. A fix scoped to one path never moves into a helper another caller shares unless the ticket names that caller. A precondition the change introduces gets a guard in code and one line in the doc that drives it.
- Behavior: load `mattpocock-skills:tdd`, and quote each new rule's red run in the PR body.
- A screen: no emulator, and its screens and states listed for the emulator pass. A visual change the ticket does not name is drift.
- The trap list, where nothing catches the error (a route, a Koin binding, ViewModel purity, an atom default that changes N screens): every affected screen listed for the emulator pass, and the leak and purity checks in `.claude/rules/architecture.md`.
- The gate, a convention plugin or a Gradle file: the `qualityGate --dry-run` task list before and after, with every task that left explained.
- `.github/` or `scripts/`: what the code may delete and what it must never touch (the owner's checkout, a live peer, another project, `trunk`), and a run that shows both. A workflow that cannot run from its PR is reported as not run.
- The owner's data, which is `:core:database` (the schema, its migrations, its queries and writes), the snapshot backup and its restore, sign-in, the session and account deletion: the device checks `.claude/rules/verification.md` (On a device) keeps in the ticket, the restore drill in `.claude/rules/sqldelight.md` when the schema moves, a test from the oldest version the change can meet, and a review at opus:high.

Review tiers, `ticket-writer` and design roles are in `docs/agents/multi-session.md` `## Model and effort` and `## Review cycle`.

Every row is a bet; the thresholds that move a row up or down live in `docs/agents/dispatch-log.md`, and each move gets a note here.

- A module-wide sweep that needs judgment per line (where a warning goes, which rationale is a duplicate) takes row 2. Wave #129-#133 ran it on sonnet:medium: all 5 PRs came back FIX FIRST, 3 for judgment (partial sweeps, kept history, repeated rationale).
- A dispatch that names a reference file to model the work on inherits that file's debt, so name its known gaps in the same breath. Wave #208-#220 pointed three tickets at `DeleteCategoryDialog`, whose `val type` carries no explicit type: #223 and #224 both came back FIX FIRST on exactly that line. Raising the row would have been the wrong lesson, because the model was not the cause.
- Row 4, the owner's data, joined row 2 at opus:medium on 2026-12-24, after wave 12.12, by the owner's decision: with Opus 5.6 their myGame repo writes migrations and auth at medium. Only the review of those PRs stays at opus:high, as the last check before a real database.
- Row 2 runs opus:medium since 2026-12-24, rows 2 and 3 of the old table together. The owner approved a pilot on #726, #727 and #728, and all three got MERGE on the first review; the owner's myGame repo runs the same tier. Those three were pure moves, so the first tickets that change behavior are the real test. Two earlier tries at opus:medium ended in FIX FIRST judgment (#645 and #648, then #694). #645 and #694 claimed something their own screenshots did not show.

## Execution Steps

1. For each issue run `gh issue view <n> --json title,body,labels,comments`. Read the comments as part of the ticket: one may clarify or rescope the body. Confirm the label and derive a short lowercase pane name from the title (one word, no digits).
2. Classify each ticket with the table. The table binds: deviate only with a one-line reason stated in the plan, never silently. Tell the owner the plan in one line per ticket: `@<name> #<n> <model>:<effort>`, before booting anything.
3. Run `scripts/justchill-wave <name>:<model>:<effort> ...` once with every ticket.
4. Poll `ListAgents` until every pane name is listed, at most 60 seconds. A name still missing: check `herdr agent list` and report it to the owner instead of dispatching to it.
5. Send each peer one dispatch carrying every item of the playbook's Dispatch prompt checklist, the autonomy paragraph included, on branch `<type>/<n>-<slug>` in its worktree `.claude/worktrees/<name>` under the main checkout, with the evidence its kind of work owes, listed under Decision Gates. `docs/agents/peer.md` is the first thing it reads; restate nothing that file already says. Ask for `notify_when_idle`.
6. Report to the owner in one or two lines: peers booted, tickets dispatched.

## Output Contract

Return the list `@<name> #<n> <model>:<effort>` and nothing else until a peer reports back.

## References

- `docs/agents/multi-session.md` — dispatch checklist, isolation, review cycle.
- `docs/agents/peer.md` — the one playbook a peer reads.
- `docs/agents/dispatch-log.md` — the outcomes per table row.
- `scripts/justchill-wave` — opens the herdr panes and starts `claude -w` in each; `.worktreeinclude` lists the gitignored files each worktree gets.
- `scripts/justchill-merge`, `scripts/justchill-wave-close`, `scripts/justchill-orphans` — merge the reviewed SHA and log it, close one peer, list what closed cycles left behind; their use is the playbook's Between tickets.
