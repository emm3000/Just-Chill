---
description: Self-review pending changes against the repo rules
allowed-tools: Bash(git status:*) Bash(git diff:*) Bash(rg:*) Read Grep
disable-model-invocation: true
---

Review the pending changes (staged + unstaged) against `CLAUDE.md` and `.claude/rules/`. Use `git status`, `git diff` and `git diff --cached` to see what changed.

## Checklist

0. **Readability first (`.claude/rules/principles.md`)**
   - The tree test on every added or renamed path, before opening the files: what does it hold, and where would its next sibling go? A wrong guess is a violation that names what misled and a better name or place.
   - The reader test on every added production file, with only the code open: one sentence on what it does and why the app needs it. A file that does not give that sentence is a violation that names the line and the fix.
   - Flat control flow: guards first, no `else` after a branch that left?

1. **Layer boundaries**
   - Any file under `core/domain/` importing Android, SQLDelight, Supabase or Ktor types?
   - Any `*ViewModel.kt` or `*UiState.kt` importing Compose, `BuildConfig`, `R.`, `koin.androidx` or MockK?
   - Do the leak, purity and MockK checks in `.claude/rules/architecture.md` print nothing?
   - A new project dependency outside the allowed edges in `.claude/rules/architecture.md` ("Allowed dependencies")?

2. **MVI**
   - New features have `UiState`, `Intent`, `Effect`, and `onIntent(intent)` on an `MviViewModel`?
   - Naming: `*ViewModel`, `*Screen`, `*Entries.kt`, `*UiState`, `*Intent`, `*Effect`, `*Route`?
   - State stores ids, never resolved objects; no literal Spanish string in a ViewModel?
   - A new ViewModel bound once in its feature's `<feature>Module` and added to `AppGraphKoinTest`'s `EXPECTED_VIEW_MODELS`?

3. **UI**
   - Any raw Material3 control (`Button`, `TextField`, `OutlinedTextField`, `Card`, `Chip`, `Switch`, `IconButton`, `Snackbar`, `TopAppBar`)?
   - Any literal `Color(0x...)`, `.sp` or `.dp` outside `:core:ui`'s `core/ui/theme/`?
   - New shared components live in `core/ui/atoms/` with a `@PreviewAtom` wrapped in `EmmTheme`?
   - Every new route `@Serializable`?

4. **Complexity (`.claude/rules/kotlin-style.md`; detekt holds the numbers)**
   - No nested `also/apply/run/let`? Any rule switched off or loosened in `config/detekt/detekt.yml` without a reason in the PR?
   - A function or file doing several things that should be split? A new file with more than one public type?
   - Does the forbidden-in-production check in `kotlin-style.md` print nothing?

5. **Local-first and data**
   - Any code assuming a backend, row sync or a mandatory login?
   - A `CREATE TABLE` change carries its `.sqm`, its `databases/N.db` and a migration test per starting version?
   - `Clock` and `TimeZone` injected, no defaults? Every catch-all rethrows `CancellationException` first?

6. **Tests and evidence**
   - A test for every new rule, seen red once, with a fake and not a mock in a new test class (`.claude/rules/testing.md`)?
   - Which rows of `.claude/rules/verification.md` does the diff owe, and which of them were not run?

7. **Hygiene**
   - Any comment in Kotlin that says what and not why? Any deleted warning with no new home (`kotlin-style.md`)? Explicit types on properties and locals?
   - Spanish only in user-facing values, tuteo never voseo; English identifiers?
   - Sensitive files in the diff (`keystore.properties`, `local.properties`, `key/`, `google-services.json`)?

## Output

For each violation: `file:line` + rule + suggestion on a single line. If everything is clean, reply **"clean — ready to commit"**. Do not edit files in this turn.
