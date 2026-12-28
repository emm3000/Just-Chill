---
description: Run the quality gate and the dev build, summarize failures
allowed-tools: Bash(./gradlew:*) Bash(scripts/justchill-turn ./gradlew:*) Read
disable-model-invocation: true
---

Run the standard pre-commit checks for this Android repo, the gate and the dev build in one turn (`docs/agents/peer.md`, The work):

`scripts/justchill-turn ./gradlew qualityGate assembleDevDebug`

The gate's task list is the `qualityGate` task `description` in `build-logic/.../QualityGateConventionPlugin.kt`. Report any violation, failing test or compile error.

The gate is that plugin plus the unit tests the library plugins add and `:androidApp`'s own `tasks.named("qualityGate")` block. The gate task is the whole check; no lighter command substitutes for it.

Locally the gate's `detekt` rewrites formatting in place instead of failing on it (ADR 018); list the files it touched.

Group findings by module (`:core:*`, `:feature:*`, `:androidApp`, `:build-logic`). For each violation include `file:line` and the check or test name. Test tasks go `UP-TO-DATE` across sessions; add `--rerun` per task when a real run is needed.

A task that did not start is reported as not run, never as passed (`.claude/rules/verification.md`).

Do NOT fix anything in this turn — only report. End with one line: **"ready to commit"** if it passes, or a short list of what to fix next.
